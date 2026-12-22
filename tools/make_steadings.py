"""Writes the structure data into src/main/resources/data/steadings/ (see hall.py). Run from anywhere: python tools/make_steadings.py"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import hall
import nbt

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / 'src' / 'main' / 'resources' / 'data' / hall.NAMESPACE


def files():
    """{path relative to OUT: bytes}"""
    out = {'structure/training_hall/hall.nbt': nbt.dumps(hall.template())}
    for path, content in hall.world_generation().items():
        out[path] = (json.dumps(content, indent=1) + '\n').encode('utf-8')
    return out


def main():
    for path, data in files().items():
        target = OUT / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(data)
    print('structure data written to %s' % OUT)


if __name__ == '__main__':
    main()
