#!/usr/bin/env python3
"""Generates the dirt bike model layout (Java) and its textures (PNG).

The PARTS table is the source of truth. Run from the repo root:
    python3 tools/gen_bike.py
It writes DirtBikeModelLayout.java, the entity textures (base, paint, lights) and the item icon layers.

A classic 250cc air-cooled trail bike: tall flat seat, long forks with rubber boots, high front fender, upswept
exhaust on the right, round headlight on a small plate, finned single-cylinder engine with a skid plate, front
wheel larger than the rear. No lettering anywhere.

Model space: pixels, -Y up, ground at y=0, the bike's front is -X (the renderer flips X and Y), +Z is the
rider's right side.
"""
from pathlib import Path
from PIL import Image

from gen_textures import faces, pack, fill, java_box

ROOT = Path(__file__).resolve().parent.parent
TEX = ROOT / "midway-misc-mods/src/client/resources/assets/midway_misc/textures/entity"
ITEM_TEX = ROOT / "midway-misc-mods/src/client/resources/assets/midway_misc/textures/item"
JAVA = ROOT / "midway-misc-mods/src/client/java/org/remingtons/midwaymisc/client/render/DirtBikeModelLayout.java"
TW, TH = 128, 64

BLACK = (24, 24, 26, 255)
SEAT = (30, 30, 32, 255)
SEAT_TOP = (44, 44, 48, 255)
TIRE = (32, 32, 32, 255)
KNOB = (18, 18, 18, 255)
HUB = (190, 192, 196, 255)
SILVER = (176, 178, 184, 255)
SILVER_DARK = (120, 122, 128, 255)
RUBBER = (36, 36, 36, 255)
RUBBER_RIB = (58, 58, 58, 255)
LENS = (255, 246, 208, 255)
PAINT = (214, 214, 214, 255)
PAINT_TOP = (240, 240, 240, 255)
PAINT_DARK = (178, 178, 178, 255)
CLEAR = (0, 0, 0, 0)

# name, pivot (x, y, z), boxes [(x, y, z, w, h, d, style)] relative to the pivot
PARTS = [
    ("frame", (0, 0, 0), [(-10, -14, -1, 22, 2, 2, "frame"), (-10, -13, -1, 2, 6, 2, "frame"),
                          (2, -7, -2, 11, 2, 4, "frame"), (8, -13, -1, 2, 6, 2, "frame")]),
    ("engine", (0, 0, 0), [(-7, -11, -3, 9, 5, 6, "silver"), (-6, -13, -3, 6, 2, 6, "fins")]),
    ("skid_plate", (0, 0, 0), [(-8, -6, -3, 11, 1, 6, "silver")]),
    ("tank", (0, 0, 0), [(-10, -17, -4, 9, 3, 8, "paint")]),
    ("seat", (0, 0, 0), [(-1, -16, -3, 17, 2, 6, "seat")]),
    ("side_panels", (0, 0, 0), [(6, -14, -4, 6, 3, 8, "paint")]),
    ("fender_rear", (0, 0, 0), [(12, -15, -2, 9, 1, 4, "paint")]),
    ("exhaust", (0, 0, 0), [(2, -13, 3, 15, 2, 2, "silver"), (-5, -9, 3, 8, 2, 2, "silver")]),
    ("handlebars", (0, 0, 0), [(-12, -21, -8, 1, 1, 16, "frame"), (-12, -20, -1, 1, 2, 2, "frame")]),
    ("headlight", (0, 0, 0), [(-16, -20, -3, 1, 5, 6, "paint"), (-17, -19, -2, 1, 3, 3, "lens")]),
    ("fender_front", (0, 0, 0), [(-19, -15, -2, 10, 1, 4, "paint")]),
    ("fork", (-13, -6, 0), [(-1, -13, -3, 1, 5, 1, "silver"), (-1, -13, 2, 1, 5, 1, "silver"),
                            (-1, -8, -3, 1, 5, 1, "boot"), (-1, -8, 2, 1, 5, 1, "boot"),
                            (-1, -3, -3, 1, 3, 1, "silver"), (-1, -3, 2, 1, 3, 1, "silver"),
                            (-1, -14, -3, 1, 1, 6, "silver")]),
    ("wheel_front", (-13, -6, 0), [(-6, -6, -1, 12, 12, 2, "tire")]),
    ("wheel_rear", (12, -5, 0), [(-5, -5, -1, 10, 10, 2, "tire")]),
]


def paint_box(base, paint, lights, box, uv):
    (_, _, _, w, h, d, style) = box
    f = faces(uv[0], uv[1], w, h, d)
    if style == "paint":
        for name, rect in f.items():
            fill(paint, rect, PAINT)
        fill(paint, f["top"], PAINT_TOP)
        fill(paint, f["bottom"], PAINT_DARK)
        return
    color = {"frame": BLACK, "seat": SEAT, "tire": TIRE, "silver": SILVER, "fins": SILVER, "boot": RUBBER,
             "lens": SILVER}[style]
    for name, rect in f.items():
        fill(base, rect, color)
    if style == "seat":
        fill(base, f["top"], SEAT_TOP)
    if style == "fins":
        for side in ("north", "south", "west", "east"):
            x0, y0, x1, y1 = f[side]
            for y in range(y0, y1, 2):
                fill(base, (x0, y, x1, y + 1), SILVER_DARK)
    if style == "boot":
        for side in ("north", "south", "west", "east"):
            x0, y0, x1, y1 = f[side]
            for y in range(y0 + 1, y1, 2):
                fill(base, (x0, y, x1, y + 1), RUBBER_RIB)
    if style == "tire":
        # the wheel's sides (north/south faces) show the hub; the tread edges get knobs
        for side in ("north", "south"):
            x0, y0, x1, y1 = f[side]
            fill(base, (x0 + 2, y0 + 2, x1 - 2, y1 - 2), HUB)
            fill(base, (x0 + 3, y0 + 3, x1 - 3, y1 - 3), SILVER_DARK)
        for side in ("top", "bottom", "west", "east"):
            x0, y0, x1, y1 = f[side]
            for x in range(x0, x1, 2):
                fill(base, (x, y0, x + 1, y1), KNOB)
    if style == "lens":
        # front face (-X) glows
        fill(base, f["west"], LENS)
        fill(lights, f["west"], LENS)


ICON_BASE = [
    "................",
    "................",
    "................",
    "...b............",
    "...b.......ssss.",
    "...b...ssssssss.",
    "...s..sbbbbbbs..",
    "...s.ssse.......",
    "..bbb..eee..bbb.",
    ".b...b.eee.b...b",
    "b..h..bsss.b.h.b",
    "b.hhh.b...b.hhh.",
    "b..h..b....b.h.b",
    ".b...b......b..b",
    "..bbb........bb.",
    "................",
]
ICON_PAINT = [
    "................",
    "................",
    "................",
    "................",
    "..pp............",
    "..pp..ppppp.....",
    "......ppppp..ppp",
    "..pppp.......pp.",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
]


def icon(rows, colors, path):
    img = Image.new("RGBA", (16, 16), CLEAR)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colors:
                img.putpixel((x, y), colors[ch])
    img.save(path)


def main():
    TEX.mkdir(parents=True, exist_ok=True)
    ITEM_TEX.mkdir(parents=True, exist_ok=True)
    all_boxes = [b for (_, _, boxes) in PARTS for b in boxes]
    uvs = pack(all_boxes)
    base = Image.new("RGBA", (TW, TH), CLEAR)
    paint = Image.new("RGBA", (TW, TH), CLEAR)
    lights = Image.new("RGBA", (TW, TH), CLEAR)
    i = 0
    lines = []
    for name, (px, py, pz), boxes in PARTS:
        chain = "CubeListBuilder.create()"
        for b in boxes:
            paint_box(base, paint, lights, b, uvs[i])
            chain += java_box(b, uvs[i])
            i += 1
        lines.append(f'\t\troot.addOrReplaceChild("{name}", {chain}, PartPose.offset({px}.0F, {py}.0F, {pz}.0F));')
    base.save(TEX / "dirt_bike.png")
    paint.save(TEX / "dirt_bike_paint.png")
    lights.save(TEX / "dirt_bike_lights.png")
    icon(ICON_BASE, {"b": BLACK, "s": SILVER, "e": SILVER_DARK, "h": HUB}, ITEM_TEX / "dirt_bike.png")
    icon(ICON_PAINT, {"p": PAINT}, ITEM_TEX / "dirt_bike_paint.png")
    JAVA.write_text(f"""package org.remingtons.midwaymisc.client.render;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generated by tools/gen_bike.py. Do not edit by hand; edit the PARTS table and rerun the script. */
public final class DirtBikeModelLayout {{
	private DirtBikeModelLayout() {{
	}}

	public static LayerDefinition createBodyLayer() {{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
{chr(10).join(lines)}
		return LayerDefinition.create(mesh, {TW}, {TH});
	}}
}}
""")
    print("wrote", JAVA.relative_to(ROOT), "and textures")


if __name__ == "__main__":
    main()
