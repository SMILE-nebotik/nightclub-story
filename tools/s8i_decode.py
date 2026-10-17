#!/usr/bin/env python3
"""Decode Storm8 .s8i textures to PNG.

The engine's own loader (PixelBuffer.readS8i16FromFileStream in the
decompiled game) is the reference: a 32-byte little-endian header followed
by 16-bit pixels, big-endian on disk, then an alpha bitmask we ignore.

Header layout
    0   uint32  file format tag (always 1)
    4   uint32  uncompressed size: w*h*3 for RGB, w*h*4 for RGBA
    8   uint32  GL pixel format: 0x1907 = RGB (565), 0x1908 = RGBA (4444)
    12  uint32  bits per pixel of the *uncompressed* data (24 or 32)
    16  uint32  unused
    20  uint32  unused
    24  float32 width
    28  float32 height

Usage:
    s8i_decode.py <out_dir> <file.s8i> [more.s8i ...]
"""
import os
import struct
import sys

from PIL import Image

GL_RGB = 0x1907
GL_RGBA = 0x1908
HEADER_SIZE = 32


def decode(path):
    with open(path, "rb") as fh:
        blob = fh.read()
    if len(blob) < HEADER_SIZE:
        raise ValueError("too small to hold a header")

    _tag, _size, gl_format, _bpp, _a, _b = struct.unpack_from("<6I", blob, 0)
    width, height = struct.unpack_from("<2f", blob, 24)
    width, height = int(width), int(height)
    if width <= 0 or height <= 0:
        raise ValueError("bad dimensions %dx%d" % (width, height))

    count = width * height
    need = count * 2
    if len(blob) < HEADER_SIZE + need:
        raise ValueError("truncated pixel data")
    # shorts are little-endian on disk (verified against in-game colours)
    pixels = struct.unpack_from("<%dH" % count, blob, HEADER_SIZE)

    out = Image.new("RGBA", (width, height))
    data = []
    if gl_format == GL_RGBA:
        for p in pixels:                      # RGBA4444
            r = (p >> 12) & 0xF
            g = (p >> 8) & 0xF
            b = (p >> 4) & 0xF
            a = p & 0xF
            data.append((r * 17, g * 17, b * 17, a * 17))
    else:
        for p in pixels:                      # RGB565
            r = (p >> 11) & 0x1F
            g = (p >> 5) & 0x3F
            b = p & 0x1F
            data.append((r * 255 // 31, g * 255 // 63, b * 255 // 31, 255))
    out.putdata(data)
    return out


def main():
    if len(sys.argv) < 3:
        print(__doc__.strip())
        return 1
    out_dir = sys.argv[1]
    os.makedirs(out_dir, exist_ok=True)

    ok = failed = 0
    for path in sys.argv[2:]:
        name = os.path.splitext(os.path.basename(path))[0]
        try:
            decode(path).save(os.path.join(out_dir, name + ".png"))
            ok += 1
        except Exception as exc:
            print("  skip %s: %s" % (name, exc))
            failed += 1
    print("decoded %d, skipped %d -> %s" % (ok, failed, out_dir))
    return 0


if __name__ == "__main__":
    sys.exit(main())
