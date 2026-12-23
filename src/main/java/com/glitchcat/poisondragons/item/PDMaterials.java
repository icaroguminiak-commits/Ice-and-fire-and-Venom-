package com.glitchcat.poisondragons.item;

import com.github.alexthe666.citadel.server.item.CustomArmorMaterial;
import com.github.alexthe666.citadel.server.item.CustomToolMaterial;
import com.github.alexthe666.iceandfire.IafConfig;
import com.github.alexthe666.iceandfire.item.DragonSteelTier;
import com.github.alexthe666.iceandfire.item.DragonsteelArmorMaterial;
import com.github.alexthe666.iceandfire.item.IafArmorMaterial;
import com.github.alexthe666.iceandfire.item.IafItemRegistry;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.DragonVariant;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.TierSortingRegistry;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Materiais de armadura e tiers de ferramenta dos equipamentos de dragão, com os MESMOS valores do Ice and Fire:
 * <ul>
 *     <li>armadura de escamas = {@code EnumDragonArmor.initArmors} (durabilidade 36, {5,7,9,5}, encantamento 15,
 *     som de cota de malha, robustez 2); reparo com as escamas da variante;</li>
 *     <li>aço dracônico = {@code IafItemRegistry.DRAGONSTEEL_*_ARMOR_MATERIAL} (valores lidos do IafConfig);</li>
 *     <li>tier do aço dracônico = {@code DragonSteelTier.createTierWithRepairItem} (privado no Ice and Fire, então
 *     replicado aqui) com a MESMA tag {@link DragonSteelTier#DRAGONSTEEL_TIER_TAG}, para que o Ice and Fire trate as
 *     ferramentas como aço dracônico (durabilidade/dano do config);</li>
 *     <li>espada de osso = {@code LIGHTNING_DRAGONBONE_TOOL_MATERIAL}.</li>
 * </ul>
 * O reparo é resolvido sob demanda (os itens ainda não existem quando esta classe carrega).
 */
public final class PDMaterials {
    /** Material da armadura de escamas por variante (reparo = escamas da variante). */
    public static final Map<DragonVariant, CustomArmorMaterial> SCALE_ARMOR = new HashMap<>();

    static {
        for (DragonVariant v : DragonVariant.ALL) {
            SCALE_ARMOR.put(v, new IafArmorMaterial("poisondragons:armor_dragon_scales_" + v.id(), 36, new int[]{5, 7, 9, 5}, 15,
                    SoundEvents.ARMOR_EQUIP_CHAIN, 2.0F) {
                @Override
                public @NotNull Ingredient getRepairIngredient() {
                    return Ingredient.of(v.scaleItem());
                }
            });
        }
    }

    private static final Map<ModDragon, CustomArmorMaterial> STEEL_ARMOR = new EnumMap<>(ModDragon.class);
    private static final Map<ModDragon, Tier> STEEL_TIER = new EnumMap<>(ModDragon.class);

    static {
        for (ModDragon dragon : ModDragon.values()) {
            STEEL_ARMOR.put(dragon, steelArmorMaterial(dragon));
            STEEL_TIER.put(dragon, steelToolTier(dragon));
        }
    }

    /** Espadas de osso de dragão (= LIGHTNING_DRAGONBONE_TOOL_MATERIAL; reparo com osso de dragão). */
    public static final Tier POISON_DRAGONBONE_TIER = dragonbone("PoisonDragonbone");
    public static final Tier SCULK_DRAGONBONE_TIER = dragonbone("SculkDragonbone");
    public static final Tier WATER_DRAGONBONE_TIER = dragonbone("WaterDragonbone");
    public static final Tier BACTERIA_DRAGONBONE_TIER = dragonbone("BacteriaDragonbone");
    public static final Tier GHOST_DRAGONBONE_TIER = dragonbone("GhostDragonbone");
    public static final Tier WIND_DRAGONBONE_TIER = dragonbone("WindDragonbone");
    public static final Tier END_DRAGONBONE_TIER = dragonbone("EndDragonbone");

    private PDMaterials() {
    }

    /** Aço dracônico vestido pelo jogador. */
    public static CustomArmorMaterial steelArmor(ModDragon dragon) {
        return STEEL_ARMOR.get(dragon);
    }

    /** Tier das ferramentas de aço dracônico. */
    public static Tier steelTier(ModDragon dragon) {
        return STEEL_TIER.get(dragon);
    }

    private static Ingredient steelIngot(ModDragon dragon) {
        return Ingredient.of(PDItems.steel(dragon).ingot().get());
    }

    /** Os getters do DragonsteelArmorMaterial leem o IafConfig. */
    private static CustomArmorMaterial steelArmorMaterial(ModDragon dragon) {
        return new DragonsteelArmorMaterial("dragonsteel_" + dragon.id, (int) (0.02D * IafConfig.dragonsteelBaseDurabilityEquipment),
                new int[]{IafConfig.dragonsteelBaseArmor - 6, IafConfig.dragonsteelBaseArmor - 3, IafConfig.dragonsteelBaseArmor, IafConfig.dragonsteelBaseArmor - 5},
                30, SoundEvents.ARMOR_EQUIP_DIAMOND, IafConfig.dragonsteelBaseArmorToughness) {
            @Override
            public @NotNull Ingredient getRepairIngredient() {
                return steelIngot(dragon);
            }
        };
    }

    /** Mesmos números e mesma tag dos tiers de aço do Ice and Fire. */
    private static Tier steelToolTier(ModDragon dragon) {
        return TierSortingRegistry.registerTier(new ForgeTier(4, 8000, 10.0F, 21.0F, 10, DragonSteelTier.DRAGONSTEEL_TIER_TAG, () -> steelIngot(dragon)),
                PoisonDragons.id("dragonsteel_tier_" + dragon.id), List.of(Tiers.NETHERITE), List.of());
    }

    private static Tier dragonbone(String name) {
        return new CustomToolMaterial(name, 3, 2000, 5.5F, 10.0F, 22) {
            @Override
            public @NotNull Ingredient getRepairIngredient() {
                return Ingredient.of(IafItemRegistry.DRAGON_BONE.get());
            }
        };
    }
}
