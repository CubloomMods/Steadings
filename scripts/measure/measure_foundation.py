"""Times world generation among many raised landmarks, for one checkout of the mod.

    python scripts/measure/measure_foundation.py <checkout>

A run starts a fresh world with one seed under that checkout's build/measure-foundation, so no world of
yours is touched. To compare checkouts, run them in turn, three times each, and take the median and the
range. The landmark leaves foundation at its default, so a checkout without it can be timed too.
"""

import argparse
import json
import pathlib
import re
import shutil
import sys
import time

ROOT = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts" / "check"))
sys.dont_write_bytecode = True
import server_check as check  # noqa: E402

VERSION = "neoforge-1.21.1"
# A solid building high above the ground, as close together as it can still be told apart.
BUILDING = (24, 2, 24)
LANDMARK = {"template": "raised.nbt", "biomes": ["#minecraft:is_overworld"], "yOffset": 20, "spacing": 3}
# The area generated, in chunks, and the side of the squares it is asked for in.
AREA = 24
TILE = 8
CORNER = 500


def prepare(run):
    """A fresh server folder holding the one landmark."""
    shutil.rmtree(run.folder, ignore_errors=True)
    for folder in ("templates", "landmarks"):
        (run.config / folder).mkdir(parents=True)
    (run.config / "templates" / "raised.nbt").write_bytes(check.stone_template(VERSION, BUILDING, False))
    (run.config / "landmarks" / "raised.json").write_text(json.dumps(LANDMARK), encoding="utf-8")
    (run.server / "eula.txt").write_text("eula=true\n")
    (run.server / "server.properties").write_text(
        f"level-seed={check.SEED}\nonline-mode=false\nserver-ip=127.0.0.1\nserver-port={check.base.PORT}\n"
        f"enable-rcon=true\nrcon.port={check.base.RCON_PORT}\nrcon.password={check.base.PASSWORD}\n"
        "max-tick-time=-1\nspawn-protection=0\nview-distance=4\nspawn-monsters=false\n")
    loader = check.VERSIONS[VERSION]
    (run.folder / "init.gradle").write_text(
        f"allprojects {{ afterEvaluate {{ p -> if (p.extensions.findByName('{loader}') != null) "
        f"p.{loader}.runs.server.gameDirectory = p.file('{run.server.as_posix()}') }} }}\n")


def measure(checkout):
    """Seconds to generate the area on a fresh world, and the landmarks standing in it afterwards."""
    check.ROOT = checkout
    run = check.Check(VERSION)
    run.folder = checkout / "build" / "measure-foundation"
    run.server = run.folder / "server"
    run.config = run.server / "config" / "steadings"
    prepare(run)
    try:
        run.start()
        took = 0.0
        for across in range(0, AREA, TILE):
            for along in range(0, AREA, TILE):
                x, z = (CORNER + across) * 16, (CORNER + along) * 16
                far = TILE * 16 - 1
                # The command returns once each chunk it names has been generated.
                started = time.perf_counter()
                answer = run.run(f"forceload add {x} {z} {x + far} {z + far}")
                took += time.perf_counter() - started
                if "force loaded" not in answer:
                    sys.exit(f"The area was not loaded: {answer}")
                run.run(f"forceload remove {x} {z} {x + far} {z + far}")
        time.sleep(5)
        standing = re.search(r"steadings:raised: (\d+) standing", run.run("steadings list"))
        return took, int(standing[1]) if standing else 0
    finally:
        run.stop()


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("checkout", type=pathlib.Path, help="the checkout of the mod to time")
    parser.add_argument("--style", help="the foundation style to time, in place of the default")
    arguments = parser.parse_args()
    if arguments.style:
        LANDMARK["foundation"] = {"style": arguments.style}
    took, standing = measure(arguments.checkout.resolve())
    print(f"{took:.1f} s for {AREA * AREA} chunks, {standing} landmarks", flush=True)


if __name__ == "__main__":
    main()
