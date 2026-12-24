"""Walks through the app on an emulator and takes pictures: python3 tools/screens.py <apk> <out dir> [all|lessons]."""
import os
import re
import subprocess
import sys
import time

APK, OUT = sys.argv[1], sys.argv[2]
WHAT = sys.argv[3] if len(sys.argv) > 3 else "all"
PKG = "tj.suluki.irfoni"
os.makedirs(OUT, exist_ok=True)
log = open(f"{OUT}/log.txt", "w", encoding="utf-8")


def adb(*a, binary=False, timeout=90):
    try:
        r = subprocess.run(["adb", *a], capture_output=True, timeout=timeout)
        return r.stdout if binary else r.stdout.decode("utf-8", "replace")
    except subprocess.TimeoutExpired:
        return b"" if binary else ""


def say(*a):
    print(*a)
    print(*a, file=log, flush=True)


def shot(name):
    data = adb("exec-out", "screencap", "-p", binary=True)
    open(f"{OUT}/{name}.png", "wb").write(data)
    say("shot", name, len(data))


def nodes():
    for _ in range(3):
        adb("shell", "uiautomator", "dump", "/sdcard/u.xml")
        x = adb("shell", "cat", "/sdcard/u.xml")
        if "<node" in x:
            out = []
            for m in re.finditer(r"<node [^>]*>", x):
                n = m.group(0)
                t = re.search(r' text="([^"]*)"', n).group(1)
                d = re.search(r'content-desc="([^"]*)"', n).group(1)
                b = [int(v) for v in re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups()]
                if t or d:
                    out.append((t, d, b))
            return out
        time.sleep(1)
    return []


def tap(text, wait=2.0, last=False, exact=True):
    seen = nodes()
    for t, _, b in seen:
        if t == "Close app":
            adb("shell", "input", "tap", str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2))
            time.sleep(2)
            seen = nodes()
            break
    hits = [b for t, d, b in seen if (text in (t, d) if exact else (text in t or text in d))]
    if not hits:
        say("NOT FOUND", text, [t for t, _, _ in nodes()][:40])
        return False
    b = hits[-1 if last else 0]
    adb("shell", "input", "tap", str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2))
    time.sleep(wait)
    return True


def xy(x, y, wait=1.0):
    adb("shell", "input", "tap", str(int(W * x)), str(int(H * y)))
    time.sleep(wait)


def swipe(a, b, wait=1.2):
    adb("shell", "input", "swipe", str(W // 2), str(int(H * a)), str(W // 2), str(int(H * b)), "350")
    time.sleep(wait)


def back(wait=1.5):
    adb("shell", "input", "keyevent", "4")
    time.sleep(wait)


# the emulator draws without a graphics card: hide the "launcher is slow" windows
adb("shell", "settings", "put", "global", "hide_error_dialogs", "1")
W, H = [int(v) for v in re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1]]
say("size", W, H, adb("install", "-r", "-g", APK).strip())
adb("logcat", "-c")
adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
time.sleep(9)


def living():
    """The living tasbih, guided muraqaba and sounds, by position: pictures move all the time and a software GPU is slow."""
    def at(x, y, wait):
        xy(x / 1080, y / 2400, wait)

    def cost(name):
        g = adb("shell", "dumpsys", "gfxinfo", PKG)
        p = [v.group(0) for v in (re.search(q, g) for q in (r"Total frames rendered: \d+", r"50th percentile: \d+ms", r"90th percentile: \d+ms")) if v]
        m = re.search(r"TOTAL PSS:\s+(\d+)", adb("shell", "dumpsys", "meminfo", PKG, timeout=40))
        f = re.search(r"mCurrentFocus=.*", adb("shell", "dumpsys", "window"))
        say(name, p, "pss", m.group(1) if m else "?", f.group(0)[-60:] if f else "?")
        adb("shell", "dumpsys", "gfxinfo", PKG, "reset")

    time.sleep(20)
    cost("home")
    at(540, 2225, 6)
    shot("30_zikr_tab")
    cost("zikr tab")
    at(540, 723, 9)
    shot("31_living")
    cost("living")
    for _ in range(10):
        at(540, 1700, 0.8)
    time.sleep(3)
    shot("32_living_beads")
    cost("living beads")
    for k in range(3):
        at(990, 190, 7)
        shot(f"33_living_scene_{k}")
    cost("scenes")
    adb("shell", "input", "swipe", "850", "1700", "250", "1700", "400")
    time.sleep(3)
    at(540, 400, 6)
    say("sheet", [t for t, _, _ in nodes()][:30])
    shot("34_living_sheet")
    swipe(0.8, 0.2, 4)
    swipe(0.8, 0.2, 4)
    shot("35_living_sheet_2")
    say("sheet 2", [t for t, _, _ in nodes()][:60])
    back(5)
    at(540, 2230, 14)
    shot("36_living_auto")
    cost("auto")
    at(540, 1300, 3)
    at(75, 190, 6)
    cost("back")
    at(810, 420, 6)
    shot("37_guides")
    say("guides", [t for t, _, _ in nodes()][:30])
    tap("Ҳузури дил", 12)
    shot("38_guide")
    cost("guide")
    time.sleep(16)
    shot("39_guide_later")
    at(540, 1400, 3)
    at(75, 190, 6)
    back(5)
    at(972, 2225, 6)
    for _ in range(5):
        swipe(0.8, 0.25, 1.5)
    tap("Садоҳо", 6)
    shot("40_sounds")
    tap("Найи саҳар", 8)
    shot("41_playing")
    say("sounds", [t for t, _, _ in nodes()][:30], re.findall(r"USAGE_MEDIA.*state:started", adb("shell", "dumpsys", "audio"))[:3])


def tour():
    shot("01_home")
    swipe(0.8, 0.25)
    shot("02_home_2")
    swipe(0.8, 0.25)
    shot("03_home_3")
    tap("Сабақҳо", last=True)
    shot("04_lessons")
    tap("Харитаи сулук", 3)
    shot("05_map")
    back()
    tap("1. ", exact=False, wait=3)
    swipe(0.75, 0.35)
    time.sleep(3)
    shot("06_lesson")
    time.sleep(5)
    shot("07_lesson_later")
    tap("Ҳамаи қадамҳо", 2)
    swipe(0.8, 0.45)
    shot("08_steps")
    back()
    tap("Зикр", last=True)
    shot("09_zikr_tab")
    tap("Асосӣ", last=True)
    for _ in range(6):
        swipe(0.3, 0.85, 0.5)
    swipe(0.8, 0.45)
    if not tap("Идомаи зикр", 3):
        swipe(0.8, 0.5)
        tap("Идомаи зикр", 3)
    shot("10_tasbih")
    for _ in range(3):
        xy(0.5, 0.45, 0.35)
    shot("11_tasbih_beads")
    tap("Латоиф")
    shot("12_lataif")
    tap("Муроқиба", 5)
    shot("13_muraqaba")
    tap("Омӯзиш", 5)
    shot("14_learn")
    tap("Садо ва суръат", 2.5)
    shot("15_sound")
    back()
    back()
    tap("Дигар", last=True)
    shot("16_menu")
    tap("Шаби Бухоро", 2)
    shot("17_menu_bukhoro")
    tap("Асосӣ", last=True, wait=3)
    for _ in range(6):
        swipe(0.3, 0.85, 0.4)
    shot("18_home_bukhoro")
    tap("Қуръон", last=True)
    shot("19_quran")
    xy(0.5, 0.45, 4)
    shot("20_surah")
    back()


if WHAT == "living":
    living()
if WHAT == "all":
    tour()
# Lessons of all four tariqas, opened from the map by position (reading the screen is slow while pictures move).
if WHAT == "lessons":
    def at(x, y, wait):
        xy(x / 1080, y / 2400, wait)

    def focus():
        m = re.search(r"mCurrentFocus=.*", adb("shell", "dumpsys", "window"))
        return m.group(0) if m else "?"

    time.sleep(25)
    spots = {3: (540, 2150), 12: (324, 1458), 14: (756, 1458), 16: (972, 1112), 7: (756, 1805)}
    for k, chip in enumerate((190, 560, 790, 1030)):
        for n, (x, y) in spots.items():
            if PKG not in focus():
                adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
                time.sleep(8)
            at(75, 212, 2.2)  # the arrow inside the app, never the system key
            at(75, 212, 2.2)
            at(337, 2225, 2.5)
            at(1005, 212, 3.5)
            at(chip, 358, 3)
            at(x, y, 6)
            shot(f"32_{k}_{n}")
            if adb("get-state", timeout=10).strip() != "device":
                say("DEVICE GONE at", k, n)
                sys.exit(3)
            title = [t for t, _, _ in nodes() if "Сабақи" in t][:1]
            info = adb("shell", "dumpsys", "meminfo", PKG, timeout=40)
            mem = re.search(r"TOTAL PSS:\s+(\d+)", info)
            gfx = re.search(r"Graphics:\s+(\d+)", info)
            host = subprocess.run("ps -eo rss,comm | grep -i qemu | sort -n | tail -1; free -m | sed -n 2p", shell=True, capture_output=True, text=True).stdout.split()
            say("lesson", k, n, title, "pss", mem.group(1) if mem else "?", "graphics", gfx.group(1) if gfx else "?",
                "emulator MB", int(host[0]) // 1024 if host and host[0].isdigit() else "?", "free MB", host[-1] if host else "?", adb("get-state", timeout=10).strip() or "GONE")
crash = adb("logcat", "-d", "-b", "crash")
say("CRASH LOG:", crash[-6000:] or "empty")
say(adb("shell", "dumpsys", "gfxinfo", PKG)[:900])
sys.exit(1 if PKG in crash else 0)
