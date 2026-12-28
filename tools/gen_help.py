#!/usr/bin/env python3
"""Writes the in-game help: guide chapters, guide diagrams, advancement trails and their English text, for all three mods."""
import json
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
MODS = {"midway_misc": "midway-misc-mods", "ligand_lab": "ligand-lab", "heat_treat": "heat-treat"}


def assets(ns):
    return ROOT / MODS[ns] / "src/main/resources/assets" / ns


def data(ns):
    return ROOT / MODS[ns] / "src/main/resources/data" / ns


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n")


def merge_lang(ns, entries):
    p = assets(ns) / "lang/en_us.json"
    d = json.loads(p.read_text()) if p.exists() else {}
    d.update(entries)
    write(p, d)


# ---------- guide item ----------
img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
dr = ImageDraw.Draw(img)
dr.rectangle([3, 2, 12, 13], fill=(120, 40, 30, 255))
dr.rectangle([4, 3, 12, 12], fill=(150, 55, 40, 255))
dr.rectangle([3, 2, 4, 13], fill=(90, 30, 20, 255))
dr.rectangle([12, 3, 13, 13], fill=(235, 225, 200, 255))
dr.rectangle([6, 5, 10, 7], fill=(220, 190, 90, 255))
dr.point([(8, 9), (7, 10), (9, 10)], fill=(220, 190, 90, 255))
p = assets("midway_misc") / "textures/item/guide.png"
p.parent.mkdir(parents=True, exist_ok=True)
img.save(p)
write(assets("midway_misc") / "models/item/guide.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "midway_misc:item/guide"}})
write(assets("midway_misc") / "items/guide.json", {"model": {"type": "minecraft:model", "model": "midway_misc:item/guide"}})
write(data("midway_misc") / "recipe/guide.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
                                                 "ingredients": ["minecraft:book", "minecraft:iron_nugget"], "result": {"id": "midway_misc:guide"}})

# ---------- diagrams ----------


def diagram(ns, name, w, h, draw):
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    draw(ImageDraw.Draw(im))
    p = assets(ns) / f"textures/guide/{name}.png"
    p.parent.mkdir(parents=True, exist_ok=True)
    im.save(p)


def rail_gap(d):
    # side view: rails, one missing, a cart arc over it
    for i in range(7):
        x = 6 + i * 24
        if i == 3:
            continue
        d.rectangle([x, 40, x + 22, 43], fill=(120, 120, 125, 255))
        for t in range(3):
            d.rectangle([x + 2 + t * 8, 44, x + 5 + t * 8, 47], fill=(110, 80, 50, 255))
    d.rectangle([0, 48, 179, 51], fill=(100, 85, 60, 255))
    d.arc([50, 18, 130, 66], 200, 340, fill=(40, 40, 40, 255), width=2)
    d.rectangle([78, 22, 96, 32], fill=(20, 20, 22, 255))
    d.rectangle([80, 32, 84, 35], fill=(40, 40, 40, 255))
    d.rectangle([90, 32, 94, 35], fill=(40, 40, 40, 255))


diagram("midway_misc", "rail_gap", 180, 56, rail_gap)

SERIES = [("Cl", (168, 200, 58)), ("ox", (200, 200, 200)), ("H2O", (126, 200, 227)), ("NH3", (58, 47, 214)), ("en", (74, 42, 192)),
          ("phen", (200, 32, 42))]


def spectro(d):
    for i, (_, col) in enumerate(SERIES):
        x = 6 + i * 40
        d.rectangle([x, 4, x + 32, 24], fill=(*col, 255), outline=(60, 50, 40, 255))
    d.line([6, 34, 240, 34], fill=(60, 50, 40, 255), width=2)
    d.polygon([(240, 30), (248, 34), (240, 38)], fill=(60, 50, 40, 255))


diagram("ligand_lab", "spectrochemical", 252, 40, spectro)
TEMPERS = [("straw", (225, 200, 120)), ("bronze", (190, 130, 60)), ("purple", (120, 60, 140)), ("blue", (60, 90, 190))]


def tempers(d):
    for i, (_, col) in enumerate(TEMPERS):
        x = 8 + i * 60
        d.rectangle([x, 4, x + 52, 22], fill=(*col, 255), outline=(60, 50, 40, 255))
    d.line([8, 30, 240, 30], fill=(60, 50, 40, 255), width=2)
    d.polygon([(240, 26), (248, 30), (240, 34)], fill=(60, 50, 40, 255))


diagram("heat_treat", "temper_colors", 252, 36, tempers)

# ---------- guide chapters ----------


def chapter(ns, file, title, order, pages):
    write(assets(ns) / f"guide/{file}.json", {"title": title, "order": order, "pages": pages})


chapter("midway_misc", "roadster", "Roadster", 10, [
    {"heading": "Your minecart is a roadster",
     "text": "Every minecart is now a little black two-seat roadster. Place it on rails like a normal minecart and push off or use powered rails. It runs about three times faster on straight track and slows a little in curves.",
     "items": ["minecraft:minecart", "minecraft:rail", "minecraft:powered_rail"]},
    {"heading": "Jumping a gap", "image": "midway_misc:textures/guide/rail_gap.png",
     "text": "Missing one rail? The roadster hops a single gap as long as it's moving. Two missing rails in a row still stop it."},
    {"heading": "Two seats",
     "text": "One player rides. A server operator can turn on a second seat beside the driver with /midwaymisc set twoSeats true."},
    {"heading": "Headlights",
     "text": "When two roadsters pass each other, or one drives past a parked one, both pop up their headlights and flash them, the way real drivers of these little cars wave at each other. Press Space while driving to flash yours any time.\nServer operators can change the speed, gap jumping, seats and headlights with /midwaymisc. /midwaymisc kit hands an operator a test kit, and /midwaymisc track builds a test loop."},
])
chapter("midway_misc", "dirt_bike", "Dirt Bike", 20, [
    {"heading": "Making a bike",
     "text": "Craft a dirt bike on a crafting table from three iron ingots, a furnace for the engine and two black wool for the tires, placed as the crafting grid shows. It needs no fuel.",
     "recipe": "midway_misc:dirt_bike"},
    {"heading": "Riding",
     "text": "Place it on the ground and right-click to get on. It goes where you look: W goes, S backs up slowly, and A and D steer left and right. Hold Space for half a second and let go to hop over two blocks; a shorter press hops lower. It climbs one-block steps by itself and tops out at 16 blocks a second. Sneak to get off."},
    {"heading": "Your color",
     "text": "Craft the bike with any dye to paint it, or use a dye on a parked bike. Paint it again with another dye to change it. Each bike keeps its own color.",
     "items": ["minecraft:red_dye", "minecraft:blue_dye", "minecraft:lime_dye", "minecraft:yellow_dye", "midway_misc:dirt_bike"]},
])
chapter("midway_misc", "races", "Races", 30, [
    {"heading": "Building a course",
     "text": "Place a Race Controller, a Start/Finish Gate and as many Checkpoint Gates as you like. Then use a Course Wand: click the controller, then the start gate, then each checkpoint in order. The course is yours: only you and server operators can relink or change it. Breaking the controller removes the course and its best times.",
     "items": ["midway_misc:race_controller", "midway_misc:start_finish_gate", "midway_misc:checkpoint_gate", "midway_misc:course_wand"]},
    {"heading": "Crafting a controller", "recipe": "midway_misc:race_controller",
     "text": "Iron, redstone and a clock make a Race Controller."},
    {"heading": "Crafting gates", "recipe": "midway_misc:start_finish_gate",
     "text": "Iron posts, a fence and checkered wool make the Start/Finish Gate."},
    {"heading": "Checkpoint Gates", "recipe": "midway_misc:checkpoint_gate",
     "text": "Orange and white wool make a Checkpoint Gate instead."},
    {"heading": "The Course Wand", "recipe": "midway_misc:course_wand",
     "text": "A redstone torch on an iron ingot on a stick."},
    {"heading": "Racing",
     "text": "Line up at the start gate in a roadster or on a bike and, while still riding, use the controller to start the countdown. Anyone can race. On foot, the controller shows the course; for its owner or an operator it also changes the vehicles, or the laps if you sneak. Pass every checkpoint in order. Your time shows as you go, and a missed checkpoint means the run won't count."},
    {"heading": "Race commands",
     "text": "Type these in chat. /race list names every course. /race top <course> shows its best times, and /race start <course> starts the countdown for riders at its start gate.\nA course's owner can also type /race laps <course> <1 to 10>, /race vehicles <course> roadster, bike or both, and /race rename <course> <new name>."},
    {"heading": "Leaderboards and ramps",
     "text": "Click a Leaderboard with the Course Wand to show a course's best times. Like the gates, only the course's owner or an operator can link one. Jump Ramps launch bikes into the air: faster means higher. Craft a Leaderboard from two signs between four iron ingots, and two Jump Ramps from iron ingots and wooden slabs stacked like stairs.",
     "items": ["midway_misc:leaderboard", "midway_misc:jump_ramp"]},
    {"heading": "Ready-made courses",
     "text": "A server operator can type /race place bike_park or /race place rail_circuit to build a finished course right where they stand, with its gates linked and a leaderboard. Building over another course replaces it, times and all. Building the same course again in the same spot repairs it and keeps its best times."},
])
chapter("midway_misc", "evanda", "Evanda", 35, [
    {"heading": "Meet Evanda",
     "text": "Evanda wears a red shirt and jeans and carries a purple book. Right-click him and he'll share a proverb, a line of Tennyson or Poe, or an insult from Shakespeare. Once a day he hands you something to eat."},
    {"heading": "Where he lives",
     "text": "Evanda lives near spawn, somewhere pleasant: among flowers, often by a bee nest. Type /evanda to see where, and how far away that is. He strolls a little but never leaves home, and if he goes missing he's back a few seconds later."},
    {"heading": "Don't hit Evanda",
     "text": "He can't be hurt. Hit him anyway and he's not mad, just disappointed: he throws you high into the air and far back, and when you land, a flock of chickens pecks you for a few seconds before it disappears. Operators can move his home with /midwaymisc evanda home, or place more of him with /midwaymisc evanda."},
])
chapter("ligand_lab", "crystals", "Crystals", 40, [
    {"heading": "Growing crystals",
     "text": "Metals plus ligands make colored crystals, like real chemistry. Mine nickel, cobalt and chromium deep down in deepslate, and use copper and iron too.",
     "items": ["ligand_lab:deepslate_nickel_ore", "ligand_lab:deepslate_cobalt_ore", "ligand_lab:deepslate_chromium_ore"]},
    {"heading": "Salts at the Lab Bench", "recipe": "ligand_lab:lab_bench",
     "text": "Use a Lab Bench while holding an ingot to get two metal salts. A cobalt(II) or iron(II) salt plus one redstone makes the (III) salt.",
     "items": ["ligand_lab:lab_bench", "ligand_lab:copper_ii_salt", "ligand_lab:nickel_ii_salt", "ligand_lab:cobalt_ii_salt", "ligand_lab:iron_iii_salt"]},
    {"heading": "Ligands, weak to strong", "image": "ligand_lab:textures/guide/spectrochemical.png",
     "text": "Chloride (sea salt, from smelting a water bottle), oxalate (sugar and redstone), water, ammonia (bone meal, bottle, coal), en (ammonia and dried kelp) and phen (ammonia, glow ink sac, coal)."},
    {"heading": "The Crystallizer", "recipe": "ligand_lab:crystallizer",
     "text": "Fill it with water, add a salt and a ligand, and put a campfire under it. When it's dissolved, take the fire away and let it cool. Wool on three sides cools it slowly, the only way to grow a flawless crystal. Use it with an empty hand to check; sneak-use to harvest early.",
     "items": ["ligand_lab:crystallizer", "minecraft:water_bucket", "minecraft:campfire", "minecraft:white_wool"]},
    {"heading": "What crystals do",
     "text": "Every crystal glows in its own color. Cobalt chloride turns pink and powers redstone near water. Iron with phen lights up when iron ore is within 8 blocks. A crystal plus four copper ingots at the bench makes a charm that pulls dropped items to you.",
     "items": ["ligand_lab:paramagnetic_charm", "minecraft:copper_ingot", "minecraft:redstone"]},
    {"heading": "Why the colors?",
     "text": "Ligands push on the metal's outer electrons and split them into two energy levels. Stronger ligands split them more. The crystal soaks up light of that energy and you see the color left over. Unpaired electrons make it magnetic, so a charm's pull depends on how many it has."},
])
chapter("heat_treat", "alloys", "Alloys and Heat Treating", 50, [
    {"heading": "New ores",
     "text": "Tin and zinc ores turn up in stone and deepslate. Smelt the raw metal into ingots.",
     "items": ["heat_treat:tin_ore", "heat_treat:zinc_ore", "heat_treat:tin_ingot", "heat_treat:zinc_ingot"]},
    {"heading": "The Alloy Crucible", "recipe": "heat_treat:alloy_crucible",
     "text": "Put fire under it and add metals in the right ratio (sneak to add a stack), let them melt, then use it with an empty hand to pour. Sneak-use it with an empty hand to tip the metals back out.\nBronze 3 copper : 1 tin. Brass 2 copper : 1 zinc. Cupronickel 3 copper : 1 nickel. Cobalt-chrome 2 cobalt : 1 chromium. Stainless 7 steel : 2 chromium : 1 nickel. Nickel, chromium and cobalt come from Ligand Lab.",
     "items": ["heat_treat:alloy_crucible", "heat_treat:bronze_ingot", "heat_treat:brass_ingot", "heat_treat:stainless_steel_ingot"]},
    {"heading": "Steel",
     "text": "8 iron with 1 coal makes mild steel, with 2 coal medium-carbon steel, with 3 coal high-carbon steel. More carbon hardens more, but is more brittle. Your tool's carbon comes from the ingots you craft it from.",
     "items": ["heat_treat:mild_steel_ingot", "heat_treat:medium_carbon_steel_ingot", "heat_treat:high_carbon_steel_ingot"]},
    {"heading": "The Forge", "recipe": "heat_treat:forge",
     "text": "Feed the forge coal and put a steel tool on it. Watch the glow: dull red, cherry red, orange, yellow. Take it out with an empty hand. You have about 9 seconds before it's too cool to harden.",
     "items": ["heat_treat:forge", "minecraft:coal", "heat_treat:steel_pickaxe"]},
    {"heading": "Quenching",
     "text": "Dunk a cherry-red or hotter tool in a cauldron of water or quench oil. It becomes very hard but brittle. Water is harsher: high-carbon steel can crack. Pour quench oil (a bottle and four seeds) into an empty cauldron.",
     "items": ["minecraft:water_bucket", "heat_treat:quench_oil", "minecraft:cauldron"]},
    {"heading": "Tempering", "image": "heat_treat:textures/guide/temper_colors.png",
     "text": "Put a quenched tool back in a lit forge. Hardened steel warms slowly, and the forge reads out its colour: straw, then bronze, purple and blue, each a bit softer and much tougher. Take it out when it shows the one you want. Past 600°C it's over-tempered and cools soft."},
    {"heading": "Annealing and effects",
     "text": "Leave a hot tool in the forge and let the fire go out: it anneals, soft and very tough. Hardness speeds up mining and adds damage. Toughness adds durability. A hard tool that was never tempered can chip on stone."},
])

# ---------- advancements ----------


def adv(ns, path, parent, icon, title, desc, criteria, frame="task", hidden=False, background=None, toast=True):
    display = {"icon": {"id": icon}, "title": {"translate": f"advancements.{ns}.{path}.title"},
               "description": {"translate": f"advancements.{ns}.{path}.description"}, "frame": frame, "show_toast": toast,
               "announce_to_chat": toast and not hidden, "hidden": hidden}
    if background:
        display["background"] = background
    a = {"criteria": criteria, "display": display, "requirements": [list(criteria.keys())]}
    if parent:
        a["parent"] = f"{ns}:{parent}"
    write(data(ns) / f"advancement/{path}.json", a)
    return {f"advancements.{ns}.{path}.title": title, f"advancements.{ns}.{path}.description": desc}


def has(*items):
    return {"has": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": list(items) if len(items) > 1 else items[0]}]}}}


def event(ns, name):
    return {name: {"trigger": f"{ns}:event", "conditions": {"event": name}}}


L = {}
M = "midway_misc"
L.update(adv(M, "root", None, "midway_misc:guide", "Midway Misc", "Read the guide: right-click it any time", has("midway_misc:guide"),
             background="minecraft:gui/advancements/backgrounds/stone", toast=False))
L.update(adv(M, "ride_roadster", "root", "minecraft:minecart", "Top Down", "Ride a roadster on rails", event(M, "ride_roadster")))
L.update(adv(M, "jump_gap", "ride_roadster", "minecraft:rail", "Mind the Gap", "Hop a roadster over a missing rail", event(M, "jump_gap")))
L.update(adv(M, "get_flashed", "ride_roadster", "minecraft:glowstone_dust", "The Wave", "Pass another roadster and trade a headlight flash",
             event(M, "get_flashed"), frame="goal"))
L.update(adv(M, "craft_bike", "root", "midway_misc:dirt_bike", "Two Wheels", "Craft a dirt bike: iron, a furnace and black wool",
             has("midway_misc:dirt_bike")))
L.update(adv(M, "paint_bike", "craft_bike", "minecraft:red_dye", "Fresh Paint", "Paint your bike: craft it with a dye, or use a dye on it",
             {"paint": {"trigger": "minecraft:recipe_crafted", "conditions": {"recipes": "midway_misc:dirt_bike_dyed"}},
              **event(M, "paint_bike")}))
L.update(adv(M, "clear_fence", "craft_bike", "minecraft:oak_fence", "Over the Top", "Hop your bike clean over a fence or wall",
             event(M, "clear_fence")))
L.update(adv(M, "finish_race", "root", "midway_misc:start_finish_gate", "Checkered Flag",
             "Finish a race through every checkpoint. Build one with gates and a Course Wand", event(M, "finish_race")))
L.update(adv(M, "beat_best", "finish_race", "midway_misc:leaderboard", "Personal Best", "Beat your own best time on a course",
             event(M, "beat_best"), frame="challenge"))

G = "ligand_lab"
L2 = {}
L2.update(adv(G, "root", None, "ligand_lab:deepslate_cobalt_ore", "Ligand Lab", "Find nickel, cobalt or chromium deep in deepslate",
              has("ligand_lab:raw_nickel", "ligand_lab:raw_cobalt", "ligand_lab:raw_chromium"),
              background="minecraft:gui/advancements/backgrounds/adventure", toast=False))
L2.update(adv(G, "make_salt", "root", "ligand_lab:copper_ii_salt", "Pass the Salt", "Use a Lab Bench with an ingot to make a metal salt",
              has("ligand_lab:copper_ii_salt", "ligand_lab:nickel_ii_salt", "ligand_lab:cobalt_ii_salt", "ligand_lab:cobalt_iii_salt",
                  "ligand_lab:iron_ii_salt", "ligand_lab:iron_iii_salt", "ligand_lab:chromium_iii_salt")))
L2.update(adv(G, "make_ligand", "make_salt", "ligand_lab:ammonia_flask", "Ligand Up", "Make a ligand: sea salt, oxalic acid, ammonia, en or phen",
              has("ligand_lab:sea_salt", "ligand_lab:oxalic_acid", "ligand_lab:ammonia_flask", "ligand_lab:ethylenediamine",
                  "ligand_lab:phenanthroline")))
L2.update(adv(G, "grow_crystal", "make_ligand", "ligand_lab:crystal_cluster", "Seed Crystal",
              "Grow a crystal: heat a Crystallizer, then let it cool", has("ligand_lab:crystal_cluster")))
L2.update(adv(G, "grow_flawless", "grow_crystal", "minecraft:amethyst_shard", "Flawless",
              "Grow a flawless crystal. Wool around the Crystallizer cools it slowly", event(G, "grow_flawless"), frame="challenge"))
L2.update(adv(G, "make_charm", "grow_crystal", "ligand_lab:paramagnetic_charm", "Attractive",
              "Set a crystal in copper at the Lab Bench to make a charm", has("ligand_lab:paramagnetic_charm")))
L2.update(adv(G, "place_humidity_sensor", "grow_crystal", "minecraft:water_bucket", "Rain Check",
              "Place a cobalt chloride crystal: it turns pink near water", event(G, "place_humidity_sensor"), frame="goal"))
L2.update(adv(G, "place_iron_detector", "grow_crystal", "minecraft:raw_iron", "Iron Sense",
              "Place an iron phen crystal: it lights up near iron ore", event(G, "place_iron_detector"), frame="goal"))

H = "heat_treat"
L3 = {}
L3.update(adv(H, "root", None, "heat_treat:bronze_ingot", "Heat Treat", "Pour your first alloy from an Alloy Crucible: bronze, brass or steel",
              has("heat_treat:bronze_ingot", "heat_treat:brass_ingot", "heat_treat:cupronickel_ingot", "heat_treat:mild_steel_ingot",
                  "heat_treat:medium_carbon_steel_ingot", "heat_treat:high_carbon_steel_ingot", "heat_treat:stainless_steel_ingot",
                  "heat_treat:cobalt_chrome_ingot"),
              background="minecraft:gui/advancements/backgrounds/nether", toast=False))
L3.update(adv(H, "make_steel", "root", "heat_treat:medium_carbon_steel_ingot", "Man of Steel", "Melt 8 iron with coal to make steel",
              has("heat_treat:mild_steel_ingot", "heat_treat:medium_carbon_steel_ingot", "heat_treat:high_carbon_steel_ingot")))
L3.update(adv(H, "quench", "make_steel", "minecraft:water_bucket", "Hiss", "Quench a cherry-red steel tool in water or oil", event(H, "quench")))
L3.update(adv(H, "temper", "quench", "heat_treat:steel_sword", "Keep Your Temper", "Warm a quenched tool gently to temper it",
              event(H, "temper"), frame="goal"))
L3.update(adv(H, "anneal", "make_steel", "heat_treat:forge", "Slow Cooker", "Let the forge go out with a hot tool inside to anneal it",
              event(H, "anneal")))
L3.update(adv(H, "crack", "quench", "heat_treat:steel_scrap", "Snap!", "Crack a tool in the quench. Oil is gentler",
              event(H, "crack"), hidden=True))

L.update({"item.midway_misc.guide": "Midway Misc Guide"})
merge_lang(M, L)
merge_lang(G, L2)
merge_lang(H, L3)
print("help written")
