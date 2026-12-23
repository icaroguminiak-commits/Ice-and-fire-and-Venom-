"""Liga da Transcendência: netherita + aço dracônico do elemento, forjada com o coração do dragão dele enquanto um dragão
transcendido da forma sopra na forja. Uma liga por forma, com o desenho do aço dracônico na paleta e nos detalhes dela.

Os geradores do projeto chamam este módulo (nomes, dados, modelos, texturas e textos), como colares.py.
Sozinho, `python tools/ligas.py` regrava só as texturas daqui.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import Degrade, Ruido, clamp, lerp_cor  # noqa: E402

MOD = 'poisondragons'
P = 'transcendence_alloy_'
FERRAMENTAS = ['sword', 'pickaxe', 'axe', 'shovel', 'hoe']
PECAS = ['helmet', 'chestplate', 'leggings', 'boots']
PARTES = ['blend', 'ingot'] + FERRAMENTAS + PECAS


def _h(c):
    return arte.rgb(int(c.lstrip('#'), 16))


def _rampa(texto):
    cores = [_h(c) for c in texto.split()]
    return Degrade([(k / (len(cores) - 1.0), c) for k, c in enumerate(cores)])


# forma: elemento, corpo do aço (modelo vestido), nomes en/pt, metal, veios, detalhe e a cor dele, golpe en/pt
FORMAS = {
    'magma': dict(tipo='fire', corpo='fire', en='Magma', pt='Magma',
                  metal='#1A1012 #3A2024 #5E2C22 #8E4426 #D88A4A', veio='#6A1206 #E0400C #FFB43A #FFF0A0',
                  detalhe='rachas', cor='#FF7A1E', golpe=('Sets ablaze and melts armor (Molten)', 'Incendeia e derrete a armadura (Derretido)')),
    'permafrost': dict(tipo='ice', corpo='ice', en='Permafrost', pt='Permafrost',
                       metal='#3E6A8C #6FA2C8 #A8D8F2 #DDF4FF #FFFFFF', veio='#0E2A58 #2F6CD2 #9FE6FF #FFFFFF',
                       detalhe='geada', cor='#E8FBFF', golpe=('Freezes solid, like dragonsteel and the permafrost', 'Congela, como o aço de gelo e o permafrost')),
    'storm': dict(tipo='lightning', corpo='lightning', en='Storm', pt='Tempestade',
                  metal='#22263A #3E4568 #626C98 #98A4CE #DDE3FF', veio='#2A1E8A #6A7CFF #C8D6FF #FFFFFF',
                  detalhe='faiscas', cor='#FFF6A8', golpe=('Calls lightning and slows the target', 'Chama raios e deixa o alvo lento')),
    'decay': dict(tipo='poison', corpo='lightning', en='Decay', pt='Decadência',
                  metal='#1C1810 #3A3422 #5E5A32 #8A864A #BEBA7E', veio='#2E4A0C #6E9A22 #B6E05A #F0FFB0',
                  detalhe='ferrugem', cor='#7A5A2A', golpe=('Venom and Decay, which eats max health', 'Veneno e Apodrecimento, que come a vida máxima')),
    'ether': dict(tipo='sculk', corpo='fire', en='Ether', pt='Ether',
                  metal='#050409 #100D1A #221C34 #3C3260 #6E62A8', veio='#06402E #1EB07A #5CFFB0 #E0FFF2',
                  detalhe='pontos', cor='#5CFFB0', golpe=('Sonic pulse and Ether Corruption', 'Pulso sônico e Corrupção Etérea')),
    'abyssal': dict(tipo='water', corpo='ice', en='Abyssal', pt='Abissal',
                    metal='#060C20 #0E2650 #18438A #2F7CCB #8CD8F6', veio='#04303A #0E8AA8 #3FC4FF #D8FFFF',
                    detalhe='bolhas', cor='#7FEFFF', golpe=('Soaks and crushes with Abyssal Pressure', 'Encharca e esmaga com a Pressão Abissal')),
    'phyrexian': dict(tipo='bacteria', corpo='fire', en='Phyrexian', pt='Phyrexian',
                      metal='#7E7268 #B6A698 #D8CCBE #EEE6DC #FFFCF7', veio='#160A0E #4A1824 #C8AE9C #F5EFE7',
                      detalhe='oleo', cor='#160A0E', golpe=('Infects and leaves a Phyresis mark', 'Infecta e deixa uma marca de Phyresis')),
    'hollow': dict(tipo='ghost', corpo='lightning', en='Hollow', pt='Hollow',
                   metal='#7A6E64 #A89C90 #D2C9BC #ECE6DC #FFFFFF', veio='#3A0612 #A0102A #E0243E #FF8A92',
                   detalhe='marcas', cor='#E0243E', golpe=('Implodes, haunts and weakens', 'Implode, assombra e enfraquece')),
    'tornado': dict(tipo='wind', corpo='lightning', en='Tornado', pt='Tornado',
                    metal='#5A6F84 #8CA6BB #C0D2DF #E8F0F5 #FFFFFF', veio='#1E5E8C #5FB8E6 #C2EEFF #FFFFFF',
                    detalhe='geada', cor='#9FE4FF', golpe=('Lifts the target in a vortex and stacks Windswept', 'Ergue o alvo num vórtice e acumula Vendaval')),
    'void': dict(tipo='end', corpo='ice', en='Void', pt='Vazio',
                 metal='#050508 #101118 #20222E #3C404F #7E8498', veio='#8E8D94 #D2D0CE #F8F6F0 #FFFFFF',
                 detalhe='marcas', cor='#E6EAF4', golpe=('Void Touch and Hollowed, which drains the will to fight', 'Toque do Vazio e Esvaziado, que tira a vontade de lutar')),
}
ELEMENTOS = {'fire': ('Fire', 'Fogo'), 'ice': ('Ice', 'Gelo'), 'lightning': ('Lightning', 'Raio'), 'poison': ('Poison', 'Veneno'),
             'sculk': ('Sculk', 'Sculk'), 'water': ('Water', 'Água'), 'bacteria': ('Bacteria', 'Bactéria'), 'ghost': ('Ghost', 'Fantasma'),
             'wind': ('Wind', 'Vento'), 'end': ('End', 'End')}
NATIVOS = ('fire', 'ice', 'lightning')
NOMES = {'blend': ('Blend', 'Mescla'), 'ingot': ('Ingot', 'Lingote'), 'sword': ('Sword', 'Espada'), 'pickaxe': ('Pickaxe', 'Picareta'),
         'axe': ('Axe', 'Machado'), 'shovel': ('Shovel', 'Pá'), 'hoe': ('Hoe', 'Enxada'), 'helmet': ('Helmet', 'Elmo'),
         'chestplate': ('Chestplate', 'Peitoral'), 'leggings': ('Leggings', 'Calças'), 'boots': ('Boots', 'Botas')}


def aco(tipo):
    return 'iceandfire:dragonsteel_%s_ingot' % tipo if tipo in NATIVOS else '%s:dragonsteel_%s_ingot' % (MOD, tipo)


def coracao(tipo):
    return 'iceandfire:%s_dragon_heart' % tipo if tipo in NATIVOS else '%s:%s_dragon_heart' % (MOD, tipo)


def itens():
    return [P + f + '_' + x for f in FORMAS for x in PARTES]


def contrato():
    return ['item/' + n for n in itens()] + ['models/armor/%s%s%s' % (P, f, s) for f in FORMAS for s in ('', '_legs', '_glow', '_legs_glow')]


def textos():
    t = {}
    for f, a in FORMAS.items():
        el_en, el_pt = ELEMENTOS[a['tipo']]
        for x in PARTES:
            en, pt = NOMES[x]
            t['item.%s.%s%s_%s' % (MOD, P, f, x)] = ['%s Transcendence Alloy %s' % (a['en'], en),
                                                     '%s da Liga da Transcendência (%s)' % (pt, a['pt'])]
        forja_en = '%s Dragon Forge' % el_en
        forja_pt = 'Forja Dracônica de %s' % el_pt
        t['poisondragons.alloy.blend_how.' + f] = [
            'Smelt in a %s with a %s Dragon Heart while a %s Dragon breathes into it.' % (forja_en, el_en, a['en']),
            'Forje numa %s com um Coração de Dragão de %s enquanto um Dragão de %s sopra nela.' % (forja_pt, el_pt, a['pt'])]
        t['poisondragons.alloy.hit.' + f] = list(a['golpe'])
    t['poisondragons.alloy.form'] = ['Transcendence: %s', 'Transcendência: %s']
    t['poisondragons.alloy.armor'] = ['Fireproof; tougher and steadier than dragonsteel and netherite',
                                      'À prova de fogo; mais forte e firme que aço dracônico e netherita']
    return t


# ============================================================================ dados

def dados(write):
    import json
    import extras
    import receitas as r

    def tag(caminho, valores):
        atual = []
        arquivo = os.path.join(extras.DATA, caminho)
        if os.path.isfile(arquivo):
            with open(arquivo, encoding='utf-8') as fo:
                atual = json.load(fo)['values']
        write(caminho, {'replace': False, 'values': atual + [v for v in valores if v not in atual]})

    for f, a in FORMAS.items():
        p = P + f + '_'
        r.shapeless(write, p + 'blend', ['minecraft:netherite_ingot', aco(a['tipo'])], p + 'blend')
        # formato do Ice and Fire: a forja do elemento derrete a mescla com o coração (e o sopro transcendido, no Java)
        write('%s/recipes/dragonforge/%singot.json' % (MOD, p), {
            'type': 'iceandfire:dragonforge', 'dragon_type': a['tipo'], 'cook_time': 1500,
            'input': r.item(p + 'blend'), 'blood': {'item': coracao(a['tipo'])}, 'result': r.item(p + 'ingot')})
        for x in FERRAMENTAS:
            r.shaped(write, p + x, r.TOOL_PATTERNS[x], {'M': p + 'ingot', 'H': {'tag': 'forge:bones/wither'}}, p + x)
        for x in PECAS:
            r.shaped(write, p + x, r.ARMOR_PATTERNS[x], {'#': p + 'ingot'}, p + x)
        m = r.m
        tag('forge/tags/items/ingots.json', [m(p + 'ingot')])
        tag('forge/tags/items/ingots/transcendence_alloy.json', [m(p + 'ingot')])
        tag('forge/tags/items/tools.json', [m(p + x) for x in FERRAMENTAS])
        for x in FERRAMENTAS:
            tag('minecraft/tags/items/%ss.json' % x, [m(p + x)])
        tag('forge/tags/items/armors.json', [m(p + x) for x in PECAS])
        tag('minecraft/tags/items/trimmable_armor.json', [m(p + x) for x in PECAS])
        for x, plural in (('helmet', 'helmets'), ('chestplate', 'chestplates'), ('leggings', 'leggings'), ('boots', 'boots')):
            tag('forge/tags/items/armors/%s.json' % plural, [m(p + x)])
    write('%s/tags/blocks/needs_transcendence_alloy_tool.json' % MOD, {'replace': False, 'values': []})


# ============================================================================ modelos

def modelos(g):
    for f, a in FORMAS.items():
        for x in PARTES:
            fonte = 'ingot' if x == 'blend' else x
            g.item_copiado(P + f + '_' + x, 'dragonsteel_%s_%s' % (a['corpo'], fonte))


# ============================================================================ texturas

def _detalhe(img, a, semente, escala=1.0):
    """Os detalhes da forma, só no metal (pixels opacos)."""
    from sculk import pontos
    from transcendidos import rachas
    cor = _h(a['cor'])
    d = a['detalhe']
    if d == 'rachas':
        rachas(img, 0, 0, img.w, img.h, cor, semente, 0.02, 0.32 / escala, _h('#5A1A0A'))
    elif d == 'oleo':
        rachas(img, 0, 0, img.w, img.h, cor, semente, 0.03, 0.4 / escala, _h('#7A2030'))
    elif d == 'marcas':
        rachas(img, 0, 0, img.w, img.h, cor, semente, 0.025, 0.6 / escala)
    elif d == 'pontos':
        pontos(img, semente, 0.05 * escala, cor)
    elif d == 'bolhas':
        pontos(img, semente, 0.04 * escala, cor, halo=False)
    elif d == 'faiscas':
        pontos(img, semente, 0.035 * escala, cor, halo=False)
    elif d == 'geada':
        # geada nas bordas de cima e pontinhos brancos
        for y in range(img.h):
            for x in range(img.w):
                p = img.get(x, y)
                if p[3] > 200 and (y == 0 or img.get(x, y - 1)[3] < 100):
                    img.set(x, y, list(lerp_cor(p[:3], cor, 0.7)) + [p[3]])
        pontos(img, semente, 0.03 * escala, (255, 255, 255), halo=False)
    elif d == 'ferrugem':
        rn = Ruido(semente)
        for y in range(img.h):
            for x in range(img.w):
                p = img.get(x, y)
                if p[3] > 200 and rn.fbm(x * 0.35 / escala, y * 0.35 / escala) > 0.6:
                    img.set(x, y, list(lerp_cor(p[:3], cor, 0.55)) + [p[3]])


def _mescla(img, semente):
    """A mescla: o lingote metade netherita, metade liga, com a divisa torcida."""
    neth = Degrade([(0.0, _h('#1E1A1C')), (0.4, _h('#3A3236')), (0.75, _h('#5E5458')), (1.0, _h('#8A7E82'))])
    rn = Ruido(semente)
    out = img.copy()
    for y in range(img.h):
        for x in range(img.w):
            p = img.get(x, y)
            if p[3] and x + y + 6 * (rn.fbm(x * 0.3, y * 0.3) - 0.5) < 15:
                t = clamp(arte.lum(*p[:3]) / 255.0)
                out.set(x, y, list(neth(t)) + [p[3]])
    return out


def texturas(gravar, formas=None):
    import acos
    gama = {'fire': 0.85, 'ice': 1.15, 'lightning': 0.85}
    for k, (f, a) in enumerate(FORMAS.items()):
        if formas and f not in formas:
            continue
        base = a['corpo']
        metal, veio = _rampa(a['metal']), _rampa(a['veio'])
        nomes = ['item/dragonsteel_%s_%s' % (base, x) for x in ['ingot'] + FERRAMENTAS + PECAS]
        for n, img in acos.familia(base, metal, veio, nomes, gama[base]).items():
            x = n.rsplit('_', 1)[1]
            _detalhe(img, a, 300 + k * 7 + len(x))
            gravar(img, 'item/%s%s_%s' % (P, f, x))
            if x == 'ingot':
                gravar(_mescla(img, 400 + k), 'item/%s%s_blend' % (P, f))
        for n, img in acos.familia(base, metal, veio, ['models/armor/armor_dragonsteel_%s%s' % (base, s) for s in ('', '_legs')],
                                   gama[base]).items():
            _detalhe(img, a, 500 + k, escala=0.5)
            sufixo = '_legs' if n.endswith('_legs') else ''
            gravar(img, 'models/armor/%s%s%s' % (P, f, sufixo))
            # o que pulsa: os veios e as gemas, na cor deles, e um halo fraco no metal em volta
            fonte, brilho = arte.tex_iaf(n), arte.nova(img.w, img.h)
            aceso = [bool(p[3]) and acos.eh_veio(base, p) for p in fonte.px]
            for i, p in enumerate(img.px):
                x, y = i % img.w, i // img.w
                perto = any(aceso[(y + dy) * img.w + x + dx] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
                            if 0 <= x + dx < img.w and 0 <= y + dy < img.h)
                if p[3] and aceso[i]:
                    brilho.px[i] = [min(255, int(v * 1.15) + 20) for v in p[:3]] + [255]
                elif p[3] and perto:
                    brilho.px[i] = list(_h(a['cor'])) + [90]
            gravar(brilho, 'models/armor/%s%s%s_glow' % (P, f, sufixo))


def gerar_todos(gravar):
    texturas(gravar)


if __name__ == '__main__':
    gerar_todos(lambda img, rel: arte.salvar(img, rel))
    print('%d texturas' % len(arte.GERADOS))
