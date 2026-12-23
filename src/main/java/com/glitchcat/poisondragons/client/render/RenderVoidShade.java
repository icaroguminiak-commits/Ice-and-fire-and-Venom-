package com.glitchcat.poisondragons.client.render;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.transcend.EntityVoidShade;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/** A sombra: um vulto negro de dois chifres curvos, olhos brancos acesos e, no lugar das pernas, tentáculos que afinam. */
public class RenderVoidShade extends EntityRenderer<EntityVoidShade> {
    private static final ResourceLocation TEXTURE = PoisonDragons.id("textures/entity/ascended_shot/void.png");
    private static final RenderType BODY = RenderType.entityCutoutNoCull(TEXTURE);
    private static final ResourceLocation WHITE = new ResourceLocation("textures/misc/white.png");
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(WHITE);

    public RenderVoidShade(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(@NotNull EntityVoidShade shade, float yaw, float partialTicks, @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light) {
        float age = shade.tickCount + partialTicks + shade.getId() * 7F;
        float in = Mth.clamp((shade.tickCount + partialTicks) / 12F, 0F, 1F);
        float s = shade.size() * (0.4F + 0.6F * in);
        VertexConsumer vc = buffers.getBuffer(BODY);
        pose.pushPose();
        pose.scale(s, s, s);
        pose.translate(0F, 0.95F + 0.07F * Mth.sin(age * 0.09F), 0F);
        pose.mulPose(Axis.YP.rotationDegrees(180F - Mth.rotLerp(partialTicks, shade.yRotO, shade.getYRot())));
        // tronco que afina para baixo e se desfaz em cinco tentáculos
        VoidShapes.limb(pose, vc, 0.27F, 0.17F, -0.5F, light);
        for (int k = 0; k < 5; k++) {
            float a = k * Mth.TWO_PI / 5F;
            pose.pushPose();
            pose.translate(Mth.cos(a) * 0.12F, -0.42F, Mth.sin(a) * 0.12F);
            VoidShapes.tendril(pose, vc, 5, 0.085F, 0.17F, age * 0.13F + k * 1.4F, 13F, true, light);
            pose.popPose();
        }
        // cabeça e os dois chifres, abrindo e fechando em cima
        pose.translate(0F, 0.24F, 0F);
        VoidShapes.block(pose, vc, 0.25F, 0.25F, 0.23F, 0F, light);
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 0.15F, 0.2F, 0F);
            pose.mulPose(Axis.ZP.rotationDegrees(-side * 34F));
            float w = 0.085F;
            for (int k = 0; k < 4; k++) {
                VoidShapes.limb(pose, vc, w, w * 0.72F, 0.16F, light);
                w *= 0.72F;
                pose.translate(0F, 0.15F, 0F);
                pose.mulPose(Axis.ZP.rotationDegrees(side * 21F));
            }
            pose.popPose();
        }
        VertexConsumer eyes = buffers.getBuffer(GLOW);
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 0.115F, 0.0F, -0.235F);
            VoidShapes.block(pose, eyes, 0.052F, 0.085F, 0.012F, 1F, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        pose.popPose();
        super.render(shade, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull EntityVoidShade shade) {
        return TEXTURE;
    }
}
