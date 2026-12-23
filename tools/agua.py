"""Arte própria do dragão de água que não sai da recoloração do dragão de gelo (tools/extras.py).

Chamado por gerar_texturas.py; sozinho, `python tools/agua.py` regrava só as texturas daqui.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import Degrade, clamp, nova  # noqa: E402

CONTORNO = (10, 34, 52)
AGUA = Degrade([(0.0, (228, 250, 255)), (0.25, (120, 214, 240)), (0.6, (40, 150, 210)), (1.0, (14, 70, 140))])


def _gota(img, cx, cy, r):
    """Gota com a ponta para cima: círculo embaixo e cone até a ponta, luz de cima-esquerda."""
    topo = cy - r * 2.1
    for y in range(img.h):
        for x in range(img.w):
            px, py = x + 0.5, y + 0.5
            dentro = math.hypot(px - cx, py - cy) <= r
            if not dentro and topo <= py <= cy:
                dentro = abs(px - cx) <= (py - topo) / (cy - topo) * r * 0.95
            if dentro:
                k = clamp(0.4 + ((px - cx) * 0.55 + (py - cy) * 0.85) / (r * 2.0))
                img.set(x, y, list(AGUA(k)) + [255])
    img.set(int(cx - r * 0.45), int(cy - r * 0.35), [250, 255, 255, 255])


def icone_encharcado():
    """Três gotas caindo (18x18), a maior na frente."""
    img = nova(18, 18)
    _gota(img, 5.0, 7.0, 2.6)
    _gota(img, 13.2, 5.2, 2.2)
    _gota(img, 9.2, 13.0, 3.6)
    pintados = {(x, y) for y in range(18) for x in range(18) if img.get(x, y)[3] > 0}
    for (x, y) in pintados:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in pintados and 0 <= q[0] < 18 and 0 <= q[1] < 18:
                img.set(q[0], q[1], list(CONTORNO) + [255])
    return img


def _faixa(img, x0, y0, w, h, escuro, claro, pontos=None, semente=1, listras=None):
    """Retângulo com ruído entre duas cores; pontos claros (pólipos, bexigas) e listras opcionais."""
    ruido = arte.Ruido(semente)
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            k = clamp(0.5 + 0.55 * (ruido.valor(x * 0.9, y * 0.9) - 0.5) + 0.25 * ((x - x0) / max(1, w - 1) - 0.5))
            cor = arte.lerp_cor(escuro, claro, k)
            if listras and (y - y0) % listras[0] == 0:
                cor = arte.lerp_cor(cor, listras[1], 0.6)
            img.set(x, y, list(cor) + [255])
    if pontos:
        r = semente * 7919
        for i in range(max(1, w * h // 9)):
            r = (r * 1103515245 + 12345) & 0x7FFFFFFF
            px = x0 + r % w
            r = (r * 1103515245 + 12345) & 0x7FFFFFFF
            py = y0 + r % h
            img.set(px, py, list(pontos) + [255])


def recife():
    """Atlas 32x32 das peças do dragão de água (ver MorphParts: KELP, CORALS, PICKLE, GILLS, PICKLE_TOP, CUCUMBER)."""
    img = nova(32, 32)
    def rgb(h):
        return arte.rgb(int(h[1:], 16))
    # linha de cima: alga escura e clara, os cinco corais (tubo, cérebro, bolha, fogo, chifre), pepino-do-mar
    _faixa(img, 0, 0, 4, 12, rgb('#1F4A16'), rgb('#3C7A24'), None, 1)
    _faixa(img, 4, 0, 4, 12, rgb('#3E8A26'), rgb('#7CBF3A'), rgb('#C6E46A'), 2)
    corais = [('#2238B8', '#4F74F0', '#9DB6FF'), ('#B8306E', '#F06AA8', '#FFC0DC'), ('#8A1FA8', '#C55BE0', '#F0B8FF'),
              ('#A81C1C', '#E8483A', '#FFB08A'), ('#B89A16', '#EED448', '#FFF6B0')]
    for i, (a, b, c) in enumerate(corais):
        _faixa(img, 8 + 4 * i, 0, 4, 12, rgb(a), rgb(b), rgb(c), 3 + i)
    _faixa(img, 28, 0, 4, 12, rgb('#3F6A1C'), rgb('#6E9E32'), rgb('#8FBF48'), 9)
    # linha do meio: brânquias (haste e franja) rosa, dourada e ciano; ponta acesa do pepino-do-mar
    branquias = [('#E07AA6', '#FFB6D4', '#B8406E', '#F07AA8'), ('#D8A030', '#FFE08A', '#A86C14', '#E8B448'),
                 ('#3FB8C8', '#A6F0F4', '#1E7E92', '#4FD0DC')]
    for i, (a, b, c, d) in enumerate(branquias):
        _faixa(img, 8 * i, 12, 4, 12, rgb(a), rgb(b), None, 10 + i)
        _faixa(img, 8 * i + 4, 12, 4, 12, rgb(c), rgb(d), None, 20 + i, listras=(3, arte.escurecer(rgb(c), 0.7)))
    _faixa(img, 24, 12, 4, 12, rgb('#D8F070'), rgb('#FFFFC8'), rgb('#FFFFFF'), 30)
    # linha de baixo: pepino-do-mar (corpo malhado) e a ponta das papilas
    _faixa(img, 0, 24, 16, 8, rgb('#5A2A1C'), rgb('#B0582E'), rgb('#E8A070'), 40)
    _faixa(img, 16, 24, 4, 8, rgb('#E89A6A'), rgb('#FFE0C0'), None, 41)
    return img


def gota_jato(q):
    """Gota do jato (8x8), branca: o jogo a tinge de ciano e a estica na direção em que voa. Quatro tamanhos."""
    img = nova(8, 8)
    r = 1.6 + q * 0.6
    for y in range(8):
        for x in range(8):
            d = math.hypot(x + 0.5 - 4.0, y + 0.5 - 4.0) / r
            if d <= 1.0:
                a = int(255 * clamp(1.15 - d * d))
                v = int(200 + 55 * clamp(1.0 - d))
                img.set(x, y, [v, v, 255, a])
    img.set(3, 3, [255, 255, 255, 255])
    return img


def gerar_todos(gravar):
    for q in range(4):
        gravar(gota_jato(q), 'particle/water_jet_%d' % q)
    gravar(icone_encharcado(), 'mob_effect/soaked')
    gravar(recife(), 'models/waterdragon/reef')


if __name__ == '__main__':
    gerar_todos(lambda img, rel: arte.salvar(arte.quantizar(img), rel))
    print('%d texturas' % len(arte.GERADOS))
