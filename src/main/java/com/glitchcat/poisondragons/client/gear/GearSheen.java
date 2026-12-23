package com.glitchcat.poisondragons.client.gear;

import com.glitchcat.poisondragons.client.PDClientConfig;
import com.glitchcat.poisondragons.client.render.mutation.MutationLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** SÓ CLIENTE. Desenha o reflexo do aço dracônico e o pulsar da Liga (chamado pelos mixins do item e da camada de armadura). */
public final class GearSheen {
    private GearSheen() {
    }

    /** Por cima do item já desenhado; o encantado fica só com o brilho do encantamento. */
    public static void item(ItemRenderer renderer, ItemStack stack, BakedModel model, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (stack.hasFoil() || !GearLook.hasSheen(stack.getItem()) || !PDClientConfig.GEAR_SHEEN.get()) {
            return;
        }
        renderer.renderModelLists(model, stack, light, overlay, pose, buffers.getBuffer(GearRenderTypes.item(GearLook.of(stack.getItem()))));
    }

    public static void armor(LivingEntity entity, ItemStack stack, EquipmentSlot slot, Model model, PoseStack pose, MultiBufferSource buffers) {
        if (!GearLook.hasSheen(stack.getItem()) || !PDClientConfig.GEAR_SHEEN.get()) {
            return;
        }
        GearLook look = GearLook.of(stack.getItem());
        if (look.form != null) {
            float t = (entity.level().getGameTime() % 72000L) + Minecraft.getInstance().getFrameTime();
            // o pulso do dragão daquela forma, mais fundo: numa armadura ele precisa se notar
            float beat = MutationLayer.pulse(look.form, t);
            float a = Math.max(0.12F, Math.min(1.0F, 0.18F + 0.82F * (0.5F + 0.5F * (float) Math.sin(t * 0.11F)) * beat));
            model.renderToBuffer(pose, buffers.getBuffer(GearRenderTypes.glow(look.form, slot == EquipmentSlot.LEGS)), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, a);
        }
        if (!stack.hasFoil()) {
            model.renderToBuffer(pose, buffers.getBuffer(GearRenderTypes.armor(look)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
