"""Format and check what is being committed. Installed by install.py; the language adapter sits beside it."""
import json
import os
import pathlib
import subprocess
import sys

HERE = pathlib.Path(__file__).resolve().parent
# Windows refuses command lines of about 8000 characters through a .bat file.
LIMIT = 6000


def git(root, *args):
    out = subprocess.run(["git", "-C", str(root), *args], capture_output=True, check=True).stdout
    return out.decode("utf-8", "surrogateescape")


def names(root, *args):
    return [n for n in git(root, "diff", "--name-only", "-z", *args).split("\0") if n]


def batches(paths):
    """Join paths with commas into pieces that fit on a command line."""
    joined = ""
    for path in paths:
        if joined and len(joined) + len(path) + 1 > LIMIT:
            yield joined
            joined = ""
        joined += ("," if joined else "") + path
    yield joined


def run(root, command, files):
    """Run a command, once for each batch of files when it takes them. Stops at the first failure."""
    gradlew = str(root / ("gradlew.bat" if os.name == "nt" else "gradlew"))
    takes_files = any("{files}" in a for a in command)
    for joined in batches([str(root / f) for f in files]) if takes_files else [""]:
        code = subprocess.run([a.replace("{gradlew}", gradlew).replace("{files}", joined) for a in command], cwd=root).returncode
        if code:
            return code
    return 0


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
