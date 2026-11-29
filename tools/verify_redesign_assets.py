"""Check local model links, texture dimensions and Player Animator clip coverage."""
import json
from hashlib import sha256
from pathlib import Path
import re
import struct


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/timewarp"


def dimensions(path):
    with path.open("rb") as texture:
        header = texture.read(24)
    assert header[:8] == b"\x89PNG\r\n\x1a\n", path
    return struct.unpack(">II", header[16:24])


def find_models(node):
    if isinstance(node, dict):
        for name, value in node.items():
            if name == "model":
                yield value
            else:
                yield from find_models(value)
    elif isinstance(node, list):
        for item in node:
            yield from find_models(item)


def require_local(path, base, suffix):
    if not path.startswith("timewarp:"):
        return
    file = ASSETS / base / (path.split(":", 1)[1] + suffix)
    assert file.is_file(), file


def main():
    models = sorted((ASSETS / "models").rglob("*.json"))
    states = sorted((ASSETS / "blockstates").glob("*.json"))
    for model in models:
        data = json.loads(model.read_text(encoding="utf8"))
        require_local(data.get("parent", ""), "models", ".json")
        for value in data.get("textures", {}).values():
            require_local(value, "textures", ".png")
        for value in find_models(data.get("overrides", [])):
            require_local(value, "models", ".json")
    for path in states:
        for value in find_models(json.loads(path.read_text(encoding="utf8"))):
            require_local(value, "models", ".json")
    for path in (ASSETS / "particles").glob("*.json"):
        for value in json.loads(path.read_text(encoding="utf8"))["textures"]:
            require_local(value, "textures/particle", ".png")

    machines = ("ancient_research_device", "crystal_resonator", "rune_altar", "rune_research_table", "temporal_forge")
    assert all(dimensions(ASSETS / f"textures/gui/container/{name}.png") == (256, 256) for name in machines)
    families = ("scarlet_robe", "void_robe", "temporalite")
    assert all(dimensions(ASSETS / f"textures/models/armor/{family}_layer_{layer}.png") == (64, 32)
               for family in families for layer in (1, 2))

    animations = ASSETS / "player_animation"
    recall = animations / "recall.json"
    assert sha256(recall.read_bytes()).hexdigest() == "2201ec649e191b5e63d31a1392eb2232ac4c5e8929f4a8c58c8007a72339b855"
    clips = {}
    for path in animations.glob("*.json"):
        for name, clip in json.loads(path.read_text(encoding="utf8"))["animations"].items():
            assert name not in clips and not clip["loop"] and clip["bones"], (path, name)
            clips[name] = round(clip["animation_length"] * 20)
    source = ROOT / "src/main/java/com/timewarp/timewarp/network/PlayerActionAnimation.java"
    actions = {name: int(ticks) for name, ticks in re.findall(r'[A-Z_]+\("([a-z_]+)", (\d+)\)', source.read_text())}
    assert actions == clips, (actions, clips)
    print(f"Checked {len(models)} models, {len(states)} blockstates, {len(machines)} GUI panels, 6 armor layers and {len(clips)} animation clips.")


if __name__ == "__main__":
    main()
