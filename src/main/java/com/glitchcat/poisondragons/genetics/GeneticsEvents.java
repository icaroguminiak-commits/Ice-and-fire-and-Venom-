package com.glitchcat.poisondragons.genetics;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.network.PDNetwork;
import com.glitchcat.poisondragons.network.SyncGenomePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/** Anexa a capability de genética, cria genomas selvagens e sincroniza com os clientes. */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class GeneticsEvents {
    private GeneticsEvents() {
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        Entity e = event.getObject();
        if (e instanceof EntityDragonBase || e instanceof EntityDragonEgg) {
            event.addCapability(DragonGenetics.ID, new DragonGenetics());
        }
    }

    /** Dragão selvagem sem genoma (gerado no mundo, ovo do Ice and Fire, ovo de criação): cria a partir da variante. */
    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof EntityDragonBase dragon && !dragon.level().isClientSide
                && DragonGenetics.genomeOf(dragon) == null) {
            DragonGenetics.getOrCreate(dragon);
        }
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        Entity target = event.getTarget();
        if (event.getEntity() instanceof ServerPlayer player && (target instanceof EntityDragonBase || target instanceof EntityDragonEgg)) {
            DragonGenome genome = DragonGenetics.genomeOf(target);
            if (genome != null) {
                PDNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncGenomePacket(target.getId(), genome));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        private ModBus() {
        }

        @SubscribeEvent
        public static void registerCaps(RegisterCapabilitiesEvent event) {
            event.register(DragonGenetics.class);
        }
    }
}
