package com.glitchcat.poisondragons.transcend;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import org.jetbrains.annotations.Nullable;

/** Estado passageiro (não vai para o save) de um dragão: o medo que sente, a próxima tentativa e os próximos poderes. */
public final class AscensionState {
    /** Implementada por mixin em todos os dragões. */
    public interface Holder {
        AscensionState poisondragons$ascension();
    }

    /** Até quando ({@code tickCount} dele) o dragão está com medo. */
    int fearedUntil = Integer.MIN_VALUE;
    /** De quem. */
    @Nullable
    EntityDragonBase terror;
    /** Hora do mundo em que pode tentar transcender de novo. */
    long nextAttempt = Long.MIN_VALUE;
    /** {@code tickCount} do próximo salto (Ether e Hollow). */
    int nextBlink;
    /** {@code tickCount} em que o Dragão do Vazio pode virar sombra de novo, e até quando está sendo uma. */
    int nextShade, shadeUntil;

    /** Acaba o descanso entre duas tentativas. */
    public void rest() {
        nextAttempt = Long.MIN_VALUE;
    }

    public static AscensionState of(EntityDragonBase dragon) {
        return ((Holder) dragon).poisondragons$ascension();
    }
}
