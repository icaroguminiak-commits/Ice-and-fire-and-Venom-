"""Gera modelos de item/bloco e blockstates do Poison Dragons espelhando os equivalentes de RAIO do Ice and Fire.

Uso (na raiz do projeto): python tools/gerar_modelos.py

Os JSON do Ice and Fire são lidos de libs/iceandfire-2.1.13.jar e copiados com a mesma estrutura (display das
espadas/machados, overrides do cristal, propriedades dos blockstates), trocando nomes e namespace.
Saída: src/main/resources/assets/poisondragons/{models/item,models/block,blockstates}/
"""
import copy
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from nomes import VARIANTES, TODAS, PECAS, ACO, ARMADURA_DRAGAO  # noqa: E402

MOD = 'poisondragons'
GERADOS = []


def gravar_json(dados, rel):
    texto = json.dumps(dados, indent=2, ensure_ascii=False) + '\n'
    arte.salvar_bytes(texto.encode('utf-8'), rel)
    GERADOS.append(rel)


def iaf_json(rel):
    return json.loads(arte.bytes_iaf(rel).decode('utf-8'))


def _vanilla(parent):
    """'item/generated' → 'minecraft:item/generated' (o Ice and Fire omite o namespace)."""
    return parent if ':' in parent else 'minecraft:' + parent


# ============================================================================ itens

def item_copiado(nosso, do_iaf, textura=None, troca_override=None):
    """Copia models/item/<do_iaf>.json trocando layer0 por poisondragons:item/<textura ou nosso>."""
    dados = copy.deepcopy(iaf_json('models/item/%s.json' % do_iaf))
    dados['parent'] = _vanilla(dados['parent'])
    if 'textures' in dados:
        dados['textures'] = {'layer0': '%s:item/%s' % (MOD, textura or nosso)}
    if 'overrides' in dados:
        for ov in dados['overrides']:
            ov['model'] = troca_override(ov['model'])
    gravar_json(dados, 'models/item/%s.json' % nosso)


def item_simples(nosso, textura=None, parent='minecraft:item/generated', extra=None, overlay=None):
    dados = {'parent': parent, 'textures': {'layer0': textura or '%s:item/%s' % (MOD, nosso)}}
    if overlay:
        dados['textures']['layer1'] = '%s:item/%s' % (MOD, overlay)
    if extra:
        dados.update(extra)
    gravar_json(dados, 'models/item/%s.json' % nosso)


def item_de_bloco(nome, modelo=None):
    gravar_json({'parent': '%s:block/%s' % (MOD, modelo or nome)}, 'models/item/%s.json' % nome)


def itens():
    for v in TODAS:
        fonte = 'electric' if v in VARIANTES else 'red'
        item_copiado('dragonscales_' + v, 'dragonscales_' + fonte)
        for p in PECAS:
            item_copiado('armor_%s_%s' % (v, p), 'armor_%s_%s' % (fonte, p))
        # ovo: override para o ovo vindo de cruzamento (camadas tingidas pelo genoma)
        item_simples('dragonegg_' + v, extra={
            'overrides': [{'predicate': {'%s:bred' % MOD: 1}, 'model': '%s:item/dragonegg_bred' % MOD}]})
    gravar_json({'parent': 'minecraft:item/generated',
                 'textures': {'layer0': '%s:item/dragonegg_bred_base' % MOD,
                              'layer1': '%s:item/dragonegg_bred_spots' % MOD}},
                'models/item/dragonegg_bred.json')

    item_copiado('poison_dragon_blood', 'lightning_dragon_blood')
    item_copiado('poison_dragon_heart', 'lightning_dragon_heart')
    item_copiado('poison_dragon_flesh', 'lightning_dragon_flesh')
    item_copiado('dragon_skull_poison', 'dragon_skull_lightning')
    item_copiado('poison_stew', 'lightning_stew')
    item_copiado('summoning_crystal_poison', 'summoning_crystal_lightning',
                 troca_override=lambda m: '%s:item/summoning_crystal_poison_active' % MOD)
    item_copiado('summoning_crystal_poison_active', 'summoning_crystal_lightning_active')
    item_copiado('dragonbone_sword_poison', 'dragonbone_sword_lightning')
    for nosso, do_iaf in [('sculk_dragon_blood', 'fire_dragon_blood'), ('sculk_dragon_heart', 'fire_dragon_heart'),
                          ('sculk_dragon_flesh', 'fire_dragon_flesh'), ('dragon_skull_sculk', 'dragon_skull_fire'),
                          ('sculk_stew', 'fire_stew'), ('dragonbone_sword_sculk', 'dragonbone_sword_fire'),
                          ('summoning_crystal_sculk_active', 'summoning_crystal_fire_active')]:
        item_copiado(nosso, do_iaf)
    item_copiado('summoning_crystal_sculk', 'summoning_crystal_fire',
                 troca_override=lambda m: '%s:item/summoning_crystal_sculk_active' % MOD)
    item_simples('echo_splinter')
    for n in ACO:
        item_copiado('dragonsteel_poison_' + n, 'dragonsteel_lightning_' + n)
    for n in ARMADURA_DRAGAO:
        item_copiado('dragonarmor_dragonsteel_poison_' + n, 'dragonarmor_dragonsteel_lightning_' + n)
    item_simples('lineage_lens')
    item_simples('dna_verifier')
    item_simples('gene_syringe', parent='minecraft:item/handheld')
    item_simples('gene_sample', parent='minecraft:item/handheld', overlay='gene_sample_overlay')
    item_simples('emerald_nugget')
    for t in ['sword', 'pickaxe', 'axe', 'shovel', 'hoe']:
        item_simples('emerald_' + t, parent='minecraft:item/handheld')
    for p in ['helmet', 'chestplate', 'leggings', 'boots']:
        item_simples('emerald_' + p)
    # arco: mesma estrutura do arco vanilla (pulling + pull) com os quadros de cristal
    for i in range(3):
        item_simples('emerald_bow_pulling_%d' % i, parent='minecraft:item/bow')
    item_simples('emerald_bow', parent='minecraft:item/bow', extra={'overrides': [
        {'predicate': {'pulling': 1}, 'model': '%s:item/emerald_bow_pulling_0' % MOD},
        {'predicate': {'pulling': 1, 'pull': 0.65}, 'model': '%s:item/emerald_bow_pulling_1' % MOD},
        {'predicate': {'pulling': 1, 'pull': 0.9}, 'model': '%s:item/emerald_bow_pulling_2' % MOD}]})
    for d in ['poison', 'sculk']:
        gravar_json({'parent': 'minecraft:item/template_spawn_egg'}, 'models/item/spawn_egg_%s_dragon.json' % d)

    # itens de bloco
    for v in TODAS:
        item_de_bloco('dragonscale_' + v)
    item_de_bloco('dragonsteel_poison_block')
    item_de_bloco('emerald_pile', 'emerald_pile_height2')
    item_de_bloco('echo_pile', 'echo_pile_height2')
    for n in ['brick', 'input', 'core', 'core_disabled']:
        item_de_bloco('dragonforge_poison_' + n)
    for n in ['dirt', 'grass', 'stone', 'cobblestone', 'gravel', 'dirt_path']:
        item_de_bloco('blighted_' + n)
    # o lírio do Ice and Fire usa a textura do bloco como item plano
    item_simples('poison_lily', textura='%s:block/poison_lily' % MOD)


# ============================================================================ blocos

def bloco(nome, parent, texturas, extra=None):
    dados = {'parent': parent, 'textures': {k: '%s:block/%s' % (MOD, v) for k, v in texturas.items()}}
    if extra:
        dados.update(extra)
    gravar_json(dados, 'models/block/%s.json' % nome)


def estado(nome, variantes):
    """variantes: dict 'prop=valor' → nome do modelo de bloco."""
    gravar_json({'variants': {k: {'model': '%s:block/%s' % (MOD, m)} for k, m in variantes.items()}},
                'blockstates/%s.json' % nome)


def estado_copiado(nosso, do_iaf, troca):
    """Copia o blockstate do Ice and Fire (mesmas chaves de propriedade) trocando os nomes dos modelos."""
    dados = iaf_json('blockstates/%s.json' % do_iaf)
    novo = {}
    for chave, var in dados['variants'].items():
        m = var['model'].split('/')[-1]
        novo[chave] = troca(m)
    estado(nosso, novo)


def blocos():
    for v in TODAS:
        bloco('dragonscale_' + v, 'minecraft:block/cube_all', {'all': 'dragonscale_' + v})
        estado('dragonscale_' + v, {'': 'dragonscale_' + v})
    bloco('dragonsteel_poison_block', 'minecraft:block/cube_all', {'all': 'dragonsteel_poison_block'})
    estado('dragonsteel_poison_block', {'': 'dragonsteel_poison_block'})

    # forja: modelos e blockstates copiados do raio (grill=true/false, active=true/false)
    troca = lambda m: m.replace('dragonforge_lightning_', 'dragonforge_poison_')  # noqa: E731
    for n in ['brick', 'brick_grill', 'core', 'core_disabled', 'input', 'input_active']:
        dados = iaf_json('models/block/dragonforge_lightning_%s.json' % n)
        dados['parent'] = _vanilla(dados['parent'])
        dados['textures'] = {k: '%s:block/%s' % (MOD, troca(t.split('/')[-1])) for k, t in dados['textures'].items()}
        gravar_json(dados, 'models/block/dragonforge_poison_%s.json' % n)
    for n in ['brick', 'core', 'core_disabled', 'input']:
        estado_copiado('dragonforge_poison_' + n, 'dragonforge_lightning_' + n, troca)

    # blocos contaminados (equivalentes aos crackled_* do raio); "" vale para qualquer estado (ex.: revert)
    troca_c = lambda t: t.split('/')[-1].replace('crackled_', 'blighted_')  # noqa: E731
    for n in ['dirt', 'grass', 'stone', 'cobblestone', 'gravel', 'dirt_path']:
        dados = iaf_json('models/block/crackled_%s.json' % n)
        dados['parent'] = _vanilla(dados['parent'])
        dados['textures'] = {k: '%s:block/%s' % (MOD, troca_c(t)) for k, t in dados['textures'].items()}
        gravar_json(dados, 'models/block/blighted_%s.json' % n)
        estado('blighted_' + n, {'': 'blighted_' + n})

    # pilhas de pepitas de esmeralda e de lascas de eco: os modelos de altura da pilha de ouro com a nossa textura
    for pilha in ['emerald_pile', 'echo_pile']:
        alturas = {}
        for n in range(1, 9):
            h = 2 * n
            dados = iaf_json('models/block/goldpile_height%d.json' % h)
            if 'parent' in dados:
                dados['parent'] = _vanilla(dados['parent'])
            dados['textures'] = {k: '%s:block/%s' % (MOD, pilha) for k in dados['textures']}
            gravar_json(dados, 'models/block/%s_height%d.json' % (pilha, h))
            alturas['layers=%d' % n] = '%s_height%d' % (pilha, h)
        estado(pilha, alturas)

    # lírio: cruz com recorte (render_type no modelo, assim o Java não precisa registrar camada)
    bloco('poison_lily', 'minecraft:block/cross', {'cross': 'poison_lily'}, extra={'render_type': 'minecraft:cutout'})
    estado('poison_lily', {'': 'poison_lily'})


def particulas():
    """Quais imagens cada partícula usa (as de veneno são escritas à mão e não mudam)."""
    for nome, quadros in [('echo_wave', ['echo_wave']), ('sculk_mote', ['sculk_mote_%d' % i for i in range(4)]),
                          ('water_jet', ['water_jet_%d' % i for i in range(4)]),
                          ('corruption', ['corruption_%d' % i for i in range(4)])]:
        gravar_json({'textures': ['%s:%s' % (MOD, q) for q in quadros]}, 'particles/%s.json' % nome)


def main():
    itens()
    blocos()
    particulas()
    import extras  # noqa: E402  (tools/extras/*.json)
    extras.modelos(sys.modules[__name__])
    import acos  # noqa: E402
    acos.modelos(sys.modules[__name__])
    import bancada  # noqa: E402
    bancada.modelos(sys.modules[__name__])
    import colares  # noqa: E402
    colares.modelos(sys.modules[__name__])
    import fim  # noqa: E402
    fim.modelos(sys.modules[__name__])
    import adocao  # noqa: E402
    adocao.modelos(sys.modules[__name__])
    import ligas  # noqa: E402
    ligas.modelos(sys.modules[__name__])
    import transcendidos  # noqa: E402
    transcendidos.modelos(sys.modules[__name__])
    cont = {}
    for rel in GERADOS:
        pasta = rel.rsplit('/', 1)[0]
        cont[pasta] = cont.get(pasta, 0) + 1
    for pasta in sorted(cont):
        print('%-16s %3d' % (pasta, cont[pasta]))
    print('total: %d arquivos JSON' % len(GERADOS))


if __name__ == '__main__':
    main()
