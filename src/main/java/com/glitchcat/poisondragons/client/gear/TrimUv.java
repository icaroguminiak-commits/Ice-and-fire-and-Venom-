package com.glitchcat.poisondragons.client.gear;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.jetbrains.annotations.NotNull;

/**
 * SÓ CLIENTE. As armaduras do Ice and Fire são desenhadas numa folha de 64x64 e os acabamentos, numa de 64x32: sem isto o
 * acabamento sai espremido e fora do lugar. A metade de cima da folha vira a do acabamento; os chifres e saias, que ficam na de
 * baixo, não têm acabamento.
 */
public record TrimUv(VertexConsumer to) implements VertexConsumer {
    @Override
    public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        boolean extra = v > 0.501F;
        this.to.vertex(x, y, z, r, g, b, extra ? 0.0F : a, u, extra ? 1.0F : Math.min(1.0F, v * 2.0F), overlay, light, nx, ny, nz);
    }

    @Override
    public @NotNull VertexConsumer vertex(double x, double y, double z) {
        return this.to.vertex(x, y, z);
    }

    @Override
    public @NotNull VertexConsumer color(int r, int g, int b, int a) {
        return this.to.color(r, g, b, a);
    }

    @Override
    public @NotNull VertexConsumer uv(float u, float v) {
        return this.to.uv(u, Math.min(1.0F, v * 2.0F));
    }

    @Override
    public @NotNull VertexConsumer overlayCoords(int u, int v) {
        return this.to.overlayCoords(u, v);
    }

    @Override
    public @NotNull VertexConsumer uv2(int u, int v) {
        return this.to.uv2(u, v);
    }

    @Override
    public @NotNull VertexConsumer normal(float x, float y, float z) {
        return this.to.normal(x, y, z);
    }

    @Override
    public void endVertex() {
        this.to.endVertex();
    }

    @Override
    public void defaultColor(int r, int g, int b, int a) {
        this.to.defaultColor(r, g, b, a);
    }

    @Override
    public void unsetDefaultColor() {
        this.to.unsetDefaultColor();
    }
}
