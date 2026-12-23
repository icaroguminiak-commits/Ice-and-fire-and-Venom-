package com.glitchcat.poisondragons.client.render.mutation;

import com.glitchcat.poisondragons.client.texture.LitMap;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.Nullable;

/**
 * Quem pinta as camadas de um dragão: com a malha calculada na CPU ({@link DragonMesh}) ou com os vértices que já estão na
 * placa de vídeo ({@link DragonSkinner}). O que se pede é igual, e a imagem também.
 *
 * @param mesh  a malha da CPU, ou null se {@code posed} vale
 * @param metal corpo cromado com shaders: o reflexo vai na cor dos vértices
 */
record DragonBrush(@Nullable DragonMesh mesh, @Nullable DragonSkinner.Posed posed, MultiBufferSource buffers, boolean metal) {

    DragonMesh.Section section(int kind) {
        return switch (kind) {
            case DragonSkeleton.BODY -> mesh.body;
            case DragonSkeleton.PIECE -> mesh.pieces;
            case DragonSkeleton.TIP -> mesh.tips;
            case DragonSkeleton.TENDRIL -> mesh.tendrils;
            case DragonSkeleton.TENDRIL_LIT -> mesh.tendrilsLit;
            case DragonSkeleton.GEM -> mesh.gems;
            default -> mesh.gemsTinted;
        };
    }

    boolean has(int kind) {
        return posed != null ? DragonSkinner.has(posed, kind) : section(kind).size > 0;
    }

    /** Um tipo de peça inteiro. */
    void part(int kind, RenderType type, int light, int overlay, float r, float g, float b) {
        if (posed != null) {
            DragonSkinner.part(posed, buffers, kind, type, light, overlay, r, g, b, false);
        } else {
            mesh.emit(section(kind), buffers.getBuffer(type), light, overlay, r, g, b);
        }
    }

    /** O corpo ou as peças com a cor delas: num cromado, com o reflexo. */
    void skin(int kind, RenderType type, int light, int overlay) {
        if (posed != null) {
            DragonSkinner.part(posed, buffers, kind, type, light, overlay, 1F, 1F, 1F, metal);
        } else if (metal) {
            mesh.emitMetal(section(kind), buffers.getBuffer(type), light, overlay);
        } else {
            mesh.emit(section(kind), buffers.getBuffer(type), light, overlay, 1F, 1F, 1F);
        }
    }

    /** Cristais com brilho de metal e shaders ligados: com o reflexo na cor, ou só a luz somada por cima. */
    void metalGems(int kind, RenderType type, int light, int overlay, float r, float g, float b, boolean reflect) {
        if (posed != null) {
            DragonSkinner.part(posed, buffers, kind, type, light, overlay, r, g, b, reflect);
        } else {
            mesh.emitMetalGems(section(kind), buffers.getBuffer(type), light, overlay, r, g, b, reflect);
        }
    }

    boolean asleepHead() {
        return posed != null ? DragonSkinner.asleepHead(posed) : mesh.hasAsleepHead();
    }

    void asleepHeads(RenderType type, int light, int overlay, boolean reflect) {
        if (posed != null) {
            DragonSkinner.asleepHeads(posed, buffers, type, light, overlay, reflect);
            return;
        }
        VertexConsumer vc = buffers.getBuffer(type);
        if (reflect) {
            mesh.emitMetalAsleepHeads(vc, light, overlay);
        } else {
            mesh.emitHeads(vc, true, light, overlay);
        }
    }

    /** Uma camada de luz sobre o corpo. */
    void lit(RenderType type, @Nullable LitMap map, int light, float k) {
        if (posed != null) {
            DragonSkinner.lit(posed, buffers, type, map, light, k);
        } else {
            mesh.emitLit(buffers.getBuffer(type), map, light, k);
        }
    }

    /** Os olhos das cabeças acordadas. */
    void eyes(RenderType type, @Nullable LitMap map, int light) {
        if (posed != null) {
            DragonSkinner.eyes(posed, buffers, type, map, light);
        } else {
            mesh.emitEyes(buffers.getBuffer(type), map, light);
        }
    }
}
