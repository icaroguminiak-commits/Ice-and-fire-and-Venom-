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

/** Ovo do dragão fantasma: choca sobre os blocos de {@code #poisondragons:ghost_dragon_nest}. */
public class EntityGhostDragonEgg extends EntityVariantEgg {
    public static final TagKey<Block> NEST = TagKey.create(Registries.BLOCK, PoisonDragons.id("ghost_dragon_nest"));

    public EntityGhostDragonEgg(EntityType<? extends EntityGhostDragonEgg> type, Level level) {
        super(type, level);
    }

    @Override
    protected DragonVariant variant(int index) {
        return GhostVariant.byIndex(index);
    }

    @Override
    protected String variantKey() {
        return "GhostVariant";
    }

    @Override
    protected int incubationRate() {
        return this.isOn(state -> state.is(NEST)) ? 1 : 0;
    }

    @Override
    protected boolean resists(DamageSource source) {
        return GhostDragonEvents.isElementDamage(source);
    }

    @Override
    protected EntityDragonBase createDragon(ServerLevel level) {
        return PDEntities.GHOST_DRAGON.get().create(level);
    }

    @Override
    protected SimpleParticleType particle() {
        return ParticleTypes.SOUL;
    }

    @Override
    protected SoundEvent hatchSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }
}
