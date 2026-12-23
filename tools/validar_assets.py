"""Valida os assets do Poison Dragons (modelos, blockstates, texturas).

Uso (na raiz do projeto): python tools/validar_assets.py
Sai com código 1 se houver erro. Confere:
- a lista de nomes de tools/nomes.py contra DESIGN.md §3 (itens e blocos);
- todo item (e item de bloco) tem models/item/<nome>.json; todo bloco tem blockstates/<nome>.json;
- todo JSON (modelos, blockstates, .mcmeta) é válido;
- modelos referenciados por blockstates, parents e overrides existem;
- toda textura poisondragons:* referenciada por um modelo existe e decodifica; texturas animadas têm .mcmeta coerente;
- os caminhos de textura do contrato DESIGN.md §4 existem (incluindo os usados só pelo código).
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
import nomes  # noqa: E402

MOD = 'poisondragons'
A = arte.ASSETS
PARENTS_VANILLA = {'minecraft:item/generated', 'minecraft:item/handheld', 'minecraft:item/template_spawn_egg',
                   'minecraft:block/cube_all', 'minecraft:block/cube_bottom_top', 'minecraft:block/cross',
                   'minecraft:block/block', 'minecraft:block/cube_column'}

erros, avisos = [], []


def erro(msg):
    erros.append(msg)


def ler_json(caminho):
    try:
        with open(caminho, encoding='utf-8') as f:
            return json.load(f)
    except Exception as e:  # noqa: BLE001
        erro('JSON inválido: %s (%s)' % (os.path.relpath(caminho, A), e))
        return None


def expandir(token):
    """Expande '<v>' e '{a,b}' de um nome do DESIGN.md."""
    if '<v>' in token:
        return [n for v in nomes.VARIANTES for n in expandir(token.replace('<v>', v))]
    if '<s>' in token:
        return [n for v in nomes.VARIANTES_SCULK for n in expandir(token.replace('<s>', v))]
    m = re.search(r'\{([^}]*)\}', token)
    if m:
        return [n for op in m.group(1).split(',') for n in expandir(token[:m.start()] + op.strip() + token[m.end():])]
    return [token]


def nomes_do_design():
    with open(os.path.join(arte.RAIZ, 'DESIGN.md'), encoding='utf-8') as f:
        texto = f.read()
    sec = texto.split('## 3.')[1].split('## 4.')[0]
    itens_txt = sec.split('Itens (`PDItems`)')[1].split('Blocos (`PDBlocks`)')[0]
    blocos_txt = sec.split('Blocos (`PDBlocks`)')[1].split('Entidades')[0]

    def tokens(t):
        return [n for tok in re.findall(r'`([a-z_<>{},]+)`', t) for n in expandir(tok)]
    return set(tokens(itens_txt)), set(tokens(blocos_txt))


def modelo_existe(ref):
    if ref in PARENTS_VANILLA:
        return True
    if ':' not in ref:
        ref = 'minecraft:' + ref
        return ref in PARENTS_VANILLA
    ns, caminho = ref.split(':', 1)
    if ns != MOD:
        avisos.append('modelo de outro namespace: ' + ref)
        return True
    return os.path.isfile(os.path.join(A, 'models', *(caminho + '.json').split('/')))


def textura_ok(ref, origem):
    if ':' not in ref or ref.split(':')[0] != MOD:
        erro('%s: textura fora do namespace do mod: %s' % (origem, ref))
        return
    caminho = os.path.join(A, 'textures', *(ref.split(':', 1)[1] + '.png').split('/'))
    if not os.path.isfile(caminho):
        erro('%s: textura inexistente %s' % (origem, ref))


def main():
    # 1) nomes x DESIGN.md
    itens_d, blocos_d = nomes_do_design()
    if itens_d != set(nomes.ITENS):
        erro('itens divergem do DESIGN.md: faltam %s, sobram %s' %
             (sorted(itens_d - set(nomes.ITENS)), sorted(set(nomes.ITENS) - itens_d)))
    blocos_modelo = set(nomes.BLOCOS)
    # core_disabled é um bloco no DESIGN; todos os blocos do DESIGN precisam existir em nomes.BLOCOS
    if blocos_d != blocos_modelo:
        erro('blocos divergem do DESIGN.md: faltam %s, sobram %s' %
             (sorted(blocos_d - blocos_modelo), sorted(blocos_modelo - blocos_d)))

    # 2) todo JSON parseia
    jsons = {}
    for raiz, _, arqs in os.walk(A):
        for a in arqs:
            if a.endswith('.json') or a.endswith('.mcmeta'):
                c = os.path.join(raiz, a)
                jsons[os.path.relpath(c, A).replace('\\', '/')] = ler_json(c)

    # 3) modelos de item e blockstates obrigatórios
    for n in nomes.TODOS_ITENS:
        if 'models/item/%s.json' % n not in jsons:
            erro('item sem modelo: ' + n)
    for n in nomes.BLOCOS:
        if 'blockstates/%s.json' % n not in jsons:
            erro('bloco sem blockstate: ' + n)

    # 4) referências dentro dos modelos e blockstates
    texturas_usadas = set()
    for rel, dados in jsons.items():
        if dados is None:
            continue
        if rel.startswith('blockstates/'):
            for chave, var in dados.get('variants', {}).items():
                for v in (var if isinstance(var, list) else [var]):
                    if not modelo_existe(v['model']):
                        erro('%s [%s]: modelo inexistente %s' % (rel, chave, v['model']))
        elif rel.startswith('models/'):
            p = dados.get('parent')
            if p and not modelo_existe(p):
                erro('%s: parent inexistente %s' % (rel, p))
            for chave, t in dados.get('textures', {}).items():
                if t.startswith('#'):
                    continue
                textura_ok(t, rel)
                texturas_usadas.add(t.split(':', 1)[1])
            for ov in dados.get('overrides', []):
                if not modelo_existe(ov['model']):
                    erro('%s: override para modelo inexistente %s' % (rel, ov['model']))
            if not p and 'elements' not in dados:
                erro('%s: modelo sem parent nem elements' % rel)

    # 5) contrato DESIGN.md §4 (texturas usadas pelo código, não por modelos)
    contrato = ['item/dragonegg_bred_base', 'item/dragonegg_bred_spots', 'gui/dragonforge_poison', 'item/gene_sample_overlay',
                'models/armor/armor_dragonsteel_poison', 'models/armor/armor_dragonsteel_poison_legs',
                'models/poisondragon/charge', 'models/poisondragon/charge_core', 'particle/venom_drip',
                'mob_effect/dragon_venom']
    contrato += ['models/armor/armor_%s%s' % (v, s) for v in nomes.TODAS for s in ('', '_legs')]
    contrato += ['models/sculkdragon/egg_' + v for v in nomes.VARIANTES_SCULK]
    contrato += ['models/sculkdragon/skeleton_%d' % i for i in range(1, 6)]
    contrato += ['models/sculkdragon/tendrils', 'particle/echo_wave'] + ['particle/sculk_mote_%d' % i for i in range(4)] + ['particle/water_jet_%d' % i for i in range(4)] + ['models/waterdragon/reef', 'mob_effect/soaked']
    contrato += ['particle/corruption_%d' % i for i in range(4)] + ['mob_effect/windswept', 'models/winddragon/coat', 'mob_effect/infection', 'models/bacteriadragon/shackles',
                                                                      'models/poisondragon/fungus']
    contrato += ['models/poisondragon/egg_' + v for v in nomes.VARIANTES]
    contrato += ['models/poisondragon/armor_%s_poison' % n for n in nomes.ARMADURA_DRAGAO]
    contrato += ['models/poisondragon/skeleton_%d' % i for i in range(1, 6)]
    contrato += ['particle/poison_gas_%d' % i for i in range(8)]
    contrato += ['item/' + n for n in nomes.ITENS if not n.startswith('spawn_egg_')]
    import extras  # noqa: E402  (tools/extras/*.json)
    contrato += extras.contrato()
    import acos  # noqa: E402
    contrato += acos.contrato()
    import transcendidos  # noqa: E402
    contrato += transcendidos.contrato()
    import colares  # noqa: E402
    contrato += colares.contrato()
    import fim  # noqa: E402
    contrato += fim.contrato()
    import adocao  # noqa: E402
    contrato += adocao.contrato()
    import ligas  # noqa: E402
    contrato += ligas.contrato()
    import laminas
    contrato += laminas.contrato()
    import auras
    contrato += auras.contrato()
    tamanhos = {'gui/dragonforge_poison': (256, 256), 'gui/lineage_lens': (256, 256), 'mob_effect/dragon_venom': (18, 18)}
    for rel in contrato:
        if not os.path.isfile(os.path.join(A, 'textures', *(rel + '.png').split('/'))):
            erro('textura do contrato ausente: ' + rel)

    # 6) toda textura decodifica; animadas coerentes; tamanhos esperados
    total = 0
    base_tex = os.path.join(A, 'textures')
    for raiz, _, arqs in os.walk(base_tex):
        for a in arqs:
            if not a.endswith('.png'):
                continue
            total += 1
            c = os.path.join(raiz, a)
            rel = os.path.relpath(c, base_tex).replace('\\', '/')[:-4]
            try:
                with open(c, 'rb') as f:
                    img = arte.decodificar(f.read())
            except Exception as e:  # noqa: BLE001
                erro('PNG ilegível %s (%s)' % (rel, e))
                continue
            meta = 'textures/%s.png.mcmeta' % rel
            if img.h > img.w and (rel.startswith('block/') or rel.startswith('item/')):
                if meta not in jsons:
                    erro('textura alta sem .mcmeta de animação: ' + rel)
                elif img.h % img.w:
                    erro('animação com altura não múltipla da largura: ' + rel)
            if rel in tamanhos and (img.w, img.h) != tamanhos[rel]:
                erro('%s: tamanho %dx%d, esperado %dx%d' % ((rel, img.w, img.h) + tamanhos[rel]))
            if (rel.startswith('block/') or rel.startswith('item/')) and img.w not in (16, 32):
                erro('%s: largura inesperada %d' % (rel, img.w))
            if rel.startswith('block/') or rel.startswith('item/'):
                usado_por_codigo = rel in contrato
                if rel not in texturas_usadas and not usado_por_codigo:
                    avisos.append('textura sem referência em modelo: ' + rel)

    for a in avisos:
        print('aviso:', a)
    for e in erros:
        print('ERRO:', e)
    n_modelos = sum(1 for r in jsons if r.startswith('models/'))
    n_estados = sum(1 for r in jsons if r.startswith('blockstates/'))
    print('%d modelos, %d blockstates, %d texturas, %d itens, %d blocos verificados' %
          (n_modelos, n_estados, total, len(nomes.TODOS_ITENS), len(nomes.BLOCOS)))
    if erros:
        print('FALHOU com %d erro(s)' % len(erros))
        sys.exit(1)
    print('OK: nenhum erro')


if __name__ == '__main__':
    main()
