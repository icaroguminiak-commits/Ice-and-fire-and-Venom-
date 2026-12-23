package com.glitchcat.poisondragons.item;

import com.github.alexthe666.iceandfire.item.ItemAlchemySword;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Espada de osso de dragão de veneno ({@code dragonbone_sword_poison}). Subclasse da {@link ItemAlchemySword} do Ice
 * and Fire (mesmos atributos 3 / -2.4, brilho de encantamento, "Arma Lendária"); o golpe aplica Peçonha Dracônica,
 * lentidão e fraqueza (ver {@link PoisonWeapons#boneSwordHit}).
 */
public class ItemPoisonDragonboneSword extends ItemAlchemySword {
    public ItemPoisonDragonboneSword() {
        super(PDMaterials.POISON_DRAGONBONE_TIER);
    }

    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        PoisonWeapons.boneSwordHit(target, attacker);
        // o super do Ice and Fire só reage às espadas dele e depois chama SwordItem#hurtEnemy (gasta durabilidade)
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iceandfire.legendary_weapon.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("dragon_sword_poison.hurt1").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("dragon_sword_poison.hurt2").withStyle(ChatFormatting.DARK_GREEN));
    }
}
