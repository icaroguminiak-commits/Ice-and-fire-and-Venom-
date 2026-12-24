"""O que é próprio do dragão do End (atlas das peças dele, ver EnderParts; ícone do Toque do Vazio; pilha de pérolas; perto de
quais estruturas ele faz ninho) e o Amuleto Farejador.

Os geradores do projeto chamam este módulo, como colares.py. Sozinho, `python tools/fim.py` regrava só as texturas daqui.
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import arte  # noqa: E402
from arte import Degrade, Ruido, clamp, mapear, nova, tex_iaf  # noqa: E402

MOD = 'poisondragons'
AMULETO = 'wyrmseeker_amulet'
MAIOR = 'greater_wyrmseeker_amulet'
PILHA = 'pearl_pile'

# estruturas abandonadas do jogo; as vilas abandonadas não têm id próprio e são reconhecidas no código (AbandonedPlaces)
ABANDONADAS = ['#minecraft:mineshaft', 'minecraft:stronghold', 'minecraft:desert_pyramid', 'minecraft:jungle_pyramid', 'minecraft:trail_ruins',
               'minecraft:ancient_city', 'minecraft:ruined_portal', 'minecraft:ruined_portal_desert', 'minecraft:ruined_portal_jungle',
               'minecraft:ruined_portal_swamp', 'minecraft:ruined_portal_mountain']
# as de outros mods só contam se o mod estiver instalado
DE_MODS = ['iceandfire:graveyard', 'iceandfire:mausoleum', 'cataclysm:abandoned_village', 'cataclysm:abandoned_temple', 'cataclysm:abandoned_spire',
           'cataclysm:cursed_pyramid', 'biomeswevegone:abandoned_prairie_house', 'biomeswevegone:village/forgotten', 'legendary_monsters:ancient_stronghold',
           'legendary_monsters:ancient_tower_remains', 'legendary_monsters:collapsed_kingdom', 'legendary_monsters:ruined_pyramid']


def itens():
    return [AMULETO, MAIOR]


def contrato():
    return ['item/' + AMULETO, 'item/' + MAIOR, 'mob_effect/void_touch', 'models/enddragon/ender', 'block/' + PILHA]


def dados(write):
    import receitas as r

    write('%s/tags/worldgen/structure/abandoned.json' % MOD, {
        'replace': False, 'values': ABANDONADAS + [{'id': i, 'required': False} for i in DE_MODS]})
    r.shaped(write, AMULETO, [' C ', 'BOB', 'AGA'], {
        'C': 'minecraft:chain', 'B': 'iceandfire:dragonbone', 'O': 'minecraft:compass', 'A': 'minecraft:amethyst_shard',
        'G': {'tag': 'forge:ingots/gold'}}, AMULETO)
    r.shaped(write, MAIOR, ['SES', 'DAD', 'SNS'], {
        'S': 'minecraft:echo_shard', 'E': 'minecraft:ender_eye', 'D': {'tag': 'forge:gems/diamond'}, 'A': AMULETO,
        'N': {'tag': 'forge:ingots/netherite'}}, MAIOR)
    write('curios/tags/items/necklace.json', {'replace': False, 'values': ['%s:%s' % (MOD, i) for i in itens()]})
    write('%s/curios/entities/player.json' % MOD, {'entities': ['player'], 'slots': ['necklace']})
    # cada pérola rende duas camadas, e a pilha devolve uma a cada duas
    r.shapeless(write, PILHA, ['minecraft:ender_pearl'], PILHA, 2, category='building')

    def camadas(n):
        return {'condition': 'minecraft:block_state_property', 'block': '%s:%s' % (MOD, PILHA), 'properties': {'layers': str(n)}}
    write('%s/loot_tables/blocks/%s.json' % (MOD, PILHA), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'entries': [{
            'type': 'minecraft:item', 'name': 'minecraft:ender_pearl', 'conditions': [camadas(n)],
            'functions': [{'function': 'minecraft:set_count', 'count': n // 2}]} for n in range(2, 9)]},
            {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:ender_pearl'}],
             'conditions': [{'condition': 'minecraft:any_of', 'terms': [camadas(n) for n in (1, 3, 5, 7)]},
                            {'condition': 'minecraft:random_chance', 'chance': 0.5}]}]})


def modelos(g):
    for i in itens():
        g.item_simples(i)


# ============================================================================ texturas

def _hex(h):
    return arte.rgb(int(h.lstrip('#'), 16))


def _deg(*cores):
    n = len(cores) - 1
    return Degrade([(i / n, _hex(c)) for i, c in enumerate(cores)])


def _casa(img, cx, cy, f):
    """Pinta a casa de 8x8 (cx, cy); f(x, y) devolve (cor, alfa)."""
    for y in range(8):
        for x in range(8):
            cor, a = f(x, y)
            img.set(cx * 8 + x, cy * 8 + y, list(cor) + [a])


def atlas():
    """32x32 em casas de 8x8: placas, obsidiana, moldura / púrpura, vara, coro, flor / miolo e vidro do cristal, olho, base."""
    img, rn = nova(32, 32), Ruido(611)
    cinza, escuro = _deg('#3B3A42', '#6B6A74', '#98979F', '#C9C8CE'), _deg('#1D1B22', '#3A3842', '#5B5964', '#7F7D88')
    obs = _deg('#07050D', '#150F24', '#2C1D4A', '#6A4FA0')
    pedra = _deg('#8F9060', '#C4C590', '#DDDFA5', '#F6F7D2')
    purpura = _deg('#6E4A6E', '#94649A', '#AA7BAA', '#D9B0D8')

    def placa(deg, s):
        # riscos na vertical e a borda clara em cima, como as escamas do Ender Dragon
        def f(x, y):
            v = 0.42 + 0.30 * rn.aleat(x + s, 5) + 0.16 * (rn.aleat(x + s, y + s) - 0.5) + (0.28 if y == 0 else -0.16 if y == 7 else 0) - 0.12 * (x in (0, 7))
            return deg(clamp(v)), 255
        return f
    _casa(img, 0, 0, placa(cinza, 1))
    _casa(img, 1, 0, placa(escuro, 9))
    _casa(img, 2, 0, lambda x, y: (obs(clamp(rn.aleat(x, y + 30) ** 1.8 + (0.15 if (x + y) % 5 == 0 else 0))), 255))

    def moldura(x, y):
        borda = x in (0, 7) or y in (0, 7)
        v = 0.55 + 0.35 * (rn.aleat(x, y + 60) - 0.5) + (0.22 if y == 0 else 0) - (0.2 if y == 7 else 0)
        if not borda and (x in (1, 6) or y in (1, 6)):
            return _deg('#1F4A44', '#357C70', '#58B09C')(clamp(v)), 255  # o friso verde da moldura do portal
        return pedra(clamp(v)), 255
    _casa(img, 3, 0, moldura)

    def tijolo(x, y):
        junta = y % 4 == 3 or x == (3 if y < 4 else 7)
        return purpura(clamp(0.12 if junta else 0.55 + 0.4 * (rn.aleat(x // 2, y + 80) - 0.4) + (0.15 if y % 4 == 0 else 0))), 255
    _casa(img, 0, 1, tijolo)
    vara = _deg('#D9C9E8', '#F1E6F8', '#FFFFFF')
    _casa(img, 1, 1, lambda x, y: (vara(clamp(0.45 + 0.5 * rn.aleat(x, y + 90) + (0.3 if x in (3, 4) else 0))), 255))
    caule = _deg('#3E2240', '#5E3A62', '#7D5682', '#A07BA3')
    _casa(img, 2, 1, lambda x, y: (caule(clamp(0.2 + 0.7 * rn.aleat(x, y + 110) + (0.2 if y == 0 else 0))), 255))

    def flor(x, y):
        d = max(abs(x - 3.5), abs(y - 3.5))
        if d < 1:
            return _hex('#FFF7FF'), 255
        if (x in (0, 7)) and (y in (0, 7)):
            return _hex('#6B4570'), 255
        return _deg('#8E5F93', '#C79ACB', '#F2DDF2', '#FFFFFF')(clamp(0.95 - d * 0.2 + 0.25 * (rn.aleat(x, y + 130) - 0.5))), 255
    _casa(img, 3, 1, flor)

    def miolo(x, y):
        runa = (x * 3 + y * 5 + (x * y) % 3) % 7 < 2
        return (_hex('#FFFFFF') if runa else _deg('#8C1E8E', '#D83FC8', '#FF8AF0')(clamp(rn.aleat(x, y + 150)))), 255
    _casa(img, 0, 2, miolo)

    def vidro(x, y):
        borda = x in (0, 7) or y in (0, 7)
        brilho = (x, y) in ((2, 2), (3, 2), (2, 3), (5, 5))
        if not borda and not brilho:
            return (0, 0, 0), 0  # o jogo recorta: dá para ver o miolo
        return _deg('#8FA9C8', '#C9DCF0', '#FFFFFF')(clamp(1.0 if brilho else 0.3 + 0.6 * rn.aleat(x, y + 170))), 255
    _casa(img, 1, 2, vidro)

    def olho(x, y):
        d = math.hypot(x - 3.5, y - 3.5)
        if abs(x - 3.5) < 1 and abs(y - 3.5) < 3:
            return _hex('#0A1F18'), 255
        return _deg('#E9FFB0', '#8FE07A', '#2F9A6A', '#0F4A42', '#0A2A2A')(clamp(d / 4.6)), 255
    _casa(img, 2, 2, olho)
    _casa(img, 3, 2, placa(_deg('#5E4A62', '#8A7090', '#B79BBB', '#E3CDE4'), 200))
    return img


def icone_vazio():
    """Ícone 18x18: um olho de enderman preso num redemoinho de portal."""
    img, deg = nova(18, 18), _deg('#2A0B45', '#7A28B8', '#C04FEF', '#F5C4FF')
    for y in range(18):
        for x in range(18):
            dx, dy = x - 8.5, y - 8.5
            d, ang = math.hypot(dx, dy), math.atan2(dy, dx)
            if 4.2 < d < 8.4:
                v = 0.5 + 0.5 * math.sin(ang * 3 + d * 1.1)
                if v > 0.34:
                    img.set(x, y, list(deg(clamp(v * (1.25 - d / 11)))) + [255])
    for x in range(5, 13):
        for y in range(7, 11):
            canto = x in (5, 12) and y in (7, 10)
            if not canto:
                img.set(x, y, list(_hex('#FFFFFF' if x in (8, 9) and y in (8, 9) else '#E079FA' if 6 < x < 11 else '#A021C8')) + [255])
    return img


def pilha_perolas():
    """Pérolas do End amontoadas: verde-azulado escuro com reflexos claros e, aqui e ali, um olho do End."""
    deg = _deg('#05201D', '#0E4A44', '#1C7A6C', '#38B8A0', '#C4FFE9')
    img, rn = mapear(tex_iaf('block/goldpile'), deg, gama=1.1), Ruido(94)
    olho = _deg('#1F5A2C', '#7DBE4E', '#EAFFB0')
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.get(x, y)
            if a and rn.aleat(x // 3 + 11, y // 3 + 29) < 0.12:
                img.set(x, y, list(olho(clamp((r + g + b) / 520.0))) + [255])
    return img


def amuleto(maior=False):
    """Um olho de dragão engastado em osso, com duas presas, pendurado numa corrente de ouro. O maior é de netherita, com o
    olho azul do End, presas de diamante e um cristal comprido."""
    linhas = ['....c.dd.c......',
              '..cb......bc....',
              '.cb........bd...',
              '.b..........c...',
              '.c..........b...',
              '..b..oOOo..c....',
              '..dcOwwwwOcd....',
              '...OwrRRrwO.....',
              '..owrRkkRrwo....',
              '..OwRykkyRwO....',
              '..owrRkkRrwo....',
              '...OwrRRrwO.....',
              '..wOOwwwwOOw....',
              '..Ww.oOOo.wW....',
              '...W..aa..W.....',
              '......a.........']
    cores = {'a': '#B57BFF', 'b': '#A9690F', 'c': '#E8A91E', 'd': '#FFF0A0', 'o': '#6E6551', 'O': '#A89D80', 'w': '#E4DBC2', 'W': '#FFFBEA',
             'r': '#7A1208', 'R': '#E0480F', 'y': '#FFC93A', 'k': '#140503'}
    if maior:
        linhas = linhas[:5] + ['..bd.oOOo.dc....'] + linhas[6:12] + ['.WwOOwwwwOOwW...', '.WW..oOOo..WW...', '..W..oaao..W....', '......aa........']
        cores = {'a': '#5BE8D8', 'b': '#5A4A66', 'c': '#8D7BA0', 'd': '#D9C8F0', 'o': '#1E1A22', 'O': '#3A333F', 'w': '#6B5F73', 'W': '#8FF5EC',
                 'r': '#0C2A78', 'R': '#1F7BE0', 'y': '#B8FFF4', 'k': '#07040F'}
    img = nova(16, 16)
    for y, linha in enumerate(linhas):
        for x, c in enumerate(linha):
            if c != '.' and x + 1 < 16:
                img.set(x + 1, y, list(_hex(cores[c])) + [255])
    return img


def gerar_todos(gravar):
    gravar(atlas(), 'models/enddragon/ender')
    gravar(icone_vazio(), 'mob_effect/void_touch')
    gravar(pilha_perolas(), 'block/' + PILHA)
    gravar(amuleto(), 'item/' + AMULETO)
    gravar(amuleto(True), 'item/' + MAIOR)


if __name__ == '__main__':
    gerar_todos(lambda img, rel: arte.salvar(img, rel))
    print('%d texturas' % len(arte.GERADOS))
