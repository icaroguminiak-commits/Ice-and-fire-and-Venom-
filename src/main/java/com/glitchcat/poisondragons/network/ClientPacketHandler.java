package com.glitchcat.poisondragons.network;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.glitchcat.poisondragons.client.ClientHooks;
import com.glitchcat.poisondragons.client.screen.TranscendButton;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** Só carregada no cliente. */
public final class ClientPacketHandler {
    private ClientPacketHandler() {
    }

    public static void openDna(OpenDnaPacket msg) {
        Entity target = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(msg.entityId());
        if (target != null) {
            // só o servidor sabe da comida lendária; a tela lê daqui
            target.getPersistentData().putInt(com.glitchcat.poisondragons.genetics.Mutagen.KEY, msg.mutagen());
        }
        ClientHooks.openDnaScreen(msg.genome(), target, msg.title(), msg.partner(), msg.samples());
    }

    public static void syncCollar(SyncCollarPacket msg) {
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(msg.entityId()) instanceof EntityDragonBase dragon) {
            com.glitchcat.poisondragons.collar.DragonCollar.applySync(dragon, msg.collar());
        }
    }

    public static void syncBond(SyncBondPacket msg) {
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(msg.entityId()) instanceof EntityDragonBase dragon) {
            DragonBond.of(dragon).applySync(msg.friendship());
        }
    }

    public static void gesture(GesturePacket msg) {
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(msg.entityId()) instanceof EntityDragonBase dragon) {
            DragonBond.of(dragon).applyGesture(msg.gesture(), msg.targetId(), msg.item());
        }
    }

    public static void transcendResult(TranscendResultPacket msg) {
        TranscendButton.onResult(msg.result(), msg.tries(), msg.chance());
    }

    public static void applyGenome(SyncGenomePacket msg) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        Entity e = Minecraft.getInstance().level.getEntity(msg.entityId());
        if (e != null) {
            e.getCapability(DragonGenetics.CAP).ifPresent(c -> c.setGenome(msg.genome()));
        }
    }
}
