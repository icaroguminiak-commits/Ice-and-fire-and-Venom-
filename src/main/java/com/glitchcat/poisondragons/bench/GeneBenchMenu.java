package com.glitchcat.poisondragons.bench;

import com.glitchcat.poisondragons.genetics.GeneSampling;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.registry.PDMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Menu da bancada genética: o ovo (slot 0), a seringa (slot 1) e o botão da incisão ({@link #INJECT}). O que a tela mostra
 * (incisões seguras, resistência, risco) sai do próprio item do ovo, que o jogo já sincroniza; daqui vai só o resultado da
 * última incisão.
 */
public class GeneBenchMenu extends AbstractContainerMenu {
    public static final int INJECT = 0;
    public static final int EGG_X = 26, EGG_Y = 34, SYRINGE_X = 26, SYRINGE_Y = 74, INVENTORY_Y = 120;
    /** Resultados da última incisão. */
    public static final int NONE = 0, DONE = 1, DIED = 2;

    private final Container bench = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            GeneBenchMenu.this.slotsChanged(this);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    };
    private final ContainerLevelAccess access;
    private final DataSlot result = DataSlot.standalone();

    public GeneBenchMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public GeneBenchMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(PDMenus.GENE_BENCH.get(), id);
        this.access = access;
        this.addSlot(new Slot(this.bench, 0, EGG_X, EGG_Y) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return EggSurgery.isEgg(stack);
            }
        });
        this.addSlot(new Slot(this.bench, 1, SYRINGE_X, SYRINGE_Y) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(PDItems.GENE_SAMPLE.get());
            }
        });
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
        this.addDataSlot(this.result);
    }

    public ItemStack egg() {
        return this.bench.getItem(0);
    }

    public ItemStack syringe() {
        return this.bench.getItem(1);
    }

    public int result() {
        return this.result.get();
    }

    public boolean ready() {
        return EggSurgery.isEgg(this.egg()) && EggSurgery.sample(this.syringe()) != null;
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int button) {
        if (button != INJECT || !this.ready()) {
            return false;
        }
        GeneSampling.Sample sample = EggSurgery.sample(this.syringe());
        if (player.level().isClientSide || sample == null) {
            return true;
        }
        ItemStack egg = this.egg().copy();
        boolean alive = EggSurgery.inject(egg, sample, player.getRandom());
        this.bench.setItem(1, new ItemStack(PDItems.GENE_SYRINGE.get()));
        this.bench.setItem(0, alive ? egg : ItemStack.EMPTY);
        this.result.set(alive ? DONE : DIED);
        this.access.execute((level, pos) -> feedback(level, pos, egg, alive));
        return true;
    }

    private static void feedback(Level level, BlockPos pos, ItemStack egg, boolean alive) {
        level.playSound(null, pos, alive ? SoundEvents.BREWING_STAND_BREW : SoundEvents.TURTLE_EGG_BREAK, SoundSource.BLOCKS, 1.0F, alive ? 1.2F : 0.6F);
        if (!alive) {
            level.playSound(null, pos, SoundEvents.WITHER_HURT, SoundSource.BLOCKS, 0.4F, 1.6F);
        }
        if (level instanceof ServerLevel server) {
            ParticleOptions kind = alive ? ParticleTypes.HAPPY_VILLAGER : new ItemParticleOption(ParticleTypes.ITEM, egg);
            server.sendParticles(kind, pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, alive ? 8 : 24, 0.2D, 0.15D, 0.2D, 0.05D);
        }
    }

    @Override
    public void slotsChanged(@NotNull Container container) {
        if (container == this.bench && !this.egg().isEmpty() && this.result.get() == DIED) {
            this.result.set(NONE); // um ovo novo no berço: o aviso do anterior sai
        }
        super.slotsChanged(container);
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        this.access.execute((level, pos) -> this.clearContainer(player, this.bench));
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(this.access, player, PDBlocks.GENE_BENCH.get());
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < 2) {
            moved = this.moveItemStackTo(stack, 2, 38, true);
        } else {
            moved = this.moveItemStackTo(stack, 0, 2, false)
                    || (index < 29 ? this.moveItemStackTo(stack, 29, 38, false) : this.moveItemStackTo(stack, 2, 29, false));
        }
        if (!moved) {
            return ItemStack.EMPTY;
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
        return copy;
    }
}
