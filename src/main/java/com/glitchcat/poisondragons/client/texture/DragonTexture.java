package com.glitchcat.poisondragons.client.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.jetbrains.annotations.Nullable;

/**
 * Textura procedural de um dragão. Depois de enviada para a placa de vídeo, a cópia da memória comum é liberada. Com
 * shaders ligados, carrega junto o mapa de material (LabPBR) que o {@code ShaderCompat} entrega ao Iris/Oculus — a
 * classe própria é o que permite ao Iris reconhecer estas texturas.
 */
public final class DragonTexture extends DynamicTexture {
    @Nullable
    private NativeImage material;

    /** Só na thread de render. Fica dona das duas imagens. */
    public DragonTexture(NativeImage image, @Nullable NativeImage material) {
        super(image);
        this.setPixels(null);
        this.material = material;
    }

    @Nullable
    public NativeImage material() {
        return material;
    }

    @Override
    public void close() {
        super.close();
        if (material != null) {
            material.close();
            material = null;
        }
    }
}
