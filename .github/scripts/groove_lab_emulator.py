"""Drive Groove Guru (GrooveLab/) on an emulator: tap through the main flows, take screenshots,
and fail if the app crashes. Screenshots and logcat go to shots/."""
import os, re, subprocess, sys, time, wave, struct, math
import xml.etree.ElementTree as ET

PKG = "com.ishtahsoft.groovelab"
APK = "GrooveLab/app/build/outputs/apk/debug/app-debug.apk"
os.makedirs("shots", exist_ok=True)
results = []

def sh(*a, check=False):
    r = subprocess.run(["adb", *a], capture_output=True, text=True)
    if check and r.returncode: raise RuntimeError(r.stderr)
    return r.stdout

def shot(name):
    with open(f"shots/{len(os.listdir('shots')):02d}-{name}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)

def nodes():
    sh("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    xml = sh("shell", "cat", "/sdcard/ui.xml")
    try: return list(ET.fromstring(xml[xml.index("<"):]).iter("node"))
    except Exception: return []

def find(text, exact=False):
    for n in nodes():
        t = (n.get("text") or "") + "|" + (n.get("content-desc") or "")
        if (exact and text in t.split("|")) or (not exact and text.lower() in t.lower()):
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
            return (x1 + x2) // 2, (y1 + y2) // 2
    return None

def tap(text, exact=False, scrolls=4):
    for i in range(scrolls + 1):
        p = find(text, exact)
        if p:
            sh("shell", "input", "tap", str(p[0]), str(p[1])); time.sleep(1.2)
            results.append(f"OK   tap '{text}'"); return True
        sh("shell", "input", "swipe", "540", "1700", "540", "900", "300"); time.sleep(0.8)
    results.append(f"MISS tap '{text}'"); return False

def back(): sh("shell", "input", "keyevent", "4"); time.sleep(1.2)

def crashed():
    log = sh("logcat", "-d")
    return f"Process: {PKG}," in log  # only our own app crashing

def check(step):
    if crashed():
        results.append(f"CRASH after {step}")
        shot("crash"); finish(1)

def finish(code):
    open("shots/logcat.txt", "w").write(sh("logcat", "-d"))
    open("shots/results.txt", "w").write("\n".join(results) + "\n")
    print("\n".join(results))
    sys.exit(code)

# A 30 s test "song": clicks at 120 BPM.
with wave.open("shots/test-song-120bpm.wav", "w") as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(22050)
    frames = bytearray()
    for i in range(22050 * 30):
        t = i / 22050; ph = t % 0.5
        v = math.sin(2 * math.pi * 80 * ph) * math.exp(-ph * 30) if ph < 0.1 else 0
        frames += struct.pack("<h", int(v * 20000))
    w.writeframes(bytes(frames))
sh("push", "shots/test-song-120bpm.wav", "/sdcard/Download/test-song-120bpm.wav")
sh("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file:///sdcard/Download/test-song-120bpm.wav")

sh("install", "-r", "-g", APK, check=True)
sh("logcat", "-c")
sh("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
time.sleep(6); shot("welcome"); check("launch")

tap("12", exact=True); tap("Girl", exact=True); tap("India", exact=True)
shot("welcome-filled"); tap("Let's dance!"); time.sleep(2)
shot("learn-bollywood"); check("onboarding")

tap("Kuchipudi"); time.sleep(1); shot("learn-kuchipudi")
tap("Bollywood"); time.sleep(1)
tap("Thumka", exact=True); time.sleep(2); shot("move-thumka"); check("open move")
tap("1. Teach me"); time.sleep(6); shot("lesson-count"); check("lesson")
tap("Stop lesson")
tap("2. Practise with the beat"); time.sleep(4); shot("practise-beat"); check("beat")
tap("Stop", exact=True)
tap("3. Practise with camera"); time.sleep(4); shot("camera-ready")
tap("Start", exact=True); time.sleep(8); shot("camera-dancing"); check("camera session")
time.sleep(10); shot("camera-later"); check("camera session 2")
back(); back(); time.sleep(1)

tap("My Song", exact=True); time.sleep(7); shot("my-song"); check("song tab")
print("YOUTUBE PICKS", "shown" if find("songs on YouTube") else "missing")
# YouTube song: real video in YouTube's player, tap along, then dance.
if tap("Bollywood Dancing for Kids") or tap("Bum Bum Bole"):
    time.sleep(15); shot("youtube-player"); check("youtube open")
    tap("Tap on the beat"); time.sleep(8); shot("youtube-playing")
    p = find("Tap on the beat") or find("\U0001f44f")
    if p:
        for _ in range(10):
            sh("shell", "input", "tap", str(p[0]), str(p[1])); time.sleep(0.55)
    time.sleep(1); shot("youtube-tapped")
    print("YOUTUBE FOLLOW", "shown" if find("Dance along") else "missing")
    if tap("Camera coach"): pass
    if tap("Start dancing"):
        time.sleep(12); shot("follow-dancing"); tap("I'm done"); time.sleep(3); shot("follow-result")
        print("FOLLOW RESULT", "shown" if find("Energy score") or find("couldn't see you") else "missing")
    print("YOUTUBE TEMPO", "ok" if find("beats a minute") else "none")
    print("YOUTUBE STEPS", "shown" if find("Steps for this song") else "missing")
    if tap("Make my dance and start"):
        time.sleep(2); tap("Start", exact=True); time.sleep(12); shot("youtube-dancing"); check("youtube dance")
    e = find("YouTube code")
    if e: print("YOUTUBE ERROR", [ (n.get("text") or "") for n in nodes() if "YouTube code" in (n.get("text") or "")])
    back(); time.sleep(2)
for _ in range(3):
    if find("My Song", exact=True): break
    back()
# A second YouTube song from a small channel (label videos may block other apps).
tap("Kuchipudi"); time.sleep(2)
if tap("Kuchipudi Instrumental"):
    time.sleep(15); tap("Tap on the beat"); time.sleep(8); shot("youtube-kuchipudi")
    print("YOUTUBE KUCHIPUDI", [ (n.get("text") or "") for n in nodes() if "YouTube code" in (n.get("text") or "")] or "plays")
    back(); time.sleep(2)
for _ in range(3):
    if find("My Song", exact=True): break
    back()
for _ in range(6): sh("shell", "input", "swipe", "540", "700", "540", "1800", "250"); time.sleep(0.4)
tap("Bollywood"); time.sleep(2)
# Free song: the rows sit under the "Free music" line.
for _ in range(10):
    q = find("Free music")
    if q: break
    sh("shell", "input", "swipe", "540", "1700", "540", "1000", "300"); time.sleep(0.8)
shot("free-list")
if q:
    sh("shell", "input", "tap", "540", str(q[1] + 150)); results.append("OK   tap first free song")
    for _ in range(12):
        time.sleep(5)
        if find("Step 1"): break
    shot("free-song-analysed")
    print("FREE SONG ANALYSIS", "ok" if find("Step 1") else "failed")
    check("free song")
    if tap("Dance", exact=True):
        time.sleep(2); tap("Start", exact=True); time.sleep(10); shot("free-song-dancing"); check("free song dance")
        back(); time.sleep(1)
    for _ in range(4): sh("shell", "input", "swipe", "540", "700", "540", "1800", "250"); time.sleep(0.5)
    tap("Choose another song"); time.sleep(2)
if tap("Have a song saved", scrolls=12):
    time.sleep(3)
    # The picker opens on "Recent", which is empty: open the side menu and go to Downloads.
    p = find("Show roots") or find("Open navigation drawer")
    if p: sh("shell", "input", "tap", str(p[0]), str(p[1])); time.sleep(1.5)
    tap("Downloads", scrolls=0); time.sleep(2)
    shot("picker")
    if tap("test-song-120bpm"):
        time.sleep(12); shot("song-analysed"); check("song analysis")
        if tap("Dance with camera coach"):
            time.sleep(2); tap("Start", exact=True); time.sleep(8); shot("song-dancing"); check("song dance")
            back(); time.sleep(1)
for _ in range(3):
    if find("My Song", exact=True): break
    back()

tap("Dance", exact=True); time.sleep(2); shot("dance-tab")
tap("Dance", exact=True)  # first routine's Dance button (the tab label is now selected)
time.sleep(2); shot("routine-ready")
if tap("Start", exact=True):
    time.sleep(8); shot("routine-dancing"); check("routine")
    back()
tap("Progress", exact=True); time.sleep(1); shot("progress")
tap("Safety", exact=True); time.sleep(1); shot("safety"); check("tabs")

# Teacher mode: pass the grown-up check, film Thumka, then see the real dancer on the move screen.
if tap("Teacher mode"):
    time.sleep(1.5)
    q = [n.get("text") for n in nodes() if "×" in (n.get("text") or "")]
    m = re.search(r"(\d+) × (\d+)", q[0]) if q else None
    if m:
        p = find("", exact=False)  # any node; then tap the text field
        for n in nodes():
            if n.get("class") == "android.widget.EditText":
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
                sh("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)); time.sleep(0.5)
                sh("shell", "input", "text", str(int(m.group(1)) * int(m.group(2)))); time.sleep(0.5)
                break
        sh("shell", "input", "keyevent", "111"); time.sleep(0.5)
        tap("Continue"); time.sleep(1.5); shot("teacher-mode"); check("teacher mode")
        if tap("Thumka", exact=True):
            time.sleep(3); tap("Front camera"); time.sleep(3); shot("film-ready")
            if tap("Start filming"):
                time.sleep(5); shot("filming"); time.sleep(10)
                shot("film-review"); check("filming")
                if tap("Save", exact=True):
                    time.sleep(1.5); back(); time.sleep(1)
                    tap("Learn", exact=True); time.sleep(1)
                    tap("Thumka", exact=True); time.sleep(4); shot("move-real-dancer")
                    tap("1. Teach me"); time.sleep(6); shot("lesson-real-dancer"); check("real dancer")
                    tap("Stop lesson"); back()

log = sh("logcat", "-d")
results.append("Pose model loaded: " + ("NO (" + ("missing native lib" if "dlopen failed" in log else "see logcat") + ")"
               if "Pose model failed to load" in log else "yes"))
finish(0)
