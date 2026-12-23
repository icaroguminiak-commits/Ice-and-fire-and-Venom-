package com.glitchcat.poisondragons.bond;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.network.GesturePacket;
import com.glitchcat.poisondragons.network.PDNetwork;
import com.glitchcat.poisondragons.network.SyncBondPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A amizade entre um dragão domesticado e o dono, de 0 a 100, e o carinho que ele está fazendo agora.
 * <p>
 * A amizade fica nos dados persistentes da entidade: acompanha o dragão no save, no chifre e no cristal. Ela é do dono
 * atual; com um dono novo, começa outra vez. No cliente, este objeto é a cópia sincronizada, com o que a animação precisa.
 */
public final class DragonBond {
    public static final float MAX = 100F;
    /** Com quanto começa um dragão recém-domesticado e um que nasceu do ovo com você. */
    public static final float START = 10F;
    public static final float START_HATCHLING = 25F;
    private static final String TAG = "PoisonDragonsBond";

    /** Uma animação em andamento no cliente. */
    public static final class Playing {
        public final Gesture gesture;
        public final int target;
        public final ItemStack item;
        /** Na idade ({@code tickCount}) do dragão no cliente. */
        public final float start;
        public float end;

        Playing(Gesture gesture, int target, ItemStack item, float start) {
            this.gesture = gesture;
            this.target = target;
            this.item = item;
            this.start = start;
            this.end = gesture.ticks < 0 ? Float.POSITIVE_INFINITY : start + gesture.ticks;
        }

        /** Quanto da pose vale agora, de 0 a 1: entra e sai com suavidade. */
        public float weight(float age) {
            float in = Mth.clamp((age - start) / 9F, 0F, 1F);
            float out = Mth.clamp((end - age) / 9F, 0F, 1F);
            float w = Math.min(in, out);
            return w * w * (3F - 2F * w);
        }
    }

    private final EntityDragonBase dragon;
    private float friendship;
    @Nullable
    private UUID owner;
    /** Onde estava na última conta do passeio montado. */
    private Vec3 rideSpot = Vec3.ZERO;
    /** Quem decide o que fazer com o dono; só no servidor. */
    final AffectionBrain brain;
    /** As manias dele, também só no servidor. */
    final QuirkBrain quirks;

    // cliente
    @Nullable
    public Playing playing;
    @Nullable
    public Playing fading;

    public DragonBond(EntityDragonBase dragon) {
        this.dragon = dragon;
        this.brain = new AffectionBrain(dragon, this);
        this.quirks = new QuirkBrain(dragon, this);
        CompoundTag t = dragon.getPersistentData().getCompound(TAG);
        this.friendship = Mth.clamp(t.getFloat("Friendship"), 0F, MAX);
        this.owner = t.hasUUID("Owner") ? t.getUUID("Owner") : null;
        this.brain.load(t);
        this.quirks.load(t);
    }

    public static DragonBond of(EntityDragonBase dragon) {
        return ((BondHolder) dragon).poisondragons$bond();
    }

    void save() {
        CompoundTag t = new CompoundTag();
        t.putFloat("Friendship", friendship);
        if (owner != null) {
            t.putUUID("Owner", owner);
        }
        brain.save(t);
        quirks.save(t);
        dragon.getPersistentData().put(TAG, t);
    }

    // ------------------------------------------------------------------------------------------------ amizade

    public float friendship() {
        return friendship;
    }

    public int percent() {
        return (int) friendship;
    }

    /** Amizade no máximo: valem os bônus da espécie. */
    public boolean isBestFriend() {
        return friendship >= MAX;
    }

    public Personality personality() {
        return DragonGenetics.getOrCreate(dragon).personality();
    }

    /** Servidor: confere se o dono é o mesmo de antes; se mudou, a amizade começa do início. */
    void checkOwner() {
        UUID now = dragon.isTame() ? dragon.getOwnerUUID() : null;
        if (now == null || now.equals(owner)) {
            return;
        }
        owner = now;
        friendship = dragon.getDragonStage() <= 1 ? START_HATCHLING : START;
        quirks.forget();
        save();
        sync();
    }

    /** Mudou de dono por adoção: a amizade recomeça, e o que sente saudade estranha mais. */
    void adopted() {
        brain.reset();
        checkOwner();
        if (personality().has(Quirk.HOMESICK)) {
            set(START / 2F);
        }
    }

    /** Soma (ou tira) amizade. O que se ganha depende da personalidade e da config; o que se perde, não. */
    public void add(float amount) {
        if (dragon.level().isClientSide || !dragon.isTame()) {
            return;
        }
        checkOwner();
        if (amount > 0F) {
            amount *= personality().trustFactor() * PDConfig.FRIENDSHIP_RATE.get().floatValue();
        }
        set(friendship + amount);
    }

    /** Montado pelo dono, a cada 10 segundos: conta se o passeio andou mesmo, e não só ficou parado na sela. */
    void ridden() {
        Vec3 here = dragon.position();
        if (here.distanceToSqr(rideSpot) > 64.0) {
            if (rideSpot != Vec3.ZERO) {
                add(BondEvents.RIDE);
            }
            rideSpot = here;
        }
    }

    public void set(float value) {
        float before = friendship;
        friendship = Mth.clamp(value, 0F, MAX);
        if (friendship == before) {
            return;
        }
        save();
        if ((int) before != (int) friendship) {
            sync();
        }
        if (friendship >= MAX && dragon.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HEART, dragon.getX(), dragon.getY() + dragon.getBbHeight() * 0.8, dragon.getZ(), 12,
                    dragon.getBbWidth() * 0.4, dragon.getBbHeight() * 0.3, dragon.getBbWidth() * 0.4, 0.0);
            if (dragon.getOwner() instanceof ServerPlayer player) {
                player.playNotifySound(SoundEvents.PLAYER_LEVELUP, dragon.getSoundSource(), 0.7F, 1.3F);
                player.sendSystemMessage(Component.translatable("poisondragons.bond.best_friend", dragon.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
                BondPerk perk = BondPerk.of(dragon);
                if (perk != null && PDConfig.FRIENDSHIP_PERKS.get()) {
                    player.sendSystemMessage(Component.translatable("poisondragons.bond.perk", Component.translatable(perk.translationKey()))
                            .withStyle(ChatFormatting.GRAY));
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ rede

    private void sync() {
        if (dragon.isAddedToWorld()) {
            PDNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon), new SyncBondPacket(dragon.getId(), friendship));
        }
    }

    /** Conta para quem passou a ver o dragão: a amizade e o gesto demorado (guarda, deitado) que já estava em curso. */
    void syncTo(ServerPlayer player) {
        PDNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncBondPacket(dragon.getId(), friendship));
        GesturePacket now = brain.current();
        if (now != null) {
            PDNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), now);
        }
    }

    /** Servidor: mostra um gesto a todos em volta, sem passar pelas decisões do dragão. */
    public void show(Gesture gesture, @Nullable LivingEntity target, ItemStack item) {
        PDNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> dragon),
                new GesturePacket(dragon.getId(), gesture, target == null ? -1 : target.getId(), item));
    }

    /** Cliente. */
    public void applySync(float value) {
        this.friendship = value;
    }

    /** Cliente: começa um gesto; o anterior vai sumindo enquanto o novo entra. */
    public void applyGesture(Gesture gesture, int target, ItemStack item) {
        float now = dragon.tickCount;
        if (playing != null) {
            playing.end = Math.min(playing.end, now + 9F);
            fading = playing;
            playing = null;
        }
        if (gesture != Gesture.NONE) {
            playing = new Playing(gesture, target, item, now);
        }
    }

    /** Cliente: o corpo deve estar deitado, como o Ice and Fire desenha quem dorme. */
    public boolean lyingPose() {
        return playing != null && playing.gesture == Gesture.SNUGGLE;
    }

    /** Cliente: o corpo deve estar na pose sentada. */
    public boolean seatedPose() {
        return playing != null && playing.gesture.seated;
    }

    /** Nos dois lados: o dono vai na boca, como um filhote, e não na sela. */
    public boolean hauling() {
        return dragon.level().isClientSide ? playing != null && playing.gesture == Gesture.HAUL : quirks.carrying();
    }

    /** Onde quem vai na boca fica. */
    public Vec3 grip(net.minecraft.world.entity.Entity passenger) {
        return Haul.grip(dragon, passenger);
    }

    /** Servidor: de guarda, o dragão não dorme. */
    public boolean keepsAwake() {
        return brain.keepsAwake() || quirks.haul() != null;
    }

    public QuirkBrain quirks() {
        return quirks;
    }

    public AffectionBrain brain() {
        return brain;
    }
}
