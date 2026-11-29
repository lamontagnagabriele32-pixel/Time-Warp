"""Shared template authoring primitives and the original three landmarks."""
from pathlib import Path
import gzip
import io
import random

from nbtlib import Compound, File, Int, List, String

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/data/timewarp/structures"
AIR = "air"
BRICK = "timewarp:void_deepslate_bricks"
TILE = "timewarp:void_deepslate_tiles"
POLISHED = "timewarp:polished_void_deepslate"
VOID = "timewarp:void_stone_bricks"
CUT = "timewarp:chiseled_void_deepslate"
PILLAR = "timewarp:ancient_void_pillar"
RUNE = "timewarp:rune_deepslate"
CRACKED = "timewarp:cracked_void_deepslate_tiles"
LAMP = "soul_lantern"


class Template:
    def __init__(self, radius, depth):
        self.cells = {}
        self.radius = radius
        self.depth = depth

    def put(self, x, y, z, block, nbt=None, **properties):
        if ":" not in block:
            block = f"minecraft:{block}"
        self.cells[x, y, z] = (block, tuple(sorted(properties.items())), nbt)

    def box(self, x1, y1, z1, x2, y2, z2, block, **properties):
        for y in range(y1, y2 + 1):
            for z in range(z1, z2 + 1):
                for x in range(x1, x2 + 1):
                    self.put(x, y, z, block, **properties)

    def room(self, x1, x2, z1, z2, floor, ceiling):
        self.box(x1, floor, z1, x2, ceiling, z2, BRICK)
        self.box(x1 + 1, floor + 1, z1 + 1, x2 - 1, ceiling - 1, z2 - 1, AIR)
        self.box(x1 + 1, floor, z1 + 1, x2 - 1, floor, z2 - 1, TILE)

    def column(self, x, z, floor, top):
        self.box(x - 1, floor + 1, z - 1, x + 1, floor + 1, z + 1, POLISHED)
        self.box(x, floor + 2, z, x, top - 1, z, PILLAR, axis="y")
        for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            self.box(x + dx, floor + 2, z + dz, x + dx, top - 2, z + dz, BRICK)
        self.box(x - 1, top, z - 1, x + 1, top, z + 1, CUT)

    def arch(self, x, z, floor, span=3, rise=7, along_z=False):
        for across in range(-span, span + 1):
            height = rise - max(0, abs(across) - 1)
            ax, az = (x, z + across) if along_z else (x + across, z)
            if across == 0:
                self.put(ax, floor + height, az, CUT)
            else:
                facing = ("north" if across < 0 else "south") if along_z else ("west" if across < 0 else "east")
                self.put(ax, floor + height, az, "timewarp:void_arch", facing=facing)
            if abs(across) == span:
                self.box(ax, floor + 1, az, ax, floor + height - 1, az, PILLAR, axis="y")
            elif abs(across) > 1:
                self.put(ax, floor + height + 1, az, VOID)

    def chest(self, x, y, z, loot):
        self.put(x, y, z, "timewarp:ancient_cache", Compound({
            "id": String("timewarp:ancient_cache"), "LootTable": String(f"timewarp:chests/{loot}"),
        }))

    def finish(self, name):
        palette = {}
        blocks = []
        size_y = max(y for _, y, _ in self.cells) + 1
        for (x, y, z), (block, properties, nbt) in sorted(
            self.cells.items(), key=lambda entry: (entry[0][1], entry[0][2], entry[0][0])
        ):
            assert abs(x) <= self.radius and abs(z) <= self.depth and y >= 0
            state = palette.setdefault((block, properties), len(palette))
            entry = Compound({"pos": List[Int]([x + self.radius, y, z + self.depth]), "state": Int(state)})
            if nbt is not None:
                entry["nbt"] = nbt
            blocks.append(entry)
        states = []
        for block, properties in palette:
            state = Compound({"Name": String(block)})
            if properties:
                state["Properties"] = Compound({key: String(value) for key, value in properties})
            states.append(state)
        file = File({
            "DataVersion": Int(3465), "size": List[Int]([2 * self.radius + 1, size_y, 2 * self.depth + 1]),
            "palette": List[Compound](states), "blocks": List[Compound](blocks),
            "entities": List[Compound](),
        })
        output = io.BytesIO()
        file.write(output)
        target = ROOT / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(gzip.compress(output.getvalue(), mtime=0))


def chamber():
    site = Template(21, 28)
    for x in range(-15, 16):
        for z in range(-15, 16):
            span = max(abs(x), abs(z))
            diagonal = abs(x) + abs(z)
            if diagonal > 23:
                continue
            if span == 15 or diagonal == 23:
                site.box(x, 0, z, x, 11, z, VOID)
                for y, block in ((1, POLISHED), (5, BRICK), (9, CUT)):
                    site.put(x, y, z, block)
            else:
                floor = POLISHED if span in (7, 12) or min(abs(x), abs(z)) == 1 else TILE
                site.put(x, 0, z, BRICK)
                site.put(x, 1, z, floor)
                # A three-tier corbelled vault. Each ring has its own spring line.
                roof = 17 if span < 7 else 15 if span < 11 else 12
                site.box(x, 2, z, x, roof - 1, z, AIR)
                site.put(x, roof, z, BRICK)
                upper_roof = {7: 17, 11: 15}.get(span)
                if upper_roof is not None:
                    site.box(x, roof, z, x, upper_roof, z, VOID)

    # Processional corridors with a dogleg at the exposed north end.
    for z1, z2 in ((-24, -14), (14, 28)):
        site.room(-4, 4, z1, z2, 1, 8)
        site.box(-3, 2, z1, 3, 6, z2, AIR)
        for z in range(z1 + 1, z2, 3):
            site.arch(0, z, 1, rise=6)
            for x in (-2, 2):
                site.put(x, 2, z, LAMP)
    site.room(-4, 9, -28, -22, 1, 8)
    site.box(-3, 2, -26, 9, 6, -23, AIR)
    site.box(-3, 2, -23, 3, 6, -22, AIR)
    site.put(9, 1, -25, "sculk")
    site.box(-2, 2, 23, 2, 4, 25, "timewarp:void_cobblestone")
    site.box(1, 2, 23, 2, 3, 25, AIR)

    for side in (-1, 1):
        if side < 0:
            site.room(-21, -14, -5, 5, 1, 8)
            site.box(-15, 2, 2, -14, 6, 4, AIR)
            site.box(-15, 2, -4, -14, 5, -2, AIR)
        else:
            site.room(14, 21, -5, 5, 1, 8)
            site.box(14, 2, -4, 15, 6, -2, AIR)
            site.box(14, 2, 2, 15, 5, 4, AIR)
        for z in (-3, 3):
            site.arch(14 * side, z, 1, span=2, rise=6, along_z=True)
            site.put(18 * side, 2, z, LAMP)
        for z in (-6, 6):
            site.column(10 * side, z, 1, 10)
            site.column(z, 10 * side, 1, 10)
        site.chest(19 * side, 2, 0, "temporal_chamber" if side == -1 else "relay")

    for x in range(-4, 5):
        for z in range(-4, 5):
            d = abs(x) + abs(z)
            if d <= 6:
                site.put(x, 2, z, POLISHED if abs(x) == 4 or abs(z) == 4 else "timewarp:void_floor_tile")
                if d in (3, 6) and (x == 0 or z == 0 or abs(x) == abs(z)):
                    site.put(x, 2, z, "timewarp:temporal_circle")
            if d <= 2:
                site.put(x, 3, z, "timewarp:chiseled_void_stone")
    site.put(0, 3, 0, "timewarp:temporal_gate_core")

    # Floor lanterns reveal the four approaches without lighting the outer vault.
    for x in (-5, 5):
        for z in (-5, 5):
            site.put(x, 2, z, "timewarp:chiseled_void_stone")
            site.put(x, 3, z, LAMP)
    for x, z in ((-8, -4), (-4, 8), (4, -8), (8, 4)):
        site.put(x, 14, z, CUT)
        site.box(x, 11, z, x, 13, z, "chain", axis="y")
        site.put(x, 10, z, LAMP, hanging="true")

    # Cardinal shrines sit in the inner face of each wall. Low side aisles lead behind them.
    for dx, dz, name in ((0, -1, "stability"), (1, 0, "flow"), (0, 1, "echo"), (-1, 0, "convergence")):
        for distance in range(11, 14):
            for wide in range(-1, 2):
                x, z = dx * distance + dz * wide, dz * distance + dx * wide
                site.put(x, 2, z, "timewarp:chiseled_void_stone")
                if distance != 11 or wide != 0:
                    site.box(x, 3, z, x, 7, z, CUT if wide else POLISHED)
        site.put(dx * 11, 3, dz * 11, f"timewarp:rune_core_{name}", active="false")
        site.put(dx * 11, 6, dz * 11, RUNE)
        for distance in range(5, 11):
            site.put(dx * distance, 1, dz * distance, CUT if distance % 2 else VOID)
        site.put(dx * 10, 2, dz * 10, POLISHED)
        for direction in (-1, 1):
            site.put(dx * 12 + dz * 2 * direction, 2, dz * 12 + dx * 2 * direction, LAMP)

    # A sealed maintenance cut-through from the archive to the approach.
    site.room(-20, -3, -26, -24, 1, 6)
    site.room(-21, -17, -25, -4, 1, 6)
    site.box(-19, 2, -25, -4, 4, -25, AIR)
    site.box(-20, 2, -25, -18, 4, -4, AIR)
    site.box(-4, 2, -25, -4, 3, -25, CRACKED)
    site.put(-19, 2, -15, LAMP)
    site.put(18, 2, 0, "timewarp:ancient_module", facing="west")

    for x, z in ((-8, -11), (10, 9), (8, -12), (-9, 10), (20, -3), (-20, 3)):
        sculk(site, x, 1, z)

    # Eaves, buttress caps and lit shrine plinths remain visible from the surface.
    for dx, dz in ((0, -1), (1, 0), (0, 1), (-1, 0)):
        for side in (-1, 1):
            x, z = 9 * dx + 4 * dz * side, 9 * dz + 4 * dx * side
            site.put(x, 2, z, "timewarp:chiseled_void_stone")
            site.put(x, 3, z, "timewarp:temporal_crystal_cluster")
    for x, z in ((-11, -6), (-11, 6), (11, -6), (11, 6), (-6, -11), (6, -11), (-6, 11), (6, 11)):
        site.box(x, 14, z, x, 16, z, PILLAR, axis="y")
        site.put(x, 17, z, CUT)
    for x, z in ((-7, -7), (7, -7), (-7, 7), (7, 7)):
        site.put(x, 17, z, CUT)
        site.put(x, 18, z, "timewarp:temporal_crystal_cluster")
    for x in range(-6, 7):
        for z in range(-6, 7):
            if abs(x) + abs(z) in (4, 6):
                site.put(x, 17, z, RUNE if x == 0 or z == 0 else CUT)
    for x in (-4, 4):
        for z in (17, 21, 27):
            site.box(x, 1, z, x, 7, z, PILLAR, axis="y")
            site.put(x, 8, z, CUT)
            if z == 27:
                site.put(x, 9, z, "timewarp:temporal_crystal_cluster")
    site.arch(0, 28, 1, span=4, rise=6)
    for (x, y, z), (block, _, _) in tuple(site.cells.items()):
        if y == 1 and block != "minecraft:air":
            site.put(x, 0, z, BRICK)
    site.finish("temporal_chamber/chamber.nbt")


def sculk(site, x, floor, z):
    for dx, dz in ((0, 0), (-1, 0), (1, 0), (0, 1)):
        site.put(x + dx, floor, z + dz, "sculk")
    site.put(x - 1, floor + 1, z + 1, "sculk_vein", down="true", waterlogged="false")
    site.put(x, floor + 1, z, "sculk_catalyst", bloom="false")
    site.put(x + 1, floor + 1, z, "sculk_sensor", sculk_sensor_phase="inactive", power="0", waterlogged="false")


def stairs(site, x, y, z, facing):
    site.put(x, y, z, "timewarp:void_deepslate_bricks_stairs", facing=facing, half="bottom",
             shape="straight", waterlogged="false")


def temple():
    site = Template(18, 22)
    rng = random.Random(27)
    # Open the old excavation shell into a basilica with side galleries and two chapels.
    for x in range(-18, 19):
        for z in range(-22, 23):
            edge = abs(x) == 18 or abs(z) == 22
            stone = POLISHED if edge or x % 5 == 0 or z % 5 == 0 else TILE
            if not edge and rng.randrange(16) == 0:
                stone = CRACKED
            site.put(x, 0, z, stone)

    for side in (-1, 1):
        wall = side * 12
        for z in (-16, -8, 0, 8, 16):
            site.column(wall, z, 0, 12)
            site.put(side * 13, 6, z, RUNE)
            site.put(side * 14, 1, z, CUT)
            site.put(side * 14, 2, z, "timewarp:temporal_crystal_cluster")
        for z in (-12, -4, 4, 12):
            site.arch(wall, z, 0, span=4, rise=9, along_z=True)
        x1, x2 = sorted((side * 12, side * 18))
        site.room(x1, x2, -22, -13, 0, 8)
        site.box(wall, 1, -17, wall, 4, -15, AIR)
        site.box(x1 + 1, 3, -13, x2 - 1, 5, -13, AIR)
        site.box(x1, 9, -22, x2, 9, -13, TILE)
        for z in (-21, -14):
            site.box(side * 17, 9, z, side * 17, 11, z, PILLAR, axis="y")
            site.put(side * 17, 12, z, CUT)
        for z in (10, 14, 18, 22):
            for y in (1, 2):
                site.put(side * 17, y, z, BRICK if y == 1 else CRACKED)

    # East/west roof slopes and the open processional porch make the silhouette legible from afar.
    for x in range(-12, 13):
        tier = max(0, 4 - abs(x) // 3)
        for z in range(-19, 18):
            surface = CUT if x in (-12, 0, 12) or z in (-19, 17) else TILE
            site.put(x, 13 + tier, z, surface)
            if abs(x) % 3 == 0:
                site.put(x, 12 + tier, z, POLISHED)
        for z in (-19, 17):
            site.box(x, 12, z, x, 12 + tier, z, VOID)
            if x % 4 == 0:
                site.put(x, 12 + tier, z, RUNE)
    for z in (-15, -5, 5, 15):
        site.put(0, 17, z, CUT)
        site.put(0, 18, z, "timewarp:temporal_crystal_cluster")
    site.box(-11, 1, -19, 11, 11, -19, BRICK)
    site.arch(0, 17, 0, span=6, rise=12)
    for x in (-8, 8):
        site.column(x, 18, 0, 12)
        site.put(x, 13, 18, "timewarp:temporal_crystal_cluster")
    site.arch(0, 21, 0, span=5, rise=8)

    for z in (19, 14, 9, 4, -1, -6, -11):
        site.arch(0, z, 0, span=4, rise=9)
        for x in (-7, 7):
            site.column(x, z, 0, 10)
    for level in range(1, 5):
        front = -3 - level
        site.box(-10 + level, level, -16, 10 - level, level, front, VOID)
        for x in range(-3, 4):
            stairs(site, x, level, front + 1, "north")

    for x in (-5, 5):
        for z in (-15, -8):
            site.column(x, z, 4, 11)
            site.put(x + (2 if x < 0 else -2), 5, z, LAMP)
    site.arch(0, -8, 4, span=5, rise=7)
    site.arch(0, -15, 4, span=5, rise=7)
    site.chest(0, 5, -16, "sanctuary")
    for z in (0, 7, 15):
        for x in (-13, 13):
            site.put(x, 1, z, LAMP)
    for x, z in ((-12, -9), (-10, 1), (14, 6)):
        sculk(site, x, 0, z)
    for x, z in ((-11, -6), (-12, 7), (11, -6), (12, 7), (0, -19)):
        site.put(x, 1, z, "spawner", Compound({
            "id": String("minecraft:mob_spawner"),
            "SpawnData": Compound({"entity": Compound({"id": String("minecraft:skeleton")})}),
        }))
    for x, z in ((-11, 12), (8, 17), (9, 18), (-10, 13), (15, -7)):
        site.put(x, 1, z, "timewarp:void_cobblestone")
        site.put(x, 2, z, "timewarp:void_deepslate_tiles_slab")
    for x in (-10, 10):
        site.put(x, 1, 17, "timewarp:temporal_crystal_cluster")
    site.finish("timewarp-temple.nbt")


def outpost():
    site = Template(19, 16)
    site.room(-19, 19, -5, 5, 0, 10)
    site.box(-19, 1, -2, 19, 5, 2, AIR)
    site.room(-16, -6, -16, -4, 0, 8)
    site.room(4, 16, -15, -4, 0, 11)
    site.room(-12, 13, 4, 16, 0, 12)
    site.box(-12, 1, -5, -10, 5, -4, AIR)
    site.box(8, 1, -5, 11, 5, -4, AIR)
    site.box(-2, 1, 4, 2, 6, 5, AIR)
    for x in (-15, -8, 0, 8, 15):
        site.arch(x, 0, 0, rise=7, along_z=True)
        for z in (-2, 2):
            site.put(x, 1, z, LAMP)
        for z in (-1, 0, 1):
            site.put(x, 0, z, CUT)

    # Foundry, with a sunken forge channel and the surviving workbench.
    for x in (-15, -7):
        site.put(x, 1, -14, "timewarp:ancient_module", facing="south")
    site.box(-13, 0, -14, -9, 0, -14, "magma_block")
    site.box(-13, 1, -14, -9, 1, -14, "timewarp:void_deepslate_tiles_slab")
    site.put(-11, 1, -12, "timewarp:temporal_forge", facing="south")
    site.chest(-8, 1, -12, "relay")
    site.put(-10, 1, -7, LAMP)

    # Survey galleries. The floor climbs to an archive and a view back to the concourse.
    for level in range(1, 5):
        z = -5 - level
        site.box(6, level, z - 1, 14, level, z - 1, VOID)
        for x in range(7, 14):
            stairs(site, x, level, z, "north")
    site.box(5, 4, -14, 15, 4, -10, TILE)
    site.arch(10, -12, 4, span=4, rise=5)
    site.put(6, 5, -13, "timewarp:rune_research_table")
    site.chest(10, 5, -14, "archive")
    site.put(14, 5, -13, LAMP)
    site.put(12, 5, -12, "timewarp:ancient_hologram_projector", facing="south")

    for x in (-8, 9):
        for z in (8, 13):
            site.column(x, z, 0, 9)
    site.arch(0, 8, 0, span=5, rise=8)
    site.box(-5, 1, 11, 5, 1, 14, VOID)
    for x in (-4, 4):
        site.put(x, 2, 13, LAMP)
        site.put(x, 1, 10, "timewarp:void_deepslate_tiles_slab")
    site.put(-3, 2, 13, "timewarp:ancient_console_1", facing="north")
    site.put(2, 2, 13, "timewarp:ancient_research_device")
    site.put(4, 2, 12, "timewarp:temporal_crystal_cluster")
    site.chest(0, 2, 14, "relay")
    site.box(8, 1, 14, 10, 2, 15, "timewarp:void_cobblestone")
    site.box(10, 3, 15, 10, 5, 15, CRACKED)
    for x, z in ((-10, 12), (11, 9), (16, 3), (14, -7)):
        sculk(site, x, 0, z)
    # The memorial wing opens to the sky. Carved piers and a gallery frame its approach.
    site.box(-8, 12, 7, 9, 12, 14, AIR)
    for x in (-10, -6, 6, 10):
        site.box(x, 1, 15, x, 9, 15, PILLAR, axis="y")
        site.put(x, 10, 15, CUT)
        site.put(x, 11, 15, "timewarp:temporal_crystal_cluster")
    for x1, x2 in ((-9, -7), (-5, -3), (3, 5), (7, 9)):
        site.box(x1, 3, 16, x2, 7, 16, AIR)
        site.box(x1, 8, 16, x2, 8, 16, "timewarp:void_arch")
        site.box(x1, 2, 16, x2, 2, 16, POLISHED)
    site.arch(0, 16, 0, span=4, rise=9)
    for x in range(-12, 14):
        site.put(x, 11, 16, RUNE if x % 4 == 0 else CUT)
        if x % 3 != 0:
            site.put(x, 12, 16, AIR)
    for x in (-12, 0, 12):
        site.box(x, 11, -3, x, 11, 3, TILE)
        for z in (-3, 3):
            site.put(x, 12, z, CUT)
    for x, z1, z2 in ((-16, -14, -7), (16, -13, -7)):
        for z in range(z1, z2 + 1, 3):
            site.box(x, 3, z, x, 5, z, AIR)
            site.put(x, 6, z, "timewarp:void_arch")

    # A split approach enters the memorial wing and leaves both concourse exits usable.
    site.box(-1, 1, 16, 1, 5, 16, AIR)
    site.box(-1, 1, 15, 1, 5, 15, AIR)
    for x in (-1, 1):
        stairs(site, x, 1, 15, "north")
    site.finish("void_village/village_combined.nbt")



def test_workshop():
    site = Template(2, 2)
    site.box(-2, 0, -2, 2, 0, 2, TILE)
    site.box(-2, 1, -2, 2, 3, 2, AIR)
    site.put(-1, 1, -1, "timewarp:temporal_forge")
    site.put(0, 1, -1, "timewarp:temporal_energy_cell", charged="false")
    site.finish("tests/workshop.nbt")


if __name__ == "__main__":
    chamber()
    temple()
    outpost()
    test_workshop()
