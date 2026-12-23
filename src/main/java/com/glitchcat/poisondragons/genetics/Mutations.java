package com.glitchcat.poisondragons.genetics;

import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Todas as mutações (alelos mutantes) com a raridade e a herança de cada uma: de onde saem os alelos escondidos dos
 * selvagens e a lista "mutações deste dragão" do Verificador de DNA.
 */
public final class Mutations {
    private Mutations() {
    }

    /**
     * Um alelo mutante que um selvagem pode carregar.
     *
     * @param inheritance "dominant", "recessive" ou "incomplete"
     * @param allowed     se o genoma pode receber este alelo (o dragão de sculk já tem a pele de sculk, por exemplo)
     * @param apply       põe o alelo na posição dada (0 = da mãe, 1 = do pai)
     */
    public record Option(String gene, Component label, MutationRarity rarity, String inheritance, Predicate<DragonGenome> allowed,
                         Apply apply) {
    }

    @FunctionalInterface
    public interface Apply {
        void to(DragonGenome g, int slot, RandomSource r);
    }

    /** Uma mutação que o dragão tem: aparece ou está escondida (portador). */
    public record Found(Component label, MutationRarity rarity, String inheritance, boolean shown) {
    }

    public static final List<Option> OPTIONS = new ArrayList<>();

    static {
        for (CountGene gene : CountGene.values()) {
            for (int v : gene.mutants()) {
                OPTIONS.add(new Option(gene.id, countLabel(gene, v), gene.rarity(v), gene.dominant(v) ? "dominant" : "recessive",
                        g -> true, (g, i, r) -> gene.alleles(g)[i] = v));
            }
        }
        for (HornShape h : HornShape.values()) {
            if (h != HornShape.CLASSIC) {
                OPTIONS.add(new Option("horn_shape", hornLabel(h), h.rarity, h.dominant() ? "dominant" : "recessive",
                        g -> true, (g, i, r) -> g.hornShape[i] = h));
            }
        }
        for (Covering c : new Covering[]{Covering.FUR, Covering.FEATHERS, Covering.SCULK}) {
            // no dragão de sculk a pele de sculk é a selvagem, e as escamas dominam: o portador nasceria diferente
            OPTIONS.add(new Option("covering", Component.translatable(c.translationKey()), c.rarity, "recessive",
                    g -> g.covering[0] == Covering.SCALES, (g, i, r) -> g.covering[i] = c));
        }
        for (BoneMaterial m : BoneMaterial.MUTANTS) {
            OPTIONS.add(new Option("bones", boneLabel(m), m.rarity, "recessive", g -> true, (g, i, r) -> g.bones[i] = m));
        }
        for (DragonRank k : DragonRank.values()) {
            if (k != DragonRank.NONE) {
                OPTIONS.add(new Option("rank", Component.translatable(k.translationKey()), k.rarity, "recessive", g -> true, (g, i, r) -> g.rank[i] = k));
            }
        }
        for (Trait t : Trait.values()) {
            if (t.color) {
                continue; // albino, melânico e brilho têm a chance própria (wildCarrierChance)
            }
            boolean bones = t == Trait.GLOWING_BONES || t == Trait.METALLIC_BONES;
            OPTIONS.add(new Option(t.id, Component.translatable(t.translationKey()), t.rarity, t.inheritance.id, g -> true, (g, i, r) -> {
                t.alleles(g)[i] = true;
                if (bones && g.bones[i] == BoneMaterial.BONE) {
                    // os genes que só aparecem em ossos cristalizados vêm junto com um alelo deles
                    g.bones[i] = BoneMaterial.random(r);
                }
            }));
        }
    }

    /** Uma mutação sorteada pela raridade, entre as que o genoma aceita. */
    public static Option random(DragonGenome g, RandomSource r) {
        List<Option> ok = OPTIONS.stream().filter(o -> o.allowed().test(g)).toList();
        return MutationRarity.pick(ok, Option::rarity, r);
    }

    /** As mutações deste dragão: as que aparecem e as escondidas (um alelo recessivo que não aparece). */
    public static List<Found> of(DragonGenome g) {
        List<Found> out = new ArrayList<>();
        for (CountGene gene : CountGene.values()) {
            int[] a = gene.alleles(g);
            int shown = gene.express(a[0], a[1]);
            if (shown != gene.wild) {
                out.add(new Found(countLabel(gene, shown), gene.rarity(shown), inheritance(gene, a, shown), true));
            }
            for (int i = 0; i < 2; i++) {
                if (a[i] != gene.wild && a[i] != shown && (i == 0 || a[1] != a[0])) {
                    out.add(new Found(countLabel(gene, a[i]), gene.rarity(a[i]), gene.dominant(a[i]) ? "dominant" : "recessive", false));
                }
            }
        }
        HornShape[] horns = g.expressedHorns();
        for (HornShape h : horns) {
            if (h != HornShape.CLASSIC) {
                out.add(new Found(hornLabel(h), h.rarity, h.dominant() ? "dominant" : "recessive", true));
            }
        }
        for (int i = 0; i < 2; i++) {
            HornShape h = g.hornShape[i];
            if (h != HornShape.CLASSIC && !List.of(horns).contains(h) && (i == 0 || g.hornShape[1] != g.hornShape[0])) {
                out.add(new Found(hornLabel(h), h.rarity, "recessive", false));
            }
        }
        boolean sculk = WildGenomes.SCULK.equals(g.dragonType);
        Covering cover = g.expressedCovering();
        if (cover != Covering.SCALES && !(sculk && cover == Covering.SCULK)) {
            out.add(new Found(Component.translatable(cover.translationKey()), cover.rarity, "recessive", true));
        }
        if (cover == Covering.SCALES) {
            for (int i = 0; i < 2; i++) {
                Covering c = g.covering[i];
                if (c != Covering.SCALES && (i == 0 || g.covering[1] != g.covering[0])) {
                    out.add(new Found(Component.translatable(c.translationKey()), c.rarity, "recessive", false));
                }
            }
        }
        if (g.hasCrystalBones()) {
            for (BoneMaterial m : g.expressedBones()) {
                out.add(new Found(boneLabel(m), m.rarity, "recessive", true));
            }
        } else {
            for (int i = 0; i < 2; i++) {
                BoneMaterial m = g.bones[i];
                if (m != BoneMaterial.BONE && (i == 0 || g.bones[1] != g.bones[0])) {
                    out.add(new Found(boneLabel(m), m.rarity, "recessive", false));
                }
            }
        }
        DragonRank rank = g.rank();
        if (rank != DragonRank.NONE) {
            out.add(new Found(Component.translatable(rank.translationKey()), rank.rarity, "recessive", true));
        }
        DragonRank hidden = g.rank[0] == rank ? g.rank[1] : g.rank[0];
        if (hidden != rank) {
            out.add(new Found(Component.translatable(hidden.translationKey()), hidden.rarity, "recessive", false));
        }
        for (Trait t : Trait.values()) {
            int copies = t.copies(g);
            if (copies > 0) {
                boolean shown = t.shows(copies) && (t != Trait.GLOWING_BONES && t != Trait.METALLIC_BONES || g.hasCrystalBones());
                Component label = t == Trait.LUMINOUS ? Component.translatable("poisondragons.dna.luminous." + copies)
                        : Component.translatable(t.translationKey());
                out.add(new Found(label, t.rarity, t.inheritance.id, shown));
            }
        }
        PatternType pattern = g.expressedPattern();
        if (pattern != PatternType.SOLID) {
            out.add(new Found(patternLabel(pattern), pattern.rarity, pattern.dominance > PatternType.SOLID.dominance ? "dominant" : "recessive", true));
        }
        if (g.carriesHiddenPattern() && g.hiddenPattern() != PatternType.SOLID) {
            out.add(new Found(patternLabel(g.hiddenPattern()), g.hiddenPattern().rarity, "recessive", false));
        }
        out.sort((x, y) -> x.shown() != y.shown() ? (x.shown() ? -1 : 1) : Integer.compare(y.rarity().ordinal(), x.rarity().ordinal()));
        return out;
    }

    /** A raridade mais alta que aparece no dragão, ou null se ele não mostra nenhuma mutação. */
    public static MutationRarity highestShown(DragonGenome g) {
        MutationRarity best = null;
        for (Found f : of(g)) {
            if (f.shown() && (best == null || f.rarity().ordinal() > best.ordinal())) {
                best = f.rarity();
            }
        }
        return best;
    }

    private static String inheritance(CountGene gene, int[] a, int shown) {
        if (a[0] != a[1] && a[0] != shown && a[1] != shown) {
            return "codominant";
        }
        return gene.dominant(shown) ? "dominant" : "recessive";
    }

    static Component countLabel(CountGene gene, int v) {
        return Component.translatable("poisondragons.mutation." + gene.id, gene == CountGene.WINGS ? v * 2 : v);
    }

    static Component hornLabel(HornShape h) {
        return Component.translatable("poisondragons.mutation.horns", Component.translatable(h.translationKey()));
    }

    static Component boneLabel(BoneMaterial m) {
        return Component.translatable("poisondragons.mutation.bones", Component.translatable(m.translationKey()));
    }

    static Component patternLabel(PatternType p) {
        return Component.translatable("poisondragons.mutation.pattern", Component.translatable(p.translationKey()));
    }
}
