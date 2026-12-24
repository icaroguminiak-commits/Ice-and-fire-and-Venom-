package com.glitchcat.poisondragons.amulet;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PoisonDragons;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Onde estão os dragões selvagens de estágio 4 e 5 que o mundo já gerou, para o amuleto não precisar procurar entidades: cada um
 * é anotado quando aparece e atualizado quando sai de perto. Fica salvo, então um ninho já visto continua sendo sentido
 * mesmo com o chunk dele descarregado.
 */
public final class NestTracker extends SavedData {
    private static final String ID = "poisondragons_elder_nests";
    public static final int STAGE = 5;
    /** Os que o Amuleto Farejador Maior também sente. */
    public static final int YOUNGER_STAGE = 4;
    private static final int DAY = 24000;

    /** Um dragão encontrado; {@code dragon} é null se ele não está carregado. */
    public record Found(Vec3 at, double distance, @Nullable EntityDragonBase dragon) {
    }

    private record Nest(BlockPos at, int stage) {
    }

    private final Map<UUID, Nest> nests = new HashMap<>();
    /** Quadrados de terreno cujos arquivos o {@link NestScout} já leu, e chunks em que ele já foi ver se nasceu um dragão. */
    private final LongSet read = new LongOpenHashSet(), checked = new LongOpenHashSet();

    private NestTracker() {
    }

    public static NestTracker of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(NestTracker::load, NestTracker::new, ID);
    }

    private static NestTracker load(CompoundTag tag) {
        NestTracker data = new NestTracker();
        ListTag list = tag.getList("nests", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag nest = list.getCompound(i);
            if (nest.hasUUID("dragon")) {
                data.nests.put(nest.getUUID("dragon"), new Nest(BlockPos.of(nest.getLong("at")), nest.contains("stage") ? nest.getInt("stage") : STAGE));
            }
        }
        data.read.addAll(new LongArrayList(tag.getLongArray("read")));
        data.checked.addAll(new LongArrayList(tag.getLongArray("checked")));
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag) {
        ListTag list = new ListTag();
        this.nests.forEach((dragon, at) -> {
            CompoundTag nest = new CompoundTag();
            nest.putUUID("dragon", dragon);
            nest.putLong("at", at.at.asLong());
            nest.putInt("stage", at.stage);
            list.add(nest);
        });
        tag.put("nests", list);
        tag.putLongArray("read", this.read.toLongArray());
        tag.putLongArray("checked", this.checked.toLongArray());
        return tag;
    }

    /** Selvagem, vivo e de estágio 4 para cima. */
    public static boolean counts(EntityDragonBase dragon) {
        return dragon.isAlive() && !dragon.isModelDead() && !dragon.isTame() && dragon.getDragonStage() >= YOUNGER_STAGE;
    }

    /** O mais próximo de {@code from} até {@code range} blocos, de {@code stage} para cima. Esquece os que morreram ou foram domados. */
    @Nullable
    public Found nearest(ServerLevel level, Vec3 from, double range, int stage) {
        Found best = null;
        for (Iterator<Map.Entry<UUID, Nest>> it = this.nests.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Nest> nest = it.next();
            Vec3 at = Vec3.atCenterOf(nest.getValue().at);
            // quem anda não vai longe entre uma leitura e outra: os de outro canto do mundo nem são procurados
            if (at.distanceTo(from) > range + 128.0D) {
                continue;
            }
            EntityDragonBase dragon = level.getEntity(nest.getKey()) instanceof EntityDragonBase d ? d : null;
            if (dragon != null ? !counts(dragon) : level.areEntitiesLoaded(ChunkPos.asLong(nest.getValue().at))) {
                it.remove();
                this.setDirty();
                continue;
            }
            if ((dragon != null ? dragon.getDragonStage() : nest.getValue().stage) < stage) {
                continue;
            }
            if (dragon != null) {
                at = dragon.getBoundingBox().getCenter();
            }
            double distance = at.distanceTo(from);
            if (distance <= range && (best == null || distance < best.distance())) {
                best = new Found(at, distance, dragon);
            }
        }
        return best;
    }

    private void put(EntityDragonBase dragon) {
        this.put(dragon.getUUID(), new Nest(dragon.blockPosition(), dragon.getDragonStage()));
    }

    private void put(UUID dragon, Nest nest) {
        if (!nest.equals(this.nests.put(dragon, nest))) {
            this.setDirty();
        }
    }

    /** Anota um dragão lido do arquivo do mundo. */
    void recall(ServerLevel level, CompoundTag dragon) {
        int days = dragon.getInt("AgeTicks") / DAY;
        ListTag pos = dragon.getList("Pos", Tag.TAG_DOUBLE);
        if (days < 75 || dragon.getBoolean("TamedDragon") || dragon.hasUUID("Owner") || dragon.getBoolean("ModelDead") || !dragon.hasUUID("UUID")
                || pos.size() != 3 || level.getEntity(dragon.getUUID("UUID")) != null || this.nests.containsKey(dragon.getUUID("UUID"))) {
            return;
        }
        this.put(dragon.getUUID("UUID"), new Nest(BlockPos.containing(pos.getDouble(0), pos.getDouble(1), pos.getDouble(2)), days < 100 ? YOUNGER_STAGE : STAGE));
    }

    boolean wasRead(long cell) {
        return this.read.contains(cell);
    }

    void markRead(long cell) {
        this.read.add(cell);
        this.setDirty();
    }

    public boolean wasChecked(long chunk) {
        return this.checked.contains(chunk);
    }

    void check(long chunk) {
        this.checked.add(chunk);
        this.setDirty();
    }

    @Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onJoin(EntityJoinLevelEvent event) {
            if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof EntityDragonBase dragon && counts(dragon)) {
                of(level).put(dragon);
            }
        }

        @SubscribeEvent
        public static void onLeave(EntityLeaveLevelEvent event) {
            if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof EntityDragonBase dragon)) {
                return;
            }
            NestTracker data = of(level);
            Entity.RemovalReason reason = dragon.getRemovalReason();
            if (reason != null && reason.shouldDestroy() || dragon.isTame() || dragon.isModelDead()) {
                if (data.nests.remove(dragon.getUUID()) != null) {
                    data.setDirty();
                }
            } else if (dragon.getDragonStage() >= YOUNGER_STAGE) {
                data.put(dragon);
            }
        }
    }
}
