package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ovo do dragão de sculk: +{@value #NEST_RATE} por tique sobre sculk, e +{@value #CATALYST_RATE} sobre um catalisador de
 * sculk. Precisa de escuro: com luz de bloco ou do céu acima de {@value #MAX_LIGHT}, a incubação para. Dano sônico não o
 * quebra.
 */
public class EntitySculkDragonEgg extends EntityVariantEgg {
    public static final int NEST_RATE = 1;
    public static final int CATALYST_RATE = 3;
    public static final int MAX_LIGHT = 7;

    public EntitySculkDragonEgg(EntityType<? extends EntitySculkDragonEgg> type, Level level) {
        super(type, level);
    }

    @Override
    protected DragonVariant variant(int index) {
        return SculkVariant.byIndex(index);
    }

    @Override
    protected String variantKey() {
        return "SculkVariant";
    }

    @Override
    protected int incubationRate() {
        if (this.level().getMaxLocalRawBrightness(this.blockPosition()) > MAX_LIGHT) {
            return 0;
        }
        if (this.isOn(state -> state.is(Blocks.SCULK_CATALYST))) {
            return CATALYST_RATE;
        }
        return this.isOn(EntitySculkDragonEgg::isNestingBlock) ? NEST_RATE : 0;
    }

    public static boolean isNestingBlock(BlockState state) {
        return state.is(Blocks.SCULK) || state.is(Blocks.SCULK_VEIN) || state.is(Blocks.SCULK_SENSOR) || state.is(Blocks.SCULK_SHRIEKER)
                || state.is(Blocks.SCULK_CATALYST);
    }

    @Override
    protected boolean resists(DamageSource source) {
        return SculkDragonEvents.isSonicDamage(source);
    }

    @Override
    protected EntityDragonBase createDragon(ServerLevel level) {
        return PDEntities.SCULK_DRAGON.get().create(level);
    }

    @Override
    protected SimpleParticleType particle() {
        return PDParticles.SCULK_MOTE.get();
    }

    @Override
    protected SoundEvent hatchSound() {
        return SoundEvents.SCULK_CATALYST_BLOOM;
    }
}
