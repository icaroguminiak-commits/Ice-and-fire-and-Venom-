package com.glitchcat.poisondragons.item;

import com.glitchcat.poisondragons.entity.ModDragon;
import com.github.alexthe666.iceandfire.item.ItemModAxe;
import com.github.alexthe666.iceandfire.item.ItemModHoe;
import com.github.alexthe666.iceandfire.item.ItemModPickaxe;
import com.github.alexthe666.iceandfire.item.ItemModShovel;
import com.github.alexthe666.iceandfire.item.ItemModSword;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ferramentas de aço dracônico dos dragões deste mod: subclasses das ferramentas do Ice and Fire ({@code ItemMod*}) com
 * o tier {@link PDMaterials#steelTier} (mesma tag de aço dracônico, então durabilidade e dano vêm do IafConfig) e o
 * golpe do elemento ({@link DragonsteelHits}).
 */
public final class DragonsteelTools {
    private DragonsteelTools() {
    }

    public static class Sword extends ItemModSword {
        private final ModDragon dragon;

        public Sword(ModDragon dragon) {
            super(PDMaterials.steelTier(dragon));
            this.dragon = dragon;
        }

        @Override
        public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
            DragonsteelHits.hit(this.dragon, target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            super.appendHoverText(stack, level, tooltip, flag);
            tooltip.add(DragonsteelHits.tooltip(this.dragon));
        }
    }

    public static class Pickaxe extends ItemModPickaxe {
        private final ModDragon dragon;

        public Pickaxe(ModDragon dragon) {
            super(PDMaterials.steelTier(dragon));
            this.dragon = dragon;
        }

        @Override
        public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
            DragonsteelHits.hit(this.dragon, target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            super.appendHoverText(stack, level, tooltip, flag);
            tooltip.add(DragonsteelHits.tooltip(this.dragon));
        }
    }

    public static class Axe extends ItemModAxe {
        private final ModDragon dragon;

        public Axe(ModDragon dragon) {
            super(PDMaterials.steelTier(dragon));
            this.dragon = dragon;
        }

        @Override
        public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
            DragonsteelHits.hit(this.dragon, target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            super.appendHoverText(stack, level, tooltip, flag);
            tooltip.add(DragonsteelHits.tooltip(this.dragon));
        }
    }

    public static class Shovel extends ItemModShovel {
        private final ModDragon dragon;

        public Shovel(ModDragon dragon) {
            super(PDMaterials.steelTier(dragon));
            this.dragon = dragon;
        }

        @Override
        public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
            DragonsteelHits.hit(this.dragon, target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            super.appendHoverText(stack, level, tooltip, flag);
            tooltip.add(DragonsteelHits.tooltip(this.dragon));
        }
    }

    public static class Hoe extends ItemModHoe {
        private final ModDragon dragon;

        public Hoe(ModDragon dragon) {
            super(PDMaterials.steelTier(dragon));
            this.dragon = dragon;
        }

        @Override
        public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
            DragonsteelHits.hit(this.dragon, target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            super.appendHoverText(stack, level, tooltip, flag);
            tooltip.add(DragonsteelHits.tooltip(this.dragon));
        }
    }
}
