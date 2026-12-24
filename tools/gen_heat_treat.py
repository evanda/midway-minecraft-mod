#!/usr/bin/env python3
"""Writes Heat Treat's textures, models, blockstates, item models, loot tables, recipes, tags, worldgen and English text."""
import json
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "heat-treat/src/main/resources/assets/heat_treat"
D = ROOT / "heat-treat/src/main/resources/data"
NS = "heat_treat"


def write(base, rel, data):
    p = base / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n")


def save(img, rel):
    p = A / "textures" / f"{rel}.png"
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)


def tex(rel, fn, size=(16, 16)):
    img = Image.new("RGBA", size, (0, 0, 0, 0))
    for y in range(size[1]):
        for x in range(size[0]):
            c = fn(x, y)
            if c:
                img.putpixel((x, y), c if len(c) == 4 else (*c, 255))
    save(img, rel)


def h(x, y, s=0):
    return (x * 73856093 ^ y * 19349663 ^ s * 83492791) & 0xFFFF


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


STONE = [(125, 125, 125), (112, 112, 112), (138, 138, 138)]
DEEP = [(72, 72, 78), (60, 60, 66), (84, 84, 90)]
ORES = {"tin": (210, 215, 220), "zinc": (160, 190, 175)}
METAL = {"bronze": (205, 127, 50), "brass": (220, 185, 75), "cupronickel": (200, 190, 180), "mild_steel": (150, 155, 160),
         "medium_carbon_steel": (130, 135, 142), "high_carbon_steel": (105, 110, 120), "stainless_steel": (215, 220, 226),
         "cobalt_chrome": (150, 165, 205), "tin": ORES["tin"], "zinc": ORES["zinc"]}

for ore, col in ORES.items():
    for prefix, base in (("", STONE), ("deepslate_", DEEP)):
        tex(f"block/{prefix}{ore}_ore", lambda x, y, c=col, b=base: shade(c, 0.85 + (h(x, y, 2) % 3) * 0.1)
            if h(x // 2, y // 2, 7) % 7 == 0 and 1 < x < 15 and 1 < y < 15 else b[h(x, y) % 3])
    dark = shade(col, 0.7)
    tex(f"item/raw_{ore}", lambda x, y, c=col, d=dark: (c if h(x, y, 3) % 3 else d) if (x - 7.5) ** 2 + (y - 8) ** 2 < 30 else None)


def ingot(c):
    hi, d = shade(c, 1.25), shade(c, 0.7)
    return lambda x, y: ((hi if y == 6 else c if y < 10 else d) if 5 <= y <= 11 and 2 + (11 - y) // 2 <= x <= 13 - (11 - y) // 2 else None)


for name in ("tin", "zinc", "bronze", "brass", "cupronickel", "mild_steel", "medium_carbon_steel", "high_carbon_steel",
             "stainless_steel", "cobalt_chrome"):
    tex(f"item/{name}_ingot", ingot(METAL[name]))
tex("item/steel_scrap", lambda x, y: (shade((120, 110, 100), 0.8 + (h(x, y) % 5) * 0.08) if h(x // 2, y // 2, 4) % 3 and 3 < x < 13 and 5 < y < 13 else None))


def bottle(c):
    def f(x, y):
        if 6 <= x <= 9 and 2 <= y <= 5:
            return (200, 220, 230, 160) if y > 2 else (150, 110, 70)
        if 6 <= y <= 14 and abs(x - 7.5) <= min(4.5, (y - 4) * 1.2):
            return (*c, 235) if y >= 8 else (200, 220, 230, 160)
        return None
    return f


tex("item/quench_oil", bottle((200, 140, 40)))
for name in ("bronze", "brass", "cupronickel", "steel"):
    c = METAL["medium_carbon_steel" if name == "steel" else name]
    tex(f"block/{name}_block", lambda x, y, c=c: shade(c, 0.7) if x in (0, 15) or y in (0, 15) or x == 8 or y == 8
        else shade(c, 1.15) if x in (1, 9) or y in (1, 9) else shade(c, 0.95 + (h(x, y) % 3) * 0.04))

# crucible, forge, oil
CLAY = (176, 100, 64)
tex("block/crucible_side", lambda x, y: shade(CLAY, 0.85 + (h(x, y) % 4) * 0.06) if y not in (0, 15) else shade(CLAY, 0.7))
tex("block/crucible_inside", lambda x, y: shade((60, 40, 30), 0.9 + (h(x, y) % 3) * 0.08))
tex("block/crucible_solid", lambda x, y: shade((150, 140, 130), 0.8 + (h(x // 2, y // 2, 3) % 4) * 0.1))
tex("block/crucible_molten", lambda x, y: (255, 140 + h(x, y, 5) % 80, 30))
BRICK, MORTAR = (110, 108, 106), (70, 68, 66)


def brick(x, y):
    row = y // 4
    off = 4 if row % 2 else 0
    if y % 4 == 3 or (x + off) % 8 == 7:
        return MORTAR
    return shade(BRICK, 0.9 + (h((x + off) // 8, row) % 3) * 0.08)


tex("block/forge_side", brick)
for lit in (False, True):
    suffix = "_on" if lit else ""

    def front(x, y, lit=lit):
        if 3 <= x <= 12 and 6 <= y <= 12:
            if not lit:
                return (25, 22, 20)
            return (255, 120 + h(x, y, 1) % 100, 20) if y >= 9 else (200, 60, 20)
        return brick(x, y)
    tex(f"block/forge_front{suffix}", front)

    def top(x, y, lit=lit):
        if x in (0, 15) or y in (0, 15):
            return MORTAR
        if x in (1, 14) or y in (1, 14):
            return BRICK
        v = h(x, y, 9) % 5
        if lit and v < 2:
            return (230, 80 + v * 60, 20)
        return shade((40, 38, 36), 0.8 + v * 0.1)
    tex(f"block/forge_top{suffix}", top)
tex("block/oil_still", lambda x, y: shade((190, 130, 40), 0.9 + (h(x, y) % 3) * 0.06))

# tools
SHAPES = {
    "pickaxe": ["................", "....HHHHHHH.....", "..HHhhhhhhhHH...", ".Hhh.....SShhH..", ".Hh.....SS..hhH.", "Hh.....SS....hH.",
                "H.....SS......H.", ".....SS.......H.", "....SS..........", "...SS...........", "..SS............", ".SS.............",
                "SS..............", "S...............", "................", "................"],
    "axe": ["................", "........HHHHH...", ".......HhhhhhH..", "......HhhhhhhhH.", "......SHhhhhhhH.", ".....SS.HhhhhhH.",
            "....SS...HhhhH..", "...SS.....HHH...", "..SS............", ".SS.............", "SS..............", "S...............",
            "................", "................", "................", "................"],
    "shovel": ["................", "..........HHH...", ".........HhhhH..", "........HhhhhhH.", "........HhhhhhH.", ".........HhhhH..",
               "........S.HHH...", ".......SS.......", "......SS........", ".....SS.........", "....SS..........", "...SS...........",
               "..SS............", ".SS.............", "SS..............", "................"],
    "hoe": ["................", "......HHHHHHH...", ".....HhhhhhSSH..", "..........SS....", ".........SS.....", "........SS......",
            ".......SS.......", "......SS........", ".....SS.........", "....SS..........", "...SS...........", "..SS............",
            ".SS.............", "SS..............", "................", "................"],
    "sword": ["................", ".............HH.", "............HhH.", "...........HhH..", "..........HhH...", ".........HhH....",
              "........HhH.....", ".......HhH......", "......HhH.......", "..G..HhH........", "...GHhH.........", "....GH..........",
              "...SSG..........", "..SS..G.........", ".SS.............", "SS..............."[:16]],
}
STICK, STICK_D = (137, 103, 58), (100, 74, 40)
TOOL_METALS = {"bronze": METAL["bronze"], "steel": (165, 170, 176), "stainless_steel": METAL["stainless_steel"], "cobalt_chrome": METAL["cobalt_chrome"]}
GLOWS = [("dull_red", 475, (150, 30, 20)), ("cherry_red", 650, (215, 45, 25)), ("orange", 780, (255, 125, 25)), ("yellow", 900, (255, 225, 100))]


def blend(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))


def tool_tex(rel, kind, metal_col, glow=None):
    rows = SHAPES[kind]

    def f(x, y):
        ch = rows[y][x]
        if ch == ".":
            return None
        if ch == "S":
            return STICK if (x + y) % 3 else STICK_D
        c = metal_col if ch == "H" else shade(metal_col, 0.72) if ch == "h" else shade(metal_col, 0.6)
        if ch == "H" and (y < 3 or x < 2):
            c = shade(metal_col, 1.15)
        if glow:
            c = blend(c, glow, 0.8)
        return c
    tex(rel, f)


TREATABLE = ("steel", "stainless_steel")
for metal, col in TOOL_METALS.items():
    for kind in SHAPES:
        name = f"{metal}_{kind}"
        tool_tex(f"item/{name}", kind, col)
        write(A, f"models/item/{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/{name}"}})
        base = {"type": "minecraft:model", "model": f"{NS}:item/{name}"}
        if metal in TREATABLE:
            entries = []
            for gname, threshold, gcol in GLOWS:
                tool_tex(f"item/hot/{name}_{gname}", kind, col, gcol)
                write(A, f"models/item/hot/{name}_{gname}.json", {"parent": "minecraft:item/handheld",
                                                                  "textures": {"layer0": f"{NS}:item/hot/{name}_{gname}"}})
                entries.append({"threshold": threshold, "model": {"type": "minecraft:model", "model": f"{NS}:item/hot/{name}_{gname}"}})
            write(A, f"items/{name}.json", {"model": {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data",
                                                      "index": 0, "entries": entries, "fallback": base}})
        else:
            write(A, f"items/{name}.json", {"model": base})

# armor icons
ARMOR = (165, 170, 176)
ARMOR_ICONS = {
    "helmet": ["................", "................", "................", "....HHHHHHHH....", "...HhhhhhhhhH...", "...Hh......hH...",
               "...Hh......hH...", "...HH......HH...", "................", "................", "................", "................",
               "................", "................", "................", "................"],
    "chestplate": ["................", "..HHH......HHH..", "..HhHHHHHHHHhH..", "..HhhhhhhhhhhH..", "..HHhhhhhhhhHH..", "....Hhhhhhhh....",
                   "....Hhhhhhhh....", "....Hhhhhhhh....", "....Hhhhhhhh....", "....Hhhhhhhh....", "....HHHHHHHH....", "................",
                   "................", "................", "................", "................"],
    "leggings": ["................", "...HHHHHHHHHH...", "...HhhhhhhhhH...", "...Hhhh..hhhH...", "...Hhh....hhH...", "...Hhh....hhH...",
                 "...Hhh....hhH...", "...Hhh....hhH...", "...Hhh....hhH...", "...HHH....HHH...", "................", "................",
                 "................", "................", "................", "................"],
    "boots": ["................", "................", "................", "................", "................", "...HhH....HhH...",
              "...HhH....HhH...", "...HhH....HhH...", "..HHhH....HhHH..", "..HhhH....HhhH..", "..HHHH....HHHH..", "................",
              "................", "................", "................", "................"],
}
for piece, rows in ARMOR_ICONS.items():
    tex(f"item/steel_{piece}", lambda x, y, r=rows: None if r[y][x] == "." else (shade(ARMOR, 1.1) if r[y][x] == "H" else shade(ARMOR, 0.75)))
    write(A, f"models/item/steel_{piece}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/steel_{piece}"}})
    write(A, f"items/steel_{piece}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/steel_{piece}"}})


def armor_layer(rel, rects):
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    for (u0, v0, u1, v1) in rects:
        for v in range(v0, v1):
            for u in range(u0, u1):
                edge = u in (u0, u1 - 1) or v in (v0, v1 - 1)
                c = shade(ARMOR, 0.7) if edge else shade(ARMOR, 0.95 + (h(u, v) % 3) * 0.05)
                if (u - u0) % 4 == 1 and (v - v0) % 6 == 1 and not edge:
                    c = shade(ARMOR, 1.25)
                img.putpixel((u, v), (*c, 255))
    save(img, rel)


# humanoid layer: head (0,0,32,16), body (16,16,40,32), arms (40,16,56,32), boots on the lower legs (0,25,16,32) and leg tops/bottoms
armor_layer("entity/equipment/humanoid/steel", [(0, 0, 32, 16), (16, 16, 40, 32), (40, 16, 56, 32), (0, 25, 16, 32), (4, 16, 12, 20)])
# leggings layer: legs (0,16,16,32) and the waist band of the body (16,26,40,32)
armor_layer("entity/equipment/humanoid_leggings/steel", [(0, 16, 16, 32), (16, 26, 40, 32), (20, 16, 28, 20)])
write(A, "equipment/steel.json", {"layers": {"humanoid": [{"texture": f"{NS}:steel"}], "humanoid_leggings": [{"texture": f"{NS}:steel"}]}})

# ---- block models and states ----


def cube(name, texture=None):
    write(A, f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{texture or name}"}})
    write(A, f"blockstates/{name}.json", {"variants": {"": {"model": f"{NS}:block/{name}"}}})
    write(A, f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/{name}"}})


for ore in ORES:
    cube(f"{ore}_ore")
    cube(f"deepslate_{ore}_ore")
for b in ("bronze", "brass", "cupronickel", "steel"):
    cube(f"{b}_block")

ALL = ("north", "south", "east", "west", "up", "down")


def box(f, t, faces):
    return {"from": f, "to": t, "faces": {k: {"texture": v} for k, v in faces.items()}}


for i, content in enumerate(("none", "solid", "molten")):
    side = "#side"
    els = [box([2, 0, 2], [14, 1, 14], {k: side for k in ALL}),
           box([2, 1, 2], [14, 12, 3], {k: side for k in ALL}), box([2, 1, 13], [14, 12, 14], {k: side for k in ALL}),
           box([2, 1, 3], [3, 12, 13], {k: side for k in ALL}), box([13, 1, 3], [14, 12, 13], {k: side for k in ALL}),
           box([3, 1, 3], [13, 1.01, 13], {"up": "#inside"})]
    if content != "none":
        els.append(box([3, 1, 3], [13, 8 if content == "solid" else 9, 13], {"up": f"#{content}", "north": "#inside", "south": "#inside",
                                                                            "east": "#inside", "west": "#inside"}))
    write(A, f"models/block/alloy_crucible_{content}.json", {"textures": {"side": f"{NS}:block/crucible_side", "inside": f"{NS}:block/crucible_inside",
                                                                          "solid": f"{NS}:block/crucible_solid", "molten": f"{NS}:block/crucible_molten",
                                                                          "particle": f"{NS}:block/crucible_side"}, "elements": els})
write(A, "blockstates/alloy_crucible.json", {"variants": {f"contents={i}": {"model": f"{NS}:block/alloy_crucible_{c}"}
                                                          for i, c in enumerate(("none", "solid", "molten"))}})
write(A, "items/alloy_crucible.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/alloy_crucible_none"}})

for lit in (False, True):
    s = "_on" if lit else ""
    write(A, f"models/block/forge{s}.json", {"parent": "minecraft:block/orientable", "textures": {
        "top": f"{NS}:block/forge_top{s}", "front": f"{NS}:block/forge_front{s}", "side": f"{NS}:block/forge_side"}})
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
write(A, "blockstates/forge.json", {"variants": {f"facing={f},lit={str(l).lower()}": {"model": f"{NS}:block/forge{'_on' if l else ''}", **({"y": r} if r else {})}
                                                 for f, r in ROT.items() for l in (False, True)}})
write(A, "items/forge.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/forge"}})

for lvl, tmpl in ((1, "template_cauldron_level1"), (2, "template_cauldron_level2"), (3, "template_cauldron_full")):
    write(A, f"models/block/oil_cauldron_level{lvl}.json", {"parent": f"minecraft:block/{tmpl}", "textures": {
        "bottom": "minecraft:block/cauldron_bottom", "content": f"{NS}:block/oil_still", "inside": "minecraft:block/cauldron_inner",
        "particle": "minecraft:block/cauldron_side", "side": "minecraft:block/cauldron_side", "top": "minecraft:block/cauldron_top"}})
write(A, "blockstates/oil_cauldron.json", {"variants": {f"level={l}": {"model": f"{NS}:block/oil_cauldron_level{l}"} for l in (1, 2, 3)}})

FLAT = ["raw_tin", "raw_zinc", "steel_scrap", "quench_oil"] + [f"{n}_ingot" for n in ("tin", "zinc", "bronze", "brass", "cupronickel", "mild_steel",
                                                                                      "medium_carbon_steel", "high_carbon_steel", "stainless_steel", "cobalt_chrome")]
for name in FLAT:
    write(A, f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{name}"}})
    write(A, f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{name}"}})

# ---- loot tables ----


def self_drop(b):
    write(D, f"{NS}/loot_table/blocks/{b}.json", {"type": "minecraft:block", "random_sequence": f"{NS}:blocks/{b}", "pools": [{
        "condition": {"type": "minecraft:survives_explosion"}, "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{NS}:{b}"}]}]})


for ore in ORES:
    for prefix in ("", "deepslate_"):
        b = f"{prefix}{ore}_ore"
        write(D, f"{NS}/loot_table/blocks/{b}.json", {"type": "minecraft:block", "random_sequence": f"{NS}:blocks/{b}", "pools": [{
            "rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
                {"type": "minecraft:item", "condition": "minecraft:tool/can_silk_touch", "name": f"{NS}:{b}"},
                {"type": "minecraft:item", "name": f"{NS}:raw_{ore}", "modifier": [
                    {"type": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                    {"type": "minecraft:explosion_decay"}]}]}]}]})
for b in ("bronze_block", "brass_block", "cupronickel_block", "steel_block", "alloy_crucible", "forge"):
    self_drop(b)
write(D, f"{NS}/loot_table/blocks/oil_cauldron.json", {"type": "minecraft:block", "random_sequence": f"{NS}:blocks/oil_cauldron", "pools": [{
    "condition": {"type": "minecraft:survives_explosion"}, "rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:cauldron"}]}]})

# ---- recipes ----


def recipe(name, data):
    write(D, f"{NS}/recipe/{name}.json", data)


def shaped(name, pattern, key, result, count=1, components=None, category="misc"):
    r = {"id": result, "count": count}
    if components:
        r["components"] = components
    recipe(name, {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern, "key": key, "result": r})


def shapeless(name, ingredients, result, count=1):
    recipe(name, {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ingredients, "result": {"id": result, "count": count}})


def cook(name, ingredient, result, xp=0.7):
    recipe(f"{name}_smelting", {"type": "minecraft:smelting", "cookingtime": 200, "experience": xp, "ingredient": ingredient, "result": {"id": result}})
    recipe(f"{name}_blasting", {"type": "minecraft:blasting", "cookingtime": 100, "experience": xp, "ingredient": ingredient, "result": {"id": result}})


for ore in ORES:
    cook(f"{ore}_ingot_from_raw", f"{NS}:raw_{ore}", f"{NS}:{ore}_ingot")
    cook(f"{ore}_ingot_from_ore", f"{NS}:{ore}_ore", f"{NS}:{ore}_ingot")
    cook(f"{ore}_ingot_from_deepslate_ore", f"{NS}:deepslate_{ore}_ore", f"{NS}:{ore}_ingot")
cook("mild_steel_from_scrap", f"{NS}:steel_scrap", f"{NS}:mild_steel_ingot", 0.1)
for b, ing in (("bronze", "bronze_ingot"), ("brass", "brass_ingot"), ("cupronickel", "cupronickel_ingot"), ("steel", "medium_carbon_steel_ingot")):
    shaped(f"{b}_block", ["###", "###", "###"], {"#": f"{NS}:{ing}"}, f"{NS}:{b}_block", category="building")
    shapeless(f"{ing}_from_{b}_block", [f"{NS}:{b}_block"], f"{NS}:{ing}", 9)
TOOL_PATTERNS = {"pickaxe": ["###", " | ", " | "], "axe": ["##", "#|", " |"], "shovel": ["#", "|", "|"], "hoe": ["##", " |", " |"],
                 "sword": ["#", "#", "|"]}
for kind, pat in TOOL_PATTERNS.items():
    for metal, ing in (("bronze", "bronze_ingot"), ("stainless_steel", "stainless_steel_ingot"), ("cobalt_chrome", "cobalt_chrome_ingot")):
        shaped(f"{metal}_{kind}", pat, {"#": f"{NS}:{ing}", "|": "minecraft:stick"}, f"{NS}:{metal}_{kind}", category="equipment")
    for carbon, ing in (("low", "mild_steel_ingot"), ("medium", "medium_carbon_steel_ingot"), ("high", "high_carbon_steel_ingot")):
        shaped(f"steel_{kind}_{carbon}_carbon", pat, {"#": f"{NS}:{ing}", "|": "minecraft:stick"}, f"{NS}:steel_{kind}",
               components={f"{NS}:heat": {"carbon": carbon}}, category="equipment")
for piece, pat in (("helmet", ["###", "# #"]), ("chestplate", ["# #", "###", "###"]), ("leggings", ["###", "# #", "# #"]), ("boots", ["# #", "# #"])):
    shaped(f"steel_{piece}", pat, {"#": f"#{NS}:steel_ingots"}, f"{NS}:steel_{piece}", category="equipment")
shaped("alloy_crucible", ["B B", "B B", "BBB"], {"B": "minecraft:brick"}, f"{NS}:alloy_crucible")
shaped("forge", ["BIB", "BFB", "BBB"], {"B": "minecraft:bricks", "I": "minecraft:iron_bars", "F": "minecraft:furnace"}, f"{NS}:forge")
shapeless("quench_oil", ["minecraft:glass_bottle", "minecraft:wheat_seeds", "minecraft:wheat_seeds", "minecraft:wheat_seeds", "minecraft:wheat_seeds"],
          f"{NS}:quench_oil")

# ---- tags ----
STEEL_INGOTS = [f"{NS}:mild_steel_ingot", f"{NS}:medium_carbon_steel_ingot", f"{NS}:high_carbon_steel_ingot"]
write(D, f"{NS}/tags/item/steel_ingots.json", {"values": STEEL_INGOTS})
write(D, f"{NS}/tags/item/bronze_tool_materials.json", {"values": [f"{NS}:bronze_ingot"]})
write(D, f"{NS}/tags/item/stainless_tool_materials.json", {"values": [f"{NS}:stainless_steel_ingot"]})
write(D, f"{NS}/tags/item/cobalt_chrome_tool_materials.json", {"values": [f"{NS}:cobalt_chrome_ingot"]})
for kind, tag in (("pickaxe", "pickaxes"), ("axe", "axes"), ("shovel", "shovels"), ("hoe", "hoes"), ("sword", "swords")):
    write(D, f"minecraft/tags/item/{tag}.json", {"values": [f"{NS}:{m}_{kind}" for m in TOOL_METALS]})
for piece, tag in (("helmet", "head_armor"), ("chestplate", "chest_armor"), ("leggings", "leg_armor"), ("boots", "foot_armor")):
    write(D, f"minecraft/tags/item/{tag}.json", {"values": [f"{NS}:steel_{piece}"]})
ores = [f"{NS}:{p}{o}_ore" for o in ORES for p in ("", "deepslate_")]
blocks = [f"{NS}:{b}_block" for b in ("bronze", "brass", "cupronickel", "steel")]
write(D, "minecraft/tags/block/mineable/pickaxe.json", {"values": ores + blocks + [f"{NS}:forge", f"{NS}:oil_cauldron", f"{NS}:alloy_crucible"]})
write(D, "minecraft/tags/block/needs_stone_tool.json", {"values": ores + blocks})
for o in ORES:
    write(D, f"c/tags/item/ingots/{o}.json", {"values": [f"{NS}:{o}_ingot"]})
    write(D, f"c/tags/item/raw_materials/{o}.json", {"values": [f"{NS}:raw_{o}"]})
    write(D, f"c/tags/item/ores/{o}.json", {"values": [f"{NS}:{o}_ore", f"{NS}:deepslate_{o}_ore"]})
    write(D, f"c/tags/block/ores/{o}.json", {"values": [f"{NS}:{o}_ore", f"{NS}:deepslate_{o}_ore"]})
for a in ("bronze", "brass", "cupronickel", "stainless_steel", "cobalt_chrome"):
    write(D, f"c/tags/item/ingots/{a}.json", {"values": [f"{NS}:{a}_ingot"]})
write(D, "c/tags/item/ingots/steel.json", {"values": STEEL_INGOTS})

# ---- worldgen ----
for o, size, count, lo, hi in (("tin", 9, 10, -16, 96), ("zinc", 8, 6, -48, 48)):
    write(D, f"{NS}/worldgen/feature/ore_{o}.json", {"type": "minecraft:ore", "size": size, "discard_chance_on_air_exposure": 0.0, "targets": [
        {"state": f"{NS}:{o}_ore", "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"}},
        {"state": f"{NS}:deepslate_{o}_ore", "target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"}}]})
    write(D, f"{NS}/worldgen/placed_feature/ore_{o}.json", {"feature": f"{NS}:ore_{o}", "placement": [
        {"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}},
        {"type": "minecraft:biome"}]})

# ---- English ----
L = {"itemGroup.heat_treat": "Heat Treat"}


def title(s):
    return " ".join(w.capitalize() for w in s.split("_"))


for o in ORES:
    L[f"block.{NS}.{o}_ore"] = f"{title(o)} Ore"
    L[f"block.{NS}.deepslate_{o}_ore"] = f"Deepslate {title(o)} Ore"
    L[f"item.{NS}.raw_{o}"] = f"Raw {title(o)}"
for n in ("tin", "zinc", "bronze", "brass", "cupronickel", "stainless_steel", "cobalt_chrome"):
    L[f"item.{NS}.{n}_ingot"] = f"{title(n).replace('Cobalt Chrome', 'Cobalt-Chrome')} Ingot"
L.update({
    f"item.{NS}.mild_steel_ingot": "Mild Steel Ingot", f"item.{NS}.medium_carbon_steel_ingot": "Medium-Carbon Steel Ingot",
    f"item.{NS}.high_carbon_steel_ingot": "High-Carbon Steel Ingot", f"item.{NS}.steel_scrap": "Steel Scrap",
    f"item.{NS}.quench_oil": "Bottle of Quench Oil",
    f"block.{NS}.bronze_block": "Block of Bronze", f"block.{NS}.brass_block": "Block of Brass",
    f"block.{NS}.cupronickel_block": "Block of Cupronickel", f"block.{NS}.steel_block": "Block of Steel",
    f"block.{NS}.alloy_crucible": "Alloy Crucible", f"block.{NS}.forge": "Forge", f"block.{NS}.oil_cauldron": "Quench Oil Cauldron",
})
for m in TOOL_METALS:
    for k in SHAPES:
        L[f"item.{NS}.{m}_{k}"] = f"{title(m).replace('Cobalt Chrome', 'Cobalt-Chrome')} {title(k)}"
for p in ARMOR_ICONS:
    L[f"item.{NS}.steel_{p}"] = f"Steel {title(p)}"
L.update({
    f"{NS}.tooltip.bronze_ingot": "Crucible: 3 copper : 1 tin",
    f"{NS}.tooltip.brass_ingot": "Crucible: 2 copper : 1 zinc",
    f"{NS}.tooltip.cupronickel_ingot": "Crucible: 3 copper : 1 nickel. Never corrodes",
    f"{NS}.tooltip.mild_steel_ingot": "About 0.2% carbon. Crucible: 8 iron : 1 coal",
    f"{NS}.tooltip.medium_carbon_steel_ingot": "About 0.5% carbon. Crucible: 8 iron : 2 coal",
    f"{NS}.tooltip.high_carbon_steel_ingot": "About 0.9% carbon. Crucible: 8 iron : 3 coal",
    f"{NS}.tooltip.stainless_steel_ingot": "Crucible: 7 steel : 2 chromium : 1 nickel",
    f"{NS}.tooltip.cobalt_chrome_ingot": "Crucible: 2 cobalt : 1 chromium. Tools survive fire and lava",
    f"{NS}.tooltip.scrap": "A cracked quench. Smelt it back into mild steel",
    f"{NS}.tooltip.quench_oil": "Use on an empty cauldron. Oil quenches gently: fewer cracks, a little less hardness",
    f"{NS}.tooltip.carbon.low": "Mild steel, about 0.2% carbon",
    f"{NS}.tooltip.carbon.medium": "Medium-carbon steel, about 0.5% carbon",
    f"{NS}.tooltip.carbon.high": "High-carbon steel, about 0.9% carbon",
    f"{NS}.tooltip.state": "%s: %s",
    f"{NS}.tooltip.tempered": "Tempered (%s)",
    f"{NS}.tooltip.props": "Hardness %s, toughness %s",
    f"{NS}.tooltip.brittle": "Brittle: may chip on stone. Temper it",
    f"{NS}.state.as_forged": "As forged", f"{NS}.state.quenched": "Quenched", f"{NS}.state.annealed": "Annealed",
    f"{NS}.state.tempered": "Tempered",
    f"{NS}.temper.straw": "straw", f"{NS}.temper.bronze": "bronze", f"{NS}.temper.purple": "purple", f"{NS}.temper.blue": "blue",
    f"{NS}.temper.none": "none",
    f"{NS}.micro.ferrite_pearlite": "ferrite and pearlite", f"{NS}.micro.martensite": "martensite",
    f"{NS}.micro.tempered_martensite": "tempered martensite",
    f"{NS}.glow.none": "no glow", f"{NS}.glow.dull_red": "dull red", f"{NS}.glow.cherry_red": "cherry red",
    f"{NS}.glow.orange": "orange", f"{NS}.glow.yellow": "yellow",
    f"{NS}.medium.water": "water", f"{NS}.medium.oil": "oil",
    f"{NS}.chipped": "Your brittle tool chipped",
    f"{NS}.forge.status": "%s: %s°C, %s (%s)",
    f"{NS}.forge.temper_colour": "%s temper colour", f"{NS}.forge.over_tempered": "past blue: over-tempered, going soft",
    f"{NS}.forge.lit": "fire lit", f"{NS}.forge.out": "fire out, cooling slowly",
    f"{NS}.forge.full": "The forge has all the fuel it can hold.",
    f"{NS}.forge.occupied": "Something is already in the forge. Take it out with an empty hand.",
    f"{NS}.forge.empty": "Forge: add coal or charcoal, then a steel tool. Take the tool out with an empty hand.",
    f"{NS}.forge.empty_lit": "Forge lit (%s seconds of fuel). Put a steel tool in.",
    f"{NS}.quench.hardened": "Quenched in %s: martensite. Hardness %s, toughness %s. Temper it to make it tougher",
    f"{NS}.quench.cracked": "The tool cracked in the %s. High-carbon steel is safer in oil.",
    f"{NS}.quench.too_cool": "Too cool to harden. Get it above 760°C (cherry red) first",
    f"{NS}.crucible.full": "The crucible is full.",
    f"{NS}.crucible.empty": "Alloy Crucible: add metals in an alloy's ratio (sneak to add a stack), put fire under it, then use it with an empty hand to pour.",
    f"{NS}.crucible.needs_heat": "It needs fire, lava, a magma block or a lit campfire underneath.",
    f"{NS}.crucible.melting": "Melting, %s%%",
    f"{NS}.crucible.poured": "Poured %s %s",
    f"{NS}.crucible.no_match": "No alloy matches %s. Sneak-use with an empty hand to tip it out.",
    f"{NS}.crucible.no_match_hint": "No alloy matches %s. %s needs %s. Add more, or sneak-use with an empty hand to tip it out.",
    f"{NS}.alloy.bronze": "Bronze", f"{NS}.alloy.brass": "Brass", f"{NS}.alloy.cupronickel": "Cupronickel",
    f"{NS}.alloy.mild_steel": "Mild steel", f"{NS}.alloy.medium_carbon_steel": "Medium-carbon steel",
    f"{NS}.alloy.high_carbon_steel": "High-carbon steel", f"{NS}.alloy.stainless_steel": "Stainless steel",
    f"{NS}.alloy.cobalt_chrome": "Cobalt-chrome",
})
for o in ORES:
    L[f"tag.item.c.ingots.{o}"] = f"{title(o)} Ingots"
    L[f"tag.item.c.raw_materials.{o}"] = f"Raw {title(o)}"
    L[f"tag.item.c.ores.{o}"] = f"{title(o)} Ores"
for a in ("bronze", "brass", "cupronickel", "stainless_steel", "cobalt_chrome", "steel"):
    L[f"tag.item.c.ingots.{a}"] = f"{title(a).replace('Cobalt Chrome', 'Cobalt-Chrome')} Ingots"
L[f"tag.item.{NS}.steel_ingots"] = "Steel Ingots"
L[f"tag.item.{NS}.bronze_tool_materials"] = "Bronze Tool Materials"
L[f"tag.item.{NS}.stainless_tool_materials"] = "Stainless Tool Materials"
L[f"tag.item.{NS}.cobalt_chrome_tool_materials"] = "Cobalt-Chrome Tool Materials"
# gen_help.py merges the advancement strings into this file; keep them so either script can run first
_lang = A / "lang/en_us.json"
if _lang.exists():
    L.update({k: v for k, v in json.loads(_lang.read_text()).items() if k.startswith(f"advancements.{NS}.") and k not in L})
write(A, "lang/en_us.json", L)
print("heat treat assets written:", len(L), "strings")
