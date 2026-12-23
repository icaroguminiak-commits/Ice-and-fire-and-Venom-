package com.glitchcat.poisondragons.genetics;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

import static com.glitchcat.poisondragons.genetics.MutationRarity.COMMON;
import static com.glitchcat.poisondragons.genetics.MutationRarity.EPIC;
import static com.glitchcat.poisondragons.genetics.MutationRarity.LEGENDARY;
import static com.glitchcat.poisondragons.genetics.MutationRarity.RARE;
import static com.glitchcat.poisondragons.genetics.MutationRarity.UNCOMMON;

/**
 * Genes de contagem (partes do corpo). Os dois alelos são números, e cada número mutante é <b>dominante</b> (aparece com
 * um alelo, por cima do selvagem) ou <b>recessivo</b> (o selvagem o esconde; só aparece com dois). Dois mutantes da
 * mesma força fazem a média, arredondada para o lado do tipo selvagem ({@link #wild}).
 * <p>
 * Cada número tem uma {@link MutationRarity raridade}: a chance de surgir num selvagem portador ou numa mutação.
 */
public enum CountGene {
    /** Pares de asas: 1 (selvagem) a 3 (seis asas). */
    WINGS("wings", 1, 3, 1, "W U E", "W r r"),
    /** Olhos: 1 (só um dos lados) a 5; selvagem 2. Três olhos domina. */
    EYES("eyes", 1, 5, 2, "R W U R E", "r W D r r"),
    /** Patas: 1 a 8; os dragões do Ice and Fire têm 2 (as asas servem de braços). */
    LEGS("legs", 1, 8, 2, "E W U C R R E L", "r W r r r r r r"),
    /** Caudas: 1 (selvagem) a 9. Duas caudas domina; nove é lendário. */
    TAILS("tails", 1, 9, 1, "W U R R E E E E L", "W D r r r r r r r"),
    /** Bifurcações da cauda: 0 (selvagem), 1 (só a ponta, dominante), 2 (desde o meio) ou 3 (duas vezes: quatro pontas). */
    FORKS("forks", 0, 3, 0, "W C U R", "W D r r"),
    /** Cabeças: 1 (selvagem) a 3. Duas cabeças domina (épico); três é lendário e recessivo. */
    HEADS("heads", 1, 3, 1, "W E L", "W D r");

    public final String id;
    public final int min;
    public final int max;
    public final int wild;
    private final MutationRarity[] rarity;
    private final boolean[] dominant;

    /**
     * @param rarities  uma letra por número, de min a max: W selvagem, C comum, U incomum, R raro, E épico, L lendário
     * @param dominance uma letra por número: W selvagem, D dominante, r recessivo
     */
    CountGene(String id, int min, int max, int wild, String rarities, String dominance) {
        this.id = id;
        this.min = min;
        this.max = max;
        this.wild = wild;
        String[] r = rarities.split(" ");
        String[] d = dominance.split(" ");
        this.rarity = new MutationRarity[max - min + 1];
        this.dominant = new boolean[max - min + 1];
        for (int i = 0; i < rarity.length; i++) {
            rarity[i] = switch (r[i]) {
                case "U" -> UNCOMMON;
                case "R" -> RARE;
                case "E" -> EPIC;
                case "L" -> LEGENDARY;
                default -> COMMON;
            };
            dominant[i] = d[i].equals("D");
        }
    }

    public int clamp(int v) {
        return Math.max(min, Math.min(max, v));
    }

    /** Raridade de um número (o selvagem conta como comum). */
    public MutationRarity rarity(int v) {
        return rarity[clamp(v) - min];
    }

    /** Se um número mutante aparece com um alelo só, por cima do selvagem. */
    public boolean dominant(int v) {
        return v != wild && dominant[clamp(v) - min];
    }

    /** Força do alelo: dominante 2, selvagem 1, recessivo 0. */
    public int strength(int v) {
        return v == wild ? 1 : dominant(v) ? 2 : 0;
    }

    /** Valor que aparece com os dois alelos: o mais forte; empate de dois mutantes faz a média (arredondada para o selvagem). */
    public int express(int a, int b) {
        if (a == b) {
            return a;
        }
        int sa = strength(a);
        int sb = strength(b);
        if (sa != sb) {
            return sa > sb ? a : b;
        }
        int sum = a + b;
        if ((sum & 1) == 0) {
            return sum / 2;
        }
        int lo = Math.floorDiv(sum, 2);
        int hi = lo + 1;
        return Math.abs(lo - wild) <= Math.abs(hi - wild) ? lo : hi;
    }

    /** Um alelo novo numa mutação: um número a até dois passos deste, sorteado pela raridade. */
    public int mutate(int current, RandomSource r) {
        List<Integer> near = new ArrayList<>();
        for (int v = Math.max(min, current - 2); v <= Math.min(max, current + 2); v++) {
            if (v != current) {
                near.add(v);
            }
        }
        return near.isEmpty() ? current : MutationRarity.pick(near, this::rarity, r);
    }

    /** Os números mutantes (todos menos o selvagem). */
    public List<Integer> mutants() {
        List<Integer> out = new ArrayList<>();
        for (int v = min; v <= max; v++) {
            if (v != wild) {
                out.add(v);
            }
        }
        return out;
    }

    /** Os dois alelos deste gene dentro do genoma. */
    public int[] alleles(DragonGenome g) {
        return switch (this) {
            case WINGS -> g.wings;
            case EYES -> g.eyes;
            case LEGS -> g.legs;
            case TAILS -> g.tails;
            case FORKS -> g.forks;
            case HEADS -> g.heads;
        };
    }

    public String translationKey() {
        return "poisondragons.gene." + id;
    }
}
