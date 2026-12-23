package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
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
 * O dragão de bactéria: corpo, voo, montaria e rede do sopro vêm de {@link EntityElementalDragon}; aqui fica só o que é
 * dele. O que o sopro faz no mundo está em {@link BacteriaBreathEffects}.
 */
public class EntityBacteriaDragon extends EntityElementalDragon {
    public static final ResourceLocation FEMALE_LOOT = PoisonDragons.id("entities/bacteria_dragon_female");
    public static final ResourceLocation MALE_LOOT = PoisonDragons.id("entities/bacteria_dragon_male");
    public static final ResourceLocation SKELETON_LOOT = PoisonDragons.id("entities/bacteria_dragon_skeleton");
    public static final TagKey<EntityType<?>> TARGETS = TagKey.create(Registries.ENTITY_TYPE, PoisonDragons.id("bacteria_dragon_targets"));

    public EntityBacteriaDragon(EntityType<? extends EntityBacteriaDragon> type, Level level) {
        super(type, level, BacteriaDragonType.BACTERIA);
    }

    @Override
    public DragonVariant variant(int index) {
        return BacteriaVariant.byIndex(index);
    }

    @Override
    protected TagKey<EntityType<?>> targets() {
        return TARGETS;
    }

    // ---- imunidades

    @Override
    public boolean canBeAffected(@NotNull MobEffectInstance effect) {
        return effect.getEffect() != PDEffects.INFECTION.get() && super.canBeAffected(effect);
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return BacteriaDragonEvents.isElementDamage(source) || super.isInvulnerableTo(source);
    }

    // ---- ataques

    @Override
    protected void playBreathSound() {
        this.playSound(IafSoundRegistry.FIREDRAGON_BREATH, 4.0F, 1.0F);
    }

    @Override
    protected void breathImpact(Vec3 pos) {
        BacteriaBreathEffects.breathImpact(this.level(), pos, this);
    }

    @Override
    protected void shootCharge(double dirX, double dirY, double dirZ) {
        this.playSound(IafSoundRegistry.FIREDRAGON_BREATH, 4.0F, 0.6F);
        Vec3 dir = new Vec3(dirX, dirY, dirZ);
        if (!this.level().isClientSide && dir.lengthSqr() > 1.0E-6D) {
            BacteriaBreathEffects.charge(this.level(), this.getHeadPosition(), dir.normalize(), this);
        }
    }

    // ---- partículas (cliente). O teto por tique existe porque um adulto sopra por muitos segundos.

    /**
     * Jato de corrupção concentrado: um núcleo estreito e rápido de sangue e bactéria e, em volta, dois fios que giram
     * meia volta defasados (espiral dupla rosa-escura). A espiral gira com o tempo, então parece um parafuso avançando.
     * No alvo, a corrupção espirra para os lados.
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
        double speed = 0.55D + stage * 0.1D;
        double detail = particleDetail.applyAsDouble(head);
        // menos gotas, um pouco maiores: o jato continua cheio
        float swell = swell(detail);
        int core = detailed(Math.min(22, (int) (length * (0.5D + stage * 0.2D))), detail);
        float coreSize = (float) (0.12D + 0.08D * size) * swell;
        for (int i = 0; i < core; i++) {
            double t = this.random.nextDouble();
            double jitter = 0.04D * size;
            double v = speed * (0.85D + 0.3D * this.random.nextDouble());
            this.level().addParticle(CorruptionParticleOptions.core(0.35F + this.random.nextFloat() * 0.4F, coreSize),
                    head.x + path.x * t + this.random.nextGaussian() * jitter, head.y + path.y * t + this.random.nextGaussian() * jitter,
                    head.z + path.z * t + this.random.nextGaussian() * jitter, dir.x * v, dir.y * v, dir.z * v);
        }
        int strand = Math.max(2, detailed(Math.min(40, (int) (length * (1.0D + stage * 0.3D))), detail) & ~1);
        // hélice coerente: o ângulo de uma gota é turn(t) + k * distância. Para gotas de idades diferentes caírem na mesma
        // hélice, cada uma gira (por tique) o quanto a hélice gira mais o quanto ela avança vezes k
        float k = 0.9F;
        float turnRate = 0.3F;
        float turn = this.tickCount * turnRate;
        float radius = (float) (0.35D + 0.3D * size);
        float strandSize = (float) (0.13D + 0.06D * size) * swell;
        double v = speed * 0.9D;
        float spin = turnRate + k * (float) v;
        for (int i = 0; i < strand; i++) {
            float t = (i / 2 + this.random.nextFloat()) / (strand / 2.0F);
            boolean blood = (i & 1) == 0;
            float phase = turn + t * (float) length * k + (blood ? 0.0F : Mth.PI);
            this.level().addParticle(new CorruptionParticleOptions(phase, radius * (0.7F + 0.6F * t), spin, blood ? 0.0F : 1.0F, strandSize),
                    head.x + path.x * t, head.y + path.y * t, head.z + path.z * t, dir.x * v, dir.y * v, dir.z * v);
        }
        if (impact) {
            for (int i = 0; i < detailed(3 + stage * 2, detail); i++) {
                Vec3 spray = new Vec3(this.random.nextGaussian(), this.random.nextDouble() * 0.6D, this.random.nextGaussian()).normalize()
                        .scale(0.2D + this.random.nextDouble() * 0.2D).subtract(dir.scale(0.1D));
                this.level().addParticle(CorruptionParticleOptions.core(this.random.nextFloat(), coreSize * 0.8F), end.x, end.y, end.z,
                        spray.x, spray.y, spray.z);
                this.level().addParticle(ParticleTypes.CRIMSON_SPORE, end.x + this.random.nextGaussian() * size, end.y + this.random.nextDouble() * size,
                        end.z + this.random.nextGaussian() * size, 0.0D, 0.05D, 0.0D);
            }
        }
    }

    /** Esporos carmesins e gotas de sangue escorrendo; mais quando está agressivo. */
    @Override
    protected void elementEffects() {
        if (this.isModelDead()) {
            return;
        }
        if (this.random.nextInt(this.isAggressive() ? 5 : 20) == 0) {
            this.level().addParticle(ParticleTypes.CRIMSON_SPORE, this.getRandomX(0.8D), this.getY() + this.random.nextDouble() * this.getBbHeight(),
                    this.getRandomZ(0.8D), 0.0D, 0.02D, 0.0D);
        }
        if (this.random.nextInt(this.isAggressive() ? 8 : 30) == 0) {
            // gota de sangue: uma gota do núcleo do jato caindo devagar
            this.level().addParticle(CorruptionParticleOptions.core(0.0F, 0.05F), this.getRandomX(0.6D),
                    this.getY() + this.getBbHeight() * (0.3D + this.random.nextDouble() * 0.5D), this.getRandomZ(0.6D), 0.0D, -0.12D, 0.0D);
        }
    }

    @Override
    protected ParticleOptions puff() {
        return ParticleTypes.CRIMSON_SPORE;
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

    @Override
    public SoundEvent getRoarSound() {
        return this.isTeen() ? IafSoundRegistry.FIREDRAGON_TEEN_ROAR
                : this.shouldDropLoot() ? IafSoundRegistry.FIREDRAGON_ADULT_ROAR : IafSoundRegistry.FIREDRAGON_CHILD_ROAR;
    }

    // ---- itens e loot

    @Override
    public boolean isFood(@NotNull ItemStack stack) {
        return !stack.isEmpty() && stack.is(PDItems.BACTERIA_STEW.get());
    }

    @Override
    public Item getSummoningCrystal() {
        return PDItems.SUMMONING_CRYSTAL_BACTERIA.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return PDItems.BACTERIA_DRAGON_HEART.get();
    }

    @Override
    public Item getBloodItem() {
        return PDItems.BACTERIA_DRAGON_BLOOD.get();
    }

    @Override
    public Item getFleshItem() {
        return PDItems.BACTERIA_DRAGON_FLESH.get();
    }

    @Override
    public ItemStack getSkull() {
        return new ItemStack(PDItems.DRAGON_SKULL_BACTERIA.get());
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
