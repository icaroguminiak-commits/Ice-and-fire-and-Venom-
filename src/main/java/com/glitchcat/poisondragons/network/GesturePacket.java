package com.glitchcat.poisondragons.network;

import com.glitchcat.poisondragons.bond.Gesture;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> cliente: um dragão começou (ou parou, com {@link Gesture#NONE}) uma demonstração de carinho.
 *
 * @param targetId para quem é, ou -1
 * @param item     o presente na boca, se houver
 */
public record GesturePacket(int entityId, Gesture gesture, int targetId, ItemStack item) {

    public static void encode(GesturePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeByte(msg.gesture.ordinal());
        buf.writeVarInt(msg.targetId + 1);
        buf.writeItem(msg.item);
    }

    public static GesturePacket decode(FriendlyByteBuf buf) {
        return new GesturePacket(buf.readVarInt(), Gesture.byOrdinal(buf.readByte()), buf.readVarInt() - 1, buf.readItem());
    }

    public static void handle(GesturePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.gesture(msg)));
        ctx.get().setPacketHandled(true);
    }
}
