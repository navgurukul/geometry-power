"""Walks through the main screens on a running emulator, as a person would, and fails if one of them doesn't work.

  python3 -I tools/device_walk.py <app.apk>

Starts from a clean install, so never point it at a phone whose data you want to keep: it refuses real phones.
Pictures of each screen go to smoke/.
"""
import html, re, subprocess, sys, time
from pathlib import Path

APP, ACTIVITY = "org.navgurukul.geometry", "org.navgurukul.geometry.MainActivity"
NAME = "Geometry Power"  # What the phone calls the app.
OUT = Path("smoke"); OUT.mkdir(exist_ok=True)


def adb(*args, check=True):
    r = subprocess.run(["adb", *args], capture_output=True, timeout=120)
    if check and r.returncode:
        sys.exit(f"::error::adb {' '.join(args)}: {(r.stdout + r.stderr).decode(errors='replace')[-500:]}")
    return r.stdout


def clear_log():
    """Some Android versions refuse now and then, so it tries a few times. An old line left behind does no harm."""
    for _ in range(5):
        if subprocess.run(["adb", "logcat", "-c"], capture_output=True, timeout=120).returncode == 0:
            return
        time.sleep(1)


def read_screen():
    found = []
    adb("shell", "rm", "-f", "/sdcard/walk.xml")
    adb("shell", "uiautomator", "dump", "/sdcard/walk.xml", check=False)
    for node in re.findall(r"<node[^>]*>", adb("shell", "cat /sdcard/walk.xml 2>/dev/null", check=False).decode(errors="replace")):
        at = dict(re.findall(r'([\w-]+)="([^"]*)"', node))
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", at["bounds"])[:4])
        for words in {html.unescape(at.get("text", "")), html.unescape(at.get("content-desc", ""))} - {""}:
            found.append((words, (x1 + x2) // 2, (y1 + y2) // 2))
    return found


def screen():
    """What is on the screen: (words, middle x, middle y). If one of the emulator's own apps has crashed, its message
    covers ours, so that is closed first. A message about our own app fails the walk."""
    for _ in range(5):
        found = read_screen()
        about = next((m[1] for words, _, _ in found if (m := re.fullmatch(r"(.+) (?:has stopped|keeps stopping|isn.t responding)", words))), None)
        if about is None:
            break
        if about in (NAME, APP) or crashed():
            fail(f"the phone says: {about} stopped or froze")
        close = next(((x, y) for words, x, y in found if words.lower() in ("close app", "close", "ok")), None)
        if close is None:
            break
        print(f"note: closed the phone's message that {about} stopped", flush=True)
        adb("shell", "input", "tap", *map(str, close)); time.sleep(1)
    return found


def crashed():
    log = adb("logcat", "-d").decode(errors="replace")
    hit = re.search(rf"FATAL EXCEPTION.*\n(?:.*\n){{0,2}}.*Process: {APP}|ANR in {APP}", log)
    return log[hit.start():hit.start() + 2500] if hit else None


def picture(name):
    (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))


def fail(why):
    picture("failed")
    print(f"::error::{why}\nOn the screen: {[w for w, _, _ in read_screen()]}\n{crashed() or 'The app did not crash.'}")
    sys.exit(1)


def find(pattern, seconds=30, scroll=False):
    """Waits for words that match all of [pattern]. [scroll] also looks further down the page."""
    end = time.time() + seconds
    while True:
        for words, x, y in screen():
            if re.fullmatch(pattern, words):
                return words, x, y
        if time.time() > end:
            fail(f"'{pattern}' did not appear")
        if scroll:
            adb("shell", "input", "swipe", str(W // 2), str(H * 6 // 10), str(W // 2), str(H * 4 // 10), "400")
        time.sleep(0.7)


def tap(pattern, **how):
    _, x, y = find(pattern, **how)
    adb("shell", "input", "tap", str(x), str(y))


def keys(*names):
    for name in names:
        adb("shell", "input", "keyevent", f"KEYCODE_{name}")


def step(name, say):
    picture(name); print("ok:", say, flush=True)


app = sys.argv[1]
if adb("shell", "getprop", "ro.kernel.qemu").strip() != b"1" and adb("shell", "getprop", "ro.boot.qemu").strip() != b"1":
    sys.exit("This is a real phone. The walk deletes what is saved in the app, so it runs on emulators only.")
adb("uninstall", APP, check=False); adb("install", "-g", app)
W, H = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size").decode())[-1])
clear_log()

adb("shell", "am", "start", "-W", "-n", f"{APP}/{ACTIVITY}")
find("Skip", seconds=90); step("1-opening", "first start")
for _ in range(20):  # Every screen of the first five minutes can be skipped.
    words, x, y = find("Skip|My Rule Book.*")
    if words != "Skip":
        break
    adb("shell", "input", "tap", str(x), str(y)); time.sleep(1.5)
find("My Rule Book.*"); step("2-table", "past the first five minutes, to the table")
for thing, shows in (("My Rule Book", "Empty for now.*"), ("Ideas that have stayed with me", "Dark for now.*"), ("What you noticed about me", "I don't know you well yet.*"), ("I came for something", "What do you need.*")):
    tap(thing + ".*"); find(shows); step("3-" + thing.split()[-1].lower(), thing); keys("BACK"); find("My Rule Book.*")

if crashed():
    fail("the app crashed during the walk")
print("The walk passed.")
