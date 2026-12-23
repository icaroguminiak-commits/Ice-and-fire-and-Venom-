package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.registry.PDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Monta a forja 3x3x3 de um dragão em volta de {@code core} (abertura a leste), para os testes e a vitrine. */
final class ForgeBuilder {
    private ForgeBuilder() {
    }

    static void build(Level level, BlockPos core, ModDragon dragon) {
        PDBlocks.Forge forge = PDBlocks.forge(dragon);
        Block bone = IafBlockRegistry.DRAGON_BONE_BLOCK.get();
        Block brick = forge.brick().get();
        for (int dy : new int[]{-1, 1}) {
            BlockPos c = core.offset(0, dy, 0);
            level.setBlock(c, brick.defaultBlockState(), 3);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                level.setBlock(c.relative(d), brick.defaultBlockState(), 3);
            }
            for (BlockPos corner : new BlockPos[]{c.north().east(), c.north().west(), c.south().east(), c.south().west()}) {
                level.setBlock(corner, bone.defaultBlockState(), 3);
            }
        }
        for (BlockPos p : new BlockPos[]{core.north(), core.south(), core.west(), core.north().east(), core.north().west(),
                core.south().east(), core.south().west()}) {
            level.setBlock(p, brick.defaultBlockState(), 3);
        }
        level.setBlock(core.east(), forge.input().get().defaultBlockState(), 3);
        level.setBlock(core, forge.coreDisabled().get().defaultBlockState(), 3);
    }
}
