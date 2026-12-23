package com.glitchcat.poisondragons.client.texture;

import com.glitchcat.poisondragons.genetics.ColorMath;

import java.util.Arrays;

/**
 * Análise das quatro texturas de variante do Ice and Fire de um tipo e estágio (mesma planificação, cores diferentes):
 * <ul>
 *     <li>texels que mudam entre as variantes são ESCAMA (recoloridos pelo genoma);</li>
 *     <li>texels iguais em todas: chifres/garras/espinhos claros e sem cor são CHIFRE (tingidos pela cor dos chifres),
 *     o resto (boca, língua, dentes, olhos) fica como está;</li>
 *     <li>de cada escama guarda o gradiente dorso→ventre (sombreamento largo, normalizado pela mediana de cada variante)
 *     e o detalhe fino pintado à mão, que é somado de volta depois da recoloração.</li>
 * </ul>
 */
public final class DragonTextureAnalysis {
    public static final byte NONE = 0;
    public static final byte SCALE = 1;
    public static final byte HORN = 2;
    public static final byte KEEP = 3;

    public final int width;
    public final int height;
    public final DragonSurfaceMap surface;
    public final byte[] kind;
    /** Pixel original (ARGB) da primeira variante, para os texels KEEP. */
    public final int[] original;
    public final float[] gradient;
    public final float[] detail;
    public final float hornMean;

    private DragonTextureAnalysis(int width, int height, DragonSurfaceMap surface, byte[] kind, int[] original, float[] gradient,
                                  float[] detail, float hornMean) {
        this.width = width;
        this.height = height;
        this.surface = surface;
        this.kind = kind;
        this.original = original;
        this.gradient = gradient;
        this.detail = detail;
        this.hornMean = hornMean;
    }

    /**
     * @param variants as quatro texturas (ARGB), já com a sobreposição de macho se for o caso
     */
    public static DragonTextureAnalysis analyze(int[][] variants, int width, int height, DragonSurfaceMap surface) {
        int n = width * height;
        byte[] kind = new byte[n];
        int[] original = new int[n];
        float[][] lum = new float[4][n];
        float[] scaleL0 = new float[n];
        for (int i = 0; i < n; i++) {
            int alpha = variants[0][i] >>> 24;
            if (alpha == 0) {
                continue;
            }
            original[i] = variants[0][i];
            float[][] lab = new float[4][];
            for (int v = 0; v < 4; v++) {
                lab[v] = ColorMath.toOklab(variants[v][i] & 0xFFFFFF);
                lum[v][i] = lab[v][0];
            }
            float spread = 0;
            for (int a = 0; a < 4; a++) {
                for (int b = a + 1; b < 4; b++) {
                    float dl = lab[a][0] - lab[b][0], da = lab[a][1] - lab[b][1], db = lab[a][2] - lab[b][2];
                    spread = Math.max(spread, (float) Math.sqrt(dl * dl + da * da + db * db));
                }
            }
            if (spread > 0.045f) {
                kind[i] = SCALE;
            } else {
                float chroma = (float) Math.hypot(lab[0][1], lab[0][2]);
                String name = surface != null ? surface.faceName(i).toLowerCase() : "";
                boolean hornish = name.contains("horn") || name.contains("spike") || name.contains("claw") || name.contains("toe")
                        || name.contains("finger");
                kind[i] = hornish && lab[0][0] > 0.08f && chroma < 0.09f ? HORN : KEEP;
            }
            scaleL0[i] = lab[0][0];
        }

        int scaleCount = 0;
        for (byte k : kind) {
            if (k == SCALE) {
                scaleCount++;
            }
        }
        int[] scaleIdx = new int[scaleCount];
        for (int i = 0, j = 0; i < n; i++) {
            if (kind[i] == SCALE) {
                scaleIdx[j++] = i;
            }
        }
        float[] median = new float[4];
        float medAvg = 0;
        for (int v = 0; v < 4; v++) {
            float[] values = new float[scaleCount];
            for (int j = 0; j < scaleCount; j++) {
                values[j] = lum[v][scaleIdx[j]];
            }
            median[v] = Math.max(1e-3f, percentile(values, 0.5f));
            medAvg += median[v] / 4f;
        }
        float[] normL = new float[n];
        for (int i : scaleIdx) {
            float s = 0;
            for (int v = 0; v < 4; v++) {
                s += lum[v][i] / median[v];
            }
            normL[i] = s / 4f;
        }
        // desfoque 5x5 restrito à mesma face (não mistura dorso e ventre, vizinhos na planificação)
        float[] blur = new float[n];
        for (int i : scaleIdx) {
            int x = i % width, y = i / width;
            int f = surface != null ? surface.face[i] : 0;
            float s = 0;
            int c = 0;
            for (int dy = -2; dy <= 2; dy++) {
                int yy = y + dy;
                if (yy < 0 || yy >= height) {
                    continue;
                }
                for (int dx = -2; dx <= 2; dx++) {
                    int xx = x + dx;
                    if (xx < 0 || xx >= width) {
                        continue;
                    }
                    int j = yy * width + xx;
                    if (kind[j] == SCALE && (surface == null || surface.face[j] == f)) {
                        s += normL[j];
                        c++;
                    }
                }
            }
            blur[i] = s / c;
        }
        float[] blurValues = new float[scaleCount];
        for (int j = 0; j < scaleCount; j++) {
            blurValues[j] = blur[scaleIdx[j]];
        }
        float lo = percentile(blurValues, 0.35f);
        float hi = percentile(blurValues, 0.93f);
        float[] gradient = new float[n];
        float[] detail = new float[n];
        for (int i : scaleIdx) {
            gradient[i] = (float) DragonNoise.smoothstep(lo, hi, blur[i]);
            float clamped = Math.min(hi, Math.max(lo, blur[i]));
            detail[i] = medAvg * (normL[i] - blur[i]) + 0.6f * medAvg * (blur[i] - clamped);
        }
        float hornSum = 0;
        int hornCount = 0;
        for (int i = 0; i < n; i++) {
            if (kind[i] == HORN) {
                hornSum += scaleL0[i];
                hornCount++;
            }
        }
        float hornMean = hornCount > 0 ? hornSum / hornCount : 0.6f;
        for (int i = 0; i < n; i++) {
            if (kind[i] == HORN) {
                detail[i] = scaleL0[i] - hornMean;
            }
        }
        return new DragonTextureAnalysis(width, height, surface, kind, original, gradient, detail, hornMean);
    }

    private static float percentile(float[] values, float q) {
        if (values.length == 0) {
            return 0.5f;
        }
        float[] sorted = values.clone();
        Arrays.sort(sorted);
        int idx = Math.min(sorted.length - 1, Math.max(0, (int) (q * (sorted.length - 1))));
        return sorted[idx];
    }

    /** Pixel ARGB sobre pixel ARGB (alpha "over"), para juntar a sobreposição de macho do Ice and Fire. */
    public static int over(int base, int top) {
        float a = (top >>> 24) / 255f;
        if (a <= 0) {
            return base;
        }
        float ba = (base >>> 24) / 255f;
        float na = a + ba * (1 - a);
        if (na <= 0) {
            return base;
        }
        int r = Math.round((((top >> 16) & 255) * a + ((base >> 16) & 255) * ba * (1 - a)) / na);
        int g = Math.round((((top >> 8) & 255) * a + ((base >> 8) & 255) * ba * (1 - a)) / na);
        int b = Math.round(((top & 255) * a + (base & 255) * ba * (1 - a)) / na);
        return (Math.round(na * 255) << 24) | (r << 16) | (g << 8) | b;
    }
}
