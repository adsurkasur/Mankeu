"""Builds the guides outside the app from the same text as the in-app help.

`python -I docs/guide/build_panduan.py` from the repo root writes `docs/panduan/index.html` (interactive) and
`docs/panduan/PANDUAN_PENGGUNAAN_MANKEU.md` (to read or print), and copies the help screenshots beside them.
Text lives in `help_strings.py`, the article order and the stall's numbers in the app's Kotlin files, so the
three can not drift apart. The script stops when the app changed in a way this page does not know.
"""
import html
import json
import os
import re
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from help_strings import S  # noqa: E402

ROOT = os.path.join(HERE, "..", "..")
APP = os.path.join(ROOT, "app", "src", "main")
OUT = os.path.join(ROOT, "docs", "panduan")
VIDEO = "sehari_memakai_mankeu.mp4"
SKIP_GROUPS = {"LEARN"}  # these are the page's own lessons
# These tasks happen on a form; scripts/walk_guide.py takes its picture, the app shows the page before it.
FORMS = {"record_income": "nota", "record_expense": "belanja", "record_capital": "modal", "record_count": "cocokkan"}
# The video's captions, in order; scripts/walk_guide.py records one clip for each.
VIDEO_STEPS = [
    "Uang awal di laci Rp500.000. Ini modal, bukan untung.",
    "Tambah barang yang dijual: Air Botol, harga Rp5.000.",
    "Belanja 40 botol, Rp3.000 sebotol. Uang berubah jadi stok, belum jadi biaya.",
    "Jual 20 botol, dibayar lunas.",
    "Jual 10 botol lagi, Bu Siti bayar nanti. Untungnya sudah ada, uangnya belum.",
    "Bayar listrik Rp20.000. Ini baru biaya.",
    "Beranda: untung Rp40.000, padahal uang di laci berkurang. Dua-duanya benar.",
    "Laporan menjelaskan kenapa keduanya berbeda.",
    "Hitung uang di laci. Kurang Rp20.000? Catat, ternyata diambil untuk pribadi.",
]


def read(*parts):
    with open(os.path.join(*parts), encoding="utf-8") as f:
        return f.read()


def text(key):
    return S[key][0]


def articles():
    code = read(APP, "java", "com", "mankeu", "presentation", "guide", "Guides.kt")
    places = {}
    for name, place, rest in re.findall(r"private val (AT_\w+) = ShowSpec\(ShowPlace\.(\w+)(.*)\)", code):
        places[name] = "help_" + place.lower() + ("_plan" if "Overlay.PLAN" in rest else "")
    found = re.findall(r"HelpGroup\.(\w+), R\.string\.help_(\w+)_title, .*?, (AT_\w+)\)", code)
    assert len(found) == code.count("HelpGroup.") - code.count("[HelpGroup."), "an article was not read"
    return [(group, key, FORMS.get(key, places[at])) for group, key, at in found]


def story():
    code = read(APP, "java", "com", "mankeu", "presentation", "guide", "Lessons.kt")
    steps = []
    for args in re.findall(r"StoryStep\(R\.string\.learn_story_\w+, (.*?)\),", code):
        step = dict(money=0, stock=0, owed=0, profit=0, taken=0)
        step.update({k: int(v.replace("_", "")) for k, v in re.findall(r"(\w+) = ([\d_]+)", args)})
        assert step["money"] + step["stock"] + step["owed"] == 100_000 - step["taken"] + step["profit"], step
        steps.append(step)
    assert len(steps) == 7
    for value in ("PLATE_COST = 9_000L", "PLATE_PRICE = 12_000L", "DAY_GOAL = 60_000L", "MONTHLY_COST = 600_000L"):
        assert value in code, value + " changed; change the template too"
    return steps


def steps_html(key, tag):
    return f"<{tag}>" + "".join(f"<li>{html.escape(line)}</li>" for line in text(key).split("\n")) + f"</{tag}>"


def main():
    listed = [a for a in articles() if a[0] not in SKIP_GROUPS]
    groups = list(dict.fromkeys(group for group, _, _ in listed))
    os.makedirs(os.path.join(OUT, "gambar"), exist_ok=True)
    for image in {image for _, _, image in listed} - set(FORMS.values()):
        shutil.copyfile(os.path.join(APP, "res", "drawable-nodpi", image + ".webp"), os.path.join(OUT, "gambar", image + ".webp"))

    web, md = [], []
    for group in groups:
        title = text("help_group_" + group.lower())
        web.append(f'<div class="group"><h3>{html.escape(title)}</h3>')
        md.append(f"\n## {title}\n")
        shown = set()
        for _, key, image in [a for a in listed if a[0] == group]:
            assert os.path.exists(os.path.join(OUT, "gambar", image + ".webp")), image + ": run scripts/walk_guide.py"
            name, body = text(f"help_{key}_title"), text(f"help_{key}_body")
            web.append(f'<details><summary>{html.escape(name)}</summary><div class="how"><div><p>{html.escape(body)}</p>{steps_html(f"help_{key}_steps", "ol")}</div>'
                       f'<img loading="lazy" src="gambar/{image}.webp" alt="Tampilan aplikasi: {html.escape(name)}"></div></details>')
            md.append(f"### {name}\n\n{body}\n\n" + "\n".join(f"{i}. {line}" for i, line in enumerate(text(f"help_{key}_steps").split("\n"), 1)) + "\n")
            if image not in shown:
                md.append(f'<img src="gambar/{image}.webp" width="240" alt="Tampilan aplikasi: {name}">\n')
                shown.add(image)
        web.append("</div>")

    has_video = os.path.exists(os.path.join(OUT, VIDEO))
    video = (f'<section class="band sky" id="video"><h2>Satu hari memakai Mankeu</h2><div class="two"><div><ol>{"".join(f"<li>{line}</li>" for line in VIDEO_STEPS)}</ol></div>'
             f'<video controls playsinline preload="metadata" src="{VIDEO}" aria-label="Rekaman layar Mankeu tanpa suara"></video></div></section>') if has_video else ""
    values = {k.replace("help_learn", "learn") if k.startswith("help_learn_") else k: v[0] for k, v in S.items()}
    page = read(HERE, "panduan_template.html")
    page = page.replace("{{articles}}", "\n".join(web)).replace("{{video}}", video).replace("{{video_nav}}", '<a href="#video">Video</a>' if has_video else "")
    page = page.replace("{{json}}", json.dumps({k: v[0] for k, v in S.items() if k.startswith("learn_")}, ensure_ascii=False).replace("<", "\\u003c")).replace("{{story}}", json.dumps(story()))
    page = re.sub(r"\{\{(learn_\w+_steps)\}\}", lambda m: steps_html("help_" + m[1], "ul"), page)
    page = re.sub(r"\{\{(\w+)\}\}", lambda m: html.escape(values[m[1]]), page)
    with open(os.path.join(OUT, "index.html"), "w", encoding="utf-8", newline="\n") as f:
        f.write(page)

    head = ("# Panduan Mankeu\n\nPanduan ini juga ada di aplikasi (Lainnya, lalu Bantuan) dan sebagai halaman interaktif di "
            "[index.html](index.html), yang isinya bisa dicoba dan digeser.\n\nDibuat otomatis oleh `docs/guide/build_panduan.py`; ubah teksnya di `docs/guide/help_strings.py`.\n")
    learn = [f"\n## {text('help_group_learn')}\n"]
    for _, key, _ in [a for a in articles() if a[0] == "LEARN"]:
        learn.append(f"### {text(f'help_{key}_title')}\n\n{text(f'help_{key}_body')}\n\n" + "\n".join("- " + line for line in text(f"help_{key}_steps").split("\n")) + "\n")
        if key == "learn_profit":
            learn.append("Contohnya, satu hari di warung:\n\n" + "\n".join(f"{i}. {v[0]}" for i, v in enumerate((v for k, v in S.items() if k.startswith("learn_story_")), 1)) + "\n")
    with open(os.path.join(OUT, "PANDUAN_PENGGUNAAN_MANKEU.md"), "w", encoding="utf-8", newline="\n") as f:
        f.write(head + "\n".join(learn + md))
    print(len(listed), "articles,", "video" if has_video else "no video yet")


if __name__ == "__main__":
    main()
