package com.glitchcat.poisondragons.item;

import com.github.alexthe666.iceandfire.item.ItemScaleArmor;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.DragonVariant;
import com.glitchcat.poisondragons.item.client.PDArmorModels;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;
import com.glitchcat.poisondragons.entity.ModDragon;

/**
 * Armadura de escamas de um dragão deste mod ({@code armor_<variante>_<peça>}).
 * <p>
 * Estende o {@link ItemScaleArmor} do Ice and Fire para herdar a proteção extra contra o sopro dos dragões do Ice and
 * Fire (o {@code ServerEvents#onEntityDamage} testa {@code instanceof ItemScaleArmor}) e o
 * {@code IProtectAgainstDragonItem}. Os campos {@code armor_type}/{@code eggType} do pai recebem os valores do raio ou do
 * fogo apenas para não ficarem nulos: tudo que os usa (nome, modelo, textura, tooltip) é sobrescrito aqui.
 * <p>
 * Bônus do conjunto completo, de qualquer mistura de variantes do mesmo dragão: veneno, imunidade a veneno e à Peçonha
 * Dracônica ({@code PoisonDragonEvents}); sculk, imunidade à Escuridão, metade do dano sônico e passos silenciosos
 * ({@code SculkDragonEvents}).
 */
public class ItemVariantScaleArmor extends ItemScaleArmor {
    /** {@code #poisondragons:poison_scale_armor} e {@code #poisondragons:sculk_scale_armor}: as peças de cada dragão. */
    public static final TagKey<Item> POISON_SET = TagKey.create(Registries.ITEM, PoisonDragons.id("poison_scale_armor"));
    public static final TagKey<Item> SCULK_SET = TagKey.create(Registries.ITEM, PoisonDragons.id("sculk_scale_armor"));

    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public final DragonVariant variant;

    public ItemVariantScaleArmor(DragonVariant variant, ArmorItem.Type slot) {
        super(ModDragon.of(variant).base.egg, ModDragon.of(variant).base.armor,
                PDMaterials.SCALE_ARMOR.get(variant), slot);
        this.variant = variant;
    }

    /** Usa a chave do próprio registro (item.poisondragons.armor_jade_helmet...), para o nome incluir a variante. */
    @Override
    public @NotNull String getDescriptionId() {
        return this.getOrCreateDescriptionId();
    }

    /** Chamado pelo construtor de Item, antes de {@link #variant} existir: o modelo é escolhido ao desenhar, pela pilha. */
    @Override
    public void initializeClient(@NotNull Consumer<IClientItemExtensions> consumer) {
        consumer.accept(PDArmorModels.scaleArmor());
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return PoisonDragons.MOD_ID + ":textures/models/armor/armor_" + this.variant.id() + (slot == EquipmentSlot.LEGS ? "_legs.png" : ".png");
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(this.variant.translationKey()).withStyle(this.variant.color()));
        tooltip.add(Component.translatable("item.dragonscales_armor.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.poisondragons." + this.variant.dragonType() + "_scale_armor.set_bonus")
                .withStyle(ModDragon.of(this.variant).color));
    }

    /** As 4 peças de escamas do mesmo dragão (de qualquer variante) estão vestidas. */
    public static boolean hasFullSet(LivingEntity entity, TagKey<Item> set) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (!entity.getItemBySlot(slot).is(set)) {
                return false;
            }
        }
        return true;
    }
}
