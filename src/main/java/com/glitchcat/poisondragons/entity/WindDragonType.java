package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.DragonType;

/** O {@link DragonType} do dragão de vento. O número é só deste mod e não pode se repetir (ver {@code DragonTypeMixin}). */
public final class WindDragonType {
    public static final int INT_ID = 8;
    public static final String NAME = "wind";
    public static final DragonType WIND = new DragonType(NAME);

    private WindDragonType() {
    }
}
