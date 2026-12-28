#!/usr/bin/env python3
"""Generate the hatchlings' models and animations, one of each per stage.

Every cube is the ender dragon's own, with its own place on the dragon's skin, as the game's
EnderDragonModel lays them out; what changes is how many there are and how they are posed. A
flying dragon trails its legs and holds its wings out; a hatchling stands on its legs, its wings
small and raised while it is young, folded along its back as it gets bigger, and spread again once
it can fly. The younger it is the bigger its head, the shorter its neck and tail, and the stubbier
its legs.

The model is built at the dragon's own size and shrunk by one scale on a root part, chosen so its
back comes up to the top of its stage's hitbox, where a rider sits.

Usage: python3 generate_models.py
"""

import json
import math
import os

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "src/main/resources/assets/baby-ender-dragon-justfatlard")
NS = "baby-ender-dragon-justfatlard"

# Per stage: hitbox height (Stage.java), where its back should come to against that, head size,
# neck and tail lengths in segments, leg length, wing size and pose, and how fast its legs cycle.
STAGES = {
    "baby": dict(height=0.7, back=0.62, head=1.8, neck=2, tail=4, legs=0.7,
                 wing=0.32, wings="raised", pace=3.0),
    "young": dict(height=0.85, back=0.72, head=1.45, neck=3, tail=6, legs=0.8,
                  wing=0.45, wings="raised", pace=2.4),
    "adolescent": dict(height=1.6, back=1.0, head=1.15, neck=4, tail=8, legs=0.9,
                       wing=0.6, wings="folded", pace=1.6, saddle=True),
    "young_adult": dict(height=2.2, back=0.9, head=1.0, neck=5, tail=10, legs=1.0,
                        wing=0.75, wings="spread", pace=1.2, saddle=True),
}

TEXTURE = "minecraft:textures/entity/enderdragon/dragon.png"

# How far the hind legs crouch, radians: thigh forward, shin back, foot flat again.
HIND_BEND = 0.85
NECK_RISE = -0.32
TAIL_DROOP = -0.06


def cube(uv, origin, size, mirror=False):
    c = {"uv": list(uv), "origin": list(origin), "size": list(size)}
    if mirror:
        c["mirror"] = True
    return c


def part(pivot=(0, 0, 0), rotation=(0, 0, 0), cubes=(), children=None, scale=None):
    p = {"pivot": [round(v, 3) for v in pivot]}
    if any(rotation):
        p["rotation"] = [round(math.degrees(r), 2) for r in rotation]
    if scale is not None:
        p["scale"] = scale
    if cubes:
        p["cubes"] = list(cubes)
    if children:
        p["children"] = children
    return p


def rot_x(y, z, a):
    """A point (y, z) turned about the x axis, as a model part turns its children."""
    return y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)


def chain_drop(links, foot):
    """How far below its top pivot a leg's foot reaches: links are (pivot y, pivot z, x rotation)
    from the top, each pivot in the previous link's space; foot is a point in the last's."""
    y, z = foot
    for py, pz, a in reversed(links):
        y, z = rot_x(y, z, a)
        y, z = y + py, z + pz
    return y


# ---- The dragon's parts, as EnderDragonModel has them.

# The plates and the horns are parts of their own, "ridge" on each link, "back" on the body and "horns" on
# the head, so that another mod's dragon can have its own in their place (api/DragonBreeds.java).

def spine(name, pivot, rotation, child):
    children = {"ridge": part(cubes=[cube((48, 0), (-1, -9, -3), (2, 4, 6))])}
    if child:
        children[child[0]] = child[1]
    return name, part(pivot, rotation, [
        cube((192, 104), (-5, -5, -5), (10, 10, 10)),
    ], children)


def head(scale, neck_rise_total):
    return part((0, 0, -10), (-neck_rise_total, 0, 0), [
        cube((176, 44), (-6, -1, -24), (12, 5, 16)),
        cube((112, 30), (-8, -8, -10), (16, 16, 16)),
        cube((112, 0), (-5, -3, -22), (2, 2, 4), True),
        cube((112, 0), (3, -3, -22), (2, 2, 4), True),
    ], {"jaw": part((0, 4, -8), (0, 0, 0), [cube((176, 65), (-6, 0, -16), (12, 4, 16))]),
        "horns": part(cubes=[cube((0, 0), (-5, -12, -4), (2, 4, 6), True), cube((0, 0), (3, -12, -4), (2, 4, 6), True)])}, scale)


def neck(segments, head_scale):
    """From the body's front, rising, with the head on the end held level."""
    link = ("head", head(head_scale, NECK_RISE * segments))
    for i in reversed(range(segments)):
        pivot = (0, -2, -34) if i == 0 else (0, 0, -10)
        link = spine(f"neck{i}", pivot, (NECK_RISE, 0, 0), link)
    return link


def tail(segments):
    link = None
    for i in reversed(range(segments)):
        pivot = (0, -6, 37) if i == 0 else (0, 0, 10)
        link = spine(f"tail{i}", pivot, (TAIL_DROOP, 0, 0), link)
    return link


# Each leg: (pivot y, pivot z, rotation) for upper, lower, foot, the upper's pivot being the hip or
# shoulder on the body; and the foot's sole.
HIND = [(0, 0, -HIND_BEND), (32, -4, 2 * HIND_BEND), (31, 4, -HIND_BEND)]
HIND_SOLE = (6, -8)
FRONT = [(0, 0, 0.0), (20, -1, 0.0), (23, 0, 0.0)]
FRONT_SOLE = (4, -4)


HIP = 4  # below the body's centre line, as the game's dragon has them


def hind_leg(side, x, scale):
    s = "left" if side > 0 else "right"
    (y0, z0, a0), (y1, z1, a1), (y2, z2, a2) = HIND
    return f"{s}_hind_leg", part((x, HIP, 22), (a0, 0, 0), [cube((0, 0), (-8, -4, -8), (16, 32, 16))], {
        f"{s}_hind_leg_tip": part((0, y1, z1), (a1, 0, 0), [cube((196, 0), (-6, -2, 0), (12, 32, 12))], {
            f"{s}_hind_foot": part((0, y2, z2), (a2, 0, 0), [cube((112, 0), (-9, 0, -20), (18, 6, 24))]),
        }),
    }, scale)


def front_leg(side, x, scale, shoulder):
    s = "left" if side > 0 else "right"
    (y0, z0, a0), (y1, z1, a1), (y2, z2, a2) = FRONT
    return f"{s}_front_leg", part((x, shoulder, -24), (a0, 0, 0), [cube((112, 104), (-4, -4, -4), (8, 24, 8))], {
        f"{s}_front_leg_tip": part((0, y1, z1), (a1, 0, 0), [cube((226, 138), (-3, -1, -3), (6, 24, 6))], {
            f"{s}_front_foot": part((0, y2, z2), (a2, 0, 0), [cube((144, 104), (-4, 0, -12), (8, 4, 16))]),
        }),
    }, scale)


# Wing poses: (y rotation, z rotation) of the wing, and of its tip, for the left wing; the right
# mirrors them. Raised is a chick's stubby wings held up; folded lies back along the flanks; spread
# is held out and a little back, ready to beat.
WING_POSES = {
    "raised": ((-0.5, -0.75), (0.0, 0.9)),
    "folded": ((-1.35, -0.35), (2.6, 0.0)),
    "spread": ((-0.25, -0.2), (0.0, 0.25)),
}


def wing(side, size, pose):
    s = "left" if side > 0 else "right"
    (wy, wz), (ty, tz) = WING_POSES[pose]
    if side > 0:
        return f"{s}_wing", part((12, -10, -18), (0, wy, wz), [
            cube((112, 88), (0, -4, -4), (56, 8, 8), True),
            cube((-56, 88), (0, 0, 2), (56, 0, 56), True),
        ], {f"{s}_wing_tip": part((56, 0, 0), (0, ty, tz), [
            cube((112, 136), (0, -2, -2), (56, 4, 4), True),
            cube((-56, 144), (0, 0, 2), (56, 0, 56), True),
        ])}, size)
    return f"{s}_wing", part((-12, -10, -18), (0, -wy, -wz), [
        cube((112, 88), (-56, -4, -4), (56, 8, 8)),
        cube((-56, 88), (-56, 0, 2), (56, 0, 56)),
    ], {f"{s}_wing_tip": part((-56, 0, 0), (0, -ty, -tz), [
        cube((112, 136), (-56, -2, -2), (56, 4, 4)),
        cube((-56, 144), (-56, 0, 2), (56, 0, 56)),
    ])}, size)


def model(name, st):
    legs = st["legs"]
    # Both pairs of feet on the ground: the hind legs set the body's height, and the front legs'
    # shoulders sit higher or lower on the body to meet it.
    hind_drop = legs * chain_drop(HIND, HIND_SOLE)
    front_drop = legs * chain_drop(FRONT, FRONT_SOLE)
    body_height = HIP + hind_drop
    shoulder = body_height - front_drop

    # The back's three plates; a stage that takes a saddle has none in the middle, where the seat is.
    plates = [-26, 14] if st.get("saddle") else [-26, -6, 14]
    children = {"back": part(cubes=[cube((220, 53), (-1, -18, z), (2, 6, 12)) for z in plates])}
    for n, p in [neck(st["neck"], st["head"]), tail(st["tail"]),
                 hind_leg(1, 16, legs), hind_leg(-1, -16, legs),
                 front_leg(1, 12, legs, shoulder), front_leg(-1, -12, legs, shoulder),
                 wing(1, st["wing"], st["wings"]), wing(-1, st["wing"], st["wings"])]:
        children[n] = p

    body = part((0, -body_height, 0), (0, 0, 0), [
        cube((0, 0), (-12, -12, -32), (24, 24, 64)),
    ], children)

    back = body_height + 12
    scale = round(st["height"] * st["back"] * 16 / back, 4)
    return {
        "texture": TEXTURE,
        "texture_size": [256, 256],
        "parts": {"dragon": part((0, 24, 0), (0, 0, 0), [], {"body": body}, scale)},
        "animation": {
            "look": "head",
            "idle": f"{NS}:{name}_idle",
            "moving": {"animation": f"{NS}:{name}_moving", "pace": st["pace"], "strength": 2.5},
            "attack": f"{NS}:{name}_attack",
        },
    }


# ---- Animations: keyframes in degrees, added to the rest pose.

def track(target, frames, interpolation="catmullrom"):
    return {"target": target, "keyframes": [
        {"time": round(t, 3), "value": [round(v, 2) for v in value], "interpolation": interpolation}
        for t, value in frames]}


def wave(length, amplitude, axis, phase=0.0, steps=8):
    """A whole sine wave on one axis over the clip's length."""
    frames = []
    for i in range(steps + 1):
        t = length * i / steps
        v = amplitude * math.sin(2 * math.pi * (i / steps + phase))
        value = [0, 0, 0]
        value[axis] = v
        frames.append((t, value))
    return frames


X, Y, Z = 0, 1, 2


def idle(st):
    length = 3.0
    bones = {}
    for i in range(st["tail"]):
        bones[f"tail{i}"] = [track("rotation", wave(length, 4, Y, i * 0.08))]
    for i in range(st["neck"]):
        bones[f"neck{i}"] = [track("rotation", wave(length, 2.5, X, 0.25 + i * 0.05))]
    bones["jaw"] = [track("rotation", [(0, [0, 0, 0]), (2.2, [0, 0, 0]), (2.5, [10, 0, 0]), (2.8, [0, 0, 0]), (3.0, [0, 0, 0])])]
    flutter = {"raised": 8, "folded": 3, "spread": 6}[st["wings"]]
    bones["left_wing"] = [track("rotation", wave(length, flutter, Z))]
    bones["right_wing"] = [track("rotation", wave(length, -flutter, Z))]
    return {"length": length, "looping": True, "bones": bones}


def moving(st):
    length = 1.0
    stride = 28
    bones = {
        "left_front_leg": [track("rotation", wave(length, stride, X))],
        "right_hind_leg": [track("rotation", wave(length, stride, X))],
        "right_front_leg": [track("rotation", wave(length, stride, X, 0.5))],
        "left_hind_leg": [track("rotation", wave(length, stride, X, 0.5))],
        "body": [track("rotation", wave(length, 2, Z, 0.25))],
    }
    for i in range(st["tail"]):
        bones[f"tail{i}"] = [track("rotation", wave(length, 7, Y, i * 0.1))]
    for i in range(st["neck"]):
        bones[f"neck{i}"] = [track("rotation", wave(length / 2, 3, X, 0.25))]
    # A beat a stride: big and slow for one that flies, a chick's flapping for the small ones.
    flap = {"raised": 30, "folded": 6, "spread": 40}[st["wings"]]
    bones["left_wing"] = [track("rotation", wave(length, flap, Z))]
    bones["right_wing"] = [track("rotation", wave(length, -flap, Z))]
    if st["wings"] == "spread":
        bones["left_wing_tip"] = [track("rotation", wave(length, flap * 0.6, Z, -0.15))]
        bones["right_wing_tip"] = [track("rotation", wave(length, -flap * 0.6, Z, -0.15))]
    return {"length": length, "looping": True, "bones": bones}


def attack(st):
    length = 0.5
    return {"length": length, "looping": False, "bones": {
        "jaw": [track("rotation", [(0, [0, 0, 0]), (0.15, [35, 0, 0]), (0.3, [0, 0, 0]), (0.5, [0, 0, 0])])],
        "head": [track("rotation", [(0, [0, 0, 0]), (0.15, [-15, 0, 0]), (0.3, [10, 0, 0]), (0.5, [0, 0, 0])])],
        "neck0": [track("rotation", [(0, [0, 0, 0]), (0.15, [-8, 0, 0]), (0.3, [12, 0, 0]), (0.5, [0, 0, 0])])],
    }}


def part_names(parts):
    names = set()
    for name, p in parts.items():
        names.add(name)
        names |= part_names(p.get("children", {}))
    return names


def check_bones(name, model_json, animations):
    """Pandorical drops a bone its model lacks without a word, leaving that limb still."""
    names = part_names(model_json["parts"])
    for clip, animation in animations.items():
        missing = set(animation["bones"]) - names
        if missing:
            raise SystemExit(f"{name}_{clip} moves {sorted(missing)}, which the {name} model has not got")


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(data, f, indent=1)
        f.write("\n")


def main():
    for name, st in STAGES.items():
        m = model(name, st)
        clips = {"idle": idle(st), "moving": moving(st), "attack": attack(st)}
        check_bones(name, m, clips)
        write(os.path.join(ASSETS, "pandorical/entity_models", f"{name}.json"), m)
        for clip, animation in clips.items():
            write(os.path.join(ASSETS, "animations", f"{name}_{clip}.json"), animation)
        print(name, "scale", m["parts"]["dragon"]["scale"], "hind", round(chain_drop(HIND, HIND_SOLE), 1),
              "front", round(chain_drop(FRONT, FRONT_SOLE), 1))


if __name__ == "__main__":
    main()
