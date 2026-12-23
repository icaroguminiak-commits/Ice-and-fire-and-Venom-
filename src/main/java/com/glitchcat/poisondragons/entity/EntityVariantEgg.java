package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.misc.IafSoundRegistry;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Ovo de um dos dragões deste mod. Estende o {@link EntityDragonEgg} do Ice and Fire para que {@code createEgg},
 * {@code DragonAIMate} e o resto do Ice and Fire o tratem como ovo de dragão.
 * <ul>
 *     <li>{@link #getVariant()} / {@link #setVariant}: cor do ovo (sincronizada e salva).</li>
 *     <li>Incubação: {@link #incubationRate()} por tique, até {@code PDConfig.EGG_INCUBATION_TICKS}.</li>
 *     <li>Ao chocar: cria o dragão com a variante do ovo, domado pelo dono, e chama {@link GeneticsHooks#onEggHatched}
 *     antes de adicioná-lo ao mundo.</li>
 *     <li>Ao quebrar: o item do ovo recebe o genoma ({@link GeneticsHooks#copyGenomeToStack}).</li>
 * </ul>
 */
public abstract class EntityVariantEgg extends EntityDragonEgg {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(EntityVariantEgg.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> INCUBATING = SynchedEntityData.defineId(EntityVariantEgg.class, EntityDataSerializers.BOOLEAN);

    /** A cada quantos tiques o ovo reavalia onde está. */
    private static final int CHECK_INTERVAL = 10;

    private int incubationRate = -1;

    protected EntityVariantEgg(EntityType<? extends EntityVariantEgg> type, Level level) {
        super(type, level);
    }

    /** Variante pelo índice, do dragão deste ovo. */
    protected abstract DragonVariant variant(int index);

    /** Chave da variante no NBT salvo. */
    protected abstract String variantKey();

    /** Quanto a incubação avança por tique onde o ovo está (0 = não choca aqui). */
    protected abstract int incubationRate();

    /** Dano que não quebra o ovo. */
    protected abstract boolean resists(DamageSource source);

    @Nullable
    protected abstract EntityDragonBase createDragon(ServerLevel level);

    protected abstract SimpleParticleType particle();

    protected abstract SoundEvent hatchSound();

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(VARIANT, 0);
        this.entityData.define(INCUBATING, false);
    }

    public DragonVariant getVariant() {
        return this.variant(this.entityData.get(VARIANT));
    }

    public void setVariant(DragonVariant variant) {
        this.entityData.set(VARIANT, variant.ordinal());
    }

    public void setVariant(int index) {
        this.setVariant(this.variant(index));
    }

    /** Se o ovo está sendo incubado agora (o cliente usa para as partículas). */
    public boolean isIncubating() {
        return this.entityData.get(INCUBATING);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(this.variantKey(), this.getVariant().ordinal());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setVariant(tag.getInt(this.variantKey()));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide && this.isIncubating() && this.random.nextInt(12) == 0) {
            this.level().addParticle(this.particle(),
                    this.getX() + (this.random.nextDouble() - 0.5D) * 0.5D, this.getY() + 0.3D + this.random.nextDouble() * 0.3D,
                    this.getZ() + (this.random.nextDouble() - 0.5D) * 0.5D, 0.0D, 0.015D, 0.0D);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Incubação e eclosão (servidor; chamado pelo EntityDragonEgg#tick)
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public void updateEggCondition() {
        if (this.incubationRate < 0 || this.tickCount % CHECK_INTERVAL == 0) {
            this.incubationRate = this.incubationRate();
            this.entityData.set(INCUBATING, this.incubationRate > 0);
        }
        if (this.incubationRate > 0) {
            this.setDragonAge(this.getDragonAge() + this.incubationRate);
        }
        if (this.getDragonAge() >= PDConfig.EGG_INCUBATION_TICKS.get()) {
            this.hatch();
        }
    }

    /** Se o ovo está sobre um bloco de ninho; lama e tapetes (mais baixos que um bloco) ficam na mesma posição do ovo. */
    protected boolean isOn(java.util.function.Predicate<BlockState> nest) {
        BlockPos pos = this.blockPosition();
        return nest.test(this.level().getBlockState(pos)) || nest.test(this.level().getBlockState(this.getOnPos()))
                || nest.test(this.level().getBlockState(pos.below()));
    }

    private void hatch() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        EntityDragonBase dragon = this.createDragon(level);
        if (dragon == null) {
            return;
        }
        BlockPos pos = this.blockPosition();
        dragon.setVariant(this.getVariant().ordinal());
        dragon.setGender(this.random.nextBoolean());
        dragon.setPos(pos.getX() + 0.5D, pos.getY() + 1, pos.getZ() + 0.5D);
        dragon.setHunger(50);
        dragon.setTame(true);
        dragon.setOwnerUUID(this.getOwnerId());
        if (this.hasCustomName()) {
            dragon.setCustomName(this.getCustomName());
        }
        GeneticsHooks.onEggHatched(this, dragon);
        level.addFreshEntity(dragon);

        level.sendParticles(this.particle(), this.getX(), this.getY() + 0.4D, this.getZ(), 40, 0.4D, 0.4D, 0.4D, 0.04D);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), this.hatchSound(), this.getSoundSource(), 2.0F, 0.8F);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), IafSoundRegistry.EGG_HATCH, this.getSoundSource(), 2.5F, 1.0F);
        this.remove(RemovalReason.DISCARDED);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Dano e efeitos
    // ------------------------------------------------------------------------------------------------------------

    /** Quebrar o ovo devolve o item da variante COM o genoma. O elemento do próprio dragão não o quebra. */
    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (this.resists(source)) {
            return false;
        }
        if (!this.level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !this.isRemoved()) {
            ItemStack stack = new ItemStack(this.getVariant().eggItem());
            GeneticsHooks.copyGenomeToStack(this, stack);
            this.spawnAtLocation(stack, 1.0F);
        }
        this.remove(RemovalReason.KILLED);
        return true;
    }

    /** Ovos não recebem efeitos (a nuvem de veneno, por exemplo, incuba o ovo de veneno). */
    @Override
    public boolean canBeAffected(@NotNull MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }
}
