package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** As quatro variantes do dragão fantasma. O Ice and Fire sorteia sempre entre quatro. */
public enum GhostVariant implements DragonVariant {
    //  nome, formatação de texto, dorso, ventre, desenho, olhos, chifres
    SPECTER("specter", ChatFormatting.AQUA, 0x3AA0FF, 0xC4F0FF, 0x0F56D0, 0x8CFF5A, 0xDDF6FF),
    MIRAGE("mirage", ChatFormatting.GREEN, 0x2BE0BE, 0xD6FFF3, 0x0B9C8A, 0xC8FF6A, 0xE2FFF6),
    PHANTASM("phantasm", ChatFormatting.DARK_PURPLE, 0x8E4DF5, 0xE6D6FF, 0x4E18B8, 0x7CFFE0, 0xEFE4FF),
    AURORA("aurora", ChatFormatting.BLUE, 0x2C4FD6, 0xA8F2E2, 0x2BE0BE, 0xF0FFB0, 0xCFE0FF);

    private final String id;
    private final ChatFormatting color;
    private final int primary;
    private final int secondary;
    private final int pattern;
    private final int eye;
    private final int horn;

    GhostVariant(String id, ChatFormatting color, int primary, int secondary, int pattern, int eye, int horn) {
        this.id = id;
        this.color = color;
        this.primary = primary;
        this.secondary = secondary;
        this.pattern = pattern;
        this.eye = eye;
        this.horn = horn;
    }

    public static GhostVariant byIndex(int index) {
        GhostVariant[] values = values();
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
        return GhostDragonType.NAME;
    }

    @Override
    public EntityType<? extends EntityVariantEgg> eggEntity() {
        return PDEntities.GHOST_DRAGON_EGG.get();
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
