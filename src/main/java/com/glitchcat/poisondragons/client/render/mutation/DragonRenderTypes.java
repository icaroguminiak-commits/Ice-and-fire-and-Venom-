package com.glitchcat.poisondragons.client.render.mutation;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.texture.DragonTexture;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;
import com.glitchcat.poisondragons.client.render.RecoloredTexture;
import com.glitchcat.poisondragons.transcend.AscendedLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;


/** Tipos de desenho próprios dos dragões: tentáculos de sculk, halo dos olhos e reflexo do cromado. */
public final class DragonRenderTypes extends RenderStateShard {
    /** Tentáculos e coração (arquivo, para um pacote de recursos poder trocar). */
    static final ResourceLocation TENDRILS = PoisonDragons.id("textures/models/sculkdragon/tendrils.png");
    /** Corais, alga, brânquias e pepinos-do-mar do dragão de água, já coloridos. */
    static final ResourceLocation REEF = PoisonDragons.id("textures/models/waterdragon/reef.png");
    /** Cogumelos e musgo do dragão de veneno, já coloridos. */
    static final ResourceLocation FUNGUS = PoisonDragons.id("textures/models/poisondragon/fungus.png");
    /** Algemas, correntes e pústulas do dragão de bactéria, já coloridas. */
    static final ResourceLocation SHACKLES = PoisonDragons.id("textures/models/bacteriadragon/shackles.png");
    /** Ossos e alma do dragão fantasma, vistos através do corpo. */
    static final ResourceLocation BONES = PoisonDragons.id("textures/models/ghostdragon/bones.png");
    /** Pelagem, fitas, penas e aço do dragão dos ventos. */
    static final ResourceLocation ENDER = PoisonDragons.id("textures/models/enddragon/ender.png");
    static final ResourceLocation COAT = PoisonDragons.id("textures/models/winddragon/coat.png");
    /** Ossos de cristal e minério: uma faixa por material (ver {@code BoneMaterial}). */
    static final ResourceLocation GEMS = PoisonDragons.id("textures/models/dragon/bones.png");

    private static RenderType tendrils;
    private static RenderType tendrilsLight;
    /** Folhas das formas transcendidas, na ordem de {@link AscendedLook}. */
    private static final ResourceLocation[] FORMS = new ResourceLocation[AscendedLook.count()];
    /** Tipos de desenho dos atlas de espécie, na ordem de {@code DragonPhenotype.ATLAS_*} (criados na primeira vez). */
    private static final RenderType[] ATLAS_TYPES = new RenderType[DragonPhenotype.ATLAS_FORMS + FORMS.length];
    private static final RenderType[] ATLAS_LIGHTS = new RenderType[ATLAS_TYPES.length];
    private static RenderType halo;
    private static RenderType chrome;
    private static ResourceLocation environment;
    private static RenderType gems;
    private static RenderType gemsLight;

    private DragonRenderTypes() {
        super("poisondragons", () -> {
        }, () -> {
        });
    }

    /** Luz somada à cena, como {@link RenderType#eyes}, mas sem ordenar as faces: somando, a ordem não muda nada. */
    public static RenderType light(ResourceLocation texture) {
        return RenderType.create("poisondragons_light", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_EYES_SHADER)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }

    /**
     * O corpo translúcido do dragão fantasma, em duas passadas com o mesmo programa: a primeira só grava a profundidade, e
     * a segunda pinta. Assim aparece uma camada de corpo só, sem as caixas de trás umas por cima das outras.
     */
    public static RenderType ghost(ResourceLocation texture, boolean depthOnly) {
        return RenderType.create(depthOnly ? "poisondragons_ghost_depth" : "poisondragons_ghost", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setWriteMaskState(depthOnly ? DEPTH_WRITE : COLOR_DEPTH_WRITE)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(false));
    }

    static RenderType tendrils() {
        if (tendrils == null) {
            tendrils = RenderType.entityCutoutNoCull(TENDRILS);
        }
        return tendrils;
    }

    static RenderType tendrilsLight() {
        if (tendrilsLight == null) {
            tendrilsLight = light(TENDRILS);
        }
        return tendrilsLight;
    }

    /**
     * A textura das peças de atlas: tentáculos do sculk, recife do dragão de água, fungos do de veneno ou algemas do de
     * bactéria, ou a folha da forma transcendida ({@code DragonPhenotype.atlas()}).
     */
    static ResourceLocation atlas(int which) {
        return switch (which) {
            case 1 -> REEF;
            case 2 -> FUNGUS;
            case 3 -> SHACKLES;
            case 4 -> BONES;
            case 5 -> COAT;
            case 6 -> ENDER;
            default -> which >= DragonPhenotype.ATLAS_FORMS ? form(which - DragonPhenotype.ATLAS_FORMS) : TENDRILS;
        };
    }

    private static ResourceLocation form(int look) {
        if (FORMS[look] == null) {
            FORMS[look] = RecoloredTexture.of(AscendedLook.byIndex(look), "textures/models/ascended/");
        }
        return FORMS[look];
    }

    static RenderType atlasType(int which) {
        if (which <= 0 || which >= ATLAS_TYPES.length) {
            return tendrils();
        }
        if (ATLAS_TYPES[which] == null) {
            ATLAS_TYPES[which] = RenderType.entityCutoutNoCull(atlas(which));
        }
        return ATLAS_TYPES[which];
    }

    static RenderType atlasLight(int which) {
        if (which <= 0 || which >= ATLAS_LIGHTS.length) {
            return tendrilsLight();
        }
        if (ATLAS_LIGHTS[which] == null) {
            ATLAS_LIGHTS[which] = light(atlas(which));
        }
        return ATLAS_LIGHTS[which];
    }

    static RenderType gems() {
        if (gems == null) {
            gems = RenderType.entityCutoutNoCull(GEMS);
        }
        return gems;
    }

    static RenderType gemsLight() {
        if (gemsLight == null) {
            gemsLight = light(GEMS);
        }
        return gemsLight;
    }

    /** O ambiente que os metais refletem. */
    static ResourceLocation chromeEnvironment() {
        if (environment == null) {
            environment = register("dynamic/chrome_env", ChromeReflection.environment());
        }
        return environment;
    }

    /** Luz redonda e difusa, somada à cena. */
    static RenderType halo() {
        if (halo == null) {
            int n = 32;
            NativeImage img = new NativeImage(n, n, false);
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    double dx = (x + 0.5) / n * 2 - 1, dy = (y + 0.5) / n * 2 - 1;
                    double d = Math.min(1, Math.sqrt(dx * dx + dy * dy));
                    int v = (int) Math.round(255 * Math.pow(1 - d, 2.2));
                    img.setPixelRGBA(x, y, 0xFF000000 | v << 16 | v << 8 | v);
                }
            }
            ResourceLocation texture = register("dynamic/eye_halo", img);
            halo = RenderType.create("poisondragons_halo", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_EYES_SHADER)
                            .setTextureState(new TextureStateShard(texture, true, false))
                            .setTransparencyState(ADDITIVE_TRANSPARENCY)
                            .setWriteMaskState(COLOR_WRITE)
                            .setCullState(NO_CULL)
                            .createCompositeState(false));
        }
        return halo;
    }

    /** Reflexo do cromado sem shaders: só onde a profundidade é exatamente a do corpo, para respeitar o recorte das asas. */
    static RenderType chrome() {
        if (chrome == null) {
            chrome = RenderType.create("poisondragons_chrome", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                            .setTextureState(new TextureStateShard(chromeEnvironment(), true, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setDepthTestState(EQUAL_DEPTH_TEST)
                            .setWriteMaskState(COLOR_WRITE)
                            .setCullState(NO_CULL)
                            .setLightmapState(LIGHTMAP)
                            .setOverlayState(OVERLAY)
                            .createCompositeState(false));
        }
        return chrome;
    }

    private static ResourceLocation register(String path, NativeImage image) {
        ResourceLocation id = PoisonDragons.id(path);
        DragonTexture texture = new DragonTexture(image, null);
        texture.setFilter(true, false);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        return id;
    }
}
