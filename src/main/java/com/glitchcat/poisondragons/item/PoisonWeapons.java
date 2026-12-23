package com.glitchcat.poisondragons.item;

import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * Efeitos "ao acertar" das armas de veneno, no mesmo espírito das armas elementais do Ice and Fire
 * ({@code ItemAlchemySword} e {@code DragonSteelOverrides#hurtEnemy}).
 */
public final class PoisonWeapons {
    /** Duração dos efeitos da espada de osso de dragão de veneno (como os 5 s de fogo da espada de fogo). */
    public static final int BONE_SWORD_EFFECT_TICKS = 100;

    private PoisonWeapons() {
    }

    /**
     * Espada de osso de dragão de veneno: peçonha + lentidão + fraqueza e empurrão. O dano a mais contra dragões vem do
     * ciclo de elementos ({@code ElementCycleEvents}).
     */
    public static void boneSwordHit(LivingEntity target, LivingEntity attacker) {
        target.addEffect(new MobEffectInstance(PDEffects.DRAGON_VENOM.get(), BONE_SWORD_EFFECT_TICKS, 0), attacker);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, BONE_SWORD_EFFECT_TICKS, 1), attacker);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, BONE_SWORD_EFFECT_TICKS, 0), attacker);
        target.knockback(1.0D, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
        venomParticles(target);
    }

    private static void venomParticles(LivingEntity target) {
        if (target.level() instanceof ServerLevel server) {
            server.sendParticles(PDParticles.VENOM_DRIP.get(), target.getX(), target.getY() + target.getBbHeight() * 0.6D,
                    target.getZ(), 8, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.02D);
        }
    }
}
