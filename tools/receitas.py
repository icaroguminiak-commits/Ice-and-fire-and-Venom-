"""Receitas, loot de blocos e tags de itens/blocos (chamado por gerar_dados.py).

Espelha as receitas do dragão de raio do Ice and Fire trocando para os itens de veneno.
"""
MOD = 'poisondragons'
POISON = ['jade', 'peridot', 'chartreuse', 'sulfur']
SCULK = ['sculk', 'warden', 'echo', 'deepslate']
VARIANTS = POISON + SCULK
PIECES = ['helmet', 'chestplate', 'leggings', 'boots']
TOOLS = ['sword', 'pickaxe', 'axe', 'shovel', 'hoe']


def m(name):
    return MOD + ':' + name


def item(name):
    return {'item': m(name) if ':' not in name else name}


def shaped(write, name, pattern, key, result, count=1, category='equipment'):
    write('%s/recipes/%s.json' % (MOD, name), {
        'type': 'minecraft:crafting_shaped', 'category': category, 'pattern': pattern,
        'key': {k: (v if isinstance(v, dict) else item(v)) for k, v in key.items()},
        'result': {'item': m(result), 'count': count}, 'show_notification': True})


def shapeless(write, name, ingredients, result, count=1, category='misc'):
    write('%s/recipes/%s.json' % (MOD, name), {
        'type': 'minecraft:crafting_shapeless', 'category': category,
        'ingredients': [v if isinstance(v, dict) else item(v) for v in ingredients],
        'result': {'item': m(result), 'count': count}})


ARMOR_PATTERNS = {'helmet': ['###', '# #'], 'chestplate': ['# #', '###', '###'], 'leggings': ['###', '# #', '# #'], 'boots': ['# #', '# #']}
TOOL_PATTERNS = {'sword': ['M', 'M', 'H'], 'pickaxe': ['MMM', ' H ', ' H '], 'axe': ['MM', 'MH', ' H'], 'shovel': ['M', 'H', 'H'],
                 'hoe': ['MM', ' H', ' H']}


def steel_recipes(write, d):
    """Aço dracônico e forja do dragão d: as receitas do Ice and Fire com as escamas, o coração e o sangue dele."""
    steel, forge = 'dragonsteel_%s_' % d, 'dragonforge_%s_' % d
    for tool in TOOLS:
        shaped(write, steel + tool, TOOL_PATTERNS[tool], {'M': steel + 'ingot', 'H': {'tag': 'forge:bones/wither'}}, steel + tool)
    for piece in PIECES:
        shaped(write, steel + piece, ARMOR_PATTERNS[piece], {'#': steel + 'ingot'}, steel + piece)
    shaped(write, '%singot_to_%sblock' % (steel, steel), ['###', '###', '###'], {'#': steel + 'ingot'}, steel + 'block', category='building')
    shapeless(write, '%sblock_to_%singot' % (steel, steel), [steel + 'block'], steel + 'ingot', 9)
    dragon_armor = {'head': ['   ', ' ##', '###'], 'neck': ['   ', '###', ' ##'], 'body': ['###', '###', ' ##'], 'tail': ['   ', '  #', ' ##']}
    for slot, pattern in dragon_armor.items():
        shaped(write, 'dragonarmor_%s%s' % (steel, slot), pattern, {'#': steel + 'block'}, 'dragonarmor_%s%s' % (steel, slot))

    shaped(write, forge + 'brick', ['SBS', 'BSB', 'SBS'],
           {'B': 'minecraft:stone_bricks', 'S': {'tag': 'forge:storage_blocks/scales/dragon/' + d}}, forge + 'brick', 4, 'building')
    shaped(write, forge + 'core_disabled', ['BBB', 'BHB', 'BBB'], {'B': forge + 'brick', 'H': d + '_dragon_heart'}, forge + 'core_disabled',
           category='building')
    shaped(write, forge + 'input', ['BIB', 'I I', 'BIB'], {'B': forge + 'brick', 'I': {'tag': 'forge:ingots/iron'}}, forge + 'input',
           category='building')
    # formato do Ice and Fire; a nossa forja só aceita o dragon_type do dragão dela
    write('%s/recipes/dragonforge/%singot.json' % (MOD, steel), {
        'type': 'iceandfire:dragonforge', 'dragon_type': d, 'cook_time': 1000,
        'input': {'tag': 'forge:ingots/iron'}, 'blood': item(d + '_dragon_blood'), 'result': item(steel + 'ingot')})


def recipes(write):
    for v in VARIANTS:
        for piece in PIECES:
            shaped(write, 'armor_%s_%s' % (v, piece), ARMOR_PATTERNS[piece], {'#': 'dragonscales_' + v}, 'armor_%s_%s' % (v, piece))
        shaped(write, 'dragonscales_%s_to_dragonscale_%s' % (v, v), ['###', '###', '###'], {'#': 'dragonscales_' + v},
               'dragonscale_' + v, category='building')
        shapeless(write, 'dragonscale_%s_to_dragonscales_%s' % (v, v), ['dragonscale_' + v], 'dragonscales_' + v, 9)

    steel_recipes(write, 'poison')

    shapeless(write, 'dragonbone_sword_poison', ['iceandfire:dragonbone_sword', 'poison_dragon_blood'], 'dragonbone_sword_poison',
              category='equipment')
    shapeless(write, 'poison_lily_mixture', ['minecraft:fermented_spider_eye', 'poison_lily', 'minecraft:bowl'], 'poison_stew')
    shapeless(write, 'summoning_crystal_poison', ['poison_dragon_blood', 'minecraft:ender_pearl', {'tag': 'forge:gems/diamond'},
                                                  {'tag': 'forge:gems/emerald'}], 'summoning_crystal_poison')
    shapeless(write, 'summoning_crystal_poison_reset', ['summoning_crystal_poison'], 'summoning_crystal_poison')

    shaped(write, 'lineage_lens', [' G ', 'GPG', ' B '], {'G': {'tag': 'forge:ingots/gold'}, 'P': 'minecraft:glass_pane',
                                                         'B': 'iceandfire:dragonbone'}, 'lineage_lens')

    # kit de esmeralda: pepitas ↔ esmeralda, pilha, ferramentas (cabo de vara de blaze não; vara comum), arco e armadura
    emerald = {'tag': 'forge:gems/emerald'}
    shapeless(write, 'emerald_to_emerald_nugget', [emerald], 'emerald_nugget', 9)
    write('%s/recipes/emerald_nugget_to_emerald.json' % MOD, {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['###', '###', '###'],
        'key': {'#': item('emerald_nugget')}, 'result': {'item': 'minecraft:emerald'}})
    shapeless(write, 'emerald_pile', ['emerald_nugget', 'emerald_nugget'], 'emerald_pile', category='building')
    for tool in TOOLS:
        shaped(write, 'emerald_' + tool, [r.replace('H', 'S') for r in TOOL_PATTERNS[tool]],
               {'M': emerald, 'S': {'tag': 'forge:rods/wooden'}}, 'emerald_' + tool)
    for piece in PIECES:
        shaped(write, 'emerald_' + piece, ARMOR_PATTERNS[piece], {'#': emerald}, 'emerald_' + piece)
    shaped(write, 'emerald_bow', [' ES', 'E S', ' ES'], {'E': emerald, 'S': {'tag': 'forge:string'}}, 'emerald_bow')
    shaped(write, 'dna_verifier', [' E ', 'GLG', ' B '], {'E': emerald, 'G': {'tag': 'forge:ingots/gold'}, 'L': 'lineage_lens',
                                                         'B': 'minecraft:book'}, 'dna_verifier')

    # seringa genética: agulha de ferro, frasco e êmbolo
    shaped(write, 'gene_syringe', ['  N', ' B ', 'I  '], {'N': {'tag': 'forge:nuggets/iron'}, 'B': 'minecraft:glass_bottle',
                                                        'I': {'tag': 'forge:ingots/iron'}}, 'gene_syringe')

    # dragão de sculk: lascas de eco ↔ fragmento, pilha, ensopado, cristal de invocação e espada
    shapeless(write, 'echo_shard_to_echo_splinter', ['minecraft:echo_shard'], 'echo_splinter', 9)
    write('%s/recipes/echo_splinter_to_echo_shard.json' % MOD, {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['###', '###', '###'],
        'key': {'#': item('echo_splinter')}, 'result': {'item': 'minecraft:echo_shard'}})
    shapeless(write, 'echo_pile', ['echo_splinter', 'echo_splinter'], 'echo_pile', category='building')
    shapeless(write, 'sculk_stew', ['minecraft:sculk', 'echo_splinter', 'minecraft:glow_lichen', 'minecraft:bowl'], 'sculk_stew')
    shapeless(write, 'summoning_crystal_sculk', ['sculk_dragon_blood', 'minecraft:ender_pearl', {'tag': 'forge:gems/diamond'},
                                                 'minecraft:echo_shard'], 'summoning_crystal_sculk')
    shapeless(write, 'summoning_crystal_sculk_reset', ['summoning_crystal_sculk'], 'summoning_crystal_sculk')
    shapeless(write, 'dragonbone_sword_sculk', ['iceandfire:dragonbone_sword', 'sculk_dragon_blood'], 'dragonbone_sword_sculk',
              category='equipment')


def block_loot(write):
    def drop(block, result=None):
        write('%s/loot_tables/blocks/%s.json' % (MOD, block), {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': m(result or block)}],
                       'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

    for v in VARIANTS:
        drop('dragonscale_' + v)
    for b in ['dragonsteel_poison_block', 'dragonforge_poison_brick', 'dragonforge_poison_input', 'dragonforge_poison_core_disabled',
              'poison_lily', 'blighted_dirt', 'blighted_grass', 'blighted_stone', 'blighted_cobblestone', 'blighted_gravel',
              'blighted_dirt_path']:
        drop(b)
    drop('dragonforge_poison_core', 'dragonforge_poison_core_disabled')

    # pilhas de esmeralda e de eco: 2 pepitas (ou lascas) por camada, como a pilha de ouro do Ice and Fire
    for pile, piece in (('emerald_pile', 'emerald_nugget'), ('echo_pile', 'echo_splinter')):
        write('%s/loot_tables/blocks/%s.json' % (MOD, pile), {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'entries': [{
                'type': 'minecraft:item', 'name': m(piece),
                'conditions': [{'condition': 'minecraft:block_state_property', 'block': m(pile),
                                'properties': {'layers': str(n)}}],
                'functions': [{'function': 'minecraft:set_count', 'count': 2 * n}]} for n in range(1, 9)]}]})


def tags(write):
    def tag(path, values):
        write(path, {'replace': False, 'values': values})

    scale_blocks = [m('dragonscale_' + v) for v in VARIANTS]
    poison_armor = [m('armor_%s_%s' % (v, p)) for v in POISON for p in PIECES]
    sculk_armor = [m('armor_%s_%s' % (v, p)) for v in SCULK for p in PIECES]
    scale_armor = poison_armor + sculk_armor
    steel_armor = [m('dragonsteel_poison_' + p) for p in PIECES]
    emerald_tools = [m('emerald_' + t) for t in TOOLS]
    emerald_armor = [m('emerald_' + p) for p in PIECES]
    blighted = [m('blighted_' + b) for b in ['dirt', 'grass', 'stone', 'cobblestone', 'gravel', 'dirt_path']]
    forge_blocks = [m('dragonforge_poison_' + b) for b in ['brick', 'input', 'core', 'core_disabled']]

    tag('%s/tags/items/poison_scale_armor.json' % MOD, poison_armor)
    tag('%s/tags/items/sculk_scale_armor.json' % MOD, sculk_armor)
    tag('%s/tags/blocks/blighted_blocks.json' % MOD, blighted)
    tag('%s/tags/items/blighted_blocks.json' % MOD, blighted)

    # Ice and Fire
    for kind, variants in (('poison', POISON), ('sculk', SCULK)):
        tag('iceandfire/tags/items/scales/dragon/%s.json' % kind, [m('dragonscales_' + v) for v in variants])
        tag('forge/tags/items/storage_blocks/scales/dragon/%s.json' % kind, [m('dragonscale_' + v) for v in variants])
    tag('iceandfire/tags/items/scales/dragon.json', ['#iceandfire:scales/dragon/poison', '#iceandfire:scales/dragon/sculk'])
    tag('iceandfire/tags/items/dragon_bloods.json', [m('poison_dragon_blood'), m('sculk_dragon_blood')])
    tag('iceandfire/tags/items/dragon_hearts.json', [m('poison_dragon_heart'), m('sculk_dragon_heart')])
    tag('iceandfire/tags/items/dragon_skulls.json', [m('dragon_skull_poison'), m('dragon_skull_sculk')])
    tag('iceandfire/tags/items/dragon_armors.json', [m('dragonarmor_dragonsteel_poison_' + s) for s in ['head', 'neck', 'body', 'tail']])

    # Forge
    tag('forge/tags/items/storage_blocks.json', scale_blocks + [m('dragonsteel_poison_block')])
    tag('forge/tags/items/ingots/dragonsteel_poison.json', [m('dragonsteel_poison_ingot')])
    tag('forge/tags/items/ingots.json', [m('dragonsteel_poison_ingot')])
    tag('forge/tags/items/armors/helmets.json', [m('armor_%s_helmet' % v) for v in VARIANTS] + [m('dragonsteel_poison_helmet'), m('emerald_helmet')])
    tag('forge/tags/items/armors/chestplates.json', [m('armor_%s_chestplate' % v) for v in VARIANTS] + [m('dragonsteel_poison_chestplate'), m('emerald_chestplate')])
    tag('forge/tags/items/armors/leggings.json', [m('armor_%s_leggings' % v) for v in VARIANTS] + [m('dragonsteel_poison_leggings'), m('emerald_leggings')])
    tag('forge/tags/items/armors/boots.json', [m('armor_%s_boots' % v) for v in VARIANTS] + [m('dragonsteel_poison_boots'), m('emerald_boots')])
    tag('forge/tags/items/armors.json', scale_armor + steel_armor + emerald_armor)
    tag('forge/tags/items/tools.json', [m('dragonsteel_poison_' + t) for t in TOOLS] + [m('dragonbone_sword_poison'), m('dragonbone_sword_sculk')] + emerald_tools
        + [m('emerald_bow')])
    tag('forge/tags/items/tools/bows.json', [m('emerald_bow')])
    tag('forge/tags/items/nuggets/emerald.json', [m('emerald_nugget')])
    tag('forge/tags/items/nuggets.json', [m('emerald_nugget')])
    tag('%s/tags/items/emerald_armor.json' % MOD, emerald_armor)

    # Minecraft
    tag('minecraft/tags/items/swords.json', [m('dragonsteel_poison_sword'), m('dragonbone_sword_poison'), m('dragonbone_sword_sculk'), m('emerald_sword')])
    tag('minecraft/tags/items/pickaxes.json', [m('dragonsteel_poison_pickaxe'), m('emerald_pickaxe')])
    tag('minecraft/tags/items/axes.json', [m('dragonsteel_poison_axe'), m('emerald_axe')])
    tag('minecraft/tags/items/shovels.json', [m('dragonsteel_poison_shovel'), m('emerald_shovel')])
    tag('minecraft/tags/items/hoes.json', [m('dragonsteel_poison_hoe'), m('emerald_hoe')])
    # a de esmeralda veste o modelo comum, então aceita os acabamentos do jogo
    tag('minecraft/tags/items/trimmable_armor.json', scale_armor + steel_armor + emerald_armor)
    tag('minecraft/tags/items/small_flowers.json', [m('poison_lily')])
    tag('minecraft/tags/blocks/small_flowers.json', [m('poison_lily')])
    tag('minecraft/tags/blocks/flowers.json', [m('poison_lily')])
    tag('minecraft/tags/blocks/mineable/pickaxe.json', scale_blocks + forge_blocks + [m('dragonsteel_poison_block'), m('blighted_stone'),
                                                                                      m('blighted_cobblestone')])
    tag('minecraft/tags/blocks/mineable/shovel.json', [m('blighted_dirt'), m('blighted_grass'), m('blighted_gravel'), m('blighted_dirt_path'),
                                                       m('emerald_pile'), m('echo_pile')])
    tag('minecraft/tags/blocks/needs_diamond_tool.json', [m('dragonsteel_poison_block')])
    tag('minecraft/tags/blocks/dirt.json', [m('blighted_dirt'), m('blighted_grass')])
    tag('minecraft/tags/blocks/beacon_base_blocks.json', [m('dragonsteel_poison_block')])


def main(write, iaf):
    recipes(write)
    block_loot(write)
    tags(write)
    import extras  # noqa: E402  (tools/extras/*.json)
    extras.dados(write, iaf)
    import acos  # noqa: E402
    acos.dados(write)
    import bancada  # noqa: E402
    bancada.dados(write)
    import colares  # noqa: E402
    colares.dados(write)
    import fim  # noqa: E402
    fim.dados(write)
    import adocao  # noqa: E402
    adocao.dados(write)
    import ligas  # noqa: E402
    ligas.dados(write)
