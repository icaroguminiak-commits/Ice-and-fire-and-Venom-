package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDItems;
import com.github.alexthe666.iceandfire.misc.IafSoundRegistry;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import org.jetbrains.annotations.Nullable;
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
 * O dragão do End: corpo, voo, montaria e rede do sopro vêm de {@link EntityElementalDragon}; aqui fica só o que é
 * dele. O que o sopro faz no mundo está em {@link EndBreathEffects}.
 */
public class EntityEndDragon extends EntityElementalDragon {
    private static final double CRYSTAL_RANGE = 32.0D;
    /** A cada meio segundo. */
    public static final float CRYSTAL_HEALING = 2.0F;
    public static final ResourceLocation FEMALE_LOOT = PoisonDragons.id("entities/end_dragon_female");
    public static final ResourceLocation MALE_LOOT = PoisonDragons.id("entities/end_dragon_male");
    public static final ResourceLocation SKELETON_LOOT = PoisonDragons.id("entities/end_dragon_skeleton");
    public static final TagKey<EntityType<?>> TARGETS = TagKey.create(Registries.ENTITY_TYPE, PoisonDragons.id("end_dragon_targets"));

    public EntityEndDragon(EntityType<? extends EntityEndDragon> type, Level level) {
        super(type, level, EndDragonType.END);
    }

    @Override
    public DragonVariant variant(int index) {
        return EndVariant.byIndex(index);
    }

    @Override
    protected TagKey<EntityType<?>> targets() {
        return TARGETS;
    }

    // ---- imunidades

    @Override
    public boolean canBeAffected(@NotNull MobEffectInstance effect) {
        return effect.getEffect() != PDEffects.VOID_TOUCH.get() && super.canBeAffected(effect);
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return EndDragonEvents.isElementDamage(source) || super.isInvulnerableTo(source);
    }

    // ---- ataques

    @Override
    protected void playBreathSound() {
        this.playSound(IafSoundRegistry.FIREDRAGON_BREATH, 4.0F, 0.75F);
    }

    @Override
    protected void breathImpact(Vec3 pos) {
        EndBreathEffects.breathImpact(this.level(), pos, this);
    }

    @Override
    protected void shootCharge(double dirX, double dirY, double dirZ) {
        this.playSound(SoundEvents.ENDER_DRAGON_SHOOT, 4.0F, 0.9F);
        Vec3 dir = new Vec3(dirX, dirY, dirZ);
        if (!this.level().isClientSide && dir.lengthSqr() > 1.0E-6D) {
            EndBreathEffects.charge(this.level(), this.getHeadPosition(), dir.normalize(), this);
        }
    }

    // ---- partículas (cliente). O teto por tique existe porque um adulto sopra por muitos segundos.

    /**
     * O jato do Ender Dragon: a mesma partícula roxa, saindo da boca em leque e caindo devagar, com um miolo mais denso para
     * um dragão deste tamanho.
     */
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
        double detail = particleDetail.applyAsDouble(head);
        int count = detailed(Math.min(56, (int) (length * (0.9D + stage * 0.5D))), detail);
        for (int i = 0; i < count; i++) {
            double t = this.random.nextDouble();
            double spread = (0.07D + t * 0.42D) * size;
            double v = 0.3D + this.random.nextDouble() * 0.35D;
            this.level().addParticle(ParticleTypes.DRAGON_BREATH, head.x + path.x * t + this.random.nextGaussian() * spread,
                    head.y + path.y * t + this.random.nextGaussian() * spread, head.z + path.z * t + this.random.nextGaussian() * spread,
                    dir.x * v, dir.y * v - 0.02D, dir.z * v);
        }
        int core = detailed(Math.min(16, (int) (length * (0.3D + stage * 0.14D))), detail);
        float coreSize = (float) (0.1D + 0.1D * size) * swell(detail);
        for (int i = 0; i < core; i++) {
            double t = this.random.nextDouble();
            double spread = (0.03D + 0.12D * t) * size;
            double v = 0.6D + 0.1D * stage;
            this.level().addParticle(CorruptionParticleOptions.core(CorruptionParticleOptions.VOID + this.random.nextFloat() * 1.9F, coreSize),
                    head.x + path.x * t + this.random.nextGaussian() * spread, head.y + path.y * t + this.random.nextGaussian() * spread,
                    head.z + path.z * t + this.random.nextGaussian() * spread, dir.x * v, dir.y * v, dir.z * v);
        }
        if (impact) {
            for (int i = 0; i < detailed(6 + stage * 3, detail); i++) {
                double angle = this.random.nextDouble() * Math.PI * 2.0D, v = 0.05D + 0.12D * size * this.random.nextDouble();
                this.level().addParticle(ParticleTypes.DRAGON_BREATH, end.x, end.y + 0.1D, end.z, Math.cos(angle) * v, 0.02D, Math.sin(angle) * v);
            }
        }
    }

    /** As partículas de portal dos endermen, caindo para dentro dele. */
    @Override
    protected void elementEffects() {
        if (!this.isModelDead() && this.random.nextInt(this.isAggressive() ? 1 : 4) == 0) {
            this.level().addParticle(ParticleTypes.PORTAL, this.getRandomX(0.9D), this.getY() + this.random.nextDouble() * this.getBbHeight() - 0.25D,
                    this.getRandomZ(0.9D), (this.random.nextDouble() - 0.5D) * 2.0D, -this.random.nextDouble(), (this.random.nextDouble() - 0.5D) * 2.0D);
        }
    }

    // ---- cristais do End

    /** O cristal que o está curando agora (servidor). */
    @Nullable
    private EndCrystal crystal;

    /** Como o Ender Dragon, ele se cura no raio de um Cristal do End por perto. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide || this.tickCount % 10 != 0) {
            return;
        }
        EndCrystal best = null;
        if (this.isAlive() && !this.isModelDead() && this.getHealth() < this.getMaxHealth()) {
            for (EndCrystal c : this.level().getEntitiesOfClass(EndCrystal.class, this.getBoundingBox().inflate(CRYSTAL_RANGE))) {
                if (best == null || c.distanceToSqr(this) < best.distanceToSqr(this)) {
                    best = c;
                }
            }
        }
        if (this.crystal != null && this.crystal != best) {
            this.crystal.setBeamTarget(null);
        }
        this.crystal = best;
        if (best != null) {
            best.setBeamTarget(this.blockPosition().above((int) (this.getBbHeight() * 0.5F)));
            this.heal(CRYSTAL_HEALING);
        }
    }

    @Override
    public void remove(@NotNull RemovalReason reason) {
        if (this.crystal != null) {
            this.crystal.setBeamTarget(null);
            this.crystal = null;
        }
        super.remove(reason);
    }

    @Override
    protected ParticleOptions puff() {
        return ParticleTypes.DRAGON_BREATH;
    }

    // ---- sons: os do dragão que empresta o corpo

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTeen() ? IafSoundRegistry.FIREDRAGON_TEEN_IDLE
                : this.shouldDropLoot() ? IafSoundRegistry.FIREDRAGON_ADULT_IDLE : IafSoundRegistry.FIREDRAGON_CHILD_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return this.isTeen() ? IafSoundRegistry.FIREDRAGON_TEEN_HURT
                : this.shouldDropLoot() ? IafSoundRegistry.FIREDRAGON_ADULT_HURT : IafSoundRegistry.FIREDRAGON_CHILD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.isTeen() ? IafSoundRegistry.FIREDRAGON_TEEN_DEATH
                : this.shouldDropLoot() ? IafSoundRegistry.FIREDRAGON_ADULT_DEATH : IafSoundRegistry.FIREDRAGON_CHILD_DEATH;
    }

    /** O rosnado do Ender Dragon; o filhote ainda não consegue. */
    @Override
    public SoundEvent getRoarSound() {
        return this.isTeen() || this.shouldDropLoot() ? SoundEvents.ENDER_DRAGON_GROWL : IafSoundRegistry.FIREDRAGON_CHILD_ROAR;
    }

    // ---- itens e loot

    @Override
    public boolean isFood(@NotNull ItemStack stack) {
        return !stack.isEmpty() && stack.is(PDItems.END_STEW.get());
    }

    @Override
    public Item getSummoningCrystal() {
        return PDItems.SUMMONING_CRYSTAL_END.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return PDItems.END_DRAGON_HEART.get();
    }

    @Override
    public Item getBloodItem() {
        return PDItems.END_DRAGON_BLOOD.get();
    }

    @Override
    public Item getFleshItem() {
        return PDItems.END_DRAGON_FLESH.get();
    }

    @Override
    public ItemStack getSkull() {
        return new ItemStack(PDItems.DRAGON_SKULL_END.get());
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
