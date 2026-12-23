package com.glitchcat.poisondragons.entity;

import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import com.github.alexthe666.iceandfire.enums.EnumDragonArmor;
import com.github.alexthe666.iceandfire.enums.EnumDragonEgg;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Os dragões deste mod e de qual dragão do Ice and Fire cada um tira modelo, animações e planificação das texturas.
 * Quem precisa saber "qual dragão é este" (armadura, crânio, renderizador, genoma) consulta esta tabela.
 */
public enum ModDragon {
    POISON(PoisonDragonType.NAME, Base.LIGHTNING, ChatFormatting.DARK_GREEN, () -> PDEntities.POISON_DRAGON_SKULL.get(), () -> PDItems.DRAGON_SKULL_POISON.get()),
    SCULK(SculkDragonType.NAME, Base.FIRE, ChatFormatting.DARK_AQUA, () -> PDEntities.SCULK_DRAGON_SKULL.get(), () -> PDItems.DRAGON_SKULL_SCULK.get()),
    WATER(WaterDragonType.NAME, Base.ICE, ChatFormatting.AQUA, () -> PDEntities.WATER_DRAGON_SKULL.get(), () -> PDItems.DRAGON_SKULL_WATER.get()),
    BACTERIA(BacteriaDragonType.NAME, Base.FIRE, ChatFormatting.LIGHT_PURPLE, () -> PDEntities.BACTERIA_DRAGON_SKULL.get(), () -> PDItems.DRAGON_SKULL_BACTERIA.get()),
    GHOST(GhostDragonType.NAME, Base.LIGHTNING, ChatFormatting.AQUA, () -> PDEntities.GHOST_DRAGON_SKULL.get(), () -> PDItems.DRAGON_SKULL_GHOST.get()),
    WIND(WindDragonType.NAME, Base.LIGHTNING, ChatFormatting.WHITE, () -> PDEntities.WIND_DRAGON_SKULL.get(), () -> PDItems.DRAGON_SKULL_WIND.get()),
    END(EndDragonType.NAME, Base.FIRE, ChatFormatting.LIGHT_PURPLE, () -> PDEntities.END_DRAGON_SKULL.get(), () -> PDItems.DRAGON_SKULL_END.get());

    /** Dragão do Ice and Fire que empresta o corpo. */
    public enum Base {
        FIRE(0, "firedragon", EnumDragonEgg.RED, EnumDragonArmor.armor_red),
        ICE(1, "icedragon", EnumDragonEgg.BLUE, EnumDragonArmor.armor_blue),
        LIGHTNING(2, "lightningdragon", EnumDragonEgg.ELECTRIC, EnumDragonArmor.armor_electric);

        /** Tipo do crânio no Ice and Fire. */
        public final int skullType;
        /** Pasta das texturas e do modelo. */
        public final String folder;
        public final EnumDragonEgg egg;
        public final EnumDragonArmor armor;

        Base(int skullType, String folder, EnumDragonEgg egg, EnumDragonArmor armor) {
            this.skullType = skullType;
            this.folder = folder;
            this.egg = egg;
            this.armor = armor;
        }
    }

    private static final ModDragon[] ALL = values();

    /** Nome do {@code DragonType}: "poison", "sculk"... */
    public final String id;
    public final Base base;
    /** Cor das linhas de bônus nos itens. */
    public final ChatFormatting color;
    private final Supplier<EntityType<?>> skullEntity;
    private final Supplier<Item> skullItem;

    ModDragon(String id, Base base, ChatFormatting color, Supplier<EntityType<?>> skullEntity, Supplier<Item> skullItem) {
        this.id = id;
        this.base = base;
        this.color = color;
        this.skullEntity = skullEntity;
        this.skullItem = skullItem;
    }

    public Item skullItem() {
        return this.skullItem.get();
    }

    /** Dragão pelo nome do tipo, ou null se é um dragão do próprio Ice and Fire. */
    @Nullable
    public static ModDragon of(String dragonType) {
        for (ModDragon d : ALL) {
            if (d.id.equals(dragonType)) {
                return d;
            }
        }
        return null;
    }

    public static ModDragon of(DragonVariant variant) {
        ModDragon d = of(variant.dragonType());
        if (d == null) {
            throw new IllegalStateException("variante sem dragão em ModDragon: " + variant.id());
        }
        return d;
    }

    public static ModDragon ofSkull(EntityType<?> skull) {
        for (ModDragon d : ALL) {
            if (d.skullEntity.get() == skull) {
                return d;
            }
        }
        return POISON;
    }
}
