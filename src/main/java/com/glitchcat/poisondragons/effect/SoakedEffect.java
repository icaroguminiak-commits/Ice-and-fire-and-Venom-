package com.glitchcat.poisondragons.effect;

import com.glitchcat.poisondragons.registry.PDDamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Encharcado, do dragão de água: pesado de água (-10% de velocidade e -10% de velocidade de ataque por nível), o fogo
 * apaga e não pega, e quem não suporta água (enderman, blaze, strider) perde vida aos poucos. Raio em quem está
 * encharcado dói 50% a mais ({@code ElementCycleEvents}).
 */
public class SoakedEffect extends MobEffect {
    public SoakedEffect() {
        super(MobEffectCategory.HARMFUL, 0x2FA3D6);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "3a8f5e0c-2c1b-4d77-9a51-6c0f7b2e8d14", -0.10D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        this.addAttributeModifier(Attributes.ATTACK_SPEED, "a1d42b6e-55c3-4f0e-8d27-0b9e3c71f6a2", -0.10D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.isOnFire()) {
            entity.clearFire();
        }
        if (entity.isSensitiveToWater() && entity.tickCount % 20 == 0) {
            entity.hurt(PDDamageTypes.source(entity.level(), PDDamageTypes.DRAGON_WATER), 1.0F + amplifier);
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }
}
