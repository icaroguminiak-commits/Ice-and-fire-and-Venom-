package com.glitchcat.poisondragons.client.render;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.transcend.AscendedLook;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Uma textura de forma transcendida noutra coloração: a mesma imagem, com cada cor trocada pela que o {@link AscendedLook}
 * manda. Feita ao carregar, e refeita com os pacotes de recursos; depois é uma textura comum, sem custo por quadro.
 */
public final class RecoloredTexture extends SimpleTexture {
    private final AscendedLook look;

    private RecoloredTexture(ResourceLocation source, AscendedLook look) {
        super(source);
        this.look = look;
    }

    /** {@code pasta/<forma>.png} na coloração pedida; a primeira usa o próprio arquivo. Na thread de desenho. */
    public static ResourceLocation of(AscendedLook look, String folder) {
        ResourceLocation source = PoisonDragons.id(folder + look.form.id + ".png");
        if (look.variant == 0) {
            return source;
        }
        ResourceLocation id = PoisonDragons.id(folder + look.form.id + "_" + look.variant + ".png");
        Minecraft.getInstance().getTextureManager().register(id, new RecoloredTexture(source, look));
        return id;
    }

    @Override
    public void load(@NotNull ResourceManager resources) throws IOException {
        NativeImage image;
        try (InputStream in = resources.getResourceOrThrow(this.location).open()) {
            image = NativeImage.read(in);
        }
        Map<Integer, Integer> known = new HashMap<>();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int abgr = image.getPixelRGBA(x, y);
                if (abgr >>> 24 != 0) {
                    image.setPixelRGBA(x, y, known.computeIfAbsent(abgr, c -> {
                        int rgb = this.look.map((c & 255) << 16 | c & 0xFF00 | c >> 16 & 255);
                        return c & 0xFF000000 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255;
                    }));
                }
            }
        }
        if (RenderSystem.isOnRenderThreadOrInit()) {
            this.upload(image);
        } else {
            RenderSystem.recordRenderCall(() -> this.upload(image));
        }
    }

    private void upload(NativeImage image) {
        TextureUtil.prepareImage(this.getId(), 0, image.getWidth(), image.getHeight());
        image.upload(0, 0, 0, 0, 0, image.getWidth(), image.getHeight(), false, false, false, true);
    }
}
