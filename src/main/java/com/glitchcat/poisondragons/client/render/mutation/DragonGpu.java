package com.glitchcat.poisondragons.client.render.mutation;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.PDClientConfig;
import com.glitchcat.poisondragons.client.compat.ShaderCompat;
import com.glitchcat.poisondragons.client.render.DragonRenderState;
import com.glitchcat.poisondragons.client.texture.ProceduralDragonTextures.Textures;
import com.glitchcat.poisondragons.genetics.DragonMorphology;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.AbstractUniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL31;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.Iterator;

/**
 * Desenha um dragão inteiro (corpo, peças das mutações, cromado, brilhos e olhos) num único desenho da placa de vídeo. A
 * malha de cada forma de corpo é enviada uma vez e fica guardada; por quadro, só vão as matrizes das partes. Um dragão com
 * três cabeças, oito patas e nove caudas custa quase o mesmo que um comum.
 * <p>
 * Com um pacote de shaders ligado os programas são os do pacote: a pose vem da {@link DragonSkinner}. Se a placa não aceitar
 * o programa {@code poisondragons:dragon}, quem desenha é a {@link DragonMesh}.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DragonGpu {
    /** Partes que cabem em {@code Bones} (dragon.vsh). */
    private static final int MAX_BONES = 1000;
    static final int BONE_BYTES = 48;
    private static final int BINDING = 11;
    private static final int MAX_MESHES = 48;
    private static final long IDLE_NANOS = 10_000_000_000L;
    private static final ResourceLocation GEMS = DragonRenderTypes.GEMS;

    @Nullable
    private static ShaderInstance shader;
    private static AbstractUniform root, rootNormal, lightOverlay, heads, bodyOnly, glow, chrome, gem, gemMetal, tint, ghost;
    private static int boneBuffer;
    private static ByteBuffer boneData;

    private static final class Mesh {
        final VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        long lastUsed;
    }

    /** Malhas por forma ({@link DragonSkeleton#shape}), da usada há mais tempo para a mais recente. */
    private static final Long2ObjectLinkedOpenHashMap<Mesh> MESHES = new Long2ObjectLinkedOpenHashMap<>();
    private static BufferBuilder builder;

    private DragonGpu() {
    }

    @SubscribeEvent
    public static void register(RegisterShadersEvent event) {
        shader = null;
        if (GL11.glGetInteger(GL31.GL_MAX_UNIFORM_BLOCK_SIZE) < MAX_BONES * BONE_BYTES) {
            PoisonDragons.LOGGER.info("Placa de vídeo sem espaço para o desenho rápido dos dragões: usando o comum");
            return;
        }
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), PoisonDragons.id("dragon"), DefaultVertexFormat.NEW_ENTITY),
                    DragonGpu::loaded);
        } catch (Exception e) {
            PoisonDragons.LOGGER.warn("Desenho rápido dos dragões indisponível, usando o comum: {}", e.toString());
        }
    }

    private static void loaded(ShaderInstance made) {
        int block = GL31.glGetUniformBlockIndex(made.getId(), "Bones");
        if (block == GL31.GL_INVALID_INDEX) {
            PoisonDragons.LOGGER.warn("Desenho rápido dos dragões indisponível: bloco de matrizes não encontrado");
            return;
        }
        GL31.glUniformBlockBinding(made.getId(), block, BINDING);
        root = made.safeGetUniform("Root");
        rootNormal = made.safeGetUniform("RootNormal");
        lightOverlay = made.safeGetUniform("LightOverlay");
        heads = made.safeGetUniform("Heads");
        bodyOnly = made.safeGetUniform("BodyOnly");
        glow = made.safeGetUniform("Glow");
        chrome = made.safeGetUniform("Chrome");
        gem = made.safeGetUniform("Gem");
        gemMetal = made.safeGetUniform("GemMetal");
        tint = made.safeGetUniform("Tint");
        ghost = made.safeGetUniform("Ghost");
        shader = made;
    }

    static boolean ready() {
        return shader != null && PDClientConfig.FAST_DRAGONS.get() && !ShaderCompat.shadersOn();
    }

    /** Esquece as malhas (os modelos são recriados na recarga de recursos). */
    static void clear() {
        MESHES.values().forEach(m -> m.buffer.close());
        MESHES.clear();
    }

    /**
     * O dragão completo, menos o halo dos olhos fluorescentes.
     *
     * @return false se este dragão precisa do caminho comum
     */
    static boolean dragon(MutationRig rig, PoseStack pose, EntityDragonBase dragon, DragonRenderState state, float ageInTicks, int light, int overlay) {
        Textures tex = state.textures(dragon);
        if (tex == null) {
            return false;
        }
        DragonSkeleton skeleton = DragonSkeleton.of(rig);
        Mesh mesh = mesh(skeleton);
        if (mesh == null) {
            return false;
        }
        DragonMorphology m = state.morphology;
        boolean eyes = tex.eyesTexture != null && dragon.shouldRenderEyes();
        int asleep = eyes ? skeleton.asleep() : 0;
        Textures closed = asleep == 0 ? tex : state.textures(dragon, true);
        if (closed == null) {
            closed = tex;
        }
        float alive = dragon.isModelDead() ? 0.25F : 1F;
        float pulse = MutationLayer.pulse(state, ageInTicks + dragon.getId() * 13.7F) * alive;
        boolean spectral = state.phenotype.ghostly();
        int sculk = state.sculkLight();
        int metal = state.phenotype.primary();

        bind(0, tex.bodyTexture);
        bind(3, tex.glowTexture);
        bind(4, tex.matteTexture);
        bind(5, tex.eyesTexture);
        bind(7, closed.bodyTexture);
        bind(8, closed.matteTexture);
        RenderSystem.setShaderTexture(9, DragonRenderTypes.atlas(state.phenotype.atlas()));
        RenderSystem.setShaderTexture(10, GEMS);
        heads.set(asleep, eyes ? 1 : 0);
        glow.set(tex.glowTexture == null ? 0F : MutationLayer.pulses(state) ? pulse : alive,
                ((m.luminous() <= 0 ? 0F : m.luminous() == 1 ? 0.26F : 0.5F) + (spectral ? spectralGlow(ageInTicks, dragon) : 0F)) * alive, m.glowingTips() ? alive : 0F, pulse);
        tint.set((sculk >> 16 & 255) / 255F, (sculk >> 8 & 255) / 255F, (sculk & 255) / 255F, 1F);
        if (tex.matteTexture != null) {
            RenderSystem.setShaderTexture(6, DragonRenderTypes.chromeEnvironment());
            chrome.set(ChromeReflection.metal(metal >> 16), ChromeReflection.metal(metal >> 8), ChromeReflection.metal(metal), ChromeReflection.ALPHA);
        } else {
            chrome.set(1F, 1F, 1F, 0F);
        }
        int bone = state.phenotype.boneTint();
        gem.set((bone >> 16 & 255) / 255F, (bone >> 8 & 255) / 255F, (bone & 255) / 255F, MutationLayer.boneGlow(m, dragon, ageInTicks));
        gemMetal.set(m.metallicBones() ? 1F : 0F);
        if (m.crystalBones()) {
            RenderSystem.setShaderTexture(6, DragonRenderTypes.chromeEnvironment());
        }
        bodyOnly.set(0);
        draw(skeleton, mesh, pose, spectral ? MutationLayer.spectralLight(light) : light, overlay, spectral);
        return true;
    }

    /** O fantasma acende e apaga devagar, cada um no seu tempo. */
    private static float spectralGlow(float ageInTicks, EntityDragonBase dragon) {
        return 0.22F + 0.10F * (float) Math.sin(ageInTicks * 0.05F + dragon.getId() * 1.7F);
    }

    /** Só o corpo com outra textura, por cima do dragão já desenhado (armaduras). */
    static boolean cover(MutationRig rig, PoseStack pose, AbstractTexture texture, int light, int overlay) {
        DragonSkeleton skeleton = DragonSkeleton.of(rig);
        Mesh mesh = mesh(skeleton);
        if (mesh == null) {
            return false;
        }
        bind(0, texture);
        heads.set(0, 0);
        glow.set(0F, 0F, 0F, 0F);
        chrome.set(1F, 1F, 1F, 0F);
        bodyOnly.set(1);
        draw(skeleton, mesh, pose, light, overlay, false);
        return true;
    }

    private static void bind(int unit, @Nullable AbstractTexture texture) {
        RenderSystem.setShaderTexture(unit, texture == null ? 0 : texture.getId());
    }

    private static void draw(DragonSkeleton skeleton, Mesh mesh, PoseStack pose, int light, int overlay, boolean spectral) {
        GameRenderer game = Minecraft.getInstance().gameRenderer;
        game.lightTexture().turnOnLightLayer();
        game.overlayTexture().setupOverlayColor();
        root.set(pose.last().pose());
        rootNormal.set(pose.last().normal());
        lightOverlay.set(light & 0xFFFF, light >>> 16, overlay & 0xFFFF, overlay >>> 16);
        bones(skeleton);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        mesh.buffer.bind();
        if (spectral) {
            // ossos e alma; depois a profundidade do corpo; por fim o corpo translúcido, uma camada só
            pass(mesh, 1F);
            RenderSystem.colorMask(false, false, false, false);
            pass(mesh, 2F);
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            pass(mesh, 2F);
            RenderSystem.disableBlend();
        } else {
            pass(mesh, 0F);
        }
        VertexBuffer.unbind();
        GL31.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, BINDING, 0);
        RenderSystem.enableCull();
        game.overlayTexture().teardownOverlayColor();
        game.lightTexture().turnOffLightLayer();
    }

    /** @param mode 0 = tudo, opaco; 1 = só o que fica dentro do fantasma; 2 = só o corpo dele */
    private static void pass(Mesh mesh, float mode) {
        ghost.set(mode, 0.95F, 0.38F, 0.55F);
        mesh.buffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
    }

    /** As matrizes deste quadro, três linhas por parte. */
    private static void bones(DragonSkeleton skeleton) {
        if (boneBuffer == 0) {
            boneBuffer = GlStateManager._glGenBuffers();
            boneData = MemoryUtil.memAlloc(MAX_BONES * BONE_BYTES);
        }
        int n = skeleton.bones();
        write(skeleton, MemoryUtil.memAddress(boneData));
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, boneBuffer);
        // memória nova a cada dragão: a placa pode ainda estar lendo a do anterior
        GL15.glBufferData(GL31.GL_UNIFORM_BUFFER, (long) MAX_BONES * BONE_BYTES, GL15.GL_STREAM_DRAW);
        GL15.nglBufferSubData(GL31.GL_UNIFORM_BUFFER, 0L, (long) n * BONE_BYTES, MemoryUtil.memAddress(boneData));
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, 0);
        GL31.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, BINDING, boneBuffer);
    }

    static void write(DragonSkeleton skeleton, long at) {
        int n = skeleton.bones();
        for (int i = 0; i < n; i++, at += BONE_BYTES) {
            Matrix4f m = skeleton.bonePose(i);
            put(at, m.m00(), m.m10(), m.m20(), m.m30());
            put(at + 16, m.m01(), m.m11(), m.m21(), m.m31());
            put(at + 32, m.m02(), m.m12(), m.m22(), m.m32());
        }
    }

    private static void put(long at, float x, float y, float z, float w) {
        MemoryUtil.memPutFloat(at, x);
        MemoryUtil.memPutFloat(at + 4, y);
        MemoryUtil.memPutFloat(at + 8, z);
        MemoryUtil.memPutFloat(at + 12, w);
    }

    // ------------------------------------------------------------------------------------------------ malhas

    @Nullable
    private static Mesh mesh(DragonSkeleton skeleton) {
        if (skeleton.bones() > MAX_BONES || skeleton.parts() == 0) {
            return null;
        }
        long now = System.nanoTime();
        Mesh mesh = MESHES.getAndMoveToLast(skeleton.shape());
        if (mesh == null) {
            evict(now);
            mesh = new Mesh();
            upload(skeleton, mesh);
            MESHES.putAndMoveToLast(skeleton.shape(), mesh);
        }
        mesh.lastUsed = now;
        return mesh;
    }

    private static void evict(long now) {
        Iterator<Mesh> old = MESHES.values().iterator();
        while (MESHES.size() >= MAX_MESHES && old.hasNext()) {
            Mesh mesh = old.next();
            if (now - mesh.lastUsed < IDLE_NANOS) {
                return; // a ordem é de uso: as próximas são ainda mais novas
            }
            mesh.buffer.close();
            old.remove();
        }
    }

    private static void upload(DragonSkeleton skeleton, Mesh mesh) {
        if (builder == null) {
            builder = new BufferBuilder(1 << 16);
        }
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
        for (int part = 0; part < skeleton.parts(); part++) {
            float[] box = skeleton.boxes(part);
            int bone = skeleton.bone(part) | skeleton.kind(part) << 16;
            int head = skeleton.head(part);
            for (int q = 0; q < box.length; q += DragonMesh.BAKED_QUAD) {
                float cx = 0F, cy = 0F, cz = 0F;
                for (int s = q; s < q + 20; s += 5) {
                    cx += box[s] * 0.25F;
                    cy += box[s + 1] * 0.25F;
                    cz += box[s + 2] * 0.25F;
                }
                for (int s = q; s < q + 20; s += 5) {
                    float dx = box[s] - cx, dy = box[s + 1] - cy, dz = box[s + 2] - cz;
                    float k = 0.5F / Math.max(1.0E-6F, Mth.sqrt(dx * dx + dy * dy + dz * dz));
                    builder.vertex(box[s], box[s + 1], box[s + 2], dx * k + 0.5F, dy * k + 0.5F, dz * k + 0.5F, 1F, box[s + 3], box[s + 4],
                            bone, head, box[q + 20], box[q + 21], box[q + 22]);
                }
            }
        }
        mesh.buffer.bind();
        mesh.buffer.upload(builder.end());
        VertexBuffer.unbind();
    }
}
