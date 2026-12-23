package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Ovo do dragão de água: choca sobre os blocos de {@code #poisondragons:water_dragon_nest}. */
public class EntityWaterDragonEgg extends EntityVariantEgg {
    public static final TagKey<Block> NEST = TagKey.create(Registries.BLOCK, PoisonDragons.id("water_dragon_nest"));

    public EntityWaterDragonEgg(EntityType<? extends EntityWaterDragonEgg> type, Level level) {
        super(type, level);
    }

    @Override
    protected DragonVariant variant(int index) {
        return WaterVariant.byIndex(index);
    }

    @Override
    protected String variantKey() {
        return "WaterVariant";
    }

    @Override
    protected int incubationRate() {
        return this.isOn(state -> state.is(NEST)) ? 1 : 0;
    }

    @Override
    protected boolean resists(DamageSource source) {
        return WaterDragonEvents.isElementDamage(source);
    }

    @Override
    protected EntityDragonBase createDragon(ServerLevel level) {
        return PDEntities.WATER_DRAGON.get().create(level);
    }

    @Override
    protected SimpleParticleType particle() {
        return ParticleTypes.SPLASH;
    }

    @Override
    protected SoundEvent hatchSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }
}
