"""Arte das peças próprias do dragão dos ventos: o atlas da pelagem, das fitas, das penas e do aço (ver WindParts) e o ícone do
Vendaval. O resto dele sai da recoloração do dragão de raio (tools/extras.py).

Chamado por gerar_texturas.py; sozinho, `python tools/vento.py` regrava só as texturas daqui.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import Degrade, clamp, nova  # noqa: E402


def _hex(h):
    return arte.rgb(int(h[1:], 16))


def _fios(img, x0, y0, w, h, deg, semente, colunas):
    """Pelos na vertical: a ponta clara em cima e a base na sombra; cada coluna da peça tem os seus fios."""
    rn = arte.Ruido(semente)
    for x in range(w):
        lado = [0.0, 0.07, -0.10, 0.03][(x // colunas) % 4]
        fio = (rn.aleat(x0 + x, 3) - 0.5) * 0.24
        for y in range(h):
            k = 1.0 - (y + 0.5) / h
            v = 0.24 + 0.74 * k ** 0.62 + fio * (1 - k * 0.5) + lado + (rn.aleat(x0 + x, y0 + y) - 0.5) * 0.09
            img.set(x0 + x, y0 + y, list(deg(clamp(v))) + [255])


def _aco(img, x0, y0, w, h, deg, semente):
    """Aço escovado: riscos horizontais, com as bordas marcadas."""
    rn = arte.Ruido(semente)
    for y in range(h):
        linha = rn.aleat(y0 + y, 11)
        for x in range(w):
            v = 0.34 + 0.38 * linha + 0.2 * rn.aleat((x0 + x) // 3, y0 + y)
            if y == 0:
                v = 0.98
            elif y == h - 1:
                v = 0.12
            img.set(x0 + x, y0 + y, list(deg(clamp(v))) + [255])


PELO = Degrade([(0.0, _hex('#7E8C9B')), (0.3, _hex('#B3BECA')), (0.6, _hex('#E2E6E9')), (0.85, _hex('#F6F4EF')), (1.0, _hex('#FFFFFF'))])
INOX = Degrade([(0.0, _hex('#4A535C')), (0.35, _hex('#8B96A1')), (0.7, _hex('#C6CED5')), (1.0, _hex('#FBFDFF'))])


def atlas():
    """32x32: TUFT (0,0), pelo cinza (8,0), RIBBON (16,0, 32 de altura), STEEL e STEEL_DARK (24,0), FEATHER (0,16), CORE (24,16)."""
    img = nova(32, 32)
    _fios(img, 0, 0, 8, 16, PELO, 301, 2)
    _fios(img, 8, 0, 8, 16, INOX, 302, 2)
    _fios(img, 16, 0, 8, 32, PELO, 303, 2)
    _aco(img, 24, 0, 8, 8, INOX, 304)
    _aco(img, 24, 8, 8, 8, Degrade([(0.0, _hex('#23292F')), (0.5, _hex('#4F5963')), (1.0, _hex('#8995A0'))]), 305)
    # penas: raque clara no meio, barbas inclinadas e a ponta esfumada
    rn = arte.Ruido(306)
    for x in range(16):
        c = x % 4
        for y in range(16):
            k = 1.0 - y / 15.0
            v = 0.42 + 0.42 * k + (0.18 if c in (1, 2) else -0.06) + (0.09 if (y + (c if c < 2 else 3 - c)) % 3 == 0 else -0.03)
            v += (rn.aleat(x, y) - 0.5) * 0.08
            img.set(x, 16 + y, list(PELO(clamp(v))) + [255])
    # o miolo da turbina: anéis de ar azulado
    luz = Degrade([(0.0, _hex('#123A5A')), (0.45, _hex('#2F9BDC')), (0.8, _hex('#9FE4FF')), (1.0, _hex('#FFFFFF'))])
    for y in range(8):
        for x in range(8):
            img.set(24 + x, 16 + y, list(luz(clamp(0.5 + 0.5 * math.sin((y + x * 0.5) * math.pi / 2)))) + [255])
            img.set(24 + x, 24 + y, list(PELO(clamp(0.7 + 0.3 * rn.aleat(x, y + 40)))) + [255])
    return img


def icone_vendaval():
    """Ícone 18x18: três rajadas que se enrolam na ponta."""
    img = nova(18, 18)
    deg = Degrade([(0.0, _hex('#8FA3B5')), (0.5, _hex('#D6E2EA')), (1.0, _hex('#FFFFFF'))])

    def risco(px, py, k):
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            x, y = int(px + dx), int(py + dy)
            if 0 <= x < 18 and 0 <= y < 18:
                img.set(x, y, list(deg(clamp(k - 0.25 * (dy > 0)))) + [255])
    for y0, x0, x1, r, s in ((6.5, 2.0, 10.5, 2.4, -1), (10.0, 1.0, 12.5, 2.5, 1), (13.0, 3.5, 7.5, 1.8, 1)):
        for i in range(60):
            t = i / 59.0
            if t < 0.6:
                risco(x0 + (x1 - x0) * t / 0.6, y0, 0.35 + t * 0.6)
            else:
                ang = -s * math.pi / 2 + s * (t - 0.6) / 0.4 * math.pi * 1.45
                risco(x1 + r * math.cos(ang), y0 + s * r + r * math.sin(ang), 0.75 + 0.25 * math.sin(ang))
    return img


def gerar_todos(gravar):
    gravar(atlas(), 'models/winddragon/coat')
    gravar(icone_vendaval(), 'mob_effect/windswept')


if __name__ == '__main__':
    gerar_todos(lambda img, rel: arte.salvar(img, rel))
    print('%d texturas' % len(arte.GERADOS))
