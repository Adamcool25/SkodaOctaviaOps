"""Run only against the disposable Android 15 emulator prepared by emulator-smoke.sh."""
import os, re, subprocess, time
from pathlib import Path
import xml.etree.ElementTree as ET

def adb(*args):
    return subprocess.check_output(["adb","shell",*args], timeout=15, text=True)

if not re.fullmatch(r"emulator-\d+",os.environ["ANDROID_SERIAL"]) or adb("getprop","ro.kernel.qemu").strip()!="1":
    raise RuntimeError("Disposable emulator required")
out=Path(os.environ["CHECK_OUTPUT"])
def tap(label):
    for attempt in range(3):
        adb("uiautomator","dump","/sdcard/cockpit.xml")
        xml=adb("cat","/sdcard/cockpit.xml")
        (out/"screen.xml").write_text(xml)
        nodes=list(ET.fromstring(xml).iter("node"))
        for node in nodes:
            if node.get("content-desc")==label or node.get("text","").lower()==label.lower():
                x,y,r,b=map(int,re.findall(r"\d+",node.get("bounds")))
                adb("input","tap",str((x+r)//2),str((y+b)//2))
                return
        time.sleep(1)
    raise RuntimeError("Missing UI "+label+" "+str([n.get("text") for n in nodes if n.get("text")])[:260])

def state(action, expected, title):
    for _ in range(20):
        data=adb("dumpsys","media_session")
        (out/(action+".txt")).write_text(data)
        lines=[s.strip() for s in data.splitlines() if "state=PlaybackState" in s or "description=" in s]
        if title in data and any(re.search(r"state=(?:[A-Z_]+\()?"+str(expected)+r"\b",s) for s in lines):
            print("::notice::"+action+" "+title+" "+str(lines)[:230])
            return
        time.sleep(.6)
    raise RuntimeError(action+" "+str(lines)[:350])

try:
    tap("Povoliť hudbu")
    tap("Prehrať")
    state("started",3,"Cockpit 440")
    adb("input","keyevent","KEYCODE_MEDIA_NEXT")
    state("next",3,"Cockpit 660")
    adb("input","keyevent","KEYCODE_MEDIA_PREVIOUS")
    state("previous",3,"Cockpit 440")
    adb("input","keyevent","KEYCODE_HOME")
    time.sleep(6)
    state("background",3,"Cockpit 440")
    adb("input","keyevent","KEYCODE_MEDIA_PAUSE")
    state("paused",2,"Cockpit 440")
    time.sleep(1)
    adb("am","start","-W","-S","-n","sk.cockpit/.Dashboard")
    time.sleep(2)
    tap("Prehrať")
    state("restored",3,"Cockpit 440")
except Exception as error:
    print("::error::Playback "+str(error).replace("\n"," ")[:380])
    raise
