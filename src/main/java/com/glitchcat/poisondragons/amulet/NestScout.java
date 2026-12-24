package com.glitchcat.poisondragons.amulet;

import com.github.alexthe666.iceandfire.IafConfig;
import com.github.alexthe666.iceandfire.world.IafWorldRegistry;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.mixin.ChunkGeneratorAccessor;
import com.glitchcat.poisondragons.mixin.EntityManagerAccessor;
import com.glitchcat.poisondragons.mixin.EntityStorageAccessor;
import com.glitchcat.poisondragons.mixin.ServerLevelAccessor;
import com.glitchcat.poisondragons.registry.PDFeatures;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.storage.EntityStorage;
import net.minecraft.world.level.chunk.storage.IOWorker;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntSupplier;

/**
 * O faro do Amuleto Farejador Maior, que acha dragões de estágio 4 e 5 em lugares que ninguém visitou.
 * <p>
 * Duas buscas, um quadrado de 16x16 chunks de cada vez:
 * <ul>
 * <li>No terreno já salvo, lê os dragões direto dos arquivos de entidades, sem carregar os chunks. Uma vez por quadrado.</li>
 * <li>No que falta gerar, refaz o sorteio de cada caverna de dragão (o jogo sempre sorteia igual para a mesma semente) e fica com
 * os poucos chunks em que ela pode nascer. Só o mais próximo deles é gerado, em segundo plano e um por vez, e a busca para quando
 * já se conhece um dragão mais perto do que o próximo candidato.</li>
 * </ul>
 * As cavernas do dragão do End ficam de fora da previsão: elas dependem das estruturas em volta.
 */
public final class NestScout {
    private static final int CELL = 16;
    /** Quanto tempo por olhada ele pode gastar com contas, em nanossegundos. */
    private static final long BUDGET = 3_000_000L;
    /** Desiste de um chunk que não ficou pronto neste tempo. */
    private static final int PATIENCE = 1200;
    private static final TicketType<ChunkPos> TICKET = TicketType.create(PoisonDragons.MOD_ID + ":amulet", (a, b) -> Long.compare(a.toLong(), b.toLong()), PATIENCE);
    private static final Map<ServerLevel, NestScout> SCOUTS = new WeakHashMap<>();

    /** Uma caverna de dragão: a etapa e o número dela na etapa dão a semente; {@code chance} é 1 em quantos chunks (0 = desligada). */
    private record Cave(PlacedFeature feature, int step, int index, IntSupplier chance) {
    }

    private final List<Cave> caves = new ArrayList<>();
    private final Long2ObjectOpenHashMap<long[]> candidates = new Long2ObjectOpenHashMap<>();
    /** Os que demoraram demais: ficam para outra sessão. */
    private final LongSet skipped = new LongOpenHashSet();
    /** O quadrado pela metade: até onde foi e o que já achou. */
    private long draftCell = ChunkPos.INVALID_CHUNK_POS;
    private int draftNext;
    private final LongArrayList draft = new LongArrayList();
    private int reading;
    /** Quadrados cuja leitura já foi pedida. */
    private final LongSet asked = new LongOpenHashSet();
    @Nullable
    private ChunkPos loading;
    private long since;

    private NestScout(ServerLevel level) {
        Map<Feature<?>, IntSupplier> chances = chances();
        List<FeatureSorter.StepFeatureData> steps = ((ChunkGeneratorAccessor) level.getChunkSource().getGenerator()).poisondragons$features().get();
        for (int step = 0; step < steps.size(); step++) {
            for (PlacedFeature placed : steps.get(step).features()) {
                IntSupplier chance = chances.get(placed.feature().value().feature());
                if (chance != null) {
                    this.caves.add(new Cave(placed, step, steps.get(step).indexMapping().applyAsInt(placed), chance));
                }
            }
        }
    }

    private static Map<Feature<?>, IntSupplier> chances() {
        Map<Feature<?>, IntSupplier> map = new HashMap<>();
        IntSupplier den = () -> IafConfig.generateDragonDenChance;
        map.put(IafWorldRegistry.FIRE_DRAGON_CAVE.get(), den);
        map.put(IafWorldRegistry.ICE_DRAGON_CAVE.get(), den);
        map.put(IafWorldRegistry.LIGHTNING_DRAGON_CAVE.get(), den);
        map.put(PDFeatures.POISON_DRAGON_CAVE.get(), () -> PDConfig.GENERATE_CAVES.get() ? PDConfig.CAVE_CHANCE.get() : 0);
        map.put(PDFeatures.SCULK_DRAGON_CAVE.get(), () -> PDConfig.GENERATE_SCULK_CAVES.get() ? PDConfig.SCULK_CAVE_CHANCE.get() : 0);
        map.put(PDFeatures.WATER_DRAGON_CAVE.get(), () -> PDConfig.GENERATE_WATER_CAVES.get() ? PDConfig.WATER_CAVE_CHANCE.get() : 0);
        map.put(PDFeatures.BACTERIA_DRAGON_CAVE.get(), () -> PDConfig.GENERATE_BACTERIA_CAVES.get() ? PDConfig.BACTERIA_CAVE_CHANCE.get() : 0);
        map.put(PDFeatures.GHOST_DRAGON_CAVE.get(), () -> PDConfig.GENERATE_GHOST_CAVES.get() ? PDConfig.GHOST_CAVE_CHANCE.get() : 0);
        map.put(PDFeatures.WIND_DRAGON_CAVE.get(), () -> PDConfig.GENERATE_WIND_CAVES.get() ? PDConfig.WIND_CAVE_CHANCE.get() : 0);
        return map;
    }

    public static NestScout of(ServerLevel level) {
        return SCOUTS.computeIfAbsent(level, NestScout::new);
    }

    /** Continua a busca em volta de {@code from}, se ainda houver onde achar um dragão mais perto que {@code known} blocos. */
    public void look(ServerLevel level, Vec3 from, double range, double known) {
        NestTracker tracker = NestTracker.of(level);
        if (!this.arrived(level, tracker)) {
            return;
        }
        double reach = Math.min(range, known);
        int cx = Mth.floor(from.x) >> 4, cz = Mth.floor(from.z) >> 4, r = Mth.ceil(reach / 16.0D / CELL) + 1;
        long start = System.nanoTime(), best = 0L;
        double nearest = reach;
        boolean found = false, unknown = false;
        // em quadrados crescentes: os de perto primeiro
        for (int ring = 0; ring <= r; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz += Math.abs(dx) == ring || ring == 0 ? 1 : 2 * ring) {
                    int x = Math.floorDiv(cx, CELL) + dx, z = Math.floorDiv(cz, CELL) + dz;
                    if (distanceToCell(from, x, z) > reach) {
                        continue;
                    }
                    long cell = ChunkPos.asLong(x, z);
                    long[] here = this.candidates.get(cell);
                    boolean unread = !tracker.wasRead(cell) && !this.asked.contains(cell);
                    if (here == null || unread) {
                        if (System.nanoTime() - start > BUDGET) {
                            unknown = true;
                            continue;
                        }
                        if (here == null && (here = this.predict(level, x, z, start)) == null) {
                            unknown = true;
                            continue;
                        }
                        if (unread) {
                            this.read(level, tracker, x, z);
                            unknown = true;
                        }
                    }
                    for (long chunk : here) {
                        double distance = distance(from, chunk);
                        if (distance < nearest && !tracker.wasChecked(chunk) && !this.skipped.contains(chunk)) {
                            nearest = distance;
                            best = chunk;
                            found = true;
                        }
                    }
                }
            }
        }
        if (found && !unknown && this.reading == 0) {
            this.loading = new ChunkPos(best);
            this.since = level.getGameTime();
            level.getChunkSource().addRegionTicket(TICKET, this.loading, 0, this.loading);
        }
    }

    /** Se não há chunk a caminho. Quando ele chega, o dragão dele (se nasceu um) já foi anotado pelo {@link NestTracker}. */
    private boolean arrived(ServerLevel level, NestTracker tracker) {
        if (this.loading == null) {
            return true;
        }
        long chunk = this.loading.toLong();
        boolean ready = level.getChunkSource().getChunkNow(this.loading.x, this.loading.z) != null && level.areEntitiesLoaded(chunk);
        if (!ready && level.getGameTime() - this.since < PATIENCE) {
            return false;
        }
        if (ready) {
            tracker.check(chunk);
        } else {
            this.skipped.add(chunk);
        }
        level.getChunkSource().removeRegionTicket(TICKET, this.loading, 0, this.loading);
        this.loading = null;
        return true;
    }

    /** Os chunks deste quadrado em que uma caverna de dragão pode nascer, ou null se o tempo acabou: continua dali na próxima vez. */
    @Nullable
    private long[] predict(ServerLevel level, int cellX, int cellZ, long start) {
        long cell = ChunkPos.asLong(cellX, cellZ);
        if (this.caves.isEmpty()) {
            this.candidates.put(cell, new long[0]);
            return this.candidates.get(cell);
        }
        if (this.draftCell != cell) {
            this.draftCell = cell;
            this.draftNext = 0;
            this.draft.clear();
        }
        while (this.draftNext < CELL * CELL) {
            if (System.nanoTime() - start > BUDGET) {
                return null;
            }
            ChunkPos chunk = new ChunkPos(cellX * CELL + this.draftNext % CELL, cellZ * CELL + this.draftNext / CELL);
            this.draftNext++;
            if (this.mayNest(level, chunk)) {
                this.draft.add(chunk.toLong());
            }
        }
        this.draftCell = ChunkPos.INVALID_CHUNK_POS;
        this.candidates.put(cell, this.draft.toLongArray());
        return this.candidates.get(cell);
    }

    /** Refaz o sorteio que o gerador fará neste chunk. Um sim ainda pode falhar (outro ninho perto, chão baixo demais); um não é certo. */
    public boolean mayNest(ServerLevel level, ChunkPos chunk) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        BlockPos origin = SectionPos.of(chunk, level.getMinSection()).origin();
        WorldgenRandom random = new WorldgenRandom(new XoroshiroRandomSource(RandomSupport.generateUniqueSeed()));
        long seed = random.setDecorationSeed(level.getSeed(), origin.getX(), origin.getZ());
        for (Cave cave : this.caves) {
            int chance = cave.chance.getAsInt();
            if (chance <= 0) {
                continue;
            }
            random.setFeatureSeed(seed, cave.index, cave.step);
            BlockPos at = origin;
            boolean custom = false;
            for (PlacementModifier modifier : cave.feature.placement()) {
                if (modifier instanceof InSquarePlacement || modifier instanceof HeightRangePlacement) {
                    at = modifier.getPositions(new PlacementContext(level, generator, Optional.empty()), random, at).findFirst().orElse(at);
                } else if (!(modifier instanceof BiomeFilter)) {
                    custom = true;
                }
            }
            if (random.nextInt(chance) != 0 || !IafWorldRegistry.isFarEnoughFromSpawn(level, at)) {
                continue;
            }
            if (this.fits(level, generator, cave, at)) {
                return true;
            }
            // o filtro do Ice and Fire também aceita pelo bioma da superfície
            if (custom && this.fits(level, generator, cave, at.atY(generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level,
                    level.getChunkSource().randomState())))) {
                return true;
            }
        }
        return false;
    }

    private boolean fits(ServerLevel level, ChunkGenerator generator, Cave cave, BlockPos at) {
        BiomeManager biomes = level.getBiomeManager().withDifferentSource(level::getUncachedNoiseBiome);
        Holder<Biome> biome = biomes.getBiome(at);
        return generator.getBiomeGenerationSettings(biome).hasFeature(cave.feature);
    }

    /** Lê os dragões salvos no quadrado, na linha de leitura do próprio jogo. */
    private void read(ServerLevel level, NestTracker tracker, int cellX, int cellZ) {
        long cell = ChunkPos.asLong(cellX, cellZ);
        this.asked.add(cell);
        Path file = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT)).resolve("entities")
                .resolve("r." + Math.floorDiv(cellX * CELL, 32) + "." + Math.floorDiv(cellZ * CELL, 32) + ".mca");
        // ler um arquivo que não existe o criaria
        if (!Files.exists(file) || !(((EntityManagerAccessor) ((ServerLevelAccessor) level).poisondragons$entities()).poisondragons$storage() instanceof EntityStorage storage)) {
            tracker.markRead(cell);
            return;
        }
        IOWorker worker = ((EntityStorageAccessor) storage).poisondragons$worker();
        this.reading++;
        List<CompletableFuture<?>> all = new ArrayList<>();
        for (int i = 0; i < CELL * CELL; i++) {
            all.add(worker.loadAsync(new ChunkPos(cellX * CELL + i % CELL, cellZ * CELL + i / CELL)).thenAcceptAsync(tag -> tag.ifPresent(t -> remember(level, tracker, t)), level.getServer()));
        }
        CompletableFuture.allOf(all.toArray(CompletableFuture[]::new)).whenCompleteAsync((done, error) -> {
            this.reading--;
            tracker.markRead(cell); // um chunk estragado não faz ler tudo de novo
        }, level.getServer());
    }

    private static void remember(ServerLevel level, NestTracker tracker, CompoundTag chunk) {
        ListTag entities = chunk.getList("Entities", Tag.TAG_COMPOUND);
        for (int i = 0; i < entities.size(); i++) {
            CompoundTag dragon = entities.getCompound(i);
            if (dragon.contains("AgeTicks") && dragon.contains("TamedDragon")) {
                tracker.recall(level, dragon);
            }
        }
    }

    private static double distanceToCell(Vec3 from, int x, int z) {
        double x0 = x * CELL * 16.0D, z0 = z * CELL * 16.0D, size = CELL * 16.0D;
        double dx = Math.max(0.0D, Math.max(x0 - from.x, from.x - x0 - size)), dz = Math.max(0.0D, Math.max(z0 - from.z, from.z - z0 - size));
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static double distance(Vec3 from, long chunk) {
        double dx = ChunkPos.getX(chunk) * 16 + 8 - from.x, dz = ChunkPos.getZ(chunk) * 16 + 8 - from.z;
        return Math.sqrt(dx * dx + dz * dz);
    }
}
