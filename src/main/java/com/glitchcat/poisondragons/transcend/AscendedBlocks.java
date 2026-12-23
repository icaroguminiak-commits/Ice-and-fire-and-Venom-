package com.glitchcat.poisondragons.transcend;

import com.github.alexthe666.iceandfire.block.IDragonProof;
import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.DragonUtils;
import com.glitchcat.poisondragons.registry.PDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * O que os sopros das formas transcendidas fazem com os blocos. São poucos blocos sorteados por tique, para não pesar, e
 * nada do que é protegido ({@link IDragonProof}, blocos com inventário, os que o Ice and Fire não deixa quebrar). Quem
 * chama confere {@link AscendedBreath#canChangeBlocks} antes.
 */
final class AscendedBlocks {
    private AscendedBlocks() {
    }

    /** Sorteia {@code tries} blocos no cubo de raio {@code radius}. */
    static void touch(Ascension form, EntityDragonBase dragon, BlockPos center, int radius, int tries) {
        Level level = dragon.level();
        RandomSource r = dragon.getRandom();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            at.setWithOffset(center, r.nextInt(radius * 2 + 1) - radius, r.nextInt(radius * 2 + 1) - radius, r.nextInt(radius * 2 + 1) - radius);
            BlockState state = level.getBlockState(at);
            if (state.isAir() || isProtected(level, at, state, dragon)) {
                continue;
            }
            BlockState to = turn(form, state, r);
            if (to != null && !to.is(state.getBlock())) {
                level.setBlockAndUpdate(at, to);
                state = to;
            }
            if (!state.isAir()) {
                cover(form, level, at, state, r);
            }
        }
    }

    private static boolean isProtected(Level level, BlockPos pos, BlockState state, EntityDragonBase dragon) {
        return state.hasBlockEntity() || state.getBlock() instanceof IDragonProof || !DragonUtils.canDragonBreak(state, dragon)
                || state.getFluidState().isEmpty() && state.getDestroySpeed(level, pos) < 0.0F;
    }

    private static boolean isPlant(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.CROPS) || s.is(BlockTags.SAPLINGS)
                || s.is(Blocks.GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN) || s.is(Blocks.LARGE_FERN) || s.is(Blocks.VINE);
    }

    private static boolean isStone(BlockState s) {
        return s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.MOSSY_COBBLESTONE) || s.is(Blocks.COBBLED_DEEPSLATE);
    }

    /** Em que o sopro transforma o bloco; null = não muda. */
    @Nullable
    static BlockState turn(Ascension form, BlockState s, RandomSource r) {
        FluidState fluid = s.getFluidState();
        switch (form) {
            case MAGMA -> {
                if (isPlant(s) || s.is(BlockTags.SNOW) || s.is(Blocks.SNOW) || s.is(BlockTags.ICE)) {
                    return Blocks.AIR.defaultBlockState();
                }
                if (isStone(s) || s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL)) {
                    // crosta de basalto com o magma aparecendo nas rachaduras
                    return (r.nextInt(5) < 2 ? Blocks.MAGMA_BLOCK : Blocks.SMOOTH_BASALT).defaultBlockState();
                }
            }
            case PERMAFROST -> {
                if (s.is(BlockTags.FIRE)) {
                    return Blocks.AIR.defaultBlockState();
                }
                if (fluid.is(Fluids.WATER)) {
                    return s.is(Blocks.WATER) ? Blocks.PACKED_ICE.defaultBlockState() : null;
                }
                if (fluid.is(Fluids.LAVA)) {
                    return Blocks.OBSIDIAN.defaultBlockState();
                }
                if (s.is(Blocks.ICE)) {
                    return Blocks.PACKED_ICE.defaultBlockState();
                }
                if (s.is(Blocks.PACKED_ICE)) {
                    return r.nextInt(4) == 0 ? Blocks.BLUE_ICE.defaultBlockState() : null;
                }
                if (s.is(Blocks.GRASS_BLOCK)) {
                    return IafBlockRegistry.FROZEN_GRASS.get().defaultBlockState();
                }
                if (s.is(BlockTags.DIRT)) {
                    return IafBlockRegistry.FROZEN_DIRT.get().defaultBlockState();
                }
                if (s.is(BlockTags.BASE_STONE_OVERWORLD)) {
                    return IafBlockRegistry.FROZEN_STONE.get().defaultBlockState();
                }
                if (s.is(Blocks.COBBLESTONE)) {
                    return IafBlockRegistry.FROZEN_COBBLESTONE.get().defaultBlockState();
                }
                if (s.is(Blocks.GRAVEL)) {
                    return IafBlockRegistry.FROZEN_GRAVEL.get().defaultBlockState();
                }
            }
            case STORM -> {
                if (isPlant(s) || s.is(BlockTags.FIRE)) {
                    return Blocks.AIR.defaultBlockState();
                }
            }
            case DECAY -> {
                if (s.is(BlockTags.LEAVES) || s.is(BlockTags.CROPS) || s.is(Blocks.VINE) || s.is(BlockTags.TALL_FLOWERS) || s.is(Blocks.TALL_GRASS)
                        || s.is(Blocks.LARGE_FERN)) {
                    return Blocks.AIR.defaultBlockState();
                }
                if (isPlant(s)) {
                    return Blocks.DEAD_BUSH.defaultBlockState();
                }
                if (s.is(BlockTags.DIRT) && !s.is(Blocks.COARSE_DIRT) || s.is(Blocks.FARMLAND)) {
                    return (r.nextInt(4) == 0 ? Blocks.SOUL_SOIL : Blocks.COARSE_DIRT).defaultBlockState();
                }
                if (s.is(BlockTags.BASE_STONE_OVERWORLD)) {
                    return (r.nextInt(3) == 0 ? Blocks.TUFF : Blocks.COBBLESTONE).defaultBlockState();
                }
            }
            case ABYSSAL -> {
                if (s.is(BlockTags.FIRE)) {
                    return Blocks.AIR.defaultBlockState();
                }
                if (s.is(Blocks.LAVA)) {
                    return (fluid.isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState();
                }
                if (s.is(Blocks.MAGMA_BLOCK)) {
                    return Blocks.BASALT.defaultBlockState();
                }
            }
            case TORNADO -> {
                // arranca plantas, folhas e neve, e apaga o fogo
                if (isPlant(s) || s.is(BlockTags.LEAVES) || s.is(Blocks.SNOW) || s.is(BlockTags.FIRE)) {
                    return Blocks.AIR.defaultBlockState();
                }
            }
            case VOID -> {
                // apaga o que dá luz: fogo, fogueiras e velas; as plantas somem
                if (isPlant(s) || s.is(BlockTags.FIRE)) {
                    return Blocks.AIR.defaultBlockState();
                }
                if ((s.is(BlockTags.CAMPFIRES) || s.is(BlockTags.CANDLES) || s.is(BlockTags.CANDLE_CAKES))
                        && s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)
                        && s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)) {
                    return s.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, false);
                }
            }
            case PHYREXIAN -> {
                if (isPlant(s)) {
                    return Blocks.AIR.defaultBlockState();
                }
            }
            default -> {
            }
        }
        return null;
    }

    /** O que nasce em cima do bloco atingido. */
    private static void cover(Ascension form, Level level, BlockPos pos, BlockState state, RandomSource r) {
        BlockPos above = pos.above();
        if (!level.getBlockState(above).isAir() || !state.isFaceSturdy(level, pos, Direction.UP)) {
            return;
        }
        BlockState cover = switch (form) {
            case MAGMA -> r.nextInt(3) == 0 ? Blocks.FIRE.defaultBlockState() : null;
            case PERMAFROST -> r.nextInt(9) == 0 && state.canOcclude() ? IafBlockRegistry.DRAGON_ICE_SPIKES.get().defaultBlockState()
                    : r.nextInt(2) == 0 ? Blocks.SNOW.defaultBlockState() : null;
            case ETHER -> r.nextInt(6) == 0 ? PDBlocks.ETHER_CRYSTAL.get().defaultBlockState() : null;
            case PHYREXIAN -> r.nextInt(3) == 0 ? PDBlocks.OIL_SLICK.get().defaultBlockState() : null;
            default -> null;
        };
        if (cover != null && cover.canSurvive(level, above)) {
            level.setBlockAndUpdate(above, cover);
        }
    }

    /** Espalha um resíduo (cristal de Ether, óleo) pelo chão em volta. */
    static void scatter(EntityDragonBase dragon, Vec3 center, double radius, int tries, BlockState residue) {
        Level level = dragon.level();
        RandomSource r = dragon.getRandom();
        for (int i = 0; i < tries; i++) {
            double a = r.nextDouble() * Math.PI * 2.0D;
            double d = Math.sqrt(r.nextDouble()) * radius;
            BlockPos.MutableBlockPos at = BlockPos.containing(center.x + Math.cos(a) * d, center.y + 2.0D, center.z + Math.sin(a) * d).mutable();
            for (int drop = 0; drop < 7 && level.getBlockState(at.below()).isAir(); drop++) {
                at.move(Direction.DOWN);
            }
            if (level.getBlockState(at).isAir() && residue.canSurvive(level, at)) {
                level.setBlockAndUpdate(at, residue);
            }
        }
    }

    /** Uma cratera de borda irregular. Um em cada quatro blocos cai como item. */
    static void crater(EntityDragonBase dragon, Vec3 center, double radius) {
        Level level = dragon.level();
        RandomSource random = dragon.getRandom();
        BlockPos mid = BlockPos.containing(center);
        int r = Mth.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(mid.offset(-r, -r, -r), mid.offset(r, r, r))) {
            if (Math.sqrt(center.distanceToSqr(Vec3.atCenterOf(pos))) > radius - random.nextDouble() * 0.8D) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() || isProtected(level, pos, state, dragon)) {
                continue;
            }
            if (random.nextInt(4) == 0) {
                Block.dropResources(state, level, pos.immutable());
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}
