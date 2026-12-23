package com.glitchcat.poisondragons.network;

import com.glitchcat.poisondragons.genetics.DragonGenome;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Servidor -> cliente: o genoma de um dragão ou ovo (null = remover), só com os genes dele. Os genes dos pais, que triplicam
 * o tamanho, vão no {@link OpenDnaPacket} para quem usar o Verificador de DNA.
 */
public record SyncGenomePacket(int entityId, @Nullable DragonGenome genome) {

    public static void encode(SyncGenomePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeNbt(msg.genome == null ? null : msg.genome.saveShown());
    }

    public static SyncGenomePacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        CompoundTag tag = buf.readNbt();
        return new SyncGenomePacket(id, tag == null ? null : DragonGenome.fromTag(tag));
    }

    public static void handle(SyncGenomePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.applyGenome(msg)));
        ctx.get().setPacketHandled(true);
    }
}
