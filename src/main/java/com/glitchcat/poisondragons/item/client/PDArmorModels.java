package com.glitchcat.poisondragons.item.client;

import com.github.alexthe666.iceandfire.client.model.armor.ModelDragonsteelFireArmor;
import com.github.alexthe666.iceandfire.client.model.armor.ModelDragonsteelIceArmor;
import com.github.alexthe666.iceandfire.client.model.armor.ModelDragonsteelLightningArmor;
import com.github.alexthe666.iceandfire.client.model.armor.ModelFireDragonScaleArmor;
import com.github.alexthe666.iceandfire.client.model.armor.ModelLightningDragonScaleArmor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.item.ItemVariantScaleArmor;
import com.github.alexthe666.iceandfire.client.model.armor.ModelIceDragonScaleArmor;

/**
 * SÓ CLIENTE. Modelos 3D das armaduras vestidas: reaproveita os modelos do Ice and Fire: raio para o
 * veneno e fogo para o sculk (as texturas têm o mesmo formato). Chamado apenas de {@code Item#initializeClient}, que o Forge só executa
 * no cliente; nenhuma classe comum referencia os modelos diretamente.
 * <p>
 * O Ice and Fire cria um modelo novo a cada quadro; aqui guardamos uma instância "interna" e uma "externa" (a camada
 * de armadura copia a pose e a visibilidade das partes a cada renderização).
 */
public final class PDArmorModels {
    /** Pelo dragão do Ice and Fire que empresta o corpo ({@link ModDragon.Base}). */
    private static final HumanoidModel<?>[] SCALE_INNER = new HumanoidModel<?>[ModDragon.Base.values().length];
    private static final HumanoidModel<?>[] SCALE_OUTER = new HumanoidModel<?>[ModDragon.Base.values().length];
    private static final HumanoidModel<?>[] STEEL_INNER = new HumanoidModel<?>[ModDragon.Base.values().length];
    private static final HumanoidModel<?>[] STEEL_OUTER = new HumanoidModel<?>[ModDragon.Base.values().length];

    private PDArmorModels() {
    }

    /** Armadura de escamas: o modelo do dragão de fogo, gelo ou raio que empresta o corpo. */
    public static IClientItemExtensions scaleArmor() {
        return new IClientItemExtensions() {
            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                boolean inner = isInner(slot);
                HumanoidModel<?>[] models = inner ? SCALE_INNER : SCALE_OUTER;
                ModDragon.Base base = ModDragon.of(((ItemVariantScaleArmor) stack.getItem()).variant).base;
                int i = base.ordinal();
                if (models[i] == null) {
                    models[i] = switch (base) {
                        case FIRE -> new ModelFireDragonScaleArmor(inner);
                        case ICE -> new ModelIceDragonScaleArmor(inner);
                        case LIGHTNING -> new ModelLightningDragonScaleArmor(inner);
                    };
                }
                return models[i];
            }
        };
    }

    /** Armadura de aço dracônico: o modelo do aço de fogo, gelo ou raio. */
    public static IClientItemExtensions dragonsteelArmor() {
        return new IClientItemExtensions() {
            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                boolean inner = isInner(slot);
                HumanoidModel<?>[] models = inner ? STEEL_INNER : STEEL_OUTER;
                ModDragon.Base base = ((com.glitchcat.poisondragons.item.DragonsteelModel) stack.getItem()).modelBase();
                int i = base.ordinal();
                if (models[i] == null) {
                    models[i] = switch (base) {
                        case FIRE -> new ModelDragonsteelFireArmor(inner);
                        case ICE -> new ModelDragonsteelIceArmor(inner);
                        case LIGHTNING -> new ModelDragonsteelLightningArmor(inner);
                    };
                }
                return models[i];
            }
        };
    }

    /** Mesma regra do Ice and Fire: pernas e cabeça usam o modelo "interno". */
    private static boolean isInner(EquipmentSlot slot) {
        return slot == EquipmentSlot.LEGS || slot == EquipmentSlot.HEAD;
    }
}
