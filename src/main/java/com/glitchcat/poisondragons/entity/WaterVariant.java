package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** As quatro variantes do dragão de água. O Ice and Fire sorteia sempre entre quatro. */
public enum WaterVariant implements DragonVariant {
    //  nome, formatação de texto, dorso, ventre, desenho, olhos, chifres
    MIST("mist", ChatFormatting.WHITE, 0xBFE4F7, 0xF4FCFF, 0x7FC4E6, 0xFFE27A, 0xF29AC0),
    SHOAL("shoal", ChatFormatting.BLUE, 0x74BDF0, 0xD6F1FC, 0x3A86CC, 0xFF9E6B, 0xF2B544),
    LAGOON("lagoon", ChatFormatting.AQUA, 0x3FB4DD, 0xB8F2F0, 0x1D7FAE, 0xF7F08A, 0xE8577A),
    TIDE("tide", ChatFormatting.DARK_AQUA, 0x139DB2, 0x7FE3DD, 0x0B5F79, 0xB6FFE9, 0xB368D9);

    private final String id;
    private final ChatFormatting color;
    private final int primary;
    private final int secondary;
    private final int pattern;
    private final int eye;
    private final int horn;

    WaterVariant(String id, ChatFormatting color, int primary, int secondary, int pattern, int eye, int horn) {
        this.id = id;
        this.color = color;
        this.primary = primary;
        this.secondary = secondary;
        this.pattern = pattern;
        this.eye = eye;
        this.horn = horn;
    }

    public static WaterVariant byIndex(int index) {
        WaterVariant[] values = values();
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
        return WaterDragonType.NAME;
    }

    @Override
    public EntityType<? extends EntityVariantEgg> eggEntity() {
        return PDEntities.WATER_DRAGON_EGG.get();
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
