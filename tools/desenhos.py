"""Arte nova desenhada por código (pixel art determinística) para o Poison Dragons.

- item/dragonegg_bred_base     ovo em tons de cinza (tingido pela cor do dorso do genoma)
- item/dragonegg_bred_spots    manchas em cinza sobre transparente (tingidas pela cor do desenho)
- particle/poison_gas_0..7     baforadas de gás (claras, levemente esverdeadas: aceitam tingimento por código)
- particle/venom_drip          gota de peçonha (já colorida)
- mob_effect/dragon_venom      presa pingando peçonha (18x18)

Chamado por gerar_texturas.py (função gerar_todos).
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import nova, clamp, lerp, lerp_cor, lum, tex_iaf, faixa_lum, Ruido, Degrade  # noqa: E402

CONTORNO = (30, 36, 14)


def _px(img, x, y, cor, a=255):
    if 0 <= x < img.w and 0 <= y < img.h:
        img.px[y * img.w + x] = [cor[0], cor[1], cor[2], a]


def _mapa(img, linhas, paleta, ox=0, oy=0):
    """Desenha um mapa ASCII: cada caractere da paleta vira uma cor; '.' é transparente."""
    for y, linha in enumerate(linhas):
        for x, ch in enumerate(linha):
            if ch in paleta:
                c = paleta[ch]
                _px(img, ox + x, oy + y, c[:3], c[3] if len(c) > 3 else 255)


# ============================================================================ lente de linhagem (item)

_CIRC12 = [
    "....xxxx....",
    "..xx....xx..",
    ".x........x.",
    ".x........x.",
    "x..........x",
    "x..........x",
    "x..........x",
    "x..........x",
    ".x........x.",
    ".x........x.",
    "..xx....xx..",
    "....xxxx....",
]


# ============================================================================ ovo cruzado (camadas tingíveis)

def ovo_cruzado():
    src = tex_iaf('item/dragonegg_copper')
    lo, hi = faixa_lum(src)
    base = nova(16, 16)
    corpo = set()
    for y in range(16):
        for x in range(16):
            p = src.get(x, y)
            if p[3] == 0:
                continue
            t = clamp((lum(*p[:3]) - lo) / (hi - lo))
            g = 34 + 221 * min(1.0, t / 0.78) ** 0.85
            base.set(x, y, [g, g, g, p[3]])
            if t > 0.2:
                corpo.add((x, y))
    xs = [x for x, _ in corpo]
    ys = [y for _, y in corpo]
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    w, h = x1 - x0 + 1, y1 - y0 + 1
    manchas_img = nova(16, 16)
    # manchas posicionadas à mão em coordenadas relativas ao corpo do ovo (cx, cy, raio)
    manchas = [(0.30, 0.18, 0.85), (0.72, 0.24, 0.7), (0.50, 0.46, 1.05), (0.16, 0.50, 0.7), (0.86, 0.56, 0.75),
               (0.34, 0.76, 0.9), (0.74, 0.82, 0.7), (0.54, 0.05, 0.5)]
    for (rx, ry, r) in manchas:
        cx, cy = x0 + rx * (w - 1), y0 + ry * (h - 1)
        for y in range(16):
            for x in range(16):
                if (x, y) not in corpo:
                    continue
                d = math.hypot(x - cx, (y - cy) * 0.9)
                if d <= r + 0.35:
                    # sombra no lado de baixo/direita da mancha
                    g = 236 if (x - cx) + (y - cy) < 0.6 else 196
                    manchas_img.set(x, y, [g, g, g, 255])
    return base, manchas_img


# ============================================================================ partículas

def gas(frame):
    """Baforada de gás: começa densa e compacta e vai se desfazendo em fiapos."""
    img = nova(16, 16)
    rn = Ruido(40 + frame)
    k = frame / 7.0
    raio = 3.6 + 3.0 * k
    blobs = [(0.0, 0.0, 1.0), (-0.45, 0.25, 0.72), (0.45, 0.3, 0.78), (0.1, -0.45, 0.7), (-0.25, -0.3, 0.6)]
    alfa_max = 1.0 - 0.62 * k
    clara, media, sombra = (246, 252, 228), (220, 236, 190), (182, 204, 150)
    for y in range(16):
        for x in range(16):
            px, py = x + 0.5 - 8, y + 0.5 - 8
            campo = 0.0
            for bx, by, br in blobs:
                d = math.hypot(px - bx * raio * 0.9, py - by * raio * 0.9) / (raio * br)
                campo = max(campo, 1.0 - d)
            if campo <= 0:
                continue
            n = rn.fbm(x / 3.2, y / 3.2, 3)
            # buracos crescem com a idade da baforada
            campo -= (n - 0.35) * (0.25 + 0.9 * k)
            if campo <= 0.02:
                continue
            a = clamp(campo * 2.4) * alfa_max
            a = round(a * 4) / 4.0  # poucos níveis de alfa: aspecto pixelado
            if a <= 0:
                continue
            luz = (px + py) / (raio * 2)
            c = clara if luz < -0.25 else (media if luz < 0.3 else sombra)
            img.set(x, y, [c[0], c[1], c[2], int(a * 255)])
    return img


def gota_veneno():
    img = nova(8, 8)
    pal = {'a': (78, 128, 16), 'b': (150, 204, 34), 'c': (204, 238, 78), 'd': (250, 255, 196)}
    _mapa(img, [
        "...a....",
        "...b....",
        "..bbb...",
        "..bcba..",
        ".bdcbba.",
        ".bccbba.",
        ".abbbaa.",
        "..aaaa..",
    ], pal)
    return img


# ============================================================================ ícone do efeito (18x18)

def icone_peconha():
    """Presa de dragão (marfim) pingando uma grande gota de peçonha verde-amarela."""
    img = nova(18, 18)
    k = (26, 30, 14)
    marfim = Degrade([(0.0, (255, 252, 236)), (0.4, (232, 226, 194)), (0.75, (192, 182, 144)), (1.0, (140, 128, 92))])
    gota = Degrade([(0.0, (246, 255, 170)), (0.25, (206, 240, 70)), (0.6, (150, 206, 34)), (1.0, (82, 132, 16))])

    # gota: círculo embaixo + cone até a ponta da presa
    cx, cy, r = 9.0, 12.4, 4.6
    topo = 6.0
    for y in range(18):
        for x in range(18):
            px, py = x + 0.5, y + 0.5
            d = math.hypot(px - cx, py - cy)
            dentro = d <= r
            if not dentro and topo <= py <= cy:
                meia = (py - topo) / (cy - topo) * r * 0.92
                dentro = abs(px - cx) <= meia
            if dentro:
                # luz de cima-esquerda; mais escuro embaixo-direita
                k_ = clamp(0.45 + ((px - cx) * 0.6 + (py - cy) * 0.8) / (r * 2.0))
                _px(img, x, y, gota(k_))
    # brilho especular
    for (x, y) in [(6, 10), (6, 11), (7, 9)]:
        _px(img, x, y, (252, 255, 214))
    _px(img, 11, 15, (182, 226, 52))

    # presa curva saindo do alto da imagem, com a ponta tocando a gota
    def centro(t):
        return 7.4 + 1.7 * t ** 1.5, 0.0 + 6.4 * t

    amostras = [(i / 200.0,) + centro(i / 200.0) for i in range(201)]
    for y in range(0, 8):
        for x in range(18):
            px, py = x + 0.5, y + 0.5
            d, t, ax, ay = min((math.hypot(px - a, py - b), s, a, b) for (s, a, b) in amostras)
            meia = 2.6 * (1 - t) ** 0.8 + 0.25
            if d <= meia and t < 0.97:
                u = clamp(0.5 + (px - ax) / (2 * meia + 0.4))
                _px(img, x, y, marfim(clamp(u * 0.95 + 0.1 * t)))
    # peçonha escorrendo pela presa
    for (x, y) in [(8, 4), (9, 5), (9, 6)]:
        _px(img, x, y, (170, 222, 44))

    # contorno escuro em volta de tudo (menos na borda de cima, onde a presa sai da mandíbula)
    pintados = {(x, y) for y in range(18) for x in range(18) if img.get(x, y)[3] > 0}
    for (x, y) in pintados:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in pintados and 0 <= q[0] < 18 and 0 <= q[1] < 18:
                _px(img, q[0], q[1], k)
    return img


# ============================================================================ GUI da lente (pergaminho)

PAINEL = (0, 0, 256, 236)        # x0, y0, x1, y1 (exclusivo) do painel opaco
AREA_UTIL = (18, 38, 238, 218)   # área calma para texto (220x180)

_ESC = Degrade([(0.0, (70, 96, 22)), (0.35, (122, 150, 36)), (0.7, (182, 190, 62)), (1.0, (234, 224, 128))])


# ============================================================================ principal

def gerar_todos(gravar):
    base, manchas = ovo_cruzado()
    gravar(base, 'item/dragonegg_bred_base')
    gravar(manchas, 'item/dragonegg_bred_spots')
    for i in range(8):
        gravar(gas(i), 'particle/poison_gas_%d' % i)
    gravar(gota_veneno(), 'particle/venom_drip')
    gravar(icone_peconha(), 'mob_effect/dragon_venom')
