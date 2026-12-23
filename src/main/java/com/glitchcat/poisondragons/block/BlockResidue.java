package com.glitchcat.poisondragons.block;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.transcend.AscendedBreath;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.Transcendence;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * O que o sopro de uma forma transcendida deixa no chão: o cristal de Ether (contamina quem encosta) e a poça de óleo
 * reluzente (atola e põe marcadores). Some sozinho em 30 a 60 segundos, não solta nada e não atrapalha construir por cima.
 */
public class BlockResidue extends Block {
    private static final VoxelShape CRYSTAL = Block.box(3, 0, 3, 13, 12, 13);
    private static final VoxelShape OIL = Block.box(0, 0, 0, 16, 1, 16);
    /** O óleo do chão nunca completa ninguém: para aqui. */
    private static final int OIL_LIMIT = 5;

    private final Ascension form;

    public BlockResidue(Properties properties, Ascension form) {
        super(properties);
        this.form = form;
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return this.form == Ascension.ETHER ? CRYSTAL : OIL;
    }

    @Override
    public boolean canSurvive(@NotNull BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public @NotNull BlockState updateShape(BlockState state, @NotNull Direction side, @NotNull BlockState other, @NotNull LevelAccessor level,
                                           @NotNull BlockPos pos, @NotNull BlockPos otherPos) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void onPlace(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState old, boolean moving) {
        if (!level.isClientSide && !old.is(this)) {
            level.scheduleTick(pos, this, 600 + level.random.nextInt(600));
        }
    }

    @Override
    public void tick(@NotNull BlockState state, ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        level.removeBlock(pos, false);
    }

    @Override
    public void entityInside(@NotNull BlockState state, Level level, @NotNull BlockPos pos, @NotNull Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living) || entity.tickCount % 40 != 0
                || living instanceof EntityDragonBase dragon && Transcendence.form(dragon) == this.form) {
            return;
        }
        if (this.form == Ascension.ETHER) {
            living.addEffect(new MobEffectInstance(PDEffects.ETHER_CORRUPTION.get(), 81, 0));
            return;
        }
        MobEffectInstance oil = living.getEffect(PDEffects.PHYRESIS.get());
        if (oil == null || oil.getAmplifier() + 1 < OIL_LIMIT) {
            AscendedBreath.stack(PDEffects.PHYRESIS.get(), living, null, 1, 100, OIL_LIMIT);
        }
    }
}
