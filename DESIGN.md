# Ice and Fire: Venom Dragons — arquitetura e contratos

Mod Forge 1.20.1 (47.4.10, Java 17, mappings oficiais) que estende o **Ice and Fire 2.1.13** (Alexthe666, pacote
`com.github.alexthe666.iceandfire`). A Community Edition (`com.iafenvoy`) NÃO é suportada — no modpack ela é ignorada
porque o Forge escolhe a versão 2.1.13.

- modid `poisondragons`, pacote `com.glitchcat.poisondragons`
- dependências de compilação: `libs/iceandfire-2.1.13.jar` e `libs/citadel-2.6.3.jar` via `fg.deobf` (flatDir)
- compilar: `JAVA_HOME=<JDK 17 Adoptium> ./gradlew --offline compileJava` (o jar final: `./gradlew --offline build`)
- código do Ice and Fire para consulta: descompilar `libs/iceandfire-2.1.13.jar` (depois do `fg.deobf`) com o ForgeFlower
  numa pasta temporária, fora do projeto

## 1. Funcionalidades

1. **Dragão de veneno** (`EntityPoisonDragon extends EntityDragonBase`), tipo `PoisonDragonType.POISON`
   (`new DragonType("poison")`, int 3 via mixin). Reaproveita o **modelo e as animações do dragão de raio** do Ice and
   Fire (tabula `lightningdragon_*`, registrado como tipo de modelo "poison" por referência em
   `DragonAnimationsLibrary`). Quatro variantes num degradê verde-claro → amarelo (`PoisonVariant`):
   `jade`, `peridot`, `chartreuse`, `sulfur` (índice = `getVariant()`).
   - Sopro: jato de gás tóxico (partícula `poisondragons:poison_gas`), aplica Peçonha Dracônica
     (`poisondragons:dragon_venom`), contamina blocos (`blighted_*`), mata plantas, deixa nuvens de veneno.
   - Carga: `EntityPoisonDragonCharge` (bola de peçonha) → nuvem grande + contaminação.
   - Imune a veneno/peçonha; comida de cruzamento = `poison_stew` (feito com `poison_lily`).
   - Ovo: `EntityPoisonDragonEgg extends EntityDragonEgg`; choca sobre lama/musgo/blocos contaminados ou dentro de
     nuvem de veneno (`PDConfig.EGG_INCUBATION_TICKS`).
   - Ninhos: poleiro (superfície) e caverna (subsolo) em pântanos/selvas/manguezais, subclasses de
     `WorldGenDragonRoosts` / `WorldGenDragonCave`. As cavernas passam por `WorldGenNestCave`, que as fecha antes do limite
     de 3x3 chunks do gerador; `WorldGenRegionMixin` cala o aviso de "far chunk" para as pontas dos poleiros.
     Os ninhos de superfície partem de `WorldGenNestRoost` (forma, apoio no terreno, lugar livre de estruturas); o de veneno é
     `WorldGenPoisonDragonRoosts` e os outros seis, `WorldGenElementRoost`, que só trocam o tema. Dados: `poleiro()` e `bau_poleiro()` em
     `tools/gerar_dados.py`.
   - Amuletos (`amulet/`): `NestTracker` anota os dragões de estágio 4+ que aparecem; `NestScout`, do amuleto maior, lê os salvos nos arquivos
     de entidades e refaz o sorteio das cavernas (semente de decoração + número da feature na etapa) para gerar só o candidato mais
     próximo. Caverna nova com sorteio próprio precisa entrar em `NestScout.chances()`. Vitrine: `POISONDRAGONS_VITRINE=ninhos` compara a
     previsão com o que nasce e percorre os biomas dos outros mods.
2. **Cruzamento com genética procedural** para TODOS os dragões (fogo, gelo, raio e veneno):
   `genetics/DragonGenome` (diploide) → `DragonPhenotype` (cores dorso/ventre/desenho/olhos/chifres, tipo de desenho,
   densidade, tamanho, contraste, contra-sombreamento, albino/melânico/brilho, semente).
   O cliente gera a textura do dragão recolorindo a textura do Ice and Fire e pintando o desenho com ruído semeado.
   Dragões nativos selvagens mantêm a textura original (`expressed=false`); filhotes de cruzamento e todos os de veneno
   usam a textura procedural. Lente de Linhagem (`lineage_lens`) mostra o genoma.
3. **Equipamento de veneno** igual aos outros tipos: escamas, blocos de escamas, armadura de escamas (4 variantes),
   espada de osso de dragão de veneno, aço dracônico de veneno (lingote, bloco, espada, picareta, machado, pá, enxada,
   armadura), armadura de aço para o dragão, sangue, coração, carne, crânio, cristal de invocação, forja dracônica de
   veneno (tijolo, entrada, núcleo) com receitas no formato do Ice and Fire (`dragon_type: "poison"`).
4. **Kit de esmeralda** (`item/emerald/`): pepita, pilha de pepitas (`emerald_pile`, `BlockGoldPile` do Ice and Fire,
   gerada nos ninhos de veneno no lugar de parte do ouro), ferramentas (`EmeraldGear.TIER`, entre diamante e
   netherite), arco (`ItemEmeraldBow`, puxa mais rápido) e armadura com pontas de cristal em 3D
   (`client/model/EmeraldArmorModel`); conjunto completo dá Herói da Vila.
5. **Verificador de DNA** (`ItemDnaVerifier` + `client/screen/DnaScreen`): três abas (resumo, genes, cruzamento).
   `genetics/GeneTable` descreve cada gene (modo de herança, alelos, de quem veio, chance pelo quadro de Punnett
   dos pais guardados no genoma) e prevê filhotes com o parceiro lembrado (`Partner` no NBT do item).
6. **Mutações morfológicas** (genoma): `CountGene` (asas em pares 1..3, olhos 1..5, patas 1..8, caudas 1..9, cabeças 1..3,
   bifurcações da cauda 0..3), `HornShape`, `Covering` (escamas/pelagem/plumagem/penugem/sculk e misturas), cromado,
   luminoso (0..2), heterocromia, olhos fluorescentes, prognatismo, `Temperament` por cabeça, degradê de cor, desenhos
   `piebald`/`ocelli`/`veins`. `DragonMorphology` junta tudo, calcula as interações (pelagem → cauda felpuda e juba etc.)
   e os efeitos (velocidade no chão/no ar, dano, armadura, imunidade a congelamento, luz). Servidor: `MorphologyEvents`
   (atributos temporários, luz pelo Dynamic Lights). Com um olho só, `DragonEyePainter` pinta apenas um lado do rosto
   (sorteado pela semente); genomas salvos com 6 olhos são lidos como 5.
7. **Dragão de sculk** (`EntitySculkDragon`, tipo `SculkDragonType.SCULK`), da Deep Dark: modelo e animações do dragão de
   FOGO, pele `Covering.SCULK` por padrão, antenas e costelas do Warden em `MorphParts`. O que é comum aos dois dragões do
   mod está em `EntityElementalDragon` e `EntityVariantEgg`; as variantes implementam `DragonVariant`. Sopro e explosão
   sônica em `SonicBreathEffects`, armadura e passos em `SculkDragonEvents`, ninho em `WorldGenSculkDragonCave`
   (distância entre cavernas em `SculkCaveData`, e não no registro do Ice and Fire, que bloqueava em cadeia).
8. **Dragão de água** (`EntityWaterDragon`, tipo `WaterDragonType.WATER`): modelo e animações do dragão de GELO
   (inclusive as poses de nado), corais, brânquias, barbicha de alga e recife no dorso em `MorphParts.reef` (textura
   `textures/models/waterdragon/reef.png`, já colorida). Nada como o de gelo (`travel`, `aiStep`) e persegue pela água
   com `WaterFlightManager` (o do Ice and Fire só faz isso com `instanceof EntityIceDragon`). Jato pressurizado em
   `WaterBreathEffects` (dano, Encharcado, empurrão, apaga fogo, endurece lava); efeito `SoakedEffect`.
9. **Aço dracônico e forja por dragão**: `ModDragon` é a lista; `PDBlocks.FORGES` e `PDItems.STEEL` registram um conjunto
   por dragão (`SteelItems`, `PDBlocks.Forge`). Blocos e block entities da forja são genéricos (`forge/BlockElementForge*`,
   `TileEntityElementForge*`, `ElementForgeBlock.dragonOf(state)`); o sopro de `EntityElementalDragon` alimenta a entrada
   do mesmo elemento. Golpes das armas em `DragonsteelHits`. Arte em `tools/acos.py`.
10. **Ciclo de vantagens** (`DragonElement`, `ElementCycleEvents`): multiplicador do sopro entre dragões, bônus das espadas
   de osso (as do Ice and Fire incluídas) e tooltip. Config `elementAdvantage`, `elementWeapons`.

11. **Bancada genética** (`bench/`): `EggSurgery` guarda no item do ovo quantas incisões ele levou e o limite
   (`PoisonDragonsIncisions`), calcula resistência e risco e aplica o gene; `GeneBenchMenu` só mostra e aciona. A tela lê
   tudo do próprio item, que o jogo já sincroniza. `ItemGeneSyringe` recusa ovos fora dela.
12. **Transcendência** (`transcend/`): `Ascension` é a lista das dez formas (uma por espécie, mesmo elemento). O estado mora
   no genoma (`DragonGenome.ascendedAt`, o instante em que transcendeu; 0 = não), então sincroniza e salva com ele, mas
   `cross` o zera. `Transcendence` decide estágio, tamanho e sorteio; `TranscendenceEvents` põe os +75% (modificadores
   permanentes, para a vida não ser cortada ao recarregar), a mordida e a carga dos dragões do Ice and Fire; `Fear` é o
   medo do estágio 7 (varredura a cada 20 ticks, só do lado de quem assusta). Sopros: `AscendedBreath` (servidor),
   `AscendedParticles` (cliente), `AscendedBlocks` (blocos), `EntityAscendedShot` (cargas), efeitos em
   `effect/AscendedEffects`. Os dragões nativos entram por `NativeBreathMixin`. Visual: `AscendedPainter` (pele, por cima do
   desenho dos genes) e `AscendedParts` (peças 3D na malha de `MorphParts`); folhas em `tools/transcendidos.py`.
   O estado `holding` do Tornado anda atrás da presa (`EntityAscendedShot.whirl`); o vórtice do jato é o mesmo
   `WindBreathEffects.vortex` do dragão base.
   **Categorias** (`genetics/DragonRank`): dois alelos no genoma, vale o mais baixo; tamanho em `Transcendence.sizeFactor`,
   atributos em `TranscendenceEvents` (modificadores `pd_rank`), chance em `Transcendence.oneIn`; peças em `MutationRig`
   (asas, aura) e `MorphParts` (`thorn`, `lanceTail`). Os GameTests rodam com `poisondragons.noWildRanks`.
13. **Comidas lendárias** (`genetics/Mutagen`, `item/ItemMutagenFood`): o nível (1 a 3) fica nos dados persistentes do dragão
   (`PoisonDragonsMutagen`) e só sobe. `GeneticsHooks.onEggCreated` consome o maior dos dois pais, multiplica as chances do
   `cross` (teto de 50%) e, por um `ThreadLocal`, os pesos das raridades altas (`MutationRarity.weight`).
14. **Colares** (`collar/`): o colar mora nos dados persistentes do dragão (`PoisonDragonsCollar`), não no inventário do
   Ice and Fire, para não mudar o tamanho do container dele. `ContainerDragonMixin` acrescenta o `CollarSlot` (índice 41,
   o último) e trata o shift+clique; `DragonCollar.set` salva, aplica os modificadores (UUIDs fixos), sincroniza
   (`SyncCollarPacket`) e recarrega slots abertos, para o totem não duplicar o item. `CollarLayer` desenha no `Neck2`
   (no `Neck3` a cabeça cobre o anel de frente). Receitas de troca por `CollarRecipe` (`collar_shapeless`), que copia cor e nome.
15. **Liga da Transcendência** (`alloy/`): uma por forma (`AlloyItems`, `PDItems.ALLOYS`). A mescla vira lingote na forja do
   elemento com o coração; `TranscendenceAlloy.allowsSmelting` barra a mescla nas forjas do mod (`TileEntityElementForge.canSmelt`)
   e nas do Ice and Fire (`TileEntityDragonforgeMixin`) se não houver um dragão transcendido da forma soprando a até 32
   blocos (cache de 10 ticks por posição; config `alloyNeedsTranscendedBreath`). Arte em `tools/ligas.py`, sobre
   `acos.familia`.

### Como o cliente desenha (e por que assim)

- `DragonRenderState.of(dragon)` guarda por dragão o genoma expresso, a morfologia e as texturas; só recalcula quando o
  genoma muda. As texturas são geradas fora da thread de desenho e o cache tem limite.
- `MutationRig` (chamado por `DragonAnimatorMixin` no fim de `setRotationAngles`, em `RETURN`: o animador do Ice and Fire
  sai mais cedo com o dragão morto ou sem IA) põe asas, patas, caudas e cabeças extras no PRÓPRIO modelo por um quadro e
  desfaz no `RenderLivingEvent.Post`. Corpo, armadura, olhos e sombra dos shaders saem todos com a mutação, sem passadas
  extras. Os modelos são compartilhados: quem mexer aqui tem de passar por `attach`/`change`, que sabem desfazer.
- `DragonMesh` calcula os vértices do modelo uma vez por quadro; todas as camadas (`MutationLayer`) leem essa malha.
- `ShaderCompat` fala com Oculus/Iris só por reflexão: diz se há pacote ligado, se é a passada de sombra, e entrega o
  mapa LabPBR (`_s`) de cada textura gerada. O cromado (`ChromeReflection`) sem shaders é um segundo desenho com
  coordenadas vindas da direção refletida e teste de profundidade igual; com shaders NÃO há segunda camada (ela vazava pelo
  recorte das asas): o corpo é desenhado em pedaços menores com o reflexo na cor dos vértices, e todas as camadas do mesmo
  dragão são divididas igual para não brigarem em profundidade.
- Medir: `POISONDRAGONS_VITRINE=medida` (ms por quadro e lixo por quadro no log). Shaders: `-Pshowcase -Pshaders`
  (`POISONDRAGONS_VITRINE=mundo` gera um mundo comum e procura os ninhos que nasceram; `=pacote` fotografa os cromados em cada pacote de `run/shaderpacks`).

## 2. API da fundação (pronta, NÃO editar sem combinar)

| Classe | Uso |
|---|---|
| `PoisonDragons.id(path)` | `ResourceLocation` no namespace do mod |
| `PDConfig.*` | configuração comum (dano do sopro, duração da peçonha, incubação, ninhos, genética) |
| `entity.PoisonVariant` | variantes; `id`, `color`, `primary`, `secondary`, `pattern`, `eye`; `byIndex(i)` |
| `entity.PoisonDragonType.POISON` | o `DragonType`; `INT_ID = 3`, `NAME = "poison"` |
| `genetics.DragonGenetics` | capability; `get(entity)`, `set(entity, genome)` (sincroniza), `getOrCreate(dragon)` (no cliente devolve fallback) |
| `genetics.GeneticsHooks` | `onEggCreated(parent, mate, egg)`, `onEggHatched(egg, dragon)`, `copyGenomeToStack(egg, stack)`, `copyGenomeFromStack(stack, egg)`, `readStack/writeStack`, `STACK_KEY` |
| `genetics.DragonGenome` / `DragonPhenotype` / `PatternType` / `WildGenomes` / `ColorMath` | dados, expressão, cores (Oklab) |
| `registry.PDEffects.DRAGON_VENOM` | efeito Peçonha Dracônica |
| `registry.PDParticles.POISON_GAS`, `VENOM_DRIP` | partículas (providers no cliente) |
| `registry.PDDamageTypes.DRAGON_POISON`, `DRAGON_VENOM` + `source(level, key, direct, causing)` | danos (JSON em `data/poisondragons/damage_type/`) |
| `network.PDNetwork.CHANNEL` | canal; pacotes novos: pedir para registrar em `PDNetwork.register()` |
| `client.ClientHooks.openLineageScreen(Entity)` | abre a tela da lente (cliente) — chamar via `DistExecutor` |

Mixins comuns já prontos (`mixin/`): `DragonTypeMixin`, `EntityDragonBaseMixin` (createEgg → genoma),
`EntityDragonEggMixin` (eclosão/drop/ovo no gelo), `ItemDragonEggMixin` (colocar ovo com genoma),
`TileEntityEggInIceMixin`. Para métodos do Minecraft sobrescritos em classes do Ice and Fire, o padrão é
`@Mixin(remap = false)` + `method = {"nomeOficial", "m_xxxx_"}` (SRG em `build/createMcpToSrg/output.tsrg`) e
`@At(..., remap = true)` para alvos do Minecraft.

## 3. Nomes de registro (contrato)

Itens (`PDItems`): `dragonscales_<v>`, `dragonegg_<v>`, `armor_<v>_{helmet,chestplate,leggings,boots}` para
v ∈ {jade, peridot, chartreuse, sulfur}; `poison_dragon_blood`, `poison_dragon_heart`, `poison_dragon_flesh`,
`dragon_skull_poison`, `poison_stew`, `summoning_crystal_poison`, `dragonbone_sword_poison`,
`dragonsteel_{poison,sculk,water,bacteria,ghost,wind,end}_{ingot,sword,pickaxe,axe,shovel,hoe,helmet,chestplate,leggings,boots}`,
`dragonarmor_dragonsteel_{poison,sculk,water,bacteria,ghost,wind,end}_{head,neck,body,tail}`, `lineage_lens`, `spawn_egg_poison_dragon`, `dna_verifier`, `gene_syringe`, `gene_sample`,
`emerald_nugget`, `emerald_{sword,pickaxe,axe,shovel,hoe,bow,helmet,chestplate,leggings,boots}`,
`mutagenic_meal`, `chimera_stew`, `hydra_feast`, `collar`, `collar_bell`, `collar_pendant`, `collar_totem`, `collar_bulwark`,
`collar_fury`, `collar_vitality`, `collar_wind`, `wyrmseeker_amulet`, `greater_wyrmseeker_amulet`, `adoption_papers`,
`transcendence_alloy_{magma,permafrost,storm,decay,ether,abyssal,phyrexian,hollow,tornado,void}_{blend,ingot,sword,pickaxe,axe,shovel,hoe,helmet,chestplate,leggings,boots}`,
+ item de cada bloco.
Dragão de sculk: `dragonscales_<s>`, `dragonegg_<s>`, `armor_<s>_{helmet,chestplate,leggings,boots}` para
s ∈ {sculk, warden, echo, deepslate}; `sculk_dragon_blood`, `sculk_dragon_heart`, `sculk_dragon_flesh`,
`dragon_skull_sculk`, `sculk_stew`, `summoning_crystal_sculk`, `dragonbone_sword_sculk`, `echo_splinter`,
`spawn_egg_sculk_dragon`.
Dragão de água: `dragonscales_mist`, `dragonscales_shoal`, `dragonscales_lagoon`, `dragonscales_tide`, `dragonegg_mist`, `dragonegg_shoal`, `dragonegg_lagoon`, `dragonegg_tide`, `armor_mist_{helmet,chestplate,leggings,boots}`, `armor_shoal_{helmet,chestplate,leggings,boots}`, `armor_lagoon_{helmet,chestplate,leggings,boots}`, `armor_tide_{helmet,chestplate,leggings,boots}`, `water_dragon_{blood,heart,flesh}`, `dragon_skull_water`, `water_stew`, `summoning_crystal_water`, `dragonbone_sword_water`, `spawn_egg_water_dragon`.
Dragão de bactéria: `dragonscales_crimson`, `dragonscales_pallid`, `dragonscales_necrotic`, `dragonscales_septic`, `dragonegg_crimson`, `dragonegg_pallid`, `dragonegg_necrotic`, `dragonegg_septic`, `armor_crimson_{helmet,chestplate,leggings,boots}`, `armor_pallid_{helmet,chestplate,leggings,boots}`, `armor_necrotic_{helmet,chestplate,leggings,boots}`, `armor_septic_{helmet,chestplate,leggings,boots}`, `bacteria_dragon_{blood,heart,flesh}`, `dragon_skull_bacteria`, `bacteria_stew`, `summoning_crystal_bacteria`, `dragonbone_sword_bacteria`, `spawn_egg_bacteria_dragon`.
Dragão de fantasma: `dragonscales_specter`, `dragonscales_mirage`, `dragonscales_phantasm`, `dragonscales_aurora`, `dragonegg_specter`, `dragonegg_mirage`, `dragonegg_phantasm`, `dragonegg_aurora`, `armor_specter_{helmet,chestplate,leggings,boots}`, `armor_mirage_{helmet,chestplate,leggings,boots}`, `armor_phantasm_{helmet,chestplate,leggings,boots}`, `armor_aurora_{helmet,chestplate,leggings,boots}`, `ghost_dragon_{blood,heart,flesh}`, `dragon_skull_ghost`, `ghost_stew`, `summoning_crystal_ghost`, `dragonbone_sword_ghost`, `spawn_egg_ghost_dragon`.
Dragão de vento: `dragonscales_zephyr`, `dragonscales_stainless`, `dragonscales_cirrus`, `dragonscales_gale`, `dragonegg_zephyr`, `dragonegg_stainless`, `dragonegg_cirrus`, `dragonegg_gale`, `armor_zephyr_{helmet,chestplate,leggings,boots}`, `armor_stainless_{helmet,chestplate,leggings,boots}`, `armor_cirrus_{helmet,chestplate,leggings,boots}`, `armor_gale_{helmet,chestplate,leggings,boots}`, `wind_dragon_{blood,heart,flesh}`, `dragon_skull_wind`, `wind_stew`, `summoning_crystal_wind`, `dragonbone_sword_wind`, `spawn_egg_wind_dragon`.
Dragão do End: `dragonscales_void`, `dragonscales_endstone`, `dragonscales_purpur`, `dragonscales_pearl`, `dragonegg_void`, `dragonegg_endstone`, `dragonegg_purpur`, `dragonegg_pearl`, `armor_void_{helmet,chestplate,leggings,boots}`, `armor_endstone_{helmet,chestplate,leggings,boots}`, `armor_purpur_{helmet,chestplate,leggings,boots}`, `armor_pearl_{helmet,chestplate,leggings,boots}`, `end_dragon_{blood,heart,flesh}`, `dragon_skull_end`, `end_stew`, `summoning_crystal_end`, `dragonbone_sword_end`, `spawn_egg_end_dragon`.

Blocos (`PDBlocks`): `dragonscale_<v>`, `dragonsteel_{poison,sculk,water,bacteria,ghost,wind,end}_block`, `dragonforge_{poison,sculk,water,bacteria,ghost,wind,end}_{brick,input,core,core_disabled}`,
`blighted_{dirt,grass,stone,cobblestone,gravel,dirt_path}`, `poison_lily`, `emerald_pile`, `dragonscale_<s>`,
`echo_pile`, `coal_pile`, `ectoplasm_pile`, `prismarine_pile`, `iron_pile`, `pearl_pile`, `gene_bench`, `ether_crystal`, `oil_slick`.
Dragão de água: `dragonscale_mist`, `dragonscale_shoal`, `dragonscale_lagoon`, `dragonscale_tide`.
Dragão de bactéria: `dragonscale_crimson`, `dragonscale_pallid`, `dragonscale_necrotic`, `dragonscale_septic`.
Dragão de fantasma: `dragonscale_specter`, `dragonscale_mirage`, `dragonscale_phantasm`, `dragonscale_aurora`.
Dragão de vento: `dragonscale_zephyr`, `dragonscale_stainless`, `dragonscale_cirrus`, `dragonscale_gale`.
Dragão do End: `dragonscale_void`, `dragonscale_endstone`, `dragonscale_purpur`, `dragonscale_pearl`.

Entidades (`PDEntities`): `poison_dragon`, `poison_dragon_egg`, `poison_dragon_charge`, `poison_dragon_skull`,
`sculk_dragon`, `sculk_dragon_egg`, `sculk_dragon_skull`, `water_dragon`, `water_dragon_egg`, `water_dragon_skull`.
Features (`PDFeatures`): `poison_dragon_roost`, `poison_dragon_cave`, `sculk_dragon_cave`, `water_dragon_cave`.
Efeitos: `dragon_venom`, `soaked`.
Partículas: `poison_gas`, `venom_drip`, `echo_wave`, `sculk_mote`, `water_jet`. Danos: `dragon_poison`, `dragon_venom`,
`dragon_sonic`, `dragon_water`.
Block entities / menu (dono: itens): `dragonforge_poison_core`, `dragonforge_poison_input`, `dragonforge_poison_brick`
(um tipo de cada para as forjas de todos os dragões: o nome ficou o da primeira), menu `dragonforge_poison` (idem; o
dragão vai no pacote de abertura).

## 4. Texturas e modelos (contrato de caminhos — namespace `poisondragons`)

Gerados por `tools/` (Python puro, `tools/pngio.py`) recolorindo os assets do Ice and Fire de RAIO
(electric/amythest/copper/black → jade/peridot/chartreuse/sulfur) lidos de `libs/iceandfire-2.1.13.jar`.

- `textures/item/<nome do item>.png` para todos os itens (spawn egg usa `minecraft:item/template_spawn_egg`).
- `textures/item/dragonegg_bred_base.png` (ovo em tons de cinza, tint 0 = cor do dorso do genoma) e
  `textures/item/dragonegg_bred_spots.png` (manchas em cinza, tint 1 = cor do desenho) — modelo
  `models/item/dragonegg_bred.json`, usado por override de propriedade `poisondragons:bred` (1 = item tem genoma).
- `textures/block/...` para todos os blocos (grama/caminho com `_top`/`_side`; forja: nomes equivalentes aos de
  `iceandfire:textures/block/dragonforge_lightning_*`).
- `textures/models/armor/armor_<v>.png` e `armor_<v>_legs.png` (armadura de escamas vestida, modelo do raio).
- `textures/models/armor/armor_dragonsteel_poison.png` e `_legs.png` (aço dracônico vestido).
- `textures/models/poisondragon/egg_<v>.png` (entidade do ovo, base `lightningdragon/egg_electric.png`).
- `textures/models/poisondragon/armor_{head,neck,body,tail}_poison.png` (armadura de aço do dragão vestida pelo
  dragão; base `lightningdragon/armor_*_8.png`).
- `textures/models/poisondragon/charge.png`, `charge_core.png` (carga; base `lightningdragon/charge*.png`).
- `textures/models/poisondragon/skeleton_<1..5>.png` (ossos manchados de veneno; base `lightning_skeleton_<n>.png`).
- `textures/particle/poison_gas_<0..7>.png`, `textures/particle/venom_drip.png`.
- `textures/gui/dragonforge_poison.png` (base `iceandfire:textures/gui/dragonforge_lightning.png`),
  As telas de linhagem e de DNA usam as peças dos menus do próprio Minecraft (`client/screen/VanillaGui`).
- `textures/entity/dragon_tongue.png` (língua clara, tingida por espécie; `tools/carinho.py`).
- Kit de esmeralda (`tools/esmeralda.py`): `textures/item/emerald_*.png` (ferramentas e arco 32x32, quadros
  `emerald_bow_pulling_<0..2>`), `textures/block/emerald_pile.png` (recolor de `iceandfire:block/goldpile`, modelos
  `emerald_pile_height<2..16>` copiados da pilha de ouro), `textures/models/armor/emerald_layer_{1,2}.png` (64x128,
  UV das pontas e gemas de `EmeraldArmorModel`).
- Dragão de sculk (`tools/sculk.py`, a partir dos assets de FOGO): itens e ovos `<s>`, blocos `dragonscale_<s>`,
  `textures/block/echo_pile.png`, `textures/models/armor/armor_<s>[_legs].png`,
  `textures/models/sculkdragon/*` (ovos e esqueletos), partículas `echo_wave` e `sculk_mote`.
- A textura do DRAGÃO de veneno NÃO é arquivo: é gerada em tempo de execução pelo cliente a partir de
  `iceandfire:textures/models/lightningdragon/<variante do raio>_<estágio>[_sleeping|_eyes].png`.

## 5. Textos

Cada área escreve suas chaves em `tools/lang/<area>.json` no formato `{"chave": ["English", "Português"]}`.
`python tools/lang.py` junta tudo em `assets/poisondragons/lang/en_us.json` e `pt_br.json`.
Chaves do Ice and Fire reaproveitadas (ex.: `dragon.armor_head`) não precisam ser repetidas.

## 6. Donos (cada agente edita SÓ o que é seu)

| Área | Arquivos |
|---|---|
| Fundação (coordenador) | `PoisonDragons`, `PDConfig`, `genetics/`, `network/`, `mixin/*.java` comuns, `effect/`, `registry/PD{Effects,Particles,DamageTypes,CreativeTab}`, `src/main/resources/*.json` e `META-INF`, `tools/lang.py`, `src/gametest/` |
| Entidades e mundo | `entity/**`, `world/**`, `registry/PDEntities`, `registry/PDFeatures`, `data/poisondragons/{loot_tables/entities,loot_tables/chests,worldgen,forge,damage_type,tags/entity_types}/**`, `data/minecraft/tags/damage_type/**`, `tools/lang/entity.json` |
| Cliente e texturas procedurais | `client/**`, `mixin/client/**`, `assets/poisondragons/particles/**`, `tools/lang/client.json` |
| Itens, blocos e forja | `item/**`, `block/**`, `forge/**`, `registry/PD{Items,Blocks,BlockEntities,Menus}`, `data/poisondragons/{recipes,loot_tables/blocks,tags/items,tags/blocks}/**`, `data/minecraft/tags/**` (exceto damage_type), `data/forge/tags/**`, `tools/lang/items.json` |
| Assets | `tools/*.py` (menos `pngio.py`/`lang.py`), `assets/poisondragons/{textures,models,blockstates}/**` |

## Colorações transcendidas e a mania de dormir aninhado (23/12/2026)

- `transcend/AscendedLook` = forma + coloração (0..3). `DragonGenome.ascendedVariant` guarda a variante de antes (`shownVariant` no
  instante da transcendência; −1 em quem transcendeu antes disso, e aí vale `nearestVariant`). Só a coloração 0 está escrita em
  texturas e tabelas; as outras saem de `AscendedLook.map`, que leva cada cor pelos pares de `ANCHORS`. Usam-na `AscendedPainter`
  (pele), `RecoloredTexture` (folha das peças e textura do tiro, feitas ao carregar), a tabela de `BacteriaParticles` e as telas. Cor
  nova numa forma não precisa de quatro versões; só confira na vitrine (`cores_`) se ela cai perto do par certo.
- O tiro sincroniza `AscendedLook.index()`; a tinta das partículas é `look.tint(t)` (30 unidades por coloração).
- `Quirk.CUDDLER` só entra na vaga livre da segunda mania e é sorteado por último: as manias de dragões antigos não mudam. Toda mania
  nova deve seguir essa regra.
- `AffectionBrain.cuddle` decide a cada segundo, à noite; o gesto `SNUGGLE` dura até amanhecer e segura o sono do Ice and Fire
  no servidor (`keepsAwake`); no cliente, `isSleeping` devolve verdadeiro para o corpo deitar, e `GesturePose` fecha o anel sempre para
  a direita (o corpo de raio dorme de peito erguido e tem conta própria). `SCRUFF` pega e passa para `QuirkBrain.carry`, que cria um `Haul`: o dono vira passageiro, mas
  `getControllingPassenger` devolve null (`DragonBond.hauling`, nos dois lados; o pacote do gesto `HAUL` vai antes de montar),
  `updatePreyInMouth` só o posiciona e `FlightMoveHelper` fica parado enquanto o `Haul` dirige o voo. No cliente,
  `LayerDragonRiderMixin` o desenha pendurado e `HumanoidModelMixin` encolhe braços e pernas.

## Manias, adoção e equipamento (22/12/2026)

- `bond/Quirk` sai do genoma (`Quirk.of`: temperamentos + espécie + semente) e fica em `Personality.quirks`. `bond/QuirkBrain` pensa a cada
  40 ticks, só no servidor; `AffectionGoal` segura MOVE/LOOK enquanto ele ou o `AffectionBrain` estão ocupados, e o carinho tem
  prioridade. O cochilo só mexe em `isTimeToWake` (mixin): quem deita e acorda o dragão é o Ice and Fire.
- `bond/DragonAdoption` + `ItemAdoptionPapers`: a assinatura fica no NBT `Adoption` do papel; as regras (`refusal`) rodam nas duas pontas.
- `client/gear/`: `GearLook` (visual por nome de registro), `SwordEffects`/`SwordSlash` (rastro), `GearSheen`/`GearRenderTypes` (brilhos),
  `TrimmedIcons`/`TrimUv` (acabamentos). No rastro, **cada face tem uma cor só**: o Complementary pinta o triângulo com a cor de um vértice.
- `client/gear/SwordAura` + `tools/auras.py`: folhas de 16 quadros de 40x40 (a espada de 32x32 com 4 px de sobra), desenhadas no
  `ItemRenderer.render` logo depois do item. Os tipos têm lugar próprio no fim de `RenderBuffers`, senão o item apaga a aura.
- **Shaders:** `DragonSkinner` faz a pose na placa (transform feedback) e guarda posição, normal, tangente e reflexo; cada camada é um
  `Layer`, um `RenderType` na mesma vez do original no lote do Iris, e o desenho acontece dentro de `VertexBuffer.draw`
  (`VertexBufferMixin`), com o programa do pacote ligado. As contas são as da `DragonMesh`: mudou numa, mude na outra e confira com
  `POISONDRAGONS_VITRINE=igual` (a mesma cena congelada pelos dois caminhos).
  `DragonSkinner.Bones` guarda as matrizes do dragão no quadro: a passada do sol e a da câmera usam as mesmas.
- `EntityVoidShade.riseFrom`: a sombra de um jogador leva o perfil dele (`LIKENESS`); `ShadeSkin` acha a skin e escurece uma cópia.
- Pack de verdade: `build -Pvitrine` e a vitrine numa cópia da instância (80 mods, 22/12/2026: nenhum erro do mod).

## Nome e bestiário (24/12/2026)

- O mod se chama **Venom Dragons** (comando `/venomdragons`, jar `venomdragons-*.jar`); o id interno segue `poisondragons`, porque itens,
  blocos, dragões e configs dos mundos existentes são guardados por ele.
- `BestiaryPagesMixin` acrescenta os capítulos de `registry/PDBestiary` ao enum `EnumBestiaryPages` do Ice and Fire. O livro guarda números de
  ordem: **capítulo novo só no fim da lista**, nenhum sai nem muda de lugar.
- `GuiBestiaryMixin` põe o número da página no pé da folha (o original soma a margem da janela duas vezes e o escreve sobre o texto).
- `tools/bestiario.py` pagina os textos de `tools/bestiario_textos.py` e reescreve o enum; ilustrações em `tools/bestiario_arte.py`.
  Confira com `POISONDRAGONS_VITRINE=bestiario_en_us` (ou `bestiario_pt_br`).

## Chance crescente e voz do bestiário (25/12/2026)

- `Transcendence.chanceAfter`: a chance inicial vezes 1,105 elevado a (falhas ÷ 10, inteiro), limitada a 1. O crescimento é **relativo**, sobre a chance
  que o dragão já tem: somar 10,5 pontos de porcentagem faria qualquer dragão transcender em segundos e anularia o 1 em 409.600.
- As falhas ficam no `ForgeData` do dragão (`PoisonDragonsTranscendTries`) e somem quando ele transcende. O cliente não as conhece: ao abrir a tela, manda
  `TranscendPacket` com `attempt = false`, e o servidor devolve a chance atual em `TranscendResultPacket`.
- **O bestiário é o caderno de um explorador antigo**, como no Ice and Fire: primeira pessoa, no passado, contando como descobriu cada coisa. Nada de títulos no
  meio da página, listas de atributos ou frases de manual; números aparecem como contas dele ("pelos meus registros, um em vinte"). O texto corre de uma folha
  para a outra; use `PAG` e `COL` só para não separar desenhos.
