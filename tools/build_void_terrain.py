"""Generate the natural Void materials, mineral assets and mining data."""
import json
from PIL import ImageDraw
from build_void_art import ROOT, grain, masonry

ASSETS = ROOT.parent
DATA = ASSETS.parents[1] / "data"

MINERALS = (
    # id, Italian name, colours, raw drop, count range, furnace output, XP, pickaxe tier
    ("coal", "Carbone", ((57, 62, 68), (76, 81, 85)), "coal", None, "coal", 0.1, None),
    ("iron", "Ferro", ((102, 80, 76), (155, 126, 110)), "raw_iron", None, "iron_ingot", 0.7, "stone"),
    ("copper", "Rame", ((114, 74, 65), (158, 101, 77)), "raw_copper", (2, 5), "copper_ingot", 0.7, "stone"),
    ("gold", "Oro", ((116, 94, 56), (166, 141, 80)), "raw_gold", None, "gold_ingot", 1.0, "iron"),
    ("redstone", "Redstone", ((109, 53, 63), (155, 69, 78)), "redstone", (4, 5), "redstone", 0.7, "iron"),
    ("lapis", "Lapislazzuli", ((58, 73, 110), (87, 106, 152)), "lapis_lazuli", (4, 9), "lapis_lazuli", 0.2, "stone"),
    ("diamond", "Diamante", ((64, 105, 115), (113, 169, 175)), "diamond", None, "diamond", 1.0, "iron"),
    ("emerald", "Smeraldo", ((64, 103, 85), (104, 152, 113)), "emerald", None, "emerald", 1.0, "iron"),
)


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def extend_tag(path, *names):
    tag = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {"replace": False, "values": []}
    tag["values"] = list(dict.fromkeys(tag["values"] + [f"timewarp:{name}" for name in names]))
    write(path, tag)


def models(name, lit=False):
    states = {"lit=false" if lit else "": {"model": f"timewarp:block/{name}"}}
    if lit:
        states["lit=true"] = {"model": f"timewarp:block/{name}_lit"}
    write(ASSETS / f"blockstates/{name}.json", {"variants": states})
    for texture in (name, f"{name}_lit") if lit else (name,):
        write(ASSETS / f"models/block/{texture}.json",
              {"parent": "minecraft:block/cube_all", "textures": {"all": f"timewarp:block/{texture}"}})
    write(ASSETS / f"models/item/{name}.json", {"parent": f"timewarp:block/{name}"})


def loot(name, entry):
    write(DATA / f"timewarp/loot_tables/blocks/{name}.json",
          {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry]}],
           "random_sequence": f"timewarp:blocks/{name}"})


def natural_materials():
    ash = ((20, 23, 29), (27, 30, 36), (39, 42, 48), (50, 53, 60), (63, 64, 69))
    sediment = ((21, 25, 29), (30, 34, 39), (38, 43, 46), (51, 56, 59), (71, 74, 72))
    shale = ((17, 25, 31), (25, 35, 44), (34, 45, 54), (43, 56, 61), (65, 78, 77))
    image = grain(4018, ash)
    d = ImageDraw.Draw(image)
    for x, y in ((2, 4), (13, 7), (4, 13), (11, 12), (7, 2), (7, 8)):
        d.line((x, y, x + 1, y), fill=ash[1])
        d.point((x, y - 1), fill=ash[3])
    image.save(ROOT / "block/void_ash.png")
    masonry("void_sediment", "rubble", 7308, sediment)
    masonry("void_shale", "stone", 3829, shale)
    labels = (("void_ash", "Void Ash", "Cenere del Vuoto"),
              ("void_sediment", "Void Sediment", "Sedimento del Vuoto"),
              ("void_shale", "Void Shale", "Scisto del Vuoto"))
    for name, english, italian in labels:
        models(name)
        loot(name, {"type": "minecraft:item", "name": f"timewarp:{name}",
                    "conditions": [{"condition": "minecraft:survives_explosion"}]})
    extend_tag(DATA / "minecraft/tags/blocks/mineable/shovel.json", "void_ash", "void_sediment")
    extend_tag(DATA / "minecraft/tags/blocks/mineable/pickaxe.json", "void_shale")
    return labels


def ore_texture(name, index, colors, lit=False, stone=False):
    host = ((20, 21, 29), (30, 31, 40), (41, 43, 54), (53, 55, 66), (68, 72, 79)) if stone else (
        (20, 25, 31), (29, 35, 43), (40, 47, 54), (52, 57, 61), (65, 72, 73))
    image = grain(280, host)
    d = ImageDraw.Draw(image)
    marks = ((3 + index % 3, 3), (10, 2 + index % 4), (7, 9), (2, 11), (12, 11 + index % 2))
    for i, (x, y) in enumerate(marks):
        d.line((x - 1, y + 1, x, y + 1, x + 2, y), fill=(19, 23, 27), width=2)
        d.line((x, y, x + 1, y, x + 2, y - 1 + i % 2), fill=colors[0])
        d.point((x + 1, y), fill=colors[1])
        if lit:
            d.point((x + 2, y - 1 + i % 2), fill=(239, 131, 130))
    image.save(ROOT / f"block/{name}.png")


def mineral_assets():
    for index, info in enumerate(MINERALS):
        mineral, italian, colors, raw, count, cooked, xp, tier = info
        name = f"void_{mineral}_ore"
        redstone = mineral == "redstone"
        ore_texture(name, index, colors)
        if redstone:
            ore_texture(f"{name}_lit", index, ((161, 57, 69), (225, 101, 109)), lit=True)
        models(name, lit=redstone)
        fortune = {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                   "formula": "minecraft:uniform_bonus_count" if redstone else "minecraft:ore_drops"}
        if redstone:
            fortune["parameters"] = {"bonusMultiplier": 1}
        functions = []
        if count:
            functions.append({"function": "minecraft:set_count",
                              "count": {"type": "minecraft:uniform", "min": count[0], "max": count[1]}})
        functions.extend([fortune, {"function": "minecraft:explosion_decay"}])
        loot(name, {"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": f"timewarp:{name}",
             "conditions": [{"condition": "minecraft:match_tool", "predicate": {
                 "enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}]},
            {"type": "minecraft:item", "name": f"minecraft:{raw}", "functions": functions},
        ]})
        for kind, ticks in (("smelting", 200), ("blasting", 100)):
            write(DATA / f"timewarp/recipes/{name}_{kind}.json", {"type": f"minecraft:{kind}", "category": "misc",
                  "ingredient": {"item": f"timewarp:{name}"}, "result": f"minecraft:{cooked}",
                  "experience": xp, "cookingtime": ticks})
        extend_tag(DATA / "minecraft/tags/blocks/mineable/pickaxe.json", name)
        if tier:
            extend_tag(DATA / f"minecraft/tags/blocks/needs_{tier}_tool.json", name)
        for registry in ("blocks", "items"):
            for tag in (f"ores/{mineral}", "ores", "ores_in_ground/deepslate"):
                extend_tag(DATA / f"forge/tags/{registry}/{tag}.json", name)
        yield name, f"Void {mineral.title()} Ore", f"Minerale di {italian} del Vuoto"


def main():
    labels = [*natural_materials(), *mineral_assets()]
    glow = ((57, 99, 93), (129, 172, 151))
    ore_texture("temporalite_ore", 8, glow, stone=True)
    ore_texture("deepslate_temporalite_ore", 8, glow)
    ore_texture("void_ore", 9, ((64, 54, 81), (114, 101, 134)), stone=True)
    for index, language in ((1, "en_us"), (2, "it_it")):
        path = ASSETS / f"lang/{language}.json"
        previous = json.loads(path.read_text(encoding="utf-8"))
        previous.update({f"block.timewarp.{label[0]}": label[index] for label in labels})
        write(path, previous)


if __name__ == "__main__":
    main()
