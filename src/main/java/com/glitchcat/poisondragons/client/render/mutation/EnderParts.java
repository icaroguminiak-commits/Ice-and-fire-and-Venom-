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
 * As peças do dragão do End, tiradas do que existe lá: as placas cinzentas do Ender Dragon no dorso, na testa e nas narinas; um
 * Cristal do End preso na pinça que os chifres formam; um Olho do End no papo, numa moldura de portal; braçadeiras de púrpura; varas do
 * End nos punhos das asas; e coro florescendo na cauda, com lascas de obsidiana em volta da ponta.
 */
final class EnderParts {
    /** Atlas de {@code tools/fim.py}, em casas de 8x8. */
    private static final UvRect PLATE = cell(0, 0), PLATE_DARK = cell(1, 0), OBSIDIAN = cell(2, 0), FRAME = cell(3, 0);
    private static final UvRect PURPUR = cell(0, 1), ROD = cell(1, 1), STEM = cell(2, 1), FLOWER = cell(3, 1);
    private static final UvRect CORE = cell(0, 2), GLASS = cell(1, 2), EYE = cell(2, 2), ROD_BASE = cell(3, 2);

    private final MorphParts parts;
    private final Anchors a;
    private final Random r;

    private EnderParts(MorphParts parts, Anchors a, Random r) {
        this.parts = parts;
        this.a = a;
        this.r = r;
    }

    private static UvRect cell(int x, int y) {
        return UvRect.atlas(x * 8F, y * 8F, x * 8F + 8F, y * 8F + 8F);
    }

    static void grow(MorphParts parts, DragonMorphology m, Anchors a, Random r) {
        EnderParts p = new EnderParts(parts, a, r);
        p.head();
        if (!m.crystalBones()) {
            p.back();
        }
        p.chest();
        p.bracers();
        p.wings();
        p.tail();
    }

    private void box(String part, Matrix4f at, float w, float h, float l, UvRect uv) {
        parts.add(part, new Piece(new Matrix4f(at), w, h, l, uv, Layer.ATLAS));
    }

    private void lit(String part, Matrix4f at, float w, float h, float l, UvRect uv) {
        parts.add(part, new Piece(new Matrix4f(at), w, h, l, uv, Layer.ATLAS_GLOW));
    }

    /** Um cubo de lado {@code s} centrado em {@code at}. */
    private void cube(String part, Matrix4f at, float s, UvRect uv, boolean glow) {
        Matrix4f f = new Matrix4f(at).translate(0F, 0F, -s / 2F);
        if (glow) {
            lit(part, f, s, s, s, uv);
        } else {
            box(part, f, s, s, s, uv);
        }
    }

    // ------------------------------------------------------------------------------------------------ cabeça

    private void head() {
        float[] h = a.head();
        if (h == null) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            // as duas placas em pé na testa, como as do Ender Dragon
            Vector3f at = new Vector3f(side * (h[3] - 0.75F), h[1] + 0.25F, h[2] + (h[5] - h[2]) * 0.42F);
            Matrix4f plate = start(at, 0F, 78F, side * 6F);
            box("Head", plate, 0.62F, 1.9F, 1.6F, PLATE);
            box("Head", plate.translate(0F, 0.35F, 1.45F), 0.5F, 1.0F, 0.65F, PLATE_DARK);
            // sobrancelha
            box("Head", start(new Vector3f(side * (h[3] - 0.1F), h[1] + 0.55F, h[2] + 0.5F), side * 5F, 10F, 0F), 0.5F, 0.55F, (h[5] - h[2]) * 0.62F, PLATE_DARK);
        }
        float[] snout = a.part("HeadFront");
        if (snout != null) {
            for (int side = -1; side <= 1; side += 2) {
                box("HeadFront", new Matrix4f().translate(side * (snout[3] - 0.55F), snout[1] - 0.12F, snout[2] + 0.55F), 0.55F, 0.5F, 1.1F, PLATE);
            }
        }
        crystal(MorphParts.crystalSpot(h), 1.15F);
    }

    /** O Cristal do End: um cubo de vidro dentro de outro, tortos entre si, e o miolo aceso. */
    private void crystal(Vector3f at, float size) {
        parts.sway("Head", at, 16F, 55F, 10F, 0.045F, 0.4F, () -> cube("Head", tilted(at, 0F), 1.9F * size, GLASS, true));
        parts.sway("Head", at, 24F, 70F, 18F, 0.06F, 2.6F, () -> cube("Head", tilted(at, 40F), 1.35F * size, GLASS, true));
        parts.sway("Head", at, 30F, 80F, 24F, 0.08F, 4.4F, () -> cube("Head", tilted(at, 15F), 0.8F * size, CORE, true));
    }

    private static Matrix4f tilted(Vector3f at, float turn) {
        return new Matrix4f().translate(at).rotateY(rad(45F + turn)).rotateX(rad(35.3F)).rotateZ(rad(45F));
    }

    // ------------------------------------------------------------------------------------------------ dorso e peito

    /** Placas baixas e retas no lugar dos espinhos. */
    private void back() {
        for (Spike s : a.spikes()) {
            float size = 0.7F + 0.13F * Math.min(5F, s.length());
            Matrix4f at = start(new Vector3f(0F, s.y() + 0.5F, s.z()), 0F, 64F, 0F);
            box(s.part(), at, 0.72F * size, 2.1F * size, 1.75F * size, PLATE);
            box(s.part(), at.translate(0F, 0.4F * size, 1.6F * size), 0.56F * size, 1.15F * size, 0.8F * size, PLATE_DARK);
        }
    }

    private void chest() {
        float[] c = a.part("Neck1");
        if (c == null) {
            return;
        }
        // moldura de portal no papo, virada para a frente e para baixo (a frente do peito fica atrás do pescoço), com o Olho do End
        Matrix4f at = new Matrix4f().translate(0F, c[4] - 0.2F, (c[2] + c[5]) / 2F).rotateX(rad(68F));
        box("Neck1", new Matrix4f(at).translate(0F, 0F, -0.75F), 3.6F, 3.6F, 1.0F, FRAME);
        lit("Neck1", new Matrix4f(at).translate(0F, 0F, -1.35F), 2.1F, 2.1F, 1.0F, EYE);
        for (int k = 0; k < 4; k++) {
            Matrix4f corner = new Matrix4f(at).rotateZ(rad(90F * k)).translate(1.75F, 1.75F, -1.0F);
            box("Neck1", corner, 0.8F, 0.8F, 1.25F, OBSIDIAN);
        }
    }

    // ------------------------------------------------------------------------------------------------ patas e asas

    private void bracers() {
        for (String part : new String[]{"LegL", "LegR", "armL1", "armR1"}) {
            band(part, part.startsWith("arm") ? 0.80F : 0.55F, 1.7F, 0.28F);
        }
        // o meio de Neck2 é da coleira
        band("Neck3", 0.5F, 1.2F, 0.24F);
        band("Tail2", 0.5F, 1.5F, 0.26F);
    }

    /** Braçadeira de púrpura entre dois filetes de pedra do End. */
    private void band(String part, float u, float len, float thick) {
        float[] b = a.part(part);
        if (b == null) {
            return;
        }
        int axis = longAxis(b);
        Matrix4f ring = ringFrame(b, axis, u);
        float[] h = ringHalf(b, axis);
        float w = (h[0] + thick) * 2F, t = (h[1] + thick) * 2F;
        box(part, new Matrix4f(ring).translate(0F, 0F, -len * 0.36F), w, t, len * 0.72F, PURPUR);
        box(part, new Matrix4f(ring).translate(0F, 0F, -len * 0.5F), w + 0.3F, t + 0.3F, len * 0.16F, FRAME);
        box(part, new Matrix4f(ring).translate(0F, 0F, len * 0.34F), w + 0.3F, t + 0.3F, len * 0.16F, FRAME);
    }

    private void wings() {
        for (String arm : new String[]{"armL2", "armR2"}) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            float x = (b[0] + b[3]) / 2F;
            // varas do End atrás do braço, da mais comprida à mais curta
            for (int k = 0; k < 3; k++) {
                rod(arm, new Matrix4f().translate(x, b[1] + (b[4] - b[1]) * (0.12F + 0.2F * k), b[5] - 0.2F).rotateX(rad(26F - 20F * k)), 4.4F - 0.9F * k);
            }
        }
    }

    private void rod(String part, Matrix4f at, float len) {
        box(part, at, 1.1F, 1.1F, 0.4F, ROD_BASE);
        lit(part, new Matrix4f(at).translate(0F, 0F, 0.35F), 0.5F, 0.5F, len, ROD);
    }

    // ------------------------------------------------------------------------------------------------ cauda

    private void tail() {
        for (String part : new String[]{"Tail3", "Tail4"}) {
            float[] t = a.part(part);
            if (t == null) {
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                chorus(part, new Vector3f(side * (t[3] - 0.25F), t[1] + 0.5F, t[2] + (t[5] - t[2]) * (0.45F + jitter(r, 0.15F))), side, part.equals("Tail4") ? 0.8F : 1F);
            }
        }
        // a ponta: um botão de coro e lascas de obsidiana flutuando em volta
        float[] end = a.part("Tail5");
        if (end == null) {
            return;
        }
        // depois de Tail5 o modelo ainda tem a clava, com mais oito de comprimento
        float y = 0.2F, z = end[5] + 7.5F;
        cube("Tail5", new Matrix4f().translate(0F, y, z + 0.4F), 2.5F, FLOWER, false);
        cube("Tail5", new Matrix4f().translate(0F, y, z + 2.0F), 1.7F, FLOWER, true);
        for (int k = 0; k < 5; k++) {
            float ang = rad(72F * k);
            Vector3f at = new Vector3f((float) Math.cos(ang) * 2.9F, y + (float) Math.sin(ang) * 2.9F, z + (k % 2) * 1.1F);
            parts.sway("Tail5", new Vector3f(0F, y, z), 7F, 7F, 26F, 0.05F, k * 0.35F, () -> {
                Matrix4f f = new Matrix4f().translate(at).rotateZ(ang).rotateY(rad(18F));
                parts.add("Tail5", new Piece(new Matrix4f(f), 0.7F, 0.5F, 2.4F, OBSIDIAN, Layer.ATLAS, 0.08F));
                parts.add("Tail5", new Piece(f.rotateY(rad(180F)), 0.7F, 0.5F, 1.1F, OBSIDIAN, Layer.ATLAS, 0.08F));
            });
        }
    }

    /** Um galho de coro em cubos, que dobra em ângulos retos e abre uma flor. */
    private void chorus(String part, Vector3f at, int side, float s) {
        parts.sway(part, at, 3F, 4F, 3F, 0.04F, at.z, () -> {
            Matrix4f f = start(at, side * 62F, 38F, 0F);
            box(part, f, 0.75F * s, 0.75F * s, 2.0F * s, STEM);
            cube(part, f.translate(0F, 0F, 2.2F * s), 1.1F * s, STEM, false);
            Matrix4f up = new Matrix4f(f).rotateX(rad(56F));
            box(part, up, 0.65F * s, 0.65F * s, 2.1F * s, STEM);
            cube(part, up.translate(0F, 0F, 2.5F * s), 1.55F * s, FLOWER, true);
            Matrix4f out = new Matrix4f(f).rotateX(rad(-34F));
            box(part, out, 0.6F * s, 0.6F * s, 1.6F * s, STEM);
            cube(part, out.translate(0F, 0F, 1.9F * s), 1.15F * s, FLOWER, true);
        });
    }
}
