"""Leitura e escrita de PNG RGBA em Python puro (sem PIL).

Usado pelos scripts de geração de texturas: lê as texturas do Ice and Fire direto do jar (libs/iceandfire-*.jar)
e grava as texturas recoloridas do mod.
"""
import struct
import zlib


class Image:
    """Imagem RGBA simples: pixels é uma lista de [r, g, b, a] (0..255), linha a linha."""

    def __init__(self, w, h, pixels=None):
        self.w = w
        self.h = h
        self.px = pixels if pixels is not None else [[0, 0, 0, 0] for _ in range(w * h)]

    def get(self, x, y):
        return self.px[y * self.w + x]

    def set(self, x, y, rgba):
        self.px[y * self.w + x] = list(rgba)

    def copy(self):
        return Image(self.w, self.h, [list(p) for p in self.px])


def _paeth(a, b, c):
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    return b if pb <= pc else c


def read_png(data):
    """Decodifica bytes de PNG (8 bits; tipos de cor 0, 2, 3, 4, 6) para Image RGBA."""
    if data[:8] != b'\x89PNG\r\n\x1a\n':
        raise ValueError('não é PNG')
    pos = 8
    idat = b''
    palette = None
    trns = None
    w = h = depth = ctype = interlace = 0
    while pos < len(data):
        length, = struct.unpack('>I', data[pos:pos + 4])
        kind = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if kind == b'IHDR':
            w, h, depth, ctype, _, _, interlace = struct.unpack('>IIBBBBB', body)
        elif kind == b'PLTE':
            palette = [tuple(body[i:i + 3]) for i in range(0, len(body), 3)]
        elif kind == b'tRNS':
            trns = body
        elif kind == b'IDAT':
            idat += body
        elif kind == b'IEND':
            break
    if depth != 8 or interlace:
        raise ValueError('PNG não suportado (depth=%d interlace=%d)' % (depth, interlace))
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = w * channels
    raw = zlib.decompress(idat)
    rows = []
    prev = bytearray(stride)
    i = 0
    for _ in range(h):
        f = raw[i]
        line = bytearray(raw[i + 1:i + 1 + stride])
        i += 1 + stride
        for x in range(stride):
            a = line[x - channels] if x >= channels else 0
            b = prev[x]
            c = prev[x - channels] if x >= channels else 0
            if f == 1:
                line[x] = (line[x] + a) & 255
            elif f == 2:
                line[x] = (line[x] + b) & 255
            elif f == 3:
                line[x] = (line[x] + ((a + b) >> 1)) & 255
            elif f == 4:
                line[x] = (line[x] + _paeth(a, b, c)) & 255
        rows.append(line)
        prev = line
    px = []
    for line in rows:
        for x in range(w):
            if ctype == 6:
                px.append(list(line[x * 4:x * 4 + 4]))
            elif ctype == 2:
                r, g, b = line[x * 3:x * 3 + 3]
                px.append([r, g, b, 255])
            elif ctype == 0:
                v = line[x]
                px.append([v, v, v, 255])
            elif ctype == 4:
                v, a = line[x * 2:x * 2 + 2]
                px.append([v, v, v, a])
            else:
                idx = line[x]
                r, g, b = palette[idx]
                a = trns[idx] if trns is not None and idx < len(trns) else 255
                px.append([r, g, b, a])
    return Image(w, h, px)


def write_png(img, path=None):
    """Codifica Image RGBA em PNG (filtro 0). Se path for dado, grava o arquivo; sempre devolve os bytes."""
    raw = bytearray()
    for y in range(img.h):
        raw.append(0)
        for x in range(img.w):
            r, g, b, a = img.px[y * img.w + x]
            raw.extend((max(0, min(255, int(r))), max(0, min(255, int(g))), max(0, min(255, int(b))),
                        max(0, min(255, int(a)))))

    def chunk(kind, body):
        return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body) & 0xffffffff)

    out = b'\x89PNG\r\n\x1a\n'
    out += chunk(b'IHDR', struct.pack('>IIBBBBB', img.w, img.h, 8, 6, 0, 0, 0))
    out += chunk(b'IDAT', zlib.compress(bytes(raw), 9))
    out += chunk(b'IEND', b'')
    if path:
        import os
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'wb') as f:
            f.write(out)
    return out


def read_from_jar(jar_path, entry):
    import zipfile
    with zipfile.ZipFile(jar_path) as z:
        return read_png(z.read(entry))
