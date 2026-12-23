package com.glitchcat.poisondragons.genetics;

import java.lang.reflect.Array;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * Leitura dos genes para o Verificador de DNA: para cada gene, os dois alelos (da mãe e do pai), o modo de herança, o
 * que aparece, de qual dos pais veio o que aparece, a chance que o filhote tinha de nascer assim (pelos genes dos pais,
 * quadro de Punnett) e se houve mutação. Também prevê as chances dos filhotes de um casal.
 * <p>
 * Código comum (só usa {@link Component}); a tela fica em {@code client.screen.DnaScreen}.
 */
public final class GeneTable {
    private GeneTable() {
    }

    /** Como o gene passa dos pais para o filhote. */
    public enum Mode {
        /** Os dois alelos se misturam (cores). */
        CODOMINANT("codominant"),
        /** Aparece o alelo mais forte; empate de alelos diferentes mostra os dois. */
        DOMINANCE("dominance"),
        /** Só aparece com dois alelos iguais. */
        RECESSIVE("recessive"),
        /** Um alelo mutante basta para aparecer. */
        DOMINANT("dominant"),
        /** Um alelo dá metade do efeito, dois dão o efeito inteiro. */
        INCOMPLETE("incomplete"),
        /** Média dos dois alelos. */
        ADDITIVE("additive"),
        /** Cada número mutante é dominante ou recessivo; dois mutantes da mesma força fazem a média. */
        COUNT("count"),
        /** Uma cabeça mostra o mais forte; com mais cabeças, cada uma mostra um alelo. */
        PER_HEAD("per_head");

        public final String id;

        Mode(String id) {
            this.id = id;
        }

        public String translationKey() {
            return "poisondragons.dna.mode." + id;
        }

        public String descriptionKey() {
            return "poisondragons.dna.mode." + id + ".desc";
        }
    }

    public enum Group {
        COLORS("colors"), PATTERN("pattern"), SURFACE("surface"), BODY("body"), MIND("mind");

        public final String id;

        Group(String id) {
            this.id = id;
        }

        public String translationKey() {
            return "poisondragons.dna.group." + id;
        }
    }

    /** De onde veio o que aparece. */
    public enum Source {
        MOTHER("mother"), FATHER("father"), BOTH("both"), BLEND("blend");

        public final String id;

        Source(String id) {
            this.id = id;
        }

        public String translationKey() {
            return "poisondragons.dna.source." + id;
        }
    }

    /**
     * Uma linha da tabela.
     *
     * @param chance chance (0..1) de nascer com o que aparece, pelos genes dos pais; NaN se os pais são desconhecidos
     */
    public record Row(Gene<?, ?> gene, Component mother, int motherColor, @Nullable String motherTag,
                      Component father, int fatherColor, @Nullable String fatherTag,
                      Component expressed, int expressedColor, Source source, float chance,
                      boolean motherMutated, boolean fatherMutated,
                      @Nullable MutationRarity motherRarity, @Nullable MutationRarity fatherRarity,
                      @Nullable MutationRarity expressedRarity) {
        public boolean mutated() {
            return motherMutated || fatherMutated;
        }
    }

    /** Um resultado possível de um cruzamento (raridade null quando não é mutação). */
    public record Outcome(Component label, int color, float chance, @Nullable MutationRarity rarity) {
    }

    /**
     * Um gene: como ler os alelos, como eles se expressam e como mostrar.
     *
     * @param <A> tipo do alelo
     * @param <P> tipo do que aparece (fenótipo)
     */
    public static final class Gene<A, P> {
        public final String id;
        public final Group group;
        public final Mode mode;
        /** O par de alelos no genoma: um arranjo de dois ({@code int[]}, {@code float[]}, {@code boolean[]} ou de enum). */
        private final Function<DragonGenome, Object> alleles;
        private final BiFunction<A, A, P> express;
        private final Function<A, Component> alleleLabel;
        private final Function<P, Component> phenoLabel;
        private final ToIntFunction<A> alleleColor;
        private final ToIntFunction<P> phenoColor;
        /** Etiqueta do alelo em relação ao outro ("dominant", "recessive", ...), ou null. */
        private final BiFunction<A, A, String> tag;
        /** Raridade de um alelo e do que aparece; null quando não é mutação (tipo selvagem, cores). */
        private Function<A, MutationRarity> alleleRarity = a -> null;
        private Function<P, MutationRarity> phenoRarity = p -> null;

        Gene(String id, Group group, Mode mode, Function<DragonGenome, Object> alleles, BiFunction<A, A, P> express,
             Function<A, Component> alleleLabel, Function<P, Component> phenoLabel, ToIntFunction<A> alleleColor,
             ToIntFunction<P> phenoColor, BiFunction<A, A, String> tag) {
            this.id = id;
            this.group = group;
            this.mode = mode;
            this.alleles = alleles;
            this.express = express;
            this.alleleLabel = alleleLabel;
            this.phenoLabel = phenoLabel;
            this.alleleColor = alleleColor;
            this.phenoColor = phenoColor;
            this.tag = tag;
        }

        Gene<A, P> rarity(Function<A, MutationRarity> allele, Function<P, MutationRarity> pheno) {
            this.alleleRarity = allele;
            this.phenoRarity = pheno;
            return this;
        }

        @SuppressWarnings("unchecked")
        private A allele(DragonGenome g, int i) {
            return (A) Array.get(alleles.apply(g), i);
        }

        /** Os dois alelos são diferentes (nas quantidades, bem diferentes). */
        public boolean mixed(DragonGenome g) {
            A a = allele(g, 0), b = allele(g, 1);
            return a instanceof Float x && b instanceof Float y ? Math.abs(x - y) > 0.15F : !a.equals(b);
        }

        /** Copia um alelo de um genoma para outro. Quem chama invalida o genoma que mudou. */
        public void transplant(DragonGenome from, int fromSlot, DragonGenome to, int toSlot) {
            Array.set(alleles.apply(to), toSlot, Array.get(alleles.apply(from), fromSlot));
        }

        public Component alleleLabel(DragonGenome g, int i) {
            return alleleLabel.apply(allele(g, i));
        }

        /** Cor do alelo (RGB), ou -1 se o gene não é de cor. */
        public int alleleColor(DragonGenome g, int i) {
            return alleleColor.applyAsInt(allele(g, i));
        }

        /** Raridade do alelo, se for mutação. */
        @Nullable
        public MutationRarity alleleRarity(DragonGenome g, int i) {
            return alleleRarity.apply(allele(g, i));
        }

        /** O que aparece com os dois alelos deste genoma. */
        public Component shownLabel(DragonGenome g) {
            return phenoLabel.apply(express.apply(allele(g, 0), allele(g, 1)));
        }

        public String translationKey() {
            return "poisondragons.dna.gene." + id;
        }

        public String descriptionKey() {
            return "poisondragons.dna.gene." + id + ".desc";
        }

        /** Linha deste gene para um genoma. */
        public Row row(DragonGenome g) {
            A a = allele(g, 0);
            A b = allele(g, 1);
            P p = express.apply(a, b);
            Source source;
            if (Objects.equals(a, b)) {
                source = Source.BOTH;
            } else {
                boolean fromA = Objects.equals(express.apply(a, a), p);
                boolean fromB = Objects.equals(express.apply(b, b), p);
                source = fromA && !fromB ? Source.MOTHER : fromB && !fromA ? Source.FATHER : Source.BLEND;
            }
            float chance = Float.NaN;
            boolean mutA = false;
            boolean mutB = false;
            DragonGenome mother = g.mother();
            DragonGenome father = g.father();
            if (mother != null && father != null) {
                A m0 = allele(mother, 0);
                A m1 = allele(mother, 1);
                A f0 = allele(father, 0);
                A f1 = allele(father, 1);
                int hits = 0;
                for (A m : List.of(m0, m1)) {
                    for (A f : List.of(f0, f1)) {
                        if (Objects.equals(express.apply(m, f), p)) {
                            hits++;
                        }
                    }
                }
                chance = hits / 4F;
                mutA = !Objects.equals(a, m0) && !Objects.equals(a, m1);
                mutB = !Objects.equals(b, f0) && !Objects.equals(b, f1);
            }
            return new Row(this, alleleLabel.apply(a), alleleColor.applyAsInt(a), tag.apply(a, b),
                    alleleLabel.apply(b), alleleColor.applyAsInt(b), tag.apply(b, a),
                    phenoLabel.apply(p), phenoColor.applyAsInt(p), source, chance, mutA, mutB,
                    alleleRarity.apply(a), alleleRarity.apply(b), phenoRarity.apply(p));
        }

        /** Chances de cada resultado nos filhotes de mãe × pai (sem contar mutações). */
        public List<Outcome> predict(DragonGenome mother, DragonGenome father) {
            Map<P, Integer> counts = new LinkedHashMap<>();
            for (int i = 0; i < 2; i++) {
                for (int j = 0; j < 2; j++) {
                    P p = express.apply(allele(mother, i), allele(father, j));
                    counts.merge(p, 1, Integer::sum);
                }
            }
            List<Outcome> out = new ArrayList<>();
            counts.entrySet().stream()
                    .sorted((x, y) -> Integer.compare(y.getValue(), x.getValue()))
                    .forEach(e -> out.add(new Outcome(phenoLabel.apply(e.getKey()), phenoColor.applyAsInt(e.getKey()), e.getValue() / 4F,
                            phenoRarity.apply(e.getKey()))));
            return out;
        }
    }

    // ------------------------------------------------------------------------------------------------ genes

    /** Dois formatos de chifre ordenados (o segundo é null quando só um aparece). */
    public record HornPair(HornShape a, @Nullable HornShape b) {
        static HornPair of(HornShape x, HornShape y) {
            if (x == y) {
                return new HornPair(x, null);
            }
            if (x.dominance == y.dominance) {
                return x.ordinal() < y.ordinal() ? new HornPair(x, y) : new HornPair(y, x);
            }
            return new HornPair(y.dominance > x.dominance ? y : x, null);
        }

        Component label() {
            Component first = Component.translatable(a.translationKey());
            return b == null ? first : first.copy().append(" + ").append(Component.translatable(b.translationKey()));
        }
    }

    public static final List<Gene<?, ?>> GENES = new ArrayList<>();

    static {
        color("primary", g -> g.primary);
        color("secondary", g -> g.secondary);
        color("pattern_color", g -> g.patternColor);
        color("eye", g -> g.eye);
        trait(Trait.HETEROCHROMIA, Group.COLORS);
        trait(Trait.FLUORESCENT_EYES, Group.COLORS);
        color("horn", g -> g.horn);
        color("gradient", g -> g.gradient);
        quantity("gradient_strength", Group.COLORS, g -> g.gradientStrength);

        GENES.add(new Gene<PatternType, PatternType>("pattern", Group.PATTERN, Mode.DOMINANCE, g -> g.pattern,
                (a, b) -> b.dominance > a.dominance ? b : a,
                p -> Component.translatable(p.translationKey()), p -> Component.translatable(p.translationKey()),
                p -> -1, p -> -1, (a, b) -> dominanceTag(a.dominance, b.dominance, a == b))
                .rarity(GeneTable::patternRarity, GeneTable::patternRarity));
        quantity("density", Group.PATTERN, g -> g.density);
        quantity("scale", Group.PATTERN, g -> g.scale);
        quantity("contrast", Group.PATTERN, g -> g.contrast);
        quantity("countershade", Group.PATTERN, g -> g.countershade);

        GENES.add(new Gene<Covering, Covering>("covering", Group.SURFACE, Mode.RECESSIVE, g -> g.covering,
                Covering::express,
                c -> Component.translatable(c.translationKey()), c -> Component.translatable(c.translationKey()),
                c -> -1, c -> -1,
                (a, b) -> a == b ? null : a == Covering.SCALES ? "dominant" : b == Covering.SCALES ? "recessive" : "codominant")
                .rarity(c -> c == Covering.SCALES ? null : c.rarity, c -> c == Covering.SCALES ? null : c.rarity));
        trait(Trait.ALBINO, Group.SURFACE);
        trait(Trait.MELANISTIC, Group.SURFACE);
        trait(Trait.GLOW, Group.SURFACE);
        trait(Trait.CHROME, Group.SURFACE);
        GENES.add(new Gene<Boolean, Integer>("luminous", Group.SURFACE, Mode.INCOMPLETE, g -> g.luminous,
                (a, b) -> (a ? 1 : 0) + (b ? 1 : 0),
                a -> Component.translatable(a ? "poisondragons.dna.allele.luminous" : "poisondragons.dna.allele.normal"),
                p -> Component.translatable("poisondragons.dna.luminous." + p),
                a -> -1, p -> -1, (a, b) -> a == b ? null : "partial")
                .rarity(a -> a ? Trait.LUMINOUS.rarity : null, p -> p > 0 ? Trait.LUMINOUS.rarity : null));

        count(CountGene.WINGS);
        trait(Trait.TITAN_WINGS, Group.BODY);
        quantity("wing_size_b", Group.BODY, g -> g.wingSizeB);
        quantity("wing_size_c", Group.BODY, g -> g.wingSizeC);
        GENES.add(new Gene<HornShape, HornPair>("horn_shape", Group.BODY, Mode.DOMINANCE, g -> g.hornShape,
                HornPair::of,
                h -> Component.translatable(h.translationKey()), HornPair::label,
                h -> -1, p -> -1, (a, b) -> dominanceTag(a.dominance, b.dominance, a == b))
                .rarity(h -> h == HornShape.CLASSIC ? null : h.rarity, p -> rarest(p.a(), p.b())));
        quantity("horn_size", Group.BODY, g -> g.hornSize);
        GENES.add(new Gene<BoneMaterial, List<BoneMaterial>>("bones", Group.BODY, Mode.DOMINANCE, g -> g.bones,
                (a, b) -> List.of(BoneMaterial.express(a, b)),
                m -> Component.translatable(m.translationKey()), GeneTable::bones,
                m -> m.color, p -> p.get(0).color,
                (a, b) -> a == b ? null : a == BoneMaterial.BONE ? "dominant" : b == BoneMaterial.BONE ? "recessive" : "codominant")
                .rarity(m -> m == BoneMaterial.BONE ? null : m.rarity, p -> {
                    MutationRarity best = null;
                    for (BoneMaterial m : p) {
                        if (m != BoneMaterial.BONE && (best == null || m.rarity.ordinal() > best.ordinal())) {
                            best = m.rarity;
                        }
                    }
                    return best;
                }));
        trait(Trait.GLOWING_BONES, Group.BODY);
        trait(Trait.METALLIC_BONES, Group.BODY);
        count(CountGene.EYES);
        count(CountGene.LEGS);
        count(CountGene.TAILS);
        count(CountGene.FORKS);
        count(CountGene.HEADS);
        trait(Trait.PROGNATHISM, Group.BODY);
        GENES.add(new Gene<DragonRank, DragonRank>("rank", Group.BODY, Mode.RECESSIVE, g -> g.rank,
                DragonRank::express,
                r -> Component.translatable(r.translationKey()), r -> Component.translatable(r.translationKey()),
                r -> -1, r -> -1, (a, b) -> dominanceTag(-a.ordinal(), -b.ordinal(), a == b))
                .rarity(r -> r == DragonRank.NONE ? null : r.rarity, r -> r == DragonRank.NONE ? null : r.rarity));

        GENES.add(new Gene<Temperament, Temperament>("temperament", Group.MIND, Mode.PER_HEAD, g -> g.temperament,
                (a, b) -> b.dominance > a.dominance ? b : a,
                t -> Component.translatable(t.translationKey()), t -> Component.translatable(t.translationKey()),
                t -> -1, t -> -1, (a, b) -> dominanceTag(a.dominance, b.dominance, a == b)));
    }

    private static Component bones(List<BoneMaterial> shown) {
        Component first = Component.translatable(shown.get(0).translationKey());
        return shown.size() == 1 ? first : first.copy().append(" + ").append(Component.translatable(shown.get(1).translationKey()));
    }

    private static void color(String id, Function<DragonGenome, Object> allele) {
        GENES.add(new Gene<Integer, Integer>(id, Group.COLORS, Mode.CODOMINANT, allele,
                (a, b) -> ColorMath.mix(a, b, 0.5F),
                c -> Component.literal(ColorMath.hex(c)), c -> Component.literal(ColorMath.hex(c)),
                c -> c & 0xFFFFFF, c -> c & 0xFFFFFF, (a, b) -> null));
    }

    private static void quantity(String id, Group group, Function<DragonGenome, Object> allele) {
        GENES.add(new Gene<Float, Float>(id, group, Mode.ADDITIVE, allele,
                (a, b) -> (a + b) * 0.5F,
                v -> percent(v), v -> percent(v), v -> -1, v -> -1, (a, b) -> null));
    }

    /** Gene de liga/desliga: recessivo (precisa dos dois alelos) ou dominante (um basta). */
    private static void trait(Trait t, Group group) {
        boolean dominant = t.inheritance == Trait.Inheritance.DOMINANT;
        GENES.add(new Gene<Boolean, Boolean>(t.id, group, dominant ? Mode.DOMINANT : Mode.RECESSIVE, g -> t.alleles(g),
                (a, b) -> t.shows((a ? 1 : 0) + (b ? 1 : 0)),
                a -> Component.translatable(a ? t.translationKey() : "poisondragons.dna.allele.normal"),
                p -> Component.translatable(p ? t.translationKey() : "poisondragons.dna.allele.normal"),
                a -> -1, p -> -1, (a, b) -> a == b ? null : a == dominant ? "dominant" : "recessive")
                .rarity(a -> a ? t.rarity : null, p -> p ? t.rarity : null));
    }

    private static void count(CountGene gene) {
        GENES.add(new Gene<Integer, Integer>(gene.id, Group.BODY, Mode.COUNT, g -> gene.alleles(g),
                gene::express,
                v -> Component.literal(String.valueOf(v)), v -> Component.literal(String.valueOf(v)),
                v -> -1, v -> -1, (a, b) -> a == b ? null : dominanceTag(gene.strength(a), gene.strength(b), false))
                .rarity(v -> v == gene.wild ? null : gene.rarity(v), v -> v == gene.wild ? null : gene.rarity(v)));
    }

    @Nullable
    private static MutationRarity patternRarity(PatternType p) {
        return p == PatternType.SOLID ? null : p.rarity;
    }

    @Nullable
    private static MutationRarity rarest(HornShape a, @Nullable HornShape b) {
        MutationRarity ra = a == HornShape.CLASSIC ? null : a.rarity;
        MutationRarity rb = b == null || b == HornShape.CLASSIC ? null : b.rarity;
        if (ra == null) {
            return rb;
        }
        return rb == null || ra.ordinal() >= rb.ordinal() ? ra : rb;
    }

    private static Component percent(float v) {
        return Component.literal(Math.round(v * 100F) + "%");
    }

    @Nullable
    private static String dominanceTag(int self, int other, boolean same) {
        if (same) {
            return null;
        }
        return self > other ? "dominant" : self < other ? "recessive" : "codominant";
    }

    // ------------------------------------------------------------------------------------------------ API

    @Nullable
    public static Gene<?, ?> byId(String id) {
        for (Gene<?, ?> gene : GENES) {
            if (gene.id.equals(id)) {
                return gene;
            }
        }
        return null;
    }

    /** Todas as linhas de um genoma, na ordem dos grupos. */
    public static List<Row> rows(DragonGenome g) {
        List<Row> out = new ArrayList<>();
        for (Gene<?, ?> gene : GENES) {
            out.add(gene.row(g));
        }
        return out;
    }

    /** Quantos genes do filhote têm um alelo que nenhum dos pais tinha (mutações). */
    public static int mutationCount(DragonGenome g) {
        int n = 0;
        for (Row r : rows(g)) {
            if (r.mutated()) {
                n++;
            }
        }
        return n;
    }

    /** Se os dois podem ter filhotes juntos (mesmo tipo). */
    public static boolean compatible(DragonGenome a, DragonGenome b) {
        return Objects.equals(a.dragonType, b.dragonType);
    }
}
