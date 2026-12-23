package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.DragonType;

/**
 * O {@link DragonType} do veneno. O Ice and Fire só conhece fogo (0), gelo (1) e raio (2); o mixin
 * {@code DragonTypeMixin} faz {@code getIntFromType()} devolver {@link #INT_ID} e {@code getNameFromInt(3)} devolver
 * "poison", para que as forjas do Ice and Fire não atraiam o dragão de veneno e os nomes não caiam em "fire".
 */
public final class PoisonDragonType {
    public static final int INT_ID = 3;
    public static final String NAME = "poison";
    public static final DragonType POISON = new DragonType(NAME);

    private PoisonDragonType() {
    }
}
