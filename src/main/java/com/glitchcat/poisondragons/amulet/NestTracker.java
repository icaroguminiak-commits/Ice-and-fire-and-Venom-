package com.glitchcat.poisondragons.amulet;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PoisonDragons;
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
 * Onde estão os dragões selvagens de estágio 5 que o mundo já gerou, para o amuleto não precisar procurar entidades: cada um
 * é anotado quando aparece e atualizado quando sai de perto. Fica salvo, então um ninho já visto continua sendo sentido
 * mesmo com o chunk dele descarregado.
 */
public final class NestTracker extends SavedData {
    private static final String ID = "poisondragons_elder_nests";
    public static final int STAGE = 5;

    /** Um dragão encontrado; {@code dragon} é null se ele não está carregado. */
    public record Found(Vec3 at, double distance, @Nullable EntityDragonBase dragon) {
    }

    private final Map<UUID, BlockPos> nests = new HashMap<>();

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
                data.nests.put(nest.getUUID("dragon"), BlockPos.of(nest.getLong("at")));
            }
        }
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag) {
        ListTag list = new ListTag();
        this.nests.forEach((dragon, at) -> {
            CompoundTag nest = new CompoundTag();
            nest.putUUID("dragon", dragon);
            nest.putLong("at", at.asLong());
            list.add(nest);
        });
        tag.put("nests", list);
        return tag;
    }

    /** Selvagem, vivo e do maior estágio. */
    public static boolean counts(EntityDragonBase dragon) {
        return dragon.isAlive() && !dragon.isModelDead() && !dragon.isTame() && dragon.getDragonStage() >= STAGE;
    }

    /** O mais próximo de {@code from} até {@code range} blocos. Esquece os que morreram ou foram domados. */
    @Nullable
    public Found nearest(ServerLevel level, Vec3 from, double range) {
        Found best = null;
        for (Iterator<Map.Entry<UUID, BlockPos>> it = this.nests.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, BlockPos> nest = it.next();
            Vec3 at = Vec3.atCenterOf(nest.getValue());
            // quem anda não vai longe entre uma leitura e outra: os de outro canto do mundo nem são procurados
            if (at.distanceTo(from) > range + 128.0D) {
                continue;
            }
            EntityDragonBase dragon = level.getEntity(nest.getKey()) instanceof EntityDragonBase d ? d : null;
            if (dragon != null ? !counts(dragon) : level.areEntitiesLoaded(ChunkPos.asLong(nest.getValue()))) {
                it.remove();
                this.setDirty();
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
        BlockPos at = dragon.blockPosition();
        if (!at.equals(this.nests.put(dragon.getUUID(), at))) {
            this.setDirty();
        }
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
            } else if (dragon.getDragonStage() >= STAGE) {
                data.put(dragon);
            }
        }
    }
}
