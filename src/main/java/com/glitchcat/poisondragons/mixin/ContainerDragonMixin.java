package com.glitchcat.poisondragons.mixin;

import com.glitchcat.poisondragons.collar.CollarSlot;
import com.glitchcat.poisondragons.collar.ItemDragonCollar;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.inventory.ContainerDragon;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * O slot do colar na tela do dragão: entra por último (depois do inventário do jogador), para não mexer na numeração que
 * o Ice and Fire usa; o shift+clique leva colares para ele e tira dele.
 */
@Mixin(value = ContainerDragon.class, remap = false)
public abstract class ContainerDragonMixin extends AbstractContainerMenu {
    @Unique
    private int poisondragons$collarIndex = -1;

    protected ContainerDragonMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>(ILnet/minecraft/world/Container;Lnet/minecraft/world/entity/player/Inventory;Lcom/github/alexthe666/iceandfire/entity/EntityDragonBase;)V",
            at = @At("RETURN"))
    private void poisondragons$addCollarSlot(int id, Container dragonInventory, Inventory playerInventory, EntityDragonBase dragon, CallbackInfo ci) {
        this.addSlot(new CollarSlot(dragon));
        this.poisondragons$collarIndex = this.slots.size() - 1;
    }

    @Inject(method = {"quickMoveStack", "m_7648_"}, at = @At("HEAD"), cancellable = true)
    private void poisondragons$quickMoveCollar(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        int collar = this.poisondragons$collarIndex;
        if (collar < 0 || index < 0 || index >= this.slots.size()) {
            return;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index == collar) {
            // do colar para o inventário do jogador (logo depois das cinco casas do dragão)
            if (!this.moveItemStackTo(stack, 5, collar, true)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
        } else if (index >= 5 && ItemDragonCollar.isCollar(stack) && !this.slots.get(collar).hasItem()) {
            if (!this.moveItemStackTo(stack, collar, collar + 1, false)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
        } else {
            return;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        cir.setReturnValue(before);
    }
}
