package com.glitchcat.poisondragons.collar;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * O slot do colar na tela do dragão do Ice and Fire ({@code ContainerDragonMixin}), embaixo do da cauda. No servidor, o
 * que entra ou sai vai direto para o dragão ({@link DragonCollar}); no cliente é só o espelho que o jogo sincroniza.
 */
public class CollarSlot extends Slot {
    /** Onde fica, na tela de 176x214 do Ice and Fire. */
    public static final int X = 153, Y = 54;

    @Nullable
    private final EntityDragonBase dragon;

    public CollarSlot(@Nullable EntityDragonBase dragon) {
        super(new Storage(dragon), 0, X, Y);
        this.dragon = dragon;
    }

    @Nullable
    public EntityDragonBase dragon() {
        return this.dragon;
    }

    /** O colar mudou por fora da tela: mostra o atual. */
    void reload() {
        ((Storage) this.container).load();
    }

    @Override
    public boolean mayPlace(@NotNull ItemStack stack) {
        return ItemDragonCollar.isCollar(stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    private static final class Storage extends SimpleContainer {
        @Nullable
        private final EntityDragonBase dragon;
        private boolean loading;

        Storage(@Nullable EntityDragonBase dragon) {
            super(1);
            this.dragon = dragon;
            this.load();
        }

        void load() {
            if (this.dragon != null) {
                this.loading = true;
                this.setItem(0, DragonCollar.get(this.dragon));
                this.loading = false;
            }
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (this.dragon != null && !this.loading && !this.dragon.level().isClientSide) {
                ItemStack now = this.getItem(0);
                if (!ItemStack.matches(now, DragonCollar.get(this.dragon))) {
                    DragonCollar.store(this.dragon, now);
                }
            }
        }
    }
}
