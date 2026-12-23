package com.glitchcat.poisondragons.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Vendaval, do dragão dos ventos: anda 10% mais devagar por nível, uma rajada empurra para um lado qualquer a cada segundo e
 * as quedas doem 50% a mais ({@code WindDragonEvents}).
 */
public class WindsweptEffect extends MobEffect {
    public static final int COLOR = 0xD6E2EA;
    public static final float FALL_DAMAGE = 1.5F;

    public WindsweptEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "91c7a3de-5b0e-4a62-8f14-3d2b6e9a7c01", -0.10D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) {
            return;
        }
        double k = (0.22D + 0.08D * amplifier) * (1.0D - entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (k > 0.0D) {
            double angle = entity.getRandom().nextDouble() * Math.PI * 2.0D;
            entity.push(Math.cos(angle) * k, entity.onGround() ? 0.12D : 0.0D, Math.sin(angle) * k);
            entity.hurtMarked = true;
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }
}
