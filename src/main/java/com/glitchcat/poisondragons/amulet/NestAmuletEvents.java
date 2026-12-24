package com.glitchcat.poisondragons.amulet;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * O que o amuleto faz (servidor). Funciona como um sonar: um tinido que vem da direção do dragão, cada vez mais agudo e mais
 * rápido conforme se chega perto, com um risco de luz apontando para ele. Muito perto, o dragão ganha um contorno que
 * atravessa paredes por 5 segundos. O som e a luz só chegam a quem usa.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class NestAmuletEvents {
    /** De quanto em quanto tempo olha em volta, em ticks. */
    private static final int EVERY = 5;
    /** Espera entre dois tinidos, de perto e de longe. */
    public static final int FAST = 10, SLOW = 100;
    public static final int GLOW_TICKS = 100;
    /** Descanso do contorno, para ele não ficar aceso o tempo todo. */
    public static final int GLOW_REST = 500;

    private static final class State {
        private long nextPing;
        private long nextGlow;
    }

    private static final Map<Player, State> STATES = new WeakHashMap<>();

    private NestAmuletEvents() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide && event.player.tickCount % EVERY == 0) {
            sense(event.player);
        }
    }

    /** Uma olhada em volta. Devolve o dragão sentido, ou null sem amuleto ou sem dragão. */
    @Nullable
    public static NestTracker.Found sense(Player player) {
        if (!(player.level() instanceof ServerLevel level) || player.isSpectator()) {
            return null;
        }
        ItemStack amulet = ItemNestAmulet.worn(player);
        boolean greater = ItemNestAmulet.isGreater(amulet);
        int range = greater ? PDConfig.GREATER_AMULET_RANGE.get() : PDConfig.AMULET_RANGE.get();
        NestTracker.Found found = amulet.isEmpty() ? null
                : NestTracker.of(level).nearest(level, player.position(), range, greater ? NestTracker.YOUNGER_STAGE : NestTracker.STAGE);
        if (greater && PDConfig.GREATER_AMULET_SCOUTS.get()) {
            NestScout.of(level).look(level, player.position(), range, found == null ? range : found.distance());
        }
        State state = STATES.computeIfAbsent(player, p -> new State());
        long now = level.getGameTime();
        if (now < state.nextPing) {
            return null;
        }
        if (found == null) {
            state.nextPing = now + 20;
            return null;
        }
        state.nextPing = now + interval(found.distance(), range);
        int glow = PDConfig.AMULET_GLOW_RANGE.get();
        boolean close = found.dragon() != null && found.distance() <= glow;
        if (close && now >= state.nextGlow) {
            state.nextGlow = now + GLOW_REST;
            found.dragon().addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_TICKS, 0, false, false));
        }
        if (player instanceof ServerPlayer wearer) {
            ping(wearer, level, found, (float) (found.distance() / range), close, ItemNestAmulet.isMuted(amulet));
        }
        return found;
    }

    /** Quantos ticks até o próximo tinido: a raiz deixa a mudança mais fácil de notar na reta final. */
    public static int interval(double distance, double range) {
        return Mth.floor(Mth.lerp(Math.sqrt(Mth.clamp(distance / range, 0.0D, 1.0D)), FAST, SLOW));
    }

    private static void ping(ServerPlayer player, ServerLevel level, NestTracker.Found found, float far, boolean close, boolean muted) {
        Vec3 chest = player.position().add(0.0D, player.getBbHeight() * 0.7D, 0.0D);
        Vec3 dir = found.at().subtract(chest);
        dir = dir.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 1.0D, 0.0D) : dir.normalize();
        if (!muted) {
            Vec3 from = chest.add(dir.scale(5.0D));
            play(player, SoundEvents.AMETHYST_BLOCK_CHIME, from, 1.0F, Mth.lerp(Mth.sqrt(far), 1.9F, 0.7F));
            if (close) {
                play(player, SoundEvents.WARDEN_HEARTBEAT, from, 0.8F, 1.3F);
            }
        }
        for (int i = 0; i < 5; i++) {
            Vec3 at = chest.add(dir.scale(0.7D + i * 0.22D));
            level.sendParticles(player, CorruptionParticleOptions.core(CorruptionParticleOptions.VOID + i * 0.2F, 0.06F), true, at.x, at.y, at.z, 0, dir.x, dir.y, dir.z, 0.16D);
        }
    }

    private static void play(ServerPlayer player, SoundEvent sound, Vec3 at, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.PLAYERS, at.x, at.y, at.z,
                volume, pitch, player.getRandom().nextLong()));
    }
}
