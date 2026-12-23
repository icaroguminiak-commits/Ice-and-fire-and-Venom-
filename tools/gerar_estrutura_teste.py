"""Gera as estruturas dos GameTests (src/gametest/resources/data/poisondragons/structures/).

    python tools/gerar_estrutura_teste.py

arena.nbt: 16 x 12 x 16, chão de pedra lisa em y=0 e ar no resto (o GameTest limpa o volume antes de montar).
"""
import gzip
import os
import struct

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
OUT = os.path.join(ROOT, 'src', 'gametest', 'resources', 'data', 'poisondragons', 'structures')

TAG_END, TAG_INT, TAG_STRING, TAG_LIST, TAG_COMPOUND = 0, 3, 8, 9, 10


def s(name):
    b = name.encode('utf-8')
    return struct.pack('>H', len(b)) + b


def named(tag, name, payload):
    return bytes([tag]) + s(name) + payload


def p_int(v):
    return struct.pack('>i', v)


def p_list(tag, items):
    return bytes([tag]) + struct.pack('>i', len(items)) + b''.join(items)


def p_compound(fields):
    return b''.join(fields) + bytes([TAG_END])


def structure(size, palette, blocks):
    pal = [p_compound([named(TAG_STRING, 'Name', s(name))]) for name in palette]
    blk = [p_compound([named(TAG_LIST, 'pos', p_list(TAG_INT, [p_int(c) for c in pos])),
                       named(TAG_INT, 'state', p_int(state))]) for pos, state in blocks]
    root = p_compound([
        named(TAG_INT, 'DataVersion', p_int(3465)),
        named(TAG_LIST, 'size', p_list(TAG_INT, [p_int(c) for c in size])),
        named(TAG_LIST, 'palette', p_list(TAG_COMPOUND, pal)),
        named(TAG_LIST, 'blocks', p_list(TAG_COMPOUND, blk)),
        named(TAG_LIST, 'entities', p_list(TAG_END, [])),
    ])
    return named(TAG_COMPOUND, '', root)


def main():
    os.makedirs(OUT, exist_ok=True)
    w, h, d = 16, 12, 16
    blocks = [((x, 0, z), 0) for x in range(w) for z in range(d)]
    data = structure((w, h, d), ['minecraft:smooth_stone'], blocks)
    with gzip.open(os.path.join(OUT, 'arena.nbt'), 'wb') as f:
        f.write(data)
    print('arena.nbt', w, h, d)


if __name__ == '__main__':
    main()
