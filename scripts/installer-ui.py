"""Install a verified APK through the system file browser on a fresh CI emulator."""
import json, os, re, subprocess, time, sys

def on_error(kind,value,trace):
    print("::error::"+kind.__name__+" "+str(value).replace("\n"," ")[:380])
    sys.__excepthook__(kind,value,trace)
sys.excepthook=on_error
from pathlib import Path
from xml.etree import ElementTree

def shell(*args):
    return subprocess.check_output(["adb","shell",*args],text=True,timeout=20).strip()

if os.getenv("GITHUB_ACTIONS")!="true" or os.getenv("ANDROID_SERIAL")!="emulator-5554" or shell("getprop","ro.kernel.qemu")!="1" or shell("getprop","ro.build.version.sdk")!="33":
    raise RuntimeError("Requires the clean API 33 CI emulator")

def tap(step,labels):
    nodes=[]
    for _ in range(4):
        time.sleep(1)
        status=shell("uiautomator","dump","/sdcard/cockpit.xml")
        if "dumped" not in status:
            print("::notice::UI dump "+status)
            continue
        xml=shell("cat","/sdcard/cockpit.xml")
        Path("build/tablet/"+step+".xml").write_text(xml)
        tree=ElementTree.fromstring(xml)
        nodes=list(tree.iter("node"))
        parents={c:p for p in nodes for c in p}
        if step=="notice" and any(n.get("text","").lower()=="install" for n in nodes):
            return
        if step in ("installer","notice") and any(n.get("text","").lower()==apk.lower() for n in nodes):
            if _==3: break
            if _==1:
                tap("downloads",[apk.lower(),Path(apk).stem.lower()])
            continue
        for n in nodes:
            if n.get("text","").lower() in labels and n.get("enabled")=="true":
                if step in ("notice","installer","result") and n.get("package")!="com.android.packageinstaller":
                    raise RuntimeError("Expected the system package installer")
                while n.get("clickable")!="true" and n in parents:
                    n=parents[n]
                print("::notice::Click "+step+" "+str((n.get("resource-id"),n.get("bounds"))))
                x,y,r,b=map(int,re.findall(r"\d+",n.get("bounds")))
                shell("input","tap",str((x+r)//2),str((y+b)//2))
                return step
    print("::notice::"+str([l for l in shell("dumpsys","window").splitlines() if "mCurrentFocus" in l])[:300])
    print("::notice::"+str([l for l in shell("logcat","-d","-t","500").splitlines() if "install" in l.lower() and "ActivityTaskManager" not in l])[-420:])
    print("::error::"+step+" "+str([(n.get("text"),n.get("content-desc")) for n in nodes if n.get("text") or n.get("content-desc")])[:450])
    raise RuntimeError(step)

feed=json.loads(Path("signed-apks/latest.json").read_text())
apk=sys.argv[1]
if apk!="Cockpit-"+feed["version"]+".apk": raise RuntimeError("Release mismatch")
target="/sdcard/Download/"+apk
source=Path("signed-apks")/apk
if not source.is_file(): raise RuntimeError("Missing APK "+str(source.resolve()))
for attempt in range(12):
    result=subprocess.run(["adb","push",str(source),target],capture_output=True,text=True)
    if result.returncode==0: break
    if attempt==0: print("::notice::"+result.stderr.replace("\n"," ")[:380])
    time.sleep(3)
else:
    raise RuntimeError(result.stderr+" "+result.stdout+" "+shell("df","/sdcard"))
shell("am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+target)
print("::notice::"+shell("am","start","-W","-a","android.intent.action.VIEW","-d","content://com.android.externalstorage.documents/document/primary%3ADownload","-t","vnd.android.document/directory").replace("\n"," "))
time.sleep(3)
tap("downloads",[apk.lower(),Path(apk).stem.lower()])
if shell("sha256sum",target).split()[0]!=feed["sha256"]:
    raise RuntimeError("Unexpected APK digest")
tap("notice",["continue"])
tap("installer",["install"])
tap("result",["open"])
print("::notice::System package installer accepted the APK from Downloads")
