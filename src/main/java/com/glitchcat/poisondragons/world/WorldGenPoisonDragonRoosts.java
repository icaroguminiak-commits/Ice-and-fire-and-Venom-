package com.glitchcat.poisondragons.world;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.PoisonBreathEffects;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.NotNull;

/**
 * Poleiro do dragão de veneno (superfície de pântanos, manguezais e selvas): uma clareira contaminada com o dragão,
 * pilhas de pepitas de esmeralda (e algumas de ouro), baús, pedregulhos e arcos, mais torres/espinhos de pedra contaminada e poças de lama.
 */
public class WorldGenPoisonDragonRoosts extends WorldGenNestRoost {
    public static final ResourceLocation ROOST_CHEST = PoisonDragons.id("chests/poison_dragon_roost");

    public WorldGenPoisonDragonRoosts(Codec<NoneFeatureConfiguration> codec) {
        super(codec, PDBlocks.EMERALD_PILE.get());
    }

    @Override
    protected PDConfig.Roost settings() {
        return PDConfig.POISON_ROOST;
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
            this.generateSpire(context.level(), random, this.getSurfacePosition(context.level(), position), PDBlocks.BLIGHTED_STONE.get().defaultBlockState(),
                    PDBlocks.BLIGHTED_GRAVEL.get().defaultBlockState(), PDBlocks.BLIGHTED_COBBLESTONE.get().defaultBlockState(), null);
        }
        if (distance > 0.05D && random.nextInt(1000) == 0) {
            this.generateSpike(context.level(), random, this.getSurfacePosition(context.level(), position), HORIZONTALS[random.nextInt(4)],
                    PDBlocks.BLIGHTED_STONE.get().defaultBlockState());
        }
        if (distance > 0.1D && random.nextInt(700) == 0) {
            this.generateMudPuddle(context.level(), random, this.getSurfacePosition(context.level(), position).below());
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
