package com.glitchcat.poisondragons.client.texture;

/**
 * Ruído determinístico em 3D (valor, fbm e celular/Worley), semeado pelo genoma. Os desenhos são avaliados na posição
 * 3D de cada texel sobre o corpo do dragão ({@link DragonSurfaceMap}), então manchas e listras continuam de uma face
 * do modelo para a outra.
 */
public final class DragonNoise {
    private DragonNoise() {
    }

    public static long mix64(long h) {
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    public static long hash3(long ix, long iy, long iz, long seed) {
        long h = seed;
        h ^= ix * 0x9E3779B97F4A7C15L;
        h ^= iy * 0xC2B2AE3D27D4EB4FL;
        h ^= iz * 0x165667B19E3779F9L;
        return mix64(h);
    }

    /** 24 bits do hash como número em [0, 1). */
    public static double unit(long h, int shift) {
        return ((h >>> shift) & 0xFFFFFFL) / 16777216.0;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    public static double value3(double x, double y, double z, long seed) {
        long ix = (long) Math.floor(x);
        long iy = (long) Math.floor(y);
        long iz = (long) Math.floor(z);
        double fx = fade(x - ix);
        double fy = fade(y - iy);
        double fz = fade(z - iz);
        double v000 = unit(hash3(ix, iy, iz, seed), 40);
        double v100 = unit(hash3(ix + 1, iy, iz, seed), 40);
        double v010 = unit(hash3(ix, iy + 1, iz, seed), 40);
        double v110 = unit(hash3(ix + 1, iy + 1, iz, seed), 40);
        double v001 = unit(hash3(ix, iy, iz + 1, seed), 40);
        double v101 = unit(hash3(ix + 1, iy, iz + 1, seed), 40);
        double v011 = unit(hash3(ix, iy + 1, iz + 1, seed), 40);
        double v111 = unit(hash3(ix + 1, iy + 1, iz + 1, seed), 40);
        double x00 = v000 + (v100 - v000) * fx;
        double x10 = v010 + (v110 - v010) * fx;
        double x01 = v001 + (v101 - v001) * fx;
        double x11 = v011 + (v111 - v011) * fx;
        double y0 = x00 + (x10 - x00) * fy;
        double y1 = x01 + (x11 - x01) * fy;
        return y0 + (y1 - y0) * fz;
    }

    public static double fbm3(double x, double y, double z, long seed, int octaves) {
        double sum = 0;
        double amp = 1;
        double norm = 0;
        for (int o = 0; o < octaves; o++) {
            sum += amp * value3(x, y, z, seed + o * 1013L);
            norm += amp;
            amp *= 0.5;
            x *= 2.03;
            y *= 2.03;
            z *= 2.03;
        }
        return sum / norm;
    }

    /** Resultado do ruído celular: distância ao ponto mais próximo (f1), ao segundo (f2) e o hash da célula. */
    public record Cell(double f1, double f2, long hash) {
    }

    public static Cell cellular3(double x, double y, double z, long seed) {
        final double jitter = 0.85;
        long ix = (long) Math.floor(x);
        long iy = (long) Math.floor(y);
        long iz = (long) Math.floor(z);
        double f1 = 9;
        double f2 = 9;
        long best = 0;
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                for (int c = -1; c <= 1; c++) {
                    long h = hash3(ix + a, iy + b, iz + c, seed);
                    double px = ix + a + 0.5 + (unit(h, 40) - 0.5) * jitter;
                    double py = iy + b + 0.5 + (unit(h, 16) - 0.5) * jitter;
                    double pz = iz + c + 0.5 + (unit(mix64(h), 40) - 0.5) * jitter;
                    double dx = px - x;
                    double dy = py - y;
                    double dz = pz - z;
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d < f1) {
                        f2 = f1;
                        f1 = d;
                        best = h;
                    } else if (d < f2) {
                        f2 = d;
                    }
                }
            }
        }
        return new Cell(f1, f2, best);
    }

    /** Como {@link #cellular3}, e grava em {@code offset} o vetor da amostra até o ponto da célula mais próxima. */
    public static Cell cellular3(double x, double y, double z, long seed, double[] offset) {
        final double jitter = 0.85;
        long ix = (long) Math.floor(x);
        long iy = (long) Math.floor(y);
        long iz = (long) Math.floor(z);
        double f1 = 9;
        double f2 = 9;
        long best = 0;
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                for (int c = -1; c <= 1; c++) {
                    long h = hash3(ix + a, iy + b, iz + c, seed);
                    double dx = ix + a + 0.5 + (unit(h, 40) - 0.5) * jitter - x;
                    double dy = iy + b + 0.5 + (unit(h, 16) - 0.5) * jitter - y;
                    double dz = iz + c + 0.5 + (unit(mix64(h), 40) - 0.5) * jitter - z;
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d < f1) {
                        f2 = f1;
                        f1 = d;
                        best = h;
                        offset[0] = dx;
                        offset[1] = dy;
                        offset[2] = dz;
                    } else if (d < f2) {
                        f2 = d;
                    }
                }
            }
        }
        return new Cell(f1, f2, best);
    }

    public static double smoothstep(double a, double b, double x) {
        if (a == b) {
            return x < a ? 0 : 1;
        }
        double t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }
}
