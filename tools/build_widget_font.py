"""Build the widget lettering font, app/src/main/res/font/widget_font.ttf (requires fontTools).

The calendar, greeting and clock lettering was designed by Mahmoud Albarho for the
app's widgets. Most glyphs come from public/fonts/widget_font_source.ttf; the morning
and evening greetings (U+E11F, U+E120) are carried over from the current widget_font.ttf.
Digits and ornate parentheses come from Amiri, so the font as a whole is distributed
under the SIL Open Font License 1.1 (notice in app/src/main/assets/licenses/fonts-OFL.txt).

    python tools/build_widget_font.py
"""

from pathlib import Path
import argparse

from fontTools.fontBuilder import FontBuilder
from fontTools.misc.roundTools import otRound
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parents[1]
FONT_NAME = "widget_font.ttf"
GREETINGS = (0xE11F, 0xE120)

FAMILY = "Quran Widget Font"
VERSION = "2.0"
DESIGNER = "Mahmoud Albarho"
AMIRI_COPYRIGHT = "Copyright 2010-2022 The Amiri Project Authors (https://github.com/aliftype/amiri)."
COPYRIGHT = f"Copyright 2026 {DESIGNER}. Digits and ornate parentheses: {AMIRI_COPYRIGHT}"
DESCRIPTION = (
    f"Calendar, greeting and clock lettering designed by {DESIGNER} for the Quran app widgets. "
    "Digits and ornate parentheses from Amiri."
)
OFL_URL = "https://openfontlicense.org/"


def ofl_text(source):
    """The OFL 1.1 body carried in the source font, under this font's copyright lines."""
    text = source["name"].getDebugName(13) or ""
    marker = "This Font Software is licensed under the SIL Open Font License"
    body = text[text.index(marker):] if marker in text else (
        "This Font Software is licensed under the SIL Open Font License, Version 1.1.\n" + OFL_URL)
    return f"Copyright 2026 {DESIGNER}.\n{AMIRI_COPYRIGHT}\n\n{body}"


def import_glyph(font, cp, upem):
    name = font.getBestCmap()[cp]
    glyph_set = font.getGlyphSet()
    recording = DecomposingRecordingPen(glyph_set)
    glyph_set[name].draw(recording)
    scale = upem / font["head"].unitsPerEm
    pen = TTGlyphPen(None)
    recording.replay(TransformPen(pen, (scale, 0, 0, scale, 0, 0)))
    return pen.glyph(), otRound(font["hmtx"][name][0] * scale)


def build(source_path, greeting_font_path, output_path):
    source = TTFont(source_path)
    greetings = TTFont(greeting_font_path)
    upem = source["head"].unitsPerEm
    cmap = dict(source.getBestCmap())
    widths = {name: metrics[0] for name, metrics in source["hmtx"].metrics.items()}
    glyphs = {name: source["glyf"][name] for name in source.getGlyphOrder()}
    for cp in GREETINGS:
        name = f"uni{cp:04X}"
        cmap[cp] = name
        glyphs[name], widths[name] = import_glyph(greetings, cp, upem)

    metrics = {}
    for name, glyph in glyphs.items():
        glyph.recalcBounds(glyphs)
        metrics[name] = (widths[name], glyph.xMin if glyph.numberOfContours else 0)
    font = FontBuilder(upem, isTTF=True)
    font.setupGlyphOrder(list(glyphs))
    font.setupCharacterMap(cmap)
    font.setupGlyf(glyphs)
    font.setupHorizontalMetrics(metrics)
    font.setupHorizontalHeader(ascent=800, descent=-200)
    font.setupNameTable({
        "copyright": COPYRIGHT,
        "familyName": FAMILY,
        "styleName": "Regular",
        "uniqueFontIdentifier": f"{FAMILY} {VERSION}",
        "fullName": f"{FAMILY} Regular",
        "version": f"Version {VERSION}",
        "psName": FAMILY.replace(" ", "") + "-Regular",
        "manufacturer": DESIGNER,
        "designer": DESIGNER,
        "description": DESCRIPTION,
        "licenseDescription": ofl_text(source),
        "licenseInfoURL": OFL_URL,
    })
    font.setupOS2(sTypoAscender=800, sTypoDescender=-200, usWinAscent=800, usWinDescent=200,
                  achVendID="MALB", fsType=0)
    font.setupPost()
    font.font["head"].fontRevision = float(VERSION)
    font.font["head"].created = font.font["head"].modified = source["head"].created
    font.font.recalcTimestamp = False
    output_path.parent.mkdir(parents=True, exist_ok=True)
    font.save(output_path)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--source", type=Path, default=ROOT / "public/fonts/widget_font_source.ttf")
    parser.add_argument("--greetings", type=Path, default=ROOT / "app/src/main/res/font" / FONT_NAME,
                        help="font that already holds the morning/evening greeting glyphs")
    parser.add_argument("--output", type=Path, default=ROOT / "app/src/main/res/font" / FONT_NAME)
    args = parser.parse_args()
    build(args.source, args.greetings, args.output)
