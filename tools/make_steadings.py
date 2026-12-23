"""Writes the example template into src/main/resources/examples/ (see hall.py). Run from anywhere: python tools/make_steadings.py"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import hall
import nbt

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / 'src' / 'main' / 'resources' / 'examples'


def files():
    """{path relative to OUT: bytes}"""
    return {'training_hall.nbt': nbt.dumps(hall.template())}


def main():
    for path, data in files().items():
        target = OUT / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)
    print('example template written to %s' % OUT)


if __name__ == '__main__':
    main()
