package com.glitchcat.poisondragons.mixin.client;

import com.glitchcat.poisondragons.client.gear.GearSheen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O reflexo do aço dracônico por cima do item. Só enfeite: se outro mod trocar este método, o reflexo some e nada quebra. */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @Inject(method = "render", require = 0, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void poisondragons$sheen(ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose, MultiBufferSource buffers, int light,
                                     int overlay, BakedModel model, CallbackInfo ci) {
        if (!stack.isEmpty() && !model.isCustomRenderer()) {
            GearSheen.item((ItemRenderer) (Object) this, stack, model, pose, buffers, light, overlay);
        }
    }
}
