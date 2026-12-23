package com.glitchcat.poisondragons.bond;

import org.jetbrains.annotations.Nullable;

/** Posto em todo dragão do Ice and Fire pelo {@code EntityDragonBaseMixin}: guarda a {@link DragonBond} do dragão. */
public interface BondHolder {
    DragonBond poisondragons$bond();

    /** A amizade, se já foi usada; sem criar (chamada de dentro do construtor da entidade). */
    @Nullable
    DragonBond poisondragons$bondIfPresent();
}
