package com.glitchcat.poisondragons.item;

import com.github.alexthe666.iceandfire.item.ItemAlchemySword;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Espada de osso de dragão de sculk ({@code dragonbone_sword_sculk}): como as espadas elementais do Ice and Fire
 * ({@link ItemAlchemySword}); cada golpe solta um pulso sônico, {@value #PULSE_DAMAGE} de dano que ignora a armadura, e
 * escurece a visão por 5 s.
 */
public class ItemSculkDragonboneSword extends ItemAlchemySword {
    public static final float PULSE_DAMAGE = 3.0F;
    private static final int DARKNESS_TICKS = 100;

    public ItemSculkDragonboneSword() {
        super(PDMaterials.SCULK_DRAGONBONE_TIER);
    }

    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel level) {
            // o golpe acabou de dar a invulnerabilidade de meio segundo; o pulso faz parte do mesmo golpe
            int invulnerable = target.invulnerableTime;
            target.invulnerableTime = 0;
            target.hurt(PDDamageTypes.source(level, PDDamageTypes.DRAGON_SONIC, attacker, attacker), PULSE_DAMAGE);
            target.invulnerableTime = invulnerable;
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DARKNESS_TICKS, 0), attacker);
            target.knockback(1.0D, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
            level.sendParticles(PDParticles.SCULK_MOTE.get(), target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    8, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.04D);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.PLAYERS, 0.6F, 1.5F);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iceandfire.legendary_weapon.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("dragon_sword_sculk.hurt1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("dragon_sword_sculk.hurt2").withStyle(ChatFormatting.DARK_AQUA));
    }
}
