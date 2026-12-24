package com.glitchcat.poisondragons.world;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * Os ninhos de superfície dos dragões de sculk, água, bactéria, fantasma, vento e End. Todos têm a mesma forma
 * ({@link WorldGenNestRoost}); o que os separa é a {@link Theme}: do que o chão, os pedregulhos e as torres são feitos, a pilha de
 * tesouro e os enfeites pequenos espalhados em volta do dragão.
 */
public class WorldGenElementRoost extends WorldGenNestRoost {
    /** {@code soil} troca terra, grama e areia; {@code loose}, o cascalho; {@code rock}, a pedra; {@code cobble}, o que é erguido. */
    private enum Theme {
        SCULK("sculk", PDEntities.SCULK_DRAGON, PDConfig.SCULK_ROOST, PDBlocks.ECHO_PILE, Blocks.SCULK, Blocks.SCULK, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE,
                Blocks.POLISHED_DEEPSLATE, Blocks.SCULK_CATALYST),
        WATER("water", PDEntities.WATER_DRAGON, PDConfig.WATER_ROOST, PDBlocks.PRISMARINE_PILE, Blocks.SAND, Blocks.PRISMARINE, Blocks.PRISMARINE,
                Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.SEA_LANTERN),
        BACTERIA("bacteria", PDEntities.BACTERIA_DRAGON, PDConfig.BACTERIA_ROOST, PDBlocks.COAL_PILE, Blocks.MYCELIUM, Blocks.NETHER_WART_BLOCK,
                Blocks.PACKED_MUD, Blocks.NETHER_WART_BLOCK, Blocks.MUSHROOM_STEM, Blocks.SHROOMLIGHT),
        GHOST("ghost", PDEntities.GHOST_DRAGON, PDConfig.GHOST_ROOST, PDBlocks.ECTOPLASM_PILE, Blocks.SOUL_SOIL, Blocks.SOUL_SAND, Blocks.TUFF,
                Blocks.BONE_BLOCK, Blocks.BONE_BLOCK, Blocks.SOUL_LANTERN),
        WIND("wind", PDEntities.WIND_DRAGON, PDConfig.WIND_ROOST, PDBlocks.IRON_PILE, Blocks.CALCITE, Blocks.DIORITE, Blocks.CALCITE, Blocks.POLISHED_DIORITE,
                Blocks.CALCITE, Blocks.LIGHTNING_ROD),
        END("end", PDEntities.END_DRAGON, PDConfig.END_ROOST, PDBlocks.PEARL_PILE, Blocks.END_STONE, Blocks.END_STONE_BRICKS, Blocks.END_STONE, Blocks.OBSIDIAN,
                Blocks.OBSIDIAN, Blocks.END_ROD);

        private final Supplier<? extends EntityType<? extends EntityDragonBase>> dragon;
        private final PDConfig.Roost settings;
        private final Supplier<Block> pile;
        private final Block soil, loose, rock, cobble, spire, tip;
        private final ResourceLocation chest;

        Theme(String id, Supplier<? extends EntityType<? extends EntityDragonBase>> dragon, PDConfig.Roost settings, Supplier<Block> pile, Block soil, Block loose,
              Block rock, Block cobble, Block spire, Block tip) {
            this.dragon = dragon;
            this.settings = settings;
            this.pile = pile;
            this.soil = soil;
            this.loose = loose;
            this.rock = rock;
            this.cobble = cobble;
            this.spire = spire;
            this.tip = tip;
            this.chest = PoisonDragons.id("chests/" + id + "_dragon_roost");
        }
    }

    private final Theme theme;

    private WorldGenElementRoost(Theme theme) {
        super(NoneFeatureConfiguration.CODEC, theme.pile.get());
        this.theme = theme;
    }

    public static WorldGenElementRoost sculk() {
        return new WorldGenElementRoost(Theme.SCULK);
    }

    public static WorldGenElementRoost water() {
        return new WorldGenElementRoost(Theme.WATER);
    }

    public static WorldGenElementRoost bacteria() {
        return new WorldGenElementRoost(Theme.BACTERIA);
    }

    public static WorldGenElementRoost ghost() {
        return new WorldGenElementRoost(Theme.GHOST);
    }

    public static WorldGenElementRoost wind() {
        return new WorldGenElementRoost(Theme.WIND);
    }

    public static WorldGenElementRoost end() {
        return new WorldGenElementRoost(Theme.END);
    }

    @Override
    protected PDConfig.Roost settings() {
        return this.theme.settings;
    }

    /** O dragão do End só faz ninho ao lado de uma estrutura abandonada, e é ela que sorteia o lugar. */
    @Override
    protected boolean chosen(WorldGenRegion region, RandomSource random, BlockPos origin) {
        return this.theme == Theme.END ? AbandonedPlaces.nestsHere(region, new ChunkPos(origin), this.theme.settings.chance().get(), 1)
                : super.chosen(region, random, origin);
    }

    @Override
    protected boolean floats() {
        return this.theme == Theme.WATER;
    }

    @Override
    protected EntityType<? extends EntityDragonBase> getDragonType() {
        return this.theme.dragon.get();
    }

    @Override
    protected ResourceLocation getRoostLootTable() {
        return this.theme.chest;
    }

    @Override
    protected BlockState transform(BlockState state) {
        Theme t = this.theme;
        if (state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.CLAY)) {
            return t.soil.defaultBlockState();
        }
        if (state.is(Blocks.GRAVEL)) {
            return t.loose.defaultBlockState();
        }
        if (state.is(Blocks.COBBLESTONE)) {
            return t.cobble.defaultBlockState();
        }
        if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.TERRACOTTA)) {
            return t.rock.defaultBlockState();
        }
        // o mato morre; o que mora na água fica
        if (state.is(BlockTags.LEAVES) || state.getBlock() instanceof BushBlock && state.getFluidState().isEmpty() && !this.belongs(state)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    /** As plantas que são enfeite daqui. */
    private boolean belongs(BlockState state) {
        return this.theme == Theme.BACTERIA && (state.is(Blocks.RED_MUSHROOM) || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.CRIMSON_FUNGUS))
                || state.is(Blocks.SEA_PICKLE);
    }

    @Override
    protected void handleCustomGeneration(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context, BlockPos position, double distance) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        if (distance > 0.22D && random.nextInt(1700) == 0 && this.dry(level, position)) {
            this.generateSpire(level, random, this.getSurfacePosition(level, position), this.theme.spire.defaultBlockState(), this.theme.loose.defaultBlockState(),
                    this.theme.cobble.defaultBlockState(), this.theme.tip.defaultBlockState());
        }
        if (distance > 0.22D && random.nextInt(2000) == 0 && this.dry(level, position)) {
            this.generateSpike(level, random, this.getSurfacePosition(level, position), HORIZONTALS[random.nextInt(4)], this.theme.cobble.defaultBlockState());
        }
        if (distance > 0.02D && distance < 0.6D && random.nextInt(90) == 0) {
            BlockPos at = this.getSurfacePosition(level, position);
            if (at.getY() > level.getMinBuildHeight() + 1 && level.isEmptyBlock(at) && level.getBlockState(at.below()).isSolidRender(level, at.below())) {
                this.trinket(level, random, at);
            }
        }
    }

    /** Um enfeite pequeno no chão, em {@code at}, que está vazio e tem bloco inteiro embaixo. */
    private void trinket(WorldGenLevel level, RandomSource random, BlockPos at) {
        int n = random.nextInt(6);
        Block block = switch (this.theme) {
            case SCULK -> n < 4 ? Blocks.SCULK_SENSOR : Blocks.SCULK_SHRIEKER;
            case WATER -> {
                this.pool(level, at);
                yield null;
            }
            case BACTERIA -> n < 2 ? Blocks.RED_MUSHROOM : n < 4 ? Blocks.BROWN_MUSHROOM : n == 4 ? Blocks.SHROOMLIGHT : Blocks.SLIME_BLOCK;
            case GHOST -> n < 2 ? Blocks.SOUL_LANTERN : n < 4 ? Blocks.BONE_BLOCK : n == 4 ? Blocks.COBWEB : Blocks.SKELETON_SKULL;
            case WIND -> n < 4 ? Blocks.WHITE_WOOL : Blocks.WHITE_CARPET;
            case END -> n < 3 ? Blocks.CHORUS_FLOWER : n == 3 ? Blocks.END_ROD : Blocks.PURPUR_BLOCK;
        };
        if (block == null) {
            return;
        }
        BlockState state = block.defaultBlockState();
        if (block == Blocks.CHORUS_FLOWER) {
            // já crescida: não vira uma floresta de coro no mundo normal
            level.setBlock(at.below(), Blocks.END_STONE.defaultBlockState(), 2);
            state = state.setValue(ChorusFlowerBlock.AGE, 5);
        }
        level.setBlock(at, state, 2);
    }

    /** Uma poça de maré: água no lugar do chão, só onde os quatro lados a seguram. */
    private void pool(WorldGenLevel level, BlockPos at) {
        BlockPos floor = at.below(2);
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, -1, 1))) {
            boolean corner = pos.getX() != at.getX() && pos.getZ() != at.getZ();
            boolean held = level.getBlockState(pos.below()).isSolidRender(level, pos.below());
            for (var side : HORIZONTALS) {
                BlockState next = level.getBlockState(pos.relative(side));
                held &= next.isSolidRender(level, pos.relative(side)) || next.is(Blocks.WATER);
            }
            if (!corner && held && level.isEmptyBlock(pos.above())) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
            }
        }
        if (level.getBlockState(floor.above()).is(Blocks.WATER)) {
            level.setBlock(floor, Blocks.SEA_LANTERN.defaultBlockState(), 2);
            level.setBlock(floor.above(), Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 3), 2);
        }
    }
}
