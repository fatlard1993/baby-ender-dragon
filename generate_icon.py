#!/usr/bin/env python3
"""Generate Baby Ender Dragon's mod menu icon: the dragon egg warming in lava, wisps of the End
rising off it.

The egg is the vanilla block's model seen from the front, its stepped boxes cut from the vanilla
dragon egg texture where the model puts them; the lava is the first frame of vanilla still lava.
The wisps sit at fixed spots, so re-running produces identical bytes.

Usage: python3 generate_icon.py [path/to/minecraft-client.jar]
"""

import glob
import io
import os
import sys
import zipfile

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "src/main/resources/assets/baby-ender-dragon-justfatlard/icon.png")
SIZE = 128

# The dragon egg block's boxes, (x from, x to, y from, y to) in model pixels, y up from the bottom.
EGG = [(6, 10, 15, 16), (5, 11, 14, 15), (4, 12, 13, 14), (3, 13, 11, 13),
       (2, 14, 8, 11), (1, 15, 3, 8), (2, 14, 1, 3), (3, 13, 0, 1)]

WISP = (204, 0, 250, 255)
# The End's sky behind it, so a black egg still shows on a dark menu.
SKY_TOP = (58, 30, 78)
SKY_BOTTOM = (22, 10, 32)
WISPS = [(3, 3), (12, 2), (10, 0), (14, 5), (1, 6)]


def minecraft_version():
    with open(os.path.join(HERE, "gradle.properties")) as f:
        for line in f:
            if line.split("=")[0].strip() == "minecraft_version":
                return line.split("=")[1].strip()
    raise SystemExit("no minecraft_version in gradle.properties")


def find_jar():
    if len(sys.argv) > 1:
        return sys.argv[1]
    version = minecraft_version()
    found = glob.glob(os.path.expanduser(f"~/.gradle/caches/**/minecraft_{version}_client.jar"), recursive=True)
    found += glob.glob(os.path.expanduser(f"~/.gradle/caches/**/minecraft-clientonly*{version}*.jar"), recursive=True)
    if not found:
        raise SystemExit(f"no Minecraft {version} client jar in the gradle cache: pass one")
    return found[0]


def texture(jar, path):
    with zipfile.ZipFile(jar) as z:
        return Image.open(io.BytesIO(z.read(path))).convert("RGBA")


def main():
    jar = find_jar()
    egg = texture(jar, "assets/minecraft/textures/block/dragon_egg.png")
    lava = texture(jar, "assets/minecraft/textures/block/lava_still.png").crop((0, 0, 16, 16))

    icon = Image.new("RGBA", (16, 16))
    for y in range(16):
        t = y / 15
        sky = tuple(round(a + (b - a) * t) for a, b in zip(SKY_TOP, SKY_BOTTOM)) + (255,)
        for x in range(16):
            icon.putpixel((x, y), sky)
    for x0, x1, y0, y1 in EGG:
        for x in range(x0, x1):
            for y in range(y0, y1):
                icon.putpixel((x, 15 - y), egg.getpixel((x, 15 - y)))
    # Lava up to the egg's waist, in front of it.
    for x in range(16):
        for y in range(11, 16):
            icon.putpixel((x, y), lava.getpixel((x, y)))
    for x, y in WISPS:
        icon.putpixel((x, y), WISP)

    icon = icon.resize((SIZE, SIZE), Image.NEAREST)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    icon.save(OUT, optimize=True)
    print("wrote", OUT)


if __name__ == "__main__":
    main()
