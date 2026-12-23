package com.glitchcat.poisondragons.item;

import com.glitchcat.poisondragons.entity.DragonVariant;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Escamas de um dragão deste mod ({@code dragonscales_<variante>}), como o {@code ItemDragonScales} do Ice and Fire. */
public class ItemVariantScales extends Item {
    public final DragonVariant variant;

    public ItemVariantScales(DragonVariant variant) {
        super(new Item.Properties());
        this.variant = variant;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(this.variant.translationKey()).withStyle(this.variant.color()));
    }
}
