package com.glitchcat.poisondragons.mixin.client;

import com.github.alexthe666.citadel.client.model.basic.BasicEntityModel;
import com.glitchcat.poisondragons.client.render.mutation.MutationRig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Desempenho: o modelo do dragão que está sendo desenhado sai da malha pronta do quadro, em vez de recalcular cada caixa
 * em cada camada (corpo, olhos, armaduras). Os outros modelos do Citadel não mudam.
 */
@Mixin(value = BasicEntityModel.class, remap = false)
public abstract class BasicEntityModelMixin {

    @Inject(method = {"renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V",
            "m_7695_(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"},
            at = @At("HEAD"), cancellable = true, require = 0)
    private void poisondragons$fastDragon(PoseStack pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a,
                                          CallbackInfo ci) {
        if (MutationRig.draw(this, pose, vc, light, overlay, r, g, b, a)) {
            ci.cancel();
        }
    }
}
