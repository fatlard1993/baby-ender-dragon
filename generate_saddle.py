#!/usr/bin/env python3
"""Writes the saddle a hatchling wears: a texture laid over its model where the dragon skin is.

Pandorical draws an entity overlay with the same model and UVs as the body, so the saddle is painted
where the body cube's faces sit on the dragon's 256x256 skin: the seat on its back, flaps and a girth
strap down each side and under the belly, an iron stirrup at each strap's foot. Every stage's body is
the same cube, so one texture serves them all. The colours are the game's own saddle leather, read
from the client jar; nothing of the game's art is copied.

Usage: python3 generate_saddle.py [path/to/minecraft-client.jar]
"""

import os

from PIL import Image

from generate_icon import HERE, find_jar, texture

OUT = os.path.join(HERE, "src/main/resources/assets/baby-ender-dragon-justfatlard/textures/entity/saddle.png")

# The body cube: 24 wide, 24 high, 64 long, at UV (0, 0). Box UV puts its top face at
# (64..88, 0..64), its bottom at (88..112, 0..64), and its long sides at (0..64, 64..88) and
# (88..152, 64..88). Along the long faces, 32 is the middle of the body.
WIDTH, HIGH, LONG = 24, 24, 64
TOP = (LONG, 0)
BOTTOM = (LONG + WIDTH, 0)
SIDES = [(0, LONG), (LONG + WIDTH, LONG)]

SEAT = (20, 22)  # wide, long
FLAP = 9  # how far down each side the seat's flaps hang
STRAP = 4


def palette(jar):
    saddle = texture(jar, "assets/minecraft/textures/entity/equipment/horse_saddle/saddle.png")
    pixels = saddle.load()
    every = {pixels[x, y] for x in range(saddle.width) for y in range(saddle.height)}
    colours = sorted((p for p in every if p[3] > 0), key=lambda p: sum(p[:3]))
    leather = [p for p in colours if not (p[0] == p[1] == p[2])]
    iron = [p for p in colours if p[0] == p[1] == p[2]]
    return leather, iron


def main():
    leather, iron = palette(find_jar())
    darkest, dark, mid, light, lighter = leather[0], leather[1], leather[2], leather[3], leather[-1]
    out = Image.new("RGBA", (256, 256), (0, 0, 0, 0))

    def fill(x0, y0, x1, y1, colour):
        for x in range(x0, x1):
            for y in range(y0, y1):
                out.putpixel((x, y), colour)

    def rim(x0, y0, x1, y1, colour):
        for x in range(x0, x1):
            out.putpixel((x, y0), colour)
            out.putpixel((x, y1 - 1), colour)
        for y in range(y0, y1):
            out.putpixel((x0, y), colour)
            out.putpixel((x1 - 1, y), colour)

    middle = LONG // 2
    seat_w, seat_l = SEAT
    front, back = middle - seat_l // 2, middle + seat_l // 2

    # The seat, lighter where it is sat on, with the raised cantle and pommel darker at each end.
    x0 = TOP[0] + (WIDTH - seat_w) // 2
    fill(x0, front, x0 + seat_w, back, mid)
    fill(x0 + 3, front + 4, x0 + seat_w - 3, back - 4, light)
    fill(x0 + 6, front + 7, x0 + seat_w - 6, back - 7, lighter)
    fill(x0, front, x0 + seat_w, front + 2, dark)
    fill(x0, back - 2, x0 + seat_w, back, dark)
    rim(x0, front, x0 + seat_w, back, darkest)

    # The girth under the belly.
    fill(BOTTOM[0], middle - STRAP // 2, BOTTOM[0] + WIDTH, middle + STRAP // 2, dark)

    for sx, sy in SIDES:
        # The flaps, the seat's sides hanging over the flanks.
        fill(sx + front, sy, sx + back, sy + FLAP, mid)
        fill(sx + front + 2, sy + 2, sx + back - 2, sy + FLAP - 2, light)
        rim(sx + front, sy, sx + back, sy + FLAP, darkest)
        # The girth strap from the flap to the belly, and a stirrup hanging from it.
        fill(sx + middle - STRAP // 2, sy + FLAP, sx + middle + STRAP // 2, sy + HIGH, dark)
        rim(sx + middle - 3, sy + FLAP + 6, sx + middle + 3, sy + FLAP + 11, iron[-1])
        out.putpixel((sx + middle - 3, sy + FLAP + 10), iron[0])
        out.putpixel((sx + middle + 2, sy + FLAP + 10), iron[0])

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    out.save(OUT)
    print("wrote", os.path.relpath(OUT, HERE))


if __name__ == "__main__":
    main()
