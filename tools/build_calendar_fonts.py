"""Build the Android calendar font, including the two legacy greetings (requires fontTools)."""

from pathlib import Path
import argparse

from fontTools.fontBuilder import FontBuilder
from fontTools.misc.roundTools import otRound
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont

ROOT = Path(__file__).resolve().parents[1]
FONT_NAME = "quran_calendar_elgharib.ttf"
GREETINGS = (0xE11F, 0xE120)

def import_greeting(font, cp, upem):
    name = font.getBestCmap()[cp]
    glyph_set = font.getGlyphSet()
    recording = DecomposingRecordingPen(glyph_set)
    glyph_set[name].draw(recording)
    scale = upem / font["head"].unitsPerEm
    pen = TTGlyphPen(None)
    recording.replay(TransformPen(pen, (scale, 0, 0, scale, 0, 0)))
    return pen.glyph(), otRound(font["hmtx"][name][0] * scale)


def build(source_path, greeting_dir, output_dir):
    source = TTFont(source_path)
    original = TTFont(greeting_dir / FONT_NAME)
    upem = source["head"].unitsPerEm
    cmap = source.getBestCmap()
    widths = {name: metrics[0] for name, metrics in source["hmtx"].metrics.items()}
    glyphs = {name: source["glyf"][name] for name in source.getGlyphOrder()}
    for cp in GREETINGS:
        name = f"uni{cp:04X}"
        cmap[cp] = name
        glyphs[name], widths[name] = import_greeting(original, cp, upem)

    source_names = source["name"]
    output_dir.mkdir(parents=True, exist_ok=True)
    metrics = {}
    for name, glyph in glyphs.items():
        glyph.recalcBounds(glyphs)
        metrics[name] = (widths[name], glyph.xMin if glyph.numberOfContours else 0)
    family = "Quran Calendar"
    font = FontBuilder(upem, isTTF=True)
    font.setupGlyphOrder(list(glyphs))
    font.setupCharacterMap(cmap)
    font.setupGlyf(glyphs)
    font.setupHorizontalMetrics(metrics)
    font.setupHorizontalHeader(ascent=800, descent=-200)
    font.setupNameTable({
        "familyName": family, "styleName": "Regular", "fullName": family + " Regular",
        "psName": family.replace(" ", "") + "-Regular",
        "uniqueFontIdentifier": family + " 1.1", "version": "Version 1.1",
        "copyright": source_names.getDebugName(0),
        "licenseDescription": source_names.getDebugName(13),
        "licenseInfoURL": source_names.getDebugName(14),
        "description": "Calendar lettering traced from artwork supplied by the app owner. "
                       "Digits and ornate parentheses from Amiri. Morning and evening "
                       "greetings retained from Ahmed Alaa Elgharib's app fonts (@quranfont).",
    })
    font.setupOS2(sTypoAscender=800, sTypoDescender=-200, usWinAscent=800, usWinDescent=200)
    font.setupPost()
    font.font["head"].created = font.font["head"].modified = source["head"].created
    font.font.recalcTimestamp = False
    font.save(output_dir / FONT_NAME)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, default=ROOT / "public/fonts/QuranCalendar.ttf")
    parser.add_argument("--greeting-dir", type=Path, default=ROOT / "app/src/main/res/font")
    parser.add_argument("--output-dir", type=Path, default=ROOT / "app/src/main/res/font")
    args = parser.parse_args()
    build(args.source, args.greeting_dir, args.output_dir)
