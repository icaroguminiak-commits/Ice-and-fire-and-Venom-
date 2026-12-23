package com.glitchcat.poisondragons.block;

import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Pilha de tesouro de um ninho (carvão, ectoplasma): o bloco em camadas do Ice and Fire, com o som e a luz do material. */
public class BlockNestPile extends BlockGoldPile {
    private final SoundType material;
    private final int light;

    /** @param light luz de uma pilha cheia; as baixas dão a metade */
    public BlockNestPile(SoundType material, int light) {
        this.material = material;
        this.light = light;
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(LAYERS) >= 5 ? this.light : this.light / 2;
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return this.material;
    }
}
