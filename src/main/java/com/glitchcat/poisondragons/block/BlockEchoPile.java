package com.glitchcat.poisondragons.block;

import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import org.jetbrains.annotations.Nullable;

/** Pilha de lascas de eco: o bloco em camadas das pilhas de ouro do Ice and Fire, com brilho fraco e som de ametista. */
public class BlockEchoPile extends BlockGoldPile {
    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(LAYERS) >= 5 ? 4 : 2;
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return SoundType.AMETHYST;
    }
}
