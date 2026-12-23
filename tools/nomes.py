"""Nomes de registro do Poison Dragons usados pelos scripts de assets (espelho de DESIGN.md §3).

validar_assets.py confere esta lista contra o texto do DESIGN.md para detectar divergências.
"""
VARIANTES = ['jade', 'peridot', 'chartreuse', 'sulfur']
VARIANTES_SCULK = ['sculk', 'warden', 'echo', 'deepslate']
TODAS = VARIANTES + VARIANTES_SCULK
PECAS = ['helmet', 'chestplate', 'leggings', 'boots']
ACO = ['ingot', 'sword', 'pickaxe', 'axe', 'shovel', 'hoe'] + PECAS
ARMADURA_DRAGAO = ['head', 'neck', 'body', 'tail']

BLOCOS = (['dragonscale_' + v for v in TODAS] +
          ['dragonsteel_poison_block'] +
          ['dragonforge_poison_' + n for n in ['brick', 'input', 'core', 'core_disabled']] +
          ['blighted_' + n for n in ['dirt', 'grass', 'stone', 'cobblestone', 'gravel', 'dirt_path']] +
          ['poison_lily', 'emerald_pile', 'echo_pile'])

ITENS = (['dragonscales_' + v for v in TODAS] +
         ['dragonegg_' + v for v in TODAS] +
         ['armor_%s_%s' % (v, p) for v in TODAS for p in PECAS] +
         ['poison_dragon_blood', 'poison_dragon_heart', 'poison_dragon_flesh', 'dragon_skull_poison', 'poison_stew',
          'summoning_crystal_poison', 'dragonbone_sword_poison'] +
         ['sculk_dragon_blood', 'sculk_dragon_heart', 'sculk_dragon_flesh', 'dragon_skull_sculk', 'sculk_stew',
          'summoning_crystal_sculk', 'dragonbone_sword_sculk', 'echo_splinter', 'spawn_egg_sculk_dragon'] +
         ['dragonsteel_poison_' + n for n in ACO] +
         ['dragonarmor_dragonsteel_poison_' + n for n in ARMADURA_DRAGAO] +
         ['lineage_lens', 'spawn_egg_poison_dragon', 'dna_verifier', 'gene_syringe', 'gene_sample', 'emerald_nugget', 'emerald_bow'] +
         ['emerald_' + n for n in ['sword', 'pickaxe', 'axe', 'shovel', 'hoe'] + PECAS])

# blocos sem item: o núcleo aceso da forja (quebrado, devolve o núcleo apagado)
SEM_ITEM = ['dragonforge_poison_core']

import extras  # noqa: E402  (tools/extras/*.json)
import acos  # noqa: E402  (aço e forja dos dragões que não são o de veneno)
import bancada  # noqa: E402  (pilhas de carvão e ectoplasma, bancada genética)
import transcendidos  # noqa: E402  (resíduos do sopro das formas transcendidas)
import fim  # noqa: E402  (dragão do End e amuleto)
import colares  # noqa: E402  (comidas lendárias e colares de dragão)
import ligas  # noqa: E402  (Liga da Transcendência)
BLOCOS += extras.blocos() + acos.blocos() + bancada.blocos() + transcendidos.blocos()
ITENS += extras.itens() + acos.itens() + colares.itens() + fim.itens() + ['adoption_papers'] + ligas.itens()
SEM_ITEM += acos.sem_item() + transcendidos.sem_item()

# todos os itens com modelo (itens + item de cada bloco)
TODOS_ITENS = ITENS + [b for b in BLOCOS if b not in SEM_ITEM]
