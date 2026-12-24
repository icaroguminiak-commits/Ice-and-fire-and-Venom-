package com.glitchcat.poisondragons.world;

import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.HomePosition;
import com.github.alexthe666.iceandfire.world.IafWorldRegistry;
import com.github.alexthe666.iceandfire.world.gen.WorldGenDragonRoosts;
import com.github.alexthe666.iceandfire.world.gen.WorldGenRoostArch;
import com.github.alexthe666.iceandfire.world.gen.WorldGenRoostBoulder;
import com.glitchcat.poisondragons.PDConfig;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * Ninho de superfície dos dragões do mod: uma clareira com um dragão de estágio 3, pilhas de tesouro, baús, pedregulhos e arcos,
 * como os poleiros do Ice and Fire, e a decoração de cada elemento.
 * <p>
 * Os passos da geração do Ice and Fire são privados em {@link WorldGenDragonRoosts}; por isso {@link #place} os refaz aqui (mesma
 * forma e proporções), trocando a chance do {@code IafConfig} pela do {@code PDConfig}. O que muda: o ninho fica no meio do chunk,
 * para caber inteiro nos 3x3 chunks em que o gerador escreve; assenta na altura do terreno em volta, com uma base que desce até o
 * chão em vez de uma laje no ar (num pico ou no mar, vira um patamar ou uma ilhota); e não nasce em cima de vilas e outras
 * estruturas.
 */
public abstract class WorldGenNestRoost extends WorldGenDragonRoosts {
    private static final int DEEPEST = 48;

    protected WorldGenNestRoost(Codec<NoneFeatureConfiguration> codec, Block treasureBlock) {
        super(codec, treasureBlock);
    }

    /** Se e com que frequência ele nasce. */
    protected abstract PDConfig.Roost settings();

    /** O sorteio deste chunk; os que não dependem só da sorte o trocam. */
    protected boolean chosen(WorldGenRegion region, RandomSource random, BlockPos origin) {
        return random.nextInt(this.settings().chance().get()) == 0;
    }

    /** Se aceita nascer na água, como uma ilhota. */
    protected boolean floats() {
        return false;
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        // com /place o ninho nasce onde foi pedido
        if (level instanceof WorldGenRegion region && (!this.settings().enabled().get() || !this.chosen(region, random, context.origin())
                || !IafWorldRegistry.isFarEnoughFromSpawn(level, context.origin()))) {
            return false;
        }
        int radius = 12 + random.nextInt(8);
        BlockPos center = this.settle(level, new ChunkPos(context.origin()), radius);
        if (center == null || level instanceof WorldGenRegion region && (!AbandonedPlaces.isClear(region, new ChunkPos(center), center.getY() - 16)
                || !PoisonNestGen.isAlone(level, center, this))) {
            return false;
        }
        FeaturePlaceContext<NoneFeatureConfiguration> here = new FeaturePlaceContext<>(context.topFeature(), level, context.chunkGenerator(), random, center,
                context.config());
        boolean isMale = random.nextBoolean();
        this.generateBase(here, radius);
        this.generateSurface(here, radius);
        this.generateShell(here, radius);
        this.hollowOut(here, radius - 2);
        this.generateDecoration(here, radius + 13, isMale);
        this.spawnDragon(here, radius, isMale);
        return true;
    }

    /** O meio do chunk, na altura mediana do terreno em volta; null no vazio entre ilhas, ou na água se ele não flutua. */
    @Nullable
    private BlockPos settle(WorldGenLevel level, ChunkPos chunk, int radius) {
        int x = chunk.getMiddleBlockX(), z = chunk.getMiddleBlockZ(), step = Math.max(3, radius / 4), wet = 0, empty = 0, n = 0;
        int[] heights = new int[25];
        for (int i = -2; i <= 2; i++) {
            for (int k = -2; k <= 2; k++) {
                BlockPos top = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, new BlockPos(x + i * step, 0, z + k * step));
                if (top.getY() <= level.getMinBuildHeight() + 1) {
                    empty++;
                    continue;
                }
                wet += level.getFluidState(top.below()).isEmpty() ? 0 : 1;
                heights[n++] = top.getY();
            }
        }
        if (empty > 8 || wet > 6 && !this.floats() && level instanceof WorldGenRegion) {
            return null;
        }
        Arrays.sort(heights, 0, n);
        return new BlockPos(x, heights[n / 2], z);
    }

    /** Apoia o ninho no terreno, num cone que afina para baixo, e abre o céu por cima dele quando o morro em volta é mais alto. */
    private void generateBase(FeaturePlaceContext<NoneFeatureConfiguration> context, int radius) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        double reach = Math.sqrt(this.getCircularArea(radius, radius / 5));
        int r = (int) Math.ceil(reach);
        BlockState rock = this.transform(Blocks.STONE), cobble = this.transform(Blocks.COBBLESTONE);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > reach) {
                    continue;
                }
                for (int k = 0; k < DEEPEST && (k < 3 || d <= reach - k * 0.28 + context.random().nextInt(2)); k++) {
                    pos.set(origin.getX() + x, origin.getY() - k, origin.getZ() + z);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || !state.getFluidState().isEmpty() || state.canBeReplaced()) {
                        level.setBlock(pos, context.random().nextInt(5) == 0 ? cobble : rock, 2);
                    } else if (k > 2) {
                        break;
                    }
                }
                int sky = 3 + (int) Math.min(14, (reach - d) * 1.3);
                for (int k = 1; k <= sky; k++) {
                    pos.set(origin.getX() + x, origin.getY() + k, origin.getZ() + z);
                    if (!level.isEmptyBlock(pos)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private void spawnDragon(FeaturePlaceContext<NoneFeatureConfiguration> context, int ageOffset, boolean isMale) {
        EntityDragonBase dragon = this.getDragonType().create(context.level().getLevel());
        if (dragon == null) {
            return;
        }
        BlockPos origin = context.origin();
        dragon.setGender(isMale);
        dragon.growDragon(40 + ageOffset);
        dragon.setAgingDisabled(true);
        dragon.setHealth(dragon.getMaxHealth());
        dragon.setVariant(context.random().nextInt(4));
        dragon.absMoveTo(origin.getX() + 0.5D, origin.getY() + 1.5D, origin.getZ() + 0.5D, context.random().nextFloat() * 360.0F, 0.0F);
        dragon.homePos = new HomePosition(origin, context.level().getLevel());
        dragon.hasHomePosition = true;
        dragon.setHunger(50);
        context.level().addFreshEntity(dragon);
    }

    /** Nada de pedregulho boiando em volta da ilhota, nem no vazio em volta de uma ilha do céu. */
    protected boolean dry(WorldGenLevel level, BlockPos position) {
        BlockPos top = this.getSurfacePosition(level, position);
        return top.getY() > level.getMinBuildHeight() + 1 && level.getFluidState(top.below()).isEmpty();
    }

    private void generateSurface(FeaturePlaceContext<NoneFeatureConfiguration> context, int radius) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int height = 2;
        double circularArea = this.getCircularArea(radius, height);
        for (BlockPos position : BlockPos.betweenClosed(origin.offset(-radius, height, -radius), origin.offset(radius, 0, radius))) {
            int heightDifference = position.getY() - origin.getY();
            if (position.distSqr(origin) <= circularArea && heightDifference < 2 + context.random().nextInt(height)
                    && !level.isEmptyBlock(position.below())) {
                Block block = level.isEmptyBlock(position.above()) ? Blocks.GRASS_BLOCK : Blocks.DIRT;
                level.setBlock(position, this.transform(block), 2);
            }
        }
    }

    private void generateShell(FeaturePlaceContext<NoneFeatureConfiguration> context, int radius) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int height = radius / 5;
        double circularArea = this.getCircularArea(radius, height);
        for (BlockPos position : BlockPos.betweenClosed(origin.offset(-radius, -height, -radius), origin.offset(radius, 1, radius))) {
            double dist = position.distSqr(origin);
            if (dist < circularArea) {
                level.setBlock(position, this.transform(context.random().nextBoolean() ? Blocks.GRAVEL : Blocks.DIRT), 2);
            } else if (dist == circularArea) {
                level.setBlock(position, this.transform(Blocks.COBBLESTONE), 2);
            }
        }
    }

    private void hollowOut(FeaturePlaceContext<NoneFeatureConfiguration> context, int radius) {
        int height = 2;
        double circularArea = this.getCircularArea(radius, height);
        BlockPos up = context.origin().above(height - 1);
        for (BlockPos position : BlockPos.betweenClosed(up.offset(-radius, 0, -radius), up.offset(radius, height, radius))) {
            if (position.distSqr(context.origin()) <= circularArea) {
                context.level().setBlock(position, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    private void generateDecoration(FeaturePlaceContext<NoneFeatureConfiguration> context, int radius, boolean isMale) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        int height = radius / 5;
        double circularArea = this.getCircularArea(radius, height);
        for (BlockPos mutable : BlockPos.betweenClosed(origin.offset(-radius, -height, -radius), origin.offset(radius, height, radius))) {
            BlockPos position = mutable.immutable();
            if (position.distSqr(origin) > circularArea) {
                continue;
            }
            double distance = position.distSqr(origin) / circularArea;
            if (!level.isEmptyBlock(origin) && random.nextDouble() > distance * 0.5D) {
                BlockState state = level.getBlockState(position);
                if (!(state.getBlock() instanceof BaseEntityBlock) && state.getDestroySpeed(level, position) >= 0.0F) {
                    BlockState transformed = this.transform(state);
                    if (transformed != state) {
                        level.setBlock(position, transformed, 2);
                    }
                }
            }
            this.handleCustomGeneration(context, position, distance);
            if (distance > 0.5D && random.nextInt(1000) == 0 && this.dry(level, position)) {
                new WorldGenRoostBoulder(this.transform(Blocks.COBBLESTONE).getBlock(), random.nextInt(3), true)
                        .generate(level, random, this.getSurfacePosition(level, position));
            }
            if (distance < 0.3D && random.nextInt(isMale ? 200 : 300) == 0) {
                this.generateTreasurePile(level, random, position);
            }
            if (distance < 0.3D && random.nextInt(isMale ? 500 : 700) == 0) {
                this.placeChest(level, random, level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, position));
            }
            if (random.nextInt(5000) == 0 && this.dry(level, position)) {
                new WorldGenRoostArch(this.transform(Blocks.COBBLESTONE).getBlock()).generate(level, random, this.getSurfacePosition(level, position));
            }
        }
    }

    protected void placeChest(WorldGenLevel level, RandomSource random, BlockPos pos) {
        BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, HORIZONTALS[random.nextInt(4)]);
        if (level.setBlock(pos, chest, 2) && level.getBlockEntity(pos) instanceof ChestBlockEntity chestEntity) {
            chestEntity.setLootTable(this.getRoostLootTable(), random.nextLong());
        }
    }

    private void generateTreasurePile(WorldGenLevel level, RandomSource random, BlockPos origin) {
        // três de cada quatro pilhas são do tesouro do dragão; as outras, de ouro
        Block pile = random.nextInt(4) == 0 ? IafBlockRegistry.GOLD_PILE.get() : this.treasureBlock;
        int layers = random.nextInt(3);
        for (int i = 0; i < layers; ++i) {
            int radius = layers - i;
            double circularArea = this.getCircularArea(radius);
            for (BlockPos mutable : BlockPos.betweenClosed(origin.offset(-radius, i, -radius), origin.offset(radius, i, radius))) {
                if (mutable.distSqr(origin) > circularArea) {
                    continue;
                }
                BlockPos position = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, mutable);
                BlockState state = level.getBlockState(position);
                boolean placed = false;
                if (state.isAir()) {
                    level.setBlock(position, pile.defaultBlockState().setValue(BlockGoldPile.LAYERS, 1 + random.nextInt(7)), 2);
                    placed = true;
                } else if (state.getBlock() instanceof SnowLayerBlock) {
                    level.setBlock(position.below(), pile.defaultBlockState().setValue(BlockGoldPile.LAYERS, state.getValue(SnowLayerBlock.LAYERS)), 2);
                    placed = true;
                }
                if (placed && level.getBlockState(position.below()).getBlock() instanceof BlockGoldPile) {
                    level.setBlock(position.below(), pile.defaultBlockState().setValue(BlockGoldPile.LAYERS, 8), 2);
                }
            }
        }
    }

    /** Torre fina, mais larga na base e com calombos; {@code tip} é o bloco da ponta, ou null. */
    protected void generateSpire(WorldGenLevel level, RandomSource random, BlockPos position, BlockState stone, BlockState gravel, BlockState cobble,
                                 @Nullable BlockState tip) {
        int height = 5 + random.nextInt(5);
        Direction bump = Direction.NORTH;
        for (int i = 0; i < height; ++i) {
            BlockPos pos = position.above(i);
            level.setBlock(pos, stone, 2);
            if (random.nextBoolean()) {
                bump = bump.getClockWise();
            }
            int offset = 1;
            if (i < 4) {
                for (Direction side : HORIZONTALS) {
                    level.setBlock(pos.relative(side), gravel, 2);
                }
                offset = 2;
            }
            if (i < height - 2) {
                level.setBlock(pos.relative(bump, offset), cobble, 2);
            }
        }
        if (tip != null) {
            level.setBlock(position.above(height), tip, 2);
        }
    }

    /** Espinho inclinado saindo do chão. */
    protected void generateSpike(WorldGenLevel level, RandomSource random, BlockPos position, Direction direction, BlockState stone) {
        int radius = 5;
        for (int i = 0; i < 5; ++i) {
            int j = Math.max(0, radius - (int) (i * 1.75F));
            int l = radius - i;
            int k = Math.max(0, radius - (int) (i * 1.5F));
            float f = (j + l) * 0.333F + 0.5F;
            BlockPos up = position.above().relative(direction, i);
            int xOrZero = direction.getAxis() == Direction.Axis.Z ? j : 0;
            int zOrZero = direction.getAxis() == Direction.Axis.Z ? 0 : k;
            for (BlockPos pos : BlockPos.betweenClosed(up.offset(-xOrZero, -l, -zOrZero), up.offset(xOrZero, l, zOrZero))) {
                if (pos.distSqr(position) <= f * f) {
                    int above = Math.max(pos.getY() - up.getY(), 0);
                    if (i > 0 || random.nextFloat() < above * 0.3F) {
                        level.setBlock(pos, stone, 2);
                    }
                }
            }
        }
    }
}
