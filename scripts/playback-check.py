"""Run only against the disposable Android 15 emulator prepared by emulator-smoke.sh."""
import os, re, subprocess, time
from pathlib import Path
import xml.etree.ElementTree as ET

def adb(*args):
    return subprocess.check_output(["adb","shell",*args], timeout=15, text=True)

if not re.fullmatch(r"emulator-\d+",os.environ["ANDROID_SERIAL"]) or adb("getprop","ro.kernel.qemu").strip()!="1":
    raise RuntimeError("Disposable emulator required")
out=Path(os.environ["CHECK_OUTPUT"])
def screen(name):
    # A busy accessibility tree can make uiautomator exit without writing XML.
    # Never reuse a previous dump, even when the command returned success.
    path=f"/sdcard/cockpit-{time.monotonic_ns()}.xml"
    message=adb("uiautomator","dump",path)
    if path not in message:
        raise RuntimeError(f"No fresh UI dump for {name}: {message.strip()}")
    xml=adb("cat",path)
    (out/(name+".xml")).write_text(xml)
    return list(ET.fromstring(xml).iter("node"))

def tap(label):
    for attempt in range(3):
        nodes=screen("screen")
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
        active=next((s for s in lines if re.search(r"state=(?:[A-Z_]+\()?"+str(expected)+r"\b",s)),None)
        if active and any("description="+title+"," in s for s in lines):
            position=int(re.search(r"position=(\d+)",active).group(1))
            print(f"::notice::{action} {title} state={expected} position={position} ms")
            return position
        time.sleep(.6)
    raise RuntimeError(action+" "+str(lines)[:350])

try:
    if os.getenv("GITHUB_ACTIONS")=="true":
        subprocess.run(["adb","install","--no-incremental","build/focus/probe.apk"],check=True)
    tap("Povoliť hudbu")
    tap("Prehrať")
    state("started",3,"Cockpit 440")
    adb("input","keyevent","KEYCODE_MEDIA_NEXT")
    state("next",3,"Cockpit 660")
    adb("input","keyevent","KEYCODE_MEDIA_PREVIOUS")
    state("previous",3,"Cockpit 440")
    if os.getenv("GITHUB_ACTIONS")=="true":
        report=adb("am","instrument","-w","test.cockpit.focus/.PanelTest")
        (out/"live-panel.txt").write_text(report)
        if "panel=LIVE_FAVORITES_OK" not in report:
            raise RuntimeError("Live favorites "+report[:280])
        state("live-favorites",3,"Cockpit 440")
    adb("cmd","media_session","dispatch","pause")
    state("before-favorite",2,"Cockpit 440")
    tap("Pridať medzi obľúbené")
    tap("Odobrať z obľúbených")
    tap("Jazda")
    driving=screen("driving")
    labels={node.get(key,"") for node in driving for key in ["content-desc","text"]}
    for label in ["Prehľad","Prehrať","Cockpit 440"]:
        if label not in labels:
            raise RuntimeError("Missing driving control "+label)
    for label in ["Nastavenia","Hlasový príkaz","ChatGPT","Pridať medzi obľúbené","TANK ONO"]:
        if label in labels:
            raise RuntimeError("Parked action visible while driving "+label)
    subprocess.run(["adb","exec-out","screencap","-p"],stdout=(out/"driving.png").open("wb"),check=True)
    tap("Prehrať")
    state("driving-playing",3,"Cockpit 440")
    tap("Pozastaviť")
    state("driving-paused",2,"Cockpit 440")
    tap("Prehľad")
    tap("Pridať medzi obľúbené")
    adb("cmd","media_session","dispatch","play")
    adb("input","keyevent","KEYCODE_HOME")
    time.sleep(6)
    state("background",3,"Cockpit 440")
    adb("input","keyevent","KEYCODE_MEDIA_PAUSE")
    paused=state("paused",2,"Cockpit 440")
    time.sleep(1)
    adb("am","start","-W","-S","-n","sk.cockpit/.Dashboard")
    time.sleep(2)
    tap("Prehrať")
    restored=state("restored",3,"Cockpit 440")
    if paused<4000 or abs(restored-paused)>2000:
        raise RuntimeError(f"Unexpected resume position {paused} -> {restored}")
    if os.getenv("GITHUB_ACTIONS")=="true":
        adb("am","start","-W","-n","test.cockpit.focus/.FocusActivity")
        state("transient-interruption",2,"Cockpit 440")
        state("focus-returned",3,"Cockpit 440")
        focus=adb("logcat","-d","-s","CockpitFixture:I")
        if "request=1" not in focus or "release=1" not in focus:
            raise RuntimeError("Could not verify transient audio focus")
    adb("input","keyevent","KEYCODE_SLEEP")
    time.sleep(2)
    for title,codec in [("Cockpit 660","mp3"),("Cockpit 770","flac"),("Cockpit 880","aac")]:
        if "mWakefulness=Asleep" not in adb("dumpsys","power"):
            raise RuntimeError("Display did not stay asleep")
        adb("cmd","media_session","dispatch","next")
        state(codec,3,title)
        time.sleep(4)
        adb("cmd","media_session","dispatch","pause")
        if state(codec+"-pause",2,title)<2500:
            raise RuntimeError(codec+" playback did not advance")
        adb("cmd","media_session","dispatch","play")
        state(codec+"-resume",3,title)
    adb("cmd","media_session","dispatch","pause")
    adb("input","keyevent","KEYCODE_WAKEUP")
    if os.getenv("GITHUB_ACTIONS")=="true":
        report=adb("am","instrument","-w","test.cockpit.focus/.CatalogPrivacyTest")
        (out/"catalog-privacy.txt").write_text(report)
        if "privacy=CATALOG_DENIED" not in report:
            raise RuntimeError("External app catalog check "+report[:280])
except Exception as error:
    print("::error::Playback "+str(error).replace("\n"," ")[:380])
    raise
