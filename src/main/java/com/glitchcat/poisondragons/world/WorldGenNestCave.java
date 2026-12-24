package com.glitchcat.poisondragons.world;

import com.github.alexthe666.iceandfire.datagen.tags.IafBlockTags;
import com.github.alexthe666.iceandfire.world.gen.WorldGenDragonCave;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 * As cavernas do Ice and Fire são maiores que os 3x3 chunks em que o gerador pode escrever e saem cortadas numa parede
 * reta de pedra comum. Aqui a caverna termina um pouco antes do limite, com a parede dela e de contorno irregular.
 */
public abstract class WorldGenNestCave extends WorldGenDragonCave {
    /** O interior da caverna em construção; por thread, porque o mundo é gerado em várias ao mesmo tempo. */
    private final ThreadLocal<Set<BlockPos>> interior = new ThreadLocal<>();

    protected WorldGenNestCave(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    /** A altura da caverna, bem abaixo do chão. Numa dimensão de ilhas flutuantes, onde não há fundo, ela fica pendurada sob a ilha. */
    protected static int nestFloor(WorldGenLevel level, BlockPos origin, RandomSource random) {
        int floor = 40;
        for (int x = 0; x < 20; x++) {
            for (int z = 0; z < 20; z++) {
                floor = Math.min(floor, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + x, origin.getZ() + z));
            }
        }
        floor -= 20 + random.nextInt(30);
        if (floor < level.getMinBuildHeight() + 20 && level.getMinBuildHeight() >= 0 && level.dimensionType().hasSkyLight()) {
            return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + 8, origin.getZ() + 8) - 20;
        }
        return floor;
    }

    @Override
    public void createShell(LevelAccessor level, RandomSource random, Set<BlockPos> positions) {
        positions.removeIf(pos -> room(level, pos) < 0);
        super.createShell(level, random, positions);
    }

    /** {@code positions} é o mesmo conjunto que o Ice and Fire usa depois para espalhar o tesouro. */
    @Override
    public void hollowOut(LevelAccessor level, Set<BlockPos> positions) {
        Set<BlockPos> wall = new HashSet<>();
        for (Iterator<BlockPos> it = positions.iterator(); it.hasNext(); ) {
            BlockPos pos = it.next();
            int room = room(level, pos);
            if (room < wallThickness(pos)) {
                it.remove();
                if (room >= 0) {
                    wall.add(pos);
                }
            }
        }
        this.createShell(level, level.getRandom(), wall);
        this.carve(level, positions);
        this.interior.set(positions);
    }

    /** Esvazia o interior, já sem o que passava do limite. */
    protected void carve(LevelAccessor level, Set<BlockPos> positions) {
        super.hollowOut(level, positions);
    }

    @Override
    public void generateCave(LevelAccessor level, int radius, int amount, BlockPos center, RandomSource random) {
        try {
            super.generateCave(level, radius, amount, center, random);
            Set<BlockPos> inside = this.interior.get();
            if (inside != null) {
                this.scatterTreasure(level, random, inside, center);
            }
        } finally {
            this.interior.remove();
        }
    }

    /**
     * O Ice and Fire só põe tesouro (pilhas e baús) sobre pedra comum ou sobre os blocos dos dragões dele; aqui as
     * paredes dos nossos ninhos também contam.
     */
    public void scatterTreasure(LevelAccessor level, RandomSource random, Set<BlockPos> positions, BlockPos center) {
        for (BlockPos pos : positions) {
            if (pos.getY() >= center.getY() || !level.getBlockState(pos).isAir()) {
                continue;
            }
            BlockState below = level.getBlockState(pos.below());
            boolean ours = below.is(this.PALETTE_BLOCK1.getBlock()) || below.is(this.PALETTE_BLOCK2.getBlock());
            if (ours && !below.is(BlockTags.BASE_STONE_OVERWORLD) && !below.is(IafBlockTags.DRAGON_ENVIRONMENT_BLOCKS)) {
                this.setGoldPile(level, pos, random);
            }
        }
    }

    /** Quantos blocos faltam, na horizontal, até onde o gerador não escreve mais; negativo se já passou. */
    private static int room(LevelAccessor level, BlockPos pos) {
        if (!(level instanceof WorldGenRegion region)) {
            return Integer.MAX_VALUE;
        }
        ChunkPos center = region.getCenter();
        int x = Math.min(pos.getX() - (center.getMinBlockX() - 16), center.getMaxBlockX() + 16 - pos.getX());
        int z = Math.min(pos.getZ() - (center.getMinBlockZ() - 16), center.getMaxBlockZ() + 16 - pos.getZ());
        return Math.min(x, z);
    }

    /** De 2 a 6 blocos, em ondas. */
    private static float wallThickness(BlockPos pos) {
        return 4.0F + Mth.sin(pos.getX() * 0.33F + pos.getY() * 0.21F) + Mth.sin(pos.getZ() * 0.29F - pos.getY() * 0.37F);
    }
}
