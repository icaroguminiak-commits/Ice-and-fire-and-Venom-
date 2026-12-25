package com.glitchcat.poisondragons.registry;

/**
 * Os capítulos que o mod acrescenta ao bestiário do Ice and Fire. O texto de cada página está em
 * {@code assets/iceandfire/lang/bestiary/<idioma>_0/<capítulo>_<página>.txt}, gerado por {@code tools/bestiario.py}, que confere
 * esta lista.
 *
 * <p>O livro guarda os capítulos <b>pelo número de ordem</b>: um capítulo novo entra sempre no fim, e nenhum sai nem muda de lugar.</p>
 */
public enum PDBestiary {
    POISON(5),
    SCULK(5),
    WATER(5),
    BACTERIA(5),
    GHOST(5),
    WIND(5),
    END(5),
    NESTS(2),
    ELEMENTS(2),
    DRAGONSTEEL(3),
    FRIENDSHIP(3),
    QUIRKS(2),
    COLLARS(2),
    GENETICS(4),
    MUTATIONS(3),
    BLOODLINES(1),
    GENE_TOOLS(3),
    TRANSCENDENCE(3),
    ASCENDED(7),
    ALLOY(3),
    CRAFTS(3);

    /** Páginas duplas além da primeira, como o Ice and Fire conta. */
    public final int lastPage;

    PDBestiary(int spreads) {
        this.lastPage = spreads - 1;
    }

    /** O nome do capítulo no Ice and Fire: dele saem os nomes dos arquivos e a chave do título. */
    public String page() {
        return "VENOM_" + this.name();
    }
}
