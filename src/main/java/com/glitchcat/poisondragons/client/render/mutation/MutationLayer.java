package com.glitchcat.poisondragons.client.render.mutation;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.client.compat.ShaderCompat;
import com.glitchcat.poisondragons.client.render.DragonRenderState;
import com.glitchcat.poisondragons.client.texture.ProceduralDragonTextures.Textures;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.genetics.BoneMaterial;
import com.glitchcat.poisondragons.genetics.DragonMorphology;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;
import com.glitchcat.poisondragons.genetics.DragonRank;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jetbrains.annotations.NotNull;

/**
 * O que o genoma acrescenta por cima do corpo já desenhado: chifres, pelos, penas e as outras peças de
 * {@link MorphParts}, o reflexo dos cromados, os olhos, os desenhos que brilham, o corpo aceso dos luminosos, o pulso do
 * sculk e o halo dos olhos fluorescentes. Asas, patas, caudas e cabeças extras não passam por aqui: o
 * {@link MutationRig} as põe no próprio modelo.
 * <p>
 * No jogo comum, a {@link DragonGpu} já desenhou tudo isso junto com o corpo, e aqui só falta o halo dos olhos. Com um
 * pacote de shaders ligado, cada camada é uma passada que lê a mesma {@link DragonMesh}; nas sombras, só as peças sólidas.
 */
public class MutationLayer extends RenderLayer<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> {
    private static final int NO_OVERLAY = OverlayTexture.NO_OVERLAY;

    public MutationLayer(RenderLayerParent<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> parent) {
        super(parent);
    }

    @Override
    public void render(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, EntityDragonBase dragon, float limbSwing,
                       float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(this.getParentModel() instanceof TabulaModel model)) {
            return;
        }
        DragonRenderState state = MutationRig.state(model);
        Textures tex = state == null ? null : state.textures(dragon);
        if (tex == null) {
            return;
        }
        MutationRig rig = MutationRig.of(model);
        boolean eyesOpen = tex.eyes != null && dragon.shouldRenderEyes();
        if (!rig.drawnByGpu()) {
            this.layers(pose, buffers, light, dragon, state, tex, rig, eyesOpen, ageInTicks);
        }
        if (eyesOpen && !ShaderCompat.shadowPass()) {
            DragonSkeleton skeleton = DragonSkeleton.of(rig);
            if (skeleton.spots() > 0) {
                halos(skeleton, pose, buffers.getBuffer(DragonRenderTypes.halo()), light, state.phenotype,
                        ageInTicks + dragon.getId() * 13.7F);
            }
        }
    }

    /** Uma passada por camada, com os programas do jogo ou do pacote de shaders. */
    private void layers(PoseStack pose, MultiBufferSource buffers, int light, EntityDragonBase dragon, DragonRenderState state, Textures tex,
                        MutationRig rig, boolean eyesOpen, float ageInTicks) {
        DragonMorphology m = state.morphology;
        DragonMesh mesh = DragonMesh.of(rig, pose);
        int overlay = LivingEntityRenderer.getOverlayCoords(dragon, 0.0F);
        int sculk = state.sculkLight();
        boolean metal = state.metalByShaders();

        boolean ghost = rig.ghostPending() && tex.ghostBody != null && tex.ghostDepth != null;
        if (ghost) {
            if (ShaderCompat.shadowPass()) {
                return; // fantasma não tem sombra
            }
            // primeiro o que se vê através do corpo, depois a profundidade do corpo, depois o corpo
            int lit = spectralLight(light);
            atlas(mesh, buffers, state, lit, overlay, sculk);
            VertexConsumer depth = buffers.getBuffer(tex.ghostDepth);
            mesh.emitBody(depth, lit, overlay, 1F, 1F, 1F, 1F);
            mesh.emit(mesh.pieces, depth, lit, overlay, 1F, 1F, 1F);
            mesh.emit(mesh.tips, depth, lit, overlay, 1F, 1F, 1F);
            VertexConsumer vc = buffers.getBuffer(tex.ghostBody);
            mesh.emitBody(vc, lit, overlay, 1F, 1F, 1F, 1F);
            mesh.emit(mesh.pieces, vc, lit, overlay, 1F, 1F, 1F);
            mesh.emit(mesh.tips, vc, lit, overlay, 1F, 1F, 1F);
        } else if (mesh.pieces.size > 0 || mesh.tips.size > 0) {
            VertexConsumer vc = buffers.getBuffer(tex.bodyType);
            if (metal) {
                mesh.emitMetal(mesh.pieces, vc, light, overlay);
                mesh.emitMetal(mesh.tips, vc, light, overlay);
            } else {
                mesh.emit(mesh.pieces, vc, light, overlay, 1F, 1F, 1F);
                mesh.emit(mesh.tips, vc, light, overlay, 1F, 1F, 1F);
            }
        }
        if (!ghost) {
            atlas(mesh, buffers, state, light, overlay, sculk);
        }
        if (m.crystalBones()) {
            gems(mesh, mesh.gems, 0xFFFFFF, buffers, light, overlay, dragon, state, ageInTicks);
            gems(mesh, mesh.gemsTinted, state.phenotype.boneTint(), buffers, light, overlay, dragon, state, ageInTicks);
        }
        if (ShaderCompat.shadowPass()) {
            return;
        }
        if (tex.matte != null) {
            if (!metal) {
                ChromeReflection.overlay(mesh, buffers, state.phenotype.primary(), light, overlay);
            }
            mesh.emitBody(buffers.getBuffer(tex.matte), light, overlay, 1F, 1F, 1F, 1F);
        }
        if (eyesOpen && mesh.hasAsleepHead()) {
            Textures closed = state.textures(dragon, true);
            if (closed != null && closed != tex) {
                if (metal) {
                    mesh.emitMetalAsleepHeads(buffers.getBuffer(closed.bodyType), light, overlay);
                } else {
                    mesh.emitHeads(buffers.getBuffer(closed.bodyType), true, light, overlay);
                }
                if (closed.matte != null) {
                    mesh.emitHeads(buffers.getBuffer(closed.matte), true, light, overlay);
                }
            }
        }
        float alive = dragon.isModelDead() ? 0.25F : 1F;
        float pulse = pulse(state, ageInTicks + dragon.getId() * 13.7F) * alive;
        if (tex.glow != null) {
            float k = pulses(state) ? pulse : alive;
            mesh.emitLit(buffers.getBuffer(tex.glow), tex.litGlow, light, k);
        }
        if (mesh.tendrilsLit.size > 0 && !ghost) {
            mesh.emit(mesh.tendrilsLit, buffers.getBuffer(DragonRenderTypes.atlasLight(state.phenotype.atlas())), light, NO_OVERLAY,
                    red(sculk) * pulse, green(sculk) * pulse, blue(sculk) * pulse);
        }
        float lum = (m.luminous() <= 0 ? 0F : m.luminous() == 1 ? 0.26F : 0.5F) * alive;
        float tips = lum + (m.glowingTips() ? alive : 0F);
        if (lum > 0F || tips > 0F && mesh.tips.size > 0) {
            VertexConsumer vc = buffers.getBuffer(tex.bodyLight);
            if (lum > 0F) {
                mesh.emitBody(vc, light, NO_OVERLAY, lum, lum, lum, 1F);
                mesh.emit(mesh.pieces, vc, light, NO_OVERLAY, lum, lum, lum);
            }
            mesh.emit(mesh.tips, vc, light, NO_OVERLAY, Math.min(1F, tips), Math.min(1F, tips), Math.min(1F, tips));
        }
        if (eyesOpen) {
            mesh.emitEyes(buffers.getBuffer(tex.eyes), tex.litEyes, light);
        }
    }

    /** As peças próprias da espécie, com a textura delas. */
    private static void atlas(DragonMesh mesh, MultiBufferSource buffers, DragonRenderState state, int light, int overlay, int tint) {
        if (mesh.tendrils.size > 0 || mesh.tendrilsLit.size > 0) {
            VertexConsumer vc = buffers.getBuffer(DragonRenderTypes.atlasType(state.phenotype.atlas()));
            mesh.emit(mesh.tendrils, vc, light, overlay, red(tint), green(tint), blue(tint));
            mesh.emit(mesh.tendrilsLit, vc, state.phenotype.ghostly() ? LightTexture.FULL_BRIGHT : light, overlay, red(tint), green(tint), blue(tint));
        }
    }

    /** O dragão fantasma tem luz própria: no escuro, é como se houvesse uma lanterna de almas dentro dele. */
    static int spectralLight(int light) {
        return LightTexture.pack(Math.max(LightTexture.block(light), 12), LightTexture.sky(light));
    }

    /** Chifres e espinhos cristalizados, com a textura dos materiais. */
    private static void gems(DragonMesh mesh, DragonMesh.Section section, int tint, MultiBufferSource buffers, int light, int overlay,
                             EntityDragonBase dragon, DragonRenderState state, float ageInTicks) {
        if (section.size == 0) {
            return;
        }
        float r = red(tint), g = green(tint), b = blue(tint);
        boolean shadow = ShaderCompat.shadowPass();
        boolean metal = state.morphology.metalBones() && !shadow;
        VertexConsumer vc = buffers.getBuffer(DragonRenderTypes.gems());
        if (metal && ShaderCompat.shadersOn()) {
            mesh.emitMetalGems(section, vc, light, overlay, r, g, b, true);
        } else {
            mesh.emit(section, vc, light, overlay, r, g, b);
            if (metal) {
                ChromeReflection.overlay(section, buffers, state.phenotype.horn(), light, overlay);
            }
        }
        float glow = boneGlow(state.morphology, dragon, ageInTicks);
        if (glow > 0F && !shadow) {
            VertexConsumer lit = buffers.getBuffer(DragonRenderTypes.gemsLight());
            if (metal && ShaderCompat.shadersOn()) {
                mesh.emitMetalGems(section, lit, light, NO_OVERLAY, r * glow, g * glow, b * glow, false);
            } else {
                mesh.emit(section, lit, light, NO_OVERLAY, r * glow, g * glow, b * glow);
            }
        }
    }

    /**
     * Quanto os cristais brilham agora: uma respiração lenta, quase apagada num dragão morto. Drusas de ametista sem o gene
     * dos ossos luminosos brilham de leve, como o aglomerado do jogo.
     */
    static float boneGlow(DragonMorphology m, EntityDragonBase dragon, float ageInTicks) {
        if (!m.glowingBones()) {
            return m.boneShare(BoneMaterial.AMETHYST) >= 1F ? (dragon.isModelDead() ? 0.05F : 0.2F) : 0F;
        }
        return (0.78F + 0.14F * (float) Math.sin(ageInTicks * 0.06F + dragon.getId())) * (dragon.isModelDead() ? 0.25F : 1F);
    }

    /** Se a máscara de brilho do corpo pulsa (sculk ou veias) em vez de ficar acesa. */
    static boolean pulses(DragonRenderState state) {
        return state.morphology.covering().sculk() || state.phenotype.veins() || state.phenotype.ender() || state.phenotype.form() != null;
    }

    /**
     * O brilho do sculk sobe e desce devagar, como o coração do Warden: uma batida dupla a cada quatro segundos. As veias
     * de peçonha e de mutagênico batem como um coração de verdade, mais rápido (uma vez por segundo e meio) e mais fundo:
     * apagam quase de todo entre uma batida e outra.
     */
    static float pulse(DragonRenderState state, float t) {
        if (state.phenotype.form() != null) {
            return pulse(state.phenotype.form(), t);
        }
        if (state.morphology.covering().sculk()) {
            float beat = (t % 80F) / 80F;
            float first = (float) Math.exp(-Math.pow((beat - 0.15F) * 9F, 2));
            float second = (float) Math.exp(-Math.pow((beat - 0.40F) * 9F, 2));
            return 0.5F + 0.5F * Math.max(first, second * 0.8F);
        }
        if (state.phenotype.veins()) {
            float beat = (t % 30F) / 30F;
            float lub = (float) Math.exp(-Math.pow((beat - 0.12F) * 11F, 2));
            float dub = (float) Math.exp(-Math.pow((beat - 0.34F) * 11F, 2));
            return 0.22F + 0.78F * Math.max(lub, dub * 0.7F);
        }
        if (state.phenotype.ender()) {
            // as estrelas cintilam sem ritmo
            return 0.74F + 0.16F * (float) Math.sin(t * 0.06F) + 0.10F * (float) Math.sin(t * 0.23F + 1.3F);
        }
        return 1F;
    }

    /** Cada forma transcendida acende a seu modo. */
    public static float pulse(Ascension form, float t) {
        return switch (form) {
            // a lava respira
            case MAGMA -> 0.78F + 0.16F * (float) Math.sin(t * 0.07F) + 0.06F * (float) Math.sin(t * 0.31F);
            case PERMAFROST -> 0.6F + 0.15F * (float) Math.sin(t * 0.035F);
            // relâmpagos: quase apagado, com clarões que não se repetem
            case STORM -> {
                float cell = (float) Math.floor(t / 7F);
                float dice = (float) Math.abs(Math.sin(cell * 12.9898F) * 43758.547F) % 1F;
                float fade = 1F - (t / 7F - cell);
                yield 0.42F + (dice > 0.62F ? 0.58F * fade * ((int) t % 3 == 1 ? 0.55F : 1F) : 0.08F * (float) Math.sin(t * 0.9F));
            }
            case DECAY -> 0.45F + 0.25F * (float) Math.sin(t * 0.05F);
            // falha: quase sempre aceso, com cortes secos
            case ETHER -> {
                float dice = (float) Math.abs(Math.sin(Math.floor(t / 4F) * 78.233F) * 24634.63F) % 1F;
                yield dice > 0.93F ? 0.3F : 0.86F + 0.12F * (float) Math.sin(t * 0.11F);
            }
            case ABYSSAL -> 0.66F + 0.32F * (float) Math.sin(t * 0.045F);
            // um coração lento e pesado
            case PHYREXIAN -> {
                float beat = (t % 46F) / 46F;
                yield 0.3F + 0.7F * (float) Math.exp(-Math.pow((beat - 0.2F) * 7F, 2));
            }
            // uma respiração longa
            case TORNADO -> 0.7F + 0.22F * (float) Math.sin(t * 0.055F) + 0.05F * (float) Math.sin(t * 0.21F);
            // o vazio não respira: um branco parado, que treme de vez em quando
            case VOID -> 0.88F + 0.07F * (float) Math.sin(t * 0.03F) - ((int) (t / 3F) * 7919 % 53 == 0 ? 0.35F : 0F);
            case HOLLOW -> 0.76F + 0.14F * (float) Math.sin(t * 0.23F) + 0.1F * (float) Math.sin(t * 0.57F);
        };
    }

    /**
     * A luz em volta dos olhos: o halo dos fluorescentes e a aura espectral das categorias genéticas, que escorre para trás
     * da cabeça em farrapos.
     */
    private static void halos(DragonSkeleton skeleton, PoseStack pose, VertexConsumer vc, int light, DragonPhenotype ph, float t) {
        for (int i = 0; i < skeleton.spots(); i++) {
            if (ph.neonEyes()) {
                DragonMesh.Spot s = DragonMesh.spot(skeleton, i, pose);
                glow(s, vc, light, 1.9F, s.color, 0.75F);
            }
            if (ph.rank() == DragonRank.NONE) {
                continue;
            }
            int aura = ph.rank().aura;
            float beat = 0.88F + 0.12F * (float) Math.sin(t * 0.11F);
            glow(DragonMesh.spot(skeleton, i, pose), vc, light, 1.5F, aura, beat);
            glow(DragonMesh.spot(skeleton, i, pose, 0F, -0.2F, 0.4F), vc, light, 3.4F, aura, 0.55F * beat);
            float side = Math.signum(skeleton.spot(i).x());
            for (int k = 0; k < WISPS; k++) {
                float life = (t * 0.028F + k / (float) WISPS + i * 0.37F) % 1F;
                float wave = (float) Math.sin(t * 0.13F + k * 2.1F + i) * 0.5F * life;
                glow(DragonMesh.spot(skeleton, i, pose, side * (0.2F + 1.1F * life), -0.3F - 2.6F * life + wave, 0.5F + 6.0F * life),
                        vc, light, 1.9F - 1.1F * life, aura, 0.8F * (float) Math.sin(Math.PI * Math.min(1F, life * 1.15F + 0.08F)));
            }
        }
    }

    /** Farrapos da aura de cada olho. */
    private static final int WISPS = 5;

    /** Um quadrado de luz difusa virado para a câmera. */
    private static void glow(DragonMesh.Spot s, VertexConsumer vc, int light, float size, int color, float power) {
        if (power <= 0.01F) {
            return;
        }
        float r = s.scale * size / 16F;
        // um pouco à frente do olho, para o halo não entrar na cabeça
        float d = (float) Math.sqrt(s.x * s.x + s.y * s.y + s.z * s.z);
        float k = d > 1.0E-3F ? Math.max(0.5F, 1F - s.scale * 0.8F / 16F / d) : 1F;
        float x = s.x * k, y = s.y * k, z = s.z * k;
        float cr = red(color) * power, cg = green(color) * power, cb = blue(color) * power;
        vc.vertex(x - r, y - r, z, cr, cg, cb, 1F, 0F, 1F, NO_OVERLAY, light, 0F, 0F, 1F);
        vc.vertex(x + r, y - r, z, cr, cg, cb, 1F, 1F, 1F, NO_OVERLAY, light, 0F, 0F, 1F);
        vc.vertex(x + r, y + r, z, cr, cg, cb, 1F, 1F, 0F, NO_OVERLAY, light, 0F, 0F, 1F);
        vc.vertex(x - r, y + r, z, cr, cg, cb, 1F, 0F, 0F, NO_OVERLAY, light, 0F, 0F, 1F);
    }

    private static float red(int rgb) {
        return (rgb >> 16 & 255) / 255F;
    }

    private static float green(int rgb) {
        return (rgb >> 8 & 255) / 255F;
    }

    private static float blue(int rgb) {
        return (rgb & 255) / 255F;
    }
}
