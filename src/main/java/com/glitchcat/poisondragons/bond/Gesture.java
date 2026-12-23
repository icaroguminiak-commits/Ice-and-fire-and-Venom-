package com.glitchcat.poisondragons.bond;

/**
 * As demonstrações de carinho (e de mau humor) de um dragão domesticado. O servidor escolhe e avisa os clientes; a
 * animação é calculada no desenho ({@code GesturePose}).
 */
public enum Gesture {
    NONE("none", 0, false, false),
    /** Esfrega a cabeça no dono. */
    NUZZLE("nuzzle", 72, false, true),
    /** Lambe o dono. */
    LICK("lick", 64, false, true),
    /** A caminho, com o presente na boca. */
    CARRY("carry", -1, false, false),
    /** Abaixa a cabeça e solta o presente aos pés do dono. */
    GIFT("gift", 56, false, true),
    /** Sentado de cabeça erguida, vigiando em volta do dono ou da cama dele. */
    GUARD("guard", -1, true, true),
    /** Deitado ao lado do dono, com a cauda em volta. */
    CURL("curl", -1, true, true),
    /** Chama para brincar: abaixa a frente, pula e abana a cauda. */
    PLAY("play", 90, false, true),
    /** Festa quando o dono volta. */
    GREET("greet", 56, false, false),
    /** Vira a cara e bufa: ciúme, mágoa ou rabugice. */
    HUFF("huff", 46, false, false),
    /** Recebendo carinho: olhos fechados, cabeça encostada na mão. */
    PURR("purr", 44, false, false),
    /** Abre uma asa sobre o dono na chuva. */
    SHELTER("shelter", -1, false, true),
    /** Dormindo enrolado em volta do dono, como em volta de um ovo. */
    SNUGGLE("snuggle", -1, false, false),
    /** Abaixa a cabeça e pega o dono pela gola. */
    SCRUFF("scruff", 40, false, false),
    /** Levando o dono pendurado na boca ({@link Haul}). */
    HAUL("haul", -1, false, false);

    public final String id;
    /** Duração em ticks; -1 para os que duram até o servidor mandar parar. */
    public final int ticks;
    /** O corpo fica na pose sentada do Ice and Fire. */
    public final boolean seated;
    /** Pode ser o jeito preferido de um dragão mostrar carinho. */
    public final boolean affection;

    private static final Gesture[] VALUES = values();

    Gesture(String id, int ticks, boolean seated, boolean affection) {
        this.id = id;
        this.ticks = ticks;
        this.seated = seated;
        this.affection = affection;
    }

    public static Gesture byOrdinal(int i) {
        return i >= 0 && i < VALUES.length ? VALUES[i] : NONE;
    }

    public static Gesture byId(String id) {
        for (Gesture g : VALUES) {
            if (g.id.equals(id)) {
                return g;
            }
        }
        return NONE;
    }

    public String translationKey() {
        return "poisondragons.gesture." + id;
    }
}
