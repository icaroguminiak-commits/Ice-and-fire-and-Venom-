package com.glitchcat.poisondragons.genetics;

import com.glitchcat.poisondragons.bond.Personality;
import com.glitchcat.poisondragons.transcend.Ascension;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * Genoma diploide de um dragão: cada gene tem dois alelos, um herdado da mãe ({@code [0]}) e outro do pai ({@code [1]}).
 * <ul>
 *     <li>Cores (dorso, ventre, desenho, olhos, chifres, degradê): codominantes — o filhote mostra a mistura perceptual
 *     (Oklab) dos dois alelos, o que produz o degradê entre as cores dos pais.</li>
 *     <li>Desenho ({@link PatternType}) e chifres ({@link HornShape}): aparece o alelo de maior dominância.</li>
 *     <li>Revestimento ({@link Covering}): escamas dominam; pelagem, plumagem e sculk são recessivos.</li>
 *     <li>Partes do corpo ({@link CountGene}: asas, olhos, patas, caudas, bifurcações, cabeças): cada número mutante é
 *     dominante ou recessivo; dois mutantes da mesma força fazem a média.</li>
 *     <li>Densidade, tamanho, contraste, contra-sombreamento, tamanho dos chifres e das asas extras, força do degradê:
 *     quantitativos (média dos alelos).</li>
 *     <li>Ossos ({@link BoneMaterial}): osso comum domina; dois alelos mutantes cristalizam, misturando os dois materiais.</li>
 *     <li>Genes de liga/desliga ({@link Trait}): albino, melânico, brilho, cromado, heterocromia e olhos fluorescentes são
 *     recessivos; prognatismo é dominante; luminoso tem dominância incompleta (um alelo = brilho fraco, dois = forte).</li>
 *     <li>Toda mutação tem uma {@link MutationRarity raridade} (Comum a Lendário), que pesa no sorteio dos portadores
 *     selvagens e das mutações do cruzamento.</li>
 *     <li>Temperamento ({@link Temperament}): um por cabeça (ver a classe).</li>
 * </ul>
 * Mutações acontecem no cruzamento ({@link #cross}). O genoma é salvo em NBT no dragão, no ovo (entidade) e no item do
 * ovo; ver {@code DragonGenetics} e {@code GeneticsHooks}. Filhotes guardam também os genes dos pais
 * ({@link #motherGenes}/{@link #fatherGenes}), para o Verificador de DNA calcular as chances de cada característica.
 */
public final class DragonGenome {
    public static final String NBT_VERSION = "V";
    public static final int VERSION = 2;
    /** Parte da chance de mutação que vale para os genes de liga/desliga (vezes o fator da raridade). */
    private static final double TRAIT_CHANCE = 0.6;

    /** Nome do DragonType do Ice and Fire ("fire", "ice", "lightning", "poison" ou "sculk"). */
    public String dragonType = "fire";

    public final int[] primary = new int[2];
    public final int[] secondary = new int[2];
    public final int[] patternColor = new int[2];
    public final int[] eye = new int[2];
    public final int[] horn = new int[2];
    /** Cor para onde o corpo "desbota" em direção à cauda e às pontas das asas. */
    public final int[] gradient = new int[2];
    public final float[] gradientStrength = {0.1f, 0.1f};
    public final PatternType[] pattern = {PatternType.SOLID, PatternType.SOLID};
    public final float[] density = {0.5f, 0.5f};
    public final float[] scale = {0.5f, 0.5f};
    public final float[] contrast = {0.7f, 0.7f};
    public final float[] countershade = {0.6f, 0.6f};
    public final boolean[] albino = new boolean[2];
    public final boolean[] melanistic = new boolean[2];
    public final boolean[] glow = new boolean[2];

    // ---- morfologia (mutações)
    public final boolean[] chrome = new boolean[2];
    public final boolean[] luminous = new boolean[2];
    public final Covering[] covering = {Covering.SCALES, Covering.SCALES};
    public final HornShape[] hornShape = {HornShape.CLASSIC, HornShape.CLASSIC};
    public final float[] hornSize = {0.5f, 0.5f};
    public final int[] wings = {1, 1};
    /** Tamanho do segundo e do terceiro par de asas (0..1 → 55%..105% do par principal). */
    public final float[] wingSizeB = {0.6f, 0.6f};
    public final float[] wingSizeC = {0.5f, 0.5f};
    public final int[] eyes = {2, 2};
    public final int[] legs = {2, 2};
    public final int[] tails = {1, 1};
    /** Bifurcações da cauda (0..3), iguais em todas as caudas. */
    public final int[] forks = {0, 0};
    /** Olhos de cores diferentes: o esquerdo com a cor herdada da mãe, o direito com a do pai. */
    public final boolean[] heterochromia = new boolean[2];
    /** Olhos que brilham inteiros, em cor de neon. */
    public final boolean[] fluorescentEyes = new boolean[2];
    /** Mandíbula projetada para a frente. */
    public final boolean[] prognathism = new boolean[2];
    /** De que são feitos chifres, espinhos, presas e garras. */
    public final BoneMaterial[] bones = {BoneMaterial.BONE, BoneMaterial.BONE};
    /** Ossos cristalizados que brilham no escuro. */
    public final boolean[] glowingBones = new boolean[2];
    /** Ossos cristalizados com brilho de metal, qualquer que seja o material. */
    public final boolean[] metallicBones = new boolean[2];
    /** Asas de Titã: muito maiores e mais fortes. */
    public final boolean[] titanWings = new boolean[2];
    /** Categoria genética (Alfa a Ômega): aparece o alelo mais baixo. */
    public final DragonRank[] rank = {DragonRank.NONE, DragonRank.NONE};
    public final int[] heads = {1, 1};
    public final Temperament[] temperament = {Temperament.CALM, Temperament.CALM};

    /** Semente do ruído do desenho e da geometria procedural (chifres, tufos). */
    public long seed;
    /** 0 = selvagem; filhotes = max(pais) + 1. */
    public int generation;
    /** Se o dragão usa a textura procedural (sempre para veneno; para os nativos, só filhotes de cruzamento). */
    public boolean expressed;
    /** Hora do mundo em que transcendeu (ver {@code Transcendence}); 0 = não. É do indivíduo: não passa aos filhotes. */
    public long ascendedAt;
    /** A coloração (0..3) que a forma transcendida tomou da variante de antes; -1 = a mais próxima das cores do dragão. */
    public int ascendedVariant = -1;
    /** Nomes dos pais para a tela de linhagem ("" = selvagem/desconhecido). */
    public String motherName = "";
    public String fatherName = "";
    /** Genes dos pais (sem os avós), ou null para selvagens. */
    @Nullable
    public CompoundTag motherGenes;
    @Nullable
    public CompoundTag fatherGenes;

    private transient DragonPhenotype phenotypeCache;
    private transient DragonMorphology morphologyCache;
    private transient Personality personalityCache;
    /**
     * Estado do renderizador deste genoma (texturas prontas, geometria montada), guardado aqui para o cliente não refazer
     * chaves e buscas a cada quadro. Código comum não lê nem escreve: some quando o genoma muda.
     */
    @Nullable
    public transient Object renderState;

    public DragonGenome copy() {
        DragonGenome g = new DragonGenome();
        g.load(this.save());
        return g;
    }

    // ------------------------------------------------------------------------------------------------ expressão

    public DragonPhenotype phenotype() {
        if (phenotypeCache == null) {
            phenotypeCache = computePhenotype();
        }
        return phenotypeCache;
    }

    /** Forma do corpo. Genomas não expressos (nativos selvagens) sempre mostram a forma selvagem. */
    public DragonMorphology morphology() {
        if (morphologyCache == null) {
            morphologyCache = expressed ? DragonMorphology.of(this) : DragonMorphology.wild(seed);
        }
        return morphologyCache;
    }

    /** O jeito de ser com o dono, dos genes de temperamento, da espécie e do indivíduo. */
    public Personality personality() {
        if (personalityCache == null) {
            personalityCache = Personality.of(this);
        }
        return personalityCache;
    }

    /** Chame depois de alterar campos diretamente. */
    public void invalidate() {
        phenotypeCache = null;
        morphologyCache = null;
        personalityCache = null;
        renderState = null;
    }

    /** A forma transcendida, ou null. */
    @Nullable
    public Ascension ascension() {
        return ascendedAt > 0L ? Ascension.ofType(dragonType) : null;
    }

    /** A coloração da forma transcendida; quem transcendeu antes de elas existirem recebe a mais próxima das cores que tem. */
    public int ascendedVariant() {
        return ascendedVariant >= 0 ? ascendedVariant : nearestVariant();
    }

    /** A variante da espécie com o dorso mais parecido com o deste dragão, sem contar albinismo nem melanismo. */
    public int nearestVariant() {
        return WildGenomes.nearestVariant(dragonType, ColorMath.mix(primary[0], primary[1], 0.5f));
    }

    /**
     * A variante que o dragão mostra: a que o Ice and Fire sorteou para ele, a não ser que o cruzamento ou as seringas o
     * tenham deixado bem mais perto da cor de outra.
     */
    public int shownVariant(int own) {
        int back = ColorMath.mix(primary[0], primary[1], 0.5f), near = nearestVariant();
        int v = Math.floorMod(own, 4);
        return ColorMath.distance(WildGenomes.variantColors(dragonType, v)[0], back)
                <= ColorMath.distance(WildGenomes.variantColors(dragonType, near)[0], back) + 0.06f ? v : near;
    }

    public PatternType expressedPattern() {
        PatternType a = pattern[0];
        PatternType b = pattern[1];
        return b.dominance > a.dominance ? b : a;
    }

    /** Formatos de chifre que aparecem: um, ou dois quando os alelos empatam em dominância (híbrido). */
    public HornShape[] expressedHorns() {
        HornShape a = hornShape[0];
        HornShape b = hornShape[1];
        if (a == b) {
            return new HornShape[]{a};
        }
        if (a.dominance == b.dominance) {
            return a.ordinal() < b.ordinal() ? new HornShape[]{a, b} : new HornShape[]{b, a};
        }
        return new HornShape[]{b.dominance > a.dominance ? b : a};
    }

    public Temperament expressedTemperament() {
        Temperament a = temperament[0];
        Temperament b = temperament[1];
        return b.dominance > a.dominance ? b : a;
    }

    public Covering expressedCovering() {
        return Covering.express(covering[0], covering[1]);
    }

    public int count(CountGene gene) {
        int[] a = gene.alleles(this);
        return gene.express(a[0], a[1]);
    }

    public boolean isAlbino() {
        return Trait.ALBINO.shows(this);
    }

    public boolean isMelanistic() {
        return Trait.MELANISTIC.shows(this);
    }

    public boolean isGlowing() {
        return Trait.GLOW.shows(this);
    }

    public boolean isChrome() {
        return Trait.CHROME.shows(this);
    }

    public boolean hasHeterochromia() {
        return Trait.HETEROCHROMIA.shows(this);
    }

    public boolean hasFluorescentEyes() {
        return Trait.FLUORESCENT_EYES.shows(this);
    }

    /** Dominante: um alelo basta. */
    public boolean isPrognathous() {
        return Trait.PROGNATHISM.shows(this);
    }

    /** Materiais dos ossos que aparecem: um, ou dois misturados. */
    public BoneMaterial[] expressedBones() {
        return BoneMaterial.express(bones[0], bones[1]);
    }

    public boolean hasCrystalBones() {
        return bones[0] != BoneMaterial.BONE && bones[1] != BoneMaterial.BONE;
    }

    public boolean hasGlowingBones() {
        return Trait.GLOWING_BONES.shows(this);
    }

    public boolean hasMetallicBones() {
        return Trait.METALLIC_BONES.shows(this);
    }

    /** O dragão dos ventos já nasce coberto de pelo, com penas nas asas: a pele de escamas dele sai como penugem. */
    private Covering coat(Covering shown) {
        return shown == Covering.SCALES && WildGenomes.WIND.equals(dragonType) ? Covering.DOWN : shown;
    }

    public boolean hasTitanWings() {
        return Trait.TITAN_WINGS.shows(this);
    }

    /** A categoria que aparece; vale também para os nativos com a textura original. */
    public DragonRank rank() {
        return DragonRank.express(rank[0], rank[1]);
    }

    /** 0 = não brilha, 1 = brilho fraco (um alelo), 2 = brilho forte (dois). */
    public int luminousLevel() {
        return (luminous[0] ? 1 : 0) + (luminous[1] ? 1 : 0);
    }

    /** Portador: tem um alelo recessivo que não aparece. */
    public boolean carriesHiddenPattern() {
        return pattern[0] != pattern[1];
    }

    public PatternType hiddenPattern() {
        PatternType shown = expressedPattern();
        return pattern[0] == shown ? pattern[1] : pattern[0];
    }

    private DragonPhenotype computePhenotype() {
        int p = ColorMath.mix(primary[0], primary[1], 0.5f);
        int s = ColorMath.mix(secondary[0], secondary[1], 0.5f);
        int pc = ColorMath.mix(patternColor[0], patternColor[1], 0.5f);
        int e = ColorMath.mix(eye[0], eye[1], 0.5f);
        int h = ColorMath.mix(horn[0], horn[1], 0.5f);
        int gr = ColorMath.mix(gradient[0], gradient[1], 0.5f);
        boolean alb = isAlbino();
        boolean mel = isMelanistic();
        boolean twoEyes = expressed && hasHeterochromia();
        boolean neon = expressed && hasFluorescentEyes();
        int right = e;
        if (twoEyes) {
            e = eye[0];
            right = eye[1];
        }
        if (alb) {
            p = ColorMath.mix(0xF4F1EA, p, 0.12f);
            s = ColorMath.mix(0xFFFDF8, s, 0.08f);
            pc = ColorMath.mix(0xE9DDD2, pc, 0.22f);
            gr = ColorMath.mix(0xF8F3EC, gr, 0.2f);
            e = 0xE8304A;
            right = twoEyes ? 0x8FC4F2 : e;
            h = 0xF2EEE4;
        } else if (mel) {
            p = ColorMath.adjust(p, 0.42f, 0.55f);
            s = ColorMath.adjust(s, 0.55f, 0.6f);
            pc = ColorMath.adjust(pc, 0.3f, 0.5f);
            h = ColorMath.adjust(h, 0.45f, 0.6f);
            gr = ColorMath.adjust(gr, 0.5f, 0.6f);
        }
        if (twoEyes) {
            right = ColorMath.contrasting(e, right, seed);
        }
        if (neon) {
            e = ColorMath.neon(e);
            right = ColorMath.neon(right);
        }
        // chifres, garras e dentes cristalizados ficam da cor do material (o cristal comum, da cor dos desenhos)
        boolean crystal = expressed && hasCrystalBones();
        int boneTint = ColorMath.neon(pc);
        boolean metal = false;
        if (crystal) {
            BoneMaterial[] m = expressedBones();
            h = m[0] == BoneMaterial.CRYSTAL ? boneTint : m[0].color;
            metal = m[0].metal || hasMetallicBones();
            if (m.length > 1) {
                h = ColorMath.mix(h, m[1].color, 0.5f);
                metal = m[0].metal && m[1].metal || hasMetallicBones();
            }
        }
        return new DragonPhenotype(p, s, pc, e, right, neon, h, expressedPattern(),
                avg(density), avg(scale), avg(contrast), avg(countershade),
                alb, mel, isGlowing(), seed,
                gr, avg(gradientStrength), coat(expressed ? expressedCovering() : Covering.SCALES),
                expressed && isChrome(), expressed ? count(CountGene.EYES) : CountGene.EYES.wild, WildGenomes.SCULK.equals(dragonType),
                expressed ? luminousLevel() : 0, !crystal ? DragonPhenotype.BONE : metal ? DragonPhenotype.METAL_BONE : DragonPhenotype.CRYSTAL_BONE,
                crystal && hasGlowingBones(), boneTint, WildGenomes.WATER.equals(dragonType),
                WildGenomes.POISON.equals(dragonType), WildGenomes.BACTERIA.equals(dragonType),
                WildGenomes.GHOST.equals(dragonType), WildGenomes.WIND.equals(dragonType), WildGenomes.END.equals(dragonType), rank(), ascension(), ascendedAt > 0L ? ascendedVariant() : 0);
    }

    private static float avg(float[] v) {
        return clamp01((v[0] + v[1]) * 0.5f);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : Math.min(1f, v);
    }

    // ------------------------------------------------------------------------------------------------ cruzamento

    /** Cruzamento com a mesma chance de mutação para cores e para a forma do corpo. */
    public static DragonGenome cross(DragonGenome mother, DragonGenome father, RandomSource rand, double mutationChance) {
        return cross(mother, father, rand, mutationChance, mutationChance);
    }

    /**
     * Gera o genoma de um filhote: um alelo de cada pai por gene (mãe em [0], pai em [1]), com chance de mutação
     * {@code mutationChance} por gene de cor/desenho e {@code morphChance} por gene de forma do corpo.
     */
    public static DragonGenome cross(DragonGenome mother, DragonGenome father, RandomSource rand, double mutationChance, double morphChance) {
        DragonGenome c = new DragonGenome();
        c.dragonType = mother.dragonType;
        inheritColor(c.primary, mother.primary, father.primary, rand, mutationChance);
        inheritColor(c.secondary, mother.secondary, father.secondary, rand, mutationChance);
        inheritColor(c.patternColor, mother.patternColor, father.patternColor, rand, mutationChance);
        inheritColor(c.eye, mother.eye, father.eye, rand, mutationChance * 0.5);
        inheritColor(c.horn, mother.horn, father.horn, rand, mutationChance * 0.5);
        inheritColor(c.gradient, mother.gradient, father.gradient, rand, mutationChance);
        for (int i = 0; i < 2; i++) {
            PatternType[] src = i == 0 ? mother.pattern : father.pattern;
            PatternType allele = src[rand.nextInt(2)];
            if (rand.nextDouble() < mutationChance) {
                PatternType from = allele;
                allele = MutationRarity.pick(Arrays.stream(PatternType.values()).filter(p -> p != from).toList(), p -> p.rarity, rand);
            }
            c.pattern[i] = allele;
        }
        inheritFloat(c.density, mother.density, father.density, rand, mutationChance);
        inheritFloat(c.scale, mother.scale, father.scale, rand, mutationChance);
        inheritFloat(c.contrast, mother.contrast, father.contrast, rand, mutationChance);
        inheritFloat(c.countershade, mother.countershade, father.countershade, rand, mutationChance);
        inheritFloat(c.gradientStrength, mother.gradientStrength, father.gradientStrength, rand, mutationChance * 1.5);
        // genes de liga/desliga: a chance de surgir o alelo mutante cai com a raridade dele
        for (Trait t : Trait.values()) {
            double base = t.color ? mutationChance : morphChance;
            inheritBool(t.alleles(c), t.alleles(mother), t.alleles(father), rand, base * TRAIT_CHANCE * t.rarity.factor());
        }

        // forma do corpo
        for (int i = 0; i < 2; i++) {
            BoneMaterial bone = (i == 0 ? mother.bones : father.bones)[rand.nextInt(2)];
            if (rand.nextDouble() < morphChance) {
                bone = BoneMaterial.random(rand);
            }
            c.bones[i] = bone;
            Covering cv = (i == 0 ? mother.covering : father.covering)[rand.nextInt(2)];
            if (rand.nextDouble() < morphChance) {
                cv = randomCovering(cv, c.dragonType, rand);
            }
            c.covering[i] = cv;
            HornShape hs = (i == 0 ? mother.hornShape : father.hornShape)[rand.nextInt(2)];
            if (rand.nextDouble() < morphChance) {
                HornShape from = hs;
                hs = MutationRarity.pick(Arrays.stream(HornShape.values()).filter(h -> h != from).toList(), h -> h.rarity, rand);
            }
            c.hornShape[i] = hs;
            Temperament t = (i == 0 ? mother.temperament : father.temperament)[rand.nextInt(2)];
            if (rand.nextDouble() < morphChance) {
                t = Temperament.values()[rand.nextInt(Temperament.values().length)];
            }
            c.temperament[i] = t;
            DragonRank rk = (i == 0 ? mother.rank : father.rank)[rand.nextInt(2)];
            // subir um degrau: raro a partir do comum, três vezes mais fácil para quem já tem uma categoria
            if (rk != DragonRank.OMEGA && rand.nextDouble() < morphChance * rk.next().rarity.factor() * (rk == DragonRank.NONE ? 1 : 3)) {
                rk = rk.next();
            }
            c.rank[i] = rk;
        }
        inheritFloat(c.hornSize, mother.hornSize, father.hornSize, rand, morphChance);
        inheritFloat(c.wingSizeB, mother.wingSizeB, father.wingSizeB, rand, morphChance);
        inheritFloat(c.wingSizeC, mother.wingSizeC, father.wingSizeC, rand, morphChance);
        for (CountGene gene : CountGene.values()) {
            int[] out = gene.alleles(c);
            int[] m = gene.alleles(mother);
            int[] f = gene.alleles(father);
            out[0] = m[rand.nextInt(2)];
            out[1] = f[rand.nextInt(2)];
            double chance = gene == CountGene.HEADS ? morphChance * 0.5 : morphChance;
            for (int i = 0; i < 2; i++) {
                if (rand.nextDouble() < chance) {
                    out[i] = gene.mutate(out[i], rand);
                }
            }
        }

        long s = mother.seed * 6364136223846793005L + father.seed * 1442695040888963407L + rand.nextLong();
        c.seed = s ^ (s >>> 31);
        c.generation = Math.max(mother.generation, father.generation) + 1;
        c.expressed = true;
        c.motherGenes = mother.saveGenes();
        c.fatherGenes = father.saveGenes();
        return c;
    }

    /**
     * Outro alelo de revestimento, pela raridade. O dragão de sculk não tem o alelo de escamas comuns: o sculk faz parte
     * dele (e lá conta como comum).
     */
    private static Covering randomCovering(Covering current, String type, RandomSource rand) {
        boolean sculk = WildGenomes.SCULK.equals(type);
        List<Covering> alleles = sculk ? List.of(Covering.SCULK, Covering.FUR, Covering.FEATHERS)
                : List.of(Covering.SCALES, Covering.FUR, Covering.FEATHERS, Covering.SCULK);
        return MutationRarity.pick(alleles.stream().filter(c -> c != current).toList(),
                c -> sculk && c == Covering.SCULK ? MutationRarity.COMMON : c.rarity, rand);
    }

    private static void inheritColor(int[] out, int[] mother, int[] father, RandomSource rand, double mutation) {
        out[0] = mother[rand.nextInt(2)];
        out[1] = father[rand.nextInt(2)];
        for (int i = 0; i < 2; i++) {
            if (rand.nextDouble() < mutation) {
                out[i] = mutateColor(out[i], rand);
            }
        }
    }

    /**
     * Mutação de cor: pequeno desvio em Oklab, um giro de matiz ou, mais raramente, uma cor totalmente nova (que depois
     * se mistura com as dos parceiros e gera degradês novos).
     */
    public static int mutateColor(int rgb, RandomSource rand) {
        float[] lab = ColorMath.toOklab(rgb);
        int kind = rand.nextInt(6);
        if (kind == 0) {
            return novelColor(rand, lab[0]);
        }
        if (kind <= 2) {
            double angle = Math.toRadians((20 + rand.nextInt(41)) * (rand.nextBoolean() ? 1 : -1));
            float a = lab[1];
            float b = lab[2];
            lab[1] = (float) (a * Math.cos(angle) - b * Math.sin(angle));
            lab[2] = (float) (a * Math.sin(angle) + b * Math.cos(angle));
            // garante um mínimo de croma para o giro ser visível
            float chroma = (float) Math.sqrt(lab[1] * lab[1] + lab[2] * lab[2]);
            if (chroma < 0.04f) {
                lab[1] += (float) (rand.nextGaussian() * 0.06);
                lab[2] += (float) (rand.nextGaussian() * 0.06);
            }
        } else {
            lab[0] += (float) (rand.nextGaussian() * 0.06);
            lab[1] += (float) (rand.nextGaussian() * 0.035);
            lab[2] += (float) (rand.nextGaussian() * 0.035);
        }
        lab[0] = Math.max(0.12f, Math.min(0.97f, lab[0]));
        return ColorMath.fromOklab(lab);
    }

    /** Cor nova de matiz sorteado, com croma forte, perto da luminosidade dada. */
    public static int novelColor(RandomSource rand, float lightness) {
        double hue = rand.nextDouble() * Math.PI * 2;
        float chroma = 0.09f + rand.nextFloat() * 0.11f;
        float l = Math.max(0.3f, Math.min(0.9f, lightness + (float) rand.nextGaussian() * 0.12f));
        return ColorMath.fromOklab(l, (float) (Math.cos(hue) * chroma), (float) (Math.sin(hue) * chroma));
    }

    private static void inheritFloat(float[] out, float[] mother, float[] father, RandomSource rand, double mutation) {
        out[0] = mother[rand.nextInt(2)];
        out[1] = father[rand.nextInt(2)];
        for (int i = 0; i < 2; i++) {
            if (rand.nextDouble() < mutation) {
                out[i] = clamp01(out[i] + (float) (rand.nextGaussian() * 0.2));
            }
        }
    }

    private static void inheritBool(boolean[] out, boolean[] mother, boolean[] father, RandomSource rand, double mutation) {
        out[0] = mother[rand.nextInt(2)];
        out[1] = father[rand.nextInt(2)];
        for (int i = 0; i < 2; i++) {
            if (!out[i] && rand.nextDouble() < mutation) {
                out[i] = true;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ NBT

    public CompoundTag save() {
        CompoundTag t = saveShown();
        if (motherGenes != null) {
            t.put("MotherGenes", motherGenes.copy());
        }
        if (fatherGenes != null) {
            t.put("FatherGenes", fatherGenes.copy());
        }
        return t;
    }

    /** Tudo menos os genes dos pais: o bastante para desenhar o dragão e mostrar a linhagem. */
    public CompoundTag saveShown() {
        CompoundTag t = saveGenes();
        t.putLong("Seed", seed);
        t.putInt("Generation", generation);
        t.putBoolean("Expressed", expressed);
        if (ascendedAt > 0L) {
            t.putLong("AscendedAt", ascendedAt);
            if (ascendedVariant >= 0) {
                t.putByte("AscendedVariant", (byte) ascendedVariant);
            }
        }
        t.putString("Mother", motherName);
        t.putString("Father", fatherName);
        return t;
    }

    /** Só os genes (sem semente, pais e geração): o que um filhote guarda de cada pai. */
    public CompoundTag saveGenes() {
        CompoundTag t = new CompoundTag();
        t.putInt(NBT_VERSION, VERSION);
        t.putString("Type", dragonType);
        t.putIntArray("Primary", primary.clone());
        t.putIntArray("Secondary", secondary.clone());
        t.putIntArray("PatternColor", patternColor.clone());
        t.putIntArray("Eye", eye.clone());
        t.putIntArray("Horn", horn.clone());
        t.putIntArray("Gradient", gradient.clone());
        putFloats(t, "GradientStrength", gradientStrength);
        t.putString("PatternA", pattern[0].id);
        t.putString("PatternB", pattern[1].id);
        putFloats(t, "Density", density);
        putFloats(t, "Scale", scale);
        putFloats(t, "Contrast", contrast);
        putFloats(t, "Countershade", countershade);
        t.putByte("Albino", bits(albino));
        t.putByte("Melanistic", bits(melanistic));
        t.putByte("Glow", bits(glow));
        t.putByte("Chrome", bits(chrome));
        t.putByte("Luminous", bits(luminous));
        t.putByte("Heterochromia", bits(heterochromia));
        t.putByte("FluorescentEyes", bits(fluorescentEyes));
        t.putByte("Prognathism", bits(prognathism));
        t.putString("BonesA", bones[0].id);
        t.putString("BonesB", bones[1].id);
        t.putByte("GlowingBones", bits(glowingBones));
        t.putByte("MetallicBones", bits(metallicBones));
        t.putByte("TitanWings", bits(titanWings));
        t.putString("RankA", rank[0].id);
        t.putString("RankB", rank[1].id);
        t.putString("CoveringA", covering[0].id);
        t.putString("CoveringB", covering[1].id);
        t.putString("HornA", hornShape[0].id);
        t.putString("HornB", hornShape[1].id);
        putFloats(t, "HornSize", hornSize);
        putFloats(t, "WingSizeB", wingSizeB);
        putFloats(t, "WingSizeC", wingSizeC);
        for (CountGene gene : CountGene.values()) {
            t.putIntArray("Count_" + gene.id, gene.alleles(this).clone());
        }
        t.putString("TemperamentA", temperament[0].id);
        t.putString("TemperamentB", temperament[1].id);
        return t;
    }

    public void load(CompoundTag t) {
        dragonType = t.getString("Type");
        readInts(t, "Primary", primary);
        readInts(t, "Secondary", secondary);
        readInts(t, "PatternColor", patternColor);
        readInts(t, "Eye", eye);
        readInts(t, "Horn", horn);
        if (t.contains("Gradient")) {
            readInts(t, "Gradient", gradient);
        } else {
            // genomas da versão 1: o degradê parte da cor do desenho, bem fraco
            gradient[0] = patternColor[0];
            gradient[1] = patternColor[1];
        }
        readFloats(t, "GradientStrength", gradientStrength);
        pattern[0] = PatternType.byId(t.getString("PatternA"));
        pattern[1] = PatternType.byId(t.getString("PatternB"));
        readFloats(t, "Density", density);
        readFloats(t, "Scale", scale);
        readFloats(t, "Contrast", contrast);
        readFloats(t, "Countershade", countershade);
        unbits(t.getByte("Albino"), albino);
        unbits(t.getByte("Melanistic"), melanistic);
        unbits(t.getByte("Glow"), glow);
        unbits(t.getByte("Chrome"), chrome);
        unbits(t.getByte("Luminous"), luminous);
        unbits(t.getByte("Heterochromia"), heterochromia);
        unbits(t.getByte("FluorescentEyes"), fluorescentEyes);
        unbits(t.getByte("Prognathism"), prognathism);
        bones[0] = BoneMaterial.byId(t.getString("BonesA"));
        bones[1] = BoneMaterial.byId(t.getString("BonesB"));
        unbits(t.getByte("GlowingBones"), glowingBones);
        unbits(t.getByte("MetallicBones"), metallicBones);
        unbits(t.getByte("TitanWings"), titanWings);
        rank[0] = DragonRank.byId(t.getString("RankA"));
        rank[1] = DragonRank.byId(t.getString("RankB"));
        if (t.contains("CoveringA")) {
            covering[0] = Covering.byId(t.getString("CoveringA"));
            covering[1] = Covering.byId(t.getString("CoveringB"));
        }
        if (t.contains("HornA")) {
            hornShape[0] = HornShape.byId(t.getString("HornA"));
            hornShape[1] = HornShape.byId(t.getString("HornB"));
        }
        readFloats(t, "HornSize", hornSize);
        readFloats(t, "WingSizeB", wingSizeB);
        readFloats(t, "WingSizeC", wingSizeC);
        for (CountGene gene : CountGene.values()) {
            int[] out = gene.alleles(this);
            readInts(t, "Count_" + gene.id, out);
            out[0] = gene.clamp(out[0]);
            out[1] = gene.clamp(out[1]);
        }
        if (t.contains("TemperamentA")) {
            temperament[0] = Temperament.byId(t.getString("TemperamentA"));
            temperament[1] = Temperament.byId(t.getString("TemperamentB"));
        }
        seed = t.getLong("Seed");
        generation = t.getInt("Generation");
        expressed = t.getBoolean("Expressed");
        ascendedAt = t.getLong("AscendedAt");
        ascendedVariant = t.contains("AscendedVariant") ? t.getByte("AscendedVariant") & 3 : -1;
        motherName = t.getString("Mother");
        fatherName = t.getString("Father");
        motherGenes = t.contains("MotherGenes") ? t.getCompound("MotherGenes").copy() : null;
        fatherGenes = t.contains("FatherGenes") ? t.getCompound("FatherGenes").copy() : null;
        invalidate();
    }

    public static DragonGenome fromTag(CompoundTag t) {
        DragonGenome g = new DragonGenome();
        g.load(t);
        return g;
    }

    /** Genoma da mãe (só genes), se conhecido. */
    @Nullable
    public DragonGenome mother() {
        return motherGenes == null ? null : fromTag(motherGenes);
    }

    @Nullable
    public DragonGenome father() {
        return fatherGenes == null ? null : fromTag(fatherGenes);
    }

    private static void putFloats(CompoundTag t, String key, float[] v) {
        t.putFloat(key + "A", v[0]);
        t.putFloat(key + "B", v[1]);
    }

    private static void readFloats(CompoundTag t, String key, float[] out) {
        out[0] = t.contains(key + "A") ? t.getFloat(key + "A") : out[0];
        out[1] = t.contains(key + "B") ? t.getFloat(key + "B") : out[1];
    }

    private static void readInts(CompoundTag t, String key, int[] out) {
        int[] v = t.getIntArray(key);
        if (v.length == 2) {
            out[0] = v[0];
            out[1] = v[1];
        }
    }

    private static byte bits(boolean[] v) {
        return (byte) ((v[0] ? 1 : 0) | (v[1] ? 2 : 0));
    }

    private static void unbits(byte b, boolean[] out) {
        out[0] = (b & 1) != 0;
        out[1] = (b & 2) != 0;
    }

    @Override
    public String toString() {
        DragonPhenotype p = phenotype();
        DragonMorphology m = morphology();
        return "DragonGenome{" + dragonType + " gen=" + generation + " primary=" + ColorMath.hex(p.primary())
                + " secondary=" + ColorMath.hex(p.secondary()) + " pattern=" + p.pattern().id
                + "(" + pattern[0].id + "/" + pattern[1].id + ")" + (p.albino() ? " albino" : "")
                + (p.melanistic() ? " melanistic" : "") + (p.glow() ? " glow" : "") + " " + m + "}";
    }
}
