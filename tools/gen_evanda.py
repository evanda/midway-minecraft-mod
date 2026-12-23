#!/usr/bin/env python3
"""
Draws Evanda, the friendly character: a 64x64 player skin (fair skin, dark brown hair, red shirt, blue jeans, black
shoes) and the purple book he carries, with its item model. Plain games draw him from the server's resource pack.
"""
import json
import random
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "midway-misc-mods/src/main/resources/assets/midway_misc"

SKIN = (236, 196, 164)
SKIN_SHADE = (214, 170, 138)
HAIR = (52, 34, 22)
HAIR_LIGHT = (70, 47, 30)
SHIRT = (178, 34, 34)
SHIRT_SHADE = (150, 26, 28)
JEANS = (52, 84, 150)
JEANS_SHADE = (40, 66, 122)
SHOE = (24, 24, 26)
EYE_WHITE = (240, 240, 240)
EYE = (60, 42, 30)
MOUTH = (160, 92, 84)
BROW = (40, 26, 18)

rng = random.Random(7)


def noisy(img, x, y, w, h, base, shade, amount=0.18):
    for i in range(x, x + w):
        for j in range(y, y + h):
            img.putpixel((i, j), shade if rng.random() < amount else base)


def box(img, u, v, w, h, d, painter):
    """Paints the six faces of a skin box with UV origin (u, v), width w, height h, depth d."""
    faces = {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h),
    }
    for name, (x, y, fw, fh) in faces.items():
        painter(img, name, x, y, fw, fh)


def head(img, name, x, y, w, h):
    noisy(img, x, y, w, h, SKIN, SKIN_SHADE, 0.08)
    if name in ("top",):
        noisy(img, x, y, w, h, HAIR, HAIR_LIGHT, 0.3)
    elif name == "back":
        noisy(img, x, y, w, 7, HAIR, HAIR_LIGHT, 0.3)
    elif name in ("right", "left"):
        noisy(img, x, y, w, 3, HAIR, HAIR_LIGHT, 0.3)
        # sideburn toward the face
        side = x + w - 1 if name == "right" else x
        for j in range(y, y + 4):
            img.putpixel((side, j), HAIR)
    elif name == "front":
        noisy(img, x, y, w, 2, HAIR, HAIR_LIGHT, 0.3)
        img.putpixel((x, y + 2), HAIR)
        img.putpixel((x + w - 1, y + 2), HAIR)
        for i in (1, 2, 5, 6):
            img.putpixel((x + i, y + 3), BROW)
        img.putpixel((x + 1, y + 4), EYE_WHITE)
        img.putpixel((x + 2, y + 4), EYE)
        img.putpixel((x + 5, y + 4), EYE)
        img.putpixel((x + 6, y + 4), EYE_WHITE)
        img.putpixel((x + 3, y + 5), SKIN_SHADE)
        img.putpixel((x + 4, y + 5), SKIN_SHADE)
        for i in range(2, 6):
            img.putpixel((x + i, y + 6), MOUTH)


def body(img, name, x, y, w, h):
    noisy(img, x, y, w, h, SHIRT, SHIRT_SHADE)
    if name == "front" and h >= 12:
        # a little collar
        for i in range(x + 2, x + w - 2):
            img.putpixel((i, y), SHIRT_SHADE)
        img.putpixel((x + 3, y + 1), SKIN)
        img.putpixel((x + 4, y + 1), SKIN)
    if name in ("front", "back", "left", "right") and h >= 12:
        noisy(img, x, y + h - 1, w, 1, JEANS, JEANS_SHADE)  # belt line where jeans begin


def arm(img, name, x, y, w, h):
    if name == "top":
        noisy(img, x, y, w, h, SHIRT, SHIRT_SHADE)
    elif name == "bottom":
        noisy(img, x, y, w, h, SKIN, SKIN_SHADE, 0.08)
    else:
        noisy(img, x, y, w, 4, SHIRT, SHIRT_SHADE)  # short sleeve
        noisy(img, x, y + 4, w, h - 4, SKIN, SKIN_SHADE, 0.08)


def leg(img, name, x, y, w, h):
    if name == "top":
        noisy(img, x, y, w, h, JEANS, JEANS_SHADE)
    elif name == "bottom":
        noisy(img, x, y, w, h, SHOE, SHOE)
    else:
        noisy(img, x, y, w, 10, JEANS, JEANS_SHADE, 0.25)
        noisy(img, x, y + 10, w, 2, SHOE, SHOE)


def skin():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    box(img, 0, 0, 8, 8, 8, head)
    box(img, 16, 16, 8, 12, 4, body)
    box(img, 40, 16, 4, 12, 4, arm)    # right arm
    box(img, 32, 48, 4, 12, 4, arm)    # left arm
    box(img, 0, 16, 4, 12, 4, leg)     # right leg
    box(img, 16, 48, 4, 12, 4, leg)    # left leg
    out = ASSETS / "textures/entity/evanda.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    img.save(out)


def book():
    purple, light, dark, page = (112, 48, 160), (150, 84, 196), (72, 28, 108), (236, 228, 208)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x in range(3, 13):
        for y in range(2, 14):
            img.putpixel((x, y), purple)
    for y in range(2, 14):
        img.putpixel((3, y), dark)          # spine
        img.putpixel((12, y), page)         # page edges
    for x in range(3, 13):
        img.putpixel((x, 2), light)
        img.putpixel((x, 13), dark)
    for x in range(6, 10):
        img.putpixel((x, 5), (230, 200, 90))  # a gold title band
    out = ASSETS / "textures/item/purple_book.png"
    img.save(out)
    (ASSETS / "models/item/purple_book.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": "midway_misc:item/purple_book"}}, indent=2) + "\n")
    (ASSETS / "items/purple_book.json").write_text(json.dumps(
        {"model": {"type": "minecraft:model", "model": "midway_misc:item/purple_book"}}, indent=2) + "\n")


if __name__ == "__main__":
    skin()
    book()
    print("done")
