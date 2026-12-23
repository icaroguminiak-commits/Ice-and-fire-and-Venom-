package com.glitchcat.poisondragons.block;

import com.glitchcat.poisondragons.registry.PDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirtPathBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.jetbrains.annotations.NotNull;

/**
 * Caminho de terra contaminado ({@code blighted_dirt_path}), equivalente ao {@code BlockCharedPath} do Ice and Fire
 * (tipo 2, "crackled_dirt_path"): mesmas propriedades e a mesma propriedade de blockstate {@code revert}.
 * <ul>
 *     <li>{@code revert=true}: num tick aleatório (1 em 3) volta a ser o caminho de terra do vanilla;</li>
 *     <li>bloco sólido em cima: vira {@code blighted_dirt} (como o caminho vanilla vira terra).</li>
 * </ul>
 * Diferença intencional: o Ice and Fire chama o {@code DirtPathBlock#tick} do vanilla, que transforma o caminho em
 * terra comum a cada tick; aqui o "esmagado" vira terra contaminada.
 */
public class BlockBlightedPath extends DirtPathBlock {
    public static final BooleanProperty REVERTS = BooleanProperty.create("revert");

    public BlockBlightedPath() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).pushReaction(PushReaction.DESTROY).sound(SoundType.GRAVEL)
                .strength(0.6F).friction(0.6F).randomTicks().requiresCorrectToolForDrops());
        this.registerDefaultState(this.stateDefinition.any().setValue(REVERTS, Boolean.FALSE));
    }

    private static BlockState smushedState() {
        return PDBlocks.BLIGHTED_DIRT.get().defaultBlockState();
    }

    @Override
    public @NotNull BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        return !state.canSurvive(context.getLevel(), context.getClickedPos()) ? Block.pushEntitiesUp(state, smushedState(), context.getLevel(), context.getClickedPos()) : state;
    }

    /** Agendado pelo {@code updateShape} do vanilla quando o bloco de cima fica sólido. */
    @Override
    public void tick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            level.setBlockAndUpdate(pos, Block.pushEntitiesUp(state, smushedState(), level, pos));
        }
    }

    @Override
    public void randomTick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (!level.isAreaLoaded(pos, 3)) {
            return;
        }
        if (!state.canSurvive(level, pos)) {
            level.setBlockAndUpdate(pos, Block.pushEntitiesUp(state, smushedState(), level, pos));
        } else if (state.getValue(REVERTS) && random.nextInt(3) == 0) {
            level.setBlockAndUpdate(pos, Blocks.DIRT_PATH.defaultBlockState());
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(REVERTS);
    }
}
