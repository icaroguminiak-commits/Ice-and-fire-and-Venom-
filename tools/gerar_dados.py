"""Gera os dados do mod (data/): loot tables, geração de mundo, danos, tags e receitas.

    python tools/gerar_dados.py

As tabelas do dragão e dos baús partem das do dragão de raio do Ice and Fire (lidas de libs/iceandfire-2.1.13.jar),
trocando os itens pelos de veneno. A função "iceandfire:customize_to_dragon" já troca escamas, ovo e carne pelos do
próprio dragão que morreu, então as entradas do Ice and Fire funcionam como estão.
"""
import json
import os
import shutil
import zipfile

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
JAR = os.path.join(ROOT, 'libs', 'iceandfire-2.1.13.jar')
DATA = os.path.join(ROOT, 'src', 'main', 'resources', 'data')
MOD = 'poisondragons'

_written = []


def write(rel, obj):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write('\n')
    _written.append(rel)


def iaf(rel):
    with zipfile.ZipFile(JAR) as z:
        return json.loads(z.read('data/iceandfire/' + rel).decode('utf-8'))


def replace_names(obj, mapping):
    """Troca valores de "name" (itens) recursivamente."""
    if isinstance(obj, dict):
        return {k: (mapping.get(v, v) if k == 'name' and isinstance(v, str) else replace_names(v, mapping)) for k, v in obj.items()}
    if isinstance(obj, list):
        return [replace_names(v, mapping) for v in obj]
    return obj


# ------------------------------------------------------------------------------------------------------------ loot
def loot_tables():
    for kind in ('female', 'male', 'skeleton'):
        table = iaf('loot_tables/entities/dragon/lightning_dragon_%s.json' % kind)
        for pool in table.get('pools', []):
            pool['name'] = 'poison_dragon_' + kind
        write('%s/loot_tables/entities/poison_dragon_%s.json' % (MOD, kind), table)
        table = iaf('loot_tables/entities/dragon/fire_dragon_%s.json' % kind)
        for pool in table.get('pools', []):
            pool['name'] = 'sculk_dragon_' + kind
        write('%s/loot_tables/entities/sculk_dragon_%s.json' % (MOD, kind), table)

    chest_items = {
        'minecraft:copper_ingot': 'minecraft:gold_ingot',
        'iceandfire:copper_nugget': 'minecraft:gold_nugget',
        'minecraft:amethyst_shard': 'minecraft:emerald',
        'iceandfire:copper_sword': 'minecraft:golden_sword',
        'iceandfire:armor_copper_metal_helmet': 'minecraft:golden_helmet',
        'iceandfire:armor_copper_metal_chestplate': 'minecraft:golden_chestplate',
        'iceandfire:armor_copper_metal_leggings': 'minecraft:golden_leggings',
        'iceandfire:armor_copper_metal_boots': 'minecraft:golden_boots',
        'iceandfire:crackled_gravel': MOD + ':blighted_gravel',
        'iceandfire:crackled_dirt': MOD + ':blighted_dirt',
        'iceandfire:lightning_lily': MOD + ':poison_lily',
        'iceandfire:lightning_stew': MOD + ':poison_stew',
    }
    for src, dst in (('lightning_dragon_roost', 'poison_dragon_roost'),
                     ('lightning_dragon_female_cave', 'poison_dragon_female_cave'),
                     ('lightning_dragon_male_cave', 'poison_dragon_male_cave')):
        table = replace_names(iaf('loot_tables/chest/%s.json' % src), chest_items)
        for pool in table.get('pools', []):
            pool['name'] = dst
            # um toque de veneno: lírios e, raramente, um ovo de dragão de veneno
            pool['entries'].append({'type': 'item', 'name': MOD + ':poison_lily', 'weight': 6,
                                    'functions': [{'function': 'set_count', 'count': {'min': 1, 'max': 3}}]})
            if 'roost' not in dst:
                pool['entries'].append({'type': 'item', 'name': MOD + ':poison_dragon_blood', 'weight': 2})
        write('%s/loot_tables/chests/%s.json' % (MOD, dst), table)

    # tesouro do dragão de sculk: lascas e fragmentos de eco no lugar do ouro, sculk no lugar dos blocos queimados
    sculk_items = {
        'minecraft:gold_ingot': MOD + ':echo_splinter',
        'minecraft:gold_nugget': 'minecraft:sculk',
        'minecraft:emerald': 'minecraft:echo_shard',
    }
    bau_poleiro('sculk', 'fire', sculk_items)
    for kind in ('female', 'male'):
        dst = 'sculk_dragon_%s_cave' % kind
        table = replace_names(iaf('loot_tables/chest/fire_dragon_%s_cave.json' % kind), sculk_items)
        for pool in table.get('pools', []):
            pool['name'] = dst
            pool['entries'].append({'type': 'item', 'name': MOD + ':sculk_dragon_blood', 'weight': 2})
            pool['entries'].append({'type': 'item', 'name': 'minecraft:disc_fragment_5', 'weight': 2})
        write('%s/loot_tables/chests/%s.json' % (MOD, dst), table)


# ------------------------------------------------------------------------------------------------------------ mundo
NEST_BIOMES = '#%s:has_poison_dragon_nests' % MOD


def poleiro(i, biomas, colocacao=None):
    """O ninho de superfície do dragão i: a feature e onde ela é tentada."""
    nome = i + '_dragon_roost'
    write('%s/worldgen/configured_feature/%s.json' % (MOD, nome), {'type': '%s:%s' % (MOD, nome), 'config': {}})
    write('%s/worldgen/placed_feature/%s.json' % (MOD, nome), {'feature': '%s:%s' % (MOD, nome), 'placement': colocacao or [
        {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'}, {'type': 'minecraft:biome'}]})
    write('%s/forge/biome_modifier/add_%s.json' % (MOD, nome), {
        'type': 'forge:add_features', 'biomes': biomas, 'features': '%s:%s' % (MOD, nome), 'step': 'surface_structures'})


def bau_poleiro(i, base, trocar):
    nome = i + '_dragon_roost'
    table = replace_names(iaf('loot_tables/chest/%s_dragon_roost.json' % base), trocar)
    for pool in table.get('pools', []):
        pool['name'] = nome
    write('%s/loot_tables/chests/%s.json' % (MOD, nome), table)


def opcionais(*ids):
    """Entradas de tag que só valem se existirem (outro mod de bioma instalado)."""
    return [{'id': i, 'required': False} for i in ids]


def worldgen():
    # Biomas de outros mods entram pelas tags de convenção (Forge e "c:", que os mods de bioma preenchem) e por nome, sempre
    # opcionais: um mod ausente não quebra nada. Oh The Biomes We've Gone, por exemplo, põe os pântanos dele em
    # forge:is_swamp e as selvas em minecraft:is_jungle.
    write('%s/tags/worldgen/biome/has_poison_dragon_nests.json' % MOD, {
        'replace': False,
        'values': ['minecraft:swamp', 'minecraft:mangrove_swamp', '#minecraft:is_jungle']
                  + opcionais('#forge:is_swamp', '#forge:is_lush', '#c:swamp', '#c:is_swamp', '#c:jungle', '#c:is_jungle',
                              'alexscaves:toxic_caves', 'alexscaves:primordial_caves', 'aether_redux:the_blight',
                              'biomeswevegone:bayou', 'biomeswevegone:cypress_swamplands', 'biomeswevegone:cypress_wetlands',
                              'biomeswevegone:white_mangrove_marshes', 'biomeswevegone:tropical_rainforest',
                              'biomeswevegone:jacaranda_jungle', 'biomeswevegone:fragment_jungle',
                              'biomesoplenty:bayou', 'biomesoplenty:bog', 'biomesoplenty:marsh', 'biomesoplenty:wetland',
                              'biomesoplenty:rainforest', 'biomesoplenty:fungal_jungle', 'biomesoplenty:floodplain',
                              'terralith:tropical_jungle', 'terralith:rocky_jungle', 'terralith:amethyst_rainforest',
                              'terralith:jungle_mountains', 'regions_unexplored:bayou', 'regions_unexplored:fen',
                              'regions_unexplored:marsh', 'regions_unexplored:rainforest', 'regions_unexplored:mangrove_swamp')})

    poleiro('poison', NEST_BIOMES)
    write('%s/worldgen/configured_feature/poison_dragon_cave.json' % MOD, {'type': MOD + ':poison_dragon_cave', 'config': {}})
    write('%s/worldgen/placed_feature/poison_dragon_cave.json' % MOD, {
        'feature': MOD + ':poison_dragon_cave', 'placement': [{'type': 'minecraft:biome'}]})

    # dragão de sculk: a altura é sorteada no fundo do mundo e o bioma é conferido nesse ponto, porque a Deep Dark só
    # existe lá embaixo (a superfície acima dela é outro bioma)
    write('%s/worldgen/configured_feature/sculk_dragon_cave.json' % MOD, {'type': MOD + ':sculk_dragon_cave', 'config': {}})
    fundo = [{'type': 'minecraft:in_square'},
             {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': -48},
                                                           'max_inclusive': {'absolute': -20}}},
             {'type': 'minecraft:biome'}]
    write('%s/worldgen/placed_feature/sculk_dragon_cave.json' % MOD, {'feature': MOD + ':sculk_dragon_cave', 'placement': fundo})
    # o ninho de superfície dele nasce por cima da Deep Dark: o mesmo teste no fundo, e a feature sobe até o chão
    poleiro('sculk', '#%s:has_sculk_dragon_nests' % MOD, fundo)
    # cavernas escuras de outros mods, no mesmo fundo do mundo (-48 a -20); a Cidade Ancestral continua protegida
    write('%s/tags/worldgen/biome/has_sculk_dragon_nests.json' % MOD, {
        'replace': False, 'values': ['minecraft:deep_dark'] + opcionais('#c:deep_dark', '#c:is_deep_dark', 'alexscaves:forlorn_hollows')})
    write('%s/forge/biome_modifier/add_sculk_dragon_cave.json' % MOD, {
        'type': 'forge:add_features', 'biomes': '#%s:has_sculk_dragon_nests' % MOD, 'features': MOD + ':sculk_dragon_cave',
        'step': 'underground_structures'})
    write('%s/tags/blocks/sculk_dragon_cave_ores.json' % MOD, {
        'replace': False, 'values': ['minecraft:deepslate_diamond_ore', 'minecraft:deepslate_lapis_ore']})
    # o Warden não é caça: os dois se entendem pelo som
    write('%s/tags/entity_types/sculk_dragon_targets.json' % MOD, {
        'replace': False, 'values': ['#iceandfire:dragon_targets']})

    lily = iaf('worldgen/configured_feature/lightning_lily.json')
    lily['config']['feature']['feature']['config']['to_place']['state']['Name'] = MOD + ':poison_lily'
    write('%s/worldgen/configured_feature/poison_lily.json' % MOD, lily)
    placed = iaf('worldgen/placed_feature/lightning_lily.json')
    placed['feature'] = MOD + ':poison_lily'
    write('%s/worldgen/placed_feature/poison_lily.json' % MOD, placed)

    for name, feature, step in (('add_poison_dragon_cave', 'poison_dragon_cave', 'underground_structures'),
                                ('add_poison_lily', 'poison_lily', 'vegetal_decoration')):
        write('%s/forge/biome_modifier/%s.json' % (MOD, name), {
            'type': 'forge:add_features', 'biomes': NEST_BIOMES, 'features': MOD + ':' + feature, 'step': step})

    write('%s/tags/blocks/poison_dragon_cave_ores.json' % MOD, {
        'replace': False, 'values': ['minecraft:emerald_ore', 'minecraft:deepslate_emerald_ore']})
    write('%s/tags/entity_types/poison_dragon_targets.json' % MOD, {
        'replace': False, 'values': ['#iceandfire:dragon_targets']})


# ------------------------------------------------------------------------------------------------------------ danos
def damage():
    write('%s/damage_type/dragon_poison.json' % MOD, {
        'message_id': MOD + '.dragon_poison', 'exhaustion': 0.1, 'scaling': 'when_caused_by_living_non_player'})
    write('%s/damage_type/dragon_venom.json' % MOD, {
        'message_id': MOD + '.dragon_venom', 'exhaustion': 0.0, 'scaling': 'never'})
    write('%s/damage_type/dragon_sonic.json' % MOD, {
        'message_id': MOD + '.dragon_sonic', 'exhaustion': 0.0, 'scaling': 'when_caused_by_living_non_player'})
    write('%s/damage_type/dna_breakdown.json' % MOD, {
        'message_id': MOD + '.dna_breakdown', 'exhaustion': 0.0, 'scaling': 'never'})
    venom, sonic = MOD + ':dragon_venom', MOD + ':dragon_sonic'
    write('minecraft/tags/damage_type/bypasses_armor.json', {'replace': False, 'values': [venom, sonic, MOD + ':dragon_end', MOD + ':dna_breakdown']})
    for nome in ('bypasses_effects', 'bypasses_resistance', 'bypasses_enchantments', 'bypasses_invulnerability'):
        write('minecraft/tags/damage_type/%s.json' % nome, {'replace': False, 'values': [MOD + ':dna_breakdown']})
    write('minecraft/tags/damage_type/bypasses_shield.json', {'replace': False, 'values': [sonic]})
    write('minecraft/tags/damage_type/no_knockback.json', {'replace': False, 'values': [venom, sonic]})


def main():
    loot_tables()
    worldgen()
    damage()
    import receitas  # noqa: E402  (tools/receitas.py: receitas, loot de blocos e tags dos itens)
    receitas.main(write, iaf)
    import carinho  # noqa: E402  (tools/carinho.py: presentes dos dragões)
    carinho.tabelas(write)
    print('%d arquivos de dados' % len(_written))


if __name__ == '__main__':
    import sys
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    main()
