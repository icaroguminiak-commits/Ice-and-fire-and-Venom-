package com.glitchcat.poisondragons.client.texture;

import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;

/**
 * Pele das espécies que têm veias pulsando ({@link DragonPhenotype#veins()}). As veias são bordas de células de um ruído
 * 3D sobre o corpo (não seguem as costuras da textura), grossas nos vasos principais e finas nos capilares que saem deles;
 * o miolo aceso vai para a máscara de brilho, que o render faz pulsar como um coração.
 * <ul>
 *     <li>Dragão de veneno: peçonha verde-limão, e musgo crescendo em placas nas membranas das asas.</li>
 *     <li>Dragão de bactéria: mutagênico rosa-choque, mais veias, e asas rasgadas: furos com a borda rosa-escura e a
 *     ponta das asas esfarrapada.</li>
 * </ul>
 */
final class VeinPainter {
    private static final float[] VENOM = ColorMath.toOklab(0xB6FF3A);
    private static final float[] MUTAGEN = ColorMath.toOklab(0xFF3D94);
    private static final float[] RAW = ColorMath.toOklab(0xC2437C);
    /** Tons do bloco de musgo, do escuro ao claro. */
    private static final float[][] MOSS = {ColorMath.toOklab(0x3F5A1D), ColorMath.toOklab(0x4F6D24), ColorMath.toOklab(0x5E7C2C),
            ColorMath.toOklab(0x6F8F33), ColorMath.toOklab(0x89A93F)};

    private final DragonSurfaceMap surf;
    private final long seed;
    private final boolean bacterial;
    private final float[] vein;
    /** Quanto do corpo é tomado: a bactéria tem mais veias. */
    private final double width;

    /** Resultado do último {@link #paint}: cor em Oklab, brilho (0..1) e se o texel virou furo. */
    float l, a, b, glow;
    boolean hole;

    VeinPainter(DragonSurfaceMap surf, DragonPhenotype ph) {
        this.surf = surf;
        this.seed = ph.seed();
        this.bacterial = ph.bacterial();
        // um pouco da cor do desenho do dragão entra na veia, para os indivíduos não saírem todos iguais
        float[] own = ColorMath.toOklab(ColorMath.neon(ph.patternColor()));
        float[] base = bacterial ? MUTAGEN : VENOM;
        this.vein = new float[]{base[0], base[1] * 0.8f + own[1] * 0.2f, base[2] * 0.8f + own[2] * 0.2f};
        this.width = bacterial ? 0.085 : 0.07;
    }

    /** Pinta o texel {@code i} por cima da cor (l, a, b) que ele já tem. */
    void paint(int i, boolean membrane, float l0, float a0, float b0) {
        l = l0;
        a = a0;
        b = b0;
        glow = 0f;
        hole = false;
        double x = surf.pos[i * 3], y = surf.pos[i * 3 + 1], z = surf.pos[i * 3 + 2];
        if (membrane) {
            if (bacterial && tear(x, y, z)) {
                return;
            }
            if (!bacterial) {
                moss(x, y, z);
            }
        }
        // vasos: bordas entre células de um ruído celular torcido (largura uniforme, sem manchas), e só onde uma máscara
        // deixa, para a rede abrir em galhos em vez de fechar em favos
        double mask = DragonNoise.fbm3(x * 0.06, y * 0.06, z * 0.06, seed + 1213, 2);
        double keep = DragonNoise.smoothstep(bacterial ? 0.36 : 0.42, bacterial ? 0.46 : 0.52, mask);
        if (keep <= 0.001) {
            return; // sem vaso aqui: nem calcula os ruídos celulares, que são o caro
        }
        double wx = (DragonNoise.fbm3(x * 0.05, y * 0.05, z * 0.05, seed + 1201, 2) - 0.5) * 10.0;
        double wy = (DragonNoise.fbm3(x * 0.05 + 7.1, y * 0.05, z * 0.05, seed + 1203, 2) - 0.5) * 10.0;
        DragonNoise.Cell big = DragonNoise.cellular3((x + wx) * 0.075, (y + wy) * 0.075, (z - wx) * 0.075, seed + 1207);
        double e1 = big.f2() - big.f1();
        double near = DragonNoise.smoothstep(0.35, 0.12, e1) * keep;
        if (near <= 0.001) {
            return;
        }
        DragonNoise.Cell small = DragonNoise.cellular3((x - wy) * 0.21, (y + wx) * 0.21, z * 0.21, seed + 1211);
        double e2 = small.f2() - small.f1();
        double w = (membrane ? 0.7 : 1.0) * width;
        double core = Math.max(DragonNoise.smoothstep(w, w * 0.35, e1) * keep, DragonNoise.smoothstep(w * 0.7, w * 0.2, e2) * near * 0.8);
        double rim = Math.max(DragonNoise.smoothstep(w * 2.6, w, e1) * keep, DragonNoise.smoothstep(w * 1.6, w * 0.7, e2) * near * 0.5);
        if (rim <= 0.001) {
            return;
        }
        // a pele em volta incha e escurece; o miolo é a cor da veia
        float shade = (float) (rim * (bacterial ? 0.16 : 0.12));
        l -= shade;
        if (bacterial) {
            a += (RAW[1] - a) * (float) rim * 0.35f;
            b += (RAW[2] - b) * (float) rim * 0.35f;
        }
        float k = (float) core;
        l += (vein[0] * 0.85f - l) * k;
        a += (vein[1] - a) * k;
        b += (vein[2] - b) * k;
        glow = k * k;
    }

    /** Furos e rasgos da membrana: true se o texel some; perto do furo, a borda fica rosa-escura. */
    private boolean tear(double x, double y, double z) {
        double span = Math.abs(x) / Math.max(1f, surf.membraneMaxX);
        double holes = DragonNoise.fbm3(x * 0.16, y * 0.16, z * 0.16, seed + 1301, 3);
        // a ponta da asa esfarrapa: furos maiores e mais juntos
        double cut = 0.74 - DragonNoise.smoothstep(0.6, 1.0, span) * 0.12;
        double ragged = (DragonNoise.value3(x * 1.4, y * 1.4, z * 1.4, seed + 1303) - 0.5) * 0.05;
        double h = holes + ragged;
        if (h > cut) {
            hole = true;
            return true;
        }
        double edge = DragonNoise.smoothstep(cut - 0.07, cut, h);
        if (edge > 0) {
            float e = (float) edge;
            l += (RAW[0] - l) * e * 0.8f;
            a += (RAW[1] - a) * e * 0.8f;
            b += (RAW[2] - b) * e * 0.8f;
        }
        return false;
    }

    /** Placas de musgo nas membranas, com o pontilhado do bloco de musgo e a borda irregular. */
    private void moss(double x, double y, double z) {
        double patch = DragonNoise.fbm3(x * 0.11, y * 0.11, z * 0.11, seed + 1401, 3);
        double span = Math.abs(x) / Math.max(1f, surf.membraneMaxX);
        // mais musgo perto do corpo e dos ossos da asa, onde a umidade fica
        double cut = 0.56 + span * 0.08;
        double fringe = (DragonNoise.value3(x * 1.1, y * 1.1, z * 1.1, seed + 1403) - 0.5) * 0.06;
        if (patch + fringe < cut) {
            return;
        }
        double speck = DragonNoise.value3(Math.floor(x * 1.8), Math.floor(y * 1.8), Math.floor(z * 1.8), seed + 1407);
        float[] c = MOSS[Math.min(MOSS.length - 1, (int) (speck * MOSS.length))];
        float cover = (float) DragonNoise.smoothstep(cut, cut + 0.05, patch + fringe);
        l += (c[0] - l) * cover;
        a += (c[1] - a) * cover;
        b += (c[2] - b) * cover;
    }
}
