package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.IafConfig;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.amulet.NestScout;
import com.glitchcat.poisondragons.amulet.NestTracker;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Pesquisa num mundo de verdade (vitrine com o filtro "ninhos"): primeiro o Amuleto Farejador Maior num lugar onde ninguém foi,
 * com as chances normais; depois a previsão das cavernas contra as que nasceram; por fim, com ninho garantido, um pedaço de cada
 * bioma dos outros mods, para conferir se os ninhos nascem neles.
 */
final class NestSurvey {
    static final List<ServerLevel> LEVELS = new ArrayList<>();
    private static final String[] DRAGONS = {"poison", "sculk", "water", "bacteria", "ghost", "wind", "end"};

    private NestSurvey() {
    }

    static void start(ServerPlayer p, List<BlockPos> photos, Runnable done) {
        List<Runnable> work = new ArrayList<>();
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 8; i++) {
            BlockPos at = new BlockPos(6000 + i * 9000, 160, -7000);
            if (i == 5) {
                work.add(() -> rarity(6000, 100000)); // cavernas raras: o amuleto tem de procurar longe
            }
            work.add(() -> p.teleportTo(level, at.getX(), at.getY(), at.getZ(), 0F, 0F));
            work.add(() -> {
                System.out.println("VITRINE chances das cavernas: " + PDConfig.CAVE_CHANCE.get() + " " + PDConfig.SCULK_CAVE_CHANCE.get() + " " + PDConfig.WATER_CAVE_CHANCE.get()
                        + " " + PDConfig.BACTERIA_CAVE_CHANCE.get() + " " + PDConfig.GHOST_CAVE_CHANCE.get() + " " + PDConfig.WIND_CAVE_CHANCE.get()
                        + "; Ice and Fire " + IafConfig.generateDragonDenChance + "; distância entre ninhos " + IafConfig.dangerousWorldGenSeparationLimit);
                long from = System.nanoTime();
                long[] cost = {0, 0, 0};
                search = () -> seek(p, level, from, cost);
            });
        }
        work.add(() -> {
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            rarity(24, 1000);
        });
        for (int row = 0; row < 22; row++) {
            int r = row;
            work.add(() -> compare(level, r));
        }
        work.add(() -> rarity(1, 1));
        List<ServerLevel> levels = new ArrayList<>(List.of(level));
        ServerLevel aether = level.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation("aether", "the_aether")));
        if (aether != null) {
            levels.add(aether);
        }
        // só os biomas cujo id começa assim (e um pedaço maior de cada um)
        String only = System.getenv("POISONDRAGONS_BIOMAS");
        for (ServerLevel in : levels) {
            for (Holder<Biome> biome : in.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()) {
                String id = biome.unwrapKey().orElseThrow().location().toString();
                if (only != null ? id.startsWith(only) : !id.startsWith("minecraft:") || !net.minecraftforge.fml.ModList.get().isLoaded("biomeswevegone")) {
                    work.add(() -> biome(in, biome, id, photos, only != null ? 5 : 2));
                }
            }
        }
        work.add(done);
        queue.addAll(work);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(NestSurvey::onTick);
        listen();
    }

    private static final java.util.ArrayDeque<Runnable> queue = new java.util.ArrayDeque<>();
    /** O jogador com o amuleto, procurando: devolve true quando terminou. */
    private static java.util.function.BooleanSupplier search;
    private static int ticks;

    /** Um trabalho por tique, para o terreno poder ser gerado entre um e outro. */
    private static void onTick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || queue.isEmpty() && search == null) {
            return;
        }
        if (search != null) {
            if (++ticks % 5 == 0 && search.getAsBoolean()) {
                search = null;
            }
            return;
        }
        try {
            queue.remove().run();
        } catch (Exception e) {
            System.out.println("VITRINE erro na pesquisa: " + e);
            e.printStackTrace();
        }
    }

    /** O jogador com o amuleto na mão, parado, até ele achar um dragão ou a busca parar. */
    private static boolean seek(ServerPlayer p, ServerLevel level, long from, long[] cost) {
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(PDItems.GREATER_WYRMSEEKER_AMULET.get()));
        long t = System.nanoTime();
        NestScout.of(level).look(level, p.position(), 750, 750);
        t = System.nanoTime() - t;
        cost[0] += t;
        cost[1] = Math.max(cost[1], t);
        cost[2]++;
        NestTracker.Found found = NestTracker.of(level).nearest(level, p.position(), 750, NestTracker.YOUNGER_STAGE);
        double seconds = (System.nanoTime() - from) / 1.0E9;
        if (found != null || seconds > 90) {
            System.out.printf("VITRINE faro em %s: %s em %.1f s; custo por olhada: média %.2f ms, pior %.2f ms, %d olhadas%n", p.blockPosition().toShortString(),
                    found == null ? "nada" : "dragão a " + (int) found.distance() + " blocos em " + BlockPos.containing(found.at()).toShortString() + (found.dragon() == null ? "" : " " + found.dragon().getType().toShortString() + " " + found.dragon().getDragonStage()), seconds, cost[0] / 1.0E6 / cost[2], cost[1] / 1.0E6, cost[2]);
            return true;
        }
        return false;
    }

    private static void rarity(int caves, int roosts) {
        for (ForgeConfigSpec.IntValue v : new ForgeConfigSpec.IntValue[]{PDConfig.CAVE_CHANCE, PDConfig.SCULK_CAVE_CHANCE, PDConfig.WATER_CAVE_CHANCE,
                PDConfig.BACTERIA_CAVE_CHANCE, PDConfig.GHOST_CAVE_CHANCE, PDConfig.WIND_CAVE_CHANCE}) {
            v.set(caves);
        }
        IafConfig.generateDragonDenChance = caves == 1 ? 100000 : caves;
        IafConfig.dangerousWorldGenSeparationLimit = 40;
        for (PDConfig.Roost r : new PDConfig.Roost[]{PDConfig.POISON_ROOST, PDConfig.SCULK_ROOST, PDConfig.WATER_ROOST, PDConfig.BACTERIA_ROOST, PDConfig.GHOST_ROOST,
                PDConfig.WIND_ROOST, PDConfig.END_ROOST}) {
            r.chance().set(roosts);
        }
    }

    /** Os dragões que o terreno trouxe, por chunk: eles só aparecem nas buscas do jogo um tique depois. */
    private static final Map<String, List<EntityDragonBase>> born = new TreeMap<>();

    private static void onJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof EntityDragonBase d && event.getLevel() instanceof ServerLevel level) {
            born.computeIfAbsent(level.dimension().location() + "/" + d.chunkPosition().toLong(), k -> new ArrayList<>()).add(d);
        }
    }

    static void listen() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(NestSurvey::onJoin);
    }

    /** Quantos dragões de cada tipo e estágio o terreno trouxe. */
    static Map<String, Integer> tally() {
        Map<String, Integer> out = new TreeMap<>();
        born.values().forEach(list -> list.forEach(d -> out.merge(d.getType().toShortString() + " " + d.getDragonStage(), 1, Integer::sum)));
        return out;
    }

    private static int caves, foreseen, maybe;

    /** Uma fileira de chunks: toda caverna que nasceu tem de ter sido prevista. */
    private static void compare(ServerLevel level, int row) {
        for (int z = 0; z < 22; z++) {
            ChunkPos chunk = new ChunkPos(-600 + row, 500 + z);
            boolean may = NestScout.of(level).mayNest(level, chunk);
            level.getChunk(chunk.x, chunk.z);
            boolean dragon = !dragons(level, chunk).stream().filter(d -> d.getDragonStage() >= 4 && !d.getType().toShortString().startsWith("end")).toList().isEmpty();
            caves += dragon ? 1 : 0;
            foreseen += dragon && may ? 1 : 0;
            maybe += may ? 1 : 0;
        }
        if (row == 21) {
            System.out.println("VITRINE previsão: " + caves + " cavernas em 484 chunks, " + foreseen + " previstas; " + maybe + " chunks apontados");
        }
    }

    private static List<EntityDragonBase> dragons(ServerLevel level, ChunkPos chunk) {
        return born.getOrDefault(level.dimension().location() + "/" + chunk.toLong(), List.of());
    }

    /** Um pedaço do bioma, com ninho garantido. */
    private static void biome(ServerLevel level, Holder<Biome> biome, String id, List<BlockPos> photos, int radius) {
        List<String> wanted = new ArrayList<>();
        for (String dragon : DRAGONS) {
            if (biome.is(TagKey.create(Registries.BIOME, PoisonDragons.id("has_" + dragon + "_dragon_nests")))) {
                wanted.add(dragon);
            }
        }
        if (wanted.isEmpty() || wanted.equals(List.of("end"))) {
            System.out.println("VITRINE bioma " + id + ": nenhum dragão");
            return;
        }
        var at = level.findClosestBiome3d(b -> b.equals(biome), new BlockPos(3000, 70, 3000), 4800, 64, 64);
        if (at == null) {
            System.out.println("VITRINE bioma " + id + ": " + wanted + " (não achado por perto)");
            return;
        }
        ChunkPos center = new ChunkPos(at.getFirst());
        Map<String, Integer> found = new TreeMap<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);
                level.getChunk(chunk.x, chunk.z);
                for (EntityDragonBase d : dragons(level, chunk)) {
                    String kind = d.getType().toShortString().replace("_dragon", "") + " " + d.getDragonStage();
                    if (d.getDragonStage() == 3 && !found.containsKey(kind) && photos.size() < 12 && photos.stream().noneMatch(q -> q.distManhattan(d.blockPosition()) < 100)
                            && seen.merge(kind + level.dimension().location(), 1, Integer::sum) <= 2) {
                        photos.add(d.blockPosition());
                        LEVELS.add(level);
                        System.out.println("VITRINE foto " + (photos.size() - 1) + ": " + kind + " em " + id + " " + d.blockPosition().toShortString());
                    }
                    found.merge(kind, 1, Integer::sum);
                }
            }
        }
        System.out.println("VITRINE bioma " + id + ": " + wanted + " -> " + found);
    }

    private static final Map<String, Integer> seen = new TreeMap<>();
}
