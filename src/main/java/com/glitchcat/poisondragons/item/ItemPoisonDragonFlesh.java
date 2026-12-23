package com.glitchcat.poisondragons.item;

import com.github.alexthe666.iceandfire.item.ItemDragonFlesh;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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
 * Carne de dragão de veneno. Subclasse do {@link ItemDragonFlesh} do Ice and Fire (mesma comida: 8 de fome, 0.8 de
 * saturação, carne) para que o loot "customize_to_dragon" e o resto do Ice and Fire a reconheçam; ao comer, em vez de
 * fogo/lentidão/raio, dá 5 s de Peçonha Dracônica e náusea.
 */
public class ItemPoisonDragonFlesh extends ItemDragonFlesh {
    public ItemPoisonDragonFlesh() {
        super(2);
    }

    @Override
    public void onFoodEaten(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            entity.addEffect(new MobEffectInstance(PDEffects.DRAGON_VENOM.get(), 100, 0));
            entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.poisondragons.poison_dragon_flesh.desc").withStyle(ChatFormatting.DARK_GREEN));
    }
}
