package com.glitchcat.poisondragons.mixin.client;

import com.glitchcat.poisondragons.client.render.mutation.DragonSkinner;
import com.mojang.blaze3d.vertex.VertexBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Os dragões que já estão na placa de vídeo entram no desenho do lote da camada deles, com o programa do pacote de shaders ligado. */
@Mixin(VertexBuffer.class)
public abstract class VertexBufferMixin {
    @Shadow
    public abstract void bind();

    @Inject(method = "draw", at = @At("HEAD"))
    private void poisondragons$skinned(CallbackInfo ci) {
        if (DragonSkinner.drawArmed()) {
            this.bind();
        }
    }
}
