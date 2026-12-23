package com.glitchcat.poisondragons.network;

import com.glitchcat.poisondragons.genetics.DragonGenome;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Servidor -> cliente: abre a tela do Verificador de DNA com o genoma completo, inclusive os genes dos pais.
 *
 * @param samples amostras que ainda dá para tirar do dragão sem matar, ou -1 (ovo)
 */
public record OpenDnaPacket(int entityId, DragonGenome genome, Component title, @Nullable CompoundTag partner,
                            int samples, int mutagen) {

    public static void encode(OpenDnaPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeNbt(msg.genome.save());
        buf.writeComponent(msg.title);
        buf.writeNbt(msg.partner);
        buf.writeVarInt(msg.samples + 1);
        buf.writeVarInt(msg.mutagen);
    }

    public static OpenDnaPacket decode(FriendlyByteBuf buf) {
        return new OpenDnaPacket(buf.readVarInt(), DragonGenome.fromTag(Objects.requireNonNull(buf.readNbt())), buf.readComponent(), buf.readNbt(),
                buf.readVarInt() - 1, buf.readVarInt());
    }

    public static void handle(OpenDnaPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.openDna(msg)));
        ctx.get().setPacketHandled(true);
    }
}
