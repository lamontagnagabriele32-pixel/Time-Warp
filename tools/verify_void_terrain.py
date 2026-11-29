"""Measure surface Void coverage and inspect the geology of a fresh Forge world."""
from argparse import ArgumentParser
from collections import Counter
import json
from pathlib import Path

from verify_surface_world import Console, RegionReader

MARCHES = "timewarp:void_marches"
CAVES = "timewarp:void_caves"
BASE_MATERIALS = {"stone", "deepslate", "andesite", "diorite", "granite", "tuff", "calcite",
                  "dripstone_block", "grass_block", "dirt", "coarse_dirt", "podzol", "rooted_dirt",
                  "mycelium", "mud", "snow_block", "gravel", "sand", "red_sand", "sandstone",
                  "red_sandstone", "clay", "basalt", "smooth_basalt"}
NATURAL = {f"timewarp:void_{part}" for part in ("ash", "sediment", "shale", "deepslate", "stone")}


def floor(reader, x, z):
    chunk = reader.chunk(x // 16, z // 16)
    index = (x % 16) + 16 * (z % 16)
    data = int(chunk["Heightmaps"]["OCEAN_FLOOR"][index // 7])
    return ((data >> ((index % 7) * 9)) & 511) - 65


def components(positions):
    positions = set(positions)
    while positions:
        first = positions.pop()
        component = [first]
        for x, z in component:
            for neighbor in ((x - 4, z), (x + 4, z), (x, z - 4), (x, z + 4)):
                if neighbor in positions:
                    positions.remove(neighbor)
                    component.append(neighbor)
        yield component


def survey(reader, center, radius, check_materials):
    cx, cz = center
    marches = set()
    geology = Counter()
    lower_biomes = set()
    ordinary = 0
    for z in range(cz - radius, cz + radius, 4):
        for x in range(cx - radius, cx + radius, 4):
            y = floor(reader, x, z)
            surface = reader.biome(x, y, z)
            if surface == MARCHES:
                marches.add((x, z))
            for depth in range(y, -63, -8):
                biome = reader.biome(x, depth, z)
                state = reader.block(x, depth, z)
                if biome in (MARCHES, CAVES):
                    lower_biomes.add(biome)
                    geology[state] += 1
                elif state in ("minecraft:stone", "minecraft:deepslate"):
                    ordinary += 1
    if check_materials:
        assert marches, "No surface Void biome in the test window"
        assert ordinary, "Neighboring biomes lost their ordinary geology"
        assert NATURAL <= geology.keys(), ("Missing Void materials", NATURAL - geology.keys())
        invalid = [state for state in geology if state.startswith("minecraft:")
                   and (state.split(":")[1] in BASE_MATERIALS or state.endswith("_ore"))]
        assert not invalid, ("Unconverted geology in a Void biome", invalid)
    largest = max(components(marches), key=len, default=[])
    span = []
    if largest:
        xs, zs = zip(*largest)
        span = [max(xs) - min(xs) + 4, max(zs) - min(zs) + 4]
    total = (radius // 2) ** 2
    return {"center": center, "radius": radius, "surface_void_cells": len(marches), "all_surface_cells": total,
            "largest_connected_component_cells": len(largest), "largest_component_span_blocks": span,
            "geology": dict(sorted(geology.items())), "sampled_void_biomes": sorted(lower_biomes),
            "ordinary_rock_outside_void": ordinary}


def survey_caves(reader):
    material = Counter()
    for y in range(-56, 77, 4):
        for z in range(1, 16, 4):
            for x in range(1, 16, 4):
                assert reader.biome(x, y, z) == CAVES, (x, y, z)
                material[reader.block(x, y, z)] += 1
    assert material.get("timewarp:void_deepslate", 0) > 0 and material.get("timewarp:void_stone", 0) > 0
    assert not {f"minecraft:{block}" for block in BASE_MATERIALS} & material.keys(), material
    return dict(sorted(material.items()))


def run(instance, world, report, center, radius, baseline, check_caves):
    sandbox = instance / world
    properties = (instance / "server.properties").read_text(encoding="utf8").splitlines()
    if sandbox.exists() or not {f"level-name={world}", "server-ip=127.0.0.1"} <= set(properties):
        raise ValueError("Use a fresh loopback server dedicated to this verification.")
    console = Console(instance, report.with_suffix(".server.log"))
    try:
        console.wait(r"Done \(", timeout=240)
        if center is None:
            console.send(f"locate biome {MARCHES}")
            nearest = console.wait(r"nearest .* is at \[(-?\d+), -?\d+, (-?\d+)\]", timeout=120)
            center = [int(nearest[1]), int(nearest[2])]
        cx, cz = center
        for x1, x2 in ((cx - radius, cx - 1), (cx, cx + radius - 1)):
            for z1, z2 in ((cz - radius, cz - 1), (cz, cz + radius - 1)):
                console.send(f"forceload add {x1} {z1} {x2} {z2}")
                console.wait(r"Marked|already marked", timeout=120)
        if check_caves:
            console.send("execute in timewarp:void run forceload add 0 0")
            console.wait(r"Marked|already marked", timeout=120)
        console.send("save-all flush")
        console.wait(r"Saved the game", timeout=240)
        result = survey(RegionReader(sandbox), center, radius, not baseline)
        if check_caves:
            result["void_dimension_sample"] = survey_caves(RegionReader(sandbox / "dimensions/timewarp/void"))
        report.write_text(json.dumps(result, indent=2) + "\n", encoding="utf8")
        print(result, flush=True)
    finally:
        console.stop()


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("server", type=Path)
    parser.add_argument("world")
    parser.add_argument("report", type=Path)
    parser.add_argument("--center", type=int, nargs=2)
    parser.add_argument("--radius", type=int, default=128, choices=range(32, 241, 16))
    parser.add_argument("--baseline", action="store_true", help="Measure the pre-change build without material assertions.")
    parser.add_argument("--check-caves", action="store_true", help="Also sample the geology of a Void Caves chunk.")
    args = parser.parse_args()
    run(args.server.resolve(), args.world, args.report.resolve(), args.center, args.radius, args.baseline, args.check_caves)
