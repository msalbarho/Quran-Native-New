"""Validate the final A72 matrix and compose labelled contact sheets from original captures."""
from pathlib import Path
import json
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from PIL import Image, ImageDraw

base = Path(sys.argv[1])
source = base / "themes"
out = base / "final2"
raw = out / "themes"
raw.mkdir(parents=True, exist_ok=True)
palettes = ["White", "Manuscript", "Sky", "Olive", "Lilac", "Rose", "Turquoise", "Amber"]
results = []
for index, palette in enumerate(palettes, 1):
    titles = {}
    for screen in "hl":
        for mode in "dn":
            name = f"{screen}{index}_{mode}"
            root = ET.parse(source / f"{name}.xml").getroot()
            nodes = list(root.iter("node"))
            labels = [n.get("text", "") or n.get("content-desc", "") for n in nodes]
            expected = "القرآن الكريم" if screen == "h" else "الاستماع إلى القرآن"
            assert expected in labels, (name, "wrong screen")
            toggle = "التبديل إلى الوضع الليلي" if mode == "d" else "التبديل إلى الوضع النهاري"
            assert toggle in labels, (name, "wrong mode")
            with Image.open(source / f"{name}.png") as im:
                assert im.size == (1080, 2400), (name, im.size)
                im.verify()
            if screen == "l":
                candidates = []
                for node in nodes:
                    b = list(map(int, re.findall(r"\d+", node.get("bounds", ""))))
                    if node.get("content-desc") and len(b) == 4 and 300 < b[1] < 700:
                        candidates.append((node.get("content-desc"), b))
                assert len(candidates) == 1, (name, candidates)
                titles[mode] = candidates[0]
            else:
                # All four quick actions are fully above the bottom navigation, not scrolled away.
                for label in ["الاستماع", "التدريب والحفظ", "المواضع المحفوظة", "بحث في المصحف"]:
                    matches = [n for n in nodes if n.get("text") == label]
                    assert matches, (name, label)
                    assert any(int(re.findall(r"\d+", n.get("bounds"))[3]) <= 2160 for n in matches), (name, label, "clipped")
            for ext in ("png", "xml"):
                shutil.copyfile(source / f"{name}.{ext}", raw / f"{name}.{ext}")
    assert titles["d"] == titles["n"], (palette, "title moved", titles)
    results.append({"palette": palette, "listening_title_day_night": titles["d"], "home_actions_visible": True})

for screen, suffix in [("h", "home"), ("l", "listening")]:
    cell_w, cell_h = 360, 830
    sheet = Image.new("RGB", (cell_w * 4, cell_h * 4), "#f4f0e8")
    draw = ImageDraw.Draw(sheet)
    for i in range(16):
        palette_index, mode_index = divmod(i, 2)
        name = f"{screen}{palette_index + 1}_{'dn'[mode_index]}"
        x, y = (i % 4) * cell_w, (i // 4) * cell_h
        draw.text((x + 10, y + 8), f"{palettes[palette_index]} / {'day' if mode_index == 0 else 'night'}", fill="#30240e")
        with Image.open(raw / f"{name}.png") as im:
            sheet.paste(im.convert("RGB").resize((360, 800)), (x, y + 30))
    sheet.save(out / f"themes_{suffix}.png")
(out / "theme_audit.json").write_text(json.dumps({"captures": 32, "palettes": results}, ensure_ascii=False, indent=2), encoding="utf-8")
print("Validated 32 captures, eight identical day/night title bounds, and visible Home actions. Contact sheets written.")
