package com.glitchcat.poisondragons.client.texture;

import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;

/**
 * Pele do dragão fantasma. A cor corre do focinho à ponta da cauda (e do ombro à ponta da asa) passando por três paradas:
 * a cor do dorso dele, que se herda, e as outras duas do trio azul fluorescente, verde-piscina e púrpura. Os de dorso
 * escuro (aurora) repetem o trio em cortinas. O corpo é translúcido: o alfa pintado aqui é mais cheio na cabeça e no peito
 * e se desfaz na cauda, nas patas e na borda das asas, que saem esfarrapadas como as do Phantom.
 */
final class GhostPainter {
    private static final int[] TRIO = {0x35A8FF, 0x2FE6C4, 0x9A4DFF};

    private final DragonSurfaceMap surf;
    private final long seed;
    private final float[][] stops = new float[3][];
    private final boolean aurora;
    private final float zSpan;
    private final boolean solid;

    GhostPainter(DragonSurfaceMap surf, DragonPhenotype ph) {
        this.surf = surf;
        this.seed = ph.seed();
        this.stops[0] = ColorMath.toOklab(ph.primary());
        this.aurora = stops[0][0] < 0.56f;
        this.solid = ph.chrome();
        int near = 0;
        for (int i = 1; i < TRIO.length; i++) {
            if (ColorMath.distance(TRIO[i], ph.primary()) < ColorMath.distance(TRIO[near], ph.primary())) {
                near = i;
            }
        }
        // o gene do desenho puxa um pouco as outras duas paradas: cada linhagem tem a sua mistura
        for (int i = 1; i < 3; i++) {
            stops[i] = ColorMath.toOklab(ColorMath.mix(TRIO[(near + i) % 3], ph.patternColor(), 0.14f));
        }
        if (ph.albino() || ph.melanistic()) {
            // albinos e melânicos quase não têm o trio
            for (int i = 1; i < 3; i++) {
                for (int k = 0; k < 3; k++) {
                    stops[i][k] += (stops[0][k] - stops[i][k]) * 0.7f;
                }
            }
        }
        this.zSpan = Math.max(1f, surf.tailZ - surf.headZ);
    }

    /** Onde o texel está no caminho das cores: 0 no focinho e no ombro, 1 nas pontas. */
    private double along(int i, boolean membrane) {
        return membrane ? Math.abs(surf.pos[i * 3]) / Math.max(1f, surf.membraneMaxX) : (surf.pos[i * 3 + 2] - surf.headZ) / zSpan;
    }

    /** Cor (Oklab) do dorso neste texel. */
    float[] base(int i, boolean membrane) {
        double x = surf.pos[i * 3], y = surf.pos[i * 3 + 1], z = surf.pos[i * 3 + 2];
        double u = along(i, membrane) + (DragonNoise.fbm3(x * 0.09, y * 0.09, z * 0.09, seed + 1501, 3) - 0.5) * 0.5;
        if (aurora) {
            u = 0.5 - 0.5 * Math.cos(u * Math.PI * 3.0);
        } else {
            u = DragonNoise.smoothstep(0.08, 0.95, u);
        }
        double s = Math.max(0, Math.min(1.9999, u * 2.0));
        int from = (int) s;
        float k = (float) (s - from);
        float[] a = stops[from], b = stops[from + 1];
        return new float[]{a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k};
    }

    /** Opacidade do texel (0..1); 0 é buraco. */
    float alpha(int i, boolean membrane) {
        double x = surf.pos[i * 3], y = surf.pos[i * 3 + 1], z = surf.pos[i * 3 + 2];
        double u = Math.max(0, Math.min(1, along(i, membrane)));
        double mist = DragonNoise.fbm3(x * 0.2, y * 0.2, z * 0.2, seed + 1511, 3) - 0.5;
        double a;
        if (membrane) {
            double rag = DragonNoise.value3(x * 0.9, y * 0.9, z * 0.9, seed + 1513) - 0.5;
            if (DragonNoise.smoothstep(0.62, 1.0, u) + mist * 1.1 + rag * 0.5 > 0.92) {
                return 0f;
            }
            a = 0.5 - 0.24 * u + mist * 0.3;
        } else {
            a = 0.52 - 0.24 * DragonNoise.smoothstep(0.35, 1.0, u) + mist * 0.3;
            if (surf.faceName(i).startsWith("Head")) {
                a += 0.14; // o rosto continua legível
            }
            // as patas se desfazem no ar (no modelo, y cresce para baixo e o chão fica em 24)
            a -= 0.34 * DragonNoise.smoothstep(15.0, 24.0, y);
        }
        return (float) Math.max(0.14, Math.min(0.85, solid ? a + 0.25 : a));
    }
}
