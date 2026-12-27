"""Play Store phone screenshots from the running app, so the listing always shows the app as it is.
Run after scripts/capture_help_screenshots.ps1 and scripts/walk_guide.py, which leave full-size
pictures in app/build/guide-shots:

    py -I scripts/make_store_screenshots.py

Play accepts a long side of at most twice the short side; the captures are 9:20, so each is cut to
1:2 from the top (header and main content) and saved as PNG in docs/assets/store/.
"""
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SOURCE = os.path.join(ROOT, "app", "build", "guide-shots")
TARGET = os.path.join(ROOT, "docs", "assets", "store")
SHOTS = [
    ("help_hero_summary.png", "screenshot-01-beranda.png"),
    ("help_reports_profit.png", "screenshot-02-laporan.png"),
    ("nota.png", "screenshot-03-nota.png"),
    ("help_stock_list.png", "screenshot-04-produk.png"),
    ("pelajaran.png", "screenshot-05-pahami-usahamu.png"),
    ("help_entry_history.png", "screenshot-06-catatan.png"),
    ("help_plan_feasibility_plan.png", "screenshot-07-rencana.png"),
    ("help_settings_sync.png", "screenshot-08-beberapa-hp.png"),
]

os.makedirs(TARGET, exist_ok=True)
for name in os.listdir(TARGET):
    if name.startswith("screenshot-") and name.endswith(".png"):
        os.remove(os.path.join(TARGET, name))
for source, target in SHOTS:
    image = Image.open(os.path.join(SOURCE, source)).convert("RGB")
    width, height = image.size
    cropped = image.crop((0, 0, width, min(height, width * 2))).resize((720, 1440))
    assert max(cropped.size) <= 2 * min(cropped.size), (source, cropped.size)
    cropped.save(os.path.join(TARGET, target), optimize=True)
    print(f"{target:42} {cropped.size[0]}x{cropped.size[1]}")
sys.exit(0)
