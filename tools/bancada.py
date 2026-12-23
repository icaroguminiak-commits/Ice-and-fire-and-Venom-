"""Pilhas de carvão (ninho do dragão de bactéria), de ectoplasma (ninho do fantasma) , de prismarinho (ninho do de água) e de ferro (ninho do dos ventos), e a bancada de incisão genética.

Os geradores do projeto chamam este módulo (nomes, dados, modelos, texturas e textos), como extras.py e acos.py.
Sozinho, `python tools/bancada.py` regrava só as texturas daqui.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import Degrade, Ruido, clamp, lerp_cor, mapear, nova, tex_iaf  # noqa: E402

MOD = 'poisondragons'
PILHAS = {'coal_pile': 'minecraft:coal', 'ectoplasm_pile': 'iceandfire:ectoplasm', 'prismarine_pile': 'minecraft:prismarine_shard',
          'iron_pile': 'minecraft:iron_nugget', 'pearl_pile': 'minecraft:ender_pearl'}
BANCADA = 'gene_bench'


def blocos():
    return list(PILHAS) + [BANCADA]


# ============================================================================ dados

def dados(write):
    import extras
    import receitas as r

    def tag(caminho, valores):
        atual = []
        arquivo = os.path.join(extras.DATA, caminho)
        if os.path.isfile(arquivo):
            with open(arquivo, encoding='utf-8') as f:
                atual = json.load(f)['values']
        write(caminho, {'replace': False, 'values': atual + [v for v in valores if v not in atual]})

    # uma camada de carvão = um carvão
    r.shapeless(write, 'coal_pile', ['minecraft:coal', 'minecraft:coal'], 'coal_pile', 2, category='building')
    write('%s/loot_tables/blocks/coal_pile.json' % MOD, {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{
            'type': 'minecraft:item', 'name': 'minecraft:coal',
            'conditions': [{'condition': 'minecraft:block_state_property', 'block': MOD + ':coal_pile', 'properties': {'layers': str(n)}}],
            'functions': [{'function': 'minecraft:set_count', 'count': n}]} for n in range(1, 9)]}]})
    # o ectoplasma é raro: cada um rende duas camadas, e uma pilha devolve um a cada duas
    r.shapeless(write, 'ectoplasm_pile', ['iceandfire:ectoplasm'], 'ectoplasm_pile', 2, category='building')
    entradas = []
    for n in range(2, 9):
        entradas.append({'type': 'minecraft:item', 'name': 'iceandfire:ectoplasm',
                         'conditions': [{'condition': 'minecraft:block_state_property', 'block': MOD + ':ectoplasm_pile',
                                         'properties': {'layers': str(n)}}],
                         'functions': [{'function': 'minecraft:set_count', 'count': n // 2}]})
    impar = [{'condition': 'minecraft:any_of', 'terms': [
        {'condition': 'minecraft:block_state_property', 'block': MOD + ':ectoplasm_pile', 'properties': {'layers': str(n)}}
        for n in (1, 3, 5, 7)]}, {'condition': 'minecraft:random_chance', 'chance': 0.5}]
    write('%s/loot_tables/blocks/ectoplasm_pile.json' % MOD, {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': entradas},
                  {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'iceandfire:ectoplasm'}], 'conditions': impar}]})
    # prismarinho: um fragmento por camada e, às vezes, um cristal
    r.shapeless(write, 'prismarine_pile', ['minecraft:prismarine_shard', 'minecraft:prismarine_shard'], 'prismarine_pile', 2,
                category='building')
    write('%s/loot_tables/blocks/prismarine_pile.json' % MOD, {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{
            'type': 'minecraft:item', 'name': 'minecraft:prismarine_shard',
            'conditions': [{'condition': 'minecraft:block_state_property', 'block': MOD + ':prismarine_pile', 'properties': {'layers': str(n)}}],
            'functions': [{'function': 'minecraft:set_count', 'count': n}]} for n in range(1, 9)]},
            {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:prismarine_crystals'}],
             'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.3}]}]})
    # ferro: duas pepitas por camada e, numa pilha alta, às vezes um ferro bruto
    r.shapeless(write, 'iron_pile', ['minecraft:iron_nugget'] * 4, 'iron_pile', 2, category='building')
    write('%s/loot_tables/blocks/iron_pile.json' % MOD, {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{
            'type': 'minecraft:item', 'name': 'minecraft:iron_nugget',
            'conditions': [{'condition': 'minecraft:block_state_property', 'block': MOD + ':iron_pile', 'properties': {'layers': str(n)}}],
            'functions': [{'function': 'minecraft:set_count', 'count': 2 * n}]} for n in range(1, 9)]},
            {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:raw_iron'}],
             'conditions': [{'condition': 'minecraft:any_of', 'terms': [
                 {'condition': 'minecraft:block_state_property', 'block': MOD + ':iron_pile', 'properties': {'layers': str(n)}}
                 for n in range(6, 9)]}, {'condition': 'minecraft:random_chance', 'chance': 0.3}]}]})
    tag('minecraft/tags/blocks/mineable/shovel.json', [MOD + ':' + p for p in PILHAS])

    r.shaped(write, BANCADA, ['VSV', 'GEG', 'PPP'], {
        'V': {'tag': 'forge:glass'}, 'S': 'gene_syringe', 'G': {'tag': 'forge:ingots/gold'}, 'E': {'tag': 'forge:gems/emerald'},
        'P': {'tag': 'minecraft:planks'}}, BANCADA)
    write('%s/loot_tables/blocks/%s.json' % (MOD, BANCADA), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': MOD + ':' + BANCADA}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    tag('minecraft/tags/blocks/mineable/axe.json', [MOD + ':' + BANCADA])


# ============================================================================ modelos

def _caixa(de, ate, faces, giro=None):
    e = {'from': de, 'to': ate, 'faces': {f: {'uv': uv, 'texture': '#' + t} for f, (t, uv) in faces.items()}}
    if giro:
        e['rotation'] = giro
    return e


def _pecas(de, ate, uv, giro=None):
    """Caixa miúda com a mesma amostra do atlas de peças em todas as faces."""
    return _caixa(de, ate, {f: ('parts', uv) for f in ('north', 'south', 'east', 'west', 'up', 'down')}, giro)


# amostras do atlas de peças (em pixels de um atlas 16x16)
LATAO, LATAO_ESC, VIDRO, FERRO = [0, 0, 4, 4], [4, 0, 8, 4], [8, 0, 12, 4], [12, 0, 16, 4]
VERDE, ROXO, ROSA, AZUL = [0, 4, 4, 8], [4, 4, 8, 8], [8, 4, 12, 8], [12, 4, 16, 8]
VELUDO, PAPEL, AGULHA = [0, 8, 8, 16], [8, 8, 16, 12], [8, 12, 16, 16]


def modelos(g):
    for pilha in PILHAS:
        alturas = {}
        for n in range(1, 9):
            h = 2 * n
            d = g.iaf_json('models/block/goldpile_height%d.json' % h)
            if 'parent' in d:
                d['parent'] = g._vanilla(d['parent'])
            d['textures'] = {k: '%s:block/%s' % (MOD, pilha) for k in d['textures']}
            g.gravar_json(d, 'models/block/%s_height%d.json' % (pilha, h))
            alturas['layers=%d' % n] = '%s_height%d' % (pilha, h)
        g.estado(pilha, alturas)
        g.item_de_bloco(pilha, pilha + '_height2')

    e = [
        # gabinete e tampo
        _caixa([1, 0, 1], [15, 10, 15], {'north': ('front', [1, 6, 15, 16]), 'south': ('side', [1, 6, 15, 16]),
                                       'east': ('side', [1, 6, 15, 16]), 'west': ('side', [1, 6, 15, 16]), 'down': ('bottom', [1, 1, 15, 15])}),
        _caixa([0, 10, 0], [16, 13, 16], {'north': ('side', [0, 0, 16, 3]), 'south': ('side', [0, 0, 16, 3]), 'east': ('side', [0, 0, 16, 3]),
                                        'west': ('side', [0, 0, 16, 3]), 'up': ('top', [0, 0, 16, 16]), 'down': ('bottom', [0, 0, 16, 16])}),
        # berço do ovo: almofada de veludo num aro de latão, com quatro garras
        _pecas([4, 13, 5], [10, 13.6, 11], VELUDO),
        _pecas([3.5, 13, 4.5], [10.5, 14, 5.2], LATAO), _pecas([3.5, 13, 10.8], [10.5, 14, 11.5], LATAO),
        _pecas([3.5, 13, 5.2], [4.2, 14, 10.8], LATAO), _pecas([9.8, 13, 5.2], [10.5, 14, 10.8], LATAO),
    ]
    for x, z in ((3.6, 4.6), (9.6, 4.6), (3.6, 10.6), (9.6, 10.6)):
        e.append(_pecas([x, 14, z], [x + 0.8, 16, z + 0.8], LATAO_ESC))
    e += [
        # coluna e braço com a seringa apontada para o berço
        _pecas([6, 13, 12.6], [8, 14, 14.6], LATAO_ESC), _pecas([6.5, 14, 13.1], [7.5, 24, 14.1], LATAO),
        _pecas([6.2, 23, 6.6], [7.8, 24.2, 14.4], LATAO_ESC), _pecas([6, 21.6, 12.4], [8, 22.6, 14.8], LATAO),
        _pecas([6, 20, 7], [8, 23, 9], VIDRO), _pecas([6.4, 20.2, 7.4], [7.6, 22, 8.6], VERDE),
        _pecas([6.3, 24.2, 7.3], [7.7, 25.2, 8.7], FERRO), _pecas([6.6, 19.2, 7.6], [7.4, 20, 8.4], FERRO),
        _pecas([6.85, 17.4, 7.85], [7.15, 19.2, 8.15], AGULHA),
        # estante de frascos
        _pecas([11.6, 13, 3.4], [14.8, 13.8, 13], LATAO_ESC), _pecas([11.6, 15.6, 3.4], [14.8, 16, 13], LATAO),
        _pecas([11.6, 13.8, 3.4], [12.2, 15.6, 4], LATAO), _pecas([14.2, 13.8, 3.4], [14.8, 15.6, 4], LATAO),
        _pecas([11.6, 13.8, 12.4], [12.2, 15.6, 13], LATAO), _pecas([14.2, 13.8, 12.4], [14.8, 15.6, 13], LATAO),
    ]
    for i, cor in enumerate((ROXO, VERDE, ROSA, AZUL)):
        z = 4.4 + i * 2.1
        e.append(_pecas([12.4, 13.8, z], [14, 17.6, z + 1.6], VIDRO))
        e.append(_pecas([12.65, 13.9, z + 0.25], [13.75, 15.4 + (i * 7 % 3) * 0.6, z + 1.35], cor))
    # caderno de anotações, meio torto
    e.append(_pecas([0.8, 13, 1.2], [4.4, 13.4, 3.8], PAPEL, {'origin': [2.6, 13, 2.5], 'axis': 'y', 'angle': 22.5}))
    g.gravar_json({'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': True, 'textures': {
        'particle': '%s:block/gene_bench_side' % MOD, 'top': '%s:block/gene_bench_top' % MOD, 'side': '%s:block/gene_bench_side' % MOD,
        'front': '%s:block/gene_bench_front' % MOD, 'bottom': '%s:block/gene_bench_bottom' % MOD, 'parts': '%s:block/gene_bench_parts' % MOD},
        'elements': e,
        'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, -2, 0], 'scale': [0.52, 0.52, 0.52]}}}, 'models/block/gene_bench.json')
    g.gravar_json({'variants': {'facing=' + f: dict({'model': '%s:block/gene_bench' % MOD}, **({'y': y} if y else {}))
                                for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}}, 'blockstates/gene_bench.json')
    g.item_de_bloco('gene_bench')


# ============================================================================ texturas

def _hex(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


MADEIRA = [_hex(c) for c in ('2a1a0c', '3a2512', '4a3118', '5a3d20', '6b4a28')]
OURO = [_hex(c) for c in ('4a2a06', '8a4a0e', 'd68a16', 'f2c02e', 'fdf05a', 'fffbc8')]
ESMERALDA = [_hex(c) for c in ('02280f', '06451c', '0b6a2c', '12913f', '17dd62', '82f6ad')]


def _tabuas(w, h, semente, altura=4, escuro=0):
    """Tábuas escuras na horizontal, com emendas e veios."""
    img, rn = nova(w, h), Ruido(semente)
    for y in range(h):
        fila = y // altura
        emenda = (fila * 7 + 3) % w
        for x in range(w):
            k = 2.3 + (rn.valor(x * 0.28 + fila * 11, y * 1.4) - 0.5) * 2.6 + (rn.aleat(x, y) - 0.5) * 0.7
            if y % altura == altura - 1 or x == emenda:
                k = 0.4
            elif y % altura == 0:
                k += 0.6
            img.set(x, y, list(MADEIRA[int(clamp(k - escuro, 0, 4))]) + [255])
    return img


def _moldura(img, x0, y0, x1, y1):
    for x in range(x0, x1 + 1):
        img.set(x, y0, list(OURO[4 if x % 5 else 5]) + [255])
        img.set(x, y1, list(OURO[2]) + [255])
    for y in range(y0, y1 + 1):
        img.set(x0, y, list(OURO[3]) + [255])
        img.set(x1, y, list(OURO[1]) + [255])


def tampo():
    img = _tabuas(16, 16, 71)
    _moldura(img, 0, 0, 15, 15)
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        img.set(x, y, list(OURO[2]) + [255])
    return img


def lateral():
    img = _tabuas(16, 16, 72)
    # filete de latão na borda do tampo (linhas 0 a 2) e pés
    for x in range(16):
        img.set(x, 0, list(OURO[4 if x % 4 else 3]) + [255])
        img.set(x, 1, list(MADEIRA[3]) + [255])
        img.set(x, 2, list(OURO[1]) + [255])
    for y in range(6, 16):
        for x in (1, 14):
            img.set(x, y, list(MADEIRA[0 if y % 4 == 3 else 1]) + [255])
    return img


def frente():
    """Duas gavetas à esquerda e um vidro com a dupla hélice acesa à direita."""
    img = lateral()
    for (y0, y1) in ((7, 10), (12, 15)):
        for y in range(y0, y1 + 1):
            for x in range(2, 8):
                borda = y in (y0, y1) or x in (2, 7)
                img.set(x, y, list(MADEIRA[1 if borda else 4 if y == y0 + 1 else 3]) + [255])
        img.set(4, y0 + 2, list(OURO[4]) + [255])
        img.set(5, y0 + 2, list(OURO[3]) + [255])
    _moldura(img, 8, 6, 13, 15)
    for y in range(7, 15):
        for x in range(9, 13):
            img.set(x, y, list(ESMERALDA[0 if (x + y) % 5 else 1]) + [255])
        s = int(round(1.5 + 1.5 * math.sin((y - 7) * 0.9)))
        img.set(9 + 3 - s, y, list(ESMERALDA[3]) + [255])
        img.set(9 + s, y, list(ESMERALDA[5]) + [255])
    return img


def pecas():
    """Atlas 16x16 das peças miúdas (ver as amostras LATAO, VIDRO, VERDE... acima)."""
    img, rn = nova(16, 16), Ruido(73)

    def bloco(uv, cores, brilho=None):
        x0, y0, x1, y1 = uv
        for y in range(y0, y1):
            for x in range(x0, x1):
                k = clamp(0.62 - (y - y0) / (y1 - y0) * 0.5 + (rn.aleat(x, y) - 0.5) * 0.5)
                img.set(x, y, list(cores[min(len(cores) - 1, int(k * len(cores)))]) + [255])
        if brilho:
            img.set(x0, y0, list(brilho) + [255])

    bloco(LATAO, OURO[2:5], OURO[5])
    bloco(LATAO_ESC, OURO[1:4])
    bloco(FERRO, [_hex(c) for c in ('5e5e5e', '8f8f8f', 'c6c6c6')], (255, 255, 255))
    bloco(VERDE, ESMERALDA[3:], ESMERALDA[5])
    bloco(ROXO, [_hex(c) for c in ('5a1e96', '7c34c4', 'a45cf0')], _hex('d9b0ff'))
    bloco(ROSA, [_hex(c) for c in ('b02468', 'e0287c', 'ff6bb0')], _hex('ffd0e6'))
    bloco(AZUL, [_hex(c) for c in ('1c5aa8', '2f86d8', '66c0ff')], _hex('d0f0ff'))
    bloco(VELUDO, [_hex(c) for c in ('3a0a20', '541030', '701a42')])
    bloco(PAPEL, [_hex(c) for c in ('cdb98a', 'e2d2a6', 'f3e8c6')])
    for x in range(PAPEL[0] + 1, PAPEL[2] - 1):
        img.set(x, PAPEL[1] + 1 + (x % 2), list(_hex('6b5a3a')) + [255])
    bloco(AGULHA, [_hex(c) for c in ('8f8f8f', 'c6c6c6', 'ffffff')])
    # vidro: só o contorno e um reflexo (o recorte deixa ver o líquido)
    x0, y0, x1, y1 = VIDRO
    for y in range(y0, y1):
        for x in range(x0, x1):
            borda = x in (x0, x1 - 1) or y == y0
            if borda:
                img.set(x, y, list(_hex('d3ecf4' if x == x0 else '9fc4d6')) + [255])
            else:
                img.set(x, y, [0, 0, 0, 0])
    return img


def pilha_carvao():
    deg = Degrade([(0.0, (6, 6, 8)), (0.35, (20, 20, 23)), (0.65, (38, 38, 43)), (0.88, (66, 67, 74)), (1.0, (128, 132, 142))])
    return mapear(tex_iaf('block/goldpile'), deg, gama=1.25)


def pilha_ectoplasma():
    """Gosma do ectoplasma do Ice and Fire: montes arredondados no verde pálido do item, alguns puxando para o verde-piscina
    e o azul do dragão fantasma, com um brilho molhado em cima de cada um."""
    img, rn = nova(16, 16), Ruido(74)
    tons = [Degrade([(0.0, _hex('24503f')), (0.3, _hex('3f7d5f')), (0.6, _hex('74b592')), (0.85, _hex('a9d9bd')), (1.0, _hex('e6fff3'))]),
            Degrade([(0.0, _hex('1f4f55')), (0.3, _hex('38808a')), (0.6, _hex('66bcb8')), (0.85, _hex('a2e2d8')), (1.0, _hex('e8fffb'))]),
            Degrade([(0.0, _hex('2c4a6a')), (0.3, _hex('48749a')), (0.6, _hex('7cabc8')), (0.85, _hex('b2d8e6')), (1.0, _hex('eefaff'))])]
    montes = []
    for gy in range(4):
        for gx in range(3):
            i = gy * 3 + gx
            montes.append(((gx + 0.5 * (gy % 2) + 0.25 + 0.5 * rn.aleat(i, 1)) * 16 / 3, (gy + 0.25 + 0.5 * rn.aleat(i, 2)) * 4,
                           2.7 + 1.0 * rn.aleat(i, 3), 0 if i % 4 else 1 + i // 4 % 2))
    for y in range(16):
        for x in range(16):
            alto, tom, brilho = 0.0, 0, 0.0
            for mx, my, r, t in montes:
                # a textura se repete: a distância dá a volta
                dx = (x + 0.5 - mx + 8) % 16 - 8
                dy = (y + 0.5 - my + 8) % 16 - 8
                h = 1.0 - (dx * dx + dy * dy) / (r * r)
                if h > alto:
                    luz = 0.5 - (dx * 0.45 + dy * 0.75) / r * 0.5
                    alto, tom, brilho = h, t, 0.28 * h ** 0.5 + 0.62 * luz
                    if abs(dx + r * 0.3) < 0.6 and abs(dy + r * 0.45) < 0.6:
                        brilho = 1.0
            img.set(x, y, list(tons[tom](clamp(brilho))) + [255])
    return img


def pilha_prismarinho():
    """Fragmentos de prismarinho amontoados: o verde-azulado do bloco, com as quinas claras dos fragmentos e alguns
    cristais acesos, como os das lanternas do mar."""
    deg = Degrade([(0.0, _hex('173d3c')), (0.3, _hex('2b6862')), (0.55, _hex('4e9a8c')), (0.8, _hex('86c7b4')), (1.0, _hex('d2f2e6'))])
    img, rn = mapear(tex_iaf('block/goldpile'), deg, gama=1.1), Ruido(86)
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.get(x, y)
            if a and r + g + b > 470 and rn.aleat(x * 16 + y, 4) < 0.45:
                img.set(x, y, list(_hex('f4fff6')) + [255])
            elif a and rn.aleat(x * 16 + y, 5) < 0.06:
                img.set(x, y, list(_hex('bfe9ff')) + [255])
    return img


def pilha_ferro():
    """Pepitas de ferro amontoadas, no cinza claro do lingote, com um ou outro ferro bruto alaranjado no meio."""
    deg = Degrade([(0.0, _hex('2f3338')), (0.3, _hex('62686e')), (0.55, _hex('979da3')), (0.8, _hex('cfd3d6')), (1.0, _hex('ffffff'))])
    img, rn = mapear(tex_iaf('block/goldpile'), deg, gama=1.05), Ruido(93)
    bruto = Degrade([(0.0, _hex('4a3527')), (0.5, _hex('a7795c')), (1.0, _hex('e8c4a6'))])
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.get(x, y)
            if a and rn.aleat(x // 3 + 40, y // 3 + 7) < 0.13:
                img.set(x, y, list(bruto(clamp((r + g + b) / 765.0))) + [255])
    return img


def gerar_todos(gravar):
    gravar(pilha_carvao(), 'block/coal_pile')
    gravar(pilha_ectoplasma(), 'block/ectoplasm_pile')
    gravar(pilha_prismarinho(), 'block/prismarine_pile')
    gravar(pilha_ferro(), 'block/iron_pile')
    gravar(tampo(), 'block/gene_bench_top')
    gravar(lateral(), 'block/gene_bench_side')
    gravar(frente(), 'block/gene_bench_front')
    gravar(_tabuas(16, 16, 75, escuro=1), 'block/gene_bench_bottom')
    gravar(pecas(), 'block/gene_bench_parts')


if __name__ == '__main__':
    gerar_todos(lambda img, rel: arte.salvar(img, rel))
    print('%d texturas' % len(arte.GERADOS))
