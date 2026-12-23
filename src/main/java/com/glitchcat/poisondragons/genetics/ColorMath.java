package com.glitchcat.poisondragons.genetics;

/**
 * Cores RGB empacotadas (0xRRGGBB) e conversão para Oklab, um espaço perceptual: misturar duas cores em Oklab dá um
 * degradê natural (verde + amarelo = verde-amarelado, e não um marrom acinzentado como em RGB).
 * <p>
 * Usado no servidor (herança genética) e no cliente (geração de texturas).
 */
public final class ColorMath {
    private ColorMath() {
    }

    public static int r(int rgb) {
        return (rgb >> 16) & 255;
    }

    public static int g(int rgb) {
        return (rgb >> 8) & 255;
    }

    public static int b(int rgb) {
        return rgb & 255;
    }

    public static int rgb(int r, int g, int b) {
        return (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    public static int rgbf(float r, float g, float b) {
        return rgb(Math.round(r * 255f), Math.round(g * 255f), Math.round(b * 255f));
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : Math.min(255, v);
    }

    private static float srgbToLinear(float c) {
        return c <= 0.04045f ? c / 12.92f : (float) Math.pow((c + 0.055f) / 1.055f, 2.4f);
    }

    private static float linearToSrgb(float c) {
        c = Math.max(0f, Math.min(1f, c));
        return c <= 0.0031308f ? c * 12.92f : 1.055f * (float) Math.pow(c, 1f / 2.4f) - 0.055f;
    }

    /** RGB -> Oklab {L, a, b}. L vai de 0 (preto) a 1 (branco). */
    public static float[] toOklab(int rgb) {
        float r = srgbToLinear(r(rgb) / 255f);
        float g = srgbToLinear(g(rgb) / 255f);
        float b = srgbToLinear(b(rgb) / 255f);
        float l = 0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b;
        float m = 0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b;
        float s = 0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b;
        float l_ = (float) Math.cbrt(l);
        float m_ = (float) Math.cbrt(m);
        float s_ = (float) Math.cbrt(s);
        return new float[]{
                0.2104542553f * l_ + 0.7936177850f * m_ - 0.0040720468f * s_,
                1.9779984951f * l_ - 2.4285922050f * m_ + 0.4505937099f * s_,
                0.0259040371f * l_ + 0.7827717662f * m_ - 0.8086757660f * s_};
    }

    /** Oklab {L, a, b} -> RGB (com corte de gama). */
    public static int fromOklab(float L, float A, float B) {
        float l_ = L + 0.3963377774f * A + 0.2158037573f * B;
        float m_ = L - 0.1055613458f * A - 0.0638541728f * B;
        float s_ = L - 0.0894841775f * A - 1.2914855480f * B;
        float l = l_ * l_ * l_;
        float m = m_ * m_ * m_;
        float s = s_ * s_ * s_;
        float r = 4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s;
        float g = -1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s;
        float b = -0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s;
        return rgbf(linearToSrgb(r), linearToSrgb(g), linearToSrgb(b));
    }

    public static int fromOklab(float[] lab) {
        return fromOklab(lab[0], lab[1], lab[2]);
    }

    /** Mistura perceptual: t=0 devolve a, t=1 devolve b. */
    public static int mix(int a, int b, float t) {
        if (t <= 0f) {
            return a;
        }
        if (t >= 1f) {
            return b;
        }
        float[] la = toOklab(a);
        float[] lb = toOklab(b);
        return fromOklab(la[0] + (lb[0] - la[0]) * t, la[1] + (lb[1] - la[1]) * t, la[2] + (lb[2] - la[2]) * t);
    }

    /** Mistura linear em RGB (rápida; para o interior do gerador de texturas). */
    public static int mixRgb(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return rgb(Math.round(r(a) + (r(b) - r(a)) * t), Math.round(g(a) + (g(b) - g(a)) * t), Math.round(b(a) + (b(b) - b(a)) * t));
    }

    /** Escala o brilho (Oklab L) e a saturação (croma) de uma cor. */
    public static int adjust(int rgb, float lightnessMul, float chromaMul) {
        float[] lab = toOklab(rgb);
        return fromOklab(lab[0] * lightnessMul, lab[1] * chromaMul, lab[2] * chromaMul);
    }

    /**
     * Cor de neon: bem clara e o mais saturada que dá, no mesmo matiz. Cores quase sem matiz (cinza, branco) viram um
     * branco azulado fluorescente.
     */
    public static int neon(int rgb) {
        float[] lab = toOklab(rgb);
        float chroma = (float) Math.sqrt(lab[1] * lab[1] + lab[2] * lab[2]);
        if (chroma < 0.02f) {
            return fromOklab(0.97f, -0.02f, -0.03f);
        }
        double hue = Math.atan2(lab[2], lab[1]);
        // azul e violeta ficam lindos mais escuros; amarelo e verde só são saturados quando claros
        float l = 0.80f + 0.08f * (float) Math.cos(hue - 1.9);
        float c = 0.24f;
        // reduz o croma até caber no RGB, para o matiz não mudar no corte
        while (c > 0.08f && !inGamut(l, (float) (Math.cos(hue) * c), (float) (Math.sin(hue) * c))) {
            c -= 0.01f;
        }
        return fromOklab(l, (float) (Math.cos(hue) * c), (float) (Math.sin(hue) * c));
    }

    private static boolean inGamut(float l, float a, float b) {
        float[] back = toOklab(fromOklab(l, a, b));
        float da = back[1] - a, db = back[2] - b, dl = back[0] - l;
        return da * da + db * db + dl * dl < 0.0009f;
    }

    /** {@code other}, afastada de {@code base} no círculo de matizes se as duas forem parecidas demais. */
    public static int contrasting(int base, int other, long seed) {
        if (distance(base, other) > 0.16f) {
            return other;
        }
        float[] a = toOklab(base);
        double hue = Math.atan2(a[2], a[1]) + Math.toRadians(95 + (seed >>> 5 & 127L)) * ((seed & 16L) == 0 ? 1 : -1);
        float chroma = Math.max(0.13f, (float) Math.sqrt(a[1] * a[1] + a[2] * a[2]));
        return fromOklab(Math.max(0.55f, Math.min(0.85f, a[0])), (float) (Math.cos(hue) * chroma), (float) (Math.sin(hue) * chroma));
    }

    /** Distância perceptual (Oklab euclidiana) entre duas cores. */
    public static float distance(int a, int b) {
        float[] la = toOklab(a);
        float[] lb = toOklab(b);
        float dl = la[0] - lb[0];
        float da = la[1] - lb[1];
        float db = la[2] - lb[2];
        return (float) Math.sqrt(dl * dl + da * da + db * db);
    }

    /** Luminância relativa simples (0..1) em sRGB. */
    public static float luma(int rgb) {
        return (0.299f * r(rgb) + 0.587f * g(rgb) + 0.114f * b(rgb)) / 255f;
    }

    public static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }
}
