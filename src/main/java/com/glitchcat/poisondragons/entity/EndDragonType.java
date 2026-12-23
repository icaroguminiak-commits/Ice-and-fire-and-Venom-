package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.DragonType;

/** O {@link DragonType} do dragão de end. O número é só deste mod e não pode se repetir (ver {@code DragonTypeMixin}). */
public final class EndDragonType {
    public static final int INT_ID = 9;
    public static final String NAME = "end";
    public static final DragonType END = new DragonType(NAME);

    private EndDragonType() {
    }
}
