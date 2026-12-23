package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.item.DragonsteelTools;
import com.glitchcat.poisondragons.item.ItemElementDragonArmor;
import com.glitchcat.poisondragons.item.ItemElementDragonsteelArmor;
import com.github.alexthe666.iceandfire.item.ItemGeneric;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * O aço dracônico de um dragão: {@code dragonsteel_<dragão>_<item>} e a armadura que o próprio dragão veste,
 * {@code dragonarmor_dragonsteel_<dragão>_head|neck|body|tail} (nessa ordem em {@link #dragonArmor}).
 */
public record SteelItems(RegistryObject<Item> ingot, RegistryObject<Item> sword, RegistryObject<Item> pickaxe, RegistryObject<Item> axe,
                         RegistryObject<Item> shovel, RegistryObject<Item> hoe, RegistryObject<Item> helmet, RegistryObject<Item> chestplate,
                         RegistryObject<Item> leggings, RegistryObject<Item> boots, List<RegistryObject<Item>> dragonArmor) {
    static SteelItems register(ModDragon d) {
        String steel = "dragonsteel_" + d.id + "_";
        String armor = "dragonarmor_dragonsteel_" + d.id + "_";
        return new SteelItems(
                PDItems.register(steel + "ingot", ItemGeneric::new),
                PDItems.register(steel + "sword", () -> new DragonsteelTools.Sword(d)),
                PDItems.register(steel + "pickaxe", () -> new DragonsteelTools.Pickaxe(d)),
                PDItems.register(steel + "axe", () -> new DragonsteelTools.Axe(d)),
                PDItems.register(steel + "shovel", () -> new DragonsteelTools.Shovel(d)),
                PDItems.register(steel + "hoe", () -> new DragonsteelTools.Hoe(d)),
                PDItems.register(steel + "helmet", () -> new ItemElementDragonsteelArmor(d, ArmorItem.Type.HELMET)),
                PDItems.register(steel + "chestplate", () -> new ItemElementDragonsteelArmor(d, ArmorItem.Type.CHESTPLATE)),
                PDItems.register(steel + "leggings", () -> new ItemElementDragonsteelArmor(d, ArmorItem.Type.LEGGINGS)),
                PDItems.register(steel + "boots", () -> new ItemElementDragonsteelArmor(d, ArmorItem.Type.BOOTS)),
                List.of(PDItems.register(armor + "head", () -> new ItemElementDragonArmor(d, 0)),
                        PDItems.register(armor + "neck", () -> new ItemElementDragonArmor(d, 1)),
                        PDItems.register(armor + "body", () -> new ItemElementDragonArmor(d, 2)),
                        PDItems.register(armor + "tail", () -> new ItemElementDragonArmor(d, 3))));
    }
}
