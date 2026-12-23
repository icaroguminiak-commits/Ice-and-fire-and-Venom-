package com.glitchcat.poisondragons.network;

import com.glitchcat.poisondragons.PoisonDragons;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

/** Canal de rede do mod. Novos pacotes: registrar em {@link #register()} com o próximo id. */
public final class PDNetwork {
    private static final String VERSION = "4";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(PoisonDragons.id("main"),
            () -> VERSION, VERSION::equals, VERSION::equals);
    private static int nextId = 0;

    private PDNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(nextId++, SyncGenomePacket.class, SyncGenomePacket::encode, SyncGenomePacket::decode,
                SyncGenomePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, OpenDnaPacket.class, OpenDnaPacket::encode, OpenDnaPacket::decode,
                OpenDnaPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, SyncBondPacket.class, SyncBondPacket::encode, SyncBondPacket::decode,
                SyncBondPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, GesturePacket.class, GesturePacket::encode, GesturePacket::decode,
                GesturePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, TranscendPacket.class, TranscendPacket::encode, TranscendPacket::decode,
                TranscendPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, TranscendResultPacket.class, TranscendResultPacket::encode, TranscendResultPacket::decode,
                TranscendResultPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, SyncCollarPacket.class, SyncCollarPacket::encode, SyncCollarPacket::decode,
                SyncCollarPacket::handle, java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
    }
}
