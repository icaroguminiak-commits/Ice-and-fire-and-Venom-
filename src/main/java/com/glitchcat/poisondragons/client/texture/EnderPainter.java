package com.glitchcat.poisondragons.client.texture;

import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;

/**
 * A pele do dragão do End: nas membranas das asas, o céu do portal do End (um fundo escuro com nuvens de roxo e verde-azulado e
 * estrelas em quatro cores), e no corpo umas poucas estrelas e fendas acesas. A cor do fundo puxa para a dos desenhos do
 * dragão, para a genética continuar aparecendo; a máscara de brilho cintila no render.
 */
final class EnderPainter {
    private static final float[] DEEP = ColorMath.toOklab(0x0B0813), VIOLET = ColorMath.toOklab(0x4B1C78), TEAL = ColorMath.toOklab(0x14555C);
    private static final float[][] STARS = {ColorMath.toOklab(0xF6E9FF), ColorMath.toOklab(0xE079FA), ColorMath.toOklab(0x7FF0D8), ColorMath.toOklab(0x9FB6FF)};

    private final DragonSurfaceMap surf;
    private final long seed;
    private final float[] own;
    private final float[] crack;

    /** Resultado do último {@link #paint}: cor em Oklab e brilho (0..1). */
    float l, a, b, glow;

    EnderPainter(DragonSurfaceMap surf, DragonPhenotype ph) {
        this.surf = surf;
        this.seed = ph.seed();
        this.own = ColorMath.toOklab(ph.patternColor());
        this.crack = ColorMath.toOklab(ColorMath.neon(ph.eye()));
    }

    void paint(int i, boolean membrane, float relief, float l0, float a0, float b0) {
        l = l0;
        a = a0;
        b = b0;
        glow = 0f;
        double x = surf.pos[i * 3], y = surf.pos[i * 3 + 1], z = surf.pos[i * 3 + 2];
        if (membrane) {
            sky(x, y, z, relief);
        } else {
            fissures(x, y, z);
        }
    }

    private void sky(double x, double y, double z, float relief) {
        double cloud = DragonNoise.fbm3(x * 0.09, y * 0.09, z * 0.09, seed + 2101, 3);
        double other = DragonNoise.fbm3(x * 0.07 + 9, y * 0.07, z * 0.07, seed + 2103, 3);
        float v = (float) DragonNoise.smoothstep(0.42, 0.72, cloud), t = (float) DragonNoise.smoothstep(0.48, 0.74, other);
        float fl = DEEP[0], fa = DEEP[1], fb = DEEP[2];
        fl += (VIOLET[0] - fl) * v * 0.85f;
        fa += (VIOLET[1] - fa) * v * 0.85f;
        fb += (VIOLET[2] - fb) * v * 0.85f;
        fl += (TEAL[0] - fl) * t * 0.7f;
        fa += (TEAL[1] - fa) * t * 0.7f;
        fb += (TEAL[2] - fb) * t * 0.7f;
        // um quinto da cor é a dos desenhos dele, e a dobra da asa continua marcada
        l += (fl * 0.82f + own[0] * 0.18f - l) * 0.9f + relief * 0.35f;
        a += (fa * 0.8f + own[1] * 0.2f - a) * 0.9f;
        b += (fb * 0.8f + own[2] * 0.2f - b) * 0.9f;
        glow = v * v * 0.16f;
        stars(x, y, z, 0.55, 0.30);
        stars(x + 31, y, z, 1.25, 0.13);
    }

    /** Uma estrela em algumas das casas de uma grade; cada casa sorteia lugar, cor e força. */
    private void stars(double x, double y, double z, double grid, double keep) {
        double gx = x * grid, gy = y * grid, gz = z * grid;
        long cx = (long) Math.floor(gx), cy = (long) Math.floor(gy), cz = (long) Math.floor(gz);
        long h = DragonNoise.hash3(cx, cy, cz, seed + 2111);
        if (DragonNoise.unit(h, 3) > keep) {
            return;
        }
        double dx = gx - cx - 0.3 - 0.4 * DragonNoise.unit(h, 12), dy = gy - cy - 0.3 - 0.4 * DragonNoise.unit(h, 22), dz = gz - cz - 0.5;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz * 0.15) / grid;
        float k = (float) DragonNoise.smoothstep(0.55, 0.18, d);
        if (k <= 0f) {
            return;
        }
        float[] star = STARS[(int) (DragonNoise.unit(h, 33) * STARS.length) % STARS.length];
        l += (star[0] - l) * k;
        a += (star[1] - a) * k;
        b += (star[2] - b) * k;
        glow = Math.max(glow, k * (float) (0.55 + 0.45 * DragonNoise.unit(h, 41)));
    }

    /** Fendas finas por onde o vazio aparece, só em algumas regiões do corpo. */
    private void fissures(double x, double y, double z) {
        double mask = DragonNoise.fbm3(x * 0.07, y * 0.07, z * 0.07, seed + 2201, 2);
        double keep = DragonNoise.smoothstep(0.57, 0.66, mask);
        if (keep <= 0.001) {
            return;
        }
        double warp = (DragonNoise.fbm3(x * 0.11, y * 0.11, z * 0.11, seed + 2203, 2) - 0.5) * 6.0;
        DragonNoise.Cell c = DragonNoise.cellular3((x + warp) * 0.17, (y - warp) * 0.17, z * 0.17, seed + 2207);
        double e = c.f2() - c.f1();
        float rim = (float) (DragonNoise.smoothstep(0.15, 0.06, e) * keep), core = (float) (DragonNoise.smoothstep(0.065, 0.02, e) * keep);
        l -= rim * 0.10f;
        l += (crack[0] * 0.8f - l) * core;
        a += (crack[1] - a) * core;
        b += (crack[2] - b) * core;
        glow = core * core * 0.85f;
    }
}
