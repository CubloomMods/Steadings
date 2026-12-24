"""Format and check what is being committed. Installed by install.py; the language adapter sits beside it."""
import json
import os
import pathlib
import subprocess
import sys

HERE = pathlib.Path(__file__).resolve().parent


def git(root, *args):
    out = subprocess.run(["git", "-C", str(root), *args], capture_output=True, check=True).stdout
    return out.decode("utf-8", "surrogateescape")


def names(root, *args):
    return [n for n in git(root, "diff", "--name-only", "-z", *args).split("\0") if n]


def run(root, command, files):
    gradlew = str(root / ("gradlew.bat" if os.name == "nt" else "gradlew"))
    joined = ",".join(str(root / f) for f in files)
    return subprocess.run([a.replace("{gradlew}", gradlew).replace("{files}", joined) for a in command], cwd=root).returncode


def stop(message):
    print(f"pre-commit: {message}", file=sys.stderr)
    return 1


def main(root=None, adapter=None):
    root = pathlib.Path(root or git(".", "rev-parse", "--show-toplevel").strip())
    adapter = adapter or json.loads((HERE / "adapter.json").read_text(encoding="utf-8"))
    staged = [f for f in names(root, "--cached", "--diff-filter=ACMR") if f.endswith(adapter["suffix"])]
    if not staged:
        return 0
    partial = sorted(set(staged) & set(names(root)))
    if partial:
        return stop("these files have changes that are not staged. Stage or stash them, then commit again:\n  "
                    + "\n  ".join(partial))
    if run(root, adapter["format"], staged):
        return stop("formatting failed, see above.")
    git(root, "add", "--", *staged)
    if run(root, adapter["check"], staged):
        return stop("the code check failed, see above.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
