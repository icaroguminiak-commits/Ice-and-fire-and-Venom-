package com.glitchcat.poisondragons.item;

import com.github.alexthe666.iceandfire.item.ItemSummoningCrystal;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Cristal de invocação de um dragão deste mod. O {@link ItemSummoningCrystal} do Ice and Fire já funciona para qualquer
 * dragão (o vínculo é feito pelo {@code EntityDragonBase#mobInteract} quando o item é o {@code getSummoningCrystal()}
 * do dragão; o uso teleporta pelo UUID gravado). Só o tooltip compara com os cristais do Ice and Fire, então ele é
 * sobrescrito para mostrar o nome do dragão certo.
 */
public class ItemModSummoningCrystal extends ItemSummoningCrystal {
    private final String nameKey;

    /** @param nameKey chave do nome do dragão, para o cristal de um dragão sem nome próprio */
    public ItemModSummoningCrystal(String nameKey) {
        this.nameKey = nameKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        boolean bound = false;
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            for (String key : tag.getAllKeys()) {
                if (key.contains("Dragon")) {
                    CompoundTag dragonTag = tag.getCompound(key);
                    String custom = dragonTag.getString("CustomName");
                    Component name = custom.isEmpty() ? Component.translatable(this.nameKey) : Component.literal(custom);
                    tooltip.add(Component.translatable("item.iceandfire.summoning_crystal.bound", name).withStyle(ChatFormatting.GRAY));
                    bound = true;
                }
            }
        }
        if (!bound) {
            tooltip.add(Component.translatable("item.iceandfire.summoning_crystal.desc_0").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.iceandfire.summoning_crystal.desc_1").withStyle(ChatFormatting.GRAY));
        }
    }
}
