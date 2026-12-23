package com.glitchcat.poisondragons.client.render.mutation;

import com.glitchcat.poisondragons.client.render.mutation.MorphParts.Anchors;
import com.glitchcat.poisondragons.client.render.mutation.MorphParts.Layer;
import com.glitchcat.poisondragons.client.render.mutation.MorphParts.Piece;
import com.glitchcat.poisondragons.client.render.mutation.MorphParts.Spike;
import com.glitchcat.poisondragons.client.render.mutation.MorphParts.UvRect;
import com.glitchcat.poisondragons.genetics.DragonMorphology;
import com.glitchcat.poisondragons.transcend.Ascension;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;

import static com.glitchcat.poisondragons.client.render.mutation.MorphParts.jitter;
import static com.glitchcat.poisondragons.client.render.mutation.MorphParts.longAxis;
import static com.glitchcat.poisondragons.client.render.mutation.MorphParts.rad;
import static com.glitchcat.poisondragons.client.render.mutation.MorphParts.ringFrame;
import static com.glitchcat.poisondragons.client.render.mutation.MorphParts.ringHalf;
import static com.glitchcat.poisondragons.client.render.mutation.MorphParts.start;

/**
 * O que cresce no corpo de um dragão que transcendeu, além do que a espécie e as mutações já dão. Cada forma tem a sua
 * silhueta:
 * <ul>
 *     <li>Magma: lajes de basalto com lava por baixo, um vulcão no dorso e lava pingando do queixo.</li>
 *     <li>Permafrost: espinhos e colar de gelo, presas de mamute, pingentes e torrões de terra com neve.</li>
 *     <li>Tempestade: juba e cauda de nuvem, e raios em zigue-zague pelo dorso.</li>
 *     <li>Decadência: costelas e vértebras à mostra, metade do crânio sem pele e tiras de couro penduradas.</li>
 *     <li>Ether: núcleo negro com anéis flutuando sobre o dorso, lâminas de cristal e cubos soltos.</li>
 *     <li>Abissal: isca luminosa, presas de agulha, vela no dorso, barbilhões e leme na cauda.</li>
 *     <li>Phyrexian: coroa de lâminas de porcelana, placas em telha, ombreiras e fios de óleo.</li>
 *     <li>Hollow: dentes e crista da máscara, chifres para a frente, o buraco no peito e a juba de reiatsu.</li>
 *     <li>Tornado: coroa de plumas, halo atrás da nuca, fitas de vento até a cauda e a cauda dentro de um funil que gira.</li>
 *     <li>Vazio: a casca pálida do focinho e da testa, três pares de olhos brancos e tentáculos negros na nuca, no dorso e na cauda.</li>
 * </ul>
 * A textura é uma folha de 64x64 por forma ({@code tools/transcendidos.py}), sempre com as mesmas casas: material principal e
 * secundário, luz, extra, uma tira e um espinho (quatro colunas, uma por lado, com a ponta em cima) e um desenho grande.
 */
final class AscendedParts {
    private static final UvRect STRAND = UvRect.sheet(0F, 32F, 4F, 64F), SPIKE = UvRect.sheet(16F, 32F, 20F, 64F);
    private static final UvRect ART = UvRect.sheet(32F, 32F, 64F, 64F);
    /** Cantos (em texels) das casas de 16x16. */
    private static final int MAIN = 0, SECOND = 1, LIGHT = 2, EXTRA = 3;
    private static final int[][] CELLS = {{32, 0}, {48, 0}, {32, 16}, {48, 16}};

    private static final String[] BACK = {"Neck3", "Neck2", "Neck1", "BodyUpper", "BodyLower", "Tail1", "Tail2", "Tail3", "Tail4"};
    private static final String[] ARMS = {"armL1", "armR1", "armL2", "armR2"};

    private final MorphParts parts;
    private final DragonMorphology m;
    private final Anchors a;
    private final Random r;

    private AscendedParts(MorphParts parts, DragonMorphology m, Anchors a, Random r) {
        this.parts = parts;
        this.m = m;
        this.a = a;
        this.r = r;
    }

    static void grow(MorphParts parts, Ascension form, DragonMorphology m, Anchors a, Random r) {
        AscendedParts p = new AscendedParts(parts, m, a, r);
        switch (form) {
            case MAGMA -> p.magma();
            case PERMAFROST -> p.permafrost();
            case STORM -> p.storm();
            case DECAY -> p.decay();
            case ETHER -> p.ether();
            case ABYSSAL -> p.abyssal();
            case PHYREXIAN -> p.phyrexian();
            case HOLLOW -> p.hollow();
            case TORNADO -> p.tornado();
            case VOID -> p.voidborn();
        }
    }

    // ------------------------------------------------------------------------------------------------ peças básicas

    /** Um pedaço da casa do tamanho da face: dois texels por unidade do modelo. */
    private UvRect tex(int cell, float w, float l) {
        int tw = Math.max(1, Math.min(16, Math.round(w * 2F))), th = Math.max(1, Math.min(16, Math.round(l * 2F)));
        int u = CELLS[cell][0] + r.nextInt(17 - tw), v = CELLS[cell][1] + r.nextInt(17 - th);
        return UvRect.sheet(u, v, u + tw, v + th);
    }

    /** Caixa opaca de um dos materiais. */
    private void box(String part, Matrix4f at, float w, float h, float l, int cell) {
        parts.add(part, new Piece(new Matrix4f(at), w, h, l, tex(cell, Math.max(w, h), l), cell == LIGHT ? Layer.ATLAS_GLOW : Layer.ATLAS));
    }

    /** Peça que afina (ou engrossa) para a ponta. */
    private void taper(String part, Matrix4f at, float w, float h, float l, float taper, UvRect uv, Layer layer) {
        parts.add(part, new Piece(new Matrix4f(at), w, h, l, uv, layer, taper));
    }

    /** Espinho em dois trechos: haste e bico, de quina para cima, curvando {@code bend} graus. */
    private void spike(String part, Matrix4f at, float len, float thick, float bend) {
        Matrix4f f = new Matrix4f(at).rotateZ(rad(45F));
        float shaft = len * 0.55F;
        // a metade de baixo da casa na haste e a de cima no bico
        taper(part, f, thick, thick, shaft, 0.72F, half(SPIKE, false), Layer.ATLAS);
        f.translate(0F, 0F, shaft * 0.98F).rotateZ(rad(-45F)).rotateX(rad(bend)).rotateZ(rad(45F));
        taper(part, f, thick * 0.72F, thick * 0.72F, len - shaft, 0.02F, half(SPIKE, true), Layer.ATLAS);
    }

    private static UvRect half(UvRect uv, boolean tip) {
        float mid = (uv.v0() + uv.v1()) / 2F;
        return tip ? new UvRect(uv.u0(), uv.v0(), uv.u1(), mid) : new UvRect(uv.u0(), mid, uv.u1(), uv.v1());
    }

    /** Tira que afina em {@code segs} trechos e balança. */
    private void strand(String part, Vector3f pivot, Matrix4f at, int segs, float w, float h, float len, float bend, float swing, float phase, Layer layer) {
        parts.sway(part, pivot, swing, swing * 0.7F, swing * 0.8F, 0.05F + 0.02F * r.nextFloat(), phase, () -> {
            Matrix4f cur = new Matrix4f(at);
            float cw = w;
            for (int i = 0; i < segs; i++) {
                float next = i == segs - 1 ? 0.12F : 0.82F;
                float v1 = STRAND.v1() - (STRAND.v1() - STRAND.v0()) * i / segs, v0 = STRAND.v1() - (STRAND.v1() - STRAND.v0()) * (i + 1) / segs;
                taper(part, cur, cw, h * cw / w, len, next, new UvRect(STRAND.u0(), v0, STRAND.u1(), v1), layer);
                cw *= next;
                cur.translate(0F, 0F, len * 0.97F).rotateX(rad(bend + jitter(r, 7F))).rotateZ(rad(jitter(r, 9F)));
            }
        });
    }

    /** Ponto em cima da parte: {@code u} ao longo dela, {@code side} de -1 a 1. */
    private Vector3f onTop(float[] b, float u, float side) {
        return new Vector3f((b[0] + b[3]) / 2F + side * (b[3] - b[0]) / 2F, b[1], b[2] + (b[5] - b[2]) * u);
    }

    private float[] body(String part) {
        return part.equals("BodyUpper") ? a.chest() : a.part(part);
    }

    /** Os lugares dos espinhos do modelo, de trás da cabeça à cauda. */
    private void spikes(SpikeMaker maker) {
        if (m.crystalBones()) {
            return; // os espinhos já são os cristais da mutação
        }
        int i = 0;
        for (Spike s : a.spikes()) {
            maker.make(s.part(), new Vector3f(s.x(), s.y() + 0.35F, s.z()), s.length() / 2F, i++);
        }
    }

    private interface SpikeMaker {
        void make(String part, Vector3f at, float size, int index);
    }

    // ------------------------------------------------------------------------------------------------ magma

    private void magma() {
        for (String part : BACK) {
            float[] b = body(part);
            if (b == null) {
                continue;
            }
            float wide = b[3] - b[0], len = b[5] - b[2];
            int rows = Math.max(1, Math.round(len / 3.4F));
            for (int k = 0; k < rows; k++) {
                for (int side = -1; side <= 1; side += 2) {
                    // lajes inclinadas dos dois lados da espinha, com lava saindo por baixo
                    float s = Math.min(2.6F, wide * 0.5F) * (0.8F + 0.35F * r.nextFloat());
                    Vector3f at = onTop(b, (k + 0.5F + jitter(r, 0.2F)) / rows, side * 0.55F).add(0F, 0.05F, -s / 2F);
                    Matrix4f slab = start(at, jitter(r, 18F), 5F + jitter(r, 9F), side * (24F + jitter(r, 10F)));
                    box(part, new Matrix4f(slab).translate(0F, 0.1F, -0.12F), s * 1.08F, 0.3F, s * 1.1F + 0.1F, LIGHT);
                    box(part, new Matrix4f(slab).translate(0F, -0.22F, 0F), s, 0.5F + 0.3F * r.nextFloat(), s * 1.1F, MAIN);
                }
            }
        }
        spikes((part, at, size, i) -> spike(part, start(at, jitter(r, 8F), 52F + jitter(r, 8F), 0F), size * (2.6F + 0.8F * r.nextFloat()), 0.95F * size + 0.2F, -12F));
        if (a.chest() != null) {
            // o vulcão: colunas de basalto entre as asas, com a boca acesa
            float[] c = a.chest();
            float[][] columns = {{0F, 0.5F, 3.2F, 1.7F}, {1.25F, 0.36F, 2.2F, 1.3F}, {-1.3F, 0.62F, 2.5F, 1.35F}, {0.75F, 0.78F, 1.7F, 1.15F}, {-0.7F, 0.26F, 1.6F, 1.1F}};
            for (float[] k : columns) {
                Matrix4f up = start(new Vector3f(k[0], c[1] + 0.3F, c[2] + (c[5] - c[2]) * k[1]), jitter(r, 25F), 78F + jitter(r, 5F), k[0] * 5F);
                taper("BodyUpper", up, k[3], k[3], k[2], 0.72F, half(SPIKE, false), Layer.ATLAS);
                box("BodyUpper", new Matrix4f(up).translate(0F, 0F, k[2] - 0.12F), k[3] * 0.6F, k[3] * 0.6F, 0.26F, LIGHT);
            }
        }
        for (String arm : ARMS) {
            float[] b = a.part(arm);
            if (b != null) {
                sleeve(arm, b, arm.endsWith("1") ? 0.45F : 0.3F, 2.6F, MAIN, LIGHT);
                sleeve(arm, b, 0.72F, 1.8F, MAIN, LIGHT);
            }
        }
        brow(MAIN, 0.7F);
        drips(4, 1.0F, 1.1F, Layer.ATLAS_GLOW);
    }

    /** Manga em volta de um osso: duas metades de {@code cell} com uma fresta de {@code seam}. */
    private void sleeve(String part, float[] b, float u, float len, int cell, int seam) {
        Matrix4f ring = ringFrame(b, longAxis(b), u);
        float[] h = ringHalf(b, longAxis(b));
        box(part, new Matrix4f(ring).translate(0F, 0F, -len / 2F), h[0] * 2F + 0.5F, h[1] * 2F + 0.5F, len * 0.46F, cell);
        box(part, new Matrix4f(ring).translate(0F, 0F, -len * 0.06F), h[0] * 2F + 0.22F, h[1] * 2F + 0.22F, len * 0.16F, seam);
        box(part, new Matrix4f(ring).translate(0F, 0F, len * 0.08F), h[0] * 2F + 0.6F, h[1] * 2F + 0.6F, len * 0.42F, cell);
    }

    /** Uma placa grossa sobre cada olho. */
    private void brow(int cell, float size) {
        float[] h = a.head();
        if (h == null) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            Matrix4f f = start(new Vector3f(side * (h[3] - 0.45F), h[1] + 0.12F, h[2] - 0.3F), side * 8F, 10F, side * 18F);
            box("Head", f, 1.3F, size, 2.7F, cell);
        }
    }

    /** Fios pendurados do queixo. */
    private void drips(int count, float len, float wide, Layer layer) {
        float[] j = a.jaw();
        if (j == null) {
            return;
        }
        for (int k = 0; k < count; k++) {
            Vector3f at = new Vector3f((k % 2 == 0 ? 1F : -1F) * (j[3] - 0.35F) * (0.5F + 0.5F * r.nextFloat()), j[4] - 0.1F, j[2] + 0.5F + (j[5] - j[2] - 1.4F) * k / Math.max(1, count - 1));
            strand("Jaw", at, start(at, jitter(r, 40F), -88F, 0F), 2 + r.nextInt(2), 0.42F * wide, 0.42F * wide, len * (0.8F + 0.5F * r.nextFloat()), 0F, 7F, k * 1.7F, layer);
        }
    }

    // ------------------------------------------------------------------------------------------------ permafrost

    private void permafrost() {
        spikes((part, at, size, i) -> {
            spike(part, start(at, jitter(r, 8F), 56F + jitter(r, 10F), 0F), size * (3.3F + r.nextFloat()), 1.15F * size + 0.25F, 0F);
            for (int side = -1; side <= 1; side += 2) {
                spike(part, start(new Vector3f(at).add(side * 0.6F, 0.1F, 0.3F), side * (30F + jitter(r, 12F)), 34F + jitter(r, 10F), 0F), size * (1.7F + 0.8F * r.nextFloat()), 0.75F * size + 0.15F, 0F);
            }
        });
        for (String part : BACK) {
            float[] b = body(part);
            if (b == null) {
                continue;
            }
            // torrão de terra congelada, com uma capa de neve
            float s = Math.min(2.4F, (b[3] - b[0]) * 0.55F);
            float side = r.nextBoolean() ? 1F : -1F;
            Matrix4f clod = start(onTop(b, 0.3F + 0.4F * r.nextFloat(), side * 0.55F).add(0F, 0F, -s / 2F), jitter(r, 25F), jitter(r, 8F), side * 20F);
            box(part, clod, s, 0.7F, s * 1.2F, EXTRA);
            box(part, new Matrix4f(clod).translate(0.05F, -0.42F, -0.08F), s * 1.06F, 0.24F, s * 1.26F, SECOND);
            box(part, new Matrix4f(clod).translate(side * s * 0.45F, -0.1F, s * 0.3F), 0.4F, 0.6F, 0.7F, SECOND);
        }
        float[] h = a.head();
        if (h != null) {
            // colar de gelo atrás da nuca
            for (int k = 0; k < 9; k++) {
                float ang = -90F + (k - 4F) * 27F;
                float c = (float) Math.cos(rad(ang)), q = (float) Math.sin(rad(ang));
                Matrix4f f = new Matrix4f().translate(c * (h[3] - 0.3F), q * (h[3] - 0.2F), h[5] - 0.7F).rotateZ(rad(ang)).rotateY(rad(48F + jitter(r, 8F)));
                spike("Head", f, 2.4F + 1.1F * r.nextFloat() - Math.abs(k - 4F) * 0.12F, 0.8F, 0F);
            }
        }
        float[] f = a.part("HeadFront");
        if (f != null) {
            // presas de mamute
            for (int side = -1; side <= 1; side += 2) {
                Matrix4f cur = start(new Vector3f(side * (f[3] - 0.2F), f[4] - 0.7F, f[2] + 2.2F), 180F - side * 38F, -34F, 0F);
                float t = 0.95F;
                for (int k = 0; k < 6; k++) {
                    taper("HeadFront", new Matrix4f(cur).rotateZ(rad(45F)), t, t, 1.25F, k == 5 ? 0.05F : 0.86F, k == 5 ? half(SPIKE, true) : half(SPIKE, false), Layer.ATLAS);
                    t *= 0.86F;
                    cur.translate(0F, 0F, 1.18F).rotateX(rad(17F)).rotateY(rad(side * 13F));
                }
            }
        }
        icicles("Jaw", a.jaw(), 5, 1.0F);
        icicles("BodyUpper", a.chest(), 6, 1.5F);
        icicles("BodyLower", a.part("BodyLower"), 5, 1.4F);
        for (String arm : ARMS) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            int axis = longAxis(b);
            float[] half = ringHalf(b, axis);
            int n = arm.endsWith("2") ? 6 : 3;
            for (int k = 0; k < n; k++) {
                Matrix4f ring = ringFrame(b, axis, (k + 0.4F + 0.3F * r.nextFloat()) / n);
                icicle(arm, new Matrix4f(ring).translate(jitter(r, half[0] * 0.6F), half[1] * 0.8F, 0F).rotateX(rad(-90F)), 1.0F + 1.6F * r.nextFloat());
            }
        }
    }

    private void icicle(String part, Matrix4f at, float len) {
        float t = 0.35F + len * 0.16F;
        taper(part, at, t, t, len, 0.05F, STRAND, Layer.ATLAS);
    }

    private void icicles(String part, float[] b, int count, float len) {
        if (b == null) {
            return;
        }
        for (int k = 0; k < count; k++) {
            float side = k % 2 == 0 ? 1F : -1F;
            Vector3f at = new Vector3f(side * (b[3] - 0.3F - 0.3F * r.nextFloat()), b[4] - 0.15F, b[2] + 0.5F + (b[5] - b[2] - 1F) * k / Math.max(1, count - 1));
            icicle(part, start(at, 0F, -90F, 0F), len * (0.6F + 0.8F * r.nextFloat()));
        }
    }

    // ------------------------------------------------------------------------------------------------ tempestade

    private void storm() {
        // juba de nuvem: rolos em volta do pescoço e dos ombros
        clouds("Neck3", a.part("Neck3"), 0.7F, 5, 1.0F);
        clouds("Neck2", a.part("Neck2"), 0.5F, 7, 1.2F);
        clouds("Neck1", a.part("Neck1"), 0.5F, 7, 1.35F);
        clouds("BodyUpper", a.chest(), 0.18F, 6, 1.2F);
        clouds("Tail4", a.part("Tail4"), 0.95F, 5, 1.0F);
        for (String arm : new String[]{"armL2", "armR2"}) {
            float[] b = a.part(arm);
            if (b != null) {
                clouds(arm, b, 0.04F, 4, 0.85F);
            }
        }
        spikes((part, at, size, i) -> {
            if (i % 2 == 0) {
                bolt(part, start(at, jitter(r, 20F), 66F + jitter(r, 12F), 0F), 3 + (size > 1.2F ? 1 : 0), 0.95F * size, 0.42F, i * 0.9F);
            } else {
                spike(part, start(at, jitter(r, 8F), 52F, 0F), size * 2.2F, 0.75F * size + 0.15F, 0F);
            }
        });
        if (a.head() != null) {
            for (int side = -1; side <= 1; side += 2) {
                // um raio sobe ao lado de cada chifre
                Vector3f at = new Vector3f(side < 0 ? a.hornR() : a.hornL()).add(side * 0.7F, 0.6F, 0.4F);
                bolt("Head", start(at, side * 42F, 34F, 0F), 5, 1.35F, 0.4F, side * 2.3F);
            }
        }
        for (int k = 0; k < 3; k++) {
            bolt("Tail5", start(new Vector3f(0F, 0F, 5.6F), (k - 1) * 34F, 12F - Math.abs(k - 1) * 16F, 0F), 4, 1.5F, 0.44F, k * 1.3F);
        }
    }

    /** Rolos de nuvem em volta da parte (menos embaixo), cada um respirando no seu tempo. */
    private void clouds(String part, float[] b, float u, int count, float size) {
        if (b == null) {
            return;
        }
        int axis = longAxis(b);
        Matrix4f ring = ringFrame(b, axis, u);
        float[] h = ringHalf(b, axis);
        for (int k = 0; k < count; k++) {
            float ang = -90F + (k - (count - 1) / 2F) * (250F / count) + jitter(r, 8F);
            float s = size * (0.8F + 0.5F * r.nextFloat());
            Vector3f off = new Vector3f((float) Math.cos(rad(ang)) * (h[0] + 0.45F), (float) Math.sin(rad(ang)) * (h[1] + 0.3F), jitter(r, 1.0F));
            Vector3f pivot = new Matrix4f(ring).transformPosition(new Vector3f(off.x * 0.4F, off.y * 0.4F, 0F));
            parts.sway(part, pivot, 5F, 5F, 4F, 0.05F + 0.02F * r.nextFloat(), k * 1.7F, () -> {
                Matrix4f f = new Matrix4f(ring).translate(off).translate(0F, 0F, -1.2F * s);
                box(part, f, 2.4F * s, 1.5F * s, 2.4F * s, r.nextInt(3) == 0 ? SECOND : MAIN);
                box(part, new Matrix4f(f).translate(jitter(r, 0.7F * s), -0.6F * s, 0.4F * s), 1.5F * s, 1.1F * s, 1.6F * s, SECOND);
                box(part, new Matrix4f(f).translate(jitter(r, 0.6F * s), 0.5F * s, 1.5F * s), 1.6F * s, 1.0F * s, 1.7F * s, EXTRA);
            });
        }
    }

    /** Raio em zigue-zague, aceso, que treme. */
    private void bolt(String part, Matrix4f at, int segs, float len, float thick, float phase) {
        Vector3f pivot = at.transformPosition(new Vector3f());
        parts.sway(part, pivot, 5F, 7F, 5F, 0.5F, phase, () -> {
            Matrix4f cur = new Matrix4f(at).rotateY(rad(-28F));
            float t = thick;
            for (int i = 0; i < segs; i++) {
                float next = i == segs - 1 ? 0.1F : 0.86F;
                float l = len * (1F - i * 0.1F);
                parts.add(part, new Piece(new Matrix4f(cur), t, t, l, tex(LIGHT, 0.5F, l), Layer.ATLAS_GLOW, next));
                t *= next;
                cur.translate(0F, 0F, l * 0.94F).rotateY(rad((i % 2 == 0 ? 1F : -1F) * (62F + jitter(r, 14F)))).rotateX(rad(jitter(r, 16F)));
            }
        });
    }

    // ------------------------------------------------------------------------------------------------ decadência

    private void decay() {
        ribCage("BodyUpper", a.chest(), 4, 1.07F, -52F, 74F, MAIN, 0.42F);
        ribCage("BodyLower", a.part("BodyLower"), 3, 1.06F, -46F, 52F, MAIN, 0.36F);
        spikes((part, at, size, i) -> {
            // a vértebra e o processo dela furando a pele
            box(part, start(new Vector3f(at).add(0F, 0.1F, -0.5F), 0F, 0F, 0F), 1.25F * size, 0.8F * size, 1.1F, MAIN);
            spike(part, start(at, jitter(r, 10F), 60F + jitter(r, 10F), jitter(r, 8F)), size * (1.6F + 1.3F * r.nextFloat()), 0.7F * size + 0.1F, -8F);
            for (int side = -1; side <= 1; side += 2) {
                taper(part, start(new Vector3f(at).add(side * 0.4F, 0.1F, 0F), side * 78F, 8F, 0F), 0.4F, 0.4F, 0.9F * size, 0.5F, half(SPIKE, false), Layer.ATLAS);
            }
        });
        float side = m.seed() % 2 == 0 ? 1F : -1F; // o lado do crânio sem pele
        float[] f = a.part("HeadFront"), h = a.head();
        if (f != null) {
            box("HeadFront", start(new Vector3f(side * (f[3] - 0.32F), (f[1] + f[4]) / 2F - 0.1F, f[2] + 0.15F), 0F, 0F, 0F), 0.85F, (f[4] - f[1]) * 0.72F, (f[5] - f[2]) * 0.95F, MAIN);
            for (int s = -1; s <= 1; s += 2) {
                teeth("HeadFront", s * (f[3] - 0.12F), f[4] - 0.25F, f[2] + 0.35F, s == side ? 8 : 4, 0.6F, -90F);
            }
        }
        if (h != null) {
            box("Head", start(new Vector3f(side * (h[3] - 0.25F), h[4] - 1.15F, h[2] + 0.2F), 0F, 0F, 0F), 0.75F, 1.1F, (h[5] - h[2]) * 0.8F, MAIN);
            box("Head", start(new Vector3f(side * (h[3] - 0.75F), h[1] + 0.2F, h[2] + 0.3F), 0F, 4F, side * 12F), 1.4F, 0.5F, (h[5] - h[2]) * 0.8F, MAIN);
        }
        if (a.jaw() != null) {
            float[] j = a.jaw();
            for (int s = -1; s <= 1; s += 2) {
                teeth("Jaw", s * (j[3] - 0.15F), j[1] + 0.15F, j[2] + 0.4F, s == side ? 8 : 5, 0.6F, 90F);
            }
        }
        for (String arm : ARMS) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            int axis = longAxis(b);
            float[] half = ringHalf(b, axis);
            // osso à mostra num trecho, e tiras de couro penduradas
            Matrix4f ring = ringFrame(b, axis, 0.35F + 0.3F * r.nextFloat());
            box(arm, new Matrix4f(ring).translate(0F, -0.12F, -1.5F), half[0] * 2F + 0.16F, half[1] * 2F + 0.1F, 3.0F, MAIN);
            int n = arm.endsWith("2") ? 5 : 3;
            for (int k = 0; k < n; k++) {
                Matrix4f at = ringFrame(b, axis, (k + 0.3F + 0.4F * r.nextFloat()) / n);
                Vector3f off = new Vector3f(jitter(r, half[0] * 0.5F), half[1] * 0.85F, 0F);
                Vector3f pivot = new Matrix4f(at).transformPosition(new Vector3f(off));
                strand(arm, pivot, new Matrix4f(at).translate(off).rotateX(rad(-90F)), 3, 1.2F, 0.12F, 1.1F + 0.6F * r.nextFloat(), 0F, 12F, k * 1.6F, Layer.ATLAS);
            }
        }
        float[] c = a.chest();
        if (c != null) {
            for (int k = 0; k < 5; k++) {
                Vector3f p = new Vector3f(jitter(r, c[3] - 0.8F), c[4] - 0.1F, c[2] + 0.8F + (c[5] - c[2] - 1.6F) * k / 4F);
                strand("BodyUpper", p, start(p, jitter(r, 60F), -88F, 0F), 3, 0.9F, 0.12F, 1.0F, 0F, 11F, k * 1.2F, Layer.ATLAS);
            }
        }
    }

    /** Costelas por fora da parte: arcos que saem da espinha e abraçam o flanco. */
    private void ribCage(String part, float[] b, int count, float share, float from, float to, int cell, float thick) {
        if (b == null) {
            return;
        }
        float cx = (b[0] + b[3]) / 2F, cy = (b[1] + b[4]) / 2F;
        float hx = (b[3] - b[0]) / 2F * share, hy = (b[4] - b[1]) / 2F * share;
        for (int k = 0; k < count; k++) {
            float z = b[2] + (b[5] - b[2]) * (k + 0.6F) / (count + 0.2F);
            for (int side = -1; side <= 1; side += 2) {
                Vector3f last = null;
                for (int i = 0; i <= 5; i++) {
                    float ang = from + (to - from) * i / 5F;
                    // seção quase quadrada: o arco acompanha a caixa do corpo
                    float c = (float) Math.cos(rad(ang)), s = (float) Math.sin(rad(ang));
                    float grow = 1F / Math.max(Math.abs(c), Math.abs(s));
                    grow = 1F + (grow - 1F) * 0.8F;
                    Vector3f p = new Vector3f(cx + side * hx * c * grow, cy + hy * s * grow, z + i * 0.16F);
                    if (last != null) {
                        parts.rod(part, last, p, thick * (1F - i * 0.07F), tex(cell, 0.5F, 1.6F), Layer.ATLAS);
                    }
                    last = p;
                }
            }
        }
    }

    /** Fileira de dentes ao longo da boca. */
    private void teeth(String part, float x, float y, float z, int count, float len, float pitch) {
        for (int k = 0; k < count; k++) {
            float l = len * (k % 3 == 0 ? 1.35F : 0.85F + 0.3F * r.nextFloat());
            taper(part, start(new Vector3f(x, y, z + k * 0.52F), 0F, pitch, 0F), 0.4F, 0.36F, l, 0.25F, half(SPIKE, true), Layer.ATLAS);
        }
    }

    // ------------------------------------------------------------------------------------------------ ether

    private void ether() {
        float[] c = a.chest();
        if (c != null) {
            // o núcleo: uma esfera negra flutuando sobre o dorso, com dois anéis
            Vector3f at = new Vector3f(0F, c[1] - 4.4F, (c[2] + c[5]) / 2F + 0.6F);
            parts.sway("BodyUpper", at, 6F, 9F, 6F, 0.04F, 0F, () -> {
                for (float[] s : new float[][]{{2.9F, 1.9F, 1.9F}, {1.9F, 2.9F, 1.9F}, {1.9F, 1.9F, 2.9F}, {2.45F, 2.45F, 2.45F}}) {
                    box("BodyUpper", new Matrix4f().translate(at.x, at.y, at.z - s[2] / 2F), s[0], s[1], s[2], EXTRA);
                }
                parts.add("BodyUpper", new Piece(new Matrix4f().translate(at.x, at.y, at.z - 1.52F), 1.5F, 1.5F, 3.04F, ART, Layer.ATLAS_GLOW));
                parts.add("BodyUpper", new Piece(new Matrix4f().translate(at.x - 1.52F, at.y, at.z).rotateY(rad(90F)), 1.5F, 1.5F, 3.04F, ART, Layer.ATLAS_GLOW));
            });
            for (int k = 0; k < 2; k++) {
                float tilt = k == 0 ? 24F : -38F;
                float radius = k == 0 ? 3.0F : 3.9F;
                parts.sway("BodyUpper", at, 14F, 20F, 14F, 0.05F, k * 2.4F, () -> halo("BodyUpper", at, radius, tilt, 0.26F, LIGHT, 10));
            }
        }
        spikes((part, at, size, i) -> {
            spike(part, start(at, jitter(r, 10F), 54F + jitter(r, 12F), 0F), size * (3.0F + 1.2F * r.nextFloat()), 1.0F * size + 0.2F, 0F);
            float side = i % 2 == 0 ? 1F : -1F;
            spike(part, start(new Vector3f(at).add(side * 0.5F, 0.1F, 0.2F), side * 34F, 40F, 0F), size * 1.9F, 0.7F * size + 0.1F, 0F);
        });
        for (String arm : new String[]{"armL1", "armR1"}) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            // lâminas de cristal nos ombros, abrindo em leque
            int axis = longAxis(b);
            float[] half = ringHalf(b, axis);
            for (int k = 0; k < 4; k++) {
                Matrix4f ring = ringFrame(b, axis, 0.12F + k * 0.13F);
                spike(arm, new Matrix4f(ring).translate(0F, -half[1] * 0.7F, 0F).rotateX(rad(74F - k * 13F)).rotateY(rad(jitter(r, 14F))), 3.6F - k * 0.6F, 1.05F - k * 0.12F, 0F);
            }
        }
        float[] h = a.head();
        if (h != null) {
            for (int side = -1; side <= 1; side += 2) {
                spike("Head", start(new Vector3f(side * (h[3] - 0.2F), h[1] + 1.4F, h[2] + 1.4F), side * 40F, 16F, 0F), 2.6F, 0.8F, 6F);
                spike("Head", start(new Vector3f(side * (h[3] - 0.3F), h[4] - 0.6F, h[2] + 1.6F), side * 46F, -14F, 0F), 1.8F, 0.6F, 6F);
            }
        }
        // cubos que se soltaram do corpo
        for (int k = 0; k < 10; k++) {
            String part = k < 4 ? "Tail5" : k < 7 ? "BodyLower" : "Neck2";
            float[] b = a.part(part);
            if (b == null) {
                continue;
            }
            int cell = k % 3 == 0 ? LIGHT : SECOND;
            float ang = k * 137.5F, d = 2.6F + 1.4F * r.nextFloat(), s = 0.45F + 0.5F * r.nextFloat();
            Vector3f mid = new Vector3f((b[0] + b[3]) / 2F, (b[1] + b[4]) / 2F, b[2] + (b[5] - b[2]) * r.nextFloat());
            parts.sway(part, mid, 10F, 10F, 40F, 0.03F + 0.02F * r.nextFloat(), k * 1.9F, () -> {
                Matrix4f f = new Matrix4f().translate(mid).rotateZ(rad(ang)).translate(d, 0F, -s / 2F).rotateX(rad(ang * 0.7F)).rotateY(rad(ang * 0.4F));
                box(part, f, s, s, s, cell);
            });
        }
    }

    // ------------------------------------------------------------------------------------------------ tornado

    /**
     * A forma mais delicada: nada de placas nem espinhos, só plumas compridas, anéis que flutuam e fitas de ar. A pelagem da
     * espécie continua por baixo, mais clara.
     */
    private void tornado() {
        float[] h = a.head();
        if (h != null) {
            // coroa: cinco plumas varridas para trás, a do meio mais alta
            for (int k = -2; k <= 2; k++) {
                float far = Math.abs(k);
                Vector3f at = new Vector3f(k * 0.55F, h[1] + 0.25F, h[2] + (h[5] - h[2]) * (0.35F + 0.12F * far));
                feather("Head", at, start(at, k * 17F, 46F - far * 9F, 0F), 6.4F - far * 1.1F, 1.5F, -9F, k * 1.1F);
            }
            // cílios longos, que sobem no canto do olho
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 0; k < 3; k++) {
                    Vector3f at = new Vector3f(side * (h[3] - 0.05F), h[1] + 0.75F, h[2] + 0.5F + k * 0.5F);
                    taper("Head", start(at, side * (62F - k * 14F), 24F + k * 7F, 0F), 0.3F, 0.22F, 1.5F + k * 0.35F, 0.1F, half(SPIKE, false), Layer.ATLAS);
                }
            }
            // o halo, inteiro, atrás da nuca: gira devagar
            Vector3f nape = new Vector3f(0F, h[1] - 1.4F, h[5] + 0.6F);
            parts.sway("Head", nape, 4F, 4F, 26F, 0.035F, 0F, () -> {
                wheel("Head", nape, 3.5F, 0.42F, LIGHT, 14);
                wheel("Head", nape, 4.3F, 0.3F, SECOND, 14);
                for (int k = 0; k < 7; k++) {
                    float ang = rad(k * 360F / 7F);
                    Matrix4f ray = new Matrix4f().translate(nape.x + (float) Math.cos(ang) * 4.5F, nape.y + (float) Math.sin(ang) * 4.5F, nape.z).rotateZ(ang).rotateY(rad(62F));
                    taper("Head", ray, 0.7F, 0.24F, 2.4F, 0.05F, half(SPIKE, true), Layer.ATLAS);
                }
            });
        }
        // fitas de vento ao longo do pescoço e do dorso
        String[] from = {"Neck2", "Neck1", "BodyUpper", "BodyLower"};
        for (int n = 0; n < from.length; n++) {
            float[] b = body(from[n]);
            if (b == null) {
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                Vector3f at = onTop(b, 0.45F, side * 0.5F).add(0F, 0.3F, 0F);
                strand(from[n], at, start(at, side * (24F + jitter(r, 5F)), 26F - n * 4F, side * 28F), 6, 1.7F, 0.3F, 2.9F, -7F, 8F, n * 1.3F + side, Layer.ATLAS);
            }
        }
        // o olho do furacão no peito
        float[] c = a.chest();
        if (c != null) {
            Vector3f eye = new Vector3f(0F, c[1] + (c[4] - c[1]) * 0.42F, c[2] - 0.55F);
            parts.sway("BodyUpper", eye, 0F, 0F, 30F, 0.05F, 0F, () -> {
                taper("BodyUpper", new Matrix4f().translate(eye).rotateZ(rad(45F)), 1.5F, 1.5F, 1.2F, 1.3F, UvRect.sheet(32F, 16F, 36F, 32F), Layer.ATLAS_GLOW);
                wheel("BodyUpper", eye, 1.9F, 0.34F, SECOND, 10);
            });
        }
        // o funil: aros cada vez mais largos em volta da cauda, girando
        float[] t3 = a.part("Tail3"), t4 = a.part("Tail4");
        if (t3 != null) {
            funnel("Tail3", (t3[1] + t3[4]) / 2F, t3[2] + 1.2F, 2, 2.3F, 0.45F, 3.0F);
        }
        if (t4 != null) {
            funnel("Tail4", (t4[1] + t4[4]) / 2F, t4[2] + 0.6F, 3, 3.1F, 0.6F, 2.5F);
        }
        funnel("Tail5", 0F, 0.4F, 5, 4.7F, 0.85F, 2.2F);
        for (int k = 0; k < 6; k++) {
            // farrapos de nuvem soltos na boca do funil
            float ang = rad(k * 60F + 20F);
            Vector3f at = new Vector3f((float) Math.cos(ang) * 7.2F, (float) Math.sin(ang) * 7.2F, 8.6F);
            strand("Tail5", new Vector3f(0F, 0F, 8.6F), new Matrix4f().translate(at).rotateZ(ang + rad(90F)).rotateY(rad(58F)), 3, 1.3F, 0.35F, 2.4F, 0F, 9F, k * 1.1F, Layer.ATLAS);
        }
        for (String arm : new String[]{"armL2", "armR2"}) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            int axis = longAxis(b);
            float[] half = ringHalf(b, axis);
            // pulseira de ar no punho e plumas compridas atrás do braço
            Matrix4f ring = ringFrame(b, axis, 0.06F);
            Vector3f mid = ring.transformPosition(new Vector3f());
            parts.sway(arm, mid, 3F, 20F, 3F, 0.06F, 1F, () -> bracelet(arm, ring, Math.max(half[0], half[1]) + 1.1F));
            Vector3f elbow = new Vector3f((b[0] + b[3]) / 2F, (b[1] + b[4]) / 2F, b[5] - 0.2F);
            parts.sway(arm, elbow, 3F, 3F, 2F, 0.05F, 0F, () -> {
                for (int k = 0; k < 5; k++) {
                    Vector3f at = new Vector3f(elbow.x, b[1] + (b[4] - b[1]) * (0.12F + 0.19F * k), elbow.z);
                    quill(arm, new Matrix4f().translate(at).rotateX(rad(-18F - 13F * k)), 7.5F + (k % 2) * 2.2F, 1.8F, -5F);
                }
            });
        }
    }

    /** Pluma em três trechos que balança; a raque é a casa do espinho. */
    private void feather(String part, Vector3f pivot, Matrix4f at, float len, float wide, float bend, float phase) {
        parts.sway(part, pivot, 6F, 5F, 4F, 0.05F, phase, () -> quill(part, at, len, wide, bend));
    }

    private void quill(String part, Matrix4f at, float len, float wide, float bend) {
        float[] w = {0.3F, 0.9F, 1F, 0.03F};
        Matrix4f cur = new Matrix4f(at);
        for (int i = 0; i < 3; i++) {
            float v1 = SPIKE.v1() - (SPIKE.v1() - SPIKE.v0()) * i / 3F, v0 = SPIKE.v1() - (SPIKE.v1() - SPIKE.v0()) * (i + 1) / 3F;
            taper(part, cur, wide * w[i], 0.24F, len / 3F, w[i + 1] / w[i], new UvRect(SPIKE.u0(), v0, SPIKE.u1(), v1), Layer.ATLAS);
            cur.translate(0F, 0F, len / 3F * 0.985F).rotateX(rad(bend));
        }
    }

    /** Barra de um aro, sem as tampas: elas ficam encostadas nas vizinhas, e ninguém as vê. */
    private void bar(String part, Matrix4f at, float w, float h, float l, int cell) {
        float u = cell == SECOND || cell == EXTRA ? 48F : 32F, v = cell == LIGHT || cell == EXTRA ? 16F : 0F;
        taper(part, at, w, h, l, 0.999F, UvRect.sheet(u, v, u + 4F, v + 16F), cell == LIGHT ? Layer.ATLAS_GLOW : Layer.ATLAS);
    }

    /** Aro de pé, no plano xy. */
    private void wheel(String part, Vector3f at, float radius, float thick, int cell, int sides) {
        float len = 2F * radius * (float) Math.tan(Math.PI / sides) + thick * 0.4F;
        for (int i = 0; i < sides; i++) {
            Matrix4f f = new Matrix4f().translate(at).rotateZ(rad(i * 360F / sides)).translate(radius, -len / 2F, 0F).rotateX(rad(-90F));
            bar(part, f, thick, thick, len, cell);
        }
    }

    /** Aros em fila ao longo da cauda, cada um mais largo e com um quinto faltando, balançando em volta do eixo. */
    private void funnel(String part, float y, float z, int count, float radius, float grow, float step) {
        for (int k = 0; k < count; k++) {
            Vector3f at = new Vector3f(0F, y, z + k * step);
            float size = radius + k * grow;
            int cell = k % 3 == 1 ? LIGHT : k % 3 == 2 ? SECOND : MAIN;
            float turn = k * 47F + z * 20F;
            parts.sway(part, at, 5F, 5F, 60F, 0.07F, k * 1.3F + z, () -> {
                int sides = 12;
                float len = 2F * size * (float) Math.tan(Math.PI / sides) + 0.2F;
                for (int i = 0; i < sides - 3; i++) {
                    // cada aro afina para as pontas, como um fio de nuvem
                    float thick = 0.2F + 0.55F * (float) Math.sin(Math.PI * (i + 0.5F) / (sides - 3));
                    Matrix4f f = new Matrix4f().translate(at).rotateZ(rad(turn + i * 360F / sides)).translate(size + i * 0.05F, -len / 2F, i * 0.12F).rotateX(rad(-90F));
                    bar(part, f, thick * 0.6F, thick * 1.5F, len, cell);
                }
            });
        }
    }

    /** Aro aceso em volta de um osso, no quadro de {@code ring}. */
    private void bracelet(String part, Matrix4f ring, float radius) {
        int sides = 12;
        float len = 2F * radius * (float) Math.tan(Math.PI / sides) + 0.15F;
        for (int i = 0; i < sides; i++) {
            Matrix4f f = new Matrix4f(ring).rotateZ(rad(i * 360F / sides)).translate(radius, -len / 2F, 0F).rotateX(rad(-90F));
            bar(part, f, 0.32F, 0.5F, len, i % 4 == 0 ? LIGHT : SECOND);
        }
    }

    /** Anel de barras em volta de {@code at}, deitado e inclinado de {@code tilt} graus. */
    private void halo(String part, Vector3f at, float radius, float tilt, float thick, int cell, int sides) {
        float len = 2F * radius * (float) Math.tan(Math.PI / sides) + thick * 0.6F;
        for (int i = 0; i < sides; i++) {
            if (i % 5 == 4) {
                continue; // partido
            }
            Matrix4f f = new Matrix4f().translate(at).rotateX(rad(tilt)).rotateZ(rad(tilt * 0.6F)).rotateY(rad(i * 360F / sides)).translate(radius, 0F, -len / 2F);
            box(part, f, thick, thick, len, cell);
        }
    }

    // ------------------------------------------------------------------------------------------------ abissal

    private void abyssal() {
        float[] f = a.part("HeadFront"), h = a.head();
        if (h != null) {
            // a isca: uma haste que sai da testa, faz a curva para a frente e termina numa luz
            Vector3f at = new Vector3f(0F, h[1] + 0.3F, h[2] + 0.9F);
            parts.sway("Head", at, 7F, 10F, 5F, 0.05F, 1F, () -> {
                Matrix4f cur = start(at, 180F, 78F, 0F);
                float t = 0.62F;
                for (int k = 0; k < 7; k++) {
                    taper("Head", cur, t, t, 1.45F, 0.88F, half(STRAND, false), Layer.ATLAS);
                    t *= 0.88F;
                    cur.translate(0F, 0F, 1.38F).rotateX(rad(-20F));
                }
                box("Head", new Matrix4f(cur).translate(0F, 0F, -0.1F), 1.35F, 1.35F, 1.35F, LIGHT);
                box("Head", new Matrix4f(cur).translate(0F, 0F, -0.35F), 0.8F, 0.8F, 1.85F, LIGHT);
                for (int k = 0; k < 4; k++) {
                    taper("Head", new Matrix4f(cur).translate(0F, 0F, 1.0F).rotateZ(rad(k * 90F + 45F)).rotateX(rad(32F)), 0.2F, 0.2F, 1.5F, 0.2F, half(STRAND, true), Layer.ATLAS_GLOW);
                }
            });
        }
        if (f != null) {
            for (int side = -1; side <= 1; side += 2) {
                needles("HeadFront", side * (f[3] - 0.1F), f[4] - 0.35F, f[2] + 0.2F, 6, 1.35F, -90F, side);
            }
        }
        float[] j = a.jaw();
        if (j != null) {
            for (int side = -1; side <= 1; side += 2) {
                needles("Jaw", side * (j[3] + 0.05F), j[1] + 0.25F, j[2] + 0.1F, 7, 1.75F, 90F, side);
            }
            for (int k = 0; k < 6; k++) {
                float side = k % 2 == 0 ? 1F : -1F;
                Vector3f at = new Vector3f(side * (j[3] - 0.4F), j[4] - 0.1F, j[2] + 0.9F + (k / 2) * 1.5F);
                strand("Jaw", at, start(at, side * 20F, -62F, 0F), 4, 0.4F, 0.4F, 1.25F, 10F, 11F, k * 1.1F, Layer.ATLAS);
            }
        }
        // vela no dorso: raios com membrana entre eles
        spikes((part, at, size, i) -> {
            float tall = size * (part.startsWith("Tail") ? 2.4F : part.startsWith("Body") ? 3.8F : 2.7F);
            Matrix4f ray = start(at, 0F, 58F, 0F);
            taper(part, ray, 0.36F, 0.36F, tall, 0.3F, half(STRAND, false), Layer.ATLAS);
            box(part, new Matrix4f(ray).translate(0F, 0F, tall - 0.2F), 0.3F, 0.3F, 0.42F, LIGHT);
            // membrana: uma folha atrás do raio, com a borda recortada na textura
            Matrix4f sheet = start(new Vector3f(at).add(0F, 0.2F, 0.1F), 0F, 34F, 0F);
            parts.add(part, new Piece(sheet, 0.1F, tall * 0.85F, tall * 0.95F, ART, Layer.ATLAS));
        });
        // fileiras de fotóforos nos flancos
        for (String part : BACK) {
            float[] b = body(part);
            if (b == null) {
                continue;
            }
            int n = Math.max(2, Math.round((b[5] - b[2]) / 1.9F));
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 0; k < n; k++) {
                    float s = k % 2 == 0 ? 0.5F : 0.34F;
                    float x = side > 0 ? b[3] : b[0];
                    box(part, new Matrix4f().translate(x, b[1] + (b[4] - b[1]) * 0.52F, b[2] + (b[5] - b[2]) * (k + 0.5F) / n - s / 2F), 0.22F, s, s, LIGHT);
                }
            }
        }
        // leme da cauda
        float[] t = a.part("Tail5");
        float end = t == null ? 6F : t[5] - 1.4F;
        for (int k = 0; k < 4; k++) {
            float roll = k * 90F;
            float s = k % 2 == 0 ? 4.6F : 3.2F;
            Vector3f at = new Vector3f(0F, 0F, end);
            parts.sway("Tail5", at, 5F, 7F, 3F, 0.06F, k * 0.8F, () -> {
                Matrix4f fin = new Matrix4f().translate(at).rotateZ(rad(roll)).rotateX(rad(26F)).translate(0F, -s * 0.36F, 0F);
                parts.add("Tail5", new Piece(fin, 0.1F, s * 0.8F, s, ART, Layer.ATLAS));
            });
        }
    }

    private void needles(String part, float x, float y, float z, int count, float len, float pitch, int side) {
        for (int k = 0; k < count; k++) {
            float l = len * (k == 1 ? 1.4F : k % 2 == 0 ? 0.75F : 1.05F) * (0.85F + 0.3F * r.nextFloat());
            // para fora da boca, cruzando com as de cima ou de baixo
            Matrix4f f = start(new Vector3f(x, y, z + k * 0.7F), side * 16F, pitch + jitter(r, 9F), side * (pitch > 0 ? -8F : 8F));
            taper(part, f, 0.3F, 0.3F, l, 0.08F, SPIKE, Layer.ATLAS);
        }
    }

    // ------------------------------------------------------------------------------------------------ phyrexian

    private void phyrexian() {
        float[] h = a.head(), f = a.part("HeadFront");
        if (h != null) {
            // a coroa: lâminas de porcelana em leque, com a nervura de tendão à mostra
            for (int k = 0; k < 9; k++) {
                float off = k - 4F;
                float len = 5.4F - Math.abs(off) * 0.55F;
                Matrix4f blade = new Matrix4f().translate(off * 0.28F, h[1] + 0.35F + Math.abs(off) * 0.24F, h[5] - 1.1F).rotateZ(rad(off * 23F)).rotateX(rad(52F - Math.abs(off) * 3F));
                taper("Head", blade, 0.72F, 0.26F, len * 0.55F, 1.45F, half(SPIKE, false), Layer.ATLAS);
                box("Head", new Matrix4f(blade).translate(0F, 0.2F, 0.1F), 0.3F, 0.2F, len * 0.62F, SECOND);
                taper("Head", new Matrix4f(blade).translate(0F, 0F, len * 0.54F).rotateX(rad(-9F)), 1.04F, 0.36F, len * 0.55F, 0.06F, half(SPIKE, true), Layer.ATLAS);
            }
            // maçãs do rosto: placas que recuam por baixo dos olhos
            for (int side = -1; side <= 1; side += 2) {
                Matrix4f cheek = start(new Vector3f(side * (h[3] + 0.02F), h[4] - 0.75F, h[2] - 0.4F), side * 13F, 9F, 0F);
                parts.add("Head", new Piece(new Matrix4f(cheek), 0.28F, 1.15F, 3.4F, half(SPIKE, false), Layer.ATLAS, 1.05F));
                cheek.translate(0F, 0F, 3.3F).rotateX(rad(12F));
                taper("Head", cheek, 0.29F, 1.2F, 2.0F, 0.08F, half(SPIKE, true), Layer.ATLAS);
            }
        }
        if (f != null) {
            // a máscara do focinho, com a marca na testa
            Matrix4f plate = start(new Vector3f(0F, f[1] - 0.02F, f[2] - 0.15F), 0F, 0F, 0F);
            parts.add("HeadFront", new Piece(plate, (f[3] - f[0]) + 0.24F, 0.36F, (f[5] - f[2]) * 0.92F, ART, Layer.ATLAS));
            for (int side = -1; side <= 1; side += 2) {
                box("HeadFront", start(new Vector3f(side * (f[3] + 0.04F), f[1] + 0.75F, f[2] - 0.05F), 0F, 0F, 0F), 0.24F, 1.35F, (f[5] - f[2]) * 0.72F, MAIN);
                teeth("HeadFront", side * (f[3] - 0.05F), f[4] - 0.3F, f[2] + 0.3F, 6, 0.5F, -90F);
            }
            box("HeadFront", start(new Vector3f(0F, f[1] + 0.9F, f[2] - 0.3F), 0F, 0F, 0F), (f[3] - f[0]) * 0.8F, 1.3F, 0.4F, MAIN);
        }
        // telhas de porcelana descendo pela espinha, sobre um feixe de tendões
        spikes((part, at, size, i) -> {
            Matrix4f tile = start(new Vector3f(at).add(0F, -0.05F, -0.7F), 0F, 20F, 0F);
            taper(part, tile, 2.0F * size, 0.4F, 1.5F * size, 1.15F, half(SPIKE, false), Layer.ATLAS);
            taper(part, new Matrix4f(tile).translate(0F, 0F, 1.45F * size).rotateX(rad(7F)), 2.3F * size, 0.46F, 2.2F * size, 0.05F, half(SPIKE, true), Layer.ATLAS);
            box(part, new Matrix4f(tile).translate(0F, 0.36F, 0.2F), 1.5F * size, 0.36F, 2.2F * size, EXTRA);
        });
        for (String arm : new String[]{"armL1", "armR1"}) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            // ombreiras: três placas que se sobrepõem, a de cima maior, com filete de cobre
            int axis = longAxis(b);
            float[] half = ringHalf(b, axis);
            for (int k = 0; k < 3; k++) {
                Matrix4f ring = ringFrame(b, axis, 0.06F + k * 0.17F);
                float w = half[0] * 2F + 1.3F - k * 0.3F, t = half[1] * 2F + 1.0F - k * 0.22F;
                box(arm, new Matrix4f(ring).translate(0F, 0F, -0.2F), w, t, 2.2F, MAIN);
                box(arm, new Matrix4f(ring).translate(0F, 0F, 1.9F), w + 0.16F, t + 0.16F, 0.3F, EXTRA);
                taper(arm, new Matrix4f(ring).translate(0F, -t / 2F, 0.4F).rotateX(rad(34F)), 1.1F - k * 0.2F, 0.3F, 2.6F - k * 0.5F, 0.06F, half(SPIKE, true), Layer.ATLAS);
            }
        }
        for (String arm : new String[]{"armL2", "armR2"}) {
            float[] b = a.part(arm);
            if (b != null) {
                sleeve(arm, b, 0.3F, 5.0F, MAIN, EXTRA);
                sleeve(arm, b, 0.66F, 4.0F, MAIN, EXTRA);
            }
        }
        ribCage("BodyLower", a.part("BodyLower"), 3, 1.06F, -8F, 80F, EXTRA, 0.34F);
        ribCage("BodyUpper", a.chest(), 3, 1.05F, 6F, 82F, EXTRA, 0.36F);
        // óleo: fios que pingam do queixo, do ventre e da cauda
        drips(5, 1.25F, 0.9F, Layer.ATLAS);
        for (String part : new String[]{"BodyUpper", "BodyLower", "Tail1", "Tail2"}) {
            float[] b = body(part);
            if (b == null) {
                continue;
            }
            for (int k = 0; k < 2; k++) {
                Vector3f p = new Vector3f(jitter(r, (b[3] - b[0]) * 0.3F), b[4] - 0.1F, b[2] + (b[5] - b[2]) * (0.25F + 0.5F * k));
                strand(part, p, start(p, jitter(r, 60F), -88F, 0F), 3, 0.42F, 0.42F, 0.9F + 0.6F * r.nextFloat(), 0F, 8F, k * 2.1F, Layer.ATLAS);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ hollow

    private void hollow() {
        float[] h = a.head(), f = a.part("HeadFront"), j = a.jaw(), c = a.chest();
        if (f != null) {
            // focinho da máscara: uma placa por cima e a fileira de dentes cerrados, dos dois lados
            box("HeadFront", start(new Vector3f(0F, f[1] - 0.02F, f[2] - 0.12F), 0F, 0F, 0F), (f[3] - f[0]) + 0.3F, 0.5F, (f[5] - f[2]) * 0.96F, EXTRA);
            box("HeadFront", start(new Vector3f(0F, f[1] + 0.8F, f[2] - 0.28F), 0F, 0F, 0F), (f[3] - f[0]) + 0.1F, 1.3F, 0.4F, MAIN);
            for (int side = -1; side <= 1; side += 2) {
                blocks("HeadFront", side * (f[3] + 0.04F), f[4] - 0.35F, f[2] - 0.05F, 7, 0.72F);
            }
        }
        if (j != null) {
            for (int side = -1; side <= 1; side += 2) {
                blocks("Jaw", side * (j[3] + 0.04F), j[1] + 0.1F, j[2] - 0.02F, 7, 0.66F);
                box("Jaw", start(new Vector3f(side * (j[3] + 0.02F), j[4] - 0.25F, j[2]), 0F, 0F, 0F), 0.3F, 0.5F, (j[5] - j[2]) * 0.95F, MAIN);
            }
        }
        if (h != null) {
            brow(MAIN, 0.75F);
            // crista: três lâminas de osso que varrem para trás
            for (int k = -1; k <= 1; k++) {
                spike("Head", start(new Vector3f(k * 0.9F, h[1] + 0.2F, h[2] + 1.2F), k * 14F, 26F - Math.abs(k) * 8F, 0F), 4.4F - Math.abs(k) * 1.2F, 0.95F, -8F);
            }
            if (m.keepsClassicHorns() && !m.crystalBones()) {
                for (int side = -1; side <= 1; side += 2) {
                    // chifres de touro, para fora e então para a frente
                    Matrix4f cur = start(new Vector3f(side * (h[3] - 0.5F), h[1] + 0.9F, h[2] + 1.8F), side * 78F, 22F, 0F);
                    float t = 1.3F;
                    for (int k = 0; k < 7; k++) {
                        taper("Head", new Matrix4f(cur).rotateZ(rad(45F)), t, t, 1.3F, k == 6 ? 0.04F : 0.87F, k >= 5 ? half(SPIKE, true) : half(SPIKE, false), Layer.ATLAS);
                        t *= 0.87F;
                        cur.translate(0F, 0F, 1.22F).rotateY(rad(side * 17F)).rotateX(rad(5F));
                    }
                }
            }
            // juba de reiatsu, do vermelho ao negro
            for (int k = 0; k < 9; k++) {
                float off = k - 4F;
                Vector3f p = new Vector3f(off * 0.42F, h[1] + 0.3F + Math.abs(off) * 0.4F, h[5] - 0.6F);
                strand("Head", p, start(p, off * 11F, 30F - Math.abs(off) * 8F, off * 12F), 4, 1.05F, 0.5F, 1.5F, -4F, 12F, k * 1.3F, Layer.ATLAS_GLOW);
            }
        }
        if (c != null) {
            // o buraco: um disco negro com a borda de osso em cada flanco, e a corrente de osso em volta dele
            float cy = (c[1] + c[4]) / 2F, cz = (c[2] + c[5]) / 2F + 0.3F, s = Math.min(c[4] - c[1], c[5] - c[2]) * 0.72F;
            for (int side = -1; side <= 1; side += 2) {
                float x = side > 0 ? c[3] : c[0];
                parts.add("BodyUpper", new Piece(new Matrix4f().translate(x + side * 0.06F, cy, cz - s / 2F), 0.14F, s, s, ART, Layer.ATLAS));
                for (int k = 0; k < 8; k++) {
                    float ang = k * 45F + 22.5F;
                    Vector3f at = new Vector3f(x + side * 0.1F, cy + (float) Math.sin(rad(ang)) * s * 0.47F, cz + (float) Math.cos(rad(ang)) * s * 0.47F);
                    Matrix4f spoke = new Matrix4f().translate(at).rotateX(rad(-ang)).rotateY(rad(side * 38F));
                    taper("BodyUpper", spoke, 0.6F, 0.8F, k % 2 == 0 ? 1.5F : 0.9F, 0.1F, half(SPIKE, true), Layer.ATLAS);
                }
            }
        }
        spikes((part, at, size, i) -> spike(part, start(at, 0F, 50F + jitter(r, 6F), 0F), size * (i % 2 == 0 ? 3.4F : 2.2F), 1.0F * size + 0.15F, -14F));
        for (String arm : ARMS) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            // couraça de osso no braço, com um esporão
            int axis = longAxis(b);
            float[] half = ringHalf(b, axis);
            Matrix4f ring = ringFrame(b, axis, arm.endsWith("1") ? 0.22F : 0.12F);
            box(arm, new Matrix4f(ring).translate(0F, 0F, -1.4F), half[0] * 2F + 0.5F, half[1] * 2F + 0.5F, 2.8F, EXTRA);
            spike(arm, new Matrix4f(ring).translate(0F, -half[1], 0.2F).rotateX(rad(58F)), arm.endsWith("1") ? 3.4F : 2.4F, 0.95F, -10F);
        }
    }

    // ------------------------------------------------------------------------------------------------ vazio

    private void voidborn() {
        float[] h = a.head(), f = a.part("HeadFront"), j = a.jaw(), c = a.chest();
        if (f != null) {
            // a casca do receptáculo: lisa, sem boca, com a rachadura por onde o vazio escorre
            parts.add("HeadFront", new Piece(start(new Vector3f(0F, f[1] - 0.04F, f[2] - 0.2F), 0F, 0F, 0F), (f[3] - f[0]) + 0.3F, 0.42F, (f[5] - f[2]) * 0.98F, ART, Layer.ATLAS));
            for (int side = -1; side <= 1; side += 2) {
                box("HeadFront", start(new Vector3f(side * (f[3] + 0.06F), f[1] + 0.8F, f[2] - 0.12F), 0F, 0F, 0F), 0.26F, 1.5F, (f[5] - f[2]) * 0.8F, MAIN);
            }
            box("HeadFront", start(new Vector3f(0F, f[1] + 0.85F, f[2] - 0.36F), 0F, 0F, 0F), (f[3] - f[0]) * 0.86F, 1.45F, 0.4F, MAIN);
        }
        if (h != null) {
            for (int side = -1; side <= 1; side += 2) {
                // a borda da casca, quebrada em pontas
                for (int k = 0; k < 3; k++) {
                    Matrix4f edge = start(new Vector3f(side * (h[3] + 0.04F), h[1] + 0.5F + k * 0.95F, h[2] + 0.9F + k * 0.3F), side * (9F + k * 4F), 14F - k * 11F, side * 6F);
                    taper("Head", edge, 0.34F, 1.05F, 3.1F - k * 0.55F, 0.1F, half(SPIKE, true), Layer.ATLAS);
                }
                // os olhos da entidade: mais três de cada lado, do maior ao menor, subindo para a nuca
                for (int k = 0; k < 3; k++) {
                    float s = 0.86F - 0.2F * k;
                    Matrix4f eye = start(new Vector3f(side * (h[3] + 0.2F), h[1] + 1.0F - 0.38F * k, h[2] + 2.35F + k * 1.15F), side * 6F, 24F, 0F);
                    box("Head", eye, 0.22F, s * 0.72F, s, LIGHT);
                }
            }
            // da nuca sai o vazio, por baixo da pinça
            for (int k = 0; k < 9; k++) {
                float off = k - 4F;
                Vector3f p = new Vector3f(off * 0.45F, h[1] + 1.1F + Math.abs(off) * 0.35F, h[5] - 0.5F);
                strand("Head", p, start(p, off * 13F, 14F - Math.abs(off) * 7F, off * 10F), 5, 0.95F, 0.7F, 1.6F, k % 2 == 0 ? 9F : -7F, 15F, k * 1.7F, Layer.ATLAS);
            }
        }
        if (j != null) {
            drips(6, 1.15F, 0.9F, Layer.ATLAS);
        }
        // tentáculos no lugar dos espinhos: sobem, dobram e balançam, um ou dois por lugar
        spikes((part, at, size, i) -> {
            int n = part.startsWith("Body") ? 3 : 2;
            for (int k = 0; k < n; k++) {
                float side = n == 1 ? 0F : k - (n - 1) / 2F;
                Vector3f p = new Vector3f(at).add(side * 0.8F, 0.1F, jitter(r, 0.5F));
                float bend = (i + k) % 2 == 0 ? 17F : -13F;
                strand(part, p, start(p, side * 38F + jitter(r, 12F), 62F + jitter(r, 12F), 0F), 5, (0.95F - 0.1F * k) * size + 0.2F, 0.75F * size + 0.15F, 1.25F * size + 0.35F, bend, 15F, i * 0.9F + k * 2.1F, Layer.ATLAS);
            }
        });
        if (c != null) {
            // lascas da casca nos ombros, ainda presas
            for (int side = -1; side <= 1; side += 2) {
                float x = side > 0 ? c[3] : c[0];
                for (int k = 0; k < 4; k++) {
                    Matrix4f shard = start(new Vector3f(x + side * 0.1F, c[1] + 0.8F + 1.35F * k, c[2] + 0.8F + (k % 2) * 1.6F), side * 12F, 34F - 17F * k, 0F);
                    taper("BodyUpper", shard, 0.34F, 1.5F - 0.15F * k, 3.3F - 0.4F * k, 0.12F, half(SPIKE, k % 2 == 0), Layer.ATLAS);
                }
            }
            // e o vazio pingando do ventre
            for (int k = 0; k < 4; k++) {
                Vector3f p = new Vector3f((k % 2 == 0 ? 1F : -1F) * 1.1F, c[4] - 0.1F, c[2] + (c[5] - c[2]) * (0.2F + 0.2F * k));
                strand("BodyUpper", p, start(p, jitter(r, 50F), -80F, 0F), 3, 0.6F, 0.6F, 1.0F, 6F, 10F, k * 1.9F, Layer.ATLAS);
            }
        }
        for (String arm : ARMS) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            int axis = longAxis(b);
            float[] half = ringHalf(b, axis);
            // farrapos do manto, pendurados atrás do braço
            for (int k = 0; k < 3; k++) {
                Vector3f p = new Matrix4f(ringFrame(b, axis, 0.2F + 0.28F * k)).transformPosition(new Vector3f(0F, half[1] * 0.6F, 0F));
                strand(arm, p, start(p, jitter(r, 25F), -38F - 14F * k, 0F), 4, 0.75F, 0.4F, 1.35F, 8F, 13F, k * 2.3F + (arm.startsWith("armL") ? 0F : 1F), Layer.ATLAS);
            }
        }
        // a ponta da cauda se desfaz em tentáculos
        float[] t = a.part("Tail5");
        float end = t == null ? 6F : t[5] + 3F;
        for (int k = 0; k < 7; k++) {
            float ang = rad(k * 360F / 7F);
            Vector3f p = new Vector3f((float) Math.cos(ang) * 0.7F, (float) Math.sin(ang) * 0.7F, end);
            strand("Tail5", p, start(p, (float) Math.cos(ang) * 32F, (float) -Math.sin(ang) * 32F, 0F), 6, 0.95F, 0.95F, 1.75F, k % 2 == 0 ? 10F : -12F, 17F, k * 0.9F, Layer.ATLAS);
        }
    }

    /** Dentes quadrados e cerrados, como os de uma caveira. */
    private void blocks(String part, float x, float y, float z, int count, float tall) {
        for (int k = 0; k < count; k++) {
            box(part, start(new Vector3f(x, y, z + k * 0.62F), 0F, 0F, 0F), 0.3F, tall, 0.5F, MAIN);
        }
    }
}
