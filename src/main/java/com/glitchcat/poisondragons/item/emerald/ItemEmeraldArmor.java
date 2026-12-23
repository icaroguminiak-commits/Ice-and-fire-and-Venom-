package com.glitchcat.poisondragons.item.emerald;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Armadura de esmeralda: a de diamante do jogo em verde (texturas recoloridas por {@code tools/esmeralda.py}), com o modelo
 * comum e os acabamentos de armadura. Bônus do conjunto em {@link EmeraldGear}.
 */
public class ItemEmeraldArmor extends ArmorItem {
    public ItemEmeraldArmor(Type type) {
        super(EmeraldGear.ARMOR, type, new Properties());
    }

    @Override
    public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return slot == EquipmentSlot.LEGS
                ? "poisondragons:textures/models/armor/emerald_layer_2.png"
                : "poisondragons:textures/models/armor/emerald_layer_1.png";
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.poisondragons.emerald_armor.set").withStyle(ChatFormatting.GREEN));
    }
}
