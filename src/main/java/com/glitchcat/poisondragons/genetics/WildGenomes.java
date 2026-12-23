package com.glitchcat.poisondragons.genetics;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.entity.DragonVariant;
import com.glitchcat.poisondragons.entity.PoisonDragonType;
import com.glitchcat.poisondragons.entity.SculkDragonType;
import net.minecraft.util.RandomSource;
import com.glitchcat.poisondragons.entity.ModDragon;

/**
 * Genomas de dragões selvagens, derivados da variante de cor que o Ice and Fire sorteou.
 * <p>
 * As cores dos dragões nativos foram medidas nas texturas do Ice and Fire (estágio 4): média das escamas (dorso) e
 * média dos 10% mais claros (ventre). As dos dragões deste mod vêm de {@link DragonVariant}.
 */
public final class WildGenomes {
    public static final String FIRE = "fire";
    public static final String ICE = "ice";
    public static final String LIGHTNING = "lightning";
    public static final String POISON = PoisonDragonType.NAME;
    public static final String SCULK = SculkDragonType.NAME;
    public static final String WATER = com.glitchcat.poisondragons.entity.WaterDragonType.NAME;
    public static final String BACTERIA = com.glitchcat.poisondragons.entity.BacteriaDragonType.NAME;
    public static final String GHOST = com.glitchcat.poisondragons.entity.GhostDragonType.NAME;

    public static final String WIND = com.glitchcat.poisondragons.entity.WindDragonType.NAME;
    public static final String END = com.glitchcat.poisondragons.entity.EndDragonType.NAME;
    /** Os GameTests medem vida, dano e tamanho exatos: lá, ninguém nasce com categoria por sorteio. */
    private static final boolean NO_WILD_RANKS = Boolean.getBoolean("poisondragons.noWildRanks");

    /** {dorso, ventre} por variante, na ordem do Ice and Fire. */
    private static final int[][] FIRE_COLORS = {{0x691715, 0xA7544D}, {0x275826, 0x5F955D}, {0x693D15, 0xAA7948}, {0x403D39, 0x7C766C}};
    private static final int[][] ICE_COLORS = {{0x98D0F7, 0xDEF6FE}, {0xDADBDB, 0xF5FAFA}, {0x2E4D98, 0x8099DE}, {0xA6B0C0, 0xDCECF9}};
    private static final int[][] LIGHTNING_COLORS = {{0x282D5F, 0x555B8F}, {0x41275F, 0x715591}, {0x5E3E2B, 0x96735B}, {0x312F32, 0x646269}};

    private static final int FIRE_EYE = 0xFFB43A;
    private static final int ICE_EYE = 0x9FE8FF;
    private static final int LIGHTNING_EYE = 0xC7A6FF;
    private static final int BONE = 0xDCD2B8;

    private WildGenomes() {
    }

    /** Tipos deste mod: a textura procedural aparece já no dragão selvagem, não só nos filhotes de cruzamento. */
    public static boolean alwaysExpressed(String type) {
        return ModDragon.of(type) != null;
    }

    /** Cores {dorso, ventre} da variante de um tipo. */
    public static int[] variantColors(String type, int variant) {
        DragonVariant own = DragonVariant.of(type, variant);
        if (own != null) {
            return new int[]{own.primary(), own.secondary()};
        }
        int v = Math.floorMod(variant, 4);
        return switch (type) {
            case ICE -> ICE_COLORS[v];
            case LIGHTNING -> LIGHTNING_COLORS[v];
            default -> FIRE_COLORS[v];
        };
    }

    private static int patternColorFor(String type, int variant) {
        DragonVariant own = DragonVariant.of(type, variant);
        if (own != null) {
            return own.pattern();
        }
        int[] c = variantColors(type, variant);
        // desenhos dos nativos: um tom mais escuro e mais saturado do dorso (ou mais claro, se o dorso for escuro)
        return ColorMath.luma(c[0]) < 0.25f ? ColorMath.adjust(c[1], 1.15f, 1.2f) : ColorMath.adjust(c[0], 0.55f, 1.15f);
    }

    private static int eyeFor(String type, int variant) {
        DragonVariant own = DragonVariant.of(type, variant);
        if (own != null) {
            return own.eye();
        }
        return switch (type) {
            case ICE -> ICE_EYE;
            case LIGHTNING -> LIGHTNING_EYE;
            default -> FIRE_EYE;
        };
    }

    /**
     * Genoma sem aleatoriedade: o que o cliente usa enquanto o genoma real não chega pela rede, e o "padrão" da variante.
     */
    public static DragonGenome fallback(String type, int variant) {
        DragonGenome g = new DragonGenome();
        g.dragonType = type;
        int[] c = variantColors(type, variant);
        int pc = patternColorFor(type, variant);
        int eye = eyeFor(type, variant);
        DragonVariant own = DragonVariant.of(type, variant);
        int horn = own != null ? own.horn() : BONE;
        for (int i = 0; i < 2; i++) {
            g.primary[i] = c[0];
            g.secondary[i] = c[1];
            g.patternColor[i] = pc;
            g.eye[i] = eye;
            g.horn[i] = horn;
            if (SCULK.equals(type)) {
                g.covering[i] = Covering.SCULK;
            }
        }
        g.seed = (type.hashCode() * 31L + variant) * 0x9E3779B97F4A7C15L;
        g.expressed = alwaysExpressed(type);
        return g;
    }

    /** Genoma de um dragão selvagem: cores da variante com pequenas variações e alelos escondidos ao acaso. */
    public static DragonGenome create(String type, int variant, RandomSource r) {
        DragonGenome g = fallback(type, variant);
        boolean own = alwaysExpressed(type);
        for (int i = 0; i < 2; i++) {
            g.primary[i] = jitter(g.primary[i], r, own ? 0.03f : 0.02f);
            g.secondary[i] = jitter(g.secondary[i], r, own ? 0.03f : 0.02f);
            g.patternColor[i] = jitter(g.patternColor[i], r, 0.03f);
            g.eye[i] = jitter(g.eye[i], r, 0.015f);
            g.horn[i] = jitter(g.horn[i], r, 0.02f);
            g.density[i] = 0.35f + r.nextFloat() * 0.3f;
            g.scale[i] = 0.3f + r.nextFloat() * 0.4f;
            g.contrast[i] = own ? 0.35f + r.nextFloat() * 0.3f : 0.55f + r.nextFloat() * 0.35f;
            g.countershade[i] = 0.45f + r.nextFloat() * 0.3f;
        }
        double carrier = PDConfig.WILD_CARRIER_CHANCE.get();
        g.pattern[0] = PatternType.SOLID;
        g.pattern[1] = r.nextDouble() < carrier ? randomRarePattern(r) : PatternType.SOLID;
        if (own && r.nextDouble() < PDConfig.WILD_POISON_PATTERN_CHANCE.get()) {
            // alguns dragões do mod já nascem com manchas/salpicos (dominantes) — variedade procedural na natureza
            g.pattern[0] = r.nextBoolean() ? PatternType.SPOTS : PatternType.SPECKLES;
        }
        g.albino[1] = r.nextDouble() < carrier * 0.12;
        g.melanistic[1] = r.nextDouble() < carrier * 0.18;
        g.glow[1] = r.nextDouble() < carrier * (own ? 0.4 : 0.12);
        addMorphCarriers(g, r, PDConfig.WILD_MORPH_CARRIER_CHANCE.get());
        g.seed = r.nextLong();
        g.generation = 0;
        g.expressed = own;
        if (!NO_WILD_RANKS && r.nextDouble() < PDConfig.WILD_RANK_CHANCE.get()) {
            g.rank[0] = g.rank[1] = DragonRank.wild(r);
            // a categoria se vê no corpo: o nativo passa a mostrar os genes, com as cores que já tinha
            g.expressed |= PDConfig.NATIVE_DRAGON_GENETICS.get();
        }
        g.invalidate();
        return g;
    }

    /**
     * Alelos escondidos de forma do corpo, sempre no segundo alelo. A mutação é sorteada pela raridade
     * ({@link Mutations#random}): recessivas ficam escondidas e só aparecem cruzando dois portadores; as dominantes (dois
     * olhos a mais, espinhos, cauda bifurcada, prognatismo...) já aparecem no próprio selvagem.
     */
    public static void addMorphCarriers(DragonGenome g, RandomSource r, double chance) {
        for (int i = 0; i < 2; i++) {
            g.temperament[i] = Temperament.values()[r.nextInt(Temperament.values().length)];
            g.hornSize[i] = 0.3f + r.nextFloat() * 0.4f;
            g.wingSizeB[i] = 0.3f + r.nextFloat() * 0.6f;
            g.wingSizeC[i] = 0.2f + r.nextFloat() * 0.6f;
            g.gradientStrength[i] = r.nextFloat() * 0.25f;
            g.gradient[i] = jitter(g.patternColor[i], r, 0.05f);
        }
        if (r.nextDouble() >= chance) {
            return;
        }
        int picks = 1 + (r.nextInt(3) == 0 ? 1 : 0);
        for (int n = 0; n < picks; n++) {
            Mutations.random(g, r).apply().to(g, 1, r);
        }
    }

    /** Um desenho que não é o liso, pela raridade. */
    private static PatternType randomRarePattern(RandomSource r) {
        return MutationRarity.pick(java.util.Arrays.stream(PatternType.values()).filter(p -> p != PatternType.SOLID).toList(), p -> p.rarity, r);
    }

    private static int jitter(int rgb, RandomSource r, float amount) {
        float[] lab = ColorMath.toOklab(rgb);
        lab[0] += (float) (r.nextGaussian() * amount);
        lab[1] += (float) (r.nextGaussian() * amount * 0.6);
        lab[2] += (float) (r.nextGaussian() * amount * 0.6);
        lab[0] = Math.max(0.08f, Math.min(0.98f, lab[0]));
        return ColorMath.fromOklab(lab);
    }

    /** Índice (0..3) da variante cuja cor de dorso é a mais próxima de rgb — escolhe a cor do ovo de um filhote. */
    public static int nearestVariant(String type, int rgb) {
        int best = 0;
        float bestDist = Float.MAX_VALUE;
        for (int v = 0; v < 4; v++) {
            float d = ColorMath.distance(variantColors(type, v)[0], rgb);
            if (d < bestDist) {
                bestDist = d;
                best = v;
            }
        }
        return best;
    }
}
