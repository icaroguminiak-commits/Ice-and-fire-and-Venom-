package com.glitchcat.poisondragons.client.render.mutation;

import com.glitchcat.poisondragons.client.render.mutation.MorphParts.Anchors;
import com.glitchcat.poisondragons.client.render.mutation.MorphParts.Layer;
import com.glitchcat.poisondragons.client.render.mutation.MorphParts.Piece;
import com.glitchcat.poisondragons.client.render.mutation.MorphParts.Spike;
import com.glitchcat.poisondragons.client.render.mutation.MorphParts.UvRect;
import com.glitchcat.poisondragons.genetics.DragonMorphology;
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
 * A pelagem do dragão dos ventos: mechas pontudas nas bochechas, no queixo, no pescoço, no peito e nas coxas, orelhas finas,
 * duas fitas compridas que saem da nuca e ondulam sobre o dorso, anéis de aço escovado e a turbina na cauda.
 * <p>
 * As mechas do dorso usam a pele do próprio dragão e seguem as cores dos genes; as fitas, o peito, o aço e as penas têm o atlas
 * da espécie ({@code tools/vento.py}).
 */
final class WindParts {
    // cada casa tem quatro colunas, uma por lado da peça; aqui fica a primeira, com a ponta em cima
    private static final UvRect COAT = UvRect.px(74.5F, 47.5F, 75.75F, 53.5F);
    private static final UvRect TUFT = UvRect.atlas(0F, 0F, 2F, 16F);
    private static final UvRect FEATHER = UvRect.atlas(0F, 16F, 4F, 32F);
    private static final UvRect STEEL = UvRect.atlas(24F, 0F, 32F, 8F), STEEL_DARK = UvRect.atlas(24F, 8F, 32F, 16F);
    private static final UvRect CORE = UvRect.atlas(24F, 16F, 32F, 24F);

    private final MorphParts parts;
    private final Anchors a;
    private final Random r;

    private WindParts(MorphParts parts, Anchors a, Random r) {
        this.parts = parts;
        this.a = a;
        this.r = r;
    }

    static void grow(MorphParts parts, DragonMorphology m, Anchors a, Random r) {
        WindParts p = new WindParts(parts, a, r);
        p.head(m.keepsClassicHorns() && !m.crystalBones());
        p.neck();
        p.chest();
        p.limbs();
        if (!m.crystalBones()) {
            p.back();
        }
        p.tail();
        p.wings();
    }

    /** Mecha achatada em dois trechos, que engrossa e fecha em ponta, curvando {@code bend} graus. */
    private void tuft(String part, Matrix4f at, float len, float wide, float bend, UvRect uv) {
        Layer layer = uv == COAT ? Layer.BODY : Layer.ATLAS;
        float mid = (uv.v0() + uv.v1()) / 2F;
        Matrix4f f = new Matrix4f(at);
        parts.add(part, new Piece(new Matrix4f(f), wide * 0.8F, wide * 0.42F, len * 0.45F, new UvRect(uv.u0(), mid, uv.u1(), uv.v1()), layer, 1.25F));
        f.translate(0F, 0F, len * 0.43F).rotateX(rad(bend));
        parts.add(part, new Piece(f, wide, wide * 0.52F, len * 0.57F, new UvRect(uv.u0(), uv.v0(), uv.u1(), mid), layer, 0.04F));
    }

    private UvRect coat() {
        return r.nextInt(3) == 0 ? TUFT : COAT;
    }

    // ------------------------------------------------------------------------------------------------ cabeça

    private void head(boolean ears) {
        float[] h = a.head();
        if (h == null) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            // bochechas: três mechas varridas para trás, a do meio mais comprida
            for (int k = 0; k < 3; k++) {
                Vector3f at = new Vector3f(side * (h[3] - 0.3F), h[1] + 1.1F + k * 0.85F, h[5] - 1.6F - k * 0.3F);
                tuft("Head", start(at, side * (30F + k * 7F), 10F - k * 20F, 0F), k == 1 ? 4.2F : 3.2F, 1.35F, -8F, TUFT);
            }
            if (ears) {
                // orelhas finas e pontudas no lugar dos chifres
                Vector3f at = new Vector3f(side < 0 ? a.hornR() : a.hornL());
                tuft("Head", start(at, side * 30F, 44F, side * 30F), 4.4F, 1.5F, -16F, COAT);
                tuft("Head", start(new Vector3f(at).add(side * 0.15F, -0.18F, -0.12F), side * 30F, 44F, side * 30F), 3.2F, 0.85F, -14F, TUFT);
            }
            ribbon(side, new Vector3f(side * 0.75F, h[1] + 0.35F, h[5] - 0.7F), 9, 1.0F, 27F, side * 1.4F);
            ribbon(side, new Vector3f(side * 1.25F, h[1] + 1.0F, h[5] - 0.6F), 6, 0.72F, 12F, side * 1.4F + 2.2F);
        }
        // topete
        for (int k = 0; k < 3; k++) {
            float off = k - 1F;
            tuft("Head", start(new Vector3f(off * 0.7F, h[1] + 0.2F, h[2] + (h[5] - h[2]) * 0.35F), off * 16F, 30F - Math.abs(off) * 8F, 0F),
                    3.6F - Math.abs(off) * 0.8F, 1.2F, -14F, k == 1 ? TUFT : COAT);
        }
        float[] j = a.jaw();
        if (j != null) {
            for (int k = 0; k < 4; k++) {
                float side = k % 2 == 0 ? 1F : -1F;
                Vector3f at = new Vector3f(side * (j[3] - 0.5F), j[4] - 0.2F, j[5] - 0.8F - (k / 2) * 1.2F);
                tuft("Jaw", start(at, side * 14F, -38F, 0F), 2.7F - (k / 2) * 0.7F, 1.0F, 12F, TUFT);
            }
        }
    }

    /** Fita comprida que sobe da nuca e desce ondulando para trás; cada uma no seu ritmo. */
    private void ribbon(int side, Vector3f at, int segs, float size, float rise, float phase) {
        parts.sway("Head", at, 5F * size, 6F, 4F, 0.05F, phase, () -> {
            Matrix4f cur = start(at, side * 15F, rise, side * 24F);
            for (int i = 0; i < segs; i++) {
                float w0 = ribbonWidth(i / (float) segs) * size, w1 = ribbonWidth((i + 1F) / segs) * size;
                float len = 3.3F * size;
                // a casa da fita tem 32 texels: a ponta em cima
                UvRect uv = UvRect.atlas(16F, 32F * (1F - (i + 1F) / segs), 18F, 32F * (1F - i / (float) segs));
                parts.add("Head", new Piece(new Matrix4f(cur), w0, w0 * 0.24F, len, uv, Layer.ATLAS, w1 / w0));
                cur.translate(0F, 0F, len * 0.985F).rotateX(rad(-6.5F + 9F * (float) Math.sin(i * 1.15F + phase)))
                        .rotateY(rad(side * 5F * (float) Math.cos(i * 0.9F + phase)));
            }
        });
    }

    private static float ribbonWidth(float t) {
        return 0.03F + 2.3F * (float) Math.pow(Math.sin(Math.PI * Math.min(1F, 0.16F + 0.84F * t)), 0.75);
    }

    // ------------------------------------------------------------------------------------------------ pescoço e peito

    private void neck() {
        String[] necks = {"Neck3", "Neck2", "Neck1"};
        for (int n = 0; n < necks.length; n++) {
            float[] b = a.part(necks[n]);
            if (b == null) {
                continue;
            }
            int rows = 3;
            for (int k = 0; k < rows; k++) {
                float z = b[2] + (b[5] - b[2]) * (k + 0.35F) / rows;
                for (int side = -1; side <= 1; side += 2) {
                    tuft(necks[n], start(new Vector3f(side * (b[3] - 0.35F), b[1] + (b[4] - b[1]) * 0.35F, z), side * (22F + jitter(r, 6F)), 6F + jitter(r, 8F), 0F),
                            2.9F + n * 0.5F + r.nextFloat() * 0.6F, 1.35F, -4F, coat());
                    tuft(necks[n], start(new Vector3f(side * (b[3] - 0.7F), b[4] - 0.4F, z), side * (16F + jitter(r, 6F)), -30F + jitter(r, 8F), 0F),
                            2.6F + n * 0.5F + r.nextFloat() * 0.6F, 1.3F, 8F, TUFT);
                }
            }
        }
        // o meio de Neck2 é da coleira
        band("Neck3", 0.55F, 1.0F, 0.30F);
        band("Neck1", 0.45F, 1.25F, 0.34F);
    }

    /** O peito em V: fileiras de mechas claras que descem da base do pescoço. */
    private void chest() {
        float[] c = a.chest();
        if (c == null) {
            return;
        }
        float tall = c[4] - c[1];
        for (int row = 0; row < 4; row++) {
            int n = 5 - row;
            for (int k = 0; k < n; k++) {
                float off = n == 1 ? 0F : k / (n - 1F) * 2F - 1F;
                Vector3f at = new Vector3f(off * (c[3] - 0.7F) * (1F - row * 0.16F), c[1] + tall * (0.42F + 0.15F * row), c[2] + 0.35F + row * 0.35F);
                float len = 4.4F - Math.abs(off) * 1.1F - row * 0.2F + r.nextFloat() * 0.5F;
                tuft("BodyUpper", start(at, 180F - off * 38F, -56F - row * 4F, 0F), len, 2.0F, -34F, TUFT);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 3; k++) {
                Vector3f at = new Vector3f(side * (c[3] - 0.3F), c[1] + tall * (0.45F + 0.16F * k), c[2] + (c[5] - c[2]) * (0.3F + 0.2F * k));
                tuft("BodyUpper", start(at, side * (26F + jitter(r, 5F)), -12F - k * 12F, 0F), 4.0F + r.nextFloat(), 1.9F, 4F, coat());
            }
        }
        float[] b = a.part("BodyLower");
        if (b != null) {
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 0; k < 3; k++) {
                    Vector3f at = new Vector3f(side * (b[3] - 0.35F), b[4] - 0.7F - (k % 2) * 0.8F, b[2] + (b[5] - b[2]) * (0.15F + 0.28F * k));
                    tuft("BodyLower", start(at, side * 18F, -26F + jitter(r, 6F), 0F), 3.2F + r.nextFloat() * 0.7F, 1.6F, 8F, TUFT);
                }
            }
        }
    }

    /** Crina baixa no lugar dos espinhos. */
    private void back() {
        for (Spike s : a.spikes()) {
            float size = 0.65F + 0.14F * Math.min(5F, s.length());
            for (int k = -1; k <= 1; k++) {
                tuft(s.part(), start(new Vector3f(k * 0.55F * size, s.y() + 0.45F, s.z() + Math.abs(k) * 0.3F), k * 17F, 28F - Math.abs(k) * 9F, 0F),
                        (3.7F - Math.abs(k) * 0.7F) * size, 1.35F * size, -15F, k == 0 ? TUFT : COAT);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ pernas

    private void limbs() {
        for (String thigh : new String[]{"ThighL", "ThighR"}) {
            float[] b = a.part(thigh);
            if (b == null) {
                continue;
            }
            float side = Math.signum(b[0] + b[3]);
            if (side == 0F) {
                side = thigh.endsWith("L") ? 1F : -1F;
            }
            float cx = (b[0] + b[3]) / 2F, hx = (b[3] - b[0]) / 2F, tall = b[4] - b[1];
            for (int k = 0; k < 7; k++) {
                float u = k / 6F;
                Vector3f at = new Vector3f(cx + side * (hx - 0.15F) * (0.6F + 0.4F * (float) Math.sin(Math.PI * u)), b[1] + tall * (0.12F + 0.72F * u), b[5] - 0.6F - (k % 2) * 1.3F);
                tuft(thigh, start(at, side * (30F - 16F * u), -14F - 34F * u + jitter(r, 6F), 0F), 4.4F - 1.2F * u + r.nextFloat() * 0.6F, 1.9F - 0.4F * u, 6F, k % 2 == 0 ? COAT : TUFT);
            }
        }
        for (String leg : new String[]{"LegL", "LegR", "armL1", "armR1"}) {
            band(leg, leg.startsWith("arm") ? 0.82F : 0.62F, 1.1F, 0.26F);
        }
    }

    // ------------------------------------------------------------------------------------------------ aço

    /** Anel de aço escovado em volta da parte, com um sulco escuro no meio. */
    private void band(String part, float u, float len, float thick) {
        float[] b = a.part(part);
        if (b == null) {
            return;
        }
        int axis = longAxis(b);
        Matrix4f ring = ringFrame(b, axis, u);
        float[] h = ringHalf(b, axis);
        steel(part, ring, h[0] + thick, h[1] + thick, -len / 2F, len * 0.42F, STEEL);
        steel(part, ring, h[0] + thick * 0.45F, h[1] + thick * 0.45F, -len * 0.1F, len * 0.2F, STEEL_DARK);
        steel(part, ring, h[0] + thick, h[1] + thick, len * 0.08F, len * 0.42F, STEEL);
    }

    private void steel(String part, Matrix4f ring, float hx, float hy, float z, float len, UvRect uv) {
        parts.add(part, new Piece(new Matrix4f(ring).translate(0F, 0F, z), hx * 2F, hy * 2F, len, uv, Layer.ATLAS));
    }

    /** A turbina: dois aros de aço, um miolo aceso entre eles e palhetas inclinadas, e a pluma no fim da cauda. */
    private void tail() {
        float[] b = a.part("Tail4");
        if (b != null) {
            Matrix4f ring = ringFrame(b, 2, 0.5F);
            float[] h = ringHalf(b, 2);
            float hx = h[0] + 0.55F, hy = h[1] + 0.55F;
            steel("Tail4", ring, hx, hy, -2.6F, 0.8F, STEEL);
            steel("Tail4", ring, hx, hy, 1.8F, 0.8F, STEEL);
            parts.add("Tail4", new Piece(new Matrix4f(ring).translate(0F, 0F, -1.9F), h[0] * 2F + 0.3F, h[1] * 2F + 0.3F, 3.8F, CORE, Layer.ATLAS_GLOW));
            for (int k = 0; k < 8; k++) {
                float ang = rad(k * 45F);
                Matrix4f vane = new Matrix4f(ring).translate((float) Math.cos(ang) * (h[0] + 0.45F), (float) Math.sin(ang) * (h[1] + 0.45F), -1.9F)
                        .rotateZ(ang).rotateX(rad(-22F));
                parts.add("Tail4", new Piece(vane, 0.75F, 0.28F, 4.0F, k % 2 == 0 ? STEEL : STEEL_DARK, Layer.ATLAS));
            }
        }
        for (String part : new String[]{"Tail1", "Tail2", "Tail3"}) {
            float[] t = a.part(part);
            if (t == null) {
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 0; k < 2; k++) {
                    Vector3f at = new Vector3f(side * (t[3] - 0.3F), t[4] - 0.8F - k * 0.5F, t[2] + (t[5] - t[2]) * (0.2F + 0.45F * k));
                    tuft(part, start(at, side * 20F, -16F + jitter(r, 7F), 0F), 3.0F + r.nextFloat() * 0.6F, 1.4F, 5F, coat());
                }
            }
        }
        for (int k = 0; k < 7; k++) {
            float off = k - 3F;
            Vector3f at = new Vector3f(off * 0.12F, -0.1F, 3.4F);
            float len = 11F - Math.abs(off) * 1.7F;
            parts.sway("Tail5", at, 7F, 8F, 5F, 0.06F, k * 0.8F, () -> plume("Tail5", start(at, off * 15F, 8F - Math.abs(off) * 7F, off * 12F), len, 2.1F, 7F));
        }
    }

    /** Pena comprida em três trechos que fecha em ponta. */
    private void plume(String part, Matrix4f at, float len, float wide, float bend) {
        Matrix4f cur = new Matrix4f(at);
        float[] w = {0.35F, 0.85F, 1F, 0.03F};
        for (int i = 0; i < 3; i++) {
            float v1 = FEATHER.v1() - (FEATHER.v1() - FEATHER.v0()) * i / 3F, v0 = FEATHER.v1() - (FEATHER.v1() - FEATHER.v0()) * (i + 1) / 3F;
            parts.add(part, new Piece(new Matrix4f(cur), wide * w[i], 0.2F, len / 3F, new UvRect(FEATHER.u0(), v0, FEATHER.u1(), v1), Layer.ATLAS, w[i + 1] / w[i]));
            cur.translate(0F, 0F, len / 3F * 0.985F).rotateX(rad(bend));
        }
    }

    // ------------------------------------------------------------------------------------------------ asas

    /** Penas pontudas e desiguais atrás do braço da asa, e mechas no ombro. */
    private void wings() {
        for (String arm : new String[]{"armL2", "armR2"}) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            int n = parts.recolored ? 5 : 9; // o Tornado põe as plumas dele no meio destas
            for (int k = 0; k < n; k++) {
                float u = (k + 0.4F) / n;
                Matrix4f at = new Matrix4f().translate((b[0] + b[3]) / 2F, b[1] + (b[4] - b[1]) * u, b[5] - 0.25F).rotateX(rad(-24F - 34F * u + jitter(r, 6F)));
                plume(arm, at, 5.2F + (k % 3) * 1.5F + r.nextFloat(), 2.1F, -4F);
            }
        }
        for (String arm : new String[]{"armL1", "armR1"}) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            for (int k = 0; k < 4; k++) {
                Matrix4f at = new Matrix4f().translate((b[0] + b[3]) / 2F, b[1] + (b[4] - b[1]) * (0.1F + 0.2F * k), b[5] - 0.3F).rotateX(rad(-20F - 9F * k));
                tuft(arm, at, 4.0F + r.nextFloat(), 1.7F, 0F, k % 2 == 0 ? TUFT : COAT);
            }
        }
    }
}
