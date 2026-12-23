package com.glitchcat.poisondragons.genetics;

/**
 * Revestimento do corpo. Escamas são dominantes; pelagem, plumagem e sculk são recessivos. Dois alelos recessivos
 * diferentes aparecem juntos: pelagem + plumagem dá {@link #DOWN} (penugem), e o sculk cresce por cima da pelagem
 * ({@link #SCULK_FUR}) ou das penas ({@link #SCULK_FEATHERS}).
 */
public enum Covering {
    SCALES("scales", true, MutationRarity.COMMON),
    FUR("fur", true, MutationRarity.UNCOMMON),
    FEATHERS("feathers", true, MutationRarity.UNCOMMON),
    /** Só fenótipo (pelagem + plumagem). */
    DOWN("down", false, MutationRarity.UNCOMMON),
    /** Escamas tomadas pelo sculk da Deep Dark: textura e cores do bloco, com pontos que brilham. */
    SCULK("sculk", true, MutationRarity.RARE),
    /** Só fenótipo (sculk + pelagem). */
    SCULK_FUR("sculk_fur", false, MutationRarity.RARE),
    /** Só fenótipo (sculk + plumagem). */
    SCULK_FEATHERS("sculk_feathers", false, MutationRarity.RARE);

    public final String id;
    /** Se pode ser um alelo (os outros só existem como combinação). */
    public final boolean allele;
    public final MutationRarity rarity;

    Covering(String id, boolean allele, MutationRarity rarity) {
        this.id = id;
        this.allele = allele;
        this.rarity = rarity;
    }

    public boolean furry() {
        return this == FUR || this == DOWN || this == SCULK_FUR;
    }

    public boolean feathered() {
        return this == FEATHERS || this == DOWN || this == SCULK_FEATHERS;
    }

    /** Se o sculk cobre o corpo (sozinho ou por cima de pelos e penas). */
    public boolean sculk() {
        return this == SCULK || this == SCULK_FUR || this == SCULK_FEATHERS;
    }

    public static Covering byId(String id) {
        for (Covering c : values()) {
            if (c.id.equals(id)) {
                return c;
            }
        }
        return SCALES;
    }

    /** O que aparece com os dois alelos. */
    public static Covering express(Covering a, Covering b) {
        if (a == SCALES || b == SCALES) {
            return SCALES;
        }
        if (a == b) {
            return a;
        }
        if (a == SCULK || b == SCULK) {
            return (a == SCULK ? b : a) == FUR ? SCULK_FUR : SCULK_FEATHERS;
        }
        return DOWN;
    }

    public String translationKey() {
        return "poisondragons.covering." + id;
    }
}
