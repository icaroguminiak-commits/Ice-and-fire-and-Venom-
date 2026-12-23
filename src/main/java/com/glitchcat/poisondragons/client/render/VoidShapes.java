package com.glitchcat.poisondragons.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** Formas simples do vazio: troncos que afinam, tentáculos e blocos, usadas pela sombra e pela poça. */
final class VoidShapes {
    private VoidShapes() {
    }

    /** Uma corrente de troncos; para cima, ou para baixo ({@code down}), dobrando numa onda que sobe por ela. */
    static void tendril(PoseStack pose, VertexConsumer vc, int segs, float thick, float len, float wave, float bend, boolean down, int light) {
        pose.pushPose();
        float w = thick;
        for (int k = 0; k < segs; k++) {
            float next = k == segs - 1 ? 0.004F : w * 0.78F;
            pose.mulPose(Axis.ZP.rotationDegrees(bend * Mth.sin(wave - k * 0.75F)));
            pose.mulPose(Axis.XP.rotationDegrees(bend * 0.8F * Mth.cos(wave * 0.83F - k * 0.75F)));
            limb(pose, vc, w, next, down ? -len : len, light);
            pose.translate(0F, (down ? -len : len) * 0.96F, 0F);
            w = next;
        }
        pose.popPose();
    }

    /** Um tronco de quatro lados em pé na origem, de meia largura {@code w0} a {@code w1}. */
    static void limb(PoseStack pose, VertexConsumer vc, float w0, float w1, float len, int light) {
        PoseStack.Pose p = pose.last();
        float[][] c = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int f = 0; f < 4; f++) {
            float[] a = c[f], b = c[(f + 1) % 4];
            float nx = (a[0] + b[0]) / 2F, nz = (a[1] + b[1]) / 2F, u = f * 0.25F;
            vertex(p, vc, a[0] * w0, 0F, a[1] * w0, u, 1F, nx, 0F, nz, 1F, light);
            vertex(p, vc, b[0] * w0, 0F, b[1] * w0, u + 0.25F, 1F, nx, 0F, nz, 1F, light);
            vertex(p, vc, b[0] * w1, len, b[1] * w1, u + 0.25F, 0F, nx, 0F, nz, 1F, light);
            vertex(p, vc, a[0] * w1, len, a[1] * w1, u, 0F, nx, 0F, nz, 1F, light);
        }
    }

    /** Um bloco centrado; {@code tone} 0 usa a textura como ela é. */
    static void block(PoseStack pose, VertexConsumer vc, float x, float y, float z, float tone, int light) {
        float t = tone == 0F ? 1F : tone;
        PoseStack.Pose p = pose.last();
        float[][] v = {{-x, -y, -z}, {x, -y, -z}, {x, y, -z}, {-x, y, -z}, {-x, -y, z}, {x, -y, z}, {x, y, z}, {-x, y, z}};
        int[][] faces = {{1, 0, 3, 2}, {4, 5, 6, 7}, {5, 1, 2, 6}, {0, 4, 7, 3}, {3, 7, 6, 2}, {0, 1, 5, 4}};
        float[][] n = {{0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
        for (int f = 0; f < 6; f++) {
            for (int k = 0; k < 4; k++) {
                float[] at = v[faces[f][k]];
                vertex(p, vc, at[0], at[1], at[2], k == 1 || k == 2 ? 1F : 0F, k < 2 ? 1F : 0F, n[f][0], n[f][1], n[f][2], t, light);
            }
        }
    }

    static void vertex(PoseStack.Pose p, VertexConsumer vc, float x, float y, float z, float u, float v, float nx, float ny, float nz, float tone, int light) {
        vc.vertex(p.pose(), x, y, z).color(tone, tone, tone, 1F).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(p.normal(), nx, ny, nz).endVertex();
    }
}
