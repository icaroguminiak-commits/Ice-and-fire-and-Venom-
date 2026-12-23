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
 * O dragão fantasma: corpo, voo, montaria e rede do sopro vêm de {@link EntityElementalDragon}; aqui fica só o que é
 * dele. O que o sopro faz no mundo está em {@link GhostBreathEffects}.
 */
public class EntityGhostDragon extends EntityElementalDragon {
    public static final ResourceLocation FEMALE_LOOT = PoisonDragons.id("entities/ghost_dragon_female");
    public static final ResourceLocation MALE_LOOT = PoisonDragons.id("entities/ghost_dragon_male");
    public static final ResourceLocation SKELETON_LOOT = PoisonDragons.id("entities/ghost_dragon_skeleton");
    public static final TagKey<EntityType<?>> TARGETS = TagKey.create(Registries.ENTITY_TYPE, PoisonDragons.id("ghost_dragon_targets"));

    /** Tiques entre dois tiros do sopro. */
    private static final int SHOT_INTERVAL = 9;
    private long nextShot;

    public EntityGhostDragon(EntityType<? extends EntityGhostDragon> type, Level level) {
        super(type, level, GhostDragonType.GHOST);
    }

    @Override
    public DragonVariant variant(int index) {
        return GhostVariant.byIndex(index);
    }

    @Override
    protected TagKey<EntityType<?>> targets() {
        return TARGETS;
    }

    // ---- imunidades

    @Override
    public boolean canBeAffected(@NotNull MobEffectInstance effect) {
        return effect.getEffect() != PDEffects.HAUNTING.get() && super.canBeAffected(effect);
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return GhostDragonEvents.isElementDamage(source) || super.isInvulnerableTo(source);
    }

    // ---- ataques

    /** O jato só existe para a forja: contra alvos, o fantasma dispara, e o som fica por conta de cada tiro. */
    @Override
    protected void playBreathSound() {
        if (this.burningTarget != null) {
            this.playSound(IafSoundRegistry.LIGHTNINGDRAGON_BREATH, 3.0F, 1.5F);
        }
    }

    @Override
    protected void breathImpact(Vec3 pos) {
    }

    /** Um disparo a cada meio segundo (um pouco mais nos adultos, que atiram mais forte). */
    @Override
    protected boolean shootBreath(Vec3 head, Vec3 target) {
        Vec3 way = target.subtract(head);
        if (this.level().getGameTime() >= this.nextShot && way.lengthSqr() > 1.0E-4D) {
            this.nextShot = this.level().getGameTime() + SHOT_INTERVAL + this.getDragonStage() / 2;
            EntityEctoplasmShot.shoot(this, head, way.normalize(), false);
            this.playSound(IafSoundRegistry.GHOST_ATTACK, 1.5F + this.getDragonStage() * 0.3F, 0.7F + this.random.nextFloat() * 0.2F);
        }
        return true;
    }

    @Override
    protected void shootCharge(double dirX, double dirY, double dirZ) {
        this.playSound(IafSoundRegistry.GHOST_JUMPSCARE, 2.0F, 0.6F);
        Vec3 dir = new Vec3(dirX, dirY, dirZ);
        if (!this.level().isClientSide && dir.lengthSqr() > 1.0E-6D) {
            GhostBreathEffects.charge(this.level(), this.getHeadPosition(), dir.normalize(), this);
        }
    }

    // ---- partículas (cliente)

    /** O ectoplasma se junta na boca antes de cada tiro; na forja, um fio fino até a abertura. */
    @Override
    protected void breathParticles(Vec3 head, Vec3 end, boolean impact) {
        double detail = particleDetail.applyAsDouble(head);
        double r = Mth.clamp(this.getRenderSize() * 0.05D, 0.3D, 1.6D);
        for (int i = 0; i < detailed(3 + this.getDragonStage(), detail); i++) {
            Vec3 out = new Vec3(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian()).normalize().scale(r);
            this.level().addParticle(this.puff(), head.x + out.x, head.y + out.y, head.z + out.z, -out.x * 0.15D, -out.y * 0.15D, -out.z * 0.15D);
        }
        if (this.burningTarget != null) {
            Vec3 path = end.subtract(head);
            Vec3 dir = path.normalize().scale(0.5D);
            for (int i = 0; i < detailed((int) Math.min(24, path.length() * 1.5D), detail); i++) {
                double t = this.random.nextDouble();
                this.level().addParticle(this.puff(), head.x + path.x * t, head.y + path.y * t, head.z + path.z * t, dir.x, dir.y, dir.z);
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
        // 2..4 = azul, verde-piscina e púrpura
        return CorruptionParticleOptions.core(2.0F + this.random.nextFloat() * 2.0F, 0.13F);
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
        return !stack.isEmpty() && stack.is(PDItems.GHOST_STEW.get());
    }

    @Override
    public Item getSummoningCrystal() {
        return PDItems.SUMMONING_CRYSTAL_GHOST.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return PDItems.GHOST_DRAGON_HEART.get();
    }

    @Override
    public Item getBloodItem() {
        return PDItems.GHOST_DRAGON_BLOOD.get();
    }

    @Override
    public Item getFleshItem() {
        return PDItems.GHOST_DRAGON_FLESH.get();
    }

    @Override
    public ItemStack getSkull() {
        return new ItemStack(PDItems.DRAGON_SKULL_GHOST.get());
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
