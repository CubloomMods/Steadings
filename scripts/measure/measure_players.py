"""Counts server ticks while players search, at each radius and limit of time per tick.

Every scenario starts a fresh world with two game clients. A round runs each scenario with each limit,
one right after the other, so that a change in the machine falls on both. Windows open and close: leave
the machine idle. Run from the repository root: python scripts/measure/measure_players.py [--rounds 3]
"""

import argparse
import hashlib
import re
import statistics
import subprocess
import sys
import time
import uuid

sys.dont_write_bytecode = True
import measure_locate as base

FOLDER = base.ROOT / "build" / "players"
NAMES = ["Dev", "Alex"]
LIMITS = [25, 50]
IDLE_SECONDS = 20
# Name, radius in blocks and who searches: player, starting point and landmark.
SCENARIOS = [
    ("10k, two find nothing", 10000, [("Dev", (20000, 0), "rare"), ("Alex", (0, 20000), "rare")]),
    ("10k, two find", 10000, [("Dev", (0, 0), "big"), ("Alex", (0, 0), "small")]),
    ("100k, two rare", 100000, [("Dev", (20000, 0), "rare"), ("Alex", (0, 20000), "rare")]),
    ("100k, one rare", 100000, [("Dev", (20000, 0), "rare")]),
]


def offline_id(name):
    """The UUID an offline server gives a player of this name."""
    digest = hashlib.md5(f"OfflinePlayer:{name}".encode()).digest()
    return str(uuid.UUID(bytes=digest, version=3))


def gradle(task, script, log):
    """Starts a Gradle task with an init script, writing to a log."""
    return subprocess.Popen(
        [str(base.ROOT / "gradlew.bat"), task, "-I", str(script), "--console=plain"],
        cwd=base.ROOT, stdin=subprocess.DEVNULL, stdout=open(FOLDER / log, "wb"),
        stderr=subprocess.STDOUT,
    )


def client(name):
    """Starts a game client of this name that joins the server."""
    folder = FOLDER / name
    folder.mkdir(parents=True, exist_ok=True)
    (folder / "options.txt").write_text(
        "onboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\n"
        "pauseOnLostFocus:false\nrenderDistance:2\nmaxFps:20\nsoundCategory_master:0.0\n"
    )
    script = FOLDER / f"{name}.gradle"
    script.write_text(
        "allprojects { afterEvaluate { p -> if (p.extensions.findByName('neoForge') != null) {\n"
        f"p.neoForge.runs.client.gameDirectory = p.file('{folder.as_posix()}')\n"
        "p.neoForge.runs.client.programArguments.addAll("
        f"'--username', '{name}', '--quickPlayMultiplayer', '127.0.0.1:{base.PORT}') }} }} }}\n"
    )
    return gradle(":neoforge-1.21.1:runClient", script, f"{name}.log")


def stop_clients(clients):
    """Ends the game clients this script started, and nothing of another project."""
    folder = str(base.ROOT / "modules" / "neoforge-1.21.1" / "build" / "moddev" / "clientRun").replace("\\", "\\\\")
    subprocess.run(
        ["powershell", "-NoProfile", "-Command",
         "Get-CimInstance Win32_Process -Filter \"Name like 'java%'\" | Where-Object "
         f"{{ $_.CommandLine -replace '/', '\\' -replace '\\\\+', '\\' -match '{folder}' }} | "
         "ForEach-Object { Stop-Process -Id $_.ProcessId -Force }"],
        check=False,
    )
    for process in clients:
        if process.poll() is None:
            subprocess.run(["taskkill", "/T", "/F", "/PID", str(process.pid)],
                           capture_output=True, check=False)


def join(rcon, name):
    """Waits until the server lists this player."""
    for _ in range(300):
        if re.search(rf"\b{name}\b", rcon.run("list").split(":", 1)[1]):
            return
        time.sleep(1)
    sys.exit(f"{name} did not join, see build/players/{name}.log")


def game_time(rcon):
    """The world's age in ticks."""
    return int(rcon.run("time query gametime").split()[-1])


def rate(rcon, since):
    """Ticks a second since a pair of game time and clock."""
    return (game_time(rcon) - since[0]) / (time.time() - since[1])


def scenario(radius, limit, searches):
    """One fresh world: tick rates, overload warnings and the seconds each search took."""
    base.prepare()
    (base.SERVER / "config" / "steadings-server.toml").write_text(
        f"locateRadius = {radius}\nlocateTickMillis = {limit}\n"
    )
    server = gradle(":neoforge-1.21.1:runServer", base.FOLDER / "init.gradle", "server.log")
    rcon = base.connect(server)
    clients = []
    try:
        for name in NAMES:
            clients.append(client(name))
            join(rcon, name)
        time.sleep(IDLE_SECONDS)
        since = (game_time(rcon), time.time())
        time.sleep(IDLE_SECONDS)
        result = {"idle": rate(rcon, since)}
        log = base.SERVER / "logs" / "latest.log"
        warnings = log.read_text(errors="replace").count("Can't keep up")
        since = (game_time(rcon), time.time())
        began, answers = {}, {}
        for name, (x, z), landmark in searches:
            rcon.run(f"execute as {name} positioned {x} 64 {z} run steadings locate {landmark}")
            began[name] = time.time()
        while len(answers) < len(began):
            data = rcon.run("data get storage steadings:locate")
            for name in began:
                entry = re.search(offline_id(name) + r": \{([^}]*)\}", data)
                if name not in answers and entry and "pending" not in entry.group(1):
                    found = "found: 1b" in entry.group(1)
                    answers[name] = (time.time() - began[name], found)
            if time.time() - min(began.values()) > 600:
                sys.exit("A search took more than 10 minutes")
            time.sleep(0.25)
        # A short search says little about the rate, so it is counted over at least this long.
        time.sleep(max(0, IDLE_SECONDS - (time.time() - since[1])))
        result["searching"] = rate(rcon, since)
        result["warnings"] = log.read_text(errors="replace").count("Can't keep up") - warnings
        result["answers"] = answers
        return result
    finally:
        rcon.run("stop")
        server.wait(timeout=600)
        time.sleep(3)
        stop_clients(clients)
        time.sleep(3)


def main():
    """Runs the rounds and prints the median and range of each scenario and limit."""
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rounds", type=int, default=3)
    rounds = parser.parse_args().rounds
    base.FOLDER = FOLDER
    base.SERVER = FOLDER / "server"
    results = {}
    for number in range(rounds):
        for label, radius, searches in SCENARIOS:
            # The limits swap places each round, so neither always goes first.
            for limit in LIMITS if number % 2 == 0 else LIMITS[::-1]:
                result = scenario(radius, limit, searches)
                results.setdefault((label, limit), []).append(result)
                print(f"round {number + 1} | {label} | {limit} ms | {result}", flush=True)
    print("\n| Scenario | Limit ms | Ticks a second, median (range) | Warnings | Seconds, median |")
    print("| --- | --- | --- | --- | --- |")
    for (label, limit), runs in sorted(results.items()):
        rates = [run["searching"] for run in runs]
        seconds = ", ".join(
            f"{name} {statistics.median(run['answers'][name][0] for run in runs):.1f}"
            for name in runs[0]["answers"]
        )
        print(
            f"| {label} | {limit} | {statistics.median(rates):.1f} "
            f"({min(rates):.1f} to {max(rates):.1f}) | {sum(run['warnings'] for run in runs)} "
            f"| {seconds} |"
        )


if __name__ == "__main__":
    main()
