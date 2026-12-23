package com.glitchcat.poisondragons.client.render.mutation;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.client.PDClientConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.compat.ShaderCompat;
import com.glitchcat.poisondragons.client.compat.VertexSink;
import com.glitchcat.poisondragons.client.render.DragonRenderState;
import com.glitchcat.poisondragons.client.texture.LitMap;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * A pose dos dragões na placa de vídeo quando há um pacote de shaders ligado. Os programas que pintam são os do pacote e não
 * sabem ler ossos; então um programa nosso, sem pintar nada, faz antes a conta que a {@link DragonMesh} faz na CPU e guarda
 * os vértices prontos na memória da placa ("transform feedback"). Cada camada (corpo, peças, brilho, olhos, armadura,
 * sombra) só manda o pacote desenhar um pedaço deles.
 * <p>
 * Nada muda na imagem: as faces, as normais, as tangentes, o reflexo dos metais e os cortes do que não se vê são os da
 * {@link DragonMesh}, e cada camada é desenhada na vez dela, dentro do próprio lote do Oculus/Iris ({@link Layer}). Se algo
 * não estiver disponível (placa, versão dos shaders), quem desenha volta a ser a {@link DragonMesh}.
 * <p>
 * Só na thread de render.
 */
public final class DragonSkinner {
    /** Vértice parado: posição, textura, centro da textura da face, normal, tangente, centro da face, raio e diagonal, osso e tipo. */
    private static final int SOURCE = 68;
    /** Vértice pronto: posição, normal, tangente e cor do reflexo. */
    private static final int POSED = 24;
    /** Vértices por bloco da memória do quadro. */
    private static final int BLOCK = 1 << 18;
    private static final int MAX_MESHES = 48;
    private static final long IDLE_NANOS = 10_000_000_000L;
    private static final int ENVIRONMENT_UNIT = 11, BONES_UNIT = 10;
    /** Lados dos pedaços do metal, em texels; o primeiro nível não divide. */
    private static final float[] PATCHES = {0F, 3.5F, 7F, 14F};

    private static boolean broken;
    /** Só para conferir a qualidade: a mesma cena pela {@link DragonMesh}. */
    public static boolean off;
    private static int program;
    private static int uRoot, uRootNormal, uToWorld, uFacing, uPixel, uReflectBody, uReflectGems, uGemTint, uStep;

    private DragonSkinner() {
    }

    // ------------------------------------------------------------------------------------------------ malhas paradas

    private static final class Mesh {
        int vao, vbo, vertices;
        /** Primeira face e quantidade, por tipo de peça. */
        final int[] from = new int[DragonSkeleton.KINDS], count = new int[DragonSkeleton.KINDS];
        int heads;
        int[] headFrom = new int[0], headCount = new int[0];
        /** Cantos opostos da textura de cada face do corpo, para achar as que acendem. */
        float[] corners;
        final Map<LitKey, Faces> lit = new HashMap<>();
        long lastUsed;

        void close() {
            GlStateManager._glDeleteVertexArrays(vao);
            GlStateManager._glDeleteBuffers(vbo);
            lit.values().forEach(Faces::close);
        }
    }

    private record LitKey(LitMap map, int heads) {
        @Override
        public boolean equals(Object o) {
            return o instanceof LitKey k && k.map == map && k.heads == heads;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(map) * 31 + heads;
        }
    }

    /** Uma lista de faces avulsas. */
    private record Faces(int ebo, int faces) {
        void close() {
            GlStateManager._glDeleteBuffers(ebo);
        }
    }

    private static final Long2ObjectLinkedOpenHashMap<Mesh> MESHES = new Long2ObjectLinkedOpenHashMap<>();
    /** Índices de faces em ordem, dois triângulos cada. */
    private static int quads, quadCount;

    // ------------------------------------------------------------------------------------------------ memória do quadro

    private static final class Block {
        int buffer, vertices;
        boolean fresh;
    }

    private static final List<Block> BLOCKS = new ArrayList<>();
    private static int block, used;

    /** Um dragão já na pose, visto da câmera ou do sol. */
    static final class Posed {
        private Mesh mesh;
        private int buffer;
        private int offset;
        private int asleep;
    }

    // o último dragão posto na pose
    private static MutationRig lastRig;
    private static long lastStamp = -1;
    private static boolean lastShadow;
    private static final Matrix4f LAST_ROOT = new Matrix4f();
    private static Posed last;

    /** Se este desenho pode sair por aqui: um pacote ligado, e a cena do mundo ou o mapa de sombras dela. */
    static boolean ready() {
        return !broken && !off && ShaderCompat.shadersOn() && ShaderCompat.canSkin() && PDClientConfig.FAST_DRAGONS.get()
                && (RenderSystem.getProjectionMatrix().m33() == 0F || ShaderCompat.shadowPass());
    }

    /** Esquece as malhas (os modelos são recriados na recarga de recursos). */
    static void clear() {
        MESHES.values().forEach(Mesh::close);
        MESHES.clear();
        LAYERS.clear();
        Bones.forget();
        last = null;
        lastRig = null;
    }

    /** Começo de quadro: a memória do anterior pode ser usada de novo. */
    public static void frame() {
        block = used = 0;
        BLOCKS.forEach(b -> b.fresh = true);
        Bones.used = 0;
        LAYERS.values().forEach(l -> l.queue.clear());
        last = null;
        lastRig = null;
    }

    /** O dragão na pose atual, ou null se ele precisa da {@link DragonMesh}. */
    @Nullable
    static Posed of(MutationRig rig, PoseStack pose) {
        Matrix4f root = pose.last().pose();
        boolean shadow = ShaderCompat.shadowPass();
        if (last != null && lastRig == rig && lastStamp == MutationRig.stamp() && lastShadow == shadow && LAST_ROOT.equals(root)) {
            return last;
        }
        try {
            if (program == 0) {
                compile();
            }
            last = skin(rig, pose, shadow);
        } catch (RuntimeException e) {
            broken = true;
            last = null;
            PoisonDragons.LOGGER.warn("Pose dos dragões na placa de vídeo indisponível com shaders, usando a comum: {}", e.toString());
        }
        lastRig = rig;
        lastStamp = MutationRig.stamp();
        lastShadow = shadow;
        LAST_ROOT.set(root);
        return last;
    }

    @Nullable
    private static Posed skin(MutationRig rig, PoseStack pose, boolean shadow) {
        Bones bones = Bones.of(rig);
        if (bones.parts == 0) {
            return null;
        }
        DragonRenderState state = rig.state();
        Matrix4f root = pose.last().pose();
        boolean metal = rig.metal();
        int level = 0;
        if (metal) {
            float scale = (float) Math.sqrt(root.m00() * root.m00() + root.m01() * root.m01() + root.m02() * root.m02());
            float patch = ChromeReflection.patch(scale, root.m30(), root.m31(), root.m32());
            for (int i = 1; i < PATCHES.length && PATCHES[i] <= patch; i++) {
                level = i;
            }
        }
        Mesh mesh = mesh(rig, bones, level);
        // um cromado cheio de peças passa sozinho de um bloco: o dele cresce
        if (used > 0 && used + mesh.vertices > BLOCK) {
            block++;
            used = 0;
        }
        if (block == BLOCKS.size()) {
            Block b = new Block();
            b.buffer = GlStateManager._glGenBuffers();
            b.fresh = true;
            BLOCKS.add(b);
        }
        Block into = BLOCKS.get(block);
        if (into.fresh || into.vertices < mesh.vertices) {
            into.fresh = false;
            into.vertices = Math.max(into.vertices, Math.max(BLOCK, mesh.vertices));
            GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, into.buffer);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) into.vertices * POSED, GL15.GL_STREAM_COPY);
            GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        }
        boolean gems = state != null && state.morphology.metalBones() && !shadow;
        boolean reflect = metal || gems;

        GlStateManager._glUseProgram(program);
        Matrix3f rootNormal = pose.last().normal();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer m = stack.mallocFloat(16);
            GL20.glUniformMatrix4fv(uRoot, false, root.get(m));
            FloatBuffer n = stack.mallocFloat(9);
            GL20.glUniformMatrix3fv(uRootNormal, false, rootNormal.get(n));
            if (reflect) {
                Matrix3f world = new Matrix3f().set(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
                GL20.glUniformMatrix3fv(uToWorld, false, world.get(n));
            }
        }
        GL20.glUniform1i(uFacing, shadow ? 2 : 1);
        GL20.glUniform1f(uPixel, DragonMesh.keepSmallFaces ? 0F : shadow ? DragonMesh.SHADOW_TEXEL
                : 2F / (Math.max(1, Minecraft.getInstance().getWindow().getHeight()) * Math.abs(RenderSystem.getProjectionMatrix().m11())));
        GL20.glUniform1i(uReflectBody, metal ? 1 : 0);
        GL20.glUniform1i(uReflectGems, gems ? 1 : 0);
        GL20.glUniform1f(uStep, ChromeReflection.SCREEN_STEP);
        int tint = state == null ? 0xFFFFFF : state.phenotype.boneTint();
        GL20.glUniform3f(uGemTint, (tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F);

        // direto no GL e devolvido como estava: o Iris acompanha as trocas de textura feitas pelo jogo
        int active = GlStateManager._getActiveTexture(), bound = 0;
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + BONES_UNIT);
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, bones.texture);
        if (reflect) {
            int environment = Minecraft.getInstance().getTextureManager().getTexture(DragonRenderTypes.chromeEnvironment()).getId();
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + ENVIRONMENT_UNIT);
            bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, environment);
        }
        BufferUploader.invalidate();
        GlStateManager._glBindVertexArray(mesh.vao);
        GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBindBufferRange(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, into.buffer, (long) used * POSED, (long) mesh.vertices * POSED);
        GL30.glBeginTransformFeedback(GL11.GL_POINTS);
        GL11.glDrawArrays(GL11.GL_POINTS, 0, mesh.vertices);
        GL30.glEndTransformFeedback();
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, 0);
        GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
        GlStateManager._glBindVertexArray(0);
        if (reflect) {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, bound);
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + BONES_UNIT);
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, 0);
        GL13.glActiveTexture(active);
        GlStateManager._glUseProgram(0);

        Posed posed = new Posed();
        posed.mesh = mesh;
        posed.buffer = into.buffer;
        posed.offset = used * POSED;
        posed.asleep = bones.asleep;
        used += mesh.vertices;
        return posed;
    }

    /**
     * As matrizes de um dragão neste quadro, três linhas por parte, lidas como textura: um dragão com todas as mutações passa de
     * mil partes, mais do que cabe num bloco de uniforms. O mapa de sombras e a câmera veem a mesma pose, então o segundo a
     * desenhar usa as do primeiro.
     */
    private static final class Bones {
        private static final List<Bones> POOL = new ArrayList<>();
        private static int used;
        private static ByteBuffer data;

        private final int buffer = GlStateManager._glGenBuffers();
        final int texture = GL11.glGenTextures();
        private EntityDragonBase dragon;
        private MutationRig rig;
        private float age;
        int parts, asleep;
        long shape;

        static Bones of(MutationRig rig) {
            for (int i = 0; i < used; i++) {
                Bones b = POOL.get(i);
                if (b.dragon == rig.dragon() && b.rig == rig && b.age == rig.age()) {
                    return b;
                }
            }
            if (used == POOL.size()) {
                POOL.add(new Bones());
            }
            Bones b = POOL.get(used);
            b.capture(rig);
            used++;
            return b;
        }

        private void capture(MutationRig rig) {
            DragonSkeleton skeleton = DragonSkeleton.of(rig);
            this.dragon = rig.dragon();
            this.rig = rig;
            this.age = rig.age();
            this.parts = skeleton.parts();
            this.asleep = skeleton.asleep();
            this.shape = skeleton.shape();
            int bytes = skeleton.bones() * DragonGpu.BONE_BYTES;
            if (bytes == 0) {
                return;
            }
            if (data == null || data.capacity() < bytes) {
                MemoryUtil.memFree(data);
                data = MemoryUtil.memAlloc(bytes * 2);
            }
            DragonGpu.write(skeleton, MemoryUtil.memAddress(data));
            GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, this.buffer);
            GL15.nglBufferData(GL31.GL_TEXTURE_BUFFER, bytes, MemoryUtil.memAddress(data), GL15.GL_STREAM_DRAW);
            GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 0);
            int active = GlStateManager._getActiveTexture();
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + BONES_UNIT);
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, this.texture);
            GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_RGBA32F, this.buffer);
            GL13.glActiveTexture(active);
        }

        /** Solta os dragões e modelos guardados. */
        static void forget() {
            used = 0;
            for (Bones b : POOL) {
                b.dragon = null;
                b.rig = null;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ montagem da malha

    private static Mesh mesh(MutationRig rig, Bones bones, int level) {
        long key = bones.shape * 31 + level, now = System.nanoTime();
        Mesh mesh = MESHES.getAndMoveToLast(key);
        if (mesh == null) {
            Iterator<Mesh> old = MESHES.values().iterator();
            while (MESHES.size() >= MAX_MESHES && old.hasNext()) {
                Mesh m = old.next();
                if (now - m.lastUsed < IDLE_NANOS) {
                    break;
                }
                m.close();
                old.remove();
            }
            mesh = build(DragonSkeleton.of(rig), PATCHES[level]);
            MESHES.putAndMoveToLast(key, mesh);
        }
        mesh.lastUsed = now;
        return mesh;
    }

    private static Mesh build(DragonSkeleton skeleton, float patch) {
        int n = skeleton.parts();
        // por tipo de peça e, no corpo, por cabeça: cada camada é uma faixa só
        List<Integer> order = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            order.add(i);
        }
        order.sort((a, b) -> skeleton.kind(a) != skeleton.kind(b) ? Integer.compare(skeleton.kind(a), skeleton.kind(b))
                : skeleton.kind(a) == DragonSkeleton.BODY ? Integer.compare(skeleton.head(a), skeleton.head(b)) : 0);
        Writer out = new Writer();
        Mesh mesh = new Mesh();
        mesh.heads = skeleton.heads();
        mesh.headFrom = new int[mesh.heads + 1];
        mesh.headCount = new int[mesh.heads + 1];
        try {
            for (int part : order) {
                int kind = skeleton.kind(part), head = skeleton.head(part), before = out.faces;
                if (mesh.count[kind] == 0) {
                    mesh.from[kind] = before;
                }
                out.part(skeleton.boxes(part), skeleton.bone(part), kind, patch);
                mesh.count[kind] += out.faces - before;
                if (kind == DragonSkeleton.BODY && head > 0) {
                    if (mesh.headCount[head] == 0) {
                        mesh.headFrom[head] = before;
                    }
                    mesh.headCount[head] += out.faces - before;
                }
            }
            mesh.corners = Arrays.copyOf(out.corners, mesh.count[DragonSkeleton.BODY] * 4);
            mesh.vertices = out.faces * 4;
            mesh.vbo = GlStateManager._glGenBuffers();
            mesh.vao = GlStateManager._glGenVertexArrays();
            BufferUploader.invalidate();
            GlStateManager._glBindVertexArray(mesh.vao);
            GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, mesh.vbo);
            GL15.nglBufferData(GL15.GL_ARRAY_BUFFER, (long) mesh.vertices * SOURCE, MemoryUtil.memAddress(out.data), GL15.GL_STATIC_DRAW);
            attribute(0, 3, GL11.GL_FLOAT, false, 0);
            attribute(1, 4, GL11.GL_SHORT, true, 28);
            attribute(2, 4, GL11.GL_SHORT, true, 36);
            attribute(3, 3, GL11.GL_FLOAT, false, 44);
            attribute(4, 2, GL11.GL_FLOAT, false, 56);
            GL20.glEnableVertexAttribArray(5);
            GL30.glVertexAttribIPointer(5, 2, GL11.GL_UNSIGNED_SHORT, SOURCE, 64L);
            GlStateManager._glBindVertexArray(0);
            GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        } finally {
            MemoryUtil.memFree(out.data);
        }
        sequence(out.faces);
        return mesh;
    }

    private static void attribute(int at, int size, int type, boolean normalized, long offset) {
        GL20.glEnableVertexAttribArray(at);
        GL20.glVertexAttribPointer(at, size, type, normalized, SOURCE, offset);
    }

    private static void sequence(int faces) {
        if (faces <= quadCount) {
            return;
        }
        quadCount = Math.max(faces, quadCount * 2);
        int[] order = new int[quadCount];
        for (int i = 0; i < quadCount; i++) {
            order[i] = i;
        }
        if (quads == 0) {
            quads = GlStateManager._glGenBuffers();
        }
        indices(quads, order, quadCount);
    }

    private static void indices(int ebo, int[] faces, int count) {
        IntBuffer data = MemoryUtil.memAllocInt(Math.max(1, count) * 6);
        for (int i = 0; i < count; i++) {
            int v = faces[i] * 4;
            data.put(v).put(v + 1).put(v + 2).put(v + 2).put(v + 3).put(v);
        }
        data.flip();
        // enviado como dados comuns: GL_ELEMENT_ARRAY_BUFFER faz parte do VAO de quem estiver ligado
        GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, ebo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STATIC_DRAW);
        GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        MemoryUtil.memFree(data);
    }

    /** Faces do corpo que acendem com este mapa; {@code heads} limita às cabeças marcadas (-1 = o corpo todo). */
    private static Faces lit(Mesh mesh, LitMap map, int heads) {
        LitKey key = new LitKey(map, heads);
        Faces known = mesh.lit.get(key);
        if (known != null) {
            return known;
        }
        if (mesh.lit.size() >= 64) {
            mesh.lit.values().forEach(Faces::close);
            mesh.lit.clear();
        }
        int[] found = new int[mesh.count[DragonSkeleton.BODY]];
        int n = 0;
        for (int range = heads == -1 ? 0 : 1; range <= (heads == -1 ? 0 : mesh.heads); range++) {
            if (heads != -1 && (heads >> range & 1) == 0) {
                continue;
            }
            int from = heads == -1 ? 0 : mesh.headFrom[range], to = from + (heads == -1 ? found.length : mesh.headCount[range]);
            for (int f = from; f < to; f++) {
                float[] c = mesh.corners;
                if (map.any(c[f * 4], c[f * 4 + 1], c[f * 4 + 2], c[f * 4 + 3])) {
                    found[n++] = f;
                }
            }
        }
        Faces faces = new Faces(GlStateManager._glGenBuffers(), n);
        indices(faces.ebo, found, n);
        mesh.lit.put(key, faces);
        return faces;
    }

    /** Escreve as faces de cada parte, divididas em pedaços nos metais. */
    private static final class Writer {
        ByteBuffer data = MemoryUtil.memAlloc(4096 * 4 * SOURCE);
        float[] corners = new float[4096 * 4];
        int faces;
        private final float[] p = new float[20];

        void part(float[] box, int bone, int kind, float patch) {
            for (int q = 0; q < box.length; q += DragonMesh.BAKED_QUAD) {
                int across = 1, along = 1;
                if (patch > 0F && kind < DragonSkeleton.GEM) {
                    across = ChromeReflection.patches(box[q + 3], box[q + 4], box[q + 8], box[q + 9], patch);
                    along = ChromeReflection.patches(box[q + 8], box[q + 9], box[q + 13], box[q + 14], patch);
                }
                float cx = 0F, cy = 0F, cz = 0F;
                for (int s = q; s < q + 20; s += 5) {
                    cx += box[s] * 0.25F;
                    cy += box[s + 1] * 0.25F;
                    cz += box[s + 2] * 0.25F;
                }
                float rx = box[q] - cx, ry = box[q + 1] - cy, rz = box[q + 2] - cz;
                float dx = box[q + 10] - box[q], dy = box[q + 11] - box[q + 1], dz = box[q + 12] - box[q + 2];
                float radius = (float) Math.sqrt(rx * rx + ry * ry + rz * rz), diagonal = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                for (int row = 0; row < along; row++) {
                    for (int col = 0; col < across; col++) {
                        corner(box, q, col / (float) across, row / (float) along, 0);
                        corner(box, q, (col + 1) / (float) across, row / (float) along, 5);
                        corner(box, q, (col + 1) / (float) across, (row + 1) / (float) along, 10);
                        corner(box, q, col / (float) across, (row + 1) / (float) along, 15);
                        face(box[q + 20], box[q + 21], box[q + 22], cx, cy, cz, radius, diagonal, bone, kind);
                    }
                }
            }
        }

        /** Um ponto da face; os cantos dela saem exatos. */
        private void corner(float[] box, int q, float f, float t, int to) {
            float w0 = (1 - f) * (1 - t), w1 = f * (1 - t), w2 = f * t, w3 = (1 - f) * t;
            for (int k = 0; k < 5; k++) {
                p[to + k] = box[q + k] * w0 + box[q + 5 + k] * w1 + box[q + 10 + k] * w2 + box[q + 15 + k] * w3;
            }
        }

        private void face(float nx, float ny, float nz, float cx, float cy, float cz, float radius, float diagonal, int bone, int kind) {
            if ((faces + 1) * 4 * SOURCE > data.capacity()) {
                data = MemoryUtil.memRealloc(data, data.capacity() * 2);
            }
            if ((faces + 1) * 4 > corners.length) {
                corners = Arrays.copyOf(corners, corners.length * 2);
            }
            corners[faces * 4] = p[3];
            corners[faces * 4 + 1] = p[4];
            corners[faces * 4 + 2] = p[13];
            corners[faces * 4 + 3] = p[14];
            float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            boolean flat = length * length > 2F;
            float k = 1F / Math.max(1.0E-6F, length);
            nx *= k;
            ny *= k;
            nz *= k;
            // tangente como o Iris a calcula, no sistema da própria parte: derivada da posição em u
            float ax = p[5] - p[0], ay = p[6] - p[1], az = p[7] - p[2], bx = p[10] - p[0], by = p[11] - p[1], bz = p[12] - p[2];
            float du1 = p[8] - p[3], dv1 = p[9] - p[4], du2 = p[13] - p[3], dv2 = p[14] - p[4];
            float det = du1 * dv2 - du2 * dv1, f = det == 0F ? 1F : Math.signum(det);
            float tx = f * (dv2 * ax - dv1 * bx), ty = f * (dv2 * ay - dv1 * by), tz = f * (dv2 * az - dv1 * bz);
            float ux = f * (du1 * bx - du2 * ax), uy = f * (du1 * by - du2 * ay), uz = f * (du1 * bz - du2 * az);
            float tl = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl > 1.0E-12F) {
                tx /= tl;
                ty /= tl;
                tz /= tl;
            } else {
                tx = 1F;
                ty = tz = 0F;
            }
            float side = ux * (ty * nz - tz * ny) + uy * (tz * nx - tx * nz) + uz * (tx * ny - ty * nx);
            float mu = (p[3] + p[8] + p[13] + p[18]) * 0.25F, mv = (p[4] + p[9] + p[14] + p[19]) * 0.25F;
            for (int v = 0; v < 4; v++) {
                long at = MemoryUtil.memAddress(data) + (faces * 4L + v) * SOURCE;
                for (int i = 0; i < 5; i++) {
                    MemoryUtil.memPutFloat(at + i * 4L, p[v * 5 + i]);
                }
                MemoryUtil.memPutFloat(at + 20, mu);
                MemoryUtil.memPutFloat(at + 24, mv);
                direction(at + 28, nx, ny, nz, flat ? 1F : 0F);
                direction(at + 36, tx, ty, tz, side < 0F ? -1F : 1F);
                MemoryUtil.memPutFloat(at + 44, cx);
                MemoryUtil.memPutFloat(at + 48, cy);
                MemoryUtil.memPutFloat(at + 52, cz);
                MemoryUtil.memPutFloat(at + 56, radius);
                MemoryUtil.memPutFloat(at + 60, diagonal);
                MemoryUtil.memPutShort(at + 64, (short) bone);
                MemoryUtil.memPutShort(at + 66, (short) kind);
            }
            faces++;
        }

        private static void direction(long at, float x, float y, float z, float w) {
            MemoryUtil.memPutShort(at, (short) Math.round(x * 32767F));
            MemoryUtil.memPutShort(at + 2, (short) Math.round(y * 32767F));
            MemoryUtil.memPutShort(at + 4, (short) Math.round(z * 32767F));
            MemoryUtil.memPutShort(at + 6, (short) Math.round(w * 32767F));
        }
    }

    // ------------------------------------------------------------------------------------------------ camadas

    /** Um pedaço de um dragão na fila de uma camada, com o que o Iris sabia da entidade na hora. */
    private record Draw(Posed posed, int ebo, int firstFace, int faces, boolean reflect, int color, int light, int overlay, int entity,
                        int blockEntity, int item) {
    }

    /**
     * Um tipo de desenho igual ao original, na mesma vez dele no lote, que além dos vértices comuns desenha os dragões da
     * fila. Assim a ordem entre camadas, os blocos translúcidos e a separação opaco/translúcido de cada pacote não mudam.
     */
    private static final class Layer extends RenderType {
        final List<Draw> queue = new ArrayList<>();

        Layer(RenderType base) {
            super("poisondragons_skinned", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, base.affectsCrumbling(), false,
                    base::setupRenderState, base::clearRenderState);
            ShaderCompat.sameBlending(base, this);
        }

        @Override
        public void setupRenderState() {
            super.setupRenderState();
            armed = this;
        }

        @Override
        public void clearRenderState() {
            armed = null;
            this.queue.clear();
            super.clearRenderState();
        }
    }

    /** A camada que está sendo desenhada agora. */
    @Nullable
    private static Layer armed;
    private static final Map<RenderType, Layer> LAYERS = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<RenderType, Layer> eldest) {
            return this.size() > 512 && eldest.getValue().queue.isEmpty();
        }
    };

    private static void queue(Posed posed, MultiBufferSource buffers, RenderType type, int ebo, int first, int faces, boolean reflect, int color,
                              int light, int overlay) {
        if (faces == 0) {
            return;
        }
        Layer layer = LAYERS.computeIfAbsent(type, Layer::new);
        // uma face sem tamanho, para a camada existir no lote
        VertexConsumer vc = buffers.getBuffer(layer);
        for (int i = 0; i < 4; i++) {
            vc.vertex(0F, 0F, 0F, 0F, 0F, 0F, 0F, i == 1 || i == 2 ? 1F : 0F, i / 2, overlay, light, 0F, 1F, 0F);
        }
        layer.queue.add(new Draw(posed, ebo, first, faces, reflect, color, light, overlay, ShaderCompat.entity(), ShaderCompat.blockEntity(),
                ShaderCompat.item()));
    }

    static void part(Posed posed, MultiBufferSource buffers, int kind, RenderType type, int light, int overlay, float r, float g, float b, boolean reflect) {
        queue(posed, buffers, type, quads, posed.mesh.from[kind], posed.mesh.count[kind], reflect, VertexSink.color(r, g, b, 1F), light, overlay);
    }

    static boolean has(Posed posed, int kind) {
        return posed.mesh.count[kind] > 0;
    }

    static boolean asleepHead(Posed posed) {
        return posed.asleep != 0;
    }

    static void asleepHeads(Posed posed, MultiBufferSource buffers, RenderType type, int light, int overlay, boolean reflect) {
        for (int i = 1; i <= posed.mesh.heads; i++) {
            if ((posed.asleep >> i & 1) != 0) {
                queue(posed, buffers, type, quads, posed.mesh.headFrom[i], posed.mesh.headCount[i], reflect, -1, light, overlay);
            }
        }
    }

    static void lit(Posed posed, MultiBufferSource buffers, RenderType type, @Nullable LitMap map, int light, float k) {
        if (map == null) {
            part(posed, buffers, DragonSkeleton.BODY, type, light, OverlayTexture.NO_OVERLAY, k, k, k, false);
            return;
        }
        Faces faces = lit(posed.mesh, map, -1);
        queue(posed, buffers, type, faces.ebo, 0, faces.faces, false, VertexSink.color(k, k, k, 1F), light, OverlayTexture.NO_OVERLAY);
    }

    static void eyes(Posed posed, MultiBufferSource buffers, RenderType type, @Nullable LitMap map, int light) {
        int awake = (1 << posed.mesh.heads + 1) - 2 & ~posed.asleep;
        if (map != null) {
            Faces faces = lit(posed.mesh, map, awake);
            queue(posed, buffers, type, faces.ebo, 0, faces.faces, false, -1, light, OverlayTexture.NO_OVERLAY);
            return;
        }
        for (int i = 1; i <= posed.mesh.heads; i++) {
            if ((awake >> i & 1) != 0) {
                queue(posed, buffers, type, quads, posed.mesh.headFrom[i], posed.mesh.headCount[i], false, -1, light, OverlayTexture.NO_OVERLAY);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ desenho

    private static int drawVao;

    /** Onde o programa do pacote espera cada dado; -1 se ele não usa. */
    private static final class Inputs {
        int position = -1, color = -1, uv = -1, overlay = -1, light = -1, normal = -1, entity = -1, middle = -1, tangent = -1;
        boolean unsignedEntity, wholeOverlay, wholeLight, wholeEntity;
    }

    private static final Map<ShaderInstance, Inputs> INPUTS = new WeakHashMap<>();

    private static Inputs inputs(ShaderInstance shader) {
        return INPUTS.computeIfAbsent(shader, s -> {
            Inputs in = new Inputs();
            int id = s.getId();
            int n = GL20.glGetProgrami(id, GL20.GL_ACTIVE_ATTRIBUTES);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer size = stack.mallocInt(1), type = stack.mallocInt(1);
                for (int i = 0; i < n; i++) {
                    String name = GL20.glGetActiveAttrib(id, i, size, type);
                    int at = GL20.glGetAttribLocation(id, name), t = type.get(0);
                    boolean unsigned = t == GL30.GL_UNSIGNED_INT_VEC2 || t == GL30.GL_UNSIGNED_INT_VEC3 || t == GL30.GL_UNSIGNED_INT_VEC4 || t == GL11.GL_UNSIGNED_INT;
                    boolean whole = unsigned || t == GL20.GL_INT_VEC2 || t == GL20.GL_INT_VEC3 || t == GL20.GL_INT_VEC4 || t == GL11.GL_INT;
                    switch (name) {
                        case "iris_Position", "Position" -> in.position = at;
                        case "iris_Color", "Color" -> in.color = at;
                        case "iris_UV0", "UV0" -> in.uv = at;
                        case "iris_UV1", "UV1" -> {
                            in.overlay = at;
                            in.wholeOverlay = whole;
                        }
                        case "iris_UV2", "UV2" -> {
                            in.light = at;
                            in.wholeLight = whole;
                        }
                        case "iris_Normal", "Normal" -> in.normal = at;
                        case "iris_Entity" -> {
                            in.entity = at;
                            in.unsignedEntity = unsigned;
                            in.wholeEntity = whole;
                        }
                        case "mc_midTexCoord" -> in.middle = at;
                        case "at_tangent" -> in.tangent = at;
                        default -> {
                        }
                    }
                }
            }
            return in;
        });
    }

    /** Chamado quando o jogo vai desenhar um lote, com o programa e as texturas da camada já ligados. */
    public static boolean drawArmed() {
        Layer layer = armed;
        ShaderInstance shader = RenderSystem.getShader();
        if (layer == null || layer.queue.isEmpty() || shader == null) {
            return false;
        }
        armed = null;
        if (drawVao == 0) {
            drawVao = GlStateManager._glGenVertexArrays();
        }
        Inputs in = inputs(shader);
        if (in.position < 0) {
            return false;
        }
        GlStateManager._glBindVertexArray(drawVao);
        Posed bound = null;
        boolean colored = false;
        int ebo = 0;
        for (int i = 0; i < layer.queue.size(); i++) {
            Draw d = layer.queue.get(i);
            if (bound != d.posed || colored != d.reflect) {
                bound = d.posed;
                colored = d.reflect;
                GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, bound.buffer);
                array(in.position, 3, GL11.GL_FLOAT, false, POSED, bound.offset);
                array(in.normal, 3, GL11.GL_BYTE, true, POSED, bound.offset + 12L);
                array(in.tangent, 4, GL11.GL_BYTE, true, POSED, bound.offset + 16L);
                if (colored) {
                    array(in.color, 4, GL11.GL_UNSIGNED_BYTE, true, POSED, bound.offset + 20L);
                } else if (in.color >= 0) {
                    GL20.glDisableVertexAttribArray(in.color);
                }
                GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, bound.mesh.vbo);
                array(in.uv, 2, GL11.GL_FLOAT, false, SOURCE, 12L);
                array(in.middle, 2, GL11.GL_FLOAT, false, SOURCE, 20L);
            }
            if (!colored && in.color >= 0) {
                int c = d.color;
                GL20.glVertexAttrib4f(in.color, (c & 255) / 255F, (c >> 8 & 255) / 255F, (c >> 16 & 255) / 255F, (c >>> 24) / 255F);
            }
            pair(in.overlay, in.wholeOverlay, d.overlay);
            pair(in.light, in.wholeLight, d.light);
            if (in.entity >= 0) {
                int a = d.entity & 0xFFFF, b = d.blockEntity & 0xFFFF, c = d.item & 0xFFFF;
                if (in.unsignedEntity) {
                    GL30.glVertexAttribI3ui(in.entity, a, b, c);
                } else if (in.wholeEntity) {
                    GL30.glVertexAttribI3i(in.entity, a, b, c);
                } else {
                    GL20.glVertexAttrib3f(in.entity, a, b, c);
                }
            }
            if (ebo != d.ebo) {
                ebo = d.ebo;
                GlStateManager._glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ebo);
            }
            GlStateManager._drawElements(GL11.GL_TRIANGLES, d.faces * 6, GL11.GL_UNSIGNED_INT, d.firstFace * 24L);
        }
        layer.queue.clear();
        // o próximo programa pode esperar outros dados nestes lugares
        for (int at : new int[]{in.position, in.color, in.uv, in.normal, in.middle, in.tangent}) {
            if (at >= 0) {
                GL20.glDisableVertexAttribArray(at);
            }
        }
        GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        return true;
    }

    private static void array(int at, int size, int type, boolean normalized, int stride, long offset) {
        if (at >= 0) {
            GL20.glEnableVertexAttribArray(at);
            GL20.glVertexAttribPointer(at, size, type, normalized, stride, offset);
        }
    }

    private static void pair(int at, boolean whole, int packed) {
        if (at >= 0) {
            if (whole) {
                GL30.glVertexAttribI2i(at, packed & 0xFFFF, packed >>> 16);
            } else {
                GL20.glVertexAttrib2f(at, packed & 0xFFFF, packed >>> 16);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ o programa da pose

    private static final String POSE = """
            #version 150
            in vec3 Position;
            in vec4 Normal;   // w: folha sem espessura
            in vec4 Tangent;  // w: lado da bitangente
            in vec3 Center;
            in vec2 Size;     // raio e diagonal da face
            in uvec2 Part;    // osso e tipo de peca

            uniform samplerBuffer Bones;
            uniform sampler2D Environment;
            uniform mat4 Root;
            uniform mat3 RootNormal;
            uniform mat3 ToWorld;
            uniform int Facing;      // 1 = olho, 2 = sol
            uniform float Pixel;     // tamanho do que nao se ve: por bloco de distancia (olho) ou em blocos (sol)
            uniform int ReflectBody;
            uniform int ReflectGems;
            uniform vec3 GemTint;
            uniform float Step;

            out vec3 posedPosition;
            flat out uint posedNormal;
            flat out uint posedTangent;
            flat out uint posedColor;

            uint pack(vec3 v, float w) {
                ivec4 i = ivec4(vec4(v, w) * 127.0) & 255;
                return uint(i.x | i.y << 8 | i.z << 16) | uint(i.w) << 24;
            }

            vec3 texel(int x, int y) {
                return pow(texelFetch(Environment, ivec2(x, y), 0).rgb, vec3(1.7));
            }

            // o mesmo reflexo do ChromeReflection
            vec3 reflection(vec3 p, vec3 n) {
                n = dot(n, n) < 1.0e-6 ? vec3(0.0, 1.0, 0.0) : normalize(n);
                vec3 v = dot(p, p) < 1.0e-6 ? vec3(0.0, 0.0, -1.0) : normalize(p);
                float d = 2.0 * dot(v, n);
                v = ToWorld * vec3(-(v.x - d * n.x), v.y - d * n.y, -(v.z - d * n.z));
                float x = fract(0.5 + 0.35 * (v.x + v.z)) * 32.0 - 0.5;
                float y = clamp(clamp(0.5 - 0.5 * v.y, 0.01, 0.99) * 128.0 - 0.5, 0.0, 126.999);
                int x0 = int(floor(x)), y0 = int(y), l = (x0 + 32) % 32, r = (x0 + 1) % 32;
                float fx = x - float(x0), fy = y - float(y0);
                vec3 top = mix(texel(l, y0), texel(r, y0), fx), low = mix(texel(l, y0 + 1), texel(r, y0 + 1), fx);
                return 0.08 + 0.92 * mix(top, low, fy);
            }

            void main() {
                int b = int(Part.x) * 3;
                int kind = int(Part.y);
                mat4 bone = transpose(mat4(texelFetch(Bones, b), texelFetch(Bones, b + 1), texelFetch(Bones, b + 2), vec4(0.0, 0.0, 0.0, 1.0)));
                mat4 m = Root * bone;
                vec3 x = bone[0].xyz, y = bone[1].xyz, z = bone[2].xyz;
                vec3 n = cross(y, z) * Normal.x + cross(z, x) * Normal.y + cross(x, y) * Normal.z;
                n = normalize(RootNormal * (dot(x, cross(y, z)) < 0.0 ? -n : n));
                vec3 center = (m * vec4(Center, 1.0)).xyz;
                vec3 at = (m * vec4(Position, 1.0)).xyz;

                bool behind = Facing == 2 ? n.z < 0.0 : dot(n, center) > 0.0;
                float unseen = Facing == 2 ? Pixel : Pixel * length(m[3].xyz);
                if (Size.y * length(m[0].xyz) < unseen || behind && Normal.w < 0.5) {
                    at = center; // face sem tamanho: nao aparece
                } else if (behind) {
                    // a outra face da folha: virada para quem ve, um fio atras da primeira
                    at += n * 0.003;
                    n = -n;
                }
                vec3 t = mat3(m) * Tangent.xyz;
                t = dot(t, t) > 0.0 ? normalize(t) : vec3(1.0, 0.0, 0.0);
                vec3 facing = cross(m[1].xyz, m[2].xyz) * Normal.x + cross(m[2].xyz, m[0].xyz) * Normal.y + cross(m[0].xyz, m[1].xyz) * Normal.z;
                posedPosition = at;
                posedNormal = pack(n, 0.0);
                posedTangent = pack(t, (dot(n, facing) < 0.0) == (Tangent.w < 0.0) ? 1.0 : -1.0);

                vec3 color = vec3(1.0);
                bool gem = kind >= 5;
                if (gem ? ReflectGems != 0 : ReflectBody != 0) {
                    float radius = Size.x * length(m[0].xyz) + 1.0e-5;
                    // cristal, ou face miuda na tela: um reflexo so, no centro
                    bool flatFace = gem || radius < Step * (length(center) + 0.5) * 0.35;
                    color = flatFace ? reflection(center, n) : reflection(at, n + (at - center) * (0.62 / radius));
                    if (kind == 6) {
                        color *= GemTint;
                    }
                }
                ivec3 c = ivec3(clamp(color, 0.0, 1.0) * 255.0);
                posedColor = uint(c.x | c.y << 8 | c.z << 16) | 0xFF000000u;
                gl_Position = vec4(0.0, 0.0, 0.0, 1.0);
            }
            """;

    private static void compile() {
        int shader = GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
        GL20.glShaderSource(shader, POSE);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
            throw new IllegalStateException(GL20.glGetShaderInfoLog(shader));
        }
        int made = GL20.glCreateProgram();
        GL20.glAttachShader(made, shader);
        String[] inputs = {"Position", "Normal", "Tangent", "Center", "Size", "Part"};
        for (int i = 0; i < inputs.length; i++) {
            GL20.glBindAttribLocation(made, i, inputs[i]);
        }
        GL30.glTransformFeedbackVaryings(made, new String[]{"posedPosition", "posedNormal", "posedTangent", "posedColor"}, GL30.GL_INTERLEAVED_ATTRIBS);
        GL20.glLinkProgram(made);
        GL20.glDeleteShader(shader);
        if (GL20.glGetProgrami(made, GL20.GL_LINK_STATUS) == 0) {
            throw new IllegalStateException(GL20.glGetProgramInfoLog(made));
        }
        uRoot = GL20.glGetUniformLocation(made, "Root");
        uRootNormal = GL20.glGetUniformLocation(made, "RootNormal");
        uToWorld = GL20.glGetUniformLocation(made, "ToWorld");
        uFacing = GL20.glGetUniformLocation(made, "Facing");
        uPixel = GL20.glGetUniformLocation(made, "Pixel");
        uReflectBody = GL20.glGetUniformLocation(made, "ReflectBody");
        uReflectGems = GL20.glGetUniformLocation(made, "ReflectGems");
        uGemTint = GL20.glGetUniformLocation(made, "GemTint");
        uStep = GL20.glGetUniformLocation(made, "Step");
        GlStateManager._glUseProgram(made);
        GL20.glUniform1i(GL20.glGetUniformLocation(made, "Environment"), ENVIRONMENT_UNIT);
        GL20.glUniform1i(GL20.glGetUniformLocation(made, "Bones"), BONES_UNIT);
        GlStateManager._glUseProgram(0);
        program = made;
        PoisonDragons.LOGGER.info("Pose dos dragões na placa de vídeo também com shaders");
    }
}
