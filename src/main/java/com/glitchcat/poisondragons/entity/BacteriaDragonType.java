package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.DragonType;

/** O {@link DragonType} do dragão de bactéria. O número é só deste mod e não pode se repetir (ver {@code DragonTypeMixin}). */
public final class BacteriaDragonType {
    public static final int INT_ID = 6;
    public static final String NAME = "bacteria";
    public static final DragonType BACTERIA = new DragonType(NAME);

    private BacteriaDragonType() {
    }
}
