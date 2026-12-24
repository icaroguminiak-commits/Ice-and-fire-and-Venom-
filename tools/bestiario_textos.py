"""Os textos do bestiário, em inglês e português, na voz do explorador que escreve o livro do Ice and Fire.

Cada capítulo é (ID, (título em inglês, em português), [blocos]). O livro guarda os capítulos pela ordem: um capítulo novo entra
sempre no FIM da lista. As páginas se enchem sozinhas; PAG começa uma página dupla e COL passa para a folha seguinte.
"""


def T(en, pt):
    return (lambda l, i: l.texto((en, pt)[i]),)


def H(en, pt, resto=3):
    return (lambda l, i: l.titulo((en, pt)[i], resto),)


def L(*linhas):
    return (lambda l, i: l.lista([x[i] for x in linhas]),)


def FIG(nome, escala=1.0, legenda=None):
    return (lambda l, i: l.figura(nome, escala, legenda[i] if legenda else None),)


def ITENS(*ids, tam=20):
    return (lambda l, i: l.fila(list(ids), tam),)


def REC(*nomes):
    return (lambda l, i: l.receitas(list(nomes)),)


def SOMA(*ids):
    return (lambda l, i: l.formula(list(ids[:-1]), ids[-1]),)


def FORJA(tipo):
    return (lambda l, i: l.forja(tipo),)


PAG = (lambda l, i: l.pagina(),)
COL = (lambda l, i: l.proxima(),)


def dragao(id, d):
    """Os capítulos dos dragões seguem todos o mesmo caminho: quem é, como ataca, as quatro cores, ovo e espólios."""
    v = d['cores']
    return [
        T(*d['quem']), FIG(id + '_0'), COL,
        T(*d['onde']), ITENS(*d['tesouro']), T(*d['habito']),
        PAG, T(*d['sopro']), FIG(id + '_sopro', 0.72), T(*d['carga']), COL,
        H(*d['efeito'][0]), T(*d['efeito'][1]), T(*d['dica']),
        PAG, FIG(id + '_0', 0.66, v[0]), FIG(id + '_1', 0.66, v[1]), COL,
        FIG(id + '_2', 0.66, v[2]), FIG(id + '_3', 0.66, v[3]),
        PAG, T(*d['ovo']), ITENS(*['dragonegg_' + x for x in d['ids']]), T(*d['cruzar']), REC(d['ensopado']), COL,
        T(*d['espolio']), ITENS(id + '_dragon_blood', id + '_dragon_heart', id + '_dragon_flesh', 'dragonscales_' + d['ids'][0],
                                'dragon_skull_' + id),
        REC('dragonbone_sword_' + id, 'summoning_crystal_' + id), T(*d['armadura']),
    ]


CAPITULOS = [
    ('POISON', ('Poison Dragon', 'Dragão Venenoso'), dragao('poison', {
        'ids': ('jade', 'peridot', 'chartreuse', 'sulfur'),
        'cores': (('Jade', 'Jade'), ('Peridot', 'Peridoto'), ('Chartreuse', 'Chartreuse'), ('Sulfur', 'Enxofre')),
        'quem': ('The locals warned me about the green fog. What breathes it is a cousin of the lightning dragon, overgrown by its own swamp: '
                 'moss hangs from the wings and mushrooms sprout along the spine.',
                 'Os moradores me avisaram da névoa verde. Quem a sopra é um primo do dragão de raio tomado pelo próprio pântano: musgo '
                 'pende das asas e cogumelos brotam do dorso.'),
        'onde': ('Seek it in swamps, mangroves and jungles. Its roosts are clearings of blighted ground, and its caves are lined with emerald '
                 'ore. Instead of gold, it hoards emerald nuggets.',
                 'Procure-o em pântanos, manguezais e selvas. O ninho é uma clareira de chão contaminado, e a caverna tem minério de esmeralda. '
                 'No lugar do ouro, ele junta pepitas de esmeralda.'),
        'tesouro': ('emerald_pile', 'emerald_nugget', 'poison_lily', 'blighted_grass'),
        'habito': ('It hunts at dusk and by night, and rain wakes it too. On dry days it sleeps, and that is the time to approach. Look for poison '
                   'lilies: they grow where it lives.',
                   'Caça ao anoitecer e à noite, e a chuva também o acorda. Nos dias secos ele dorme, e essa é a hora de chegar perto. '
                   'Procure lírios venenosos: crescem onde ele vive.'),
        'sopro': ('Its breath is a stream of toxic gas. Grass, dirt and stone turn blighted for a while, plants wither, and a cloud may linger '
                  'on the ground.',
                  'O sopro é um jato de gás tóxico. Grama, terra e pedra ficam contaminadas por um tempo, as plantas murcham, e às vezes uma '
                  'nuvem fica no chão.'),
        'carga': ('Older ones also spit a ball of venom that bursts into a large cloud.',
                  'Os mais velhos também cospem uma bola de peçonha, que estoura numa nuvem grande.'),
        'efeito': (('Dragon Venom', 'Peçonha Dracônica'),
                   ('Do not mistake it for common poison. This one can kill, and each level eats away 2 points of armor.',
                    'Não confunda com o veneno comum. Esta pode matar, e cada nível corrói 2 pontos de armadura.')),
        'dica': ('A full set of its scales makes the wearer immune to poison and venom alike. Fire, water, ghosts and wind get the better of '
                 'this dragon; bring a blade of one of them.',
                 'Um conjunto completo das escamas dele deixa quem o veste imune a veneno e peçonha. Fogo, água, fantasma e vento levam '
                 'vantagem sobre este dragão; leve uma lâmina de um deles.'),
        'ovo': ('The egg hatches on mud, muddy mangrove roots, moss or any blighted block, in about six minutes. Inside a cloud of poison it goes '
                'three times faster.',
                'O ovo choca sobre lama, raízes de mangue com lama, musgo ou bloco contaminado, em uns seis minutos. Dentro de uma nuvem de '
                'veneno, vai três vezes mais rápido.'),
        'cruzar': ('A grown pair fed with this stew will breed:', 'Um casal adulto que come este ensopado cruza:'),
        'ensopado': 'poison_lily_mixture',
        'espolio': ('A fallen dragon yields scales, bones, blood, flesh and, once, its heart. The flesh burns the throat. I do not recommend it.',
                    'Um dragão abatido rende escamas, ossos, sangue, carne e, uma única vez, o coração. A carne queima a garganta. Não recomendo.'),
        'armadura': ('The sword poisons, slows and weakens.', 'A espada envenena, atrasa e enfraquece.'),
    })),
    ('SCULK', ('Sculk Dragon', 'Dragão de Sculk'), dragao('sculk', {
        'ids': ('sculk', 'warden', 'echo', 'deepslate'),
        'cores': (('Sculk', 'Sculk'), ('Warden', 'Warden'), ('Echo', 'Eco'), ('Deepslate', 'Ardósia Profunda')),
        'quem': ('In the Deep Dark I learned to walk on wool. This beast has the build of a fire dragon and the skin of the dark itself, with '
                 'spots that beat like a heart.',
                 'Na Deep Dark aprendi a andar sobre lã. Esta fera tem o porte de um dragão de fogo e a pele da própria escuridão, com '
                 'pontos que batem como um coração.'),
        'onde': ('Its caves are in the Deep Dark, never inside an Ancient City. A sculk roost on the surface is a sign of what lies far below. '
                 'It hoards splinters of echo shards.',
                 'As cavernas ficam na Deep Dark, nunca dentro de uma Cidade Ancestral. Um ninho de sculk na superfície é sinal do que há lá '
                 'embaixo. Ele junta lascas de eco.'),
        'tesouro': ('echo_pile', 'echo_splinter', 'minecraft:sculk_catalyst', 'minecraft:sculk_sensor'),
        'habito': ('The hour means nothing to it: it sleeps until it hears you, from up to 18 blocks. The first noise only makes its antennae '
                   'click. The second wakes it, with you as its target. Sneak.',
                   'A hora não importa: ele dorme até ouvir você, a até 18 blocos. O primeiro barulho só faz as antenas estalarem. O segundo o '
                   'acorda, já com você na mira. Ande agachado.'),
        'sopro': ('It breathes rings of sound. They ignore armor, darken your sight and leave sculk on the ground.',
                  'Ele sopra anéis de som. Eles ignoram a armadura, escurecem a visão e deixam sculk no chão.'),
        'carga': ('Its charge is the sonic boom of the Warden, straight through walls, for 22 to 46 blocks.',
                  'A carga é a explosão sônica do Warden: atravessa paredes, por 22 a 46 blocos.'),
        'efeito': (('Darkness', 'Escuridão'),
                   ('Breath, bite and blade all bring the same Darkness the Warden does. The dragon itself suffers neither darkness nor sound.',
                    'Sopro, mordida e lâmina trazem a mesma Escuridão do Warden. O próprio dragão não sofre nem com ela nem com o som.')),
        'dica': ('A full set of its scales silences your steps: sensors, the Warden and the sleeping dragon will not hear you. Fire, poison and '
                 'bacteria are its weaknesses.',
                 'Um conjunto completo das escamas dele cala os seus passos: nem sensores, nem o Warden, nem o dragão dormindo ouvem você. '
                 'Fogo, veneno e bactéria são as fraquezas.'),
        'ovo': ('The egg hatches on sculk, in the dark (light 7 or less), in about six minutes. On a sculk catalyst it goes three times faster.',
                'O ovo choca sobre sculk, no escuro (luz 7 ou menos), em uns seis minutos. Sobre um catalisador de sculk, vai três vezes mais '
                'rápido.'),
        'cruzar': ('A grown pair fed with this stew will breed:', 'Um casal adulto que come este ensopado cruza:'),
        'ensopado': 'sculk_stew',
        'espolio': ('Its remains still hum. One echo shard splits into nine splinters, and nine splinters make a shard again. Eating the flesh '
                    'darkens your sight.',
                    'Os restos ainda zumbem. Um fragmento de eco se parte em nove lascas, e nove lascas refazem o fragmento. Comer a carne '
                    'escurece a visão.'),
        'armadura': ('Each blow of the sword lets out a pulse that ignores armor.', 'Cada golpe da espada solta um pulso que ignora armadura.'),
    })),
    ('WATER', ('Water Dragon', 'Dragão de Água'), dragao('water', {
        'ids': ('mist', 'shoal', 'lagoon', 'tide'),
        'cores': (('Mist', 'Névoa'), ('Shoal', 'Cardume'), ('Lagoon', 'Laguna'), ('Tide', 'Maré')),
        'quem': ('I took it for a reef until the reef opened its eyes. Kin to the ice dragon, it carries coral for horns, the gills of an axolotl '
                 'and a beard of kelp.',
                 'Achei que era um recife, até o recife abrir os olhos. Parente do dragão de gelo, tem chifres de coral, brânquias de axolote '
                 'e uma barbicha de algas.'),
        'onde': ('Its caves lie under the bed of oceans, beaches and rivers, walled with prismarine. On open sea the roost is a small island. It '
                 'hoards prismarine where others keep silver.',
                 'As cavernas ficam sob o leito de oceanos, praias e rios, com paredes de prismarinho. No mar aberto o ninho é uma ilhota. Ele '
                 'junta prismarinho onde outros guardam prata.'),
        'tesouro': ('prismarine_pile', 'minecraft:prismarine_shard', 'minecraft:prismarine_crystals', 'minecraft:sea_lantern'),
        'habito': ('It breathes water, no current can move it, and it swims far faster than an ice dragon, even with a rider. It leaves the water '
                   'only to chase prey.',
                   'Respira na água, nenhuma corrente o leva e nada bem mais rápido que um dragão de gelo, mesmo montado. Só sai da água para '
                   'perseguir uma presa.'),
        'sopro': ('Its breath is a thin jet of pressurized water. It shoves the victim, puts out fires and hardens lava.',
                  'O sopro é um jato fino de água pressurizada. Empurra a vítima, apaga o fogo e endurece a lava.'),
        'carga': ('The charge is a shot that bursts on impact and hurls everything away.',
                  'A carga é um disparo que estoura no alvo e joga tudo para longe.'),
        'efeito': (('Soaked', 'Encharcado'),
                   ('You move and strike 10% slower and cannot catch fire, but lightning hurts 50% more. Endermen, blazes and all that fear '
                    'water lose health.',
                    'Você anda e ataca 10% mais devagar e não pega fogo, mas o raio fere 50% mais. Endermen, blazes e todos os que temem a '
                    'água perdem vida.')),
        'dica': ('A full set of its scales lets you breathe underwater and never be soaked. Ice, lightning and bacteria are its weaknesses.',
                 'Um conjunto completo das escamas dele deixa você respirar embaixo da água e nunca ficar encharcado. Gelo, raio e bactéria '
                 'são as fraquezas.'),
        'ovo': ('The egg hatches on prismarine of any kind, a sea lantern or a wet sponge, in about six minutes.',
                'O ovo choca sobre qualquer prismarinho, lanterna do mar ou esponja molhada, em uns seis minutos.'),
        'cruzar': ('A grown pair fed with this stew will breed:', 'Um casal adulto que come este ensopado cruza:'),
        'ensopado': 'water_stew',
        'espolio': ('The scales never quite dry. Eating the flesh leaves you soaked, which is less harmful than it is embarrassing.',
                    'As escamas nunca secam de todo. Comer a carne deixa você encharcado, o que é menos perigoso do que vergonhoso.'),
        'armadura': ('The sword strikes like a wave: extra damage, soaking and a shove.',
                     'A espada bate como uma onda: dano extra, encharca e empurra.'),
    })),
    ('BACTERIA', ('Bacteria Dragon', 'Dragão Bactéria'), dragao('bacteria', {
        'ids': ('crimson', 'pallid', 'necrotic', 'septic'),
        'cores': (('Fuchsia', 'Fúcsia'), ('Blush', 'Rosa Pastel'), ('Orchid', 'Orquídea'), ('Rose', 'Rosa')),
        'quem': ('The most beautiful dragon I have met, and the one I least wish to touch. The broken shackles on its legs tell me that someone '
                 'made it, and that it left.',
                 'O dragão mais bonito que já vi, e o que menos quero tocar. As algemas partidas nas patas contam que alguém o criou, e que ele '
                 'foi embora.'),
        'onde': ('It nests beneath mushroom fields and dark forests, among packed mud and wart blocks. Its bed is not of gold but of coal.',
                 'Faz ninho sob campos de cogumelos e florestas escuras, entre lama compactada e blocos de fungo. A cama não é de ouro, e sim de '
                 'carvão.'),
        'tesouro': ('coal_pile', 'minecraft:coal', 'minecraft:mycelium', 'minecraft:fermented_spider_eye'),
        'habito': ('Slender, with a collar of petals and long lashes, it moves with more grace than any other. The holes in its wings are not '
                   'wounds: they are still growing.',
                   'Esguio, com um colar de pétalas e cílios compridos, move-se com mais graça que qualquer outro. Os furos nas asas não são '
                   'feridas: elas ainda estão crescendo.'),
        'sopro': ('Its breath is a narrow beam wrapped in a pink double helix. Where it lands, dirt turns to mycelium and flowers to '
                  'mushrooms.',
                  'O sopro é um feixe estreito dentro de uma espiral dupla rosa. Onde bate, terra vira micélio e flores viram cogumelos.'),
        'carga': ('The charge flies straight, with the same helix, and corrupts the ground around.',
                  'A carga voa reta, com a mesma espiral, e corrompe o chão em volta.'),
        'efeito': (('Infection', 'Infecção'),
                   ('It can kill. It halves all healing, sickens you and jumps to any creature within 2.5 blocks. Stay away from your friends, '
                    'and from your animals.',
                    'Pode matar. Corta a cura pela metade, enjoa e pula para qualquer criatura a até 2,5 blocos. Fique longe dos amigos, e dos '
                    'seus animais.')),
        'dica': ('Being hit again makes it last longer, then worse. A full set of its scales is immune. Ice, poison, ghosts and the End are its '
                 'weaknesses.',
                 'Levar outro jato faz durar mais e depois piorar. O conjunto completo das escamas dele é imune. Gelo, veneno, fantasma e End '
                 'são as fraquezas.'),
        'ovo': ('The egg hatches on mycelium, nether wart block, mud, rooted dirt or red mushroom block, in about six minutes.',
                'O ovo choca sobre micélio, bloco de fungo do Nether, lama, terra enraizada ou bloco de cogumelo vermelho, em uns seis minutos.'),
        'cruzar': ('A grown pair fed with this stew will breed:', 'Um casal adulto que come este ensopado cruza:'),
        'ensopado': 'bacteria_stew',
        'espolio': ('Handle everything with gloves. Eating the flesh infects you, as anyone could have told me.',
                    'Mexa em tudo de luvas. Comer a carne infecta, como qualquer um poderia ter me avisado.'),
        'armadura': ('The sword infects with every blow, and the infection spreads.', 'A espada infecta a cada golpe, e a infecção se espalha.'),
    })),
    ('GHOST', ('Ghost Dragon', 'Dragão Fantasma'), dragao('ghost', {
        'ids': ('specter', 'mirage', 'phantasm', 'aurora'),
        'cores': (('Specter', 'Espectro'), ('Mirage', 'Miragem'), ('Phantasm', 'Fantasmagórico'), ('Aurora', 'Aurora')),
        'quem': ('Some dragons do not accept that they have died. Through the pale skin one sees the bones, and among them a heart of light. It '
                 'casts no shadow.',
                 'Alguns dragões não aceitam que morreram. Pela pele pálida se veem os ossos e, entre eles, um coração de luz. Não faz sombra.'),
        'onde': ('It haunts the ground beneath old growth taigas and windswept hills. In the roost there is soul sand, bone and lanterns, and in '
                 'place of silver, heaps of ectoplasm.',
                 'Assombra o subsolo das taigas antigas e das colinas ventosas. No ninho há areia das almas, ossos e lanternas e, no lugar da '
                 'prata, montes de ectoplasma.'),
        'tesouro': ('ectoplasm_pile', 'iceandfire:ectoplasm', 'minecraft:soul_lantern', 'minecraft:bone_block'),
        'habito': ('One arrow in four passes right through it. Every two layers of its hoard yield one ectoplasm.',
                   'Uma em cada quatro flechas passa direto por ele. Cada duas camadas do tesouro rendem um ectoplasma.'),
        'sopro': ('It spits shots of ectoplasm. Each one first implodes, pulling in all who are near, and half a second later explodes.',
                  'Ele cospe tiros de ectoplasma. Cada um primeiro implode, puxando quem está perto, e meio segundo depois explode.'),
        'carga': ('The charge is a heavier shot, with a stronger pull, and opens a crater.',
                  'A carga é um tiro mais pesado, puxa mais forte e abre uma cratera.'),
        'efeito': (('Haunting', 'Assombração'),
                   ('The haunted walk 15% slower, strike 20% weaker, and hear whispers nobody else hears. I still hear them.',
                    'O assombrado anda 15% mais devagar, bate 20% mais fraco e ouve sussurros que ninguém mais ouve. Eu ainda os ouço.')),
        'dica': ('When the shot lands, run at once: the pull comes before the blast. A full set of its scales is immune. Lightning, sculk and '
                 'wind are its weaknesses.',
                 'Quando o tiro bater, corra na hora: o puxão vem antes da explosão. O conjunto completo das escamas dele é imune. Raio, sculk e '
                 'vento são as fraquezas.'),
        'ovo': ('The egg hatches on soul sand, soul soil, a bone block or a soul lantern, in about six minutes.',
                'O ovo choca sobre areia ou solo das almas, bloco de osso ou lanterna das almas, em uns seis minutos.'),
        'cruzar': ('A grown pair fed with this stew will breed:', 'Um casal adulto que come este ensopado cruza:'),
        'ensopado': 'ghost_stew',
        'espolio': ('How a spirit leaves flesh behind, I cannot explain. Eating it haunts you, and that I can confirm.',
                    'Como um espírito deixa carne para trás, não sei explicar. Comê-la assombra você, e isso eu confirmo.'),
        'armadura': ('The sword haunts its victims and pushes them back.', 'A espada assombra a vítima e a empurra.'),
    })),
    ('WIND', ('Wind Dragon', 'Dragão de Vento'), dragao('wind', {
        'ids': ('zephyr', 'stainless', 'cirrus', 'gale'),
        'cores': (('Zephyr', 'Zéfiro'), ('Stainless', 'Inox'), ('Cirrus', 'Cirro'), ('Gale', 'Ventania')),
        'quem': ('White and silver, clad in fur rather than scales, with two long ribbons of mane trailing behind the head. Up there I mistook it '
                 'for a cloud. Twice.',
                 'Branco e prateado, coberto de pelo em vez de escamas, com duas fitas de juba atrás da cabeça. Lá em cima, achei que era uma '
                 'nuvem. Duas vezes.'),
        'onde': ('It nests high: peaks, mountain meadows and highland savannas. Lightning rods crown the towers of its roost. In place of silver '
                 'it keeps iron that chimes like chain.',
                 'Faz ninho no alto: picos, campinas de montanha e savanas de altitude. Para-raios coroam as torres do ninho. No lugar da prata, '
                 'guarda ferro que tilinta como corrente.'),
        'tesouro': ('iron_pile', 'minecraft:iron_nugget', 'minecraft:raw_iron', 'minecraft:lightning_rod'),
        'habito': ('Each layer of its hoard yields two nuggets and, now and then, raw iron. Four nuggets make two layers, if you wish to build a '
                   'hoard of your own.',
                   'Cada camada do tesouro rende duas pepitas e, às vezes, ferro bruto. Quatro pepitas fazem duas camadas, se quiser montar um '
                   'tesouro seu.'),
        'sopro': ('Its breath is a vortex: it wounds, drags you to its center, spins you and carries you off, along with loose items.',
                  'O sopro é um vórtice: fere, puxa para o centro, faz girar e carrega você, junto com os itens soltos.'),
        'carga': ('The charge opens a whirlwind that sucks everything in and tosses it up. Mind the fall.',
                  'A carga abre um redemoinho que suga tudo e joga para cima. Cuidado com a queda.'),
        'efeito': (('Windswept', 'Vendaval'),
                   ('You weigh less to the wind and land worse: falls hurt 50% more. Arrows that enter the vortex are turned aside.',
                    'Você fica leve para o vento e cai pior: a queda fere 50% mais. As flechas que entram no vórtice são desviadas.')),
        'dica': ('Fight it under a roof if you can. A full set of its scales is immune. Ice, water, bacteria and the End are its weaknesses.',
                 'Lute debaixo de um teto, se puder. O conjunto completo das escamas dele é imune. Gelo, água, bactéria e End são as fraquezas.'),
        'ovo': ('The egg hatches on an iron block, calcite, white wool or a quartz block, in about six minutes.',
                'O ovo choca sobre bloco de ferro, calcita, lã branca ou bloco de quartzo, em uns seis minutos.'),
        'cruzar': ('A grown pair fed with this stew will breed:', 'Um casal adulto que come este ensopado cruza:'),
        'ensopado': 'wind_stew',
        'espolio': ('Its scales weigh almost nothing. Eating the flesh leaves you windswept: do it away from cliffs.',
                    'As escamas quase não pesam. Comer a carne deixa você no Vendaval: longe de penhascos, por favor.'),
        'armadura': ('The sword leaves its victims windswept.', 'A espada deixa a vítima no Vendaval.'),
    })),
    ('END', ('End Dragon', 'Dragão do End'), dragao('end', {
        'ids': ('void', 'endstone', 'purpur', 'pearl'),
        'cores': (('Void', 'Vazio'), ('End Stone', 'Pedra do End'), ('Purpur', 'Púrpura'), ('Ender Pearl', 'Pérola do End')),
        'quem': ('A relative of the Ender Dragon that stayed behind in our world. The sky of the End shines in its wings, and its horns hold a '
                 'crystal in the air.',
                 'Um parente do Ender Dragon que ficou no nosso mundo. O céu do End brilha nas asas, e os chifres seguram um cristal no ar.'),
        'onde': ('It lives only in the Overworld and only beside abandoned places: mineshafts, strongholds, temples, ruined portals, ancient '
                 'cities, empty villages. The nest never touches the ruin.',
                 'Vive só no mundo normal e só ao lado de lugares abandonados: minas, fortalezas, templos, portais em ruínas, cidades antigas, '
                 'vilas vazias. O ninho nunca encosta na ruína.'),
        'tesouro': ('pearl_pile', 'minecraft:ender_pearl', 'minecraft:end_crystal', 'minecraft:end_rod'),
        'habito': ('An End Crystal within 32 blocks heals it: break it first. And half of all arrows pass through it, as with an enderman, unless '
                   'it suffers Void Touch.',
                   'Um Cristal do End a até 32 blocos o cura: quebre-o primeiro. E metade das flechas o atravessa, como num enderman, a não ser '
                   'que ele sofra o Toque do Vazio.'),
        'sopro': ('Its breath is that of the Ender Dragon. It ignores armor and leaves clouds that keep hurting. Use a glass bottle on them.',
                  'O sopro é o do Ender Dragon. Ignora a armadura e deixa nuvens que continuam ferindo. Use um frasco vazio nelas.'),
        'carga': ('The charge is the very fireball of the Ender Dragon.', 'A carga é a própria bola do Ender Dragon.'),
        'efeito': (('Void Touch', 'Toque do Vazio'),
                   ('Who bears it cannot teleport, neither by pearl nor by chorus fruit, and heals only half.',
                    'Quem o carrega não se teletransporta, nem com pérola nem com fruta do coro, e se cura pela metade.')),
        'dica': ('A full set of its scales is immune. Sculk, water and ghosts are its weaknesses.',
                 'O conjunto completo das escamas dele é imune. Sculk, água e fantasma são as fraquezas.'),
        'ovo': ('The egg hatches on end stone, end stone bricks, purpur or obsidian, in about six minutes.',
                'O ovo choca sobre pedra do End, tijolos dela, púrpura ou obsidiana, em uns seis minutos.'),
        'cruzar': ('A grown pair fed with this stew will breed:', 'Um casal adulto que come este ensopado cruza:'),
        'ensopado': 'end_stew',
        'espolio': ('Its scales are cold even beside a fire. Eating the flesh brings the Void Touch.',
                    'As escamas são frias até ao lado do fogo. Comer a carne traz o Toque do Vazio.'),
        'armadura': ('The sword brings the Void Touch. No enderman escapes it.', 'A espada traz o Toque do Vazio. Nenhum enderman escapa dela.'),
    })),
    ('NESTS', ('Nests & Amulets', 'Ninhos'), [
        T('Every dragon of these new kinds keeps two sorts of nest, as fire and ice dragons do.',
          'Cada dragão dessas novas espécies faz dois tipos de ninho, como os de fogo e de gelo.'),
        T('On the surface, a roost: an open clearing with a stage 3 dragon, heaps of treasure, chests and towers built of its element.',
          'Na superfície, o ninho aberto: uma clareira com um dragão de estágio 3, montes de tesouro, baús e torres do material dele.'),
        T('Below ground, a cave: a sleeping dragon of stage 4 or 5 and far more treasure. Only there have I found blood in the chests.',
          'No subsolo, a caverna: um dragão de estágio 4 ou 5, dormindo, e muito mais tesouro. Só nos baús de lá encontrei sangue.'),
        COL,
        L(('Poison: swamps, jungles', 'Veneno: pântanos, selvas'), ('Sculk: over the Deep Dark', 'Sculk: sobre a Deep Dark'),
          ('Water: seas, beaches, rivers', 'Água: mares, praias, rios'), ('Bacteria: mushrooms, dark woods', 'Bactéria: cogumelos, mata escura'),
          ('Ghost: old taigas, windy hills', 'Fantasma: taigas, colinas ventosas'), ('Wind: peaks, highlands', 'Vento: picos, planaltos'),
          ('End: beside ruins', 'End: ao lado de ruínas')),
        ITENS('emerald_pile', 'echo_pile', 'prismarine_pile', 'coal_pile', 'ectoplasm_pile', 'iron_pile', 'pearl_pile'),
        T('Nests appear only in lands nobody has walked yet. Where I have already been, nothing new will grow.',
          'Os ninhos só aparecem em terras que ninguém pisou. Por onde já passei, nada novo vai nascer.'),
        PAG,
        T('To find the great ones I made an amulet. Wear it as a necklace or hold it in the off hand.',
          'Para achar os grandes, fiz um amuleto. Use-o como colar ou na segunda mão.'),
        REC('wyrmseeker_amulet', 'greater_wyrmseeker_amulet'),
        T('The first seeks wild stage 5 dragons within 256 blocks, in lands already explored.',
          'O primeiro busca dragões selvagens de estágio 5 a até 256 blocos, em terras já exploradas.'),
        COL,
        T('The greater one seeks stages 4 and 5 within 750 blocks, even where nobody has been. In new lands, give it from a few seconds to a '
          'minute.',
          'O maior busca estágios 4 e 5 a até 750 blocos, mesmo onde ninguém esteve. Em terras novas, dê a ele de alguns segundos a um minuto.'),
        T('It chimes from the direction of the dragon, faster and higher as you get closer, and a violet streak points the way. Within 40 blocks '
          'the dragon glows through walls. Sneak and use it to silence it.',
          'Ele tilinta na direção do dragão, mais rápido e agudo quanto mais perto, e um risco violeta aponta o caminho. A menos de 40 blocos, o '
          'dragão brilha através das paredes. Agachado, use-o para silenciar.'),
    ]),
    ('ELEMENTS', ('The Elements', 'Os Elementos'), [
        T('I spent a winter setting dragons against each other. No element rules the rest: each one beats at least two and falls to at least two.',
          'Passei um inverno pondo dragões uns contra os outros. Nenhum elemento manda nos demais: cada um vence pelo menos dois e perde para '
          'pelo menos dois.'),
        T('Between dragons, breath and charge deal half again as much damage to the element they beat, and a third less to the one that beats '
          'them.',
          'Entre dragões, o sopro e a carga causam metade a mais de dano no elemento que vencem, e um terço a menos no que os vence.'),
        T('Dragonbone swords follow the same rule: 8 more damage against the dragons their element beats. The lightning one adds 4.',
          'As espadas de osso de dragão seguem a regra: 8 a mais de dano nos dragões que o elemento delas vence. A de raio soma 4.'),
        COL, H('Each one beats:', 'Cada um vence:'),
        L(('Fire: ice, poison, sculk', 'Fogo: gelo, veneno, sculk'), ('Ice: fire, water, bacteria, wind', 'Gelo: fogo, água, bactéria, vento'),
          ('Lightning: fire, ice, water, ghost', 'Raio: fogo, gelo, água, fantasma'), ('Poison: lightning, sculk, bacteria', 'Veneno: raio, sculk, bactéria'),
          ('Sculk: lightning, ice, ghost, End', 'Sculk: raio, gelo, fantasma, End'), ('Water: fire, poison, wind, End', 'Água: fogo, veneno, vento, End'),
          ('Bacteria: water, sculk, wind', 'Bactéria: água, sculk, vento'), ('Ghost: poison, bacteria, End', 'Fantasma: veneno, bactéria, End'),
          ('Wind: lightning, poison, ghost', 'Vento: raio, veneno, fantasma'), ('End: fire, bacteria, wind', 'End: fogo, bactéria, vento')),
        ITENS('iceandfire:dragonbone_sword_fire', 'iceandfire:dragonbone_sword_ice', 'iceandfire:dragonbone_sword_lightning', 'dragonbone_sword_poison',
              'dragonbone_sword_sculk'),
        ITENS('dragonbone_sword_water', 'dragonbone_sword_bacteria', 'dragonbone_sword_ghost', 'dragonbone_sword_wind', 'dragonbone_sword_end'),
    ]),
    ('DRAGONSTEEL', ('Dragonsteel', 'Aço Dracônico'), [
        T('Each new dragon has a forge and a steel of its own. I draw the poison one; for the others, only the scales, the heart and the blood '
          'change.',
          'Cada dragão novo tem a sua forja e o seu aço. Desenho os de veneno; nos outros, só mudam as escamas, o coração e o sangue.'),
        REC('dragonforge_poison_brick', 'dragonforge_poison_core_disabled'),
        REC('dragonforge_poison_input'), COL,
        T('Build it in three layers: dragon bone blocks at the corners above and below, the core in the middle, and the opening on one side.',
          'Monte em três camadas: blocos de osso de dragão nas quinas de cima e de baixo, o núcleo no meio e a entrada num dos lados.'),
        FORJA('poison'),
        COL,
        T('Place iron and dragon blood inside. Then a dragon of the same element, tamed or chained nearby, must breathe into the opening. Each '
          'forge takes only the blood of its own kind.',
          'Ponha ferro e sangue do dragão. Depois, um dragão do mesmo elemento, domado ou acorrentado por perto, tem de soprar na entrada. Cada '
          'forja só aceita o sangue da sua espécie.'),
        SOMA('minecraft:iron_ingot', 'poison_dragon_blood', 'dragonsteel_poison_ingot'),
        T('With ingots and wither bone, one makes tools as with any metal. With blocks, armor for the dragon itself.',
          'Com lingotes e osso de wither se fazem as ferramentas, como em qualquer metal. Com blocos, a armadura do próprio dragão.'),
        PAG, REC('dragonsteel_poison_sword', 'dragonsteel_poison_chestplate'), COL, REC('dragonarmor_dragonsteel_poison_head', 'dragonarmor_dragonsteel_poison_body'),
        PAG, H('What each steel does:', 'O que cada aço faz:'),
        T('Poison: venom for 15 seconds.', 'Veneno: peçonha por 15 segundos.'),
        T('Sculk: a pulse that ignores armor, and Darkness.', 'Sculk: um pulso que ignora armadura, e Escuridão.'),
        T('Water: soaks and shoves twice as hard; worse for those that fear water.', 'Água: encharca e empurra em dobro; pior para quem teme a água.'),
        T('Bacteria: an infection that spreads.', 'Bactéria: uma infecção que se espalha.'),
        COL,
        T('Ghost: a small implosion that gathers the enemies around.', 'Fantasma: uma pequena implosão que junta os inimigos em volta.'),
        T('Wind: leaves the victim windswept.', 'Vento: deixa a vítima no Vendaval.'),
        T('End: tears the victim through the void to a spot a few blocks away.', 'End: arranca a vítima pelo vazio para um ponto a poucos blocos.'),
        ITENS('dragonsteel_poison_ingot', 'dragonsteel_sculk_ingot', 'dragonsteel_water_ingot', 'dragonsteel_bacteria_ingot'),
        ITENS('dragonsteel_ghost_ingot', 'dragonsteel_wind_ingot', 'dragonsteel_end_ingot'),
    ]),
    ('FRIENDSHIP', ('Friendship', 'Amizade'), [
        T('Taming is not the end of it. Every tamed dragon, of any kind, keeps a friendship with its owner, from 0 to 100%. A hatchling born to you '
          'starts at 25%.',
          'Domar é só o começo. Todo dragão domado, de qualquer espécie, guarda uma amizade com o dono, de 0 a 100%. O filhote que nasce com você '
          'começa com 25%.'),
        H('What it likes:', 'Do que ele gosta:'),
        L(('Petting, bare hand on the head: 2%', 'Carinho, mão vazia na cabeça: 2%'), ('Brushing: 4%', 'Escovar com o pincel: 4%'), ('Food: 2%', 'Comida: 2%'),
          ('Hunting, flying and time together', 'Caçar, voar e ficar junto')),
        H('What it does not:', 'Do que não gosta:'),
        L(('Being hit: loses 8%', 'Apanhar: perde 8%'), ('The gene syringe: loses 5%', 'A seringa de genes: perde 5%'), ('Hunger', 'Passar fome')),
        COL,
        T('At 100%, while you are within 24 blocks of each other, both gain a gift that depends on the kind:',
          'Com 100%, enquanto estiverem a até 24 blocos um do outro, os dois ganham um dom que depende da espécie:'),
        L(('Fire: 10% critical hits', 'Fogo: 10% de golpe crítico'), ('Ice: 5% less damage', 'Gelo: 5% menos dano'), ('Lightning: 5% faster', 'Raio: 5% mais rápido'),
          ('Poison: 10% to poison', 'Veneno: 10% de envenenar'), ('Sculk: 10% stronger in the dark', 'Sculk: 10% mais forte no escuro'),
          ('Water: 5% more healing', 'Água: 5% mais cura'), ('Bacteria: 2.5% life steal', 'Bactéria: 2,5% de roubo de vida'),
          ('Ghost: 5% to avoid a blow', 'Fantasma: 5% de evitar um golpe'), ('Wind: half fall damage', 'Vento: metade do dano de queda'),
          ('End: endermen ignore your gaze', 'End: endermen ignoram seu olhar')),
        T('Different kinds add up. Two of the same do not.', 'Espécies diferentes somam. Duas iguais, não.'),
        PAG,
        T('Each dragon has a temper, inherited from its parents: aggressive, calm, curious, timid, sleepy, playful, needy, jealous, grumpy or '
          'excited.',
          'Cada dragão tem um temperamento, herdado dos pais: agressivo, calmo, curioso, tímido, sonolento, brincalhão, carente, ciumento, '
          'rabugento ou animado.'),
        T('Stay still near a friend and it may come to nuzzle or lick you, bring a gift, invite you to play, curl up beside you or open a wing over '
          'you in the rain. A watchful one guards your bed at night.',
          'Fique parado perto de um amigo e ele pode vir se esfregar, lamber, trazer um presente, chamar para brincar, deitar ao seu lado ou abrir '
          'a asa sobre você na chuva. O vigilante guarda a sua cama à noite.'),
        COL,
        T('A dragon can also be given away. Sign the papers by using them on it, hand them over, and let the other person use them on the same '
          'dragon.',
          'Um dragão também pode ser dado. Assine o termo usando-o nele, entregue o papel e deixe a outra pessoa usá-lo no mesmo dragão.'),
        REC('adoption_papers'),
        T('It must be past stage 1 and have at most 60% friendship with you. Beyond that, it will not leave.',
          'Ele precisa ter passado do estágio 1 e ter no máximo 60% de amizade com você. Mais do que isso, ele não vai.'),
    ]),
    ('QUIRKS', ('Dragon Quirks', 'Manias'), [
        T('Besides a temper, every dragon has one quirk, and some have two. Hatchlings take after their parents. The DNA Verifier tells which.',
          'Além do temperamento, todo dragão tem uma mania, e alguns têm duas. O filhote puxa aos pais. O Verificador de DNA diz qual é.'),
        T('Homesick: never loses sight of you, and celebrates your return.', 'Saudoso: não perde você de vista e faz festa quando você volta.'),
        T('Homebody: builds a nest up to 125 blocks from your bed and lives in it.', 'Caseiro: faz um ninho a até 125 blocos da sua cama e mora nele.'),
        T('Sleepyhead: naps by day and heals as it sleeps.', 'Dorminhoco: cochila de dia e se cura dormindo.'),
        T('Companionable: follows another dragon of yours; both heal slowly.', 'Companheiro: segue outro dragão seu, e os dois se curam aos poucos.'),
        COL,
        T('Territorial: attacks monsters and lesser wild dragons near its home.', 'Territorialista: ataca monstros e dragões selvagens menores perto do lar.'),
        T('Shy: hides behind you from strangers.', 'Tímido: esconde-se dos estranhos atrás de você.'),
        T('Glutton: eats what lies on the ground; food counts double.', 'Guloso: come o que acha no chão; comida vale em dobro.'),
        T('Explorer: wanders off by day and brings a gift.', 'Explorador: passeia de dia e volta com um presente.'),
        T('Protective: when you are badly hurt, it roars, shields you and attacks.', 'Protetor: com você muito ferido, ruge, protege e ataca.'),
        PAG,
        T('And then there is the cuddler. At 25% friendship it lies down around you at night, one wing over you, until dawn. Sleep like that and you '
          'wake with your wounds closing.',
          'E existe o aninhado. Com 25% de amizade, à noite ele se deita em volta de você, com uma asa por cima, até amanhecer. Durma assim e você '
          'acorda com as feridas se fechando.'),
        ITENS('minecraft:red_bed', 'minecraft:hay_block', 'minecraft:feather'),
        COL,
        T('From stage 3 on, if left free, it may come for you at night: it lowers its head, lifts you by the collar like a cat with its kitten, and '
          'flies you to its nest. It does not hurt.',
          'Do estágio 3 em diante, se estiver solto, pode vir buscar você à noite: abaixa a cabeça, pega pela gola como uma gata com o filhote e voa '
          'até o ninho. Não machuca.'),
        T('Sneak to refuse. There is room in the middle of the nest for a bed, and I admit I placed one.',
          'Agache para recusar. No meio do ninho cabe uma cama, e confesso que pus uma.'),
    ]),
    ('COLLARS', ('Dragon Collars', 'Colares'), [
        T('In the inventory of a tamed dragon there is a slot for a collar. The leather can be dyed like armor, and if the dragon falls, the collar '
          'drops.',
          'No inventário de um dragão domado há um lugar para um colar. O couro se tinge como armadura e, se o dragão cair, o colar cai junto.'),
        REC('collar', 'collar_bell'), T('The bell rings as it walks.', 'O sininho toca quando ele anda.'), COL,
        REC('collar_pendant_amethyst'),
        T('The pendant takes amethyst, emerald, diamond, lapis, quartz, sapphire, prismarine crystal or redstone. These three are for looks alone.',
          'O pingente aceita ametista, esmeralda, diamante, lápis-lazúli, quartzo, safira, cristal de prismarinho ou redstone. Estes três são só '
          'para enfeitar.'),
        PAG, T('These others do more:', 'Estes outros fazem mais:'), REC('collar_totem', 'collar_bulwark'),
        T('Totem: saves it from death once, and the pendant breaks. Bulwark: 8 armor and 4 toughness.',
          'Totem: salva da morte uma vez, e o pingente quebra. Baluarte: 8 de armadura e 4 de resistência.'),
        COL, REC('collar_fury', 'collar_vitality', 'collar_wind'),
        T('Fury: 25% more attack. Vitality: 25% more health. Wind: 15% faster.', 'Fúria: 25% mais ataque. Vitalidade: 25% mais vida. Vento: 15% mais rápido.'),
    ]),
    ('GENETICS', ('Dragon Genetics', 'Genética'), [
        T('Why do two hatchlings of the same nest differ? I kept notes for years, and it comes down to this: a dragon carries two copies of each gene, '
          'one from the mother and one from the father. It passes on only one of them, at random.',
          'Por que dois filhotes do mesmo ninho saem diferentes? Anotei por anos, e se resume a isto: o dragão carrega duas cópias de cada gene, uma '
          'da mãe e outra do pai. Ele passa adiante só uma delas, ao acaso.'),
        T('This holds for every kind, fire, ice and lightning included. Wild ones look as they always did: the inheritance shows in those that are '
          'bred.',
          'Vale para toda espécie, inclusive fogo, gelo e raio. Os selvagens têm a aparência de sempre: a herança aparece nos que nascem de '
          'cruzamento.'),
        COL, H('To breed:', 'Para cruzar:'),
        T('Take a male and a female of the same kind, both adults (stage 4 or 5), and feed each the stew of their kind. They will lay an egg carrying '
          'the genes of the hatchling.',
          'Pegue um macho e uma fêmea da mesma espécie, os dois adultos (estágio 4 ou 5), e dê a cada um o ensopado da espécie. Eles botam um ovo '
          'com os genes do filhote.'),
        ITENS('iceandfire:fire_stew', 'iceandfire:frost_stew', 'iceandfire:lightning_stew', 'poison_stew', 'sculk_stew'),
        ITENS('water_stew', 'bacteria_stew', 'ghost_stew', 'wind_stew', 'end_stew'),
        T('An egg can be broken and carried: the genes stay in it.', 'O ovo pode ser quebrado e levado: os genes continuam nele.'),
        PAG, H('Colors', 'Cores'),
        T('Back, belly, markings, eyes and horns each have their own gene, and the hatchling shows the blend of both copies. A green one and a yellow '
          'one give lime.',
          'Dorso, ventre, desenho, olhos e chifres têm cada um o seu gene, e o filhote mostra a mistura das duas cópias. Um verde e um amarelo dão '
          'verde-limão.'),
        FIG('poison_0', 0.62), COL, FIG('poison_3', 0.62),
        T('No two hides are alike, for each is painted from the genes. I have yet to see a pair of twins.',
          'Não há dois couros iguais, pois cada um é pintado a partir dos genes. Ainda não vi um par de gêmeos.'),
        PAG, H('Dominant and recessive', 'Dominante e recessivo'),
        T('Many traits do not blend. A dominant one shows with a single copy. A recessive one needs both: with one copy the dragon is a carrier, and '
          'nothing is seen.',
          'Muitos traços não se misturam. O dominante aparece com uma cópia só. O recessivo precisa das duas: com uma, o dragão é portador, e nada '
          'se vê.'),
        T('Cross two carriers and about 1 hatchling in 4 will show the trait. This is how a treasure sleeps in a line for generations.',
          'Cruze dois portadores e cerca de 1 filhote em 4 mostra o traço. É assim que um tesouro dorme numa linhagem por gerações.'),
        COL, H('An example', 'Um exemplo'),
        T('N hides the albino gene, a.', 'N esconde o gene albino, a.'),
        L(('Na x Na gives:', 'Na x Na dá:'), ('NN: normal, 1 in 4', 'NN: comum, 1 em 4'), ('Na: carrier, 2 in 4', 'Na: portador, 2 em 4'), ('aa: albino, 1 in 4', 'aa: albino, 1 em 4')),
        T('Two albinos give only albinos. An albino and a pure normal give only carriers.',
          'Dois albinos só dão albinos. Um albino e um comum puro só dão portadores.'),
        PAG, H('Markings', 'Desenhos'),
        T('Solid, spots, speckles, stripes, bands, marble, rosettes, reticulated, chevrons, and rarer ones such as veins, dapples and eyespots.',
          'Liso, manchas, salpicos, listras, faixas, mármore, rosetas, reticulado, divisas, e outros mais raros, como veios, malhado e ocelos.'),
        T('The more dominant shows: spots over solid and speckles, those over stripes and bands, then marble and rosettes, and last reticulated and '
          'chevrons.',
          'Aparece o mais dominante: manchas vencem liso e salpicos, que vencem listras e faixas, depois mármore e rosetas e, por fim, reticulado '
          'e divisas.'),
        COL, H('Rare recessives', 'Recessivos raros'),
        T('Albino: almost white, with red eyes. Melanistic: darkened all over. Glowing: the markings shine in the dark.',
          'Albino: quase branco, de olhos vermelhos. Melânico: todo escurecido. Brilhante: o desenho brilha no escuro.'),
        T('Now and then a gene changes on its way to the egg. Those are mutations, and they deserve a chapter of their own.',
          'De vez em quando um gene muda a caminho do ovo. São as mutações, e elas merecem um capítulo próprio.'),
    ]),
    ('MUTATIONS', ('Mutations', 'Mutações'), [
        T('About 1 wild dragon in 5 hides an odd gene of the body. Breed it, and the hatchlings may show what the parent never did.',
          'Cerca de 1 dragão selvagem em 5 esconde um gene estranho do corpo. Cruze-o, e os filhotes podem mostrar o que ele nunca mostrou.'),
        H('Body', 'Corpo'),
        T('Wings: 4 or 6, recessive. More wings fly faster.', 'Asas: 4 ou 6, recessivas. Mais asas voam mais rápido.'),
        T('Titan Wings: recessive. They fly 80% faster.', 'Asas de Titã: recessivas. Voam 80% mais rápido.'),
        T('Heads: 2 is dominant, 3 recessive. Each one has its own temper, and they bite harder.',
          'Cabeças: 2 é dominante, 3 é recessiva. Cada uma tem o seu temperamento, e mordem mais forte.'),
        COL,
        T('Legs: 1 to 8, recessive. More legs run faster; a single one hops.', 'Patas: de 1 a 8, recessivas. Mais patas correm mais; uma só vai aos pulos.'),
        T('Tails: 2 is dominant, 3 to 9 recessive. They can also fork, up to three times.',
          'Caudas: 2 é dominante, de 3 a 9 recessivas. Também se bifurcam, em até três graus.'),
        T('Eyes: 3 is dominant; 1, 4 and 5 are recessive. They may differ in color, or shine like neon.',
          'Olhos: 3 é dominante; 1, 4 e 5 são recessivos. Podem ter cores diferentes, ou brilhar como neon.'),
        T('Underbite: dominant. The lower fangs show and the bite is stronger.', 'Prognatismo: dominante. As presas de baixo aparecem, e a mordida é mais forte.'),
        PAG, H('Hide', 'Couro'),
        T('Fur: recessive. 1 armor, and no cold freezes it.', 'Pelagem: recessiva. 1 de armadura, e o frio não a congela.'),
        T('Feathers: recessive. 8% faster in the air. Fur and feathers together make down.',
          'Plumagem: recessiva. 8% mais rápido no ar. Pelo e penas juntos fazem penugem.'),
        T('Sculk scales: recessive. 2 armor, and they pulse.', 'Escamas de sculk: recessivas. 2 de armadura, e pulsam.'),
        T('Chrome: recessive. Mirrored metal, 4 armor, a little slower.', 'Cromado: recessivo. Metal espelhado, 4 de armadura, um pouco mais lento.'),
        T('Luminous: one copy glows faintly, two shine.', 'Luminoso: uma cópia brilha fraco, duas iluminam.'),
        COL, H('Horns and bones', 'Chifres e ossos'),
        T('Horns: classic, goat, spikes, deer, antlers, moose, or antennae like those of the Warden.',
          'Chifres: clássicos, de cabra, espinhos, veado, galhada, alce, ou antenas como as do Warden.'),
        T('Crystal bones: recessive. Horns, spikes and claws grow as ore, from quartz and coal to diamond and netherite, the best armor of all.',
          'Ossos cristalizados: recessivos. Chifres, espinhos e garras crescem em minério, de quartzo e carvão a diamante e netherita, a melhor '
          'armadura de todas.'),
        ITENS('minecraft:quartz', 'minecraft:amethyst_shard', 'minecraft:copper_ingot', 'minecraft:gold_ingot', 'minecraft:diamond', 'minecraft:netherite_scrap'),
        PAG, H('Rarity', 'Raridade'),
        T('When a new mutation appears, chance first picks how rare it is, and only then which one:',
          'Quando surge uma mutação nova, a sorte escolhe primeiro a raridade, e só depois qual delas:'),
        L(('Common: 45%', 'Comum: 45%'), ('Uncommon: 27%', 'Incomum: 27%'), ('Rare: 16%', 'Raro: 16%'), ('Epic: 9%', 'Épico: 9%'), ('Legendary: 3%', 'Lendário: 3%')),
        T('Eight legs, nine tails, three heads and netherite bones are the legendary ones.',
          'Oito patas, nove caudas, três cabeças e ossos de netherita são as lendárias.'),
        COL,
        T('Mutations also shape one another: fur gives a mane, feathers give a crest and a tail fan, chrome turns claws to metal, many tails grow '
          'thinner.',
          'As mutações também moldam umas às outras: pelo dá juba, penas dão crista e leque na cauda, o cromado deixa garras de metal, muitas caudas '
          'ficam mais finas.'),
        T('A gene changes in about 1 crossing in 20. Better food improves the odds; see Gene Crafting.',
          'Um gene muda em cerca de 1 cruzamento em 20. Comida melhor aumenta a chance; veja Oficina de Genes.'),
    ]),
    ('BLOODLINES', ('Bloodlines', 'Categorias'), [
        T('Apart from mutations, some dragons belong to a higher blood. 6 in 100 wild ones do. The name tells it, and so does the body.',
          'À parte das mutações, alguns dragões têm um sangue superior: 6 em cada 100 selvagens. O nome conta, e o corpo também.'),
        T('Alpha: 5% larger, 5.5% stronger. A red aura leaves the eyes.', 'Alfa: 5% maior, 5,5% mais forte. Uma aura vermelha sai dos olhos.'),
        T('Tau: 10% larger, 10.5% stronger. Longer, sharper spikes.', 'Tau: 10% maior, 10,5% mais forte. Espinhos maiores e pontudos.'),
        T('Gamma: 10.5% larger, 15% stronger. Greater wings.', 'Gama: 10,5% maior, 15% mais forte. Asas maiores.'),
        T('Omega: 15.5% larger and stronger. A spear-tipped tail and an aura of wine.', 'Ômega: 15,5% maior e mais forte. Cauda em ponta de lança e aura cor de vinho.'),
        COL,
        T('Each one keeps the marks of those below it.', 'Cada uma mantém as marcas das de baixo.'),
        T('In breeding, each parent passes one of its two copies and the lower one shows. For a true Omega, both must give Omega.',
          'No cruzamento, cada pai passa uma das duas cópias, e aparece a mais baixa. Para um Ômega de verdade, os dois têm de dar Ômega.'),
        T('A copy may also climb one step as it passes, more easily in blood that is already high. Legendary meals help.',
          'Uma cópia também pode subir um degrau ao passar, mais fácil num sangue que já é alto. As comidas lendárias ajudam.'),
        T('The higher the blood, the better the odds to transcend.', 'Quanto mais alto o sangue, maior a chance de transcender.'),
    ]),
    ('GENE_TOOLS', ('Gene Crafting', 'Oficina de Genes'), [
        T('To read blood one needs instruments. The lens shows colors, markings and parents. The verifier shows every gene, both copies, and the odds of '
          'the hatchlings of a pair: examine one, then the other.',
          'Para ler o sangue são precisos instrumentos. A lente mostra cores, desenhos e pais. O verificador mostra cada gene, as duas cópias e as '
          'chances dos filhotes de um casal: examine um, depois o outro.'),
        REC('lineage_lens', 'dna_verifier'),
        COL,
        T('Both work on eggs too. Mutations are painted by rarity: white, green, blue, purple and gold.',
          'Os dois servem também para ovos. As mutações vêm pintadas pela raridade: branco, verde, azul, roxo e dourado.'),
        T('The syringe draws one gene at random. Used on a dragon of yours, the gene takes the place of one of its two copies.',
          'A seringa tira um gene ao acaso. Usada num dragão seu, põe esse gene no lugar de uma das duas cópias.'),
        REC('gene_syringe', 'gene_bench'),
        PAG, H('A warning', 'Um aviso'),
        T('A dragon withstands 3 samples in its life. The fourth breaks its DNA and kills it. The needle warns you, and only obeys if you sneak. Wild '
          'ones answer the first with their teeth.',
          'Um dragão aguenta 3 coletas na vida. A quarta quebra o DNA e o mata. A agulha avisa, e só obedece se você se agachar. O selvagem responde '
          'à primeira com os dentes.'),
        T('To place a gene in an egg, use the bench: the egg above, the full syringe below.',
          'Para pôr um gene num ovo, use a bancada: o ovo em cima, a seringa cheia embaixo.'),
        COL,
        T('An egg takes 2 to 6 incisions safely, more if its parents were unrelated. Beyond that, the risk of losing it is 35%, then 60%, 85% and 95%. '
          'The bench shows it all before you cut.',
          'Um ovo aguenta de 2 a 6 incisões sem risco, mais se os pais não eram parentes. Depois disso, o risco de perdê-lo é de 35%, 60%, 85% e 95%. A '
          'bancada mostra tudo antes do corte.'),
        PAG, H('Legendary meals', 'Comidas lendárias'),
        T('Fed to an adult of yours, they make its next brood mutate more. Between two parents, the stronger meal counts.',
          'Dadas a um adulto seu, fazem a próxima ninhada mudar mais. Entre os dois pais, vale a comida mais forte.'),
        REC('mutagenic_meal', 'chimera_stew'), COL,
        T('Mutagenic Meal: twice the mutations.', 'Ração Mutagênica: o dobro de mutações.'),
        T('Chimera Stew: three times, and twice as many of the rare ones.', 'Ensopado Quimera: o triplo, e o dobro das raras.'),
        REC('hydra_feast'),
        T('Hydra Feast: four times, and epic and legendary ones four times as likely.', 'Banquete da Hidra: quatro vezes, e as épicas e lendárias quatro vezes mais '
          'prováveis.'),
    ]),
    ('TRANSCENDENCE', ('Transcendence', 'Transcendência'), [
        T('I believed stage 5 was the end. Then I saw an old fire dragon close its eyes and open them as something else.',
          'Eu achava que o estágio 5 era o fim. Então vi um velho dragão de fogo fechar os olhos e abri-los como outra coisa.'),
        H('What it takes:', 'O que é preciso:'),
        L(('A dragon that is yours', 'Um dragão seu'), ('Stage 5', 'Estágio 5'), ('700 days of age or more', '700 dias de idade ou mais'), ('Luck beyond measure', 'Uma sorte sem medida')),
        T('Then a Transcend button appears above its inventory. Each press is one attempt. If it fails, no harm is done.',
          'Então aparece o botão Transcender em cima do inventário dele. Cada clique é uma tentativa. Se falhar, nada de mau acontece.'),
        COL, H('The odds, by blood:', 'As chances, por sangue:'),
        L(('Common: 1 in 409,600', 'Comum: 1 em 409.600'), ('Alpha: 1 in 309,600', 'Alfa: 1 em 309.600'), ('Tau: 1 in 300,300', 'Tau: 1 em 300.300'),
          ('Gamma: 1 in 200,300', 'Gama: 1 em 200.300'), ('Omega: 1 in 100,055', 'Ômega: 1 em 100.055')),
        T('This world may have been set to other odds. The colors of the line, the mutations, the temper and the friendship all remain.',
          'Este mundo pode ter sido ajustado para outras chances. As cores da linhagem, as mutações, o temperamento e a amizade continuam.'),
        T('Transcendence does not pass to the eggs.', 'A transcendência não passa para os ovos.'),
        PAG, H('Stage 6', 'Estágio 6'),
        T('The moment it transcends: a new form, a new breath, new powers, and 15% more size.', 'No momento em que transcende: nova forma, novo sopro, novos poderes e '
          '15% a mais de tamanho.'),
        H('Stage 7', 'Estágio 7'),
        T('At 1,000 days, once transcended: 75% more of everything, from health to breath. It grows no further.',
          'Aos 1.000 dias, já transcendido: 75% a mais em tudo, da vida ao sopro. Não cresce mais.'),
        COL, H('Fear', 'Medo'),
        T('Dragons of stage 5 and below flee from a stage 7 within 48 blocks. Those of the same owner, and those that have also transcended, do not.',
          'Dragões de estágio 5 para baixo fogem de um de estágio 7 a até 48 blocos. Os do mesmo dono e os que também transcenderam, não.'),
        T('Whoever strikes a transcended dragon up close receives a little of its effect. A full set of scales of its element holds the effect at its '
          'first level.',
          'Quem bate de perto num dragão transcendido recebe um pouco do efeito dele. O conjunto completo de escamas do elemento segura o efeito no '
          'primeiro nível.'),
    ]),
    ('ASCENDED', ('The Ten Forms', 'As Dez Formas'), [
        FIG('magma', 0.72, ('Magma (fire)', 'Magma (fogo)')),
        T('Molten breath that burns and melts armor. The charge is a bomb of lava. Heals in fire and lava.',
          'O sopro queima e derrete a armadura. A carga é uma bomba de lava. Cura-se no fogo e na lava.'), COL,
        FIG('permafrost', 0.72, ('Permafrost (ice)', 'Permafrost (gelo)')),
        T('It freezes little by little, until you stand in a block of ice. The charge tears a row of spikes from the ground. Heals in snowy lands.',
          'Congela aos poucos, até prender você num bloco de gelo. A carga rasga uma fileira de espinhos no chão. Cura-se na neve.'), PAG,
        FIG('storm', 0.72, ('Storm (lightning)', 'Tempestade (raio)')),
        T('A gale whose lightning leaps between 4 victims. The charge leaves a thundercloud. Heals under storms.',
          'Um vendaval cujo raio salta entre 4 vítimas. A carga deixa uma nuvem de raios. Cura-se em tempestades.'), COL,
        FIG('decay', 0.72, ('Decay (poison)', 'Decadência (veneno)')),
        T('It rots: each level takes 7% of your greatest health. The charge is a spore. Heals beside those who rot.',
          'Apodrece: cada nível tira 7% da sua vida máxima. A carga é um esporo. Cura-se perto de quem apodrece.'), PAG,
        FIG('ether', 0.72, ('Ether (sculk)', 'Ether (sculk)')),
        T('Ether Corruption, in 5 levels; nobody is immune. The charge is a black sphere that swallows all. It vanishes and reappears.',
          'Corrupção Etérea, em 5 níveis; ninguém é imune. A carga é uma esfera negra que engole tudo. Ele some e reaparece.'), COL,
        FIG('abyssal', 0.72, ('Abyssal (water)', 'Abissal (água)')),
        T('The pressure of the deep: slow, blind and breathless, even on land. The charge is a whirlpool. Heals in water and rain.',
          'A pressão do fundo: lento, cego e sem ar, mesmo em terra. A carga é um redemoinho. Cura-se na água e na chuva.'), PAG,
        FIG('phyrexian', 0.72, ('Phyrexian (bacteria)', 'Phyrexian (bactéria)')),
        T('Black oil: each hit is a mark, and with ten, the victim loses half its life and the dragon heals. The charge leaves pools of oil.',
          'Óleo preto: cada acerto é uma marca e, com dez, a vítima perde metade da vida e o dragão se cura. A carga deixa poças de óleo.'), COL,
        FIG('hollow', 0.72, ('Hollow (ghost)', 'Hollow (fantasma)')),
        T('A breath that pierces everyone in line. The charge, the Cero, strikes at once. It never stops healing, and steps aside in a blink.',
          'Um sopro que atravessa todos na linha. A carga, o Cero, acerta na hora. Nunca para de se curar e se desvia num piscar.'), PAG,
        FIG('tornado', 0.72, ('Tornado (wind)', 'Tornado (vento)')),
        T('A wider vortex. The charge is a tornado 9 blocks tall that walks after its prey. Heals in flight, or above height 160.',
          'Um vórtice mais largo. A carga é um tornado de 9 blocos que anda atrás da presa. Cura-se voando, ou acima da altura 160.'), COL,
        FIG('void', 0.72, ('Void (End)', 'Vazio (End)')),
        T('It hollows you: weaker and slower until you forget whom you fought. The charge opens a pool of tentacles. Heals in the dark.',
          'Esvazia: mais fraco e lento, até você esquecer com quem lutava. A carga abre uma poça de tentáculos. Cura-se no escuro.'), PAG,
        H('Shades', 'Sombras'),
        T('Who dies hollowed by the Void leaves a shade with white eyes. It passes through walls, fights for the dragon for half a minute and returns to '
          'it.',
          'Quem morre esvaziado pelo Vazio deixa uma sombra de olhos brancos. Ela atravessa paredes, luta pelo dragão por meio minuto e volta para ele.'),
        T('When a person dies so, the shade has their shape. I no longer travel to those lands alone.',
          'Quando é uma pessoa que morre assim, a sombra tem a forma dela. Não viajo mais sozinho para aquelas terras.'), COL,
        H('Colorings', 'Colorações'),
        T('Each form comes in four colorings, one for each color of the kind. The one it had before transcending decides. The hide, the horns and even '
          'the breath follow it; the powers do not change.',
          'Cada forma tem quatro colorações, uma para cada cor da espécie. Decide a que ele tinha antes de transcender. O couro, os chifres e até o '
          'sopro acompanham; os poderes não mudam.'),
    ]),
    ('ALLOY', ('The Ten Alloys', 'As Dez Ligas'), [
        T('The Transcendence Alloy: a metal above netherite and dragonsteel, with the virtues of both. There is one for each form.',
          'A Liga da Transcendência: um metal acima da netherita e do aço dracônico, com as virtudes dos dois. Há uma para cada forma.'),
        H('First, the blend', 'Primeiro, a mescla'),
        T('Join a netherite ingot and a dragonsteel ingot of the element.', 'Junte um lingote de netherita e um de aço dracônico do elemento.'),
        REC('transcendence_alloy_magma_blend', 'transcendence_alloy_decay_blend'), COL,
        H('Then, the forge', 'Depois, a forja'),
        T('In the dragonforge of the element, place the blend and, instead of blood, the heart of a dragon of that element.',
          'Na forja dracônica do elemento, ponha a mescla e, no lugar do sangue, o coração de um dragão desse elemento.'),
        SOMA('transcendence_alloy_magma_blend', 'iceandfire:fire_dragon_heart', 'transcendence_alloy_magma_ingot'),
        T('It melts only while a transcended dragon of that form, within 32 blocks, breathes on the forge. A common one lights the fire, but the blend '
          'will not yield.',
          'Só derrete enquanto um dragão transcendido dessa forma, a até 32 blocos, sopra na forja. Um dragão comum acende o fogo, mas a mescla não '
          'cede.'),
        PAG, H('Which forge for which form', 'Que forja para cada forma'),
        L(('Magma: fire', 'Magma: fogo'), ('Permafrost: ice', 'Permafrost: gelo'), ('Storm: lightning', 'Tempestade: raio'), ('Decay: poison', 'Decadência: veneno'),
          ('Ether: sculk', 'Ether: sculk'), ('Abyssal: water', 'Abissal: água'), ('Phyrexian: bacteria', 'Phyrexian: bactéria'), ('Hollow: ghost', 'Hollow: fantasma'),
          ('Tornado: wind', 'Tornado: vento'), ('Void: End', 'Vazio: End')),
        ITENS('transcendence_alloy_magma_ingot', 'transcendence_alloy_permafrost_ingot', 'transcendence_alloy_storm_ingot', 'transcendence_alloy_decay_ingot',
              'transcendence_alloy_ether_ingot'),
        ITENS('transcendence_alloy_abyssal_ingot', 'transcendence_alloy_phyrexian_ingot', 'transcendence_alloy_hollow_ingot', 'transcendence_alloy_tornado_ingot',
              'transcendence_alloy_void_ingot'),
        COL, T('Tools and armor are made as with dragonsteel:', 'Ferramentas e armadura se fazem como as de aço dracônico:'),
        REC('transcendence_alloy_magma_sword', 'transcendence_alloy_magma_chestplate'),
        T('The sword deals 30 damage and lasts 9,600 blows. The armor resists shoves, and neither fire nor lava destroys any of it.',
          'A espada causa 30 de dano e dura 9.600 golpes. A armadura resiste a empurrões, e nem fogo nem lava destroem nada disso.'),
        PAG,
        T('Each blow brings the effect of the dragonsteel of that element, and one more level of the effect of the form.',
          'Cada golpe traz o efeito do aço dracônico do elemento e mais um nível do efeito da forma.'),
        ITENS('transcendence_alloy_magma_sword', 'transcendence_alloy_permafrost_sword', 'transcendence_alloy_storm_sword', 'transcendence_alloy_decay_sword',
              'transcendence_alloy_ether_sword'),
        ITENS('transcendence_alloy_abyssal_sword', 'transcendence_alloy_phyrexian_sword', 'transcendence_alloy_hollow_sword', 'transcendence_alloy_tornado_sword',
              'transcendence_alloy_void_sword'),
        COL,
        T('The marks on the armor light up and beat to the rhythm of the dragon that forged it. At night, mine keeps me company.',
          'As marcas da armadura acendem e batem no ritmo do dragão que a forjou. À noite, a minha me faz companhia.'),
    ]),
    ('CRAFTS', ('Other Crafts', 'Ofícios'), [
        T('Scales are worked like any plate. Nine make a block, and the block gives them back. Every color of every dragon has an armor.',
          'As escamas se trabalham como qualquer chapa. Nove fazem um bloco, e o bloco as devolve. Cada cor de cada dragão tem a sua armadura.'),
        REC('armor_jade_helmet', 'armor_jade_chestplate'), COL, REC('armor_jade_leggings', 'armor_jade_boots'),
        T('The full set halves the harm of that dragon or makes you immune to its effect. Armor trims fit on it, on dragonsteel and on the alloys.',
          'O conjunto completo corta o dano daquele dragão ou deixa você imune ao efeito dele. Os acabamentos servem nela, no aço e nas ligas.'),
        PAG,
        T('From the hoards of the poison dragon I learned to work emerald. An emerald gives nine nuggets, and two nuggets make a layer of treasure.',
          'Com os tesouros do dragão de veneno aprendi a trabalhar a esmeralda. Uma esmeralda dá nove pepitas, e duas pepitas fazem uma camada de '
          'tesouro.'),
        REC('emerald_sword', 'emerald_bow'), COL, REC('emerald_pickaxe', 'emerald_chestplate'),
        T('The tools match diamond and dig faster. The bow draws quicker. Whoever wears the full armor is greeted as a Hero of the Village.',
          'As ferramentas valem as de diamante e cavam mais rápido. O arco puxa mais depressa. Quem veste a armadura completa é recebido como Herói da '
          'Vila.'),
        PAG, T('Hoards can be made by hand as well, layer upon layer:', 'Os tesouros também se fazem à mão, camada sobre camada:'),
        REC('echo_pile', 'prismarine_pile'), COL, REC('coal_pile', 'ectoplasm_pile'), REC('iron_pile', 'pearl_pile'),
    ]),
]
