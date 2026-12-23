package com.glitchcat.poisondragons.client.texture;

import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.Covering;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;
import com.glitchcat.poisondragons.genetics.PatternType;

/**
 * Pinta a textura de um dragão a partir do fenótipo, sobre a {@link DragonTextureAnalysis} das texturas do Ice and Fire:
 * <ol>
 *     <li>degradê dorso→ventre entre as cores primária e secundária;</li>
 *     <li>degradê cabeça→cauda (e rumo às pontas das asas) para a cor de degradê;</li>
 *     <li>o desenho (manchas, listras, ocelos, veios...) avaliado na superfície 3D do modelo;</li>
 *     <li>o revestimento: escamas (detalhe pintado à mão do Ice and Fire), pelagem (fios ao longo do corpo) ou plumagem
 *     (penas com raque e borda; penas de voo nas membranas);</li>
 *     <li>cromado: reflexo de céu/horizonte/chão calculado pela normal de cada face;</li>
 *     <li>escamas de sculk ({@link SculkPainter}), com pontos que brilham no escuro;</li>
 *     <li>o céu do End nas asas ({@link EnderPainter});</li>
 *     <li>a forma transcendida, se houver ({@link AscendedPainter});</li>
 *     <li>chifres tingidos. Os olhos são pintados depois, por {@link DragonEyePainter}.</li>
 * </ol>
 */
public final class DragonTextureGenerator {
    private DragonTextureGenerator() {
    }

    /** Corpo (ARGB) e, se o desenho ou o sculk brilham, a máscara emissiva (ARGB; null se nada brilha). */
    public record Result(int[] body, int[] glow) {
    }

    /**
     * @param tiles   texturas de sculk do jogo (só usadas com revestimento de sculk)
     * @param shaders se há um pacote de shaders ligado: o cromado sai mais liso, porque o reflexo é o do próprio shader
     */
    static Result generate(DragonTextureAnalysis a, DragonPhenotype ph, SculkPainter.Tiles tiles, boolean shaders) {
        int n = a.width * a.height;
        int[] out = new int[n];
        DragonSurfaceMap surf = a.surface;
        SculkPainter sculk = ph.covering().sculk() && tiles != null && surf != null ? new SculkPainter(tiles, a, ph) : null;
        GhostPainter ghost = ph.ghostly() && surf != null ? new GhostPainter(surf, ph) : null;
        VeinPainter veins = ph.veins() && surf != null ? new VeinPainter(surf, ph) : null;
        EnderPainter ender = ph.ender() && surf != null ? new EnderPainter(surf, ph) : null;
        AscendedPainter form = ph.form() != null && surf != null ? new AscendedPainter(surf, ph) : null;
        int[] glow = ph.glow() || sculk != null || ph.glowingBones() || veins != null || ender != null || form != null ? new int[n] : null;
        float[] p = ColorMath.toOklab(ph.primary());
        float[] s = ColorMath.toOklab(ph.secondary());
        float[] pc = ColorMath.toOklab(ph.patternColor());
        if (ph.pattern() == PatternType.PIEBALD) {
            // malhado: manchas bem claras, só levemente tingidas pela cor do desenho
            pc = new float[]{Math.max(0.86f, pc[0]), pc[1] * 0.25f, pc[2] * 0.25f};
        }
        float[] hn = ColorMath.toOklab(ph.horn());
        if (form != null) {
            hn = form.horn(hn);
        }
        float[] gr = ColorMath.toOklab(ph.gradient());
        float grStrength = ph.gradientStrength() * 0.9f;
        double grFrom = 0.35;
        if (ph.bacterial() && ph.gradientStrength() < 0.3f && !ph.melanistic()) {
            // do rosa ao rosa pastel: todo dragão de bactéria desbota do pescoço para a cauda e para a ponta das asas
            gr = ColorMath.toOklab(ColorMath.mix(ph.secondary(), 0xFFE9F1, 0.5f));
            grStrength = 0.92f;
            grFrom = 0.12;
        }
        float cs = 0.25f + 0.75f * ph.countershade();
        float opacity = 0.4f + 0.6f * ph.contrast();
        final float detailGain = 1.25f;
        int glowColor = ColorMath.fromOklab(Math.min(0.95f, pc[0] + 0.35f), pc[1] * 1.3f, pc[2] * 1.3f);
        Covering cover = ph.covering();
        boolean chrome = ph.chrome();
        double[] pm = new double[3];
        double[] off = new double[3];
        float zSpan = surf == null ? 1 : Math.max(1f, surf.tailZ - surf.headZ);
        double pxScale = a.width / 512.0;
        for (int i = 0; i < n; i++) {
            byte k = a.kind[i];
            if (k == DragonTextureAnalysis.NONE) {
                continue;
            }
            int alpha = a.original[i] >>> 24;
            // a franja escura das asas do dragão de raio não combina com a pelagem clara: ali vale a cor do corpo
            if (k == DragonTextureAnalysis.KEEP && !(ph.windy() && surf != null && surf.membrane[i])) {
                out[i] = a.original[i];
                continue;
            }
            if (k == DragonTextureAnalysis.HORN) {
                // cristal e metal: facetas mais marcadas que as do osso
                float l = clamp(hn[0] + a.detail[i] * (ph.bones() == DragonPhenotype.BONE ? 0.9f : 1.5f), 0.05f, 0.99f);
                float ha = hn[1];
                float hb = hn[2];
                if (chrome && ph.bones() == DragonPhenotype.BONE) {
                    // chifres cromados: metal claro com reflexo
                    l = clamp(chromeEnv(surf, i, shaders) * 0.9f + 0.1f + a.detail[i] * 0.6f, 0.05f, 0.99f);
                    ha *= 0.3f;
                    hb *= 0.3f;
                }
                out[i] = ((ghost != null && form == null ? alpha * 3 / 4 : alpha) << 24) | ColorMath.fromOklab(l, ha, hb);
                if (ph.glowingBones()) {
                    glow[i] = 0xFF000000 | ColorMath.fromOklab(l * 0.62f, ha * 0.8f, hb * 0.8f);
                }
                continue;
            }
            boolean memb = surf != null && surf.membrane[i];
            float t = a.gradient[i];
            float w = t * t * (3 - 2 * t) * cs;
            float[] back = p;
            float ghostAlpha = 1f;
            if (ghost != null) {
                ghostAlpha = ghost.alpha(i, memb);
                if (form != null) {
                    ghostAlpha = form.alpha(i, ghostAlpha);
                }
                if (ghostAlpha <= 0f) {
                    out[i] = 0;
                    continue;
                }
                back = ghost.base(i, memb);
                w *= 0.55f;
            }
            float l = back[0] + (s[0] - back[0]) * w;
            float ca = back[1] + (s[1] - back[1]) * w;
            float cb = back[2] + (s[2] - back[2]) * w;

            // degradê para a cauda / pontas das asas
            if (surf != null && grStrength > 0.01f) {
                float g;
                if (memb) {
                    g = (float) DragonNoise.smoothstep(grFrom - 0.05, 1.0, Math.abs(surf.pos[i * 3]) / surf.membraneMaxX);
                } else {
                    g = (float) DragonNoise.smoothstep(grFrom, 1.0, (surf.pos[i * 3 + 2] - surf.headZ) / zSpan);
                }
                float m = g * grStrength;
                l += (gr[0] - l) * m;
                ca += (gr[1] - ca) * m;
                cb += (gr[2] - cb) * m;
            }

            patternValue(ph, surf, i, t, pm);
            double mm = Math.max(pm[0] * opacity, pm[1] * opacity);
            if (mm > 0) {
                l += (pc[0] - l) * mm;
                ca += (pc[1] - ca) * mm;
                cb += (pc[2] - cb) * mm;
            }
            if (pm[2] > 0) {
                l += (float) (pm[2] * 0.3 * (1 - l));
            }

            // revestimento
            float detail = a.detail[i];
            float relief;
            boolean plain = cover == Covering.SCALES || cover == Covering.SCULK;
            if (surf != null && !memb && cover.furry()) {
                relief = fur(surf, i, ph.seed()) + detail * 0.35f;
            } else if (surf != null && cover.feathered() && (memb || cover != Covering.DOWN)) {
                relief = memb ? flightFeathers(i % a.width, i / a.width, pxScale, ph.seed()) + detail * 0.4f
                        : bodyFeathers(surf, i, ph.seed(), off) + detail * 0.3f;
            } else {
                relief = detail * detailGain;
            }
            l += relief;
            // sobre pelos e penas, o sculk cresce em manchas
            if (sculk != null && (plain || DragonNoise.fbm3(surf.pos[i * 3] * 0.16, surf.pos[i * 3 + 1] * 0.16, surf.pos[i * 3 + 2] * 0.16,
                    ph.seed() + 797, 3) > 0.46)) {
                sculk.paint(i, w, pm[0], plain ? detail : relief, memb);
                l = sculk.l;
                ca = sculk.a;
                cb = sculk.b;
                if (sculk.glow > 0.02f) {
                    glow[i] = 0xFF000000 | DragonEyePainter.scale(ColorMath.fromOklab(l, ca, cb), sculk.glow);
                }
            }

            // veias pulsando (veneno e bactéria), musgo nas asas do veneno e furos nas da bactéria
            if (veins != null) {
                veins.paint(i, memb, l, ca, cb);
                if (veins.hole) {
                    out[i] = 0;
                    continue;
                }
                l = veins.l;
                ca = veins.a;
                cb = veins.b;
                if (veins.glow > 0.02f) {
                    glow[i] = 0xFF000000 | DragonEyePainter.scale(ColorMath.fromOklab(Math.min(0.9f, l + 0.15f), ca * 1.2f, cb * 1.2f), veins.glow);
                }
            }

            if (ender != null) {
                ender.paint(i, memb, plain ? detail : relief, l, ca, cb);
                l = ender.l;
                ca = ender.a;
                cb = ender.b;
                if (ender.glow > 0.02f) {
                    glow[i] = 0xFF000000 | DragonEyePainter.scale(ColorMath.fromOklab(Math.min(0.92f, l + 0.1f), ca * 1.15f, cb * 1.15f), ender.glow);
                }
            }

            // a forma transcendida, por cima dos traços da espécie
            if (form != null) {
                form.paint(i, memb, w, (float) mm, plain ? detail : relief, l, ca, cb, veins == null ? 0f : veins.glow);
                if (form.hole) {
                    out[i] = 0;
                    glow[i] = 0;
                    continue;
                }
                l = form.l;
                ca = form.a;
                cb = form.b;
                glow[i] = form.glow > 0.02f ? 0xFF000000 | DragonEyePainter.scale(ColorMath.fromOklab(form.light), form.glow) : 0;
            }

            if (chrome && surf != null) {
                float env = chromeEnv(surf, i, shaders);
                float metal = (memb ? 0.45f : 0.65f) + (shaders ? 0.25f : 0f);
                l += (env * 0.8f + detail * (shaders ? 0.5f : 1.2f) - l) * metal;
                ca *= 1 - 0.55f * metal;
                cb *= 1 - 0.55f * metal;
            }
            if (ghost != null) {
                alpha = Math.round(alpha * ghostAlpha);
            }
            out[i] = (alpha << 24) | ColorMath.fromOklab(clamp(l, 0.04f, 0.985f), ca, cb);
            if (ph.glow() && pm[0] > 0) {
                float k2 = (float) (pm[0] * 0.8);
                int r = Math.round(((glowColor >> 16) & 255) * k2);
                int g = Math.round(((glowColor >> 8) & 255) * k2);
                int b = Math.round((glowColor & 255) * k2);
                glow[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        return new Result(out, glow);
    }

    // ------------------------------------------------------------------------------------------------ revestimentos

    /** Pelagem: fios compridos ao longo do "osso" (spine) com subpelo mais fino; topo um pouco mais claro. */
    private static float fur(DragonSurfaceMap surf, int i, long seed) {
        double x = surf.pos[i * 3], y = surf.pos[i * 3 + 1], z = surf.pos[i * 3 + 2];
        double sp = surf.spine[i];
        double warp = (DragonNoise.fbm3(x * 0.25, y * 0.25, z * 0.25, seed + 101, 2) - 0.5) * 3.0;
        double strands = DragonNoise.value3(x * 2.1 + warp, y * 2.1, sp * 0.32, seed + 103);
        double fine = DragonNoise.value3(x * 4.7, y * 4.7 + warp, sp * 0.8, seed + 107);
        double clump = DragonNoise.fbm3(x * 0.5, y * 0.5, sp * 0.18, seed + 109, 2);
        float up = -surf.normal[i * 3 + 1];
        return (float) ((strands - 0.5) * 0.17 + (fine - 0.5) * 0.07 + (clump - 0.5) * 0.08 + up * 0.03);
    }

    /** Plumagem do corpo: penas sobrepostas (células alongadas ao longo do osso) com raque clara e borda escura. */
    private static float bodyFeathers(DragonSurfaceMap surf, int i, long seed, double[] off) {
        double x = surf.pos[i * 3], y = surf.pos[i * 3 + 1];
        double sp = surf.spine[i];
        double size = 1.25;
        DragonNoise.Cell c = DragonNoise.cellular3(x / size, y / size, sp / (size * 1.7), seed + 211, off);
        double edge = DragonNoise.smoothstep(0.0, 0.14, c.f2() - c.f1());
        double lateral = Math.sqrt(off[0] * off[0] + off[1] * off[1]);
        double rachis = 1 - DragonNoise.smoothstep(0.03, 0.08, lateral);
        double barbs = Math.sin((off[2] * 9.0 + lateral * 14.0) * Math.PI) * 0.5 + 0.5;
        // a ponta (lado do osso que vai para trás) fica mais escura: as penas se sobrepõem
        double tip = DragonNoise.smoothstep(-0.2, 0.45, -off[2]);
        return (float) (-(1 - edge) * 0.16 + rachis * 0.07 + (barbs - 0.5) * 0.035 - tip * 0.06 + (0.4 - c.f1()) * 0.08);
    }

    /** Penas de voo nas membranas, em faixas ao longo dos dedos (eixo v da textura). */
    private static float flightFeathers(int tx, int ty, double pxScale, long seed) {
        double fw = 6.0 * pxScale;
        double fu = tx / fw;
        long idx = (long) Math.floor(fu);
        double local = fu - idx;
        long h = DragonNoise.hash3(idx, 0, 0, seed + 307);
        double edge = Math.min(local, 1 - local);
        double border = 1 - DragonNoise.smoothstep(0.0, 0.16, edge);
        double rachis = 1 - DragonNoise.smoothstep(0.02, 0.09, Math.abs(local - 0.5));
        double barbs = Math.sin(((local - 0.5) * 3.0 + ty / (fw * 0.9)) * Math.PI * 2) * 0.5 + 0.5;
        double shade = (DragonNoise.unit(h, 12) - 0.5) * 0.08;
        // barras escuras de tempos em tempos, como em penas de gavião
        double bars = DragonNoise.smoothstep(0.82, 0.95, Math.sin(ty / (fw * 2.2) * Math.PI + DragonNoise.unit(h, 30) * 6) * 0.5 + 0.5);
        return (float) (-border * 0.16 + rachis * 0.08 + (barbs - 0.5) * 0.04 + shade - bars * 0.07);
    }

    /**
     * Reflexo do cromado: céu claro em cima, faixa escura no horizonte, chão médio embaixo (pela normal da face). Com
     * shaders, só um metal claro e uniforme: o reflexo vem da cor dos vértices ({@code ChromeReflection}) e do pacote.
     */
    private static float chromeEnv(DragonSurfaceMap surf, int i, boolean shaders) {
        if (surf == null || shaders) {
            return shaders ? 1.05f : 0.7f;
        }
        float nx = surf.normal[i * 3];
        float up = -surf.normal[i * 3 + 1];
        float nz = surf.normal[i * 3 + 2];
        double env;
        if (up > 0.2) {
            env = 0.9 - 0.12 * up;
        } else if (up > -0.15) {
            double t = (up + 0.15) / 0.35;
            env = 0.22 + 0.6 * t * t;
        } else {
            env = 0.5 + 0.15 * up;
        }
        env += 0.08 * nx + 0.05 * nz;
        // listras finas de reflexo para dar brilho de metal polido
        env += 0.06 * Math.sin((surf.pos[i * 3 + 2] * 0.35 + surf.pos[i * 3 + 1] * 0.2) * Math.PI);
        return (float) env;
    }

    /**
     * O que continua fosco num dragão cromado: boca, olhos (a íris e a pupila preta encostada nela) e os olhos extras
     * pintados por {@link DragonEyePainter}. O resto sai transparente.
     */
    public static int[] matte(DragonTextureAnalysis a, DragonPhenotype ph, int[] beforeEyes, int[] body, int[] eyes) {
        int n = body.length;
        boolean[] keep = new boolean[n];
        for (int i = 0; i < n; i++) {
            keep[i] = a.kind[i] == DragonTextureAnalysis.KEEP || body[i] != beforeEyes[i] || eyes != null && (eyes[i] >>> 24) > 0;
        }
        DragonEyePainter.growIntoBlack(keep, body, a.width);
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            // garras de cristal continuam de cristal no meio do cromado
            if (keep[i] || a.kind[i] == DragonTextureAnalysis.HORN && ph.bones() == DragonPhenotype.CRYSTAL_BONE) {
                out[i] = body[i];
            }
        }
        return out;
    }

    /**
     * Mapa de material no formato LabPBR, lido pelos shaders do Iris/Oculus: vermelho = quão liso, verde = reflexo
     * (255 = metal que reflete na própria cor), azul = luz que atravessa (membranas, pelos e penas), alfa = emissão.
     *
     * @param matte o que não vira metal num cromado (null se não é cromado)
     */
    public static int[] material(DragonTextureAnalysis a, DragonPhenotype ph, int[] matte, int[] glow, int[] eyes) {
        int n = a.width * a.height;
        int[] out = new int[n];
        Covering cover = ph.covering();
        for (int i = 0; i < n; i++) {
            byte k = a.kind[i];
            boolean memb = a.surface != null && a.surface.membrane[i];
            int smooth, reflect = 10, through = 0;
            if (ph.chrome() && (matte == null || (matte[i] >>> 24) == 0)) {
                smooth = memb ? 205 : 232 + Math.round(clamp(a.detail[i] * 60f, -18f, 12f));
                reflect = 255;
            } else if (k == DragonTextureAnalysis.HORN) {
                smooth = ph.bones() == DragonPhenotype.BONE ? 110 : 222;
                reflect = ph.bones() == DragonPhenotype.METAL_BONE ? 255 : ph.bones() == DragonPhenotype.CRYSTAL_BONE ? 24 : 10;
            } else if (ph.form() != null && !memb) {
                switch (ph.form()) {
                    case ETHER -> smooth = 205; // cristal
                    case PHYREXIAN -> smooth = 190; // porcelana e óleo
                    case PERMAFROST -> {
                        smooth = 200;
                        through = 90;
                    }
                    case ABYSSAL -> smooth = 170; // pele molhada
                    case HOLLOW -> smooth = 90;
                    case VOID -> smooth = 140; // líquido
                    case TORNADO -> {
                        smooth = 70; // pelo sedoso
                        through = 70;
                    }
                    case MAGMA -> smooth = 50;
                    case STORM -> {
                        smooth = 20;
                        through = 120;
                    }
                    default -> smooth = 35;
                }
            } else if (cover.sculk()) {
                smooth = 70;
            } else if (cover.furry() && !memb) {
                smooth = 20;
                through = 120;
            } else if (cover.feathered()) {
                smooth = 45;
                through = 110;
            } else {
                smooth = 95;
            }
            if (memb && !ph.chrome()) {
                through = 160;
            }
            float emit = k == DragonTextureAnalysis.NONE ? 0f : ph.luminous() * 0.14f + (ph.ghostly() ? 0.3f : 0f);
            if (glow != null) {
                emit = Math.max(emit, DragonEyePainter.brightness(glow[i]) / 255f * 0.8f);
            }
            if (eyes != null && (eyes[i] >>> 24) > 0) {
                emit = Math.max(emit, DragonEyePainter.brightness(eyes[i]) / 255f * (ph.neonEyes() ? 1f : 0.7f));
                smooth = Math.max(smooth, 200);
            }
            int alpha = emit <= 0.01f ? 255 : Math.min(254, Math.round(emit * 254f));
            out[i] = (alpha << 24) | (smooth << 16) | (reflect << 8) | through;
        }
        return out;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : Math.min(hi, v);
    }

    // ------------------------------------------------------------------------------------------------ desenhos

    /**
     * Valor do desenho no texel: out[0] = cobertura do desenho (0..1), out[1] = "centro" (rosetas, ocelos),
     * out[2] = realce claro (anel dos ocelos). Atenuado no ventre e nas membranas das asas.
     */
    private static void patternValue(DragonPhenotype ph, DragonSurfaceMap surface, int i, float t, double[] out) {
        out[0] = 0;
        out[1] = 0;
        out[2] = 0;
        PatternType pat = ph.pattern();
        if (pat == PatternType.SOLID || surface == null) {
            return;
        }
        long seed = ph.seed();
        double size = 2.4 + 5.0 * ph.scale();
        double d = ph.density();
        double x = surface.pos[i * 3], y = surface.pos[i * 3 + 1], z = surface.pos[i * 3 + 2];
        double s = surface.spine[i];
        boolean memb = surface.membrane[i];
        // deformação do domínio: manchas orgânicas
        double wf = 1.0 / (size * 1.7);
        double wx = x + (DragonNoise.fbm3(x * wf, y * wf, z * wf, seed + 11, 3) - 0.5) * size * 0.9;
        double wy = y + (DragonNoise.fbm3(x * wf, y * wf, z * wf, seed + 23, 3) - 0.5) * size * 0.9;
        double wz = z + (DragonNoise.fbm3(x * wf, y * wf, z * wf, seed + 37, 3) - 0.5) * size * 0.9;
        double m;
        double center = 0;
        double highlight = 0;
        switch (pat) {
            case SPOTS -> {
                DragonNoise.Cell c = DragonNoise.cellular3(wx / size, wy / size, wz / size, seed);
                double r = (0.3 + 0.22 * d) * (0.75 + 0.5 * DragonNoise.unit(c.hash(), 8));
                boolean present = DragonNoise.unit(c.hash(), 24) < 0.55 + 0.43 * d;
                m = present ? 1 - DragonNoise.smoothstep(r - 0.07, r + 0.07, c.f1()) : 0;
            }
            case SPECKLES -> {
                double sz = size * 0.55;
                DragonNoise.Cell c = DragonNoise.cellular3(wx / sz, wy / sz, wz / sz, seed + 5);
                double r = (0.27 + 0.14 * d) * (0.7 + 0.6 * DragonNoise.unit(c.hash(), 8));
                boolean present = DragonNoise.unit(c.hash(), 24) < 0.5 + 0.45 * d;
                m = present ? 1 - DragonNoise.smoothstep(r - 0.08, r + 0.08, c.f1()) : 0;
            }
            case STRIPES, BANDS, CHEVRONS -> {
                double period, hw, e, amp;
                if (pat == PatternType.STRIPES) {
                    period = size * 1.2;
                    hw = 0.09 + 0.17 * d;
                    e = 0.06;
                    amp = 1.5;
                } else if (pat == PatternType.BANDS) {
                    period = size * 2.7;
                    hw = 0.16 + 0.16 * d;
                    e = 0.05;
                    amp = 0.6;
                } else {
                    period = size * 1.5;
                    hw = 0.1 + 0.16 * d;
                    e = 0.06;
                    amp = 0.5;
                }
                double q = s;
                if (pat == PatternType.CHEVRONS) {
                    q = s + Math.abs(x) * 1.2;
                }
                q += (DragonNoise.fbm3(x / (size * 1.3), y / (size * 1.3), z / (size * 1.3), seed + 3, 4) - 0.5) * size * amp;
                double phase = q / period + DragonNoise.unit(DragonNoise.mix64(seed), 30);
                double dist = Math.abs(phase - Math.floor(phase) - 0.5);
                double hw2 = hw * (0.75 + 0.5 * DragonNoise.value3(x / size, y / size, z / size, seed + 77));
                m = 1 - DragonNoise.smoothstep(hw2 - e, hw2 + e, dist);
            }
            case MARBLE -> {
                double f = DragonNoise.fbm3(x / (size * 2.0), y / (size * 2.0), z / (size * 2.0), seed + 9, 3);
                double v = Math.sin((s / (size * 2.5) + x / (size * 3.0) + f * 3.2) * Math.PI);
                double w = 0.12 + 0.25 * d;
                m = 1 - DragonNoise.smoothstep(w, w + 0.14, Math.abs(v));
            }
            case ROSETTES -> {
                double sz = size * 1.2;
                DragonNoise.Cell c = DragonNoise.cellular3(wx / sz, wy / sz, wz / sz, seed + 7);
                double ro = 0.44 + 0.08 * d;
                double ri = ro * 0.56;
                double e = 0.06;
                double ring = DragonNoise.smoothstep(ri - e, ri + e, c.f1()) * (1 - DragonNoise.smoothstep(ro - e, ro + e, c.f1()));
                double brk = DragonNoise.value3(wx / (sz * 0.28), wy / (sz * 0.28), wz / (sz * 0.28), seed + 13);
                boolean present = DragonNoise.unit(c.hash(), 24) < 0.6 + 0.4 * d;
                if (present) {
                    m = ring * DragonNoise.smoothstep(0.18, 0.32, brk);
                    center = 0.45 * (1 - DragonNoise.smoothstep(ri - e, ri + e, c.f1()));
                } else {
                    m = 0;
                }
            }
            case RETICULATED -> {
                DragonNoise.Cell c = DragonNoise.cellular3(wx / size, wy / size, wz / size, seed + 17);
                double w = 0.05 + 0.16 * d;
                m = 1 - DragonNoise.smoothstep(w - 0.04, w + 0.04, c.f2() - c.f1());
            }
            case PIEBALD -> {
                // manchas grandes e recortadas, que se juntam no ventre e nas patas
                double sz = size * 3.2;
                double f = DragonNoise.fbm3(wx / sz, wy / sz, wz / sz, seed + 41, 4);
                double th = 0.62 - 0.22 * d - 0.12 * t;
                m = DragonNoise.smoothstep(th - 0.025, th + 0.025, f);
            }
            case OCELLI -> {
                double sz = size * 1.4;
                DragonNoise.Cell c = DragonNoise.cellular3(wx / sz, wy / sz, wz / sz, seed + 43);
                boolean present = DragonNoise.unit(c.hash(), 24) < 0.45 + 0.45 * d;
                if (present) {
                    double r = c.f1() / (0.9 + 0.25 * DragonNoise.unit(c.hash(), 8));
                    double e = 0.035;
                    double outer = DragonNoise.smoothstep(0.3 - e, 0.3 + e, r) * (1 - DragonNoise.smoothstep(0.4 - e, 0.4 + e, r));
                    double light = DragonNoise.smoothstep(0.14 - e, 0.14 + e, r) * (1 - DragonNoise.smoothstep(0.3 - e, 0.3 + e, r));
                    double core = 1 - DragonNoise.smoothstep(0.1 - e, 0.1 + e, r);
                    m = outer;
                    center = core;
                    highlight = light;
                } else {
                    m = 0;
                }
            }
            case VEINS -> {
                double sz = size * 1.6;
                double f1 = DragonNoise.fbm3(wx / sz, wy / sz, wz / sz, seed + 47, 3);
                double f2 = DragonNoise.fbm3(wx / (sz * 0.5), wy / (sz * 0.5), wz / (sz * 0.5), seed + 53, 2);
                double r1 = 1 - Math.abs(f1 * 2 - 1);
                double r2 = 1 - Math.abs(f2 * 2 - 1);
                double w = 0.92 - 0.06 * d;
                m = Math.max(DragonNoise.smoothstep(w, w + 0.035, r1), 0.7 * DragonNoise.smoothstep(w + 0.02, w + 0.05, r2));
            }
            default -> m = 0;
        }
        double belly = pat == PatternType.SPECKLES || pat == PatternType.PIEBALD ? 0.3 : 0.72;
        double att = 1 - belly * Math.pow(t, 1.5);
        if (memb) {
            att *= (pat == PatternType.STRIPES || pat == PatternType.BANDS || pat == PatternType.CHEVRONS || pat == PatternType.MARBLE) ? 0.4 : 0.55;
        }
        out[0] = m * att;
        out[1] = center * att;
        out[2] = highlight * att;
    }
}
