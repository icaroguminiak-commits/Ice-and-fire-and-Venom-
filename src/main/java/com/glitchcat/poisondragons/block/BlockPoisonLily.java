package com.glitchcat.poisondragons.block;

import com.glitchcat.poisondragons.registry.PDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * Lírio venenoso ({@code poison_lily}), como o {@code BlockElementalFlower} do Ice and Fire (lightning_lily): flor
 * cruzada, mesma forma e propriedades. Planta-se em terra/grama/lama/musgo (tag {@code #minecraft:dirt}, que inclui
 * grama, podzol, terra grossa, terra enraizada, lama, raízes de mangue lamacentas e bloco de musgo), terra arada e
 * nos blocos contaminados de terra/grama. Sem propriedades de blockstate.
 */
public class BlockPoisonLily extends BushBlock {
    protected static final VoxelShape SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 13.0D, 14.0D);

    public BlockPoisonLily() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).replaceable().ignitedByLava().pushReaction(PushReaction.DESTROY)
                .noOcclusion().noCollission().instabreak().sound(SoundType.GRASS));
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.FARMLAND)
                || state.is(PDBlocks.BLIGHTED_DIRT.get()) || state.is(PDBlocks.BLIGHTED_GRASS.get());
    }
}
