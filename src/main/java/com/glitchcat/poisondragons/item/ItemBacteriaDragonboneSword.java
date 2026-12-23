package com.glitchcat.poisondragons.item;

import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.github.alexthe666.iceandfire.item.ItemAlchemySword;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Espada de osso de dragão de bactéria ({@code dragonbone_sword_bacteria}): dano extra do elemento e o efeito dele por 5 s. */
public class ItemBacteriaDragonboneSword extends ItemAlchemySword {
    public static final float EXTRA_DAMAGE = 3.0F;

    public ItemBacteriaDragonboneSword() {
        super(PDMaterials.BACTERIA_DRAGONBONE_TIER);
    }

    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel level) {
            // o golpe acabou de dar meio segundo de invulnerabilidade, que engoliria o dano extra
            int invulnerable = target.invulnerableTime;
            target.invulnerableTime = 0;
            target.hurt(PDDamageTypes.source(level, PDDamageTypes.DRAGON_BACTERIA, attacker, attacker), EXTRA_DAMAGE);
            target.invulnerableTime = invulnerable;
            target.addEffect(new MobEffectInstance(PDEffects.INFECTION.get(), 100, 0), attacker);
            target.knockback(1.0D, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    8, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.04D);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iceandfire.legendary_weapon.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("dragon_sword_bacteria.hurt1").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("dragon_sword_bacteria.hurt2").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
