package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/**
 * As quatro variantes de cor do dragão de veneno: um degradê do verde-claro ao amarelo.
 * <p>
 * O índice ({@link #ordinal()}) é o mesmo valor de {@code EntityDragonBase#getVariant()} para o dragão de veneno.
 * As cores aqui alimentam o genoma selvagem ({@code WildGenomes}) e as texturas estáticas de itens (tools/).
 */
public enum PoisonVariant implements DragonVariant {
    //            nome          formatação de texto          dorso      ventre     desenho    olhos
    JADE("jade", ChatFormatting.GREEN, 0x9BE06A, 0xC9EE7E, 0x3E7A2C, 0xE6FF5A),
    PERIDOT("peridot", ChatFormatting.GREEN, 0xB8E255, 0xDDF07A, 0x4E7F25, 0xF4FF66),
    CHARTREUSE("chartreuse", ChatFormatting.YELLOW, 0xD5E048, 0xEEF08A, 0x66802A, 0xFFF46A),
    SULFUR("sulfur", ChatFormatting.YELLOW, 0xEFD93C, 0xFFF0A0, 0x8A7A22, 0xB8FF4A);

    private static final int BONE = 0xD2CB9A;

    public final String id;
    public final ChatFormatting color;
    public final int primary;
    public final int secondary;
    public final int pattern;
    public final int eye;

    PoisonVariant(String id, ChatFormatting color, int primary, int secondary, int pattern, int eye) {
        this.id = id;
        this.color = color;
        this.primary = primary;
        this.secondary = secondary;
        this.pattern = pattern;
        this.eye = eye;
    }

    public static PoisonVariant byIndex(int index) {
        PoisonVariant[] values = values();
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
        return BONE;
    }

    @Override
    public String dragonType() {
        return PoisonDragonType.NAME;
    }

    @Override
    public EntityType<? extends EntityVariantEgg> eggEntity() {
        return PDEntities.POISON_DRAGON_EGG.get();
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
