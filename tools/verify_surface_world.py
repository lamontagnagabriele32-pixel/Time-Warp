"""Verify natural structure starts and generated block palettes on a fresh Forge server.

Pass an isolated Forge 1.20.1/47.4.10 installation containing the Time Warp JAR,
a local server.properties with the requested verification world, and its EULA file.
Requires nbtlib. The server is stopped gracefully at the end.
"""
from argparse import ArgumentParser
from collections import deque
from functools import lru_cache
from itertools import product
import gzip
import io
import json
import os
from pathlib import Path
from queue import Empty, Queue
import re
import struct
import subprocess
from threading import Thread
import time
import zlib

import nbtlib

DATA = Path(__file__).resolve().parents[1] / "src/main/resources/data/timewarp"
VILLAGE = "timewarp:void_village"
HOMES = {"timewarp:void_village/house1", "timewarp:void_village/house2"}
ROAD = {"timewarp:void_cobblestone", "timewarp:cracked_void_deepslate_tiles", "timewarp:polished_void_deepslate"}
UNSUPPORTED = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air", "minecraft:water", "minecraft:lava"}
FOUNDATION = "timewarp:void_stone_bricks"
JAVA = Path(os.environ["JAVA_HOME"]) / ("bin/java.exe" if os.name == "nt" else "bin/java")
FORGE = "libraries/net/minecraftforge/forge/1.20.1-47.4.10"


class Console:
    def __init__(self, instance, log):
        platform = "win_args.txt" if os.name == "nt" else "unix_args.txt"
        self.process = subprocess.Popen([str(JAVA), "-Xmx3G", f"@{FORGE}/{platform}", "nogui"],
                                        cwd=instance, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=subprocess.STDOUT, encoding="utf-8", errors="replace",
                                        creationflags=subprocess.CREATE_NO_WINDOW if os.name == "nt" else 0)
        self.queue = Queue()
        self.thread = Thread(target=self.capture, args=(log,), daemon=True)
        self.thread.start()

    def capture(self, log):
        with log.open("w", encoding="utf-8") as output:
            for line in self.process.stdout:
                output.write(line)
                output.flush()
                self.queue.put(line)
        self.queue.put(None)

    def wait(self, pattern, timeout=160):
        expires = time.monotonic() + timeout
        while time.monotonic() < expires:
            try:
                line = self.queue.get(timeout=1)
            except Empty:
                continue
            if line is None:
                raise RuntimeError(f"Server exited while waiting for {pattern}")
            if match := re.search(pattern, line):
                print(line.strip(), flush=True)
                return match
        raise TimeoutError(pattern)

    def send(self, command):
        # The dedicated server drains its console queue inside a tick. Let that tick
        # finish between expensive locate and synchronous save commands.
        time.sleep(0.25)
        self.process.stdin.write(command + "\n")
        self.process.stdin.flush()

    def stop(self):
        if self.process.poll() is None:
            try:
                self.send("stop")
            except OSError:
                if self.process.poll() is None:
                    self.process.wait(timeout=10)
            self.process.wait(timeout=120)
        self.thread.join(timeout=5)
        try:
            self.process.stdin.close()
        except OSError:
            pass


class RegionReader:
    def __init__(self, world):
        self.region = world / "region"

    @lru_cache(maxsize=160)
    def chunk(self, cx, cz):
        path = self.region / f"r.{cx // 32}.{cz // 32}.mca"
        with path.open("rb") as file:
            file.seek(4 * ((cx % 32) + (cz % 32) * 32))
            sector = int.from_bytes(file.read(3), "big")
            if not sector:
                raise AssertionError(f"Missing generated chunk {cx}, {cz}")
            file.seek(sector * 4096)
            size, compression = struct.unpack(">IB", file.read(5))
            content = file.read(size - 1)
        decoder = {1: gzip.decompress, 2: zlib.decompress, 3: lambda blob: blob}[compression]
        return nbtlib.File.parse(io.BytesIO(decoder(content)))

    @lru_cache(maxsize=256)
    def section(self, cx, sy, cz):
        for section in self.chunk(cx, cz)["sections"]:
            if int(section["Y"]) == sy and "block_states" in section:
                return section["block_states"]
        return None

    def block(self, x, y, z):
        section = self.section(x // 16, y // 16, z // 16)
        if section is None:
            return "minecraft:air"
        palette = section["palette"]
        if len(palette) == 1:
            return str(palette[0]["Name"])
        index = (y % 16) * 256 + (z % 16) * 16 + x % 16
        bits = max(4, (len(palette) - 1).bit_length())
        per_long = 64 // bits
        packed = int(section["data"][index // per_long])
        return str(palette[(packed >> ((index % per_long) * bits)) & ((1 << bits) - 1)]["Name"])

    @lru_cache(maxsize=256)
    def biome_section(self, cx, sy, cz):
        for section in self.chunk(cx, cz)["sections"]:
            if int(section["Y"]) != sy:
                continue
            return section["biomes"]
        raise AssertionError((cx, sy, cz, "missing biome section"))

    def biome(self, x, y, z):
        data = self.biome_section(x // 16, y // 16, z // 16)
        palette = data["palette"]
        if len(palette) == 1:
            return str(palette[0])
        index = (y % 16 // 4) * 16 + (z % 16 // 4) * 4 + x % 16 // 4
        bits = (len(palette) - 1).bit_length()
        per_long = 64 // bits
        packed = int(data["data"][index // per_long])
        return str(palette[(packed >> ((index % per_long) * bits)) & ((1 << bits) - 1)])


def local_to_world(position, piece, size):
    x, y, z = (int(axis) for axis in position)
    cx, cz = int(size[0]) // 2, int(size[2]) // 2
    dx, dz = x - cx, z - cz
    rx, rz = {"NONE": (dx, dz), "CLOCKWISE_90": (-dz, dx),
              "CLOCKWISE_180": (-dx, -dz), "COUNTERCLOCKWISE_90": (dz, -dx)}[str(piece["Rotation"])]
    return int(piece["OriginX"]) + cx + rx, int(piece["OriginY"]) + y, int(piece["OriginZ"]) + cz + rz


def footing(reader, x, y, z):
    bottom = y - 1
    while bottom >= -64 and reader.block(x, bottom, z) == FOUNDATION:
        bottom -= 1
    return y - bottom - 1, bottom >= -64 and reader.block(x, bottom, z) not in UNSUPPORTED


def assert_biome(reader, name, piece, size):
    settings = json.loads((DATA / f"worldgen/structure/{name.split(':')[1]}.json").read_text())
    biome_tag = settings["biomes"].split(":")[1]
    biomes = set(json.loads((DATA / f"tags/worldgen/biome/{biome_tag}.json").read_text())["values"])
    center_x, floor, center_z = local_to_world((int(size[0]) // 2, 0, int(size[2]) // 2), piece, size)
    for y in range(floor, floor - settings["max_relief"] - 1, -1):
        biome = reader.biome(center_x, y, center_z)
        if biome in biomes:
            return biome
    raise AssertionError((name, center_x, floor, center_z, "incompatible biome"))


def assert_generated(reader, name, locate, piece, source):
    size = source["size"]
    biome = assert_biome(reader, name, piece, size)
    palette = [str(entry["Name"]) for entry in source["palette"]]
    entries = source["blocks"]
    floor = [entry for entry in entries if int(entry["pos"][1]) == 0
             and palette[int(entry["state"])].startswith("timewarp:")]
    assert len(floor) > 20, name
    footing_depths = []
    pier_depths = []
    for entry in floor[::max(1, len(floor) // 24)]:
        pos = local_to_world(entry["pos"], piece, size)
        assert reader.block(*pos) == palette[int(entry["state"])], (name, pos, "floor missing")
        x, y, z = pos
        depth, grounded = footing(reader, x, y, z)
        if grounded and depth <= 12:
            footing_depths.append(depth)
            continue
        # Across carver cavities, a shallow floor slab distributes load to nearby piers.
        assert depth > 0, (name, pos, "floor detached from foundation")
        anchors = []
        for dx, dz in product(range(-5, 6), repeat=2):
            px, pz = x + dx, z + dz
            if px % 5 or pz % 5 or reader.block(px, y - 1, pz) != FOUNDATION:
                continue
            pier_depth, supported = footing(reader, px, y, pz)
            if supported:
                anchors.append(pier_depth)
        assert anchors, (name, pos, "foundation has no contact with the ground")
        pier_depths.append(min(anchors))
    sites = []
    for entry in entries:
        if palette[int(entry["state"])] != "timewarp:ancient_cache":
            continue
        x, y, z = local_to_world(entry["pos"], piece, size)
        assert reader.block(x, y, z) == "timewarp:ancient_cache", (name, x, y, z)
        entities = reader.chunk(x // 16, z // 16)["block_entities"]
        loot = next((str(entity.get("LootTable")) for entity in entities
                     if (entity.get("x"), entity.get("y"), entity.get("z")) == (x, y, z)), None)
        assert loot == str(entry["nbt"]["LootTable"]), (name, loot)
        sites.append(loot)
    assert sites, name
    if name in HOMES:
        bed = "minecraft:cyan_bed" if name.endswith("1") else "minecraft:gray_bed"
        beds = [entry for entry in entries if palette[int(entry["state"])] == bed]
        assert len(beds) == 2 and all(reader.block(*local_to_world(entry["pos"], piece, size)) == bed
                                      for entry in beds), (name, "Incomplete bed")
        roof = "timewarp:void_deepslate_tiles_stairs"
        slopes = [entry for entry in entries if palette[int(entry["state"])] == roof]
        assert slopes and all(reader.block(*local_to_world(entry["pos"], piece, size)) == roof
                              for entry in slopes), (name, "Incomplete gabled roof")
        center = int(size[0]) // 2
        facade = int(size[2]) // 2 + (4 if name.endswith("1") else 3)
        for z in range(facade - 1, int(size[2])):
            for y in (1, 2):
                pos = local_to_world((center, y, z), piece, size)
                assert reader.block(*pos) == "minecraft:air", (name, pos, "Blocked entrance")
    if name == "timewarp:temporal_chamber":
        actual_cores = set()
        for entry in entries:
            block = palette[int(entry["state"])]
            if block == "timewarp:temporal_gate_core" or block.startswith("timewarp:rune_core_"):
                assert reader.block(*local_to_world(entry["pos"], piece, size)) == block, block
                actual_cores.add(block)
            assert block != "timewarp:temporal_gate"
        assert len(actual_cores) == 5, actual_cores
    return {
        "id": name, "locate": list(locate), "floor_y": int(piece["OriginY"]), "biome": biome,
        "foundation_max_at_samples": max(footing_depths, default=0), "pier_max_at_samples": max(pier_depths, default=0),
        "rotation": str(piece["Rotation"]), "loot": sites,
    }


def village_pieces(reader, x, z):
    root = reader.chunk(x // 16, z // 16)
    pieces = root["structures"]["starts"][VILLAGE]["Children"]
    assert 3 <= len(pieces) <= 7 and all(str(piece["id"]) == "timewarp:surface_ruin" for piece in pieces)
    return pieces


def assert_roads(reader, piece):
    coordinates = list(map(int, piece["Street"]))
    road = set(zip(coordinates[::3], coordinates[1::3], coordinates[2::3]))
    assert len(road) > 25
    for pos in road:
        assert reader.block(*pos) in ROAD, (pos, "street paving missing", reader.block(*pos))
    connected = {next(iter(road))}
    pending = deque(connected)
    while pending:
        x, y, z = pending.popleft()
        for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            for dy in (-1, 0, 1):
                neighbor = (x + dx, y + dy, z + dz)
                if neighbor in road and neighbor not in connected:
                    connected.add(neighbor)
                    pending.append(neighbor)
    assert len(connected) == len(road), ("disconnected street paving", len(connected), len(road))
    return len(road)


def run(instance, world, report, prior_report=None, spawn_radius=None, required=None, expected_biome=None,
        village_count=None):
    sandbox = instance / world
    if sandbox.exists():
        raise ValueError(f"Verification requires a fresh world directory: {sandbox}")
    properties = (instance / "server.properties").read_text(encoding="utf-8").splitlines()
    if f"level-name={world}" not in properties or "server-ip=127.0.0.1" not in properties:
        raise ValueError("Use a loopback server dedicated to this verification world.")
    entries = {}
    for path in (DATA / "worldgen/structure").rglob("*.json"):
        settings = json.loads(path.read_text())
        if settings.get("type") == "timewarp:surface_ruin":
            name = path.relative_to(DATA / "worldgen/structure").with_suffix("").as_posix()
            for template in (settings["template"], settings.get("compact_template")):
                if template:
                    entries[template] = (f"timewarp:{name}", nbtlib.load(DATA / f"structures/{template.split(':')[1]}.nbt"))
    catalogue = {name for name, _ in entries.values()}
    assert len(catalogue) == 20
    targets = set(required or catalogue)
    if not targets <= catalogue:
        raise ValueError(f"Unknown Time Warp buildings: {targets - catalogue}")
    evidence = {}
    visited = set()
    settlements = []
    seen_templates = set()
    spawn = None
    biome_position = None
    console = Console(instance, report.with_suffix(".server.log"))
    try:
        console.wait(r"Done \(", timeout=240)
        if expected_biome:
            console.send(f"locate biome {expected_biome}")
            match = console.wait(fr"nearest (?:biome )?.*{re.escape(expected_biome)}.* is at \[(-?\d+), (-?\d+), (-?\d+)\]",
                                 timeout=120)
            biome_position = list(map(int, match.groups()))
        console.send("gamerule doMobSpawning false")
        console.wait(r"Gamerule doMobSpawning")
        grid = sorted(product(range(-6, 7), repeat=2), key=lambda p: (max(map(abs, p)), p[0] * p[0] + p[1] * p[1], p))
        origins = [(x * 1800, z * 1800) for x, z in grid]
        if prior_report:
            earlier = json.loads(prior_report.read_text(encoding="utf-8"))["settlements"]
            origins = [tuple(site["locate"]) for site in earlier] + origins
        if spawn_radius:
            console.send("save-all flush")
            console.wait(r"Saved the game")
            info = nbtlib.load(sandbox / "level.dat")["Data"]
            spawn = (int(info["SpawnX"]), int(info["SpawnZ"]))
            origins = [spawn]
        for px, pz in origins:
            console.send(f"execute positioned {px} 100 {pz} run locate structure {VILLAGE}")
            match = console.wait(fr"(?:nearest {VILLAGE} is at \[(-?\d+), [^,]+, (-?\d+)\]|Could not find)", 240)
            if not match.group(1):
                continue
            x, z = map(int, match.groups())
            if spawn_radius:
                distance = ((x - px) ** 2 + (z - pz) ** 2) ** 0.5
                assert distance <= spawn_radius, ("No village within the regression radius", spawn, (x, z), int(distance))
            if (x, z) in visited:
                continue
            visited.add((x, z))
            console.send(f"forceload add {x} {z}")
            console.wait(r"Marked|already marked")
            console.send("save-all flush")
            console.wait(r"Saved the game")
            pieces = village_pieces(RegionReader(sandbox), x, z)
            templates = [str(piece["Template"]) for piece in pieces]
            assert len(set(templates)) == len(templates) and entries[templates[0]][0] == VILLAGE, templates
            names = {entries[template][0] for template in templates}
            assert HOMES <= names, (x, z, "Village must contain both houses")
            should_verify = (bool((names & targets) - evidence.keys()) if required
                             else len(settlements) < 3 or any(template not in seen_templates for template in templates))
            if village_count:
                should_verify = True
            if should_verify:
                bounds = list(zip(*(map(int, piece["BB"]) for piece in pieces)))
                console.send(f"forceload add {min(bounds[0])} {min(bounds[2])} {max(bounds[3])} {max(bounds[5])}")
                console.wait(r"Marked|already marked")
                console.send("save-all flush")
                console.wait(r"Saved the game")
                reader = RegionReader(sandbox)
                road = assert_roads(reader, pieces[0])
                if expected_biome:
                    paving = list(map(int, pieces[0]["Street"]))
                    assert all(reader.biome(*pos) == expected_biome
                               for pos in zip(paving[::3], paving[1::3], paving[2::3])), "Street left the designated biome"
                for template, piece in zip(templates, pieces):
                    name, source = entries[template]
                    record = assert_generated(reader, name, (x, z), piece, source)
                    if expected_biome:
                        assert record["biome"] == expected_biome, ("Village outside its designated biome", record)
                        palette = [str(entry["Name"]) for entry in source["palette"]]
                        for entry in source["blocks"]:
                            if palette[int(entry["state"])] == "minecraft:air":
                                continue
                            pos = local_to_world(entry["pos"], piece, source["size"])
                            assert reader.biome(*pos) == expected_biome, ("Template crosses the biome boundary", name, pos)
                    evidence.setdefault(name, record)
                seen_templates.update(templates)
                settlements.append({"locate": [x, z], "buildings": [entries[t][0] for t in templates],
                                    "nucleus_template": templates[0], "paving_blocks": road})
                result = {"settlements": settlements, "buildings": list(evidence.values())}
                if biome_position:
                    result.update(located_biome=expected_biome, biome_position=biome_position)
                if spawn_radius:
                    result.update(spawn=list(spawn), distance=int(distance))
                report.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
                print(f"Verified {len(evidence)}/20 modules in {len(settlements)} naturally generated villages.", flush=True)
            console.send("forceload remove all")
            console.wait(r"(?:Removed|Unmarked)")
            if spawn_radius or (village_count and len(settlements) >= village_count) or (
                    not village_count and targets <= evidence.keys()):
                break
    finally:
        console.stop()
    if spawn_radius:
        assert settlements, f"No naturally generated village found from world spawn {spawn}"
    elif village_count:
        assert len(settlements) == village_count, f"Required {village_count} villages, verified {len(settlements)}"
    else:
        if not required:
            assert len({tuple(sorted(site["buildings"])) for site in settlements}) >= 3, settlements
        assert targets <= evidence.keys(), f"Missing modules: {targets - evidence.keys()}"


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("server", type=Path)
    parser.add_argument("world")
    parser.add_argument("report", type=Path)
    parser.add_argument("--prior-report", type=Path, help="Probe the former village coordinates first on the same seed.")
    parser.add_argument("--spawn-radius", type=int, help="Verify the first natural village within this distance of world spawn.")
    parser.add_argument("--require", action="append", help="Verify natural villages containing this building. Repeat for more IDs.")
    parser.add_argument("--expect-biome", help="Verify the biome at every occupied template and street position.")
    parser.add_argument("--villages", type=int, help="Verify this many villages, including both homes at each site.")
    args = parser.parse_args()
    if args.spawn_radius and args.require:
        parser.error("--spawn-radius and --require use different search modes")
    if args.villages is not None and (args.villages <= 0 or args.spawn_radius or args.require):
        parser.error("--villages must be positive and used independently of --spawn-radius and --require")
    run(args.server.resolve(), args.world, args.report.resolve(), args.prior_report, args.spawn_radius, args.require,
        args.expect_biome, args.villages)
