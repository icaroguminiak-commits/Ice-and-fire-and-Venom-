package com.glitchcat.poisondragons.bond;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Segura as vontades de passear, seguir e olhar em volta enquanto a {@link AffectionBrain} conduz um carinho. Não decide nem
 * faz nada: só ocupa o movimento e o olhar na lista de vontades do jogo.
 */
public final class AffectionGoal extends Goal {
    private final EntityDragonBase dragon;

    public AffectionGoal(EntityDragonBase dragon) {
        this.dragon = dragon;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return DragonBond.of(dragon).brain().busy() || DragonBond.of(dragon).quirks().moving();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }
}
