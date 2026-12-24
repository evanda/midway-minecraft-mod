#!/usr/bin/env python3
"""Writes Ligand Lab's textures, models, blockstates, item models, loot tables, recipes, tags and worldgen."""
import json
import math
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "ligand-lab/src/main/resources/assets/ligand_lab"
D = ROOT / "ligand-lab/src/main/resources/data"
NS = "ligand_lab"


def write(base, rel, data):
    p = base / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2) + "\n")


def tex(rel, fn):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            if c:
                img.putpixel((x, y), c if len(c) == 4 else (*c, 255))
    p = A / "textures" / f"{rel}.png"
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


def h(x, y, s=0):
    return (x * 73856093 ^ y * 19349663 ^ s * 83492791) & 0xFFFF


DEEP = [(72, 72, 78), (60, 60, 66), (84, 84, 90)]
METALS = {"nickel": (176, 196, 160), "cobalt": (70, 100, 200), "chromium": (200, 210, 225)}

for name, col in METALS.items():
    tex(f"block/deepslate_{name}_ore", lambda x, y, c=col: c if h(x, y, 7) % 9 == 0 and 2 < x < 14 and 2 < y < 14
        else DEEP[h(x, y) % 3])
    dark = tuple(int(v * 0.7) for v in col)
    tex(f"item/raw_{name}", lambda x, y, c=col, d=dark: (c if h(x, y, 3) % 3 else d) if (x - 7.5) ** 2 + (y - 8) ** 2 < 30 else None)
    tex(f"item/{name}_ingot", lambda x, y, c=col, d=dark: (tuple(min(255, v + 40) for v in c) if y == 6 else c if y < 10 else d)
        if 5 <= y <= 11 and 2 + (11 - y) // 2 <= x <= 13 - (11 - y) // 2 else None)

SALT_COLORS = {"copper_ii_salt": (60, 130, 220), "nickel_ii_salt": (70, 170, 90), "cobalt_ii_salt": (230, 120, 160),
               "cobalt_iii_salt": (110, 60, 40), "iron_ii_salt": (150, 200, 150), "iron_iii_salt": (200, 140, 40),
               "chromium_iii_salt": (90, 60, 140)}
for name, col in SALT_COLORS.items():
    tex(f"item/{name}", lambda x, y, c=col: (tuple(min(255, v + (h(x, y, 5) % 40)) for v in c))
        if y >= 7 and abs(x - 7.5) < (y - 5) * 0.9 and y <= 13 else None)

FLASK = (200, 220, 230, 160)
LIGAND_LOOK = {"sea_salt": (240, 240, 235), "oxalic_acid": (245, 245, 250), "ammonia_flask": (210, 230, 255),
               "ethylenediamine": (220, 210, 170), "phenanthroline": (240, 200, 120)}
for name, col in LIGAND_LOOK.items():
    if name in ("sea_salt", "oxalic_acid"):
        tex(f"item/{name}", lambda x, y, c=col: (c if h(x, y, 9) % 4 else (200, 200, 205)) if y >= 8 and abs(x - 7.5) < (y - 6) * 0.9 and y <= 13 else None)
    else:
        def flask(x, y, c=col):
            if 6 <= x <= 9 and 2 <= y <= 6:
                return FLASK
            if 9 <= y <= 14 and abs(x - 7.5) <= (y - 7) * 0.9:
                return (*c, 230) if y >= 10 else FLASK
            return None
        tex(f"item/{name}", flask)

WOOD, WOOD_D = (150, 110, 64), (118, 84, 46)
tex("block/lab_bench_top", lambda x, y: (40, 40, 44) if 1 <= x <= 14 and 1 <= y <= 14 else WOOD_D)
def bench_side(x, y):
    if y <= 1:
        return (40, 40, 44)
    if x in (0, 15) or y == 15 or y == 2:
        return WOOD_D
    if 3 <= y <= 7 and 2 <= x <= 13:
        if y in (3, 7) or x in (2, 13):
            return WOOD_D
        if y == 5 and 6 <= x <= 9:
            return (200, 200, 205)
        return WOOD
    return WOOD if (y + (x // 4)) % 4 else WOOD_D
tex("block/lab_bench_side", bench_side)
tex("block/lab_bench_bottom", lambda x, y: WOOD_D if (x + y) % 5 else WOOD)
tex("block/crystallizer_glass", lambda x, y: (220, 235, 245, 255) if x in (0, 15) or y in (0, 15) else (200, 225, 240, 60))
tex("block/crystallizer_liquid", lambda x, y: (235, 235, 235, 150))
tex("block/crystal_solid", lambda x, y: (235, 235, 240) if (x + y) % 6 else (200, 200, 210))
SPIKES = [(7.5, 1.0, 2.6), (4.0, 0.62, 1.8), (11.0, 0.7, 1.9), (2.0, 0.35, 1.3), (13.5, 0.4, 1.3)]
for stage in range(5):
    scale = 0.35 + stage * 0.16

    def crystal(x, y, sc=scale):
        best = None
        for cx, rel, half in SPIKES[: 3 + (stage >= 2) + (stage >= 3)]:
            height = 15 * rel * sc + 1
            top = 15.5 - height
            w = half * (0.7 + sc * 0.5)
            if y < top:
                continue
            reach = min(w, (y - top) * 0.9 + 0.4)
            dx = x + 0.5 - cx
            if abs(dx) > reach:
                continue
            if dx < -w * 0.25:
                shade = 255
            elif dx < w * 0.2:
                shade = 228
            else:
                shade = 190
            if abs(dx) < 0.6 and y < top + 2:
                shade = 255
            best = shade if best is None else max(best, shade) if abs(dx) < 1 else best
        return (best, best, best) if best is not None else None
    tex(f"block/crystal_stage{stage}", crystal)
tex("item/paramagnetic_charm_gem", lambda x, y: (240, 240, 245) if (x - 7.5) ** 2 + (y - 7.5) ** 2 < 8 else None)
tex("item/paramagnetic_charm", lambda x, y: (200, 120, 70) if 8 <= (x - 7.5) ** 2 + (y - 7.5) ** 2 < 26 else ((230, 150, 90) if x == 7 and y < 3 else None))

# ---- block models, states, item models ----
for name in METALS:
    ore = f"deepslate_{name}_ore"
    write(A, f"models/block/{ore}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{ore}"}})
    write(A, f"blockstates/{ore}.json", {"variants": {"": {"model": f"{NS}:block/{ore}"}}})
    write(A, f"items/{ore}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/{ore}"}})
write(A, "models/block/lab_bench.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "top": f"{NS}:block/lab_bench_top", "side": f"{NS}:block/lab_bench_side", "bottom": f"{NS}:block/lab_bench_bottom"}})
write(A, "blockstates/lab_bench.json", {"variants": {"": {"model": f"{NS}:block/lab_bench"}}})
write(A, "items/lab_bench.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/lab_bench"}})

ALL = ("north", "south", "east", "west", "up", "down")


def box(f, t, texture, tint=False, faces=ALL):
    d = {}
    for side in faces:
        face = {"texture": texture}
        if tint:
            face["tintindex"] = 0
        d[side] = face
    return {"from": f, "to": t, "faces": d}


for fill in range(4):
    els = []
    if fill >= 1:
        els.append(box([3, 1, 3], [13, 10 if fill == 1 else 6, 13], "#liquid", True))
    if fill >= 2:
        els.append(box([5, 1, 5], [8, 5 + 2 * fill, 8], "#solid", True))
        els.append(box([8.5, 1, 7], [11, 4 + 2 * fill, 10], "#solid", True))
        els.append(box([6, 1, 9], [8, 3 + fill, 11], "#solid", True))
    els.append(box([2, 0, 2], [14, 1, 14], "#glass"))
    els.append(box([2, 1, 2], [14, 12, 3], "#glass"))
    els.append(box([2, 1, 13], [14, 12, 14], "#glass"))
    els.append(box([2, 1, 3], [3, 12, 13], "#glass"))
    els.append(box([13, 1, 3], [14, 12, 13], "#glass"))
    write(A, f"models/block/crystallizer_fill{fill}.json", {"textures": {
        "glass": {"force_translucent": True, "sprite": f"{NS}:block/crystallizer_glass"},
        "liquid": {"force_translucent": True, "sprite": f"{NS}:block/crystallizer_liquid"},
        "solid": f"{NS}:block/crystal_solid", "particle": f"{NS}:block/crystallizer_glass"}, "elements": els})
write(A, "blockstates/crystallizer.json", {"variants": {f"fill={i}": {"model": f"{NS}:block/crystallizer_fill{i}"} for i in range(4)}})
write(A, "items/crystallizer.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/crystallizer_fill1",
                                                "tints": [{"type": "minecraft:constant", "value": -9793576}]}})

for stage in range(5):
    write(A, f"models/block/crystal_stage{stage}.json", {"parent": "minecraft:block/tinted_cross",
                                                         "textures": {"cross": f"{NS}:block/crystal_stage{stage}"}})
write(A, "blockstates/crystal_cluster.json", {"variants": {
    f"active={a},stage={s}": {"model": f"{NS}:block/crystal_stage{s}"} for s in range(5) for a in ("false", "true")}})
write(A, "models/item/crystal_cluster.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:block/crystal_stage3"}})
write(A, "items/crystal_cluster.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/crystal_cluster",
                                                  "tints": [{"type": "minecraft:dye", "default": -1}]}})
write(A, "models/item/paramagnetic_charm.json", {"parent": "minecraft:item/generated", "textures": {
    "layer0": f"{NS}:item/paramagnetic_charm_gem", "layer1": f"{NS}:item/paramagnetic_charm"}})
write(A, "items/paramagnetic_charm.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/paramagnetic_charm",
                                                     "tints": [{"type": "minecraft:dye", "default": -1}]}})
flat = [f"raw_{m}" for m in METALS] + [f"{m}_ingot" for m in METALS] + list(SALT_COLORS) + list(LIGAND_LOOK)
for name in flat:
    write(A, f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{name}"}})
    write(A, f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{name}"}})

# ---- data: loot tables ----
for name in METALS:
    ore = f"deepslate_{name}_ore"
    write(D, f"{NS}/loot_table/blocks/{ore}.json", {"type": "minecraft:block", "random_sequence": f"{NS}:blocks/{ore}", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": f"{NS}:{ore}"},
            {"type": "minecraft:item", "name": f"{NS}:raw_{name}", "modifier": [
                {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                {"type": "minecraft:explosion_decay"}]}]}]}]})
for b in ("lab_bench", "crystallizer"):
    write(D, f"{NS}/loot_table/blocks/{b}.json", {"type": "minecraft:block", "random_sequence": f"{NS}:blocks/{b}", "pools": [{
        "condition": {"type": "minecraft:survives_explosion"}, "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{NS}:{b}"}]}]})

# ---- data: recipes ----


def shapeless(name, ingredients, result, count=1):
    write(D, f"{NS}/recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ingredients,
                                          "result": {"id": result, "count": count}})


def shaped(name, pattern, key, result, count=1):
    write(D, f"{NS}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key,
                                          "result": {"id": result, "count": count}})


for m in METALS:
    for kind, src in (("smelting", f"{NS}:raw_{m}"), ("blasting", f"{NS}:raw_{m}"),
                      ("smelting_ore", f"{NS}:deepslate_{m}_ore"), ("blasting_ore", f"{NS}:deepslate_{m}_ore")):
        t = "minecraft:blasting" if kind.startswith("blasting") else "minecraft:smelting"
        write(D, f"{NS}/recipe/{m}_ingot_from_{kind}.json", {"type": t, "cookingtime": 100 if t.endswith("blasting") else 200,
                                                             "experience": 0.7, "ingredient": src, "result": {"id": f"{NS}:{m}_ingot"}})
# only a water bottle boils down to salt, not any potion: Fabric API's components ingredient checks the contents
WATER_BOTTLE = {"fabric:type": "fabric:components", "base": "minecraft:potion",
                "components": {"minecraft:potion_contents": {"potion": "minecraft:water"}}}
for kind, t, time in (("smelting", "minecraft:smelting", 200), ("campfire", "minecraft:campfire_cooking", 600)):
    write(D, f"{NS}/recipe/sea_salt_from_{kind}.json", {"type": t, "cookingtime": time, "experience": 0.1,
                                                        "ingredient": WATER_BOTTLE, "result": {"id": f"{NS}:sea_salt"}})
shapeless("oxalic_acid", ["minecraft:sugar", "minecraft:redstone"], f"{NS}:oxalic_acid", 2)
shapeless("ammonia_flask", ["minecraft:bone_meal", "minecraft:bone_meal", "minecraft:glass_bottle", "minecraft:coal"], f"{NS}:ammonia_flask")
shapeless("ethylenediamine", [f"{NS}:ammonia_flask", "minecraft:dried_kelp"], f"{NS}:ethylenediamine")
shapeless("phenanthroline", [f"{NS}:ammonia_flask", "minecraft:glow_ink_sac", "minecraft:coal"], f"{NS}:phenanthroline")
shaped("lab_bench", ["GBG", "PPP", "P P"], {"G": "minecraft:glass_bottle", "B": "minecraft:brewing_stand", "P": "#minecraft:planks"}, f"{NS}:lab_bench")
shaped("crystallizer", ["G G", "G G", "IGI"], {"G": "minecraft:glass", "I": "minecraft:iron_ingot"}, f"{NS}:crystallizer")

# ---- data: tags ----
ores = [f"{NS}:deepslate_{m}_ore" for m in METALS]
write(D, "minecraft/tags/block/mineable/pickaxe.json", {"values": ores + [f"{NS}:crystal_cluster"]})
write(D, "minecraft/tags/block/needs_iron_tool.json", {"values": ores})
write(D, "minecraft/tags/block/mineable/axe.json", {"values": [f"{NS}:lab_bench"]})
for m in METALS:
    write(D, f"c/tags/item/ingots/{m}.json", {"values": [f"{NS}:{m}_ingot"]})
    write(D, f"c/tags/item/raw_materials/{m}.json", {"values": [f"{NS}:raw_{m}"]})
    write(D, f"c/tags/item/ores/{m}.json", {"values": [f"{NS}:deepslate_{m}_ore"]})
    write(D, f"c/tags/block/ores/{m}.json", {"values": [f"{NS}:deepslate_{m}_ore"]})

# ---- data: worldgen (deepslate depths) ----
for m, count in (("nickel", 6), ("cobalt", 5), ("chromium", 4)):
    write(D, f"{NS}/worldgen/feature/ore_{m}.json", {"type": "minecraft:ore", "size": 8, "discard_chance_on_air_exposure": 0.0, "targets": [
        {"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"},
         "state": f"{NS}:deepslate_{m}_ore"}]})
    write(D, f"{NS}/worldgen/placed_feature/ore_{m}.json", {"feature": f"{NS}:ore_{m}", "placement": [
        {"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": -64},
                                                      "max_inclusive": {"absolute": 8}}},
        {"type": "minecraft:biome"}]})
print("ligand lab assets written")
