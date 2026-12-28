#!/usr/bin/env python3
"""Times two or more commits of Steadings on throwaway dedicated servers.

    python scripts/measure/measure.py --side before=main --side after=HEAD

It needs run/eula.txt with eula=true. Stop using the machine while it runs.
"""
import argparse
import json
import os
import platform
import queue
import re
import shutil
import statistics
import subprocess
import sys
import tempfile
import threading
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TEMPLATES = Path(__file__).resolve().parent / "templates"
WINDOWS = os.name == "nt"
SEED = 12345
START_LIMIT = 600
AREA_LIMIT = 900
AREA = "forceload add 4000 4000 4255 4255"
POINTS = ["0 70 0", "6000 70 0", "-6000 70 0", "0 70 6000", "0 70 -6000"]
# "area" times the world start and a new area of 256 chunks, "locate" the command.
SCENARIOS = {
    "none": "area", "spacing8": "area", "spacing4": "area", "spacing1": "area",
    "large16": "area", "large4": "area", "many": "area",
    "locate-one": "locate", "locate-many": "locate",
}


def output(*command):
    try:
        done = subprocess.run(command, capture_output=True, text=True, timeout=60)
    except (OSError, subprocess.TimeoutExpired):
        return "unknown"
    return (done.stdout or done.stderr).strip() or "unknown"


def powershell(script):
    return output("powershell", "-NoProfile", "-Command", script) if WINDOWS else "unknown"


def power_source():
    return powershell(
        "Add-Type -AssemblyName System.Windows.Forms;"
        "[System.Windows.Forms.SystemInformation]::PowerStatus.PowerLineStatus"
    )


def environment():
    """What the results ran on: hardware and settings, never the machine's or the user's name."""
    found = {
        "Processor": powershell("(Get-CimInstance Win32_Processor).Name") if WINDOWS
        else platform.processor(),
        "Memory": powershell(
            "'{0} GB' -f [math]::Round((Get-CimInstance Win32_ComputerSystem).TotalPhysicalMemory/1GB)"
        ),
        "System": f"{platform.system()} {platform.version()}",
        "Java": output("java", "-version").splitlines()[0],
        "Power source": {"Online": "plugged in", "Offline": "battery"}.get(
            power_source(), "unknown"),
    }
    if WINDOWS:
        plan = output("powercfg", "/getactivescheme")
        found["Windows power plan"] = plan[plan.find("(") + 1:plan.rfind(")")]
        ghelper = Path(os.environ.get("APPDATA", "")) / "GHelper" / "config.json"
        if ghelper.is_file():
            settings = json.loads(ghelper.read_text(encoding="utf-8-sig"))
            modes = {0: "Balanced", 1: "Turbo", 2: "Silent"}
            found["G-Helper mode"] = modes.get(settings.get("performance_mode"), "unknown")
            found["G-Helper GPU"] = f"mode {settings.get('gpu_mode')}, auto {settings.get('gpu_auto')}"
    return found


def baseline():
    """The task file and section with the latest dated performance results, or None."""
    dated = []
    for file in sorted((ROOT / "docs" / "tasks").glob("*.md")):
        found = re.search(r"^## Performance$(.*?)(?=^## |\Z)", file.read_text(encoding="utf-8"),
                          re.MULTILINE | re.DOTALL)
        date = found and re.search(r"\*\*Date:\*\* (\d{4}-\d{2}-\d{2})", found[1])
        if date:
            dated.append((date[1], file.name, found[1]))
    return max(dated, default=None)


def landmark(folder, name, **fields):
    fields.setdefault("biomes", ["#minecraft:is_overworld"])
    (folder / "landmarks" / f"{name}.json").write_text(json.dumps(fields))


def configure(scenario, folder):
    """Writes the landmark files of a scenario; the same for every side."""
    (folder / "landmarks").mkdir(parents=True)
    shutil.copytree(TEMPLATES, folder / "templates")
    two = [{"template": "red.nbt"}, {"template": "blue.nbt"}]
    if scenario.startswith("spacing"):
        spacing = int(scenario.removeprefix("spacing"))
        for i in range(6):
            landmark(folder, f"d{i}", variants=two, spacing=spacing)
    elif scenario.startswith("large"):
        spacing = int(scenario.removeprefix("large"))
        flat = dict(placeOn="water", terrain="smooth")
        landmark(folder, "big", template="big.nbt", spacing=spacing, **flat)
        landmark(folder, "small", template="red.nbt", spacing=8, **flat)
    elif scenario.endswith("many"):
        for i in range(50):
            spacing = 10 if i % 2 == 0 else 16
            landmark(folder, f"m{i:02}", variants=two, spacing=spacing)
    if scenario.startswith("locate"):
        shutil.copytree(ROOT / "examples" / "outpost", folder, dirs_exist_ok=True)


def run_server(source):
    """The task that starts a NeoForge server: older commits have no modules."""
    module = "neoforge-1.21.1"
    return f":{module}:runServer" if (source / "modules" / module).is_dir() else "runServer"


class Server:
    """One dedicated server of one side, driven through its console."""

    def __init__(self, source, game):
        self.game = game
        script = game.with_suffix(".gradle")
        script.write_text(
            "allprojects { afterEvaluate { p -> if (p.extensions.findByName('neoForge') != null) {\n"
            f"  p.neoForge.runs.server.gameDirectory = p.file('{game.as_posix()}')\n"
            "  p.tasks.matching { it.name == 'runServer' }.configureEach { standardInput = System.in }\n"
            "} } }\n")
        self.lines, self.arrived = [], queue.Queue()
        self.process = subprocess.Popen(
            [str(source / ("gradlew.bat" if WINDOWS else "gradlew")), run_server(source),
             "--init-script", str(script), "--console=plain"],
            cwd=source, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
            text=True, errors="replace")
        threading.Thread(target=self.read, daemon=True).start()

    def read(self):
        for line in self.process.stdout:
            self.arrived.put(line)
        self.arrived.put(None)

    def wait(self, words, limit):
        """The next line that has one of the words, or None after the limit or at the end."""
        end = time.monotonic() + limit
        while True:
            try:
                line = self.arrived.get(timeout=max(0.01, end - time.monotonic()))
            except queue.Empty:
                return None
            if line is None:
                return None
            self.lines.append(line)
            if any(word in line for word in words):
                return line

    def send(self, command):
        self.process.stdin.write(command + "\n")
        self.process.stdin.flush()

    def stop(self):
        try:
            self.send("stop")
            self.process.wait(timeout=120)
        except (OSError, subprocess.TimeoutExpired):
            self.process.kill()
        self.game.with_suffix(".log").write_text("".join(self.lines), errors="replace")


def measure(source, scenario, game, eula):
    """One run: the seconds of each thing the scenario times, None for what never finished."""
    configure(scenario, game / "config" / "steadings")
    shutil.copy(eula, game / "eula.txt")
    (game / "server.properties").write_text(
        f"level-seed={SEED}\nonline-mode=false\nserver-port=0\nmax-tick-time=-1\n"
        "view-distance=4\nsimulation-distance=10\n")
    server = Server(source, game)
    try:
        done = server.wait(["Done ("], START_LIMIT)
        if done is None:
            return {"World start": None}
        if SCENARIOS[scenario] == "area":
            found = {"World start": float(done.split("Done (")[1].split("s)")[0])}
            begun = time.monotonic()
            server.send(AREA)
            server.send("say area-done")
            reached = server.wait(["[Server] area-done"], AREA_LIMIT)
            found["New area"] = time.monotonic() - begun if reached else None
            return found
        took = []
        for point in POINTS:
            begun = time.monotonic()
            server.send(f"execute positioned {point} run steadings locate outpost")
            if server.wait(["nearest", "Could not find"], 300) is None:
                return {"locate, mean of 5 points": None}
            took.append(time.monotonic() - begun)
        return {"locate, mean of 5 points": statistics.mean(took)}
    finally:
        server.stop()


def spread(values):
    good = [v for v in values if v is not None]
    if len(good) < len(values):
        return f"did not finish ({len(values) - len(good)} of {len(values)})"
    low, high = min(good), max(good)
    return f"{statistics.median(good):.1f} s ({low:.1f} to {high:.1f})"


def table(sides, results):
    rows = ["| Scenario | Timed | " + " | ".join(sides) + " |",
            "| --- | --- |" + " --- |" * len(sides)]
    for scenario, timed in results.items():
        for what, by_side in timed.items():
            cells = [spread(by_side[side]) if by_side.get(side) else "not run" for side in sides]
            rows.append(f"| {scenario} | {what} | " + " | ".join(cells) + " |")
    return "\n".join(rows)


def git(*arguments):
    return subprocess.run(["git", *arguments], cwd=ROOT, check=True, capture_output=True,
                          text=True).stdout.strip()


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--side", action="append", required=True, metavar="NAME=COMMIT")
    parser.add_argument("--runs", type=int, default=3)
    parser.add_argument("--only", help="comma-separated scenarios: " + ", ".join(SCENARIOS))
    parser.add_argument("--out", type=Path, default=ROOT / "build" / "measure" / "results.json")
    arguments = parser.parse_args()
    sides = dict(side.split("=", 1) for side in arguments.side)
    chosen = arguments.only.split(",") if arguments.only else list(SCENARIOS)
    unknown = [name for name in chosen if name not in SCENARIOS]
    if unknown:
        parser.error("unknown scenario: " + ", ".join(unknown))
    eula = ROOT / "run" / "eula.txt"
    if not eula.is_file() or "eula=true" not in eula.read_text():
        sys.exit("run/eula.txt must say eula=true: start ./gradlew runServer once and accept it")
    machine = environment()
    if machine["Power source"] == "battery":
        sys.exit("Plug the machine in first: battery settings change the results")
    known = baseline()
    if known:
        _, file, section = known
        differs = [name for name, value in machine.items() if f"| {name} | {value} |" not in section]
        if differs:
            print(f"Differs from docs/tasks/{file}, so measure both sides again:", ", ".join(differs))
    for name, value in machine.items():
        print(f"{name}: {value}", flush=True)
    commits = {name: git("rev-parse", commit) for name, commit in sides.items()}
    # The landmark files written here are in the format that has "placeOn".
    old = [name for name, commit in commits.items() if not git("grep", "-l", '"placeOn"', commit)]
    if old:
        sys.exit(f"Too old to compare: {', '.join(old)} cannot read the landmark files this writes")
    work = Path(tempfile.mkdtemp(prefix="steadings-measure-"))
    sources, results = {}, {}
    arguments.out.parent.mkdir(parents=True, exist_ok=True)
    try:
        for name, commit in commits.items():
            sources[name] = work / f"source-{name}"
            git("worktree", "add", "--detach", str(sources[name]), commit)
            gradle = sources[name] / ("gradlew.bat" if WINDOWS else "gradlew")
            subprocess.run([str(gradle), "compileJava", "-q"], cwd=sources[name], check=True,
                           capture_output=True)
        for turn in range(arguments.runs):
            for scenario in chosen:
                # Sides take turns to go first, so that drift hits all alike.
                order = list(sides) if turn % 2 == 0 else list(sides)[::-1]
                for side in order:
                    if environment_changed(machine):
                        sys.exit("The power source or mode changed, so the run stopped")
                    game = work / f"{side}-{scenario}-{turn}"
                    game.mkdir()
                    found = measure(sources[side], scenario, game, eula)
                    for what, seconds in found.items():
                        results.setdefault(scenario, {}).setdefault(what, {}) \
                            .setdefault(side, []).append(seconds)
                    print(f"run {turn + 1} {scenario} {side}: {found}", flush=True)
                    arguments.out.write_text(json.dumps(
                        {"environment": machine, "commits": commits, "results": results}, indent=1))
        print(table(list(sides), results), flush=True)
    finally:
        for source in sources.values():
            subprocess.run(["git", "worktree", "remove", "--force", str(source)], cwd=ROOT,
                           capture_output=True)
        print("Server logs:", work)


def environment_changed(machine):
    now = environment()
    return any(now.get(key) != machine.get(key)
               for key in ("Power source", "Windows power plan", "G-Helper mode", "G-Helper GPU"))


if __name__ == "__main__":
    main()
