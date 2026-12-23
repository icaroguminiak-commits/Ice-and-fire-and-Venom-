package com.glitchcat.poisondragons.genetics;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.entity.Entity;

import java.util.function.Supplier;

/**
 * O efeito das comidas lendárias ({@code ItemMutagenFood}): o dragão que comeu põe a próxima ninhada com mais mutações.
 * <ul>
 *     <li>Nível I (Ração Mutagênica): chance de mutação ×2.</li>
 *     <li>Nível II (Ensopado Quimera): ×3, e as raridades Rara, Épica e Lendária pesam o dobro no sorteio.</li>
 *     <li>Nível III (Banquete da Hidra): ×4; Rara pesa o dobro, Épica e Lendária quatro vezes mais.</li>
 * </ul>
 * Vale o maior nível entre os dois pais, e os dois perdem o efeito quando o ovo sai. Fica no NBT do dragão.
 */
public final class Mutagen {
    public static final String KEY = "PoisonDragonsMutagen";
    public static final int MAX = 3;
    /** Teto da chance por gene, por mais forte que seja a comida. */
    public static final double CAP = 0.5D;

    /** O nível em uso durante um cruzamento (0 fora dele), lido por {@link MutationRarity#weight()}. */
    private static final ThreadLocal<Integer> LUCK = ThreadLocal.withInitial(() -> 0);

    private Mutagen() {
    }

    public static int tier(Entity dragon) {
        return Math.max(0, Math.min(MAX, dragon.getPersistentData().getInt(KEY)));
    }

    /** O dragão comeu uma comida desse nível. Falso se ele já estava sob um efeito igual ou mais forte. */
    public static boolean feed(EntityDragonBase dragon, int tier) {
        if (tier <= tier(dragon)) {
            return false;
        }
        dragon.getPersistentData().putInt(KEY, Math.min(MAX, tier));
        return true;
    }

    /** O casal pôs um ovo: devolve o nível que vale para ele e tira o efeito dos dois. */
    public static int consume(EntityDragonBase mother, EntityDragonBase father) {
        int tier = Math.max(tier(mother), tier(father));
        mother.getPersistentData().remove(KEY);
        father.getPersistentData().remove(KEY);
        return tier;
    }

    /** O nome da comida de cada nível. */
    public static String nameKey(int tier) {
        return switch (tier) {
            case 1 -> "poisondragons.mutagen.tier1";
            case 2 -> "poisondragons.mutagen.tier2";
            default -> "poisondragons.mutagen.tier3";
        };
    }

    /** Quanto a chance de mutação por gene é multiplicada. */
    public static double chanceFactor(int tier) {
        return 1D + Math.max(0, Math.min(MAX, tier));
    }

    /** A chance de um gene com a comida desse nível: multiplicada, até {@link #CAP} (uma config já maior fica como está). */
    public static double boost(double chance, int tier) {
        return tier <= 0 ? chance : Math.max(chance, Math.min(CAP, chance * chanceFactor(tier)));
    }

    /** Quanto o peso de uma raridade é multiplicado no sorteio. */
    public static double weightFactor(int tier, MutationRarity rarity) {
        if (tier < 2 || rarity.ordinal() < MutationRarity.RARE.ordinal()) {
            return 1D;
        }
        return tier >= 3 && rarity != MutationRarity.RARE ? 4D : 2D;
    }

    static double luckFactor(MutationRarity rarity) {
        return weightFactor(LUCK.get(), rarity);
    }

    /** Roda um cruzamento com a sorte desse nível. */
    public static <T> T withLuck(int tier, Supplier<T> cross) {
        int old = LUCK.get();
        LUCK.set(tier);
        try {
            return cross.get();
        } finally {
            LUCK.set(old);
        }
    }
}
