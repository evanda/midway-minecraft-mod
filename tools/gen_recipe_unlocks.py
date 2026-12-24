#!/usr/bin/env python3
"""
Writes a recipe-unlock advancement for every recipe in the three mods, the way vanilla does: a recipe joins a player's
recipe book (and its search) as soon as they hold any of its ingredients. Run after adding or changing a recipe.
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def ingredients(recipe):
    t = recipe["type"]
    out = []

    def add(x):
        if isinstance(x, list):
            for y in x:
                add(y)
        elif isinstance(x, str):
            out.append(x)
        elif isinstance(x, dict) and "item" in x:
            out.append(x["item"])
        elif isinstance(x, dict) and "tag" in x:
            out.append("#" + x["tag"])
        elif isinstance(x, dict) and "base" in x:
            # a Fabric custom ingredient (fabric:components): unlock with its base item
            add(x["base"])

    if "key" in recipe:
        for v in recipe["key"].values():
            add(v)
    if t == "minecraft:crafting_dye":
        # a painted copy of something: unlock it with the thing itself, not with any dye
        add(recipe["target"])
        return out
    for k in ("ingredients", "ingredient"):
        if k in recipe:
            add(recipe[k])
    seen = []
    for i in out:
        if i not in seen:
            seen.append(i)
    return seen


def main():
    for recipe_file in sorted(ROOT.glob("*/src/main/resources/data/*/recipe/*.json")):
        ns = recipe_file.parent.parent.name
        name = recipe_file.stem
        recipe = json.loads(recipe_file.read_text())
        items = ingredients(recipe)
        if not items:
            print("no ingredients found, skipped:", recipe_file)
            continue
        rid = f"{ns}:{name}"
        criteria = {"has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": rid}}}
        for i in items:
            key = "has_" + i.lstrip("#").split(":")[-1].replace("/", "_")
            criteria[key] = {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": i}]}}
        adv = {"parent": "minecraft:recipes/root", "criteria": criteria, "requirements": [list(criteria)],
               "rewards": {"recipes": [rid]}}
        out = recipe_file.parent.parent / "advancement" / "recipes" / f"{name}.json"
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(json.dumps(adv, indent=2) + "\n")
    print("done")


if __name__ == "__main__":
    main()
