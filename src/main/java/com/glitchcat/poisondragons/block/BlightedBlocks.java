package com.glitchcat.poisondragons.block;

import com.github.alexthe666.iceandfire.block.BlockFallingReturningState;
import com.github.alexthe666.iceandfire.block.BlockReturningState;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SpreadingSnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Contaminação de blocos pelo veneno, espelhando {@code IafDragonDestructionManager#transformBlockLightning} do Ice
 * and Fire (crackled_*), mas com os blocos {@code blighted_*}. Os blocos saem com {@code revert=true}: voltam sozinhos
 * ao original do vanilla depois de alguns ticks aleatórios, como os rachados do raio.
 * <p>
 * Uso (agente de entidades): {@code BlockState novo = BlightedBlocks.blight(antigo); if (novo != antigo) set...}.
 */
public final class BlightedBlocks {
    /** {@code #poisondragons:blighted_blocks} (blocos e itens). */
    public static final TagKey<Block> BLIGHTED_BLOCKS = TagKey.create(Registries.BLOCK, PoisonDragons.id("blighted_blocks"));

    private BlightedBlocks() {
    }

    /**
     * Estado contaminado para {@code in}; devolve {@code in} (o mesmo objeto) quando nada muda e ar quando a planta morre
     * (folhas, flores, plantações, neve), como o raio do Ice and Fire. Madeira não vira cinza (o veneno não queima).
     */
    public static BlockState blight(BlockState in) {
        Block block = in.getBlock();
        if (in.is(BLIGHTED_BLOCKS) || block == PDBlocks.POISON_LILY.get()) {
            return in;
        }
        if (block instanceof SpreadingSnowyDirtBlock) {
            return PDBlocks.BLIGHTED_GRASS.get().defaultBlockState().setValue(BlockReturningState.REVERTS, true);
        }
        if (block == Blocks.DIRT) {
            return PDBlocks.BLIGHTED_DIRT.get().defaultBlockState().setValue(BlockReturningState.REVERTS, true);
        }
        if (block == Blocks.GRAVEL) {
            return PDBlocks.BLIGHTED_GRAVEL.get().defaultBlockState().setValue(BlockFallingReturningState.REVERTS, true);
        }
        if (block == Blocks.COBBLESTONE || (in.is(BlockTags.BASE_STONE_OVERWORLD) && block.getDescriptionId().contains("cobblestone"))) {
            return PDBlocks.BLIGHTED_COBBLESTONE.get().defaultBlockState().setValue(BlockReturningState.REVERTS, true);
        }
        if (in.is(BlockTags.BASE_STONE_OVERWORLD)) {
            return PDBlocks.BLIGHTED_STONE.get().defaultBlockState().setValue(BlockReturningState.REVERTS, true);
        }
        if (block == Blocks.DIRT_PATH) {
            return PDBlocks.BLIGHTED_DIRT_PATH.get().defaultBlockState().setValue(BlockBlightedPath.REVERTS, true);
        }
        if (in.is(BlockTags.LEAVES) || in.is(BlockTags.FLOWERS) || in.is(BlockTags.CROPS) || block == Blocks.SNOW) {
            return Blocks.AIR.defaultBlockState();
        }
        return in;
    }
}
