package com.glitchcat.poisondragons.alloy;

import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.transcend.Ascension;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Os itens de uma Liga da Transcendência: {@code transcendence_alloy_<forma>_<x>} e a mescla {@code ..._blend}. */
public record AlloyItems(RegistryObject<Item> blend, RegistryObject<Item> ingot, RegistryObject<Item> sword, RegistryObject<Item> pickaxe,
                         RegistryObject<Item> axe, RegistryObject<Item> shovel, RegistryObject<Item> hoe, RegistryObject<Item> helmet,
                         RegistryObject<Item> chestplate, RegistryObject<Item> leggings, RegistryObject<Item> boots) {

    public static Map<Ascension, AlloyItems> registerAll() {
        Map<Ascension, AlloyItems> out = new EnumMap<>(Ascension.class);
        for (Ascension form : Ascension.values()) {
            String p = TranscendenceAlloy.PREFIX + form.id + "_";
            out.put(form, new AlloyItems(
                    PDItems.register(p + "blend", () -> new ItemAlloyBlend(form, false)),
                    PDItems.register(p + "ingot", () -> new ItemAlloyBlend(form, true)),
                    PDItems.register(p + "sword", () -> new AlloyTools.Sword(form)),
                    PDItems.register(p + "pickaxe", () -> new AlloyTools.Pickaxe(form)),
                    PDItems.register(p + "axe", () -> new AlloyTools.Axe(form)),
                    PDItems.register(p + "shovel", () -> new AlloyTools.Shovel(form)),
                    PDItems.register(p + "hoe", () -> new AlloyTools.Hoe(form)),
                    PDItems.register(p + "helmet", () -> new ItemAlloyArmor(form, ArmorItem.Type.HELMET)),
                    PDItems.register(p + "chestplate", () -> new ItemAlloyArmor(form, ArmorItem.Type.CHESTPLATE)),
                    PDItems.register(p + "leggings", () -> new ItemAlloyArmor(form, ArmorItem.Type.LEGGINGS)),
                    PDItems.register(p + "boots", () -> new ItemAlloyArmor(form, ArmorItem.Type.BOOTS))));
        }
        return out;
    }

    public List<RegistryObject<Item>> all() {
        return List.of(this.blend, this.ingot, this.sword, this.pickaxe, this.axe, this.shovel, this.hoe, this.helmet, this.chestplate,
                this.leggings, this.boots);
    }
}
