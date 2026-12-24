package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.item.ItemGeneSyringe;
import com.glitchcat.poisondragons.item.ItemDnaVerifier;
import com.glitchcat.poisondragons.item.emerald.EmeraldGear;
import com.glitchcat.poisondragons.item.emerald.ItemEmeraldArmor;
import com.glitchcat.poisondragons.item.emerald.ItemEmeraldBow;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;

import com.github.alexthe666.iceandfire.item.ItemGeneric;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.DragonVariant;
import com.glitchcat.poisondragons.entity.EntityModDragonSkull;
import com.glitchcat.poisondragons.item.ItemLineageLens;
import com.glitchcat.poisondragons.item.ItemVariantEgg;
import com.glitchcat.poisondragons.item.ItemPoisonDragonFlesh;
import com.glitchcat.poisondragons.item.ItemVariantScales;
import com.glitchcat.poisondragons.item.ItemModDragonSkull;
import com.glitchcat.poisondragons.item.ItemPoisonDragonboneSword;
import com.glitchcat.poisondragons.item.ItemVariantScaleArmor;
import com.glitchcat.poisondragons.item.ItemModSummoningCrystal;
import com.glitchcat.poisondragons.item.ItemSculkDragonFlesh;
import com.glitchcat.poisondragons.item.ItemSculkDragonboneSword;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.item.ItemWaterDragonFlesh;
import com.glitchcat.poisondragons.item.ItemWaterDragonboneSword;
import com.glitchcat.poisondragons.item.ItemBacteriaDragonFlesh;
import com.glitchcat.poisondragons.item.ItemBacteriaDragonboneSword;
import com.glitchcat.poisondragons.item.ItemGhostDragonFlesh;
import com.glitchcat.poisondragons.item.ItemGhostDragonboneSword;
import com.glitchcat.poisondragons.item.ItemWindDragonFlesh;
import com.glitchcat.poisondragons.item.ItemWindDragonboneSword;
import com.glitchcat.poisondragons.item.ItemEndDragonFlesh;
import com.glitchcat.poisondragons.item.ItemEndDragonboneSword;

/**
 * Itens. Os NOMES são contrato (texturas, receitas e loot usam).
 */
public final class PDItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, PoisonDragons.MOD_ID);

    // Por variante (DragonVariant.ALL: jade, peridot, chartreuse, sulfur, sculk, warden, echo, deepslate)
    /** dragonscales_&lt;variante&gt; */
    public static final Map<DragonVariant, RegistryObject<Item>> SCALES = new LinkedHashMap<>();
    /** dragonegg_&lt;variante&gt;: coloca um EntityVariantEgg; o genoma (se houver) vai no NBT do item. */
    public static final Map<DragonVariant, RegistryObject<Item>> EGGS = new LinkedHashMap<>();
    /** armor_&lt;variante&gt;_helmet / _chestplate / _leggings / _boots (armadura de escamas). */
    public static final Map<DragonVariant, RegistryObject<Item>> SCALE_HELMETS = new LinkedHashMap<>();
    public static final Map<DragonVariant, RegistryObject<Item>> SCALE_CHESTPLATES = new LinkedHashMap<>();
    public static final Map<DragonVariant, RegistryObject<Item>> SCALE_LEGGINGS = new LinkedHashMap<>();
    public static final Map<DragonVariant, RegistryObject<Item>> SCALE_BOOTS = new LinkedHashMap<>();

    // Partes do dragão
    public static final RegistryObject<Item> POISON_DRAGON_BLOOD = register("poison_dragon_blood", ItemGeneric::new);
    public static final RegistryObject<Item> POISON_DRAGON_HEART = register("poison_dragon_heart", ItemGeneric::new);
    public static final RegistryObject<Item> POISON_DRAGON_FLESH = register("poison_dragon_flesh", ItemPoisonDragonFlesh::new);
    public static final RegistryObject<Item> DRAGON_SKULL_POISON = register("dragon_skull_poison",
            () -> new ItemModDragonSkull(EntityModDragonSkull.LIGHTNING_MODEL, PDEntities.POISON_DRAGON_SKULL, "dragon.poison"));

    // Comida de cruzamento e cristal de invocação
    public static final RegistryObject<Item> POISON_STEW = register("poison_stew", ItemGeneric::new);
    public static final RegistryObject<Item> SUMMONING_CRYSTAL_POISON = register("summoning_crystal_poison",
            () -> new ItemModSummoningCrystal("entity.poisondragons.poison_dragon"));

    // Arma de osso
    public static final RegistryObject<Item> DRAGONBONE_SWORD_POISON = register("dragonbone_sword_poison", ItemPoisonDragonboneSword::new);

    /** Aço dracônico de cada dragão deste mod: lingote, ferramentas, armadura do jogador e armadura do dragão. */
    public static final Map<ModDragon, SteelItems> STEEL = new EnumMap<>(ModDragon.class);

    // Dragão de bactéria
    public static final RegistryObject<Item> BACTERIA_DRAGON_BLOOD = register("bacteria_dragon_blood", ItemGeneric::new);
    public static final RegistryObject<Item> BACTERIA_DRAGON_HEART = register("bacteria_dragon_heart", ItemGeneric::new);
    public static final RegistryObject<Item> BACTERIA_DRAGON_FLESH = register("bacteria_dragon_flesh", ItemBacteriaDragonFlesh::new);
    public static final RegistryObject<Item> DRAGON_SKULL_BACTERIA = register("dragon_skull_bacteria", 
            () -> new ItemModDragonSkull(ModDragon.BACTERIA.base.skullType, PDEntities.BACTERIA_DRAGON_SKULL, "dragon.bacteria"));
    public static final RegistryObject<Item> BACTERIA_STEW = register("bacteria_stew", ItemGeneric::new);
    public static final RegistryObject<Item> SUMMONING_CRYSTAL_BACTERIA = register("summoning_crystal_bacteria", 
            () -> new ItemModSummoningCrystal("entity.poisondragons.bacteria_dragon"));
    public static final RegistryObject<Item> DRAGONBONE_SWORD_BACTERIA = register("dragonbone_sword_bacteria", ItemBacteriaDragonboneSword::new);
    public static final RegistryObject<Item> SPAWN_EGG_BACTERIA_DRAGON = register("spawn_egg_bacteria_dragon", 
            () -> new ForgeSpawnEggItem(PDEntities.BACTERIA_DRAGON, 0x7A1426, 0xFF2E6E, new Item.Properties()));

    // Dragão fantasma
    public static final RegistryObject<Item> GHOST_DRAGON_BLOOD = register("ghost_dragon_blood", ItemGeneric::new);
    public static final RegistryObject<Item> GHOST_DRAGON_HEART = register("ghost_dragon_heart", ItemGeneric::new);
    public static final RegistryObject<Item> GHOST_DRAGON_FLESH = register("ghost_dragon_flesh", ItemGhostDragonFlesh::new);
    public static final RegistryObject<Item> DRAGON_SKULL_GHOST = register("dragon_skull_ghost", 
            () -> new ItemModDragonSkull(ModDragon.GHOST.base.skullType, PDEntities.GHOST_DRAGON_SKULL, "dragon.ghost"));
    public static final RegistryObject<Item> GHOST_STEW = register("ghost_stew", ItemGeneric::new);
    public static final RegistryObject<Item> SUMMONING_CRYSTAL_GHOST = register("summoning_crystal_ghost", 
            () -> new ItemModSummoningCrystal("entity.poisondragons.ghost_dragon"));
    public static final RegistryObject<Item> DRAGONBONE_SWORD_GHOST = register("dragonbone_sword_ghost", ItemGhostDragonboneSword::new);
    public static final RegistryObject<Item> SPAWN_EGG_GHOST_DRAGON = register("spawn_egg_ghost_dragon", 
            () -> new ForgeSpawnEggItem(PDEntities.GHOST_DRAGON, 0x3AA0FF, 0x8CFF5A, new Item.Properties()));

    // Dragão de vento
    public static final RegistryObject<Item> WIND_DRAGON_BLOOD = register("wind_dragon_blood", ItemGeneric::new);
    public static final RegistryObject<Item> WIND_DRAGON_HEART = register("wind_dragon_heart", ItemGeneric::new);
    public static final RegistryObject<Item> WIND_DRAGON_FLESH = register("wind_dragon_flesh", ItemWindDragonFlesh::new);
    public static final RegistryObject<Item> DRAGON_SKULL_WIND = register("dragon_skull_wind", 
            () -> new ItemModDragonSkull(ModDragon.WIND.base.skullType, PDEntities.WIND_DRAGON_SKULL, "dragon.wind"));
    public static final RegistryObject<Item> WIND_STEW = register("wind_stew", ItemGeneric::new);
    public static final RegistryObject<Item> SUMMONING_CRYSTAL_WIND = register("summoning_crystal_wind", 
            () -> new ItemModSummoningCrystal("entity.poisondragons.wind_dragon"));
    public static final RegistryObject<Item> DRAGONBONE_SWORD_WIND = register("dragonbone_sword_wind", ItemWindDragonboneSword::new);
    public static final RegistryObject<Item> SPAWN_EGG_WIND_DRAGON = register("spawn_egg_wind_dragon", 
            () -> new ForgeSpawnEggItem(PDEntities.WIND_DRAGON, 0xECE9E2, 0x38B6FF, new Item.Properties()));

    // Dragão de end
    public static final RegistryObject<Item> END_DRAGON_BLOOD = register("end_dragon_blood", ItemGeneric::new);
    public static final RegistryObject<Item> END_DRAGON_HEART = register("end_dragon_heart", ItemGeneric::new);
    public static final RegistryObject<Item> END_DRAGON_FLESH = register("end_dragon_flesh", ItemEndDragonFlesh::new);
    public static final RegistryObject<Item> DRAGON_SKULL_END = register("dragon_skull_end", 
            () -> new ItemModDragonSkull(ModDragon.END.base.skullType, PDEntities.END_DRAGON_SKULL, "dragon.end"));
    public static final RegistryObject<Item> END_STEW = register("end_stew", ItemGeneric::new);
    public static final RegistryObject<Item> SUMMONING_CRYSTAL_END = register("summoning_crystal_end", 
            () -> new ItemModSummoningCrystal("entity.poisondragons.end_dragon"));
    public static final RegistryObject<Item> DRAGONBONE_SWORD_END = register("dragonbone_sword_end", ItemEndDragonboneSword::new);
    public static final RegistryObject<Item> SPAWN_EGG_END_DRAGON = register("spawn_egg_end_dragon", 
            () -> new ForgeSpawnEggItem(PDEntities.END_DRAGON, 0x17141C, 0xE079FA, new Item.Properties()));

    static {
        for (ModDragon dragon : ModDragon.values()) {
            STEEL.put(dragon, SteelItems.register(dragon));
        }
    }

    /** Lente de Linhagem: clicar num dragão ou ovo abre a tela com o genoma (cores, desenho, alelos escondidos, pais). */
    public static final RegistryObject<Item> LINEAGE_LENS = register("lineage_lens", ItemLineageLens::new);

    /** Termo de Adoção: dar um dragão a outro jogador. */
    public static final RegistryObject<Item> ADOPTION_PAPERS = register("adoption_papers", com.glitchcat.poisondragons.bond.ItemAdoptionPapers::new);
    /** Verificador de DNA: genes alelo por alelo, herança (dominante/recessivo/...), de qual pai veio e a chance. */
    public static final RegistryObject<Item> WYRMSEEKER_AMULET = register("wyrmseeker_amulet", () -> new com.glitchcat.poisondragons.amulet.ItemNestAmulet(false));
    /** O maior: estágios 4 e 5, a até 750 blocos, mesmo onde ninguém foi. */
    public static final RegistryObject<Item> GREATER_WYRMSEEKER_AMULET = register("greater_wyrmseeker_amulet", () -> new com.glitchcat.poisondragons.amulet.ItemNestAmulet(true));
    public static final RegistryObject<Item> DNA_VERIFIER = register("dna_verifier", ItemDnaVerifier::new);

    /** Seringa genética: tira um gene ao acaso de um dragão; a cheia o injeta em outro dragão ou num ovo. */
    public static final RegistryObject<Item> GENE_SYRINGE = register("gene_syringe", () -> new ItemGeneSyringe(false));

    /** Comidas lendárias: a próxima ninhada do dragão que comeu sai com mais mutações. */
    public static final RegistryObject<Item> MUTAGENIC_MEAL = register("mutagenic_meal", () -> new com.glitchcat.poisondragons.item.ItemMutagenFood(1));
    public static final RegistryObject<Item> CHIMERA_STEW = register("chimera_stew", () -> new com.glitchcat.poisondragons.item.ItemMutagenFood(2));
    public static final RegistryObject<Item> HYDRA_FEAST = register("hydra_feast", () -> new com.glitchcat.poisondragons.item.ItemMutagenFood(3));

    /** Colares de dragão: a coleira se tinge; o pingente diz o que faz. */
    public static final RegistryObject<Item> COLLAR = collar(com.glitchcat.poisondragons.collar.ItemDragonCollar.Kind.PLAIN);
    public static final RegistryObject<Item> COLLAR_BELL = collar(com.glitchcat.poisondragons.collar.ItemDragonCollar.Kind.BELL);
    public static final RegistryObject<Item> COLLAR_PENDANT = collar(com.glitchcat.poisondragons.collar.ItemDragonCollar.Kind.PENDANT);
    public static final RegistryObject<Item> COLLAR_TOTEM = collar(com.glitchcat.poisondragons.collar.ItemDragonCollar.Kind.TOTEM);
    public static final RegistryObject<Item> COLLAR_BULWARK = collar(com.glitchcat.poisondragons.collar.ItemDragonCollar.Kind.BULWARK);
    public static final RegistryObject<Item> COLLAR_FURY = collar(com.glitchcat.poisondragons.collar.ItemDragonCollar.Kind.FURY);
    public static final RegistryObject<Item> COLLAR_VITALITY = collar(com.glitchcat.poisondragons.collar.ItemDragonCollar.Kind.VITALITY);
    public static final RegistryObject<Item> COLLAR_WIND = collar(com.glitchcat.poisondragons.collar.ItemDragonCollar.Kind.WIND);

    /** Liga da Transcendência: uma por forma transcendida. */
    public static final java.util.Map<com.glitchcat.poisondragons.transcend.Ascension, com.glitchcat.poisondragons.alloy.AlloyItems> ALLOYS =
            com.glitchcat.poisondragons.alloy.AlloyItems.registerAll();
    public static final RegistryObject<Item> GENE_SAMPLE = register("gene_sample", () -> new ItemGeneSyringe(true));

    // Kit de esmeralda (pepitas vêm das pilhas dos ninhos de veneno)
    public static final RegistryObject<Item> EMERALD_NUGGET = register("emerald_nugget", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> EMERALD_SWORD = register("emerald_sword",
            () -> new SwordItem(EmeraldGear.TIER, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> EMERALD_PICKAXE = register("emerald_pickaxe",
            () -> new PickaxeItem(EmeraldGear.TIER, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> EMERALD_AXE = register("emerald_axe",
            () -> new AxeItem(EmeraldGear.TIER, 5.0F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> EMERALD_SHOVEL = register("emerald_shovel",
            () -> new ShovelItem(EmeraldGear.TIER, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> EMERALD_HOE = register("emerald_hoe",
            () -> new HoeItem(EmeraldGear.TIER, -3, 0.0F, new Item.Properties()));
    public static final RegistryObject<Item> EMERALD_BOW = register("emerald_bow", ItemEmeraldBow::new);
    public static final RegistryObject<Item> EMERALD_HELMET = register("emerald_helmet", () -> new ItemEmeraldArmor(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> EMERALD_CHESTPLATE = register("emerald_chestplate", () -> new ItemEmeraldArmor(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> EMERALD_LEGGINGS = register("emerald_leggings", () -> new ItemEmeraldArmor(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> EMERALD_BOOTS = register("emerald_boots", () -> new ItemEmeraldArmor(ArmorItem.Type.BOOTS));

    public static final RegistryObject<Item> SPAWN_EGG_POISON_DRAGON = register("spawn_egg_poison_dragon",
            () -> new ForgeSpawnEggItem(PDEntities.POISON_DRAGON, 0x9BE06A, 0xEFD93C, new Item.Properties()));

    // Dragão de sculk
    public static final RegistryObject<Item> ECHO_SPLINTER = register("echo_splinter", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SCULK_DRAGON_BLOOD = register("sculk_dragon_blood", ItemGeneric::new);
    public static final RegistryObject<Item> SCULK_DRAGON_HEART = register("sculk_dragon_heart", ItemGeneric::new);
    public static final RegistryObject<Item> SCULK_DRAGON_FLESH = register("sculk_dragon_flesh", ItemSculkDragonFlesh::new);
    public static final RegistryObject<Item> DRAGON_SKULL_SCULK = register("dragon_skull_sculk",
            () -> new ItemModDragonSkull(EntityModDragonSkull.FIRE_MODEL, PDEntities.SCULK_DRAGON_SKULL, "dragon.sculk"));
    public static final RegistryObject<Item> SCULK_STEW = register("sculk_stew", ItemGeneric::new);
    public static final RegistryObject<Item> SUMMONING_CRYSTAL_SCULK = register("summoning_crystal_sculk",
            () -> new ItemModSummoningCrystal("entity.poisondragons.sculk_dragon"));
    public static final RegistryObject<Item> DRAGONBONE_SWORD_SCULK = register("dragonbone_sword_sculk", ItemSculkDragonboneSword::new);
    public static final RegistryObject<Item> SPAWN_EGG_SCULK_DRAGON = register("spawn_egg_sculk_dragon",
            () -> new ForgeSpawnEggItem(PDEntities.SCULK_DRAGON, 0x0D1A22, 0x29DFEB, new Item.Properties()));

    // Dragão de água
    public static final RegistryObject<Item> WATER_DRAGON_BLOOD = register("water_dragon_blood", ItemGeneric::new);
    public static final RegistryObject<Item> WATER_DRAGON_HEART = register("water_dragon_heart", ItemGeneric::new);
    public static final RegistryObject<Item> WATER_DRAGON_FLESH = register("water_dragon_flesh", ItemWaterDragonFlesh::new);
    public static final RegistryObject<Item> DRAGON_SKULL_WATER = register("dragon_skull_water", 
            () -> new ItemModDragonSkull(ModDragon.WATER.base.skullType, PDEntities.WATER_DRAGON_SKULL, "dragon.water"));
    public static final RegistryObject<Item> WATER_STEW = register("water_stew", ItemGeneric::new);
    public static final RegistryObject<Item> SUMMONING_CRYSTAL_WATER = register("summoning_crystal_water", 
            () -> new ItemModSummoningCrystal("entity.poisondragons.water_dragon"));
    public static final RegistryObject<Item> DRAGONBONE_SWORD_WATER = register("dragonbone_sword_water", ItemWaterDragonboneSword::new);
    public static final RegistryObject<Item> SPAWN_EGG_WATER_DRAGON = register("spawn_egg_water_dragon", 
            () -> new ForgeSpawnEggItem(PDEntities.WATER_DRAGON, 0xBFE4F7, 0xFFE27A, new Item.Properties()));

    static {
        for (DragonVariant v : DragonVariant.ALL) {
            SCALES.put(v, register("dragonscales_" + v.id(), () -> new ItemVariantScales(v)));
            EGGS.put(v, register("dragonegg_" + v.id(), () -> new ItemVariantEgg(v)));
            SCALE_HELMETS.put(v, register("armor_" + v.id() + "_helmet", () -> new ItemVariantScaleArmor(v, ArmorItem.Type.HELMET)));
            SCALE_CHESTPLATES.put(v, register("armor_" + v.id() + "_chestplate", () -> new ItemVariantScaleArmor(v, ArmorItem.Type.CHESTPLATE)));
            SCALE_LEGGINGS.put(v, register("armor_" + v.id() + "_leggings", () -> new ItemVariantScaleArmor(v, ArmorItem.Type.LEGGINGS)));
            SCALE_BOOTS.put(v, register("armor_" + v.id() + "_boots", () -> new ItemVariantScaleArmor(v, ArmorItem.Type.BOOTS)));
        }
        // Itens de bloco (todos os blocos, menos os núcleos acesos)
        PDBlocks.BLOCKS.getEntries().forEach(block -> {
            String name = block.getId().getPath();
            if (PDBlocks.hasItem(name)) {
                ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
            }
        });
    }

    private PDItems() {
    }

    public static com.glitchcat.poisondragons.alloy.AlloyItems alloy(com.glitchcat.poisondragons.transcend.Ascension form) {
        return ALLOYS.get(form);
    }

    public static SteelItems steel(ModDragon dragon) {
        return STEEL.get(dragon);
    }

    private static RegistryObject<Item> collar(com.glitchcat.poisondragons.collar.ItemDragonCollar.Kind kind) {
        return register(kind.id, () -> new com.glitchcat.poisondragons.collar.ItemDragonCollar(kind));
    }

    public static RegistryObject<Item> register(String name, Supplier<? extends Item> item) {
        return ITEMS.register(name, item);
    }
}
