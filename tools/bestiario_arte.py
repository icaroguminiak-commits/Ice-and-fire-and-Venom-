"""Ilustrações dos dragões no bestiário, no estilo das do Ice and Fire: pixel art de perfil, com contorno escuro.

    python tools/bestiario_arte.py [pasta das fotos]

A matéria-prima são as fotos da vitrine (POISONDRAGONS_VITRINE=livro_, ver BookPortraits.java), a mesma cena no preto e no branco: da
diferença sai a transparência. O jato do sopro é desenhado aqui. Saída: assets/iceandfire/textures/gui/bestiary/venom_*.png (512x512,
o tamanho que o livro espera).
"""
import glob
import math
import multiprocessing
import os
import random
import sys

import pngio

RAIZ = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
SAIDA = os.path.join(RAIZ, 'src/main/resources/assets/iceandfire/textures/gui/bestiary')
ESPECIES = ('poison', 'sculk', 'water', 'bacteria', 'ghost', 'wind', 'end')
FORMAS = ('magma', 'permafrost', 'storm', 'decay', 'ether', 'abyssal', 'phyrexian', 'hollow', 'tornado', 'void')

W, H = 150, 122       # um dragão
SOPRO_W = 246         # o dragão soprando
PAPEL = (226, 204, 160)
CONTORNO = (24, 20, 22, 255)


def figura(nome):
    """(arquivo, u, v, largura, altura) de uma ilustração."""
    if nome in FORMAS:
        i = FORMAS.index(nome)
        return 'venom_forms_%d.png' % (i // 9), i % 9 % 3 * 170, i % 9 // 3 * 128, W, H
    especie, qual = nome.split('_')
    if qual == 'sopro':
        return 'venom_%s.png' % especie, 0, 256, SOPRO_W, H
    i = int(qual)
    return 'venom_%s.png' % especie, i % 2 * 170, i // 2 * 128, W, H


def recorta(preto, branco, celula):
    """Uma das quatro células da foto, já com transparência: lista de linhas de (r, g, b, a), cortada no dragão."""
    lw, lh = preto.w // 2, preto.h // 2
    x0, y0 = celula % 2 * lw, celula // 2 * lh
    linhas = []
    for y in range(y0, y0 + lh):
        linha = []
        for x in range(x0, x0 + lw):
            p, b = preto.get(x, y), branco.get(x, y)
            a = 1.0 - max(0, max(b[c] - p[c] for c in range(3))) / 255.0
            linha.append((p[0] / a, p[1] / a, p[2] / a, a) if a > 0.04 else (0, 0, 0, 0))
        linhas.append(linha)
    ys = [y for y, l in enumerate(linhas) if any(p[3] > 0.3 for p in l)]
    xs = [x for x in range(lw) if any(l[x][3] > 0.3 for l in linhas)]
    return [l[xs[0]:xs[-1] + 1] for l in linhas[ys[0]:ys[-1] + 1]]


def reduz(linhas):
    """Encolhe para caber em W x H (com a folga do contorno), com cores chapadas e bordas duras."""
    h, w = len(linhas), len(linhas[0])
    e = max(w / (W - 4.0), h / (H - 4.0))
    img = pngio.Image(W, H)
    dy = H - 2 - int(h / e)
    for y in range(int(h / e)):
        for x in range(int(w / e)):
            soma, peso, n = [0.0, 0.0, 0.0], 0.0, 0
            for sy in range(int(y * e), min(h, int((y + 1) * e) + 1)):
                for sx in range(int(x * e), min(w, int((x + 1) * e) + 1)):
                    r, g, b, a = linhas[sy][sx]
                    soma[0] += r * a
                    soma[1] += g * a
                    soma[2] += b * a
                    peso += a
                    n += 1
            if n and peso / n > 0.15:
                a = min(1.0, peso / n * 1.25)
                # o que é translúcido (as asas do fantasma) deixa ver o papel
                cor = [soma[c] / peso * a + PAPEL[c] * (1 - a) for c in range(3)]
                cor = [min(255, max(0, int(round(((c - 128) * 1.12 + 128) / 12.0) * 12))) for c in cor]
                img.set(x + 2, y + dy, cor + [255])
    limpa(img)
    return img


def limpa(img):
    """Tira os pedacinhos soltos, como um cristal que saiu cortado do dragão vizinho."""
    visto = set()
    for y in range(img.h):
        for x in range(img.w):
            if (x, y) in visto or not img.get(x, y)[3]:
                continue
            grupo, fila = [], [(x, y)]
            visto.add((x, y))
            while fila:
                cx, cy = fila.pop()
                grupo.append((cx, cy))
                for nx in range(max(0, cx - 1), min(img.w, cx + 2)):
                    for ny in range(max(0, cy - 1), min(img.h, cy + 2)):
                        if (nx, ny) not in visto and img.get(nx, ny)[3]:
                            visto.add((nx, ny))
                            fila.append((nx, ny))
            if len(grupo) < 40:
                for cx, cy in grupo:
                    img.set(cx, cy, (0, 0, 0, 0))


def contorna(img, opaco=200):
    borda = []
    for y in range(img.h):
        for x in range(img.w):
            if img.get(x, y)[3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if 0 <= x + dx < img.w and 0 <= y + dy < img.h and img.get(x + dx, y + dy)[3] >= opaco:
                        borda.append((x, y))
                        break
    for x, y in borda:
        img.set(x, y, CONTORNO)
    return img


def cola(folha, img, u, v):
    for y in range(img.h):
        for x in range(img.w):
            if img.get(x, y)[3]:
                folha.set(u + x, v + y, img.get(x, y))


CORES_SOPRO = {
    'poison': ((214, 236, 92), (150, 200, 48), (92, 140, 36)), 'sculk': ((160, 250, 250), (40, 190, 205), (10, 90, 110)),
    'water': ((226, 248, 255), (110, 196, 240), (48, 120, 200)), 'bacteria': ((255, 214, 236), (250, 96, 176), (190, 30, 120)),
    'ghost': ((214, 255, 250), (110, 226, 220), (120, 90, 210)), 'wind': ((255, 255, 255), (206, 220, 232), (140, 160, 182)),
    'end': ((250, 190, 255), (206, 80, 226), (110, 30, 150)),
}


def sopro(especie, dragao):
    img = pngio.Image(SOPRO_W, H)
    cola(img, dragao, 0, 0)
    # a boca: o ponto mais à direita do desenho
    mx, my = max(((x, y) for y in range(H) for x in range(W) if dragao.get(x, y)[3]), key=lambda p: (p[0], -p[1]))
    claro, medio, escuro = CORES_SOPRO[especie]
    sorte = random.Random(especie)
    fim = SOPRO_W - 4

    def ponto(x, y, cor):
        x, y = int(round(x)), int(round(y))
        if mx < x < SOPRO_W and 0 <= y < H:
            img.set(x, y, list(cor) + [255])

    def bola(cx, cy, r):
        for y in range(int(cy - r), int(cy + r) + 2):
            for x in range(int(cx - r), int(cx + r) + 2):
                d = math.hypot(x - cx, y - cy)
                if d <= r:
                    ponto(x, y, claro if math.hypot(x - cx + r / 3, y - cy + r / 3) < r * 0.45 else medio if d < r * 0.8 else escuro)

    comprimento = fim - mx
    if especie in ('poison', 'end'):
        for _ in range(70):
            t = sorte.random()
            bola(mx + 4 + t * (comprimento - 8), my + (sorte.random() - 0.5) * (4 + 22 * t), 1.5 + 4.5 * t * sorte.uniform(0.5, 1))
    elif especie == 'sculk':
        for k in range(7):
            t = (k + 0.6) / 7
            cx, r = mx + t * comprimento, 4 + 13 * t
            for a in range(0, 360, 3):
                x, y = cx + math.cos(math.radians(a)) * r * 0.32, my + math.sin(math.radians(a)) * r
                ponto(x, y, claro if k % 2 else medio)
                ponto(x + 1, y, escuro)
    elif especie == 'water':
        for x in range(mx + 1, fim):
            t = (x - mx) / float(comprimento)
            r = 2 + 3 * t + math.sin(x * 0.8)
            for y in range(int(my - r), int(my + r) + 1):
                ponto(x, y, claro if abs(y - my) < r * 0.4 else medio if abs(y - my) < r * 0.8 else escuro)
        for _ in range(30):
            t = sorte.uniform(0.5, 1)
            ponto(mx + t * comprimento, my + sorte.uniform(-14, 14) * t, medio)
    elif especie == 'bacteria':
        for x in range(mx + 1, fim):
            t = (x - mx) / float(comprimento)
            for y in (-1, 0, 1):
                ponto(x, my + y, claro)
            for fase in (0, math.pi):
                y = my + math.sin(x * 0.28 + fase) * (4 + 6 * t)
                ponto(x, y, medio)
                ponto(x, y + 1, escuro)
    elif especie == 'ghost':
        for t, r in ((0.18, 4), (0.45, 5.5), (0.82, 9)):
            cx = mx + t * comprimento
            bola(cx, my, r)
            for k in range(8):
                ponto(cx - r - 1 - k, my + math.sin(k) * 2, medio if k % 2 else escuro)
    elif especie == 'wind':
        for volta in range(3):
            for passo in range((fim - mx) * 6):
                x = mx + 1 + passo / 6.0
                t = (x - mx) / float(comprimento)
                s = x * 0.2 + volta * 2.1
                y = my + math.sin(s) * (3 + 16 * t)
                if math.cos(s) > -0.55:
                    ponto(x, y, claro if volta == 0 else medio)
                    ponto(x, y + 1, escuro)
    return contorna(img)


def quatro(trabalho):
    """Os dragões de um par de fotos (nome do arquivo no preto, no branco, quantos)."""
    fotos = []
    for caminho in trabalho[:2]:
        with open(caminho, 'rb') as f:
            fotos.append(pngio.read_png(f.read()))
    return [contorna(reduz(recorta(fotos[0], fotos[1], i))) for i in range(trabalho[2])]


def main():
    pasta = sys.argv[1] if len(sys.argv) > 1 else os.path.join(RAIZ, 'run/screenshots')
    os.makedirs(SAIDA, exist_ok=True)

    def foto(nome, fundo):
        return sorted(glob.glob(os.path.join(pasta, '*_livro_%s_%s.png' % (nome, fundo))), key=os.path.getmtime)[-1]

    folhas = {}
    trabalhos = []

    def poe(nome, img):
        arquivo, u, v, _, _ = figura(nome)
        cola(folhas.setdefault(arquivo, pngio.Image(512, 512)), img, u, v)

    for especie in ESPECIES:
        trabalhos.append((foto(especie, 'preto'), foto(especie, 'white'), 4))
    for i in range(3):
        trabalhos.append((foto('formas%d' % i, 'preto'), foto('formas%d' % i, 'white'), 2 if i == 2 else 4))
    with multiprocessing.Pool(4) as pool:
        prontos = pool.map(quatro, trabalhos)
    for especie, dragoes in zip(ESPECIES, prontos):
        for i, dragao in enumerate(dragoes):
            poe('%s_%d' % (especie, i), dragao)
            if i == 0:
                poe(especie + '_sopro', sopro(especie, dragao))
    for forma, dragao in zip(FORMAS, [d for grupo in prontos[len(ESPECIES):] for d in grupo]):
        poe(forma, dragao)
    for arquivo, folha in folhas.items():
        with open(os.path.join(SAIDA, arquivo), 'wb') as f:
            f.write(pngio.write_png(folha))
    print('%d folhas de ilustrações' % len(folhas))


if __name__ == '__main__':
    main()
