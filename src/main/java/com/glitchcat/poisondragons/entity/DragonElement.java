package com.glitchcat.poisondragons.entity;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.item.IafItemRegistry;
import com.github.alexthe666.iceandfire.misc.IafDamageRegistry;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * O ciclo de vantagens entre os dez elementos. O Ice and Fire já tem fogo e gelo um contra o outro e o raio contra os
 * dois (espadas de osso); os deste mod entram de modo que todo elemento vence pelo menos dois e perde para pelo menos
 * dois:
 * <pre>
 *   fogo     vence gelo, veneno, sculk         perde para gelo, raio, água, End
 *   gelo     vence fogo, água, bactéria, vento perde para fogo, raio, sculk
 *   raio     vence fogo, gelo, água, fantasma  perde para veneno, sculk, vento
 *   veneno   vence raio, sculk, bactéria       perde para fogo, água, fantasma, vento
 *   sculk    vence raio, gelo, fantasma, End   perde para fogo, veneno, bactéria
 *   água     vence fogo, veneno, vento, End    perde para gelo, raio, bactéria
 *   bactéria vence água, sculk, vento          perde para gelo, veneno, fantasma, End
 *   fantasma vence veneno, bactéria, End       perde para raio, sculk, vento
 *   vento    vence raio, veneno, fantasma      perde para gelo, água, bactéria, End
 *   End      vence fogo, bactéria, vento       perde para sculk, água, fantasma
 * </pre>
 * Quem já morreu não adoece nem se envenena; o sculk se alimenta de almas e o raio as dispersa.
 * A bactéria contamina a água e apodrece o sculk vivo; o frio para o crescimento dela e a toxina a mata, como um
 * antibiótico.
 * O vento desfaz a nuvem de tempestade, o gás e o espectro; o frio o deixa pesado, o jato de água o atravessa e a bactéria
 * viaja nele.
 * No vazio do End não há ar: o fogo apaga, a bactéria morre e o vento não sopra. A água fere tudo o que é de lá, o sculk
 * ouve cada salto pelo vazio e o fantasma já não tem o que perder.
 * Quem usa: {@link ElementCycleEvents} (sopro de dragão contra dragão e espadas de osso).
 */
public enum DragonElement {
    FIRE("fire", IafDamageRegistry.DRAGON_FIRE_TYPE, () -> IafItemRegistry.DRAGONBONE_SWORD_FIRE.get(), 8.0F),
    ICE("ice", IafDamageRegistry.DRAGON_ICE_TYPE, () -> IafItemRegistry.DRAGONBONE_SWORD_ICE.get(), 8.0F),
    LIGHTNING("lightning", IafDamageRegistry.DRAGON_LIGHTNING_TYPE, () -> IafItemRegistry.DRAGONBONE_SWORD_LIGHTNING.get(), 4.0F),
    POISON(PoisonDragonType.NAME, PDDamageTypes.DRAGON_POISON, () -> PDItems.DRAGONBONE_SWORD_POISON.get(), 8.0F),
    SCULK(SculkDragonType.NAME, PDDamageTypes.DRAGON_SONIC, () -> PDItems.DRAGONBONE_SWORD_SCULK.get(), 8.0F),
    WATER(WaterDragonType.NAME, PDDamageTypes.DRAGON_WATER, () -> PDItems.DRAGONBONE_SWORD_WATER.get(), 8.0F),
    BACTERIA(BacteriaDragonType.NAME, PDDamageTypes.DRAGON_BACTERIA, () -> PDItems.DRAGONBONE_SWORD_BACTERIA.get(), 8.0F),
    GHOST(GhostDragonType.NAME, PDDamageTypes.DRAGON_GHOST, () -> PDItems.DRAGONBONE_SWORD_GHOST.get(), 8.0F),
    WIND(WindDragonType.NAME, PDDamageTypes.DRAGON_WIND, () -> PDItems.DRAGONBONE_SWORD_WIND.get(), 8.0F),
    END(EndDragonType.NAME, PDDamageTypes.DRAGON_END, () -> PDItems.DRAGONBONE_SWORD_END.get(), 8.0F);

    private static final DragonElement[] ALL = values();

    static {
        for (DragonElement e : ALL) {
            e.strong = EnumSet.noneOf(DragonElement.class);
        }
        FIRE.beats(ICE, POISON, SCULK);
        ICE.beats(FIRE, WATER, BACTERIA, WIND);
        LIGHTNING.beats(FIRE, ICE, WATER, GHOST);
        POISON.beats(LIGHTNING, SCULK, BACTERIA);
        SCULK.beats(LIGHTNING, ICE, GHOST, END);
        WATER.beats(FIRE, POISON, WIND, END);
        BACTERIA.beats(WATER, SCULK, WIND);
        GHOST.beats(POISON, BACTERIA, END);
        WIND.beats(LIGHTNING, POISON, GHOST);
        END.beats(FIRE, BACTERIA, WIND);
    }

    /** Nome do {@code DragonType}. */
    public final String id;
    /** Dano do sopro. */
    public final ResourceKey<DamageType> breath;
    private final Supplier<Item> boneSword;
    /** Dano a mais da espada de osso contra quem o elemento vence (os do Ice and Fire: +8 fogo e gelo, +4 raio). */
    public final float swordBonus;
    /** Preenchido no bloco estático: um EnumSet não pode ser criado enquanto as constantes ainda nascem. */
    private Set<DragonElement> strong;

    DragonElement(String id, ResourceKey<DamageType> breath, Supplier<Item> boneSword, float swordBonus) {
        this.id = id;
        this.breath = breath;
        this.boneSword = boneSword;
        this.swordBonus = swordBonus;
    }

    private void beats(DragonElement... others) {
        this.strong.addAll(List.of(others));
    }

    public boolean beats(DragonElement other) {
        return this.strong.contains(other);
    }

    public Set<DragonElement> strongAgainst() {
        return EnumSet.copyOf(this.strong);
    }

    public Set<DragonElement> weakAgainst() {
        Set<DragonElement> weak = EnumSet.noneOf(DragonElement.class);
        for (DragonElement e : ALL) {
            if (e.beats(this)) {
                weak.add(e);
            }
        }
        return weak;
    }

    /** Chave do nome no plural ("Dragões de Fogo"). */
    public String nameKey() {
        return "poisondragons.element." + this.id;
    }

    @Nullable
    public static DragonElement byId(String id) {
        for (DragonElement e : ALL) {
            if (e.id.equals(id)) {
                return e;
            }
        }
        return null;
    }

    @Nullable
    public static DragonElement of(@Nullable Entity entity) {
        return entity instanceof EntityDragonBase dragon ? byId(dragon.dragonType.getName()) : null;
    }

    /** O elemento de um sopro, de uma carga ou do dano extra de uma arma. O veneno conta pelos dois danos dele. */
    @Nullable
    public static DragonElement ofDamage(DamageSource source) {
        if (source.is(PDDamageTypes.DRAGON_VENOM)) {
            return POISON;
        }
        for (DragonElement e : ALL) {
            if (source.is(e.breath)) {
                return e;
            }
        }
        return null;
    }

    @Nullable
    public static DragonElement ofBoneSword(ItemStack stack) {
        if (!stack.isEmpty()) {
            for (DragonElement e : ALL) {
                if (stack.is(e.boneSword.get())) {
                    return e;
                }
            }
        }
        return null;
    }
}
