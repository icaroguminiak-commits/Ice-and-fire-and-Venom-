package com.glitchcat.poisondragons.transcend;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

/**
 * Uma forma transcendida numa das quatro colorações dela, que vem da variante de cor que o dragão tinha antes: o vermelho
 * vira a lava comum, o esmeralda uma lava verde, e assim por diante.
 * <p>
 * A coloração 0 é a que está pintada nas texturas e escrita nas tabelas de cor. As outras três são pares "esta cor vira
 * aquela" ({@link #ANCHORS}); qualquer outra cor da forma anda junto com os pares mais parecidos com ela ({@link #map}). A
 * pele, as peças, o tiro e as partículas passam todos por aqui, e por isso combinam.
 */
public final class AscendedLook {
    public static final int VARIANTS = 4;
    private static final int FORMS = Ascension.values().length;

    /** Por forma: uma linha por cor-chave, com a cor da coloração 0 e as das outras três. */
    private static final int[][][] ANCHORS = {
            { // Magma: vermelho, esmeralda, bronze, cinza
                    {0x3B2E2D, 0x26332B, 0x553A25, 0x4A4A50}, {0x8E1C08, 0x0C5C2C, 0x9A5608, 0x3F5488}, {0xFF5E12, 0x22DC5E, 0xFFB81E, 0x8FBCFF},
                    {0xFFE27A, 0xE2FF9C, 0xFFF6BE, 0xFFFFFF}, {0x2A2026, 0x18261F, 0x3E2A1A, 0x34343C}},
            { // Permafrost: azul, branco, safira, prata
                    {0xD9F4FE, 0xF9FAFB, 0x8FB0F6, 0xC9D0DA}, {0x4F97C8, 0xB4C0CA, 0x2142A8, 0x66748A}, {0x57463A, 0x8C8278, 0x2B2E48, 0x3E4048},
                    {0x352B27, 0x645C56, 0x191B30, 0x26282F}, {0xF7FEFF, 0xFFFFFF, 0xD3E0FF, 0xF1F5F8}, {0x8FF0FF, 0xE8FBFF, 0x5A90FF, 0xA6F2E4}},
            { // Tempestade: azul elétrico, ametista, cobre, negro
                    {0x1E2238, 0x2A1640, 0x3A241A, 0x0D0D11}, {0x8F9BC4, 0xAA86D0, 0xCB9A76, 0x55555E}, {0xE6EEFF, 0xF7E6FF, 0xFFF0D2, 0xFFFBE2},
                    {0x6E8CFF, 0xB65CFF, 0xFF963A, 0xFFD640}},
            { // Decadência: jade, peridoto, chartreuse, enxofre
                    {0x5E5A38, 0x45663A, 0x7C7A22, 0xA8893A}, {0x37332A, 0x233822, 0x46451A, 0x5E461E}, {0x6E4A40, 0x4E5A3C, 0x86602A, 0x8E4A2C},
                    {0x5A1A18, 0x4A1C28, 0x64260E, 0x7C2210}, {0xCFC4A2, 0xD0DCB4, 0xE2DE9E, 0xF6E8BA}, {0xA3AD80, 0x86E06A, 0xE4EA48, 0xFFD440}},
            { // Ether: sculk, warden, eco, ardósia
                    {0x100D18, 0x0E1A18, 0x062430, 0x2C2C34}, {0xEAF4F2, 0xF0EAC8, 0xD6FAFF, 0xF2ECF8}, {0x7CFFB0, 0xE6EC94, 0xAAF8FF, 0xE4CCFF},
                    {0x2FE8E0, 0x9CD46A, 0x3EC4FF, 0xB078FF}, {0xA86BFF, 0xE0B050, 0x3E6CFF, 0xFF66C8}},
            { // Abissal: névoa, cardume, laguna, maré
                    {0x060A1A, 0x0A1040, 0x03201F, 0x15082C}, {0x1D4378, 0x2C54AC, 0x137268, 0x4C2484}, {0x52E4FF, 0xFFA05E, 0x5CFFB8, 0xCC7CFF},
                    {0xA57BFF, 0xFFD878, 0xE8F870, 0xFF78CC}},
            { // Phyrexian: carmesim, pálido, necrótico, séptico
                    {0xF0E8DE, 0xFFF4F6, 0xCFC6DA, 0xEED2AC}, {0xA08C80, 0xD6A2B2, 0x75608A, 0xA06C40}, {0x120C14, 0x2C1C28, 0x0D0616, 0x1C1006},
                    {0x9A2A3C, 0xE47CA0, 0x6C2690, 0xC2521A}, {0x3C0E1A, 0x7E3450, 0x280C3C, 0x4C1C08}, {0xFF3B5C, 0xFF8CBC, 0xC04CFF, 0xFF8226}},
            { // Hollow: espectro, miragem, fantasma, aurora
                    {0xF7F2EA, 0xEEF8F0, 0xF1EAFA, 0xEAF3FF}, {0x1A1220, 0x0A1E1A, 0x180A30, 0x081430}, {0xFF2440, 0x18E2A0, 0xA248FF, 0x3A86FF}},
            { // Tornado: zéfiro, inox, cirro, vendaval
                    {0xF6F4F1, 0xC4CCD4, 0xDCEEFA, 0x68727E}, {0xA9BCCD, 0x7C8996, 0x84B6D8, 0x3E4854}, {0x6F8499, 0x48545F, 0x3F7CAC, 0x1E242C},
                    {0x9FE4FF, 0x5AA8FF, 0x4CF0FF, 0xCDEAFF}, {0xF2D9DC, 0xD2D8E0, 0xC4E2F8, 0x7C8692}},
            { // Vazio: vazio, pedra do End, púrpura, pérola
                    {0xECE9E2, 0xEDEDB4, 0xE4C0E4, 0xB4E8D6}, {0xA9A8AE, 0xB2B078, 0xA070A6, 0x58988A}, {0x07070B, 0x121008, 0x13071A, 0x02110E},
                    {0x2A2C3A, 0x4A462C, 0x4A2856, 0x123E36}, {0xF4F8FF, 0xFFF4B8, 0xFFC2FF, 0xC2FFDC}}};

    private static final AscendedLook[] ALL = new AscendedLook[FORMS * VARIANTS];

    static {
        for (int i = 0; i < ALL.length; i++) {
            ALL[i] = new AscendedLook(Ascension.byIndex(i % FORMS), i / FORMS);
        }
    }

    public final Ascension form;
    /** 0 a 3, na ordem das variantes da espécie. */
    public final int variant;
    /** Cor que identifica a forma nas telas, nesta coloração. */
    public final int color;

    private AscendedLook(Ascension form, int variant) {
        this.form = form;
        this.variant = variant;
        this.color = this.map(form.color);
    }

    public static AscendedLook of(Ascension form, int variant) {
        return ALL[Math.floorMod(variant, VARIANTS) * FORMS + form.ordinal()];
    }

    /** A coloração do dragão, ou null se ele não transcendeu. */
    @Nullable
    public static AscendedLook of(EntityDragonBase dragon) {
        DragonGenome g = DragonGenetics.genomeOf(dragon);
        Ascension form = g == null ? null : g.ascension();
        return form == null ? null : of(form, g.ascendedVariant());
    }

    public static int count() {
        return ALL.length;
    }

    public static AscendedLook byIndex(int i) {
        return ALL[i >= 0 && i < ALL.length ? i : 0];
    }

    /** As da coloração 0 vêm primeiro, na ordem de {@link Ascension}. */
    public int index() {
        return this.variant * FORMS + this.form.ordinal();
    }

    /** Tinta das partículas ({@code CorruptionParticleOptions}): a da forma, 30 unidades adiante por coloração. */
    public float tint(float t) {
        return this.form.tint(t) + this.variant * FORMS * 3.0F;
    }

    /** "Esmeralda", "Bronze"... */
    public MutableComponent variantName() {
        return Component.translatable("poisondragons.ascension." + this.form.id + ".variant_" + this.variant);
    }

    /** "Dragão de Magma (Esmeralda)". */
    public MutableComponent fullName() {
        return Component.translatable("poisondragons.ascension.full", this.form.displayName(), this.variantName());
    }

    /** Uma cor da forma, como ela fica nesta coloração. */
    public int map(int rgb) {
        return this.variant == 0 ? rgb : ColorMath.fromOklab(this.mapLab(ColorMath.toOklab(rgb)));
    }

    /**
     * O mesmo, em Oklab. Cada par puxa a cor pelo quanto ele próprio muda; pesa mais quem está mais perto, e a cor de um par
     * vira exatamente a outra.
     */
    private float[] mapLab(float[] c) {
        float dl = 0F, da = 0F, db = 0F, total = 0F;
        for (int[] row : ANCHORS[this.form.ordinal()]) {
            float[] from = ColorMath.toOklab(row[0]), to = ColorMath.toOklab(row[this.variant]);
            float x = c[0] - from[0], y = c[1] - from[1], z = c[2] - from[2];
            float d = x * x + 2F * (y * y + z * z) + 1.0E-5F;
            float w = 1F / (d * d);
            dl += (to[0] - from[0]) * w;
            da += (to[1] - from[1]) * w;
            db += (to[2] - from[2]) * w;
            total += w;
        }
        return new float[]{Math.max(0F, Math.min(1F, c[0] + dl / total)), c[1] + da / total, c[2] + db / total};
    }
}
