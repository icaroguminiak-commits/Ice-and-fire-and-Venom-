"""Aço dracônico e forja de cada dragão, menos o de veneno (que tem os dele em gerar_texturas.py).

O dragão de sculk está descrito aqui; os de tools/extras/*.json entram sozinhos, com as cores das variantes ou com as do
campo opcional "aco" da spec: {"metal": [...], "veio": [...], "tijolo": [...], "brilho": [...], "golpe": ["en", "pt"]}.

Chamado por nomes.py, receitas.py, gerar_modelos.py, gerar_texturas.py, validar_assets.py e lang.py. Sozinho,
`python tools/acos.py [id]` regrava só as texturas daqui e uma folha em build/assets-preview/acos.png.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

MOD = 'poisondragons'
PECAS = ['helmet', 'chestplate', 'leggings', 'boots']
FERRAMENTAS = ['sword', 'pickaxe', 'axe', 'shovel', 'hoe']
ACO = ['ingot'] + FERRAMENTAS + PECAS
PARTES = ['head', 'neck', 'body', 'tail']
FORJA = ['brick', 'input', 'core', 'core_disabled']
# número da armadura de aço do dragão do Ice and Fire (EnumDragonTextures.Armor)
ARMADURA_IAF = {'fire': 5, 'ice': 6, 'lightning': 8}

SCULK = {
    'id': 'sculk', 'nome': ['Sculk', 'Sculk'], 'base': 'fire', 'nucleo': 'aneis',
    'metal': ['#05090D', '#0F1D26', '#1C3742', '#33606A', '#8FC4C6'],
    'veio': ['#03303C', '#008F97', '#29DFEB', '#C8FFFF'],
    'tijolo': ['#070C11', '#0F1A21', '#16272F', '#22414A', '#356068'],
    'brilho': ['#021B24', '#00525F', '#00A8B0', '#29DFEB', '#D6FFFF'],
    'pontos': '#29DFEB',
    'golpe': ['Sonic pulse that ignores armor, Darkness for 15 seconds and knockback',
              'Pulso sônico que ignora armadura, Escuridão por 15 segundos e empurrão'],
}


def hexa(c):
    return '#%02X%02X%02X' % tuple(int(round(v)) for v in c)


def todos():
    """Todos os dragões com aço gerado aqui, com as cores prontas."""
    import extras
    from arte import clarear, escurecer, lerp_cor
    saida = [SCULK]
    for e in extras.ler('dragao'):
        v = e['variantes'][0]
        d, w, p, o = (extras.cor(v[k]) for k in ('dorso', 'ventre', 'desenho', 'olhos'))
        a = {'id': e['id'], 'nome': e['nome'], 'base': e['base'], 'nucleo': 'espiral',
             'metal': [hexa(c) for c in (escurecer(p, 0.3), p, d, w, clarear(w, 0.5))],
             'veio': [hexa(c) for c in (escurecer(o, 0.3), o, clarear(o, 0.6))],
             'tijolo': [hexa(c) for c in (escurecer(p, 0.3), escurecer(p, 0.6), lerp_cor(p, d, 0.3), lerp_cor(p, d, 0.7))],
             'brilho': [hexa(c) for c in (escurecer(p, 0.5), p, d, o, clarear(o, 0.7))],
             'golpe': ['Strikes with the power of its dragon', 'Golpeia com a força do seu dragão']}
        a.update(e.get('aco', {}))
        saida.append(a)
    return saida


# ============================================================================ nomes e textos

def itens():
    return [n for a in todos() for n in ['dragonsteel_%s_%s' % (a['id'], x) for x in ACO] +
            ['dragonarmor_dragonsteel_%s_%s' % (a['id'], x) for x in PARTES]]


def blocos():
    return [n for a in todos() for n in ['dragonsteel_%s_block' % a['id']] + ['dragonforge_%s_%s' % (a['id'], x) for x in FORJA]]


def sem_item():
    return ['dragonforge_%s_core' % a['id'] for a in todos()]


def contrato():
    """Texturas usadas só pelo código."""
    t = []
    for a in todos():
        i = a['id']
        t += ['gui/dragonforge_' + i, 'models/armor/armor_dragonsteel_' + i, 'models/armor/armor_dragonsteel_%s_legs' % i]
        t += ['models/%sdragon/armor_%s_%s' % (i, p, i) for p in PARTES]
    return t


def textos():
    en = {'ingot': 'Ingot', 'sword': 'Sword', 'pickaxe': 'Pickaxe', 'axe': 'Axe', 'shovel': 'Shovel', 'hoe': 'Hoe', 'helmet': 'Helmet',
          'chestplate': 'Chestplate', 'leggings': 'Leggings', 'boots': 'Boots'}
    pt = {'ingot': 'Lingote', 'sword': 'Espada', 'pickaxe': 'Picareta', 'axe': 'Machado', 'shovel': 'Pá', 'hoe': 'Enxada', 'helmet': 'Elmo',
          'chestplate': 'Peitoral', 'leggings': 'Calças', 'boots': 'Botas'}
    parte = {'head': ('Head', 'Cabeça'), 'neck': ('Neck', 'Pescoço'), 'body': ('Body', 'Corpo'), 'tail': ('Tail', 'Cauda')}
    t = {}
    for a in todos():
        i, (e, p) = a['id'], a['nome']
        it, bl = 'item.%s.' % MOD, 'block.%s.' % MOD
        for x in ACO:
            t[it + 'dragonsteel_%s_%s' % (i, x)] = ['%s Dragonsteel %s' % (e, en[x]), '%s de Aço Dracônico de %s' % (pt[x], p)]
        armadura = it + 'dragonarmor_dragonsteel_' + i
        t[armadura] = ['%s Dragonsteel Dragon Armor' % e, 'Armadura de Dragão de Aço Dracônico de %s' % p]
        for x, (xe, xp) in parte.items():
            t['%s_%s' % (armadura, x)] = ['%s (%s)' % (t[armadura][0], xe), '%s (%s)' % (t[armadura][1], xp)]
        t['dragonsteel_%s.hurt' % i] = a['golpe']
        t['container.%s.dragonforge_%s' % (MOD, i)] = ['%s Dragon Forge' % e, 'Forja Dracônica de %s' % p]
        t[bl + 'dragonsteel_%s_block' % i] = ['Block of %s Dragonsteel' % e, 'Bloco de Aço Dracônico de %s' % p]
        for x, (xe, xp) in {'brick': ('Brick', 'Tijolo'), 'input': ('Input', 'Entrada'), 'core': ('Core', 'Núcleo'),
                            'core_disabled': ('Core', 'Núcleo')}.items():
            t[bl + 'dragonforge_%s_%s' % (i, x)] = ['%s Dragon Forge %s' % (e, xe), '%s da Forja Dracônica de %s' % (xp, p)]
    return t


# ============================================================================ modelos (g = módulo gerar_modelos)

def modelos(g):
    for a in todos():
        i, base = a['id'], a['base']
        for x in ACO:
            g.item_copiado('dragonsteel_%s_%s' % (i, x), 'dragonsteel_%s_%s' % (base, x))
        for x in PARTES:
            g.item_copiado('dragonarmor_dragonsteel_%s_%s' % (i, x), 'dragonarmor_dragonsteel_%s_%s' % (base, x))
        bloco = 'dragonsteel_%s_block' % i
        g.item_de_bloco(bloco)
        g.bloco(bloco, 'minecraft:block/cube_all', {'all': bloco})
        g.estado(bloco, {'': bloco})
        troca = lambda m, i=i, base=base: m.replace('dragonforge_%s_' % base, 'dragonforge_%s_' % i)  # noqa: E731
        for x in ['brick', 'brick_grill', 'core', 'core_disabled', 'input', 'input_active']:
            dados = g.iaf_json('models/block/dragonforge_%s_%s.json' % (base, x))
            dados['parent'] = g._vanilla(dados['parent'])
            dados['textures'] = {k: '%s:block/%s' % (MOD, troca(t.split('/')[-1])) for k, t in dados['textures'].items()}
            g.gravar_json(dados, 'models/block/dragonforge_%s_%s.json' % (i, x))
        for x in FORJA:
            g.estado_copiado('dragonforge_%s_%s' % (i, x), 'dragonforge_%s_%s' % (base, x), troca)
            g.item_de_bloco('dragonforge_%s_%s' % (i, x))


# ============================================================================ dados

def dados(write):
    import receitas as r
    import extras
    m = r.m

    def tag(caminho, valores):
        atual = []
        arquivo = os.path.join(extras.DATA, caminho)
        if os.path.isfile(arquivo):
            with open(arquivo, encoding='utf-8') as f:
                atual = json.load(f)['values']
        write(caminho, {'replace': False, 'values': atual + [v for v in valores if v not in atual]})

    for a in todos():
        i = a['id']
        s, f = 'dragonsteel_%s_' % i, 'dragonforge_%s_' % i
        r.steel_recipes(write, i)
        for b in (s + 'block', f + 'brick', f + 'input', f + 'core_disabled', f + 'core'):
            write('%s/loot_tables/blocks/%s.json' % (MOD, b), {
                'type': 'minecraft:block',
                'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': m(f + 'core_disabled' if b == f + 'core' else b)}],
                           'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
        armadura = [m(s + p) for p in PECAS]
        tag('iceandfire/tags/items/dragon_armors.json', [m('dragonarmor_%s%s' % (s, p)) for p in PARTES])
        tag('forge/tags/items/storage_blocks.json', [m(s + 'block')])
        tag('forge/tags/items/ingots/dragonsteel_%s.json' % i, [m(s + 'ingot')])
        tag('forge/tags/items/ingots.json', [m(s + 'ingot')])
        for p, plural in (('helmet', 'helmets'), ('chestplate', 'chestplates'), ('leggings', 'leggings'), ('boots', 'boots')):
            tag('forge/tags/items/armors/%s.json' % plural, [m(s + p)])
        tag('forge/tags/items/armors.json', armadura)
        tag('minecraft/tags/items/trimmable_armor.json', armadura)
        tag('forge/tags/items/tools.json', [m(s + t) for t in FERRAMENTAS])
        for t in FERRAMENTAS:
            tag('minecraft/tags/items/%ss.json' % t, [m(s + t)])
        tag('minecraft/tags/blocks/mineable/pickaxe.json', [m(f + b) for b in FORJA] + [m(s + 'block')])
        tag('minecraft/tags/blocks/needs_diamond_tool.json', [m(s + 'block')])
        tag('minecraft/tags/blocks/beacon_base_blocks.json', [m(s + 'block')])


# ============================================================================ texturas

def texturas(gravar, ids=None):
    for a in todos():
        if not ids or a['id'] in ids:
            _texturas(a, gravar)


def _rampa(cores):
    from arte import Degrade
    from extras import cor
    return Degrade([(k / (len(cores) - 1.0), cor(c)) for k, c in enumerate(cores)])


def eh_veio(base, p):
    from arte import rgb_hsv
    h, s, v = rgb_hsv(p[0], p[1], p[2])
    if base == 'fire':       # listras de sangue e panos dourados no aço cinza
        return s >= 0.2 and (h < 62 or h >= 325)
    if base == 'ice':        # panos azul-escuros e o fio azul da lâmina no aço branco
        return 170 <= h <= 260 and s >= 0.45
    return 280 <= h <= 345 and s >= 0.6


def eh_metal(base, p):
    from arte import rgb_hsv
    h, s, v = rgb_hsv(p[0], p[1], p[2])
    if eh_veio(base, p):
        return False
    if base == 'lightning':
        return 200 <= h <= 345 and s >= 0.04
    # cabos quase pretos e couro castanho ficam
    return v > 0.16 and not (s >= 0.25 and 10 <= h <= 60)


def familia(base, metal, veio, nomes, gama):
    """O aço dracônico do Ice and Fire (do corpo {@code base}) com o metal e os veios recoloridos; também usado por ligas.py."""
    import arte
    from arte import clamp, faixa_lum, lum, tex_iaf
    fontes = {n: tex_iaf(n) for n in nomes}
    fm = [faixa_lum(f, lambda p: eh_metal(base, p)) for f in fontes.values()]
    lo, hi = min(v[0] for v in fm), max(v[1] for v in fm)
    fv = [faixa_lum(f, lambda p: eh_veio(base, p)) for f in fontes.values() if any(p[3] and eh_veio(base, p) for p in f.px)]
    vlo, vhi = (min(v[0] for v in fv), max(v[1] for v in fv)) if fv else (0, 255)
    saida = {}
    for n, f in fontes.items():
        img = arte.mapear(f, metal, lo=lo, hi=hi, gama=gama, filtro=lambda p: eh_metal(base, p))
        for k, p in enumerate(f.px):
            if p[3] and eh_veio(base, p):
                c = veio(clamp((lum(*p[:3]) - vlo) / max(1.0, vhi - vlo)) ** 0.8)
                img.px[k] = [c[0], c[1], c[2], p[3]]
        saida[n] = img
    return saida


def _texturas(a, gravar):
    from extras import cor
    from sculk import pontos
    i, base = a['id'], a['base']
    metal, veio, tijolo, brilho = (_rampa(a[k]) for k in ('metal', 'veio', 'tijolo', 'brilho'))
    luz = cor(a['pontos']) if 'pontos' in a else None

    gama = {'fire': 0.85, 'ice': 1.15, 'lightning': 0.85}[base]
    nomes = ['item/dragonsteel_%s_%s' % (base, x) for x in ACO] + ['item/dragonarmor_dragonsteel_%s_%s' % (base, x) for x in PARTES] + \
            ['block/dragonsteel_%s_block' % base]
    for n, img in familia(base, metal, veio, nomes, gama).items():
        if luz and n.endswith('_block'):
            pontos(img, 41, 0.07, luz)
        gravar(img, n.replace('dragonsteel_' + base, 'dragonsteel_' + i))
    for n, img in familia(base, metal, veio, ['models/armor/armor_dragonsteel_%s%s' % (base, s) for s in ('', '_legs')], gama).items():
        if luz:
            pontos(img, 57, 0.02, luz, halo=False)
        gravar(img, n.replace('dragonsteel_' + base, 'dragonsteel_' + i))
    num = ARMADURA_IAF[base]
    for n, img in familia(base, metal, veio, ['models/%sdragon/armor_%s_%d' % (base, x, num) for x in PARTES], gama).items():
        if luz:
            pontos(img, 73, 0.02, luz, halo=False)
        gravar(img, 'models/%sdragon/%s' % (i, n.split('/')[-1].replace('_%d' % num, '_' + i)))
    _forja(a, gravar, tijolo, brilho, luz)


def _forja(a, gravar, tijolo, brilho, luz):
    import arte
    from arte import Ruido, clamp, faixa_lum, lerp_cor, lum, rgb_hsv, tex_iaf
    from gerar_texturas import frames, juntar_frames
    from sculk import pontos
    i, base = a['id'], a['base']
    fonte = tex_iaf('block/dragonforge_%s_brick' % base)
    lo, hi = faixa_lum(fonte)
    rn = Ruido(sum(map(ord, i)))
    parede = fonte.copy()
    for k, p in enumerate(fonte.px):
        x, y = k % 16, k // 16
        t = clamp((lum(*p[:3]) - lo) / (hi - lo)) * 0.8 + (rn.fbm(x / 4.0, y / 4.0, 2) - 0.5) * 0.45 + 0.1
        parede.px[k] = list(tijolo(t)) + [255]
    if luz:
        pontos(parede, 23, 0.05, luz)

    def igual_ao_tijolo(p, t):
        """Na forja de gelo o tijolo e a luz são azuis, então compara com o tijolo da mesma posição, com folga."""
        return sum(abs(p[c] - t[c]) for c in range(3)) < 60 and rgb_hsv(*p[:3])[1] < 0.75

    def moldura(p):
        h, s, v = rgb_hsv(p[0], p[1], p[2])
        return s < 0.16

    def recolor(src, quadro=0, total=1, aceso=True):
        out = src.copy()
        for k, p in enumerate(src.px):
            x, y = k % 16, k // 16
            if igual_ao_tijolo(p, fonte.px[k]) and not (moldura(p) and v_de(p) > 0.55):
                out.px[k] = list(parede.px[k])
            elif moldura(p):
                c = lerp_cor(p[:3], tijolo(clamp(lum(*p[:3]) / 200.0)), 0.45)
                out.px[k] = [c[0], c[1], c[2], p[3]]
            else:
                out.px[k] = list(luzir(x - 7.5, y - 7.5, quadro / float(total), lum(*p[:3]) / 255.0, aceso)) + [p[3]]
        return out

    def v_de(p):
        return rgb_hsv(*p[:3])[2]

    def luzir(dx, dy, fase, l, aceso):
        """A luz do núcleo: anéis que saem do centro (sculk) ou um redemoinho."""
        r = math.hypot(dx, dy)
        if not aceso:
            return brilho(0.12 + 0.1 * (1 - clamp(r / 4.0)))
        if a['nucleo'] == 'aneis':
            onda = 0.5 + 0.5 * math.cos((r / 3.2 - fase) * 2 * math.pi)
            return brilho(clamp(0.12 + 0.82 * onda ** 2 * (0.65 + 0.35 * clamp(1 - r / 8.0))))
        giro = math.atan2(dy, dx) * 2 + r * 0.9 - fase * 2 * math.pi
        onda = 0.5 + 0.5 * math.cos(giro)
        return brilho(clamp(0.35 + 0.35 * onda + 0.35 * (1 - clamp(r / 6.5))))

    gravar(parede, 'block/dragonforge_%s_brick' % i)
    quadros = 8
    for nome in ('brick_grill', 'core'):
        origem = frames(tex_iaf('block/dragonforge_%s_%s' % (base, nome)))[0]
        fs = []
        for q in range(quadros):
            img = recolor(origem, q, quadros)
            if nome == 'brick_grill':
                # atrás da grade só se vê o clarão, mais forte embaixo
                for k, p in enumerate(origem.px):
                    if not igual_ao_tijolo(p, fonte.px[k]) and not moldura(p):
                        x, y = k % 16, k // 16
                        c = brilho(clamp((y - 3) / 9.0 * 0.8 + 0.22 * math.sin(x * 1.7 + q / float(quadros) * 2 * math.pi)))
                        img.px[k] = [c[0], c[1], c[2], p[3]]
            fs.append(img)
        gravar(juntar_frames(fs), 'block/dragonforge_%s_%s' % (i, nome))
        arte.salvar_bytes((json.dumps({'animation': {'frametime': 4, 'interpolate': True}}, indent=2) + '\n').encode('utf-8'),
                          'textures/block/dragonforge_%s_%s.png.mcmeta' % (i, nome))
    gravar(recolor(tex_iaf('block/dragonforge_%s_core_disabled' % base), aceso=False), 'block/dragonforge_%s_core_disabled' % i)
    gravar(recolor(tex_iaf('block/dragonforge_%s_input' % base), aceso=False), 'block/dragonforge_%s_input' % i)
    gravar(recolor(tex_iaf('block/dragonforge_%s_input_active' % base), 1, 4), 'block/dragonforge_%s_input_active' % i)

    # tela: o painel cinza fica; embaixo dele, a cabeça do dragão (até x=35) e o sopro que enchem a barra
    gui = tex_iaf('gui/dragonforge_' + base)
    out = gui.copy()
    corpo = _rampa([a['metal'][0]] + a.get('cabeca', a['metal'][1:]))

    def colorido(p):
        return p[3] and rgb_hsv(*p[:3])[1] >= 0.12

    for x0, x1, rampa in ((0, 35, corpo), (35, 100, brilho)):
        area = [(x, y) for y in range(166, 204) for x in range(x0, x1) if colorido(gui.get(x, y))]
        ls = sorted(lum(*gui.get(x, y)[:3]) for x, y in area)
        a0, a1 = ls[len(ls) // 50], ls[-1 - len(ls) // 50]
        for x, y in area:
            p = gui.get(x, y)
            out.set(x, y, list(rampa(clamp((lum(*p[:3]) - a0) / max(1.0, a1 - a0)))) + [p[3]])
    gravar(out, 'gui/dragonforge_' + i)


def main():
    import arte
    import folha_contato
    folha = []

    def gravar(img, rel):
        arte.quantizar(img)
        arte.salvar(img, rel)
        if img.w <= 64:
            folha.append((rel.split('/')[-1], img))

    texturas(gravar, sys.argv[1:])
    saida = os.path.join(arte.RAIZ, 'build', 'assets-preview')
    os.makedirs(saida, exist_ok=True)
    print(folha_contato.folha(folha, os.path.join(saida, 'acos.png'), escala=5, colunas=12, celula=(100, 108)))


if __name__ == '__main__':
    main()
