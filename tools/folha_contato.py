"""Folhas de contato (pré-visualização) das texturas geradas.

Uso: python tools/folha_contato.py [pasta_saida]
Gera items_sheet.png (itens + blocos, 4x) e models_sheet.png (armaduras, ovos, armadura do dragão, GUI)
na pasta de saída (padrão: ./build/assets-preview).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import nova, escalar, colar, decodificar  # noqa: E402

# Fonte 3x5 mínima para rótulos (cada caractere = 5 linhas de 3 bits)
_FONTE = {
    'a': '010101111101101', 'b': '110101110101110', 'c': '011100100100011', 'd': '110101101101110',
    'e': '111100110100111', 'f': '111100110100100', 'g': '011100101101011', 'h': '101101111101101',
    'i': '111010010010111', 'j': '001001001101010', 'k': '101101110101101', 'l': '100100100100111',
    'm': '101111111101101', 'n': '110101101101101', 'o': '010101101101010', 'p': '110101110100100',
    'q': '010101101110011', 'r': '110101110101101', 's': '011100010001110', 't': '111010010010010',
    'u': '101101101101111', 'v': '101101101101010', 'w': '101101111111101', 'x': '101101010101101',
    'y': '101101010010010', 'z': '111001010100111', '0': '111101101101111', '1': '010110010010111',
    '2': '110001010100111', '3': '110001010001110', '4': '101101111001001', '5': '111100110001110',
    '6': '011100111101111', '7': '111001010010010', '8': '111101111101111', '9': '111101111001110',
    '_': '000000000000111', '-': '000000111000000', '/': '001001010100100', '.': '000000000000010',
}


def texto(img, x, y, s, cor=(40, 40, 40, 255), escala=1):
    for ch in s.lower():
        bits = _FONTE.get(ch)
        if bits:
            for i, b in enumerate(bits):
                if b == '1':
                    for dy in range(escala):
                        for dx in range(escala):
                            px, py = x + (i % 3) * escala + dx, y + (i // 3) * escala + dy
                            if 0 <= px < img.w and 0 <= py < img.h:
                                img.px[py * img.w + px] = list(cor)
        x += 4 * escala


def xadrez(w, h, c1=(150, 150, 155, 255), c2=(135, 135, 140, 255), t=8):
    img = nova(w, h)
    for y in range(h):
        for x in range(w):
            img.px[y * w + x] = list(c1 if ((x // t) + (y // t)) % 2 == 0 else c2)
    return img


def folha(itens, caminho, escala=4, colunas=10, celula=None, rotulo=True, fundo=(138, 138, 142, 255)):
    """itens: lista de (rotulo, Image). Monta uma grade e grava em caminho."""
    if not itens:
        return
    mw = max(i.w for _, i in itens) * escala
    mh = max(i.h for _, i in itens) * escala
    cw, ch = celula or (mw + 8, mh + 16)
    cw = max(cw, mw + 8)
    linhas = (len(itens) + colunas - 1) // colunas
    W, H = colunas * cw + 8, linhas * ch + 8
    img = nova(W, H, fundo)
    for k, (nome, im) in enumerate(itens):
        cx, cy = 8 + (k % colunas) * cw, 8 + (k // colunas) * ch
        e = escalar(im, escala) if escala > 1 else im
        # fundo xadrez discreto atrás de cada textura para ver transparência
        colar(img, xadrez(e.w, e.h), cx, cy)
        colar(img, e, cx, cy)
        if rotulo:
            texto(img, cx, cy + e.h + 3, nome[:max(1, cw // 4 - 1)])
    arte.write_png(img, caminho)
    return caminho


def _ler(rel):
    caminho = os.path.join(arte.ASSETS, 'textures', *(rel + '.png').split('/'))
    with open(caminho, 'rb') as f:
        img = decodificar(f.read())
    # texturas animadas (faixa vertical): mostra só o primeiro quadro
    if img.h > img.w and img.h % img.w == 0 and img.w <= 32:
        img = arte.Image(img.w, img.w, [list(p) for p in img.px[:img.w * img.w]])
    return img


def _listar(sub):
    base = os.path.join(arte.ASSETS, 'textures', sub)
    if not os.path.isdir(base):
        return []
    return sorted(sub + '/' + f[:-4] for f in os.listdir(base) if f.endswith('.png'))


def main():
    saida = sys.argv[1] if len(sys.argv) > 1 else os.path.join(arte.RAIZ, 'build', 'assets-preview')
    os.makedirs(saida, exist_ok=True)
    itens = []
    for rel in _listar('item') + _listar('block') + _listar('particle') + _listar('mob_effect'):
        itens.append((rel.split('/')[-1], _ler(rel)))
    print(folha(itens, os.path.join(saida, 'items_sheet.png'), escala=4, colunas=12, celula=(112, 84)))

    modelos = []
    for rel in _listar('models/armor') + _listar('models/poisondragon'):
        im = _ler(rel)
        if im.w > 128:
            continue
        modelos.append((rel.split('/')[-1], im))
    print(folha(modelos, os.path.join(saida, 'models_sheet.png'), escala=3, colunas=6, celula=(200, 210)))

    grandes = []
    for rel in _listar('models/poisondragon'):
        im = _ler(rel)
        if im.w > 128:
            grandes.append((rel.split('/')[-1], im))
    print(folha(grandes, os.path.join(saida, 'dragon_sheet.png'), escala=1, colunas=3, celula=(520, 272)))

    gui = [(rel.split('/')[-1], _ler(rel)) for rel in _listar('gui')]
    print(folha(gui, os.path.join(saida, 'gui_sheet.png'), escala=2, colunas=2, celula=(520, 530)))


if __name__ == '__main__':
    main()
