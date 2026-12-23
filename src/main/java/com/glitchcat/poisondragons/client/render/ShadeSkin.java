package com.glitchcat.poisondragons.client.render;

import com.glitchcat.poisondragons.PoisonDragons;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import org.lwjgl.opengl.GL11;
import java.util.LinkedHashMap;
import java.util.Map;
import com.glitchcat.poisondragons.transcend.EntityVoidShade;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

/**
 * A skin de quem virou sombra. Se o jogador ainda está no servidor, é exatamente a que o jogo mostra nele (vale também para
 * mods que trocam skins); se já saiu, ela vem do perfil guardado na sombra. Até a textura chegar, é a skin padrão dele.
 */
final class ShadeSkin {
    ResourceLocation texture;
    boolean slim;
    /** Cópias escuras das skins, da mais antiga para a mais nova. */
    private static final Map<ResourceLocation, Shadow> SHADOWS = new LinkedHashMap<>(16, 0.75F, true);
    private static final int MAX_SHADOWS = 32;

    /** A cópia, e quando reler a original: ela pode ainda estar chegando da internet. */
    private static final class Shadow {
        final ResourceLocation id;
        int reads;
        long next;

        Shadow(ResourceLocation id) {
            this.id = id;
        }
    }

    /**
     * A skin como sombra: quase sem cor e quase preta, mas com os claros e escuros dela, para se reconhecer o cabelo, o rosto e
     * a roupa. É lida da placa de vídeo, então vale para qualquer skin que o jogo consiga mostrar.
     */
    ResourceLocation shadow() {
        Shadow shadow = SHADOWS.get(this.texture);
        if (shadow == null) {
            if (SHADOWS.size() >= MAX_SHADOWS) {
                ResourceLocation oldest = SHADOWS.keySet().iterator().next();
                Minecraft.getInstance().getTextureManager().release(SHADOWS.remove(oldest).id);
            }
            shadow = new Shadow(PoisonDragons.id("dynamic/shade/" + Integer.toHexString(this.texture.toString().hashCode())));
            SHADOWS.put(this.texture, shadow);
        }
        long now = Util.getMillis();
        if (shadow.reads < 5 && now >= shadow.next) {
            shadow.next = now + 400L * ++shadow.reads * shadow.reads;
            darken(this.texture, shadow.id);
        }
        return shadow.id;
    }

    private static void darken(ResourceLocation from, ResourceLocation to) {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        int before = GlStateManager._getInteger(GL11.GL_TEXTURE_BINDING_2D);
        RenderSystem.bindTexture(textures.getTexture(from).getId());
        int w = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int h = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (w <= 0 || h <= 0 || w > 2048 || h > 2048) {
            w = h = 1;
        }
        NativeImage image = new NativeImage(w, h, false);
        image.downloadTexture(0, false);
        RenderSystem.bindTexture(before);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = image.getPixelRGBA(x, y); // ABGR
                float r = (c & 255) / 255F, g = (c >> 8 & 255) / 255F, b = (c >> 16 & 255) / 255F;
                float lum = 0.3F * r + 0.59F * g + 0.11F * b;
                int dr = shade(lum, r, 0.90F), dg = shade(lum, g, 0.86F), db = shade(lum, b, 1.12F);
                image.setPixelRGBA(x, y, c & 0xFF000000 | db << 16 | dg << 8 | dr);
            }
        }
        textures.register(to, new DynamicTexture(image));
    }

    private static int shade(float lum, float channel, float tone) {
        float v = lum + (channel - lum) * 0.3F;
        return Math.min(255, Math.round(255F * tone * (0.035F + 0.34F * v * (0.7F + 0.3F * v))));
    }

    private ShadeSkin(ResourceLocation texture, boolean slim) {
        this.texture = texture;
        this.slim = slim;
    }

    static ShadeSkin of(EntityVoidShade shade, GameProfile who) {
        ShadeSkin skin = shade.skin instanceof ShadeSkin known ? known : null;
        if (skin == null) {
            skin = new ShadeSkin(DefaultPlayerSkin.getDefaultSkin(who.getId()), "slim".equals(DefaultPlayerSkin.getSkinModelName(who.getId())));
            shade.skin = skin;
            if (online(who) == null) {
                ShadeSkin loading = skin;
                Minecraft.getInstance().getSkinManager().registerSkins(who, (type, at, texture) -> {
                    if (type == MinecraftProfileTexture.Type.SKIN) {
                        loading.texture = at;
                        loading.slim = "slim".equals(texture.getMetadata("model"));
                    }
                }, false);
            }
        }
        PlayerInfo online = online(who);
        if (online != null) {
            skin.texture = online.getSkinLocation();
            skin.slim = "slim".equals(online.getModelName());
        }
        return skin;
    }

    private static PlayerInfo online(GameProfile who) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null || who.getId() == null ? null : connection.getPlayerInfo(who.getId());
    }
}
