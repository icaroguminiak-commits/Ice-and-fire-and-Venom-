"""Amizade com os dragões: o que cada espécie traz de presente e a textura da língua.

- data/.../loot_tables/gameplay/dragon_gift/<espécie>.json   (chamado por gerar_dados.py)
- textures/entity/dragon_tongue.png                          (chamado por gerar_texturas.py; clara, o jogo tinge por espécie)

Cada linha dos presentes é (item, peso, quantidade, qualidade). A qualidade soma ao peso conforme a sorte, que vai de 0 a 2
com a amizade: os melhores amigos trazem mais coisas boas e menos tralha.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from arte import nova  # noqa: E402

MOD = 'poisondragons'
IAF = 'iceandfire:'

# tralha que qualquer bicho acha bonita
TRALHA = [('stick', 5, 1, -2), ('bone', 6, (1, 2), -2), ('feather', 5, (1, 3), -2), ('rotten_flesh', 4, 1, -2)]

PRESENTES = {
    'fire': [('coal', 10, (2, 5), 0), ('cooked_beef', 9, (1, 3), 0), ('cooked_porkchop', 7, (1, 3), 0), ('gold_nugget', 9, (3, 8), 1),
             ('magma_cream', 6, (1, 2), 1), ('blaze_powder', 6, (1, 3), 1), (IAF + 'fire_lily', 6, (1, 2), 1),
             ('gold_ingot', 3, (1, 2), 3), ('blaze_rod', 2, 1, 2), ('fire_charge', 4, (1, 3), 0)],
    'ice': [('snowball', 8, (4, 10), -1), ('packed_ice', 8, (2, 4), 0), ('salmon', 7, (1, 3), 0), (IAF + 'frost_lily', 6, (1, 2), 1),
            (IAF + 'silver_nugget', 9, (3, 8), 1), ('blue_ice', 3, 1, 1), (IAF + 'silver_ingot', 3, (1, 2), 3), (IAF + 'sapphire_gem', 2, 1, 3),
            ('rabbit_foot', 2, 1, 1)],
    'lightning': [('copper_ingot', 9, (2, 5), 0), ('glowstone_dust', 7, (2, 4), 0), ('redstone', 8, (2, 6), 0), (IAF + 'lightning_lily', 6, (1, 2), 1),
                  ('amethyst_shard', 7, (2, 4), 1), ('lightning_rod', 4, 1, 0), ('amethyst_cluster', 2, 1, 3), ('firework_rocket', 5, (1, 3), 0)],
    'poison': [('slime_ball', 9, (1, 4), 0), ('spider_eye', 7, (1, 2), -1), ('glow_berries', 8, (2, 5), 0), (MOD + ':poison_lily', 6, (1, 2), 1),
               (MOD + ':emerald_nugget', 9, (2, 6), 1), ('lily_pad', 6, (1, 3), 0), ('emerald', 3, 1, 3), ('honey_bottle', 4, 1, 1),
               ('fermented_spider_eye', 3, 1, 0)],
    'sculk': [('sculk', 9, (2, 4), 0), ('bone', 8, (2, 5), 0), ('candle', 6, (1, 3), 0), ('experience_bottle', 6, (1, 3), 2),
              ('sculk_vein', 6, (2, 4), 0), (MOD + ':echo_splinter', 6, (1, 2), 2), ('disc_fragment_5', 2, 1, 1), ('echo_shard', 1, 1, 2),
              ('name_tag', 2, 1, 1)],
    'water': [('cod', 9, (1, 4), 0), ('tropical_fish', 6, 1, 0), ('kelp', 7, (2, 5), -1), ('prismarine_shard', 8, (2, 4), 1),
              ('prismarine_crystals', 6, (1, 4), 1), (IAF + 'shiny_scales', 5, (1, 2), 1), ('ink_sac', 6, (1, 3), 0), ('nautilus_shell', 3, 1, 3),
              ('sea_pickle', 5, (1, 3), 0), ('heart_of_the_sea', 0, 1, 1)],
    'bacteria': [('pink_petals', 9, (2, 5), 0), ('pink_tulip', 7, (1, 2), 0), ('red_mushroom', 7, (1, 3), 0), ('brown_mushroom', 7, (1, 3), 0),
                 ('honey_bottle', 6, 1, 1), ('sweet_berries', 7, (2, 5), 0), ('cake', 3, 1, 1), ('slime_ball', 6, (1, 3), 0),
                 ('ghast_tear', 1, 1, 2), ('golden_apple', 1, 1, 2)],
    'ghost': [(IAF + 'ectoplasm', 9, (1, 3), 1), ('phantom_membrane', 7, (1, 2), 1), ('soul_lantern', 5, 1, 0), ('paper', 6, (1, 3), -1),
              (IAF + 'manuscript', 5, (1, 2), 1), ('ender_pearl', 5, (1, 2), 2), ('gold_nugget', 7, (2, 6), 0), ('clock', 3, 1, 1),
              ('experience_bottle', 5, (1, 3), 2), ('saddle', 2, 1, 1)],
    'wind': [('feather', 9, (2, 5), 0), ('iron_nugget', 9, (3, 8), 1), ('white_wool', 6, (1, 2), 0), ('raw_iron', 6, (1, 3), 1),
             ('dandelion', 6, (1, 3), -1), ('iron_ingot', 5, (1, 2), 2), ('quartz', 5, (1, 3), 0), ('phantom_membrane', 3, 1, 2),
             ('string', 6, (1, 3), 0), ('firework_rocket', 4, (1, 3), 0)],
    'end': [('ender_pearl', 9, (1, 2), 1), ('chorus_fruit', 9, (2, 5), 0), ('obsidian', 6, (1, 3), 0), ('end_stone', 7, (3, 8), -1),
            ('popped_chorus_fruit', 6, (1, 4), 0), ('end_rod', 5, (1, 3), 1), ('ender_eye', 3, 1, 2), ('purpur_block', 5, (2, 5), 0),
            ('chorus_flower', 3, 1, 1), ('dragon_breath', 2, 1, 2), ('shulker_shell', 1, 1, 3)],
    'generic': [('cooked_beef', 8, (1, 3), 0), ('gold_nugget', 8, (2, 6), 1), ('iron_nugget', 8, (3, 8), 0), ('leather', 7, (1, 3), 0),
                ('iron_ingot', 4, (1, 2), 2), ('gold_ingot', 2, 1, 2)],
}


def _entrada(item, peso, qtd, qualidade):
    e = {'type': 'minecraft:item', 'name': item if ':' in item else 'minecraft:' + item, 'weight': peso}
    if qualidade:
        e['quality'] = qualidade
    if qtd != 1:
        e['functions'] = [{'function': 'minecraft:set_count',
                           'count': {'type': 'minecraft:uniform', 'min': qtd[0], 'max': qtd[1]}}]
    return e


def tabelas(write):
    for especie, itens in PRESENTES.items():
        write('%s/loot_tables/gameplay/dragon_gift/%s.json' % (MOD, especie), {
            'type': 'minecraft:gift',
            'pools': [{'rolls': 1, 'entries': [_entrada(*i) for i in itens + TRALHA]}]})


def gerar_todos(gravar):
    """Língua clara, com o sulco no meio e as bordas mais escuras."""
    t = nova(8, 8)
    for y in range(8):
        for x in range(8):
            v = 206 if x in (3, 4) else 255 if 1 < x < 6 else 226
            if (x * 3 + y * 5) % 7 == 0:
                v -= 14
            t.set(x, y, (v, v, v, 255))
    gravar(t, 'entity/dragon_tongue')


if __name__ == '__main__':
    import arte
    gerar_todos(arte.salvar)
