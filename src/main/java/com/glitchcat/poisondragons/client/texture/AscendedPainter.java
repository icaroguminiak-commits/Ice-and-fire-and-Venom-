package com.glitchcat.poisondragons.client.texture;

import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;
import com.glitchcat.poisondragons.transcend.AscendedLook;
import com.glitchcat.poisondragons.transcend.Ascension;

/**
 * A pele das dez formas transcendidas, pintada por último, sobre o que o dragão já era: as cores próprias dele continuam
 * tingindo a forma (mais onde há desenho, e bem mais em albinos e melânicos), o relevo das escamas aparece por baixo, e as
 * veias, o sculk e a transparência da espécie seguem valendo. As cores abaixo são as da primeira coloração de cada forma; as
 * outras três saem de {@link AscendedLook}.
 * <ul>
 *     <li>Magma: crosta de basalto rachada, com lava correndo nas rachaduras; no ventre, mais quente.</li>
 *     <li>Permafrost: gelo antigo em camadas, com torrões de terra congelada.</li>
 *     <li>Tempestade: nuvens carregadas, com raios que se ramificam por dentro.</li>
 *     <li>Decadência: carne podre, feridas abertas até o osso e asas em farrapos.</li>
 *     <li>Ether: cristal negro facetado, com listras brancas partidas e arestas neon.</li>
 *     <li>Abissal: pele quase preta, com fotóforos em fileiras.</li>
 *     <li>Phyrexian: placas de porcelana sobre óleo e tendões vermelhos.</li>
 *     <li>Hollow: máscara e placas de osso branco com marcas vermelhas, sobre o corpo espectral escurecido.</li>
 *     <li>Tornado: pelo quase branco, com correntes de ar que se enrolam em espiral e acendem nas bordas.</li>
 *     <li>Vazio: negro de fumaça sem relevo, com restos de casca pálida, a cabeça ainda inteira e as estrelas do End nas asas.</li>
 * </ul>
 */
final class AscendedPainter {
    // as cores das formas, já na coloração do dragão
    private final float[] basalt, lavaLow, lavaMid, lavaHot;
    private final float[] icePale, iceDeep, earth, earthDark, frost, cyan;
    private final float[] cloudDark, cloudLight, flash, boltEdge;
    private final float[] rot, rotDark, rotRed, flesh, oldBone, mold;
    private final float[] dark, whiteLine, neonGreen, neonCyan, neonViolet;
    private final float[] deep, deepBelly, lightBlue, lightViolet;
    private final float[] porcelain, crackle, oil, sinew, sinewDark, crimson;
    private final float[] mask, spirit, reiatsu;
    private final float[] pearl, mist, slate, sky, blush;
    private final float[] husk, huskShade, abyss, haze, pale;

    private final DragonSurfaceMap surf;
    private final Ascension form;
    private final AscendedLook look;
    private final long seed;
    /** Quanto da cor própria do dragão fica. */
    private final float own;
    private final float[] horn;
    private final float hornShare;
    private final float zSpan;

    /** Resultado: cor em Oklab, o quanto brilha (0..1), a cor do brilho e se o texel virou furo. */
    float l, a, b, glow;
    float[] light;
    boolean hole;

    AscendedPainter(DragonSurfaceMap surf, DragonPhenotype ph) {
        this.surf = surf;
        this.form = ph.form();
        this.seed = ph.seed();
        this.own = ph.albino() || ph.melanistic() ? 0.45f : 0.2f;
        this.look = AscendedLook.of(form, ph.formVariant());
        basalt = tone(0x3B2E2D);
        lavaLow = tone(0x8E1C08);
        lavaMid = tone(0xFF5E12);
        lavaHot = tone(0xFFE27A);
        icePale = tone(0xD9F4FE);
        iceDeep = tone(0x4F97C8);
        earth = tone(0x57463A);
        earthDark = tone(0x352B27);
        frost = tone(0xF7FEFF);
        cyan = tone(0x8FF0FF);
        cloudDark = tone(0x1E2238);
        cloudLight = tone(0x8F9BC4);
        flash = tone(0xE6EEFF);
        boltEdge = tone(0x6E8CFF);
        rot = tone(0x5E5A38);
        rotDark = tone(0x37332A);
        rotRed = tone(0x6E4A40);
        flesh = tone(0x5A1A18);
        oldBone = tone(0xCFC4A2);
        mold = tone(0xA3AD80);
        dark = tone(0x100D18);
        whiteLine = tone(0xEAF4F2);
        neonGreen = tone(0x7CFFB0);
        neonCyan = tone(0x2FE8E0);
        neonViolet = tone(0xA86BFF);
        deep = tone(0x060A1A);
        deepBelly = tone(0x1D4378);
        lightBlue = tone(0x52E4FF);
        lightViolet = tone(0xA57BFF);
        porcelain = tone(0xF0E8DE);
        crackle = tone(0xA08C80);
        oil = tone(0x120C14);
        sinew = tone(0x9A2A3C);
        sinewDark = tone(0x3C0E1A);
        crimson = tone(0xFF3B5C);
        mask = tone(0xF7F2EA);
        spirit = tone(0x1A1220);
        reiatsu = tone(0xFF2440);
        pearl = tone(0xF6F4F1);
        mist = tone(0xA9BCCD);
        slate = tone(0x6F8499);
        sky = tone(0x9FE4FF);
        blush = tone(0xF2D9DC);
        husk = tone(0xECE9E2);
        huskShade = tone(0xA9A8AE);
        abyss = tone(0x07070B);
        haze = tone(0x2A2C3A);
        pale = tone(0xF4F8FF);
        this.horn = tone(switch (form) {
            case MAGMA -> 0x2A2026;
            case PERMAFROST -> 0xBFEBFF;
            case STORM -> 0x8E9CC8;
            case DECAY -> 0xB8AB86;
            case ETHER -> 0x1A1724;
            case ABYSSAL -> 0x14264A;
            case PHYREXIAN -> 0xEDE4DA;
            case HOLLOW -> 0xF4EFE8;
            case TORNADO -> 0xDCE8F0;
            case VOID -> 0xEAE7E0;
        });
        // chifres cristalizados ou de metal são mutação do dragão: a forma só os tinge de leve
        this.hornShare = ph.bones() == DragonPhenotype.BONE ? 0.72f : 0.2f;
        this.zSpan = Math.max(1f, surf.tailZ - surf.headZ);
    }

    private float[] tone(int rgb) {
        return ColorMath.toOklab(look.map(rgb));
    }

    /** Cor do osso (Oklab) na forma. */
    float[] horn(float[] base) {
        return new float[]{base[0] + (horn[0] - base[0]) * hornShare, base[1] + (horn[1] - base[1]) * hornShare, base[2] + (horn[2] - base[2]) * hornShare};
    }

    /** Hollow: menos névoa, mais corpo; a máscara é maciça. */
    float alpha(int i, float ghost) {
        if (form != Ascension.HOLLOW || ghost <= 0f) {
            return ghost;
        }
        return head(i) ? 1f : Math.min(0.94f, ghost + 0.3f);
    }

    private boolean head(int i) {
        String face = surf.faceName(i);
        return face.startsWith("Head") || face.startsWith("Jaw") || face.startsWith("Horn");
    }

    /**
     * Pinta o texel {@code i} por cima da cor (l, a, b) que ele já tem.
     *
     * @param w       0 no dorso, 1 no ventre
     * @param pattern quanto do desenho do dragão há aqui (0..1)
     * @param detail  relevo pintado das escamas
     * @param vein    brilho das veias da espécie neste texel (0..1)
     */
    void paint(int i, boolean membrane, float w, float pattern, float detail, float l0, float a0, float b0, float vein) {
        double x = surf.pos[i * 3], y = surf.pos[i * 3 + 1], z = surf.pos[i * 3 + 2];
        double span = membrane ? Math.min(1, Math.abs(x) / Math.max(1f, surf.membraneMaxX)) : 0;
        glow = 0f;
        hole = false;
        switch (form) {
            case MAGMA -> magma(x, y, z, membrane, span, w, detail);
            case PERMAFROST -> permafrost(x, y, z, membrane, span, w, detail);
            case STORM -> storm(i, x, y, z, membrane, span, w, detail);
            case DECAY -> decay(x, y, z, membrane, span, detail, vein, l0, a0, b0);
            case ETHER -> ether(i, x, y, z, membrane, detail);
            case ABYSSAL -> abyssal(x, y, z, membrane, span, w, detail);
            case PHYREXIAN -> phyrexian(i, x, y, z, membrane, span, w, detail, vein);
            case HOLLOW -> hollow(i, x, y, z, membrane, span, w, detail, l0, a0, b0);
            case TORNADO -> tornado(i, x, y, z, membrane, span, w, detail);
            case VOID -> voidborn(i, x, y, z, membrane, span, w, detail);
        }
        if (hole) {
            return;
        }
        // a cor do indivíduo por cima: o matiz sempre um pouco, e o desenho dele ainda se adivinha
        float keep = (own + 0.22f * pattern) * (1f - 0.8f * glow);
        l += (l0 - l) * keep * (form == Ascension.PHYREXIAN || form == Ascension.HOLLOW || form == Ascension.VOID ? 0.35f : 0.6f);
        a += (a0 - a) * keep;
        b += (b0 - b) * keep;
    }

    private void set(float[] c) {
        l = c[0];
        a = c[1];
        b = c[2];
    }

    private void mix(float[] c, double k) {
        float t = (float) Math.max(0, Math.min(1, k));
        l += (c[0] - l) * t;
        a += (c[1] - a) * t;
        b += (c[2] - b) * t;
    }

    private double fbm(double x, double y, double z, double f, int salt, int octaves) {
        return DragonNoise.fbm3(x * f, y * f, z * f, seed + salt, octaves);
    }

    private double grain(double x, double y, double z, double f, int salt) {
        return DragonNoise.value3(x * f, y * f, z * f, seed + salt) - 0.5;
    }

    private void lit(float[] color, double k) {
        if (k > glow) {
            glow = (float) Math.min(1, k);
            light = color;
        }
    }

    // ------------------------------------------------------------------------------------------------ as formas

    private void magma(double x, double y, double z, boolean membrane, double span, float w, float detail) {
        double warp = (fbm(x, y, z, 0.13, 2001, 2) - 0.5) * 5.0;
        DragonNoise.Cell plate = DragonNoise.cellular3((x + warp) * 0.17, (y - warp) * 0.17, (z + warp) * 0.17, seed + 2003);
        double e = plate.f2() - plate.f1();
        double heat = Math.max(0, Math.min(1, 0.32 + w * 0.42 + (fbm(x, y, z, 0.06, 2005, 2) - 0.5) * 1.6 + span * 0.35));
        // crosta: cada placa num tom, áspera
        set(basalt);
        l += (float) ((DragonNoise.unit(plate.hash(), 9) - 0.5) * 0.10 + grain(x, y, z, 1.7, 2007) * 0.09) + detail * 0.9f;
        if (membrane) {
            // a pele da asa deixa ver o fogo por trás
            mix(lavaLow, 0.35 + 0.45 * span + grain(x, y, z, 0.5, 2009) * 0.4);
        }
        double width = 0.035 + 0.12 * heat;
        double rim = DragonNoise.smoothstep(width * 2.8, width, e);
        double core = DragonNoise.smoothstep(width, width * 0.25, e);
        if (heat > 0.35) {
            DragonNoise.Cell fine = DragonNoise.cellular3((x - warp) * 0.44, y * 0.44, (z + warp) * 0.44, seed + 2011);
            double e2 = fine.f2() - fine.f1();
            double k = (heat - 0.35) * 1.3;
            rim = Math.max(rim, DragonNoise.smoothstep(0.16, 0.07, e2) * k * 0.7);
            core = Math.max(core, DragonNoise.smoothstep(0.07, 0.02, e2) * k * 0.8);
        }
        mix(lavaLow, rim * 0.85);
        mix(lavaMid, core);
        mix(lavaHot, (core - 0.55) * 2.0 * heat);
        lit(core > 0.75 && heat > 0.55 ? lavaHot : lavaMid, Math.max(core, rim * 0.35));
    }

    private void permafrost(double x, double y, double z, boolean membrane, double span, float w, float detail) {
        double deep = fbm(x, y, z, 0.09, 2101, 3);
        set(icePale);
        mix(iceDeep, DragonNoise.smoothstep(0.34, 0.68, deep) * 0.85 + w * 0.1);
        l += detail * 0.85f;
        if (membrane) {
            // geada em samambaias, abrindo do osso para a borda
            double fern = Math.abs(fbm(x * 0.6, y, z, 0.42, 2103, 3) - 0.5);
            mix(frost, DragonNoise.smoothstep(0.05, 0.0, fern) * 0.85 + DragonNoise.smoothstep(0.8, 1.0, span) * 0.6);
            lit(cyan, DragonNoise.smoothstep(0.02, 0.0, fern) * 0.35);
            return;
        }
        // camadas do gelo: um inverno em cima do outro
        double layer = y * 0.55 + (fbm(x, y, z, 0.12, 2105, 2) - 0.5) * 5.0;
        double line = Math.abs(layer - Math.floor(layer) - 0.5);
        mix(frost, DragonNoise.smoothstep(0.07, 0.02, line) * 0.5);
        // terra congelada: torrões, mais nas patas e no ventre
        double soil = fbm(x, y, z, 0.13, 2107, 3) + w * 0.06 + DragonNoise.smoothstep(12, 22, y) * 0.14;
        double cut = 0.575;
        if (soil > cut - 0.03) {
            float[] ground = grain(x, y, z, 1.6, 2109) > 0.02 ? earth : earthDark;
            double k = DragonNoise.smoothstep(cut, cut + 0.02, soil);
            mix(ground, k);
            l += detail * 0.8f * (float) k;
            mix(frost, DragonNoise.smoothstep(cut - 0.03, cut, soil) * (1 - k) * 0.9);
            if (DragonNoise.value3(x * 2.3, y * 2.3, z * 2.3, seed + 2111) > 0.86) {
                mix(frost, 0.7 * k); // cristais presos na terra
            }
            return;
        }
        double warp = (fbm(x, y, z, 0.1, 2113, 2) - 0.5) * 6.0;
        DragonNoise.Cell crack = DragonNoise.cellular3((x + warp) * 0.12, (y + warp) * 0.12, z * 0.12, seed + 2115);
        double k = DragonNoise.smoothstep(0.05, 0.012, crack.f2() - crack.f1());
        mix(frost, k);
        lit(cyan, k * 0.75);
    }

    private void storm(int i, double x, double y, double z, boolean membrane, double span, float w, float detail) {
        // rolos de nuvem
        double puff = 1 - Math.abs(fbm(x, y, z, 0.17, 2201, 4) * 2 - 1);
        double big = fbm(x, y, z, 0.05, 2203, 2);
        float up = -surf.normal[i * 3 + 1];
        set(cloudDark);
        mix(cloudLight, DragonNoise.smoothstep(0.45, 1.0, puff) * (0.55 + 0.35 * big) + Math.max(0, up) * 0.12 - w * 0.2);
        l += detail * 0.45f;
        if (membrane) {
            l -= 0.03f;
            // chuva: riscos finos para baixo
            mix(cloudLight, DragonNoise.smoothstep(0.7, 0.9, DragonNoise.value3(x * 2.2, y * 0.35, z * 2.2, seed + 2205)) * 0.4);
        }
        double mask = DragonNoise.smoothstep(membrane ? 0.4 : 0.46, membrane ? 0.5 : 0.56, fbm(x, y, z, 0.055, 2207, 2));
        if (mask <= 0.001) {
            return;
        }
        double wx = (fbm(x, y, z, 0.3, 2209, 3) - 0.5) * 7.0, wz = (fbm(x + 9, y, z, 0.3, 2211, 3) - 0.5) * 7.0;
        DragonNoise.Cell bolt = DragonNoise.cellular3((x + wx) * 0.07, (y + wz) * 0.07, (z + wx) * 0.07, seed + 2213);
        double e = bolt.f2() - bolt.f1();
        double core = DragonNoise.smoothstep(0.045, 0.012, e) * mask;
        double halo = DragonNoise.smoothstep(0.2, 0.03, e) * mask;
        DragonNoise.Cell twig = DragonNoise.cellular3((x - wz) * 0.19, (y + wx) * 0.19, z * 0.19, seed + 2215);
        core = Math.max(core, DragonNoise.smoothstep(0.035, 0.01, twig.f2() - twig.f1()) * halo * 0.9);
        mix(boltEdge, halo * 0.4);
        mix(flash, core);
        lit(core > 0.3 ? flash : boltEdge, Math.max(core, halo * 0.3));
    }

    private void decay(double x, double y, double z, boolean membrane, double span, float detail, float vein, float l0, float a0, float b0) {
        if (membrane) {
            double tear = fbm(x, y, z, 0.15, 2301, 3) + grain(x, y, z, 1.3, 2303) * 0.06;
            double cut = 0.66 - DragonNoise.smoothstep(0.45, 1.0, span) * 0.13;
            if (tear > cut) {
                hole = true;
                return;
            }
            set(rotRed);
            mix(rotDark, 0.3 + 0.5 * fbm(x, y, z, 0.2, 2305, 2));
            l += detail * 0.9f;
            mix(flesh, DragonNoise.smoothstep(cut - 0.06, cut, tear) * 0.9);
        } else {
            set(rot);
            mix(rotDark, DragonNoise.smoothstep(0.42, 0.62, fbm(x, y, z, 0.16, 2307, 3)) * 0.8);
            mix(rotRed, DragonNoise.smoothstep(0.5, 0.66, fbm(x, y, z, 0.1, 2309, 2)) * 0.7);
            l += detail * 1.15f + (float) grain(x, y, z, 1.5, 2311) * 0.06f;
            // ferida: pele escura na borda, carne, e no meio o osso à vista
            double wound = fbm(x, y, z, 0.12, 2313, 3) + grain(x, y, z, 0.9, 2315) * 0.05;
            if (wound > 0.6) {
                mix(flesh, DragonNoise.smoothstep(0.6, 0.625, wound));
                double bone = DragonNoise.smoothstep(0.65, 0.665, wound);
                if (bone > 0) {
                    mix(oldBone, bone);
                    l += detail * 0.8f * (float) bone - (Math.abs(grain(x, y, z, 0.8, 2317)) < 0.03 ? 0.18f : 0f) * (float) bone;
                }
                return;
            }
        }
        DragonNoise.Cell spot = DragonNoise.cellular3(x * 0.6, y * 0.6, z * 0.6, seed + 2319);
        if (DragonNoise.unit(spot.hash(), 11) < 0.3 && spot.f1() < 0.3) {
            mix(mold, 0.8 * DragonNoise.smoothstep(0.3, 0.18, spot.f1()));
        }
        if (vein > 0.02f) {
            // a peçonha continua correndo, turva
            float k = vein * 0.8f;
            l += (l0 * 0.85f - l) * k;
            a += (a0 * 0.6f - a) * k;
            b += (b0 * 0.9f - b) * k;
            lit(mold, vein * 0.55);
        }
    }

    private void ether(int i, double x, double y, double z, boolean membrane, float detail) {
        // falha: fatias do corpo saem do lugar
        double slab = Math.floor(y * 0.7 + z * 0.23);
        double jump = (DragonNoise.unit(DragonNoise.hash3((long) slab, 7, 0, seed + 2401), 13) - 0.5) * 4.0;
        DragonNoise.Cell facet = DragonNoise.cellular3(x * 0.19, y * 0.19, z * 0.19, seed + 2403);
        double e = facet.f2() - facet.f1();
        set(dark);
        l += (float) (DragonNoise.unit(facet.hash(), 17) * 0.13 + DragonNoise.smoothstep(0.0, 0.5, e) * 0.02) + detail * 0.75f;
        double along = (z - surf.headZ) / zSpan;
        float[] neon = along < 0.36 ? neonGreen : along < 0.72 ? neonCyan : neonViolet;
        // listras brancas quebradas, em blocos
        double s = (surf.spine[i] + jump) * 0.42;
        double stripe = Math.abs(s - Math.floor(s) - 0.5);
        double zone = fbm(x, y, z, 0.075, 2405, 2);
        if (zone > 0.53 && stripe < 0.09 && DragonNoise.value3(x * 0.8, y * 0.8, z * 0.8, seed + 2407) > 0.3) {
            set(whiteLine);
            l += detail * 0.4f;
            lit(whiteLine, 0.25);
            return;
        }
        double mask = DragonNoise.smoothstep(0.44, 0.53, fbm(x + 31, y, z, 0.07, 2409, 2));
        double edge = DragonNoise.smoothstep(membrane ? 0.05 : 0.06, 0.015, e) * mask;
        mix(neon, edge);
        lit(neon, edge);
        // cristais miúdos incrustados
        DragonNoise.Cell shard = DragonNoise.cellular3(x * 0.75, y * 0.75, z * 0.75, seed + 2411);
        if (DragonNoise.unit(shard.hash(), 5) < 0.09 && shard.f1() < 0.32) {
            mix(neon, 0.9);
            lit(neon, 0.85);
        }
    }

    private void abyssal(double x, double y, double z, boolean membrane, double span, float w, float detail) {
        set(deep);
        mix(deepBelly, w * 0.75 + (fbm(x, y, z, 0.08, 2501, 3) - 0.42) * 0.8);
        l += detail * 0.7f;
        if (membrane) {
            // nervuras acesas que chegam à borda, e pontinhos entre elas
            double ray = Math.abs(fbm(x * 0.35, y, z, 0.3, 2503, 2) - 0.5);
            double k = DragonNoise.smoothstep(0.022, 0.004, ray) * (0.35 + 0.65 * span);
            mix(lightBlue, k);
            lit(lightBlue, k * 0.9);
            mix(lightViolet, DragonNoise.smoothstep(0.86, 1.0, span) * 0.5);
        }
        // fotóforos: miúdos por todo lado, e grandes com anel
        DragonNoise.Cell tiny = DragonNoise.cellular3(x * 0.62, y * 0.62, z * 0.62, seed + 2505);
        double pick = DragonNoise.unit(tiny.hash(), 21);
        double near = fbm(x, y, z, 0.07, 2507, 2);
        if (pick < 0.16 + near * 0.4) {
            double k = DragonNoise.smoothstep(0.26, 0.13, tiny.f1());
            float[] c = pick < 0.12 ? lightViolet : lightBlue;
            mix(c, k);
            lit(c, k);
        }
        DragonNoise.Cell large = DragonNoise.cellular3(x * 0.17, y * 0.17, z * 0.17, seed + 2509);
        if (DragonNoise.unit(large.hash(), 33) < 0.4) {
            double ring = DragonNoise.smoothstep(0.06, 0.02, Math.abs(large.f1() - 0.27));
            double dot = DragonNoise.smoothstep(0.13, 0.08, large.f1());
            double k = Math.max(ring * 0.8, dot);
            mix(lightBlue, k);
            lit(lightBlue, k);
        }
    }

    private void phyrexian(int i, double x, double y, double z, boolean membrane, double span, float w, float detail, float vein) {
        double warp = (fbm(x, y, z, 0.09, 2601, 2) - 0.5) * 4.0;
        // tendões: feixes ao longo do corpo, com óleo entre eles
        double fiber = Math.sin((x * 1.1 + y * 1.6 + warp * 1.4) * 1.9 + grain(x, y, z, 0.35, 2603) * 5.0) * 0.5 + 0.5;
        set(sinewDark);
        mix(sinew, DragonNoise.smoothstep(0.35, 0.95, fiber));
        mix(oil, DragonNoise.smoothstep(0.5, 0.64, fbm(x, y, z, 0.14, 2605, 2)) * 0.9);
        l += detail * 0.7f;
        double plate = 0;
        if (membrane) {
            mix(oil, 0.35);
            // as nervuras de porcelana descem pela asa
            double rib = Math.abs(fbm(x * 0.3, y, z, 0.22, 2607, 2) - 0.5);
            plate = DragonNoise.smoothstep(0.03, 0.018, rib) * (1 - span * 0.5);
        } else {
            boolean face = head(i);
            DragonNoise.Cell cell = DragonNoise.cellular3((x + warp) * 0.105, (y + warp * 0.5) * 0.105, (z - warp) * 0.105, seed + 2609);
            double e = cell.f2() - cell.f1();
            double cover = face ? 1 : 1 - DragonNoise.smoothstep(0.42, 0.62, w);
            // algumas placas faltam: ali só há óleo e tendão
            boolean missing = !face && DragonNoise.unit(cell.hash(), 29) < 0.2;
            plate = missing ? 0 : DragonNoise.smoothstep(0.05, 0.085, face ? e + 0.03 : e) * cover;
        }
        if (plate > 0) {
            mix(porcelain, plate);
            l += (detail * 0.55f + (float) grain(x, y, z, 0.25, 2611) * 0.05f) * (float) plate;
            // craquelê do esmalte
            DragonNoise.Cell glaze = DragonNoise.cellular3(x * 0.5, y * 0.5, z * 0.5, seed + 2613);
            if (fbm(x, y, z, 0.1, 2615, 2) > 0.5) {
                mix(crackle, DragonNoise.smoothstep(0.035, 0.012, glaze.f2() - glaze.f1()) * 0.6 * plate);
            }
            // óleo que escorre por cima da placa
            double drip = DragonNoise.value3(x * 1.25, y * 0.16, z * 1.25, seed + 2617);
            mix(oil, DragonNoise.smoothstep(0.83, 0.87, drip) * plate);
        }
        if (vein > 0.02f && plate < 0.5) {
            mix(crimson, vein * 0.8);
            lit(crimson, vein * 0.9);
        }
    }

    private void tornado(int i, double x, double y, double z, boolean membrane, double span, float w, float detail) {
        double along = (z - surf.headZ) / zSpan;
        set(pearl);
        // da pérola na cabeça ao cinza de chuva na cauda; o ventre tem um rosado leve
        mix(mist, DragonNoise.smoothstep(0.35, 1.0, along) * 0.55 + (fbm(x, y, z, 0.07, 2801, 2) - 0.5) * 0.5);
        mix(blush, w * 0.35 * (1 - along));
        l += detail * 0.95f;
        // correntes: faixas que dão a volta no corpo subindo em espiral
        double turn = Math.atan2(y, Math.abs(x) < 1.0e-3 ? 1.0e-3 : x) / (Math.PI * 2);
        double warp = (fbm(x, y, z, 0.16, 2803, 3) - 0.5) * 1.5;
        double band;
        double edge;
        if (membrane) {
            // na asa, saem do ombro em leque curvo
            band = span * 2.6 + z * 0.085 + warp;
            edge = 0.055;
            mix(mist, span * 0.35);
            mix(sky, DragonNoise.smoothstep(0.82, 1.0, span) * 0.45);
            lit(sky, DragonNoise.smoothstep(0.88, 1.0, span) * 0.4);
        } else {
            band = surf.spine[i] * 0.075 + turn + warp;
            edge = 0.06;
        }
        double f = band - Math.floor(band);
        double dark = DragonNoise.smoothstep(0.0, 0.35, f) * (1 - DragonNoise.smoothstep(0.35, 0.42, f));
        mix(slate, dark * (membrane ? 0.35 : 0.5) * (1 - 0.6 * w));
        double line = DragonNoise.smoothstep(edge, 0.012, Math.abs(f - 0.42)) * DragonNoise.smoothstep(0.40, 0.55, fbm(x + 17, y, z, 0.09, 2805, 2));
        mix(sky, line);
        lit(sky, line * 0.9);
    }

    private void voidborn(int i, double x, double y, double z, boolean membrane, double span, float w, float detail) {
        set(abyss);
        double smoke = fbm(x, y * 1.4, z, 0.1, 2901, 3);
        if (membrane) {
            // o manto: esfarrapado na borda, com fumaça subindo e as estrelas do End, agora sem cor
            double tear = fbm(x, y, z, 0.2, 2903, 3) + grain(x, y, z, 1.4, 2905) * 0.07;
            if (tear > 0.80 - DragonNoise.smoothstep(0.6, 1.0, span) * 0.30) {
                hole = true;
                return;
            }
            mix(haze, DragonNoise.smoothstep(0.42, 0.72, smoke) * 0.75);
            l += detail * 0.5f;
            DragonNoise.Cell star = DragonNoise.cellular3(x * 0.5, y * 0.5, z * 0.5, seed + 2907);
            if (DragonNoise.unit(star.hash(), 15) < 0.2) {
                double k = DragonNoise.smoothstep(0.16, 0.06, star.f1());
                mix(pale, k);
                lit(pale, k * 0.8);
            }
            return;
        }
        boolean shell = head(i) && !surf.faceName(i).startsWith("Jaw");
        double warp = (fbm(x, y, z, 0.14, 2909, 2) - 0.5) * 4.0;
        DragonNoise.Cell crack = DragonNoise.cellular3((x + warp) * 0.13, (y + warp) * 0.13, (z - warp) * 0.13, seed + 2911);
        double e = crack.f2() - crack.f1();
        // fora da cabeça, só sobraram pedaços: mais perto dela, menos na cauda
        double along = (z - surf.headZ) / zSpan;
        if (shell || Math.abs(x) < 9 && DragonNoise.unit(crack.hash(), 27) < 0.34 - along * 0.38 - w * 0.25) {
            double k = DragonNoise.smoothstep(shell ? 0.03 : 0.07, shell ? 0.055 : 0.12, e);
            mix(husk, k);
            mix(huskShade, k * (0.15 + 0.4 * w + 0.25 * DragonNoise.smoothstep(0.45, 0.7, smoke)));
            l += (detail * 0.55f + (float) grain(x, y, z, 1.3, 2913) * 0.03f) * (float) k;
            return;
        }
        mix(haze, DragonNoise.smoothstep(0.46, 0.74, smoke) * 0.8);
        l += detail * 0.55f;
    }

    private void hollow(int i, double x, double y, double z, boolean membrane, double span, float w, float detail, float l0, float a0, float b0) {
        if (!membrane && head(i)) {
            // a máscara: osso liso e as marcas vermelhas, que descem da testa e atravessam o olho
            set(mask);
            l += detail * 0.55f + (float) grain(x, y, z, 1.2, 2701) * 0.03f;
            double snout = z - surf.headZ;
            double wave = grain(x, y, z, 0.5, 2703) * 0.8;
            double mark = Math.min(Math.abs(snout - 6.3 + wave), Math.abs(snout - 8.2 + wave));
            double k = DragonNoise.smoothstep(0.48, 0.3, mark) * (1 - DragonNoise.smoothstep(0.5, 0.8, w));
            // e um risco no meio do focinho
            k = Math.max(k, Math.abs(x) < 0.4 && w < 0.2 && snout > 1.2 && snout < 5.6 ? 1 : 0);
            mix(reiatsu, k * 0.92);
            l -= (float) k * 0.1f;
            lit(reiatsu, k * 0.45);
            return;
        }
        // o espectro continua ali, escurecido, e aparece mais nas asas e na cauda
        set(spirit);
        double soul = membrane ? 0.35 + 0.25 * fbm(x, y, z, 0.12, 2705, 2) : 0.16 + 0.2 * DragonNoise.smoothstep(0.5, 1.0, (z - surf.headZ) / zSpan);
        l += (l0 - l) * (float) soul;
        a += (a0 - a) * (float) soul;
        b += (b0 - b) * (float) soul;
        l += detail * 0.6f;
        if (membrane) {
            double ember = DragonNoise.smoothstep(0.7, 1.0, span + grain(x, y, z, 0.7, 2707) * 0.3);
            mix(reiatsu, ember * 0.55);
            lit(reiatsu, ember * 0.55);
            return;
        }
        double warp = (fbm(x, y, z, 0.12, 2709, 2) - 0.5) * 4.0;
        DragonNoise.Cell cell = DragonNoise.cellular3((x + warp) * 0.15, y * 0.15, (z + warp) * 0.15, seed + 2711);
        double e = cell.f2() - cell.f1();
        boolean bone = DragonNoise.unit(cell.hash(), 25) < 0.55 - w * 0.5;
        if (bone) {
            double k = DragonNoise.smoothstep(0.07, 0.11, e);
            mix(mask, k);
            l += detail * 0.5f * (float) k;
        } else {
            double k = DragonNoise.smoothstep(0.06, 0.015, e) * DragonNoise.smoothstep(0.44, 0.54, fbm(x, y, z, 0.08, 2713, 2));
            mix(reiatsu, k);
            lit(reiatsu, k);
        }
    }
}
