package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.misc.IafSoundRegistry;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * O dragão de sculk, da Deep Dark: modelo e animações do dragão de fogo do Ice and Fire, comportamento de
 * {@link EntityElementalDragon} e, dele mesmo, o que o Warden faz:
 * <ul>
 *     <li>sopro = jato sônico ({@link PDParticles#ECHO_WAVE}): dano que ignora armadura, Escuridão e sculk nos blocos
 *     ({@link SonicBreathEffects});</li>
 *     <li>ataque carregado = explosão sônica em linha reta, que atravessa paredes;</li>
 *     <li>selvagem, dorme até ouvir alguém: passos de quem não está agachado (nem sobre lã) perto dele o acordam;</li>
 *     <li>imune à Escuridão e a dano sônico; domado, acorda à noite.</li>
 * </ul>
 * O genoma selvagem tem a pele de sculk, os tentáculos e a caixa torácica com o coração aceso (ver {@code Covering} e
 * {@code MorphParts}).
 */
public class EntitySculkDragon extends EntityElementalDragon {
    public static final ResourceLocation FEMALE_LOOT = PoisonDragons.id("entities/sculk_dragon_female");
    public static final ResourceLocation MALE_LOOT = PoisonDragons.id("entities/sculk_dragon_male");
    public static final ResourceLocation SKELETON_LOOT = PoisonDragons.id("entities/sculk_dragon_skeleton");
    public static final TagKey<EntityType<?>> TARGETS = TagKey.create(Registries.ENTITY_TYPE, PoisonDragons.id("sculk_dragon_targets"));

    /** Até onde (blocos) o dragão dormindo escuta passos, e a cada quantos ticks. */
    public static final double HEARING_RANGE = 18.0D;
    private static final int HEARING_INTERVAL = 10;
    /** Passos ouvidos até acordar: a primeira vez só avisa, como o sensor e o grito do sculk. */
    private static final int HEARING_LIMIT = 2;

    private int heard;
    private int lastHeard;

    public EntitySculkDragon(EntityType<? extends EntitySculkDragon> type, Level level) {
        super(type, level, SculkDragonType.SCULK);
        this.setPathfindingMalus(BlockPathTypes.LAVA, 8.0F);
    }

    @Override
    public DragonVariant variant(int index) {
        return SculkVariant.byIndex(index);
    }

    @Override
    protected TagKey<EntityType<?>> targets() {
        return TARGETS;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Sono e audição
    // ------------------------------------------------------------------------------------------------------------

    /** Selvagem, só acorda com barulho ({@link #listen}); domado, tem o ciclo dos dragões da noite. */
    @Override
    public boolean isTimeToWake() {
        return this.getCommand() == 2 || this.isTame() && !this.level().isDay() || this.tickCount - this.lastHeard < 1200 && this.heard >= HEARING_LIMIT;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide && this.isSleeping() && !this.isTame() && (this.tickCount + this.getId()) % HEARING_INTERVAL == 0) {
            this.listen();
        }
    }

    private void listen() {
        Player noisy = this.loudestPlayer();
        if (noisy == null) {
            if (this.heard > 0 && this.tickCount - this.lastHeard > 300) {
                this.heard = 0;
            }
            return;
        }
        if (this.heard > 0 && this.tickCount - this.lastHeard < 40) {
            return; // o mesmo barulho
        }
        this.heard++;
        this.lastHeard = this.tickCount;
        if (this.heard < HEARING_LIMIT) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.HOSTILE, 3.0F, 0.7F);
            return;
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_LISTENING_ANGRY, SoundSource.HOSTILE, 4.0F, 0.6F);
        this.setInSittingPose(false);
        this.setTarget(noisy);
    }

    /** O jogador mais perto que esteja fazendo barulho. */
    @Nullable
    private Player loudestPlayer() {
        Player best = null;
        double bestDist = HEARING_RANGE * HEARING_RANGE;
        for (Player player : this.level().players()) {
            double dist = this.distanceToSqr(player);
            if (dist < bestDist && this.hears(player)) {
                best = player;
                bestDist = dist;
            }
        }
        return best;
    }

    private boolean hears(Player player) {
        if (player.isSpectator() || player.isCreative() || player.isSteppingCarefully() || SculkDragonEvents.hasFullSculkArmor(player)
                || !player.onGround() && !player.isInWater() || player.getBlockStateOn().is(BlockTags.DAMPENS_VIBRATIONS)) {
            return false;
        }
        // no servidor, o deslocamento do jogador sai da posição dele no tick anterior
        double dx = player.getX() - player.xOld;
        double dz = player.getZ() - player.zOld;
        return player.walkDist - player.walkDistO > 0.01F || dx * dx + dz * dz > 1.0E-4D;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Imunidades
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public boolean canBeAffected(@NotNull MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.DARKNESS && super.canBeAffected(effect);
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return SculkDragonEvents.isSonicDamage(source) || super.isInvulnerableTo(source);
    }

    /** O próprio passo dele não aciona os sensores de sculk em volta do ninho. */
    @Override
    public boolean dampensVibrations() {
        return true;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Ataques
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected void shootCharge(double dirX, double dirY, double dirZ) {
        this.playSound(SoundEvents.WARDEN_SONIC_BOOM, 4.0F, 0.8F);
        if (!this.level().isClientSide) {
            Vec3 dir = new Vec3(dirX, dirY, dirZ);
            if (dir.lengthSqr() > 1.0E-6D) {
                SonicBreathEffects.sonicBoom(this.level(), this.getHeadPosition(), dir.normalize(), this);
            }
        }
    }

    @Override
    public void setAnimation(Animation animation) {
        if (animation == ANIMATION_FIRECHARGE && this.getAnimation() != ANIMATION_FIRECHARGE && !this.level().isClientSide) {
            this.playSound(SoundEvents.WARDEN_SONIC_CHARGE, 4.0F, 0.9F);
        }
        super.setAnimation(animation);
    }

    @Override
    protected void playBreathSound() {
        this.playSound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 2.5F, 0.55F + this.random.nextFloat() * 0.1F);
    }

    @Override
    protected void breathImpact(Vec3 pos) {
        SonicBreathEffects.breathImpact(this.level(), pos, this);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Partículas (cliente)
    // ------------------------------------------------------------------------------------------------------------

    /** Anéis de som que crescem ao longo do jato, com fagulhas de sculk entre eles. */
    @Override
    protected void breathParticles(Vec3 head, Vec3 end, boolean impact) {
        Vec3 path = end.subtract(head);
        double length = path.length();
        if (length < 0.01D) {
            return;
        }
        Vec3 dir = path.scale(1.0D / length);
        int stage = this.getDragonStage();
        float size = Mth.clamp(this.getRenderSize() * 0.08F, 0.55F, 3.0F);
        // um anel novo por tick, sempre da boca para a frente: o olho lê a onda andando
        double step = this.tickCount % 6 / 6.0D;
        for (double t = step * Math.min(1.0D, 6.0D / length); t <= 1.0D; t += Math.max(0.12D, 5.0D / length)) {
            this.level().addParticle(PDParticles.ECHO_WAVE.get(), head.x + path.x * t, head.y + path.y * t, head.z + path.z * t,
                    dir.x * 0.35D, dir.y * 0.35D, dir.z * 0.35D);
        }
        for (int i = 0; i < 1 + stage; i++) {
            double t = this.random.nextDouble();
            double spread = (0.1D + t * 0.5D) * size;
            this.level().addParticle(this.random.nextInt(4) == 0 ? ParticleTypes.SCULK_SOUL : PDParticles.SCULK_MOTE.get(),
                    head.x + path.x * t + this.random.nextGaussian() * spread, head.y + path.y * t + this.random.nextGaussian() * spread,
                    head.z + path.z * t + this.random.nextGaussian() * spread, dir.x * 0.1D, dir.y * 0.1D, dir.z * 0.1D);
        }
        if (impact) {
            for (int i = 0; i < 1 + stage; i++) {
                this.level().addParticle(PDParticles.SCULK_MOTE.get(),
                        end.x + this.random.nextGaussian() * size, end.y + this.random.nextDouble() * size, end.z + this.random.nextGaussian() * size,
                        this.random.nextGaussian() * 0.06D, 0.03D + this.random.nextDouble() * 0.04D, this.random.nextGaussian() * 0.06D);
            }
        }
    }

    /** Motas de sculk caindo do corpo e o coração batendo, mais rápido quando ele está bravo. */
    @Override
    protected void elementEffects() {
        if (this.isModelDead()) {
            return;
        }
        boolean angry = this.isAggressive() || this.isBreathingFire() || this.getAnimation() == ANIMATION_FIRECHARGE;
        if (this.random.nextInt(angry ? 6 : 24) == 0) {
            this.level().addParticle(PDParticles.SCULK_MOTE.get(), this.getRandomX(0.8D), this.getY() + this.random.nextDouble() * this.getBbHeight(),
                    this.getRandomZ(0.8D), 0.0D, 0.01D, 0.0D);
        }
        int beat = angry ? 20 : this.isSleeping() ? 80 : 45;
        if (this.getDragonStage() >= 3 && (this.tickCount + this.getId()) % beat == 0) {
            this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE,
                    angry ? 3.0F : 1.4F, 0.75F, false);
        }
    }

    @Override
    protected ParticleOptions puff() {
        return PDParticles.SCULK_MOTE.get();
    }

    // ------------------------------------------------------------------------------------------------------------
    // Sons: a voz do dragão de fogo, grave, e a do Warden nos adultos
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.8F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.isTeen() ? IafSoundRegistry.FIREDRAGON_TEEN_IDLE
                : this.shouldDropLoot() ? SoundEvents.WARDEN_AMBIENT : IafSoundRegistry.FIREDRAGON_CHILD_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return this.isTeen() ? IafSoundRegistry.FIREDRAGON_TEEN_HURT
                : this.shouldDropLoot() ? SoundEvents.WARDEN_HURT : IafSoundRegistry.FIREDRAGON_CHILD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.isTeen() ? IafSoundRegistry.FIREDRAGON_TEEN_DEATH
                : this.shouldDropLoot() ? SoundEvents.WARDEN_DEATH : IafSoundRegistry.FIREDRAGON_CHILD_DEATH;
    }

    @Override
    public SoundEvent getRoarSound() {
        return this.isTeen() ? IafSoundRegistry.FIREDRAGON_TEEN_ROAR
                : this.shouldDropLoot() ? SoundEvents.WARDEN_ROAR : IafSoundRegistry.FIREDRAGON_CHILD_ROAR;
    }

    @Override
    public SoundEvent getBabyFireSound() {
        return SoundEvents.SCULK_CLICKING;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Itens e loot
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public boolean isFood(@NotNull ItemStack stack) {
        return !stack.isEmpty() && stack.is(PDItems.SCULK_STEW.get());
    }

    @Override
    public Item getSummoningCrystal() {
        return PDItems.SUMMONING_CRYSTAL_SCULK.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return PDItems.SCULK_DRAGON_HEART.get();
    }

    @Override
    public Item getBloodItem() {
        return PDItems.SCULK_DRAGON_BLOOD.get();
    }

    @Override
    public Item getFleshItem() {
        return PDItems.SCULK_DRAGON_FLESH.get();
    }

    @Override
    public ItemStack getSkull() {
        return new ItemStack(PDItems.DRAGON_SKULL_SCULK.get());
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
