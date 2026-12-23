package com.glitchcat.poisondragons.genetics;

import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/**
 * A categoria genética do dragão: Alfa, Tau, Gama ou Ômega. Um gene de dois alelos em que aparece o mais baixo dos dois:
 * um Ômega de verdade recebeu Ômega da mãe e do pai, e um alelo comum segura qualquer categoria. Num cruzamento, um alelo
 * pode subir um degrau.
 * <p>
 * Os traços do corpo se acumulam: a aura vermelha nos olhos (α), os espinhos maiores e afiados (τ), as asas maiores (γ) e,
 * no topo, a aura cor de vinho e a cauda em lança (ω).
 */
public enum DragonRank {
    NONE("common", "", 1.0F, 0.0D, 0, MutationRarity.COMMON, 0xFFFFFF),
    ALPHA("alpha", "α", 1.05F, 0.055D, 309_600, MutationRarity.RARE, 0xFF2A1E),
    TAU("tau", "τ", 1.10F, 0.105D, 300_300, MutationRarity.EPIC, 0xFF2A1E),
    GAMMA("gamma", "γ", 1.105F, 0.15D, 200_300, MutationRarity.EPIC, 0xFF2A1E),
    OMEGA("omega", "ω", 1.155F, 0.155D, 100_055, MutationRarity.LEGENDARY, 0x8E0A2A);

    /** A chance de um dragão sem categoria, no padrão da config: a das categorias acompanha se ela mudar. */
    public static final int COMMON_ONE_IN = 409_600;
    /** Quanto cada categoria sai entre os selvagens que têm uma. */
    private static final int[] WILD = {60, 25, 11, 4};
    private static final DragonRank[] ALL = values();

    public final String id;
    public final String symbol;
    /** Multiplicador do tamanho. */
    public final float size;
    /** Quanto a mais em todos os atributos. */
    public final double stats;
    /** Transcende uma vez em tantas tentativas. */
    private final int oneIn;
    public final MutationRarity rarity;
    /** Cor da aura dos olhos. */
    public final int aura;

    DragonRank(String id, String symbol, float size, double stats, int oneIn, MutationRarity rarity, int aura) {
        this.id = id;
        this.symbol = symbol;
        this.size = size;
        this.stats = stats;
        this.oneIn = oneIn;
        this.rarity = rarity;
        this.aura = aura;
    }

    public boolean atLeast(DragonRank other) {
        return ordinal() >= other.ordinal();
    }

    /** A chance de transcender (1 em N) desta categoria, dada a de um dragão comum. */
    public int transcendOneIn(int common) {
        return this == NONE ? common : (int) Math.max(1L, Math.round((double) oneIn * common / COMMON_ONE_IN));
    }

    static DragonRank express(DragonRank a, DragonRank b) {
        return a.ordinal() <= b.ordinal() ? a : b;
    }

    /** O degrau de cima (o Ômega já está nele). */
    DragonRank next() {
        return ALL[Math.min(ALL.length - 1, ordinal() + 1)];
    }

    /** A categoria de um selvagem que nasceu com uma. */
    static DragonRank wild(RandomSource r) {
        int roll = r.nextInt(100);
        for (int i = 0; i < WILD.length; i++) {
            roll -= WILD[i];
            if (roll < 0) {
                return ALL[i + 1];
            }
        }
        return ALPHA;
    }

    public static DragonRank byId(String id) {
        for (DragonRank r : ALL) {
            if (r.id.equals(id)) {
                return r;
            }
        }
        return NONE;
    }

    public String translationKey() {
        return "poisondragons.rank." + id;
    }

    /** "Dragão de Vento Alfa (α)". */
    public Component named(Component dragon) {
        return this == NONE ? dragon : Component.translatable("poisondragons.rank.named." + id, dragon);
    }
}
