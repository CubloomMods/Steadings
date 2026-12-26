"""Format and check what is being committed. Installed by install.py; the language adapter sits beside it.

  pre_commit.py          format and check the staged files (the Git hook)
  pre_commit.py --all    check every tracked file and change nothing (for CI)
"""
# A project's mypy settings may reach this copy, and it is not the project's code.
# mypy: ignore-errors
import configparser
import json
import os
import pathlib
import subprocess
import sys
import tomllib

HERE = pathlib.Path(__file__).resolve().parent
# Windows refuses command lines of about 8000 characters through a .bat file.
LIMIT = 6000


def git(root, *args):
    out = subprocess.run(["git", "-C", str(root), *args], capture_output=True, check=True).stdout
    return out.decode("utf-8", "surrogateescape")


def names(root, *args):
    return [n for n in git(root, "diff", "--name-only", "-z", *args).split("\0") if n]


def batches(paths):
    """Split paths into groups that fit on a command line."""
    group, size = [], 0
    for path in paths:
        if group and size + len(path) + 1 > LIMIT:
            yield group
            group, size = [], 0
        group.append(path)
        size += len(path) + 1
    yield group


def project_python(root):
    """The interpreter of the project's own virtual environment, else the one running the hook."""
    own = root / ".venv" / ("Scripts/python.exe" if os.name == "nt" else "bin/python")
    return str(own) if own.is_file() else sys.executable


def has_mypy_target(root):
    """Whether the project's mypy settings already name what to check."""
    keys = {"files", "modules", "packages"}
    for name in ("mypy.ini", ".mypy.ini", "pyproject.toml", "setup.cfg"):
        path = root / name
        if not path.is_file():
            continue
        if name == "pyproject.toml":
            settings = tomllib.loads(path.read_text(encoding="utf-8")).get("tool", {}).get("mypy")
        else:
            parser = configparser.ConfigParser(interpolation=None)
            parser.read(path, encoding="utf-8")
            settings = parser["mypy"] if parser.has_section("mypy") else None
        if settings is not None:
            return bool(keys & set(settings))
    return False


def arguments(root, command, group):
    """Fill in a command. `{files}` is one comma joined argument and `{files...}` is one argument for each file.

    `{mypy_target}` is the whole project when its mypy settings name no target, and nothing otherwise.
    """
    gradlew = str(root / ("gradlew.bat" if os.name == "nt" else "gradlew"))
    filled = []
    for part in command:
        if part == "{files...}":
            filled += group
        elif part == "{mypy_target}":
            filled += [] if has_mypy_target(root) else ["."]
            # The Java hook beside this one is not the project's code, whatever the target.
            if (root / "gradle" / "standards").is_dir():
                filled += ["--exclude", "gradle/standards/"]
        else:
            part = part.replace("{gradlew}", gradlew).replace("{python}", project_python(root))
            filled.append(part.replace("{files}", ",".join(group)))
    return filled


def run(root, commands, files):
    """Run one command or a list of them, once for each batch of files when it takes them. Stops at the first failure."""
    if commands and isinstance(commands[0], str):
        commands = [commands]
    for command in commands:
        takes_files = any("{files" in part for part in command)
        for group in batches([str(root / f) for f in files]) if takes_files else [[]]:
            code = subprocess.run(arguments(root, command, group), cwd=root).returncode
            if code:
                return code
    return 0


def stop(message):
    print(f"pre-commit: {message}", file=sys.stderr)
    return 1


def wanted(adapter, paths):
    """The paths this adapter looks after."""
    excluded = tuple(adapter.get("exclude", []))
    return [f for f in paths if f.endswith(adapter["suffix"]) and not f.startswith(excluded)]


def check_all(root, adapter):
    """Check every tracked file without rewriting any."""
    tracked = wanted(adapter, [n for n in git(root, "ls-files", "-z").split("\0") if n])
    if not tracked:
        return 0
    if run(root, adapter["verify"], tracked):
        return stop("some files are not formatted, see above.")
    if run(root, adapter["check"], tracked):
        return stop("the code check failed, see above.")
    return 0


def main(root=None, adapter=None, everything=False):
    root = pathlib.Path(root or git(".", "rev-parse", "--show-toplevel").strip())
    adapter = adapter or json.loads((HERE / "adapter.json").read_text(encoding="utf-8"))
    if everything:
        return check_all(root, adapter)
    staged = wanted(adapter, names(root, "--cached", "--diff-filter=ACMR"))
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
    sys.exit(main(everything="--all" in sys.argv[1:]))
