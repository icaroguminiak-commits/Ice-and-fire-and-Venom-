package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** As quatro variantes do dragão de vento. O Ice and Fire sorteia sempre entre quatro. */
public enum WindVariant implements DragonVariant {
    //  nome, formatação de texto, dorso, ventre, desenho, olhos, chifres
    ZEPHYR("zephyr", ChatFormatting.WHITE, 0xECE9E2, 0xFCFBF7, 0xC2C7CE, 0x38B6FF, 0xAEB7C0),
    STAINLESS("stainless", ChatFormatting.GRAY, 0xA9B2BB, 0xE6EAED, 0x7A8590, 0x2FA4FF, 0xDCE1E5),
    CIRRUS("cirrus", ChatFormatting.AQUA, 0xCAD5DE, 0xF5F9FB, 0x8FA5B8, 0x6CE4FF, 0x98A6B3),
    GALE("gale", ChatFormatting.DARK_GRAY, 0x727C86, 0xC6CDD3, 0x4B555F, 0x8FD0FF, 0xE9EDF0);

    private final String id;
    private final ChatFormatting color;
    private final int primary;
    private final int secondary;
    private final int pattern;
    private final int eye;
    private final int horn;

    WindVariant(String id, ChatFormatting color, int primary, int secondary, int pattern, int eye, int horn) {
        this.id = id;
        this.color = color;
        this.primary = primary;
        this.secondary = secondary;
        this.pattern = pattern;
        this.eye = eye;
        this.horn = horn;
    }

    public static WindVariant byIndex(int index) {
        WindVariant[] values = values();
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
        return WindDragonType.NAME;
    }

    @Override
    public EntityType<? extends EntityVariantEgg> eggEntity() {
        return PDEntities.WIND_DRAGON_EGG.get();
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
