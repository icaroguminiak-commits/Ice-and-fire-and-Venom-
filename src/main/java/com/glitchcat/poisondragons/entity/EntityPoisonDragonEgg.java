package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ovo do dragão de veneno: +{@value #NEST_RATE} por tique sobre lama, raízes lamacentas, musgo ou blocos contaminados;
 * +{@value #CLOUD_RATE} dentro de uma nuvem de veneno ou peçonha. Veneno e magia (as nuvens) não o quebram.
 */
public class EntityPoisonDragonEgg extends EntityVariantEgg {
    /** Incubação por tique dentro de uma nuvem de veneno. */
    public static final int CLOUD_RATE = 3;
    /** Incubação por tique sobre um bloco de ninho. */
    public static final int NEST_RATE = 1;

    public EntityPoisonDragonEgg(EntityType<? extends EntityPoisonDragonEgg> type, Level level) {
        super(type, level);
    }

    @Override
    protected DragonVariant variant(int index) {
        return PoisonVariant.byIndex(index);
    }

    @Override
    protected String variantKey() {
        return "PoisonVariant";
    }

    @Override
    protected int incubationRate() {
        if (this.isInPoisonCloud()) {
            return CLOUD_RATE;
        }
        return this.isOn(EntityPoisonDragonEgg::isNestingBlock) ? NEST_RATE : 0;
    }

    public static boolean isNestingBlock(BlockState state) {
        return state.is(Blocks.MUD) || state.is(Blocks.MUDDY_MANGROVE_ROOTS) || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.MOSS_CARPET)
                || PoisonBreathEffects.isBlighted(state);
    }

    private boolean isInPoisonCloud() {
        for (AreaEffectCloud cloud : this.level().getEntitiesOfClass(AreaEffectCloud.class, this.getBoundingBox().inflate(0.5D))) {
            double dx = cloud.getX() - this.getX();
            double dz = cloud.getZ() - this.getZ();
            float radius = cloud.getRadius();
            if (!cloud.isWaiting() && dx * dx + dz * dz <= radius * radius && PoisonBreathEffects.isPoisonCloud(cloud)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean resists(DamageSource source) {
        return PoisonDragonEvents.isPoisonDamage(source) || source.is(DamageTypes.MAGIC);
    }

    @Override
    protected EntityDragonBase createDragon(ServerLevel level) {
        return PDEntities.POISON_DRAGON.get().create(level);
    }

    @Override
    protected SimpleParticleType particle() {
        return PDParticles.POISON_GAS.get();
    }

    @Override
    protected SoundEvent hatchSound() {
        return SoundEvents.BREWING_STAND_BREW;
    }
}
