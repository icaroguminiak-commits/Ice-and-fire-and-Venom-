package com.glitchcat.poisondragons.forge;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.props.EntityDataProvider;
import com.glitchcat.poisondragons.api.IElementForgeInput;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.registry.PDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Abertura das forjas dracônicas, adaptada do {@code TileEntityDragonforgeInput} do Ice and Fire.
 * <ul>
 *     <li>Atrai os dragões do mesmo elemento, domados ou acorrentados, num raio de 50 blocos que conseguem ver a
 *     abertura: define o {@code burningTarget} público do dragão (tratado em {@code EntityElementalDragon}).</li>
 *     <li>{@link #onHitWithBreath()}: o sopro atingiu a abertura, transfere energia ao núcleo e acende a abertura
 *     ({@code active=true}) por 1 s.</li>
 * </ul>
 */
public class TileEntityElementForgeInput extends BlockEntity implements IElementForgeInput {
    public static final int LURE_DISTANCE = 50;
    /** Ticks que a abertura fica "acesa" depois do último sopro. */
    private static final int ACTIVE_TICKS = 20;
    private static final Direction[] HORIZONTALS = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private int ticksSinceDragonFire;
    @Nullable
    private TileEntityElementForge core;

    public TileEntityElementForgeInput(BlockPos pos, BlockState state) {
        super(PDBlockEntities.DRAGONFORGE_INPUT.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TileEntityElementForgeInput input) {
        if (input.core == null || input.core.isRemoved()) {
            input.core = input.findCore();
        }
        if (input.ticksSinceDragonFire > 0) {
            --input.ticksSinceDragonFire;
        }
        if ((input.ticksSinceDragonFire == 0 || input.core == null) && state.getBlock() instanceof BlockElementForgeInput
                && state.getValue(BlockElementForgeInput.ACTIVE)) {
            level.setBlockAndUpdate(pos, state.setValue(BlockElementForgeInput.ACTIVE, false));
        }
        // o Ice and Fire procura dragões a cada tick; a cada 10 ticks basta (o alvo fica gravado no dragão)
        if ((level.getGameTime() + pos.asLong()) % 10L == 0L && input.isAssembled()) {
            input.lureDragons();
        }
    }

    @Override
    public ModDragon dragon() {
        return ElementForgeBlock.dragonOf(this.getBlockState());
    }

    @Override
    public void onHitWithBreath() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        if (this.core == null || this.core.isRemoved()) {
            this.core = this.findCore();
        }
        if (this.core != null) {
            this.core.transferPower(1);
        }
        this.ticksSinceDragonFire = ACTIVE_TICKS;
        BlockState state = this.getBlockState();
        if (state.getBlock() instanceof BlockElementForgeInput && !state.getValue(BlockElementForgeInput.ACTIVE)) {
            this.level.setBlockAndUpdate(this.worldPosition, state.setValue(BlockElementForgeInput.ACTIVE, true));
        }
    }

    @Override
    public boolean isAssembled() {
        return this.core != null && !this.core.isRemoved() && this.core.assembled() && this.core.canSmelt();
    }

    /** O vizinho mudou (bloco quebrado/colocado): procura o núcleo de novo no próximo tick. */
    public void resetCore() {
        this.core = null;
    }

    @Nullable
    public TileEntityElementForge getCore() {
        return this.core;
    }

    protected void lureDragons() {
        Vec3 target = Vec3.atCenterOf(this.worldPosition);
        AABB area = new AABB(this.worldPosition).inflate(LURE_DISTANCE);
        boolean selected = false;
        String element = this.dragon().id;
        for (EntityDragonBase dragon : this.level.getEntitiesOfClass(EntityDragonBase.class, area, d -> element.equals(d.dragonType.getName()))) {
            if (!selected && (dragon.isTame() || isReallyChained(dragon)) && this.canSeeInput(dragon, target)) {
                dragon.burningTarget = this.worldPosition;
                selected = true;
            } else if (this.worldPosition.equals(dragon.burningTarget)) {
                dragon.burningTarget = null;
                dragon.setBreathingFire(false);
            }
        }
    }

    /**
     * Acorrentado de verdade. O {@code EntityDragonBase#isChained} do Ice and Fire 2.1.13 está invertido (devolve true
     * quando NÃO há corrente), então lemos a capability diretamente.
     */
    private static boolean isReallyChained(EntityDragonBase dragon) {
        return EntityDataProvider.getCapability(dragon).map(data -> !data.chainData.getChainedTo().isEmpty()).orElse(false);
    }

    private boolean canSeeInput(EntityDragonBase dragon, Vec3 target) {
        HitResult hit = this.level.clip(new ClipContext(dragon.getHeadPosition(), target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
        double distance = dragon.getHeadPosition().distanceTo(hit.getLocation());
        return distance < 10.0F + dragon.getBbWidth();
    }

    @Nullable
    private TileEntityElementForge findCore() {
        if (this.level == null) {
            return null;
        }
        for (Direction facing : HORIZONTALS) {
            if (this.level.getBlockEntity(this.worldPosition.relative(facing)) instanceof TileEntityElementForge forge && forge.dragon() == this.dragon()) {
                return forge;
            }
        }
        return null;
    }

    /** Funis na abertura alimentam o núcleo, como no Ice and Fire. */
    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction facing) {
        if (capability == ForgeCapabilities.ITEM_HANDLER && this.core != null && !this.core.isRemoved()) {
            return this.core.getCapability(capability, facing);
        }
        return super.getCapability(capability, facing);
    }
}
