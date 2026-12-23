package com.glitchcat.poisondragons.genetics;

import java.util.function.Function;

/**
 * Genes de liga/desliga (um alelo normal e um mutante): a raridade diz quanto o mutante surge e a herança diz quantos
 * alelos ele precisa para aparecer.
 */
public enum Trait {
    ALBINO("albino", MutationRarity.RARE, Inheritance.RECESSIVE, true, g -> g.albino),
    MELANISTIC("melanistic", MutationRarity.UNCOMMON, Inheritance.RECESSIVE, true, g -> g.melanistic),
    GLOW("glow", MutationRarity.RARE, Inheritance.RECESSIVE, true, g -> g.glow),
    CHROME("chrome", MutationRarity.EPIC, Inheritance.RECESSIVE, false, g -> g.chrome),
    LUMINOUS("luminous", MutationRarity.RARE, Inheritance.INCOMPLETE, false, g -> g.luminous),
    HETEROCHROMIA("heterochromia", MutationRarity.UNCOMMON, Inheritance.RECESSIVE, false, g -> g.heterochromia),
    FLUORESCENT_EYES("fluorescent_eyes", MutationRarity.RARE, Inheritance.RECESSIVE, false, g -> g.fluorescentEyes),
    /** Dominante: um alelo já projeta a mandíbula. */
    PROGNATHISM("prognathism", MutationRarity.COMMON, Inheritance.DOMINANT, false, g -> g.prognathism),
    GLOWING_BONES("glowing_bones", MutationRarity.RARE, Inheritance.RECESSIVE, false, g -> g.glowingBones),
    METALLIC_BONES("metallic_bones", MutationRarity.RARE, Inheritance.RECESSIVE, false, g -> g.metallicBones),
    /** Asas enormes: voa muito mais rápido. */
    TITAN_WINGS("titan_wings", MutationRarity.EPIC, Inheritance.RECESSIVE, false, g -> g.titanWings);

    /** Quantos alelos mutantes um gene precisa para aparecer. */
    public enum Inheritance {
        /** Um alelo basta. */
        DOMINANT("dominant"),
        /** Só com os dois. */
        RECESSIVE("recessive"),
        /** Um alelo dá metade do efeito; dois, o efeito inteiro. */
        INCOMPLETE("incomplete");

        public final String id;

        Inheritance(String id) {
            this.id = id;
        }

        public String translationKey() {
            return "poisondragons.inheritance." + id;
        }
    }

    public final String id;
    public final MutationRarity rarity;
    public final Inheritance inheritance;
    /** Gene de cor (muda pela chance de mutação das cores), não de forma do corpo. */
    public final boolean color;
    private final Function<DragonGenome, boolean[]> alleles;

    Trait(String id, MutationRarity rarity, Inheritance inheritance, boolean color, Function<DragonGenome, boolean[]> alleles) {
        this.id = id;
        this.rarity = rarity;
        this.inheritance = inheritance;
        this.color = color;
        this.alleles = alleles;
    }

    public boolean[] alleles(DragonGenome g) {
        return alleles.apply(g);
    }

    /** Quantos alelos mutantes o dragão tem (0, 1 ou 2). */
    public int copies(DragonGenome g) {
        boolean[] a = alleles(g);
        return (a[0] ? 1 : 0) + (a[1] ? 1 : 0);
    }

    /** Se aparece: dominante com um alelo, recessivo com dois, incompleto com qualquer um (veja {@link #copies}). */
    public boolean shows(DragonGenome g) {
        return shows(copies(g));
    }

    public boolean shows(int copies) {
        return inheritance == Inheritance.RECESSIVE ? copies == 2 : copies > 0;
    }

    public String translationKey() {
        return "poisondragons.dna.allele." + id;
    }
}
