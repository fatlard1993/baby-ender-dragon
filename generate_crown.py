#!/usr/bin/env python3
"""Writes the crown of golden dandelions a hatchling wears while one holds it at its stage, and the
saddle and crown together, for one that has both: a creature is drawn with one overlay at a time.

Painted where the head cube's faces sit on the dragon's 256x256 skin, as generate_saddle.py paints the
body's: a ring of blossoms round the top of the head, hanging a little down every side, above the eyes.
Every stage and every breed has that head, so one texture serves them all. The colours are the game's
own golden dandelion and dandelion stem, read from the client jar; nothing of the game's art is copied.

Usage: python3 generate_crown.py (after generate_saddle.py)
"""

import os

from PIL import Image

from generate_icon import find_jar, texture
from generate_saddle import OUT as SADDLE

CROWN = os.path.join(os.path.dirname(SADDLE), "crown.png")
BOTH = os.path.join(os.path.dirname(SADDLE), "saddle_and_crown.png")

# The head cube: 16 on every edge, at UV (112, 30). Its top face is at (128..144, 30..46), and its four
# sides run along (112..176, 46..62).
SIZE = 16
TOP = (128, 30)
SIDES = [(112 + SIZE * i, 46) for i in range(4)]

# One edge of the ring, rows from the head's rim down its side and, seen from above, from the rim in. A
# vine with blossoms at uneven steps along it, and a leaf or two loose: at even ones it reads as a ribbon.
HANG = [".PLP..DLs.g.PLPg",
        "gLHLgdPHPdgdLHLd",
        ".sPs.g.s.g..sPsg"]
OVER = ["dgdPLPgdgPLsgdgd",
        "...LHLdg.LHPd...",
        "...sPs.d.sPs...."]


def colours(jar):
    flower = texture(jar, "assets/minecraft/textures/block/golden_dandelion.png")
    gold = sorted({p for p in (flower.getpixel((x, y)) for x in range(flower.width) for y in range(flower.height)) if p[3] > 0},
                  key=lambda p: sum(p[:3]))
    plain = texture(jar, "assets/minecraft/textures/block/dandelion.png")
    green = sorted({p for p in (plain.getpixel((x, y)) for x in range(plain.width) for y in range(plain.height))
                    if p[3] > 0 and p[1] > p[0] and p[1] > p[2]}, key=lambda p: sum(p[:3]))
    return {"H": gold[-1], "L": gold[-3], "P": gold[-4], "s": gold[-5], "D": gold[-5], "g": green[len(green) * 2 // 3], "d": green[len(green) // 3]}


def main():
    ink = colours(find_jar())
    crown = Image.new("RGBA", (256, 256), (0, 0, 0, 0))

    for left, top in SIDES:
        for row, line in enumerate(HANG):
            for x in range(SIZE):
                if line[x] != ".":
                    crown.putpixel((left + x, top + row), ink[line[x]])
    for row, line in enumerate(OVER):
        for x in range(row, SIZE - row):
            if line[x] == ".":
                continue
            c = ink[line[x]]
            for px, py in ((x, row), (x, SIZE - 1 - row), (row, x), (SIZE - 1 - row, x)):
                crown.putpixel((TOP[0] + px, TOP[1] + py), c)

    crown.save(CROWN)
    both = Image.open(SADDLE).convert("RGBA")
    both.alpha_composite(crown)
    both.save(BOTH)
    print("wrote crown.png and saddle_and_crown.png")


if __name__ == "__main__":
    main()
