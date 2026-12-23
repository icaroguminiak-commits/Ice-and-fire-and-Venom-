package com.glitchcat.poisondragons.api;

import com.glitchcat.poisondragons.entity.ModDragon;

/**
 * Contrato entre os dragões e a abertura das forjas deles: o block entity da abertura implementa esta interface e o
 * sopro do dragão do mesmo elemento chama {@link #onHitWithBreath()} ao atingi-la, como o
 * {@code TileEntityDragonforgeInput#onHitWithFlame()} do Ice and Fire.
 */
public interface IElementForgeInput {
    /** O dragão cujo sopro alimenta esta forja. */
    ModDragon dragon();

    /** A estrutura está montada (abertura ligada a um núcleo completo) e tem o que forjar. */
    boolean isAssembled();

    /** O sopro atingiu a abertura: transfere energia para o núcleo. */
    void onHitWithBreath();
}
