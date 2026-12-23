package com.glitchcat.poisondragons.genetics;

/**
 * Os desenhos de escama. Cada dragão carrega dois alelos de padrão; o de maior {@link #dominance} é o que aparece.
 * O liso ({@link #SOLID}) é o tipo selvagem: domina quase todos os desenhos, então muitos selvagens escondem um
 * padrão recessivo que só aparece quando dois portadores cruzam (25% dos filhotes).
 * <p>
 * O gerador de texturas (cliente) desenha cada padrão em espaço de textura com ruído semeado pelo genoma.
 */
public enum PatternType {
    /** Liso: só o degradê dorso→ventre. */
    SOLID("solid", 3, MutationRarity.COMMON),
    /** Manchas arredondadas (ruído celular). Dominante: aparece mesmo em heterozigotos. */
    SPOTS("spots", 4, MutationRarity.COMMON),
    /** Salpicos pequenos e densos. */
    SPECKLES("speckles", 3, MutationRarity.COMMON),
    /** Listras finas onduladas. */
    STRIPES("stripes", 2, MutationRarity.COMMON),
    /** Faixas largas. */
    BANDS("bands", 2, MutationRarity.UNCOMMON),
    /** Veios de mármore (turbulência). */
    MARBLE("marble", 1, MutationRarity.UNCOMMON),
    /** Rosetas: anéis com o centro na cor de fundo. */
    ROSETTES("rosettes", 1, MutationRarity.RARE),
    /** Rede reticulada, como as pítons. */
    RETICULATED("reticulated", 0, MutationRarity.RARE),
    /** Divisas em zigue-zague. */
    CHEVRONS("chevrons", 0, MutationRarity.UNCOMMON),
    /** Malhado: grandes manchas claras irregulares, como cavalos pampa. */
    PIEBALD("piebald", 0, MutationRarity.EPIC),
    /** Ocelos: "olhos" de pavão, anéis concêntricos com centro escuro. */
    OCELLI("ocelli", 1, MutationRarity.EPIC),
    /** Veios ramificados, como rachaduras ou raízes, ao longo do corpo. */
    VEINS("veins", 1, MutationRarity.RARE);

    public final String id;
    public final int dominance;
    public final MutationRarity rarity;

    PatternType(String id, int dominance, MutationRarity rarity) {
        this.id = id;
        this.dominance = dominance;
        this.rarity = rarity;
    }

    public static PatternType byId(String id) {
        for (PatternType p : values()) {
            if (p.id.equals(id)) {
                return p;
            }
        }
        return SOLID;
    }

    public static PatternType byOrdinal(int ordinal) {
        PatternType[] v = values();
        return ordinal >= 0 && ordinal < v.length ? v[ordinal] : SOLID;
    }

    public String translationKey() {
        return "poisondragons.pattern." + id;
    }
}
