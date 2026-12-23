package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** As quatro variantes do dragão de end. O Ice and Fire sorteia sempre entre quatro. */
public enum EndVariant implements DragonVariant {
    //  nome, formatação de texto, dorso, ventre, desenho, olhos, chifres
    VOID("void", ChatFormatting.DARK_PURPLE, 0x17141C, 0x34303C, 0x5B2C83, 0xE079FA, 0x8C8A92),
    ENDSTONE("endstone", ChatFormatting.YELLOW, 0xDADCA0, 0xF3F4D0, 0xA3A272, 0xCC2BFA, 0x4A3B57),
    PURPUR("purpur", ChatFormatting.LIGHT_PURPLE, 0x9C6B9E, 0xD3AFD3, 0x643D68, 0xFFB4FF, 0xEDE3C8),
    PEARL("pearl", ChatFormatting.DARK_AQUA, 0x0E4A44, 0x2BA692, 0x092823, 0xC6F36B, 0x17141C);

    private final String id;
    private final ChatFormatting color;
    private final int primary;
    private final int secondary;
    private final int pattern;
    private final int eye;
    private final int horn;

    EndVariant(String id, ChatFormatting color, int primary, int secondary, int pattern, int eye, int horn) {
        this.id = id;
        this.color = color;
        this.primary = primary;
        this.secondary = secondary;
        this.pattern = pattern;
        this.eye = eye;
        this.horn = horn;
    }

    public static EndVariant byIndex(int index) {
        EndVariant[] values = values();
        return values[Math.floorMod(index, values.length)];
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public ChatFormatting color() {
        return color;
    }

    @Override
    public int primary() {
        return primary;
    }

    @Override
    public int secondary() {
        return secondary;
    }

    @Override
    public int pattern() {
        return pattern;
    }

    @Override
    public int eye() {
        return eye;
    }

    @Override
    public int horn() {
        return horn;
    }

    @Override
    public String dragonType() {
        return EndDragonType.NAME;
    }

    @Override
    public EntityType<? extends EntityVariantEgg> eggEntity() {
        return PDEntities.END_DRAGON_EGG.get();
    }

    @Override
    public Item eggItem() {
        return PDItems.EGGS.get(this).get();
    }

    @Override
    public Item scaleItem() {
        return PDItems.SCALES.get(this).get();
    }
}
