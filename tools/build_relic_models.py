"""Write Minecraft block meshes and their 16-pixel Time Warp masonry materials."""
from pathlib import Path
import json
import random

from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/timewarp"
MODELS = ASSETS / "models/block"
TEXTURES = ASSETS / "textures/block"
SHAPES = ASSETS.parents[2] / "java/com/timewarp/timewarp/block/RelicShapes.java"
STONE = "timewarp:block/polished_void_deepslate"
CUT = "timewarp:block/chiseled_void_deepslate"
FACES = ("north", "south", "east", "west", "up", "down")


def cuboid(start, end, material, *, glyph_faces=()):
    faces = {}
    for side in FACES:
        face = {"texture": f"#{material}"}
        if side in glyph_faces:
            face["uv"] = [0, 0, 16, 16]
        if ((side == "north" and start[2] == 0) or (side == "south" and end[2] == 16)
                or (side == "west" and start[0] == 0) or (side == "east" and end[0] == 16)
                or (side == "down" and start[1] == 0) or (side == "up" and end[1] == 16)):
            face["cullface"] = side
        faces[side] = face
    return {"from": start, "to": end, "faces": faces}


def model(name, elements, glyph=None, **materials):
    textures = {"particle": STONE, "stone": STONE, "cut": CUT, **materials}
    if any(face.get("texture") == "#glyph" for element in elements for face in element["faces"].values()):
        textures["glyph"] = f"timewarp:block/{glyph or name}"
    data = {
        "parent": "minecraft:block/block",
        "textures": textures,
        "elements": elements,
    }
    (MODELS / f"{name}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def base(height=3):
    return cuboid([0, 0, 0], [16, height, 16], "stone")


def feet(height):
    return [cuboid([x, 3, z], [x + 3, height, z + 3], "cut") for x in (2, 11) for z in (2, 11)]


def cap(bottom, top, inset=0, *, glyph=False):
    return cuboid([inset, bottom, inset], [16 - inset, top, 16 - inset], "glyph" if glyph else "stone",
                  glyph_faces=("up",) if glyph else ())


def carved_meshes():
    model("rune_research_table", [
        base(), *feet(11), cap(11, 13), cap(13, 15, 1, glyph=True),
    ])
    model("rune_altar", [
        base(), cap(3, 5, 2), cap(5, 10, 4), cap(10, 12, 2), cap(12, 14, glyph=True),
        *[cuboid([x, 14, z], [x + 3, 16, z + 3], "cut") for x in (1, 12) for z in (1, 12)],
    ])
    model("ancient_research_device", [
        base(4), cap(4, 6, 1), cap(6, 10, 3), cap(10, 14, 4, glyph=True),
        *[cuboid([x, 6, 2], [x + 2, 13, 14], "cut") for x in (1, 13)],
    ])
    model("crystal_resonator", [
        base(), cap(3, 5, 1), *feet(12), cap(5, 8, 3, glyph=True),
        cuboid([6, 8, 6], [10, 14, 10], "crystal"),
        cuboid([7, 14, 7], [9, 16, 9], "crystal"),
    ], crystal="timewarp:block/temporal_crystal")
    model("temporal_gate_core", [
        base(4), cap(4, 6, 1), cap(6, 9, 2), cap(9, 12, 3, glyph=True),
        *[cuboid([x, 6, z], [x + 3, 10, z + 3], "cut") for x in (1, 12) for z in (1, 12)],
    ])
    for name in ("temporal_energy_cell", "temporal_energy_cell_active"):
        model(name, [
            base(2), cap(2, 4, 1), cap(4, 12, 3),
            cuboid([2, 5, 2], [14, 11, 14], "glyph", glyph_faces=FACES[:4]),
            *[cuboid([x, 4, z], [x + 2, 12, z + 2], "cut") for x in (1, 13) for z in (1, 13)],
            cap(12, 14, 1), cap(14, 16, 2, glyph=True),
        ])
    model("void_decorative_edge", [
        base(4), cap(4, 12, 1), cap(12, 16),
    ], stone="timewarp:block/void_decorative_edge")

    # Preserve the forge's existing mesh and animation entry points.
    path = MODELS / "temporal_forge.json"
    forge = json.loads(path.read_text(encoding="utf-8"))
    forge.pop("_comment", None)
    forge["textures"].update(stone=STONE, cut=CUT, crystal="timewarp:block/temporal_crystal")
    for index, element in enumerate(forge["elements"]):
        for face_name, face in element["faces"].items():
            if index == 0:
                face["texture"] = "#all" if face_name == "up" else "#stone"
            elif index < len(forge["elements"]) - 1:
                face["texture"] = "#cut"
            else:
                face["texture"] = "#crystal"
    path.write_text(json.dumps(forge, indent=2) + "\n", encoding="utf-8")


def directional_states(block, mesh, active_mesh=None, prop="active"):
    variants = {}
    for index, facing in enumerate(("north", "east", "south", "west")):
        rotation = {"y": index * 90} if index else {}
        if active_mesh:
            variants[f"facing={facing},{prop}=false"] = {"model": f"timewarp:block/{mesh}", **rotation}
            variants[f"facing={facing},{prop}=true"] = {"model": f"timewarp:block/{active_mesh}", **rotation}
        else:
            variants[f"facing={facing}"] = {"model": f"timewarp:block/{mesh}", **rotation}
    (ASSETS / "blockstates" / f"{block}.json").write_text(
        json.dumps({"variants": variants}, indent=2) + "\n", encoding="utf-8")


def civilization_relics():
    panel = lambda start, end: cuboid(start, end, "glyph", glyph_faces=("north", "up"))
    model("console_01", [
        cuboid([2, 0, 2], [14, 2, 14], "stone"), cuboid([4, 2, 7], [12, 9, 13], "cut"),
        cuboid([5, 2, 4], [11, 7, 7], "stone"),
        panel([2, 7, 2], [14, 9, 6]), panel([2, 8, 6], [14, 11, 9]),
        panel([2, 10, 9], [14, 13, 12]), cuboid([2, 12, 12], [14, 14, 14], "cut"),
    ], glyph="rune_research_table")
    model("console_02", [
        cuboid([1, 0, 2], [15, 2, 14], "stone"),
        *[cuboid([x, 2, 3], [x + 3, 6, 13], "cut") for x in (2, 11)],
        cuboid([1, 6, 2], [15, 9, 14], "stone"), panel([4, 9, 4], [12, 10, 10]),
        *[cuboid([x, 9, 10], [x + 2, 12, 13], "crystal") for x in (3, 12)],
    ], glyph="ancient_research_device", crystal="timewarp:block/temporal_crystal")
    projector = [
        cuboid([1, 0, 2], [15, 3, 14], "stone"),
        cuboid([3, 3, 4], [13, 6, 12], "glyph", glyph_faces=("north", "south")),
        *[cuboid([x, 6, 4], [x + 2, 9, 12], "stone") for x in (3, 11)],
        cuboid([5, 6, 4], [11, 9, 6], "stone"), cuboid([5, 6, 10], [11, 9, 12], "stone"),
        cuboid([5, 6, 6], [11, 7, 10], "crystal"),
    ]
    material = {"crystal": "timewarp:block/temporal_crystal", "trace": "timewarp:block/hologram_trace"}
    model("hologram_projector", projector, **material)
    model("hologram_projector_active", projector + [
        cuboid([5, 10, 7], [11, 11, 9], "trace"), cuboid([7, 13, 6], [9, 15, 10], "trace"),
        cuboid([4, 12, 7], [5, 13, 9], "trace"), cuboid([11, 12, 7], [12, 13, 9], "trace"),
    ], **material)
    directional_states("ancient_hologram_projector", "hologram_projector", "hologram_projector_active")

    model("module", [
        cuboid([1, 0, 1], [15, 3, 15], "stone"), cuboid([3, 3, 3], [13, 12, 13], "cut"),
        cuboid([4, 4, 2], [12, 10, 3], "glyph", glyph_faces=("north",)), cap(12, 15, 1),
    ], glyph="rune_deepslate")

    crowns = {
        "stability": [cap(12, 14, 2), cap(14, 16, 4, glyph=True)],
        "flow": [cuboid([2, 12, 5], [14, 14, 11], "cut"),
                 cuboid([3, 14, 6], [13, 16, 10], "glyph", glyph_faces=("up",))],
        "echo": [cuboid([2, 12, 4], [5, 16, 12], "cut"), cuboid([11, 12, 4], [14, 16, 12], "cut"),
                 cap(12, 14, 6, glyph=True)],
        "convergence": [cuboid([x, 12, z], [x + 3, 15, z + 3], "cut")
                        for x in (3, 10) for z in (3, 10)] + [cap(12, 16, 6, glyph=True)],
    }
    for rune, crown in crowns.items():
        for suffix in ("", "_active"):
            name = f"rune_core_{rune}{suffix}"
            model(name, [base(), cap(3, 5, 1), cap(5, 7, 3),
                         cuboid([2, 7, 2], [14, 12, 14], "glyph", glyph_faces=FACES[:4]), *crown])

    model("void_arch", [
        cuboid([4, 0, 0], [12, 4, 4], "cut"), cuboid([3, 4, 0], [13, 8, 7], "stone"),
        cuboid([2, 8, 0], [14, 12, 11], "glyph"), cuboid([1, 12, 0], [15, 16, 16], "glyph"),
    ])
    directional_states("void_arch", "void_arch")

    forge = json.loads((MODELS / "temporal_forge.json").read_text(encoding="utf-8"))
    forge["textures"]["crystal"] = "timewarp:block/hologram_trace"
    (MODELS / "temporal_forge_lit.json").write_text(json.dumps(forge, indent=2) + "\n", encoding="utf-8")
    directional_states("temporal_forge", "temporal_forge", "temporal_forge_lit", prop="lit")

    model("temporal_crystal_cluster", [
        cuboid([2, 0, 2], [14, 2, 14], "stone"), cuboid([6, 2, 6], [10, 11, 10], "crystal"),
        cuboid([7, 11, 7], [9, 12, 9], "crystal"), cuboid([2, 1, 4], [5, 5, 7], "crystal"),
        cuboid([2, 5, 4], [4, 6, 6], "crystal"), cuboid([11, 1, 9], [14, 7, 12], "crystal"),
        cuboid([12, 7, 10], [14, 8, 12], "crystal"), cuboid([6, 1, 2], [9, 5, 5], "crystal"),
    ], crystal="timewarp:block/temporal_crystal")


def write_shapes():
    meshes = ("console_01", "console_02", "hologram_projector", "module", "void_arch",
              "rune_core_stability", "rune_core_flow", "rune_core_echo", "rune_core_convergence",
              "ancient_cache", "temporal_crystal_cluster", "temporal_forge", "temporal_gate_core",
              "temporal_energy_cell", "rune_research_table", "rune_altar", "crystal_resonator",
              "ancient_research_device", "void_decorative_edge")
    lines = []
    for name in meshes:
        data = json.loads((MODELS / f"{name}.json").read_text(encoding="utf-8"))
        boxes = []
        for part in data["elements"]:
            assert "rotation" not in part, name
            bounds = part["from"] + part["to"]
            assert all(0 <= value <= 16 for value in bounds), (name, bounds)
            boxes.append("            Block.box(" + ", ".join(map(str, bounds)) + ")")
        lines.append(f"    public static final VoxelShape {name.upper()} = Shapes.or(\n" + ",\n".join(boxes) + ");")
    SHAPES.write_text("package com.timewarp.timewarp.block;\n\n"
                      "import net.minecraft.world.level.block.Block;\n"
                      "import net.minecraft.world.phys.shapes.Shapes;\n"
                      "import net.minecraft.world.phys.shapes.VoxelShape;\n\n"
                      "/** Generated by tools/build_relic_models.py from the solid model elements. */\n"
                      "public final class RelicShapes {\n    private RelicShapes() {}\n\n"
                      + "\n\n".join(lines) + "\n}\n", encoding="utf-8")


def crystal_texture():
    rng = random.Random(311)
    image = Image.new("RGB", (16, 16))
    shades = [(14, 31, 35), (24, 52, 55), (38, 75, 72), (58, 112, 105), (91, 145, 132), (139, 174, 152)]
    for y in range(16):
        for x in range(16):
            ribbon = (x + y // 3 - 2) % 8
            index = (0, 1, 2, 3, 4, 3, 2, 1)[ribbon]
            if ribbon == 4 and rng.randrange(3) == 0:
                index += 1
            image.putpixel((x, y), shades[index])
    image.save(TEXTURES / "temporal_crystal.png")


if __name__ == "__main__":
    carved_meshes()
    civilization_relics()
    crystal_texture()
    Image.new("RGB", (16, 16), (133, 172, 155)).save(TEXTURES / "hologram_trace.png")
    write_shapes()
