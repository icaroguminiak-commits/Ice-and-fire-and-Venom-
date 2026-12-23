package com.glitchcat.poisondragons.network;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.transcend.Transcendence;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** Cliente -> servidor: o dono pediu que o dragão tente transcender. O servidor confere tudo e responde o resultado. */
public record TranscendPacket(int dragonId) {

    public static void encode(TranscendPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.dragonId);
    }

    public static TranscendPacket decode(FriendlyByteBuf buf) {
        return new TranscendPacket(buf.readVarInt());
    }

    public static void handle(TranscendPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.isAlive() && player.level().getEntity(msg.dragonId) instanceof EntityDragonBase dragon) {
                Transcendence.Result result = Transcendence.attempt(player, dragon);
                PDNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new TranscendResultPacket(result, Transcendence.tries(dragon)));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
