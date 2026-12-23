"""Ícones dos itens de genética, no estilo dos itens do jogo: 16x16, poucos tons por material (os mesmos do ouro, do
graveto, do vidro e da esmeralda do Minecraft), contorno escuro da cor do material e luz em cima, à esquerda.

- item/lineage_lens            lupa de ouro com cabo de graveto
- item/dna_verifier            mostrador redondo como o do relógio, com a dupla hélice sobre esmeralda
- item/gene_syringe            seringa vazia
- item/gene_sample             seringa cheia (sem o líquido)
- item/gene_sample_overlay     o líquido, claro: o jogo tinge com a cor do gene

Chamado por gerar_texturas.py (função gerar_todos).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import nova  # noqa: E402


def _hex(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


OURO = [_hex(c) for c in ('4a2a06', '8a4a0e', 'd68a16', 'f2c02e', 'fdf05a', 'fffbc8')]
GRAVETO = [_hex(c) for c in ('281e0b', '493615', '684e1e', '896727')]
VIDRO = [_hex(c) for c in ('2f4a5e', '6f97b3', 'a9cfe0', 'd3ecf4', 'ffffff')]
ESMERALDA = [_hex(c) for c in ('02280f', '06451c', '0b6a2c', '12913f', '17dd62', '82f6ad')]
FERRO = [_hex(c) for c in ('2b2b2b', '5e5e5e', '8f8f8f', 'c6c6c6', 'ffffff')]

DISCO = {14: [(4, 9), (2, 11), (1, 12), (1, 12), (0, 13), (0, 13), (0, 13), (0, 13), (0, 13), (0, 13), (1, 12), (1, 12), (2, 11), (4, 9)],
         12: [(3, 8), (1, 10), (1, 10), (0, 11), (0, 11), (0, 11), (0, 11), (0, 11), (0, 11), (1, 10), (1, 10), (3, 8)],
         10: [(3, 6), (1, 8), (1, 8), (0, 9), (0, 9), (0, 9), (0, 9), (1, 8), (1, 8), (3, 6)],
         8: [(2, 5), (1, 6), (0, 7), (0, 7), (0, 7), (0, 7), (1, 6), (2, 5)],
         6: [(1, 4), (0, 5), (0, 5), (0, 5), (0, 5), (1, 4)]}


def _disco(d, ox, oy):
    return {(ox + x, oy + y) for y, (a, b) in enumerate(DISCO[d]) for x in range(a, b + 1)}


def _tom(paleta, k):
    return list(paleta[max(0, min(len(paleta) - 1, int(k)))]) + [255]


def _aro(img, ox, oy, d):
    """Aro de ouro de um pixel com contorno: mais claro em cima, à esquerda. Devolve os pixels de dentro."""
    fora, ouro, dentro = _disco(d, ox, oy), _disco(d - 2, ox + 1, oy + 1), _disco(d - 4, ox + 2, oy + 2)
    c = d / 2.0 - 0.5
    for (x, y) in fora - ouro:
        img.set(x, y, _tom(OURO, 0 if (x - ox - c) + (y - oy - c) > -2 else 1))
    for (x, y) in ouro - dentro:
        s = (x - ox - c) + (y - oy - c)
        img.set(x, y, _tom(OURO, 5 if s < -d * 0.52 else 4 if s < -d * 0.15 else 3 if s < d * 0.25 else 2))
    return dentro


def lente():
    img = nova(16, 16)
    # cabo: graveto na diagonal, com a ponteira de ouro junto do aro
    for k, (x, y) in enumerate([(5, 10), (4, 11), (3, 12), (2, 13), (1, 14)]):
        img.set(x, y, _tom(GRAVETO, 3 if k % 2 else 2))
        img.set(x - 1, y, _tom(GRAVETO, 1))
        if y + 1 < 16:
            img.set(x, y + 1, _tom(GRAVETO, 0))
    img.set(0, 15, _tom(GRAVETO, 0))
    dentro = _aro(img, 5, 1, 10)
    for (x, y) in dentro:
        img.set(x, y, _tom(VIDRO, 2 if x + y > 16 else 3))
    for (x, y) in ((8, 4), (9, 3), (8, 5)):
        img.set(x, y, _tom(VIDRO, 4))
    for (x, y) in ((11, 8), (12, 7)):
        img.set(x, y, _tom(VIDRO, 1))
    # pupila de dragão no meio da lente
    for (x, y) in ((10, 4), (10, 5), (10, 6), (10, 7)):
        img.set(x, y, _tom(ESMERALDA, 1))
    for (x, y) in ((9, 5), (9, 6), (11, 5), (11, 6)):
        img.set(x, y, _tom(ESMERALDA, 4))
    img.set(5, 10, _tom(OURO, 3))
    img.set(4, 10, _tom(OURO, 1))
    img.set(5, 11, _tom(OURO, 0))
    return img


def verificador():
    img = nova(16, 16)
    dentro = _aro(img, 1, 1, 14)
    for (x, y) in dentro:
        img.set(x, y, _tom(ESMERALDA, 2 if x + y < 14 else 1))
    # dupla hélice na vertical: duas fitas que se cruzam e os degraus entre elas
    fita_a = [6, 5, 5, 6, 8, 9, 10, 10]
    fita_b = [15 - x for x in fita_a]
    claro, verde = _tom(OURO, 5), _tom(ESMERALDA, 4)
    for i, (a, b) in enumerate(zip(fita_a, fita_b)):
        y = 4 + i
        if i in (1, 6):
            for x in range(min(a, b) + 1, max(a, b)):
                img.set(x, y, _tom(ESMERALDA, 3))
        img.set(b, y, verde)
        img.set(a, y, claro)
    # pino e botão no alto, como num relógio de bolso
    img.set(7, 0, _tom(OURO, 4))
    img.set(8, 0, _tom(OURO, 3))
    img.set(6, 0, _tom(OURO, 1))
    img.set(9, 0, _tom(OURO, 1))
    return img


# Seringa na diagonal, agulha para cima e à direita (como as ferramentas). i/I = vidro, # = contorno do vidro, L = brilho,
# n/N = agulha, f/F = ferro, k = contorno do ferro, l = onde vai o líquido.
SERINGA = [
    '..............nN',
    '.............nN.',
    '............kn..',
    '.......k...kfk..',
    '......kfk.kFfk..',
    '.......kf#Ffk...',
    '.......#LlFk....',
    '......#Lllif....',
    '.....#Lllifk....',
    '...k#Lllif.k....',
    '..kfFllif.......',
    '...kFFif........',
    '..kfkfk.........',
    '.kfk.kfk........',
    'kFk...k.........',
    '.k..............']


def _seringa(cheia):
    cores = {'n': _tom(FERRO, 3), 'N': _tom(FERRO, 2), 'k': _tom(FERRO, 0), 'f': _tom(FERRO, 2), 'F': _tom(FERRO, 3),
             '#': _tom(VIDRO, 1), 'i': _tom(VIDRO, 1), 'L': _tom(VIDRO, 4), 'l': _tom(VIDRO, 2)}
    img = nova(16, 16)
    for y, linha in enumerate(SERINGA):
        for x, c in enumerate(linha):
            if c != '.':
                cor = list(cores[c])
                if c == 'l' and not cheia:
                    cor[3] = 150
                img.set(x, y, cor)
    return img


def liquido():
    img = nova(16, 16)
    for y, linha in enumerate(SERINGA):
        for x, c in enumerate(linha):
            if c == 'l':
                v = 255 if linha[x - 1] == 'L' else 205
                img.set(x, y, [v, v, v, 255])
    return img


def gerar_todos(gravar):
    gravar(lente(), 'item/lineage_lens')
    gravar(verificador(), 'item/dna_verifier')
    gravar(_seringa(False), 'item/gene_syringe')
    gravar(_seringa(True), 'item/gene_sample')
    gravar(liquido(), 'item/gene_sample_overlay')


if __name__ == '__main__':
    def _gravar(img, rel):
        arte.salvar(img, rel)
        print('gravado', rel)
    gerar_todos(_gravar)
