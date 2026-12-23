package com.glitchcat.poisondragons.alloy;

import com.glitchcat.poisondragons.transcend.Ascension;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Lingote e mescla da Liga da Transcendência. A mescla (netherita + aço dracônico do elemento) vai na forja do elemento
 * com o coração do dragão dele; o lingote sai quando um dragão transcendido da forma sopra na forja.
 */
public class ItemAlloyBlend extends Item {
    private final Ascension form;
    private final boolean ingot;

    public ItemAlloyBlend(Ascension form, boolean ingot) {
        super(new Item.Properties().fireResistant().rarity(ingot ? Rarity.EPIC : Rarity.RARE));
        this.form = form;
        this.ingot = ingot;
    }

    @Nullable
    public Ascension form() {
        // o lingote não é mescla: não pede sopro
        return this.ingot ? null : this.form;
    }

    public Ascension alloyForm() {
        return this.form;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (!this.ingot) {
            tooltip.add(Component.translatable("poisondragons.alloy.blend_how." + this.form.id).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("poisondragons.alloy.form", Component.translatable("poisondragons.ascension." + this.form.id))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
