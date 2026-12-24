#!/usr/bin/env python3
"""Writes the racing blocks' textures, block models, blockstates and item models. Run from tools/."""
import json
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "midway-misc-mods/src/main/resources/assets/midway_misc"
NS = "midway_misc"


def tex(name, fn, folder="block"):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            if c:
                img.putpixel((x, y), c)
    p = A / "textures" / folder / f"{name}.png"
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


def write(rel, data):
    p = A / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2) + "\n")


W, K = (236, 236, 236, 255), (26, 26, 28, 255)
OR = (240, 130, 30, 255)
METAL, METAL_D = (120, 124, 132, 255), (84, 88, 96, 255)
WOOD, WOOD_D = (150, 110, 64, 255), (118, 84, 46, 255)
BOARD = (32, 58, 40, 255)
YEL = (240, 200, 40, 255)

tex("gate_checker", lambda x, y: W if (x // 4 + y // 4) % 2 == 0 else K)
tex("gate_stripes", lambda x, y: OR if ((x + y) // 4) % 2 == 0 else W)
tex("race_controller_side", lambda x, y: METAL_D if x in (0, 15) or y in (0, 15) else METAL)
tex("race_controller_top", lambda x, y: METAL_D if x in (0, 15) or y in (0, 15)
    else (W if (x // 3 + y // 3) % 2 == 0 else K) if 2 <= x <= 13 and 2 <= y <= 13 else METAL)
tex("leaderboard_front", lambda x, y: WOOD_D if x in (0, 15) or y in (0, 15) else BOARD)
tex("leaderboard_side", lambda x, y: WOOD if (y % 4) else WOOD_D)
tex("jump_ramp", lambda x, y: YEL if y in (7, 8) else (WOOD_D if y % 4 == 0 else WOOD))
tex("course_wand", lambda x, y: (WOOD_D if x == y and x < 13 else None) if not (8 <= x <= 14 and 1 <= y <= 6)
    else (W if ((x - 8) // 2 + (y - 1) // 2) % 2 == 0 else K), folder="item")

# gate: a frame 3 wide across the travel direction (model faces north: frame spans x)
for name, t in (("start_finish_gate", "gate_checker"), ("checkpoint_gate", "gate_stripes")):
    faces = {f: {"texture": "#frame"} for f in ("north", "south", "east", "west", "up", "down")}
    write(f"models/block/{name}.json", {
        "textures": {"frame": f"{NS}:block/{t}", "particle": f"{NS}:block/{t}"},
        "elements": [
            {"from": [0, 0, 0], "to": [16, 1, 16], "faces": faces},
            {"from": [-16, 0, 7], "to": [-14, 32, 9], "faces": faces},
            {"from": [30, 0, 7], "to": [32, 32, 9], "faces": faces},
            {"from": [-16, 30, 7], "to": [32, 32, 9], "faces": faces},
        ],
    })
    write(f"blockstates/{name}.json", {"variants": {
        f"facing={f}": {"model": f"{NS}:block/{name}", "y": r} for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    write(f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/{name}"}})

write("models/block/race_controller.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "top": f"{NS}:block/race_controller_top", "bottom": f"{NS}:block/race_controller_side", "side": f"{NS}:block/race_controller_side"}})
write("blockstates/race_controller.json", {"variants": {"": {"model": f"{NS}:block/race_controller"}}})
write("items/race_controller.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/race_controller"}})

side = {"texture": "#side", "uv": [0, 0, 16, 2]}
write("models/block/leaderboard.json", {
    "textures": {"front": f"{NS}:block/leaderboard_front", "side": f"{NS}:block/leaderboard_side", "particle": f"{NS}:block/leaderboard_side"},
    "elements": [{"from": [-8, 0, 14], "to": [24, 32, 16], "faces": {
        "north": {"texture": "#front", "uv": [0, 0, 16, 16]}, "south": {"texture": "#side", "uv": [0, 0, 16, 16]}, "east": side, "west": side, "up": side, "down": side}}],
})
write("blockstates/leaderboard.json", {"variants": {
    f"facing={f}": {"model": f"{NS}:block/leaderboard", "y": r} for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
write("items/leaderboard.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/leaderboard"}})

steps = []
for i in range(3):
    lo, hi, h = i * 16 / 3, (i + 1) * 16 / 3, (i + 1) * 4 + 2
    steps.append({"from": [0, 0, round(16 - hi, 3)], "to": [16, h, round(16 - lo, 3)],
                  "faces": {f: {"texture": "#ramp"} for f in ("north", "south", "east", "west", "up", "down")}})
write("models/block/jump_ramp.json", {"textures": {"ramp": f"{NS}:block/jump_ramp", "particle": f"{NS}:block/jump_ramp"}, "elements": steps})
write("blockstates/jump_ramp.json", {"variants": {
    f"facing={f}": {"model": f"{NS}:block/jump_ramp", "y": r} for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
write("items/jump_ramp.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/jump_ramp"}})

write("models/item/course_wand.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/course_wand"}})
write("items/course_wand.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/course_wand"}})
print("race assets written")

# ---------- survival recipes: iron is the main cost ----------
DATA = ROOT / "midway-misc-mods/src/main/resources/data/midway_misc"


def shaped(name, pattern, key, count=1):
    p = DATA / "recipe" / f"{name}.json"
    p.parent.mkdir(parents=True, exist_ok=True)
    result = {"id": f"{NS}:{name}"}
    if count > 1:
        result["count"] = count
    p.write_text(json.dumps({"type": "minecraft:crafting_shaped", "category": "misc", "key": key, "pattern": pattern,
                             "result": result}, indent=2) + "\n")


IRON = "minecraft:iron_ingot"
shaped("race_controller", ["IRI", "RCR", "III"], {"I": IRON, "R": "minecraft:redstone", "C": "minecraft:clock"})
shaped("start_finish_gate", ["WBW", "IFI", "I I"],
       {"W": "minecraft:white_wool", "B": "minecraft:black_wool", "I": IRON, "F": "#minecraft:wooden_fences"})
shaped("checkpoint_gate", ["OWO", "IFI", "I I"],
       {"O": "minecraft:orange_wool", "W": "minecraft:white_wool", "I": IRON, "F": "#minecraft:wooden_fences"})
shaped("leaderboard", ["ISI", "ISI"], {"I": IRON, "S": "#minecraft:signs"})
shaped("jump_ramp", ["  I", " IS", "ISS"], {"I": IRON, "S": "#minecraft:wooden_slabs"}, count=2)
shaped("course_wand", ["T", "I", "S"], {"T": "minecraft:redstone_torch", "I": IRON, "S": "minecraft:stick"})
