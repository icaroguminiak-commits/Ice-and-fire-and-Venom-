# -*- coding: utf-8 -*-
"""Lâminas vivas: as espadas de osso, aço e Liga ganham quadros de animação do elemento, e o aço, os reflexos coloridos.

Roda por último no gerar_texturas.py: lê a espada já pronta e grava por cima a tira animada com o .mcmeta.
"""
import json
import math
import os

import arte
from arte import nova
from pngio import Image, read_png

QUADROS = 8
# elemento: (cor clara, cor escura, movimento)
ELEMENTOS = {
    'fire': ('#FFE27A', '#FF5A10', 'chama'), 'ice': ('#FFFFFF', '#7CC8F0', 'brilho'), 'lightning': ('#F2E9FF', '#7A4CFF', 'raio'),
    'poison': ('#DDF56A', '#5FAF1E', 'gota'), 'sculk': ('#5FF4F6', '#0A5A66', 'pulso'), 'water': ('#C8F2FF', '#2470D8', 'onda'),
    'bacteria': ('#F0788A', '#8E1626', 'mancha'), 'ghost': ('#E6FFF8', '#74D8C8', 'nevoa'), 'wind': ('#FFFFFF', '#B8DCEA', 'risco'),
    'end': ('#FF9CF6', '#7A1FC8', 'estrela'),
}
FORMAS = {
    'magma': ('#FFD25A', '#E8380A', 'chama'), 'permafrost': ('#FFFFFF', '#5AA8E8', 'brilho'), 'storm': ('#FFFFFF', '#5C6CFF', 'raio'),
    'decay': ('#C8E05A', '#4A5A1A', 'gota'), 'ether': ('#A8FFF4', '#1690A0', 'pulso'), 'abyssal': ('#8AF0FF', '#0A3A8E', 'onda'),
    'phyrexian': ('#FF6A5A', '#5A0A10', 'mancha'), 'hollow': ('#F0FFF0', '#6AD0A8', 'nevoa'), 'tornado': ('#FFFFFF', '#9CC4DC', 'risco'),
    'void': ('#FFFFFF', '#050509', 'pulso'),
}


def _h(c):
    return [int(c[i:i + 2], 16) for i in (1, 3, 5)]


def _acaso(*n):
    s = math.sin(sum(v * k for v, k in zip(n, (12.9898, 78.233, 37.719)))) * 43758.5453
    return s - math.floor(s)


def _forca(mov, t, lado, x, y, q):
    """Quanto o pixel acende (-1 a 1; negativo puxa para a cor escura): t vai do cabo (0) à ponta (1), lado cruza a lâmina."""
    f = q / float(QUADROS)
    volta = 2 * math.pi
    if mov == 'chama':
        return max(0, math.sin(volta * (t * 2.2 - f) + 1.6 * math.sin(lado * 1.3))) * (0.55 + 0.45 * _acaso(x, y, q)) - 0.25 * _acaso(x, y, q + 9)
    if mov == 'brilho':
        return max(0, 1 - abs((t + lado * 0.03) - (f * 1.8 - 0.2)) * 9)
    if mov == 'raio':
        if q not in (1, 2, 5):
            return 0.12 * _acaso(x, y, q)
        meio = (_acaso(int(t * 9), q, 4) - 0.5) * 5
        return max(0, 1 - abs(lado - meio) * 0.7)
    if mov == 'gota':
        return max(0, 1 - abs(((t + f + _acaso(int(lado + 20), 3) * 0.9) % 1.0) - 0.5) * 7) - 0.2 * math.sin(volta * (t + f))
    if mov == 'pulso':
        return max(0, 1 - abs(t - f * 1.3) * 5)
    if mov == 'onda':
        return 0.75 * math.sin(volta * (t * 1.6 - f) + lado * 0.5)
    if mov == 'mancha':
        return 0.9 * math.sin(volta * f + 7 * _acaso(int(x / 2), int(y / 2), 5)) - 0.1
    if mov == 'nevoa':
        return 0.6 * math.sin(volta * (t * 0.8 + f)) + 0.2
    if mov == 'risco':
        return 1.0 if ((t * 1.5 - f + _acaso(int(lado + 20), 8)) % 1.0) < 0.16 else 0
    brilha = _acaso(x, y, 2)
    return max(0, math.sin(volta * (f + brilha))) if brilha > 0.72 else -0.25 * max(0, math.sin(volta * (f + t)))


def _ponta(img):
    """O canto da ponta: o lado da diagonal mais longe do cabo, que fica embaixo à esquerda nas espadas do jogo."""
    return img.w - 1, 0


def animar(img, claro, escuro, mov):
    w = img.w
    px, py = _ponta(img)
    saida = Image(w, w * QUADROS, [[0, 0, 0, 0] for _ in range(w * w * QUADROS)])
    c, e = _h(claro), _h(escuro)
    for q in range(QUADROS):
        for y in range(w):
            for x in range(w):
                p = list(img.get(x, y))
                t = 1 - ((px - x) + (y - py)) / (2.0 * (w - 1))
                if p[3] and t > 0.36:
                    k = _forca(mov, (t - 0.36) / 0.64, (x - (w - 1 - y)) / 2.0 * 16 / w, x, y, q) * min(1, (t - 0.36) * 9)
                    alvo, k = (c, min(1, k) * 0.72) if k > 0 else (e, min(1, -k) * 0.55)
                    p = [int(round(p[i] + (alvo[i] - p[i]) * k)) for i in range(3)] + [p[3]]
                saida.set(x, y + q * w, p)
    return saida


def reflexo(claro, escuro, forca):
    """Faixas diagonais macias que se repetem, bem mais apagadas que as do encantamento: a luz é somada ao item."""
    n = 64
    img = nova(n, n, (0, 0, 0, 255))
    c, e = _h(claro), _h(escuro)
    for y in range(n):
        for x in range(n):
            d = ((x + y) / float(n)) * 2 * math.pi
            faixa = max(0, math.sin(d + 0.8 * math.sin(2 * math.pi * y / n))) ** 3
            fina = max(0, math.sin(2 * d + 1.9 + 0.6 * math.sin(2 * math.pi * x / n))) ** 9
            img.set(x, y, [int(min(255, (e[i] * faixa * 0.8 + c[i] * (0.5 * faixa ** 2 + 0.6 * fina)) * forca)) for i in range(3)] + [255])
    return img


def rastro():
    """A fita do golpe: borda viva em cima, riscos no sentido do corte e sumindo embaixo."""
    img = nova(32, 16)
    for y in range(16):
        risco = 0.55 + 0.45 * _acaso(y, 3)
        for x in range(32):
            a = 1.0 if y < 2 else (1 - (y - 2) / 14.0) ** 1.3 * (risco if _acaso(int(x / 5), y, 6) < 0.8 else risco * 0.55)
            img.set(x, y, [255, 255, 255, int(255 * a)])
    return img


def neutros(gravar):
    """O desenho de acabamento de cada peça, em tons claros, para pintar com a cor de qualquer material."""
    marcas = {
        'helmet': ['....#......#....', '....##.##.##....', '.......##.......'], 'chestplate': ['..#..........#..', '...##......##...', '.....##..##.....', '.......##.......'],
        'leggings': ['....########....', '....#..##..#....', '.......##.......'], 'boots': ['..###......###..', '...#........#...'],
    }
    altura = {'helmet': 5, 'chestplate': 4, 'leggings': 2, 'boots': 7}
    for peca, linhas in marcas.items():
        img = nova(16, 16)
        for j, linha in enumerate(linhas):
            for x, ch in enumerate(linha):
                if ch == '#':
                    v = 255 - 28 * j
                    img.set(x, altura[peca] + j, [v, v, v, 255])
        gravar(img, 'item/%s_trim_neutral' % peca)


def espadas():
    import acos
    dragoes = ['poison', 'sculk', 'water', 'bacteria', 'ghost', 'wind', 'end']
    lista = [('dragonbone_sword_' + d, ELEMENTOS[d]) for d in dragoes] + [('dragonsteel_%s_sword' % d, ELEMENTOS[d]) for d in dragoes]
    return lista + [('transcendence_alloy_%s_sword' % f, v) for f, v in FORMAS.items()]


def contrato():
    return ['misc/sheen_' + n for n in list(ELEMENTOS) + list(FORMAS)] + ['particle/slash'] + \
           ['item/%s_trim_neutral' % p for p in ('helmet', 'chestplate', 'leggings', 'boots')]


def gerar_todos():
    for nome, (claro, escuro, mov) in espadas():
        caminho = os.path.join(arte.ASSETS, 'textures', 'item', nome + '.png')
        with open(caminho, 'rb') as f:
            img = read_png(f.read())
        arte.salvar(animar(img, claro, escuro, mov), 'item/' + nome)
        arte.GERADOS.pop()
        meta = {'animation': {'frametime': 2 if mov in ('raio', 'risco') else 3, 'interpolate': mov != 'raio'}}
        arte.salvar_bytes((json.dumps(meta, indent=2) + '\n').encode('utf-8'), 'textures/item/%s.png.mcmeta' % nome)
    for n, (claro, escuro, _) in ELEMENTOS.items():
        arte.salvar(reflexo(claro, escuro, 0.62), 'misc/sheen_' + n)
    for n, (claro, escuro, _) in FORMAS.items():
        arte.salvar(reflexo(claro, escuro if n != 'void' else '#8E93A6', 0.75), 'misc/sheen_' + n)
    arte.salvar(rastro(), 'particle/slash')
    neutros(arte.salvar)
