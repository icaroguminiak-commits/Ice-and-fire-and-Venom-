package com.glitchcat.poisondragons.forge;

import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.registry.PDMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Menu das forjas dracônicas, com o mesmo layout do {@code ContainerDragonForge} do Ice and Fire (entrada 68,34; sangue
 * 86,34; saída 148,35; inventário em 8,84 / barra em 8,142). O progresso vem pelo {@link ContainerData}
 * (0 = cookTime, 1 = tempo total).
 */
public class ContainerElementForge extends AbstractContainerMenu {
    private final Container forge;
    private final ContainerData data;
    private final Player player;
    public final BlockPos pos;
    public final ModDragon dragon;

    public ContainerElementForge(int id, Inventory playerInventory, Container forge, ContainerData data, BlockPos pos, ModDragon dragon) {
        super(PDMenus.DRAGONFORGE.get(), id);
        checkContainerSize(forge, 3);
        checkContainerDataCount(data, 2);
        this.forge = forge;
        this.data = data;
        this.player = playerInventory.player;
        this.pos = pos;
        this.dragon = dragon;

        this.addSlot(new Slot(forge, 0, 68, 34));
        this.addSlot(new Slot(forge, 1, 86, 34) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                // as receitas também existem no cliente, então a regra é a mesma dos dois lados
                return ElementForgeRecipes.isValidBlood(ContainerElementForge.this.player.level(), dragon, stack);
            }
        });
        this.addSlot(new FurnaceResultSlot(playerInventory.player, forge, 2, 148, 35));
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
        this.addDataSlots(data);
    }

    /** Construtor do cliente (o servidor manda a posição do núcleo e o dragão no buffer). */
    public static ContainerElementForge fromNetwork(int id, Inventory playerInventory, FriendlyByteBuf buf) {
        return new ContainerElementForge(id, playerInventory, new SimpleContainer(3), new SimpleContainerData(2), buf.readBlockPos(), buf.readEnum(ModDragon.class));
    }

    public int getCookTime() {
        return this.data.get(0);
    }

    public int getMaxCookTime() {
        return Math.max(1, this.data.get(1));
    }

    /** Largura da barra de progresso (em pixels, de 0 a {@code width}). */
    public int getCookProgress(int width) {
        int cook = Math.min(this.getCookTime(), this.getMaxCookTime());
        return cook <= 0 ? 0 : cook * width / this.getMaxCookTime();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return this.forge.stillValid(player);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index == 2) {
                if (!this.moveItemStackTo(stack, 3, 39, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, copy);
            } else if (index == 0 || index == 1) {
                if (!this.moveItemStackTo(stack, 3, 39, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // do inventário: sangue vai para o slot 1, o resto para a entrada; senão troca inventário <-> barra
                boolean moved = (this.slots.get(1).mayPlace(stack) && this.moveItemStackTo(stack, 1, 2, false))
                        || this.moveItemStackTo(stack, 0, 1, false);
                if (!moved) {
                    if (index < 30) {
                        if (!this.moveItemStackTo(stack, 30, 39, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (!this.moveItemStackTo(stack, 3, 30, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return copy;
    }
}
