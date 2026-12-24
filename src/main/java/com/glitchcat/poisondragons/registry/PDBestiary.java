package com.glitchcat.poisondragons.registry;

/**
 * Os capítulos que o mod acrescenta ao bestiário do Ice and Fire. O texto de cada página está em
 * {@code assets/iceandfire/lang/bestiary/<idioma>_0/<capítulo>_<página>.txt}, gerado por {@code tools/bestiario.py}, que confere
 * esta lista.
 *
 * <p>O livro guarda os capítulos <b>pelo número de ordem</b>: um capítulo novo entra sempre no fim, e nenhum sai nem muda de lugar.</p>
 */
public enum PDBestiary {
    POISON(4),
    SCULK(4),
    WATER(4),
    BACTERIA(4),
    GHOST(4),
    WIND(4),
    END(4),
    NESTS(2),
    ELEMENTS(1),
    DRAGONSTEEL(4),
    FRIENDSHIP(2),
    QUIRKS(2),
    COLLARS(2),
    GENETICS(4),
    MUTATIONS(3),
    BLOODLINES(1),
    GENE_TOOLS(3),
    TRANSCENDENCE(2),
    ASCENDED(6),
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
