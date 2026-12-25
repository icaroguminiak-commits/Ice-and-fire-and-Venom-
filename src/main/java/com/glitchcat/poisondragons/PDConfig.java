package com.glitchcat.poisondragons;

import net.minecraftforge.common.ForgeConfigSpec;

/** Configuração comum (config/poisondragons-common.toml). */
public final class PDConfig {
    public static final ForgeConfigSpec SPEC;

    // Dragão de veneno
    public static final ForgeConfigSpec.DoubleValue BREATH_DAMAGE;
    public static final ForgeConfigSpec.IntValue VENOM_DURATION_PER_STAGE;
    public static final ForgeConfigSpec.BooleanValue BREATH_BLIGHTS_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue BREATH_LEAVES_CLOUDS;
    public static final ForgeConfigSpec.IntValue EGG_INCUBATION_TICKS;

    // Dragão de sculk
    public static final ForgeConfigSpec.DoubleValue SONIC_BREATH_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue SONIC_BOOM_DAMAGE;
    public static final ForgeConfigSpec.IntValue DARKNESS_DURATION_PER_STAGE;
    public static final ForgeConfigSpec.BooleanValue BREATH_SPREADS_SCULK;

    // Ninhos
    /** Os ninhos de superfície de um dragão. */
    public record Roost(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.IntValue chance) {
    }

    public static final Roost POISON_ROOST;
    public static final Roost SCULK_ROOST;
    public static final Roost WATER_ROOST;
    public static final Roost BACTERIA_ROOST;
    public static final Roost GHOST_ROOST;
    public static final Roost WIND_ROOST;
    public static final Roost END_ROOST;
    public static final ForgeConfigSpec.BooleanValue GENERATE_CAVES;
    public static final ForgeConfigSpec.IntValue CAVE_CHANCE;
    public static final ForgeConfigSpec.BooleanValue GENERATE_SCULK_CAVES;
    public static final ForgeConfigSpec.IntValue SCULK_CAVE_CHANCE;

    // Genética
    public static final ForgeConfigSpec.DoubleValue MUTATION_CHANCE;
    public static final ForgeConfigSpec.BooleanValue NATIVE_DRAGON_GENETICS;
    public static final ForgeConfigSpec.DoubleValue WILD_CARRIER_CHANCE;
    public static final ForgeConfigSpec.DoubleValue WILD_POISON_PATTERN_CHANCE;
    public static final ForgeConfigSpec.DoubleValue MORPH_MUTATION_CHANCE;
    public static final ForgeConfigSpec.DoubleValue WILD_MORPH_CARRIER_CHANCE;
    public static final ForgeConfigSpec.DoubleValue WILD_RANK_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<java.util.List<? extends Number>> MUTATION_RARITY_WEIGHTS;
    public static final ForgeConfigSpec.BooleanValue MORPHOLOGY_AFFECTS_STATS;
    public static final ForgeConfigSpec.BooleanValue LUMINOUS_DYNAMIC_LIGHT;

    // Dragão de água
    public static final ForgeConfigSpec.DoubleValue WATER_BREATH_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue GENERATE_WATER_CAVES;
    public static final ForgeConfigSpec.IntValue WATER_CAVE_CHANCE;
    public static final ForgeConfigSpec.BooleanValue WATER_BREATH_QUENCHES_LAVA;
    public static final ForgeConfigSpec.DoubleValue WATER_BREATH_PUSH;

    // Ciclo de elementos
    public static final ForgeConfigSpec.DoubleValue ELEMENT_ADVANTAGE;
    public static final ForgeConfigSpec.BooleanValue ELEMENT_WEAPONS;

    // Dragão de bactéria
    public static final ForgeConfigSpec.DoubleValue BACTERIA_BREATH_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue INFECTION_SPREADS;
    public static final ForgeConfigSpec.BooleanValue BACTERIA_BREATH_CORRUPTS;
    public static final ForgeConfigSpec.BooleanValue GENERATE_BACTERIA_CAVES;
    public static final ForgeConfigSpec.IntValue BACTERIA_CAVE_CHANCE;

    // Dragão fantasma
    public static final ForgeConfigSpec.DoubleValue GHOST_BREATH_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue GHOST_CHARGE_BREAKS;
    public static final ForgeConfigSpec.BooleanValue INFECTION_NAUSEA;
    public static final ForgeConfigSpec.BooleanValue GENERATE_GHOST_CAVES;
    public static final ForgeConfigSpec.IntValue GHOST_CAVE_CHANCE;

    public static final ForgeConfigSpec.IntValue TRANSCEND_CHANCE;
    public static final ForgeConfigSpec.DoubleValue TRANSCEND_GROWTH_PERCENT;
    public static final ForgeConfigSpec.IntValue TRANSCEND_GROWTH_EVERY;
    public static final ForgeConfigSpec.IntValue TRANSCEND_DAYS;
    public static final ForgeConfigSpec.IntValue STAGE_SEVEN_DAYS;
    public static final ForgeConfigSpec.IntValue TRANSCEND_COOLDOWN;
    public static final ForgeConfigSpec.DoubleValue STAGE_SEVEN_BONUS;
    public static final ForgeConfigSpec.BooleanValue STAGE_SEVEN_FEAR;
    public static final ForgeConfigSpec.DoubleValue ASCENDED_BREATH_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue ASCENDED_BREATH_CHANGES_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue ALLOY_NEEDS_TRANSCENDED_BREATH;
    public static final ForgeConfigSpec.IntValue VOID_SHADES;

    public static final ForgeConfigSpec.DoubleValue FRIENDSHIP_RATE;
    public static final ForgeConfigSpec.BooleanValue FRIENDSHIP_PERKS;
    public static final ForgeConfigSpec.BooleanValue AFFECTION_GESTURES;
    public static final ForgeConfigSpec.BooleanValue AFFECTION_GIFTS;
    public static final ForgeConfigSpec.BooleanValue DRAGON_QUIRKS;
    public static final ForgeConfigSpec.BooleanValue DRAGON_NESTS;
    public static final ForgeConfigSpec.BooleanValue DRAGON_CARRIES_OWNER;
    public static final ForgeConfigSpec.IntValue ADOPTION_MAX_FRIENDSHIP;

    // Dragão de vento
    public static final ForgeConfigSpec.DoubleValue WIND_BREATH_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue WIND_BREATH_PUSH;
    public static final ForgeConfigSpec.BooleanValue GENERATE_WIND_CAVES;
    public static final ForgeConfigSpec.IntValue WIND_CAVE_CHANCE;

    // Dragão de end
    public static final ForgeConfigSpec.IntValue AMULET_RANGE;
    public static final ForgeConfigSpec.IntValue AMULET_GLOW_RANGE;
    public static final ForgeConfigSpec.IntValue GREATER_AMULET_RANGE;
    public static final ForgeConfigSpec.BooleanValue GREATER_AMULET_SCOUTS;
    public static final ForgeConfigSpec.DoubleValue END_BREATH_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue END_BREATH_CLOUDS;
    public static final ForgeConfigSpec.BooleanValue GENERATE_END_CAVES;
    public static final ForgeConfigSpec.IntValue END_CAVE_CHANCE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("friendship");
        FRIENDSHIP_RATE = b.comment("Velocidade com que a amizade dos dragões domesticados cresce (2 = o dobro). O que se perde não muda.")
                .defineInRange("friendshipRate", 1.0D, 0.0D, 100.0D);
        FRIENDSHIP_PERKS = b.comment("Com a amizade em 100%, o dragão e o dono perto dele ganham o bônus pequeno da espécie.")
                .define("friendshipPerks", true);
        AFFECTION_GESTURES = b.comment("Dragões domesticados procuram o dono para demonstrar carinho (esfregar a cabeça, lamber, brincar, montar guarda...).")
                .define("affectionGestures", true);
        AFFECTION_GIFTS = b.comment("Entre os carinhos, trazer presentes de vez em quando.")
                .define("affectionGifts", true);
        DRAGON_QUIRKS = b.comment("Manias dos dragões domesticados: esperar o dono, cochilar, ter um companheiro, defender território, fugir de estranhos...")
                .define("dragonQuirks", true);
        DRAGON_NESTS = b.comment("Dragões caseiros fazem um ninho de verdade (troca o chão natural por blocos de ninho) a até 125 blocos da cama do dono.")
                .define("dragonNests", true);
        DRAGON_CARRIES_OWNER = b.comment("À noite, dragões crescidos com a mania de dormir aninhados pegam o dono pela gola e o levam ao ninho (agachar recusa ou solta).")
                .define("dragonCarriesOwner", true);
        ADOPTION_MAX_FRIENDSHIP = b.comment("Com amizade acima disto, o dragão não aceita ser dado a outro jogador (0 desliga a adoção, 100 aceita sempre).")
                .defineInRange("adoptionMaxFriendship", 60, 0, 100);
        b.pop();

        b.push("poison_dragon");
        BREATH_DAMAGE = b.comment("Dano base do sopro venenoso por acerto (multiplicado pelo estágio do dragão).")
                .defineInRange("breathDamage", 2.0D, 0.0D, 100.0D);
        VENOM_DURATION_PER_STAGE = b.comment("Duração (ticks) da Peçonha Dracônica aplicada pelo sopro, por estágio.")
                .defineInRange("venomDurationPerStage", 60, 0, 2000);
        BREATH_BLIGHTS_BLOCKS = b.comment("Se o sopro contamina blocos (terra, grama, pedra) e mata plantas. Respeita mobGriefing.")
                .define("breathBlightsBlocks", true);
        BREATH_LEAVES_CLOUDS = b.comment("Se o sopro e as cargas deixam nuvens de veneno persistentes no impacto.")
                .define("breathLeavesClouds", true);
        EGG_INCUBATION_TICKS = b.comment("Ticks de incubação para um ovo dos dragões do mod chocar (veneno: sobre lama/musgo ou em nuvem de veneno; sculk: sobre sculk, no escuro).")
                .defineInRange("eggIncubationTicks", 7200, 20, 1000000);
        b.pop();

        b.push("sculk_dragon");
        SONIC_BREATH_DAMAGE = b.comment("Dano base do sopro sônico por acerto (multiplicado pelo estágio). Ignora armadura.")
                .defineInRange("sonicBreathDamage", 1.0D, 0.0D, 100.0D);
        SONIC_BOOM_DAMAGE = b.comment("Dano base da explosão sônica (multiplicado pelo estágio). Ignora armadura e atravessa paredes.")
                .defineInRange("sonicBoomDamage", 3.0D, 0.0D, 100.0D);
        DARKNESS_DURATION_PER_STAGE = b.comment("Duração (ticks) da Escuridão aplicada pelo sopro, por estágio.")
                .defineInRange("darknessDurationPerStage", 40, 0, 2000);
        BREATH_SPREADS_SCULK = b.comment("Se o sopro sônico espalha sculk pelos blocos. Respeita mobGriefing.")
                .define("breathSpreadsSculk", true);
        b.pop();

        b.push("water_dragon");
        WATER_BREATH_DAMAGE = b.comment("Dano base do sopro por acerto (multiplicado pelo estágio do dragão).")
                .defineInRange("waterBreathDamage", 2.2D, 0.0D, 100.0D);
        GENERATE_WATER_CAVES = b.comment("Gerar cavernas de dragão de água.")
                .define("generateWaterCaves", true);
        WATER_CAVE_CHANCE = b.comment("1 em N chunks candidatos ganha uma caverna (maior = mais raro).")
                .defineInRange("waterCaveChance", 260, 1, 100000);
        WATER_BREATH_QUENCHES_LAVA = b.comment("Se o jato endurece lava (fonte vira obsidiana, corrente vira pedregulho). Respeita mobGriefing",
                        "e a configuração de griefing dos dragões. Apagar fogo vale sempre.")
                .define("waterBreathQuenchesLava", true);
        WATER_BREATH_PUSH = b.comment("Força com que o jato pressurizado empurra quem é atingido (1 = normal, 0 desliga).")
                .defineInRange("waterBreathPush", 1.0D, 0.0D, 5.0D);
        b.pop();

        b.push("elements");
        ELEMENT_ADVANTAGE = b.comment("Sopro de dragão em dragão: multiplica o dano quando o elemento do sopro vence o do alvo e divide quando",
                        "o alvo vence o sopro (fogo > gelo, veneno, sculk; gelo > fogo, água, bactéria, vento; raio > fogo, gelo, água, fantasma;",
                        "veneno > raio, sculk, bactéria; sculk > raio, gelo, fantasma; água > fogo, veneno, vento; bactéria > água, sculk, vento;",
                        "fantasma > veneno, bactéria; vento > raio, veneno, fantasma). 1 desliga.")
                .defineInRange("elementAdvantage", 1.5D, 1.0D, 4.0D);
        ELEMENT_WEAPONS = b.comment("Espadas de osso de dragão dão o dano a mais contra os dragões que o elemento delas vence",
                        "(+8; a de raio, +4), também nos dragões deste mod.")
                .define("elementWeapons", true);
        b.pop();

        b.push("bacteria_dragon");
        BACTERIA_BREATH_DAMAGE = b.comment("Dano base do sopro por acerto (multiplicado pelo estágio do dragão).")
                .defineInRange("bacteriaBreathDamage", 2.2D, 0.0D, 100.0D);
        INFECTION_SPREADS = b.comment("A Infecção passa de uma criatura infectada para outra a até 2,5 blocos (a cada 2 segundos).")
                .define("infectionSpreads", true);
        INFECTION_NAUSEA = b.comment("Jogadores infectados também enjoam (a tela ondula, como no Enjoo do jogo).")
                .define("infectionNausea", true);
        BACTERIA_BREATH_CORRUPTS = b.comment("O jato de corrupção transforma grama e terra em micélio e apodrece folhas e plantas onde bate",
                        "(respeita mobGriefing e a proteção de blocos do Ice and Fire).")
                .define("bacteriaBreathCorrupts", true);
        GENERATE_BACTERIA_CAVES = b.comment("Gerar cavernas de dragão de bactéria.")
                .define("generateBacteriaCaves", true);
        BACTERIA_CAVE_CHANCE = b.comment("1 em N chunks candidatos ganha uma caverna (maior = mais raro).")
                .defineInRange("bacteriaCaveChance", 300, 1, 100000);
        b.pop();

        b.push("ghost_dragon");
        GHOST_BREATH_DAMAGE = b.comment("Dano base do sopro por acerto (multiplicado pelo estágio do dragão).")
                .defineInRange("ghostBreathDamage", 2.2D, 0.0D, 100.0D);
        GHOST_CHARGE_BREAKS = b.comment("O tiro carregado do dragão fantasma abre uma cratera onde explode",
                        "(respeita mobGriefing e a proteção de blocos do Ice and Fire).")
                .define("ghostChargeBreaksBlocks", true);
        GENERATE_GHOST_CAVES = b.comment("Gerar cavernas de dragão fantasma.")
                .define("generateGhostCaves", true);
        GHOST_CAVE_CHANCE = b.comment("1 em N chunks candidatos ganha uma caverna (maior = mais raro).")
                .defineInRange("ghostCaveChance", 300, 1, 100000);
        b.pop();

        b.push("transcendence");
        TRANSCEND_CHANCE = b.comment("Transcender: cada tentativa de um dragão comum dá certo 1 vez em N (padrão 409600; no padrão, Alfa 309600, Tau 300300, Gama 200300 e Ômega 100055, que acompanham este valor). 1 = sempre dá certo.")
                .defineInRange("transcendChance", 409600, 1, Integer.MAX_VALUE);
        TRANSCEND_GROWTH_PERCENT = b.comment("Quanto a chance de um dragão cresce, em % sobre a que ele já tem, a cada transcendGrowthEvery falhas dele (0 desliga).")
                .defineInRange("transcendGrowthPercent", 10.5D, 0.0D, 1000.0D);
        TRANSCEND_GROWTH_EVERY = b.comment("De quantas em quantas falhas a chance cresce.")
                .defineInRange("transcendGrowthEvery", 10, 1, 1000000);
        TRANSCEND_DAYS = b.comment("Idade mínima, em dias, para um dragão de estágio 5 tentar transcender (e chegar ao estágio 6).")
                .defineInRange("transcendDays", 700, 0, 1000000);
        STAGE_SEVEN_DAYS = b.comment("Idade, em dias, em que um dragão transcendido chega ao estágio 7.")
                .defineInRange("stageSevenDays", 1000, 0, 1000000);
        TRANSCEND_COOLDOWN = b.comment("Descanso entre duas tentativas do mesmo dragão, em ticks (20 = 1 segundo).")
                .defineInRange("transcendCooldownTicks", 20, 0, 1728000);
        STAGE_SEVEN_BONUS = b.comment("Quanto todos os atributos e o sopro crescem no estágio 7 (0.75 = +75%).")
                .defineInRange("stageSevenBonus", 0.75D, 0.0D, 10.0D);
        STAGE_SEVEN_FEAR = b.comment("Dragões até o estágio 5 têm medo dos de estágio 7 (menos os do mesmo dono).")
                .define("stageSevenFear", true);
        ASCENDED_BREATH_DAMAGE = b.comment("Dano base do sopro das formas transcendidas por acerto (multiplicado por 5, como no estágio 5).")
                .defineInRange("ascendedBreathDamage", 3.2D, 0.0D, 100.0D);
        ASCENDED_BREATH_CHANGES_BLOCKS = b.comment("Se o sopro das formas transcendidas muda ou quebra blocos",
                        "(respeita mobGriefing e a proteção de blocos do Ice and Fire).")
                .define("ascendedBreathChangesBlocks", true);
        ALLOY_NEEDS_TRANSCENDED_BREATH = b.comment("Se a Liga da Transcendência só sai da forja com um dragão transcendido da forma soprando nela",
                        "(falso: qualquer dragão do elemento serve).")
                .define("alloyNeedsTranscendedBreath", true);
        VOID_SHADES = b.comment("Quantas sombras um Dragão do Vazio pode ter ao mesmo tempo (0 desliga).")
                .defineInRange("voidShades", 5, 0, 20);
        b.pop();

        b.push("wind_dragon");
        WIND_BREATH_PUSH = b.comment("Força com que o vórtice do dragão dos ventos puxa, gira e carrega (0 desliga).")
                .defineInRange("windBreathPush", 1.0D, 0.0D, 5.0D);
        WIND_BREATH_DAMAGE = b.comment("Dano base do sopro por acerto (multiplicado pelo estágio do dragão).")
                .defineInRange("windBreathDamage", 2.0D, 0.0D, 100.0D);
        GENERATE_WIND_CAVES = b.comment("Gerar cavernas de dragão de vento.")
                .define("generateWindCaves", true);
        WIND_CAVE_CHANCE = b.comment("1 em N chunks candidatos ganha uma caverna (maior = mais raro).")
                .defineInRange("windCaveChance", 300, 1, 100000);
        b.pop();

        b.push("nest_amulet");
        AMULET_RANGE = b.comment("Até quantos blocos o Amuleto Farejador sente um dragão selvagem de estágio 5.")
                .defineInRange("amuletRange", 256, 16, 2048);
        AMULET_GLOW_RANGE = b.comment("A esta distância (blocos) o amuleto contorna o dragão por 5 segundos (0 desliga).")
                .defineInRange("amuletGlowRange", 40, 0, 128);
        GREATER_AMULET_RANGE = b.comment("Até quantos blocos o Amuleto Farejador Maior procura dragões selvagens de estágio 4 e 5.")
                .defineInRange("greaterAmuletRange", 750, 16, 2048);
        GREATER_AMULET_SCOUTS = b.comment("O Amuleto Farejador Maior também acha cavernas em terreno que ninguém visitou: ele calcula onde podem estar e gera,",
                        "uma por vez, só o lugar da mais próxima. Falso: só sente dragões de lugares já visitados.")
                .define("greaterAmuletScouts", true);
        b.pop();

        b.push("end_dragon");
        END_BREATH_DAMAGE = b.comment("Dano base do sopro por acerto (multiplicado pelo estágio do dragão).")
                .defineInRange("endBreathDamage", 1.5D, 0.0D, 100.0D);
        END_BREATH_CLOUDS = b.comment("Se o sopro e a bola do dragão do End deixam no chão as nuvens do Ender Dragon.")
                .define("endBreathClouds", true);
        GENERATE_END_CAVES = b.comment("Gerar cavernas de dragão do End perto de estruturas abandonadas do mundo normal.")
                .define("generateEndCaves", true);
        END_CAVE_CHANCE = b.comment("1 em N estruturas abandonadas tem uma caverna de dragão do End por perto (maior = mais raro).",
                        "Quais estruturas contam: a tag de estruturas #poisondragons:abandoned, e as vilas abandonadas.")
                .defineInRange("endCaveChance", 3, 1, 100000);
        b.pop();

        b.push("nests");
        String oneIn = "1 em N chunks candidatos ganha um ninho de superfície (maior = mais raro).";
        POISON_ROOST = new Roost(b.comment("Gerar ninhos de superfície do dragão de veneno, com um dragão de estágio 3 (pântanos, selvas, manguezais).")
                .define("generateRoosts", true), b.comment(oneIn).defineInRange("roostChance", 360, 1, 100000));
        SCULK_ROOST = new Roost(b.comment("O mesmo para o dragão de sculk, na superfície acima da Deep Dark.")
                .define("generateSculkRoosts", true), b.comment(oneIn).defineInRange("sculkRoostChance", 120, 1, 100000));
        WATER_ROOST = new Roost(b.comment("O mesmo para o dragão de água: ilhotas no mar, e praias.")
                .define("generateWaterRoosts", true), b.comment(oneIn).defineInRange("waterRoostChance", 360, 1, 100000));
        BACTERIA_ROOST = new Roost(b.comment("O mesmo para o dragão de bactéria.")
                .define("generateBacteriaRoosts", true), b.comment(oneIn).defineInRange("bacteriaRoostChance", 360, 1, 100000));
        GHOST_ROOST = new Roost(b.comment("O mesmo para o dragão fantasma.")
                .define("generateGhostRoosts", true), b.comment(oneIn).defineInRange("ghostRoostChance", 360, 1, 100000));
        WIND_ROOST = new Roost(b.comment("O mesmo para o dragão dos ventos.")
                .define("generateWindRoosts", true), b.comment(oneIn).defineInRange("windRoostChance", 360, 1, 100000));
        END_ROOST = new Roost(b.comment("O mesmo para o dragão do End, ao lado de estruturas abandonadas.")
                .define("generateEndRoosts", true), b.comment("1 em N estruturas abandonadas tem um ninho de superfície por perto (maior = mais raro).")
                .defineInRange("endRoostChance", 4, 1, 100000));
        GENERATE_CAVES = b.comment("Gerar cavernas de dragão de veneno no subsolo dos mesmos biomas.")
                .define("generateCaves", true);
        CAVE_CHANCE = b.comment("1 em N chunks candidatos ganha uma caverna (maior = mais raro).")
                .defineInRange("caveChance", 260, 1, 100000);
        GENERATE_SCULK_CAVES = b.comment("Gerar cavernas de dragão de sculk na Deep Dark (nunca dentro de uma Cidade Ancestral).")
                .define("generateSculkCaves", true);
        SCULK_CAVE_CHANCE = b.comment("1 em N chunks candidatos da Deep Dark ganha uma caverna (maior = mais raro).")
                .defineInRange("sculkCaveChance", 50, 1, 100000);
        b.pop();

        b.push("genetics");
        MUTATION_CHANCE = b.comment("Chance (0..1) de cada gene sofrer mutação ao cruzar dois dragões.")
                .defineInRange("mutationChance", 0.06D, 0.0D, 1.0D);
        NATIVE_DRAGON_GENETICS = b.comment("Aplicar a genética também aos dragões de fogo, gelo e raio do Ice and Fire.",
                        "Os selvagens continuam com a textura original; só filhotes de cruzamento mostram as cores procedurais.")
                .define("nativeDragonGenetics", true);
        WILD_CARRIER_CHANCE = b.comment("Chance de um dragão selvagem carregar um alelo recessivo escondido (padrão raro, albino, melânico, brilho).")
                .defineInRange("wildCarrierChance", 0.3D, 0.0D, 1.0D);
        WILD_POISON_PATTERN_CHANCE = b.comment("Chance de um dragão de veneno ou de sculk selvagem já nascer com manchas ou desenhos visíveis.")
                .defineInRange("wildPoisonPatternChance", 0.25D, 0.0D, 1.0D);
        MORPH_MUTATION_CHANCE = b.comment("Chance (0..1) de cada gene de forma do corpo (asas, chifres, olhos, patas, caudas, cabeças,",
                        "pelagem/plumagem, cromado, luminoso, temperamento) sofrer mutação ao cruzar dois dragões.")
                .defineInRange("morphMutationChance", 0.05D, 0.0D, 1.0D);
        WILD_MORPH_CARRIER_CHANCE = b.comment("Chance de um dragão selvagem carregar um alelo escondido de forma do corpo (uma asa, olho, pata,",
                        "cauda ou cabeça a mais, chifre diferente, pelagem, plumagem, cromado). Só aparece cruzando portadores.")
                .defineInRange("wildMorphCarrierChance", 0.2D, 0.0D, 1.0D);
        WILD_RANK_CHANCE = b.comment("Chance de um dragão selvagem nascer com uma categoria genética (60% Alfa, 25% Tau, 11% Gama, 4% Ômega).")
                .defineInRange("wildRankChance", 0.06D, 0.0D, 1.0D);
        MUTATION_RARITY_WEIGHTS = b.comment("Peso de cada raridade de mutação no sorteio: Comum, Incomum, Raro, Épico, Lendário.",
                        "Vale para os alelos escondidos dos selvagens e para o alelo novo de uma mutação no cruzamento.",
                        "Nos genes de liga/desliga (cromado, prognatismo...), a chance de mudar é a do Comum vezes peso/peso do Comum.")
                .defineList("mutationRarityWeights", com.glitchcat.poisondragons.genetics.MutationRarity.DEFAULT_WEIGHTS,
                        o -> o instanceof Number n && n.doubleValue() >= 0D);
        MORPHOLOGY_AFFECTS_STATS = b.comment("Se as mutações mudam o dragão: patas mudam a velocidade no chão, asas a de voo, cabeças e",
                        "temperamentos o dano da mordida, cromado e pelagem a armadura, pelagem protege do congelamento.")
                .define("morphologyAffectsStats", true);
        LUMINOUS_DYNAMIC_LIGHT = b.comment("Se dragões luminosos iluminam os blocos em volta (precisa do mod Dynamic Lights, 'dynamiclights').")
                .define("luminousDynamicLight", true);
        b.pop();

        SPEC = b.build();
    }

    private PDConfig() {
    }
}
