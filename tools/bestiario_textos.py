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
    """Os capítulos dos dragões seguem todos o mesmo caminho: o encontro, como ele ataca, as quatro cores, a criação e os espólios."""
    v = d['cores']
    return [
        T(*d['quem']), FIG(id + '_0'), T(*d['onde']), ITENS(*d['tesouro']), T(*d['habito']),
        T(*d['sopro']), FIG(id + '_sopro', 0.72), T(*d['carga']), T(*d['efeito']), T(*d['dica']),
        COL, T(*d['esboco']), FIG(id + '_0', 0.56, v[0]), FIG(id + '_1', 0.56, v[1]), COL,
        FIG(id + '_2', 0.56, v[2]), FIG(id + '_3', 0.56, v[3]),
        COL, T(*d['ovo']), ITENS(*['dragonegg_' + x for x in d['ids']]), T(*d['cruzar']), REC(d['ensopado']),
        T(*d['espolio']), ITENS(id + '_dragon_blood', id + '_dragon_heart', id + '_dragon_flesh', 'dragonscales_' + d['ids'][0],
                                'dragon_skull_' + id),
        T(*d['armadura']), REC('dragonbone_sword_' + id, 'summoning_crystal_' + id),
    ]


CAPITULOS = [
    ('POISON', ('Poison Dragon', 'Dragão Venenoso'), dragao('poison', {
        'ids': ('jade', 'peridot', 'chartreuse', 'sulfur'),
        'cores': (('Jade', 'Jade'), ('Peridot', 'Peridoto'), ('Chartreuse', 'Chartreuse'), ('Sulfur', 'Enxofre')),
        'quem': ("The villagers at the edge of the swamp warned me about a green fog that kills cattle. I laughed at them. Then I saw what breathes it: "
                 "a beast built like the lightning dragon, with moss hanging from its wings and mushrooms growing along its spine.",
                 "Os moradores da beira do pântano me avisaram de uma névoa verde que matava o gado. Eu ri deles. Depois vi quem a soprava: uma fera "
                 "com o porte do dragão de raio, musgo pendendo das asas e cogumelos crescendo no dorso."),
        'onde': ("I have since found others in swamps, mangroves and jungles, always on a clearing of sick, blighted ground. One cave I entered was "
                 "lined with emerald ore. The beast has no love for gold: it was lying on emerald nuggets.",
                 "Desde então achei outros em pântanos, manguezais e selvas, sempre numa clareira de chão doente e contaminado. Uma caverna em que entrei "
                 "tinha minério de esmeralda nas paredes. A fera não liga para ouro: dormia sobre pepitas de esmeralda."),
        'tesouro': ('emerald_pile', 'emerald_nugget', 'poison_lily', 'blighted_grass'),
        'habito': ("I watched one for a week. It hunted from dusk until dawn and slept through the day, except when it rained. I now travel on dry "
                   "mornings and look for poison lilies, as they only grow near its home.",
                   "Vigiei um deles por uma semana. Caçava do anoitecer até a manhã e dormia o dia inteiro, menos quando chovia. Agora viajo nas manhãs "
                   "secas e procuro lírios venenosos, pois só crescem perto de onde ele mora."),
        'sopro': ("Its breath is a stream of toxic gas. I saw grass, dirt and even stone turn blighted under it, and every plant wither. The ground "
                  "recovered after a while, though a cloud often stayed behind.",
                  "O sopro é um jato de gás tóxico. Vi grama, terra e até pedra ficarem contaminadas, e todas as plantas murcharem. O chão se recuperou "
                  "depois de um tempo, mas muitas vezes uma nuvem ficou para trás."),
        'carga': ("The older ones can also spit a ball of venom, which bursts into a much larger cloud. I lost a good horse to one.",
                  "Os mais velhos também cospem uma bola de peçonha, que estoura numa nuvem bem maior. Perdi um bom cavalo para uma delas."),
        'efeito': ("I took it for common poison and waited for it to pass. That was nearly my last mistake. This is Dragon Venom, and unlike the "
                   "poison of spiders it does kill. It also eats through armor: about 2 points for each level.",
                   "Achei que fosse veneno comum e esperei passar. Quase foi o meu último erro. É a Peçonha Dracônica e, ao contrário do veneno das "
                   "aranhas, ela mata. Também corrói a armadura: uns 2 pontos a cada nível."),
        'dica': ("Much later I wore a full suit made of its scales and walked through the fog unharmed. As for weapons, I have seen this dragon lose "
                 "to fire, water, ghosts and wind, and I would bring a blade of one of those.",
                 "Muito depois, vesti um conjunto completo feito das escamas dele e atravessei a névoa sem sofrer nada. Quanto às armas, já vi este "
                 "dragão perder para fogo, água, fantasma e vento, e eu levaria uma lâmina de um deles."),
        'esboco': ("I have drawn the four hides I came across.", "Desenhei os quatro couros que encontrei."),
        'ovo': ("I carried an egg home and tried fire, as one does with fire dragons. Nothing. I had given up and left it in the mud by the door when, "
                "some six minutes later, it cracked. Moss, muddy roots and blighted ground serve as well. In a cloud of poison it took a third of "
                "the time.",
                "Levei um ovo para casa e tentei o fogo, como se faz com os dragões de fogo. Nada. Já tinha desistido e deixado o ovo na lama da porta "
                "quando, uns seis minutos depois, ele rachou. Musgo, raízes com lama e chão contaminado também servem. Numa nuvem de veneno, levou "
                "um terço do tempo."),
        'cruzar': ("To have more of them I needed a grown pair, and something they both wanted to eat. After many refused meals, this mixture of poison "
                   "lilies was accepted, and there was an egg on the floor soon after.",
                   "Para ter outros, precisei de um casal adulto e de algo que os dois quisessem comer. Depois de muitas refeições recusadas, esta mistura "
                   "de lírios venenosos foi aceita, e logo havia um ovo no chão."),
        'ensopado': 'poison_lily_mixture',
        'espolio': ("From a fallen one I gathered scales, bones, blood in glass bottles, flesh and its heart, of which there is only one. I cooked the "
                    "flesh, out of curiosity. It burned my throat for hours and I do not recommend it.",
                    "De um que caiu recolhi escamas, ossos, sangue em frascos, carne e o coração, que é um só. Cozinhei a carne, por curiosidade. Queimou "
                    "a minha garganta por horas, e não recomendo."),
        'armadura': ("With the blood I tempered a sword of dragon bone. It poisons whatever it cuts, and leaves it slow and weak. The crystal beside it "
                     "is one I keep to call my own dragon from afar.",
                     "Com o sangue temperei uma espada de osso de dragão. Ela envenena o que corta e deixa a vítima lenta e fraca. O cristal ao lado eu "
                     "guardo para chamar o meu dragão de longe."),
    })),
    ('SCULK', ('Sculk Dragon', 'Dragão de Sculk'), dragao('sculk', {
        'ids': ('sculk', 'warden', 'echo', 'deepslate'),
        'cores': (('Sculk', 'Sculk'), ('Warden', 'Warden'), ('Echo', 'Eco'), ('Deepslate', 'Ardósia Profunda')),
        'quem': ("I am writing this by a very small candle. In the Deep Dark, where I believed only the Warden lived, there sleeps a dragon as large as "
                 "a fire dragon. Its skin is made of the dark itself, with spots that beat like a heart.",
                 "Escrevo isto à luz de uma vela bem pequena. Na Deep Dark, onde eu achava que só vivia o Warden, dorme um dragão do tamanho de um de "
                 "fogo. A pele é feita da própria escuridão, com pontos que batem como um coração."),
        'onde': ("I found its caves all over the Deep Dark, but never inside an Ancient City. On the surface there are smaller nests of sculk, and I "
                 "learned to dig below them. It hoards splinters of echo shards.",
                 "Achei cavernas dele por toda a Deep Dark, mas nunca dentro de uma Cidade Ancestral. Na superfície há ninhos menores, de sculk, e aprendi "
                 "a cavar embaixo deles. Ele junta lascas de eco."),
        'tesouro': ('echo_pile', 'echo_splinter', 'minecraft:sculk_catalyst', 'minecraft:sculk_sensor'),
        'habito': ("Day and night mean nothing to it. It sleeps until it hears something, and it hears up to 18 blocks away. At my first careless step "
                   "only the antennae clicked. At the second it was awake, and looking at me. Sneak!",
                   "Dia e noite não significam nada para ele. Dorme até ouvir algo, e ouve a até 18 blocos. No meu primeiro passo descuidado, só as antenas "
                   "estalaram. No segundo ele já estava acordado, olhando para mim. Ande agachado!"),
        'sopro': ("It does not breathe flame but rings of sound. My armor was of no use at all against them. They darkened my sight, and patches of "
                  "sculk were left where they struck.",
                  "Ele não sopra chamas, e sim anéis de som. A minha armadura não serviu de nada contra eles. Escureceram a minha visão e deixaram "
                  "manchas de sculk onde bateram."),
        'carga': ("I hid behind a wall, which was foolish. Its scream is that of the Warden and goes straight through stone, for 22 blocks in a young "
                  "one and 46 in the eldest.",
                  "Eu me escondi atrás de uma parede, o que foi tolice. O grito dele é o do Warden e atravessa a pedra, por 22 blocos num jovem e 46 no "
                  "mais velho."),
        'efeito': ("Whether from its breath, its bite or a blade made of its bones, the same Darkness falls upon the victim as before the Warden. The "
                   "dragon itself seems to suffer neither from the dark nor from sound.",
                   "Seja pelo sopro, pela mordida ou por uma lâmina feita dos ossos dele, cai sobre a vítima a mesma Escuridão que o Warden traz. O próprio "
                   "dragão parece não sofrer nem com o escuro nem com o som."),
        'dica': ("I returned dressed in its scales, the full suit. My steps made no noise. Sensors, the Warden and the sleeping beast all ignored me. "
                 "Should it come to a fight, fire, poison and bacteria are what it fears.",
                 "Voltei com o conjunto completo das escamas dele. Os meus passos não faziam barulho. Sensores, o Warden e a fera dormindo me ignoraram. Se "
                 "houver luta, é de fogo, veneno e bactéria que ele tem medo."),
        'esboco': ("These I drew from memory, once back in the light.", "Estes eu desenhei de memória, de volta à luz."),
        'ovo': ("The egg did nothing in my well-lit house. It wanted sculk beneath it and darkness around, no brighter than a light of 7. In six minutes "
                "or so it hatched. A second one, set on a sculk catalyst, needed only two.",
                "Na minha casa bem iluminada, o ovo não fez nada. Ele queria sculk embaixo e escuridão em volta, com luz de no máximo 7. Em uns seis "
                "minutos chocou. Um segundo, posto sobre um catalisador de sculk, precisou de só dois."),
        'cruzar': ("Two adults of mine ignored each other for months. I tried cooking with what grows down there, and the smell of this stew changed "
                   "their minds. I would not taste it myself.",
                   "Dois adultos meus se ignoraram por meses. Tentei cozinhar com o que cresce lá embaixo, e o cheiro deste ensopado os fez mudar de "
                   "ideia. Eu mesmo não provaria."),
        'ensopado': 'sculk_stew',
        'espolio': ("Its remains went on humming long after the heart had stopped. I learned that an echo shard splits into nine splinters, and that "
                    "nine splinters can be joined into a shard again. The flesh darkens the sight of whoever eats it.",
                    "Os restos continuaram zumbindo muito depois de o coração parar. Aprendi que um fragmento de eco se parte em nove lascas, e que nove "
                    "lascas voltam a formar o fragmento. A carne escurece a visão de quem a come."),
        'armadura': ("The sword I made from it lets out a pulse with every blow, and no armor stops it. It is a quiet weapon, for something so loud.",
                     "A espada que fiz dele solta um pulso a cada golpe, e nenhuma armadura o segura. É uma arma discreta, para algo tão barulhento."),
    })),
    ('WATER', ('Water Dragon', 'Dragão de Água'), dragao('water', {
        'ids': ('mist', 'shoal', 'lagoon', 'tide'),
        'cores': (('Mist', 'Névoa'), ('Shoal', 'Cardume'), ('Lagoon', 'Laguna'), ('Tide', 'Maré')),
        'quem': ("I had moored my boat to a reef for the night. In the morning, the reef opened its eyes. The beast has the body of an ice dragon, but "
                 "its horns are coral, it has the gills of an axolotl, and it wears a beard of kelp.",
                 "Amarrei o barco a um recife para passar a noite. De manhã, o recife abriu os olhos. A fera tem o corpo de um dragão de gelo, mas os "
                 "chifres são de coral, tem as brânquias de um axolote e usa uma barba de algas."),
        'onde': ("Its caves lie beneath the bed of oceans, beaches and rivers, and their walls are of prismarine. Out at sea I also saw nests on small "
                 "islands no map of mine had shown. It keeps prismarine as others keep silver.",
                 "As cavernas ficam sob o leito de oceanos, praias e rios, com paredes de prismarinho. Em alto-mar vi também ninhos em ilhotas que nenhum "
                 "mapa meu mostrava. Ele guarda prismarinho como outros guardam prata."),
        'tesouro': ('prismarine_pile', 'minecraft:prismarine_shard', 'minecraft:prismarine_crystals', 'minecraft:sea_lantern'),
        'habito': ("It breathes under water and no current moves it. When I first rode one, it left an ice dragon far behind. On land it seems out of "
                   "place, and I have only seen it leave the water to chase its prey.",
                   "Respira debaixo da água, e nenhuma corrente o arrasta. Quando montei um pela primeira vez, deixou um dragão de gelo muito para trás. Em "
                   "terra parece deslocado, e só o vi sair da água para perseguir uma presa."),
        'sopro': ("The breath is a jet of water, thin as an arm and strong as a river. It threw me off my feet, put out every torch I had, and I "
                  "watched it harden a pool of lava.",
                  "O sopro é um jato de água, fino como um braço e forte como um rio. Ele me derrubou, apagou todas as minhas tochas, e o vi endurecer um "
                  "poço de lava."),
        'carga': ("It can also gather the water into a single shot. This bursts where it lands and hurls everything away from it.",
                  "Também consegue juntar a água num único disparo. Ele estoura onde cai e joga tudo para longe."),
        'efeito': ("Those it hits are left Soaked. I walked and fought about a tenth slower. No fire could catch on me, which was a comfort until the "
                   "storm came: lightning hurts half as much again. Endermen, blazes and all who fear water are wounded by it.",
                   "Quem é atingido fica Encharcado. Andei e lutei cerca de um décimo mais devagar. Nenhum fogo pegava em mim, o que foi um consolo até a "
                   "tempestade chegar: o raio dói metade a mais. Endermen, blazes e todos os que temem a água se ferem com ela."),
        'dica': ("In a full suit of its scales I spent a whole day on the sea floor, breathing as I do now, and never felt soaked. Ice, lightning and "
                 "bacteria are its weaknesses.",
                 "Com o conjunto completo das escamas dele passei um dia inteiro no fundo do mar, respirando como agora, e nunca me senti encharcado. Gelo, "
                 "raio e bactéria são as fraquezas dele."),
        'esboco': ("Salt has spoiled some of these drawings.", "O sal estragou um pouco estes desenhos."),
        'ovo': ("Water alone was not enough. I set the egg on a block of prismarine I had taken from the cave, and in about six minutes I held a wet and "
                "very cross hatchling. Sea lanterns and wet sponges do as well.",
                "Só água não bastou. Pus o ovo sobre um bloco de prismarinho trazido da caverna e, em uns seis minutos, tinha nas mãos um filhote molhado e "
                "muito bravo. Lanternas do mar e esponjas molhadas também servem."),
        'cruzar': ("Fishermen told me these dragons follow the smell of a certain broth. They were not far from the truth. I had to change the recipe a "
                   "little, and then a grown pair of mine shared it.",
                   "Pescadores me contaram que estes dragões seguem o cheiro de um certo caldo. Não estavam longe da verdade. Precisei mudar um pouco a "
                   "receita, e então um casal adulto meu o dividiu."),
        'ensopado': 'water_stew',
        'espolio': ("The scales never quite dried, not even beside the furnace. I ate a piece of the flesh and was dripping for the rest of the evening, "
                    "to the great joy of my companions.",
                    "As escamas nunca secaram de todo, nem ao lado da fornalha. Comi um pedaço da carne e passei o resto da noite pingando, para grande "
                    "alegria dos meus companheiros."),
        'armadura': ("The sword falls like a wave. It wounds more than its edge should, soaks the enemy and pushes it back.",
                     "A espada cai como uma onda. Fere mais do que o fio deveria, encharca o inimigo e o empurra para trás."),
    })),
    ('BACTERIA', ('Bacteria Dragon', 'Dragão Bactéria'), dragao('bacteria', {
        'ids': ('crimson', 'pallid', 'necrotic', 'septic'),
        'cores': (('Fuchsia', 'Fúcsia'), ('Blush', 'Rosa Pastel'), ('Orchid', 'Orquídea'), ('Rose', 'Rosa')),
        'quem': ("This is the most beautiful dragon I have met, and the one I least wish to touch. There were broken shackles on its legs. Someone made "
                 "this creature, and it seems to me that it did not ask for leave when it left.",
                 "Este é o dragão mais bonito que já encontrei, e o que menos quero tocar. Havia algemas partidas nas patas. Alguém fez esta criatura, e me "
                 "parece que ela não pediu licença quando foi embora."),
        'onde': ("I came upon its nests beneath mushroom fields and dark forests, among packed mud and wart blocks. I expected gold under it, and found "
                 "a bed of coal.",
                 "Encontrei os ninhos sob campos de cogumelos e florestas escuras, entre lama compactada e blocos de fungo. Eu esperava ouro embaixo dele, e "
                 "achei uma cama de carvão."),
        'tesouro': ('coal_pile', 'minecraft:coal', 'minecraft:mycelium', 'minecraft:fermented_spider_eye'),
        'habito': ("It is slender, with a collar of petals and long lashes, and it moves with more grace than any other. I took the holes in its wings for "
                   "wounds. They are not: the wings are still growing.",
                   "É esguio, com um colar de pétalas e cílios compridos, e se move com mais graça que qualquer outro. Achei que os furos nas asas fossem "
                   "feridas. Não são: as asas ainda estão crescendo."),
        'sopro': ("Its breath is a narrow beam, wrapped in two pink threads that twist around each other. Where it passed, the dirt became mycelium and "
                  "the flowers, mushrooms.",
                  "O sopro é um feixe estreito, envolto em dois fios rosados que se torcem um no outro. Por onde passou, a terra virou micélio e as flores, "
                  "cogumelos."),
        'carga': ("It also throws a bolt with the same twisted threads. This flies very straight and corrupts the ground around its target.",
                  "Também lança um projétil com os mesmos fios torcidos. Ele voa bem reto e corrompe o chão em volta do alvo."),
        'efeito': ("I lost my whole flock to a single wounded sheep. The Infection sickens, can kill, lets one heal only half as well, and leaps to any "
                   "creature within two or three blocks. If you catch it, stay away from those you love.",
                   "Perdi o rebanho inteiro por causa de uma única ovelha ferida. A Infecção enjoa, pode matar, deixa a cura pela metade e pula para "
                   "qualquer criatura a dois ou três blocos. Se pegar, fique longe de quem você ama."),
        'dica': ("A second hit made mine last longer, and those after it made it worse. A full suit of its scales kept me clean from then on. Against it I "
                 "would use ice, poison, ghosts or the End.",
                 "Um segundo jato fez a minha durar mais, e os seguintes a pioraram. Depois disso, um conjunto completo das escamas dele me manteve limpo. "
                 "Contra ele eu usaria gelo, veneno, fantasma ou End."),
        'esboco': ("I drew these through a window. A closed one.", "Desenhei estes por uma janela. Fechada."),
        'ovo': ("The egg must lie where things grow in the damp: on mycelium, mud, rooted dirt, nether wart blocks or red mushroom blocks. Mine took some "
                "six minutes. I waited outside.",
                "O ovo precisa ficar onde as coisas crescem na umidade: sobre micélio, lama, terra enraizada, bloco de fungo do Nether ou de cogumelo "
                "vermelho. O meu levou uns seis minutos. Esperei do lado de fora."),
        'cruzar': ("I have no wish to know why they like this stew. I found the recipe among the papers of an old laboratory, tried it on a grown pair, "
                   "and it worked.",
                   "Não quero saber por que eles gostam deste ensopado. Achei a receita entre os papéis de um velho laboratório, testei num casal adulto, e "
                   "funcionou."),
        'ensopado': 'bacteria_stew',
        'espolio': ("I handled everything with gloves. Then I forgot what was in the pot and ate the flesh, which infected me, as anyone could have told "
                    "me it would.",
                    "Mexi em tudo de luvas. Depois esqueci o que havia na panela e comi a carne, que me infectou, como qualquer um poderia ter me avisado."),
        'armadura': ("Each blow of the sword infects, and the sickness then spreads by itself among the enemies. I do not like to use it. I do keep it "
                     "sharp.",
                     "Cada golpe da espada infecta, e a doença depois se espalha sozinha entre os inimigos. Não gosto de usá-la. Mas a mantenho afiada."),
    })),
    ('GHOST', ('Ghost Dragon', 'Dragão Fantasma'), dragao('ghost', {
        'ids': ('specter', 'mirage', 'phantasm', 'aurora'),
        'cores': (('Specter', 'Espectro'), ('Mirage', 'Miragem'), ('Phantasm', 'Fantasmagórico'), ('Aurora', 'Aurora')),
        'quem': ("It seems that some dragons do not accept that they have died. I could see the bones through the pale skin of this one and, among them, "
                 "a heart made of light. I had my torch raised. It cast no shadow.",
                 "Parece que alguns dragões não aceitam que morreram. Pela pele pálida deste eu via os ossos e, no meio deles, um coração feito de luz. Eu "
                 "estava com a tocha erguida. Ele não fazia sombra."),
        'onde': ("They haunt the ground beneath old growth taigas and windswept hills. In the nest I found soul sand, bones and lit lanterns, though "
                 "nobody was there to light them. Ectoplasm lay in heaps where silver should be.",
                 "Assombram o subsolo das taigas antigas e das colinas ventosas. No ninho achei areia das almas, ossos e lanternas acesas, embora não houvesse "
                 "ninguém para acendê-las. Havia montes de ectoplasma onde deveria haver prata."),
        'tesouro': ('ectoplasm_pile', 'iceandfire:ectoplasm', 'minecraft:soul_lantern', 'minecraft:bone_block'),
        'habito': ("I counted my arrows: about one in four went through it as through mist. When I later cleared its hoard, every two layers gave me one "
                   "ectoplasm.",
                   "Contei as minhas flechas: cerca de uma em quatro passou por ele como por neblina. Quando depois recolhi o tesouro, cada duas camadas me "
                   "deram um ectoplasma."),
        'sopro': ("It spits shots of ectoplasm, and these are treacherous. Each one first falls in on itself, dragging in all who stand near. Half a "
                  "second later it explodes.",
                  "Ele cospe tiros de ectoplasma, e eles são traiçoeiros. Cada um primeiro cai para dentro de si mesmo, arrastando quem está perto. Meio "
                  "segundo depois, explode."),
        'carga': ("When it holds its breath a little longer, a heavier shot follows. It pulls harder and leaves a crater.",
                  "Quando ele segura o fôlego por mais tempo, vem um tiro mais pesado. Puxa com mais força e deixa uma cratera."),
        'efeito': ("The Haunting stays after the wounds are closed. My legs were heavier, by a sixth or so, and my arm a fifth weaker. Worst are the "
                   "whispers, which nobody else hears. I still hear them.",
                   "A Assombração fica depois que as feridas fecham. As minhas pernas pesavam um sexto a mais, e o braço estava um quinto mais fraco. O pior "
                   "são os sussurros, que ninguém mais ouve. Eu ainda os ouço."),
        'dica': ("If a shot lands beside you, run at once, before the pull takes hold. A full suit of its scales keeps the spirits out. Lightning, sculk "
                 "and wind have power over it.",
                 "Se um tiro cair ao seu lado, corra na hora, antes que o puxão pegue. O conjunto completo das escamas dele mantém os espíritos do lado de "
                 "fora. Raio, sculk e vento têm poder sobre ele."),
        'esboco': ("The paper was blank the next day. I drew them again.", "No outro dia o papel estava em branco. Desenhei de novo."),
        'ovo': ("How does one warm an egg that is colder than the room? One does not. I laid it on soul sand, and after six minutes something stirred "
                "within. Soul soil, bone blocks and soul lanterns also call it back.",
                "Como se aquece um ovo mais frio que o quarto? Não se aquece. Eu o pus sobre areia das almas e, depois de seis minutos, algo se mexeu lá "
                "dentro. Solo das almas, blocos de osso e lanternas das almas também o chamam de volta."),
        'cruzar': ("I did not believe the dead could breed. I prepared this stew more as an offering than as a meal. The bowls were empty in the morning, "
                   "and between the pair lay an egg.",
                   "Eu não acreditava que os mortos pudessem cruzar. Preparei este ensopado mais como oferenda do que como refeição. De manhã as tigelas "
                   "estavam vazias, e entre os dois havia um ovo."),
        'ensopado': 'ghost_stew',
        'espolio': ("How a spirit leaves flesh behind, I cannot explain, and yet I carried home a sack of it. Eating it brings the Haunting. That I can "
                    "confirm.",
                    "Como um espírito deixa carne para trás, não sei explicar, e mesmo assim levei um saco dela para casa. Comê-la traz a Assombração. Isso eu "
                    "confirmo."),
        'armadura': ("The sword haunts whoever it touches and drives them back. At times I find it in another corner of the house.",
                     "A espada assombra quem toca e empurra para longe. Às vezes eu a encontro em outro canto da casa."),
    })),
    ('WIND', ('Wind Dragon', 'Dragão de Vento'), dragao('wind', {
        'ids': ('zephyr', 'stainless', 'cirrus', 'gale'),
        'cores': (('Zephyr', 'Zéfiro'), ('Stainless', 'Inox'), ('Cirrus', 'Cirro'), ('Gale', 'Ventania')),
        'quem': ("Twice I drew a cloud, and twice the cloud flew away. The wind dragon is white and silver, clad in fur rather than scales, and two "
                 "long ribbons of mane trail behind its head.",
                 "Duas vezes desenhei uma nuvem, e duas vezes a nuvem foi embora voando. O dragão de vento é branco e prateado, coberto de pelo em vez de "
                 "escamas, e duas longas fitas de juba flutuam atrás da cabeça."),
        'onde': ("One must climb to find it: it nests on peaks, in mountain meadows and in highland savannas. Lightning rods crown the towers of its nest. "
                 "In place of silver it gathers iron, which chimes when the wind passes.",
                 "É preciso subir para achá-lo: faz ninho em picos, campinas de montanha e savanas de altitude. Para-raios coroam as torres do ninho. No lugar "
                 "da prata ele junta ferro, que tilinta quando o vento passa."),
        'tesouro': ('iron_pile', 'minecraft:iron_nugget', 'minecraft:raw_iron', 'minecraft:lightning_rod'),
        'habito': ("From each layer of that hoard I took two nuggets and, on lucky days, raw iron. With four nuggets I can lay two layers again. I did so "
                   "at home, only to hear it chime.",
                   "De cada camada daquele tesouro tirei duas pepitas e, nos dias de sorte, ferro bruto. Com quatro pepitas consigo refazer duas camadas. Fiz "
                   "isso em casa, só para ouvir o tilintar."),
        'sopro': ("It breathes a vortex. I was wounded, dragged to the middle, spun around and carried off, together with everything I had dropped.",
                  "Ele sopra um vórtice. Fui ferido, arrastado para o meio, girado e carregado, junto com tudo o que eu tinha deixado cair."),
        'carga': ("Its other attack opens a whirlwind on the spot. It sucks in all that is loose and tosses it to the sky. The fall is worse than the wind.",
                  "O outro ataque abre um redemoinho no lugar. Suga tudo o que está solto e joga para o céu. A queda é pior que o vento."),
        'efeito': ("Those it touches are Windswept. One weighs almost nothing to the wind, yet lands badly, and falls hurt half as much again. Do not count "
                   "on your bow either: the vortex turned my arrows aside.",
                   "Quem ele toca fica no Vendaval. Não se pesa quase nada para o vento, mas se cai mal, e a queda dói metade a mais. Também não conte com o "
                   "arco: o vórtice desviou as minhas flechas."),
        'dica': ("I had my only victory under the roof of an old barn. A full suit of its scales would have spared me the trouble. Ice, water, bacteria "
                 "and the End get the better of it.",
                 "A minha única vitória foi debaixo do teto de um celeiro velho. Um conjunto completo das escamas dele teria me poupado o trabalho. Gelo, "
                 "água, bactéria e End levam a melhor sobre ele."),
        'esboco': ("Drawn quickly, as they never stay still.", "Desenhados às pressas, pois nunca ficam parados."),
        'ovo': ("I thought of feathers, of bellows, of the roof. In the end the egg wanted to lie on something pale and clean: iron, calcite, quartz or "
                "white wool. After six minutes it hatched and fell upwards.",
                "Pensei em penas, em foles, no telhado. No fim, o ovo queria ficar sobre algo claro e limpo: ferro, calcita, quartzo ou lã branca. Depois de "
                "seis minutos chocou e caiu para cima."),
        'cruzar': ("They seldom land long enough to look at each other. This stew brought a grown pair to the same table. I recommend a heavy bowl.",
                   "Eles raramente pousam por tempo suficiente para se olharem. Este ensopado trouxe um casal adulto à mesma mesa. Recomendo uma tigela "
                   "pesada."),
        'ensopado': 'wind_stew',
        'espolio': ("I had to tie the scales down so as not to lose them. The flesh leaves one Windswept. Should you eat it, do so far from cliffs.",
                    "Tive de amarrar as escamas para não perdê-las. A carne deixa quem a come no Vendaval. Se for comer, que seja longe de penhascos."),
        'armadura': ("The sword is so light that I look for it in my own hand. Whatever it strikes is left Windswept.",
                     "A espada é tão leve que a procuro na minha própria mão. O que ela atinge fica no Vendaval."),
    })),
    ('END', ('End Dragon', 'Dragão do End'), dragao('end', {
        'ids': ('void', 'endstone', 'purpur', 'pearl'),
        'cores': (('Void', 'Vazio'), ('End Stone', 'Pedra do End'), ('Purpur', 'Púrpura'), ('Ender Pearl', 'Pérola do End')),
        'quem': ("I had read that only one dragon came from the End. The books are wrong. This relative of hers stayed behind in our world. The sky of "
                 "the End shines in its wings, and between its horns floats a crystal.",
                 "Eu tinha lido que só um dragão veio do End. Os livros estão errados. Este parente dele ficou para trás no nosso mundo. O céu do End brilha "
                 "nas asas, e entre os chifres flutua um cristal."),
        'onde': ("I never saw one in the End itself. It settles in our world, beside places people have abandoned: mineshafts, strongholds, temples, "
                 "ruined portals, ancient cities, empty villages. It keeps beside the ruin and never disturbs it.",
                 "Nunca vi um no próprio End. Ele se instala no nosso mundo, ao lado de lugares abandonados: minas, fortalezas, templos, portais em ruínas, "
                 "cidades antigas, vilas vazias. Fica ao lado da ruína e nunca mexe nela."),
        'tesouro': ('pearl_pile', 'minecraft:ender_pearl', 'minecraft:end_crystal', 'minecraft:end_rod'),
        'habito': ("My first fight was lost to an End Crystal: any within 32 blocks heals the beast. Break them first. Half of my arrows also passed "
                   "through it, as with endermen, until I struck it with its own Void Touch.",
                   "Perdi a primeira luta para um Cristal do End: qualquer um a até 32 blocos cura a fera. Quebre-os primeiro. Metade das flechas também "
                   "passou por ela, como nos endermen, até eu acertá-la com o próprio Toque do Vazio."),
        'sopro': ("Its breath is the same as that of the Ender Dragon. Armor does not help, and the purple clouds go on hurting. I did manage to fill a "
                  "few glass bottles with them.",
                  "O sopro é o mesmo do Ender Dragon. A armadura não ajuda, e as nuvens roxas continuam ferindo. Consegui encher alguns frascos com elas."),
        'carga': ("The older ones throw the fireball of the Ender Dragon as well. I knew it at once.",
                  "Os mais velhos também atiram a bola do Ender Dragon. Eu a reconheci na hora."),
        'efeito': ("I threw a pearl to escape, and stayed where I was. Whoever bears the Void Touch cannot be carried away by pearls nor by chorus fruit, "
                   "and wounds close only half as well.",
                   "Joguei uma pérola para fugir, e continuei no mesmo lugar. Quem tem o Toque do Vazio não é levado nem por pérola nem por fruta do coro, e "
                   "as feridas só se curam pela metade."),
        'dica': ("In a full suit of its scales the Touch slides off. Sculk, water and ghosts are the elements I would send against it.",
                 "Com o conjunto completo das escamas dele, o Toque escorrega. Sculk, água e fantasma são os elementos que eu mandaria contra ele."),
        'esboco': ("Do not look at these for too long at night.", "Não olhe para estes por muito tempo à noite."),
        'ovo': ("I had brought some end stone from an old journey and used it as a shelf. The egg I left there hatched in six minutes. Bricks of the same "
                "stone, purpur and obsidian give the same result.",
                "Eu tinha trazido pedra do End de uma viagem antiga e a usava como prateleira. O ovo que deixei ali chocou em seis minutos. Tijolos da mesma "
                "pedra, púrpura e obsidiana dão o mesmo resultado."),
        'cruzar': ("The pair would vanish every time I came near with food. For this stew they stayed.",
                   "O casal sumia toda vez que eu chegava com comida. Por este ensopado, eles ficaram."),
        'ensopado': 'end_stew',
        'espolio': ("The scales stayed cold in my hands, even by the fire. The flesh carries the Void Touch, and tastes of nothing whatsoever.",
                    "As escamas continuaram frias nas minhas mãos, mesmo perto do fogo. A carne traz o Toque do Vazio, e não tem gosto de absolutamente "
                    "nada."),
        'armadura': ("The sword passes the Void Touch on to its victims. Since I began to carry it, no enderman has escaped me.",
                     "A espada passa o Toque do Vazio às vítimas. Desde que comecei a carregá-la, nenhum enderman me escapou."),
    })),
    ('NESTS', ('Nests & Amulets', 'Ninhos'), [
        T("After so many journeys I began to see an order in the homes of these dragons. Each kind keeps two sorts of nest, just as fire and ice dragons "
          "do.",
          "Depois de tantas viagens, comecei a ver uma ordem nas casas destes dragões. Cada espécie faz dois tipos de ninho, como os dragões de fogo e de "
          "gelo."),
        T("The first lies in the open: a clearing with a young dragon of the third stage, some treasure, chests, and towers made of whatever its element "
          "favors.",
          "O primeiro fica a céu aberto: uma clareira com um dragão jovem, de terceiro estágio, algum tesouro, baús e torres feitas do que o elemento dele "
          "prefere."),
        T("The second is a cave, and there sleeps one of the fourth or fifth stage upon far more treasure. Only in those chests have I found dragon blood.",
          "O segundo é uma caverna, e lá dorme um de quarto ou quinto estágio, sobre muito mais tesouro. Só naqueles baús encontrei sangue de dragão."),
        T("For whoever follows me: poison dragons keep to swamps and jungles, water dragons to seas, beaches and rivers, wind dragons to peaks and "
          "highlands. Bacteria prefers mushroom fields and dark woods. Ghosts haunt old taigas and windy hills. Sculk nests stand above the Deep Dark, and "
          "those of the End beside ruins.",
          "Para quem vier depois de mim: o de veneno fica em pântanos e selvas, o de água em mares, praias e rios, o de vento em picos e planaltos. O de "
          "bactéria prefere campos de cogumelos e matas escuras. O fantasma assombra taigas antigas e colinas ventosas. Os ninhos de sculk ficam sobre a "
          "Deep Dark, e os do End ao lado de ruínas."),
        ITENS('emerald_pile', 'echo_pile', 'prismarine_pile', 'coal_pile', 'ectoplasm_pile', 'iron_pile', 'pearl_pile'),
        T("I returned to old valleys hoping for new nests and found none. They only exist in lands where nobody has walked yet.",
          "Voltei a vales antigos esperando ninhos novos e não achei nenhum. Eles só existem em terras onde ninguém pisou ainda."),
        T("I grew tired of wandering, and made an amulet that feels the great ones. It works as a necklace or in the off hand.",
          "Eu me cansei de andar sem rumo e fiz um amuleto que sente os grandes. Funciona como colar ou na segunda mão."),
        REC('wyrmseeker_amulet', 'greater_wyrmseeker_amulet'),
        T("The first I made feels wild dragons of the fifth stage within 256 blocks, though only where someone has already been. The greater one took me "
          "another year. It feels the fourth stage too, as far as 750 blocks, even in lands nobody has seen. There it may need up to a minute to answer.",
          "O primeiro que fiz sente dragões selvagens de quinto estágio a até 256 blocos, mas só onde alguém já esteve. O maior me custou mais um ano. "
          "Sente também os de quarto estágio, a até 750 blocos, mesmo em terras que ninguém viu. Lá, pode levar até um minuto para responder."),
        T("Close your eyes and listen: it chimes from the side where the dragon lies, faster and higher as one gets near. With open eyes, a violet "
          "streak shows the way.",
          "Feche os olhos e escute: ele tilinta do lado em que o dragão está, mais rápido e mais agudo conforme se chega perto. De olhos abertos, um risco "
          "violeta mostra o caminho."),
        T("Within 40 blocks I could see the beast glow through the stone. Know that it cannot hear the chime, but your own nerves can. Sneaking while using "
          "the amulet silences it.",
          "A menos de 40 blocos, vi a fera brilhar através da pedra. O dragão não ouve o tilintar, mas os seus nervos ouvem. Usar o amuleto agachado o "
          "silencia."),
    ]),
    ('ELEMENTS', ('The Elements', 'Os Elementos'), [
        T("I spent a whole winter watching dragons of different kinds quarrel over the same valley. I expected to learn which of them was the strongest. "
          "There is none. Each element beats at least two others, and falls before at least two.",
          "Passei um inverno inteiro vendo dragões de espécies diferentes brigarem pelo mesmo vale. Eu esperava descobrir qual era o mais forte. Não existe. "
          "Cada elemento vence pelo menos outros dois, e cai diante de pelo menos dois."),
        T("When a dragon breathes on one it has power over, the wounds are half again as deep. When it is the other way round, about a third of the harm is "
          "lost.",
          "Quando um dragão sopra em outro sobre o qual tem poder, as feridas são metade mais fundas. Quando é o contrário, cerca de um terço do dano se "
          "perde."),
        T("I copy here the page of my journal from that winter, stains and all:", "Copio aqui a página do meu diário daquele inverno, com manchas e tudo:"),
        L(('Fire beats ice, poison, sculk.', 'Fogo vence gelo, veneno, sculk.'), ('Ice beats fire, water, bacteria, wind.', 'Gelo vence fogo, água, bactéria, vento.'),
          ('Lightning beats fire, ice, water, ghost.', 'Raio vence fogo, gelo, água, fantasma.'), ('Poison beats lightning, sculk, bacteria.', 'Veneno vence raio, sculk, bactéria.'),
          ('Sculk beats lightning, ice, ghost, End.', 'Sculk vence raio, gelo, fantasma, End.'), ('Water beats fire, poison, wind, End.', 'Água vence fogo, veneno, vento, End.')),
        L(('Bacteria beats water, sculk, wind.', 'Bactéria vence água, sculk, vento.'), ('Ghost beats poison, bacteria, End.', 'Fantasma vence veneno, bactéria, End.'),
          ('Wind beats lightning, poison, ghost.', 'Vento vence raio, veneno, fantasma.'), ('End beats fire, bacteria, wind.', 'End vence fogo, bactéria, vento.')),
        T("Swords made from their bones remember these quarrels. Each cuts much deeper, by 8 points, into the dragons its element beats. The lightning one "
          "adds only 4, but it strikes with lightning, so I cannot complain.",
          "As espadas feitas dos ossos deles se lembram dessas brigas. Cada uma corta bem mais fundo, 8 pontos a mais, nos dragões que o elemento dela "
          "vence. A de raio soma só 4, mas ela solta raios, então não posso reclamar."),
        ITENS('iceandfire:dragonbone_sword_fire', 'iceandfire:dragonbone_sword_ice', 'iceandfire:dragonbone_sword_lightning', 'dragonbone_sword_poison',
              'dragonbone_sword_sculk'),
        ITENS('dragonbone_sword_water', 'dragonbone_sword_bacteria', 'dragonbone_sword_ghost', 'dragonbone_sword_wind', 'dragonbone_sword_end'),
    ]),
    ('DRAGONSTEEL', ('Dragonsteel', 'Aço Dracônico'), [
        T("I already knew the forges of fire, ice and lightning. It was only natural to try the scales of these other dragons, and every one of them gave me "
          "bricks of its own.",
          "Eu já conhecia as forjas de fogo, gelo e raio. Era natural tentar com as escamas destes outros dragões, e cada um deles me deu tijolos próprios."),
        REC('dragonforge_poison_brick', 'dragonforge_poison_core_disabled'),
        T("I draw here the one of poison, the first I built. For the others, it is enough to change the scales, the heart and the blood.",
          "Desenho aqui a de veneno, a primeira que construí. Para as outras, basta trocar as escamas, o coração e o sangue."),
        REC('dragonforge_poison_input'),
        T("It is raised in three layers, from the ground up. The corners above and below are dragon bone, the core sits in the middle, and the opening goes "
          "on one side.",
          "Ela se ergue em três camadas, do chão para cima. As quinas de cima e de baixo são de osso de dragão, o núcleo fica no meio e a entrada vai num "
          "dos lados."),
        COL,
        FORJA('poison'),
        T("Inside I placed iron and dragon blood. Then I waited, and nothing happened, for a forge wants breath. The dragon must be of the same element, "
          "tamed or held by chains close to the opening. The wrong blood is simply refused.",
          "Lá dentro pus ferro e sangue de dragão. Depois esperei, e nada aconteceu, pois a forja quer sopro. O dragão precisa ser do mesmo elemento, domado "
          "ou preso por correntes perto da entrada. O sangue errado ela simplesmente recusa."),
        SOMA('minecraft:iron_ingot', 'poison_dragon_blood', 'dragonsteel_poison_ingot'),
        T("From the ingots, with wither bone for handles, I made tools as from any other metal.",
          "Com os lingotes, e osso de wither para os cabos, fiz ferramentas como com qualquer outro metal."),
        REC('dragonsteel_poison_sword', 'dragonsteel_poison_chestplate'),
        T("Whole blocks can be hammered into armor for the dragon. Mine was very proud of it.",
          "Blocos inteiros podem ser martelados até virar armadura para o dragão. O meu ficou muito orgulhoso da dele."),
        REC('dragonarmor_dragonsteel_poison_head', 'dragonarmor_dragonsteel_poison_body'),
        T("Each steel keeps the nature of the beast. The one of poison leaves venom in the wound for a quarter of a minute. That of sculk lets out a pulse "
          "which ignores armor and brings Darkness. Water soaks and shoves with twice the force, and it is worse for those who fear it.",
          "Cada aço guarda a natureza da fera. O de veneno deixa peçonha na ferida por um quarto de minuto. O de sculk solta um pulso que ignora armadura e "
          "traz Escuridão. O de água encharca e empurra com o dobro da força, e é pior para quem a teme."),
        T("With bacteria, the infection passes from one enemy to the next. The ghost steel makes a small implosion that gathers everyone around the victim. "
          "Wind leaves them Windswept. And with the steel of the End I once struck a zombie and found it some blocks away, as surprised as I was.",
          "Com o de bactéria, a infecção passa de um inimigo ao outro. O aço fantasma faz uma pequena implosão que junta todos em volta da vítima. O de vento "
          "os deixa no Vendaval. E com o do End acertei uma vez um zumbi e o encontrei a alguns blocos dali, tão surpreso quanto eu."),
        ITENS('dragonsteel_poison_ingot', 'dragonsteel_sculk_ingot', 'dragonsteel_water_ingot', 'dragonsteel_bacteria_ingot'),
        ITENS('dragonsteel_ghost_ingot', 'dragonsteel_wind_ingot', 'dragonsteel_end_ingot'),
    ]),
    ('FRIENDSHIP', ('Friendship', 'Amizade'), [
        T("For a long time I thought a tamed dragon was a finished matter. Then mine began to wait for me at the gate. There is a friendship that grows "
          "between a dragon and its owner, of any kind, and those hatched in my care were born with a quarter of it.",
          "Por muito tempo achei que um dragão domado era assunto encerrado. Então o meu começou a me esperar no portão. Existe uma amizade que cresce entre "
          "o dragão e o dono, em qualquer espécie, e os que chocaram sob os meus cuidados já nasceram com um quarto dela."),
        T("A bare hand on the head pleases them, and so does food. Brushing pleases them twice as much. So does hunting together, flying, or doing nothing "
          "at all side by side.",
          "Uma mão vazia na cabeça os agrada, e comida também. Escovar agrada o dobro. E também caçar junto, voar, ou não fazer nada lado a lado."),
        T("The trust is lost faster than it is won. A single blow undoes four caresses. They dislike the gene syringe nearly as much, and they do not "
          "forget hunger.",
          "A confiança se perde mais depressa do que se ganha. Um único golpe desfaz quatro carinhos. Da seringa de genes eles gostam quase tão pouco, e não "
          "esquecem a fome."),
        T("When the friendship was complete I felt something change, as long as we stayed within 24 blocks of each other. Both of us had received a gift, "
          "and it depends on the kind of dragon.",
          "Quando a amizade ficou completa, senti algo mudar, desde que ficássemos a até 24 blocos um do outro. Nós dois tínhamos recebido um dom, e ele "
          "depende da espécie do dragão."),
        T("Beside my fire dragon, one blow in ten was a critical one. With ice I was wounded a little less, and with lightning I ran a little faster, about "
          "a twentieth in both cases. With poison, one strike in ten poisons. Sculk makes the arm a tenth stronger in the dark. With water, wounds close "
          "better.",
          "Ao lado do meu dragão de fogo, um golpe em cada dez era crítico. Com o de gelo eu me feria um pouco menos, e com o de raio corria um pouco mais, "
          "cerca de um vinte avos nos dois casos. Com o de veneno, um golpe em dez envenena. O de sculk deixa o braço um décimo mais forte no escuro. Com o "
          "de água, as feridas fecham melhor."),
        T("Bacteria returns to you a little of the life you take. Beside a ghost, one blow in twenty never lands. With wind, falls hurt only half. And the "
          "endermen do not mind being stared at when a dragon of the End is your friend.",
          "O de bactéria devolve a você um pouco da vida que você tira. Ao lado de um fantasma, um golpe em vinte nunca acerta. Com o de vento, a queda dói só "
          "metade. E os endermen não se importam de ser encarados quando um dragão do End é seu amigo."),
        T("I have had several of these gifts at once, from friends of different kinds. Two dragons of the same kind gave me no more than one.",
          "Já tive vários desses dons ao mesmo tempo, de amigos de espécies diferentes. Dois dragões da mesma espécie não me deram mais do que um."),
        T("No two have the same temper, and it runs in the family. I have raised aggressive ones and calm ones, the curious, the timid, the sleepy and the "
          "playful. I have been scolded by a grumpy one, followed by a needy one, and pushed off a bench by a jealous one. The excited ones never let me "
          "write.",
          "Não há dois com o mesmo gênio, e isso vem de família. Criei agressivos e calmos, curiosos, tímidos, sonolentos e brincalhões. Já levei bronca de um "
          "rabugento, fui seguido por um carente e empurrado do banco por um ciumento. Os animados nunca me deixaram escrever."),
        T("If you want to know what yours thinks of you, stand still beside it. Mine has nuzzled me, licked my face, brought me gifts and invited me to "
          "play. It has curled up at my side and, in the rain, opened a wing above my head. The watchful ones guard my bed at night.",
          "Se quer saber o que o seu pensa de você, fique parado perto dele. O meu já se esfregou em mim, lambeu o meu rosto, trouxe presentes e me chamou para "
          "brincar. Já se deitou ao meu lado e, na chuva, abriu uma asa sobre a minha cabeça. Os vigilantes guardam a minha cama à noite."),
        T("Once I had to part with a dragon, for a friend whose farm needed one. It must be done properly. I signed the papers on the dragon itself and gave "
          "them to my friend, who then used them on the same dragon.",
          "Uma vez precisei me separar de um dragão, por causa de um amigo cuja fazenda precisava de um. É preciso fazer direito. Assinei o termo no próprio "
          "dragão e o entreguei ao meu amigo, que depois o usou no mesmo dragão."),
        REC('adoption_papers'),
        T("It will not work with a hatchling of the first stage. Nor with one that is too fond of you: past 60 parts in a hundred of friendship, mine sat "
          "down and refused to leave. I tore up the papers and did not try again.",
          "Não funciona com um filhote de primeiro estágio. Nem com um que goste demais de você: passando de 60 partes em cem de amizade, o meu se sentou e se "
          "recusou a ir. Rasguei o papel e não tentei de novo."),
    ]),
    ('QUIRKS', ('Dragon Quirks', 'Manias'), [
        T("Beyond the temper, every dragon I raised had one odd habit, and a few had two. The hatchlings take after their parents. My DNA Verifier can tell the "
          "habit at once, but I prefer to find out by living with them.",
          "Além do gênio, todo dragão que criei tinha uma mania, e alguns tinham duas. Os filhotes puxam aos pais. O meu Verificador de DNA diz qual é na hora, "
          "mas prefiro descobrir convivendo com eles."),
        T("The homesick one never let me out of its sight, and made a feast of each return. Another, a homebody, chose a spot near my bed, within 125 blocks, "
          "built a nest there and hardly left it.",
          "O saudoso nunca me perdia de vista, e fazia festa a cada volta. Outro, caseiro, escolheu um lugar perto da minha cama, a até 125 blocos, fez ali um "
          "ninho e quase não saía dele."),
        T("The sleepyhead naps all day, and I noticed that its wounds close as it sleeps. Two companions I had would go everywhere together. They too healed, "
          "slowly, by being near each other.",
          "O dorminhoco cochila o dia todo, e notei que as feridas dele se fecham enquanto dorme. Dois companheiros que tive iam juntos a toda parte. Eles "
          "também se curavam, devagar, por estarem perto um do outro."),
        T("I sleep better since I have a territorial one. It drives away monsters, and any wild dragon smaller than itself, from around its home.",
          "Durmo melhor desde que tenho um territorialista. Ele expulsa os monstros, e qualquer dragão selvagem menor que ele, dos arredores do lar."),
        T("My shyest dragon weighs more than my house and hides behind me when strangers come. The glutton eats whatever is dropped on the floor, and is twice "
          "as grateful for it. The explorer leaves in the morning and comes home with a gift in its mouth.",
          "O meu dragão mais tímido pesa mais que a minha casa e se esconde atrás de mim quando chegam estranhos. O guloso come tudo o que cai no chão, e "
          "agradece em dobro. O explorador sai de manhã e volta para casa com um presente na boca."),
        T("To the protective one I owe my life. I was on my knees, badly hurt, when it roared, set itself between me and the enemy, and attacked. I have not "
          "gone hunting without it since.",
          "Ao protetor devo a vida. Eu estava de joelhos, muito ferido, quando ele rugiu, se pôs entre mim e o inimigo, e atacou. Desde então não saio para "
          "caçar sem ele."),
        T("I left the cuddler for last, as it is asleep around me now. It takes only a quarter of its friendship. When night falls it lies down in a circle "
          "about its owner, one wing on top, and does not move until dawn. I wake with my wounds closing.",
          "Deixei o aninhado para o fim, pois ele está dormindo em volta de mim agora. Basta um quarto da amizade dele. Quando a noite cai, ele se deita em "
          "círculo em torno do dono, com uma asa por cima, e não se mexe até amanhecer. Acordo com as feridas se fechando."),
        ITENS('minecraft:red_bed', 'minecraft:hay_block', 'minecraft:feather'),
        T("From the third stage on, if it is left free, it may come to fetch you at night. The first time, I thought I was going to be eaten. It took me by "
          "the collar, as a cat takes a kitten, and flew me to its nest. It did not hurt.",
          "Do terceiro estágio em diante, se estiver solto, ele pode vir buscar você à noite. Na primeira vez, achei que ia ser devorado. Ele me pegou pela "
          "gola, como uma gata pega o filhote, e me levou voando até o ninho. Não doeu."),
        T("One sneaks to refuse. There is room for a bed in the middle of the nest, and I admit that I have placed one.",
          "Para recusar, basta se agachar. No meio do ninho cabe uma cama, e confesso que pus uma."),
    ]),
    ('COLLARS', ('Dragon Collars', 'Colares'), [
        T("After losing sight of my dragon among three others of the same color, I made it a collar. There is a place for one in the inventory of any tamed "
          "dragon. The leather takes dye as armor does.",
          "Depois de perder o meu dragão de vista no meio de outros três da mesma cor, fiz um colar para ele. Há um lugar para isso no inventário de qualquer "
          "dragão domado. O couro pega tinta como o das armaduras."),
        REC('collar', 'collar_bell'),
        T("The bell was a mistake, as I now hear it in my dreams. For feast days I hang a stone from the leather. Amethyst was my first, though emerald, "
          "diamond, lapis, quartz, sapphire, redstone and crystals of prismarine look just as fine.",
          "O sininho foi um erro: agora o ouço em sonhos. Nos dias de festa, penduro uma pedra no couro. Ametista foi a primeira, mas "
          "esmeralda, diamante, lápis-lazúli, quartzo, safira, redstone e cristais de prismarinho ficam igualmente bem."),
        REC('collar_pendant_amethyst'),
        T("Later I wondered whether a collar could do more than look well. The one with a totem broke on the day my dragon should have died, and the dragon "
          "lived. The bulwark I made from a shield; it turns away a good many blows.",
          "Depois me perguntei se um colar poderia fazer mais do que enfeitar. O que levava um totem se quebrou no dia em que o meu dragão deveria ter "
          "morrido, e o dragão viveu. O baluarte, feito de um escudo, desvia muitos golpes."),
        REC('collar_totem', 'collar_bulwark'),
        T("Should the worst happen, the collar is left on the ground. I have kept one of those.",
          "Se o pior acontecer, o colar fica no chão. Guardei um desses."),
        T("Three more came of my experiments. With the collar of fury, my dragon bites a quarter harder. The one of vitality gives it a quarter more life. "
          "And with feathers on its neck it became quicker, on foot and in the air, by about a seventh.",
          "Fiz mais três. Com o da fúria, o meu dragão morde um quarto mais forte. O da vitalidade dá um quarto a mais de "
          "vida. E com penas no pescoço ele ficou um sétimo mais rápido, a pé e no ar."),
        REC('collar_fury', 'collar_vitality', 'collar_wind'),
    ]),
    ('GENETICS', ('Dragon Genetics', 'Genética'), [
        T("Two hatchlings of the same nest were born to me on the same night, and they looked nothing alike. This question has cost me many years and a "
          "great deal of paper.",
          "Dois filhotes do mesmo ninho nasceram comigo na mesma noite, e não se pareciam em nada. Esta pergunta me custou muitos anos e uma boa quantidade "
          "de papel."),
        T("What I came to believe is this: a dragon carries everything twice, once from its mother and once from its father. To its young it gives only "
          "one of the two, and chance decides which.",
          "O que passei a acreditar é isto: o dragão carrega tudo em dobro, uma vez da mãe e outra do pai. Ao filhote ele dá só uma das duas, e é o acaso que "
          "decide qual."),
        T("I tested it with every kind I could keep, fire, ice and lightning among them, and it holds for all. In those three the wild ones look as they "
          "always did. It is only in the young born under our roofs that the inheritance comes to light.",
          "Testei com todas as espécies que consegui manter, fogo, gelo e raio entre elas, e vale para todas. Nestas três, os selvagens têm a aparência de "
          "sempre. É só nos filhotes nascidos sob o nosso teto que a herança vem à luz."),
        T("To have young, I bring together a male and a female of the same kind, both fully grown, that is, of the fourth or fifth stage. Each must eat the "
          "stew of its kind. The egg follows shortly after.",
          "Para ter filhotes, junto um macho e uma fêmea da mesma espécie, os dois já crescidos, ou seja, de quarto ou quinto estágio. Cada um precisa comer o "
          "ensopado da sua espécie. O ovo vem logo depois."),
        ITENS('iceandfire:fire_stew', 'iceandfire:frost_stew', 'iceandfire:lightning_stew', 'poison_stew', 'sculk_stew'),
        ITENS('water_stew', 'bacteria_stew', 'ghost_stew', 'wind_stew', 'end_stew'),
        T("I feared that moving the egg would spoil it. It does not. I have broken one loose, carried it across an ocean and set it down again, and the "
          "hatchling was the one its parents had made.",
          "Eu temia que mudar o ovo de lugar o estragasse. Não estraga. Já soltei um, atravessei um oceano com ele e o pus no chão de novo, e o filhote foi "
          "aquele que os pais tinham feito."),
        T("Colors were the first thing I understood. Back, belly, markings, eyes and horns are each inherited apart, and the two halves mix like paint. A "
          "green mother and a yellow father gave me a lime hatchling.",
          "As cores foram a primeira coisa que entendi. Dorso, ventre, desenho, olhos e chifres são herdados cada um por si, e as duas metades se misturam como "
          "tinta. Uma mãe verde e um pai amarelo me deram um filhote verde-limão."),
        FIG('poison_0', 0.62), FIG('poison_3', 0.62),
        T("I have raised hundreds, and never seen the same hide twice. I still look for twins.",
          "Criei centenas, e nunca vi o mesmo couro duas vezes. Ainda procuro gêmeos."),
        T("Then came the white one. Two plain green dragons of mine, whose parents were plain and green, had a hatchling as white as chalk, with red eyes. I "
          "accused my neighbor. I owe that neighbor an apology.",
          "Então veio o branco. Dois dragões meus, verdes e comuns, de pais verdes e comuns, tiveram um filhote branco como giz, de olhos vermelhos. Acusei o "
          "meu vizinho. Devo desculpas a esse vizinho."),
        T("Some traits do not mix. One that I call dominant shows itself even when a single parent gave it. A recessive one hides until both have given it.",
          "Alguns traços não se misturam. O que chamo de dominante aparece mesmo quando só um dos pais o deu. O recessivo se esconde até que os dois o tenham "
          "dado."),
        T("So the two green ones were carriers: each kept the white hidden, and nothing on them betrayed it. Of every four young of such a pair, about one "
          "is white, two carry it unseen like their parents, and one is free of it.",
          "Os dois verdes, então, eram portadores: cada um guardava o branco escondido, e nada neles o denunciava. De cada quatro filhotes de um casal assim, "
          "cerca de um é branco, dois o carregam sem mostrar, como os pais, e um não tem nada dele."),
        T("I later paired two white ones, and all their young were white. A white one with a green that carried nothing gave me only green, and every one of "
          "them a carrier. A treasure may sleep in a family like this for generations.",
          "Depois juntei dois brancos, e todos os filhotes foram brancos. Um branco com um verde que não carregava nada só me deu verdes, e todos eles "
          "portadores. Um tesouro pode dormir assim numa família por gerações."),
        T("Besides the white, or albino, I know of two others that hide in this way: the melanistic, darkened from nose to tail, and the glowing, whose "
          "markings shine at night.",
          "Além do branco, ou albino, conheço outros dois que se escondem assim: o melânico, escurecido do focinho à cauda, e o brilhante, cujo desenho "
          "reluz à noite."),
        T("Of the markings I filled a whole notebook. There are solid hides, spots, speckles, stripes, bands, marble, rosettes, nets and chevrons. On rarer "
          "days I drew veins, dapples, and spots like open eyes.",
          "Dos desenhos enchi um caderno inteiro. Há couros lisos, manchas, salpicos, listras, faixas, mármore, rosetas, reticulados e divisas. Em dias mais "
          "raros desenhei veios, malhados, e ocelos como olhos abertos."),
        T("They too have an order among them. Spots hide solid and speckled hides, and these hide stripes and bands. Marble and rosettes come after. Nets and "
          "chevrons yield to all the rest, which is why one sees them so seldom.",
          "Eles também têm uma ordem entre si. As manchas escondem o liso e os salpicos, e estes escondem as listras e as faixas. Depois vêm mármore e rosetas. "
          "Reticulado e divisas cedem a todos os outros, e por isso são vistos tão pouco."),
        T("And every so often, something is born that neither parent carried. Of those I must write separately.",
          "E de vez em quando nasce algo que nenhum dos pais carregava. Sobre esses preciso escrever à parte."),
    ]),
    ('MUTATIONS', ('Mutations', 'Mutações'), [
        T("The first hatchling with four wings I hid in the barn for a month, thinking I had done something terrible. Today I know that about one wild "
          "dragon in five carries some oddity of the body, unseen, and that its young may show it.",
          "O primeiro filhote de quatro asas eu escondi no celeiro por um mês, achando que tinha feito algo terrível. Hoje sei que cerca de um dragão "
          "selvagem em cinco carrega alguma estranheza do corpo, sem mostrar, e que os filhotes podem revelá-la."),
        T("There can be four wings or six, and those dragons fly the faster for it. Rarer still are the Titan Wings, so large that their owner flies almost "
          "twice as fast. All of these are recessive.",
          "Podem ser quatro asas ou seis, e esses dragões voam mais rápido por isso. Mais raras ainda são as Asas de Titã, tão grandes que o dono voa quase "
          "duas vezes mais depressa. Todas são recessivas."),
        T("I have met a dragon with two heads, a dominant trait, and one with three, which is recessive. Each head has a temper of its own. They argue, and "
          "they bite harder than a single one.",
          "Já encontrei um dragão de duas cabeças, traço dominante, e um de três, que é recessivo. Cada cabeça tem o seu próprio gênio. Elas discutem, e mordem "
          "mais forte do que uma só."),
        T("Legs I have counted from one to eight, all recessive. The more there are, the faster it runs. The one with a single leg hops, and is happier than "
          "all the others.",
          "Patas já contei de uma a oito, todas recessivas. Quanto mais, mais rápido ele corre. O de uma pata só vai aos pulos, e é mais feliz que todos os "
          "outros."),
        T("A second tail is dominant, while from three to nine they are recessive. I have also seen tails that fork, and forks that fork again, up to three "
          "times.",
          "Uma segunda cauda é dominante, enquanto de três a nove são recessivas. Vi também caudas que se bifurcam, e bifurcações que se bifurcam de novo, até "
          "três vezes."),
        T("Three eyes are dominant. One, four or five are recessive. They need not be of the same color, and in some they burn like colored lamps.",
          "Três olhos são dominantes. Um, quatro ou cinco são recessivos. Não precisam ter a mesma cor, e em alguns ardem como lampiões coloridos."),
        T("The underbite, with lower fangs that never fit in the mouth, is dominant. I found it comical until I was bitten by one.",
          "O prognatismo, com presas de baixo que nunca cabem na boca, é dominante. Eu achava cômico, até ser mordido por um."),
        T("Horns follow fashions of their own. Besides the common ones there are those of goats, spikes, those of deer, antlers, those of a moose, and even "
          "antennae like the ones of the Warden.",
          "Os chifres seguem modas próprias. Além dos comuns há os de cabra, os espinhos, os de veado, a galhada, os de alce, e até antenas como as do Warden."),
        T("As for the hide, not all of it is scales. Fur keeps out any frost and softens blows a little. Feathers make them quicker in the air. A hatchling that "
          "received both was covered in down, and nobody in my house got any work done that week.",
          "Quanto ao couro, nem todo ele é de escamas. O pelo barra qualquer geada e amortece um pouco os golpes. As penas os deixam mais rápidos no ar. Um "
          "filhote que recebeu os dois veio coberto de penugem, e ninguém na minha casa trabalhou naquela semana."),
        T("Others grow scales of sculk, which pulse and are harder than most. The chrome ones look like polished mirrors. They are harder still, and a "
          "little slow. All of these stay hidden unless both parents give them.",
          "Outros criam escamas de sculk, que pulsam e são mais duras que a maioria. Os cromados parecem espelhos polidos. São mais duros ainda, e um pouco "
          "lentos. Tudo isso fica escondido, a não ser que os dois pais o deem."),
        T("The luminous do not follow that rule: with one half they glow faintly, with both they light a room.",
          "Os luminosos não seguem essa regra: com uma metade brilham fraco, com as duas iluminam um quarto."),
        T("The strangest is that of the crystal bones. Horns, spikes and claws grow as ore, as if the dragon were a small mine. I have seen quartz, coal, "
          "amethyst, copper, gold and diamond.",
          "A mais estranha é a dos ossos cristalizados. Chifres, espinhos e garras crescem em minério, como se o dragão fosse uma pequena mina. Já vi quartzo, "
          "carvão, ametista, cobre, ouro e diamante."),
        ITENS('minecraft:quartz', 'minecraft:amethyst_shard', 'minecraft:copper_ingot', 'minecraft:gold_ingot', 'minecraft:diamond', 'minecraft:netherite_scrap'),
        T("Netherite I saw only once, from very far away, and there is no better natural armor. This trait is recessive as well.",
          "Netherita vi uma vez só, de muito longe, e não existe armadura natural melhor. Este traço também é recessivo."),
        T("Mutations meddle with each other. Fur brings a mane, feathers a crest and a fan at the end of the tail. Chrome turns claws to metal, and the more "
          "tails there are, the thinner each one is.",
          "As mutações se metem umas com as outras. O pelo traz uma juba; as penas, uma crista e um leque na ponta da cauda. O cromado faz garras de metal, e "
          "quanto mais caudas, mais fina é cada uma."),
        T("I have been asked how often such a thing happens. By my records, a gene changes in about one crossing out of twenty. Of every hundred changes, 45 "
          "were of the common sort, 27 uncommon, 16 rare, 9 epic, and only 3 deserved to be called legendary.",
          "Já me perguntaram com que frequência isso acontece. Pelos meus registros, um gene muda em cerca de um cruzamento a cada vinte. De cada cem "
          "mudanças, 45 eram das comuns, 27 incomuns, 16 raras, 9 épicas, e só 3 mereciam ser chamadas de lendárias."),
        T("Eight legs, nine tails, three heads and bones of netherite are the legendary ones. If I am remembered for anything, I would like it to be for "
          "having bred one of them.",
          "Oito patas, nove caudas, três cabeças e ossos de netherita são as lendárias. Se eu for lembrado por alguma coisa, gostaria que fosse por ter "
          "criado uma delas."),
        T("Better food seems to improve the chances. I describe it where I speak of my workshop.",
          "Uma comida melhor parece aumentar as chances. Falo disso onde descrevo a minha oficina."),
    ]),
    ('BLOODLINES', ('Bloodlines', 'Categorias'), [
        T("In every hundred wild dragons there are some six before which the others lower their heads. They are of a higher blood. I gave a letter to each "
          "degree of it, and the names have since been taken up by others.",
          "Em cada cem dragões selvagens há uns seis diante dos quais os outros abaixam a cabeça. São de um sangue superior. Dei uma letra a cada grau dele, e "
          "os nomes acabaram adotados por outros."),
        T("The Alpha is a twentieth larger and stronger than its kin, and a red aura drifts from its eyes. The Tau is larger and stronger by a tenth. Its "
          "spikes are long, and very sharp.",
          "O Alfa é um vinte avos maior e mais forte que os parentes, e uma aura vermelha sai dos olhos dele. O Tau é um décimo maior e mais forte. Os "
          "espinhos são compridos, e muito afiados."),
        T("The Gamma is about the size of a Tau, but stronger, by 15 parts in a hundred, and flies on greater wings. Above them all is the Omega, larger and "
          "stronger by 15 and a half. Its aura is the color of wine, and its tail ends in a spear.",
          "O Gama tem quase o tamanho de um Tau, mas é mais forte, 15 partes em cem, e voa com asas maiores. Acima de todos está o Ômega, 15 partes e meia "
          "maior e mais forte. A aura dele é cor de vinho, e a cauda termina em lança."),
        T("Each one also bears the marks of those beneath it.", "Cada um traz também as marcas dos que estão abaixo."),
        T("I tried to breed Omegas and failed for years. Of the two halves a hatchling receives, it is the lower that rules. A common half holds back even the "
          "blood of an Omega. Both parents must give it, and then there is no doubt.",
          "Tentei criar Ômegas e fracassei por anos. Das duas metades que o filhote recebe, quem manda é a mais baixa. Uma metade comum segura até o sangue de "
          "um Ômega. Os dois pais precisam dá-lo, e então não há dúvida."),
        T("Patience is rewarded, however. Now and then the blood climbs one degree on its way to the egg, more often when it is already high, or when the "
          "parents have eaten one of my legendary meals.",
          "Mas a paciência é recompensada. De vez em quando o sangue sobe um grau a caminho do ovo, mais vezes quando já é alto, ou quando os pais comeram uma "
          "das minhas comidas lendárias."),
    ]),
    ('GENE_TOOLS', ('Gene Crafting', 'Oficina de Genes'), [
        T("My eyes were no longer enough, so I turned to glass and redstone. Through the lens I see the colors and markings a dragon carries, and who its "
          "parents were.",
          "Os meus olhos já não bastavam, então recorri ao vidro e à redstone. Pela lente vejo as cores e os desenhos que um dragão carrega, e quem foram os "
          "pais."),
        REC('lineage_lens', 'dna_verifier'),
        T("The verifier is my pride. It shows every gene, both halves of it. If I examine one dragon and then its mate, it even tells me what to expect of "
          "their young. Eggs can be examined too.",
          "O verificador é o meu orgulho. Mostra cada gene, as duas metades dele. Se examino um dragão e depois o par, ele até me diz o que esperar dos "
          "filhotes. Ovos também podem ser examinados."),
        T("I tinted its glass so that the common mutations are white, and those ever rarer are green, blue, purple and gold.",
          "Tingi o vidro para que as mutações comuns saiam brancas, e as cada vez mais raras em verde, azul, roxo e dourado."),
        T("Of the syringe I am less proud. It draws a single gene from the blood, and I cannot choose which. Given to another dragon of mine, this gene takes "
          "the place of one of its own.",
          "Da seringa eu me orgulho menos. Ela tira do sangue um único gene, e não consigo escolher qual. Dado a outro dragão meu, esse gene toma o lugar de "
          "um dos dele."),
        REC('gene_syringe', 'gene_bench'),
        T("Heed this, for I learned it in the worst way. A dragon withstands three samples in its whole life. At the fourth, its blood comes apart and it "
          "dies. I altered the needle: it now warns me, and will only go on if I sneak.",
          "Preste atenção, pois aprendi da pior maneira. Um dragão aguenta três coletas na vida inteira. Na quarta, o sangue se desfaz e ele morre. Mudei a "
          "agulha: agora ela me avisa, e só continua se eu me agachar."),
        T("Wild ones do not wait for the fourth. They answer the first with their teeth.",
          "Os selvagens não esperam a quarta. Respondem à primeira com os dentes."),
        T("Later I built a bench, on which a gene can be placed in an egg that has not hatched. The egg lies above and the full syringe below. My hands shook.",
          "Mais tarde construí uma bancada, na qual se pode pôr um gene num ovo que ainda não chocou. O ovo fica em cima e a seringa cheia embaixo. As minhas "
          "mãos tremiam."),
        T("An egg takes from two to six cuts without harm. Those whose parents were not related take more. Past that point I lost a third of them, then more "
          "than half, and beyond that nearly all. The bench shows the danger before the cut. Read it.",
          "Um ovo aguenta de dois a seis cortes sem dano. Os de pais sem parentesco aguentam mais. Passando desse ponto perdi um terço deles, depois mais da "
          "metade, e além disso quase todos. A bancada mostra o perigo antes do corte. Leia."),
        T("There is a gentler way, and it goes through the kitchen. These meals, fed to a grown dragon of yours, leave its next brood more prone to change. If "
          "both parents eat, only the stronger meal counts.",
          "Existe um caminho mais gentil, e ele passa pela cozinha. Estas comidas, dadas a um dragão adulto seu, deixam a próxima ninhada mais propensa a mudar. "
          "Se os dois pais comerem, só vale a mais forte."),
        REC('mutagenic_meal', 'chimera_stew'),
        T("With the mutagenic meal I counted twice the mutations. With the chimera stew it was three times, and the rare ones came twice as often.",
          "Com a ração mutagênica contei o dobro de mutações. Com o ensopado quimera foi o triplo, e as raras vieram duas vezes mais."),
        T("The feast of the hydra I have served only once, for reasons that will be clear to anyone who has met a hydra. There were four times as many "
          "mutations, and the epic and legendary among them were four times as frequent.",
          "O banquete da hidra eu servi uma vez só, por motivos claros para quem já encontrou uma hidra. Houve quatro vezes mais mutações, e entre elas as "
          "épicas e lendárias foram quatro vezes mais frequentes."),
        REC('hydra_feast'),
    ]),
    ('TRANSCENDENCE', ('Transcendence', 'Transcendência'), [
        T("All the books I own agree that a dragon has five stages of life. I agreed with them too. Then, one evening, an old fire dragon closed its eyes in "
          "front of me and opened them as something else.",
          "Todos os livros que tenho concordam que um dragão tem cinco estágios de vida. Eu também concordava. Então, numa tarde, um velho dragão de fogo "
          "fechou os olhos na minha frente e os abriu como outra coisa."),
        T("It must be a dragon of your own, of the fifth stage, and at least 700 days old. When that day comes, a call to Transcend appears above its "
          "inventory. Each time I gave the call, the dragon made one attempt.",
          "Precisa ser um dragão seu, de quinto estágio, e com pelo menos 700 dias de idade. Quando esse dia chega, um chamado para Transcender aparece acima do "
          "inventário dele. Cada vez que fiz o chamado, o dragão fez uma tentativa."),
        T("Most attempts end in a little light and nothing more. The dragon is not harmed, and may try again a moment later. I asked a mathematician about "
          "the odds of the first call, and was told: one in 409,600.",
          "A maioria das tentativas termina numa luz fraca e mais nada. O dragão não se machuca, e pode tentar de novo um momento depois. Perguntei a um "
          "matemático qual era a chance do primeiro chamado, e ouvi: uma em 409.600."),
        T("I nearly gave up that day. I am glad that I went on counting instead.", "Quase desisti naquele dia. Ainda bem que, em vez disso, continuei contando."),
        T("For failure is not wasted. After every ten failed attempts, the chance of that same dragon grows by 10.5 parts in a hundred over what it was. At "
          "first one notices nothing. After a hundred it has nearly tripled, and it keeps climbing upon itself.",
          "Pois o fracasso não é em vão. A cada dez tentativas que falham, a chance daquele mesmo dragão cresce 10,5 partes em cem sobre a que já era. No "
          "começo não se percebe nada. Depois de cem, ela quase triplicou, e continua subindo sobre si mesma."),
        T("Of my dragons, half had transcended by the eight hundredth call. None would need more than 1,301.",
          "Dos meus dragões, metade já tinha transcendido no chamado de número oitocentos. Nenhum precisaria de mais de 1.301."),
        T("The dragon remembers its failures, however long you rest. What one learns does not pass to another.",
          "O dragão se lembra das falhas, por mais que você descanse. O que um aprende não passa para outro."),
        T("Higher blood begins from a better place. The first call of an Alpha succeeds once in 309,600, of a Tau in 300,300, of a Gamma in 200,300, and of an "
          "Omega in 100,055. In other realms, I am told, the numbers differ.",
          "O sangue mais alto começa de um lugar melhor. O primeiro chamado de um Alfa dá certo uma vez em 309.600, o de um Tau em 300.300, o de um Gama em "
          "200.300, e o de um Ômega em 100.055. Em outros reinos, me contam, os números são outros."),
        T("What woke before me was of a sixth stage. It had a new form, a new breath and new powers, and within ten seconds it had grown by a seventh. Yet it "
          "knew me. Its colors, its oddities, its temper and our friendship were all still there.",
          "O que acordou diante de mim era de um sexto estágio. Tinha nova forma, novo sopro e novos poderes, e em dez segundos cresceu um sétimo. Mas me "
          "reconheceu. As cores, as estranhezas, o gênio e a nossa amizade continuavam ali."),
        T("On its thousandth day came the seventh stage, and I believe it to be the last. It grew no more, but everything in it, from its life to its breath, "
          "was three quarters stronger.",
          "No milésimo dia veio o sétimo estágio, e acredito que seja o último. Não cresceu mais, porém tudo nele, da vida ao sopro, ficou três quartos mais "
          "forte."),
        T("I bred it afterwards, full of hope. The young were ordinary dragons. Each must find this road alone.",
          "Depois o cruzei, cheio de esperança. Os filhotes eram dragões comuns. Cada um precisa achar este caminho sozinho."),
        T("Lesser dragons know what they are looking at. Within 48 blocks of one of the seventh stage, all those of the fifth or below flee. Only its "
          "companions, under the same owner, and others that have transcended are not afraid.",
          "Os dragões menores sabem o que estão vendo. A até 48 blocos de um de sétimo estágio, todos os de quinto para baixo fogem. Só os companheiros, do "
          "mesmo dono, e outros que transcenderam não têm medo."),
        T("If you ever have to fight one, do not do it up close: whoever strikes it receives a little of its power in return. A full suit of scales of its "
          "element kept that from growing worse. I do not know of anything that stops it entirely.",
          "Se um dia precisar lutar com um, não lute de perto: quem o golpeia recebe de volta um pouco do poder dele. O conjunto completo de escamas do elemento "
          "impediu que isso piorasse. Não conheço nada que o segure de todo."),
    ]),
    ('ASCENDED', ('The Ten Forms', 'As Dez Formas'), [
        T("Ten kinds of dragon, ten forms. I have now seen each of them, and I draw them here so that nobody has to come as close as I did.",
          "Dez espécies de dragão, dez formas. Já vi cada uma delas, e as desenho aqui para que ninguém precise chegar tão perto quanto eu cheguei."),
        FIG('magma', 0.72, ('Magma', 'Magma')), COL,
        T("Magma was the old fire dragon of whom I spoke. Its breath burns and melts the armor off your back, and it spits bombs of lava. It bathed in lava and "
          "fire, and came out healed.",
          "Magma era o velho dragão de fogo de quem falei. O sopro queima e derrete a armadura no corpo, e ele cospe bombas de lava. Banhava-se em lava e fogo, e "
          "saía curado."),
        PAG,
        FIG('permafrost', 0.72, ('Permafrost', 'Permafrost')),
        T("Ice becomes Permafrost. One freezes by degrees, until one stands in a block of ice. It also tears a row of spikes from the ground. Snowy lands heal "
          "it.",
          "O gelo vira Permafrost. Congela-se aos poucos, até ficar preso num bloco de gelo. Ele também rasga uma fileira de espinhos no chão. As terras de neve "
          "o curam."), COL,
        FIG('storm', 0.72, ('Storm', 'Tempestade')),
        T("Of lightning is born the Storm. In its gale, the bolts leap among as many as four victims, and it leaves thunderclouds where it aims. It heals under "
          "thunder.",
          "Do raio nasce a Tempestade. No vendaval dela, os raios saltam entre até quatro vítimas, e ela deixa nuvens de trovoada onde mira. Cura-se debaixo de "
          "trovões."), PAG,
        FIG('decay', 0.72, ('Decay', 'Decadência')),
        T("Poison turns to Decay. What it breathes on rots, and the most life one can have shrinks by 7 parts in a hundred, again and again. It throws a spore, "
          "and heals beside those who rot.",
          "O veneno vira Decadência. O que ela sopra apodrece, e a maior vida que se pode ter encolhe 7 partes em cem, de novo e de novo. Lança um esporo, e se "
          "cura perto de quem apodrece."), COL,
        FIG('ether', 0.72, ('Ether', 'Ether')),
        T("Sculk becomes Ether. Its corruption worsens five times, and I know of nobody immune. It throws a black sphere that swallows everything, and vanishes, "
          "only to appear behind you. The corrupted feed it.",
          "O sculk vira Ether. A corrupção dele piora cinco vezes, e não conheço ninguém imune. Atira uma esfera negra que engole tudo, e some, só para aparecer "
          "atrás de você. Os corrompidos o alimentam."), PAG,
        FIG('abyssal', 0.72, ('Abyssal', 'Abissal')),
        T("Water becomes the Abyssal, which carries the deep sea with it. On dry land I was slow, blind and drowning. Its whirlpools drag you in. Water and rain "
          "heal it.",
          "A água vira o Abissal, que leva consigo o fundo do mar. Em terra seca, fiquei lento, cego e me afogando. Os redemoinhos dele arrastam. A água e a chuva "
          "o curam."), COL,
        FIG('phyrexian', 0.72, ('Phyrexian', 'Phyrexian')),
        T("Bacteria becomes the Phyrexian. Its oil leaves a mark at each touch. At the tenth, the victim loses half its life and the dragon is healed. It spits "
          "pools of oil. I counted my marks: nine.",
          "A bactéria vira o Phyrexian. O óleo dele deixa uma marca a cada toque. Na décima, a vítima perde metade da vida e o dragão se cura. Ele cospe poças de "
          "óleo. Contei as minhas marcas: nove."), PAG,
        FIG('hollow', 0.72, ('Hollow', 'Hollow')),
        T("The ghost becomes the Hollow. Its breath pierces all who stand in line. Another attack, the Cero, strikes the instant it is seen. It never stops "
          "healing and moves in the blink of an eye.",
          "O fantasma vira o Hollow. O sopro dele atravessa todos os que estão na linha. Outro ataque, o Cero, acerta no instante em que é visto. Nunca para de se "
          "curar e se move num piscar de olhos."), COL,
        FIG('tornado', 0.72, ('Tornado', 'Tornado')),
        T("Wind becomes the Tornado, with a wider vortex. It also lets loose a tornado nine blocks tall, which walked after me for some time. It heals in flight, "
          "or anywhere above a height of 160.",
          "O vento vira o Tornado, de vórtice mais largo. Ele também solta um tornado de nove blocos de altura, que andou atrás de mim por um bom tempo. Cura-se "
          "voando, ou em qualquer lugar acima da altura 160."), PAG,
        FIG('void', 0.72, ('Void', 'Vazio')),
        T("The dragon of the End becomes the Void. It empties you. I grew weaker and slower until I forgot what I was fighting. Tentacles rise from the pools it "
          "opens. The dark heals it.",
          "O dragão do End vira o Vazio. Ele esvazia você. Fiquei mais fraco e mais lento, até esquecer contra o que lutava. Tentáculos sobem das poças que ele "
          "abre. O escuro o cura."), COL,
        T("Whoever dies emptied by it leaves a shade with white eyes. The shade passes through walls, fights for the dragon for half a minute and then returns "
          "to it.",
          "Quem morre esvaziado por ele deixa uma sombra de olhos brancos. A sombra atravessa paredes, luta pelo dragão por meio minuto e depois volta para "
          "ele."),
        T("When it is a person who dies so, the shade has that person's shape. I recognized one. I no longer travel to those lands alone.",
          "Quando é uma pessoa que morre assim, a sombra tem a forma dela. Reconheci uma. Não viajo mais sozinho para aquelas terras."),
        PAG,
        T("Years later I saw another Magma, and its lava was green. It turns out that every form has four colorings, one for each color of its kind. The one the "
          "dragon had before transcending decides.",
          "Anos depois vi outro Magma, e a lava dele era verde. Acontece que toda forma tem quatro colorações, uma para cada cor da espécie. Decide a que o "
          "dragão tinha antes de transcender."),
        COL,
        T("The hide, the horns and even the breath follow that color. The powers, as far as I could tell while running, are the same.",
          "O couro, os chifres e até o sopro acompanham essa cor. Os poderes, até onde pude ver enquanto corria, são os mesmos."),
    ]),
    ('ALLOY', ('The Ten Alloys', 'As Dez Ligas'), [
        T("I had netherite, and I had dragonsteel, and like every smith before me I wondered what would come of the two together. The answer is a metal above "
          "both, which I named the Transcendence Alloy. There is one for each of the ten forms.",
          "Eu tinha netherita, e tinha aço dracônico, e como todo ferreiro antes de mim me perguntei o que sairia dos dois juntos. A resposta é um metal acima de "
          "ambos, que chamei de Liga da Transcendência. Existe uma para cada uma das dez formas."),
        T("One begins at the crafting table, joining an ingot of netherite to one of the dragonsteel. The element of the steel decides which alloy it will be. "
          "This rough blend is useless as it is.",
          "Começa-se na bancada, juntando um lingote de netherita a um do aço dracônico. O elemento do aço decide qual liga vai ser. Esta mescla bruta não "
          "serve para nada como está."),
        REC('transcendence_alloy_magma_blend', 'transcendence_alloy_decay_blend'),
        T("I put it in the dragonforge of the same element, with blood, as always. It did not melt. I tried for weeks. Then I gave the forge the heart of a "
          "dragon in place of the blood, and the metal began to glow.",
          "Eu a pus na forja dracônica do mesmo elemento, com sangue, como sempre. Não derreteu. Tentei por semanas. Então dei à forja o coração de um dragão no "
          "lugar do sangue, e o metal começou a brilhar."),
        SOMA('transcendence_alloy_magma_blend', 'iceandfire:fire_dragon_heart', 'transcendence_alloy_magma_ingot'),
        T("It glowed, but would not yield, for the breath of a common dragon lights the forge and does no more. Only when my Magma dragon came to see what I was "
          "doing, and breathed, did the blend run like water. The dragon must be of that very form, and within 32 blocks.",
          "Brilhou, mas não cedeu, pois o sopro de um dragão comum acende a forja e nada mais. Só quando o meu dragão Magma veio ver o que eu fazia, e soprou, a "
          "mescla correu como água. O dragão precisa ser daquela mesma forma, e estar a até 32 blocos."),
        T("Magma is worked in the forge of fire, Permafrost in that of ice, and the Storm in that of lightning. Decay wants the forge of poison, Ether that of "
          "sculk, and the Abyssal that of water. The Phyrexian wants bacteria, the Hollow ghost, the Tornado wind, and the Void the forge of the End.",
          "Magma se trabalha na forja de fogo, Permafrost na de gelo, e a Tempestade na de raio. A Decadência quer a forja de veneno, o Ether a de sculk, e o "
          "Abissal a de água. O Phyrexian quer a de bactéria, o Hollow a de fantasma, o Tornado a de vento, e o Vazio a forja do End."),
        ITENS('transcendence_alloy_magma_ingot', 'transcendence_alloy_permafrost_ingot', 'transcendence_alloy_storm_ingot', 'transcendence_alloy_decay_ingot',
              'transcendence_alloy_ether_ingot'),
        ITENS('transcendence_alloy_abyssal_ingot', 'transcendence_alloy_phyrexian_ingot', 'transcendence_alloy_hollow_ingot', 'transcendence_alloy_tornado_ingot',
              'transcendence_alloy_void_ingot'),
        T("I own six of these. The other four I drew in the houses of friends.", "Tenho seis destes. Os outros quatro desenhei na casa de amigos."),
        T("From there the work is the same as with dragonsteel, in the same shapes.", "Daí em diante o trabalho é o mesmo do aço dracônico, nos mesmos formatos."),
        REC('transcendence_alloy_magma_sword', 'transcendence_alloy_magma_chestplate'),
        T("I measured the sword against everything I had: 30 points of damage, and by my reckoning it should last 9,600 blows. In the armor one is hard to push "
          "over. I dropped a piece in lava by accident, and fished it out unharmed.",
          "Medi a espada contra tudo o que eu tinha: 30 pontos de dano, e pelas minhas contas deve durar 9.600 golpes. Com a armadura, é difícil ser empurrado. "
          "Deixei cair uma peça na lava por acidente, e a pesquei intacta."),
        T("Every blow does what the dragonsteel of that element would do, and adds to it one more degree of the power of the form.",
          "Cada golpe faz o que o aço dracônico daquele elemento faria, e soma a isso mais um grau do poder da forma."),
        ITENS('transcendence_alloy_magma_sword', 'transcendence_alloy_permafrost_sword', 'transcendence_alloy_storm_sword', 'transcendence_alloy_decay_sword',
              'transcendence_alloy_ether_sword'),
        ITENS('transcendence_alloy_abyssal_sword', 'transcendence_alloy_phyrexian_sword', 'transcendence_alloy_hollow_sword', 'transcendence_alloy_tornado_sword',
              'transcendence_alloy_void_sword'),
        T("There are marks on the armor that light up and fade, light up and fade. It took me some time to understand that they keep the rhythm of a heart. At "
          "night, mine keeps me company.",
          "Há marcas na armadura que acendem e apagam, acendem e apagam. Demorei a entender que elas seguem o ritmo de um coração. À noite, a minha me faz "
          "companhia."),
    ]),
    ('CRAFTS', ('Other Crafts', 'Ofícios'), [
        T("I close with some smaller matters of the workshop. The scales of these dragons are worked as any others. Nine of them make a block, which gives them "
          "back when needed, and every color of every dragon has an armor of its own.",
          "Encerro com alguns assuntos menores da oficina. As escamas destes dragões se trabalham como quaisquer outras. Nove delas fazem um bloco, que as "
          "devolve quando preciso, e cada cor de cada dragão tem a sua própria armadura."),
        REC('armor_jade_helmet', 'armor_jade_chestplate'), REC('armor_jade_leggings', 'armor_jade_boots'),
        T("Wearing the whole suit, I was either immune to what that dragon does or suffered only half of it. Armor trims can be set on it, as well as on "
          "dragonsteel and on the alloys. Vanity is no sin at my age.",
          "Vestindo o conjunto inteiro, ou fiquei imune ao que aquele dragão faz, ou sofri só a metade. Os acabamentos podem ser postos nela, e também no aço "
          "dracônico e nas ligas. Vaidade não é pecado na minha idade."),
        T("The poison dragon taught me to value the emerald. I split one into nine nuggets, and saw that two nuggets make a layer of treasure. It seemed a waste "
          "to leave the rest lying there.",
          "O dragão de veneno me ensinou a dar valor à esmeralda. Parti uma em nove pepitas, e vi que duas pepitas fazem uma camada de tesouro. Pareceu um "
          "desperdício deixar o resto parado."),
        REC('emerald_sword', 'emerald_bow'), REC('emerald_pickaxe', 'emerald_chestplate'),
        T("The tools equal those of diamond and dig faster, and the bow is quicker to draw. When I entered a village in the full armor, they greeted me as a "
          "Hero and lowered their prices. I did not correct them.",
          "As ferramentas se igualam às de diamante e cavam mais rápido, e o arco se arma mais depressa. Quando entrei numa vila com a armadura completa, me "
          "receberam como Herói e baixaram os preços. Não os corrigi."),
        T("To please my dragons I also learned to heap up the treasures each of them likes, layer upon layer.",
          "Para agradar os meus dragões, aprendi também a amontoar os tesouros de que cada um gosta, camada sobre camada."),
        REC('echo_pile', 'prismarine_pile'), REC('coal_pile', 'ectoplasm_pile'), REC('iron_pile', 'pearl_pile'),
        T("Here my notes end, though not for lack of things to discover. The candle is low, and something very large is scratching at the door. It wants its "
          "supper.",
          "Aqui terminam as minhas anotações, mas não por falta do que descobrir. A vela está no fim, e algo muito grande está arranhando a porta. Quer o "
          "jantar."),
    ]),
]
