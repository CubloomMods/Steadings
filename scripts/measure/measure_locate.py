"""Times /steadings locate on a throwaway server: fixed seed, landmarks and starting points.

Every run deletes build/measure and starts a fresh world, so nothing is remembered between runs.
Run from the repository root: python scripts/measure/measure_locate.py [--runs 3]
"""

import argparse
import gzip
import json
import pathlib
import re
import shutil
import socket
import statistics
import struct
import subprocess
import sys
import time

ROOT = pathlib.Path(__file__).resolve().parents[2]
FOLDER = ROOT / "build" / "measure"
SERVER = FOLDER / "server"
SEED = 8675309
PORT, RCON_PORT, PASSWORD = 25598, 25599, "steadings-measure"
DATA_VERSION = 3955
STARTS = [(0, 0), (20000, 0), (0, 20000)]
# Name, template side in blocks and the landmark settings that differ from the defaults.
LANDMARKS = [
    ("small", 9, {"biomes": ["#minecraft:is_forest", "minecraft:plains"]}),
    ("big", 96, {"biomes": ["#minecraft:is_forest", "minecraft:plains"]}),
    ("rare", 96, {"biomes": ["minecraft:flower_forest"]}),
]


def text(value):
    """An NBT string."""
    data = value.encode()
    return struct.pack(">H", len(data)) + data


def tag(kind, name, body):
    """A named NBT tag."""
    return bytes([kind]) + text(name) + body


def listing(kind, items):
    """An NBT list of one tag kind."""
    return bytes([kind]) + struct.pack(">i", len(items)) + b"".join(items)


def ints(values):
    """An NBT list of integers."""
    return listing(3, [struct.pack(">i", value) for value in values])


def template(side):
    """A structure file holding one flat stone floor."""
    state = tag(3, "state", struct.pack(">i", 0))
    blocks = [
        tag(9, "pos", ints((x, 0, z))) + state + b"\0" for x in range(side) for z in range(side)
    ]
    body = (
        tag(3, "DataVersion", struct.pack(">i", DATA_VERSION))
        + tag(9, "size", ints((side, 1, side)))
        + tag(9, "palette", listing(10, [tag(8, "Name", text("minecraft:stone")) + b"\0"]))
        + tag(9, "blocks", listing(10, blocks))
        + tag(9, "entities", listing(10, []))
    )
    return gzip.compress(tag(10, "", body + b"\0"), mtime=0)


def prepare():
    """Writes a new game folder, and the init script that points the server run at it."""
    shutil.rmtree(FOLDER, ignore_errors=True)
    config = SERVER / "config" / "steadings"
    (config / "landmarks").mkdir(parents=True)
    (config / "templates").mkdir()
    for name, side, settings in LANDMARKS:
        (config / "templates" / f"{name}.nbt").write_bytes(template(side))
        landmark = {"template": f"{name}.nbt", **settings}
        (config / "landmarks" / f"{name}.json").write_text(json.dumps(landmark))
    shutil.copy(ROOT / "run" / "eula.txt", SERVER / "eula.txt")
    (SERVER / "server.properties").write_text(
        f"server-ip=127.0.0.1\nserver-port={PORT}\nonline-mode=false\nlevel-seed={SEED}\n"
        f"enable-rcon=true\nrcon.port={RCON_PORT}\nrcon.password={PASSWORD}\n"
        "max-tick-time=-1\nspawn-protection=0\n"
    )
    (FOLDER / "init.gradle").write_text(
        "allprojects { afterEvaluate { p -> if (p.extensions.findByName('neoForge') != null) "
        "p.neoForge.runs.server.gameDirectory = "
        f"p.file('{SERVER.as_posix()}') }} }}\n"
    )


class Rcon:
    """A connection to the server's remote console."""

    def __init__(self):
        """Connects and signs in."""
        self.socket = socket.create_connection(("127.0.0.1", RCON_PORT), timeout=1800)
        self.send(3, PASSWORD)

    def send(self, kind, body):
        """Sends one packet and returns the text of the answer."""
        data = struct.pack("<ii", 1, kind) + body.encode() + b"\0\0"
        self.socket.sendall(struct.pack("<i", len(data)) + data)
        length = struct.unpack("<i", self.read(4))[0]
        return self.read(length)[8:-2].decode("utf-8", "replace")

    def read(self, count):
        """Reads exactly this many bytes."""
        data = b""
        while len(data) < count:
            part = self.socket.recv(count - len(data))
            if not part:
                raise ConnectionError("the server closed the connection")
            data += part
        return data

    def run(self, command):
        """Runs a command and returns what it answered."""
        return self.send(2, command)


def connect(server):
    """Waits until the server answers its console."""
    for _ in range(600):
        if server.poll() is not None:
            sys.exit("The server stopped early, see build/measure/server.log")
        try:
            return Rcon()
        except OSError:
            time.sleep(1)
    sys.exit("The server did not start within 10 minutes")


def measure():
    """One run: milliseconds and answer of each search, on a fresh server and world."""
    prepare()
    with open(FOLDER / "server.log", "wb") as log:
        server = subprocess.Popen(
            [str(ROOT / "gradlew.bat"), ":neoforge-1.21.1:runServer", "-I", str(FOLDER / "init.gradle"),
             "--console=plain"],
            cwd=ROOT, stdin=subprocess.DEVNULL, stdout=log, stderr=subprocess.STDOUT,
        )
        rcon = connect(server)
        results = {}
        try:
            for name, _, _ in LANDMARKS:
                for x, z in STARTS:
                    command = f"execute positioned {x} 64 {z} run steadings locate {name}"
                    began = time.perf_counter()
                    answer = rcon.run(command)
                    took = (time.perf_counter() - began) * 1000
                    place = re.search(r"\[(-?\d+), ~, (-?\d+)\]", answer)
                    results[f"{name} {x},{z}"] = (took, place.groups() if place else answer)
                    print(f"  {name} from {x},{z}: {took:.0f} ms, {results[f'{name} {x},{z}'][1]}")
        finally:
            rcon.run("stop")
            server.wait(timeout=600)
    return results


def main():
    """Runs the searches several times and prints the median and range of each."""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--runs", type=int, default=3)
    runs = []
    for number in range(parser.parse_args().runs):
        print(f"Run {number + 1}")
        runs.append(measure())
    print("\n| Search | Median ms | Range ms | Place |\n| --- | --- | --- | --- |")
    for search in runs[0]:
        times = [run[search][0] for run in runs]
        places = {str(run[search][1]) for run in runs}
        print(
            f"| {search} | {statistics.median(times):.0f} | {min(times):.0f} to {max(times):.0f} "
            f"| {' / '.join(sorted(places))} |"
        )


if __name__ == "__main__":
    main()
