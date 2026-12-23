package com.glitchcat.poisondragons.genetics;

/**
 * Formato dos chifres. Cada dragão carrega dois alelos; o de maior {@link #dominance} aparece. Os espinhos dominam até o
 * clássico (um alelo basta); os outros formatos são recessivos a ele. Quando os dois alelos
 * são diferentes e têm a mesma dominância, o dragão mostra os DOIS formatos (chifres híbridos), cada um um pouco menor.
 * <p>
 * O cliente desenha os formatos novos com geometria procedural (cubos montados a partir da semente do genoma), no
 * lugar dos chifres do modelo do Ice and Fire.
 */
public enum HornShape {
    /** Os chifres do próprio modelo do Ice and Fire (tipo selvagem). */
    CLASSIC("classic", 3, MutationRarity.COMMON),
    /** Chifre de cabra: espiral grossa que enrola para trás e para fora. */
    GOAT("goat", 2, MutationRarity.COMMON),
    /** Fileira de espinhos ao longo do crânio e da nuca. */
    SPIKES("spikes", 4, MutationRarity.UNCOMMON),
    /** Chifre de veado: haste curva para a frente com pontas (galhos) para cima. */
    DEER("deer", 1, MutationRarity.UNCOMMON),
    /** Galhada: muitos galhos que se ramificam como uma árvore. */
    ANTLER("antler", 1, MutationRarity.RARE),
    /** Chifre de alce: palmas largas e chatas com pontas na borda. */
    MOOSE("moose", 0, MutationRarity.RARE),
    /** Antenas como as do Warden: duas placas largas e curvas que vibram e brilham quando o dragão é luminoso. */
    ANTENNAE("antennae", 0, MutationRarity.EPIC);

    public final String id;
    public final int dominance;
    public final MutationRarity rarity;

    HornShape(String id, int dominance, MutationRarity rarity) {
        this.id = id;
        this.dominance = dominance;
        this.rarity = rarity;
    }

    /** Domina o chifre clássico (aparece com um alelo só). */
    public boolean dominant() {
        return dominance > CLASSIC.dominance;
    }

    public static HornShape byId(String id) {
        for (HornShape h : values()) {
            if (h.id.equals(id)) {
                return h;
            }
        }
        return CLASSIC;
    }

    public String translationKey() {
        return "poisondragons.horn." + id;
    }
}
