package com.glitchcat.poisondragons.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: a amizade de um dragão com o dono (0 a 100). */
public record SyncBondPacket(int entityId, float friendship) {

    public static void encode(SyncBondPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeFloat(msg.friendship);
    }

    public static SyncBondPacket decode(FriendlyByteBuf buf) {
        return new SyncBondPacket(buf.readVarInt(), buf.readFloat());
    }

    public static void handle(SyncBondPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.syncBond(msg)));
        ctx.get().setPacketHandled(true);
    }
}
