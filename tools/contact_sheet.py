#!/usr/bin/env python3
"""Tile decoded textures into one sheet so a whole category can be eyeballed.

Usage: contact_sheet.py <out.png> <label_prefix> <file.png ...>
"""
import os
import sys

from PIL import Image, ImageDraw

THUMB = 96
COLS = 10
LABEL = 12


def main():
    out_path, files = sys.argv[1], [a for a in sys.argv[2:] if a]
    if not files:
        print("nothing to tile")
        return 1

    rows = (len(files) + COLS - 1) // COLS
    sheet = Image.new("RGB", (COLS * THUMB, rows * (THUMB + LABEL)), (24, 24, 24))
    draw = ImageDraw.Draw(sheet)

    for i, path in enumerate(files):
        img = Image.open(path).convert("RGB").resize((THUMB, THUMB))
        x = (i % COLS) * THUMB
        y = (i // COLS) * (THUMB + LABEL)
        sheet.paste(img, (x, y))
        draw.text((x + 2, y + THUMB), os.path.basename(path)[:-4], fill=(200, 200, 200))

    sheet.save(out_path)
    print("wrote %s (%d tiles)" % (out_path, len(files)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
