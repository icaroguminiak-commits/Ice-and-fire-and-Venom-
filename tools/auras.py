# -*- coding: utf-8 -*-
"""A aura das espadas elementais: o que o elemento faz em volta da lâmina, na mão e no inventário.

Cada folha tem QUADROS quadros de LADO x LADO, um embaixo do outro, em laço perfeito. A espada de 32x32 fica no meio, com
MARGEM pixels de sobra de cada lado. Quem desenha é client/gear/SwordAura.java.
"""
import math

import arte
from pngio import Image

LADO, MARGEM, QUADROS = 40, 4, 16
VOLTA = 2 * math.pi
# a lâmina, do cabo à ponta: a mesma em todas as espadas de dragão (as do Ice and Fire também)
A, B = (10.5 + MARGEM, 21.0 + MARGEM), (27.0 + MARGEM, 4.0 + MARGEM)
U = (B[0] - A[0], B[1] - A[1])
COMP = math.hypot(*U)
D = (U[0] / COMP, U[1] / COMP)
N = (-D[1], D[0])  # para baixo e à direita


def _h(c):
    return [int(c[i:i + 2], 16) for i in (1, 3, 5)]


def _r(*n):
    s = math.sin(sum(v * k for v, k in zip(n, (12.9898, 78.233, 37.719, 9.151)))) * 43758.5453
    return s - math.floor(s)


def ponto(t, lado=0.0):
    """Um ponto da lâmina: t do cabo (0) à ponta (1), lado em pixels para fora dela."""
    return A[0] + U[0] * t + N[0] * lado, A[1] + U[1] * t + N[1] * lado


class Tela(object):
    def __init__(self):
        self.px = [[0.0, 0.0, 0.0, 0.0] for _ in range(LADO * LADO)]

    def p(self, x, y, cor, a=1.0):
        x, y = int(math.floor(x)), int(math.floor(y))
        if a <= 0.02 or not (0 <= x < LADO and 0 <= y < LADO):
            return
        q, a = self.px[y * LADO + x], min(1.0, a)
        novo = a + q[3] * (1 - a)
        for i in range(3):
            q[i] = (cor[i] * a + q[i] * q[3] * (1 - a)) / novo
        q[3] = novo

    def gota(self, x, y, cor, a=1.0, tam=1):
        for j in range(tam):
            for i in range(tam):
                self.p(x + i - (tam - 1) / 2.0, y + j - (tam - 1) / 2.0, cor, a)

    def linha(self, x0, y0, x1, y1, cor, a=1.0):
        n = max(1, int(max(abs(x1 - x0), abs(y1 - y0))))
        for i in range(n + 1):
            self.p(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, cor, a)


def _vida(f, i, voltas=1, semente=0):
    """A idade (0 a 1) da partícula i neste quadro; ela renasce no mesmo lugar, então o laço fecha."""
    return (f * voltas + _r(i, 1.7, semente)) % 1.0


def _some(v, entra=0.15):
    return min(1.0, v / entra) * (1 - v) ** 0.7


def chama(t, q, f, c, n=30, alto=8.0, brasa=False):
    for i in range(n):
        v = _vida(f, i)
        x, y = ponto(_r(i, 3.1), (_r(i, 5.3) - 0.5) * 6)
        x += 1.3 * math.sin(VOLTA * (v + _r(i, 8.8))) * v
        y -= v * alto * (0.6 + 0.6 * _r(i, 2.2))
        cor = c[0] if v < 0.25 else c[1] if v < 0.6 else c[2]
        t.gota(x, y, cor, _some(v) * 0.95, 2 if v < 0.45 else 1)
    if brasa:
        for i in range(7):
            v = _vida(f, i, 1, 4)
            x, y = ponto(_r(i, 13.1), 2)
            t.p(x + 3 * math.sin(VOLTA * v + i), y + 9 * v, c[1] if (q + i) % 3 else c[0], _some(v))


def gelo(t, q, f, c, nevoa=False):
    if nevoa:
        for i in range(16):
            v = _vida(f, i, 1, 2)
            x, y = ponto(_r(i, 4.4), 1 + 5 * v)
            t.gota(x + 2 * math.sin(VOLTA * v + i), y + 3 * v, c[2], 0.32 * math.sin(math.pi * v), 2)
    for i in range(9):
        v = _vida(f, i, 1, 1)
        x, y = ponto((i + 0.5) / 9.0, (5.5 if i % 2 else -5.5) * (0.6 + 0.5 * _r(i, 6.1)))
        a = max(0.0, math.sin(math.pi * min(1, v * 2.2))) if v < 0.46 else 0
        t.p(x, y, c[0], a)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            t.p(x + dx, y + dy, c[1], a * 0.8)
            if a > 0.75:
                t.p(x + 2 * dx, y + 2 * dy, c[1], 0.55)
    for i in range(12):
        v = _vida(f, i, 1, 7)
        x, y = ponto(_r(i, 2.9), 0)
        t.p(x + 1.6 * math.sin(VOLTA * (v + _r(i, 1))) + (_r(i, 5) - 0.5) * 8, y - 3 + 9 * v, c[0], _some(v) * 0.9)
    # a geada corre da guarda à ponta
    k = f * 1.5
    if k < 1:
        for l in range(-3, 4):
            x, y = ponto(k, l)
            t.p(x, y, c[0], 0.85 - 0.18 * abs(l))


def raio(t, q, f, c, n=3, nuvem=False):
    if nuvem:
        for i in range(14):
            v = _vida(f, i, 1, 3)
            x, y = ponto(0.75 + 0.3 * _r(i, 2), (_r(i, 3) - 0.5) * 12)
            t.gota(x + 1.5 * math.sin(VOLTA * v), y, c[2], 0.35, 2)
    tempo = q // 2
    for k in range(n):
        if _r(tempo, k, 5) < 0.3:
            continue
        a0 = _r(tempo, k, 1) * 0.6
        a1 = a0 + 0.25 + 0.3 * _r(tempo, k, 2)
        lado = (1 if _r(tempo, k, 3) < 0.5 else -1) * (3 + 4 * _r(tempo, k, 4))
        passos, antes = 6, ponto(a0)
        for s in range(1, passos + 1):
            g = s / float(passos)
            d = lado * math.sin(math.pi * g) + (_r(tempo, k, s, 9) - 0.5) * 3.6
            agora = ponto(min(1.05, a0 + (a1 - a0) * g), d if s < passos else 0)
            forte = 1.0 if q % 2 == 0 else 0.55
            t.linha(antes[0] + 1, antes[1], agora[0] + 1, agora[1], c[1], 0.45 * forte)
            t.linha(antes[0], antes[1], agora[0], agora[1], c[0], forte)
            antes = agora
    for i in range(6):
        if _r(q, i, 6) < 0.35:
            x, y = ponto(_r(q, i, 7), (_r(q, i, 8) - 0.5) * 13)
            t.p(x, y, c[0], 0.9)


def gota(t, q, f, c, moscas=False):
    for i in range(7):
        v = _vida(f, i)
        x, y = ponto(0.1 + 0.85 * (i / 6.0), 2.4)
        if v < 0.45:  # incha
            t.p(x, y, c[1], 1)
            t.p(x, y + 1, c[0] if v > 0.2 else c[1], min(1, v * 4))
        else:         # e cai, com um fio atrás
            q2 = (v - 0.45) / 0.55
            cai = 11 * q2 * q2
            for r in range(3):
                t.p(x, y + 1 + cai - r, c[0] if r == 0 else c[1], (1 - q2 ** 3) * (1 - r * 0.28))
    for i in range(8):
        v = _vida(f, i, 1, 5)
        x, y = ponto(_r(i, 4.1), -2.5)
        x, y = x + math.sin(VOLTA * v + i), y - 6 * v
        if v < 0.8:
            t.p(x, y, c[0], 0.8)
            if v > 0.35:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    t.p(x + dx, y + dy, c[1], 0.65)
                t.p(x, y, c[2], 0.35)
        else:
            for dx, dy in ((2, 0), (-2, 0), (0, 2), (0, -2)):
                t.p(x + dx, y + dy, c[0], 0.6)
    if moscas:
        for i in range(4):
            a = VOLTA * (f * (1 + i % 2) + _r(i, 3))
            x, y = ponto(0.35 + 0.2 * i, 0)
            t.p(x + 7 * math.cos(a), y + 5 * math.sin(a * 2 + i), c[2], 1)


def pulso(t, q, f, c, falha=False):
    # duas batidas: o contorno da lâmina se solta e se abre
    for inicio in (0.0, 0.28):
        v = (f - inicio) % 1.0
        if v < 0.55:
            g = v / 0.55
            r = 1.8 + 6.5 * g
            for s in range(64):
                a = VOLTA * s / 64
                k = 0.5 + 0.62 * math.cos(a)
                x, y = ponto(k, r * math.sin(a))
                if (s + q) % 4 or not falha:
                    t.p(x, y, c[0] if g < 0.35 else c[1], (1 - g) * 0.95)
    for i in range(12):
        v = _vida(f, i, 1, 2)
        x, y = ponto(0.1 + 0.9 * _r(i, 2.4), (9 if i % 2 else -9) * (1 - v) ** 1.4)
        t.p(x, y, c[0] if i % 3 else c[1], math.sin(math.pi * v))
    if falha:
        for i in range(3):
            if _r(q // 2, i, 4) < 0.5:
                y0 = int(6 + 24 * _r(q // 2, i, 5))
                x0 = int(8 + 18 * _r(q // 2, i, 6))
                t.linha(x0, y0, x0 + 3 + 6 * _r(q // 2, i, 7), y0, c[0], 0.85)


def onda(t, q, f, c, bolhas=False):
    # um fio de água que dá três voltas na lâmina; a metade de trás é mais escura
    for s in range(120):
        k = s / 119.0
        fase = VOLTA * (k * 2.5 - f)
        lado, perto = math.sin(fase) * (3.4 + 1.4 * math.sin(math.pi * k)), math.cos(fase)
        x, y = ponto(-0.05 + 1.12 * k, lado)
        if perto > -0.15:
            t.p(x, y, c[0] if perto > 0.55 else c[1], 0.95)
            t.p(x + 1, y, c[1], 0.7)
        elif abs(lado) > 1.9:
            t.p(x, y, c[2], 0.75)
    for i in range(8):
        v = _vida(f, i, 1, 3)
        sinal = 1 if i % 2 else -1
        x, y = ponto(0.1 + 0.9 * _r(i, 3.3), sinal * (3 + 5 * v))
        t.p(x, y + 7 * v * v - 2 * v, c[0], _some(v))
    if bolhas:
        for i in range(6):
            v = _vida(f, i, 1, 6)
            x, y = ponto(_r(i, 7.7), (_r(i, 2.1) - 0.5) * 8)
            y -= 8 * v
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                t.p(x + dx, y + dy, c[0], 0.7 * math.sin(math.pi * v))


def mancha(t, q, f, c, oleo=False):
    for i in range(7):
        v = _vida(f, i, 1, 1)
        x, y = ponto(0.06 + 0.92 * i / 6.0, (4.2 if i % 2 else -4.2) + math.sin(VOLTA * (f + i * 0.21)))
        r = 1.0 + 1.5 * math.sin(math.pi * v)
        # perto do fim, a célula se parte em duas
        abre = max(0.0, v - 0.55) * 7
        for s in ((-1, 1) if abre > 0.3 else (0,)):
            cx, cy = x + D[0] * abre * s, y + D[1] * abre * s
            for j in range(-3, 4):
                for l in range(-3, 4):
                    d = math.hypot(l, j)
                    if d <= r:
                        t.p(cx + l, cy + j, c[1] if d > r - 1 else c[0], 0.9 * min(1, (1 - v) * 5))
            t.p(cx, cy, c[2], 0.9 * min(1, (1 - v) * 5))
    for i in range(10):
        v = _vida(f, i, 1, 4)
        x, y = ponto(_r(i, 1.3) + 0.1 * math.sin(VOLTA * v), (_r(i, 8.1) - 0.5) * 15)
        t.p(x, y, c[1], 0.8 * math.sin(math.pi * v))
    if oleo:
        for i in range(5):
            v = _vida(f, i, 1, 9)
            x, y = ponto(0.12 + 0.2 * i, 2.5)
            for r in range(4):
                t.p(x, y + 9 * v * v - r, c[2], (1 - v ** 3) * (1 - 0.15 * r))


def nevoa(t, q, f, c, n=7):
    for i in range(n):
        v = _vida(f, i, 1, 2)
        # cada alma sobe serpenteando, com a cauda atrás
        for r in range(9):
            w = v - r * 0.035
            if w < 0:
                continue
            x, y = ponto(0.05 + 0.9 * (i + 0.5) / n, (3 if i % 2 else -3))
            x += 2.6 * math.sin(VOLTA * (w * 1.3 + _r(i, 5)))
            y -= 11 * w - 2
            a = math.sin(math.pi * min(1, v * 1.02)) * (1 - r / 9.5)
            t.gota(x, y, c[0] if r < 2 else c[1], a * 0.9, 2 if r < 3 else 1)
        if 0.2 < v < 0.8:  # dois olhos na cabeça
            x, y = ponto(0.05 + 0.9 * (i + 0.5) / n, (3 if i % 2 else -3))
            x += 2.6 * math.sin(VOLTA * (v * 1.3 + _r(i, 5)))
            t.p(x, y - 11 * v + 2, c[2], 0.8)


def risco(t, q, f, c, funil=False):
    aneis = 5 if funil else 4
    for i in range(aneis):
        k = ((i + f) / aneis) if funil else (i + 0.5) / aneis
        raio_ = (2.2 + 6.8 * k) if funil else 4.6 + 1.5 * _r(i, 2)
        gira = VOLTA * (f * (2 if funil else 1) + _r(i, 9))
        for s in range(26):
            a = gira + s * 0.13
            lado, frente = raio_ * math.cos(a), math.sin(a)
            if frente < 0 and abs(lado) < 2.2:
                continue  # atrás da lâmina
            x, y = ponto(0.02 + k, lado)
            x, y = x + D[0] * frente * 1.9, y + D[1] * frente * 1.9
            some = (s / 25.0) * (math.sin(math.pi * min(1, max(0, k))) ** 0.5 if funil else 1)
            t.p(x, y, c[0] if frente > 0 else c[1], some * (0.95 if frente > 0 else 0.55))
    for i in range(6):
        v = _vida(f, i, 1, 3)
        x, y = ponto(-0.05 + 1.2 * v, (_r(i, 4.2) - 0.5) * 13)
        for r in range(4):
            t.p(x - D[0] * r, y - D[1] * r, c[0], math.sin(math.pi * v) * (0.8 - 0.2 * r))


def estrela(t, q, f, c):
    for i in range(22):
        v = _vida(f, i)
        a, longe = VOLTA * _r(i, 6.6), 9 * (1 - v) ** 1.5
        x, y = ponto(0.05 + 0.95 * _r(i, 2.5), 0)
        # em espiral para dentro
        x, y = x + longe * math.cos(a + 2.2 * v), y + longe * math.sin(a + 2.2 * v)
        t.gota(x, y, c[0] if i % 3 == 0 else c[1], math.sin(math.pi * min(1, v * 1.05)), 2 if i % 4 == 0 and v < 0.6 else 1)
    for i in range(5):
        v = _vida(f, i, 1, 8)
        x, y = ponto(0.1 + 0.2 * i, (5.5 if i % 2 else -5.5))
        k = max(0.0, 1 - abs(v - 0.3) * 5)
        t.p(x, y, c[2], k)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            t.p(x + dx, y + dy, c[0], k * 0.7)


def vazio(t, q, f, c):
    # tentáculos de nanquim, com a borda branca, ondulando para fora da lâmina
    for passo in (0, 1):
        for i in range(8):
            lado = 1 if i % 2 else -1
            for s in range(11):
                g = s / 10.0
                onda_ = math.sin(VOLTA * (f - g * 0.7) + i * 1.9) * 2.6 * g
                x, y = ponto(0.06 + 0.12 * i, lado * (1.8 + 7.0 * g * (0.75 + 0.35 * _r(i, 3))))
                x, y = x + D[0] * onda_, y + D[1] * onda_
                if passo == 0:
                    t.p(x + 1, y, c[0], 0.42 * (1 - g))
                    t.p(x - 1, y, c[0], 0.42 * (1 - g))
                else:
                    t.gota(x, y, c[1], 1 - 0.55 * g, 2 if g < 0.45 else 1)
    for i in range(9):
        v = _vida(f, i, 1, 5)
        x, y = ponto(_r(i, 1.9), (_r(i, 7.3) - 0.5) * 16)
        t.p(x, y - 4 * v, c[0] if i % 2 else c[1], math.sin(math.pi * v))


AURAS = {
    'fire': (chama, ('#FFF0A0', '#FF9A1E', '#D8380C'), {}),
    'ice': (gelo, ('#FFFFFF', '#A8E2FF', '#7CC8F0'), {}),
    'lightning': (raio, ('#FFFFFF', '#9A6CFF', '#5A3CC0'), {}),
    'poison': (gota, ('#DDF56A', '#6FBF24', '#2E5A10'), {}),
    'sculk': (pulso, ('#8FFBFF', '#1AA0AE', '#0A5A66'), {}),
    'water': (onda, ('#E2F9FF', '#58AEF4', '#1E58B8'), {}),
    'bacteria': (mancha, ('#F0788A', '#B0283C', '#FFE0E0'), {}),
    'ghost': (nevoa, ('#F2FFFB', '#84E0D0', '#1E5A56'), {}),
    'wind': (risco, ('#FFFFFF', '#BFDDE8', '#9CC4DC'), {}),
    'end': (estrela, ('#FF9CF6', '#A040E8', '#FFFFFF'), {}),
    'magma': (chama, ('#FFE27A', '#F0500E', '#5A1408'), {'n': 38, 'alto': 6.5, 'brasa': True}),
    'permafrost': (gelo, ('#FFFFFF', '#7CC0F4', '#BFE4FA'), {'nevoa': True}),
    'storm': (raio, ('#FFFFFF', '#6C7CFF', '#4A5278'), {'n': 5, 'nuvem': True}),
    'decay': (gota, ('#C8E05A', '#6E7E22', '#20260A'), {'moscas': True}),
    'ether': (pulso, ('#C4FFF8', '#1FB4C6', '#0A5A66'), {'falha': True}),
    'abyssal': (onda, ('#8AF0FF', '#1E68D0', '#0A2A6A'), {'bolhas': True}),
    'phyrexian': (mancha, ('#FF6A5A', '#8A1420', '#120608'), {'oleo': True}),
    'hollow': (nevoa, ('#FFFFFF', '#8AE8C0', '#0E2A22'), {'n': 9}),
    'tornado': (risco, ('#FFFFFF', '#9CC4DC', '#7AA8C4'), {'funil': True}),
    'void': (vazio, ('#FFFFFF', '#07070C', '#8E93A6'), {}),
}


def folha(nome):
    faz, cores, extra = AURAS[nome]
    cores = [_h(c) for c in cores]
    img = Image(LADO, LADO * QUADROS, [[0, 0, 0, 0] for _ in range(LADO * LADO * QUADROS)])
    for q in range(QUADROS):
        tela = Tela()
        faz(tela, q, q / float(QUADROS), cores, **extra)
        for i, p in enumerate(tela.px):
            if p[3] > 0.03:
                img.set(i % LADO, i // LADO + q * LADO, [int(round(min(255, v))) for v in p[:3]] + [int(round(255 * p[3]))])
    return img


def contrato():
    return ['misc/aura_' + n for n in AURAS]


def gerar_todos():
    for n in AURAS:
        arte.salvar(folha(n), 'misc/aura_' + n)
