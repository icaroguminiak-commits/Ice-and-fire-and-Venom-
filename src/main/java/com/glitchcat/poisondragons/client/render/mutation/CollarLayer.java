package com.glitchcat.poisondragons.client.render.mutation;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.collar.DragonCollar;
import com.glitchcat.poisondragons.collar.ItemDragonCollar;
import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * O colar no pescoço do dragão: uma coleira que abraça a última parte do pescoço (a caixa dela, medida, serve para
 * qualquer tamanho e qualquer espécie), na cor do tingimento, e o que pende dela embaixo, balançando com o passo.
 * Textura: {@code textures/entity/dragon_collar.png} (64x32, {@code tools/colares.py}).
 */
public class CollarLayer extends RenderLayer<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> {
    private static final ResourceLocation TEXTURE = PoisonDragons.id("textures/entity/dragon_collar.png");
    /** Casas da textura: {u, v, largura, altura} em texels. */
    private static final int[] BAND = {0, 0, 32, 8}, METAL = {32, 0, 8, 8}, GOLD = {40, 0, 8, 8}, GEM = {48, 0, 8, 8}, BONE = {56, 0, 8, 8},
            DIAMOND = {0, 8, 8, 8}, RED = {8, 8, 8, 8}, FEATHER = {16, 8, 8, 8}, EMERALD = {24, 8, 8, 8}, TOTEM = {32, 8, 8, 8}, DARK = {40, 8, 8, 8};
    private static final int SEGMENTS = 20;
    private static final int WHITE = 0xFFFFFF;

    public CollarLayer(RenderLayerParent<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> parent) {
        super(parent);
    }

    @Override
    public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, @NotNull EntityDragonBase dragon, float limbSwing,
                       float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (dragon.isInvisible() || !dragon.getPersistentData().contains(DragonCollar.KEY) || !(this.getParentModel() instanceof TabulaModel model)) {
            return;
        }
        ItemStack stack = DragonCollar.get(dragon);
        if (!(stack.getItem() instanceof ItemDragonCollar collar)) {
            return;
        }
        // no meio do pescoço: no Neck3, logo atrás da cabeça, a cabeça a esconde de frente
        AdvancedModelBox neck = model.getCube("Neck2");
        if (neck == null) {
            neck = model.getCube("Neck3");
        }
        float[] b = DragonMesh.bounds(neck);
        if (b == null) {
            return;
        }
        pose.pushPose();
        follow(neck, pose);
        pose.scale(1F / 16F, 1F / 16F, 1F / 16F);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float cx = (b[0] + b[3]) / 2F, cy = (b[1] + b[4]) / 2F;
        // um pouco folgada, no meio do osso
        float rx = (b[3] - b[0]) / 2F + 0.3F, ry = (b[4] - b[1]) / 2F + 0.3F;
        float zMid = b[2] + (b[5] - b[2]) * 0.45F, width = Mth.clamp((b[5] - b[2]) * 0.3F, 1.6F, 2.8F), thick = Mth.clamp(rx * 0.25F, 0.55F, 1.0F);
        ring(pose, vc, light, collar.getColor(stack), cx, cy, zMid, rx, ry, width, thick);

        // o pendente, embaixo (y cresce para baixo no modelo), balançando com o passo
        pose.translate(cx, cy + ry + thick * 0.6F, zMid);
        float swing = Mth.sin(ageInTicks * 0.18F) * 0.12F + Mth.sin(limbSwing * 0.6F) * limbSwingAmount * 0.35F;
        pose.mulPose(Axis.XP.rotation(swing));
        float s = Mth.clamp(rx * 0.5F, 1.1F, 2.6F);
        pose.scale(s, s, s);
        pendant(pose, vc, light, collar.kind(), stack);
        pose.popPose();
    }

    /** O que pende da coleira, em unidades de pingente (a coleira já escalou). Começa no ponto de onde pende e desce. */
    private static void pendant(PoseStack pose, VertexConsumer vc, int light, ItemDragonCollar.Kind kind, ItemStack stack) {
        switch (kind) {
            case PLAIN -> cube(pose, vc, light, WHITE, METAL, -0.7F, -0.2F, -0.25F, 0.7F, 0.9F, 0.25F);
            case BELL -> {
                cube(pose, vc, light, WHITE, GOLD, -0.25F, 0F, -0.25F, 0.25F, 0.4F, 0.25F);
                cube(pose, vc, light, WHITE, GOLD, -0.55F, 0.35F, -0.55F, 0.55F, 0.75F, 0.55F);
                cube(pose, vc, light, WHITE, GOLD, -0.8F, 0.7F, -0.8F, 0.8F, 1.45F, 0.8F);
                cube(pose, vc, light, WHITE, DARK, -0.9F, 1.3F, -0.12F, 0.9F, 1.5F, 0.12F);
                cube(pose, vc, light, WHITE, METAL, -0.18F, 1.45F, -0.18F, 0.18F, 1.75F, 0.18F);
            }
            case PENDANT -> {
                cube(pose, vc, light, WHITE, METAL, -0.15F, 0F, -0.1F, 0.15F, 0.6F, 0.1F);
                pose.pushPose();
                pose.translate(0F, 1.25F, 0F);
                pose.mulPose(Axis.ZP.rotationDegrees(45F));
                pose.mulPose(Axis.XP.rotationDegrees(20F));
                cube(pose, vc, light, ItemDragonCollar.Gem.of(stack).color, GEM, -0.55F, -0.55F, -0.4F, 0.55F, 0.55F, 0.4F);
                pose.popPose();
            }
            case TOTEM -> {
                cube(pose, vc, light, WHITE, GOLD, -0.12F, 0F, -0.1F, 0.12F, 0.4F, 0.1F);
                cube(pose, vc, light, WHITE, TOTEM, -0.55F, 0.35F, -0.3F, 0.55F, 1.35F, 0.3F);
                cube(pose, vc, light, WHITE, GOLD, -0.9F, 0.75F, -0.2F, 0.9F, 1.05F, 0.2F);
                cube(pose, vc, light, WHITE, GOLD, -0.4F, 1.3F, -0.25F, 0.4F, 2.0F, 0.25F);
                cube(pose, vc, light, WHITE, EMERALD, -0.3F, 0.55F, -0.34F, 0.3F, 0.7F, 0.34F);
            }
            case BULWARK -> {
                cube(pose, vc, light, WHITE, METAL, -0.15F, 0F, -0.1F, 0.15F, 0.35F, 0.1F);
                cube(pose, vc, light, WHITE, METAL, -1.0F, 0.3F, -0.3F, 1.0F, 1.7F, 0.3F);
                cube(pose, vc, light, WHITE, DIAMOND, -0.75F, 0.5F, -0.38F, 0.75F, 1.5F, 0.38F);
                cube(pose, vc, light, WHITE, METAL, -0.6F, 1.65F, -0.25F, 0.6F, 2.1F, 0.25F);
            }
            case FURY -> {
                for (int side = -1; side <= 1; side += 2) {
                    pose.pushPose();
                    pose.translate(side * 0.45F, 0.2F, 0F);
                    pose.mulPose(Axis.ZP.rotationDegrees(side * -18F));
                    cube(pose, vc, light, WHITE, BONE, -0.22F, 0F, -0.22F, 0.22F, 1.0F, 0.22F);
                    cube(pose, vc, light, WHITE, BONE, -0.14F, 0.95F, -0.14F, 0.14F, 1.7F, 0.14F);
                    pose.popPose();
                }
                cube(pose, vc, light, WHITE, RED, -0.35F, 0.2F, -0.3F, 0.35F, 0.85F, 0.3F);
            }
            case VITALITY -> {
                cube(pose, vc, light, WHITE, GOLD, -0.12F, 0F, -0.1F, 0.12F, 0.35F, 0.1F);
                pose.pushPose();
                pose.translate(0F, 1.0F, 0F);
                pose.mulPose(Axis.ZP.rotationDegrees(45F));
                cube(pose, vc, light, WHITE, RED, -0.5F, -0.5F, -0.3F, 0.5F, 0.5F, 0.3F);
                cube(pose, vc, light, WHITE, RED, -0.5F, -0.95F, -0.3F, 0.05F, -0.4F, 0.3F);
                cube(pose, vc, light, WHITE, RED, -0.95F, -0.5F, -0.3F, -0.4F, 0.05F, 0.3F);
                pose.popPose();
            }
            case WIND -> {
                cube(pose, vc, light, WHITE, METAL, -0.12F, 0F, -0.1F, 0.12F, 0.35F, 0.1F);
                for (int k = -1; k <= 1; k++) {
                    pose.pushPose();
                    pose.translate(k * 0.25F, 0.3F, 0F);
                    pose.mulPose(Axis.ZP.rotationDegrees(k * 22F));
                    cube(pose, vc, light, WHITE, FEATHER, -0.35F, 0F, -0.08F, 0.35F, 2.0F - Math.abs(k) * 0.4F, 0.08F);
                    pose.popPose();
                }
            }
        }
    }

    /** A coleira: um anel elíptico em volta do eixo z do osso, com a tira da textura dando a volta. */
    private static void ring(PoseStack pose, VertexConsumer vc, int light, int rgb, float cx, float cy, float z, float rx, float ry, float width, float thick) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float z0 = z - width / 2F, z1 = z + width / 2F;
        float u0 = BAND[0] / 64F, v0 = BAND[1] / 32F, v1 = (BAND[1] + BAND[3]) / 32F, du = BAND[2] / 64F;
        for (int i = 0; i < SEGMENTS; i++) {
            float a0 = Mth.TWO_PI * i / SEGMENTS, a1 = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float ox0 = cx + c0 * (rx + thick), oy0 = cy + s0 * (ry + thick), ox1 = cx + c1 * (rx + thick), oy1 = cy + s1 * (ry + thick);
            float ix0 = cx + c0 * rx, iy0 = cy + s0 * ry, ix1 = cx + c1 * rx, iy1 = cy + s1 * ry;
            // a tira se repete quatro vezes na volta
            float ua = u0 + du * ((i * 4F / SEGMENTS) % 1F), ub = ua + du * 4F / SEGMENTS;
            float nx = (c0 + c1) / 2F, ny = (s0 + s1) / 2F;
            quad(m, n, vc, light, rgb, nx, ny, 0F, new float[]{ox0, oy0, z0, ox1, oy1, z0, ox1, oy1, z1, ox0, oy0, z1}, ua, v0, ub, v1);
            quad(m, n, vc, light, rgb, -nx, -ny, 0F, new float[]{ix0, iy0, z1, ix1, iy1, z1, ix1, iy1, z0, ix0, iy0, z0}, ua, v0, ub, v1);
            float vEdge = v0 + (v1 - v0) * 0.15F;
            quad(m, n, vc, light, rgb, 0F, 0F, -1F, new float[]{ix0, iy0, z0, ix1, iy1, z0, ox1, oy1, z0, ox0, oy0, z0}, ua, v0, ub, vEdge);
            quad(m, n, vc, light, rgb, 0F, 0F, 1F, new float[]{ox0, oy0, z1, ox1, oy1, z1, ix1, iy1, z1, ix0, iy0, z1}, ua, v0, ub, vEdge);
        }
    }

    /** Caixa de (x0, y0, z0) a (x1, y1, z1) com a mesma casa da textura em todas as faces. */
    private static void cube(PoseStack pose, VertexConsumer vc, int light, int rgb, int[] cell, float x0, float y0, float z0, float x1, float y1, float z1) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float u0 = cell[0] / 64F, v0 = cell[1] / 32F, u1 = (cell[0] + cell[2]) / 64F, v1 = (cell[1] + cell[3]) / 32F;
        quad(m, n, vc, light, rgb, 0, 0, -1, new float[]{x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0}, u0, v0, u1, v1);
        quad(m, n, vc, light, rgb, 0, 0, 1, new float[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, u0, v0, u1, v1);
        quad(m, n, vc, light, rgb, -1, 0, 0, new float[]{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, u0, v0, u1, v1);
        quad(m, n, vc, light, rgb, 1, 0, 0, new float[]{x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1}, u0, v0, u1, v1);
        quad(m, n, vc, light, rgb, 0, -1, 0, new float[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, u0, v0, u1, v1);
        quad(m, n, vc, light, rgb, 0, 1, 0, new float[]{x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0}, u0, v0, u1, v1);
    }

    private static void quad(Matrix4f m, Matrix3f n, VertexConsumer vc, int light, int rgb, float nx, float ny, float nz, float[] p,
                             float u0, float v0, float u1, float v1) {
        float[] us = {u0, u1, u1, u0}, vs = {v0, v0, v1, v1};
        for (int i = 0; i < 4; i++) {
            vc.vertex(m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255)
                    .uv(us[i], vs[i]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        }
    }

    /** Leva a pilha até uma parte do modelo, na pose do quadro. */
    private static void follow(AdvancedModelBox box, PoseStack pose) {
        if (box.getParent() != null) {
            follow(box.getParent(), pose);
        }
        box.translateAndRotate(pose);
    }
}
