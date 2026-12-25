package com.glitchcat.poisondragons.network;

import com.glitchcat.poisondragons.transcend.Transcendence;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: como foi a tentativa de transcender, quantas o dragão já fez e a chance (0 a 1) da próxima. */
public record TranscendResultPacket(Transcendence.Result result, int tries, double chance) {

    public static void encode(TranscendResultPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.result);
        buf.writeVarInt(msg.tries);
        buf.writeDouble(msg.chance);
    }

    public static TranscendResultPacket decode(FriendlyByteBuf buf) {
        return new TranscendResultPacket(buf.readEnum(Transcendence.Result.class), buf.readVarInt(), buf.readDouble());
    }

    public static void handle(TranscendResultPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.transcendResult(msg)));
        ctx.get().setPacketHandled(true);
    }
}
