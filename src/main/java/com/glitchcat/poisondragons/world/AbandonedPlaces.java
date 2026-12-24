package com.glitchcat.poisondragons.world;

import com.glitchcat.poisondragons.PoisonDragons;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Onde o dragão do End faz ninho: ao lado de estruturas abandonadas do mundo normal. Cada estrutura sorteia, pela semente do
 * mundo, se tem um ninho e em qual chunk em volta; como a conta dá sempre o mesmo resultado, não importa em que ordem o
 * terreno é gerado.
 * <p>
 * Para não quebrar nada, o chunk escolhido fica longe o bastante para a caverna inteira caber fora das peças da estrutura, e
 * é recusado se alguma outra estrutura passar por ali. As distâncias são só na horizontal, porque algumas estruturas
 * acertam a altura depois.
 */
public final class AbandonedPlaces {
    public static final TagKey<Structure> ABANDONED = TagKey.create(Registries.STRUCTURE, PoisonDragons.id("abandoned"));
    /** Até onde uma caverna alcança a partir do meio do chunk: o gerador só escreve em 3x3 chunks. */
    public static final int CAVE_REACH = 24;
    /** Distância do meio do ninho até a peça mais próxima da estrutura. */
    public static final int NEAREST = CAVE_REACH + 6, FARTHEST = 72;
    /** Até quantos chunks de distância uma estrutura é visível para quem está gerando o terreno. */
    private static final int VIEW = 8;
    private static final long NO_NEST = Long.MIN_VALUE;
    /** O chunk do ninho de cada estrutura já calculada: os vizinhos todos perguntam a mesma coisa. */
    private static final Map<Key, Long> NESTS = new LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Long> eldest) {
            return this.size() > 512;
        }
    };

    private record Key(long seed, long chunk, int structure, int kind) {
    }

    private AbandonedPlaces() {
    }

    /** Se é neste chunk que alguma estrutura abandonada tem o ninho dela, com a caverna inteira livre de estruturas. */
    public static boolean nestsHere(WorldGenRegion region, ChunkPos here, int oneIn) {
        return nestsHere(region, here, oneIn, 0);
    }

    /** {@code kind} separa os sorteios: 0 para a caverna, 1 para o ninho de superfície. */
    static boolean nestsHere(WorldGenRegion region, ChunkPos here, int oneIn, int kind) {
        Registry<Structure> registry = region.registryAccess().registryOrThrow(Registries.STRUCTURE);
        boolean chosen = false;
        for (int dx = -VIEW; dx <= VIEW && !chosen; dx++) {
            for (int dz = -VIEW; dz <= VIEW && !chosen; dz++) {
                ChunkAccess chunk = region.getChunk(here.x + dx, here.z + dz, ChunkStatus.STRUCTURE_STARTS, false);
                if (chunk == null) {
                    continue;
                }
                for (Map.Entry<Structure, StructureStart> e : chunk.getAllStarts().entrySet()) {
                    if (e.getValue().isValid() && isAbandoned(registry, e.getKey(), e.getValue())
                            && nestOf(region.getSeed(), registry.getId(e.getKey()), e.getValue(), oneIn, kind) == here.toLong()) {
                        chosen = true;
                        break;
                    }
                }
            }
        }
        return chosen && isClear(region, here, Integer.MIN_VALUE);
    }

    /** As da tag, e as vilas que nasceram abandonadas (as peças delas vêm da pasta dos zumbis). */
    public static boolean isAbandoned(Registry<Structure> registry, Structure structure, StructureStart start) {
        Holder<Structure> holder = registry.wrapAsHolder(structure);
        return holder.is(ABANDONED) || holder.is(StructureTags.VILLAGE) && isZombieVillage(start);
    }

    private static boolean isZombieVillage(StructureStart start) {
        for (StructurePiece piece : start.getPieces()) {
            if (piece instanceof PoolElementStructurePiece pool && pool.getElement().toString().contains("/zombie/")) {
                return true;
            }
        }
        return false;
    }

    /** Chunk do ninho desta estrutura ({@link ChunkPos#toLong}), ou {@link #NO_NEST}. */
    private static long nestOf(long seed, int structure, StructureStart start, int oneIn, int kind) {
        ChunkPos at = start.getChunkPos();
        RandomSource random = RandomSource.create(kind * 0x5851F42D4C957F2DL ^ seed ^ at.toLong() * 0x9E3779B97F4A7C15L ^ structure * 0x632BE59BD9B4E019L);
        random.nextInt(); // sementes parecidas começam parecidas
        if (random.nextInt(oneIn) != 0) {
            return NO_NEST;
        }
        Key key = new Key(seed, at.toLong(), structure, kind);
        synchronized (NESTS) {
            Long known = NESTS.get(key);
            if (known != null) {
                return known;
            }
        }
        long nest = choose(at, boxes(start), random);
        synchronized (NESTS) {
            NESTS.put(key, nest);
        }
        return nest;
    }

    /** O chunk do ninho para uma estrutura com estas peças, ou null se não couber (para os testes). */
    @Nullable
    public static Long nestFor(ChunkPos start, List<BoundingBox> pieces, RandomSource random) {
        long nest = choose(start, pieces, random);
        return nest == NO_NEST ? null : nest;
    }

    /** Sorteia um chunk perto das peças, sem encostar nelas. */
    private static long choose(ChunkPos start, List<BoundingBox> pieces, RandomSource random) {
        List<ChunkPos> options = new ArrayList<>();
        for (int dx = -VIEW; dx <= VIEW; dx++) {
            for (int dz = -VIEW; dz <= VIEW; dz++) {
                ChunkPos chunk = new ChunkPos(start.x + dx, start.z + dz);
                double d = distance(chunk, pieces);
                if (d >= NEAREST && d <= FARTHEST) {
                    options.add(chunk);
                }
            }
        }
        return options.isEmpty() ? NO_NEST : options.get(random.nextInt(options.size())).toLong();
    }

    /** Nenhuma peça de estrutura nenhuma no alcance do ninho, das que chegam acima de {@code lowest}. Uma que comece longe demais para medir também conta. */
    static boolean isClear(WorldGenRegion region, ChunkPos here, int lowest) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                ChunkAccess chunk = region.getChunk(here.x + dx, here.z + dz, ChunkStatus.STRUCTURE_REFERENCES, false);
                if (chunk == null) {
                    continue;
                }
                for (Map.Entry<Structure, LongSet> e : chunk.getAllReferences().entrySet()) {
                    for (LongIterator it = e.getValue().iterator(); it.hasNext(); ) {
                        ChunkPos from = new ChunkPos(it.nextLong());
                        ChunkAccess origin = region.hasChunk(from.x, from.z) ? region.getChunk(from.x, from.z, ChunkStatus.STRUCTURE_STARTS, false) : null;
                        if (origin == null) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) <= 1) {
                                return false;
                            }
                            continue;
                        }
                        StructureStart start = origin.getStartForStructure(e.getKey());
                        if (start != null && start.isValid() && distance(here, boxes(start).stream().filter(b -> b.maxY() >= lowest).toList()) < CAVE_REACH + 2) {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    private static List<BoundingBox> boxes(StructureStart start) {
        return start.getPieces().stream().map(StructurePiece::getBoundingBox).toList();
    }

    /** Distância, na horizontal, do meio do chunk até a peça mais próxima. */
    public static double distance(ChunkPos chunk, List<BoundingBox> pieces) {
        int x = chunk.getMiddleBlockX(), z = chunk.getMiddleBlockZ();
        double best = Double.MAX_VALUE;
        for (BoundingBox b : pieces) {
            // maior dos dois eixos: a área que a caverna pode escrever é um quadrado
            double dx = Math.max(0, Math.max(b.minX() - x, x - b.maxX())), dz = Math.max(0, Math.max(b.minZ() - z, z - b.maxZ()));
            best = Math.min(best, Math.max(dx, dz));
        }
        return best;
    }
}
