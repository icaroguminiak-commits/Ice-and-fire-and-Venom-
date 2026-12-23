package com.glitchcat.poisondragons.forge;

import com.github.alexthe666.iceandfire.block.IDragonProof;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.registry.PDBlockEntities;
import com.glitchcat.poisondragons.registry.PDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Núcleo das forjas dracônicas, como o {@code BlockDragonforgeCore} do Ice and Fire. Dois blocos:
 * {@code dragonforge_<dragão>_core} (ativo, luz 15: forja montada) e {@code dragonforge_<dragão>_core_disabled}
 * (desmontada, sem item próprio). Sem propriedades de blockstate. O block entity é preservado na troca entre os dois
 * (o inventário não cai).
 * <p>
 * Diferença intencional: o Ice and Fire troca para "disabled" quando a forja é MONTADA (lógica invertida); aqui o
 * núcleo fica aceso quando montado.
 */
public class BlockElementForgeCore extends BaseEntityBlock implements IDragonProof, ElementForgeBlock {
    private final ModDragon dragon;
    private final boolean activated;

    public BlockElementForgeCore(ModDragon dragon, boolean activated) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).dynamicShape().strength(40.0F, 500.0F).sound(SoundType.METAL)
                .lightLevel(state -> activated ? 15 : 0));
        this.dragon = dragon;
        this.activated = activated;
    }

    @Override
    public ModDragon dragon() {
        return this.dragon;
    }

    public boolean isActivated() {
        return this.activated;
    }

    /** Troca o núcleo entre ativo e desativado mantendo o block entity (ver {@link #onRemove}). */
    public static void setState(ModDragon dragon, boolean active, Level level, BlockPos pos) {
        PDBlocks.Forge blocks = PDBlocks.forge(dragon);
        BlockState target = (active ? blocks.core() : blocks.coreDisabled()).get().defaultBlockState();
        if (level.getBlockState(pos) != target) {
            level.setBlock(pos, target, 3);
        }
    }

    @Override
    public @NotNull PushReaction getPistonPushReaction(@NotNull BlockState state) {
        return PushReaction.BLOCK;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull InteractionResult use(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player,
                                          @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof TileEntityElementForge forge) {
            NetworkHooks.openScreen(serverPlayer, forge, forge::writeScreenData);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Escolher o bloco (botão do meio) dá o item do núcleo, que só existe para o bloco desativado. */
    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return new ItemStack(PDBlocks.forge(this.dragon).coreDisabled().get());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean isMoving) {
        if (newState.getBlock() instanceof BlockElementForgeCore core && core.dragon == this.dragon) {
            return; // só trocou entre ativo/desativado: mantém o block entity e o inventário
        }
        if (level.getBlockEntity(pos) instanceof TileEntityElementForge forge) {
            Containers.dropContents(level, pos, forge);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(@NotNull BlockState state) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(@NotNull BlockState state, Level level, @NotNull BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new TileEntityElementForge(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return createTickerHelper(type, PDBlockEntities.DRAGONFORGE_CORE.get(), TileEntityElementForge::tick);
    }
}
