"""Install a verified APK through the system file browser on a fresh CI emulator."""
import os, re, subprocess, time, sys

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
        nodes=list(ElementTree.fromstring(xml).iter("node"))
        for n in nodes:
            if n.get("text","").lower() in labels and n.get("enabled")=="true":
                x,y,r,b=map(int,re.findall(r"\d+",n.get("bounds")))
                shell("input","tap",str((x+r)//2),str((y+b)//2))
                return
    print("::error::"+step+" "+str([(n.get("text"),n.get("content-desc")) for n in nodes if n.get("text") or n.get("content-desc")])[:450])
    raise RuntimeError(step)

apk="Cockpit-0.7.0.apk"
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
print("::notice::"+shell("am","start","-W","-a","android.intent.action.VIEW_DOWNLOADS").replace("\n"," "))
tap("downloads",[apk.lower(),"cockpit-0.7.0"])
tap("installer",["install"])
tap("result",["open"])
print("::notice::System package installer accepted the APK from Downloads")
