package com.glitchcat.poisondragons.item;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * O que o golpe das ferramentas de aço dracônico faz em cada elemento, na medida das do Ice and Fire
 * ({@code DragonSteelOverrides#hurtEnemy}: 15 s de fogo, 15 s congelado, um raio): um efeito de 15 s e empurrão.
 */
public final class DragonsteelHits {
    public static final int EFFECT_TICKS = 300;
    /** Alcance da implosão dos golpes de aço de fantasma (blocos). */
    private static final double IMPLOSION_REACH = 4.0D;
    /** Pulso sônico do aço de sculk: ignora a armadura, como o sopro. */
    public static final float SCULK_PULSE = 4.0F;
    /** Golpe de água em quem não suporta água (enderman, blaze, strider). */
    public static final float WATER_SENSITIVE_DAMAGE = 6.0F;

    private DragonsteelHits() {
    }

    public static void hit(ModDragon dragon, LivingEntity target, LivingEntity attacker) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        double knockback = 1.0D;
        switch (dragon) {
            case POISON -> {
                target.addEffect(new MobEffectInstance(PDEffects.DRAGON_VENOM.get(), EFFECT_TICKS, 0), attacker);
                burst(level, target, PDParticles.VENOM_DRIP.get());
            }
            case SCULK -> {
                extraDamage(level, target, attacker, PDDamageTypes.DRAGON_SONIC, SCULK_PULSE);
                target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, EFFECT_TICKS, 0), attacker);
                burst(level, target, PDParticles.SCULK_MOTE.get());
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.PLAYERS, 0.6F, 1.5F);
            }
            case WATER -> {
                // o jato pressurizado empurra o dobro
                knockback = 2.0D;
                if (target.isSensitiveToWater()) {
                    extraDamage(level, target, attacker, PDDamageTypes.DRAGON_WATER, WATER_SENSITIVE_DAMAGE);
                }
                target.addEffect(new MobEffectInstance(PDEffects.SOAKED.get(), EFFECT_TICKS, 0), attacker);
                burst(level, target, ParticleTypes.SPLASH);
            }
            case BACTERIA -> {
                // a infecção entra pelo golpe e passa para quem estiver em volta
                target.addEffect(new MobEffectInstance(PDEffects.INFECTION.get(), EFFECT_TICKS, 0), attacker);
                burst(level, target, ParticleTypes.CRIMSON_SPORE);
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.7F, 0.6F);
            }
            case GHOST -> {
                // implosão: quem está em volta é puxado para o alvo; ele mesmo quase não é empurrado
                knockback = 0.3D;
                target.addEffect(new MobEffectInstance(PDEffects.HAUNTING.get(), EFFECT_TICKS, 0), attacker);
                Vec3 center = target.getBoundingBox().getCenter();
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(IMPLOSION_REACH),
                        e -> e != target && e != attacker && !e.isAlliedTo(attacker) && !(e instanceof OwnableEntity pet && attacker.equals(pet.getOwner())))) {
                    Vec3 way = center.subtract(near.getBoundingBox().getCenter());
                    near.setDeltaMovement(near.getDeltaMovement().add(way.normalize().scale(0.55D)));
                    near.hurtMarked = true;
                }
                burst(level, target, ParticleTypes.SOUL);
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.2F, 0.7F);
            }
            case WIND -> {
                // o vórtice: o alvo sobe e quem está em volta é puxado para debaixo dele
                knockback = 0.4D;
                target.addEffect(new MobEffectInstance(PDEffects.WINDSWEPT.get(), EFFECT_TICKS, 0), attacker);
                Vec3 center = target.getBoundingBox().getCenter();
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(IMPLOSION_REACH),
                        e -> e != target && e != attacker && !e.isAlliedTo(attacker) && !(e instanceof OwnableEntity pet && attacker.equals(pet.getOwner())))) {
                    Vec3 way = center.subtract(near.getBoundingBox().getCenter());
                    near.setDeltaMovement(near.getDeltaMovement().add(way.normalize().scale(0.5D)));
                    near.hurtMarked = true;
                }
                double lift = 0.62D * (1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                target.setDeltaMovement(target.getDeltaMovement().add(0.0D, Math.max(0.0D, lift), 0.0D));
                target.hurtMarked = true;
                burst(level, target, ParticleTypes.CLOUD);
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.7F, 1.5F);
            }
            case END -> {
                // arrancado pelo vazio: aparece num ponto próximo, e lá fica preso
                knockback = 0.2D;
                burst(level, target, ParticleTypes.REVERSE_PORTAL);
                for (int i = 0; i < 8 && !target.hasEffect(PDEffects.VOID_TOUCH.get()); i++) {
                    double x = target.getX() + (target.getRandom().nextDouble() - 0.5D) * 12.0D, z = target.getZ() + (target.getRandom().nextDouble() - 0.5D) * 12.0D;
                    if (target.randomTeleport(x, target.getY() + target.getRandom().nextInt(5) - 1, z, false)) {
                        break;
                    }
                }
                target.addEffect(new MobEffectInstance(PDEffects.VOID_TOUCH.get(), EFFECT_TICKS, 0), attacker);
                burst(level, target, ParticleTypes.PORTAL);
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.8F);
            }
            default -> {
            }
        }
        target.knockback(knockback, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
    }

    /** Dano do elemento somado ao golpe, que acabou de dar a invulnerabilidade de meio segundo e engoliria este. */
    static void extraDamage(ServerLevel level, LivingEntity target, LivingEntity attacker, ResourceKey<DamageType> type, float amount) {
        int invulnerable = target.invulnerableTime;
        target.invulnerableTime = 0;
        target.hurt(PDDamageTypes.source(level, type, attacker, attacker), amount);
        target.invulnerableTime = invulnerable;
    }

    static void burst(ServerLevel level, LivingEntity target, ParticleOptions particle) {
        level.sendParticles(particle, target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(), 8,
                target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.04D);
    }

    /** Linha do tooltip das ferramentas (equivalente a {@code dragon_sword_*.hurt2}). */
    public static Component tooltip(ModDragon dragon) {
        return Component.translatable("dragonsteel_" + dragon.id + ".hurt").withStyle(dragon.color);
    }
}
