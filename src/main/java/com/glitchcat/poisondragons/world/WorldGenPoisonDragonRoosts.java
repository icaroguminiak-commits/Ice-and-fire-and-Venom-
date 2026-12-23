package com.glitchcat.poisondragons.world;

import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.HomePosition;
import com.github.alexthe666.iceandfire.world.gen.WorldGenDragonRoosts;
import com.github.alexthe666.iceandfire.world.gen.WorldGenRoostArch;
import com.github.alexthe666.iceandfire.world.gen.WorldGenRoostBoulder;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityPoisonDragon;
import com.glitchcat.poisondragons.entity.PoisonBreathEffects;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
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

/**
 * Poleiro do dragão de veneno (superfície de pântanos, manguezais e selvas): uma clareira contaminada com o dragão,
 * pilhas de pepitas de esmeralda (e algumas de ouro), baús, pedregulhos e arcos, mais torres/espinhos de pedra contaminada e poças de lama.
 * <p>
 * Os passos da geração do Ice and Fire são privados em {@link WorldGenDragonRoosts}; por isso {@link #place} os refaz
 * aqui (mesma forma e proporções), trocando a chance do {@code IafConfig} pela do {@code PDConfig}.
 */
public class WorldGenPoisonDragonRoosts extends WorldGenDragonRoosts {
    public static final ResourceLocation ROOST_CHEST = PoisonDragons.id("chests/poison_dragon_roost");

    public WorldGenPoisonDragonRoosts(Codec<NoneFeatureConfiguration> codec) {
        super(codec, PDBlocks.EMERALD_PILE.get());
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!PoisonNestGen.canGenerate(PDConfig.GENERATE_ROOSTS, PDConfig.ROOST_CHANCE, context.level(), context.random(),
                context.origin(), this, true)) {
            return false;
        }
        boolean isMale = context.random().nextBoolean();
        int radius = 12 + context.random().nextInt(8);
        this.spawnDragon(context, radius, isMale);
        this.generateSurface(context, radius);
        this.generateShell(context, radius);
        this.hollowOut(context, radius - 2);
        this.generateDecoration(context, radius + 13, isMale);
        return true;
    }

    @Override
    protected EntityType<? extends EntityDragonBase> getDragonType() {
        return PDEntities.POISON_DRAGON.get();
    }

    @Override
    protected ResourceLocation getRoostLootTable() {
        return ROOST_CHEST;
    }

    /** Contamina o terreno (permanente) e mata a vegetação, como o sopro. Lama e musgo ficam: são o berço dos ovos. */
    @Override
    protected BlockState transform(BlockState state) {
        Block target = PoisonBreathEffects.blightTarget(state);
        return target == null ? state : target.defaultBlockState();
    }

    @Override
    protected void handleCustomGeneration(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context, BlockPos position, double distance) {
        RandomSource random = context.random();
        if (distance > 0.05D && random.nextInt(800) == 0) {
            this.generateSpire(context.level(), random, this.getSurfacePosition(context.level(), position));
        }
        if (distance > 0.05D && random.nextInt(1000) == 0) {
            this.generateSpike(context.level(), random, this.getSurfacePosition(context.level(), position), HORIZONTALS[random.nextInt(4)]);
        }
        if (distance > 0.1D && random.nextInt(700) == 0) {
            this.generateMudPuddle(context.level(), random, this.getSurfacePosition(context.level(), position).below());
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Passos do Ice and Fire (privados na classe base)
    // ------------------------------------------------------------------------------------------------------------

    private void spawnDragon(FeaturePlaceContext<NoneFeatureConfiguration> context, int ageOffset, boolean isMale) {
        EntityPoisonDragon dragon = PDEntities.POISON_DRAGON.get().create(context.level().getLevel());
        if (dragon == null) {
            return;
        }
        BlockPos origin = context.origin();
        dragon.setGender(isMale);
        dragon.growDragon(40 + ageOffset);
        dragon.setAgingDisabled(true);
        dragon.setHealth(dragon.getMaxHealth());
        dragon.setVariant(context.random().nextInt(4));
        dragon.absMoveTo(origin.getX() + 0.5D, context.level().getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, origin).getY() + 1.5D,
                origin.getZ() + 0.5D, context.random().nextFloat() * 360.0F, 0.0F);
        dragon.homePos = new HomePosition(origin, context.level().getLevel());
        dragon.hasHomePosition = true;
        dragon.setHunger(50);
        context.level().addFreshEntity(dragon);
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
            if (distance > 0.5D && random.nextInt(1000) == 0) {
                new WorldGenRoostBoulder(this.transform(Blocks.COBBLESTONE).getBlock(), random.nextInt(3), true)
                        .generate(level, random, this.getSurfacePosition(level, position));
            }
            if (distance < 0.3D && random.nextInt(isMale ? 200 : 300) == 0) {
                this.generateTreasurePile(level, random, position);
            }
            if (distance < 0.3D && random.nextInt(isMale ? 500 : 700) == 0) {
                this.placeChest(level, random, level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, position));
            }
            if (random.nextInt(5000) == 0) {
                new WorldGenRoostArch(this.transform(Blocks.COBBLESTONE).getBlock()).generate(level, random, this.getSurfacePosition(level, position));
            }
        }
    }

    private void placeChest(WorldGenLevel level, RandomSource random, BlockPos pos) {
        BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, HORIZONTALS[random.nextInt(4)]);
        if (level.setBlock(pos, chest, 2) && level.getBlockEntity(pos) instanceof ChestBlockEntity chestEntity) {
            chestEntity.setLootTable(this.getRoostLootTable(), random.nextLong());
        }
    }

    private void generateTreasurePile(WorldGenLevel level, RandomSource random, BlockPos origin) {
        // três de cada quatro pilhas são de esmeralda; as outras, de ouro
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

    // ------------------------------------------------------------------------------------------------------------
    // Decoração própria do veneno (as torres/espinhos do raio usam blocos crackled fixos)
    // ------------------------------------------------------------------------------------------------------------

    /** Torre fina de pedra contaminada, com cascalho na base e calombos de pedregulho. */
    private void generateSpire(WorldGenLevel level, RandomSource random, BlockPos position) {
        BlockState stone = PDBlocks.BLIGHTED_STONE.get().defaultBlockState();
        BlockState gravel = PDBlocks.BLIGHTED_GRAVEL.get().defaultBlockState();
        BlockState cobble = PDBlocks.BLIGHTED_COBBLESTONE.get().defaultBlockState();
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
    }

    /** Espinho inclinado de pedra contaminada saindo do chão. */
    private void generateSpike(WorldGenLevel level, RandomSource random, BlockPos position, Direction direction) {
        BlockState stone = PDBlocks.BLIGHTED_STONE.get().defaultBlockState();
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

    /** Poça de lama no chão do poleiro: onde a mãe deixa os ovos chocando. */
    private void generateMudPuddle(WorldGenLevel level, RandomSource random, BlockPos center) {
        int radius = 1 + random.nextInt(2);
        BlockState mud = Blocks.MUD.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            if (pos.distSqr(center) <= radius * radius + 1 && !level.isEmptyBlock(pos) && level.getBlockState(pos).getFluidState().isEmpty()
                    && !(level.getBlockState(pos).getBlock() instanceof BaseEntityBlock)) {
                level.setBlock(pos, mud, 2);
            }
        }
    }
}
