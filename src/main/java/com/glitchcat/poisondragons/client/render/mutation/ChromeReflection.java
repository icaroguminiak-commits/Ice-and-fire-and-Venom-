package com.glitchcat.poisondragons.client.render.mutation;

import com.glitchcat.poisondragons.client.compat.ShaderCompat;
import com.glitchcat.poisondragons.client.compat.VertexSink;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Reflexo dos dragões cromados: um "céu e chão" de estúdio visto na direção refletida de cada ponto do corpo. Por isso o
 * reflexo corre pelo corpo quando o dragão ou a câmera se mexem. As faces das caixas são tratadas como levemente
 * arredondadas, senão cada uma teria uma cor só.
 * <ul>
 *     <li>Sem shaders ({@link #overlay}): o corpo é desenhado mais uma vez por cima dele mesmo com a textura do ambiente,
 *     e as coordenadas de textura saem da direção refletida.</li>
 *     <li>Com shaders ({@link #emit}): uma camada translúcida por cima dependeria de como cada pacote trata profundidade
 *     e transparência. Em vez dela, o próprio corpo é desenhado em pedaços menores, com o reflexo na cor de cada vértice.
 *     O recorte das asas, a sombra, a luz e o mapa de material (ver {@code ShaderCompat}) são os do corpo, em qualquer
 *     pacote; os que leem o mapa somam o reflexo deles.</li>
 * </ul>
 */
final class ChromeReflection {
    private static final int W = 32;
    private static final int H = 128;
    /** Quanto a normal se abre do centro para a borda de cada face. */
    static final float BEND = 0.62F;
    static final float ALPHA = 0.8F;
    /** Com shaders: quanto do ambiente entra na cor do corpo. */
    private static final float STRENGTH = 0.92F;
    /** Com shaders: o ambiente sai mais contrastado, porque a luz do pacote clareia e suaviza tudo por cima. */
    private static final float CONTRAST = 1.7F;
    /** Com shaders: tamanho de cada pedaço de face (texels do modelo) e o máximo de pedaços por lado. */
    private static final float PATCH = 3.5F;
    private static final int MAX_PATCHES = 7;
    /**
     * Com shaders: ângulo (radianos) que cada pedaço ocupa na tela, no mínimo. Face pequena ou distante (cristais, dragão
     * longe) sai inteira, só com o reflexo nos cantos, como no caminho sem shaders.
     */
    static final float SCREEN_STEP = 0.05F;
    private static final float TEXELS_U = 256F;
    private static final float TEXELS_V = 128F;

    private static final Quaternionf TO_WORLD = new Quaternionf();
    private static final Vector3f V = new Vector3f();
    private static final Vector3f N = new Vector3f();
    /** O ambiente em RGB 0..1, linha a linha, para ler na CPU. */
    private static float[] pixels;
    /** Uma linha de vértices da face sendo dividida: x y z r g b u v. */
    private static final int CELL = 8;
    private static float[] lower = new float[(MAX_PATCHES + 1) * CELL];
    private static float[] upper = new float[(MAX_PATCHES + 1) * CELL];

    private ChromeReflection() {
    }

    /** Sem shaders: o reflexo do corpo e das peças, por cima deles; {@code tint} é a cor do metal (RGB). */
    static void overlay(DragonMesh mesh, MultiBufferSource buffers, int tint, int light, int overlay) {
        VertexConsumer out = buffers.getBuffer(DragonRenderTypes.chrome());
        float r = metal(tint >> 16), g = metal(tint >> 8), b = metal(tint);
        TO_WORLD.set(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        reflect(mesh.body, out, r, g, b, light, overlay);
        reflect(mesh.pieces, out, r, g, b, light, overlay);
        reflect(mesh.tips, out, r, g, b, light, overlay);
    }

    /** Sem shaders: o reflexo só dos ossos metálicos. */
    static void overlay(DragonMesh.Section section, MultiBufferSource buffers, int tint, int light, int overlay) {
        if (section.size > 0) {
            TO_WORLD.set(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
            reflect(section, buffers.getBuffer(DragonRenderTypes.chrome()), metal(tint >> 16), metal(tint >> 8), metal(tint), light, overlay);
        }
    }

    /**
     * Com shaders: desenha as faces {@code from..to} divididas, com as coordenadas de textura do corpo.
     *
     * @param patch   lado de cada pedaço, em texels ({@link #patch}); o mesmo em todas as camadas
     * @param reflect se o reflexo entra na cor dos vértices (corpo e peças) ou não (olhos, boca, armadura e brilho, que só
     *                precisam cair em cima do corpo)
     */
    static void emit(float patch, DragonMesh.Section section, int from, int to, VertexConsumer out, int light, int overlay, float r, float g, float b, float a,
                     boolean reflect) {
        emit(patch, section, from, to, out, light, overlay, r, g, b, a, reflect, false);
    }

    /**
     * @param faceted reflexo calculado uma vez por face, no centro e com a normal reta: facetas de cristal (ossos metálicos)
     */
    static void emit(float patch, DragonMesh.Section section, int from, int to, VertexConsumer out, int light, int overlay, float r, float g, float b, float a,
                     boolean reflect, boolean faceted) {
        if (from >= to) {
            return;
        }
        // no mapa de sombras não há reflexo nem camadas por cima: as faces vão inteiras
        boolean shadow = ShaderCompat.shadowPass();
        reflect &= !shadow;
        // a divisão é a mesma em todas as camadas do dragão (corpo, brilho, olhos, luz): feita uma vez por quadro
        Split split = from == 0 && to == section.size ? section.split : SCRATCH;
        if (!split.holds(from, to, reflect, faceted, shadow)) {
            split(patch, section, from, to, reflect, faceted, shadow, split);
        }
        float[] d = split.data;
        int plain = VertexSink.color(r, g, b, a);
        VertexSink sink = VertexSink.begin(out, light, overlay);
        for (int i = 0; i < split.size; i += Split.STRIDE) {
            int color = reflect ? VertexSink.color(d[i + 3] * r, d[i + 4] * g, d[i + 5] * b, a) : plain;
            sink.add(d[i], d[i + 1], d[i + 2], color, d[i + 6], d[i + 7], Float.floatToRawIntBits(d[i + 8]));
        }
        sink.end();
    }

    /** Faces já divididas, prontas para desenhar em qualquer camada. */
    static final class Split {
        /** Floats por vértice: x y z, reflexo r g b, u v, normal (os bits do int). */
        static final int STRIDE = 9;
        float[] data = new float[STRIDE * 4 * 256];
        int size;
        private long generation = -1;
        private int from, to;
        private boolean reflect, faceted, shadow;

        boolean holds(int from, int to, boolean reflect, boolean faceted, boolean shadow) {
            return generation == DragonMesh.generation() && this.from == from && this.to == to && this.shadow == shadow
                    && (this.reflect || !reflect) && (!reflect || this.faceted == faceted);
        }

        private void reserve(int floats) {
            if (size + floats > data.length) {
                data = java.util.Arrays.copyOf(data, Math.max(data.length * 2, size + floats));
            }
        }
    }

    /** Para pedaços do corpo (as cabeças que cochilam): não tiram do lugar a divisão do corpo inteiro. */
    private static final Split SCRATCH = new Split();

    private static void split(float patch, DragonMesh.Section section, int from, int to, boolean reflect, boolean faceted, boolean shadow, Split out) {
        if (pixels == null) {
            pixels = pixels();
        }
        TO_WORLD.set(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        out.size = 0;
        out.generation = DragonMesh.generation();
        out.from = from;
        out.to = to;
        out.reflect = reflect;
        out.faceted = faceted;
        out.shadow = shadow;
        float[] p = section.data;
        int s = DragonMesh.STRIDE;
        for (int q = from; q < to; q += s * 4) {
            int q1 = q + s, q2 = q + 2 * s, q3 = q + 3 * s;
            float cx = (p[q] + p[q1] + p[q2] + p[q3]) / 4F;
            float cy = (p[q + 1] + p[q1 + 1] + p[q2 + 1] + p[q3 + 1]) / 4F;
            float cz = (p[q + 2] + p[q1 + 2] + p[q2 + 2] + p[q3 + 2]) / 4F;
            float dx = p[q] - cx, dy = p[q + 1] - cy, dz = p[q + 2] - cz;
            float radius = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1.0E-5F;
            int across = 1, along = 1;
            // face miúda na tela (pelos, escamas de pena, pontas): um reflexo só, no centro, vale pelos quatro cantos
            boolean flat = faceted;
            if (!shadow) {
                // só depende da face: as camadas continuam caindo exatamente umas sobre as outras
                float step = SCREEN_STEP * ((float) Math.sqrt(cx * cx + cy * cy + cz * cz) + 0.5F);
                across = Math.min(patches(p, q, q1, patch), steps(p, q, q1, step));
                along = Math.min(patches(p, q1, q2, patch), steps(p, q1, q2, step));
                flat |= across == 1 && along == 1 && radius < step * 0.35F;
            }
            float bend = flat ? 0F : BEND / radius;
            float nx = p[q + 5], ny = p[q + 6], nz = p[q + 7];
            float normal = Float.intBitsToFloat(VertexSink.normal(nx, ny, nz));
            if (reflect && flat) {
                N.set(nx, ny, nz);
                reflected(cx, cy, cz);
                sample(tu(), tv(), FACE, 0);
            }
            for (int row = 0; row <= along; row++) {
                float[] swap = lower;
                lower = upper;
                upper = swap;
                float t = row / (float) along;
                for (int col = 0; col <= across; col++) {
                    float f = col / (float) across;
                    // cantos na ordem 0-1 (lado de cá) e 3-2 (lado de lá)
                    float w0 = (1 - f) * (1 - t), w1 = f * (1 - t), w2 = f * t, w3 = (1 - f) * t;
                    float x = p[q] * w0 + p[q1] * w1 + p[q2] * w2 + p[q3] * w3;
                    float y = p[q + 1] * w0 + p[q1 + 1] * w1 + p[q2 + 1] * w2 + p[q3 + 1] * w3;
                    float z = p[q + 2] * w0 + p[q1 + 2] * w1 + p[q2 + 2] * w2 + p[q3 + 2] * w3;
                    int c = col * CELL;
                    upper[c] = x;
                    upper[c + 1] = y;
                    upper[c + 2] = z;
                    if (!reflect) {
                        upper[c + 3] = upper[c + 4] = upper[c + 5] = 1F;
                    } else if (flat) {
                        upper[c + 3] = FACE[0];
                        upper[c + 4] = FACE[1];
                        upper[c + 5] = FACE[2];
                    } else {
                        N.set(nx + (x - cx) * bend, ny + (y - cy) * bend, nz + (z - cz) * bend);
                        reflected(x, y, z);
                        sample(tu(), tv(), upper, c + 3);
                    }
                    upper[c + 6] = p[q + 3] * w0 + p[q1 + 3] * w1 + p[q2 + 3] * w2 + p[q3 + 3] * w3;
                    upper[c + 7] = p[q + 4] * w0 + p[q1 + 4] * w1 + p[q2 + 4] * w2 + p[q3 + 4] * w3;
                }
                if (row == 0) {
                    continue;
                }
                out.reserve(across * 4 * Split.STRIDE);
                for (int col = 0; col < across; col++) {
                    int c = col * CELL;
                    keep(out, lower, c, normal);
                    keep(out, lower, c + CELL, normal);
                    keep(out, upper, c + CELL, normal);
                    keep(out, upper, c, normal);
                }
            }
        }
    }

    private static final float[] FACE = new float[3];

    private static void keep(Split out, float[] d, int i, float normal) {
        float[] o = out.data;
        int k = out.size;
        System.arraycopy(d, i, o, k, 8);
        o[k + 8] = normal;
        out.size = k + Split.STRIDE;
    }

    /** Pedaços finos só de perto: a partir de uns 12 blocos (mais, se o dragão for grande) eles crescem com a distância. */
    static float patch(float scale, float x, float y, float z) {
        return PATCH * Math.max(1F, (float) Math.sqrt(x * x + y * y + z * z) / (12F * Math.max(0.5F, scale)));
    }

    /** Em quantos pedaços dividir a aresta entre dois cantos, pelo comprimento dela na textura. */
    private static int patches(float[] p, int from, int to, float patch) {
        return patches(p[from + 3], p[from + 4], p[to + 3], p[to + 4], patch);
    }

    static int patches(float u0, float v0, float u1, float v1, float patch) {
        float texels = Math.abs(u1 - u0) * TEXELS_U + Math.abs(v1 - v0) * TEXELS_V;
        return Math.max(1, Math.min(MAX_PATCHES, (int) Math.ceil(texels / patch)));
    }

    /** Em quantos pedaços dividir a aresta para cada um ter {@code step} blocos, pelo menos. */
    private static int steps(float[] p, int from, int to, float step) {
        float dx = p[to] - p[from], dy = p[to + 1] - p[from + 1], dz = p[to + 2] - p[from + 2];
        return Math.max(1, Math.min(MAX_PATCHES, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) / step)));
    }

    /** Cor do ambiente em (u, v), interpolada, já misturada com branco por {@link #STRENGTH}. */
    private static void sample(float u, float v, float[] out, int at) {
        float x = (u - (float) Math.floor(u)) * W - 0.5F;
        float y = Math.max(0F, Math.min(H - 1.001F, v * H - 0.5F));
        int x0 = (int) Math.floor(x), y0 = (int) y;
        float fx = x - x0, fy = y - y0;
        int l = (x0 + W) % W, r = (x0 + 1) % W;
        for (int c = 0; c < 3; c++) {
            float top = pixels[(y0 * W + l) * 3 + c] * (1 - fx) + pixels[(y0 * W + r) * 3 + c] * fx;
            float low = pixels[((y0 + 1) * W + l) * 3 + c] * (1 - fx) + pixels[((y0 + 1) * W + r) * 3 + c] * fx;
            out[at + c] = 1F - STRENGTH + STRENGTH * (top + (low - top) * fy);
        }
    }

    private static float[] pixels() {
        float[] out = new float[W * H * 3];
        try (NativeImage img = environment()) {
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    int abgr = img.getPixelRGBA(x, y);
                    for (int c = 0; c < 3; c++) {
                        out[(y * W + x) * 3 + c] = (float) Math.pow((abgr >> 8 * c & 255) / 255F, CONTRAST);
                    }
                }
            }
        }
        return out;
    }

    /** Põe em {@link #V} a direção, no mundo, para onde a vista reflete no ponto dado, com a normal em {@link #N}. */
    private static void reflected(float x, float y, float z) {
        if (N.lengthSquared() < 1.0E-6F) {
            N.set(0F, 1F, 0F);
        }
        N.normalize();
        V.set(x, y, z);
        if (V.lengthSquared() < 1.0E-6F) {
            V.set(0F, 0F, -1F);
        }
        V.normalize();
        float dot = 2F * V.dot(N);
        // refletido no espaço da câmera (x direita, z para trás) -> eixos da câmera do jogo -> mundo
        V.set(-(V.x - dot * N.x), V.y - dot * N.y, -(V.z - dot * N.z));
        V.rotate(TO_WORLD);
    }

    /** Metal colorido: puxa um pouco para a cor do dragão sem perder o branco dos reflexos. */
    static float metal(int channel) {
        return 0.45F + 0.55F * (channel & 255) / 255F;
    }

    private static float tu() {
        return 0.5F + 0.35F * (V.x + V.z);
    }

    private static float tv() {
        return Math.max(0.01F, Math.min(0.99F, 0.5F - 0.5F * V.y));
    }

    /** Arredonda as normais de cada face e calcula a direção refletida em cada canto. */
    private static void reflect(DragonMesh.Section section, VertexConsumer out, float r, float g, float b, int light, int overlay) {
        float[] p = section.data;
        int s = DragonMesh.STRIDE;
        for (int q = 0; q < section.size; q += s * 4) {
            float cx = (p[q] + p[q + s] + p[q + 2 * s] + p[q + 3 * s]) / 4F;
            float cy = (p[q + 1] + p[q + s + 1] + p[q + 2 * s + 1] + p[q + 3 * s + 1]) / 4F;
            float cz = (p[q + 2] + p[q + s + 2] + p[q + 2 * s + 2] + p[q + 3 * s + 2]) / 4F;
            for (int k = 0; k < 4; k++) {
                int i = q + k * s;
                float dx = p[i] - cx, dy = p[i + 1] - cy, dz = p[i + 2] - cz;
                float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1.0E-5F;
                N.set(p[i + 5] + dx / d * BEND, p[i + 6] + dy / d * BEND, p[i + 7] + dz / d * BEND);
                reflected(p[i], p[i + 1], p[i + 2]);
                out.vertex(p[i], p[i + 1], p[i + 2], r, g, b, ALPHA, tu(), tv(), overlay, light, p[i + 5], p[i + 6], p[i + 7]);
            }
        }
    }

    /** Zênite em cima (v = 0), horizonte no meio, chão embaixo. */
    static NativeImage environment() {
        float[][] stops = {
                // v, r, g, b
                {0.00F, 0.62F, 0.70F, 0.80F},
                {0.22F, 0.74F, 0.81F, 0.89F},
                {0.40F, 0.96F, 0.98F, 1.00F},
                {0.485F, 1.00F, 1.00F, 1.00F},
                {0.515F, 0.13F, 0.14F, 0.17F},
                {0.60F, 0.26F, 0.27F, 0.30F},
                {0.80F, 0.50F, 0.50F, 0.52F},
                {1.00F, 0.36F, 0.36F, 0.39F}};
        NativeImage img = new NativeImage(W, H, false);
        for (int y = 0; y < H; y++) {
            float v = (y + 0.5F) / H;
            int k = 0;
            while (k < stops.length - 2 && v > stops[k + 1][0]) {
                k++;
            }
            float t = Math.max(0F, Math.min(1F, (v - stops[k][0]) / (stops[k + 1][0] - stops[k][0])));
            for (int x = 0; x < W; x++) {
                // faixas verticais suaves: luzes de estúdio
                float s = 1F + 0.10F * (float) Math.sin(x * 2 * Math.PI / W) + 0.06F * (float) Math.sin(x * 6 * Math.PI / W + 1.3);
                int argb = 0xFF;
                for (int c = 3; c >= 1; c--) {
                    float f = (stops[k][c] + (stops[k + 1][c] - stops[k][c]) * t) * s;
                    argb = (argb << 8) | Math.max(0, Math.min(255, Math.round(f * 255)));
                }
                img.setPixelRGBA(x, y, argb); // ABGR
            }
        }
        return img;
    }
}
