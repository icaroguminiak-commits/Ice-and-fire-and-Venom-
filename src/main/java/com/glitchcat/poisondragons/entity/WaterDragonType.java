package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.DragonType;

/** O {@link DragonType} do dragão de água. O número é só deste mod e não pode se repetir (ver {@code DragonTypeMixin}). */
public final class WaterDragonType {
    public static final int INT_ID = 5;
    public static final String NAME = "water";
    public static final DragonType WATER = new DragonType(NAME);

    private WaterDragonType() {
    }
}
