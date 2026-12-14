"""Trace Mahmoud Albarho's long widget greetings into a small source font (requires Pillow, numpy, fontTools and
potracer: pip install potracer).

Input: tools/art/widget_long_greetings.png, four rows of white lettering on transparency, top to bottom:
السلام عليكم، صباح الخير، طاب نهارك، مساء الخير. Output: public/fonts/widget_long_greetings_source.ttf with
U+E124, U+E121, U+E122, U+E123 in that row order. build_widget_font.py copies these glyphs into widget_font.ttf.

    python tools/trace_long_greetings.py
"""

from pathlib import Path
import argparse

import numpy as np
import potrace
from PIL import Image
from fontTools.fontBuilder import FontBuilder
from fontTools.misc.timeTools import timestampFromString
from fontTools.pens.cu2quPen import Cu2QuPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.ttGlyphPen import TTGlyphPen

ROOT = Path(__file__).resolve().parents[1]
ROW_CODEPOINTS = (0xE124, 0xE121, 0xE122, 0xE123)  # peace, morning, afternoon, evening
UPEM = 1000
UPSCALE = 3
# One scale for all rows: the mean row height maps to the height of the short greeting glyphs (about 775 units).
TARGET_MEAN_HEIGHT = 775.0
CENTER_Y = 292.0  # vertical centre of the short greetings (yMin -115, yMax 700)
SIDE_BEARING = 40


def rows_of(alpha):
    ink = (alpha > 0).any(axis=1)
    rows, start = [], None
    for y, on in enumerate(ink):
        if on and start is None:
            start = y
        elif not on and start is not None:
            rows.append((start, y))
            start = None
    if start is not None:
        rows.append((start, len(ink)))
    return [r for r in rows if r[1] - r[0] > 40]


def trace_row(alpha):
    cols = np.where((alpha > 0).any(axis=0))[0]
    alpha = alpha[:, cols[0]:cols[-1] + 1]
    big = Image.fromarray(alpha).resize((alpha.shape[1] * UPSCALE, alpha.shape[0] * UPSCALE), Image.LANCZOS)
    mask = np.array(big) >= 128
    # potracer traces the pixels that are False (dark), so hand it the background.
    path = potrace.Bitmap(~mask).trace(turdsize=40 * UPSCALE, turnpolicy=potrace.POTRACE_TURNPOLICY_MINORITY,
                                      alphamax=1.0, opticurve=True, opttolerance=0.2)
    return path, mask.shape


def draw(path, pen, scale, height, dy):
    def pt(p):  # image y grows downward
        return (p.x * scale, (height - p.y) * scale + dy)
    for curve in path:
        pen.moveTo(pt(curve.start_point))
        for seg in curve.segments:
            if seg.is_corner:
                pen.lineTo(pt(seg.c))
                pen.lineTo(pt(seg.end_point))
            else:
                pen.curveTo(pt(seg.c1), pt(seg.c2), pt(seg.end_point))
        pen.closePath()


def build(art_path, output_path):
    alpha = np.array(Image.open(art_path).convert("RGBA"))[:, :, 3]
    rows = rows_of(alpha)
    assert len(rows) == 4, rows
    traced = [trace_row(alpha[a:b]) for a, b in rows]
    scale = TARGET_MEAN_HEIGHT / np.mean([shape[0] for _, shape in traced])
    glyphs, metrics, cmap = {".notdef": TTGlyphPen(None).glyph()}, {".notdef": (500, 0)}, {}
    for cp, (path, (h, w)) in zip(ROW_CODEPOINTS, traced):
        name = f"uni{cp:04X}"
        tt = TTGlyphPen(None)
        # potrace returns outer contours clockwise in image space, which is counter-clockwise once y is flipped.
        pen = Cu2QuPen(tt, max_err=0.5, reverse_direction=True)
        dy = CENTER_Y - h * scale / 2
        draw(path, TransformPen(pen, (1, 0, 0, 1, SIDE_BEARING, 0)), scale, h, dy)
        glyph = tt.glyph()
        glyph.recalcBounds(None)
        glyphs[name] = glyph
        metrics[name] = (round(glyph.xMax + SIDE_BEARING), glyph.xMin)
        cmap[cp] = name
    fb = FontBuilder(UPEM, isTTF=True)
    fb.setupGlyphOrder(list(glyphs))
    fb.setupCharacterMap(cmap)
    fb.setupGlyf(glyphs)
    fb.setupHorizontalMetrics(metrics)
    fb.setupHorizontalHeader(ascent=800, descent=-200)
    fb.setupNameTable({"familyName": "Quran Widget Long Greetings Source", "styleName": "Regular",
                       "copyright": "Copyright 2026 Mahmoud Albarho.", "designer": "Mahmoud Albarho",
                       "manufacturer": "Mahmoud Albarho"})
    fb.setupOS2(sTypoAscender=800, sTypoDescender=-200, usWinAscent=800, usWinDescent=200)
    fb.setupPost()
    # Fixed timestamps so re-running the trace reproduces the same file byte for byte.
    fb.font["head"].created = fb.font["head"].modified = timestampFromString("Mon Dec 14 00:00:00 2026")
    fb.font.recalcTimestamp = False
    output_path.parent.mkdir(parents=True, exist_ok=True)
    fb.save(output_path)
    return scale


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--art", type=Path, default=ROOT / "tools/art/widget_long_greetings.png")
    parser.add_argument("--output", type=Path, default=ROOT / "public/fonts/widget_long_greetings_source.ttf")
    args = parser.parse_args()
    print("units per art pixel:", build(args.art, args.output) * UPSCALE)
