#!/usr/bin/env python3
"""Builds the display-entity models that plain games use to draw the roadster, the dirt bike and other minecarts.

The roadster and bike geometry comes from the PARTS tables in gen_textures.py and gen_bike.py (the same boxes and
texture layout the old client renderers used), turned into Minecraft JSON models. Run from the repo root:
    python3 tools/gen_display_models.py

Writes, under midway-misc-mods/src/main/resources/assets:
  midway_misc/models/display/*.json      the models
  midway_misc/items/display/*.json       item definitions the display entities point at
  midway_misc/textures/item/display/*    textures (copied from the old entity textures, plus the cart body)
  minecraft/textures/entity/minecart/minecart.png   see-through, so vanilla's own cart body disappears
"""
import json
import shutil
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gen_bike  # noqa: E402
import gen_textures  # noqa: E402
from gen_textures import faces, pack  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "midway-misc-mods/src/main/resources/assets"
NS = ASSETS / "midway_misc"
OLD_TEX = NS / "textures/entity"
TEX = NS / "textures/item/display"
MODELS = NS / "models/display"
ITEMS = NS / "items/display"
TW, TH = 128, 64

# JSON face <- box-UV region. Entity models have -X at the front and -Y up; the renderers turned them 180 degrees
# about Z, so the model's front (-X, "west" region) faces +X ("east") in the JSON model.
FACE_FROM = {"east": "west", "west": "east", "up": "top", "down": "bottom", "north": "north", "south": "south"}


def uv(rect):
    x0, y0, x1, y1 = rect
    return [round(x0 * 16 / TW, 4), round(y0 * 16 / TH, 4), round(x1 * 16 / TW, 4), round(y1 * 16 / TH, 4)]


def element(box, pivot, texoffs, origin_y, texture, regions=None, tint=False, light=0, override=None):
    """One JSON element from an entity-model box. origin_y: JSON y of model y=0. override maps JSON face -> region."""
    bx, by, bz, w, h, d, _ = box
    px, py, pz = pivot
    x0, y0, z0 = px + bx, py + by, pz + bz
    f = faces(texoffs[0], texoffs[1], w, h, d)
    frm = [8 - (x0 + w), origin_y - (y0 + h), 8 + z0]
    to = [8 - x0, origin_y - y0, 8 + z0 + d]
    out = {}
    for jf, region in FACE_FROM.items():
        r = (override or {}).get(jf, region)
        face = {"uv": uv(f[r]), "texture": texture}
        if tint:
            face["tintindex"] = 0
        out[jf] = face
    e = {"from": frm, "to": to, "faces": out}
    if light:
        e["light_emission"] = light
    return e


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=1) + "\n")


def roadster():
    boxes = [(name, piv, b) for (name, piv, bs) in gen_textures.PARTS for b in bs]
    uvs = pack([b for (_, _, b) in boxes])
    # the display rides at the cart's seat, 3 px above the cart's origin; the old renderer drew the model's
    # origin 6 px above the cart's origin, so model y=0 sits 3 px above the display
    oy = 8 + 3
    variants = {}
    for variant in ("closed", "half", "open", "lit"):
        els = []
        for (name, piv, b), t in zip(boxes, uvs):
            if not name.startswith("headlight"):
                els.append(element(b, piv, t, oy, "#body"))
                continue
            if variant == "closed":
                els.append(element(b, piv, t, oy, "#body"))
            elif variant == "half":
                e = element(b, piv, t, oy, "#body")
                # hinge at the pod's rear top edge (the pivot); swing the front up
                e["rotation"] = {"origin": [8 - piv[0], oy - piv[1], 8 + piv[2]], "axis": "z", "angle": 45}
                els.append(e)
            else:
                # raised about 90 degrees: 2 px deep in front of the hinge, 3 px tall above it; the lens faces forward
                bx, by, bz, w, h, d, style = b
                raised = (-h, -w, bz, h, w, d, style)
                e = element(raised, piv, t, oy, "#body",
                            override={"east": "bottom", "up": "west", "west": "top", "down": "east"})
                # the raised box has swapped sizes, so its UV regions don't line up; paint every face black but the lens
                f = faces(t[0], t[1], w, h, d)
                for jf in ("north", "south", "up", "west", "down"):
                    e["faces"][jf]["uv"] = uv(f["north"])
                e["faces"]["east"]["uv"] = uv(f["bottom"])
                els.append(e)
                if variant == "lit":
                    lx = e["to"][0] + 0.02
                    els.append({"from": [lx, e["from"][1], e["from"][2]], "to": [lx, e["to"][1], e["to"][2]],
                                "faces": {"east": {"uv": uv(f["bottom"]), "texture": "#lights"}},
                                "light_emission": 15, "shade": False})
        variants[variant] = els
    textures = {"body": "midway_misc:item/display/roadster", "lights": "midway_misc:item/display/roadster_lights",
                "particle": "midway_misc:item/display/roadster"}
    for v, els in variants.items():
        write(MODELS / f"roadster_{v}.json", {"textures": textures, "elements": els})
    model = lambda v: {"type": "minecraft:model", "model": f"midway_misc:display/roadster_{v}"}  # noqa: E731
    write(ITEMS / "roadster.json", {"model": {
        "type": "minecraft:select", "property": "minecraft:custom_model_data", "index": 0,
        "cases": [{"when": v, "model": model(v)} for v in ("half", "open", "lit")],
        "fallback": model("closed")}})


def dirt_bike():
    boxes = [(name, piv, b) for (name, piv, bs) in gen_bike.PARTS for b in bs]
    uvs = pack([b for (_, _, b) in boxes])
    oy = 8  # the display's origin is lowered to the ground, where model y=0 is
    els = []
    for (name, piv, b), t in zip(boxes, uvs):
        style = b[6]
        if style == "paint":
            els.append(element(b, piv, t, oy, "#paint", tint=True))
        elif style == "lens":
            els.append(element(b, piv, t, oy, "#lights", light=15))
        else:
            els.append(element(b, piv, t, oy, "#base"))
    write(MODELS / "dirt_bike.json", {"textures": {
        "base": "midway_misc:item/display/dirt_bike", "paint": "midway_misc:item/display/dirt_bike_paint",
        "lights": "midway_misc:item/display/dirt_bike_lights", "particle": "midway_misc:item/display/dirt_bike_paint"},
        "elements": els})
    write(ITEMS / "dirt_bike.json", {"model": {"type": "minecraft:model", "model": "midway_misc:display/dirt_bike",
                                               "tints": [{"type": "minecraft:dye", "default": -1}]}})


def cart_body():
    """A plain open cart for chest, hopper, furnace and other minecarts, whose vanilla body the pack hides."""
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    iron, dark, rim = (122, 124, 128, 255), (78, 80, 84, 255), (150, 152, 156, 255)
    for x in range(32):
        for y in range(32):
            img.putpixel((x, y), iron)
    for i in range(32):
        for edge in (0, 31):
            img.putpixel((i, edge), dark)
            img.putpixel((edge, i), dark)
        img.putpixel((i, 1), rim)
    for (x, y) in ((3, 4), (28, 4), (3, 27), (28, 27), (15, 4), (15, 27)):
        img.putpixel((x, y), dark)
    TEX.mkdir(parents=True, exist_ok=True)
    img.save(TEX / "cart_body.png")
    full = [0, 0, 16, 16]
    side = lambda: {f: {"uv": full, "texture": "#body"} for f in ("north", "south", "east", "west", "up", "down")}  # noqa
    # cart origin is the rail; the display rides 3 px above it. Body from 1 to 10 px above the rail, 16 long, 12 wide
    lo, hi = 8 - 2, 8 + 7
    els = [
        {"from": [0, lo, 2], "to": [16, lo + 1, 14], "faces": side()},
        {"from": [0, lo, 2], "to": [16, hi, 3], "faces": side()},
        {"from": [0, lo, 13], "to": [16, hi, 14], "faces": side()},
        {"from": [0, lo, 3], "to": [1, hi, 13], "faces": side()},
        {"from": [15, lo, 3], "to": [16, hi, 13], "faces": side()},
    ]
    write(MODELS / "cart_body.json", {"textures": {"body": "midway_misc:item/display/cart_body",
                                                   "particle": "midway_misc:item/display/cart_body"}, "elements": els})
    write(ITEMS / "cart_body.json", {"model": {"type": "minecraft:model", "model": "midway_misc:display/cart_body"}})


def textures():
    TEX.mkdir(parents=True, exist_ok=True)
    for name in ("roadster", "roadster_lights", "dirt_bike", "dirt_bike_paint", "dirt_bike_lights"):
        src = OLD_TEX / f"{name}.png"
        if src.exists():
            shutil.move(str(src), TEX / f"{name}.png")
    if OLD_TEX.exists() and not any(OLD_TEX.iterdir()):
        OLD_TEX.rmdir()
    hidden = ASSETS / "minecraft/textures/entity/minecart/minecart.png"
    hidden.parent.mkdir(parents=True, exist_ok=True)
    Image.new("RGBA", (64, 32), (0, 0, 0, 0)).save(hidden)


if __name__ == "__main__":
    textures()
    roadster()
    dirt_bike()
    cart_body()
    print("wrote display models")
