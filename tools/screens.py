"""Walks through the app on an emulator and takes pictures: python3 tools/screens.py <apk> <out dir> [all|lessons|living|new|voice|gate]."""
import os
import re
import subprocess
import sys
import time
from xml.etree import ElementTree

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
        adb("shell", "rm", "-f", "/sdcard/u.xml")  # a failed dump must not show the old screen
        adb("shell", "uiautomator", "dump", "/sdcard/u.xml")
        x = adb("shell", "cat", "/sdcard/u.xml")
        if "<node" in x:
            out = []
            try:
                tree = ElementTree.fromstring(x[x.index("<?xml"):x.rindex(">") + 1].encode("utf-8"))
            except (ValueError, ElementTree.ParseError):
                time.sleep(1)
                continue
            for n in tree.iter("node"):
                t, d = n.get("text") or "", n.get("content-desc") or ""
                if t or d:
                    out.append((t, d, [int(v) for v in re.findall(r"-?\d+", n.get("bounds"))]))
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


def star(times=21):
    """Touches the small star in the corner of the lonely tasbih."""
    hit = [b for _, d, b in nodes() if d == "Ситора"]
    if not hit:
        return False
    x, y = (hit[0][0] + hit[0][2]) // 2, (hit[0][1] + hit[0][3]) // 2
    adb("shell", f"for i in $(seq 1 {times}); do input tap {x} {y}; done", timeout=180)
    time.sleep(4)
    return True


def register(wrong=False, enter=False):
    """Writes the ID that the phone shows (or another one) and saves it with the button, or with the key of the keyboard."""
    found = [t for t, _, _ in nodes() if re.fullmatch(r"\d{4} \d{4}", t)]
    if not found:
        say("NO ID", [t or d for t, d, _ in nodes()][:20])
        return False
    number = found[0].replace(" ", "")
    if wrong:
        number = str((int(number) + 1) % 100000000).zfill(8)
    tap("ID-ро ин ҷо нависед", 4)
    for digit in number:
        adb("shell", "input", "text", digit)
        time.sleep(0.7)
    time.sleep(4)
    seen = [(t or d, b) for t, d, b in nodes()][:9]
    say("typed", number, seen or "no list of the screen while the keyboard is open")
    frames = adb("shell", "dumpsys", "window", "windows")
    for block in frames.split("Window #")[1:]:
        name = block.split("\n")[0]
        if PKG in name or "InputMethod" in name:
            say("window", name[:90], re.findall(r" frame=\[[^ ]*", block)[:1], re.findall(r"touchable region=[^\n]*", block)[:1])
    say("keyboard", re.findall(r"type=ime[^\n]*", adb("shell", "dumpsys", "window", "displays"))[:2])
    if enter:
        adb("shell", "input", "keyevent", "66")
        time.sleep(8)
        return True
    if not any(t == "Сабт" for t, _ in seen):
        back(3)  # hides the keyboard
        say("keyboard hidden", [(t or d, b) for t, d, b in nodes()][:9])
    return tap("Сабт", 8)


def fate():
    """Why the app is not on the screen: stopped by the phone, no answer, or a mistake."""
    say("alive", adb("shell", "pidof", PKG).strip() or "no", re.findall(r"topResumedActivity[^\n]*", adb("shell", "dumpsys", "activity", "activities"))[:1])
    for line in adb("logcat", "-d", "-b", "events", "-b", "system", "-b", "main").split("\n"):
        if re.search(r"am_anr|am_kill|am_proc_died|am_crash|ANR in|wm_finish_activity|lowmemorykiller|FATAL", line) and "suluki" in line:
            say("  ", line[:260])


if WHAT != "gate":
    time.sleep(10)
    for attempt in range(3):
        if not star():
            break
        say("door", attempt, register(enter=True))
        fate()
        if any(d == "Ситора" for _, d, _ in nodes()) or PKG not in adb("shell", "dumpsys", "activity", "activities").split("topResumedActivity")[-1][:200]:
            adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
            time.sleep(15)


def living():
    """The living tasbih, guided muraqaba and sounds. A software GPU is very slow here, so everything waits long."""
    def at(x, y, wait):
        xy(x / 1080, y / 2400, wait)

    def places(name):
        say(name, [(t or d, b) for t, d, b in nodes()][:40])

    def music():
        a = adb("shell", "dumpsys", "audio")
        say("sound", re.findall(r"AudioPlaybackConfiguration[^\n]*state:started[^\n]*", a)[-3:])

    def again(x, y):
        adb("shell", "am", "force-stop", PKG)
        adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
        time.sleep(22)
        at(x, y, 8)

    def slide(times):
        for _ in range(times):
            adb("shell", "input", "swipe", "540", "1900", "540", "700", "2500")
            time.sleep(2)

    time.sleep(20)
    at(540, 2225, 8)
    at(540, 723, 12)
    places("living")
    music()
    for _ in range(6):
        at(540, 1700, 1.2)
    time.sleep(4)
    places("after 6 beads")
    at(540, 400, 8)
    slide(3)
    places("sheet, lower part")

    again(540, 2225)
    at(810, 420, 8)
    places("guides")
    if tap("Ҳузури дил", 14):
        places("guide")
        music()

    # a pack and a video of the phone become sounds of the user
    import json
    import zipfile
    A = "app/src/main/assets"
    with zipfile.ZipFile(f"{OUT}/pack.zip", "w") as z:
        z.writestr("list.json", json.dumps([{"file": "shab.ogg", "title": "Sanjish 1", "hint": "pack"}]))
        z.write(f"{A}/music/bahr.ogg", "shab.ogg")
        z.write(f"{A}/sfx/wood_1.ogg", "tick_shab_1.ogg")
    adb("push", f"{OUT}/pack.zip", "/sdcard/Download/pack.zip")
    r = subprocess.run("which ffmpeg || (sudo apt-get install -y ffmpeg >/dev/null 2>&1); ffmpeg -v error -y -f lavfi -i testsrc=s=320x240:d=9 -f lavfi -i sine=300:d=9 "
                       f"-c:v mpeg4 -c:a aac {OUT}/navor.mp4", shell=True, capture_output=True, text=True)
    say("video", r.returncode, r.stderr[-200:], adb("push", f"{OUT}/navor.mp4", "/sdcard/Download/navor.mp4").strip()[-80:])
    adb("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file:///sdcard/Download/navor.mp4")

    again(972, 2225)
    slide(7)
    places("menu")
    if tap("Садоҳо", 8):
        for name in ("pack.zip", "navor.mp4"):
            tap("Садои худам", 8)
            seen = [t or d for t, d, _ in nodes()]
            say("picker", seen[:40])
            if name not in seen:
                tap("Show roots", 4)
                tap("Downloads", 6, last=True)
            tap(name, 10)
            places("sounds after " + name)
            music()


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


def fresh():
    """Stories with their recordings, the garden, «Муршид ва сабақ», and a finished lesson that must not open the next one."""
    def texts():
        return [t or d for t, d, _ in nodes()]

    def find(text, most=16):
        for _ in range(most):
            if any(text in (t, d) and b[3] < 0.9 * H for t, d, b in nodes()) and tap(text, 6):
                return True
            adb("shell", "input", "swipe", str(W // 2), str(int(H * 0.8)), str(W // 2), str(int(H * 0.3)), "1500")
            time.sleep(2.5)
        say("NOT FOUND after scrolling", text, texts()[:40])
        return False

    def sound(what):
        a = adb("shell", "dumpsys", "audio")
        say(what, re.findall(r"AudioPlaybackConfiguration[^\n]*state:started[^\n]*", a)[-3:])

    def home():
        adb("shell", "am", "force-stop", PKG)
        adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
        time.sleep(18)

    def rows():
        adb("root")
        time.sleep(3)
        d = f"/data/data/{PKG}/databases"
        names = [n for n in adb("shell", "ls", d).split() if n.endswith(".db")]
        for n in names:
            say("lessons", adb("shell", "sqlite3", f"{d}/{n}", "'select * from lesson_progress'").strip()[:600])

    time.sleep(15)
    home()
    if find("Қиссаҳо бо овоз"):
        say("stories", texts()[:16])
        tap("Қиссаи рӯз", 8)
        say("story", texts()[:30])
        if tap("Гӯш кардан", 9):
            sound("voice tj")
            say("player tj", texts()[-16:])
        if tap("Русский", 9):
            sound("voice ru")
            say("player ru", texts()[:30])
        tap("Най дар замина", 5)
        sound("voice and ney")
        tap("Таваққуф", 4)
        sound("paused")
    home()
    if find("Муршид ва сабақ"):
        say("murshid", texts()[:30])
        if tap("Аз муршид гирифтам", 3) and tap("Бале, гирифтам", 4):
            say("lesson given", texts()[:30])
        rows()

    def sql(q):
        d = f"/data/data/{PKG}/databases"
        n = [n for n in adb("shell", "ls", d).split() if n.endswith(".db")][0]
        return adb("shell", "sqlite3", f"{d}/{n}", f'"{q}"').strip()

    # as on the phone of a murid who had finished 25 lessons and found the 26th open
    adb("shell", "am", "force-stop", PKG)
    say("sql", sql("delete from lesson_progress;"),
        sql("with recursive n(i) as (select 1 union all select i+1 from n where i<25) insert into lesson_progress(tariqa,lessonNumber,count,completed,unlocked,updatedAt) select 'NAQSHBANDI',i,100000000,1,1,1000*i from n;"),
        sql("insert into lesson_progress(tariqa,lessonNumber,count,completed,unlocked,updatedAt) values('NAQSHBANDI',26,0,0,1,25000);"))
    adb("shell", "rm", f"/data/data/{PKG}/shared_prefs/suluk_murshid.xml")
    home()
    say("26 after the update:", sql("select * from lesson_progress where lessonNumber>24;"), texts()[:24])
    # the 26th is given, its last zikr is counted: the 27th must stay closed
    adb("shell", "am", "force-stop", PKG)
    sql("update lesson_progress set unlocked=1, count=99999999 where lessonNumber=26;")
    home()
    if find("Муршид ва сабақ") and tap("Идомаи зикр", 8):
        xy(0.5, 0.45, 4)
        say("after the last bead", texts()[:30])
        say("rows:", sql("select * from lesson_progress where lessonNumber>24;"))

    home()
    if find("Боғи зикр"):
        say("garden", texts()[:30])
        if tap("Ба тасбеҳ", 10):
            say("living", texts()[:30])
            for k in range(6):
                tap("Аниматсияи дигар", 2)
                for _ in range(3):
                    xy(0.5, 0.72, 0.8)
                say("effect", k, texts()[:12])



def voice():
    """The Tajik recordings: a story, an article and a hadith."""
    def texts():
        return [(t or d)[:90] for t, d, _ in nodes()]

    def find(text, most=16):
        for _ in range(most):
            if any(text in (t, d) and b[3] < 0.9 * H for t, d, b in nodes()) and tap(text, 6):
                return True
            adb("shell", "input", "swipe", str(W // 2), str(int(H * 0.8)), str(W // 2), str(int(H * 0.3)), "1500")
            time.sleep(2.5)
        say("NOT FOUND", text, texts()[:30])
        return False

    def sound(what):
        a = adb("shell", "dumpsys", "audio")
        say(what, len(re.findall(r"AudioPlaybackConfiguration[^\n]*state:started[^\n]*SPEECH", a)), "voices sound")

    def home():
        adb("shell", "am", "force-stop", PKG)
        adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
        time.sleep(18)

    time.sleep(15)
    home()
    if find("Қиссаҳо бо овоз") and tap("Қиссаи рӯз", 8) and tap("Гӯш кардан", 9):
        sound("story")
        say(texts()[-10:])
    home()
    if find("Роҳи наздикӣ") and tap("Гӯш кардан (тоҷикӣ)", 9):
        sound("article")
        say(texts()[:8])
        tap("Таваққуф", 3)
        sound("article, paused")
        say(texts()[:8])
        tap("Идома", 4)
        sound("article, going on")
        adb("shell", "input", "keyevent", "4")
        time.sleep(4)
        sound("after going back")
    home()
    if find("Ҳадисҳо"):
        say(texts()[:20])
        if find("Чиҳил ҳадиси Имом Нававӣ", 3):
            say(texts()[:10])
            xy(0.5, 0.45, 6)
            if find("Гӯш кардан (тоҷикӣ)", 4):
                sound("hadith")
            say(texts()[:14])


def gate():
    """Only the tasbih at first; 21 touches of the star and the ID of the phone open the rest."""
    def texts():
        return [(t or d)[:70] for t, d, _ in nodes()]

    def start():
        adb("shell", "am", "force-stop", PKG)
        adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
        time.sleep(18)

    time.sleep(12)
    say("label", re.findall(r"application-label[^\n]*", adb("shell", "dumpsys", "package", PKG))[:2])
    say("first start", texts())
    xy(0.5, 0.72, 2)
    say("a bead", texts()[:3])
    star(20)
    say("after 20 touches", texts()[:6])
    time.sleep(6)
    star(21)
    say("after 21 touches", texts())
    for _ in range(3):
        xy(0.07, 0.06, 1)
    say("more touches do not close it", texts()[:3])
    shot("gate")
    say("wrong ID", register(wrong=True), texts())
    tap("Бекор", 3)
    start()
    say("still closed", texts()[:5])
    star(21)
    say("right ID with the key of the keyboard", register(enter=True), texts()[:12])
    start()
    say("next start", texts()[:12])
    for y in (0.905, 0.93):  # «Дигар» in the lower panel; the living home page has no list of its texts
        xy(0.9, y, 8)
        if any("Танзимот" in (t, d) for t, d, _ in nodes()):
            break
    say("more page", texts()[:6])
    for _ in range(4):
        if tap("Танзимот", 6):
            break
        swipe(0.35, 0.75, 2)
    for n in range(45):
        seen = nodes()
        if any(t.startswith("Пинҳон кардани") and b[3] < 0.95 * H for t, _, b in seen):
            break
        say("scroll", n, [(t or d)[:24] for t, d, _ in seen][2:4], [(t or d)[:24] for t, d, _ in seen][-1:])
        adb("shell", "input", "swipe", str(W // 2), str(int(H * 0.8)), str(W // 2), str(int(H * 0.25)), "1200")
        time.sleep(1.5)
    tap("Пинҳон кардани «Сулуки Ирфонӣ»", 4)
    say("ask", texts())
    tap("Пинҳон", 8)
    say("hidden again", texts()[:8])
    start()
    say("start after hiding", texts()[:8])
    star(21)
    say("right ID with the button", register(), texts()[:12])


if WHAT == "gate":
    gate()
if WHAT == "voice":
    voice()
if WHAT == "new":
    fresh()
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
