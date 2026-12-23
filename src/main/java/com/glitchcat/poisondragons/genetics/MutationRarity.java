package com.glitchcat.poisondragons.genetics;

import com.glitchcat.poisondragons.PDConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Raridade de uma mutação: de Comum a Lendário. Diz quanto ela aparece, junto com a herança (dominante, recessiva ou
 * incompleta), que diz se ela aparece com um alelo ou só com dois.
 * <ul>
 *     <li>Selvagens portadores: o alelo escondido é sorteado primeiro pela raridade (pesos da config, padrão 45/27/16/9/3)
 *     e depois entre as mutações daquela raridade.</li>
 *     <li>Cruzamento: quando um gene de várias opções muda (chifre, ossos, revestimento, contagens, desenho), o alelo novo
 *     é sorteado do mesmo jeito; nos genes de liga/desliga (cromado, prognatismo...), a chance de mudar é multiplicada
 *     por {@link #factor()} (1 no Comum, 0,07 no Lendário).</li>
 * </ul>
 */
public enum MutationRarity {
    COMMON("common", 0x5E5A50, ChatFormatting.WHITE),
    UNCOMMON("uncommon", 0x2E7D3A, ChatFormatting.GREEN),
    RARE("rare", 0x2A5DB0, ChatFormatting.AQUA),
    EPIC("epic", 0x8A2BB0, ChatFormatting.LIGHT_PURPLE),
    LEGENDARY("legendary", 0xB07A00, ChatFormatting.GOLD);

    /** Pesos padrão de cada raridade, na ordem: a config pode mudar. */
    public static final List<Double> DEFAULT_WEIGHTS = List.of(45D, 27D, 16D, 9D, 3D);
    private static final MutationRarity[] ALL = values();

    public final String id;
    /** Cor do texto sobre o papel do Verificador de DNA. */
    public final int ink;
    /** Cor em dicas e mensagens. */
    public final ChatFormatting chat;

    MutationRarity(String id, int ink, ChatFormatting chat) {
        this.id = id;
        this.ink = ink;
        this.chat = chat;
    }

    /** Peso no sorteio (config {@code mutationRarityWeights}). */
    public double weight() {
        List<? extends Number> w = configured();
        double base = ordinal() < w.size() ? Math.max(0D, w.get(ordinal()).doubleValue()) : DEFAULT_WEIGHTS.get(ordinal());
        // num cruzamento de quem comeu uma comida lendária, as raras pesam mais ({@link Mutagen})
        return base * Mutagen.luckFactor(this);
    }

    /** Chance desta raridade em relação à Comum (1 na Comum). */
    public double factor() {
        double common = COMMON.weight();
        return common <= 0D ? 0D : weight() / common;
    }

    /** Quanto desta raridade sai entre todas as cinco (0..1). */
    public double share() {
        double sum = 0D;
        for (MutationRarity r : ALL) {
            sum += r.weight();
        }
        return sum <= 0D ? 0D : weight() / sum;
    }

    private static List<? extends Number> configured() {
        try {
            return PDConfig.MUTATION_RARITY_WEIGHTS.get();
        } catch (IllegalStateException | NullPointerException e) {
            // config ainda não carregada (testes de unidade, ferramentas)
            return DEFAULT_WEIGHTS;
        }
    }

    public String translationKey() {
        return "poisondragons.rarity." + id;
    }

    /**
     * Sorteia uma opção: primeiro a raridade (entre as que existem nas opções, pelo peso), depois uma opção dela.
     * Assim a chance de uma raridade não depende de quantas mutações ela tem.
     */
    public static <T> T pick(List<T> options, Function<T, MutationRarity> rarity, RandomSource r) {
        if (options.size() == 1) {
            return options.get(0);
        }
        double total = 0D;
        double[] byRarity = new double[ALL.length];
        for (T o : options) {
            MutationRarity m = rarity.apply(o);
            if (byRarity[m.ordinal()] == 0D) {
                byRarity[m.ordinal()] = m.weight();
                total += m.weight();
            }
        }
        if (total <= 0D) {
            return options.get(r.nextInt(options.size()));
        }
        double roll = r.nextDouble() * total;
        MutationRarity chosen = null;
        for (MutationRarity m : ALL) {
            roll -= byRarity[m.ordinal()];
            if (byRarity[m.ordinal()] > 0D && roll < 0D) {
                chosen = m;
                break;
            }
        }
        if (chosen == null) {
            for (int i = ALL.length - 1; i >= 0; i--) {
                if (byRarity[i] > 0D) {
                    chosen = ALL[i];
                    break;
                }
            }
        }
        List<T> same = new ArrayList<>();
        for (T o : options) {
            if (rarity.apply(o) == chosen) {
                same.add(o);
            }
        }
        return same.get(r.nextInt(same.size()));
    }

    public static MutationRarity byId(String id) {
        for (MutationRarity m : ALL) {
            if (m.id.equals(id)) {
                return m;
            }
        }
        return COMMON;
    }
}
