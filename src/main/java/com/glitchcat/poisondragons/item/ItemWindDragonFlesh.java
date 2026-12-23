package com.glitchcat.poisondragons.item;

import com.github.alexthe666.iceandfire.item.ItemDragonFlesh;
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Carne de dragão de vento: a comida do {@link ItemDragonFlesh} do Ice and Fire, com 10 s do efeito do dragão. */
public class ItemWindDragonFlesh extends ItemDragonFlesh {
    public ItemWindDragonFlesh() {
        super(0);
    }

    @Override
    public void onFoodEaten(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            entity.addEffect(new MobEffectInstance(PDEffects.WINDSWEPT.get(), 200, 0));
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.poisondragons.wind_dragon_flesh.desc").withStyle(ChatFormatting.WHITE));
    }
}
