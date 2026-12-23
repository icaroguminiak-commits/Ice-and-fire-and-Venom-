package com.glitchcat.poisondragons.effect;

import com.glitchcat.poisondragons.registry.PDDamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Peçonha Dracônica: como o veneno, mas pode matar e reduz a armadura (-2 por nível). Dragões de veneno e quem
 * veste o conjunto completo de escamas de veneno são imunes (tratado pelo agente de itens/entidades).
 */
public class DragonVenomEffect extends MobEffect {
    public DragonVenomEffect() {
        super(MobEffectCategory.HARMFUL, 0x9BD43A);
        this.addAttributeModifier(Attributes.ARMOR, "6f1c3a52-6b0e-4a39-9a0e-5f3c2d1b7e41", -2.0D, AttributeModifier.Operation.ADDITION);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        entity.hurt(PDDamageTypes.source(entity.level(), PDDamageTypes.DRAGON_VENOM), 1.0F + amplifier * 0.5F);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        int interval = Math.max(5, 30 >> amplifier);
        return duration % interval == 0;
    }
}
