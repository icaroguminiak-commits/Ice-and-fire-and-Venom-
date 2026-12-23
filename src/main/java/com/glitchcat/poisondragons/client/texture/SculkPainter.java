package com.glitchcat.poisondragons.client.texture;

import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Escamas tomadas pelo sculk da Deep Dark. Os pixels vêm das próprias texturas do bloco no jogo (então seguem o pacote
 * de recursos): {@code sculk} no corpo, o azul-petróleo do sensor no ventre e nas manchas, e as veias de sculk por cima
 * do desenho do dragão. Cada ladrilho de 16 pixels gira ao acaso, para o padrão não se repetir.
 * <ul>
 *     <li>Mutação "escamas de sculk" em qualquer dragão: a paleta é a do bloco, sem mudança.</li>
 *     <li>Dragão de sculk: as mesmas formas, com as cores do genoma, mais a ossatura do Warden — costelas, vértebras e
 *     dentes de osso nas pernas que escorrem para o azul-petróleo.</li>
 * </ul>
 */
final class SculkPainter {
    /** Texturas do jogo em ARGB, já cortadas em quadros de lado {@code size}. */
    record Tiles(int size, List<int[]> base, int[] specks, int[] teal, List<int[]> veins) {
    }

    private enum Part {
        OTHER, TORSO, NECK, TAIL, LEG, HEAD
    }

    private final Tiles tiles;
    private final DragonSurfaceMap surf;
    private final DragonPhenotype ph;
    private final long seed;
    private final int width;
    /** Pixels da textura do dragão por pixel do ladrilho. */
    private final int zoom;
    private final boolean species;
    private final Part[] partOf;
    /** Altura mínima e máxima (y para baixo) de cada parte, pelo nome. */
    private final float[] minY, maxY;
    private final float[] dark, teal, bright, bone;

    /** Resultado do último {@link #paint}: cor em Oklab e quanto o pixel brilha (0..1). */
    float l, a, b, glow;

    SculkPainter(Tiles tiles, DragonTextureAnalysis analysis, DragonPhenotype ph) {
        this.tiles = tiles;
        this.surf = analysis.surface;
        this.ph = ph;
        this.seed = ph.seed();
        this.width = analysis.width;
        this.zoom = Math.max(1, analysis.width / 512);
        this.species = ph.deepDark();
        this.dark = ColorMath.toOklab(ph.primary());
        this.teal = ColorMath.toOklab(ph.patternColor());
        this.bright = ColorMath.toOklab(ColorMath.neon(ph.patternColor()));
        this.bone = ColorMath.toOklab(ph.horn());
        int parts = surf.faceNames.size();
        this.partOf = new Part[parts];
        this.minY = new float[parts];
        this.maxY = new float[parts];
        java.util.Arrays.fill(minY, Float.MAX_VALUE);
        java.util.Arrays.fill(maxY, -Float.MAX_VALUE);
        Map<String, Part> named = new HashMap<>();
        named.put("BodyUpper", Part.TORSO);
        named.put("BodyLower", Part.TORSO);
        named.put("Head", Part.HEAD);
        named.put("HeadFront", Part.HEAD);
        for (int k = 0; k < parts; k++) {
            String n = surf.faceNames.get(k);
            partOf[k] = named.getOrDefault(n, n.startsWith("Neck") ? Part.NECK : n.startsWith("Tail") && !n.contains("Fin") ? Part.TAIL
                    : n.startsWith("Thigh") || n.startsWith("Leg") ? Part.LEG : Part.OTHER);
        }
        for (int i = 0; i < surf.face.length; i++) {
            int f = surf.face[i];
            if (f >= 0) {
                minY[f] = Math.min(minY[f], surf.pos[i * 3 + 1]);
                maxY[f] = Math.max(maxY[f], surf.pos[i * 3 + 1]);
            }
        }
    }

    /**
     * Pinta o texel {@code i}.
     *
     * @param belly   0 no dorso, 1 no ventre
     * @param pattern quanto o desenho do genoma cobre este texel (0..1)
     * @param relief  sombreamento pintado à mão do Ice and Fire (ou dos pelos e penas)
     */
    void paint(int i, float belly, double pattern, float relief, boolean membrane) {
        int x = (i % width) / zoom, y = (i / width) / zoom;
        double px = surf.pos[i * 3], py = surf.pos[i * 3 + 1], pz = surf.pos[i * 3 + 2];
        int tile = tiles.size();
        int cx = Math.floorDiv(x, tile), cy = Math.floorDiv(y, tile);
        long h = DragonNoise.hash3(cx, cy, 0, seed + 811);
        int tx = Math.floorMod(x, tile), ty = Math.floorMod(y, tile);
        if ((h & 1L) != 0) {
            tx = tile - 1 - tx;
        }
        if ((h & 2L) != 0) {
            int s = tx;
            tx = ty;
            ty = s;
        }
        int at = ty * tile + tx;
        // azul-petróleo no ventre e em manchas grandes, com a borda escorrida em colunas como no Warden
        double cloud = DragonNoise.fbm3(px * 0.13, py * 0.13, pz * 0.13, seed + 821, 3);
        double drip = (DragonNoise.unit(DragonNoise.hash3(x, cx, cy, seed + 823), 16) - 0.5) * 0.16;
        double tealness = Math.max(belly * 1.15 - 0.35, (cloud - 0.6) * 4.5) + drip;
        int[] source = tealness > 0.42 ? tiles.teal() : DragonNoise.unit(h, 20) < 0.22 ? tiles.specks()
                : tiles.base().get((int) ((h >>> 8 & 0xFF) % tiles.base().size()));
        int px0 = source[at];
        if (pattern > 0.45) {
            // o desenho do dragão aparece em veias de sculk
            int[] vein = tiles.veins().get((int) ((h >>> 16 & 0xFF) % tiles.veins().size()));
            px0 = (vein[at] >>> 24) > 100 ? vein[at] : tiles.teal()[at];
        }
        float[] c = ColorMath.toOklab(px0 & 0xFFFFFF);
        float lit = (float) DragonNoise.smoothstep(0.5, 0.72, c[0]);
        l = c[0];
        a = c[1];
        b = c[2];
        if (species) {
            // mesma luminosidade relativa do bloco, com as cores do genoma
            float toTeal = (float) DragonNoise.smoothstep(0.205, 0.33, c[0]);
            l = mix(dark[0] + (c[0] - 0.19f) * 1.1f, teal[0] + (c[0] - 0.34f) * 0.8f, toTeal);
            a = mix(dark[1], teal[1], toTeal);
            b = mix(dark[2], teal[2], toTeal);
            l = mix(l, bright[0], lit);
            a = mix(a, bright[1], lit);
            b = mix(b, bright[2], lit);
        }
        glow = lit;
        l += relief * 0.8f;
        if (membrane) {
            l *= 0.86f;
            glow *= 0.7f;
        } else if (species) {
            bones(i, px, py, relief);
        }
    }

    /** Ossatura do Warden: costelas no tronco, vértebras no dorso e dentes de osso subindo pelas pernas. */
    private void bones(int i, double px, double py, float relief) {
        int f = surf.face[i];
        if (f < 0) {
            return;
        }
        Part part = partOf[f];
        double s = surf.spine[i];
        float up = -surf.normal[i * 3 + 1];
        double height = (py - minY[f]) / Math.max(0.5, maxY[f] - minY[f]); // 0 em cima, 1 embaixo
        double k = 0; // 0 = nada, 0..0.4 = borda azul-petróleo, 1 = osso
        switch (part) {
            case TORSO -> {
                if (up > 0.55F) {
                    k = vertebra(px, s);
                } else {
                    double period = 3.1;
                    double phase = s / period;
                    long rib = (long) Math.floor(phase);
                    double across = Math.abs(phase - rib - 0.5);
                    double start = 0.34 + 0.16 * DragonNoise.unit(DragonNoise.hash3(rib, 3, 0, seed + 841), 10);
                    double reach = up < -0.55F ? 1 : DragonNoise.smoothstep(start, start + 0.42, height);
                    double bar = 1 - DragonNoise.smoothstep(0.17, 0.25, across);
                    k = bar * reach;
                    if (up < -0.55F) {
                        k = Math.max(k, 1 - DragonNoise.smoothstep(0.7, 1.1, Math.abs(px))); // esterno
                    }
                }
            }
            case NECK, TAIL -> {
                if (up > 0.5F) {
                    k = vertebra(px, s);
                } else if (up < -0.5F && part == Part.NECK) {
                    double phase = s / 2.2;
                    k = (1 - DragonNoise.smoothstep(0.16, 0.26, Math.abs(phase - Math.floor(phase) - 0.5))) * 0.8;
                }
            }
            case LEG -> {
                int col = (i % width) / zoom;
                double tooth = 0.6 + 0.3 * DragonNoise.unit(DragonNoise.hash3(col / 2, f, 0, seed + 853), 12);
                k = DragonNoise.smoothstep(tooth - 0.16, tooth + 0.12, height);
            }
            default -> {
            }
        }
        if (k <= 0.08) {
            return;
        }
        // do azul-petróleo para o osso
        float w = (float) DragonNoise.smoothstep(0.35, 0.8, k);
        float edge = (float) DragonNoise.smoothstep(0.08, 0.3, k);
        float bl = mix(teal[0] + 0.05f, bone[0], w) + relief * 0.9f;
        l = mix(l, bl, edge);
        a = mix(a, mix(teal[1], bone[1], w), edge);
        b = mix(b, mix(teal[2], bone[2], w), edge);
        glow *= 1 - edge;
    }

    /** Vértebras em losango no meio do dorso, como a coluna do Warden. */
    private static double vertebra(double px, double s) {
        double phase = s / 2.6;
        double d = Math.abs(phase - Math.floor(phase) - 0.5) * 2; // 0 no centro do losango
        double w = 0.35 + 1.5 * (1 - d);
        return 1 - DragonNoise.smoothstep(w * 0.55, w, Math.abs(px));
    }

    private static float mix(float x, float y, float t) {
        return x + (y - x) * t;
    }
}
