package com.glitchcat.poisondragons.forge;

import com.glitchcat.poisondragons.registry.PDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Tijolo da forja: repassa o inventário do núcleo vizinho (funis), como o {@code TileEntityDragonforgeBrick}. */
public class TileEntityElementForgeBrick extends BlockEntity {
    public TileEntityElementForgeBrick(BlockPos pos, BlockState state) {
        super(PDBlockEntities.DRAGONFORGE_BRICK.get(), pos, state);
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction facing) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            TileEntityElementForge core = this.connectedCore();
            if (core != null) {
                return core.getCapability(capability, facing);
            }
        }
        return super.getCapability(capability, facing);
    }

    @Nullable
    private TileEntityElementForge connectedCore() {
        if (this.level == null) {
            return null;
        }
        for (Direction facing : Direction.values()) {
            if (this.level.getBlockEntity(this.worldPosition.relative(facing)) instanceof TileEntityElementForge forge
                    && forge.dragon() == ElementForgeBlock.dragonOf(this.getBlockState())) {
                return forge;
            }
        }
        return null;
    }
}
