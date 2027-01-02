"""Checks one version of Steadings on a throwaway server, through its console.

    python scripts/check/server_check.py forge-1.20.1
    python scripts/check/server_check.py neoforge-1.21.1

It needs run/eula.txt with eula=true. It deletes build/check/<version> and starts a fresh world there,
so no world of yours is touched. It exits with 1 when a check fails. It checks what needs no player;
a structure block saves to a file only by its button, so pass such a file with --building.
"""

import argparse
import gzip
import json
import pathlib
import re
import shutil
import struct
import subprocess
import sys
import time

ROOT = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts" / "measure"))
sys.dont_write_bytecode = True
import measure_locate as base  # noqa: E402

VERSIONS = {"neoforge-1.21.1": "neoForge", "forge-1.20.1": "legacyForge"}
SEED = 8675309
# Where a search starts for each landmark. On this seed, no village overwrites what it finds there.
FROM = {"outpost": (3000, 3000), "shrine": (0, 0), "saved": (-3000, -3000),
        "boulder": (6000, -6000), "open_boulder": (-6000, 6000),
        "raised": (6000, 6000), "raised_glass": (-6000, -6000), "raised_bare": (9000, 0),
        "raised_slope": (0, 9000), "raised_island": (-9000, 0),
        "ell_north": (12000, 0), "ell_east": (-12000, 0), "ell_south": (0, -12000), "ell_west": (12000, 12000)}
# A small building raised well off the ground, and the foundation each copy asks for.
SLAB = (9, 2, 9)
RAISE = 20
SLABS = {"raised": {}, "raised_glass": {"blocks": ["minecraft:glass"]}, "raised_bare": {"style": "none"},
         "raised_slope": {"slope": 2}, "raised_island": {"style": "island", "depth": 10}}
# An L-shaped building wider than a chunk, raised the same way and turned each of the four ways.
ELL = (24, 2, 24)
ARM = 8
TURNS = ("north", "east", "south", "west")
NAME = "Old Watchtower"
# A stone building, wide enough to lie across several chunk borders, and the height it is put at.
BOULDER = (40, 10, 40)
BOULDER_HEIGHT = 20
PATCHES = ("coal_ore", "iron_ore", "copper_ore", "gold_ore", "redstone_ore", "lapis_ore", "diamond_ore",
           "dirt", "gravel", "granite", "diorite", "andesite", "tuff")
FLUIDS = ("water", "lava")
# A lake leaves cave air above its fluid, which nothing else puts into a boulder: its own pockets are plain air.
LAKE_AIR = ("cave_air",)
# Blocks from the boulder's west side that have pockets. The rest is solid, since no lake forms around a hole.
POCKETED = 16
# World generation made far busier at the boulders' height, so that springs and lakes are sure to try.
# Each is a placed feature Minecraft's own biomes name, the feature it places and how often a chunk tries it.
CROWDED = {"spring_water": ("spring_water", 256), "spring_lava": ("spring_lava_overworld", 256),
           "lake_lava_underground": ("lake_lava", 256)}
PACK_FORMATS = {"neoforge-1.21.1": 48, "forge-1.20.1": 15}
DATA_VERSIONS = {"neoforge-1.21.1": 3955, "forge-1.20.1": 3465}


def nbt_tag(kind, name, payload):
    """One named NBT tag."""
    return bytes([kind]) + struct.pack(">H", len(name)) + name.encode() + payload


def nbt_list(kind, items):
    """The payload of an NBT list."""
    return bytes([kind]) + struct.pack(">i", len(items)) + b"".join(items)


def crowding_pack(folder, version):
    """A datapack for the new world that makes it try springs and lakes all through the boulders."""
    features = folder / "data" / "minecraft" / "worldgen" / "placed_feature"
    features.mkdir(parents=True)
    (folder / "pack.mcmeta").write_text(json.dumps(
        {"pack": {"pack_format": PACK_FORMATS[version], "description": "crowded"}}), encoding="utf-8")
    for name, (feature, count) in CROWDED.items():
        # A lake reaches 4 blocks below where it is asked for and 3 above, so this keeps it inside.
        low, high = (4, 5) if feature == "lake_lava" else (2, BOULDER[1] - 4)
        heights = {"type": "minecraft:uniform", "min_inclusive": {"absolute": BOULDER_HEIGHT + low},
                   "max_inclusive": {"absolute": BOULDER_HEIGHT + high}}
        placement = [{"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
                     {"type": "minecraft:height_range", "height": heights}, {"type": "minecraft:biome"}]
        (features / f"{name}.json").write_text(json.dumps(
            {"feature": f"minecraft:{feature}", "placement": placement}), encoding="utf-8")


def stone_template(version, size=None, pockets=True, cut=None):
    """A structure template of stone with single pockets of air, which springs need, as gzipped NBT."""
    sx, sy, sz = size or BOULDER

    def ints(*values):
        return nbt_list(3, [struct.pack(">i", value) for value in values])

    def pocket(x, y, z):
        return pockets and x < POCKETED and x % 4 == 2 and y % 4 == 2 and z % 4 == 2

    blocks = [nbt_tag(9, "pos", ints(x, y, z)) + nbt_tag(3, "state", struct.pack(">i", int(pocket(x, y, z) or bool(cut and cut(x, z))))) + b"\0"
              for x in range(sx) for y in range(sy) for z in range(sz)]
    def state(name):
        return nbt_tag(8, "Name", struct.pack(">H", len(name)) + name.encode()) + b"\0"

    root = (nbt_tag(3, "DataVersion", struct.pack(">i", DATA_VERSIONS[version]))
            + nbt_tag(9, "size", ints(sx, sy, sz))
            + nbt_tag(9, "palette", nbt_list(10, [state("minecraft:stone"), state("minecraft:air")]))
            + nbt_tag(9, "blocks", nbt_list(10, blocks))
            + nbt_tag(9, "entities", nbt_list(10, [])))
    return gzip.compress(nbt_tag(10, "", root + b"\0"))


class Check:
    """One run: the server, its console and what failed."""

    def __init__(self, version):
        self.version = version
        self.folder = ROOT / "build" / "check" / version
        self.server = self.folder / "server"
        self.config = self.server / "config" / "steadings"
        self.process = None
        self.console = None
        self.failed = []
        self.boulders = {}

    def expect(self, what, passed, seen=""):
        """Records one check and prints it."""
        print(f"{'PASS' if passed else 'FAIL'}  {what}" + ("" if passed else f"  [{seen}]"), flush=True)
        if not passed:
            self.failed.append(what)

    def run(self, command):
        """Runs a console command and returns what it answered."""
        return self.console.run(command)

    def log(self):
        """Everything the server has logged since it last started."""
        path = self.server / "logs" / "latest.log"
        return path.read_text(encoding="utf-8", errors="replace") if path.exists() else ""

    def prepare(self):
        """A fresh server folder with the example and a second landmark that uses every anchor setting."""
        eula = ROOT / "run" / "eula.txt"
        if not eula.is_file() or "eula=true" not in eula.read_text():
            sys.exit("run/eula.txt must say eula=true")
        shutil.rmtree(self.folder, ignore_errors=True)
        shutil.copytree(ROOT / "examples" / "outpost", self.config)
        landmarks = self.config / "landmarks"
        outpost = json.loads((landmarks / "outpost.json").read_text(encoding="utf-8"))
        for resident in outpost["residents"].values():
            resident["respawnSeconds"] = 5
        outpost["name"] = NAME
        outpost["reactions"]["destroyed"] = [{"then": [
            {"do": "say", "to": "all", "text": "{landmark} has fallen."},
            {"do": "say", "to": "all", "text": "{player} destroyed {landmark}!"},
            {"do": "command", "command": "say command saw {landmark}"},
        ]}]
        (landmarks / "outpost.json").write_text(json.dumps(outpost), encoding="utf-8")
        shrine = dict(outpost, name="Shrine")
        del shrine["reactions"]
        shrine["anchor"] = {
            "at": [2, 2, 11], "block": "minecraft:stone", "hardness": 3, "blastResistance": 900, "light": 15,
            "flammable": True, "drops": "steadings:outpost", "soundsLike": "minecraft:sand",
            "contact": {"top": {"type": "prick", "damage": 1}},
        }
        (landmarks / "shrine.json").write_text(json.dumps(shrine), encoding="utf-8")
        (self.config / "templates" / "boulder.nbt").write_bytes(stone_template(self.version))
        boulder = {"template": "boulder.nbt", "biomes": ["#minecraft:is_overworld"], "placeOn": BOULDER_HEIGHT,
                   "terrain": "none", "rotation": "north", "spacing": 40}
        (landmarks / "boulder.json").write_text(json.dumps(boulder), encoding="utf-8")
        (landmarks / "open_boulder.json").write_text(json.dumps(dict(boulder, keepOut=[])), encoding="utf-8")
        crowding_pack(self.server / "world" / "datapacks" / "crowded", self.version)
        shutil.copy(eula, self.server / "eula.txt")
        (self.server / "server.properties").write_text(
            f"level-seed={SEED}\nonline-mode=false\nserver-ip=127.0.0.1\nserver-port={base.PORT}\n"
            f"enable-rcon=true\nrcon.port={base.RCON_PORT}\nrcon.password={base.PASSWORD}\n"
            "max-tick-time=-1\nspawn-protection=0\nview-distance=4\nenable-command-block=true\n"
            "spawn-monsters=false\n")
        (self.folder / "init.gradle").write_text(
            f"allprojects {{ afterEvaluate {{ p -> if (p.extensions.findByName('{VERSIONS[self.version]}') != null) "
            f"p.{VERSIONS[self.version]}.runs.server.gameDirectory = p.file('{self.server.as_posix()}') }} }}\n")

    def start(self):
        """Starts the server and waits for its console."""
        gradlew = ROOT / ("gradlew.bat" if sys.platform == "win32" else "gradlew")
        with open(self.folder / "gradle.log", "ab") as out:
            self.process = subprocess.Popen(
                [str(gradlew), f":{self.version}:runServer", "-I", str(self.folder / "init.gradle"),
                 "--console=plain"],
                cwd=ROOT, stdin=subprocess.DEVNULL, stdout=out, stderr=subprocess.STDOUT)
        for _ in range(600):
            if self.process.poll() is not None:
                sys.exit(f"The server stopped early, see {self.folder / 'gradle.log'}")
            try:
                self.console = base.Rcon()
                return
            except OSError:
                time.sleep(1)
        sys.exit("The server did not start within 10 minutes")

    def stop(self):
        """Stops the server and waits until it has gone."""
        if self.process and self.process.poll() is None:
            self.run("stop")
            self.process.wait(timeout=600)

    def until(self, command, pattern, seconds=60):
        """Runs a command until its answer matches, and returns the last answer."""
        end = time.monotonic() + seconds
        while True:
            answer = self.run(command)
            if re.search(pattern, answer, re.S) or time.monotonic() > end:
                return answer
            time.sleep(1)

    def locate(self, landmark):
        """The position /steadings locate gives for a landmark."""
        x, z = FROM[landmark]
        answer = self.run(f"execute positioned {x} 64 {z} run steadings locate {landmark}")
        place = re.search(r"\[(-?\d+), ~, (-?\d+)\]", answer)
        self.expect(f"locate finds {landmark}", bool(place), answer)
        return (int(place[1]), int(place[2])) if place else (x, z)

    def generate(self, landmark, at):
        """Loads the chunks of a landmark and returns its anchor and its line of /steadings info."""
        x, z = at
        self.run(f"forceload add {x - 24} {z - 24} {x + 24} {z + 24}")
        info = self.until(f"execute positioned {x} 100 {z} run steadings info",
                          rf"steadings:{landmark} at .*resident alive.*resident alive", 90)
        place = re.search(rf"steadings:{landmark} at (-?\d+), (-?\d+), (-?\d+)", info)
        self.expect(f"{landmark} generates with both residents",
                    bool(place) and info.count("resident alive") == 2, info)
        return tuple(int(v) for v in place.groups()) if place else (x, 70, z)

    def find(self, centre, block, reach=14):
        """The first position of a block near a point."""
        cx, cy, cz = centre
        for y in range(cy - 2, cy + 3):
            for x in range(cx - reach, cx + reach + 1):
                for z in range(cz - reach, cz + reach + 1):
                    if "passed" in self.run(f"execute if block {x} {y} {z} {block}"):
                        return (x, y, z)
        return None

    def inside(self, landmark):
        """How many blocks of fluid, of lake air, and of ores and stone patches are inside a boulder."""
        x, z = self.locate(landmark)
        self.run(f"forceload add {x - 48} {z - 48} {x + 48} {z + 48}")
        inside = f"{x} {BOULDER_HEIGHT + 2} {z}"
        answer = self.until(f"steadings position {inside}", r"\[\d+, \d+, \d+\]", 120)
        place = re.search(r"\[(\d+), (\d+), (\d+)\]", answer)
        self.expect(f"{landmark} generates", bool(place), answer)
        if not place:
            return -1, -1, -1
        low = (x - int(place[1]), BOULDER_HEIGHT + 2 - int(place[2]), z - int(place[3]))
        high = tuple(low[axis] + BOULDER[axis] - 1 for axis in range(3))
        corners = " ".join(str(value) for value in low + high)
        for corner in (low, high):
            self.until("execute if loaded {} {} {}".format(*corner), "passed", 120)
        self.boulders[landmark] = (low, high)
        # Fluids first: they are counted before anything has had time to flow.
        fluids = self.take_out(landmark, corners, FLUIDS)
        lakes = self.take_out(landmark, corners, LAKE_AIR)
        return fluids, lakes, self.take_out(landmark, corners, PATCHES)

    def take_out(self, landmark, corners, blocks):
        """Turns the named blocks of a box into stone and returns how many there were."""
        found = 0
        for block in blocks:
            answer = self.run(f"fill {corners} minecraft:stone replace minecraft:{block}")
            filled = re.search(r"filled (\d+)", answer)
            if not filled and "No blocks were filled" not in answer:
                self.expect(f"{landmark} can be counted", False, answer)
                return -1
            found += int(filled[1]) if filled else 0
        return found

    def keeping_out(self):
        """What world generation puts into a landmark stays out unless its file lets it in."""
        fluids, lakes, patches = self.inside("boulder")
        self.expect("no spring or lake of world generation gets into a landmark", fluids == 0, fluids)
        self.expect("no lake of world generation leaves its cave in a landmark", lakes == 0, lakes)
        self.expect("no ore or stone patch gets into a landmark", patches == 0, patches)
        fluids, lakes, patches = self.inside("open_boulder")
        print(f"      a landmark that keeps nothing out got {fluids} blocks of fluid, {lakes} of lake air and {patches} of patches")
        self.expect("a landmark that keeps nothing out gets springs and lakes' fluid", fluids > 0, fluids)
        self.expect("a landmark that keeps nothing out gets lakes", lakes > 0, lakes)
        self.expect("a landmark that keeps nothing out gets ores and patches", patches > 0, patches)

    def spring_at(self, x, y, z):
        """Whether Minecraft places a water spring in a stone pocket made for it."""
        self.run(f"fill {x - 1} {y - 1} {z - 1} {x + 1} {y + 1} {z + 1} minecraft:stone")
        self.run(f"setblock {x} {y} {z - 1} minecraft:air")
        return "Placed" in self.run(f"place feature minecraft:spring_water {x} {y} {z}")

    def keeping_the_margin(self):
        """A spring placed by command is refused one block beside a landmark, and placed further off."""
        if "boulder" not in self.boulders:
            return
        low, high = self.boulders["boulder"]
        y, z = (low[1] + high[1]) // 2, (low[2] + high[2]) // 2
        self.expect("no spring is placed against a landmark", not self.spring_at(high[0] + 1, y, z))
        self.expect("a spring further off is placed", self.spring_at(high[0] + 3, y, z))

    def add_slabs(self):
        """Raised buildings, added for the second start so that they crowd nothing checked before it."""
        (self.config / "templates" / "slab.nbt").write_bytes(stone_template(self.version, SLAB, False))
        for name, foundation in SLABS.items():
            slab = {"template": "slab.nbt", "biomes": ["#minecraft:is_overworld"], "yOffset": RAISE,
                    "rotation": "north", "spacing": 40, "foundation": dict({"depth": 64, "slope": 0}, **foundation)}
            (self.config / "landmarks" / f"{name}.json").write_text(json.dumps(slab), encoding="utf-8")
        (self.config / "templates" / "ell.nbt").write_bytes(
            stone_template(self.version, ELL, False, lambda x, z: x >= ARM and z >= ARM))
        for turn in TURNS:
            ell = {"template": "ell.nbt", "biomes": ["#minecraft:is_overworld"], "yOffset": RAISE,
                   "rotation": turn, "spacing": 40, "foundation": {"depth": 64, "slope": 1}}
            (self.config / "landmarks" / f"ell_{turn}.json").write_text(json.dumps(ell), encoding="utf-8")

    def slab(self, landmark):
        """Loads a raised building and returns its lowest corner, or None."""
        x, z = self.locate(landmark)
        self.run(f"forceload add {x - 32} {z - 32} {x + 32} {z + 32}")
        end = time.monotonic() + 120
        answer = ""
        while time.monotonic() < end:
            for y in range(60, 200):
                answer = self.run(f"steadings position {x + 8} {y} {z + 8}")
                corner = re.search(r"\[(\d+), (\d+), (\d+)\]", answer)
                if corner:
                    self.expect(f"{landmark} generates", True)
                    return x + 8 - int(corner[1]), y - int(corner[2]), z + 8 - int(corner[3])
            time.sleep(2)
        self.expect(f"{landmark} generates", False, answer)
        return None

    def count(self, low, high, block):
        """How many blocks of a kind are in a box, turning them into bedrock."""
        corners = " ".join(str(value) for value in low + high)
        answer = self.run(f"fill {corners} minecraft:bedrock replace {block}")
        filled = re.search(r"filled (\d+)", answer)
        if not filled and "No blocks were filled" not in answer:
            self.expect("a box can be counted", False, answer)
        return int(filled[1]) if filled else 0

    def under(self, corner, deepest, shallowest=1):
        """The box under a building, between two distances below its floor."""
        x, y, z = corner
        return (x, y - deepest, z), (x + SLAB[0] - 1, y - shallowest, z + SLAB[2] - 1)

    def turned_box(self, landmark):
        """Loads a turned square building and returns its lowest corner, or None."""
        x, z = self.locate(landmark)
        self.run(f"forceload add {x - 48} {z - 48} {x + 48} {z + 48}")

        def local(px, py, pz):
            answer = self.run(f"steadings position {px} {py} {pz}")
            place = re.search(r"\[(\d+), (\d+), (\d+)\]", answer)
            return tuple(int(v) for v in place.groups()) if place else None

        end = time.monotonic() + 120
        while time.monotonic() < end:
            for y in range(60, 200):
                here = local(x + 8, y, z + 8)
                if not here:
                    continue
                east, south = local(x + 9, y, z + 8), local(x + 8, y, z + 9)
                if not east or not south:
                    break
                # How the file's x and z change one block east and one block south, which undoes the turn.
                turns = [(step[0] - here[0], step[2] - here[2]) for step in (east, south)]
                corners = [(cx - here[0], cz - here[2]) for cx in (0, ELL[0] - 1) for cz in (0, ELL[2] - 1)]
                low = [min(way[0] * cx + way[1] * cz for cx, cz in corners) for way in turns]
                self.expect(f"{landmark} generates", True)
                return x + 8 + low[0], y - here[1], z + 8 + low[1]
            time.sleep(2)
        self.expect(f"{landmark} generates", False)
        return None

    def turned(self):
        """The ground under and beside an L-shaped building follows its shape however it is turned."""
        notches = set()
        for turn in TURNS:
            name = f"ell_{turn}"
            corner = self.turned_box(name)
            if not corner:
                continue
            x, y, z = corner

            def column(at, near, far):
                return (x + at[0][0], y - far, z + at[1][0]), (x + at[0][1], y - near, z + at[1][1])

            ends = ((0, ARM - 1), (ELL[0] - ARM, ELL[0] - 1))
            floor = {(i, j): self.count(*column((ends[i], ends[j]), 0, 0), "minecraft:stone")
                     for i in (0, 1) for j in (0, 1)}
            empty = [key for key, found in floor.items() if not found]
            self.expect(f"{name} is L-shaped", len(empty) == 1, floor)
            if len(empty) != 1:
                continue
            notches.add(empty[0])
            nx, nz = empty[0]
            gaps = sum(self.count(*column((ends[i], ends[j]), 1, 3), "minecraft:air")
                       for i, j in floor if (i, j) != empty[0])
            self.expect(f"{name} has no gap under its arms", gaps == 0, gaps)

            def inward(side, first, last):
                """A run of blocks counted from the notch's outer edge towards the arms."""
                if side:
                    return ELL[0] - 1 - last, ELL[0] - 1 - first
                return first, last

            bare = self.count(*column((inward(nx, 0, 2), inward(nz, 0, 2)), 1, 12), "minecraft:air")
            self.expect(f"{name} has no slope and no floating ledge far inside the L's corner", bare == 108, bare)
            beside = self.count(*column((inward(nx, 14, 14), inward(nz, 0, 12)), 8, 10), "minecraft:air")
            self.expect(f"{name} has a slope along an inner wall", beside == 0, beside)
        self.expect("the four turns face the L four ways", len(notches) == 4, sorted(notches))

    def foundations(self):
        """The gap under a raised building is filled as its file asks."""
        corners = {name: self.slab(name) for name in SLABS}
        if not all(corners.values()):
            return
        columns = SLAB[0] * SLAB[2]
        glass = self.count(*self.under(corners["raised_glass"], 64), "minecraft:glass")
        self.expect("a foundation of the file's own blocks is built", glass >= columns, glass)
        gap = self.count(*self.under(corners["raised_bare"], 8, 4), "minecraft:air")
        self.expect("a landmark that asks for none keeps its gap", gap > 0, gap)
        soil = self.count(*self.under(corners["raised"], 3), "minecraft:air")
        self.expect("no gap is left right under a natural foundation", soil == 0, soil)
        grass = self.count(*self.under(corners["raised"], 3), "minecraft:grass_block")
        self.expect("no grass grows in the dark under it", grass == 0, grass)
        gap = self.count(*self.under(corners["raised"], 8, 4), "minecraft:air")
        self.expect("no gap is left further down either", gap == 0, gap)
        self.slopes(corners)
        self.island(corners["raised_island"])

    def island(self, corner):
        """An island is thick in the middle, thin at the edge, and has air under it and beside it."""
        x, y, z = corner
        middle = (x + 4, y - 7, z + 4), (x + 4, y - 1, z + 4)
        empty = self.count(*middle, "minecraft:air")
        self.expect("the island is thick in the middle", empty == 0, empty)
        edge = self.count((x, y - 10, z), (x, y - 7, z), "minecraft:air")
        self.expect("the island is thin at its edge", edge == 4, edge)
        # A tree may stand under the island, so its wood and leaves count as open too.
        below = sum(self.count(*self.under(corner, 14, 11), block)
                    for block in ("minecraft:air", "#minecraft:leaves", "#minecraft:logs"))
        self.expect("there is air under the island", below == SLAB[0] * SLAB[2] * 4, below)
        around = self.count(*self.beside(corner, 1, 10, 1), "minecraft:air")
        self.expect("nothing hangs beside the island", around == SLAB[2] * 10, around)

    def beside(self, corner, out, deepest, shallowest):
        """The strip so far west of a building, between two distances below its floor."""
        x, y, z = corner
        return (x - out, y - deepest, z), (x - out, y - shallowest, z + SLAB[2] - 1)

    def slopes(self, corners):
        """The ground beside a raised building falls away from it, unless its file asks for no slope."""
        low = self.count(*self.beside(corners["raised_slope"], 6, 17, 15), "minecraft:air")
        self.expect("the slope holds ground six blocks out", low == 0, low)
        high = self.count(*self.beside(corners["raised_slope"], 6, 6, 3), "minecraft:air")
        self.expect("the slope has fallen away by there", high == SLAB[2] * 4, high)
        near = self.count(*self.beside(corners["raised_slope"], 1, 8, 5), "minecraft:air")
        self.expect("the slope starts at the wall", near == 0, near)
        flat = self.count(*self.beside(corners["raised"], 6, 17, 15), "minecraft:air")
        self.expect("a landmark with no slope has nothing there", flat > 0, flat)

    def first_world(self):
        """Everything that needs no restart and no player."""
        answer = self.run("steadings validate")
        self.expect("validate reads every landmark cleanly",
                    "4 landmark(s) can load, 0 skipped, 0 message(s)" in answer, answer)
        self.keeping_out()
        self.keeping_the_margin()
        places = {name: self.locate(name) for name in ("outpost", "shrine")}
        anchor = self.generate("outpost", places["outpost"])
        shrine = self.generate("shrine", places["shrine"])

        x, y, z = anchor
        self.expect("the outpost's anchor is the anchor block",
                    "passed" in self.run(f"execute if block {x} {y} {z} steadings:anchor"))
        sx, sy, sz = shrine
        self.expect("the shrine's anchor is the block its file names",
                    "passed" in self.run(f"execute if block {sx} {sy} {sz} minecraft:stone"))

        chest = self.find(anchor, "minecraft:chest")
        self.expect("the chest is there", chest is not None)
        if chest:
            cx, cy, cz = chest
            data = self.run(f"data get block {cx} {cy} {cz}")
            self.expect("the chest has the loot table", 'LootTable: "steadings:outpost"' in data, data)
            answer = self.run(f"steadings position {cx} {cy} {cz}")
            self.expect("position gives the chest's place in the file", "[8, 1, 11]" in answer, answer)
        answer = self.run("loot spawn 0 100 0 loot steadings:outpost")
        self.expect("the loot table gives items", bool(re.search(r"Dropped \d+", answer)), answer)

        answer = self.run(f"execute positioned {x} 100 {z} run steadings check outpost")
        self.expect("check says it could generate here", "it could generate here" in answer, answer)
        answer = self.run(f"execute positioned {x} 100 {z} run steadings timing outpost")
        self.expect("timing reports 64 spots", "64 spots checked" in answer, answer)
        answer = self.run("data get storage steadings:locate")
        self.expect("locate's result is command data", "found: 1b" in answer, answer)

        self.run(f"kill @e[type=villager,x={x},y={y},z={z},distance=..20]")
        time.sleep(2)
        answer = self.until(f"execute positioned {x} 100 {z} run steadings info", r"keeper at [^\n]*resident alive", 30)
        self.expect("a killed resident comes back", answer.count("resident alive") == 2, answer)

        self.run(f"summon minecraft:pig {sx}.5 {sy + 1} {sz}.5 {{NoAI:1b,Tags:[\"probe\"]}}")
        time.sleep(3)
        answer = self.run("data get entity @e[tag=probe,limit=1] Health")
        health = re.search(r"([\d.]+)f", answer)
        self.expect("a custom anchor hurts what stands on it", bool(health) and float(health[1]) < 10, answer)

        self.run(f"setblock {x} {y} {z} minecraft:air destroy")
        answer = self.until("steadings list", r"steadings:outpost: 0 standing, 1 destroyed", 15)
        self.expect("removing the anchor destroys the landmark",
                    "steadings:outpost: 0 standing, 1 destroyed" in answer, answer)
        time.sleep(2)
        log = self.log()
        self.expect("everyone is told, with the landmark's name", f"{NAME} has fallen." in log)
        self.expect("a line naming an unknown player is not said", f"destroyed {NAME}!" not in log)
        self.expect("a command gets the landmark's name", f"command saw {NAME}" in log)
        return anchor

    def add_building(self, saved):
        """Makes a landmark of a building saved with a structure block in this version."""
        shutil.copy(saved, self.config / "templates" / "probe.nbt")
        (self.config / "landmarks" / "saved.json").write_text(json.dumps(
            {"template": "probe.nbt", "biomes": ["minecraft:plains", "#minecraft:is_forest"]}), encoding="utf-8")

    def second_world(self, anchor, building):
        """What must survive a restart, and the building saved in this version when one is given."""
        x, _, z = anchor
        answer = self.run("steadings list")
        self.expect("the destroyed landmark stays destroyed after a restart",
                    "steadings:outpost: 0 standing, 1 destroyed" in answer, answer)
        self.foundations()
        self.turned()
        if not building:
            return
        answer = self.run("steadings validate")
        self.expect("the saved building's landmark loads",
                    "14 landmark(s) can load, 0 skipped, 0 message(s)" in answer, answer)
        px, pz = self.locate("saved")
        self.run(f"forceload add {px - 16} {pz - 16} {px + 16} {pz + 16}")
        answer = self.until("steadings list", r"steadings:saved: [1-9]\d* standing", 90)
        self.expect("the saved building generates", bool(re.search(r"steadings:saved: [1-9]", answer)), answer)
        info = self.run(f"execute positioned {px} 100 {pz} run steadings info")
        place = re.search(r"steadings:saved at (-?\d+), (-?\d+), (-?\d+)", info)
        found = place and self.find(tuple(int(v) for v in place.groups()), "minecraft:diamond_block", 4)
        self.expect("the saved building's blocks are in the world", bool(found), info)

    def clean_log(self):
        """Fails on anything the mod or its mixins logged as an error."""
        bad = [line for line in self.log().splitlines()
               if re.search(r"/(ERROR|FATAL)\]", line) and re.search(r"(?i)steadings|mixin", line)
               or "Could not save" in line or "Could not handle landmark event" in line]
        self.expect("no errors from the mod in the log", not bad, bad[:3])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("version", choices=VERSIONS)
    parser.add_argument("--building", type=pathlib.Path,
                        help="a building saved with a structure block's Save button in this version, "
                             "with a diamond block in it")
    arguments = parser.parse_args()
    if arguments.building and not arguments.building.is_file():
        sys.exit(f"No building at {arguments.building}")
    check = Check(arguments.version)
    check.prepare()
    try:
        check.start()
        anchor = check.first_world()
        if arguments.building:
            check.add_building(arguments.building)
        check.add_slabs()
        check.clean_log()
        check.stop()
        check.start()
        check.second_world(anchor, arguments.building)
        check.clean_log()
    finally:
        check.stop()
    print(f"{check.version}: {'all checks passed' if not check.failed else f'{len(check.failed)} failed'}")
    sys.exit(1 if check.failed else 0)


if __name__ == "__main__":
    main()
