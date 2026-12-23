package com.glitchcat.poisondragons.client.texture;

import org.jetbrains.annotations.Nullable;

/**
 * Onde uma textura de luz (veias, sculk, olhos) tem algum texel aceso, em células de 4x4. Com um pacote de shaders, cada
 * brilho é uma passada a mais sobre o corpo; com este mapa vão só as faces que acendem, que são poucas.
 */
public final class LitMap {
    private static final int CELL = 4;

    private final int cols, rows;
    /** Soma acumulada das células acesas: a conta de um retângulo são quatro leituras. */
    private final int[] sum;

    private LitMap(int cols, int rows, int[] sum) {
        this.cols = cols;
        this.rows = rows;
        this.sum = sum;
    }

    /** @param pixels ARGB, ou null se não há textura */
    @Nullable
    static LitMap of(@Nullable int[] pixels, int w, int h) {
        if (pixels == null || pixels.length != w * h) {
            return null;
        }
        int cols = (w + CELL - 1) / CELL, rows = (h + CELL - 1) / CELL;
        int[] sum = new int[(cols + 1) * (rows + 1)];
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] >>> 24 != 0 && (pixels[i] & 0xFFFFFF) != 0) {
                sum[(i / w / CELL + 1) * (cols + 1) + i % w / CELL + 1] = 1;
            }
        }
        for (int y = 1; y <= rows; y++) {
            for (int x = 1; x <= cols; x++) {
                int at = y * (cols + 1) + x;
                sum[at] += sum[at - 1] + sum[at - cols - 1] - sum[at - cols - 2];
            }
        }
        return new LitMap(cols, rows, sum);
    }

    /** Se há luz no retângulo entre dois cantos opostos (0..1), em qualquer ordem. */
    public boolean any(float u0, float v0, float u1, float v1) {
        int x0 = clamp((int) (Math.min(u0, u1) * cols), cols - 1), x1 = clamp((int) (Math.max(u0, u1) * cols), cols - 1) + 1;
        int y0 = clamp((int) (Math.min(v0, v1) * rows), rows - 1), y1 = clamp((int) (Math.max(v0, v1) * rows), rows - 1) + 1;
        int w = cols + 1;
        return sum[y1 * w + x1] - sum[y0 * w + x1] - sum[y1 * w + x0] + sum[y0 * w + x0] > 0;
    }

    private static int clamp(int v, int max) {
        return Math.max(0, Math.min(max, v));
    }
}
