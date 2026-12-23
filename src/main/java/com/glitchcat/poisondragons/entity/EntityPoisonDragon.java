package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.iceandfire.message.MessageDragonSyncFire;
import com.github.alexthe666.iceandfire.misc.IafSoundRegistry;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * O dragão de veneno: modelo e animações do dragão de raio do Ice and Fire, comportamento de {@link EntityElementalDragon}
 * e, dele mesmo:
 * <ul>
 *     <li>sopro = jato contínuo de gás tóxico ({@link PDParticles#POISON_GAS}), sincronizado pelo
 *     {@link MessageDragonSyncFire} do Ice and Fire; o impacto fica em {@link PoisonBreathEffects};</li>
 *     <li>carga = {@link EntityPoisonDragonCharge} (bola de peçonha), na IA e para quem monta;</li>
 *     <li>imune a veneno, Peçonha Dracônica e aos danos {@code dragon_poison}/{@code dragon_venom};</li>
 *     <li>abastece a forja de veneno (ver {@link EntityElementalDragon}).</li>
 * </ul>
 * Contrato usado por outras áreas: {@code dragonType == PoisonDragonType.POISON}; variante 0..3 = {@link PoisonVariant};
 * {@link #getVariantName(int)} = "jade_", "peridot_", "chartreuse_", "sulfur_"; {@link #createEgg} devolve um
 * {@link EntityPoisonDragonEgg} e chama {@link GeneticsHooks#onEggCreated}.
 */
public class EntityPoisonDragon extends EntityElementalDragon {
    public static final ResourceLocation FEMALE_LOOT = PoisonDragons.id("entities/poison_dragon_female");
    public static final ResourceLocation MALE_LOOT = PoisonDragons.id("entities/poison_dragon_male");
    public static final ResourceLocation SKELETON_LOOT = PoisonDragons.id("entities/poison_dragon_skeleton");
    /** Criaturas que ele caça além de jogadores e aldeões (equivale ao {@code lightning_dragon_targets} do Ice and Fire). */
    public static final TagKey<EntityType<?>> TARGETS = TagKey.create(Registries.ENTITY_TYPE, PoisonDragons.id("poison_dragon_targets"));

    /** O chiado do sopro de gelo, mais grave, soa como gás escapando. */
    private static final float BREATH_PITCH = 0.75F;
    private static final float CHARGE_PITCH = 0.55F;

    public EntityPoisonDragon(EntityType<? extends EntityPoisonDragon> type, Level level) {
        super(type, level, PoisonDragonType.POISON);
        this.setPathfindingMalus(BlockPathTypes.LAVA, 8.0F);
    }

    public PoisonVariant getPoisonVariant() {
        return PoisonVariant.byIndex(getVariant());
    }

    @Override
    public DragonVariant variant(int index) {
        return PoisonVariant.byIndex(index);
    }

    @Override
    protected TagKey<EntityType<?>> targets() {
        return TARGETS;
    }

    /** Bicho de pântano: caça ao anoitecer e à noite, e a chuva também o acorda. Dorme nos dias secos. */
    @Override
    public boolean isTimeToWake() {
        return !this.level().isDay() || this.level().isRaining() || this.getCommand() == 2;
    }

    @Override
    public boolean canBeAffected(@NotNull MobEffectInstance effect) {
        return !PoisonDragonEvents.isPoisonEffect(effect.getEffect()) && super.canBeAffected(effect);
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return PoisonDragonEvents.isPoisonDamage(source) || super.isInvulnerableTo(source);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Ataques
    // ------------------------------------------------------------------------------------------------------------

    /** Cospe uma bola de peçonha da boca na direção dada (com a mesma imprecisão das cargas do Ice and Fire). */
    @Override
    protected void shootCharge(double dirX, double dirY, double dirZ) {
        Vec3 head = this.getHeadPosition();
        double x = dirX + this.random.nextGaussian() * 0.0075D;
        double y = dirY + this.random.nextGaussian() * 0.0075D;
        double z = dirZ + this.random.nextGaussian() * 0.0075D;
        this.playSound(IafSoundRegistry.ICEDRAGON_BREATH, 4.0F, CHARGE_PITCH);
        if (!this.level().isClientSide) {
            EntityPoisonDragonCharge charge = new EntityPoisonDragonCharge(PDEntities.POISON_DRAGON_CHARGE.get(), this.level(), this, x, y, z);
            charge.setPos(head.x, head.y, head.z);
            this.level().addFreshEntity(charge);
        }
    }

    @Override
    protected void playBreathSound() {
        this.playSound(IafSoundRegistry.ICEDRAGON_BREATH, 4.0F, BREATH_PITCH);
    }

    @Override
    protected void breathImpact(Vec3 pos) {
        PoisonBreathEffects.breathImpact(this.level(), pos, this);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Partículas (cliente)
    // ------------------------------------------------------------------------------------------------------------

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
        for (int i = 0, count = 3 + stage * 2; i < count; i++) {
            double t = this.random.nextDouble();
            double spread = (0.1D + t * 0.6D) * size;
            double speed = 0.15D + this.random.nextDouble() * 0.25D;
            this.level().addParticle(PDParticles.POISON_GAS.get(),
                    head.x + path.x * t + this.random.nextGaussian() * spread,
                    head.y + path.y * t + this.random.nextGaussian() * spread,
                    head.z + path.z * t + this.random.nextGaussian() * spread,
                    dir.x * speed + this.random.nextGaussian() * 0.02D,
                    dir.y * speed + this.random.nextGaussian() * 0.02D,
                    dir.z * speed + this.random.nextGaussian() * 0.02D);
        }
        if (impact) {
            // o gás bate e rola em volta do ponto de impacto
            for (int i = 0, count = 2 + stage; i < count; i++) {
                this.level().addParticle(PDParticles.POISON_GAS.get(),
                        end.x + this.random.nextGaussian() * size, end.y + this.random.nextDouble() * size, end.z + this.random.nextGaussian() * size,
                        this.random.nextGaussian() * 0.05D, 0.02D + this.random.nextDouble() * 0.03D, this.random.nextGaussian() * 0.05D);
            }
        }
    }

    /** Peçonha pingando da boca: muito quando sopra/ataca, de vez em quando em repouso. */
    @Override
    protected void elementEffects() {
        if (this.isModelDead() || this.isSleeping()) {
            return;
        }
        Animation animation = this.getAnimation();
        boolean angry = this.isAggressive() || animation == ANIMATION_ROAR || animation == ANIMATION_EPIC_ROAR
                || animation == ANIMATION_BITE || animation == ANIMATION_FIRECHARGE;
        int chance = this.isBreathingFire() ? 3 : angry ? 5 : 90;
        if (this.random.nextInt(chance) == 0) {
            Vec3 head = this.getHeadPosition();
            double scale = this.getRenderSize() * 0.3D;
            double spread = 0.08D * scale;
            this.level().addParticle(PDParticles.VENOM_DRIP.get(),
                    head.x + this.random.nextGaussian() * spread, head.y - 0.05D * scale, head.z + this.random.nextGaussian() * spread,
                    0.0D, -0.02D, 0.0D);
        }
    }

    @Override
    protected ParticleOptions puff() {
        return PDParticles.POISON_GAS.get();
    }

    // ------------------------------------------------------------------------------------------------------------
    // Sons (do dragão de raio, cujo modelo ele usa)
    // ------------------------------------------------------------------------------------------------------------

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

    /** Filhote tentando soprar: uma baforada, não um chiado de fogo apagando. */
    @Override
    public SoundEvent getBabyFireSound() {
        return SoundEvents.PUFFER_FISH_BLOW_OUT;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Itens e loot
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public boolean isFood(@NotNull ItemStack stack) {
        return !stack.isEmpty() && stack.is(PDItems.POISON_STEW.get());
    }

    @Override
    public Item getSummoningCrystal() {
        return PDItems.SUMMONING_CRYSTAL_POISON.get();
    }

    @Override
    public ItemLike getHeartItem() {
        return PDItems.POISON_DRAGON_HEART.get();
    }

    @Override
    public Item getBloodItem() {
        return PDItems.POISON_DRAGON_BLOOD.get();
    }

    @Override
    public Item getFleshItem() {
        return PDItems.POISON_DRAGON_FLESH.get();
    }

    @Override
    public ItemStack getSkull() {
        return new ItemStack(PDItems.DRAGON_SKULL_POISON.get());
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
