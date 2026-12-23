package com.glitchcat.poisondragons.item;

import com.github.alexthe666.iceandfire.item.ItemDragonsteelArmor;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.item.client.PDArmorModels;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * Armadura de aço dracônico ({@code dragonsteel_<dragão>_<peça>}). Subclasse do {@link ItemDragonsteelArmor} do Ice and
 * Fire (atributos do IafConfig, proteção contra sopro, tooltip), com o modelo vestido do aço do dragão que empresta o
 * corpo e a textura {@code poisondragons:textures/models/armor/armor_dragonsteel_<dragão>[_legs].png}.
 * <p>
 * O Ice and Fire escolhe o modelo comparando o material com os dele (o nosso cairia no modelo padrão), por isso
 * {@link #initializeClient} é sobrescrito.
 */
public class ItemElementDragonsteelArmor extends ItemDragonsteelArmor implements DragonsteelModel {
    public final ModDragon dragon;

    public ItemElementDragonsteelArmor(ModDragon dragon, ArmorItem.Type slot) {
        super(PDMaterials.steelArmor(dragon), 2, slot);
        this.dragon = dragon;
    }

    @Override
    public ModDragon.Base modelBase() {
        return this.dragon.base;
    }

    /** Roda dentro do construtor de Item, antes de {@link #dragon} existir: o modelo é escolhido pela pilha, ao desenhar. */
    @Override
    public void initializeClient(@NotNull Consumer<IClientItemExtensions> consumer) {
        consumer.accept(PDArmorModels.dragonsteelArmor());
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return PoisonDragons.MOD_ID + ":textures/models/armor/armor_dragonsteel_" + this.dragon.id + (slot == EquipmentSlot.LEGS ? "_legs.png" : ".png");
    }
}
