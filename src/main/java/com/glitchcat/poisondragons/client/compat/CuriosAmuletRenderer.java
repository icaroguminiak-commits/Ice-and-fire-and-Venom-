package com.glitchcat.poisondragons.client.compat;

import com.glitchcat.poisondragons.registry.PDItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** O amuleto pendurado no peito de quem o usa no slot do Curios. Só é carregada com ele instalado. */
public final class CuriosAmuletRenderer implements ICurioRenderer {
    public static void register() {
        CuriosRendererRegistry.register(PDItems.WYRMSEEKER_AMULET.get(), CuriosAmuletRenderer::new);
        CuriosRendererRegistry.register(PDItems.GREATER_WYRMSEEKER_AMULET.get(), CuriosAmuletRenderer::new);
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot, PoseStack pose, RenderLayerParent<T, M> parent,
                                                                          MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
                                                                          float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(parent.getModel() instanceof HumanoidModel<?> model)) {
            return;
        }
        LivingEntity wearer = slot.entity();
        pose.pushPose();
        model.body.translateAndRotate(pose);
        pose.translate(0.0F, 0.2F, wearer.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? -0.145F : -0.205F);
        pose.scale(0.42F, -0.42F, -0.42F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, wearer.level(), 0);
        pose.popPose();
    }
}
