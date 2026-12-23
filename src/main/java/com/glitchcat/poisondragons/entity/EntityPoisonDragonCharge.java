package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonCharge;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A carga do dragão de veneno: uma bola de peçonha. Voa como as cargas do Ice and Fire (que cuidam do dano direto no
 * alvo), deixa um rastro de gás e, ao estourar, contamina a área, envenena tudo em volta e deixa uma nuvem grande
 * ({@link PoisonBreathEffects#chargeImpact}).
 */
public class EntityPoisonDragonCharge extends EntityDragonCharge {
    private boolean burst;

    public EntityPoisonDragonCharge(EntityType<? extends Fireball> type, Level level) {
        super(type, level);
    }

    public EntityPoisonDragonCharge(EntityType<? extends Fireball> type, Level level, EntityDragonBase shooter, double ax, double ay, double az) {
        super(type, level, shooter, ax, ay, az);
    }

    @Override
    public void tick() {
        if (this.level().isClientSide) {
            float width = this.getBbWidth();
            for (int i = 0; i < 2; ++i) {
                this.level().addParticle(PDParticles.POISON_GAS.get(),
                        this.getX() + (this.random.nextDouble() - 0.5D) * width,
                        this.getY() + 0.5D + (this.random.nextDouble() - 0.5D) * width,
                        this.getZ() + (this.random.nextDouble() - 0.5D) * width, 0.0D, 0.01D, 0.0D);
            }
            if (this.random.nextInt(3) == 0) {
                this.level().addParticle(PDParticles.VENOM_DRIP.get(), this.getX(), this.getY() + 0.3D, this.getZ(), 0.0D, -0.05D, 0.0D);
            }
        }
        super.tick();
    }

    /** Rastro desenhado pelo {@code EntityDragonCharge#tick} a cada tique. */
    @Override
    protected @NotNull ParticleOptions getTrailParticle() {
        return PDParticles.POISON_GAS.get();
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    /**
     * O Ice and Fire aplica o dano direto no alvo e remove a carga; o estouro venenoso vem depois, uma vez só, para
     * qualquer impacto (mesmo com griefing desligado — aí só não contamina blocos).
     */
    @Override
    protected void onHit(@NotNull HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide && !this.burst && this.isRemoved() && result.getType() != HitResult.Type.MISS
                && this.getOwner() instanceof EntityDragonBase dragon) {
            this.burst = true;
            PoisonBreathEffects.chargeImpact(this.level(), this.position(), dragon);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE,
                    2.0F, 0.6F + this.random.nextFloat() * 0.2F);
        }
    }

    /** {@code cause} = quem monta o dragão, ou o próprio dragão (decidido pelo Ice and Fire). */
    @Override
    public DamageSource causeDamage(@Nullable Entity cause) {
        return PDDamageTypes.source(this.level(), PDDamageTypes.DRAGON_POISON, this, cause);
    }

    /** O estouro inteiro fica em {@link #onHit} (o Ice and Fire só chama isto quando o dragão pode fazer griefing). */
    @Override
    public void destroyArea(Level level, BlockPos center, EntityDragonBase destroyer) {
    }

    @Override
    public float getDamage() {
        return PDConfig.BREATH_DAMAGE.get().floatValue();
    }
}
