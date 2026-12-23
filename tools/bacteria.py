"""Arte das peças próprias dos dragões de bactéria (partícula, ícone da Infecção, algemas) e fantasma (ossos, ectoplasma,
ícone da Assombração) e dos fungos do dragão de veneno.

O resto do dragão de bactéria sai da recoloração do dragão de fogo (tools/extras.py).

Chamado por gerar_texturas.py; sozinho, `python tools/bacteria.py` regrava só as texturas daqui.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import Degrade, clamp, nova  # noqa: E402

CONTORNO = (74, 12, 44)
CARNE = Degrade([(0.0, (255, 230, 240)), (0.3, (255, 138, 188)), (0.65, (224, 64, 138)), (1.0, (132, 24, 80))])


def _bolha(img, cx, cy, rx, ry, ang=0.0, branco=True):
    """Elipse com luz de cima-esquerda. Branca (o jogo tinge) ou já em carne viva (ícone)."""
    c, s = math.cos(ang), math.sin(ang)
    for y in range(img.h):
        for x in range(img.w):
            px, py = x + 0.5 - cx, y + 0.5 - cy
            u, v = (px * c + py * s) / rx, (-px * s + py * c) / ry
            d = u * u + v * v
            if d <= 1.0:
                k = clamp(0.45 + (u * 0.4 + v * 0.6) * 0.5 + d * 0.25)
                if branco:
                    val = int(255 - 90 * k)
                    a = int(255 * clamp(1.25 - d))
                    img.set(x, y, [val, val, val, max(a, img.get(x, y)[3])])
                else:
                    img.set(x, y, list(CARNE(k)) + [255])


def bacteria_particula(q):
    """Quatro formas (8x8, brancas): coco, diplococo, bacilo e cacho. O jogo tinge de rosa."""
    img = nova(8, 8)
    if q == 0:
        _bolha(img, 4.0, 4.0, 2.6, 2.6)
    elif q == 1:
        _bolha(img, 2.9, 3.4, 1.9, 1.9)
        _bolha(img, 5.1, 4.6, 1.9, 1.9)
    elif q == 2:
        _bolha(img, 4.0, 4.0, 3.4, 1.5, ang=0.6)
    else:
        for cx, cy in ((2.6, 2.8), (5.3, 2.9), (4.0, 5.2), (2.4, 5.5), (5.7, 5.4)):
            _bolha(img, cx, cy, 1.45, 1.45)
    return img


def icone_infeccao():
    """Ícone da Infecção (18x18): um cacho de bactérias em carne viva com um bacilo na frente."""
    img = nova(18, 18)
    for cx, cy, r in ((6.0, 6.0, 3.0), (11.0, 5.0, 2.6), (12.5, 10.0, 2.8), (7.0, 11.5, 2.6), (9.4, 8.2, 2.4)):
        _bolha(img, cx, cy, r, r, branco=False)
    _bolha(img, 9.0, 13.2, 5.2, 2.0, ang=-0.35, branco=False)
    pintados = {(x, y) for y in range(18) for x in range(18) if img.get(x, y)[3] > 0}
    for (x, y) in pintados:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in pintados and 0 <= q[0] < 18 and 0 <= q[1] < 18:
                img.set(q[0], q[1], list(CONTORNO) + [255])
    # brilhos
    for (x, y) in ((5, 4), (10, 3), (11, 8), (6, 10)):
        img.set(x, y, [255, 220, 232, 255])
    return img


def _hex(h):
    return arte.rgb(int(h[1:], 16))


def _bloco(img, x0, y0, w, h, cores, semente, salpico=None, chance=0.0, furos=0.0):
    """Retângulo com o pontilhado dos blocos do jogo: cada pixel sorteia um tom de {@code cores} (do escuro ao claro),
    puxado pelo ruído; {@code salpico} pinta pixels soltos; {@code furos} deixa pixels transparentes."""
    ruido = arte.Ruido(semente)
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            if furos and ruido.aleat(x * 3 + 1, y * 5 + 2) < furos:
                img.set(x, y, [0, 0, 0, 0])
                continue
            k = clamp(0.55 * ruido.valor(x * 0.7, y * 0.7) + 0.45 * ruido.aleat(x, y))
            cor = cores[min(len(cores) - 1, int(k * len(cores)))]
            if salpico and ruido.aleat(x + 91, y + 37) < chance:
                cor = salpico
            img.set(x, y, list(cor) + [255])


def fungos():
    """Atlas 32x32 dos fungos do dragão de veneno (ver MorphParts: RED_CAP, BROWN_CAP, STEM, MOSS, MOSS_HANGING, GILLS_LIT)."""
    img = nova(32, 32)
    verm = [_hex(c) for c in ('#8E1A1A', '#A41D1D', '#C62B2B', '#D9403A')]
    marrom = [_hex(c) for c in ('#6A4E39', '#7A5A42', '#8C6A4F', '#A07E60')]
    branco = _hex('#E8E1D5')
    _bloco(img, 0, 0, 8, 8, verm, 11, branco, 0.12)
    _bloco(img, 8, 0, 8, 8, verm, 12, branco, 0.22)
    _bloco(img, 16, 0, 8, 8, marrom, 13)
    _bloco(img, 24, 0, 8, 8, marrom[1:], 14, _hex('#B89474'), 0.08)
    _bloco(img, 0, 8, 4, 8, [_hex(c) for c in ('#B8AC96', '#C7BBA4', '#D6CBB7', '#E3DACA')], 15)
    musgo = [_hex(c) for c in ('#3F5A1D', '#4F6D24', '#5E7C2C', '#6F8F33', '#89A93F')]
    _bloco(img, 4, 8, 8, 8, musgo[1:], 16)
    _bloco(img, 12, 8, 8, 8, musgo[:4], 17)
    # musgo pendente: fiapos verticais, com falhas (o recorte deixa ver através)
    _bloco(img, 20, 8, 4, 12, musgo, 18, furos=0.28)
    # lamelas acesas: raios verde-limão do centro para fora
    for y in range(8, 16):
        for x in range(24, 28):
            raio = (x - 24) % 2 == 0
            img.set(x, y, list(_hex('#C8FF5A') if raio else _hex('#7FD12A')) + [255])
    return img


def _faixa(img, x0, y0, w, h, ponta, base, semente, veio=None):
    """Degradê vertical (ponta em cima, base embaixo) com um pontilhado leve; {@code veio} risca a coluna do meio."""
    ruido = arte.Ruido(semente)
    for y in range(h):
        for x in range(w):
            k = clamp((y + 0.5) / h + (ruido.aleat(x0 + x, y0 + y) - 0.5) * 0.16)
            cor = arte.lerp_cor(ponta, base, k)
            if veio and x % 4 == 1:
                cor = arte.lerp_cor(cor, veio, 0.45)
            img.set(x0 + x, y0 + y, list(cor) + [255])


def algemas():
    """Atlas 32x32 das algemas e dos enfeites do dragão de bactéria (ver MorphParts: IRON, LINK, LOCK, PUSTULE, PETAL...)."""
    img = nova(32, 32)
    metal = [_hex(c) for c in ('#B9788F', '#CC8CA2', '#DFA3B6', '#EEBCCB')]
    _bloco(img, 0, 0, 8, 8, metal, 21, _hex('#FFE6EE'), 0.08)
    for (x, y) in ((1, 1), (6, 1), (1, 6), (6, 6)):
        img.set(x, y, list(_hex('#8E4F68')) + [255])
    _bloco(img, 8, 0, 8, 8, [_hex(c) for c in ('#DFA3B6', '#F0BECD', '#FAD6E0', '#FFF0F5')], 22)
    _bloco(img, 16, 0, 4, 8, [_hex(c) for c in ('#A9667F', '#C2829A', '#D99DB2', '#F0BECD')], 23)
    _bloco(img, 20, 0, 4, 8, [_hex(c) for c in ('#7C3D56', '#97526D', '#B26A86', '#CC8CA2')], 24)
    # coração esmaltado, com um brilho no canto
    _bloco(img, 24, 0, 8, 8, [_hex(c) for c in ('#E0287C', '#EE3A8C', '#FF4F9E', '#FF6BB0')], 25)
    for (x, y) in ((25, 1), (26, 1), (25, 2)):
        img.set(x, y, [255, 226, 240, 255])
    # pérola: miolo quase branco, borda rosa
    for y in range(8, 16):
        for x in range(0, 8):
            d = math.hypot(x + 0.5 - 3.4, y + 0.5 - 11.4) / 4.4
            cor = arte.lerp_cor(_hex('#FFF6FA'), _hex('#FF8FC0'), clamp(d * 1.05))
            img.set(x, y, list(cor) + [255])
    img.set(2, 10, [255, 255, 255, 255])
    _bloco(img, 8, 8, 8, 8, [_hex(c) for c in ('#D9608F', '#E878A4', '#F391B7', '#FAAFCB')], 26)
    _bloco(img, 16, 8, 4, 8, [_hex(c) for c in ('#3A0F28', '#4C1535', '#5E1C42')], 27)
    # pétala: rosa-choque na base, pastel na ponta, com nervuras
    _faixa(img, 0, 16, 8, 8, _hex('#FFF1F6'), _hex('#FFB3D0'), 28, _hex('#FF9CC4'))
    _faixa(img, 0, 24, 8, 8, _hex('#FFB3D0'), _hex('#D9387F'), 29, _hex('#C42A70'))
    # véu
    _faixa(img, 8, 16, 8, 8, _hex('#FFF7FA'), _hex('#FFD9E7'), 30)
    _faixa(img, 8, 24, 8, 8, _hex('#FFB3D0'), _hex('#E45C97'), 31, _hex('#F28AB6'))
    return img


def ossos_fantasma():
    """Atlas 32x32 de dentro do dragão fantasma (ver MorphParts: BONE_PALE, BONE_DARK, SOUL, SOUL_FLAME)."""
    img = nova(32, 32)
    _bloco(img, 0, 0, 8, 8, [_hex(c) for c in ('#B8D6E8', '#CFE8F4', '#E2F5FB', '#F4FDFF')], 41)
    _bloco(img, 8, 0, 8, 8, [_hex(c) for c in ('#6F93B4', '#86AAC8', '#9DC0DA', '#B4D4E8')], 42)
    ruido = arte.Ruido(43)
    chama = Degrade([(0.0, _hex('#F4FFF6')), (0.35, _hex('#8CFFE6')), (0.7, _hex('#2FD8E8')), (1.0, _hex('#2C7BE0'))])
    for y in range(16):
        for x in range(16, 32):
            d = math.hypot(x + 0.5 - 24, y + 0.5 - 8) / 8.6
            img.set(x, y, list(chama(clamp(d + (ruido.valor(x * 0.5, y * 0.5) - 0.5) * 0.5))) + [255])
    for y in range(16):
        for x in range(8):
            k = clamp(1.0 - (y + 0.5) / 16 + (ruido.aleat(x, y + 50) - 0.5) * 0.25)
            img.set(x, 8 + y, list(chama(k)) + [255])
    return img


def ectoplasma():
    """Casca do tiro de ectoplasma (16x16, clara: o jogo tinge): névoa em espiral com a borda acesa."""
    img = nova(16, 16)
    ruido = arte.Ruido(51)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = math.hypot(dx, dy)
            giro = math.sin(math.atan2(dy, dx) * 2 + d * 0.9)
            k = clamp(0.55 + 0.3 * giro + (ruido.valor(x * 0.6, y * 0.6) - 0.5) * 0.7)
            borda = 1.0 if max(abs(dx), abs(dy)) > 7 else 0.0
            v = int(150 + 105 * max(k, borda))
            img.set(x, y, [v, v, v, int(255 * clamp(0.35 + 0.5 * k + borda * 0.4))])
    return img


def icone_assombracao():
    """Ícone da Assombração (18x18): um fantasminha com a barra rasgada."""
    img = nova(18, 18)
    corpo = Degrade([(0.0, _hex('#E8FFFA')), (0.5, _hex('#8CF0E2')), (1.0, _hex('#4FA8E8'))])
    for y in range(3, 16):
        for x in range(4, 14):
            topo = y >= 6 or (x + 0.5 - 9) ** 2 + (y + 0.5 - 7.5) ** 2 <= 22
            barra = y < 13 or (y < 15 and (x + y) % 4 not in (1, 2)) or x % 4 == 0
            if topo and barra:
                img.set(x, y, list(corpo(clamp((y - 3) / 12 + (0.12 if x > 11 else 0)))) + [255])
    pintados = {(x, y) for y in range(18) for x in range(18) if img.get(x, y)[3] > 0}
    for (x, y) in pintados:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in pintados and 0 <= q[0] < 18 and 0 <= q[1] < 18:
                img.set(q[0], q[1], [30, 34, 92, 255])
    for (x, y) in ((6, 7), (7, 7), (6, 8), (7, 8), (10, 7), (11, 7), (10, 8), (11, 8), (8, 11), (9, 11), (8, 10), (9, 10)):
        img.set(x, y, [44, 26, 110, 255])
    return img


def gerar_todos(gravar):
    for q in range(4):
        gravar(bacteria_particula(q), 'particle/corruption_%d' % q)
    gravar(icone_infeccao(), 'mob_effect/infection')
    gravar(algemas(), 'models/bacteriadragon/shackles')
    gravar(ossos_fantasma(), 'models/ghostdragon/bones')
    gravar(ectoplasma(), 'models/ghostdragon/ectoplasm')
    gravar(icone_assombracao(), 'mob_effect/haunting')
    gravar(fungos(), 'models/poisondragon/fungus')


if __name__ == '__main__':
    gerar_todos(lambda img, rel: arte.salvar(arte.quantizar(img), rel))
    print('%d texturas' % len(arte.GERADOS))
