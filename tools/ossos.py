"""Ossos cristalizados: a folha de facetas de cada material (BoneMaterial), nas cores dos blocos e minérios do Minecraft.

As cores vêm das texturas do próprio jogo: de cada bloco saem os tons em ordem de luz, e as facetas são desenhadas com eles.
Metais são gravados com alfa 250 (o shader do mod os reflete); pedras, com 255. Também grava o mapa LabPBR (bones_s.png),
que o Iris/Oculus lê sozinho.

  python tools/ossos.py          grava as texturas e mostra a cor média de cada material (vai em BoneMaterial.java)
"""
import math
import os
import random

import pngio

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DESTINO = os.path.join(RAIZ, 'src/main/resources/assets/poisondragons/textures/models/dragon')
JOGO = os.path.expanduser('~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar')
CELULA = 16
COLUNAS = 4

# (id, blocos que dão as cores, metal, contraste) na ordem de BoneMaterial
MATERIAIS = [
    ('crystal', None, False, 1.0),
    ('quartz', ['quartz_block_bottom', 'nether_quartz_ore'], False, 1.0),
    ('amethyst', ['amethyst_block', 'budding_amethyst'], False, 1.0),
    ('prismarine', ['prismarine_bricks', 'dark_prismarine'], False, 1.0),
    ('coal', ['coal_block'], False, 1.25),
    ('copper', ['copper_block', 'raw_copper_block'], True, 1.0),
    ('iron', ['iron_block', 'raw_iron_block'], True, 1.0),
    ('gold', ['gold_block', 'raw_gold_block'], True, 1.0),
    ('redstone', ['redstone_block'], False, 1.15),
    ('lapis', ['lapis_block'], False, 1.1),
    ('emerald', ['emerald_block'], False, 1.0),
    ('diamond', ['diamond_block'], False, 1.0),
    ('netherite', ['netherite_block'], True, 1.2),
]


# blocos quase lisos: alguns tons a mais para as facetas aparecerem
EXTRA = {'quartz_block_bottom': [(196, 184, 176)] * 40 + [(214, 205, 197)] * 60,
         'coal_block': [(52, 52, 58)] * 50 + [(84, 85, 94)] * 25}


def luz(p):
    return 0.3 * p[0] + 0.59 * p[1] + 0.11 * p[2]


def paleta(blocos):
    """Os tons dos blocos, do mais escuro ao mais claro (a pedra em volta do minério fica de fora)."""
    if blocos is None:
        return [(v, v, v) for v in range(118, 256, 6)]
    tons = []
    for b in blocos:
        img = pngio.read_from_jar(JOGO, 'assets/minecraft/textures/block/%s.png' % b)
        px = [tuple(p[:3]) for p in img.px if p[3] > 200]
        if b.endswith('_ore'):
            px = [p for p in px if luz(p) > 150]
        tons += px
    tons += EXTRA.get(blocos[0], [])
    return sorted(tons, key=luz)


def tom(pal, f, contraste):
    f = min(1.0, max(0.0, 0.5 + (f - 0.5) * contraste))
    return pal[min(len(pal) - 1, int(f * len(pal)))]


def celula(pal, metal, contraste, semente):
    """Facetas compridas (a base fica embaixo, a ponta em cima), cortadas na diagonal, com a quina de cada uma acesa."""
    r = random.Random(semente)
    out = [[None] * CELULA for _ in range(CELULA)]
    x = 0
    while x < CELULA:
        larg = min(CELULA - x, r.choice([2, 3, 3, 4]))
        corte = r.randint(-4, 2)
        base = r.random()
        inclina = r.choice([-1, 1])
        for y in range(CELULA):
            for k in range(larg):
                faixa = (y + inclina * k - corte) // r_alt(semente, x)
                f = 0.28 + 0.44 * ((base + 0.37 * faixa) % 1.0)
                f += (0.5 - y / (CELULA - 1.0)) * 0.22                      # clareia rumo à ponta
                quebra = (y + inclina * k - corte) % r_alt(semente, x) == 0
                if k == 0:
                    f += 0.20
                elif quebra:
                    f += 0.30
                elif k == larg - 1:
                    f -= 0.16
                if metal:
                    f += 0.10 * math.sin((y + x * 0.7) * 1.9)
                out[y][x + k] = tom(pal, f, contraste)
        x += larg
    for _ in range(5 if not metal else 3):                                   # faíscas
        out[r.randrange(CELULA)][r.randrange(CELULA)] = tom(pal, 1.0, 1.0)
    return out


def com_detritos(cel, semente):
    """Netherita forjada dos detritos ancestrais: veios dos detritos (com os anéis do bloco) subindo pela base das facetas."""
    r = random.Random(semente * 31)
    detritos = celula(paleta(['ancient_debris_side', 'ancient_debris_top']), False, 1.1, semente + 5)
    limite = [9 + r.randint(-2, 3) for _ in range(CELULA)]
    for x in range(1, CELULA):
        limite[x] = (limite[x] + limite[x - 1]) // 2 + r.randint(-1, 1)
    for y in range(CELULA):
        for x in range(CELULA):
            if y >= limite[x] or (y >= limite[x] - 2 and (x + y) % 5 == 0):
                cel[y][x] = detritos[y][x]
    return cel


def r_alt(semente, x):
    return 5 + (semente * 7 + x * 3) % 4


def gerar():
    linhas = (len(MATERIAIS) + COLUNAS - 1) // COLUNAS
    n = COLUNAS * CELULA
    img = pngio.Image(n, n)
    mapa = pngio.Image(n, n)
    assert linhas * CELULA <= n
    for i, (nome, blocos, metal, contraste) in enumerate(MATERIAIS):
        cel = celula(paleta(blocos), metal, contraste, i + 11)
        if nome == 'netherite':
            cel = com_detritos(cel, i + 11)
        ox, oy = i % COLUNAS * CELULA, i // COLUNAS * CELULA
        soma = [0, 0, 0]
        for y in range(CELULA):
            for x in range(CELULA):
                c = cel[y][x]
                soma = [s + v for s, v in zip(soma, c)]
                img.set(ox + x, oy + y, [c[0], c[1], c[2], 250 if metal else 255])
                mapa.set(ox + x, oy + y, [205 if metal else 228, 255 if metal else 24, 0, 255])
        m = [round(s / CELULA ** 2) for s in soma]
        print('%-11s 0x%02X%02X%02X%s' % (nome, *m, '  metal' if metal else ''))
    os.makedirs(DESTINO, exist_ok=True)
    pngio.write_png(img, os.path.join(DESTINO, 'bones.png'))
    pngio.write_png(mapa, os.path.join(DESTINO, 'bones_s.png'))


if __name__ == '__main__':
    gerar()
