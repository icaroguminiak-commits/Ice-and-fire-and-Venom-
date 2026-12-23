package com.glitchcat.poisondragons.forge;

import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.recipe.DragonForgeRecipe;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.registry.PDBlockEntities;
import com.glitchcat.poisondragons.registry.PDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Núcleo das forjas dracônicas, adaptado do {@code TileEntityDragonforge} do Ice and Fire (que só conhece
 * fogo/gelo/raio). Slots: 0 = entrada, 1 = sangue, 2 = saída.
 * <p>
 * Mecânica idêntica à do Ice and Fire: cada sopro que atinge a abertura chama {@link #transferPower} (+1 por tick);
 * enquanto houver sopro recente o progresso também sobe 1 por tick, e sem sopro ele fica parado. Ao chegar ao
 * {@code cook_time} da receita, consome 1 entrada + 1 sangue e produz o resultado. Sem receita, qualquer item vira
 * cinza ({@code iceandfire:ash}), como na forja de raio.
 * <p>
 * Estrutura (igual ao Ice and Fire): 3x3x3 com o núcleo no centro; cantos de cima e de baixo = bloco de osso de dragão;
 * o resto = tijolos do mesmo dragão, com uma (no máximo) das 4 laterais do meio sendo a abertura. Montada, o núcleo vira o
 * bloco ativo ({@code dragonforge_<dragão>_core}, brilha) e os tijolos ao redor mostram a grelha ({@code grill=true});
 * desmontada, vira {@code dragonforge_<dragão>_core_disabled}.
 */
public class TileEntityElementForge extends BaseContainerBlockEntity implements WorldlyContainer {
    private static final int[] SLOTS_TOP = new int[]{0, 1};
    private static final int[] SLOTS_BOTTOM = new int[]{2};
    private static final int[] SLOTS_SIDES = new int[]{0, 1};
    private static final Direction[] HORIZONTALS = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    public static final int DEFAULT_COOK_TIME = 100;

    public int cookTime;
    public int lastDragonFlameTimer = 0;
    private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    private boolean canAddFlameAgain = true;
    private LazyOptional<? extends IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    // cache da receita atual (recalcula quando a entrada ou o sangue mudam)
    private ItemStack cachedInput = ItemStack.EMPTY;
    private ItemStack cachedBlood = ItemStack.EMPTY;
    private Optional<DragonForgeRecipe> cachedRecipe = Optional.empty();
    private boolean recipeCacheValid = false;

    /** Sincroniza o progresso com a tela (0 = cookTime, 1 = tempo total da receita). */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? cookTime : getMaxCookTime();
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                cookTime = value;
            }
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public TileEntityElementForge(BlockPos pos, BlockState state) {
        super(PDBlockEntities.DRAGONFORGE_CORE.get(), pos, state);
    }

    public ModDragon dragon() {
        return ElementForgeBlock.dragonOf(this.getBlockState());
    }

    /** O que o cliente precisa para abrir a tela: onde está o núcleo e de qual dragão ele é. */
    public void writeScreenData(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.worldPosition);
        buf.writeEnum(this.dragon());
    }

    // ------------------------------------------------------------------------------------------------ tick

    public static void tick(Level level, BlockPos pos, BlockState state, TileEntityElementForge forge) {
        if (forge.lastDragonFlameTimer > 0) {
            --forge.lastDragonFlameTimer;
        }
        if (level.isClientSide) {
            return;
        }
        boolean assembled = forge.assembled();
        forge.updateGrills(assembled);
        boolean active = state.getBlock() instanceof BlockElementForgeCore core && core.isActivated();
        if (active != assembled) {
            BlockElementForgeCore.setState(forge.dragon(), assembled, level, pos);
        }
        if (!assembled) {
            return;
        }

        boolean wasBurning = forge.isBurning();
        boolean changed = false;
        // sem sopro recente o progresso não avança (o -1 aqui anula o +1 abaixo), como no Ice and Fire
        if (forge.cookTime > 0 && forge.canSmelt() && forge.lastDragonFlameTimer == 0) {
            --forge.cookTime;
        }
        if (forge.getItem(0).isEmpty()) {
            forge.cookTime = 0;
        }
        if (forge.isBurning()) {
            if (forge.canSmelt()) {
                ++forge.cookTime;
                if (forge.cookTime >= forge.getMaxCookTime()) {
                    forge.cookTime = 0;
                    forge.smeltItem();
                    changed = true;
                }
            } else {
                forge.cookTime = 0;
            }
        }
        if (wasBurning != forge.isBurning()) {
            changed = true;
        }
        if (changed) {
            forge.setChanged();
        }
        forge.canAddFlameAgain = true;
    }

    /** O sopro do dragão atingiu a abertura ligada a este núcleo (chamado por {@link TileEntityElementForgeInput}). */
    public void transferPower(int amount) {
        if (this.level != null && !this.level.isClientSide) {
            if (this.canSmelt()) {
                if (this.canAddFlameAgain) {
                    this.cookTime = Math.min(this.getMaxCookTime() + 1, this.cookTime + amount);
                    this.canAddFlameAgain = false;
                }
            } else {
                this.cookTime = 0;
            }
        }
        this.lastDragonFlameTimer = 40;
    }

    public boolean isBurning() {
        return this.cookTime > 0;
    }

    // ------------------------------------------------------------------------------------------------ receitas

    public Optional<DragonForgeRecipe> getCurrentRecipe() {
        if (this.level == null) {
            return Optional.empty();
        }
        ItemStack input = this.items.get(0);
        ItemStack blood = this.items.get(1);
        if (!this.recipeCacheValid || !ItemStack.isSameItemSameTags(input, this.cachedInput) || !ItemStack.isSameItemSameTags(blood, this.cachedBlood)) {
            this.cachedRecipe = ElementForgeRecipes.find(this.level, this.dragon(), input, blood);
            this.cachedInput = input.copy();
            this.cachedBlood = blood.copy();
            this.recipeCacheValid = true;
        }
        return this.cachedRecipe;
    }

    public int getMaxCookTime() {
        return this.getCurrentRecipe().map(DragonForgeRecipe::getCookTime).orElse(DEFAULT_COOK_TIME);
    }

    private ItemStack getCurrentResult() {
        return this.getCurrentRecipe().map(DragonForgeRecipe::getResultItem).orElseGet(() -> new ItemStack(IafBlockRegistry.ASH.get()));
    }

    public boolean canSmelt() {
        ItemStack cookStack = this.items.get(0);
        if (cookStack.isEmpty()) {
            return false;
        }
        ItemStack result = this.getCurrentResult();
        if (result.isEmpty()) {
            return false;
        }
        ItemStack output = this.items.get(2);
        if (!output.isEmpty() && !ItemStack.isSameItem(output, result)) {
            return false;
        }
        int count = output.getCount() + result.getCount();
        return count <= this.getMaxStackSize() && count <= result.getMaxStackSize()
                && com.glitchcat.poisondragons.alloy.TranscendenceAlloy.allowsSmelting(this.level, this.worldPosition, cookStack);
    }

    public void smeltItem() {
        if (!this.canSmelt()) {
            return;
        }
        ItemStack result = this.getCurrentResult();
        ItemStack output = this.items.get(2);
        if (output.isEmpty()) {
            this.items.set(2, result.copy());
        } else {
            output.grow(result.getCount());
        }
        this.items.get(0).shrink(1);
        this.items.get(1).shrink(1);
        this.recipeCacheValid = false;
    }

    // ------------------------------------------------------------------------------------------------ estrutura

    /** Mesma verificação do {@code TileEntityDragonforge#assembled} do Ice and Fire, com os tijolos do dragão. */
    public boolean assembled() {
        if (this.level == null) {
            return false;
        }
        BlockPos pos = this.worldPosition;
        return this.checkBoneCorners(pos.below()) && this.checkBrickSlots(pos.below()) && this.checkBrickCorners(pos)
                && this.atLeastThreeAreBricks(pos) && this.checkY(pos) && this.checkBoneCorners(pos.above()) && this.checkBrickSlots(pos.above());
    }

    private Block brick() {
        return PDBlocks.forge(this.dragon()).brick().get();
    }

    private boolean is(BlockPos pos, Block block) {
        return this.level.getBlockState(pos).getBlock() == block;
    }

    private boolean checkBoneCorners(BlockPos pos) {
        Block bone = IafBlockRegistry.DRAGON_BONE_BLOCK.get();
        return this.is(pos.north().east(), bone) && this.is(pos.north().west(), bone) && this.is(pos.south().east(), bone) && this.is(pos.south().west(), bone);
    }

    private boolean checkBrickCorners(BlockPos pos) {
        Block brick = this.brick();
        return this.is(pos.north().east(), brick) && this.is(pos.north().west(), brick) && this.is(pos.south().east(), brick) && this.is(pos.south().west(), brick);
    }

    private boolean checkBrickSlots(BlockPos pos) {
        Block brick = this.brick();
        return this.is(pos.north(), brick) && this.is(pos.east(), brick) && this.is(pos.west(), brick) && this.is(pos.south(), brick);
    }

    private boolean checkY(BlockPos pos) {
        return this.is(pos.above(), this.brick()) && this.is(pos.below(), this.brick());
    }

    private boolean atLeastThreeAreBricks(BlockPos pos) {
        int count = 0;
        for (Direction facing : HORIZONTALS) {
            if (this.is(pos.relative(facing), this.brick())) {
                ++count;
            }
        }
        return count > 2;
    }

    /** Mostra/esconde a grelha dos tijolos laterais, como o Ice and Fire. */
    private void updateGrills(boolean grill) {
        for (Direction facing : HORIZONTALS) {
            BlockPos grillPos = this.worldPosition.relative(facing);
            BlockState current = this.level.getBlockState(grillPos);
            if (current.getBlock() instanceof BlockElementForgeBrick && current.getValue(BlockElementForgeBrick.GRILL) != grill) {
                this.level.setBlockAndUpdate(grillPos, current.setValue(BlockElementForgeBrick.GRILL, grill));
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ inventário

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public @NotNull ItemStack getItem(int index) {
        return this.items.get(index);
    }

    @Override
    public @NotNull ItemStack removeItem(int index, int count) {
        this.recipeCacheValid = false;
        return ContainerHelper.removeItem(this.items, index, count);
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int index) {
        this.recipeCacheValid = false;
        return ContainerHelper.takeItem(this.items, index);
    }

    @Override
    public void setItem(int index, @NotNull ItemStack stack) {
        ItemStack previous = this.items.get(index);
        boolean same = !stack.isEmpty() && ItemStack.isSameItemSameTags(stack, previous);
        this.items.set(index, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.recipeCacheValid = false;
        if (index == 0 && !same || this.cookTime > this.getMaxCookTime()) {
            this.cookTime = 0;
            this.setChanged();
        }
    }

    @Override
    public boolean canPlaceItem(int index, @NotNull ItemStack stack) {
        return switch (index) {
            case 0 -> true;
            case 1 -> this.level != null && ElementForgeRecipes.isValidBlood(this.level, this.dragon(), stack);
            default -> false;
        };
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
        if (side == Direction.DOWN) {
            return SLOTS_BOTTOM;
        }
        return side == Direction.UP ? SLOTS_TOP : SLOTS_SIDES;
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, @NotNull ItemStack stack, @Nullable Direction direction) {
        return this.canPlaceItem(index, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int index, @NotNull ItemStack stack, @NotNull Direction direction) {
        if (direction == Direction.DOWN && index == 1) {
            return stack.is(Items.WATER_BUCKET) || stack.is(Items.BUCKET);
        }
        return true;
    }

    @Override
    public void clearContent() {
        this.items.clear();
        this.recipeCacheValid = false;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items);
        this.cookTime = tag.getInt("CookTime");
        this.recipeCacheValid = false;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("CookTime", this.cookTime);
        ContainerHelper.saveAllItems(tag, this.items);
    }

    // ------------------------------------------------------------------------------------------------ capabilities

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction facing) {
        if (!this.remove && facing != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            if (facing == Direction.UP) {
                return this.handlers[0].cast();
            }
            return facing == Direction.DOWN ? this.handlers[1].cast() : this.handlers[2].cast();
        }
        return super.getCapability(capability, facing);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<?> handler : this.handlers) {
            handler.invalidate();
        }
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        this.handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    }

    // ------------------------------------------------------------------------------------------------ menu

    @Override
    protected @NotNull Component getDefaultName() {
        return Component.translatable("container.poisondragons.dragonforge_" + this.dragon().id);
    }

    @Override
    protected @NotNull AbstractContainerMenu createMenu(int id, @NotNull Inventory inventory) {
        return new ContainerElementForge(id, inventory, this, this.data, this.worldPosition, this.dragon());
    }
}
