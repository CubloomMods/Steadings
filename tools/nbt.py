"""A minimal writer for Minecraft's NBT (big endian, gzip), enough for a structure template. Output is byte-for-byte reproducible."""
import gzip
import struct

END, BYTE, INT, STRING, LIST, COMPOUND = 0, 1, 3, 8, 9, 10


class Int(int):
    """An NBT int."""


class Byte(int):
    """An NBT byte."""


class List(list):
    """An NBT list; `kind` is the tag type of its items (needed when it is empty)."""
    def __init__(self, kind, items=()):
        super().__init__(items)
        self.kind = kind


def _string(value):
    raw = value.encode('utf-8')
    return struct.pack('>H', len(raw)) + raw


def _kind(value):
    if isinstance(value, bool):
        raise TypeError('use Byte(1) for a boolean')
    return {Byte: BYTE, Int: INT, str: STRING, List: LIST, dict: COMPOUND}[type(value)]


def _payload(value):
    if isinstance(value, Byte):
        return struct.pack('>b', value)
    if isinstance(value, Int):
        return struct.pack('>i', value)
    if isinstance(value, str):
        return _string(value)
    if isinstance(value, List):
        return struct.pack('>bi', value.kind, len(value)) + b''.join(_payload(v) for v in value)
    if isinstance(value, dict):
        return b''.join(bytes([_kind(v)]) + _string(k) + _payload(v) for k, v in value.items()) + b'\x00'
    raise TypeError(type(value))


def dumps(root):
    """The gzip-compressed bytes of a named root compound (its name is empty, as a structure template's is)."""
    raw = bytes([COMPOUND]) + _string('') + _payload(root)
    return gzip.compress(raw, mtime=0)


def loads(data):
    """Read bytes written by `dumps` back into dicts, lists and ints (tests use it to check the template)."""
    raw = gzip.decompress(data)
    pos = [0]

    def take(fmt):
        size = struct.calcsize(fmt)
        value = struct.unpack_from(fmt, raw, pos[0])[0]
        pos[0] += size
        return value

    def string():
        n = take('>H')
        s = raw[pos[0]:pos[0] + n].decode('utf-8')
        pos[0] += n
        return s

    def payload(kind):
        if kind == BYTE:
            return take('>b')
        if kind == INT:
            return take('>i')
        if kind == STRING:
            return string()
        if kind == LIST:
            item, n = take('>b'), take('>i')
            return [payload(item) for _ in range(n)]
        if kind == COMPOUND:
            out = {}
            while True:
                k = take('>b')
                if k == END:
                    return out
                name = string()
                out[name] = payload(k)
        raise ValueError(kind)

    assert take('>b') == COMPOUND
    string()
    return payload(COMPOUND)
