package com.glitchcat.poisondragons.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Onde já nasceram cavernas de sculk, para elas guardarem distância entre si. Não usa o registro do Ice and Fire
 * ({@code IafWorldData}): ele lembra a última tentativa de cada ninho mesmo quando ela é recusada, e numa Deep Dark, onde
 * todas as tentativas ficam juntas, uma recusa bloqueava as seguintes em cadeia. As cavernas dos outros dragões ficam
 * bem mais perto da superfície, então não precisam contar aqui.
 */
final class SculkCaveData extends SavedData {
    private static final String ID = "poisondragons_sculk_caves";
    /** Distância mínima (blocos, na horizontal) entre duas cavernas. */
    static final int SPACING = 256;

    private final List<BlockPos> caves = new ArrayList<>();

    private SculkCaveData() {
    }

    private static SculkCaveData load(CompoundTag tag) {
        SculkCaveData data = new SculkCaveData();
        for (long at : tag.getLongArray("caves")) {
            data.caves.add(BlockPos.of(at));
        }
        return data;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag) {
        synchronized (SculkCaveData.class) {
            tag.putLongArray("caves", caves.stream().map(BlockPos::asLong).toList());
        }
        return tag;
    }

    /** Reserva o lugar, se não houver outra caverna por perto. O terreno é gerado em várias threads. */
    static boolean claim(ServerLevel level, BlockPos pos) {
        synchronized (SculkCaveData.class) {
            SculkCaveData data = level.getDataStorage().computeIfAbsent(SculkCaveData::load, SculkCaveData::new, ID);
            for (BlockPos other : data.caves) {
                double dx = other.getX() - pos.getX(), dz = other.getZ() - pos.getZ();
                if (dx * dx + dz * dz < (double) SPACING * SPACING) {
                    return false;
                }
            }
            data.caves.add(pos.immutable());
            data.setDirty();
            return true;
        }
    }
}
