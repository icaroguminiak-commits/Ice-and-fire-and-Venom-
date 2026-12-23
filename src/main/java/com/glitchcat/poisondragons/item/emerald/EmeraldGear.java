package com.glitchcat.poisondragons.item.emerald;

import com.glitchcat.poisondragons.PoisonDragons;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Kit de esmeralda: tier das ferramentas, material da armadura de cristal e o bônus do conjunto completo
 * (Herói da Vila enquanto veste as quatro peças: os aldeões fazem preço melhor para quem anda coberto de esmeraldas).
 * <p>
 * Números: entre diamante e netherite. Dano e defesa iguais aos do diamante, durabilidade um pouco maior e
 * encantabilidade alta (as esmeraldas "puxam" encantamentos como o ouro).
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class EmeraldGear {
    /** Nível 3 (minera o mesmo que diamante), 1800 usos, velocidade 8.5, +3 de dano, encantabilidade 22. */
    public static final Tier TIER = TierSortingRegistry.registerTier(
            new ForgeTier(3, 1800, 8.5F, 3.0F, 22, BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.of(Items.EMERALD)),
            PoisonDragons.id("emerald"), List.of(Tiers.DIAMOND), List.of(Tiers.NETHERITE));

    public static final ArmorMaterial ARMOR = new ArmorMaterial() {
        private static final int[] DURABILITY = {13, 15, 16, 11};

        @Override
        public int getDurabilityForType(@NotNull ArmorItem.Type type) {
            return DURABILITY[slotIndex(type)] * 35;
        }

        @Override
        public int getDefenseForType(@NotNull ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> 3;
                case CHESTPLATE -> 8;
                case LEGGINGS -> 6;
                case BOOTS -> 3;
            };
        }

        @Override
        public int getEnchantmentValue() {
            return 22;
        }

        @Override
        public @NotNull SoundEvent getEquipSound() {
            return SoundEvents.AMETHYST_BLOCK_CHIME;
        }

        @Override
        public @NotNull Ingredient getRepairIngredient() {
            return Ingredient.of(Items.EMERALD);
        }

        @Override
        public @NotNull String getName() {
            return PoisonDragons.MOD_ID + ":emerald";
        }

        @Override
        public float getToughness() {
            return 2.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    };

    private static int slotIndex(ArmorItem.Type type) {
        return switch (type) {
            case BOOTS -> 0;
            case LEGGINGS -> 1;
            case CHESTPLATE -> 2;
            case HELMET -> 3;
        };
    }

    private EmeraldGear() {
    }

    /** Veste as quatro peças de esmeralda? */
    public static boolean hasFullSet(Player player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(player.getItemBySlot(slot).getItem() instanceof ItemEmeraldArmor)) {
                return false;
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide || player.tickCount % 40 != 0) {
            return;
        }
        if (hasFullSet(player)) {
            MobEffectInstance current = player.getEffect(MobEffects.HERO_OF_THE_VILLAGE);
            if (current == null || current.getDuration() < 100) {
                player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 220, 0, true, false, true));
            }
        }
    }
}
