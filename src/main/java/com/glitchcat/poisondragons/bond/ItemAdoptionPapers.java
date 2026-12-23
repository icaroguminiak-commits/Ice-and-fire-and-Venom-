package com.glitchcat.poisondragons.bond;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Termo de Adoção: o dono assina no dragão, e quem recebe o papel o usa no mesmo dragão para ficar com ele ({@link DragonAdoption}). */
public class ItemAdoptionPapers extends Item {
    static final String TAG = "Adoption";

    public ItemAdoptionPapers() {
        super(new Item.Properties().stacksTo(1));
    }

    /** O que foi assinado, ou {@code null}. */
    @Nullable
    public static CompoundTag signed(ItemStack stack) {
        CompoundTag t = stack.getTagElement(TAG);
        return t != null && t.hasUUID("Dragon") && t.hasUUID("From") ? t : null;
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return signed(stack) != null || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        CompoundTag t = signed(stack);
        if (t == null) {
            tooltip.add(Component.translatable("item.poisondragons.adoption_papers.desc_0").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.poisondragons.adoption_papers.desc_1").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("item.poisondragons.adoption_papers.signed", t.getString("Name"), t.getString("FromName")).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("item.poisondragons.adoption_papers.accept").withStyle(ChatFormatting.GRAY));
        }
    }
}
