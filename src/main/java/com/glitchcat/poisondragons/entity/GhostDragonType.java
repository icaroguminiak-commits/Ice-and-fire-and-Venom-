package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.DragonType;

/** O {@link DragonType} do dragão fantasma. O número é só deste mod e não pode se repetir (ver {@code DragonTypeMixin}). */
public final class GhostDragonType {
    public static final int INT_ID = 7;
    public static final String NAME = "ghost";
    public static final DragonType GHOST = new DragonType(NAME);

    private GhostDragonType() {
    }
}
