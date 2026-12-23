package com.glitchcat.poisondragons.genetics;

import org.jetbrains.annotations.Nullable;

/**
 * Interface "duck" aplicada por mixin em block entities que guardam um ovo (o ovo de gelo do Ice and Fire,
 * {@code TileEntityEggInIce}), para o genoma sobreviver enquanto o ovo está congelado.
 */
public interface GenomeCarrier {
    @Nullable
    DragonGenome poisondragons$getGenome();

    void poisondragons$setGenome(@Nullable DragonGenome genome);
}
