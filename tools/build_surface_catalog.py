"""Author the Time Warp surface catalogue and export its NBT, registries and loot."""
from pathlib import Path
import json

from build_structures import (
    AIR, BRICK, CRACKED, CUT, LAMP, PILLAR, POLISHED, ROOT, RUNE, TILE, VOID,
    Template, chamber, outpost, sculk, stairs, temple, test_workshop,
)

DATA = ROOT.parent
CRYSTAL = "timewarp:temporal_crystal_cluster"
INLAY = "timewarp:void_floor_tile"
ENERGY = "timewarp:temporal_deepslate"
SLAB = "timewarp:void_deepslate_tiles_slab"
EDGE = "timewarp:void_decorative_edge"
RUBBLE = "timewarp:void_cobblestone"


class Landmark(Template):
    def __init__(self, radius, depth, loot):
        super().__init__(radius, depth)
        self.loot = loot

    def paving(self, x1, x2, z1, z2):
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                boundary = x in (x1, x2) or z in (z1, z2)
                pattern = (x + z) % 4 == 0
                self.put(x, 0, z, POLISHED if boundary else INLAY if pattern else TILE)

    def entry(self, z):
        self.box(-1, 0, z, 1, 0, self.depth, TILE)
        self.arch(0, z, 0, span=2, rise=5)
        landing = min(self.depth, z + 1)
        for x in (-2, 2):
            if (x, 0, landing) not in self.cells:
                self.put(x, 0, landing, POLISHED)
            self.put(x, 1, landing, LAMP)
        if z != self.depth:
            self.box(-1, 1, z, 1, 4, z, AIR)

    def reliquary(self, x, y, z):
        self.chest(x, y, z, self.loot)

    def crystal(self, x, y, z):
        self.put(x, y, z, CUT)
        self.put(x, y + 1, z, CRYSTAL)

    def ruined_wall(self, x, z, height):
        self.box(x, 1, z, x, height - 1, z, BRICK)
        self.put(x, height, z, CRACKED)

    def terraced_roof(self, half_width, front, back, y, tiers):
        for level in range(tiers):
            edge = half_width - 2 * level
            for z in range(back, front + 1):
                for x, facing in ((-edge, "east"), (edge, "west")):
                    self.put(x, y + level, z, "timewarp:void_deepslate_tiles_stairs", facing=facing,
                             half="bottom", shape="straight", waterlogged="false")
                self.box(-edge + 1, y + level, z, edge - 1, y + level, z, SLAB)
            self.box(-edge, y + level, back, edge, y + level, back, CUT)
        self.box(0, y + tiers, back, 0, y + tiers, front - 1, EDGE)

    def roofline(self, x1, x2, z1, z2, y):
        for x in range(x1, x2 + 1):
            self.put(x, y, z1, EDGE)
            self.put(x, y, z2, EDGE)
        for z in range(z1, z2 + 1):
            self.put(x1, y, z, EDGE)
            self.put(x2, y, z, EDGE)

    def gable(self, half_width, front, back, eave):
        for x in range(1, half_width + 1):
            y = eave + half_width - x
            for side, facing in ((-1, "east"), (1, "west")):
                self.box(side * x, y, back, side * x, y, front,
                         "timewarp:void_deepslate_tiles_stairs", facing=facing, half="bottom",
                         shape="straight", waterlogged="false")
                for z in (back + 1, front - 1):
                    self.box(side * x, eave - 1, z, side * x, y - 1, z, BRICK)
        self.box(0, eave + half_width, back, 0, eave + half_width, front, EDGE)
        for z in (back + 1, front - 1):
            self.box(0, eave - 1, z, 0, eave + half_width - 1, z, CUT)

    def bed(self, x, y, z, color):
        self.put(x, y, z, f"{color}_bed", facing="north", part="foot", occupied="false")
        self.put(x, y, z - 1, f"{color}_bed", facing="north", part="head", occupied="false")


def smithy(s):
    s.paving(-7, 7, -5, 4)
    for x in (-6, 6):
        for z in (-4, 2):
            s.column(x, z, 0, 7)
        s.box(x, 1, -3, x, 4, 1, VOID)
    s.box(-6, 1, -5, 6, 5, -5, BRICK)
    s.box(-7, 7, -5, 7, 7, 2, SLAB)
    s.roofline(-7, 7, -5, 2, 7)
    s.box(-4, 0, -4, 4, 0, -3, ENERGY)
    s.put(0, 1, -3, "timewarp:temporal_forge", facing="south")
    s.put(1, 1, -3, "timewarp:temporal_energy_cell", charged="false")
    s.reliquary(-3, 1, -2)
    s.crystal(4, 1, -2)
    sculk(s, -5, 0, 0)
    s.entry(4)


def survey_house(s):
    s.room(-5, 5, -6, 4, 0, 6)
    s.room(-5, 5, -6, 4, 6, 9)
    for step in range(1, 7):
        z = 4 - step
        stairs(s, -3, step, z, "north")
        s.box(-3, 1, z, -3, step - 1, z, VOID)
        s.box(-3, step + 1, z, -3, step + 3, z, AIR)
    s.put(2, 7, -4, "timewarp:ancient_hologram_projector", facing="west")
    s.reliquary(0, 7, -5)
    s.bed(3, 1, -3, "cyan")
    s.put(2, 1, 0, CUT)
    s.put(2, 2, 0, LAMP)
    s.crystal(-4, 1, -4)
    sculk(s, -3, 0, -6)
    s.gable(6, 5, -7, 9)
    for x in (-5, 5):
        s.box(x, 1, 4, x, 8, 4, PILLAR, axis="y")
    for x in (-3, 3):
        for y in (3, 7):
            s.put(x, y, 4, "gray_stained_glass")
            s.put(x, y - 1, 5, SLAB)
    s.paving(-4, 4, 4, 6)
    s.entry(4)


def refuge(s):
    s.room(-4, 4, -5, 3, 0, 4)
    s.gable(5, 4, -6, 4)
    s.box(-3, 2, -5, -3, 3, -5, "gray_stained_glass")
    s.put(3, 2, 3, "gray_stained_glass")
    s.reliquary(2, 1, -4)
    s.bed(3, 1, -2, "gray")
    s.put(-2, 1, -4, "campfire", lit="false", facing="south", signal_fire="false", waterlogged="false")
    s.box(-2, 5, -5, -2, 9, -5, VOID)
    s.put(-2, 9, -5, CRACKED)
    s.put(-3, 1, 2, CUT)
    s.put(-3, 2, 2, LAMP)
    # A collapsed lean-to leaves the main home intact.
    s.paving(5, 6, -4, 3)
    for z in (-4, -3, 1, 3):
        s.ruined_wall(6, z, 2 if z < 0 else 3)
    s.box(4, 1, -2, 4, 2, -1, AIR)
    s.box(5, 3, -4, 6, 3, -3, SLAB)
    s.crystal(5, 1, 2)
    sculk(s, 5, 0, -4)
    s.entry(3)


def watchtower(s):
    s.paving(-6, 6, -5, 5)
    s.room(-4, 4, -4, 3, 0, 8)
    s.room(-3, 3, -4, 1, 8, 15)
    for x in (-4, 4):
        s.column(x, -4, 0, 14)
    for step in range(1, 5):
        az, bz = 3 - step, -2 + step
        s.box(-2, step + 1, az, -2, step + 3, az, AIR)
        s.box(2, 5 + step, bz, 2, 7 + step, bz, AIR)
        stairs(s, -2, step, az, "north")
        stairs(s, 2, 4 + step, bz, "south")
    s.box(-2, 4, -2, 2, 4, -2, TILE)
    s.box(-2, 8, 2, 1, 8, 3, TILE)
    s.box(-1, 9, 1, 1, 11, 1, AIR)
    s.put(0, 9, -1, "timewarp:ancient_console_2", facing="south")
    s.reliquary(2, 9, -3)
    s.crystal(0, 15, -1)
    sculk(s, 2, 0, 2)
    s.box(-1, 11, 1, 1, 13, 1, AIR)
    s.box(-4, 8, 2, 4, 8, 4, TILE)
    for x in (-4, -2, 2, 4):
        s.put(x, 9, 4, CUT)
    s.terraced_roof(5, 2, -5, 15, 3)
    s.put(0, 19, -1, CRYSTAL)
    s.entry(3)


def archive(s):
    s.room(-9, 9, -8, 7, 0, 10)
    for x in (-6, -3, 3, 6):
        s.box(x, 1, -6, x, 3, 3, VOID)
        s.box(x, 4, -6, x, 4, 3, SLAB)
    for z in (-5, 0, 5):
        s.arch(0, z, 0, span=2, rise=8)
    s.put(-4, 1, -7, "timewarp:ancient_hologram_projector", facing="south")
    s.reliquary(0, 1, -7)
    s.crystal(4, 1, -6)
    s.crystal(4, 1, 5)
    sculk(s, -7, 0, 4)
    s.terraced_roof(10, 7, -9, 10, 4)
    for z in (-6, -1, 4):
        for x in (-9, 9):
            s.box(x, 5, z, x, 7, z + 1, AIR)
    for x in (-6, 6):
        s.box(x, 1, 7, x, 6, 8, PILLAR, axis="y")
        s.box(x - 1, 7, 7, x + 1, 7, 8, CUT)
    s.entry(7)


def observatory(s):
    for x in range(-9, 10):
        for z in range(-8, 9):
            if abs(x) + abs(z) <= 13:
                s.put(x, 0, z, POLISHED if abs(x) + abs(z) == 13 else TILE)
    for x, z in ((-7, -4), (7, -4), (-7, 4), (7, 4), (0, -7)):
        s.column(x, z, 0, 7)
        s.put(x, 8, z, RUNE)
    s.arch(0, -4, 0, span=5, rise=8)
    s.arch(0, 3, 0, span=6, rise=10)
    s.box(-2, 1, -3, 2, 1, 1, INLAY)
    stairs(s, 0, 1, 2, "north")
    s.crystal(0, 2, -1)
    s.put(3, 1, 0, "timewarp:ancient_console_2", facing="west")
    s.reliquary(-3, 1, 0)
    sculk(s, -6, 0, 3)
    s.entry(7)


def conservatory(s):
    s.paving(-7, 7, -9, 6)
    for z in (-8, -3, 2):
        s.arch(0, z, 0, span=6, rise=8)
        for x in (-4, 4):
            s.box(x - 1, 1, z - 1, x + 1, 1, z + 1, POLISHED)
            s.crystal(x, 2, z)
    for x in (-6, 6):
        s.box(x, 8, -8, x, 8, 2, SLAB)
    s.put(0, 1, -7, "timewarp:crystal_resonator")
    s.reliquary(0, 1, -9)
    sculk(s, -4, 0, 4)
    s.entry(6)


def laboratory(s):
    s.room(-10, -1, -7, 5, 0, 7)
    s.room(-1, 9, -7, 1, 0, 9)
    s.paving(-2, 4, 2, 7)
    s.box(-1, 1, -4, -1, 4, -2, AIR)
    s.box(-1, 1, 1, 2, 4, 1, AIR)
    s.arch(4, -2, 0, span=3, rise=6, along_z=True)
    s.put(-7, 1, -4, "timewarp:ancient_research_device")
    s.put(4, 1, -5, "timewarp:rune_research_table")
    s.put(-5, 1, -4, "timewarp:ancient_module", facing="east")
    s.reliquary(7, 1, -6)
    s.crystal(4, 1, -1)
    sculk(s, -7, 0, 3)
    s.roofline(-1, 9, -7, 1, 9)
    s.entry(6)


def stability(s):
    s.paving(-6, 6, -5, 5)
    s.box(-5, 1, -5, 5, 4, -5, VOID)
    for x in (-5, 5):
        s.column(x, -3, 0, 7)
        s.column(x, 2, 0, 7)
    s.arch(0, -2, 0, span=3, rise=6)
    s.box(-2, 1, -4, 2, 1, -2, CUT)
    s.put(0, 1, -1, "timewarp:rune_altar")
    s.crystal(0, 2, -3)
    s.reliquary(2, 2, -4)
    sculk(s, -4, 0, 1)
    s.entry(5)


def flow(s):
    s.paving(-4, 4, -9, 9)
    for z in (-8, -4, 0, 4):
        s.arch(0, z, 0, span=4, rise=5 + (z + 8) // 4)
        s.put(-3, 1, z + 1, RUNE)
        s.put(3, 1, z + 1, LAMP)
    s.box(0, 0, -8, 0, 0, 5, ENERGY)
    s.crystal(0, 1, -8)
    s.reliquary(2, 1, -7)
    sculk(s, 2, 0, 3)
    s.entry(8)


def echo(s):
    s.room(-7, 7, -7, 4, 0, 8)
    s.box(-3, 1, -7, 3, 4, -7, CRACKED)
    for x in (-5, 5):
        for z in (-5, -1, 3):
            s.arch(x, z, 0, span=2, rise=6, along_z=True)
        s.crystal(x, 1, -5)
    s.reliquary(0, 1, -6)
    sculk(s, -3, 0, -3)
    sculk(s, 3, 0, -3)
    s.terraced_roof(8, 5, -7, 8, 3)
    s.arch(0, 4, 0, span=5, rise=6)
    s.entry(4)


def convergence(s):
    s.paving(-3, 3, -8, 8)
    s.paving(-8, 8, -3, 3)
    for x, z in ((0, -6), (-6, 0), (6, 0)):
        s.crystal(x, 1, z)
    for x in (-3, 3):
        for z in (-3, 3):
            s.column(x, z, 0, 9)
    for d in (-3, 3):
        s.arch(0, d, 0, span=3, rise=9)
        s.arch(d, 0, 0, span=3, rise=9, along_z=True)
    s.box(-1, 0, -1, 1, 0, 1, "timewarp:temporal_circle")
    s.reliquary(0, 1, 0)
    sculk(s, -5, 0, 2)
    s.entry(7)


def relay(s):
    s.paving(-5, 5, -6, 5)
    s.paving(-3, 3, -8, -6)
    for x in (-4, 4):
        s.column(x, -3, 0, 8 if x < 0 else 6)
        s.put(x, 3, -2, RUNE)
        s.crystal(x, 1, 1)
    s.box(0, 1, -6, 0, 9, -6, PILLAR, axis="y")
    s.box(-2, 9, -6, 2, 9, -6, "timewarp:ancient_rune_pillar", axis="x")
    s.put(0, 10, -6, CRYSTAL)
    s.put(-1, 1, -3, "timewarp:ancient_module", facing="south")
    s.reliquary(2, 1, -3)
    sculk(s, -3, 0, 3)
    s.entry(4)


def calibration(s):
    s.paving(-9, 9, -6, 6)
    for x in (-6, 0, 6):
        s.box(x - 1, 1, -3, x + 1, 1, -1, CUT)
        s.put(x, 2, -2, CRYSTAL)
        s.arch(x, -5, 0, span=2, rise=5)
    for z in range(-4, 6):
        s.put(0, 0, z, RUNE if z % 2 == 0 else CUT)
    s.reliquary(7, 1, 3)
    s.put(-7, 1, 3, "timewarp:ancient_console_1", facing="east")
    sculk(s, -7, 0, -1)
    s.entry(6)


def bastion(s):
    s.room(-9, -4, -8, 3, 0, 11)
    s.room(4, 9, -8, 3, 0, 11)
    s.paving(-4, 4, -8, 8)
    s.box(-4, 1, -2, -4, 4, 0, AIR)
    s.box(4, 1, -2, 4, 4, 0, AIR)
    s.box(-4, 8, -4, 4, 8, -2, TILE)
    for x in range(-4, 5, 2):
        s.put(x, 9, -4, CUT)
        s.put(x, 9, -2, CUT)
    s.arch(0, -3, 0, span=4, rise=7)
    s.crystal(-6, 1, -5)
    s.crystal(6, 1, -5)
    s.reliquary(6, 1, -7)
    sculk(s, -7, 0, -1)
    s.entry(7)


def bridge(s):
    s.paving(-6, 6, -10, 10)
    s.box(-4, 1, -8, 4, 1, 8, POLISHED)
    s.box(-3, 2, -7, 3, 2, 7, TILE)
    for x in (-3, 3):
        s.box(x, 3, -7, x, 3, 6, EDGE)
        for z in (-6, 0, 6):
            s.column(x + (2 if x > 0 else -2), z, 0, 7)
    for z in (-6, 0, 6):
        s.arch(0, z, 2, span=3, rise=5)
    for x in (-1, 0, 1):
        stairs(s, x, 1, 9, "north")
        stairs(s, x, 2, 8, "north")
    s.crystal(2, 3, -7)
    s.reliquary(-2, 3, -6)
    sculk(s, -5, 0, 4)
    s.entry(10)


def quarry(s):
    s.paving(-9, 9, -7, 7)
    s.box(-9, 1, -7, 9, 2, -6, RUBBLE)
    for x in (-8, -6, 6, 8):
        s.box(x, 1, -5, x, 3 + abs(x) // 2, 2, VOID)
        s.put(x, 4 + abs(x) // 2, -1, CRACKED)
    s.box(-2, 1, -4, 2, 1, -1, BRICK)
    s.put(0, 2, -4, "timewarp:deepslate_temporalite_ore")
    s.put(2, 2, -3, "timewarp:ancient_research_device")
    s.arch(0, -2, 0, span=3, rise=7)
    s.crystal(-2, 2, -3)
    s.reliquary(3, 1, -3)
    sculk(s, -4, 0, 3)
    s.entry(6)


def compact_outpost(s):
    s.paving(-7, 7, -5, 4)
    s.paving(-4, 4, -6, -5)
    for x in (-6, 6):
        for z in (-4, 2):
            s.column(x, z, 0, 6)
        for z in range(-3, 2):
            s.ruined_wall(x, z, 2 + z % 3)
    s.box(-6, 1, -5, 6, 4, -5, BRICK)
    s.terraced_roof(7, 0, -6, 6, 3)
    s.paving(-5, 5, 1, 5)
    for x in (-4, 4):
        s.box(x - 1, 1, 4, x + 1, 1, 4, SLAB)
    s.entry(3)
    s.put(0, 1, -4, "timewarp:ancient_console_1", facing="south")
    s.reliquary(-4, 1, -3)
    s.crystal(4, 0, -3)
    sculk(s, -5, 0, 1)


# ID, plan, half-width, half-length, terrain profile, lottery weight, signature loot
LANDMARKS = (
    ("void_village/blacksmith", smithy, 7, 6, "lowlands", 2, "minecraft:copper_ingot"),
    ("void_village/house1", survey_house, 6, 7, "woodlands", 3, "timewarp:memory_crystal_001"),
    ("void_village/house2", refuge, 6, 7, "lowlands", 3, "minecraft:coal"),
    ("void_village/house3", watchtower, 7, 7, "uplands", 3, "minecraft:spyglass"),
    ("memory_archive", archive, 10, 9, "woodlands", 2, "timewarp:memory_crystal_002"),
    ("survey_observatory", observatory, 9, 9, "uplands", 2, "timewarp:memory_crystal_003"),
    ("crystal_conservatory", conservatory, 8, 10, "woodlands", 2, "minecraft:amethyst_shard"),
    ("temporal_laboratory", laboratory, 10, 8, "lowlands", 2, "timewarp:memory_crystal_004"),
    ("rune_sanctuary_stability", stability, 7, 6, "lowlands", 2, "timewarp:rune_stability"),
    ("rune_sanctuary_flow", flow, 5, 10, "lowlands", 2, "timewarp:rune_flow"),
    ("rune_sanctuary_echo", echo, 8, 7, "woodlands", 2, "timewarp:rune_echo"),
    ("rune_sanctuary_convergence", convergence, 8, 8, "uplands", 2, "timewarp:rune_convergence"),
    ("temporal_relay", relay, 6, 8, "uplands", 3, "timewarp:memory_crystal_005"),
    ("calibration_court", calibration, 9, 8, "lowlands", 3, "timewarp:temporal_rune"),
    ("seal_bastion", bastion, 10, 9, "uplands", 2, "timewarp:memory_crystal_006"),
    ("processional_bridge", bridge, 6, 11, "lowlands", 3, "timewarp:memory_crystal_007"),
    ("void_quarry", quarry, 10, 8, "uplands", 3, "timewarp:temporalite"),
)

MARCHES = "timewarp:void_marches"


def write(path, content):
    target = DATA / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(content, indent=2) + "\n", encoding="utf-8")


def void_marches():
    features = [[] for _ in range(11)]
    features[6] = [f"minecraft:ore_{ore}" for ore in (
        "dirt", "gravel", "coal_upper", "coal_lower", "iron_upper", "iron_middle", "iron_small",
        "gold", "gold_lower", "redstone", "redstone_lower", "diamond", "diamond_large", "diamond_buried",
        "lapis", "lapis_buried", "copper")] + ["timewarp:temporalite_ore"]
    features[9] = ["timewarp:marches_rubble", "timewarp:marches_crystals", "timewarp:petrified_remains"]
    features[10] = ["timewarp:void_terrain"]
    write("worldgen/biome/void_marches.json", {
        "has_precipitation": False, "temperature": 0.6, "downfall": 0.0,
        "effects": {"fog_color": 0x59636B, "sky_color": 0x64727F, "water_color": 0x2F474C,
                    "water_fog_color": 0x243238, "grass_color": 0x515352, "foliage_color": 0x464B49,
                    "particle": {"probability": 0.009, "options": {"type": "minecraft:white_ash"}},
                    "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 7200,
                                   "block_search_extent": 8, "offset": 2.0}},
        "carvers": {"air": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"], "liquid": []},
        "features": features,
        "spawners": {"monster": [{"type": kind, "weight": weight, "minCount": 1, "maxCount": 3}
                                 for kind, weight in (("minecraft:skeleton", 25), ("minecraft:zombie", 20),
                                                      ("minecraft:spider", 15))],
                     **{group: [] for group in ("creature", "ambient", "water_creature", "water_ambient",
                                                "underground_water_creature", "axolotls", "misc")}},
        "spawn_costs": {},
    })
    write("../minecraft/tags/worldgen/biome/is_overworld.json", {"replace": False, "values": [MARCHES]})
    write("worldgen/configured_feature/marches_rubble.json", {
        "type": "minecraft:block_pile", "config": {"state_provider": {
            "type": "minecraft:weighted_state_provider", "entries": [
                {"data": {"Name": block}, "weight": weight} for block, weight in
                (("timewarp:void_deepslate", 6), ("timewarp:void_shale", 4), ("timewarp:void_cobblestone", 3),
                 ("timewarp:void_sediment", 2), ("minecraft:sculk", 1))],
        }},
    })
    write("worldgen/configured_feature/marches_crystals.json", {
        "type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider",
                                                                  "state": {"Name": CRYSTAL}}},
    })
    for name, chance in (("marches_rubble", 4), ("marches_crystals", 6)):
        write(f"worldgen/placed_feature/{name}.json", {"feature": f"timewarp:{name}", "placement": [
            {"type": "minecraft:rarity_filter", "chance": chance}, {"type": "minecraft:in_square"},
            {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
            {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
                {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
                {"type": "minecraft:matching_blocks", "offset": [0, -1, 0],
                 "blocks": ["timewarp:void_deepslate", "timewarp:void_ash"]},
            ]}},
            {"type": "minecraft:biome"},
        ]})
    for feature in ("void_terrain", "petrified_remains"):
        write(f"worldgen/configured_feature/{feature}.json", {"type": f"timewarp:{feature}", "config": {}})
    write("worldgen/placed_feature/void_terrain.json", {"feature": "timewarp:void_terrain", "placement": []})
    write("worldgen/placed_feature/petrified_remains.json", {"feature": "timewarp:petrified_remains", "placement": [
        {"type": "minecraft:rarity_filter", "chance": 6}, {"type": "minecraft:in_square"},
        {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}, {"type": "minecraft:biome"},
    ]})


def register(name, template, relief, entrance=0, weight=2, compact=None):
    settings = {
        "type": "timewarp:surface_ruin", "biomes": "#timewarp:surface_ruins/settlements",
        "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "none",
        "template": f"timewarp:{template}", "max_relief": relief, "entrance_floor": entrance,
        "settlement": compact is not None, "module_weight": weight,
    }
    if compact:
        settings["compact_template"] = f"timewarp:{compact}"
    write(f"worldgen/structure/{name}.json", settings)


def make_loot(loot_id, signature):
    def item(name, weight=1):
        return {"type": "minecraft:item", "name": name, "weight": weight}

    write(f"loot_tables/chests/surface/{loot_id}.json", {"type": "minecraft:chest", "pools": [
        {"rolls": 1, "entries": [item(signature)]},
        {"rolls": 3, "entries": [
            item("timewarp:void_shard", 3), item("minecraft:amethyst_shard", 2),
            item("minecraft:iron_nugget", 2), item("minecraft:coal", 2), item("minecraft:copper_ingot", 2),
        ]},
    ]})


def main():
    chamber()
    temple()
    outpost()
    test_workshop()
    void_marches()
    for group in ("lowlands", "woodlands", "uplands", "settlements"):
        write(f"tags/worldgen/biome/surface_ruins/{group}.json",
              {"replace": True, "values": [MARCHES]})
    for landmark in ("temporal_chamber", "timewarp_temple", "void_village"):
        write(f"tags/worldgen/biome/has_structure/{landmark}.json",
              {"replace": True, "values": [MARCHES]})
    register("temporal_chamber", "temporal_chamber/chamber", 8, 1, weight=1)
    register("timewarp_temple", "timewarp-temple", 7)
    compact = Landmark(7, 6, "archive")
    compact_outpost(compact)
    compact.finish("void_village/compact_outpost.nbt")
    register("void_village", "void_village/village_combined", 7,
             compact="void_village/compact_outpost")
    for name, plan, width, depth, profile, weight, signature in LANDMARKS:
        site = Landmark(width, depth, f"surface/{name}")
        plan(site)
        site.finish(name + ".nbt")
        register(name, name, 5 if profile != "uplands" else 6, weight=weight)
        make_loot(name, signature)
    write("worldgen/structure_set/surface_civilization.json", {
        "structures": [{"structure": "timewarp:void_village", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": 18, "separation": 14, "salt": 193847,
                      "exclusion_zone": {"other_set": "minecraft:villages", "chunk_count": 7}},
    })


if __name__ == "__main__":
    main()
