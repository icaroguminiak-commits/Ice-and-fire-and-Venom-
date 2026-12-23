package com.glitchcat.poisondragons.forge;

import com.github.alexthe666.iceandfire.block.IDragonProof;
import com.glitchcat.poisondragons.entity.ModDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Tijolo das forjas dracônicas ({@code dragonforge_<dragão>_brick}), como o {@code BlockDragonforgeBricks} do Ice
 * and Fire: dureza 40, resistência 500, metal, {@link IDragonProof}; propriedade de blockstate {@code grill}
 * (true = tijolo lateral do núcleo com a forja montada). Clicar abre a forja montada vizinha.
 */
public class BlockElementForgeBrick extends BaseEntityBlock implements IDragonProof, ElementForgeBlock {
    public static final BooleanProperty GRILL = BooleanProperty.create("grill");

    private final ModDragon dragon;

    public BlockElementForgeBrick(ModDragon dragon) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).dynamicShape()
                .strength(40.0F, 500.0F).sound(SoundType.METAL));
        this.registerDefaultState(this.getStateDefinition().any().setValue(GRILL, Boolean.FALSE));
        this.dragon = dragon;
    }

    @Override
    public ModDragon dragon() {
        return this.dragon;
    }

    @Override
    public @NotNull PushReaction getPistonPushReaction(@NotNull BlockState state) {
        return PushReaction.BLOCK;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull InteractionResult use(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player,
                                          @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        TileEntityElementForge forge = connectedAssembledCore(level, pos, this.dragon);
        if (forge == null) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, forge, forge::writeScreenData);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    static TileEntityElementForge connectedAssembledCore(Level level, BlockPos pos, ModDragon dragon) {
        for (Direction facing : Direction.values()) {
            if (level.getBlockEntity(pos.relative(facing)) instanceof TileEntityElementForge forge && forge.dragon() == dragon && forge.assembled()) {
                return forge;
            }
        }
        return null;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GRILL);
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new TileEntityElementForgeBrick(pos, state);
    }
}
