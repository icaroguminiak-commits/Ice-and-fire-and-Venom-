package com.glitchcat.poisondragons.mixin;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.tile.TileEntityEggInIce;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.genetics.GenomeCarrier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O ovo de dragão de gelo congelado guarda o genoma e o entrega ao filhote (ou de volta ao ovo, se o gelo quebrar). */
@Mixin(value = TileEntityEggInIce.class, remap = false)
public abstract class TileEntityEggInIceMixin implements GenomeCarrier {
    @Unique
    private static final ThreadLocal<TileEntityEggInIce> POISONDRAGONS_TICKING = new ThreadLocal<>();

    @Unique
    @Nullable
    private DragonGenome poisondragons$genome;

    @Override
    public @Nullable DragonGenome poisondragons$getGenome() {
        return poisondragons$genome;
    }

    @Override
    public void poisondragons$setGenome(@Nullable DragonGenome genome) {
        this.poisondragons$genome = genome;
    }

    @Inject(method = {"saveAdditional", "m_183515_"}, at = @At("TAIL"))
    private void poisondragons$save(CompoundTag tag, CallbackInfo ci) {
        if (poisondragons$genome != null) {
            tag.put(GeneticsHooks.STACK_KEY, poisondragons$genome.save());
        }
    }

    @Inject(method = {"load", "m_142466_"}, at = @At("TAIL"))
    private void poisondragons$load(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(GeneticsHooks.STACK_KEY)) {
            poisondragons$genome = DragonGenome.fromTag(tag.getCompound(GeneticsHooks.STACK_KEY));
        }
    }

    @Inject(method = "tickEgg", at = @At("HEAD"))
    private static void poisondragons$tickHead(Level level, BlockPos pos, BlockState state, TileEntityEggInIce tile, CallbackInfo ci) {
        POISONDRAGONS_TICKING.set(tile);
    }

    @ModifyArg(method = "tickEgg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", remap = true))
    private static Entity poisondragons$hatch(Entity spawned) {
        TileEntityEggInIce tile = POISONDRAGONS_TICKING.get();
        if (tile instanceof GenomeCarrier carrier && carrier.poisondragons$getGenome() != null && spawned instanceof EntityDragonBase dragon) {
            DragonGenome g = carrier.poisondragons$getGenome().copy();
            g.dragonType = dragon.dragonType.getName();
            DragonGenetics.set(dragon, g);
        }
        return spawned;
    }

    @Inject(method = "tickEgg", at = @At("RETURN"))
    private static void poisondragons$tickReturn(Level level, BlockPos pos, BlockState state, TileEntityEggInIce tile, CallbackInfo ci) {
        POISONDRAGONS_TICKING.remove();
    }

    @ModifyArg(method = "spawnEgg", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", remap = true))
    private Entity poisondragons$respawnEgg(Entity egg) {
        if (poisondragons$genome != null) {
            DragonGenetics.set(egg, poisondragons$genome.copy());
        }
        return egg;
    }
}
