package com.glitchcat.poisondragons.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.Stream;
import java.util.Arrays;

/**
 * Uma variante de cor de um dos dragões deste mod ({@link PoisonVariant}, {@link SculkVariant}): o que os itens, ovos e
 * texturas precisam saber dela. Os nomes dos itens são {@code dragonscales_<id>}, {@code dragonegg_<id>},
 * {@code armor_<id>_<peça>} e {@code dragonscale_<id>} (bloco).
 */
public interface DragonVariant {
    /** Todas as variantes do mod: as de veneno e depois as de sculk. */
    List<DragonVariant> ALL = Stream.<DragonVariant[]>of(PoisonVariant.values(), SculkVariant.values(), WaterVariant.values(), BacteriaVariant.values(), GhostVariant.values(), WindVariant.values(), EndVariant.values()).<DragonVariant>flatMap(Arrays::stream).toList();

    /** Variante de um dos dragões do mod, ou null se o tipo é do Ice and Fire. */
    @Nullable
    static DragonVariant of(String dragonType, int index) {
        return switch (dragonType) {
            case PoisonDragonType.NAME -> PoisonVariant.byIndex(index);
            case SculkDragonType.NAME -> SculkVariant.byIndex(index);
            case WaterDragonType.NAME -> WaterVariant.byIndex(index);
            case BacteriaDragonType.NAME -> BacteriaVariant.byIndex(index);
            case GhostDragonType.NAME -> GhostVariant.byIndex(index);
            case WindDragonType.NAME -> WindVariant.byIndex(index);
            case EndDragonType.NAME -> EndVariant.byIndex(index);
            default -> null;
        };
    }

    String id();

    /** Índice da variante no dragão ({@code EntityDragonBase#getVariant()}). */
    int ordinal();

    /** Cor do nome nos textos de ajuda. */
    ChatFormatting color();

    /** Cor das escamas do dorso (RGB). */
    int primary();

    /** Cor do ventre (RGB). */
    int secondary();

    /** Cor das manchas e desenhos (RGB). */
    int pattern();

    /** Cor dos olhos (RGB). */
    int eye();

    /** Cor dos chifres e garras (RGB). */
    int horn();

    /** Nome do tipo de dragão ("poison", "sculk"). */
    String dragonType();

    EntityType<? extends EntityVariantEgg> eggEntity();

    Item eggItem();

    Item scaleItem();

    default String translationKey() {
        return "poisondragons.variant." + this.id();
    }
}
