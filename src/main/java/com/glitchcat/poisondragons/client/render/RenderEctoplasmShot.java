package com.glitchcat.poisondragons.client.render;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityEctoplasmShot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/**
 * Tiro de ectoplasma: um núcleo claro e duas cascas translúcidas (verde-piscina e púrpura) girando em sentidos opostos.
 * Na implosão, a bola incha um instante e murcha até um ponto, enquanto três aros azuis se fecham do raio da explosão até
 * ela.
 */
public class RenderEctoplasmShot extends EntityRenderer<EntityEctoplasmShot> {
    private static final ResourceLocation TEXTURE = PoisonDragons.id("textures/models/ghostdragon/ectoplasm.png");
    private static final RenderType SHELL = RenderType.entityTranslucentEmissive(TEXTURE);
    private static final RenderType CORE = RenderType.eyes(TEXTURE);

    public RenderEctoplasmShot(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(@NotNull EntityEctoplasmShot shot, float yaw, float partialTicks, @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light) {
        float age = shot.tickCount + partialTicks;
        float in = shot.implosion(partialTicks);
        float size = (0.34F + 0.07F * shot.stage()) * (shot.heavy() ? 1.8F : 1F);
        // incha até um quarto do tempo e depois murcha
        size *= in < 0.25F ? 1F + in * 2.4F : Mth.lerp((in - 0.25F) / 0.75F, 1.6F, 0.18F);
        size *= 1F + 0.06F * Mth.sin(age * 0.9F);
        pose.pushPose();
        pose.translate(0F, shot.getBbHeight() / 2F, 0F);
        cube(pose, buffers.getBuffer(CORE), size * 0.55F, age * 17F, age * 11F, 0.75F, 1F, 0.92F, 1F);
        VertexConsumer shell = buffers.getBuffer(SHELL);
        cube(pose, shell, size * 0.9F, -age * 9F, age * 14F, 0.25F, 0.95F, 0.85F, 0.55F);
        cube(pose, shell, size * 1.25F, age * 7F, -age * 10F, 0.62F, 0.36F, 1F, 0.4F);
        if (in > 0F) {
            rings(pose, shell, (float) shot.blastRadius() * (1F - in) + size, age, 0.6F * Math.min(1F, in * 4F));
        }
        pose.popPose();
        super.render(shot, yaw, partialTicks, pose, buffers, light);
    }

    /** Cubo de lado {@code 2 * half} girado, centrado na origem. */
    private static void cube(PoseStack pose, VertexConsumer vc, float half, float spinY, float spinX, float r, float g, float b, float a) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spinY));
        pose.mulPose(Axis.XP.rotationDegrees(45F + spinX));
        for (int f = 0; f < 6; f++) {
            pose.pushPose();
            if (f < 4) {
                pose.mulPose(Axis.YP.rotationDegrees(f * 90F));
            } else {
                pose.mulPose(Axis.XP.rotationDegrees(f == 4 ? 90F : -90F));
            }
            pose.translate(0F, 0F, half);
            quad(pose, vc, -half, -half, half, half, r, g, b, a);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Três aros inclinados se fechando. */
    private static void rings(PoseStack pose, VertexConsumer vc, float radius, float age, float alpha) {
        int sides = 12;
        float half = radius * (float) Math.tan(Math.PI / sides);
        for (int k = 0; k < 3; k++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(k * 60F + age * 6F));
            pose.mulPose(Axis.XP.rotationDegrees(35F + k * 55F));
            for (int i = 0; i < sides; i++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(i * 360F / sides));
                pose.translate(0F, 0F, radius);
                quad(pose, vc, -half, -0.07F, half, 0.07F, 0.3F, 0.7F, 1F, alpha);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    private static void quad(PoseStack pose, VertexConsumer vc, float x0, float y0, float x1, float y1, float r, float g, float b, float a) {
        PoseStack.Pose last = pose.last();
        vertex(last, vc, x0, y0, 0F, 1F, r, g, b, a);
        vertex(last, vc, x1, y0, 1F, 1F, r, g, b, a);
        vertex(last, vc, x1, y1, 1F, 0F, r, g, b, a);
        vertex(last, vc, x0, y1, 0F, 0F, r, g, b, a);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float u, float v, float r, float g, float b, float a) {
        vc.vertex(pose.pose(), x, y, 0F).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0F, 0F, 1F).endVertex();
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull EntityEctoplasmShot shot) {
        return TEXTURE;
    }
}
