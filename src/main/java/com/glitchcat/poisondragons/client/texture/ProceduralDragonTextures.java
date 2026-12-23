package com.glitchcat.poisondragons.client.texture;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.compat.ShaderCompat;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import com.glitchcat.poisondragons.client.render.mutation.DragonRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import com.glitchcat.poisondragons.entity.ModDragon;

/**
 * Cache das texturas procedurais. A geração roda numa thread própria (análise das texturas do Ice and Fire, mapa de
 * superfície e pintura); o envio para a GPU acontece na thread de render, quando o renderizador pede a textura.
 * Enquanto não fica pronta, {@link #get} devolve null (o renderizador usa a textura original ou espera um instante).
 * Quem desenha usa o {@code DragonRenderState}, que guarda a resposta e só volta aqui quando algo muda.
 */
public final class ProceduralDragonTextures {
    /** Acima disto, as texturas paradas há mais de {@link #IDLE_NANOS} são descartadas, das mais antigas para as novas. */
    private static final int MAX_TEXTURES = 128;
    private static final long IDLE_NANOS = 15_000_000_000L;
    private static final long MAX_WAIT_NANOS = 4_000_000_000L;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "poisondragons-texturas");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        return t;
    });

    private static final Map<String, DragonSurfaceMap> SURFACES = new ConcurrentHashMap<>();
    private static final Map<AnalysisKey, DragonTextureAnalysis> ANALYSES = new ConcurrentHashMap<>();
    /** Textura de olhos do Ice and Fire por pasta e estágio. */
    private static final Map<String, EyeBase> EYES = new ConcurrentHashMap<>();
    private static volatile SculkPainter.Tiles sculkTiles;
    /** Só na thread de render. */
    private static final Map<TexKey, Entry> CACHE = new HashMap<>();
    /** Última textura pronta de cada fenótipo (só na thread de render). */
    private static final Map<Long, TexKey> LAST_READY = new HashMap<>();
    /** Nomes de textura já liberados, para reaproveitar (o jogo guarda um RenderType por nome, para sempre). */
    private static final ArrayDeque<Integer> FREE_IDS = new ArrayDeque<>();
    private static int nextId = 0;
    private static int generation = 0;

    private static final boolean DUMP = Boolean.getBoolean("poisondragons.dumpTextures");

    /**
     * Texturas prontas de um dragão e os tipos de desenho de cada uma. {@code eyes} é null de olhos fechados;
     * {@code glow}, quando nada no corpo brilha; {@code matte}, fora dos cromados (é o que não vira metal: olhos e boca,
     * desenhado por cima do reflexo).
     */
    public static final class Textures {
        public final ResourceLocation body;
        public final RenderType bodyType;
        /** O corpo inteiro somando luz (dragões luminosos, pontas de penas). */
        public final RenderType bodyLight;
        /** Dragão fantasma: só a profundidade do corpo, e depois o corpo translúcido. */
        @Nullable
        public final RenderType ghostDepth, ghostBody;
        @Nullable
        public final RenderType eyes, glow, matte;
        /** As mesmas texturas, para quem desenha sem {@link RenderType}. */
        public final DragonTexture bodyTexture;
        @Nullable
        public final DragonTexture eyesTexture, glowTexture, matteTexture;
        /** Centros dos olhos fluorescentes. */
        public final List<DragonEyePainter.EyeSpot> eyeSpots;
        /** Onde {@code glow} e {@code eyes} acendem (null = desconhecido: desenhar tudo). */
        @Nullable
        public final LitMap litGlow, litEyes;
        private final int id;
        private long lastUsed;
        private boolean released;

        private Textures(int id, Generated g) {
            this.id = id;
            TextureManager manager = Minecraft.getInstance().getTextureManager();
            this.body = location(id, "");
            this.bodyTexture = register(manager, body, g.body(), g.material());
            this.eyesTexture = g.eyes() == null ? null : register(manager, location(id, "_eyes"), g.eyes(), null);
            this.glowTexture = g.glow() == null ? null : register(manager, location(id, "_glow"), g.glow(), null);
            this.matteTexture = g.matte() == null ? null : register(manager, location(id, "_matte"), g.matte(), null);
            this.bodyType = RenderType.entityCutoutNoCull(body);
            this.bodyLight = DragonRenderTypes.light(body);
            this.ghostDepth = g.ghostly() ? DragonRenderTypes.ghost(body, true) : null;
            this.ghostBody = g.ghostly() ? DragonRenderTypes.ghost(body, false) : null;
            this.eyes = eyesTexture == null ? null : DragonRenderTypes.light(location(id, "_eyes"));
            this.glow = glowTexture == null ? null : DragonRenderTypes.light(location(id, "_glow"));
            this.matte = matteTexture == null ? null : RenderType.entityCutoutNoCull(location(id, "_matte"));
            this.eyeSpots = g.eyeSpots();
            this.litGlow = g.litGlow();
            this.litEyes = g.litEyes();
            this.lastUsed = System.nanoTime();
        }

        private static DragonTexture register(TextureManager manager, ResourceLocation at, NativeImage image, @Nullable NativeImage material) {
            DragonTexture texture = new DragonTexture(image, material);
            manager.register(at, texture);
            return texture;
        }

        private static ResourceLocation location(int id, String suffix) {
            return PoisonDragons.id("dynamic/dragon_" + id + suffix);
        }

        /** Marca o uso; false se a textura já foi descartada e é preciso pedir outra. */
        public boolean use() {
            lastUsed = System.nanoTime();
            return !released;
        }

        private void release() {
            released = true;
            TextureManager manager = Minecraft.getInstance().getTextureManager();
            manager.release(body);
            if (eyes != null) {
                manager.release(location(id, "_eyes"));
            }
            if (glow != null) {
                manager.release(location(id, "_glow"));
            }
            if (matte != null) {
                manager.release(location(id, "_matte"));
            }
            FREE_IDS.add(id);
        }
    }

    private record AnalysisKey(String folder, int stage, boolean closedEyes, boolean male) {
    }

    private record TexKey(AnalysisKey analysis, long phenotype, boolean shaders) {
    }

    private record Generated(NativeImage body, @Nullable NativeImage eyes, @Nullable NativeImage glow, @Nullable NativeImage matte,
                             @Nullable NativeImage material, List<DragonEyePainter.EyeSpot> eyeSpots, @Nullable LitMap litGlow,
                             @Nullable LitMap litEyes, boolean ghostly) {
        void close() {
            for (NativeImage image : new NativeImage[]{body, eyes, glow, matte, material}) {
                if (image != null) {
                    image.close();
                }
            }
        }
    }

    private record EyeBase(int width, int height, int[] pixels, boolean[] mask) {
    }

    private static final class Entry {
        final CompletableFuture<Generated> future;
        final long created = System.nanoTime();
        Textures textures;
        boolean failed;

        Entry(CompletableFuture<Generated> future) {
            this.future = future;
        }

        long lastUsed() {
            return textures == null ? created : textures.lastUsed;
        }
    }

    private ProceduralDragonTextures() {
    }

    /**
     * Pasta das texturas do Ice and Fire por tipo de dragão: o de veneno usa o modelo e a planificação do raio, e o de
     * sculk os do fogo.
     */
    public static String folderFor(String dragonType) {
        ModDragon own = ModDragon.of(dragonType);
        if (own != null) {
            return own.base.folder;
        }
        return switch (dragonType) {
            case "ice" -> "icedragon";
            case "fire" -> "firedragon";
            default -> "lightningdragon";
        };
    }

    private static String[] variantsOf(String folder) {
        return switch (folder) {
            case "icedragon" -> new String[]{"blue", "white", "sapphire", "silver"};
            case "firedragon" -> new String[]{"red", "green", "bronze", "gray"};
            default -> new String[]{"electric", "amythest", "copper", "black"};
        };
    }

    /**
     * Texturas do dragão para este fenótipo, ou null se ainda estão sendo geradas (ou falharam). Se só falta a versão
     * pedida (a de olhos fechados na primeira piscada, a do próximo estágio quando o dragão cresce), devolve a última que
     * ele usou, para não piscar para a aparência original. Chamar na thread de render.
     *
     * @param phenotypeKey {@link DragonPhenotype#textureKey()}, calculada uma vez por quem chama
     */
    @Nullable
    public static Textures get(String dragonType, int stage, boolean closedEyes, boolean male, DragonPhenotype phenotype, long phenotypeKey) {
        TexKey key = key(dragonType, stage, closedEyes, male, phenotypeKey);
        Textures ready = lookup(key, phenotype);
        if (ready != null) {
            if (!key.equals(LAST_READY.put(phenotypeKey, key)) && !closedEyes) {
                // já prepara os olhos fechados antes da primeira piscada
                lookup(key(dragonType, stage, true, male, phenotypeKey), phenotype);
            }
            return ready;
        }
        TexKey last = LAST_READY.get(phenotypeKey);
        Entry entry = last == null ? null : CACHE.get(last);
        return entry == null ? null : entry.textures;
    }

    /** Se a versão exata pedida está pronta (e não só a última usada). */
    public static boolean isExact(String dragonType, int stage, boolean closedEyes, boolean male, long phenotypeKey) {
        Entry entry = CACHE.get(key(dragonType, stage, closedEyes, male, phenotypeKey));
        return entry != null && (entry.textures != null || entry.failed);
    }

    /** Se a primeira textura deste dragão ainda está sendo gerada (no máximo alguns segundos: depois disso, desiste). */
    public static boolean waiting(String dragonType, int stage, boolean closedEyes, boolean male, long phenotypeKey) {
        Entry entry = CACHE.get(key(dragonType, stage, closedEyes, male, phenotypeKey));
        return entry != null && entry.textures == null && !entry.failed && System.nanoTime() - entry.created < MAX_WAIT_NANOS;
    }

    /** Muda quando as texturas base mudam (recarga de recursos). */
    public static int generation() {
        return generation;
    }

    private static TexKey key(String dragonType, int stage, boolean closedEyes, boolean male, long phenotypeKey) {
        return new TexKey(new AnalysisKey(folderFor(dragonType), Math.max(1, Math.min(5, stage)), closedEyes, male), phenotypeKey,
                ShaderCompat.shadersOn());
    }

    @Nullable
    private static Textures lookup(TexKey key, DragonPhenotype phenotype) {
        Entry entry = CACHE.get(key);
        if (entry == null) {
            evict();
            entry = new Entry(CompletableFuture.supplyAsync(() -> generate(key, phenotype), WORKER));
            CACHE.put(key, entry);
        }
        if (entry.textures == null && !entry.failed && entry.future.isDone()) {
            try {
                Integer reused = FREE_IDS.poll();
                entry.textures = new Textures(reused != null ? reused : nextId++, entry.future.join());
            } catch (Exception e) {
                entry.failed = true;
                PoisonDragons.LOGGER.error("Falha ao gerar a textura procedural do dragão", e);
            }
        }
        return entry.textures;
    }

    private static void evict() {
        if (CACHE.size() < MAX_TEXTURES) {
            return;
        }
        long now = System.nanoTime();
        List<Map.Entry<TexKey, Entry>> idle = new ArrayList<>();
        for (Map.Entry<TexKey, Entry> e : CACHE.entrySet()) {
            if (e.getValue().future.isDone() && now - e.getValue().lastUsed() > IDLE_NANOS) {
                idle.add(e);
            }
        }
        idle.sort(Comparator.comparingLong(e -> e.getValue().lastUsed()));
        int excess = CACHE.size() - MAX_TEXTURES * 3 / 4;
        for (int i = 0; i < Math.min(excess, idle.size()); i++) {
            TexKey key = idle.get(i).getKey();
            release(idle.get(i).getValue());
            LAST_READY.remove(key.phenotype(), key);
            CACHE.remove(key);
        }
    }

    private static void release(Entry e) {
        if (e.textures != null) {
            e.textures.release();
        } else if (e.future.isDone() && !e.future.isCompletedExceptionally()) {
            e.future.join().close();
        }
    }

    /** Recarga de recursos: as texturas base podem ter mudado. */
    public static void clear() {
        for (Entry e : CACHE.values()) {
            if (e.future.isDone()) {
                release(e);
            } else {
                e.future.thenAccept(Generated::close);
            }
        }
        CACHE.clear();
        LAST_READY.clear();
        ANALYSES.clear();
        SURFACES.clear();
        EYES.clear();
        sculkTiles = null;
        generation++;
    }

    // ------------------------------------------------------------------------------------------------ geração (worker)

    private static Generated generate(TexKey key, DragonPhenotype ph) {
        long start = System.nanoTime();
        AnalysisKey ak = key.analysis();
        try {
            DragonTextureAnalysis analysis = ANALYSES.computeIfAbsent(ak, ProceduralDragonTextures::analyze);
            int w = analysis.width, h = analysis.height;
            DragonTextureGenerator.Result r = DragonTextureGenerator.generate(analysis, ph, ph.covering().sculk() ? sculkTiles() : null,
                    key.shaders());
            int[] plain = ph.chrome() ? r.body().clone() : null;
            EyeBase base = EYES.computeIfAbsent(ak.folder() + ":" + ak.stage(), k -> eyeBase(ak));
            int[] eyePixels = null;
            List<DragonEyePainter.EyeSpot> spots = List.of();
            if (base.width() == w && base.height() == h) {
                MakeupPainter.paint(analysis.surface, ph, r.body(), base.mask());
                eyePixels = ak.closedEyes() ? null : DragonEyePainter.recolor(base.pixels(), analysis.surface, ph);
                spots = DragonEyePainter.paint(analysis.surface, ph, w, h, r.body(), eyePixels, base.mask());
            }
            NativeImage eyes = toImage(eyePixels, w, h);
            if (eyes == null && !ak.closedEyes()) {
                // resolução diferente da do corpo (pacote de recursos): só recolore
                eyes = toImage(DragonEyePainter.recolor(base.pixels(), null, ph), base.width(), base.height());
            }
            int[] matte = plain == null ? null : DragonTextureGenerator.matte(analysis, ph, plain, r.body(), eyePixels);
            int[] material = key.shaders() ? DragonTextureGenerator.material(analysis, ph, matte, r.glow(), eyePixels) : null;
            Generated out = new Generated(toImage(r.body(), w, h), eyes, toImage(r.glow(), w, h), toImage(matte, w, h),
                    toImage(material, w, h), spots, LitMap.of(r.glow(), w, h), LitMap.of(eyePixels, w, h), ph.ghostly());
            if (DUMP) {
                dump(ak, ph, out);
                PoisonDragons.LOGGER.info("Textura {} gerada em {} ms", ak, (System.nanoTime() - start) / 1_000_000L);
            }
            return out;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /** Depuração (só com -Dpoisondragons.dumpTextures=true): grava as texturas geradas em run/pd_textures. */
    private static void dump(AnalysisKey ak, DragonPhenotype ph, Generated g) throws IOException {
        String name = ak.folder() + "_" + ak.stage() + (ak.closedEyes() ? "_closed" : "") + "_" + Long.toHexString(ph.textureKey());
        java.nio.file.Path dir = java.nio.file.Paths.get("pd_textures");
        java.nio.file.Files.createDirectories(dir);
        g.body().writeToFile(dir.resolve(name + ".png"));
        if (g.eyes() != null) {
            g.eyes().writeToFile(dir.resolve(name + "_eyes.png"));
        }
        if (g.glow() != null) {
            g.glow().writeToFile(dir.resolve(name + "_glow.png"));
        }
    }

    private static EyeBase eyeBase(AnalysisKey ak) {
        try {
            int[][] holder = new int[1][];
            int[] size = read(ak.folder(), variantsOf(ak.folder())[0] + "_" + ak.stage() + "_eyes", holder);
            boolean[] mask = new boolean[holder[0].length];
            for (int i = 0; i < mask.length; i++) {
                mask[i] = (holder[0][i] >>> 24) > 0;
            }
            return new EyeBase(size[0], size[1], holder[0], mask);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /** Texturas do sculk no jogo (ou no pacote de recursos ligado), cortadas em quadros quadrados. */
    @Nullable
    private static SculkPainter.Tiles sculkTiles() {
        SculkPainter.Tiles tiles = sculkTiles;
        if (tiles != null) {
            return tiles;
        }
        try {
            List<int[]> base = frames("sculk");
            int size = (int) Math.round(Math.sqrt(base.get(0).length));
            tiles = new SculkPainter.Tiles(size, base, fit(frames("sculk_catalyst_top").get(0), size), fit(frames("sculk_sensor_top").get(0), size),
                    frames("sculk_vein").stream().map(f -> fit(f, size)).toList());
            sculkTiles = tiles;
            return tiles;
        } catch (IOException e) {
            PoisonDragons.LOGGER.warn("Texturas de sculk não encontradas: {}", e.getMessage());
            return null;
        }
    }

    /** Quadros de uma textura de bloco (as animadas são uma tira vertical de quadrados). */
    private static List<int[]> frames(String block) throws IOException {
        int[][] holder = new int[1][];
        int[] size = read(new ResourceLocation("minecraft", "textures/block/" + block + ".png"), holder);
        int side = size[0];
        List<int[]> out = new ArrayList<>();
        for (int f = 0; f < Math.max(1, size[1] / side); f++) {
            int[] frame = new int[side * side];
            System.arraycopy(holder[0], f * side * side, frame, 0, Math.min(side * side, holder[0].length - f * side * side));
            out.add(frame);
        }
        return out;
    }

    /** Redimensiona um quadro para o lado pedido (pacotes de recursos podem misturar resoluções). */
    private static int[] fit(int[] frame, int size) {
        int from = (int) Math.round(Math.sqrt(frame.length));
        if (from == size) {
            return frame;
        }
        int[] out = new int[size * size];
        for (int i = 0; i < out.length; i++) {
            out[i] = frame[(i / size) * from / size * from + (i % size) * from / size];
        }
        return out;
    }

    private static DragonTextureAnalysis analyze(AnalysisKey ak) {
        try {
            String[] variants = variantsOf(ak.folder());
            int[][] pixels = new int[4][];
            int[] size = null;
            for (int v = 0; v < 4; v++) {
                int[][] holder = new int[1][];
                size = read(ak.folder(), variants[v] + "_" + ak.stage() + (ak.closedEyes() ? "_sleeping" : ""), holder);
                pixels[v] = holder[0];
                if (ak.male()) {
                    int[][] overlay = new int[1][];
                    int[] osize = read(ak.folder(), "male_" + variants[v], overlay);
                    if (osize[0] == size[0] && osize[1] == size[1]) {
                        for (int i = 0; i < pixels[v].length; i++) {
                            pixels[v][i] = DragonTextureAnalysis.over(pixels[v][i], overlay[0][i]);
                        }
                    }
                }
            }
            int w = size[0], h = size[1];
            DragonSurfaceMap surface = SURFACES.computeIfAbsent(ak.folder() + ":" + w + "x" + h, k -> {
                try {
                    return DragonSurfaceMap.build(ak.folder(), w, h);
                } catch (IOException e) {
                    PoisonDragons.LOGGER.warn("Sem mapa de superfície para {}: {}", ak.folder(), e.getMessage());
                    return null;
                }
            });
            return DragonTextureAnalysis.analyze(pixels, w, h, surface);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /** Lê iceandfire:textures/models/&lt;folder&gt;/&lt;name&gt;.png como ARGB; devolve {largura, altura}. */
    private static int[] read(String folder, String name, int[][] out) throws IOException {
        return read(new ResourceLocation("iceandfire", "textures/models/" + folder + "/" + name + ".png"), out);
    }

    private static int[] read(ResourceLocation loc, int[][] out) throws IOException {
        Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(loc);
        if (res.isEmpty()) {
            throw new IOException("textura não encontrada: " + loc);
        }
        try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
            int w = img.getWidth(), h = img.getHeight();
            int[] px = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    px[y * w + x] = abgrToArgb(img.getPixelRGBA(x, y));
                }
            }
            out[0] = px;
            return new int[]{w, h};
        }
    }

    @Nullable
    private static NativeImage toImage(@Nullable int[] argb, int w, int h) {
        if (argb == null) {
            return null;
        }
        NativeImage img = new NativeImage(w, h, true);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                img.setPixelRGBA(x, y, abgrToArgb(argb[y * w + x]));
            }
        }
        return img;
    }

    /** NativeImage guarda ABGR; troca os canais R e B (a operação é a própria inversa). */
    private static int abgrToArgb(int c) {
        return (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16);
    }
}
