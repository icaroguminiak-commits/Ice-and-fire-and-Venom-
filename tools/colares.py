"""Comidas lendárias (mais mutações na próxima ninhada) e colares de dragão (o slot novo da tela do dragão).

Os geradores do projeto chamam este módulo (nomes, dados, modelos, texturas e textos), como bancada.py.
Sozinho, `python tools/colares.py` regrava só as texturas daqui.

A coleira dos itens e do modelo 3D é cinza: o jogo a tinge com a cor do couro (ou do corante), como a armadura de couro.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import Degrade, Ruido, clamp, colar, mapear, nova, tex_iaf  # noqa: E402

MOD = 'poisondragons'
COMIDAS = ['mutagenic_meal', 'chimera_stew', 'hydra_feast']
TIPOS = ['collar', 'collar_bell', 'collar_pendant', 'collar_totem', 'collar_bulwark', 'collar_fury', 'collar_vitality', 'collar_wind']
# pedra do pingente -> item da receita (a cor fica em ItemDragonCollar.Gem)
PEDRAS = {'amethyst': 'minecraft:amethyst_shard', 'emerald': 'minecraft:emerald', 'diamond': 'minecraft:diamond',
          'lapis': 'minecraft:lapis_lazuli', 'quartz': 'minecraft:quartz', 'sapphire': 'iceandfire:sapphire_gem',
          'prismarine': 'minecraft:prismarine_crystals', 'redstone': 'minecraft:redstone'}


def itens():
    return COMIDAS + TIPOS


def contrato():
    return (['item/' + n for n in itens()] + ['item/collar_band', 'item/collar_pendant_cap', 'entity/dragon_collar', 'gui/collar_slot'])


# ============================================================================ dados

def dados(write):
    import receitas as r

    r.shapeless(write, 'mutagenic_meal', ['iceandfire:dragon_meal', 'iceandfire:ambrosia', 'iceandfire:pixie_dust',
                                          'iceandfire:cockatrice_eye'], 'mutagenic_meal')
    r.shapeless(write, 'chimera_stew', ['mutagenic_meal', 'iceandfire:siren_tear', 'iceandfire:sea_serpent_fang',
                                        'iceandfire:hippocampus_fin', 'minecraft:bowl'], 'chimera_stew')
    r.shapeless(write, 'hydra_feast', ['chimera_stew', 'iceandfire:hydra_heart', 'iceandfire:cyclops_eye',
                                       'iceandfire:deathworm_egg_giant'], 'hydra_feast')

    r.shaped(write, 'collar', [' L ', 'L L', ' N '], {'L': 'minecraft:leather', 'N': {'tag': 'forge:nuggets/iron'}}, 'collar')

    def troca(nome, extras, resultado=None, nbt=None):
        """Coleira + o que pende dela; a cor do couro passa adiante (poisondragons:collar_shapeless)."""
        saida = {'item': '%s:%s' % (MOD, resultado or nome)}
        if nbt:
            saida['nbt'] = nbt
        write('%s/recipes/%s.json' % (MOD, nome), {
            'type': MOD + ':collar_shapeless', 'category': 'equipment',
            'ingredients': [r.item('collar')] + [v if isinstance(v, dict) else r.item(v) for v in extras], 'result': saida})

    troca('collar_bell', [{'tag': 'forge:ingots/gold'}, {'tag': 'forge:nuggets/iron'}])
    for pedra, item in PEDRAS.items():
        troca('collar_pendant_' + pedra, [item], 'collar_pendant', '{Gem:"%s"}' % pedra)
    troca('collar_totem', ['minecraft:totem_of_undying'])
    troca('collar_bulwark', ['minecraft:shield', 'minecraft:diamond', 'minecraft:diamond'])
    troca('collar_fury', ['iceandfire:troll_tusk', 'minecraft:blaze_powder', 'minecraft:blaze_powder'])
    troca('collar_vitality', ['minecraft:golden_apple', 'minecraft:glistering_melon_slice', 'minecraft:glistering_melon_slice'])
    troca('collar_wind', ['iceandfire:amphithere_feather', 'iceandfire:amphithere_feather', 'minecraft:phantom_membrane'])


# ============================================================================ modelos

def modelos(g):
    for n in COMIDAS:
        g.item_simples(n)
    for n in TIPOS:
        texturas = {'layer0': '%s:item/collar_band' % MOD, 'layer1': '%s:item/%s' % (MOD, n)}
        if n == 'collar_pendant':
            texturas['layer2'] = '%s:item/collar_pendant_cap' % MOD
        g.gravar_json({'parent': 'minecraft:item/generated', 'textures': texturas}, 'models/item/%s.json' % n)


# ============================================================================ texturas

def _hex(h):
    return arte.rgb(int(h.lstrip('#'), 16))


def _p(img, x, y, cor, a=255):
    if 0 <= x < img.w and 0 <= y < img.h:
        img.set(x, y, list(cor[:3]) + [a])


def _desenho(linhas, cores, img=None, ox=0, oy=0):
    """Pixel art por caracteres: cada letra é uma cor do dicionário; '.' é vazio."""
    img = img or nova(16, 16)
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != '.':
                _p(img, ox + x, oy + y, cores[c])
    return img


FERRO = {'a': _hex('3b3f45'), 'b': _hex('6d737c'), 'c': _hex('a6adb6'), 'd': _hex('dfe4ea'), 'e': _hex('ffffff')}
OURO = {'a': _hex('6b3d06'), 'b': _hex('b3700f'), 'c': _hex('e8a91e'), 'd': _hex('fbd649'), 'e': _hex('fff6b8')}


def racao():
    """A ração de dragão do Ice and Fire, tomada por uma mutação: a carne roxa, com veias verde-limão e faíscas."""
    deg = Degrade([(0.0, _hex('1b0626')), (0.3, _hex('4a1468')), (0.55, _hex('7e2aa2')), (0.8, _hex('b65bd6')), (1.0, _hex('e8b4f4'))])
    base = tex_iaf('item/dragon_meal')
    img = mapear(base, deg, gama=1.05, filtro=lambda p: arte.saturacao(p) > 0.18)
    rn = Ruido(31)
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.get(x, y)
            if not a or arte.saturacao((r, g, b)) < 0.18:
                continue
            if rn.fbm(x * 0.55, y * 0.55) > 0.7:
                _p(img, x, y, _hex('b6f23a'))
            elif rn.aleat(x * 16 + y, 3) < 0.05:
                _p(img, x, y, _hex('f3ffb0'))
    for x, y in [(2, 3), (13, 2), (12, 12)]:
        _p(img, x, y, _hex('e8ff8a'))
    return img


def ensopado():
    """O ensopado do Ice and Fire com caldo verde-mar (lágrima de sereia), uma presa de serpente marinha e uma nadadeira."""
    img = tex_iaf('item/fire_stew')
    deg = Degrade([(0.0, _hex('063a3a')), (0.35, _hex('0f6f6a')), (0.65, _hex('22b3a0')), (0.85, _hex('6fe6cf')), (1.0, _hex('d4fff3'))])
    caldo = lambda p: p[0] > p[2] + 40 and p[0] > 120  # noqa: E731  (o laranja do caldo; a tigela é marrom escuro)
    img = mapear(img, deg, gama=0.9, filtro=caldo)
    _desenho(['...e',
              '..dd',
              '.dc.',
              'cb..'], {'b': _hex('9a948a'), 'c': _hex('d9d2c3'), 'd': _hex('f1ebde'), 'e': _hex('ffffff')}, img, 9, 2)
    _desenho(['b...',
              'cb..',
              'dcb.'], {'b': _hex('2c5c9c'), 'c': _hex('4f86cf'), 'd': _hex('8ec0f4')}, img, 3, 4)
    for x, y in [(6, 6), (10, 7), (5, 8)]:
        _p(img, x, y, _hex('e9fffb'))
    return img


def banquete():
    """O coração de hidra do Ice and Fire num prato de ouro, com faíscas: o banquete mais forte."""
    img = nova(16, 16)
    # borda de trás do prato
    for x in range(1, 15):
        _p(img, x, 11, OURO['b'])
    colar(img, tex_iaf('item/hydra_heart'), 0, -2)
    prato = ['.abbbbbbbbbbbba.',
             'acddddddddddddca',
             '.abcccccccccccb.',
             '..aabbbbbbbbaa..']
    _desenho(prato, OURO, img, 0, 12)
    for x, y, c in [(1, 2, 'e'), (14, 4, 'd'), (2, 8, 'd'), (13, 9, 'e')]:
        _p(img, x, y, OURO[c])
    return img


def coleira_item():
    """A coleira, vista de cima e de lado, em cinza (tingida pelo jogo), com pespontos claros."""
    img = nova(16, 16)
    for y in range(16):
        for x in range(16):
            dx, dy = (x + 0.5 - 8) / 6.6, (y + 0.5 - 6.5) / 4.6
            d = dx * dx + dy * dy
            dx2, dy2 = (x + 0.5 - 8) / 4.4, (y + 0.5 - 6.5) / 2.6
            if d <= 1.0 and dx2 * dx2 + dy2 * dy2 > 1.0:
                frente = y + 0.5 > 6.5
                v = 0.92 if frente else 0.66
                if d > 0.82:
                    v -= 0.22
                img.set(x, y, [int(255 * v)] * 3 + [255])
    # pespontos na frente
    for x in range(3, 14, 2):
        y = int(6.5 + 3.2 * (1 - ((x + 0.5 - 8) / 6.0) ** 2) ** 0.5)
        if img.get(x, y)[3]:
            _p(img, x, y, (255, 255, 255))
    return img


def _argola(img, x=7, y=10):
    _desenho(['bc',
              'ab'], FERRO, img, x, y)


def pingentes():
    """O que pende de cada coleira (sem tinta), na camada de cima do item."""
    out = {}
    img = nova(16, 16)
    _argola(img)
    _desenho(['abba', 'bcdb', 'bcca', '.aa.'], FERRO, img, 6, 12)
    out['collar'] = img

    img = nova(16, 16)
    _desenho(['.bc.', '.cd.', 'bcde', 'bccd', 'abbc', '.aa.'], OURO, img, 6, 10)
    _p(img, 7, 15, _hex('2a1a06'))
    _p(img, 8, 15, _hex('2a1a06'))
    out['collar_bell'] = img

    img = nova(16, 16)  # a pedra, em cinza: o jogo pinta com a cor dela
    _desenho(['..c..', '.cde.', 'bcdde', '.bcd.', '..b..'], {'b': (120, 120, 120), 'c': (180, 180, 180), 'd': (225, 225, 225),
                                                           'e': (255, 255, 255)}, img, 6, 11)
    out['collar_pendant'] = img
    cap = nova(16, 16)
    _desenho(['bc', 'ab'], FERRO, cap, 7, 10)
    out['collar_pendant_cap'] = cap

    img = nova(16, 16)  # o totem da imortalidade em miniatura
    _desenho(['..bc..', '.bdec.', 'cdffdc', '.bccb.', '.cddc.', '..bb..'],
             {'b': OURO['b'], 'c': OURO['c'], 'd': OURO['d'], 'e': OURO['e'], 'f': _hex('2bd16a')}, img, 5, 10)
    out['collar_totem'] = img

    img = nova(16, 16)  # escudinho de ferro com um diamante
    _desenho(['abbbba', 'bcffcb', 'bcffcb', '.bccb.', '..bb..'], dict(FERRO, f=_hex('6ff0e8')), img, 5, 10)
    _argola(img, 7, 9)
    out['collar_bulwark'] = img

    img = nova(16, 16)  # duas presas de troll e uma pedra vermelha
    _desenho(['d....d', 'ed..de', '.efre.', '.e.r.e', '..f..f'], {'d': _hex('9a8f78'), 'e': _hex('e9e0c8'), 'f': _hex('c7bc9e'),
                                                                 'r': _hex('d8261e')}, img, 5, 10)
    out['collar_fury'] = img

    img = nova(16, 16)  # coração vermelho com tampa de ouro
    _desenho(['.ab.', '.bc.'], OURO, img, 6, 10)
    _desenho(['ab.ab', 'bcbcb', 'bccca', '.bca.', '..a..'], {'a': _hex('7a0a14'), 'b': _hex('c4162a'), 'c': _hex('ff5a6a')}, img, 5, 11)
    out['collar_vitality'] = img

    img = nova(16, 16)  # três penas de anfíptero
    _desenho(['b.c.b', 'cbdbc', 'cbdbc', '.cdc.', '.c.c.'], {'b': _hex('5c8fbf'), 'c': _hex('b6dcf6'), 'd': _hex('ffffff')}, img, 5, 10)
    out['collar_wind'] = img
    return out


def coleira_modelo():
    """Textura do colar no dragão (64x32). As casas batem com client/render/mutation/CollarLayer."""
    img, rn = nova(64, 32), Ruido(57)

    def casa(x0, y0, w, h, deg, semente, borda=None):
        for y in range(h):
            for x in range(w):
                t = clamp(0.25 + 0.6 * rn.fbm((x0 + x) * 0.45 + semente, (y0 + y) * 0.45) + (0.1 if y < h / 2 else -0.05))
                if borda and (x in (0, w - 1) or y in (0, h - 1)):
                    t *= borda
                img.set(x0 + x, y0 + y, list(deg(t)) + [255])

    cinza = Degrade([(0.0, (128, 128, 128)), (0.5, (205, 205, 205)), (1.0, (250, 250, 250))])
    # a tira de couro: cinza (tingida pelo jogo), com bordas escuras e pespontos
    for y in range(8):
        for x in range(32):
            t = 0.55 + 0.35 * rn.fbm(x * 0.6, y * 0.3)
            if y in (0, 7):
                t = 0.42
            elif y in (1, 6):
                t = min(t, 0.7)
            img.set(x, y, list(cinza(clamp(t))) + [255])
        if y in (2, 5):
            for x in range(1, 32, 3):
                img.set(x, y, [255, 255, 255, 255])
    ferro = Degrade([(0.0, _hex('3b3f45')), (0.4, _hex('7d848d')), (0.75, _hex('b9c0c8')), (1.0, _hex('f2f5f8'))])
    ouro = Degrade([(0.0, _hex('6b3d06')), (0.4, _hex('c68414')), (0.75, _hex('f1c232')), (1.0, _hex('fff3b0'))])
    pedra = Degrade([(0.0, (140, 140, 140)), (0.6, (215, 215, 215)), (1.0, (255, 255, 255))])
    osso = Degrade([(0.0, _hex('8f846b')), (0.5, _hex('d7cdb4')), (1.0, _hex('fbf6e6'))])
    diamante = Degrade([(0.0, _hex('1c8f8a')), (0.5, _hex('4fe0d6')), (1.0, _hex('d8fffb'))])
    vermelho = Degrade([(0.0, _hex('5a0610')), (0.5, _hex('c4162a')), (1.0, _hex('ff8a96'))])
    pena = Degrade([(0.0, _hex('3d6f9f')), (0.5, _hex('9cc9ee')), (1.0, _hex('ffffff'))])
    esmeralda = Degrade([(0.0, _hex('06451c')), (0.5, _hex('17b052')), (1.0, _hex('9ff7c0'))])
    escuro = Degrade([(0.0, _hex('140d04')), (1.0, _hex('3a2a10'))])
    casa(32, 0, 8, 8, ferro, 1, 0.6)
    casa(40, 0, 8, 8, ouro, 2, 0.6)
    casa(48, 0, 8, 8, pedra, 3)
    casa(56, 0, 8, 8, osso, 4)
    casa(0, 8, 8, 8, diamante, 5)
    casa(8, 8, 8, 8, vermelho, 6)
    casa(16, 8, 8, 8, pena, 7)
    casa(24, 8, 8, 8, esmeralda, 8)
    casa(32, 8, 8, 8, ouro, 9, 0.7)
    # o rostinho do totem
    for x, y in [(34, 11), (37, 11), (35, 13), (36, 13)]:
        img.set(x, y, list(_hex('2bd16a')) + [255])
    casa(40, 8, 8, 8, escuro, 10)
    # pedra: facetas claras na diagonal
    for i in range(8):
        img.set(48 + i, i, [255, 255, 255, 255])
    return img


def fantasma_slot():
    """O colar-fantasma do slot vazio, como os ícones de armadura do jogo."""
    img = nova(16, 16)
    forma = coleira_item()
    for y in range(16):
        for x in range(16):
            if forma.get(x, y)[3]:
                img.set(x, y, [55, 55, 55, 120])
    for x, y in [(7, 10), (8, 10), (7, 11), (8, 11), (6, 12), (7, 12), (8, 12), (9, 12), (7, 13), (8, 13)]:
        img.set(x, y, [55, 55, 55, 120])
    return img


def gerar_todos(gravar):
    gravar(racao(), 'item/mutagenic_meal')
    gravar(ensopado(), 'item/chimera_stew')
    gravar(banquete(), 'item/hydra_feast')
    gravar(coleira_item(), 'item/collar_band')
    for nome, img in pingentes().items():
        gravar(img, 'item/' + nome)
    gravar(coleira_modelo(), 'entity/dragon_collar')
    gravar(fantasma_slot(), 'gui/collar_slot')


if __name__ == '__main__':
    gerar_todos(lambda img, rel: arte.salvar(img, rel))
    print('%d texturas' % len(arte.GERADOS))
