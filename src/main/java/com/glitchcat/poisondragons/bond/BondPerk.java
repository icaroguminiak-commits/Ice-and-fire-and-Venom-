package com.glitchcat.poisondragons.bond;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * O bônus pequeno que cada espécie dá com a amizade em 100%: vale para o próprio dragão e para o dono enquanto os dois estão
 * perto. Vários dragões da mesma espécie não somam; de espécies diferentes, sim. Os efeitos ficam em {@link BondPerkEvents}.
 */
public enum BondPerk {
    /** 10% de chance de golpe crítico (+50% de dano). */
    FIRE(WildGenomes.FIRE),
    /** 5% menos dano recebido. */
    ICE(WildGenomes.ICE),
    /** 5% mais velocidade. */
    LIGHTNING(WildGenomes.LIGHTNING),
    /** 10% de chance de envenenar com Peçonha Dracônica. */
    POISON(WildGenomes.POISON),
    /** 10% mais dano no escuro. */
    SCULK(WildGenomes.SCULK),
    /** 5% mais regeneração. */
    WATER(WildGenomes.WATER),
    /** 2,5% do dano volta como vida. */
    BACTERIA(WildGenomes.BACTERIA),
    /** 5% de chance de o golpe atravessar sem ferir. */
    GHOST(WildGenomes.GHOST),
    /** Metade do dano de queda. */
    WIND(WildGenomes.WIND),
    /** Os endermen não se irritam com o dono, e a pérola do End não machuca. */
    END(WildGenomes.END);

    /** Distância entre o dragão e o dono para o bônus valer para o dono. */
    public static final double RANGE = 24.0;
    /** Servidor: até quando (em ticks do mundo) cada bônus vale para cada jogador. */
    private static final Map<Player, long[]> GRANTED = new WeakHashMap<>();

    public final String type;

    BondPerk(String type) {
        this.type = type;
    }

    public String translationKey() {
        return "poisondragons.perk." + type;
    }

    /** O bônus da espécie; null para dragões de outros mods. */
    @Nullable
    public static BondPerk of(EntityDragonBase dragon) {
        return ofType(dragon.dragonType.getName());
    }

    @Nullable
    public static BondPerk ofType(String type) {
        for (BondPerk p : values()) {
            if (p.type.equals(type)) {
                return p;
            }
        }
        return null;
    }

    /** O dono está perto do melhor amigo: o bônus vale por mais dois segundos. */
    static void grant(Player player, BondPerk perk) {
        GRANTED.computeIfAbsent(player, p -> new long[values().length])[perk.ordinal()] = player.level().getGameTime() + 40;
    }

    /** Se este bônus vale agora para a criatura (dragão com amizade em 100% ou dono perto dele). */
    public boolean activeFor(@Nullable LivingEntity e) {
        if (e == null || e.level().isClientSide || !PDConfig.FRIENDSHIP_PERKS.get()) {
            return false;
        }
        if (e instanceof EntityDragonBase dragon) {
            return dragon.isTame() && type.equals(dragon.dragonType.getName()) && DragonBond.of(dragon).isBestFriend();
        }
        if (e instanceof Player player) {
            long[] until = GRANTED.get(player);
            return until != null && until[ordinal()] > player.level().getGameTime();
        }
        return false;
    }
}
