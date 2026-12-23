package com.glitchcat.poisondragons.genetics;

/**
 * Temperamento de uma cabeça. O gene tem dois alelos: num dragão de uma cabeça aparece o dominante; num de duas
 * cabeças, cada cabeça mostra um alelo (a da esquerda o da mãe, a da direita o do pai); num de três, a do meio mostra o
 * dominante e as laterais, um alelo cada.
 * <p>
 * Efeitos: cada cabeça agressiva dá +10% de dano de mordida e cada medrosa −10% (mas +5% de velocidade); as outras
 * mudam só o comportamento visível da cabeça (para onde olha, se cochila, se brinca).
 * <p>
 * Os dois alelos juntos também formam a personalidade do dragão com o dono (ver
 * {@link com.glitchcat.poisondragons.bond.Personality}).
 */
public enum Temperament {
    AGGRESSIVE("aggressive", 2),
    CALM("calm", 2),
    CURIOUS("curious", 1),
    TIMID("timid", 1),
    SLEEPY("sleepy", 0),
    PLAYFUL("playful", 0),
    NEEDY("needy", 1),
    JEALOUS("jealous", 1),
    GRUMPY("grumpy", 2),
    EXCITED("excited", 0);

    public final String id;
    public final int dominance;

    Temperament(String id, int dominance) {
        this.id = id;
        this.dominance = dominance;
    }

    public static Temperament byId(String id) {
        for (Temperament t : values()) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return CALM;
    }

    public String translationKey() {
        return "poisondragons.temperament." + id;
    }
}
