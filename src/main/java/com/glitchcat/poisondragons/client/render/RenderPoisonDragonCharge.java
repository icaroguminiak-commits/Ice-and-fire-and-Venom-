package com.glitchcat.poisondragons.client.render;

import com.github.alexthe666.iceandfire.client.model.ModelDreadLichSkull;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityPoisonDragonCharge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** A bola de peçonha: o mesmo desenho da carga do dragão de raio (núcleo brilhante + camadas girando), em verde-amarelo. */
public class RenderPoisonDragonCharge extends EntityRenderer<EntityPoisonDragonCharge> {
    public static final ResourceLocation TEXTURE = PoisonDragons.id("textures/models/poisondragon/charge.png");
    public static final ResourceLocation TEXTURE_CORE = PoisonDragons.id("textures/models/poisondragon/charge_core.png");
    private static final ModelDreadLichSkull MODEL = new ModelDreadLichSkull();

    public RenderPoisonDragonCharge(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EntityPoisonDragonCharge entity, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTicks;
        float yaw = entity.yRotO + (entity.getYRot() - entity.yRotO) * partialTicks;
        layer(pose, buffers.getBuffer(RenderType.eyes(TEXTURE_CORE)), light, yaw, age * 20.0F, 0.5F, 1.0F);
        var swirl = buffers.getBuffer(RenderType.energySwirl(TEXTURE, age * 0.01F, age * 0.01F));
        layer(pose, swirl, light, yaw, age * 15.0F, 0.5F, 1.5F);
        layer(pose, swirl, light, yaw, age * 10.0F, 0.75F, 2.5F);
        super.render(entity, entityYaw, partialTicks, pose, buffers, light);
    }

    private static void layer(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer vc, int light, float yaw, float spin, float lift, float scale) {
        pose.pushPose();
        pose.translate(0.0F, lift - 0.25F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 180.0F));
        pose.mulPose(Axis.XP.rotationDegrees(spin));
        pose.translate(0.0F, lift == 0.5F ? 0.25F : 0.75F, 0.0F);
        pose.scale(scale, scale, scale);
        MODEL.renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull EntityPoisonDragonCharge entity) {
        return TEXTURE;
    }
}
