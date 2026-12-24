"""Equipamentos e dragões declarados em tools/extras/<id>.json (um arquivo por kit ou dragão).

Os geradores do projeto chamam este módulo, então um kit ou dragão novo entra nos modelos, receitas, tags, loot, mundo e
texturas sem editar nenhum deles:

    nomes.py            itens(), blocos()        gerar_dados/receitas.py   dados(write, iaf)
    gerar_modelos.py    modelos(g)               gerar_texturas.py         texturas(gravar)
    validar_assets.py   contrato()               lang.py                   variantes()

    python tools/extras.py              # regrava só as texturas dos extras e a folha build/assets-preview/extras.png
    python tools/extras.py <id> ...     # só os ids pedidos (segundos, em vez de regravar o mod inteiro)
"""
import glob
import json
import os
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, AQUI)
RAIZ = os.path.dirname(AQUI)
DATA = os.path.join(RAIZ, 'src', 'main', 'resources', 'data')
MOD = 'poisondragons'
PECAS = ['helmet', 'chestplate', 'leggings', 'boots']
FERRAMENTAS = ['sword', 'pickaxe', 'axe', 'shovel', 'hoe']

# de onde sai cada arquivo do Ice and Fire, pelo dragão que serve de base
BASES = {
    'fire': {'pasta': 'firedragon', 'escama': 'red', 'guisado': 'fire_stew'},
    'ice': {'pasta': 'icedragon', 'escama': 'blue', 'guisado': 'frost_stew'},
    'lightning': {'pasta': 'lightningdragon', 'escama': 'electric', 'guisado': 'lightning_stew'},
}


def ler(tipo=None, ids=None):
    achados = []
    for caminho in sorted(glob.glob(os.path.join(AQUI, 'extras', '*.json'))):
        with open(caminho, encoding='utf-8') as f:
            e = json.load(f)
        if (tipo is None or e['tipo'] == tipo) and (not ids or e['id'] in ids):
            achados.append(e)
    return achados


def m(nome):
    return nome if ':' in nome else MOD + ':' + nome


def ingrediente(v):
    if isinstance(v, dict):
        return v
    return {'tag': v[1:]} if v.startswith('#') else {'item': m(v)}


# ============================================================================ nomes

def variantes():
    return [v['id'] for d in ler('dragao') for v in d['variantes']]


def itens_de(e):
    i = e['id']
    if e['tipo'] == 'kit':
        return ['%s_%s' % (i, t) for t in e.get('ferramentas', FERRAMENTAS) + e.get('armadura', PECAS)]
    vs = [v['id'] for v in e['variantes']]
    return (['dragonscales_' + v for v in vs] + ['dragonegg_' + v for v in vs] + ['armor_%s_%s' % (v, p) for v in vs for p in PECAS] +
            ['%s_dragon_blood' % i, '%s_dragon_heart' % i, '%s_dragon_flesh' % i, 'dragon_skull_' + i, i + '_stew',
             'summoning_crystal_' + i, 'dragonbone_sword_' + i, 'spawn_egg_%s_dragon' % i])


def blocos_de(e):
    return ['dragonscale_' + v['id'] for v in e['variantes']] if e['tipo'] == 'dragao' else []


def itens():
    return [n for e in ler() for n in itens_de(e)]


def blocos():
    return [n for e in ler() for n in blocos_de(e)]


def contrato():
    """Texturas usadas só pelo código."""
    t = []
    for e in ler():
        if e['tipo'] == 'kit':
            if e.get('armadura', PECAS):
                t += ['models/armor/%s_layer_%d' % (e['id'], n) for n in (1, 2)]
        else:
            t += ['models/armor/armor_%s%s' % (v['id'], s) for v in e['variantes'] for s in ('', '_legs')]
            t += ['models/%sdragon/egg_%s' % (e['id'], v['id']) for v in e['variantes']]
            t += ['models/%sdragon/skeleton_%d' % (e['id'], n) for n in range(1, 6)]
    return t


# ============================================================================ modelos (g = módulo gerar_modelos)

def modelos(g):
    for e in ler():
        i = e['id']
        if e['tipo'] == 'kit':
            for t in e.get('ferramentas', FERRAMENTAS):
                g.item_simples('%s_%s' % (i, t), parent='minecraft:item/handheld')
            for p in e.get('armadura', PECAS):
                g.item_simples('%s_%s' % (i, p))
            continue
        base, b = e['base'], BASES[e['base']]
        for v in (x['id'] for x in e['variantes']):
            g.item_copiado('dragonscales_' + v, 'dragonscales_' + b['escama'])
            for p in PECAS:
                g.item_copiado('armor_%s_%s' % (v, p), 'armor_%s_%s' % (b['escama'], p))
            g.item_simples('dragonegg_' + v, extra={'overrides': [
                {'predicate': {MOD + ':bred': 1}, 'model': MOD + ':item/dragonegg_bred'}]})
            g.item_de_bloco('dragonscale_' + v)
            g.bloco('dragonscale_' + v, 'minecraft:block/cube_all', {'all': 'dragonscale_' + v})
            g.estado('dragonscale_' + v, {'': 'dragonscale_' + v})
        for nosso, do_iaf in (('%s_dragon_blood' % i, base + '_dragon_blood'), ('%s_dragon_heart' % i, base + '_dragon_heart'),
                              ('%s_dragon_flesh' % i, base + '_dragon_flesh'), ('dragon_skull_' + i, 'dragon_skull_' + base),
                              (i + '_stew', b['guisado']), ('dragonbone_sword_' + i, 'dragonbone_sword_' + base),
                              ('summoning_crystal_%s_active' % i, 'summoning_crystal_%s_active' % base)):
            g.item_copiado(nosso, do_iaf)
        g.item_copiado('summoning_crystal_' + i, 'summoning_crystal_' + base,
                       troca_override=lambda _, i=i: '%s:item/summoning_crystal_%s_active' % (MOD, i))
        g.gravar_json({'parent': 'minecraft:item/template_spawn_egg'}, 'models/item/spawn_egg_%s_dragon.json' % i)


# ============================================================================ dados (receitas, loot, tags, mundo, danos)

def dados(write, iaf):
    import receitas as r

    def tag(caminho, valores):
        """Acrescenta a uma tag que os outros geradores podem já ter escrito nesta rodada."""
        atual = []
        arquivo = os.path.join(DATA, caminho)
        if os.path.isfile(arquivo):
            with open(arquivo, encoding='utf-8') as f:
                atual = json.load(f)['values']
        write(caminho, {'replace': False, 'values': atual + [v for v in valores if v not in atual]})

    armadura = {'helmet': ['###', '# #'], 'chestplate': ['# #', '###', '###'], 'leggings': ['###', '# #', '# #'], 'boots': ['# #', '# #']}
    ferramenta = {'sword': ['M', 'M', 'H'], 'pickaxe': ['MMM', ' H ', ' H '], 'axe': ['MM', 'MH', ' H'], 'shovel': ['M', 'H', 'H'],
                  'hoe': ['MM', ' H', ' H']}
    plural = {'helmet': 'helmets', 'chestplate': 'chestplates', 'leggings': 'leggings', 'boots': 'boots'}

    def tags_armadura(nome_de_peca, enfeitavel):
        for p, n in nome_de_peca:
            tag('forge/tags/items/armors/%s.json' % plural[p], [m(n)])
        todas = [m(n) for _, n in nome_de_peca]
        tag('forge/tags/items/armors.json', todas)
        if enfeitavel:
            tag('minecraft/tags/items/trimmable_armor.json', todas)
        return todas

    for e in ler('kit'):
        i, material, cabo = e['id'], ingrediente(e['material']), ingrediente(e.get('cabo', '#forge:rods/wooden'))
        fs, ps = e.get('ferramentas', FERRAMENTAS), e.get('armadura', PECAS)
        for t in fs:
            r.shaped(write, '%s_%s' % (i, t), ferramenta[t], {'M': material, 'H': cabo}, '%s_%s' % (i, t))
            tag('minecraft/tags/items/%ss.json' % t, [m('%s_%s' % (i, t))])
        for p in ps:
            r.shaped(write, '%s_%s' % (i, p), armadura[p], {'#': material}, '%s_%s' % (i, p))
        if fs:
            tag('forge/tags/items/tools.json', [m('%s_%s' % (i, t)) for t in fs])
        if ps:
            tag('%s/tags/items/%s_armor.json' % (MOD, i), tags_armadura([(p, '%s_%s' % (i, p)) for p in ps], False))

    for e in ler('dragao'):
        dragao(e, write, iaf, r, tag, armadura, tags_armadura)


def dragao(e, write, iaf, r, tag, armadura, tags_armadura):
    i, base, vs = e['id'], e['base'], [v['id'] for v in e['variantes']]
    # receitas
    for v in vs:
        for p in PECAS:
            r.shaped(write, 'armor_%s_%s' % (v, p), armadura[p], {'#': 'dragonscales_' + v}, 'armor_%s_%s' % (v, p))
        r.shaped(write, 'dragonscales_%s_to_dragonscale_%s' % (v, v), ['###'] * 3, {'#': 'dragonscales_' + v}, 'dragonscale_' + v, category='building')
        r.shapeless(write, 'dragonscale_%s_to_dragonscales_%s' % (v, v), ['dragonscale_' + v], 'dragonscales_' + v, 9)
        write('%s/loot_tables/blocks/dragonscale_%s.json' % (MOD, v), {
            'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': m('dragonscale_' + v)}],
                                                 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    r.shapeless(write, i + '_stew', [ingrediente(x) for x in e['ensopado']] + ['minecraft:bowl'], i + '_stew')
    r.shapeless(write, 'summoning_crystal_' + i, [i + '_dragon_blood', 'minecraft:ender_pearl', {'tag': 'forge:gems/diamond'},
                                                  ingrediente(e['cristal'])], 'summoning_crystal_' + i)
    r.shapeless(write, 'summoning_crystal_%s_reset' % i, ['summoning_crystal_' + i], 'summoning_crystal_' + i)
    r.shapeless(write, 'dragonbone_sword_' + i, ['iceandfire:dragonbone_sword', i + '_dragon_blood'], 'dragonbone_sword_' + i, category='equipment')

    # tags
    tag('%s/tags/items/%s_scale_armor.json' % (MOD, i), tags_armadura([(p, 'armor_%s_%s' % (v, p)) for v in vs for p in PECAS], True))
    tag('iceandfire/tags/items/scales/dragon/%s.json' % i, [m('dragonscales_' + v) for v in vs])
    tag('iceandfire/tags/items/scales/dragon.json', ['#iceandfire:scales/dragon/' + i])
    tag('iceandfire/tags/items/dragon_bloods.json', [m(i + '_dragon_blood')])
    tag('iceandfire/tags/items/dragon_hearts.json', [m(i + '_dragon_heart')])
    tag('iceandfire/tags/items/dragon_skulls.json', [m('dragon_skull_' + i)])
    tag('minecraft/tags/items/swords.json', [m('dragonbone_sword_' + i)])
    tag('forge/tags/items/tools.json', [m('dragonbone_sword_' + i)])
    escamas = [m('dragonscale_' + v) for v in vs]
    tag('forge/tags/items/storage_blocks/scales/dragon/%s.json' % i, escamas)
    tag('forge/tags/items/storage_blocks.json', escamas)
    tag('minecraft/tags/blocks/mineable/pickaxe.json', escamas)
    tag('%s/tags/blocks/%s_dragon_nest.json' % (MOD, i), [m(b) for b in e['ninho_ovo']])
    tag('%s/tags/blocks/%s_dragon_cave_ores.json' % (MOD, i), e['caverna']['minerios'])
    tag('%s/tags/entity_types/%s_dragon_targets.json' % (MOD, i), ['#iceandfire:dragon_targets'])

    # loot do dragão e dos baús: as tabelas do Ice and Fire (customize_to_dragon já troca escamas, ovo e carne)
    import gerar_dados
    for tipo in ('female', 'male', 'skeleton'):
        t = iaf('loot_tables/entities/dragon/%s_dragon_%s.json' % (base, tipo))
        for pool in t.get('pools', []):
            pool['name'] = '%s_dragon_%s' % (i, tipo)
        write('%s/loot_tables/entities/%s_dragon_%s.json' % (MOD, i, tipo), t)
    for tipo in ('female', 'male'):
        nome = '%s_dragon_%s_cave' % (i, tipo)
        t = gerar_dados.replace_names(iaf('loot_tables/chest/%s_dragon_%s_cave.json' % (base, tipo)), e['caverna'].get('trocar_loot', {}))
        for pool in t.get('pools', []):
            pool['name'] = nome
            pool['entries'].append({'type': 'item', 'name': m(i + '_dragon_blood'), 'weight': 2})
        write('%s/loot_tables/chests/%s.json' % (MOD, nome), t)

    gerar_dados.bau_poleiro(i, base, e['caverna'].get('trocar_loot', {}))

    # mundo
    gerar_dados.poleiro(i, '#%s:has_%s_dragon_nests' % (MOD, i))
    feature = i + '_dragon_cave'
    write('%s/tags/worldgen/biome/has_%s_dragon_nests.json' % (MOD, i), {'replace': False, 'values': e['biomas']})
    write('%s/worldgen/configured_feature/%s.json' % (MOD, feature), {'type': m(feature), 'config': {}})
    write('%s/worldgen/placed_feature/%s.json' % (MOD, feature), {'feature': m(feature), 'placement': [{'type': 'minecraft:biome'}]})
    write('%s/forge/biome_modifier/add_%s.json' % (MOD, feature), {
        'type': 'forge:add_features', 'biomes': '#%s:has_%s_dragon_nests' % (MOD, i), 'features': m(feature), 'step': 'underground_structures'})

    # dano do sopro
    write('%s/damage_type/dragon_%s.json' % (MOD, i), {
        'message_id': '%s.dragon_%s' % (MOD, i), 'exhaustion': 0.1, 'scaling': 'when_caused_by_living_non_player'})
    tag('minecraft/tags/damage_type/no_knockback.json', [m('dragon_' + i)])


# ============================================================================ texturas

def cor(h):
    h = h.lstrip('#')
    return tuple(int(h[k:k + 2], 16) for k in (0, 2, 4))


def texturas(gravar, ids=None):
    for e in ler(ids=ids):
        (texturas_kit if e['tipo'] == 'kit' else texturas_dragao)(e, gravar)


def texturas_kit(e, gravar):
    """A forma vem de um kit que já existe e só a parte do material troca de cor (cabos, ouro e couro ficam)."""
    import arte
    from arte import Degrade, mapear, rgb_hsv, tex_iaf
    i, pal = e['id'], [cor(c) for c in e['paleta']]
    deg = Degrade([(k / (len(pal) - 1.0), c) for k, c in enumerate(pal)])

    def matiz(h0, h1, smin):
        def f(p):
            h, s, _ = rgb_hsv(p[0], p[1], p[2])
            return h0 <= h <= h1 and s >= smin
        return f

    forma = e.get('forma', 'cristal')
    if forma == 'cristal':
        import esmeralda as em
        filtro = matiz(95, 170, 0.12)
        fontes = {'sword': em.espada, 'pickaxe': em.picareta, 'axe': em.machado, 'shovel': em.pa, 'hoe': em.enxada,
                  'helmet': em.elmo, 'chestplate': em.peitoral, 'leggings': em.calcas, 'boots': em.botas,
                  1: lambda: em.camada(1), 2: lambda: em.camada(2)}
    elif forma == 'aco':
        filtro = matiz(200, 345, 0.04)
        fontes = {p: (lambda p=p: tex_iaf('item/dragonsteel_lightning_' + p)) for p in FERRAMENTAS + PECAS}
        fontes.update({1: lambda: tex_iaf('models/armor/armor_dragonsteel_lightning'), 2: lambda: tex_iaf('models/armor/armor_dragonsteel_lightning_legs')})
    elif forma == 'metal':
        def filtro(p):
            return rgb_hsv(p[0], p[1], p[2])[1] < 0.22
        fontes = {t: (lambda t=t: tex_iaf('item/silver_' + t)) for t in FERRAMENTAS}
        fontes.update({p: (lambda p=p: tex_iaf('item/armor_silver_metal_' + p)) for p in PECAS})
        fontes.update({n: (lambda n=n: tex_iaf('models/armor/armor_silver_metal_layer_%d' % n)) for n in (1, 2)})
    else:
        raise SystemExit('forma desconhecida: ' + forma)

    def faixa(nomes):
        """A mesma faixa de luz para a família toda, senão cada peça sai com um tom."""
        vs = [arte.faixa_lum(fontes[n](), filtro) for n in nomes]
        return min(v[0] for v in vs), max(v[1] for v in vs)

    fs, ps = e.get('ferramentas', FERRAMENTAS), e.get('armadura', PECAS)
    if fs:
        lo, hi = faixa(fs)
        for t in fs:
            gravar(mapear(fontes[t](), deg, lo=lo, hi=hi, filtro=filtro), 'item/%s_%s' % (i, t))
    if ps:
        lo, hi = faixa(ps)
        for p in ps:
            gravar(mapear(fontes[p](), deg, lo=lo, hi=hi, filtro=filtro), 'item/%s_%s' % (i, p))
        lo, hi = faixa([1, 2])
        for n in (1, 2):
            gravar(mapear(fontes[n](), deg, lo=lo, hi=hi, filtro=filtro), 'models/armor/%s_layer_%d' % (i, n))


def texturas_dragao(e, gravar):
    """Recolore os assets do dragão de base: sombra → desenho → dorso → ventre. O corpo do dragão é gerado em jogo."""
    from arte import Degrade, Ruido, clamp, clarear, escurecer, lerp, lerp_cor, lum, mapear, rgb_hsv, tex_iaf
    i, base, b = e['id'], e['base'], BASES[e['base']]

    def filtro(*faixas, smin=0.2):
        def f(p):
            h, s, _ = rgb_hsv(p[0], p[1], p[2])
            return s >= smin and any(a <= h <= z for a, z in faixas)
        return f

    escama = {'fire': filtro((0, 20), (325, 360), smin=0.22), 'ice': filtro((175, 260), smin=0.10),
              'lightning': filtro((200, 270), smin=0.25)}[base]
    elemento = {'fire': filtro((0, 62), (325, 360), smin=0.45), 'ice': filtro((160, 260), smin=0.12),
                'lightning': filtro((200, 345), smin=0.12)}[base]

    def degrade(v):
        d, w, p = cor(v['dorso']), cor(v['ventre']), cor(v['desenho'])
        return Degrade([(0.0, escurecer(p, 0.3)), (0.28, lerp_cor(p, d, 0.4)), (0.6, d), (0.84, w), (1.0, clarear(w, 0.4))])

    for v in e['variantes']:
        n, deg = v['id'], degrade(v)
        gravar(mapear(tex_iaf('item/scales_copper'), deg), 'item/dragonscales_' + n)
        gravar(mapear(tex_iaf('item/dragonegg_copper'), deg, gama=0.9), 'item/dragonegg_' + n)
        gravar(mapear(tex_iaf('block/dragonscale_copper'), deg), 'block/dragonscale_' + n)
        gravar(mapear(tex_iaf('models/%s/egg_%s' % (b['pasta'], b['escama'])), deg, gama=0.9), 'models/%sdragon/egg_%s' % (i, n))
        for p in PECAS:
            gravar(mapear(tex_iaf('item/armor_%s_%s' % (b['escama'], p)), deg, gama=0.65, filtro=escama), 'item/armor_%s_%s' % (n, p))
        for s in ('', '_legs'):
            gravar(mapear(tex_iaf('models/armor/armor_%s%s' % (b['escama'], s)), deg, gama=0.65, filtro=escama), 'models/armor/armor_%s%s' % (n, s))

    v = e['variantes'][0]
    olho, osso = cor(v['olhos']), cor(v['chifres'])
    brilho = Degrade([(0.0, escurecer(olho, 0.25)), (0.55, olho), (1.0, clarear(olho, 0.75))])
    carne = Degrade([(0.0, escurecer(cor(v['desenho']), 0.5)), (0.5, lerp_cor(cor(v['dorso']), (150, 90, 90), 0.35)),
                     (1.0, clarear(cor(v['ventre']), 0.45))])
    ossos = Degrade([(0.0, escurecer(osso, 0.2)), (0.55, escurecer(osso, 0.72)), (1.0, clarear(osso, 0.25))])
    # frasco e tigela: sempre os do raio; nos de fogo o conteúdo tem a cor da rolha e da madeira, e tudo seria recolorido
    roxo = filtro((200, 345), smin=0.12)
    gravar(mapear(tex_iaf('item/lightning_dragon_blood'), brilho, filtro=roxo), 'item/%s_dragon_blood' % i)
    gravar(mapear(tex_iaf('item/%s_dragon_heart' % base), brilho, filtro=elemento, gama=1.25), 'item/%s_dragon_heart' % i)
    gravar(mapear(tex_iaf('item/%s_dragon_meat' % base), carne, filtro=elemento), 'item/%s_dragon_flesh' % i)
    gravar(mapear(tex_iaf('item/dragon_skull_' + base), ossos, mistura=0.85), 'item/dragon_skull_' + i)
    gravar(mapear(tex_iaf('item/lightning_stew'), brilho, filtro=roxo), 'item/%s_stew' % i)
    for s in ('', '_active'):
        gravar(mapear(tex_iaf('item/summon_crystal_%s%s' % (base, s)), brilho, filtro=elemento), 'item/summoning_crystal_%s%s' % (i, s))
    gravar(mapear(tex_iaf('item/dragon_sword_' + base), brilho, filtro=elemento), 'item/dragonbone_sword_' + i)

    mancha = cor(v['desenho'])
    for n in range(1, 6):
        img = mapear(tex_iaf('models/%s/%s_skeleton_%d' % (b['pasta'], base, n)), ossos, mistura=0.6)
        rn = Ruido(sum(map(ord, i)) * 7 + n)
        for y in range(img.h):
            for x in range(img.w):
                p = img.get(x, y)
                k = 0.5 * clamp((rn.fbm(x / 12.0, y / 12.0, 3) - 0.56) * 6.0) if p[3] else 0
                if k > 0:
                    luz = lum(p[0], p[1], p[2]) / 160.0
                    img.set(x, y, [lerp(p[c], clamp(mancha[c] * luz, 0, 255), k) for c in range(3)] + [p[3]])
        gravar(img, 'models/%sdragon/skeleton_%d' % (i, n))


# ============================================================================ sozinho: só as texturas dos extras

def main():
    import arte
    import folha_contato
    ids = sys.argv[1:] or None
    folha = []

    def gravar(img, rel):
        arte.quantizar(img)
        arte.salvar(img, rel)
        if img.w <= 128:
            folha.append((rel.split('/')[-1], img))

    texturas(gravar, ids)
    if not folha:
        raise SystemExit('nenhum extra encontrado em tools/extras' + (' com id ' + ', '.join(ids) if ids else ''))
    saida = os.path.join(RAIZ, 'build', 'assets-preview')
    os.makedirs(saida, exist_ok=True)
    pequenas = [f for f in folha if f[1].w <= 32]
    grandes = [f for f in folha if f[1].w > 32]
    print(folha_contato.folha(pequenas, os.path.join(saida, 'extras.png'), escala=4, colunas=9, celula=(140, 144)))
    if grandes:
        print(folha_contato.folha(grandes, os.path.join(saida, 'extras_modelos.png'), escala=2, colunas=5, celula=(264, 276)))
    print('%d texturas' % len(arte.GERADOS))


if __name__ == '__main__':
    main()
