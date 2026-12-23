package com.glitchcat.poisondragons.alloy;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.item.client.PDArmorModels;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.item.DragonsteelModel;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.github.alexthe666.iceandfire.item.ItemDragonsteelArmor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Armadura da Liga da Transcendência ({@code transcendence_alloy_<forma>_<peça>}): a do aço dracônico do Ice and Fire
 * (modelo vestido, proteção contra sopro) com o material {@link TranscendenceAlloy#armor} e à prova de fogo, como a
 * netherita. Textura {@code poisondragons:textures/models/armor/transcendence_alloy_<forma>[_legs].png}.
 */
public class ItemAlloyArmor extends ItemDragonsteelArmor implements DragonsteelModel {
    public final Ascension form;

    public ItemAlloyArmor(Ascension form, ArmorItem.Type slot) {
        super(TranscendenceAlloy.armor(form), 2, slot);
        this.form = form;
    }

    @Override
    public ModDragon.Base modelBase() {
        return TranscendenceAlloy.modelBase(this.form);
    }

    @Override
    public boolean isFireResistant() {
        return true;
    }

    @Override
    public boolean canBeHurtBy(@NotNull DamageSource source) {
        return !source.is(DamageTypeTags.IS_FIRE);
    }

    @Override
    public @NotNull Rarity getRarity(@NotNull ItemStack stack) {
        return stack.isEnchanted() ? Rarity.EPIC : Rarity.RARE;
    }

    /** Roda dentro do construtor de Item, antes de {@link #form} existir: o modelo é escolhido pela pilha, ao desenhar. */
    @Override
    public void initializeClient(@NotNull Consumer<IClientItemExtensions> consumer) {
        consumer.accept(PDArmorModels.dragonsteelArmor());
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return PoisonDragons.MOD_ID + ":textures/models/armor/" + TranscendenceAlloy.PREFIX + this.form.id + (slot == EquipmentSlot.LEGS ? "_legs.png" : ".png");
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("poisondragons.alloy.armor").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
