package com.glitchcat.poisondragons.effect;

import com.github.alexthe666.iceandfire.misc.IafSoundRegistry;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Assombração, do dragão fantasma: mais lento, golpe mais fraco, e o jogador ouve sussurros de vez em quando (só ele).
 */
public class HauntingEffect extends MobEffect {
    /** Verde-azulado de ectoplasma. */
    public static final int COLOR = 0x4FE0D0;
    /** Média de um sussurro a cada 6 segundos. */
    private static final int WHISPER_CHANCE = 6;

    public HauntingEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "5b0f6d0a-6a43-4f3e-9f3f-7a0d7f0d5c11", -0.15D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        this.addAttributeModifier(Attributes.ATTACK_DAMAGE, "9d5a2f0c-54f1-4c0b-8a35-0c2a3d1f7e42", -0.2D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide && entity instanceof Player player && player.getRandom().nextInt(WHISPER_CHANCE) == 0) {
            player.playNotifySound(IafSoundRegistry.GHOST_IDLE, SoundSource.HOSTILE, 0.35F, 0.6F + player.getRandom().nextFloat() * 0.3F);
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }
}
