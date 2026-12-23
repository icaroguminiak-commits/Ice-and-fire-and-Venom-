package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDItems;
import com.github.alexthe666.iceandfire.misc.IafSoundRegistry;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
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
 * O dragão de vento: corpo, voo, montaria e rede do sopro vêm de {@link EntityElementalDragon}; aqui fica só o que é
 * dele. O que o sopro faz no mundo está em {@link WindBreathEffects}.
 */
public class EntityWindDragon extends EntityElementalDragon {
    public static final ResourceLocation FEMALE_LOOT = PoisonDragons.id("entities/wind_dragon_female");
    public static final ResourceLocation MALE_LOOT = PoisonDragons.id("entities/wind_dragon_male");
    public static final ResourceLocation SKELETON_LOOT = PoisonDragons.id("entities/wind_dragon_skeleton");
    public static final TagKey<EntityType<?>> TARGETS = TagKey.create(Registries.ENTITY_TYPE, PoisonDragons.id("wind_dragon_targets"));

    public EntityWindDragon(EntityType<? extends EntityWindDragon> type, Level level) {
        super(type, level, WindDragonType.WIND);
    }

    @Override
    public DragonVariant variant(int index) {
        return WindVariant.byIndex(index);
    }

    @Override
    protected TagKey<EntityType<?>> targets() {
        return TARGETS;
    }

    // ---- imunidades

    @Override
    public boolean canBeAffected(@NotNull MobEffectInstance effect) {
        return effect.getEffect() != PDEffects.WINDSWEPT.get() && super.canBeAffected(effect);
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return WindDragonEvents.isElementDamage(source) || super.isInvulnerableTo(source);
    }

    // ---- ataques

    @Override
    protected void playBreathSound() {
        this.playSound(IafSoundRegistry.ICEDRAGON_BREATH, 4.0F, 1.4F);
    }

    @Override
    protected void breathImpact(Vec3 pos) {
        WindBreathEffects.breathImpact(this.level(), pos, this);
    }

    @Override
    protected void shootCharge(double dirX, double dirY, double dirZ) {
        this.playSound(IafSoundRegistry.ICEDRAGON_BREATH, 4.0F, 0.9F);
        Vec3 dir = new Vec3(dirX, dirY, dirZ);
        if (!this.level().isClientSide && dir.lengthSqr() > 1.0E-6D) {
            WindBreathEffects.charge(this.level(), this.getHeadPosition(), dir.normalize(), this);
        }
    }

    // ---- partículas (cliente). O teto por tique existe porque um adulto sopra por muitos segundos.

    /**
     * Um tornado deitado: o miolo é um jato branco, estreito e muito rápido, e três fios de ar giram em volta dele abrindo em
     * funil. No alvo, o ar se espalha em anel.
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
        double speed = 0.8D + stage * 0.12D;
        double detail = particleDetail.applyAsDouble(head);
        float swell = swell(detail);
        int core = detailed(Math.min(26, (int) (length * (0.7D + stage * 0.24D))), detail);
        float coreSize = (float) (0.13D + 0.12D * size) * swell;
        for (int i = 0; i < core; i++) {
            double t = this.random.nextDouble();
            double jitter = 0.04D * size;
            double v = speed * (1.0D + 0.4D * this.random.nextDouble());
            this.level().addParticle(CorruptionParticleOptions.core(-2.0F + this.random.nextFloat() * 0.7F, coreSize),
                    head.x + path.x * t + this.random.nextGaussian() * jitter, head.y + path.y * t + this.random.nextGaussian() * jitter,
                    head.z + path.z * t + this.random.nextGaussian() * jitter, dir.x * v, dir.y * v, dir.z * v);
        }
        int per = Math.max(1, detailed(Math.min(20, (int) (length * (0.5D + stage * 0.16D))), detail));
        float k = 1.1F;
        float turnRate = 0.55F;
        float turn = this.tickCount * turnRate;
        float radius = (float) (0.32D + 0.55D * size);
        float size0 = (float) (0.15D + 0.13D * size) * swell;
        double v = speed * 0.8D;
        float spin = turnRate + k * (float) v;
        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < per; i++) {
                float t = (i + this.random.nextFloat()) / per;
                float phase = turn + t * (float) length * k + strand * Mth.TWO_PI / 3.0F;
                this.level().addParticle(new CorruptionParticleOptions(phase, radius * (0.35F + 1.7F * t), spin, -1.7F + 0.6F * strand, size0 * (0.8F + 0.6F * t)),
                        head.x + path.x * t, head.y + path.y * t, head.z + path.z * t, dir.x * v, dir.y * v, dir.z * v);
            }
        }
        if (impact) {
            // o anel: gira no plano do alvo e abre
            for (int i = 0; i < detailed(4 + stage * 2, detail); i++) {
                this.level().addParticle(new CorruptionParticleOptions(this.random.nextFloat() * Mth.TWO_PI, radius * (2.0F + this.random.nextFloat() * 1.6F),
                                0.45F, -1.6F + this.random.nextFloat() * 1.2F, size0 * 1.3F),
                        end.x, end.y, end.z, -dir.x * 0.05D, -dir.y * 0.05D, -dir.z * 0.05D);
            }
            if (this.random.nextInt(3) == 0) {
                this.level().addParticle(ParticleTypes.CLOUD, end.x, end.y, end.z, this.random.nextGaussian() * 0.12D, 0.1D, this.random.nextGaussian() * 0.12D);
            }
        }
    }

    @Override
    protected void elementEffects() {
        if (!this.isModelDead() && this.random.nextInt(this.isAggressive() ? 6 : 24) == 0) {
            this.level().addParticle(this.puff(), this.getRandomX(0.8D), this.getY() + this.random.nextDouble() * this.getBbHeight(),
                    this.getRandomZ(0.8D), 0.0D, 0.02D, 0.0D);
        }
    }

    @Override
    protected ParticleOptions puff() {
        return ParticleTypes.CLOUD;
    }

    // ---- sons: os do dragão que empresta o corpo

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTeen() ? IafSoundRegistry.LIGHTNINGDRAGON_TEEN_IDLE
                : this.shouldDropLoot() ? IafSoundRegistry.LIGHTNINGDRAGON_ADULT_IDLE : IafSoundRegistry.LIGHTNINGDRAGON_CHILD_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return this.isTeen() ? IafSoundRegistry.LIGHTNINGDRAGON_TEEN_HURT
                : this.shouldDropLoot() ? IafSoundRegistry.LIGHTNINGDRAGON_ADULT_HURT : IafSoundRegistry.LIGHTNINGDRAGON_CHILD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.isTeen() ? IafSoundRegistry.LIGHTNINGDRAGON_TEEN_DEATH
                : this.shouldDropLoot() ? IafSoundRegistry.LIGHTNINGDRAGON_ADULT_DEATH : IafSoundRegistry.LIGHTNINGDRAGON_CHILD_DEATH;
    }

    @Override
    public SoundEvent getRoarSound() {
        return this.isTeen() ? IafSoundRegistry.LIGHTNINGDRAGON_TEEN_ROAR
                : this.shouldDropLoot() ? IafSoundRegistry.LIGHTNINGDRAGON_ADULT_ROAR : IafSoundRegistry.LIGHTNINGDRAGON_CHILD_ROAR;
    }

    // ---- itens e loot

    @Override
    public boolean isFood(@NotNull ItemStack stack) {
        return !stack.isEmpty() && stack.is(PDItems.WIND_STEW.get());
    }

    @Override
    public Item getSummoningCrystal() {
        return PDItems.SUMMONING_CRYSTAL_WIND.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return PDItems.WIND_DRAGON_HEART.get();
    }

    @Override
    public Item getBloodItem() {
        return PDItems.WIND_DRAGON_BLOOD.get();
    }

    @Override
    public Item getFleshItem() {
        return PDItems.WIND_DRAGON_FLESH.get();
    }

    @Override
    public ItemStack getSkull() {
        return new ItemStack(PDItems.DRAGON_SKULL_WIND.get());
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
