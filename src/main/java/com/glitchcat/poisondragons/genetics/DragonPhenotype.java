package com.glitchcat.poisondragons.genetics;

import com.glitchcat.poisondragons.transcend.AscendedLook;
import com.glitchcat.poisondragons.transcend.Ascension;
import org.jetbrains.annotations.Nullable;

/**
 * O que o genoma mostra por fora: as cores e o desenho que o gerador de texturas pinta no dragão.
 *
 * @param primary      escamas do dorso (RGB)
 * @param secondary    ventre / contra-sombreamento (RGB)
 * @param patternColor manchas e desenhos (RGB)
 * @param eye          olhos do lado esquerdo do dragão (RGB)
 * @param eyeRight     olhos do lado direito (RGB); só diferente do esquerdo na heterocromia
 * @param neonEyes     recessivo expresso: os olhos inteiros brilham, com um halo em volta
 * @param horn         chifres, garras e espinhos (RGB)
 * @param pattern      desenho expresso
 * @param density      0..1, quanto do corpo o desenho cobre
 * @param scale        0..1, tamanho das manchas/listras
 * @param contrast     0..1, opacidade do desenho sobre as escamas
 * @param countershade 0..1, força do degradê dorso→ventre
 * @param albino       recessivo expresso: escamas quase brancas, olhos vermelhos
 * @param melanistic   recessivo expresso: escamas escurecidas
 * @param glow         recessivo expresso: o desenho brilha no escuro (camada emissiva)
 * @param seed         semente do ruído que posiciona as manchas
 * @param gradient     cor para onde o corpo desbota rumo à cauda e às pontas das asas (RGB)
 * @param gradientStrength 0..1, força desse degradê
 * @param covering     escamas, pelagem, plumagem, sculk ou misturas (muda o relevo pintado na textura)
 * @param chrome       escamas espelhadas (reflexo metálico pintado e brilho animado no render)
 * @param eyes         quantos olhos pintar na cabeça (1..5)
 * @param deepDark     dragão de sculk: a ossatura do Warden por cima das escamas, nas cores do genoma
 * @param luminous     0, 1 (fraco) ou 2 (forte): só muda o mapa de material usado pelos shaders
 * @param bones        {@link #BONE}, {@link #CRYSTAL_BONE} ou {@link #METAL_BONE}: garras e dentes facetados e lisos
 * @param glowingBones garras e dentes brilham junto com os chifres cristalizados
 * @param boneTint     cor do cristal comum (RGB), a dos desenhos bem acesa
 * @param aquatic      dragão de água: chifres de coral, brânquias de axolote, barbicha de alga e recife no dorso
 * @param fungal       dragão de veneno: veias de peçonha pulsando, musgo nas asas e cogumelos pelo corpo
 * @param bacterial    dragão de bactéria: veias de mutagênico pulsando, algemas com correntes partidas, asas rasgadas, cílios e
 *                     gola de pétalas
 * @param ghostly      dragão fantasma: corpo translúcido em três cores, com os ossos e a alma acesa por dentro
 * @param windy        dragão dos ventos: pelagem em mechas, fitas que ondulam na nuca, anéis de aço escovado e penas nas asas
 * @param ender        dragão do End: o céu do End nas asas, placas do Ender Dragon, um cristal entre os chifres e coro na cauda
 * @param rank         categoria genética: aura nos olhos, espinhos, asas e cauda
 * @param form         forma transcendida, por cima dos traços da espécie; null = não transcendeu
 * @param formVariant  coloração da forma (0..3), da variante que o dragão era antes; 0 em quem não transcendeu
 */
public record DragonPhenotype(int primary, int secondary, int patternColor, int eye, int eyeRight, boolean neonEyes,
                              int horn, PatternType pattern,
                              float density, float scale, float contrast, float countershade,
                              boolean albino, boolean melanistic, boolean glow, long seed,
                              int gradient, float gradientStrength, Covering covering, boolean chrome, int eyes,
                              boolean deepDark, int luminous, int bones, boolean glowingBones, int boneTint, boolean aquatic,
                              boolean fungal, boolean bacterial, boolean ghostly, boolean windy, boolean ender, DragonRank rank, @Nullable Ascension form,
                              int formVariant) {
    public static final int BONE = 0, CRYSTAL_BONE = 1, METAL_BONE = 2;
    /** Texturas das peças próprias de cada espécie (ver {@link #atlas()}). */
    public static final int ATLAS_SCULK = 0, ATLAS_REEF = 1, ATLAS_FUNGUS = 2, ATLAS_SHACKLES = 3, ATLAS_BONES = 4,
            ATLAS_WIND = 5, ATLAS_END = 6, ATLAS_FORMS = 7;

    /** Qual textura as peças próprias da espécie usam; a partir de {@link #ATLAS_FORMS}, a da forma transcendida. */
    public int atlas() {
        if (form != null) {
            return ATLAS_FORMS + AscendedLook.of(form, formVariant).index();
        }
        return aquatic ? ATLAS_REEF : fungal ? ATLAS_FUNGUS : bacterial ? ATLAS_SHACKLES : ghostly ? ATLAS_BONES : windy ? ATLAS_WIND : ender ? ATLAS_END : ATLAS_SCULK;
    }

    /** A espécie tem peças próprias (tentáculos, corais, cogumelos, algemas...), mesmo sem mutação. */
    public boolean speciesParts() {
        return deepDark || aquatic || fungal || bacterial || ghostly || windy || ender || rank != DragonRank.NONE || form != null;
    }

    /** Veias que pulsam pintadas no corpo (peçonha no dragão de veneno, mutagênico no de bactéria). */
    public boolean veins() {
        return fungal || bacterial;
    }

    public boolean heterochromic() {
        return eye != eyeRight;
    }

    /** De que lado fica o olho de um dragão de um olho só (true = esquerdo). */
    public boolean singleEyeOnLeft() {
        return ((seed ^ (seed >>> 17) ^ (seed >>> 43)) & 1L) == 0;
    }

    /** Chave estável para cache de texturas: muda sempre que algo visível muda. */
    public long textureKey() {
        long h = 1469598103934665603L;
        h = mixIn(h, primary);
        h = mixIn(h, secondary);
        h = mixIn(h, patternColor);
        h = mixIn(h, eye);
        h = mixIn(h, eyeRight + (neonEyes ? 0x1000000L : 0L));
        h = mixIn(h, horn);
        h = mixIn(h, pattern.ordinal());
        h = mixIn(h, Math.round(density * 1000));
        h = mixIn(h, Math.round(scale * 1000));
        h = mixIn(h, Math.round(contrast * 1000));
        h = mixIn(h, Math.round(countershade * 1000));
        h = mixIn(h, (albino ? 1 : 0) | (melanistic ? 2 : 0) | (glow ? 4 : 0));
        h = mixIn(h, seed);
        h = mixIn(h, gradient);
        h = mixIn(h, Math.round(gradientStrength * 1000));
        h = mixIn(h, covering.ordinal() * 31L + (chrome ? 7 : 0));
        h = mixIn(h, eyes + (deepDark ? 64L : 0L) + luminous * 128L);
        h = mixIn(h, bones + (glowingBones ? 4L : 0L) + (aquatic ? 8L : 0L) + (fungal ? 16L : 0L) + (bacterial ? 32L : 0L) + (ghostly ? 64L : 0L)
                + (windy ? 1L << 20 : 0L) + (ender ? 1L << 22 : 0L) + (rank == DragonRank.NONE ? 0L : 1L << 21) // da categoria, a textura só tem os pontos da aura
                + (form == null ? 0L : 128L * (1 + form.ordinal()) + ((long) formVariant << 24)));
        return h;
    }

    private static long mixIn(long h, long v) {
        h ^= v;
        h *= 1099511628211L;
        h ^= (h >>> 29);
        return h;
    }
}
