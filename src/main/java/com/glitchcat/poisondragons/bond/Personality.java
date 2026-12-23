package com.glitchcat.poisondragons.bond;

import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.Temperament;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * O jeito de ser de um dragão com o dono, calculado do genoma: os dois alelos de temperamento (o dominante pesa mais), a
 * inclinação da espécie e um toque próprio de cada indivíduo (a semente do genoma). Dois irmãos com os mesmos
 * temperamentos ainda saem diferentes, e o filhote puxa aos pais.
 *
 * @param mood      temperamento dominante
 * @param shade     o outro alelo, que aparece em segundo plano
 * @param traits    seis traços de 0 a 1, na ordem de {@link Trait}
 * @param favorite  o jeito preferido de mostrar carinho
 * @param quirks    uma ou duas manias, a principal primeiro
 */
public record Personality(Temperament mood, Temperament shade, float[] traits, Gesture favorite, float[] weights,
                          List<Quirk> quirks) {

    /** Traços psicológicos. Cada um tem uma palavra para quando é muito alto e outra para quando é muito baixo. */
    public enum Trait {
        /** Procura o dono com mais ou menos frequência. */
        AFFECTION("cuddly", "aloof"),
        /** Brinca e pula, ou prefere deitar junto. */
        ENERGY("energetic", "lazy"),
        /** Se ofende quando outro dragão ganha a atenção. */
        JEALOUSY("possessive", "easygoing"),
        /** Traz presentes. */
        GENEROSITY("generous", "stingy"),
        /** Monta guarda. */
        VIGILANCE("watchful", "careless"),
        /** Com que velocidade a amizade cresce. */
        TRUST("trusting", "wary");

        public final String high;
        public final String low;

        Trait(String high, String low) {
            this.high = high;
            this.low = low;
        }
    }

    private static final Trait[] TRAITS = Trait.values();
    private static final Gesture[] GESTURES = Gesture.values();

    public boolean has(Quirk q) {
        return quirks.contains(q);
    }

    public float affection() {
        return traits[0];
    }

    public float energy() {
        return traits[1];
    }

    public float jealousy() {
        return traits[2];
    }

    public float generosity() {
        return traits[3];
    }

    public float vigilance() {
        return traits[4];
    }

    /** Multiplica a amizade ganha: de 0,7 (arisco) a 1,3 (confiante). */
    public float trustFactor() {
        return 0.7F + 0.6F * traits[5];
    }

    /** Peso do gesto no sorteio do que fazer. */
    public float weight(Gesture g) {
        return weights[g.ordinal()];
    }

    /** As palavras que descrevem o dragão: os traços mais marcantes, no máximo três. */
    public List<String> words() {
        List<Trait> marked = new ArrayList<>();
        for (Trait t : TRAITS) {
            if (Math.abs(traits[t.ordinal()] - 0.5F) >= 0.17F) {
                marked.add(t);
            }
        }
        marked.sort((a, b) -> Float.compare(Math.abs(traits[b.ordinal()] - 0.5F), Math.abs(traits[a.ordinal()] - 0.5F)));
        List<String> out = new ArrayList<>();
        for (Trait t : marked.subList(0, Math.min(3, marked.size()))) {
            out.add(traits[t.ordinal()] > 0.5F ? t.high : t.low);
        }
        return out;
    }

    public static Personality of(DragonGenome genome) {
        Temperament a = genome.temperament[0];
        Temperament b = genome.temperament[1];
        Temperament mood = b.dominance > a.dominance ? b : a;
        Temperament shade = mood == a ? b : a;
        float[] m = leaning(mood);
        float[] s = leaning(shade);
        float[] k = species(genome.dragonType);
        Random r = new Random(genome.seed ^ 0x6A09E667F3BCC909L);
        float[] traits = new float[TRAITS.length];
        for (int i = 0; i < traits.length; i++) {
            float own = (r.nextFloat() * 2F - 1F) * 0.14F;
            traits[i] = Mth.clamp(0.5F + 0.32F * m[i] + 0.12F * s[i] + 0.16F * k[i] + own, 0F, 1F);
        }
        float[] weights = new float[GESTURES.length];
        weights[Gesture.NUZZLE.ordinal()] = 0.7F + 1.8F * traits[0];
        weights[Gesture.LICK.ordinal()] = 0.2F + 1.8F * traits[0];
        weights[Gesture.GIFT.ordinal()] = 2.6F * traits[3];
        weights[Gesture.GUARD.ordinal()] = 2.4F * traits[4];
        weights[Gesture.CURL.ordinal()] = 2.2F * (1F - traits[1]);
        weights[Gesture.PLAY.ordinal()] = 2.4F * traits[1];
        weights[Gesture.SHELTER.ordinal()] = 0.6F * traits[0] + 1.2F * traits[4];
        habit(genome.dragonType, weights);
        Gesture favorite = Gesture.NUZZLE;
        float best = -1F;
        for (Gesture g : GESTURES) {
            if (g.affection) {
                float w = weights[g.ordinal()] * (0.55F + 0.9F * r.nextFloat());
                if (w > best) {
                    best = w;
                    favorite = g;
                }
            }
        }
        weights[favorite.ordinal()] = weights[favorite.ordinal()] * 2.5F + 0.8F;
        return new Personality(mood, shade, traits, favorite, weights, Quirk.of(mood, shade, genome.dragonType, genome.seed));
    }

    /** Carinho, energia, ciúme, generosidade, vigilância e confiança de cada temperamento, de -1 a 1. */
    private static float[] leaning(Temperament t) {
        return switch (t) {
            case AGGRESSIVE -> new float[]{-0.3F, 0.3F, 0.4F, -0.1F, 1.0F, -0.3F};
            case CALM -> new float[]{0.2F, -0.4F, -0.7F, 0.1F, 0.2F, 0.3F};
            case CURIOUS -> new float[]{0.1F, 0.3F, -0.1F, 1.0F, -0.1F, 0.2F};
            case TIMID -> new float[]{-0.4F, -0.2F, -0.2F, 0.1F, -0.4F, -0.6F};
            case SLEEPY -> new float[]{0.1F, -1.0F, -0.4F, -0.2F, -0.5F, 0.0F};
            case PLAYFUL -> new float[]{0.3F, 0.8F, 0.0F, 0.3F, -0.3F, 0.4F};
            case NEEDY -> new float[]{1.0F, 0.1F, 0.5F, 0.1F, 0.0F, 0.6F};
            case JEALOUS -> new float[]{0.5F, 0.1F, 1.0F, 0.2F, 0.4F, 0.0F};
            case GRUMPY -> new float[]{-0.9F, -0.4F, 0.4F, -0.4F, 0.4F, -0.8F};
            case EXCITED -> new float[]{0.6F, 1.0F, 0.0F, 0.2F, 0.0F, 0.7F};
        };
    }

    /** A inclinação da espécie nos mesmos seis traços. */
    private static float[] species(String type) {
        return switch (type) {
            case WildGenomes.FIRE -> new float[]{0.0F, 0.3F, 0.3F, -0.1F, 0.6F, 0.0F};
            case WildGenomes.ICE -> new float[]{0.0F, -0.6F, -0.3F, 0.0F, 0.4F, 0.0F};
            case WildGenomes.LIGHTNING -> new float[]{0.1F, 1.0F, 0.0F, 0.2F, -0.2F, 0.1F};
            case WildGenomes.POISON -> new float[]{-0.1F, 0.1F, 0.7F, 0.4F, 0.0F, -0.4F};
            case WildGenomes.SCULK -> new float[]{-0.4F, -0.3F, 0.0F, -0.2F, 1.0F, -0.3F};
            case WildGenomes.WATER -> new float[]{0.4F, 0.4F, -0.4F, 0.6F, -0.1F, 0.5F};
            case WildGenomes.BACTERIA -> new float[]{1.0F, 0.0F, 0.5F, 0.1F, -0.2F, 0.3F};
            case WildGenomes.GHOST -> new float[]{0.0F, -0.4F, -0.2F, 0.8F, 0.4F, -0.2F};
            case WildGenomes.WIND -> new float[]{0.3F, 0.7F, -0.4F, 0.4F, 0.1F, 0.4F};
            case WildGenomes.END -> new float[]{-0.2F, 0.2F, 0.4F, 0.6F, 0.5F, -0.2F};
            default -> new float[6];
        };
    }

    /** Manias da espécie: gestos que ela faz mais que as outras. */
    private static void habit(String type, float[] w) {
        switch (type) {
            case WildGenomes.FIRE -> w[Gesture.NUZZLE.ordinal()] += 0.8F;
            case WildGenomes.ICE -> w[Gesture.CURL.ordinal()] += 0.8F;
            case WildGenomes.LIGHTNING -> w[Gesture.PLAY.ordinal()] += 0.9F;
            case WildGenomes.POISON -> w[Gesture.LICK.ordinal()] += 0.8F;
            case WildGenomes.SCULK -> w[Gesture.GUARD.ordinal()] += 0.9F;
            case WildGenomes.WATER -> w[Gesture.SHELTER.ordinal()] += 0.6F;
            case WildGenomes.BACTERIA -> w[Gesture.LICK.ordinal()] += 1.1F;
            case WildGenomes.GHOST -> w[Gesture.GIFT.ordinal()] += 0.9F;
            case WildGenomes.END -> w[Gesture.GIFT.ordinal()] += 0.8F;
            case WildGenomes.WIND -> w[Gesture.NUZZLE.ordinal()] += 0.7F;
            default -> {
            }
        }
    }
}
