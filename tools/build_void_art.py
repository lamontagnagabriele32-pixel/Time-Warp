"""Draw Time Warp's masonry, relics and workshop pixel art."""
from pathlib import Path
import random

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/timewarp/textures"
STONE = ((18, 24, 29), (26, 33, 39), (34, 42, 48), (44, 53, 57), (59, 66, 67))
GLASS = ((29, 48, 49), (42, 70, 68), (58, 101, 94), (94, 140, 124), (150, 183, 157))
VOID = ((19, 20, 29), (31, 32, 44), (47, 48, 66), (73, 76, 94), (112, 125, 138))
RUNES = {
    "stability": [(8, 3), (4, 7), (8, 11), (12, 7), (8, 3), (8, 13)],
    "flow": [(4, 13), (4, 9), (8, 5), (12, 5), (12, 3), (8, 3), (6, 5)],
    "echo": [(12, 4), (7, 4), (4, 7), (4, 11), (7, 13), (12, 13), (12, 10), (8, 10), (7, 8), (10, 7)],
    "convergence": [(4, 3), (12, 13), (12, 3), (4, 13), (4, 3)],
}


def grain(seed, palette=STONE):
    rng = random.Random(seed)
    image = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            band = 2 + (1 if (x + 2 * y + x // 4) % 13 < 3 else 0)
            image.putpixel((x, y), palette[max(0, min(4, band + rng.choices((-1, 0, 1), (2, 7, 1))[0]))])
    return image


def masonry(name, design, seed, palette=STONE, cracked=False):
    image = grain(seed, palette)
    d = ImageDraw.Draw(image)
    if design in ("brick", "tile"):
        step = 5 if design == "brick" else 8
        for y in range(0, 16, step):
            d.line((0, y, 15, y), fill=palette[0])
            d.line((0, y + 1, 15, y + 1), fill=palette[3])
            for x in range((y // step % 2) * 4, 16, 8):
                d.line((x, y, x, min(15, y + step - 1)), fill=palette[0])
                d.point((x + 1, y + 2), fill=palette[4])
        if design == "tile":
            for x, y in ((3, 4), (11, 12)):
                d.line((x - 1, y, x, y - 1, x + 1, y), fill=palette[4])
    elif design == "rubble":
        for points in (((0, 5), (4, 2), (8, 6), (7, 9), (2, 11), (0, 9)),
                       ((8, 0), (11, 5), (15, 4)), ((7, 9), (13, 8), (15, 12), (10, 15), (5, 14), (2, 11))):
            d.line(points, fill=palette[0])
            for x, y in points[1:-1]:
                d.point((x, max(0, y - 1)), fill=palette[4])
    elif design in ("inlay", "pillar", "seal"):
        d.rectangle((1, 1, 14, 14), outline=palette[0])
        d.line((2, 2, 13, 2, 13, 13), fill=palette[4])
        if design == "pillar":
            for x in (3, 7, 8, 12):
                d.line((x, 3, x, 12), fill=palette[0 if x % 2 == 0 else 3])
        else:
            d.line((8, 2, 13, 7, 8, 12, 3, 7, 8, 2), fill=palette[0], width=2)
            if design == "seal":
                d.line((5, 8, 8, 5, 11, 8, 8, 11, 5, 8), fill=GLASS[2])
                d.point((8, 8), fill=GLASS[4])
    else:
        for y in (3, 9, 14):
            d.line((0, y, 4, y, 6, y - 1, 12, y - 1, 15, y), fill=palette[1])
            d.line((0, y + 1, 3, y + 1, 6, y, 10, y), fill=palette[3])
    if cracked:
        d.line((12, 0, 11, 4, 13, 6, 9, 10, 10, 14, 8, 15), fill=palette[0])
        d.line((9, 10, 5, 11, 3, 14, 0, 14), fill=palette[0])
    image.save(ROOT / "block" / f"{name}.png")


def glyph(name, family, active):
    image = grain(310 + len(name))
    d = ImageDraw.Draw(image)
    d.rectangle((1, 1, 14, 14), outline=STONE[0])
    d.line(RUNES[family], fill=STONE[0], width=3)
    d.line(RUNES[family], fill=GLASS[3 if active else 1])
    if active:
        d.point((8, 13), fill=GLASS[4])
    image.save(ROOT / "block" / f"{name}.png")


def trinkets():
    for index in range(1, 8):
        image = Image.new("RGBA", (16, 16))
        d = ImageDraw.Draw(image)
        d.polygon(((8, 1), (12, 5), (11, 10), (7, 14), (3, 10), (4, 5)), fill=GLASS[2], outline=GLASS[0])
        d.line((7, 3, 5, 6, 5, 9), fill=GLASS[4])
        d.line((11, 6, 9, 10, 7, 12), fill=GLASS[3])
        for bit in range(3):
            if index & (1 << bit):
                d.point((7 + bit, 7 + bit), fill=GLASS[4])
        image.save(ROOT / "item" / f"memory_crystal_{index:03}.png")
    for name, points in {**RUNES, "temporal": RUNES["convergence"]}.items():
        image = Image.new("RGBA", (16, 16))
        d = ImageDraw.Draw(image)
        d.polygon(((2, 4), (5, 1), (12, 2), (14, 5), (13, 13), (10, 15), (3, 13), (1, 8)),
                  fill=STONE[2], outline=STONE[0])
        d.line(points, fill=GLASS[3])
        d.point((8, 8), fill=GLASS[4])
        image.save(ROOT / "item" / ("temporal_rune.png" if name == "temporal" else f"rune_{name}.png"))
    for n, mark in (("temporal_spark", ((8, 1), (10, 7), (14, 8), (10, 9), (8, 14), (6, 9), (2, 8), (6, 7))),
                    ("temporal_particle", ((7, 3), (12, 7), (8, 12), (3, 8))),
                    ("temporal_fragment", ((5, 4), (11, 2), (12, 8), (8, 13), (4, 10)))):
        image = Image.new("RGBA", (16, 16))
        d = ImageDraw.Draw(image)
        d.polygon(mark, fill=(*GLASS[2], 140), outline=(*GLASS[3], 220))
        d.line((6, 8, 9, 6, 9, 9), fill=(*GLASS[4], 240))
        image.save(ROOT / "particle" / f"{n}.png")


def workshop():
    faces = {"rune_research_table": "stability", "crystal_resonator": "flow",
             "ancient_research_device": "echo", "rune_altar": "convergence", "temporal_forge": None}
    for index, (name, symbol) in enumerate(faces.items()):
        image = Image.new("RGBA", (256, 256))
        d = ImageDraw.Draw(image)
        height = 202 if name == "temporal_forge" else 166
        line = GLASS[2] if symbol else (113, 92, 68)
        d.rectangle((0, 0, 175, height - 1), fill=STONE[1], outline=STONE[0])
        d.rectangle((2, 2, 173, height - 3), outline=STONE[4])
        d.rectangle((4, 4, 171, height - 5), outline=STONE[0])
        divider = 106 if not symbol else 69
        d.rectangle((5, 5, 170, divider - 1), fill=(26, 36, 40))
        d.line((5, divider, 170, divider), fill=line)
        for x, sign in ((6, 1), (169, -1)):
            for y in (6, height - 7):
                d.line((x, y, x + 6 * sign, y), fill=line)
                d.point((x + 8 * sign, y + (2 if y < 10 else -2)), fill=GLASS[3])
        for y in range(divider + 6, height - 6, 6):
            for x in range(6 + (y % 3), 169, 11):
                d.point((x + (index + y) % 3, y), fill=STONE[2])
        if symbol:
            for x, y in ([(22, 48), (70, 48), (134, 48)]
                         + [(8 + col * 18, 84 + row * 18) for row in range(3) for col in range(9)]
                         + [(8 + col * 18, 142) for col in range(9)]):
                border = line if (x, y) == (134, 48) else STONE[4]
                d.rectangle((x - 1, y - 1, x + 16, y + 16), fill=STONE[0], outline=border)
                d.line((x, y, x + 15, y), fill=STONE[3])
            d.line((97, 55, 119, 55, 116, 52), fill=line)
            d.line((119, 55, 116, 58), fill=line)
            d.line([(108 + x - 8, 40 + y - 8) for x, y in RUNES[symbol]], fill=GLASS[2])
        image.save(ROOT / "gui/container" / f"{name}.png")


def main():
    for index, (name, design) in enumerate({
        "void_deepslate": "stone", "void_stone": "stone", "void_stone_top": "seal", "void_cobblestone": "rubble",
        "void_bricks": "brick", "void_stone_bricks": "brick", "void_deepslate_bricks": "brick",
        "void_stone_tiles": "tile", "void_deepslate_tiles": "tile", "void_floor_tile": "inlay",
        "polished_void_stone": "inlay", "polished_void_deepslate": "inlay", "chiseled_void_stone": "seal",
        "chiseled_void_deepslate": "seal", "rune_deepslate": "seal", "temporal_deepslate": "seal",
        "void_arch": "inlay", "void_decorative_edge": "pillar", "void_stone_pillar": "pillar",
        "ancient_void_pillar": "pillar", "ancient_rune_pillar": "pillar", "ancient_rune_pillar_top": "seal",
        "ancient_void_pillar_top": "inlay", "void_stone_pillar_top": "seal", "void_stone_pillar_bottom": "inlay",
        "cracked_void_stone_tiles": "tile", "cracked_void_deepslate_tiles": "tile",
        "cracked_void_stone_bricks": "brick", "cracked_void_deepslate_bricks": "brick",
        "temporal_circle": "seal", "temporalite_block": "inlay", "temporal_gate_core": "seal",
        "temporal_forge": "seal", "temporal_energy_cell": "pillar", "temporal_energy_cell_active": "seal",
    }.items()):
        palette = GLASS if name == "temporalite_block" else VOID if "void_stone" in name else STONE
        masonry(name, design, 9301 + index, palette, name.startswith("cracked"))
    for name, family in (("rune_research_table", "stability"), ("rune_altar", "convergence"),
                         ("ancient_research_device", "echo"), ("crystal_resonator", "flow")):
        glyph(name, family, True)
    glyph("hologram_projector", "echo", False)
    glyph("hologram_projector_active", "echo", True)
    for name in RUNES:
        glyph(f"rune_core_{name}", name, False)
        glyph(f"rune_core_{name}_active", name, True)
    trinkets()
    workshop()


if __name__ == "__main__":
    main()
