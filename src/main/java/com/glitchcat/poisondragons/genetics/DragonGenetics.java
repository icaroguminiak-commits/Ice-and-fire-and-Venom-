package com.glitchcat.poisondragons.genetics;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.network.PDNetwork;
import com.glitchcat.poisondragons.network.SyncGenomePacket;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Capability que guarda o {@link DragonGenome} de um dragão ({@code EntityDragonBase}) ou de um ovo
 * ({@code EntityDragonEgg}, inclusive o ovo de veneno). Anexada em {@link GeneticsEvents}.
 * <p>
 * API para o resto do mod: {@link #get}, {@link #set}, {@link #getOrCreate}.
 */
public final class DragonGenetics implements ICapabilitySerializable<CompoundTag> {
    public static final Capability<DragonGenetics> CAP = CapabilityManager.get(new CapabilityToken<>() {
    });
    public static final ResourceLocation ID = PoisonDragons.id("genetics");

    /** Para entidades sem a capability: sempre vazio. */
    private static final DragonGenetics NONE = new DragonGenetics();

    @Nullable
    private DragonGenome genome;
    private final LazyOptional<DragonGenetics> self = LazyOptional.of(() -> this);

    @Nullable
    public DragonGenome genome() {
        return genome;
    }

    public void setGenome(@Nullable DragonGenome genome) {
        this.genome = genome;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == CAP ? self.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        if (genome != null) {
            tag.put("Genome", genome.save());
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        genome = tag.contains("Genome") ? DragonGenome.fromTag(tag.getCompound("Genome")) : null;
    }

    // ------------------------------------------------------------------------------------------------ API estática

    /**
     * Genoma da entidade (dragão ou ovo), ou null. É o caminho rápido, sem alocar {@link Optional}: usado a cada tick e a
     * cada quadro.
     */
    @Nullable
    public static DragonGenome genomeOf(Entity entity) {
        // o LazyOptional de uma capability anexada é sempre o mesmo objeto
        DragonGenetics genetics = entity.getCapability(CAP).orElse(NONE);
        return genetics.genome;
    }

    /** Genoma da entidade (dragão ou ovo), se já tiver um. */
    public static Optional<DragonGenome> get(Entity entity) {
        return Optional.ofNullable(genomeOf(entity));
    }

    /** Define o genoma; no servidor, sincroniza com quem está vendo a entidade. */
    public static void set(Entity entity, @Nullable DragonGenome genome) {
        entity.getCapability(CAP).ifPresent(c -> c.setGenome(genome));
        if (!entity.level().isClientSide && entity.isAddedToWorld()) {
            PDNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), new SyncGenomePacket(entity.getId(), genome));
        }
    }

    /**
     * Genoma do dragão; se ainda não houver (dragão selvagem recém-criado), cria um a partir do tipo e da variante.
     * No cliente, devolve o genoma sincronizado ou o {@link WildGenomes#fallback} da variante, sem guardar.
     */
    public static DragonGenome getOrCreate(EntityDragonBase dragon) {
        DragonGenome existing = genomeOf(dragon);
        if (existing != null) {
            return existing;
        }
        String type = dragon.dragonType.getName();
        if (dragon.level().isClientSide) {
            return WildGenomes.fallback(type, dragon.getVariant());
        }
        DragonGenome g = WildGenomes.create(type, dragon.getVariant(), dragon.getRandom());
        set(dragon, g);
        return g;
    }
}
