package com.glitchcat.poisondragons.client.render.mutation;

import com.glitchcat.poisondragons.genetics.BoneMaterial;
import com.glitchcat.poisondragons.genetics.DragonMorphology;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;
import com.glitchcat.poisondragons.genetics.DragonRank;
import com.glitchcat.poisondragons.genetics.HornShape;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Geometria procedural das mutações, montada a partir da semente do genoma: chifres (cabra, espinhos, veado, galhada,
 * alce, antenas), cristais e minérios no lugar dos ossos, juba e cauda felpuda (pelagem), crista, leque e franja de penas (plumagem), presas (prognatismo) e os
 * tentáculos, a caixa torácica e o coração do dragão de sculk, e os corais, brânquias, alga e pepinos-do-mar do dragão de água.
 * <p>
 * Cada peça é uma caixa presa a uma parte do modelo do Ice and Fire (pelo nome: "Head", "Neck2", "Tail4", "armL2"...)
 * e segue a animação dela. As caixas usam regiões da própria textura do dragão — chifres na região dos chifres,
 * pelos no dorso, penas nas membranas —, então herdam as cores procedurais, o desenho, o cromado e a pelagem pintados
 * na textura. Só os tentáculos e o coração têm textura própria, em tons de cinza, tingida pela cor do sculk do dragão.
 * <p>
 * As caixas são convertidas em vértices uma única vez, na montagem; a {@link DragonMesh} só aplica a pose do quadro.
 */
public final class MorphParts {
    /** Onde os vértices de uma peça são desenhados. */
    enum Layer {
        /** Com a textura do dragão. */
        BODY,
        /** Com a textura do dragão, e de novo somando luz. */
        BODY_TIP,
        /** Com a textura dos tentáculos. */
        ATLAS,
        /** Com a textura dos tentáculos, e de novo somando luz (pulsa). */
        ATLAS_GLOW,
        /** Com a textura dos ossos de cristal e minério. */
        GEM,
        /** Com a mesma textura, tingida com a cor do cristal do dragão. */
        GEM_TINTED
    }

    /**
     * Uma caixa: transformação local (unidades do modelo), seção w×h, comprimento l ao longo de +z. A ponta pode ser mais
     * fina que a base ({@code taper}: 1 = caixa, 0 = cristal que fecha num bico, sem tampas).
     */
    record Piece(Matrix4f transform, float w, float h, float l, UvRect uv, Layer layer, float taper) {
        Piece(Matrix4f transform, float w, float h, float l, UvRect uv, Layer layer) {
            this(transform, w, h, l, uv, layer, 1F);
        }

        int faces() {
            return taper == 1F ? 6 : 4;
        }
    }

    /** Região da textura (0..1). */
    record UvRect(float u0, float v0, float u1, float v1) {
        static UvRect px(float u0, float v0, float u1, float v1) {
            return new UvRect(u0 / 256F, v0 / 128F, u1 / 256F, v1 / 128F);
        }

        static UvRect atlas(float u0, float v0, float u1, float v1) {
            return new UvRect(u0 / 32F, v0 / 32F, u1 / 32F, v1 / 32F);
        }

        /** Na folha de 64x64 de uma forma transcendida. */
        static UvRect sheet(float u0, float v0, float u1, float v1) {
            return new UvRect(u0 / 64F, v0 / 64F, u1 / 64F, v1 / 64F);
        }

        /** O mesmo lugar do atlas da espécie na folha da forma, que o traz recolorido no canto de cima. */
        UvRect inSheet() {
            return new UvRect(u0 / 2F, v0 / 2F, u1 / 2F, v1 / 2F);
        }
    }

    /** Lugar de um espinho do modelo original: parte, ponto de apoio e comprimento. */
    public record Spike(String part, float x, float y, float z, float length) {
    }

    /**
     * Medidas do modelo (poses de descanso, unidades do modelo): pontos de rotação dos chifres, e os cantos
     * {x0, y0, z0, x1, y1, z1} das caixas da mandíbula, da cabeça e do tronco.
     */
    public record Anchors(Vector3f hornR, Vector3f hornL, float headTopY, float headFrontZ, float headBackZ, float[] jaw, float[] head,
                          float[] chest, List<Spike> spikes, Map<String, float[]> parts) {
        /** Os cantos da caixa de uma parte medida ({@link #MEASURED}), ou null. */
        float[] part(String name) {
            return parts == null ? null : parts.get(name);
        }
    }

    /** Partes cujas caixas o rig mede para as peças que as abraçam (algemas) ou crescem nelas (musgo, cogumelos). */
    public static final String[] MEASURED = {"Neck1", "Neck2", "Tail1", "Tail2", "Tail3", "Tail4", "armL1", "armR1", "armL2", "armR2",
            "BodyLower", "ThighL", "ThighR", "Neck3", "Tail5", "LegL", "LegR", "HeadFront"};

    /**
     * Peças que se mexem juntas, em vértices prontos (formato das caixas da {@link DragonMesh}). Um grupo com balanço gira
     * em torno do ponto (px, py, pz), em blocos, numa onda própria.
     *
     * @param layers caixas de cada {@link Layer}, na ordem dela
     */
    record Group(String part, float px, float py, float pz, float pitch, float yaw, float roll, float speed, float phase,
                 float[][] layers) {
        boolean sways() {
            return speed != 0F;
        }

        float pitchAt(float t) {
            return pitch * wave(t, 0F);
        }

        float yawAt(float t) {
            return yaw * wave(t, 1.9F);
        }

        float rollAt(float t) {
            return roll * wave(t, 3.7F);
        }

        /** Balanço lento com tremores, como as antenas do Warden quando sente algo. */
        private float wave(float t, float shift) {
            float a = (float) Math.sin(t * speed + phase + shift);
            float twitch = (float) Math.sin(t * speed * 0.31F + phase * 2F);
            return a * 0.7F + (twitch > 0.8F ? (twitch - 0.8F) * 5F * (float) Math.sin(t * 1.3F + phase) * 0.5F : 0F);
        }
    }

    /** Lateral da segunda peça do chifre do Ice and Fire: só osso (a primeira tem a base pintada na cor do corpo). */
    private static final UvRect HORN = UvRect.px(46.2F, 39.1F, 52.8F, 39.9F);
    private static final UvRect FUR = UvRect.px(74.5F, 47.5F, 79.5F, 53.5F);
    private static final UvRect FEATHER = UvRect.px(55F, 92F, 71F, 123F);
    private static final UvRect FEATHER_TIP = UvRect.px(60F, 115F, 68F, 123F);

    /** Textura dos tentáculos (32x32): três faixas do escuro ao aceso, e o coração. */
    private static final UvRect SCULK_DARK = UvRect.atlas(0F, 0F, 4F, 12F);
    private static final UvRect SCULK_MID = UvRect.atlas(4F, 0F, 8F, 12F);
    private static final UvRect SCULK_LIT = UvRect.atlas(8F, 0F, 12F, 12F);
    private static final UvRect HEART = UvRect.atlas(16F, 0F, 32F, 16F);

    /** Textura do recife (32x32, já colorida): alga, os cinco corais do jogo, pepino-do-mar aceso e brânquias. */
    private static final UvRect KELP_DARK = UvRect.atlas(0F, 0F, 4F, 12F);
    private static final UvRect KELP = UvRect.atlas(4F, 0F, 8F, 12F);
    /** Coral de tubo, cérebro, bolha, fogo e chifre, como os blocos. */
    private static final UvRect[] CORALS = {UvRect.atlas(8F, 0F, 12F, 12F), UvRect.atlas(12F, 0F, 16F, 12F), UvRect.atlas(16F, 0F, 20F, 12F),
            UvRect.atlas(20F, 0F, 24F, 12F), UvRect.atlas(24F, 0F, 28F, 12F)};
    private static final UvRect PICKLE = UvRect.atlas(28F, 0F, 32F, 12F);
    /** Haste e franja das brânquias: rosa, dourada e ciano, como os axolotes. */
    private static final UvRect[][] GILLS = {{UvRect.atlas(0F, 12F, 4F, 24F), UvRect.atlas(4F, 12F, 8F, 24F)},
            {UvRect.atlas(8F, 12F, 12F, 24F), UvRect.atlas(12F, 12F, 16F, 24F)}, {UvRect.atlas(16F, 12F, 20F, 24F), UvRect.atlas(20F, 12F, 24F, 24F)}};
    private static final UvRect PICKLE_TOP = UvRect.atlas(24F, 12F, 28F, 24F);
    private static final UvRect CUCUMBER = UvRect.atlas(0F, 24F, 16F, 32F);
    private static final UvRect CUCUMBER_SPOT = UvRect.atlas(16F, 24F, 20F, 32F);

    /** Nenhuma peça. */
    static final MorphParts NONE = new MorphParts();

    private final Map<String, List<Group>> byPart = new HashMap<>();

    // montagem
    private final Map<String, List<Piece>> still = new LinkedHashMap<>();
    private List<Piece> swinging;
    /** As peças de atlas da espécie estão indo para a folha de uma forma transcendida. */
    boolean recolored;
    /** Materiais dos ossos cristalizados, ou null com ossos comuns. */
    private BoneMaterial[] gems;
    private int gemCount;
    private Random gemRandom;

    private MorphParts() {
    }

    List<Group> get(String part) {
        return byPart.getOrDefault(part, List.of());
    }

    public boolean isEmpty() {
        return byPart.isEmpty();
    }

    void add(String part, Piece p) {
        if (recolored && (p.layer() == Layer.ATLAS || p.layer() == Layer.ATLAS_GLOW)) {
            p = new Piece(p.transform(), p.w(), p.h(), p.l(), p.uv().inSheet(), p.layer(), p.taper());
        }
        (swinging != null ? swinging : still.computeIfAbsent(part, k -> new ArrayList<>())).add(p);
    }

    /** As peças criadas por {@code pieces} balançam em torno de {@code pivot} (amplitudes em graus). */
    void sway(String part, Vector3f pivot, float pitch, float yaw, float roll, float speed, float phase, Runnable pieces) {
        swinging = new ArrayList<>();
        pieces.run();
        List<Piece> made = swinging;
        swinging = null;
        bake(part, made, pivot, rad(pitch), rad(yaw), rad(roll), speed, phase);
    }

    private void bake(String part, List<Piece> pieces, Vector3f pivot, float pitch, float yaw, float roll, float speed, float phase) {
        float[][] out = new float[Layer.values().length][];
        for (Layer layer : Layer.values()) {
            List<Piece> chosen = pieces.stream().filter(p -> p.layer() == layer).toList();
            float[] boxes = new float[chosen.stream().mapToInt(Piece::faces).sum() * DragonMesh.BAKED_QUAD];
            int at = 0;
            for (Piece p : chosen) {
                box(p, pivot, boxes, at);
                at += p.faces() * DragonMesh.BAKED_QUAD;
            }
            out[layer.ordinal()] = boxes;
        }
        byPart.computeIfAbsent(part, k -> new ArrayList<>()).add(new Group(part, pivot.x / 16F, pivot.y / 16F, pivot.z / 16F, pitch, yaw, roll,
                speed, phase, out));
    }

    // ------------------------------------------------------------------------------------------------ montagem

    /**
     * As peças do dragão. As da espécie saem do fenótipo: tentáculos, costelas e coração do Warden (sculk); chifres de
     * coral, brânquias, barbicha de alga e recife (água); cogumelos e musgo (veneno); algemas com correntes partidas,
     * cílios, pétalas e véu (bactéria); ossos, alma e farrapos de ectoplasma (fantasma). Por último, as da forma
     * transcendida ({@link AscendedParts}).
     */
    public static MorphParts build(DragonMorphology m, Anchors a, DragonPhenotype ph) {
        boolean deepDark = ph.deepDark();
        boolean aquatic = ph.aquatic();
        MorphParts parts = new MorphParts();
        Random rand = new Random(m.seed() ^ 0x5DEECE66DL);
        if (m.crystalBones()) {
            parts.gems = m.bones();
            parts.gemRandom = new Random(m.seed() ^ 0x2545F4914F6CDD1DL); // à parte: não muda o resto da geometria do dragão
        }
        UvRect horn = m.velvetHorns() ? FUR : HORN;
        if (ph.ender() && a.head() != null) {
            // o dragão do End sempre tem a pinça: é ela que segura o cristal
            for (int side = -1; side <= 1; side += 2) {
                parts.pincer(side, Math.max(0.85F, Math.min(1.25F, m.hornSize())), horn, a.head());
            }
        }
        if (!m.keepsClassicHorns() || m.horns().length > 1 || m.crystalBones()) {
            HornShape[] shapes = m.horns();
            int idx = 0;
            for (HornShape shape : shapes) {
                if (shape == HornShape.CLASSIC && (ph.ender() || !m.crystalBones())) {
                    continue;
                }
                float size = m.hornSize() * (shapes.length > 1 ? 0.8F : 1F);
                // no híbrido, o segundo formato sai um pouco mais abaixo e atrás
                Vector3f shift = idx == 0 ? new Vector3f() : new Vector3f(0F, 1.0F, 0.9F);
                for (int side = -1; side <= 1; side += 2) {
                    Vector3f anchor = new Vector3f(side < 0 ? a.hornR() : a.hornL()).add(side * shift.x, shift.y, shift.z);
                    parts.horn(shape, side, anchor, size, horn, m.luminous() > 0, rand, a);
                    if (m.crystalBones() && idx == 0) {
                        parts.hornCluster(side, anchor, size);
                    }
                }
                idx++;
            }
        }
        if (m.crystalBones()) {
            for (Spike spike : a.spikes()) {
                parts.spikeCluster(spike);
            }
            parts.tailCluster();
        }
        if (m.mane()) {
            parts.mane(rand);
        }
        if (m.fluffyTail()) {
            parts.fluffyTail(rand);
        }
        if (m.featherCrest()) {
            parts.featherCrest(a, m.glowingTips(), rand);
        }
        if (m.tailFan()) {
            parts.tailFan(m.glowingTips(), rand);
        }
        if (m.wingFringe()) {
            parts.wingFringe(m.glowingTips(), rand);
        }
        if (m.prognathism() > 0F) {
            parts.tusks(a, m.prognathism(), rand);
        }
        if (ph.rank().atLeast(DragonRank.TAU)) {
            parts.sharpSpikes(a);
        }
        if (ph.rank() == DragonRank.OMEGA) {
            parts.lanceTail();
        }
        parts.recolored = ph.form() != null;
        if (deepDark) {
            parts.deepDark(m, a, rand);
        }
        if (aquatic) {
            parts.reef(m, a, new Random(m.seed() ^ 0x9E3779B97F4A7C15L));
        }
        if (ph.fungal()) {
            parts.fungus(m, a, new Random(m.seed() ^ 0x632BE59BD9B4E019L));
        }
        if (ph.bacterial()) {
            parts.shackles(m, a, new Random(m.seed() ^ 0x85EBCA77C2B2AE63L));
        }
        if (ph.ghostly()) {
            parts.spectral(a, new Random(m.seed() ^ 0x27D4EB2F165667C5L));
        }
        if (ph.windy()) {
            WindParts.grow(parts, m, a, new Random(m.seed() ^ 0x3C6EF372FE94F82BL));
        }
        if (ph.ender()) {
            EnderParts.grow(parts, m, a, new Random(m.seed() ^ 0x5851F42D4C957F2DL));
        }
        if (ph.form() != null) {
            parts.recolored = false;
            AscendedParts.grow(parts, ph.form(), m, a, new Random(m.seed() ^ 0xD1B54A32D192ED03L));
        }
        parts.still.forEach((part, pieces) -> parts.bake(part, pieces, new Vector3f(), 0F, 0F, 0F, 0F, 0F));
        parts.still.clear();
        return parts;
    }

    // ------------------------------------------------------------------------------------------------ chifres

    private void horn(HornShape shape, int side, Vector3f anchor, float s, UvRect uv, boolean luminous, Random r, Anchors a) {
        switch (shape) {
            case CLASSIC -> {
                // só cristalizado: um cristal longo, varrido para trás como o chifre do modelo
                Matrix4f f = start(anchor, side * 13F, 26F, 0F);
                chain("Head", f, 4, 2.0F * s, 1.75F * s, 0.75F * s, side * 2F, -7F, side * 3F, uv, false, null);
            }
            case GOAT -> {
                Matrix4f f = start(anchor, side * 22F, 58F, 0F);
                chain("Head", f, 10, 1.45F * s, 1.75F * s, 0.45F * s, side * 9F, -31F, side * 4F, uv, false, null);
            }
            case SPIKES -> {
                for (int k = 0; k < 4; k++) {
                    float z = a.headFrontZ() + (a.headBackZ() - a.headFrontZ()) * (0.15F + 0.26F * k);
                    Matrix4f f = start(new Vector3f(side * 0.6F, a.headTopY(), z), side * 6F, 72F - k * 9F, 0F);
                    chain("Head", f, 2, (1.5F - k * 0.12F) * s, 0.95F * s, 0.25F * s, 0F, -12F, 0F, uv, false, null);
                }
                for (int j = 0; j < 3; j++) {
                    float z = a.headFrontZ() + (a.headBackZ() - a.headFrontZ()) * (0.35F + 0.25F * j);
                    Matrix4f f = start(new Vector3f(side * 1.9F, a.headTopY() + 1.6F, z), side * 58F, 8F, 0F);
                    chain("Head", f, 2, 1.2F * s, 0.8F * s, 0.2F * s, side * 6F, -6F, 0F, uv, false, null);
                }
            }
            case DEER -> {
                Matrix4f f = start(anchor, side * 24F, 52F, 0F);
                List<Matrix4f> beam = new ArrayList<>();
                chain("Head", f, 6, 1.45F * s, 0.95F * s, 0.35F * s, side * -3F, 11F, 0F, uv, false, beam);
                for (int i : new int[]{1, 3, 4}) {
                    Matrix4f b = new Matrix4f(beam.get(i)).rotateX(rad(38F + jitter(r, 8))).rotateY(rad(side * -8F));
                    chain("Head", b, 2, 1.05F * s, 0.5F * s, 0.22F * s, 0F, 9F, 0F, uv, false, null);
                }
            }
            case ANTLER -> {
                Matrix4f f = start(anchor, side * 34F, 48F, 0F);
                List<Matrix4f> beam = new ArrayList<>();
                chain("Head", f, 5, 1.55F * s, 1.05F * s, 0.4F * s, side * 6F, 8F, 0F, uv, false, beam);
                for (int i = 1; i < beam.size(); i++) {
                    float yaw = side * ((i & 1) == 0 ? 26F : -18F) + jitter(r, 8);
                    Matrix4f b = new Matrix4f(beam.get(i)).rotateX(rad(34F + jitter(r, 10))).rotateY(rad(yaw));
                    List<Matrix4f> tine = new ArrayList<>();
                    chain("Head", b, 3, 1.0F * s, 0.58F * s, 0.2F * s, 0F, 6F, 0F, uv, false, tine);
                    if (tine.size() > 1 && r.nextFloat() < 0.75F) {
                        Matrix4f sub = new Matrix4f(tine.get(1)).rotateX(rad(30F)).rotateY(rad(side * (r.nextBoolean() ? 25F : -25F)));
                        chain("Head", sub, 2, 0.8F * s, 0.35F * s, 0.15F * s, 0F, 6F, 0F, uv, false, null);
                    }
                }
            }
            case MOOSE -> {
                Matrix4f f = start(anchor, side * 72F, 22F, 0F);
                List<Matrix4f> beam = new ArrayList<>();
                chain("Head", f, 2, 1.25F * s, 1.05F * s, 0.8F * s, side * 4F, 6F, 0F, uv, false, beam);
                Matrix4f palmBase = new Matrix4f(beam.get(beam.size() - 1)).translate(0F, 0F, 1.15F * s).rotateX(rad(42F));
                for (int k = 0; k < 3; k++) {
                    Matrix4f plate = new Matrix4f(palmBase).rotateX(rad((k - 1) * 14F)).translate(0F, 0F, k * 0.25F * s);
                    bone("Head", plate, 0.42F * s, 3.2F * s, 3.0F * s, uv, Layer.BODY);
                }
                for (int t = 0; t < 5; t++) {
                    Matrix4f tine = new Matrix4f(palmBase).translate(0F, -1.6F * s, (0.3F + t * 0.6F) * s).rotateX(rad(78F - t * 6F));
                    float length = (0.8F + 0.15F * r.nextFloat()) * s;
                    if (gems != null) {
                        shard("Head", tine, length * 1.5F, 0.55F * s);
                    } else {
                        add("Head", new Piece(tine, 0.32F * s, 0.32F * s, length, uv, Layer.BODY));
                    }
                }
            }
            case ANTENNAE -> {
                Vector3f at = new Vector3f(anchor).add(0F, -0.2F, 0.6F);
                sway("Head", at, 7F, 5F, 4F, 0.06F, side, () -> {
                    float[] heights = {2.6F, 2.2F, 1.6F};
                    Matrix4f cur = start(at, side * 30F, 72F, 0F);
                    for (int i = 0; i < 3; i++) {
                        bone("Head", new Matrix4f(cur), 0.5F * s, heights[i] * s, 1.8F * s, uv, tip(i == 2 && luminous));
                        cur = new Matrix4f(cur).translate(0F, 0F, 1.65F * s).rotateY(rad(side * 10F)).rotateX(rad(-20F));
                    }
                });
            }
            default -> {
            }
        }
    }

    /** Quadro inicial: posição, guinada (para fora = +x), arfagem (para cima) e rolagem, em graus. */
    /** Onde fica o centro do Cristal do End: acima da nuca, entre as pontas da pinça. */
    static Vector3f crystalSpot(float[] head) {
        return new Vector3f(0F, head[1] - 3.7F, head[5] - 0.7F);
    }

    /**
     * Um lado da pinça do dragão do End: o chifre sai da nuca, abre em volta do cristal e fecha por cima dele, como a garra de um
     * anel. Dois esporões por dentro e um dedo curto por trás encostam no vidro.
     */
    private void pincer(int side, float s, UvRect uv, float[] head) {
        Vector3f c = crystalSpot(head);
        int n = 9;
        Vector3f[] path = new Vector3f[n + 1];
        float[] thick = new float[n + 1];
        for (int k = 0; k <= n; k++) {
            float t = k / (float) n;
            float ang = rad(20F + 141F * t);
            // mais largo na base, e fechando na ponta até quase tocar o vidro
            float reach = 4.1F - 1.75F * t + 0.75F * (float) Math.sin(Math.PI * t);
            path[k] = new Vector3f(c.x + side * (float) Math.sin(ang) * reach, c.y + (float) Math.cos(ang) * reach,
                    c.z + 0.9F * (float) Math.sin(Math.PI * t) - 0.5F * t);
            thick[k] = (1.6F - 1.38F * (float) Math.pow(t, 1.2)) * s;
        }
        curve("Head", path, thick, uv);
        for (int k : new int[]{4, 7}) {
            // esporão: da haste para o cristal
            Vector3f from = path[k], in = new Vector3f(c).sub(from).normalize();
            Vector3f mid = new Vector3f(from).fma(from.distance(c) - 1.75F, in);
            curve("Head", new Vector3f[]{from, mid}, new float[]{thick[k] * 0.72F, 0.12F}, uv);
        }
        Vector3f nape = new Vector3f(side * 0.75F, head[1] + 0.4F, head[5] + 0.1F);
        curve("Head", new Vector3f[]{nape, new Vector3f(side * 1.0F, c.y + 1.9F, c.z + 2.1F), new Vector3f(side * 0.55F, c.y + 0.5F, c.z + 1.75F)},
                new float[]{0.95F * s, 0.62F * s, 0.1F}, uv);
    }

    /** Um tubo de quatro lados que passa por {@code path}, com a grossura de cada ponto; de osso ou do cristal da mutação. */
    private void curve(String part, Vector3f[] path, float[] thick, UvRect uv) {
        Gem gem = gems == null ? null : nextGem();
        for (int k = 0; k < path.length - 1; k++) {
            Matrix4f at = along(path[k], path[k + 1]).rotateZ(rad(45F));
            float len = path[k].distance(path[k + 1]) * (k == path.length - 2 ? 1F : 1.07F);
            float taper = thick[k + 1] / thick[k];
            add(part, gem != null ? gem.piece(at, thick[k] * 1.12F, len, taper) : new Piece(at, thick[k], thick[k], len, uv, Layer.BODY, taper));
        }
    }

    /** O quadro em {@code from} com o +z apontando para {@code to}. */
    static Matrix4f along(Vector3f from, Vector3f to) {
        Vector3f dir = new Vector3f(to).sub(from).normalize();
        Vector3f up = Math.abs(dir.z) > 0.95F ? new Vector3f(0F, -1F, 0F) : new Vector3f(0F, 0F, 1F);
        return new Matrix4f().translate(from).rotateTowards(dir, up);
    }

    static Matrix4f start(Vector3f pos, float yaw, float pitch, float roll) {
        return new Matrix4f().translate(pos).rotateY(rad(yaw)).rotateX(rad(pitch)).rotateZ(rad(roll));
    }

    /**
     * Uma cadeia de segmentos afinando de {@code t0} para {@code t1}; cada segmento vira o quadro em
     * guinada/arfagem/rolagem (graus) antes do próximo. Se {@code frames} não for null, recebe o quadro de cada segmento.
     */
    private void chain(String part, Matrix4f start, int segs, float len, float t0, float t1, float yaw, float pitch, float roll,
                       UvRect uv, boolean glowLast, List<Matrix4f> frames) {
        Matrix4f cur = new Matrix4f(start);
        Gem gem = gems == null ? null : nextGem();
        for (int i = 0; i < segs; i++) {
            float t = segs == 1 ? t0 : t0 + (t1 - t0) * i / (segs - 1F);
            if (frames != null) {
                frames.add(new Matrix4f(cur));
            }
            if (gem != null) {
                // cristal: a cadeia vira um prisma contínuo, de quina para a frente, que fecha num bico
                boolean last = i == segs - 1;
                float next = last ? 0F : t0 + (t1 - t0) * (i + 1) / (segs - 1F);
                add(part, gem.piece(new Matrix4f(cur).rotateZ(rad(45F)), t * 1.12F, last ? len * 1.25F : len, next / t));
                cur = new Matrix4f(cur).translate(0F, 0F, len * 0.9F).rotateY(rad(yaw)).rotateX(rad(pitch)).rotateZ(rad(roll));
                continue;
            }
            add(part, new Piece(new Matrix4f(cur), t, t, len, uv, tip(glowLast && i == segs - 1)));
            cur = new Matrix4f(cur).translate(0F, 0F, len * 0.9F).rotateY(rad(yaw)).rotateX(rad(pitch)).rotateZ(rad(roll));
        }
    }

    // ------------------------------------------------------------------------------------------------ cristais

    /** Um material e um canto da célula dele na textura: cada cristal sai com facetas diferentes. */
    private record Gem(BoneMaterial material, int u, int v) {
        /** Dois texels por unidade do modelo, como um bloco visto de perto. */
        private static final float DENSITY = 2F;

        Piece piece(Matrix4f at, float thick, float length, float taper) {
            int w = Math.max(1, Math.min(4, Math.round(thick * DENSITY)));
            int h = Math.max(1, Math.min(CELL, Math.round(length * DENSITY)));
            return new Piece(at, thick, thick, length, rect(w, h), layer(), taper);
        }

        /** @param w largura de uma face: as quatro usam colunas vizinhas */
        UvRect rect(int w, int h) {
            int col = material.cell() % COLUMNS * CELL + Math.min(u, CELL - Math.min(CELL, w * 4));
            int row = material.cell() / COLUMNS * CELL + Math.min(v, CELL - h);
            return new UvRect(col / SHEET, row / SHEET, (col + w) / SHEET, (row + h) / SHEET);
        }

        Layer layer() {
            return material == BoneMaterial.CRYSTAL ? Layer.GEM_TINTED : Layer.GEM;
        }

        private static final int CELL = 16, COLUMNS = 4;
        private static final float SHEET = CELL * COLUMNS;
    }

    /** O material do próximo cristal (os dois do dragão se alternam). */
    private Gem nextGem() {
        return new Gem(gems[gemCount++ % gems.length], gemRandom.nextInt(16), gemRandom.nextInt(16));
    }

    /** Uma peça reta de osso, na textura do corpo ou na do material cristalizado. */
    private void bone(String part, Matrix4f at, float w, float h, float l, UvRect uv, Layer layer) {
        if (gems == null) {
            add(part, new Piece(at, w, h, l, uv, layer));
        } else {
            Gem gem = nextGem();
            add(part, new Piece(at, w, h, l, gem.rect(Math.max(1, Math.round(h * Gem.DENSITY)), Math.max(1, Math.round(l * Gem.DENSITY))), gem.layer()));
        }
    }

    /** Um cristal: haste que engrossa de leve e fecha num bico, de quina para cima. */
    private void shard(String part, Matrix4f at, float length, float thick) {
        Gem gem = nextGem();
        Matrix4f m = new Matrix4f(at).rotateZ(rad(45F + jitter(gemRandom, 18F)));
        float shaft = length * (0.58F + 0.12F * gemRandom.nextFloat());
        add(part, gem.piece(new Matrix4f(m), thick * 0.86F, shaft, 1.16F));
        add(part, gem.piece(new Matrix4f(m).translate(0F, 0F, shaft), thick, length - shaft, 0F));
        if (gem.material() == BoneMaterial.AMETHYST) {
            // drusa: brotos de ametista abrindo em volta da base, como no bloco de ametista em brotamento
            int buds = 2 + gemRandom.nextInt(2);
            float turn = gemRandom.nextFloat() * 360F;
            for (int k = 0; k < buds; k++) {
                Matrix4f bud = new Matrix4f(at).translate(0F, 0F, length * 0.06F)
                        .rotateZ(rad(turn + k * 360F / buds + jitter(gemRandom, 20F))).rotateX(rad(44F + jitter(gemRandom, 12F)))
                        .rotateZ(rad(45F));
                float l = length * (0.26F + 0.12F * gemRandom.nextFloat());
                add(part, new Gem(BoneMaterial.AMETHYST, gemRandom.nextInt(16), gemRandom.nextInt(16)).piece(bud, thick * 0.5F, l, 0F));
            }
        }
    }

    /** Cristais menores abrindo da base de cada chifre. */
    private void hornCluster(int side, Vector3f anchor, float s) {
        Random r = gemRandom;
        shard("Head", start(new Vector3f(anchor).add(side * 0.5F, 0.7F, -0.5F), side * (52F + jitter(r, 8F)), 14F + jitter(r, 8F), 0F),
                (2.7F + r.nextFloat()) * s, 1.0F * s);
        shard("Head", start(new Vector3f(anchor).add(side * -0.5F, 0.1F, -0.9F), side * (4F + jitter(r, 8F)), 64F + jitter(r, 8F), 0F),
                (2.0F + 0.8F * r.nextFloat()) * s, 0.9F * s);
        shard("Head", start(new Vector3f(anchor).add(side * 0.7F, 1.5F, 0.3F), side * (34F + jitter(r, 8F)), -8F + jitter(r, 8F), 0F),
                (1.7F + 0.6F * r.nextFloat()) * s, 0.75F * s);
    }

    /** No lugar de um espinho do dorso: um cristal alto com dois menores encostados, abertos para os lados. */
    private void spikeCluster(Spike spike) {
        Random r = gemRandom;
        float size = 0.75F + 0.16F * Math.min(5F, spike.length());
        Vector3f at = new Vector3f(0F, spike.y() + 0.35F, spike.z());
        shard(spike.part(), start(at, jitter(r, 9F), 64F + jitter(r, 8F), 0F), 3.7F * size, 1.1F * size);
        for (int side = -1; side <= 1; side += 2) {
            float s = size * (0.75F + 0.35F * r.nextFloat());
            Vector3f foot = new Vector3f(at).add(side * 0.5F * size, 0.1F, jitter(r, 0.5F));
            shard(spike.part(), start(foot, side * (62F + jitter(r, 14F)), 42F + jitter(r, 12F), 0F), 1.9F * s, 0.8F * s);
        }
    }

    /** Três cristais na ponta da cauda, em leque. */
    private void tailCluster() {
        for (int k = -1; k <= 1; k++) {
            Matrix4f f = start(new Vector3f(k * 0.4F, -0.1F, 6.2F), k * 30F, k == 0 ? 10F : 3F, 0F);
            shard("Tail5", f, k == 0 ? 4.4F : 2.8F, k == 0 ? 1.2F : 0.9F);
        }
    }

    // ------------------------------------------------------------------------------------------------ pelos e penas

    /** Juba: tufos no alto e nos lados do pescoço, apontando para trás. */
    private void mane(Random r) {
        String[] necks = {"Neck1", "Neck2", "Neck3"};
        for (int n = 0; n < necks.length; n++) {
            int tufts = 3;
            for (int k = 0; k < tufts; k++) {
                float z = -1.0F - k * (n == 0 ? 1.3F : 2.0F);
                float len = 2.6F - n * 0.45F + r.nextFloat() * 0.5F;
                // topo
                add(necks[n], new Piece(new Matrix4f().translate(jitter(r, 0.3F), -2.0F, z).rotateX(rad(-62F + jitter(r, 8))),
                        2.2F, 0.5F, len, FUR, Layer.BODY));
                // lados
                for (int side = -1; side <= 1; side += 2) {
                    add(necks[n], new Piece(new Matrix4f().translate(side * 1.8F, -0.6F, z)
                            .rotateY(rad(side * 35F)).rotateX(rad(-30F + jitter(r, 10))), 1.6F, 0.4F, len * 0.8F, FUR, Layer.BODY));
                }
            }
        }
    }

    /** Cauda felpuda: tufos cada vez maiores até um pompom na ponta. */
    private void fluffyTail(Random r) {
        String[] tails = {"Tail2", "Tail3", "Tail4", "Tail5"};
        for (int t = 0; t < tails.length; t++) {
            float size = 1.0F + t * 0.45F;
            for (int k = 0; k < 3; k++) {
                float z = 1.5F + k * 2.6F;
                for (int a = 0; a < 4; a++) {
                    float ang = a * 90F + 45F + jitter(r, 15);
                    Matrix4f m = new Matrix4f().translate(0F, 0F, z).rotateZ(rad(ang)).rotateX(rad(-(55F + jitter(r, 10))));
                    add(tails[t], new Piece(m, 1.4F * size, 0.45F, 1.6F * size, FUR, Layer.BODY));
                }
            }
        }
        for (int a = 0; a < 8; a++) {
            Matrix4f m = new Matrix4f().translate(0F, 0F, 7.0F).rotateZ(rad(a * 45F)).rotateX(rad(-35F));
            add("Tail5", new Piece(m, 2.4F, 0.6F, 3.4F, FUR, Layer.BODY));
        }
    }

    /** Crista de penas no alto da cabeça, em leque para trás. */
    private void featherCrest(Anchors a, boolean glow, Random r) {
        for (int k = 0; k < 5; k++) {
            float yaw = (k - 2) * 12F;
            Matrix4f m = new Matrix4f().translate((k - 2) * 0.35F, a.headTopY() + 0.1F, a.headBackZ() - 1.2F)
                    .rotateY(rad(yaw)).rotateX(rad(38F - Math.abs(k - 2) * 6F + jitter(r, 5)));
            float len = 4.6F - Math.abs(k - 2) * 0.8F;
            add("Head", new Piece(m, 1.0F, 0.18F, len, FEATHER, Layer.BODY));
            if (glow) {
                add("Head", new Piece(new Matrix4f(m).translate(0F, 0F, len * 0.75F), 1.02F, 0.2F, len * 0.25F, FEATHER_TIP, Layer.BODY_TIP));
            }
        }
    }

    /** Leque de penas na ponta da cauda, aberto na horizontal. */
    private void tailFan(boolean glow, Random r) {
        int n = 7;
        for (int k = 0; k < n; k++) {
            float yaw = (k - (n - 1) / 2F) * 16F;
            Matrix4f m = new Matrix4f().translate(0F, -0.2F, 6.5F).rotateY(rad(yaw)).rotateX(rad(-4F + jitter(r, 3)));
            float len = 9F - Math.abs(k - 3) * 1.2F;
            add("Tail5", new Piece(m, 1.8F, 0.18F, len, FEATHER, Layer.BODY));
            if (glow) {
                add("Tail5", new Piece(new Matrix4f(m).translate(0F, 0F, len * 0.78F), 1.85F, 0.2F, len * 0.22F, FEATHER_TIP, Layer.BODY_TIP));
            }
        }
    }

    /** Franja de penas ao longo do braço da asa. */
    private void wingFringe(boolean glow, Random r) {
        for (String arm : new String[]{"armL2", "armR2"}) {
            for (int k = 0; k < 6; k++) {
                Matrix4f m = new Matrix4f().translate(0F, 2F + k * 3.0F, 0.6F).rotateX(rad(-95F + jitter(r, 6)));
                float len = 5.5F + k * 0.6F;
                add(arm, new Piece(m, 1.6F, 0.16F, len, FEATHER, Layer.BODY));
                if (glow) {
                    add(arm, new Piece(new Matrix4f(m).translate(0F, 0F, len * 0.8F), 1.65F, 0.18F, len * 0.2F, FEATHER_TIP, Layer.BODY_TIP));
                }
            }
        }
    }

    private static Layer tip(boolean glows) {
        return glows ? Layer.BODY_TIP : Layer.BODY;
    }

    // ------------------------------------------------------------------------------------------------ presas

    /** Presas da mandíbula prognata, saindo para fora da boca: um par grande na ponta e um menor atrás. */
    private void tusks(Anchors a, float degree, Random r) {
        if (a.jaw() == null) {
            return;
        }
        float x = a.jaw()[3] - 0.28F;
        float y = a.jaw()[1] + 0.15F;
        float front = a.jaw()[2];
        for (int side = -1; side <= 1; side += 2) {
            Matrix4f big = start(new Vector3f(side * x, y, front + 0.55F), side * 24F, 84F, 0F);
            chain("Jaw", big, 2, 0.95F + 0.35F * degree, 0.62F, 0.3F, side * -10F, -9F, 0F, HORN, false, null);
            Matrix4f small = start(new Vector3f(side * x, y, front + 1.75F), side * 20F, 82F + jitter(r, 6F), 0F);
            chain("Jaw", small, 1, 0.95F, 0.42F, 0.42F, 0F, 0F, 0F, HORN, false, null);
        }
    }

    // ------------------------------------------------------------------------------------------------ categorias genéticas

    /** Espinho de osso em dois trechos: haste que afina e bico de agulha, curvado {@code bend} graus. */
    private void thorn(String part, Matrix4f at, float len, float thick, float bend) {
        Matrix4f f = new Matrix4f(at).rotateZ(rad(45F));
        float shaft = len * 0.5F;
        add(part, new Piece(new Matrix4f(f), thick, thick, shaft, HORN, Layer.BODY, 0.66F));
        f.translate(0F, 0F, shaft * 0.97F).rotateZ(rad(-45F)).rotateX(rad(bend)).rotateZ(rad(45F));
        add(part, new Piece(f, thick * 0.66F, thick * 0.66F, len - shaft, HORN, Layer.BODY, 0.02F));
    }

    /** Tau em diante: um espinho longo e afiado em cada lugar de espinho do modelo, com um menor de cada lado. */
    private void sharpSpikes(Anchors a) {
        for (Spike s : a.spikes()) {
            float size = 0.7F + 0.16F * Math.min(5F, s.length());
            Vector3f at = new Vector3f(0F, s.y() + 0.5F, s.z());
            thorn(s.part(), start(at, 0F, 50F, 0F), 5.0F * size, 1.05F * size, -16F);
            for (int side = -1; side <= 1; side += 2) {
                thorn(s.part(), start(new Vector3f(at).add(side * 0.75F * size, 0.25F, 0.4F), side * 40F, 30F, 0F), 2.7F * size, 0.7F * size, -10F);
            }
        }
    }

    /** Ômega: a cauda termina numa lança, com farpas dos dois lados até o meio dela. */
    private void lanceTail() {
        thorn("Tail5", start(new Vector3f(0F, 0F, 5.6F), 0F, 0F, 0F), 8.5F, 1.7F, 0F);
        for (int side = -1; side <= 1; side += 2) {
            thorn("Tail5", start(new Vector3f(side * 0.3F, 0F, 6.2F), side * 34F, 0F, 0F), 5.2F, 1.1F, 0F);
            thorn("Tail5", start(new Vector3f(side * 0.3F, 0F, 3.4F), side * 46F, 4F, 0F), 3.8F, 0.95F, 0F);
            thorn("Tail4", start(new Vector3f(side * 0.6F, 0F, 5.4F), side * 50F, 6F, 0F), 3.2F, 0.9F, 0F);
            thorn("Tail4", start(new Vector3f(side * 0.7F, 0F, 2.2F), side * 52F, 8F, 0F), 2.7F, 0.85F, 0F);
        }
    }

    // ------------------------------------------------------------------------------------------------ Deep Dark

    private void deepDark(DragonMorphology m, Anchors a, Random r) {
        wardenTendrils(a, m.keepsClassicHorns() && m.horns().length == 1 && !m.crystalBones() ? 1F : 0.62F, r);
        if (!m.covering().furry() && !m.crystalBones()) {
            for (int i = 0; i < a.spikes().size(); i++) {
                sensor(a.spikes().get(i), i, r);
            }
        }
        if (a.chest() != null) {
            ribcage(a.chest(), r);
        }
    }

    /**
     * Antenas do Warden: uma haste escura que sai da lateral da cabeça, dobra para cima e abre em dedos acesos. Balançam e
     * tremem de vez em quando, como se ouvissem algo.
     */
    private void wardenTendrils(Anchors a, float size, Random r) {
        for (int side = -1; side <= 1; side += 2) {
            Vector3f at = new Vector3f(side < 0 ? a.hornR() : a.hornL()).add(side * 0.35F, size < 1F ? 1.5F : 0.1F, 0.3F);
            int s = side;
            float long1 = 1.7F * size;
            sway("Head", at, 6F, 7F, 5F, 0.07F, side * 1.3F, () -> {
                Matrix4f cur = start(at, s * 62F, 12F, 0F);
                float[] thick = {1.15F, 1.05F, 0.95F, 0.85F, 0.7F};
                for (int i = 0; i < 5; i++) {
                    float t = thick[i] * size;
                    add("Head", new Piece(new Matrix4f(cur), t, t, long1, i < 2 ? SCULK_DARK : i < 4 ? SCULK_MID : SCULK_LIT,
                            i < 3 ? Layer.ATLAS : Layer.ATLAS_GLOW));
                    if (i >= 1) {
                        // dedos curtos para fora e para a frente, com a ponta acesa
                        for (int f = 0; f < 2; f++) {
                            Matrix4f finger = new Matrix4f(cur).translate(0F, 0F, long1 * (0.35F + 0.4F * f))
                                    .rotateY(rad((f == 0 ? 62F : -54F) * s + jitter(r, 8))).rotateX(rad(14F + jitter(r, 10)));
                            float l = (0.95F + 0.3F * r.nextFloat()) * size * (i == 4 ? 0.8F : 1F);
                            add("Head", new Piece(new Matrix4f(finger), 0.6F * size, 0.6F * size, l, SCULK_MID, Layer.ATLAS));
                            add("Head", new Piece(finger.translate(0F, 0F, l * 0.9F), 0.5F * size, 0.5F * size, 0.55F * size, SCULK_LIT, Layer.ATLAS_GLOW));
                        }
                    }
                    cur = new Matrix4f(cur).translate(0F, 0F, long1 * 0.88F).rotateY(rad(s * -13F)).rotateX(rad(i == 0 ? 30F : 17F));
                }
            });
        }
    }

    /** Par de tentáculos de sensor de sculk no lugar de um espinho do dorso, abertos em V e balançando como no bloco. */
    private void sensor(Spike spike, int index, Random r) {
        float size = spike.length() > 2.5F ? 1.25F : 0.9F;
        for (int side = -1; side <= 1; side += 2) {
            Vector3f at = new Vector3f(side * 0.55F, spike.y() - 0.1F, spike.z() + jitter(r, 0.3F));
            int s = side;
            sway(spike.part(), at, 9F, 0F, 11F, 0.11F, index * 0.9F + side, () -> {
                Matrix4f cur = start(at, 0F, 78F, 0F).rotateY(rad(s * 26F));
                add(spike.part(), new Piece(new Matrix4f(cur), 0.75F * size, 0.75F * size, 0.9F * size, SCULK_DARK, Layer.ATLAS));
                cur.translate(0F, 0F, 0.8F * size).rotateX(rad(-12F));
                add(spike.part(), new Piece(new Matrix4f(cur), 0.55F * size, 0.55F * size, 0.8F * size, SCULK_MID, Layer.ATLAS));
                cur.translate(0F, 0F, 0.72F * size).rotateX(rad(-12F));
                add(spike.part(), new Piece(cur, 0.36F * size, 0.36F * size, 0.6F * size, SCULK_LIT, Layer.ATLAS_GLOW));
            });
        }
    }

    /** Caixa torácica aberta no peito: costelas curvas de osso em volta do coração, que pulsa. */
    private void ribcage(float[] chest, Random r) {
        float half = chest[3];
        float bottom = chest[4];
        float front = chest[2] + 0.9F;
        float depth = chest[5] - chest[2] - 1.8F;
        for (int k = 0; k < 4; k++) {
            float z = front + depth * k / 3F;
            float swell = k == 1 || k == 2 ? 1F : 0.85F;
            for (int side = -1; side <= 1; side += 2) {
                // desce pela lateral e fecha por baixo do peito
                Matrix4f cur = new Matrix4f().translate(side * (half - 0.05F), bottom * 0.35F, z).rotateZ(rad(side * -8F)).rotateX(rad(-90F));
                for (int i = 0; i < 5; i++) {
                    float t = (0.72F - i * 0.07F) * swell;
                    add("BodyUpper", new Piece(new Matrix4f(cur), t, t, 1.5F * swell, HORN, Layer.BODY));
                    cur.translate(0F, 0F, 1.36F * swell).rotateY(rad(side * (i == 0 ? -10F : -31F) * -1F));
                }
            }
        }
        Vector3f at = new Vector3f(0F, bottom + 0.15F, front + depth * 0.45F);
        Matrix4f heart = new Matrix4f().translate(at.x, at.y, at.z - 1.15F);
        add("BodyUpper", new Piece(heart, 2.3F, 1.5F, 2.3F, HEART, Layer.ATLAS_GLOW));
    }

    // ------------------------------------------------------------------------------------------------ dragão de água

    /**
     * O dragão de água: chifres de coral no lugar dos do modelo (se não houver mutação de chifre), três brânquias de
     * axolote de cada lado da nuca, uma barbicha de alga balançando no queixo e, no dorso, corais e pepinos-do-mar acesos
     * no lugar dos espinhos, com pepinos-do-mar deitados sobre o tronco. As cores (coral, brânquia) saem da semente.
     */
    private void reef(DragonMorphology m, Anchors a, Random r) {
        int coral = r.nextInt(CORALS.length);
        UvRect[] gill = GILLS[r.nextInt(GILLS.length)];
        if (m.keepsClassicHorns() && !m.crystalBones()) {
            // o coral toma o lugar do chifre clássico (num híbrido, fica junto do outro formato)
            float size = m.hornSize() * (m.horns().length > 1 ? 0.8F : 1F);
            for (int side = -1; side <= 1; side += 2) {
                coralHorn(side, side < 0 ? a.hornR() : a.hornL(), size, CORALS[coral], r);
            }
        }
        axolotlGills(a, gill, r);
        if (a.jaw() != null) {
            kelpBeard(a, r);
        }
        if (!m.covering().furry() && !m.crystalBones()) {
            for (int i = 0; i < a.spikes().size(); i++) {
                Spike spike = a.spikes().get(i);
                if (i % 3 == 1) {
                    seaPickles(spike, r);
                } else {
                    backCoral(spike, CORALS[(coral + 1 + i) % CORALS.length], r);
                }
            }
            if (a.chest() != null) {
                seaCucumbers(a.chest(), r);
            }
        }
    }

    /** Um galho de coral: segmentos que afinam e se curvam; devolve o quadro da ponta. */
    private Matrix4f coralBranch(String part, Matrix4f start, int segs, float len, float t0, float t1, float bendPitch, float bendYaw,
                                 UvRect uv, Random r, List<Matrix4f> joints) {
        Matrix4f cur = new Matrix4f(start);
        for (int i = 0; i < segs; i++) {
            float t = segs == 1 ? t0 : t0 + (t1 - t0) * i / (segs - 1F);
            if (joints != null) {
                joints.add(new Matrix4f(cur));
            }
            add(part, new Piece(new Matrix4f(cur), t, t, len, uv, Layer.ATLAS));
            cur = new Matrix4f(cur).translate(0F, 0F, len * 0.88F).rotateY(rad(bendYaw + jitter(r, 7F))).rotateX(rad(bendPitch + jitter(r, 6F)));
        }
        // ponta arredondada, um pouco mais grossa, como os pólipos dos blocos de coral
        add(part, new Piece(new Matrix4f(cur).translate(0F, 0F, -t1 * 0.2F), t1 * 1.3F, t1 * 1.3F, t1 * 1.2F, uv, Layer.ATLAS));
        return cur;
    }

    /** Chifre de coral ramificado, varrido para trás como o do modelo, com galhos abrindo para fora e para cima. */
    private void coralHorn(int side, Vector3f anchor, float s, UvRect uv, Random r) {
        List<Matrix4f> joints = new ArrayList<>();
        coralBranch("Head", start(anchor, side * (14F + jitter(r, 5F)), 24F + jitter(r, 5F), 0F), 4, 1.35F * s, 0.95F * s, 0.55F * s,
                9F, side * -3F, uv, r, joints);
        for (int i = 1; i < joints.size(); i++) {
            int dir = (i % 2 == 0 ? 1 : -1);
            Matrix4f at = new Matrix4f(joints.get(i)).translate(0F, 0F, 0.6F * s)
                    .rotateY(rad(side * dir * (38F + jitter(r, 10F)))).rotateX(rad(18F + jitter(r, 10F)));
            List<Matrix4f> sub = new ArrayList<>();
            coralBranch("Head", at, 2, 0.85F * s, 0.6F * s, 0.42F * s, 14F, 0F, uv, r, sub);
            if (i == 2) {
                // um raminho no galho do meio
                coralBranch("Head", new Matrix4f(sub.get(1)).rotateY(rad(-side * dir * 40F)).rotateX(rad(10F)), 1, 0.7F * s,
                        0.38F * s, 0.38F * s, 0F, 0F, uv, r, null);
            }
        }
    }

    /** Três hastes de cada lado da nuca, como as do axolote, com franjas finas viradas para trás. Balançam devagar. */
    private void axolotlGills(Anchors a, UvRect[] gill, Random r) {
        float[] head = a.head();
        float halfX = head != null ? head[3] - 0.25F : 1.4F;
        float top = head != null ? head[1] : a.headTopY();
        float bottom = head != null ? head[4] : a.headTopY() + 3F;
        float back = a.headBackZ() - 0.7F;
        float[] pitch = {38F, 8F, -22F};
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 3; k++) {
                Vector3f at = new Vector3f(side * halfX, top + (bottom - top) * (0.2F + 0.3F * k), back - 0.5F * k);
                int s = side;
                int kk = k;
                sway("Head", at, 5F, 9F, 4F, 0.06F, side * 0.8F + k * 1.7F, () -> {
                    Matrix4f cur = start(at, s * (74F + jitter(r, 6F)), pitch[kk] + jitter(r, 5F), 0F);
                    float len = (kk == 1 ? 1.45F : 1.2F);
                    for (int i = 0; i < 3; i++) {
                        float t = 0.5F - i * 0.07F;
                        add("Head", new Piece(new Matrix4f(cur), t, t, len, gill[0], Layer.ATLAS));
                        // franja: filamentos para trás e um pouco para fora, mais curtos na ponta
                        for (int f = 0; f < 3; f++) {
                            Matrix4f fil = new Matrix4f(cur).translate(0F, 0F, len * (0.2F + 0.3F * f))
                                    .rotateY(rad(s * -(78F + jitter(r, 14F)))).rotateX(rad(jitter(r, 25F)));
                            add("Head", new Piece(fil, 0.22F, 0.22F, (0.75F - 0.15F * i) + 0.15F * r.nextFloat(), gill[1], Layer.ATLAS));
                        }
                        cur = new Matrix4f(cur).translate(0F, 0F, len * 0.9F).rotateY(rad(s * -16F)).rotateX(rad(kk == 2 ? -8F : 6F));
                    }
                });
            }
        }
    }

    /** Fitas de alga pendendo do queixo, presas à mandíbula: cada uma balança no seu ritmo, com bolinhas de ar. */
    private void kelpBeard(Anchors a, Random r) {
        float[] jaw = a.jaw();
        float half = Math.max(0.5F, jaw[3] - 0.45F);
        int strands = 4 + r.nextInt(3);
        for (int k = 0; k < strands; k++) {
            float u = strands == 1 ? 0.5F : k / (strands - 1F);
            Vector3f at = new Vector3f((u * 2F - 1F) * half, jaw[4] - 0.1F, jaw[2] + 0.7F + 1.8F * r.nextFloat());
            int segs = 3 + r.nextInt(3);
            sway("Jaw", at, 12F, 7F, 9F, 0.05F + 0.02F * r.nextFloat(), k * 1.3F, () -> {
                Matrix4f cur = start(at, jitter(r, 20F), -82F + jitter(r, 10F), jitter(r, 30F));
                for (int i = 0; i < segs; i++) {
                    float w = 0.72F - i * 0.07F;
                    add("Jaw", new Piece(new Matrix4f(cur), w, 0.16F, 0.95F, i % 2 == 0 ? KELP_DARK : KELP, Layer.ATLAS));
                    if (i < segs - 1 && r.nextInt(2) == 0) {
                        // bexiga de ar da alga, presa na lateral
                        add("Jaw", new Piece(new Matrix4f(cur).translate((r.nextBoolean() ? 1 : -1) * w * 0.55F, 0F, 0.7F), 0.36F, 0.36F, 0.36F, KELP, Layer.ATLAS));
                    }
                    cur = new Matrix4f(cur).translate(0F, 0F, 0.88F).rotateX(rad(jitter(r, 14F))).rotateZ(rad(jitter(r, 25F)));
                }
            });
        }
    }

    /** No lugar de um espinho: um coral ramificado crescendo do dorso. */
    private void backCoral(Spike spike, UvRect uv, Random r) {
        float size = 0.6F + 0.14F * Math.min(5F, spike.length());
        Vector3f at = new Vector3f(jitter(r, 0.25F), spike.y() + 0.2F, spike.z() + jitter(r, 0.3F));
        List<Matrix4f> joints = new ArrayList<>();
        coralBranch(spike.part(), start(at, jitter(r, 30F), 72F + jitter(r, 10F), 0F), 3, 1.0F * size, 0.8F * size, 0.5F * size, -8F, 0F, uv, r, joints);
        for (int i = 1; i < joints.size(); i++) {
            int dir = i % 2 == 0 ? 1 : -1;
            coralBranch(spike.part(), new Matrix4f(joints.get(i)).translate(0F, 0F, 0.5F * size).rotateY(rad(dir * (40F + jitter(r, 12F))))
                    .rotateX(rad(-14F)), 2, 0.7F * size, 0.5F * size, 0.36F * size, -10F, 0F, uv, r, null);
        }
    }

    /** No lugar de um espinho: de um a quatro pepinos-do-mar em pé, com a ponta acesa como no jogo. */
    private void seaPickles(Spike spike, Random r) {
        float size = 0.75F + 0.1F * Math.min(4F, spike.length());
        int count = 1 + r.nextInt(4);
        for (int k = 0; k < count; k++) {
            float ang = k * 2.4F + r.nextFloat();
            float dist = count == 1 ? 0F : 0.55F * size;
            Vector3f at = new Vector3f((float) Math.cos(ang) * dist, spike.y() + 0.25F, spike.z() + (float) Math.sin(ang) * dist);
            float h = (0.9F + 0.35F * r.nextFloat()) * size;
            Matrix4f body = start(at, jitter(r, 40F), 90F + jitter(r, 8F), 0F);
            add(spike.part(), new Piece(new Matrix4f(body), 0.62F * size, 0.62F * size, h, PICKLE, Layer.ATLAS));
            add(spike.part(), new Piece(body.translate(0F, 0F, h), 0.4F * size, 0.4F * size, 0.22F * size, PICKLE_TOP, Layer.ATLAS_GLOW));
        }
    }

    /** Um ou dois pepinos-do-mar deitados ao longo do tronco, fora da linha dos espinhos. */
    private void seaCucumbers(float[] chest, Random r) {
        int count = 1 + r.nextInt(2);
        float depth = chest[5] - chest[2];
        for (int k = 0; k < count; k++) {
            int side = (k == 0) == r.nextBoolean() ? 1 : -1;
            Vector3f at = new Vector3f(side * (0.9F + 0.4F * r.nextFloat()), chest[1] - 0.2F, chest[2] + depth * (0.2F + 0.45F * r.nextFloat()));
            Matrix4f cur = start(at, side * (8F + jitter(r, 14F)), jitter(r, 4F), 0F);
            float[] w = {0.75F, 0.95F, 0.85F, 0.55F};
            for (int i = 0; i < w.length; i++) {
                add("BodyUpper", new Piece(new Matrix4f(cur), w[i], w[i] * 0.8F, 0.7F, CUCUMBER, Layer.ATLAS));
                if (i == 1 || i == 2) {
                    // papilas pontudas no dorso dele
                    add("BodyUpper", new Piece(new Matrix4f(cur).translate(jitter(r, 0.2F), -w[i] * 0.45F, 0.35F).rotateX(rad(80F)),
                            0.18F, 0.18F, 0.3F, CUCUMBER_SPOT, Layer.ATLAS));
                }
                cur = new Matrix4f(cur).translate(0F, 0F, 0.62F).rotateY(rad(side * jitter(r, 12F))).rotateX(rad(jitter(r, 6F)));
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ dragão de veneno

    /** Textura dos fungos (32x32, já colorida): chapéus vermelho e marrom, haste, musgo, musgo pendente e lamelas acesas. */
    private static final UvRect RED_CAP = UvRect.atlas(0F, 0F, 8F, 8F);
    private static final UvRect RED_CAP_TOP = UvRect.atlas(8F, 0F, 16F, 8F);
    private static final UvRect BROWN_CAP = UvRect.atlas(16F, 0F, 24F, 8F);
    private static final UvRect BROWN_CAP_TOP = UvRect.atlas(24F, 0F, 32F, 8F);
    private static final UvRect STEM = UvRect.atlas(0F, 8F, 4F, 16F);
    private static final UvRect MOSS = UvRect.atlas(4F, 8F, 12F, 16F);
    private static final UvRect MOSS_DARK = UvRect.atlas(12F, 8F, 20F, 16F);
    private static final UvRect MOSS_HANGING = UvRect.atlas(20F, 8F, 24F, 20F);
    private static final UvRect GILLS_LIT = UvRect.atlas(24F, 8F, 28F, 16F);

    /**
     * O dragão de veneno: cogumelos vermelhos e marrons brotando do dorso, do pescoço e da cauda (com um tapete de musgo
     * na base e lamelas verdes acesas por baixo do chapéu, que pulsam com as veias), e musgo envolvendo os ossos das asas,
     * com fiapos pendurados que balançam.
     */
    private void fungus(DragonMorphology m, Anchors a, Random r) {
        for (String part : new String[]{"Neck1", "Neck2", "Tail1", "Tail2", "Tail3", "BodyLower"}) {
            float[] b = a.part(part);
            if (b == null || longAxis(b) != 2) {
                continue;
            }
            int count = part.startsWith("Tail3") ? 1 : 1 + r.nextInt(2);
            for (int k = 0; k < count; k++) {
                float u = 0.2F + 0.6F * r.nextFloat();
                float side = (r.nextFloat() * 2F - 1F) * (b[3] - b[0]) * 0.32F;
                Vector3f at = new Vector3f((b[0] + b[3]) / 2F + side, b[1] + 0.05F, b[2] + (b[5] - b[2]) * u);
                mushroomCluster(part, at, 1.7F + 0.7F * r.nextFloat(), side * 12F, r);
            }
        }
        if (a.chest() != null) {
            // entre os espinhos do dorso, um pouco para o lado
            int done = 0;
            for (int i = 0; i < a.spikes().size() && done < 3; i++) {
                Spike spike = a.spikes().get(i);
                if (!spike.part().equals("BodyUpper") || r.nextInt(3) == 0) {
                    continue;
                }
                float side = r.nextBoolean() ? 1F : -1F;
                Vector3f at = new Vector3f(side * (0.8F + 0.5F * r.nextFloat()), spike.y() + 0.35F, spike.z() + jitter(r, 0.6F));
                mushroomCluster(spike.part(), at, 2.0F + 0.6F * r.nextFloat(), side * 18F, r);
                done++;
            }
        }
        if (a.head() != null) {
            // um cogumelinho atrás do chifre
            float[] h = a.head();
            float side = r.nextBoolean() ? 1F : -1F;
            mushroom("Head", new Vector3f(side * (h[3] - 0.7F), h[1] + 0.05F, h[5] - 1.6F), 1.3F, side * 25F, r.nextBoolean(), r);
        }
        for (String arm : new String[]{"armL1", "armL2", "armR1", "armR2"}) {
            float[] b = a.part(arm);
            if (b != null) {
                mossSleeves(arm, b, r);
            }
        }
    }

    /** Um a três cogumelos juntos sobre um tapete de musgo. */
    private void mushroomCluster(String part, Vector3f at, float size, float lean, Random r) {
        add(part, new Piece(start(new Vector3f(at).add(0F, 0.1F, -0.8F * size), 0F, 0F, 0F), 1.9F * size, 0.3F, 1.6F * size, MOSS, Layer.ATLAS));
        boolean red = r.nextInt(5) < 3;
        int count = 1 + r.nextInt(3);
        for (int k = 0; k < count; k++) {
            float s = size * (k == 0 ? 1F : 0.55F + 0.2F * r.nextFloat());
            Vector3f p = k == 0 ? at : new Vector3f(at).add(jitter(r, 0.7F * size), 0F, jitter(r, 0.7F * size));
            mushroom(part, p, s, lean + jitter(r, 12F), k == 0 ? red : r.nextBoolean() == red, r);
        }
    }

    /**
     * Um cogumelo em pé (para cima é -y): haste clara e chapéu. O vermelho tem o chapéu em cúpula com pintas brancas; o
     * marrom, chato e largo. Por baixo do chapéu, lamelas que brilham.
     */
    private void mushroom(String part, Vector3f at, float s, float lean, boolean red, Random r) {
        float stem = (red ? 0.8F : 0.95F) * s;
        Matrix4f f = start(at, jitter(r, 30F), 90F + lean * 0.6F, lean);
        add(part, new Piece(new Matrix4f(f), 0.38F * s, 0.38F * s, stem, STEM, Layer.ATLAS));
        Matrix4f cap = new Matrix4f(f).translate(0F, 0F, stem * 0.92F);
        if (red) {
            add(part, new Piece(new Matrix4f(cap), 1.3F * s, 1.3F * s, 0.55F * s, RED_CAP, Layer.ATLAS));
            add(part, new Piece(new Matrix4f(cap).translate(0F, 0F, 0.5F * s), 0.85F * s, 0.85F * s, 0.3F * s, RED_CAP_TOP, Layer.ATLAS));
        } else {
            add(part, new Piece(new Matrix4f(cap), 1.75F * s, 1.75F * s, 0.32F * s, BROWN_CAP, Layer.ATLAS));
            add(part, new Piece(new Matrix4f(cap).translate(0F, 0F, 0.3F * s), 1.2F * s, 1.2F * s, 0.12F * s, BROWN_CAP_TOP, Layer.ATLAS));
        }
        add(part, new Piece(new Matrix4f(cap).translate(0F, 0F, -0.06F), (red ? 1.15F : 1.6F) * s, (red ? 1.15F : 1.6F) * s, 0.08F, GILLS_LIT,
                Layer.ATLAS_GLOW));
    }

    /** Musgo envolvendo um osso da asa em dois ou três trechos, com tufos para fora e fiapos pendurados. */
    private void mossSleeves(String part, float[] b, Random r) {
        int axis = longAxis(b);
        int sleeves = 2 + r.nextInt(2);
        for (int k = 0; k < sleeves; k++) {
            float u = (k + 0.3F + 0.4F * r.nextFloat()) / sleeves;
            Matrix4f ring = ringFrame(b, axis, u);
            float[] half = ringHalf(b, axis);
            float len = 1.2F + 0.9F * r.nextFloat();
            add(part, new Piece(new Matrix4f(ring).translate(0F, 0F, -len / 2F), half[0] * 2F + 0.45F, half[1] * 2F + 0.45F, len,
                    k % 2 == 0 ? MOSS : MOSS_DARK, Layer.ATLAS));
            for (int t = 0; t < 4; t++) {
                float ang = t * 1.57F + r.nextFloat();
                float rx = (float) Math.cos(ang) * (half[0] + 0.2F), ry = (float) Math.sin(ang) * (half[1] + 0.2F);
                add(part, new Piece(new Matrix4f(ring).translate(rx, ry, jitter(r, len * 0.4F)).rotateZ(ang).rotateY(rad(90F)),
                        0.5F, 0.5F, 0.35F + 0.3F * r.nextFloat(), MOSS, Layer.ATLAS));
            }
            // fiapos de musgo pendurados, balançando com o vento do voo
            int strands = 1 + r.nextInt(3);
            for (int s = 0; s < strands; s++) {
                Vector3f off = new Vector3f(jitter(r, half[0]), half[1] + 0.2F, jitter(r, len * 0.4F));
                Vector3f pivot = new Matrix4f(ring).transformPosition(new Vector3f(off));
                Matrix4f hang = new Matrix4f(ring).translate(off).rotateX(rad(-90F));
                int segs = 2 + r.nextInt(3);
                sway(part, pivot, 14F, 6F, 12F, 0.06F + 0.03F * r.nextFloat(), s * 1.7F + k, () -> {
                    Matrix4f cur = new Matrix4f(hang);
                    for (int i = 0; i < segs; i++) {
                        add(part, new Piece(new Matrix4f(cur), 0.5F - i * 0.08F, 0.14F, 0.8F, MOSS_HANGING, Layer.ATLAS));
                        cur.translate(0F, 0F, 0.72F).rotateX(rad(jitter(r, 12F))).rotateZ(rad(jitter(r, 20F)));
                    }
                });
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ dragão de bactéria

    /**
     * Textura das algemas e enfeites (32x32, já colorida): metal rosado, borda polida, elo, elo partido, coração esmaltado,
     * pérola acesa, base rosada, pétala (ponta e base), cílio e véu (ponta e base).
     */
    private static final UvRect IRON = UvRect.atlas(0F, 0F, 8F, 8F);
    private static final UvRect IRON_EDGE = UvRect.atlas(8F, 0F, 16F, 8F);
    private static final UvRect LINK = UvRect.atlas(16F, 0F, 20F, 8F);
    private static final UvRect RUST = UvRect.atlas(20F, 0F, 24F, 8F);
    private static final UvRect LOCK = UvRect.atlas(24F, 0F, 32F, 8F);
    private static final UvRect PUSTULE = UvRect.atlas(0F, 8F, 8F, 16F);
    private static final UvRect INFLAMED = UvRect.atlas(8F, 8F, 16F, 16F);
    private static final UvRect PETAL_TIP = UvRect.atlas(0F, 16F, 8F, 24F);
    private static final UvRect PETAL_BASE = UvRect.atlas(0F, 24F, 8F, 32F);
    private static final UvRect LASH = UvRect.atlas(16F, 8F, 20F, 16F);
    private static final UvRect VEIL_TIP = UvRect.atlas(8F, 16F, 16F, 24F);
    private static final UvRect VEIL_BASE = UvRect.atlas(8F, 24F, 16F, 32F);

    /**
     * O dragão de bactéria: uma dama acorrentada. Cílios compridos, chifres finos varridos para trás, uma gola de pétalas na
     * nuca e um véu na ponta da cauda; no pescoço, na cauda e nos braços das asas, algemas de metal rosado com um pedaço de
     * corrente partida e uma fechadura em forma de coração, que bate com as veias; e pérolas acesas no dorso.
     */
    private void shackles(DragonMorphology m, Anchors a, Random r) {
        String[][] cuffs = {{"Neck2", "0.5"}, {"Tail1", "0.4"}, {"armL1", "0.55"}, {"armR1", "0.55"}};
        for (String[] c : cuffs) {
            float[] b = a.part(c[0]);
            if (b != null) {
                cuff(c[0], b, Float.parseFloat(c[1]), r);
            }
        }
        for (String part : new String[]{"Neck1", "Neck2", "Tail1", "Tail2", "Tail3", "BodyLower"}) {
            float[] b = a.part(part);
            if (b == null || longAxis(b) != 2) {
                continue;
            }
            int count = 1 + r.nextInt(2);
            for (int k = 0; k < count; k++) {
                float u = 0.15F + 0.7F * r.nextFloat();
                float x = (b[0] + b[3]) / 2F + (r.nextFloat() * 2F - 1F) * (b[3] - b[0]) * 0.4F;
                pustule(part, new Vector3f(x, b[1] + 0.05F, b[2] + (b[5] - b[2]) * u), 0.9F + 0.5F * r.nextFloat(), r);
            }
        }
        if (a.chest() != null) {
            float[] c = a.chest();
            int count = 3 + r.nextInt(2);
            for (int k = 0; k < count; k++) {
                float x = (r.nextFloat() * 2F - 1F) * c[3] * 0.75F;
                pustule("BodyUpper", new Vector3f(x, c[1] + 0.05F, c[2] + (c[5] - c[2]) * (0.15F + 0.7F * r.nextFloat())), 1.0F + 0.5F * r.nextFloat(), r);
            }
        }
        if (a.head() != null) {
            lashes(a.head());
            ruff(a.head(), r);
            if (m.keepsClassicHorns() && !m.crystalBones()) {
                ladyHorns(m, a, r);
            }
        }
        veil(r);
    }

    /** Quatro cílios de cada lado, em dois segmentos que se curvam para cima; os de trás, mais compridos. */
    private void lashes(float[] head) {
        float y = head[1] + 0.8F;
        float z = head[2] + 0.35F;
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 4; k++) {
                float grow = 0.85F + k * 0.2F;
                Matrix4f lash = start(new Vector3f(side * (head[3] - 0.05F), y - k * 0.05F, z + k * 0.42F), side * (80F - k * 13F), 16F + k * 5F, 0F);
                add("Head", new Piece(new Matrix4f(lash), 0.36F, 0.24F, 0.7F * grow, LASH, Layer.ATLAS, 0.85F));
                lash.translate(0F, 0F, 0.64F * grow).rotateX(rad(44F));
                add("Head", new Piece(lash, 0.3F, 0.2F, 0.85F * grow, LASH, Layer.ATLAS, 0.25F));
            }
        }
    }

    /** Dois pares de chifres finos, varridos para trás em curva, com um anel de metal rosado no par de cima. */
    private void ladyHorns(DragonMorphology m, Anchors a, Random r) {
        float s = 0.8F + 0.4F * m.hornSize();
        for (int side = -1; side <= 1; side += 2) {
            Vector3f at = new Vector3f(side < 0 ? a.hornR() : a.hornL());
            List<Matrix4f> frames = new ArrayList<>();
            chain("Head", start(new Vector3f(at).add(side * -0.1F, 0.1F, 0.1F), side * 20F, 46F, 0F), 7, 1.25F * s, 0.72F, 0.2F, side * -5F, -11F, 0F,
                    HORN, false, frames);
            add("Head", new Piece(new Matrix4f(frames.get(1)).translate(0F, 0F, 0.35F), 0.98F, 0.98F, 0.4F, IRON_EDGE, Layer.ATLAS));
            chain("Head", start(new Vector3f(at).add(side * 0.25F, 1.3F, 0.3F), side * 32F, 12F, 0F), 4, 0.95F * s, 0.5F, 0.16F, side * -7F, 7F, 0F,
                    HORN, false, null);
        }
    }

    /** Gola de pétalas em volta da nuca, aberta embaixo: uma fileira grande e, na frente dela, uma menor. */
    private void ruff(float[] head, Random r) {
        for (int row = 0; row < 2; row++) {
            int n = row == 0 ? 11 : 8;
            float size = row == 0 ? 1F : 0.66F;
            for (int k = 0; k < n; k++) {
                float ang = -90F + (k - (n - 1) / 2F) * (row == 0 ? 25F : 31F);
                float c = (float) Math.cos(rad(ang)), q = (float) Math.sin(rad(ang));
                Vector3f at = new Vector3f(c * (head[3] - 0.35F), -0.1F + q * (head[3] - 0.25F), head[5] - 0.35F - row * 0.55F);
                float lean = 50F - row * 12F + jitter(r, 5F);
                float len = (1.75F + 0.35F * r.nextFloat()) * size;
                sway("Head", at, 2.5F, 2.5F, 2F, 0.05F, k * 0.8F + row * 2F, () -> {
                    Matrix4f petal = new Matrix4f().translate(at).rotateZ(rad(ang)).rotateY(rad(lean));
                    add("Head", new Piece(new Matrix4f(petal), 0.16F, 0.85F * size, len, PETAL_BASE, Layer.ATLAS, 1.6F));
                    petal.translate(0F, 0F, len * 0.97F).rotateY(rad(-16F));
                    add("Head", new Piece(petal, 0.24F, 1.36F * size, len * 0.8F, PETAL_TIP, Layer.ATLAS, 0.22F));
                });
            }
        }
    }

    /** Véu na ponta da cauda: cinco fitas largas em leque, em três segmentos, que ondulam uma depois da outra. */
    private void veil(Random r) {
        for (int k = 0; k < 5; k++) {
            float off = k - 2F;
            Vector3f at = new Vector3f(off * 0.12F, 0F, 6.2F);
            float len = 3.1F - Math.abs(off) * 0.35F;
            sway("Tail5", at, 7F, 9F, 5F, 0.045F, k * 0.9F, () -> {
                Matrix4f cur = start(at, off * 17F, 6F - Math.abs(off) * 5F, off * 8F);
                add("Tail5", new Piece(new Matrix4f(cur), 0.8F, 0.14F, len, VEIL_BASE, Layer.ATLAS, 2.1F));
                cur.translate(0F, 0F, len * 0.98F).rotateX(rad(-9F));
                add("Tail5", new Piece(new Matrix4f(cur), 1.68F, 0.29F, len * 0.8F, PETAL_TIP, Layer.ATLAS, 1.05F));
                cur.translate(0F, 0F, len * 0.78F).rotateX(rad(-9F + jitter(r, 6F)));
                add("Tail5", new Piece(cur, 1.76F, 0.3F, len * 0.95F, VEIL_TIP, Layer.ATLAS, 0.1F));
            });
        }
    }

    /** Pérola: uma bolha de cultura acesa sobre uma base rosada (para cima é -y), às vezes com uma menor do lado. */
    private void pustule(String part, Vector3f at, float s, Random r) {
        add(part, new Piece(start(new Vector3f(at).add(0F, 0.05F, -0.5F * s), 0F, 0F, 0F), 1.0F * s, 0.2F, 1.0F * s, INFLAMED, Layer.ATLAS));
        Matrix4f up = start(at, jitter(r, 20F), 90F + jitter(r, 12F), 0F);
        add(part, new Piece(new Matrix4f(up), 0.7F * s, 0.7F * s, 0.5F * s, PUSTULE, Layer.ATLAS_GLOW));
        add(part, new Piece(new Matrix4f(up).translate(0F, 0F, 0.45F * s), 0.45F * s, 0.45F * s, 0.16F * s, PUSTULE, Layer.ATLAS_GLOW));
        if (r.nextBoolean()) {
            add(part, new Piece(start(new Vector3f(at).add(jitter(r, 0.6F * s), 0F, jitter(r, 0.6F * s)), 0F, 90F, 0F), 0.38F * s, 0.38F * s,
                    0.3F * s, PUSTULE, Layer.ATLAS_GLOW));
        }
    }

    /** Algema: aro de quatro barras em volta da parte, coração na frente e um pedaço de corrente partida pendurado. */
    private void cuff(String part, float[] b, float u, Random r) {
        int axis = longAxis(b);
        Matrix4f ring = ringFrame(b, axis, u);
        float[] half = ringHalf(b, axis);
        float t = 0.38F, w = 1.15F, gap = 0.12F;
        float hx = half[0] + gap, hy = half[1] + gap;
        add(part, new Piece(new Matrix4f(ring).translate(0F, -(hy + t / 2F), -w / 2F), (hx + t) * 2F, t, w, IRON, Layer.ATLAS));
        add(part, new Piece(new Matrix4f(ring).translate(0F, hy + t / 2F, -w / 2F), (hx + t) * 2F, t, w, IRON, Layer.ATLAS));
        add(part, new Piece(new Matrix4f(ring).translate(-(hx + t / 2F), 0F, -w / 2F), t, hy * 2F, w, IRON_EDGE, Layer.ATLAS));
        add(part, new Piece(new Matrix4f(ring).translate(hx + t / 2F, 0F, -w / 2F), t, hy * 2F, w, IRON_EDGE, Layer.ATLAS));
        // coração pendurado embaixo do aro: um losango e dois lóbulos nas quinas de cima
        float s = part.startsWith("arm") ? 0.7F : 1F;
        Matrix4f heart = new Matrix4f(ring).translate(0F, hy + t + 0.75F * s, -w / 2F - 0.35F).rotateZ(rad(45F));
        add(part, new Piece(new Matrix4f(heart), 1.0F * s, 1.0F * s, 0.45F, LOCK, Layer.ATLAS_GLOW));
        add(part, new Piece(new Matrix4f(heart).translate(-0.68F * s, 0F, 0F), 0.4F * s, 0.8F * s, 0.45F, LOCK, Layer.ATLAS_GLOW));
        add(part, new Piece(new Matrix4f(heart).translate(0F, -0.68F * s, 0F), 0.8F * s, 0.4F * s, 0.45F, LOCK, Layer.ATLAS_GLOW));
        // corrente partida: pende do aro (para baixo do aro é +y) e balança
        Vector3f pivot = new Matrix4f(ring).transformPosition(new Vector3f(0F, hy + t + 0.1F, 0.3F));
        Matrix4f hang = new Matrix4f(ring).translate(0F, hy + t + 0.1F, 0.3F).rotateX(rad(-90F));
        int links = 3 + r.nextInt(3);
        sway(part, pivot, 16F, 8F, 14F, 0.07F + 0.02F * r.nextFloat(), u * 9F, () -> chainLinks(part, hang, links, r));
        if (part.startsWith("arm")) {
            // no braço, um segundo toco de corrente partida, mais curto
            Vector3f p2 = new Matrix4f(ring).transformPosition(new Vector3f(hx + t, 0F, 0F));
            Matrix4f h2 = new Matrix4f(ring).translate(hx + t, 0F, 0F).rotateY(rad(90F));
            sway(part, p2, 12F, 12F, 8F, 0.08F, u * 5F, () -> chainLinks(part, h2, 2, r));
        }
    }

    /** Elos de corrente ao longo de +z, alternando de plano; o último está partido (só um lado e um pedaço do outro). */
    private void chainLinks(String part, Matrix4f start, int links, Random r) {
        float len = 1.25F, wide = 0.75F, bar = 0.2F;
        Matrix4f cur = new Matrix4f(start);
        for (int i = 0; i < links; i++) {
            Matrix4f link = new Matrix4f(cur).rotateZ(rad(i % 2 == 0 ? 0F : 90F) + rad(jitter(r, 8F)));
            boolean broken = i == links - 1;
            UvRect uv = broken ? RUST : LINK;
            add(part, new Piece(new Matrix4f(link).translate(-(wide - bar) / 2F, 0F, 0F), bar, bar, len, uv, Layer.ATLAS));
            add(part, new Piece(new Matrix4f(link), wide, bar, bar, uv, Layer.ATLAS));
            if (broken) {
                // o outro lado quebrou no meio, entortado para fora
                add(part, new Piece(new Matrix4f(link).translate((wide - bar) / 2F, 0F, 0F).rotateY(rad(14F)), bar, bar, len * 0.42F, RUST, Layer.ATLAS));
            } else {
                add(part, new Piece(new Matrix4f(link).translate((wide - bar) / 2F, 0F, 0F), bar, bar, len, uv, Layer.ATLAS));
                add(part, new Piece(new Matrix4f(link).translate(0F, 0F, len - bar), wide, bar, bar, uv, Layer.ATLAS));
            }
            cur.translate(0F, 0F, len - bar * 1.6F).rotateX(rad(jitter(r, 10F)));
        }
    }

    // ------------------------------------------------------------------------------------------------ dragão fantasma

    /** Textura de dentro do fantasma (32x32, já colorida): osso, osso escuro, alma e chama da alma. */
    private static final UvRect BONE_PALE = UvRect.atlas(0F, 0F, 8F, 8F);
    private static final UvRect BONE_DARK = UvRect.atlas(8F, 0F, 16F, 8F);
    private static final UvRect SOUL = UvRect.atlas(16F, 0F, 32F, 16F);
    private static final UvRect SOUL_FLAME = UvRect.atlas(0F, 8F, 8F, 24F);

    /**
     * O dragão fantasma. As peças de atlas ficam por dentro do corpo translúcido: espinha, costelas, crânio, ossos dos
     * membros e a alma acesa no peito, que pulsa. As de corpo são os farrapos de ectoplasma que pendem das asas, da barriga
     * e da cauda, e a chama que escorre da nuca; usam a textura das asas, então saem na cor e na transparência do dragão.
     */
    private void spectral(Anchors a, Random r) {
        for (String part : new String[]{"Neck1", "Neck2", "Neck3", "BodyLower", "Tail1", "Tail2", "Tail3", "Tail4", "Tail5"}) {
            float[] b = a.part(part);
            if (b != null) {
                vertebrae(part, b);
            }
        }
        if (a.part("BodyLower") != null) {
            ribs("BodyLower", a.part("BodyLower"), 3, 0.7F);
        }
        if (a.chest() != null) {
            float[] c = a.chest();
            vertebrae("BodyUpper", c);
            ribs("BodyUpper", c, 4, 0.76F);
            Vector3f at = new Vector3f(0F, (c[1] + c[4]) / 2F + 0.4F, (c[2] + c[5]) / 2F);
            add("BodyUpper", new Piece(start(new Vector3f(at).add(0F, 0F, -0.95F), 0F, 0F, 0F), 1.9F, 1.9F, 1.9F, SOUL, Layer.ATLAS_GLOW));
            for (int k = 0; k < 4; k++) {
                // línguas de fogo da alma, cada uma no seu tempo
                float yaw = k * 90F + 45F;
                sway("BodyUpper", at, 10F, 16F, 10F, 0.13F, k * 1.9F, () -> {
                    Matrix4f tongue = start(at, yaw, 62F, 0F).translate(0F, 0F, 0.6F);
                    add("BodyUpper", new Piece(new Matrix4f(tongue), 0.8F, 0.8F, 1.0F, SOUL_FLAME, Layer.ATLAS_GLOW, 0.65F));
                    tongue.translate(0F, 0F, 0.95F).rotateX(rad(18F));
                    add("BodyUpper", new Piece(tongue, 0.52F, 0.52F, 0.8F, SOUL_FLAME, Layer.ATLAS_GLOW, 0.1F));
                });
            }
            // farrapos da barriga
            for (int k = 0; k < 6; k++) {
                float side = k % 2 == 0 ? 1F : -1F;
                Vector3f p = new Vector3f(side * (c[3] - 0.7F - 0.6F * r.nextFloat()), c[4] - 0.1F, c[2] + 1F + (c[5] - c[2] - 1.5F) * (k / 2) / 2F);
                rag("BodyUpper", p, start(p, side * 20F + jitter(r, 25F), -86F, 0F), 3, 1.35F, 1.5F, k * 1.1F, r);
            }
        }
        if (a.head() != null) {
            float[] h = a.head();
            float cy = (h[1] + h[4]) / 2F;
            add("Head", new Piece(start(new Vector3f(0F, cy - 0.15F, h[2] + 0.4F), 0F, 0F, 0F), (h[3] - h[0]) * 0.62F, (h[4] - h[1]) * 0.6F,
                    (h[5] - h[2]) * 0.8F, BONE_PALE, Layer.ATLAS));
            add("Head", new Piece(start(new Vector3f(0F, cy - 0.35F, h[2] - 4.2F), 0F, 0F, 0F), 1.4F, 0.9F, 4.6F, BONE_PALE, Layer.ATLAS));
            // chama que escorre da nuca para trás
            for (int k = 0; k < 5; k++) {
                float off = k - 2F;
                Vector3f p = new Vector3f(off * 0.7F, h[1] + 0.25F + Math.abs(off) * 0.35F, h[5] - 0.5F);
                rag("Head", p, start(p, off * 13F, 24F - Math.abs(off) * 7F, off * 15F), 3, 1.15F, 1.35F, k * 1.4F, r);
            }
        }
        for (String arm : new String[]{"armL1", "armL2", "armR1", "armR2", "ThighL", "ThighR", "LegL", "LegR"}) {
            float[] b = a.part(arm);
            if (b == null) {
                continue;
            }
            int axis = longAxis(b);
            float[] half = ringHalf(b, axis);
            float len = b[axis + 3] - b[axis];
            float t = Math.min(half[0], half[1]) * 0.8F;
            Matrix4f bone = ringFrame(b, axis, 0.04F);
            add(arm, new Piece(bone, t, t, len * 0.92F, BONE_PALE, Layer.ATLAS));
            if (arm.startsWith("arm")) {
                int strips = arm.endsWith("2") ? 4 : 2;
                for (int k = 0; k < strips; k++) {
                    Matrix4f ring = ringFrame(b, axis, (k + 0.5F + jitter(r, 0.25F)) / strips);
                    Vector3f off = new Vector3f(jitter(r, half[0] * 0.5F), half[1] * 0.9F, 0F);
                    Vector3f pivot = new Matrix4f(ring).transformPosition(new Vector3f(off));
                    rag(arm, pivot, new Matrix4f(ring).translate(off).rotateX(rad(-90F)), 3, 1.1F, 1.7F, k * 1.3F, r);
                }
            }
        }
        // ponta da cauda se desfazendo em fitas
        for (int k = 0; k < 4; k++) {
            float ang = k * 90F + 45F;
            Vector3f p = new Vector3f((float) Math.cos(rad(ang)) * 0.35F, (float) Math.sin(rad(ang)) * 0.35F, 7.2F);
            rag("Tail5", p, start(p, (float) Math.cos(rad(ang)) * 16F, (float) Math.sin(rad(ang)) * -14F, jitter(r, 40F)), 4, 1.0F, 2.0F, k * 1.6F, r);
        }
    }

    /** Vértebras ao longo do meio da parte, com o espinho para cima, ligadas por um osso fino. */
    private void vertebrae(String part, float[] b) {
        if (longAxis(b) != 2 && !part.startsWith("Body") && !part.startsWith("Neck")) {
            return;
        }
        float cx = (b[0] + b[3]) / 2F, cy = b[1] + (b[4] - b[1]) * 0.36F;
        float len = b[5] - b[2];
        float t = Math.min(b[3] - b[0], b[4] - b[1]) * 0.24F;
        add(part, new Piece(new Matrix4f().translate(cx, cy, b[2] + 0.1F), t * 0.7F, t * 0.7F, len - 0.2F, BONE_DARK, Layer.ATLAS));
        int n = Math.max(2, Math.round(len / 1.9F));
        for (int k = 0; k < n; k++) {
            float z = b[2] + len * (k + 0.5F) / n;
            add(part, new Piece(new Matrix4f().translate(cx, cy, z - 0.45F), t * 1.45F, t * 1.3F, 0.9F, BONE_PALE, Layer.ATLAS));
            add(part, new Piece(start(new Vector3f(cx, cy - t * 0.5F, z), 0F, 70F, 0F), t * 0.4F, t * 0.6F, t * 1.1F, BONE_PALE, Layer.ATLAS, 0.5F));
        }
    }

    /** Costelas por dentro da parte: arcos em quatro trechos, da espinha até perto do ventre. */
    private void ribs(String part, float[] b, int count, float share) {
        float cx = (b[0] + b[3]) / 2F, cy = (b[1] + b[4]) / 2F;
        float hx = (b[3] - b[0]) / 2F * share, hy = (b[4] - b[1]) / 2F * share;
        float t = 0.34F;
        for (int k = 0; k < count; k++) {
            float z = b[2] + (b[5] - b[2]) * (k + 0.6F) / (count + 0.2F);
            for (int side = -1; side <= 1; side += 2) {
                Vector3f from = null;
                for (int i = 0; i <= 4; i++) {
                    float ang = -68F + i * 33F;
                    Vector3f to = new Vector3f(cx + side * hx * (float) Math.cos(rad(ang)), cy + hy * (float) Math.sin(rad(ang)), z - i * 0.12F);
                    if (from != null) {
                        rod(part, from, to, t, BONE_PALE, Layer.ATLAS);
                    }
                    from = to;
                }
            }
        }
    }

    /** Uma barra de um ponto a outro. */
    void rod(String part, Vector3f from, Vector3f to, float thick, UvRect uv, Layer layer) {
        float dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        float flat = (float) Math.sqrt(dx * dx + dz * dz);
        Matrix4f m = new Matrix4f().translate(from).rotateY((float) Math.atan2(dx, dz)).rotateX((float) Math.atan2(-dy, flat));
        add(part, new Piece(m, thick, thick, (float) Math.sqrt(flat * flat + dy * dy) + thick * 0.4F, uv, layer));
    }

    /** Farrapo de ectoplasma: uma tira que afina em {@code segs} trechos e ondula, na textura das asas do dragão. */
    private void rag(String part, Vector3f pivot, Matrix4f start, int segs, float width, float len, float phase, Random r) {
        sway(part, pivot, 13F, 9F, 11F, 0.05F + 0.02F * r.nextFloat(), phase, () -> {
            Matrix4f cur = new Matrix4f(start);
            float w = width;
            for (int i = 0; i < segs; i++) {
                float next = i == segs - 1 ? 0.05F : 0.74F;
                add(part, new Piece(new Matrix4f(cur), w, 0.12F, len, i == segs - 1 ? FEATHER_TIP : FEATHER, Layer.BODY, next));
                w *= next;
                cur.translate(0F, 0F, len * 0.97F).rotateX(rad(jitter(r, 13F))).rotateZ(rad(jitter(r, 16F)));
            }
        });
    }

    // ------------------------------------------------------------------------------------------------ medidas das partes

    /** O eixo mais comprido da caixa {x0, y0, z0, x1, y1, z1}: 0 = x, 1 = y, 2 = z. */
    static int longAxis(float[] b) {
        float ex = b[3] - b[0], ey = b[4] - b[1], ez = b[5] - b[2];
        return ez >= ex && ez >= ey ? 2 : ey >= ex ? 1 : 0;
    }

    /** Quadro de um aro em volta da caixa, na fração {@code u} do eixo comprido: o z do quadro corre ao longo do eixo. */
    static Matrix4f ringFrame(float[] b, int axis, float u) {
        float cx = (b[0] + b[3]) / 2F, cy = (b[1] + b[4]) / 2F, cz = (b[2] + b[5]) / 2F;
        Matrix4f f = new Matrix4f();
        switch (axis) {
            case 0 -> f.translate(b[0] + (b[3] - b[0]) * u, cy, cz).rotateY(rad(90F));
            case 1 -> f.translate(cx, b[1] + (b[4] - b[1]) * u, cz).rotateX(rad(-90F));
            default -> f.translate(cx, cy, b[2] + (b[5] - b[2]) * u);
        }
        return f;
    }

    /** Meia largura e meia altura da seção da caixa, no quadro de {@link #ringFrame}. */
    static float[] ringHalf(float[] b, int axis) {
        float ex = (b[3] - b[0]) / 2F, ey = (b[4] - b[1]) / 2F, ez = (b[5] - b[2]) / 2F;
        return switch (axis) {
            case 0 -> new float[]{ez, ey};
            case 1 -> new float[]{ex, ez};
            default -> new float[]{ex, ey};
        };
    }

    static float jitter(Random r, float amount) {
        return (r.nextFloat() * 2F - 1F) * amount;
    }

    static float rad(float deg) {
        return (float) Math.toRadians(deg);
    }

    // ------------------------------------------------------------------------------------------------ vértices

    private static final float[][] NORMALS = {{1, 0, 0}, {-1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
    private static final int[][] FACES = {{5, 1, 2, 6}, {0, 4, 7, 3}, {5, 4, 0, 1}, {2, 3, 7, 6}, {1, 0, 3, 2}, {4, 5, 6, 7}};

    /** Converte uma peça em seis faces, em blocos (1/16 das unidades do modelo) e relativas ao ponto de balanço. */
    private static void box(Piece p, Vector3f pivot, float[] out, int at) {
        if (p.taper() != 1F) {
            prism(p, pivot, out, at);
            return;
        }
        float w = p.w() / 2F, h = p.h() / 2F, l = p.l();
        float[][] v = {{-w, -h, 0}, {w, -h, 0}, {w, h, 0}, {-w, h, 0}, {-w, -h, l}, {w, -h, l}, {w, h, l}, {-w, h, l}};
        UvRect uv = p.uv();
        float[][] uvs = {{uv.u1(), uv.v0()}, {uv.u0(), uv.v0()}, {uv.u0(), uv.v1()}, {uv.u1(), uv.v1()}};
        Matrix3f turn = new Matrix3f(p.transform());
        Vector4f pos = new Vector4f();
        Vector3f nor = new Vector3f();
        for (int f = 0; f < 6; f++) {
            int q = at + f * DragonMesh.BAKED_QUAD;
            for (int k = 0; k < 4; k++) {
                float[] c = v[FACES[f][k]];
                pos.set(c[0], c[1], c[2], 1F).mul(p.transform());
                out[q + k * 5] = (pos.x - pivot.x) / 16F;
                out[q + k * 5 + 1] = (pos.y - pivot.y) / 16F;
                out[q + k * 5 + 2] = (pos.z - pivot.z) / 16F;
                out[q + k * 5 + 3] = uvs[k][0];
                out[q + k * 5 + 4] = uvs[k][1];
            }
            nor.set(NORMALS[f][0], NORMALS[f][1], NORMALS[f][2]).mul(turn);
            out[q + 20] = nor.x;
            out[q + 21] = nor.y;
            out[q + 22] = nor.z;
        }
    }

    /** Cantos de cada lado do prisma: base, base, ponta, ponta. */
    private static final int[][] SIDES = {{1, 2, 6, 5}, {3, 0, 4, 7}, {0, 1, 5, 4}, {2, 3, 7, 6}};

    /** Os quatro lados de uma peça que afina ou engrossa: a textura corre da base para a ponta, e cada lado usa uma coluna. */
    private static void prism(Piece p, Vector3f pivot, float[] out, int at) {
        float w = p.w() / 2F, h = p.h() / 2F, l = p.l();
        float tw = w * p.taper(), th = h * p.taper();
        float[][] v = {{-w, -h, 0}, {w, -h, 0}, {w, h, 0}, {-w, h, 0}, {-tw, -th, l}, {tw, -th, l}, {tw, th, l}, {-tw, th, l}};
        UvRect uv = p.uv();
        float du = uv.u1() - uv.u0();
        Vector3f[] corner = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            corner[i] = new Vector3f(v[i][0], v[i][1], v[i][2]).mulPosition(p.transform());
        }
        Vector3f axis = new Vector3f(0F, 0F, l / 2F).mulPosition(p.transform());
        for (int f = 0; f < 4; f++) {
            int q = at + f * DragonMesh.BAKED_QUAD;
            Vector3f a = corner[SIDES[f][0]], b = corner[SIDES[f][1]], c = corner[SIDES[f][2]], d = corner[SIDES[f][3]];
            // a ponta pode ser um ponto só: a normal sai da aresta da base e da linha que sobe pelo meio da face
            Vector3f rise = new Vector3f(c).add(d).sub(a).sub(b);
            Vector3f nor = new Vector3f(b).sub(a).cross(rise).normalize();
            if (nor.dot(new Vector3f(a).add(b).add(c).add(d).mul(0.25F).sub(axis)) < 0F) {
                nor.negate();
            }
            for (int k = 0; k < 4; k++) {
                Vector3f pos = corner[SIDES[f][k]];
                out[q + k * 5] = (pos.x - pivot.x) / 16F;
                out[q + k * 5 + 1] = (pos.y - pivot.y) / 16F;
                out[q + k * 5 + 2] = (pos.z - pivot.z) / 16F;
                out[q + k * 5 + 3] = uv.u0() + du * (f + (k == 1 || k == 2 ? 1 : 0));
                out[q + k * 5 + 4] = k < 2 ? uv.v1() : uv.v0();
            }
            out[q + 20] = nor.x;
            out[q + 21] = nor.y;
            out[q + 22] = nor.z;
        }
    }
}
