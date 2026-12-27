"""The fonts of get.py, sorted by what they can write."""

from pathlib import Path

from PIL import ImageFont

EMOJI = ImageFont.truetype("work/emoji.ttf", 109)


def _writes(file, letters):
    font = ImageFont.truetype(file, 30)
    empty = bytes(font.getmask("\uffff"))
    return all(font.getmask(x).getbbox() and bytes(font.getmask(x)) != empty for x in letters)


ALL = sorted(str(file) for file in Path("fonts").glob("*.ttf"))
HEBREW = [file for file in ALL if _writes(file, "שם")]
LATIN = [file for file in ALL if _writes(file, "g")]
RUSSIAN = [file for file in ALL if _writes(file, "Дж")]
POSTER = [file for file in LATIN if any(name in file for name in ("Anton", "Oswald", "Bebas"))]


def is_hebrew(text):
    return any("\u0590" <= x <= "\u05ff" for x in text)


def for_text(rng, text, for_check):
    """Some fonts are only for the check, so the check has letters the model never saw."""
    is_russian = any("\u0400" <= x <= "\u04ff" for x in text)
    files = RUSSIAN if is_russian else HEBREW if is_hebrew(text) else LATIN
    kept = [file for file in files if (sum(map(ord, file)) % 7 == 0) == for_check]
    return rng.choice(kept or files)
