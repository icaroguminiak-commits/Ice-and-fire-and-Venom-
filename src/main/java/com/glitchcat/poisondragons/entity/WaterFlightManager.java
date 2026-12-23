package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.IafDragonFlightManager;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.github.alexthe666.iceandfire.entity.IafDragonAttacks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * O gerenciador de voo do Ice and Fire só deixa o dragão de gelo nadar atrás de pontos dentro d'água (ele pergunta
 * {@code instanceof EntityIceDragon}); os outros, ao cair na água, sobem e saem voando. Este faz o mesmo pelo dragão de
 * água: na água e sem alvo, escolhe um ponto na água à frente; com alvo na água, investe (TACKLE).
 */
public class WaterFlightManager extends IafDragonFlightManager {
    private final EntityDragonBase dragon;

    public WaterFlightManager(EntityDragonBase dragon) {
        super(dragon);
        this.dragon = dragon;
    }

    @Override
    public void update() {
        if (this.dragon.isInWater() && this.dragon.getControllingPassenger() == null) {
            LivingEntity target = this.dragon.getTarget();
            if (target != null && target.isAlive()) {
                if (target.isInWater()) {
                    this.dragon.airAttack = IafDragonAttacks.Air.TACKLE;
                }
            } else {
                Vec3 goal = this.getFlightTarget();
                boolean reached = goal == Vec3.ZERO || this.dragon.distanceToSqr(goal) < 9.0D
                        || !this.dragon.level().getFluidState(BlockPos.containing(goal)).isSource();
                if (reached) {
                    BlockPos next = this.dragon.getCommand() == 2 ? DragonUtils.getWaterBlockInViewEscort(this.dragon)
                            : DragonUtils.getWaterBlockInView(this.dragon);
                    if (next != null) {
                        this.setFlightTarget(Vec3.atCenterOf(next));
                    }
                }
            }
        }
        super.update();
        // o do Ice and Fire manda pairar quando acha um dragão na água; este fica nadando, a não ser que a presa esteja fora
        LivingEntity target = this.dragon.getTarget();
        if (this.dragon.isInWater() && this.dragon.getControllingPassenger() == null && (target == null || target.isInWater())
                && (this.dragon.isHovering() || this.dragon.isFlying())) {
            this.dragon.setHovering(false);
            this.dragon.setFlying(false);
        }
    }
}
