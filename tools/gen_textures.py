#!/usr/bin/env python3
"""Generates the starter roadster model layout (Java) and its textures (PNG).

One source of truth: the PARTS table below. Run from the repo root:
    python3 tools/gen_textures.py
It rewrites RoadsterModelLayout.java and the roadster textures. Refine shapes and paint later in Blockbench,
keeping the part names, which the animation code uses.

Model space follows Minecraft's entity models: units are pixels (1/16 block), -Y is up, the car's front is -X
(the renderer flips X and Y), and -Z is the driver's (left) side.
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
TEX = ROOT / "midway-misc-mods/src/client/resources/assets/midway_misc/textures/entity"
JAVA = ROOT / "midway-misc-mods/src/client/java/org/remingtons/midwaymisc/client/render/RoadsterModelLayout.java"
TW, TH = 128, 64

BLACK = (20, 20, 22, 255)
GLOSS = (48, 50, 56, 255)
TAN = (184, 154, 110, 255)
TAN_DARK = (150, 122, 84, 255)
TIRE = (28, 28, 28, 255)
HUB = (196, 198, 202, 255)
CHROME = (170, 172, 178, 255)
AMBER = (255, 170, 30, 255)
RED = (200, 24, 24, 255)
LENS = (255, 246, 208, 255)
CLEAR = (0, 0, 0, 0)

# name, pivot (x, y, z), boxes [(x, y, z, w, h, d, style)]
PARTS = [
    ("body", (0, 0, 0), [(-11, -3, -8, 22, 6, 16, "body")]),
    ("hood", (0, 0, 0), [(-11, -4, -8, 8, 1, 16, "panel")]),
    ("trunk", (0, 0, 0), [(5, -4, -8, 6, 1, 16, "panel")]),
    ("windshield", (0, 0, 0), [(-4, -9, -8, 1, 1, 16, "chrome"), (-4, -8, -8, 1, 4, 1, "chrome"), (-4, -8, 7, 1, 4, 1, "chrome")]),
    ("seat_left", (0, 0, 0), [(-2, -4, -7, 5, 1, 5, "seat"), (3, -9, -7, 2, 5, 5, "seat")]),
    ("seat_right", (0, 0, 0), [(-2, -4, 2, 5, 1, 5, "seat"), (3, -9, 2, 2, 5, 5, "seat")]),
    ("headrest_left", (0, 0, 0), [(3, -11, -6, 2, 2, 3, "seat")]),
    ("headrest_right", (0, 0, 0), [(3, -11, 3, 2, 2, 3, "seat")]),
    ("steering_wheel", (0, 0, 0), [(-2, -7, -6, 1, 3, 3, "tire")]),
    ("headlight_left", (-7, -4, -7), [(-3, 0, 0, 3, 2, 3, "pod")]),
    ("headlight_right", (-7, -4, 4), [(-3, 0, 0, 3, 2, 3, "pod")]),
    ("wheel_fl", (-7, 4, -8), [(-2, -2, -1, 4, 4, 2, "wheel")]),
    ("wheel_fr", (-7, 4, 8), [(-2, -2, -1, 4, 4, 2, "wheel")]),
    ("wheel_rl", (7, 4, -8), [(-2, -2, -1, 4, 4, 2, "wheel")]),
    ("wheel_rr", (7, 4, 8), [(-2, -2, -1, 4, 4, 2, "wheel")]),
]


def faces(u, v, w, h, d):
    """Vanilla cube UV layout: face name -> (x0, y0, x1, y1) in pixels."""
    u1, u2, u3, u4, u5 = u + d, u + d + w, u + d + w + w, u + d + w + d, u + d + w + d + w
    v1, v2 = v + d, v + d + h
    return {
        # Model -Y is up, so the minY face (vanilla DOWN) is the visible top.
        "top": (u1, v, u2, v1), "bottom": (u2, v, u3, v1),
        "west": (u, v1, u1, v2), "north": (u1, v1, u2, v2), "east": (u2, v1, u4, v2), "south": (u4, v1, u5, v2),
    }


def pack(boxes):
    """Shelf-pack each box's UV block into the texture; returns texOffs per box."""
    x = y = shelf = 0
    out = []
    for (_, _, _, w, h, d, _) in boxes:
        bw, bh = 2 * (w + d), d + h
        if x + bw > TW:
            x, y, shelf = 0, y + shelf, 0
        out.append((x, y))
        x += bw
        shelf = max(shelf, bh)
    assert y + shelf <= TH, "texture too small"
    return out


def fill(img, rect, color):
    x0, y0, x1, y1 = rect
    for px in range(x0, x1):
        for py in range(y0, y1):
            img.putpixel((px, py), color)


def paint(base, lights, box, uv):
    (_, _, _, w, h, d, style) = box
    f = faces(uv[0], uv[1], w, h, d)
    base_color = {"body": BLACK, "panel": BLACK, "chrome": CHROME, "seat": TAN, "tire": TIRE, "pod": BLACK, "wheel": TIRE}[style]
    for name, rect in f.items():
        fill(base, rect, base_color)
    if style == "body":
        fill(base, f["top"], GLOSS)
        wx0, wy0, wx1, wy1 = f["west"]  # front face (-X)
        fill(base, (wx0, wy0 + 1, wx0 + 2, wy0 + 2), AMBER)
        fill(base, (wx1 - 2, wy0 + 1, wx1, wy0 + 2), AMBER)
        fill(base, (wx0 + 4, wy1 - 2, wx1 - 4, wy1 - 1), CHROME)
        ex0, ey0, ex1, ey1 = f["east"]  # rear face (+X)
        fill(base, (ex0 + 1, ey0 + 1, ex0 + 4, ey0 + 3), RED)
        fill(base, (ex1 - 4, ey0 + 1, ex1 - 1, ey0 + 3), RED)
        fill(base, (ex0 + 4, ey1 - 2, ex1 - 4, ey1 - 1), CHROME)
    if style == "panel":
        fill(base, f["top"], GLOSS)
        fill(base, f["bottom"], GLOSS)
    if style == "seat":
        fill(base, f["top"], TAN_DARK)
    if style == "wheel":
        for side in ("north", "south"):
            x0, y0, x1, y1 = side_rect = f[side]
            fill(base, (x0 + 1, y0 + 1, x1 - 1, y1 - 1), HUB)
    if style == "pod":
        # The pod hinges at its rear top edge. Closed, its top sits flush with the hood and the lens (its bottom
        # face) points down into the car; raised about 80 degrees, that bottom face points forward.
        for side in ("bottom",):
            fill(base, f[side], LENS)
            fill(lights, f[side], LENS)


def java_box(box, uv):
    x, y, z, w, h, d, _ = box
    return f".texOffs({uv[0]}, {uv[1]}).addBox({x}.0F, {y}.0F, {z}.0F, {w}.0F, {h}.0F, {d}.0F)"


def main():
    TEX.mkdir(parents=True, exist_ok=True)
    JAVA.parent.mkdir(parents=True, exist_ok=True)
    all_boxes = [b for (_, _, boxes) in PARTS for b in boxes]
    uvs = pack(all_boxes)
    base = Image.new("RGBA", (TW, TH), CLEAR)
    lights = Image.new("RGBA", (TW, TH), CLEAR)
    i = 0
    lines = []
    for name, (px, py, pz), boxes in PARTS:
        chain = "CubeListBuilder.create()"
        for b in boxes:
            paint(base, lights, b, uvs[i])
            chain += java_box(b, uvs[i])
            i += 1
        lines.append(f'\t\troot.addOrReplaceChild("{name}", {chain}, PartPose.offset({px}.0F, {py}.0F, {pz}.0F));')
    base.save(TEX / "roadster.png")
    lights.save(TEX / "roadster_lights.png")
    JAVA.write_text(f"""package org.remingtons.midwaymisc.client.render;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generated by tools/gen_textures.py. Do not edit by hand; edit the PARTS table and rerun the script. */
public final class RoadsterModelLayout {{
	private RoadsterModelLayout() {{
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
