package com.glitchcat.poisondragons.client.texture;

import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;

/**
 * Maquiagem do dragão de bactéria: delineado de gatinho e sombra em cima dos olhos, puxados para trás, rubor claro nas
 * bochechas e o focinho em rosa pastel. Só na cabeça, em volta do olho original do modelo (os cílios são peças, em
 * {@code MorphParts}).
 */
final class MakeupPainter {
    private static final float[] SHADOW = ColorMath.toOklab(0xC2185B);
    private static final float[] BLUSH = ColorMath.toOklab(0xFF7FAE);
    private static final float[] PASTEL = ColorMath.toOklab(0xFFD0E2);
    private static final int LINER = 0xFF33081F;
    private static final int PUPIL = 0xFF1A0410;

    private MakeupPainter() {
    }

    /** @param eyes máscara dos olhos originais (não é pintada) */
    static void paint(DragonSurfaceMap surf, DragonPhenotype ph, int[] body, boolean[] eyes) {
        if (surf == null || !ph.bacterial() || eyes.length != body.length || surf.pos.length != body.length * 3) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            double cx = 0, cy = 0, cz = 0;
            int count = 0;
            float top = Float.MAX_VALUE, bottom = -Float.MAX_VALUE, front = Float.MAX_VALUE, back = -Float.MAX_VALUE;
            for (int i = 0; i < eyes.length; i++) {
                if (eyes[i] && surf.face[i] >= 0 && surf.pos[i * 3] * side > 0) {
                    cx += surf.pos[i * 3];
                    cy += surf.pos[i * 3 + 1];
                    cz += surf.pos[i * 3 + 2];
                    top = Math.min(top, surf.pos[i * 3 + 1]);
                    bottom = Math.max(bottom, surf.pos[i * 3 + 1]);
                    front = Math.min(front, surf.pos[i * 3 + 2]);
                    back = Math.max(back, surf.pos[i * 3 + 2]);
                    count++;
                }
            }
            if (count == 0) {
                continue;
            }
            cx /= count;
            cy /= count;
            cz /= count;
            for (int i = 0; i < body.length; i++) {
                if (surf.face[i] < 0 || eyes[i] || (body[i] >>> 24) == 0 || surf.pos[i * 3] * side <= 0 || !surf.faceName(i).startsWith("Head")) {
                    continue;
                }
                double dx = surf.pos[i * 3] - cx, dy = surf.pos[i * 3 + 1] - cy, dz = surf.pos[i * 3 + 2] - cz;
                float y = surf.pos[i * 3 + 1], z = surf.pos[i * 3 + 2];
                if (surf.faceName(i).startsWith("Head:") || surf.faceName(i).equals("Head")) {
                    if (y >= top - 0.05F && y <= bottom + 0.05F && z >= front - 0.05F && z <= back + 0.05F) {
                        body[i] = PUPIL;
                        continue;
                    }
                    // delineado: uma linha rente ao olho que sobe num rabinho para trás
                    float line = z <= back ? top - 0.24F : top - 0.24F - (z - back) * 0.6F;
                    if (z >= front - 0.3F && z <= back + 1.1F && Math.abs(y - line) < 0.2F) {
                        body[i] = LINER;
                        continue;
                    }
                }
                // sombra: acima do olho (y para cima é negativo), mais comprida para trás
                double up = Math.sqrt(dx * dx + dy * dy * 1.4 + Math.pow(dz > 0 ? dz * 0.6 : dz, 2));
                float shadow = dy < 0.35 ? (float) DragonNoise.smoothstep(2.1, 0.7, up) * 0.8f : 0f;
                double low = Math.sqrt(dx * dx + Math.pow(dy - 1.3, 2) + Math.pow(dz - 0.8, 2));
                float blush = (float) DragonNoise.smoothstep(1.5, 0.3, low) * 0.6f;
                // o focinho clareia do olho até a ponta
                float muzzle = (float) DragonNoise.smoothstep(-0.6, -5.5, dz) * 0.62f;
                if (shadow <= 0.01f && blush <= 0.01f && muzzle <= 0.01f) {
                    continue;
                }
                float[] c = ColorMath.toOklab(body[i] & 0xFFFFFF);
                for (int k = 0; k < 3; k++) {
                    c[k] += (PASTEL[k] - c[k]) * muzzle;
                    c[k] += (BLUSH[k] - c[k]) * blush;
                    c[k] += (SHADOW[k] - c[k]) * shadow;
                }
                body[i] = (body[i] & 0xFF000000) | ColorMath.fromOklab(c);
            }
        }
    }
}
