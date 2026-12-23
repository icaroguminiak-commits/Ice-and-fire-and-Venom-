package com.glitchcat.poisondragons.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: o colar que um dragão está usando (vazio: nenhum). */
public record SyncCollarPacket(int entityId, ItemStack collar) {

    public static void encode(SyncCollarPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeItem(msg.collar);
    }

    public static SyncCollarPacket decode(FriendlyByteBuf buf) {
        return new SyncCollarPacket(buf.readVarInt(), buf.readItem());
    }

    public static void handle(SyncCollarPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.syncCollar(msg)));
        ctx.get().setPacketHandled(true);
    }
}
