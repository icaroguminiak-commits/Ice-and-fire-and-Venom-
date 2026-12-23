package com.glitchcat.poisondragons.bench;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;

/**
 * Bancada genética: onde a seringa cheia injeta o gene num ovo de dragão. Como a bancada de trabalho do jogo, não guarda
 * nada: ao fechar a tela, os itens voltam para o jogador.
 */
public class BlockGeneBench extends HorizontalDirectionalBlock {
    private static final Component TITLE = Component.translatable("container.poisondragons.gene_bench");
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        // {x0, y0, z0, x1, y1, z1} com a frente para o norte: tampo, gabinete, coluna, braço e estante de frascos
        double[][] boxes = {{0, 10, 0, 16, 13, 16}, {1, 0, 1, 15, 10, 15}, {6, 13, 12.4, 8, 24, 14.8}, {6, 20, 7, 8, 25, 14},
                {11.6, 13, 3.4, 14.8, 17.6, 13}, {3.5, 13, 4.5, 10.5, 16, 11.5}};
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] b : boxes) {
                double[] r = b.clone();
                for (int i = 0; i < (d.get2DDataValue() - Direction.NORTH.get2DDataValue() + 4) % 4; i++) {
                    r = new double[]{16 - r[5], r[1], r[0], 16 - r[2], r[4], r[3]};
                }
                shape = Shapes.join(shape, Block.box(r[0], r[1], r[2], r[3], r[4], r[5]), BooleanOp.OR);
            }
            SHAPES.put(d, shape.optimize());
        }
    }

    public BlockGeneBench() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).ignitedByLava().noOcclusion()
                .lightLevel(s -> 4));
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public boolean isPathfindable(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull PathComputationType type) {
        return false;
    }

    @Override
    public @NotNull InteractionResult use(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player,
                                          @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        if (!level.isClientSide) {
            player.openMenu(state.getMenuProvider(level, pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public MenuProvider getMenuProvider(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) -> new GeneBenchMenu(id, inventory, ContainerLevelAccess.create(level, pos)), TITLE);
    }
}
