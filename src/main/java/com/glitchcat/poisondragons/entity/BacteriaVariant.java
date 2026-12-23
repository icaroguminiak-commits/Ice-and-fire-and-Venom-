package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/**
 * As quatro variantes do dragão de bactéria, do rosa ao rosa pastel: fúcsia, rosa pastel, orquídea e rosa. Os ids são os de
 * quando o dragão era cor de carne: ficam nos mundos salvos, então não mudam. O Ice and Fire sorteia sempre entre quatro.
 */
public enum BacteriaVariant implements DragonVariant {
    //  nome, formatação de texto, dorso, ventre, desenho, olhos, chifres
    CRIMSON("crimson", ChatFormatting.LIGHT_PURPLE, 0xE0408A, 0xFFD3E4, 0xA81E62, 0xFF4FA3, 0xFFF0F5),
    PALLID("pallid", ChatFormatting.WHITE, 0xF9C9DC, 0xFFF3F8, 0xE86FA5, 0xFF6FB1, 0xFFF8FB),
    NECROTIC("necrotic", ChatFormatting.DARK_PURPLE, 0xB8488F, 0xF3C4E2, 0x7E2463, 0xFF7AD0, 0xFBE6F3),
    SEPTIC("septic", ChatFormatting.RED, 0xF07BA8, 0xFFE3EC, 0xC9396F, 0xFF5C93, 0xFFEFF4);

    private final String id;
    private final ChatFormatting color;
    private final int primary;
    private final int secondary;
    private final int pattern;
    private final int eye;
    private final int horn;

    BacteriaVariant(String id, ChatFormatting color, int primary, int secondary, int pattern, int eye, int horn) {
        this.id = id;
        this.color = color;
        this.primary = primary;
        this.secondary = secondary;
        this.pattern = pattern;
        this.eye = eye;
        this.horn = horn;
    }

    public static BacteriaVariant byIndex(int index) {
        BacteriaVariant[] values = values();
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
        return BacteriaDragonType.NAME;
    }

    @Override
    public EntityType<? extends EntityVariantEgg> eggEntity() {
        return PDEntities.BACTERIA_DRAGON_EGG.get();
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
