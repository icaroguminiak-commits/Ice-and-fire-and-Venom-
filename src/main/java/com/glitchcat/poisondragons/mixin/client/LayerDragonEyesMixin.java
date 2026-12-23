package com.glitchcat.poisondragons.mixin.client;

import com.github.alexthe666.iceandfire.client.render.entity.layer.LayerDragonEyes;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.client.render.DragonRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dragões nativos de cruzamento (genoma expresso) têm olhos gerados pelo genoma (cor, quantidade, cabeças extras),
 * desenhados pelo {@code MutationLayer}: a camada de olhos do Ice and Fire fica de fora para não pôr os olhos
 * originais por cima. Enquanto a textura procedural é gerada, a camada original continua.
 */
@Mixin(value = LayerDragonEyes.class, remap = false)
public abstract class LayerDragonEyesMixin {

    @Inject(method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/github/alexthe666/iceandfire/entity/EntityDragonBase;FFFFFF)V",
            "m_6494_(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/github/alexthe666/iceandfire/entity/EntityDragonBase;FFFFFF)V"},
            at = @At("HEAD"), cancellable = true, require = 0)
    private void poisondragons$proceduralEyes(PoseStack pose, MultiBufferSource buffers, int light, EntityDragonBase dragon,
                                              float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                                              float netHeadYaw, float headPitch, CallbackInfo ci) {
        DragonRenderState state = DragonRenderState.of(dragon);
        if (state != null && state.textures(dragon) != null) {
            ci.cancel();
        }
    }
}
