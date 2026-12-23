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

/** Ovo do dragão de vento: choca sobre os blocos de {@code #poisondragons:wind_dragon_nest}. */
public class EntityWindDragonEgg extends EntityVariantEgg {
    public static final TagKey<Block> NEST = TagKey.create(Registries.BLOCK, PoisonDragons.id("wind_dragon_nest"));

    public EntityWindDragonEgg(EntityType<? extends EntityWindDragonEgg> type, Level level) {
        super(type, level);
    }

    @Override
    protected DragonVariant variant(int index) {
        return WindVariant.byIndex(index);
    }

    @Override
    protected String variantKey() {
        return "WindVariant";
    }

    @Override
    protected int incubationRate() {
        return this.isOn(state -> state.is(NEST)) ? 1 : 0;
    }

    @Override
    protected boolean resists(DamageSource source) {
        return WindDragonEvents.isElementDamage(source);
    }

    @Override
    protected EntityDragonBase createDragon(ServerLevel level) {
        return PDEntities.WIND_DRAGON.get().create(level);
    }

    @Override
    protected SimpleParticleType particle() {
        return ParticleTypes.CLOUD;
    }

    @Override
    protected SoundEvent hatchSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }
}
