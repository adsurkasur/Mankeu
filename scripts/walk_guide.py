"""Walks through the installed app as a first-time owner, on the real screens, for the guide outside the app:
a video (docs/panduan/sehari_memakai_mankeu.mp4) and pictures of the forms (docs/panduan/gambar/*.webp).

    python -I scripts/walk_guide.py emulator-5560

ERASES the app's data on that device, so it only accepts an emulator. Needs ffmpeg and Pillow. Every step
looks its button up by the words on the screen and stops when they are gone, so a changed screen fails here
instead of leaving an old picture behind. The figures it checks at the end are worked out by hand below.
"""
import html
import os
import re
import subprocess
import sys
import textwrap
import time

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "docs", "guide"))
from build_panduan import VIDEO, VIDEO_STEPS  # noqa: E402

SHOTS = os.path.join(ROOT, "app", "build", "guide-shots")
GUIDE = os.path.join(ROOT, "docs", "panduan")
DEVICE = sys.argv[1]
assert DEVICE.startswith("emulator-"), "only an emulator: this erases the app's data"
ADB = [os.path.join(os.environ["ANDROID_HOME"], "platform-tools", "adb"), "-s", DEVICE]


def sh(*args):
    return subprocess.run(ADB + ["shell", *args], capture_output=True).stdout.decode("utf8", "replace")


def nodes():
    """(text, description, class, bounds) of everything on screen."""
    for _ in range(5):
        sh("uiautomator", "dump", "/sdcard/u.xml")
        xml = sh("cat", "/sdcard/u.xml")
        if "<node" in xml:
            break
        time.sleep(0.5)
    found = []
    for node in re.findall(r"<node [^>]*>", xml):
        def get(key):
            m = re.search(rf' {key}="([^"]*)"', node)
            return html.unescape(m[1]) if m else ""
        found.append((get("text"), get("content-desc"), get("class"), list(map(int, re.findall(r"\d+", get("bounds"))))))
    return found


def press(box):
    sh("input", "tap", str((box[0] + box[2]) // 2), str((box[1] + box[3]) // 2))
    time.sleep(1.2)  # a list or sheet that opens while the keyboard closes is still moving before that


def reveal():
    """Hides the keyboard, which covers the lower half; without one, scrolls down."""
    if "mInputShown=true" in sh("dumpsys", "input_method"):
        sh("input", "keyevent", "111")
    else:
        sh("input", "swipe", "540", "1200", "540", "600", "300")
    time.sleep(0.6)


def tap(words, last=False):
    for turn in range(7):
        seen = nodes()
        hits = [n for n in seen if words in (n[0], n[1])] or [n for n in seen if n[0].startswith(words) or n[1].startswith(words)]
        if hits:
            return press(hits[-1 if last else 0][3])
        if turn:
            reveal()  # not on the first miss: a list that is just opening would be swiped away
        else:
            time.sleep(0.6)
    raise SystemExit(f'"{words}" is not on the screen: ' + " | ".join(n[0] or f"[{n[1]}]" for n in seen if n[0] or n[1]))


def field(label, value):
    """Types into the field whose label is on it or just above it."""
    for _ in range(6):
        seen = nodes()
        boxes = [n for n in seen if "EditText" in n[2]]
        at = [n for n in seen if n[0].startswith(label)]
        if at and boxes:
            break
        reveal()
    else:
        raise SystemExit(f'no field "{label}": ' + " | ".join(n[0] for n in seen if n[0]))
    y = at[0][3][1]
    press(min(boxes, key=lambda n: (abs(n[3][1] - y) + abs(n[3][3] - y)))[3])
    sh("input", "text", value.replace(" ", "%s"))
    time.sleep(0.5)


def shot(name):
    png = os.path.join(SHOTS, name + ".png")
    with open(png, "wb") as f:
        f.write(subprocess.run(ADB + ["exec-out", "screencap", "-p"], capture_output=True).stdout)
    image = Image.open(png).convert("RGB")
    image.resize((540, image.height * 540 // image.width)).save(os.path.join(GUIDE, "gambar", name + ".webp"), quality=82)


def back():
    sh("input", "keyevent", "4")
    time.sleep(0.7)


def expect(*words):
    seen = " | ".join(n[0] for n in nodes())
    for word in words:
        assert word in seen, f'"{word}" is not on the screen: {seen}'


CLIPS = os.path.join(SHOTS, "klip")
WIDTH, HEIGHT, CAPTION = 480, 1066, 150


def clip(number, action):
    """Records one step; the screen stands still while this script looks for a button, so still parts are shortened."""
    recorder = subprocess.Popen(ADB + ["shell", "screenrecord", "--bit-rate", "6000000", "/sdcard/klip.mp4"])
    time.sleep(1)
    action()
    time.sleep(2.5)
    sh("pkill", "-INT", "screenrecord")
    recorder.wait()
    time.sleep(0.5)
    raw = os.path.join(CLIPS, "raw.mp4")
    subprocess.run(ADB + ["pull", "/sdcard/klip.mp4", raw], check=True, capture_output=True)
    caption(number, VIDEO_STEPS[number])
    subprocess.run([
        "ffmpeg", "-y", "-loglevel", "error", "-i", raw, "-i", os.path.join(CLIPS, "teks.png"), "-filter_complex",
        # At most 5 repeated frames in a row are dropped, so a still screen runs six times as fast; the end stays for reading.
        f"[0:v]fps=30,scale={WIDTH}:{HEIGHT},mpdecimate=max=5,setpts=N/30/TB,tpad=stop_mode=clone:stop_duration=2,pad={WIDTH}:{HEIGHT + CAPTION}:0:{CAPTION}[v];[v][1:v]overlay=0:0",
        "-r", "30", "-c:v", "libx264", "-crf", "27", "-preset", "slow", "-pix_fmt", "yuv420p", os.path.join(CLIPS, f"{number}.mp4"),
    ], check=True)


def caption(number, words):
    image = Image.new("RGB", (WIDTH, CAPTION), "#12305c")
    draw = ImageDraw.Draw(image)
    font = ImageFont.truetype("arialbd.ttf", 24)
    lines = textwrap.wrap(f"{number + 1}. {words}", 37)
    assert len(lines) <= 4, words
    draw.multiline_text((18, (CAPTION - 32 * len(lines)) // 2), "\n".join(lines), font=font, fill="white", spacing=8)
    image.save(os.path.join(CLIPS, "teks.png"))


def record(kind):
    tap("Catatan")
    tap("Catat", last=True)
    tap(kind)


def own_money():
    record("Modal & ambil pribadi")
    tap("Tambah modal sendiri")
    field("Jumlah uang", "500000")
    shot("modal")
    tap("Simpan", last=True)


def product():
    tap("Produk")
    tap("Tambah produk")
    field("Nama produk", "Air Botol")
    tap("Dibuat sendiri")
    tap("Dibeli untuk dijual")
    expect("Dibeli untuk dijual")
    tap("bungkus")
    tap("botol")
    field("Harga jual", "5000")
    shot("barang")
    tap("Simpan", last=True)


def purchase():
    tap("Beranda")
    tap("Belanja")
    tap("Air Botol")
    field("Jumlah", "40")
    field("Total", "120000")
    shot("belanja")
    tap("Simpan", last=True)


def sell(quantity):
    tap("Air Botol")
    field("Jumlah", quantity)
    tap("Simpan", last=True)


def paid_sale():
    tap("Beranda")
    tap("Jual")
    sell("20")
    shot("nota")
    tap("Simpan", last=True)


def unpaid_sale():
    tap("Beranda")
    tap("Jual")
    sell("10")
    tap("Belum dibayar")
    tap("Cari / tambah")
    field("Cari", "Bu Siti")
    tap("Tambah", last=True)
    tap("Simpan", last=True)


def electricity():
    record("Uang keluar lain")
    field("Jumlah uang", "20000")
    tap("Listrik, Air & Internet")
    tap("Simpan", last=True)


def home():
    tap("Beranda")
    expect("Rp40.000", "Rp460.000", "Bu Siti")
    shot("beranda")


def report():
    tap("Laporan")
    expect("Untung", "Rp40.000")
    sh("input", "swipe", "540", "1700", "540", "700", "900")
    time.sleep(1)


def count():
    tap("Beranda")
    tap("Uang di tangan")
    field("Uang yang ada", "440000")
    expect("Kurang Rp20.000")
    shot("cocokkan")
    tap("Diambil untuk pribadi")
    tap("Simpan", last=True)
    tap("Beranda")
    expect("Rp40.000", "Rp440.000")


def main():
    os.makedirs(CLIPS, exist_ok=True)
    sh("pm", "clear", "com.mankeu")
    sh("am", "start", "-n", "com.mankeu/.MainActivity")
    time.sleep(6)
    tap("Tambah Usaha")
    field("Nama usaha", "Warung Bu Ani")
    tap("Simpan", last=True)
    time.sleep(2)
    steps = [own_money, product, purchase, paid_sale, unpaid_sale, electricity, home, report, count]
    assert len(steps) == len(VIDEO_STEPS)
    for number, action in enumerate(steps):
        clip(number, action)
        print(f"{number + 1}/{len(steps)} {VIDEO_STEPS[number]}", flush=True)
    with open(os.path.join(CLIPS, "daftar.txt"), "w") as f:
        f.writelines(f"file '{n}.mp4'\n" for n in range(len(steps)))
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "concat", "-i", os.path.join(CLIPS, "daftar.txt"),
                    "-c", "copy", "-movflags", "+faststart", os.path.join(GUIDE, VIDEO)], check=True)


if __name__ == "__main__":
    main()
