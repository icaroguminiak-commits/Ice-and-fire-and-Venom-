package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDParticles;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.tags.FluidTags;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDItems;
import com.github.alexthe666.iceandfire.misc.IafSoundRegistry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * O dragão de água: corpo, voo, montaria e rede do sopro vêm de {@link EntityElementalDragon}; aqui fica só o que é
 * dele: nada como o dragão de gelo (respira embaixo d'água, persegue pela água com {@link WaterFlightManager}), mas mais
 * rápido, e sopra um jato de água pressurizada. O que o jato faz no mundo está em {@link WaterBreathEffects}.
 */
public class EntityWaterDragon extends EntityElementalDragon {
    public static final ResourceLocation FEMALE_LOOT = PoisonDragons.id("entities/water_dragon_female");
    public static final ResourceLocation MALE_LOOT = PoisonDragons.id("entities/water_dragon_male");
    public static final ResourceLocation SKELETON_LOOT = PoisonDragons.id("entities/water_dragon_skeleton");
    public static final TagKey<EntityType<?>> TARGETS = TagKey.create(Registries.ENTITY_TYPE, PoisonDragons.id("water_dragon_targets"));

    private static final EntityDataAccessor<Boolean> SWIMMING = SynchedEntityData.defineId(EntityWaterDragon.class, EntityDataSerializers.BOOLEAN);
    /** Quanto mais rápido nada que o de gelo (que nada na velocidade de andar). */
    static final float SWIM_BOOST = 1.6F;

    public EntityWaterDragon(EntityType<? extends EntityWaterDragon> type, Level level) {
        super(type, level, WaterDragonType.WATER);
        this.flightManager = new WaterFlightManager(this);
    }

    @Override
    public DragonVariant variant(int index) {
        return WaterVariant.byIndex(index);
    }

    @Override
    protected TagKey<EntityType<?>> targets() {
        return TARGETS;
    }

    // ---- imunidades

    @Override
    public boolean canBeAffected(@NotNull MobEffectInstance effect) {
        return effect.getEffect() != PDEffects.SOAKED.get() && super.canBeAffected(effect);
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return WaterDragonEvents.isElementDamage(source) || super.isInvulnerableTo(source);
    }

    // ---- ataques

    @Override
    protected void playBreathSound() {
        this.playSound(IafSoundRegistry.ICEDRAGON_BREATH, 4.0F, 1.0F);
    }

    @Override
    protected void breathImpact(Vec3 pos) {
        WaterBreathEffects.breathImpact(this.level(), pos, this);
    }

    @Override
    protected void shootCharge(double dirX, double dirY, double dirZ) {
        this.playSound(IafSoundRegistry.ICEDRAGON_BREATH, 4.0F, 0.6F);
        Vec3 dir = new Vec3(dirX, dirY, dirZ);
        if (!this.level().isClientSide && dir.lengthSqr() > 1.0E-6D) {
            WaterBreathEffects.charge(this.level(), this.getHeadPosition(), dir.normalize(), this);
        }
    }

    // ---- partículas (cliente). O teto por tique existe porque um adulto sopra por muitos segundos.

    /** Jato estreito e rápido: as gotas voam na direção do sopro; embaixo d'água viram bolhas. No alvo, um leque de respingos. */
    @Override
    protected void breathParticles(Vec3 head, Vec3 end, boolean impact) {
        Vec3 path = end.subtract(head);
        double length = path.length();
        if (length < 0.01D) {
            return;
        }
        Vec3 dir = path.scale(1.0D / length);
        int stage = this.getDragonStage();
        double size = Mth.clamp(this.getRenderSize() * 0.06D, 0.2D, 2.0D);
        double speed = 0.7D + stage * 0.12D;
        int count = detailed(Math.min(44, (int) (length * (0.9D + stage * 0.35D))), particleDetail.applyAsDouble(head));
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < count; i++) {
            double t = this.random.nextDouble();
            double spread = (0.03D + t * 0.12D) * size;
            double x = head.x + path.x * t + this.random.nextGaussian() * spread;
            double y = head.y + path.y * t + this.random.nextGaussian() * spread;
            double z = head.z + path.z * t + this.random.nextGaussian() * spread;
            double v = speed * (0.75D + 0.25D * this.random.nextDouble());
            boolean underwater = (i & 3) == 0 && this.level().getFluidState(at.set(x, y, z)).is(FluidTags.WATER);
            this.level().addParticle(underwater ? ParticleTypes.BUBBLE : PDParticles.WATER_JET.get(), x, y, z, dir.x * v, dir.y * v, dir.z * v);
        }
        if (impact) {
            for (int i = 0; i < 3 + stage * 2; i++) {
                Vec3 spray = new Vec3(this.random.nextGaussian(), this.random.nextDouble() * 0.8D, this.random.nextGaussian()).normalize()
                        .scale(0.25D + this.random.nextDouble() * 0.2D).subtract(dir.scale(0.15D));
                this.level().addParticle(PDParticles.WATER_JET.get(), end.x, end.y, end.z, spray.x, spray.y + 0.1D, spray.z);
                this.level().addParticle(ParticleTypes.SPLASH, end.x + this.random.nextGaussian() * size, end.y + this.random.nextDouble() * size,
                        end.z + this.random.nextGaussian() * size, 0.0D, 0.1D, 0.0D);
            }
        }
    }

    /** Pinga água das escamas fora d'água e solta bolhas quando nada. */
    @Override
    protected void elementEffects() {
        if (this.isModelDead()) {
            return;
        }
        if (this.isInWater()) {
            if (this.random.nextInt(4) == 0) {
                this.level().addParticle(ParticleTypes.BUBBLE, this.getRandomX(0.6D), this.getY() + this.random.nextDouble() * this.getBbHeight(),
                        this.getRandomZ(0.6D), 0.0D, 0.05D, 0.0D);
            }
        } else if (this.random.nextInt(this.isAggressive() ? 4 : 10) == 0) {
            this.level().addParticle(ParticleTypes.DRIPPING_WATER, this.getRandomX(0.7D), this.getY() + this.random.nextDouble() * this.getBbHeight(),
                    this.getRandomZ(0.7D), 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected ParticleOptions puff() {
        return ParticleTypes.SPLASH;
    }

    // ---- natação: como o dragão de gelo, mas mais rápido na água e sem pressa de sair dela

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SWIMMING, Boolean.FALSE);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Swimming", this.isSwimming());
        tag.putInt("SwimmingTicks", this.ticksSwiming);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setSwimming(tag.getBoolean("Swimming"));
        this.ticksSwiming = tag.getInt("SwimmingTicks");
    }

    @Override
    public boolean isSwimming() {
        if (this.level().isClientSide) {
            this.isSwimming = this.entityData.get(SWIMMING);
        }
        return this.isSwimming;
    }

    @Override
    public void setSwimming(boolean swimming) {
        this.entityData.set(SWIMMING, swimming);
        if (!this.level().isClientSide) {
            this.isSwimming = swimming;
        }
    }

    /** Sem o FloatGoal da base: ele boiaria como um mob comum em vez de mergulhar. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.removeAllGoals(goal -> goal instanceof net.minecraft.world.entity.ai.goal.FloatGoal);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        boolean water = this.isInWater();
        this.prevSwimProgress = this.swimProgress;
        if (water && this.swimProgress < 20.0F) {
            this.swimProgress += 0.5F;
        } else if (!water && this.swimProgress > 0.0F) {
            this.swimProgress -= 0.5F;
        }
        if (water && !this.isSwimming() && (!this.isFlying() && !this.isHovering() || this.flyTicks > 100)) {
            this.setSwimming(true);
            this.setHovering(false);
            this.setFlying(false);
            this.flyTicks = 0;
            this.ticksSwiming = 0;
        }
        if ((!water || this.isHovering() || this.isFlying()) && this.isSwimming()) {
            this.setSwimming(false);
            this.ticksSwiming = 0;
        }
        if (this.isSwimming() && !this.isModelDead()) {
            this.ticksSwiming++;
            // só sai da água atrás de uma presa que está fora dela (o de gelo sai também por cansaço, depois de 4000 tiques)
            LivingEntity target = this.getTarget();
            if (water && target != null && !target.isInWater() && this.ticksSwiming > 60 && !this.isBaby() && !this.isHovering() && !this.isFlying()) {
                this.setHovering(true);
                this.jumpFromGround();
                this.setDeltaMovement(this.getDeltaMovement().add(0.0D, 0.8D, 0.0D));
                this.setSwimming(false);
            }
        }
        if (this.swimCycle < 48) {
            this.swimCycle += 2;
        } else {
            this.swimCycle = 0;
        }
        if (this.isModelDead()) {
            this.swimCycle = 0;
        }
    }

    @Override
    public void travel(@NotNull Vec3 input) {
        if (!this.isInWater()) {
            super.travel(input);
            return;
        }
        LivingEntity rider = this.getControllingPassenger();
        if (this.isEffectiveAi() && rider == null) {
            this.moveRelative(this.getSpeed() * SWIM_BOOST, input);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));
        } else if (this.allowLocalMotionControl && rider != null && !this.isHovering() && !this.isFlying()) {
            float speed = (float) this.getAttributeValue(Attributes.MOVEMENT_SPEED);
            // o de gelo nada a 0,42 da velocidade em terra; este, a 0,7 (e mais com o dragão crescido)
            speed *= (float) (0.7D + 0.12D * Mth.map(speed, this.minimumSpeed, this.maximumSpeed, 0.0D, 1.5D));
            speed *= rider.isSprinting() ? 1.5F : 1.0F;
            float vertical = this.isGoingUp() && !this.isGoingDown() ? 1.0F : this.isGoingDown() && !this.isGoingUp() ? -1.0F : 0.0F;
            if (this.isControlledByLocalInstance()) {
                this.setSpeed(speed);
                this.moveRelative(this.getSpeed(), new Vec3(rider.xxa, vertical, rider.zza));
                this.move(MoverType.SELF, this.getDeltaMovement());
                Vec3 motion = this.getDeltaMovement();
                if (this.horizontalCollision) {
                    motion = new Vec3(motion.x, 0.2D, motion.z);
                }
                this.setDeltaMovement(motion.scale(0.9D));
                this.calculateEntityAnimation(false);
            } else {
                this.setDeltaMovement(Vec3.ZERO);
            }
            this.tryCheckInsideBlocks();
        } else {
            super.travel(input);
        }
    }

    @Override
    public double getFlightSpeedModifier() {
        return super.getFlightSpeedModifier() * (this.isInWater() ? 0.5D : 1.0D);
    }

    @Override
    public boolean isAllowedToTriggerFlight() {
        return super.isAllowedToTriggerFlight() && !this.isInWater();
    }

    @Override
    public boolean useFlyingPathFinder() {
        return (this.isFlying() || this.isInWater()) && this.getControllingPassenger() == null;
    }

    @Override
    public void onInsideBubbleColumn(boolean down) {
        if (this.getDragonStage() < 2) {
            super.onInsideBubbleColumn(down);
        }
    }

    @Override
    public void onAboveBubbleCol(boolean down) {
        if (this.getDragonStage() < 2) {
            super.onAboveBubbleCol(down);
        }
    }

    /** Caça também a vida marinha, como o de gelo. */
    @Override
    protected boolean shouldTarget(Entity entity) {
        return super.shouldTarget(entity) || !this.isTame() && entity instanceof WaterAnimal;
    }

    // ---- sons: os do dragão que empresta o corpo

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTeen() ? IafSoundRegistry.ICEDRAGON_TEEN_IDLE
                : this.shouldDropLoot() ? IafSoundRegistry.ICEDRAGON_ADULT_IDLE : IafSoundRegistry.ICEDRAGON_CHILD_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return this.isTeen() ? IafSoundRegistry.ICEDRAGON_TEEN_HURT
                : this.shouldDropLoot() ? IafSoundRegistry.ICEDRAGON_ADULT_HURT : IafSoundRegistry.ICEDRAGON_CHILD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.isTeen() ? IafSoundRegistry.ICEDRAGON_TEEN_DEATH
                : this.shouldDropLoot() ? IafSoundRegistry.ICEDRAGON_ADULT_DEATH : IafSoundRegistry.ICEDRAGON_CHILD_DEATH;
    }

    @Override
    public SoundEvent getRoarSound() {
        return this.isTeen() ? IafSoundRegistry.ICEDRAGON_TEEN_ROAR
                : this.shouldDropLoot() ? IafSoundRegistry.ICEDRAGON_ADULT_ROAR : IafSoundRegistry.ICEDRAGON_CHILD_ROAR;
    }

    // ---- itens e loot

    @Override
    public boolean isFood(@NotNull ItemStack stack) {
        return !stack.isEmpty() && stack.is(PDItems.WATER_STEW.get());
    }

    @Override
    public Item getSummoningCrystal() {
        return PDItems.SUMMONING_CRYSTAL_WATER.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return PDItems.WATER_DRAGON_HEART.get();
    }

    @Override
    public Item getBloodItem() {
        return PDItems.WATER_DRAGON_BLOOD.get();
    }

    @Override
    public Item getFleshItem() {
        return PDItems.WATER_DRAGON_FLESH.get();
    }

    @Override
    public ItemStack getSkull() {
        return new ItemStack(PDItems.DRAGON_SKULL_WATER.get());
    }

    @Override
    protected ResourceLocation skeletonLoot() {
        return SKELETON_LOOT;
    }

    @Override
    protected ResourceLocation maleLoot() {
        return MALE_LOOT;
    }

    @Override
    protected ResourceLocation femaleLoot() {
        return FEMALE_LOOT;
    }
}
