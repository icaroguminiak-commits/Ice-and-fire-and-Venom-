package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/**
 * As quatro variantes do dragão de sculk, com as cores medidas nas texturas do jogo: o bloco de sculk, o Warden, o
 * fragmento de eco e a ardósia profunda da Deep Dark. Os olhos e os pontos de luz são o ciano do sculk.
 */
public enum SculkVariant implements DragonVariant {
    //               nome         formatação de texto         dorso      ventre     desenho    olhos      chifres
    SCULK("sculk", ChatFormatting.DARK_AQUA, 0x10181E, 0x0A3A45, 0x05485A, 0x29DFEB, 0xD1D6B6),
    WARDEN("warden", ChatFormatting.DARK_GREEN, 0x0F2B33, 0x8FA07C, 0x074857, 0x4FF0E4, 0xC6CCA6),
    ECHO("echo", ChatFormatting.AQUA, 0x0A4A58, 0x0F8F90, 0x17B8C4, 0x9FF6FF, 0xBFE3DC),
    DEEPSLATE("deepslate", ChatFormatting.GRAY, 0x3A3A41, 0x6E6E76, 0x064C5C, 0x29DFEB, 0xB9BBB4);

    private final String id;
    private final ChatFormatting color;
    private final int primary;
    private final int secondary;
    private final int pattern;
    private final int eye;
    private final int horn;

    SculkVariant(String id, ChatFormatting color, int primary, int secondary, int pattern, int eye, int horn) {
        this.id = id;
        this.color = color;
        this.primary = primary;
        this.secondary = secondary;
        this.pattern = pattern;
        this.eye = eye;
        this.horn = horn;
    }

    public static SculkVariant byIndex(int index) {
        SculkVariant[] values = values();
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
        return SculkDragonType.NAME;
    }

    @Override
    public EntityType<? extends EntityVariantEgg> eggEntity() {
        return PDEntities.SCULK_DRAGON_EGG.get();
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
