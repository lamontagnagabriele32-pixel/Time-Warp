"""Exercise all 20 manual placement commands against a fresh, isolated Forge flat world."""
from argparse import ArgumentParser
import json
from pathlib import Path
import re

import nbtlib

from verify_surface_world import Console, DATA, RegionReader, assert_generated


def run(instance, world_name, report):
    world = instance / world_name
    settings = (instance / "server.properties").read_text(encoding="utf-8").splitlines()
    if world.exists() or not {f"level-name={world_name}", "server-ip=127.0.0.1",
                              r"level-type=minecraft\:flat", "generate-structures=false"} <= set(settings):
        raise ValueError("Use a fresh loopback flat world with natural structure generation disabled.")

    generator = next((line.partition("=")[2] for line in settings if line.startswith("generator-settings=")), "{}")
    if json.loads(generator.replace(r"\:", ":")).get("biome") != "timewarp:void_marches":
        raise ValueError("The flat world must use timewarp:void_marches as its biome.")

    structures = DATA / "worldgen/structure"
    placed = []
    console = Console(instance, report.with_suffix(".server.log"))
    try:
        console.wait(r"Done \(", timeout=240)
        for index, path in enumerate(sorted(structures.rglob("*.json"))):
            options = json.loads(path.read_text(encoding="utf-8"))
            name = "timewarp:" + path.relative_to(structures).with_suffix("").as_posix()
            x, z = 1600 + 192 * (index % 5), 192 * (index // 5)
            command = "place structure" if index % 2 == 0 else "timewarp place"
            console.send(f"{command} {name} {x} 64 {z}")
            success = console.wait(fr"Placed {re.escape(name)} on the surface at (-?\d+), (-?\d+), (-?\d+)"
                                   r"|No dry, clear site|unexpected error", timeout=90)
            assert success.group(1), (name, success.group())
            actual = tuple(map(int, success.groups()))
            assert (actual[0], actual[2]) == (x, z), (name, actual, (x, z))
            placed.append((name, actual, options["template"]))

        name, (x, y, z), _ = placed[0]
        console.send(f"place structure {name} {x} {y} {z}")
        moved = console.wait(fr"Placed {re.escape(name)} on the surface at (-?\d+), (-?\d+), (-?\d+)")
        assert (int(moved[1]), int(moved[3])) != (x, z), "A repeat ran over its original placement"

        console.send("place structure minecraft:igloo 0 64 32")
        console.wait(r'Generated structure "minecraft:igloo"')
        console.send("save-all flush")
        console.wait(r"Saved the game")
    finally:
        console.stop()

    reader = RegionReader(world)
    evidence = []
    for name, (x, y, z), template in placed:
        source = nbtlib.load(DATA / f"structures/{template.split(':', 1)[1]}.nbt")
        size = source["size"]
        for rotation in ("NONE", "CLOCKWISE_90", "CLOCKWISE_180", "COUNTERCLOCKWISE_90"):
            piece = {"OriginX": x - int(size[0]) // 2, "OriginY": y, "OriginZ": z - int(size[2]) // 2,
                     "Rotation": rotation}
            try:
                verified = assert_generated(reader, name, (x, z), piece, source)
            except AssertionError:
                continue
            evidence.append(verified)
            break
        else:
            raise AssertionError((name, "Manual command did not write the expected template", (x, y, z)))
    assert len(evidence) == 20
    report.write_text(json.dumps({"manual_placements": evidence}, indent=2) + "\n", encoding="utf-8")
    print("Verified 20 manual placements and their saved blocks, foundations and caches.")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("server", type=Path)
    parser.add_argument("world")
    parser.add_argument("report", type=Path)
    args = parser.parse_args()
    run(args.server.resolve(), args.world, args.report.resolve())
