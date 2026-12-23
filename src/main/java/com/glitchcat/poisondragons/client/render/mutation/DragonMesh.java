package com.glitchcat.poisondragons.client.render.mutation;

import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.citadel.client.model.TabulaModelRenderUtils;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.glitchcat.poisondragons.client.compat.ShaderCompat;
import com.glitchcat.poisondragons.client.compat.VertexSink;
import com.glitchcat.poisondragons.client.render.DragonRenderState;
import com.glitchcat.poisondragons.client.texture.DragonEyePainter;
import com.glitchcat.poisondragons.client.texture.LitMap;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Malha de um dragão já na pose do quadro e vista da câmera, calculada na CPU. É o caminho de reserva da {@link DragonGpu}:
 * vale com um pacote de shaders ligado (cada pacote desenha com os programas dele), para dragões invisíveis ou com
 * contorno, e para armaduras desenhadas por outros mods. Todas as camadas leem a mesma malha.
 * <p>
 * Nada é alocado depois que os vetores crescem até o tamanho do maior dragão. Só na thread de render.
 */
public final class DragonMesh {
    /** Floats por vértice: x y z u v nx ny nz. */
    static final int STRIDE = 8;
    private static final int QUAD = STRIDE * 4;

    /** Vértices prontos, de quatro em quatro. */
    static final class Section {
        float[] data = new float[QUAD * 256];
        int size;
        /** O cromado com shaders, já dividido ({@link ChromeReflection}). */
        final ChromeReflection.Split split = new ChromeReflection.Split();

        private void reserve(int floats) {
            if (size + floats > data.length) {
                data = Arrays.copyOf(data, Math.max(data.length * 2, size + floats));
            }
        }
    }

    /** Centro de um olho fluorescente visto da câmera. */
    static final class Spot {
        float x, y, z, scale;
        int color;
    }

    private static final DragonMesh INSTANCE = new DragonMesh();
    /** Caixas do modelo em vértices locais: 4 × (x y z u v) + normal, por face. */
    private static final Map<ObjectList<?>, float[]> BAKED = new IdentityHashMap<>();
    static final int BAKED_QUAD = 23;
    /** Depois de um corpo desenhado pela placa de vídeo, o que vier por cima chega um nada mais perto da câmera. */
    private static final float NUDGE = 0.9996F;

    /** Uma por tipo de peça ({@link DragonSkeleton#KINDS}). */
    private final Section[] sections = new Section[DragonSkeleton.KINDS];
    final Section body, pieces, tips, tendrils, tendrilsLit, gems, gemsTinted;

    // faixa do corpo que é de cada cabeça (a primeira cabeça é 1)
    private int[] headFrom = new int[8];
    private int[] headTo = new int[8];
    private int heads;
    private int asleep;

    private final Matrix4f root = new Matrix4f();
    private final Matrix3f rootNormal = new Matrix3f();
    private final Matrix4f at = new Matrix4f();
    private final Matrix3f turn = new Matrix3f();
    private final Vector3f normal = new Vector3f();
    /** Como saber se uma face está de costas para quem vê: {@link #KEEP_ALL}, {@link #EYE} ou {@link #SUN}. */
    private int facing;
    private static final int KEEP_ALL = 0, EYE = 1, SUN = 2;
    /** Diagonal mínima de uma face no mapa de sombras, em blocos: menos que um ponto do mapa. */
    private static final float SHADOW_TEXEL = 0.06F;
    /** Quanto a face de trás de uma folha (a membrana da asa) fica atrás da da frente, em blocos. */
    private static final float BEHIND = 0.003F;
    /** Só para conferir a qualidade: {@code -Dpoisondragons.semCortes=true} desenha até as faces que ninguém veria. */
    static boolean keepSmallFaces = Boolean.getBoolean("poisondragons.semCortes");
    /**
     * Tamanho de um pixel da tela a um bloco de distância, com o campo de visão e a resolução deste quadro (uma luneta ou um
     * mod de zoom mudam a projeção): faces com a diagonal menor que isso não chegam a pintar nada.
     */
    private float pixel;
    private static final Vector4f POINT = new Vector4f();
    private static final Spot SPOT = new Spot();

    // o que a malha guardada representa
    private MutationRig rig;
    private long stamp = -1;
    /** Muda a cada malha nova (outro dragão, outra pose ou outra passada). */
    private long generation;
    private boolean nudged;
    /**
     * Cromado com shaders ({@link DragonRenderState#metalByShaders}): as faces saem divididas. Todas as camadas são
     * divididas do mesmo jeito, para continuarem caindo exatamente em cima do corpo.
     */
    private boolean metal;
    /** Tamanho dos pedaços dessas faces: de longe, maiores. */
    private float patch;

    private DragonMesh() {
        for (int i = 0; i < sections.length; i++) {
            sections[i] = new Section();
        }
        body = sections[DragonSkeleton.BODY];
        pieces = sections[DragonSkeleton.PIECE];
        tips = sections[DragonSkeleton.TIP];
        tendrils = sections[DragonSkeleton.TENDRIL];
        tendrilsLit = sections[DragonSkeleton.TENDRIL_LIT];
        gems = sections[DragonSkeleton.GEM];
        gemsTinted = sections[DragonSkeleton.GEM_TINTED];
    }

    /** Esquece as caixas guardadas (os modelos são recriados na recarga de recursos). */
    public static void clear() {
        BAKED.clear();
        INSTANCE.generation++;
        INSTANCE.stamp = -1;
        INSTANCE.rig = null;
        DragonSkeleton.INSTANCE.clear();
    }

    static long generation() {
        return INSTANCE.generation;
    }

    static DragonMesh of(TabulaModel model, PoseStack pose) {
        return of(MutationRig.of(model), pose);
    }

    /** Malha do dragão na pose atual. Devolve a que já está pronta se nada mudou desde a última chamada. */
    static DragonMesh of(MutationRig rig, PoseStack pose) {
        DragonMesh mesh = INSTANCE;
        Matrix4f at = pose.last().pose();
        if (mesh.rig == rig && mesh.stamp == MutationRig.stamp() && mesh.nudged == rig.drawnByGpu() && mesh.root.equals(at)) {
            return mesh;
        }
        mesh.rig = rig;
        mesh.generation++;
        mesh.stamp = MutationRig.stamp();
        mesh.nudged = rig.drawnByGpu();
        mesh.root.set(at);
        mesh.rootNormal.set(pose.last().normal());
        mesh.metal = rig.metal();
        mesh.patch = ChromeReflection.patch(length(at), at.m30(), at.m31(), at.m32());
        mesh.capture(DragonSkeleton.of(rig));
        return mesh;
    }

    private void capture(DragonSkeleton skeleton) {
        for (Section s : sections) {
            s.size = 0;
        }
        heads = skeleton.heads();
        asleep = skeleton.asleep();
        if (heads >= headFrom.length) {
            headFrom = new int[heads + 4];
            headTo = new int[heads + 4];
        }
        Arrays.fill(headFrom, -1);
        // as caixas são fechadas: a face de costas nunca aparece. A exceção são as folhas sem espessura (ver FLAT)
        boolean perspective = RenderSystem.getProjectionMatrix().m33() == 0F;
        facing = perspective ? EYE : ShaderCompat.shadowPass() ? SUN : KEEP_ALL;
        pixel = perspective ? 2F / (Math.max(1, Minecraft.getInstance().getWindow().getHeight()) * Math.abs(RenderSystem.getProjectionMatrix().m11())) : 0F;
        Matrix4f last = null;
        for (int i = 0; i < skeleton.parts(); i++) {
            Matrix4f pose = skeleton.pose(i);
            if (pose != last) {
                last = pose;
                root.mul(pose, at);
                pose.normal(turn);
                rootNormal.mul(turn, turn);
                if (nudged) {
                    nudge(at);
                }
            }
            Section out = sections[skeleton.kind(i)];
            int from = out.size;
            transform(skeleton.boxes(i), out);
            int head = skeleton.head(i);
            if (head > 0 && out == body) {
                if (headFrom[head] < 0) {
                    headFrom[head] = from;
                }
                headTo[head] = out.size;
            }
        }
    }

    private static void nudge(Matrix4f m) {
        if (RenderSystem.getProjectionMatrix().m33() != 0F) {
            m.m32(m.m32() + 0.05F); // telas: projeção sem perspectiva
        } else {
            m.scaleLocal(NUDGE);
        }
    }

    private void transform(float[] src, Section out) {
        Matrix4f m = at;
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22();
        float m30 = m.m30(), m31 = m.m31(), m32 = m.m32();
        out.reserve(src.length / BAKED_QUAD * QUAD);
        // faces menores que um pixel, ou que um ponto do mapa de sombras, não aparecem
        float seen = facing == SUN ? SHADOW_TEXEL : facing == EYE ? pixel * (float) Math.sqrt(m30 * m30 + m31 * m31 + m32 * m32) : 0F;
        if (keepSmallFaces) {
            seen = 0F;
        }
        float smallest = seen * seen / (m00 * m00 + m01 * m01 + m02 * m02);
        float[] dst = out.data;
        int d = out.size;
        for (int q = 0; q < src.length; q += BAKED_QUAD) {
            float ex = src[q + 10] - src[q], ey = src[q + 11] - src[q + 1], ez = src[q + 12] - src[q + 2];
            if (ex * ex + ey * ey + ez * ez < smallest) {
                continue;
            }
            float lx = src[q + 20], ly = src[q + 21], lz = src[q + 22];
            boolean flat = lx * lx + ly * ly + lz * lz > 2F, behind = false;
            normal.set(lx, ly, lz).mul(turn).normalize();
            float nx = normal.x, ny = normal.y, nz = normal.z;
            if (facing == SUN) {
                behind = nz < 0F;
            } else if (facing == EYE) {
                float x = src[q], y = src[q + 1], z = src[q + 2];
                behind = nx * (m00 * x + m10 * y + m20 * z + m30) + ny * (m01 * x + m11 * y + m21 * z + m31)
                        + nz * (m02 * x + m12 * y + m22 * z + m32) > 0F;
            }
            float px = 0F, py = 0F, pz = 0F;
            if (behind) {
                if (!flat) {
                    continue;
                }
                // a outra face da folha: virada para quem vê, e um fio atrás da primeira, só aparece onde ela é vazada
                px = nx * BEHIND;
                py = ny * BEHIND;
                pz = nz * BEHIND;
                nx = -nx;
                ny = -ny;
                nz = -nz;
            }
            for (int s = q; s < q + 20; s += 5) {
                float x = src[s], y = src[s + 1], z = src[s + 2];
                dst[d] = m00 * x + m10 * y + m20 * z + m30 + px;
                dst[d + 1] = m01 * x + m11 * y + m21 * z + m31 + py;
                dst[d + 2] = m02 * x + m12 * y + m22 * z + m32 + pz;
                dst[d + 3] = src[s + 3];
                dst[d + 4] = src[s + 4];
                dst[d + 5] = nx;
                dst[d + 6] = ny;
                dst[d + 7] = nz;
                d += STRIDE;
            }
        }
        out.size = d;
    }

    /** Olho fluorescente visto da câmera. O objeto devolvido é reaproveitado na próxima chamada. */
    static Spot spot(DragonSkeleton skeleton, int i, PoseStack pose) {
        return spot(skeleton, i, pose, 0F, 0F, 0F);
    }

    /** Um ponto deslocado do olho, nas unidades e na direção da cabeça (+z é para trás, -y para cima). */
    static Spot spot(DragonSkeleton skeleton, int i, PoseStack pose, float dx, float dy, float dz) {
        DragonEyePainter.EyeSpot eye = skeleton.spot(i);
        Matrix4f at = skeleton.spotPose(i);
        POINT.set((eye.x() + dx) / 16F, (eye.y() + dy) / 16F, (eye.z() + dz) / 16F, 1F).mul(at).mul(pose.last().pose());
        SPOT.x = POINT.x;
        SPOT.y = POINT.y;
        SPOT.z = POINT.z;
        Matrix4f root = pose.last().pose();
        SPOT.scale = length(at) * length(root);
        SPOT.color = eye.color();
        return SPOT;
    }

    private static float length(Matrix4f m) {
        return (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02());
    }

    boolean hasAsleepHead() {
        return asleep != 0;
    }

    // ------------------------------------------------------------------------------------------------ desenho

    /** O corpo inteiro (sem as peças procedurais). */
    public void emitBody(VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        emit(body, 0, body.size, vc, light, overlay, r, g, b, a);
    }

    /** Uma camada de luz sobre o corpo: só as faces em que ela acende. */
    void emitLit(VertexConsumer vc, @Nullable LitMap lit, int light, float k) {
        emitLit(0, body.size, vc, lit, light, k);
    }

    /** Os olhos das cabeças acordadas: só as faces que têm olho. */
    void emitEyes(VertexConsumer vc, @Nullable LitMap lit, int light) {
        for (int i = 1; i <= heads; i++) {
            if ((asleep >> i & 1) == 0 && headFrom[i] >= 0) {
                emitLit(headFrom[i], headTo[i], vc, lit, light, 1F);
            }
        }
    }

    private void emitLit(int from, int to, VertexConsumer vc, @Nullable LitMap lit, int light, float k) {
        if (lit == null || metal) {
            emit(body, from, to, vc, light, OverlayTexture.NO_OVERLAY, k, k, k, 1F);
            return;
        }
        float[] d = body.data;
        int color = VertexSink.color(k, k, k, 1F);
        VertexSink sink = VertexSink.begin(vc, light, OverlayTexture.NO_OVERLAY);
        for (int q = from; q < to; q += QUAD) {
            // cantos opostos da face
            if (!lit.any(d[q + 3], d[q + 4], d[q + 2 * STRIDE + 3], d[q + 2 * STRIDE + 4])) {
                continue;
            }
            int normal = VertexSink.normal(d[q + 5], d[q + 6], d[q + 7]);
            for (int i = q; i < q + QUAD; i += STRIDE) {
                sink.add(d[i], d[i + 1], d[i + 2], color, d[i + 3], d[i + 4], normal);
            }
        }
        sink.end();
    }

    /** O corpo de um cromado com shaders ligados: o reflexo vai na cor dos vértices. */
    void emitMetalBody(VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        ChromeReflection.emit(patch, body, 0, body.size, vc, light, overlay, r, g, b, a, true);
    }

    void emitMetal(Section section, VertexConsumer vc, int light, int overlay) {
        ChromeReflection.emit(patch, section, 0, section.size, vc, light, overlay, 1F, 1F, 1F, 1F, true);
    }

    /** Cristais com brilho de metal e shaders ligados: o reflexo na cor ({@code reflect}), ou a luz somada por cima. */
    void emitMetalGems(Section section, VertexConsumer vc, int light, int overlay, float r, float g, float b, boolean reflect) {
        ChromeReflection.emit(patch, section, 0, section.size, vc, light, overlay, r, g, b, 1F, reflect, true);
    }

    /** As cabeças que cochilam de um cromado com shaders ligados. */
    void emitMetalAsleepHeads(VertexConsumer vc, int light, int overlay) {
        for (int i = 1; i <= heads; i++) {
            if ((asleep >> i & 1) != 0 && headFrom[i] >= 0) {
                ChromeReflection.emit(patch, body, headFrom[i], headTo[i], vc, light, overlay, 1F, 1F, 1F, 1F, true);
            }
        }
    }

    /** Só as cabeças acordadas ({@code asleep} false) ou as que cochilam. */
    void emitHeads(VertexConsumer vc, boolean asleep, int light, int overlay) {
        for (int i = 1; i <= heads; i++) {
            if ((this.asleep >> i & 1) != 0 == asleep && headFrom[i] >= 0) {
                emit(body, headFrom[i], headTo[i], vc, light, overlay, 1F, 1F, 1F, 1F);
            }
        }
    }

    void emit(Section section, VertexConsumer vc, int light, int overlay, float r, float g, float b) {
        emit(section, 0, section.size, vc, light, overlay, r, g, b, 1F);
    }

    private void emit(Section section, int from, int to, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        if (metal) {
            ChromeReflection.emit(patch, section, from, to, vc, light, overlay, r, g, b, a, false);
            return;
        }
        if (from == to) {
            return;
        }
        float[] d = section.data;
        int color = VertexSink.color(r, g, b, a);
        VertexSink sink = VertexSink.begin(vc, light, overlay);
        for (int q = from; q < to; q += QUAD) {
            int normal = VertexSink.normal(d[q + 5], d[q + 6], d[q + 7]);
            for (int i = q; i < q + QUAD; i += STRIDE) {
                sink.add(d[i], d[i + 1], d[i + 2], color, d[i + 3], d[i + 4], normal);
            }
        }
        sink.end();
    }

    // ------------------------------------------------------------------------------------------------ caixas locais

    /** Vértices locais das caixas de uma parte, lidos uma vez fazendo o próprio Citadel desenhá-la na origem. */
    static float[] baked(AdvancedModelBox box) {
        float[] known = BAKED.get(box.cubeList);
        if (known != null) {
            return known;
        }
        AdvancedModelBox copy = new AdvancedModelBox(box.getModel(), box.boxName);
        copy.cubeList = box.cubeList;
        copy.childModels = new ObjectArrayList<>();
        Recorder recorder = new Recorder(box.cubeList);
        copy.render(new PoseStack(), recorder, 0, 0, 1F, 1F, 1F, 1F);
        float[] data = recorder.finish();
        BAKED.put(box.cubeList, data);
        return data;
    }

    private static final class Recorder implements VertexConsumer {
        private float[] data;
        private int vertices;

        Recorder(ObjectList<TabulaModelRenderUtils.ModelBox> cubes) {
            this.data = new float[cubes.size() * 6 * BAKED_QUAD];
        }

        float[] finish() {
            float[] out = Arrays.copyOf(data, vertices / 4 * BAKED_QUAD);
            for (int a = 0; a < out.length; a += BAKED_QUAD) {
                int box = a / (6 * BAKED_QUAD) * 6 * BAKED_QUAD;
                for (int b = a + BAKED_QUAD; b < Math.min(out.length, box + 6 * BAKED_QUAD); b += BAKED_QUAD) {
                    if (sheet(out, a, b)) {
                        // FLAT: normal com o dobro do tamanho marca as duas faces de uma caixa sem espessura
                        for (int k = 20; k < 23; k++) {
                            out[a + k] *= 2F;
                            out[b + k] *= 2F;
                        }
                        break;
                    }
                }
            }
            return out;
        }

        /** Faces opostas da mesma caixa, no mesmo lugar (membranas das asas: às vezes só uma das duas está pintada). */
        private static boolean sheet(float[] d, int a, int b) {
            float dot = d[a + 20] * d[b + 20] + d[a + 21] * d[b + 21] + d[a + 22] * d[b + 22];
            if (dot > -0.9F || dot < -1.1F) {
                return false;
            }
            float off = 0F;
            for (int k = 0; k < 3; k++) {
                float sum = 0F;
                for (int v = 0; v < 20; v += 5) {
                    sum += d[a + v + k] - d[b + v + k];
                }
                off += Math.abs(sum) * 0.25F;
            }
            return off < 0.002F;
        }

        @Override
        public void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u, float v, int overlay,
                           int light, float nx, float ny, float nz) {
            int q = vertices / 4 * BAKED_QUAD;
            int s = q + vertices % 4 * 5;
            if (q + BAKED_QUAD > data.length) {
                data = Arrays.copyOf(data, data.length + 6 * BAKED_QUAD);
            }
            data[s] = x;
            data[s + 1] = y;
            data[s + 2] = z;
            data[s + 3] = u;
            data[s + 4] = v;
            data[q + 20] = nx;
            data[q + 21] = ny;
            data[q + 22] = nz;
            vertices++;
        }

        @Override
        public @NotNull VertexConsumer vertex(double x, double y, double z) {
            return this;
        }

        @Override
        public @NotNull VertexConsumer color(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public @NotNull VertexConsumer uv(float u, float v) {
            return this;
        }

        @Override
        public @NotNull VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public @NotNull VertexConsumer uv2(int u, int v) {
            return this;
        }

        @Override
        public @NotNull VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        @Override
        public void endVertex() {
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
        }

        @Override
        public void unsetDefaultColor() {
        }
    }

    /** Menor e maior canto das caixas de uma parte (unidades do modelo): {x0, y0, z0, x1, y1, z1}. */
    @Nullable
    static float[] bounds(@Nullable AdvancedModelBox box) {
        if (box == null) {
            return null;
        }
        float[] d = baked(box);
        float[] out = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        for (int q = 0; q < d.length; q += BAKED_QUAD) {
            for (int v = 0; v < 4; v++) {
                for (int k = 0; k < 3; k++) {
                    float p = d[q + v * 5 + k] * 16F;
                    out[k] = Math.min(out[k], p);
                    out[k + 3] = Math.max(out[k + 3], p);
                }
            }
        }
        return d.length == 0 ? null : out;
    }
}
