package com.glitchcat.poisondragons.bond;

import com.glitchcat.poisondragons.genetics.Temperament;
import com.glitchcat.poisondragons.genetics.WildGenomes;

import java.util.List;
import java.util.Random;

/**
 * As manias: o que um dragão domesticado faz por conta própria ({@link QuirkBrain}). Cada um tem uma, e alguns têm duas. Vêm dos
 * alelos de temperamento, da espécie e da semente do genoma, então o filhote puxa aos pais e a mania nunca muda.
 */
public enum Quirk {
    /** Espera onde viu o dono pela última vez e faz festa dobrada na volta. */
    HOMESICK("homesick"),
    /** Faz o ninho a até 125 blocos da cama do dono e dorme nele. */
    NESTER("nester"),
    /** Tira cochilos de dia. */
    LAZY("sleepyhead"),
    /** Escolhe outro dragão do dono e vive ao lado dele. */
    COMPANION("companion"),
    /** Expulsa monstros e dragões selvagens de perto de casa e bufa para estranhos. */
    TERRITORIAL("territorial"),
    /** Foge de quem não conhece, para trás do dono. */
    SHY("shy"),
    /** Come o que achar no chão, e comida vale o dobro para a amizade. */
    GLUTTON("glutton"),
    /** Sai para explorar e volta com um achado. */
    EXPLORER("explorer"),
    /** Defende o dono ferido, qualquer que seja a ordem (menos sentado). */
    PROTECTIVE("protective"),
    /** Só dorme bem enrolado no dono; crescido, pega-o pela gola e o leva para dormir no ninho. */
    CUDDLER("cuddler");

    private static final Quirk[] VALUES = values();

    public final String id;

    Quirk(String id) {
        this.id = id;
    }

    public String translationKey() {
        return "poisondragons.quirk." + this.id;
    }

    static List<Quirk> of(Temperament mood, Temperament shade, String species, long seed) {
        Random r = new Random(seed ^ 0x3C6EF372FE94F82BL);
        float[] score = new float[VALUES.length];
        Quirk first = null, second = null;
        for (Quirk q : VALUES) {
            if (q == CUDDLER) {
                continue; // veio depois: só ocupa a vaga da segunda mania, para ninguém perder as que já tinha
            }
            score[q.ordinal()] = 0.6F * q.leaning(mood) + 0.3F * q.leaning(shade) + (q == ofSpecies(species) ? 0.22F : 0F) + 0.55F * r.nextFloat();
            if (first == null || score[q.ordinal()] > score[first.ordinal()]) {
                first = q;
            }
        }
        for (Quirk q : VALUES) {
            if (q != first && q != CUDDLER && !q.clashes(first) && score[q.ordinal()] > 0.6F && (second == null || score[q.ordinal()] > score[second.ordinal()])) {
                second = q;
            }
        }
        if (second == null && 0.6F * CUDDLER.leaning(mood) + 0.3F * CUDDLER.leaning(shade) + 0.75F * r.nextFloat() > 0.6F) {
            second = CUDDLER;
        }
        return second == null ? List.of(first) : List.of(first, second);
    }

    private boolean clashes(Quirk other) {
        return bold(this) && other == SHY || this == SHY && bold(other) || this == LAZY && other == EXPLORER || this == EXPLORER && other == LAZY;
    }

    private static boolean bold(Quirk q) {
        return q == TERRITORIAL || q == PROTECTIVE;
    }

    private float leaning(Temperament t) {
        if (this == CUDDLER) {
            return switch (t) {
                case NEEDY -> 1F;
                case SLEEPY -> 0.6F;
                case TIMID, JEALOUS -> 0.5F;
                case CALM -> 0.4F;
                case PLAYFUL -> 0.3F;
                default -> 0F;
            };
        }
        return switch (t) {
            case AGGRESSIVE -> this == TERRITORIAL ? 1F : this == PROTECTIVE ? 0.6F : 0F;
            case CALM -> this == NESTER ? 0.8F : this == LAZY || this == COMPANION ? 0.4F : 0F;
            case CURIOUS -> this == EXPLORER ? 1F : 0F;
            case TIMID -> this == SHY ? 1F : this == HOMESICK ? 0.4F : 0F;
            case SLEEPY -> this == LAZY ? 1F : this == NESTER ? 0.4F : 0F;
            case PLAYFUL -> this == COMPANION ? 0.8F : this == EXPLORER || this == GLUTTON ? 0.4F : 0F;
            case NEEDY -> this == HOMESICK ? 1F : this == COMPANION ? 0.4F : 0F;
            case JEALOUS -> this == HOMESICK ? 0.6F : this == PROTECTIVE ? 0.7F : 0F;
            case GRUMPY -> this == TERRITORIAL ? 0.8F : this == LAZY || this == NESTER ? 0.4F : 0F;
            case EXCITED -> this == GLUTTON ? 0.8F : this == EXPLORER || this == COMPANION ? 0.4F : 0F;
        };
    }

    private static Quirk ofSpecies(String type) {
        return switch (type) {
            case WildGenomes.FIRE, WildGenomes.SCULK -> TERRITORIAL;
            case WildGenomes.ICE -> LAZY;
            case WildGenomes.POISON -> GLUTTON;
            case WildGenomes.WATER -> COMPANION;
            case WildGenomes.BACTERIA -> HOMESICK;
            case WildGenomes.GHOST -> SHY;
            case WildGenomes.LIGHTNING, WildGenomes.WIND -> EXPLORER;
            case WildGenomes.END -> NESTER;
            default -> PROTECTIVE;
        };
    }
}
