package com.glitchcat.poisondragons.client.gear;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SÓ CLIENTE. O reflexo do aço dracônico: o mesmo desenho do brilho de encantamento (mesmos programas, então os pacotes de
 * shaders o reconhecem), com uma textura mais apagada e da cor do elemento. Um tipo por textura, em itens e em armaduras.
 */
public final class GearRenderTypes extends RenderStateShard {
    private static final Map<String, RenderType> ITEMS = new LinkedHashMap<>(), ARMOR = new LinkedHashMap<>(), AURAS = new LinkedHashMap<>(), SHADED_AURAS = new LinkedHashMap<>();

    static {
        for (GearLook.Element e : GearLook.Element.values()) {
            add(e.id);
        }
        for (Ascension f : Ascension.values()) {
            add(f.id);
        }
    }

    private GearRenderTypes() {
        super("poisondragons_gear", () -> {
        }, () -> {
        });
    }

    private static void add(String id) {
        AURAS.put(id, aura("poisondragons_aura_" + id, id, RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER, COLOR_WRITE));
        SHADED_AURAS.put(id, aura("poisondragons_aura_shaded_" + id, id, RENDERTYPE_ENTITY_TRANSLUCENT_SHADER, COLOR_DEPTH_WRITE));
        TextureStateShard texture = new TextureStateShard(PoisonDragons.id("textures/misc/sheen_" + id + ".png"), true, false);
        ITEMS.put(id, RenderType.create("poisondragons_sheen_" + id, DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 256, false, false,
                RenderType.CompositeState.builder().setShaderState(RENDERTYPE_GLINT_SHADER).setTextureState(texture).setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL).setDepthTestState(EQUAL_DEPTH_TEST).setTransparencyState(GLINT_TRANSPARENCY).setTexturingState(GLINT_TEXTURING)
                        .createCompositeState(false)));
        ARMOR.put(id, RenderType.create("poisondragons_armor_sheen_" + id, DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, 256, false, false,
                RenderType.CompositeState.builder().setShaderState(RENDERTYPE_ARMOR_ENTITY_GLINT_SHADER).setTextureState(texture).setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL).setDepthTestState(EQUAL_DEPTH_TEST).setTransparencyState(GLINT_TRANSPARENCY).setTexturingState(ENTITY_GLINT_TEXTURING)
                        .setLayeringState(VIEW_OFFSET_Z_LAYERING).createCompositeState(false)));
    }

    public static RenderType item(GearLook look) {
        return ITEMS.get(look.sheen());
    }

    private static RenderType aura(String name, String id, ShaderStateShard shader, WriteMaskStateShard write) {
        return RenderType.create(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false,
                RenderType.CompositeState.builder().setShaderState(shader)
                        .setTextureState(new TextureStateShard(PoisonDragons.id("textures/misc/aura_" + id + ".png"), false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(write).setOverlayState(OVERLAY)
                        .setLightmapState(LIGHTMAP).createCompositeState(false));
    }

    /**
     * A aura animada das espadas ({@link SwordAura}). Com um pacote de shaders ela não vai como emissiva: ele estoura a luz e as
     * auras escuras (Vazio, sculk) sairiam brancas. E ela grava a profundidade, senão as nuvens do pacote passam por cima.
     */
    public static RenderType aura(GearLook look, boolean shaders) {
        return (shaders ? SHADED_AURAS : AURAS).get(look.sheen());
    }

    public static Collection<RenderType> auras() {
        java.util.List<RenderType> all = new java.util.ArrayList<>(AURAS.values());
        all.addAll(SHADED_AURAS.values());
        return all;
    }

    public static RenderType armor(GearLook look) {
        return ARMOR.get(look.sheen());
    }

    /** Os que precisam de lugar próprio na fila de desenho, para sair depois do item que cobrem. */
    public static Collection<RenderType> items() {
        return ITEMS.values();
    }

    public static Collection<RenderType> armors() {
        return ARMOR.values();
    }

    /** Os veios acesos da Liga. */
    public static RenderType glow(Ascension form, boolean legs) {
        return RenderType.entityTranslucentEmissive(GLOW[form.ordinal() * 2 + (legs ? 1 : 0)], false);
    }

    private static final ResourceLocation[] GLOW = new ResourceLocation[Ascension.values().length * 2];

    static {
        for (Ascension f : Ascension.values()) {
            GLOW[f.ordinal() * 2] = PoisonDragons.id("textures/models/armor/transcendence_alloy_" + f.id + "_glow.png");
            GLOW[f.ordinal() * 2 + 1] = PoisonDragons.id("textures/models/armor/transcendence_alloy_" + f.id + "_legs_glow.png");
        }
    }
}
