package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** A bola do Ender Dragon (o cliente vê a do jogo), que estoura conforme o tamanho deste dragão e respeita os aliados. */
public class EndFireball extends DragonFireball {
    private static final int LIFE = 100;
    private final EntityDragonBase dragon;

    public EndFireball(Level level, EntityDragonBase dragon, Vec3 from, Vec3 dir) {
        super(level, dragon, dir.x, dir.y, dir.z);
        this.dragon = dragon;
        this.moveTo(from.x, from.y, from.z, this.getYRot(), this.getXRot());
        this.setDeltaMovement(dir.scale(1.1D));
        // a do jogo sai com um desvio ao acaso; esta vai para onde o dragão mirou
        this.xPower = dir.x * 0.1D;
        this.yPower = dir.y * 0.1D;
        this.zPower = dir.z * 0.1D;
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity target) {
        return super.canHitEntity(target) && (!(target instanceof LivingEntity living) || EndBreathEffects.canHit(this.dragon, living));
    }

    @Override
    protected void onHit(@NotNull HitResult hit) {
        if (!this.level().isClientSide && !this.isRemoved()) {
            this.discard();
            EndBreathEffects.burst(this.level(), hit.getLocation(), this.dragon);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && !this.isRemoved() && this.tickCount > LIFE) {
            this.discard();
            EndBreathEffects.burst(this.level(), this.position(), this.dragon);
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
