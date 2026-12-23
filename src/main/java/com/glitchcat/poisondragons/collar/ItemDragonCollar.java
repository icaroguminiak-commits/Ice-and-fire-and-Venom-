package com.glitchcat.poisondragons.collar;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Colar de dragão, no slot novo da tela do dragão. A tira de couro se tinge como armadura de couro (com corante na mesa de
 * trabalho); o que pende dela diz o que o colar faz ({@link Kind}).
 */
public class ItemDragonCollar extends Item implements DyeableLeatherItem {
    /** Couro sem tinta, como o da armadura de couro. */
    public static final int LEATHER = 0xA06540;
    public static final String GEM = "Gem";

    /** O que pende da coleira. Os quatro últimos mexem no dragão ({@link DragonCollar}). */
    public enum Kind {
        PLAIN("collar", false), BELL("collar_bell", false), PENDANT("collar_pendant", false), TOTEM("collar_totem", true),
        BULWARK("collar_bulwark", true), FURY("collar_fury", true), VITALITY("collar_vitality", true), WIND("collar_wind", true);

        public final String id;
        public final boolean effect;

        Kind(String id, boolean effect) {
            this.id = id;
            this.effect = effect;
        }
    }

    /** Pedras do pingente: cada uma vem de uma receita (coleira + a pedra). */
    public enum Gem {
        AMETHYST("amethyst", 0xA77BEB), EMERALD("emerald", 0x2FD36A), DIAMOND("diamond", 0x6FF0E8), LAPIS("lapis", 0x3157D6),
        QUARTZ("quartz", 0xF2ECE4), SAPPHIRE("sapphire", 0x2F7CF2), PRISMARINE("prismarine", 0x8FE3CC), REDSTONE("redstone", 0xD8261E);

        public final String id;
        public final int color;

        Gem(String id, int color) {
            this.id = id;
            this.color = color;
        }

        public static Gem of(ItemStack stack) {
            CompoundTag tag = stack.getTag();
            String id = tag == null ? "" : tag.getString(GEM);
            for (Gem g : values()) {
                if (g.id.equals(id)) {
                    return g;
                }
            }
            return AMETHYST;
        }
    }

    private final Kind kind;

    public ItemDragonCollar(Kind kind) {
        super(new Item.Properties().stacksTo(1).rarity(kind == Kind.TOTEM ? Rarity.EPIC : kind.effect ? Rarity.RARE : Rarity.COMMON));
        this.kind = kind;
    }

    public Kind kind() {
        return this.kind;
    }

    public static boolean isCollar(ItemStack stack) {
        return stack.getItem() instanceof ItemDragonCollar;
    }

    @Override
    public int getColor(@NotNull ItemStack stack) {
        CompoundTag display = stack.getTagElement("display");
        return display != null && display.contains("color", 99) ? display.getInt("color") : LEATHER;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        if (this.kind == Kind.PENDANT) {
            tooltip.add(Component.translatable("poisondragons.collar.gem." + Gem.of(stack).id).withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("item.poisondragons." + this.kind.id + ".desc").withStyle(this.kind.effect ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("poisondragons.collar.how").withStyle(ChatFormatting.DARK_GRAY));
        if (this.hasCustomColor(stack)) {
            tooltip.add(Component.translatable("item.color", String.format(java.util.Locale.ROOT, "#%06X", this.getColor(stack)))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
