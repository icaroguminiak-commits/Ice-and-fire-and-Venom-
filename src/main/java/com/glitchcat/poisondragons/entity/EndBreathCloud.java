package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A nuvem roxa do sopro do Ender Dragon. Para o cliente é a nuvem do jogo, igual à dele; no servidor, quem fere é o dragão,
 * para poupar o dono e os aliados. Dá para encher frascos de Bafo de Dragão nela ({@link EndDragonEvents}).
 */
public class EndBreathCloud extends AreaEffectCloud {
    private static final int EVERY = 10;
    private final EntityDragonBase dragon;
    private final float damage;

    public EndBreathCloud(Level level, Vec3 at, EntityDragonBase dragon, float radius, int duration, float damage) {
        super(level, at.x, at.y, at.z);
        this.dragon = dragon;
        this.damage = damage;
        this.setOwner(dragon);
        this.setParticle(ParticleTypes.DRAGON_BREATH);
        this.setRadius(radius);
        this.setWaitTime(0);
        this.setDuration(duration);
        this.setRadiusPerTick(-radius * 0.4F / duration);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || this.isRemoved() || this.tickCount % EVERY != 0) {
            return;
        }
        double reach = this.getRadius();
        for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.0D, 0.5D, 0.0D))) {
            double dx = target.getX() - this.getX(), dz = target.getZ() - this.getZ();
            if (dx * dx + dz * dz <= reach * reach && EndBreathEffects.canHit(this.dragon, target)) {
                target.hurt(EndBreathEffects.damage(this.level(), this.dragon), this.damage);
                EndBreathEffects.applyEffect(target, this.dragon, 60);
            }
        }
    }

    /** Dura segundos e só vale com o dragão que a soprou: não vai para o disco. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
