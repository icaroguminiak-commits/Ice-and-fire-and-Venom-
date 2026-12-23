package com.glitchcat.poisondragons.mixin;

import com.glitchcat.poisondragons.PoisonDragons;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

/**
 * Os ninhos têm pontas que passam dos 3x3 chunks em que o gerador pode escrever. O jogo já recusa esses blocos, mas
 * grava uma linha de erro no log para cada um (milhares por ninho). O Ice and Fire cala o aviso só para os ninhos dele;
 * aqui é o mesmo para os nossos.
 */
@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin {
    @Shadow
    @Nullable
    private Supplier<String> currentlyGenerating;

    @Inject(method = "ensureCanWrite", cancellable = true, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/Util;logAndPauseIfInIde(Ljava/lang/String;)V"))
    private void poisondragons$quietNests(BlockPos pos, CallbackInfoReturnable<Boolean> callback) {
        if (this.currentlyGenerating != null && this.currentlyGenerating.get().contains(PoisonDragons.MOD_ID + ":")) {
            callback.setReturnValue(false);
        }
    }
}
