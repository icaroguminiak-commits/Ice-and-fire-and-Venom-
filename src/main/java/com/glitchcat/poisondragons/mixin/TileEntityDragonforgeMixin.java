package com.glitchcat.poisondragons.mixin;

import com.glitchcat.poisondragons.alloy.TranscendenceAlloy;
import com.github.alexthe666.iceandfire.entity.tile.TileEntityDragonforge;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Na forja do Ice and Fire (fogo, gelo, raio), a mescla da Liga da Transcendência só derrete com o sopro transcendido. */
@Mixin(value = TileEntityDragonforge.class, remap = false)
public abstract class TileEntityDragonforgeMixin {
    @Shadow
    private NonNullList<ItemStack> forgeItemStacks;

    @Inject(method = "canSmelt", at = @At("RETURN"), cancellable = true)
    private void poisondragons$transcendedBreath(CallbackInfoReturnable<Boolean> cir) {
        BlockEntity self = (BlockEntity) (Object) this;
        if (cir.getReturnValueZ() && self.getLevel() != null
                && !TranscendenceAlloy.allowsSmelting(self.getLevel(), self.getBlockPos(), this.forgeItemStacks.get(0))) {
            cir.setReturnValue(false);
        }
    }
}
