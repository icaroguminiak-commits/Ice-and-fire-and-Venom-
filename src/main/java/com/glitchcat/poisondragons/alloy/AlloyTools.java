package com.glitchcat.poisondragons.alloy;

import com.glitchcat.poisondragons.transcend.Ascension;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Ferramentas da Liga da Transcendência: tier {@link TranscendenceAlloy#tier}, à prova de fogo, golpe do elemento e da forma. */
public final class AlloyTools {
    private AlloyTools() {
    }

    public static class Sword extends SwordItem {
        private final Ascension form;

        public Sword(Ascension form) {
            super(TranscendenceAlloy.tier(form), 3, -2.4F, new Item.Properties().fireResistant().rarity(Rarity.EPIC));
            this.form = form;
        }

        @Override
        public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
            TranscendenceAlloy.hit(this.form, target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            tooltip.add(TranscendenceAlloy.tooltip(this.form));
        }
    }

    public static class Pickaxe extends PickaxeItem {
        private final Ascension form;

        public Pickaxe(Ascension form) {
            super(TranscendenceAlloy.tier(form), 1, -2.8F, new Item.Properties().fireResistant().rarity(Rarity.EPIC));
            this.form = form;
        }

        @Override
        public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
            TranscendenceAlloy.hit(this.form, target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            tooltip.add(TranscendenceAlloy.tooltip(this.form));
        }
    }

    public static class Axe extends AxeItem {
        private final Ascension form;

        public Axe(Ascension form) {
            super(TranscendenceAlloy.tier(form), 5.0F, -3.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC));
            this.form = form;
        }

        @Override
        public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
            TranscendenceAlloy.hit(this.form, target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            tooltip.add(TranscendenceAlloy.tooltip(this.form));
        }
    }

    public static class Shovel extends ShovelItem {
        private final Ascension form;

        public Shovel(Ascension form) {
            super(TranscendenceAlloy.tier(form), 1.5F, -3.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC));
            this.form = form;
        }

        @Override
        public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
            TranscendenceAlloy.hit(this.form, target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            tooltip.add(TranscendenceAlloy.tooltip(this.form));
        }
    }

    public static class Hoe extends HoeItem {
        private final Ascension form;

        public Hoe(Ascension form) {
            super(TranscendenceAlloy.tier(form), (int) -TranscendenceAlloy.ATTACK_BONUS, 0.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC));
            this.form = form;
        }

        @Override
        public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
            TranscendenceAlloy.hit(this.form, target, attacker);
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
            tooltip.add(TranscendenceAlloy.tooltip(this.form));
        }
    }
}
