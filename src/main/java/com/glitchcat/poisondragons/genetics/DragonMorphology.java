package com.glitchcat.poisondragons.genetics;

import java.util.ArrayList;
import java.util.List;

/**
 * Forma do corpo que o genoma mostra: quantas asas, olhos, patas, caudas e cabeças, o formato dos chifres, o
 * revestimento e os brilhos — e os efeitos que essas mutações têm umas sobre as outras e sobre o dragão.
 * <p>
 * Calculada no servidor (atributos) e no cliente (render). Os efeitos combinados ("interações") são regras fixas:
 * pelagem deixa a cauda felpuda e cria uma juba; plumagem cria crista, leque de penas na cauda e franja nas asas;
 * pelagem com galhada/veado/alce cobre os chifres de veludo; luminoso acende as pontas das antenas e das penas;
 * muitas caudas ficam mais finas; cromado deixa os chifres metálicos; prognata ganha presas para fora da boca.
 *
 * @param wingPairs       pares de asas (1..3)
 * @param wingScales      tamanho de cada par (o primeiro é sempre 1)
 * @param horns           formatos de chifre que aparecem (1, ou 2 no híbrido)
 * @param hornSize        escala dos chifres procedurais (0.6..1.6)
 * @param chrome          escamas cromadas
 * @param luminous        0, 1 (fraco) ou 2 (forte)
 * @param covering        revestimento
 * @param eyes            olhos (1..5)
 * @param legs            patas (1..8)
 * @param tails           caudas (1..9)
 * @param forks           bifurcações de cada cauda (0..3)
 * @param prognathism     0 = não; senão, quanto a mandíbula avança (0.6..1)
 * @param neonEyes        olhos fluorescentes (halo em volta)
 * @param bones           material dos chifres e espinhos: {BONE} no selvagem, um ou dois nos cristalizados
 * @param glowingBones    cristais que brilham no escuro
 * @param metallicBones   cristais com brilho de metal, qualquer que seja o material
 * @param titanWings      Asas de Titã: enormes, e muito mais velocidade no ar
 * @param heads           cabeças (1..3)
 * @param headTemperaments temperamento de cada cabeça (da esquerda para a direita)
 * @param seed            semente da geometria procedural
 */
public record DragonMorphology(int wingPairs, float[] wingScales, HornShape[] horns, float hornSize, boolean chrome,
                               int luminous, Covering covering, int eyes, int legs, int tails,
                               int forks, float prognathism, boolean neonEyes, BoneMaterial[] bones, boolean glowingBones,
                               boolean metallicBones, boolean titanWings, int heads, Temperament[] headTemperaments, long seed) {

    /** Quanto as Asas de Titã somam à velocidade de voo. */
    public static final double TITAN_FLIGHT = 0.8;

    public static DragonMorphology wild(long seed) {
        return new DragonMorphology(1, new float[]{1F, 0.8F, 0.6F}, new HornShape[]{HornShape.CLASSIC}, 1F, false, 0,
                Covering.SCALES, 2, 2, 1, 0, 0F, false, new BoneMaterial[]{BoneMaterial.BONE}, false, false, false, 1, new Temperament[]{Temperament.CALM}, seed);
    }

    public static DragonMorphology of(DragonGenome g) {
        float b = 0.55F + 0.5F * avg(g.wingSizeB);
        float c = 0.55F + 0.5F * avg(g.wingSizeC);
        int heads = g.count(CountGene.HEADS);
        Temperament[] temps = switch (heads) {
            case 2 -> new Temperament[]{g.temperament[0], g.temperament[1]};
            case 3 -> new Temperament[]{g.temperament[0], g.expressedTemperament(), g.temperament[1]};
            default -> new Temperament[]{g.expressedTemperament()};
        };
        return new DragonMorphology(g.count(CountGene.WINGS), new float[]{1F, b, c}, g.expressedHorns(),
                0.6F + avg(g.hornSize), g.isChrome(), g.luminousLevel(), g.expressedCovering(), g.count(CountGene.EYES),
                g.count(CountGene.LEGS), g.count(CountGene.TAILS), g.count(CountGene.FORKS),
                g.isPrognathous() ? 0.6F + 0.4F * ((g.seed >>> 11 & 255L) / 255F) : 0F, g.hasFluorescentEyes(), g.expressedBones(),
                g.hasCrystalBones() && g.hasGlowingBones(), g.hasCrystalBones() && g.hasMetallicBones(), g.hasTitanWings(), heads, temps, g.seed);
    }

    private static float avg(float[] v) {
        return Math.max(0F, Math.min(1F, (v[0] + v[1]) * 0.5F));
    }

    /** Igual ao selvagem: nada de geometria extra para desenhar. */
    public boolean isWildType() {
        return wingPairs == 1 && horns.length == 1 && horns[0] == HornShape.CLASSIC && !chrome && luminous == 0
                && covering == Covering.SCALES && eyes == 2 && legs == 2 && tails == 1 && forks == 0
                && prognathism == 0F && !neonEyes && !crystalBones() && !titanWings && heads == 1;
    }

    public boolean hasHorn(HornShape shape) {
        for (HornShape h : horns) {
            if (h == shape) {
                return true;
            }
        }
        return false;
    }

    /** Os chifres do modelo do Ice and Fire continuam (só se o formato clássico aparece sozinho ou no híbrido). */
    public boolean keepsClassicHorns() {
        return hasHorn(HornShape.CLASSIC);
    }

    /** Chifres e espinhos cristalizados: a geometria é toda do mod, no lugar dos ossos do modelo. */
    public boolean crystalBones() {
        return bones[0] != BoneMaterial.BONE;
    }

    /** Quanto dos ossos é deste material (0, 0,5 ou 1). */
    public float boneShare(BoneMaterial material) {
        if (!crystalBones()) {
            return 0F;
        }
        int n = 0;
        for (BoneMaterial b : bones) {
            if (b == material) {
                n++;
            }
        }
        return n / (float) bones.length;
    }

    /** Drusas de ametista: tilintam quando o dragão apanha e brilham de leve (como o aglomerado, luz 5). */
    public boolean amethystBones() {
        return boneShare(BoneMaterial.AMETHYST) > 0F;
    }

    /** Todos os cristais refletem como metal. */
    public boolean metalBones() {
        boolean all = crystalBones();
        for (BoneMaterial b : bones) {
            all &= b.metal;
        }
        return all || metallicBones;
    }

    // ------------------------------------------------------------------------------------------------ interações

    public boolean fluffyTail() {
        return covering.furry();
    }

    public boolean mane() {
        return covering.furry();
    }

    public boolean featherCrest() {
        return covering.feathered();
    }

    public boolean tailFan() {
        return covering.feathered();
    }

    public boolean wingFringe() {
        return covering.feathered();
    }

    /** Pelagem cobre galhadas, chifres de veado e de alce com veludo. */
    public boolean velvetHorns() {
        return !crystalBones() && covering.furry() && (hasHorn(HornShape.ANTLER) || hasHorn(HornShape.DEER) || hasHorn(HornShape.MOOSE));
    }

    /** Pontas de antenas e de penas que brilham no escuro. */
    public boolean glowingTips() {
        return luminous > 0 && (hasHorn(HornShape.ANTENNAE) || covering.feathered());
    }

    /** Escala de cada cauda: muitas caudas ficam mais finas. */
    public float tailScale() {
        return tails <= 1 ? 1F : Math.max(0.55F, (float) Math.pow(0.9, tails - 1));
    }

    /** Lista das interações ativas (chaves de tradução), para o Verificador de DNA. */
    public List<String> interactions() {
        List<String> out = new ArrayList<>();
        if (fluffyTail()) {
            out.add("poisondragons.interaction.fluffy_tail");
        }
        if (featherCrest()) {
            out.add("poisondragons.interaction.feather_crest");
        }
        if (velvetHorns()) {
            out.add("poisondragons.interaction.velvet_horns");
        }
        if (glowingTips()) {
            out.add("poisondragons.interaction.glowing_tips");
        }
        if (chrome && horns.length > 0 && !(horns.length == 1 && horns[0] == HornShape.CLASSIC)) {
            out.add("poisondragons.interaction.chrome_horns");
        }
        if (crystalBones()) {
            out.add(bones.length > 1 ? "poisondragons.interaction.mixed_bones" : "poisondragons.interaction.crystal_bones");
            if (amethystBones()) {
                out.add("poisondragons.interaction.amethyst_bones");
            }
            if (boneShare(BoneMaterial.NETHERITE) > 0F) {
                out.add("poisondragons.interaction.netherite_bones");
            }
            if (covering.furry()) {
                out.add("poisondragons.interaction.crystal_fur");
            }
        }
        if (tails > 1) {
            out.add("poisondragons.interaction.thin_tails");
        }
        if (forks > 0 && tails > 1) {
            out.add("poisondragons.interaction.forked_tails");
        }
        if (covering.sculk()) {
            out.add(covering == Covering.SCULK ? "poisondragons.interaction.sculk_glow" : "poisondragons.interaction.sculk_mix");
        }
        if (prognathism > 0F) {
            out.add("poisondragons.interaction.tusks");
        }
        if (luminous > 0 && eyes > 2) {
            out.add("poisondragons.interaction.bright_eyes");
        }
        if (titanWings) {
            out.add("poisondragons.interaction.titan_flight");
        }
        if (heads > 1) {
            out.add("poisondragons.interaction.many_bites");
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ efeitos no jogo

    /** Multiplicador da velocidade no chão (patas e cabeças medrosas). */
    public double groundSpeedMultiplier() {
        double m = switch (legs) {
            case 1 -> 0.65;
            case 2 -> 1.0;
            case 3 -> 1.06;
            case 4 -> 1.12;
            case 5 -> 1.16;
            case 6 -> 1.2;
            case 7 -> 1.23;
            default -> 1.26;
        };
        return m * temperamentSpeed();
    }

    /** Multiplicador da velocidade de voo (pares de asas e o tamanho deles; penas ajudam, metal pesa). */
    public double flightSpeedMultiplier() {
        double m = 1.0;
        if (wingPairs >= 2) {
            m += 0.22 * wingScales[1];
        }
        if (wingPairs >= 3) {
            m += 0.18 * wingScales[2];
        }
        if (titanWings) {
            m += TITAN_FLIGHT;
        }
        if (covering.feathered()) {
            m += 0.08;
        }
        if (chrome) {
            m -= 0.05;
        }
        return m * temperamentSpeed();
    }

    private double temperamentSpeed() {
        double m = 1.0;
        for (Temperament t : headTemperaments) {
            if (t == Temperament.TIMID) {
                m += 0.05;
            }
        }
        return m;
    }

    /** Multiplicador do dano de mordida: mais cabeças mordem mais; agressivas +10%, medrosas −10%, prognata +10%. */
    public double attackMultiplier() {
        double m = 1.0 + 0.15 * (heads - 1);
        for (Temperament t : headTemperaments) {
            if (t == Temperament.AGGRESSIVE) {
                m += 0.1;
            } else if (t == Temperament.TIMID) {
                m -= 0.1;
            }
        }
        if (prognathism > 0F) {
            m += 0.1;
        }
        return Math.max(0.5, m);
    }

    /** Armadura extra: cromado +4, sculk +2, pelagem +1, ossos cristalizados +0,5 a +4 conforme o material. */
    public double armorBonus() {
        float bone = 0F;
        for (BoneMaterial b : bones) {
            bone += b.armor / bones.length;
        }
        return bone + (chrome ? 4.0 : 0.0) + (covering.sculk() ? 2.0 : 0.0) + (covering.furry() ? 1.0 : 0.0);
    }

    /** Dureza da armadura, como a das armaduras do jogo: ossos de diamante +2, de netherita +4. */
    public double armorToughness() {
        double t = 0;
        for (BoneMaterial b : crystalBones() ? bones : new BoneMaterial[0]) {
            t += b.toughness() / bones.length;
        }
        return t;
    }

    /** Resistência a empurrão: ossos de netherita, como a armadura de netherita. */
    public double knockbackResistance() {
        return 0.4 * boneShare(BoneMaterial.NETHERITE);
    }

    /** Pelagem protege do congelamento (neve fofa, sopro de gelo de outros dragões não). */
    public boolean freezeImmune() {
        return covering.furry();
    }

    /** Nível de luz emitido (integração com o Dynamic Lights): 0, 5 (drusas de ametista), 7 (ossos luminosos), 9 ou 15. */
    public int lightLevel() {
        return luminous <= 0 ? glowingBones ? 7 : amethystBones() ? 5 : 0 : luminous == 1 ? 9 : 15;
    }

    @Override
    public String toString() {
        StringBuilder b = new StringBuilder("morph[");
        b.append("wings=").append(wingPairs * 2).append(" eyes=").append(eyes).append(" legs=").append(legs)
                .append(" tails=").append(tails).append(" forks=").append(forks).append(" heads=").append(heads).append(" horns=");
        for (HornShape h : horns) {
            b.append(h.id).append(' ');
        }
        b.append(covering.id);
        if (crystalBones()) {
            b.append(glowingBones ? " glowing" : "").append(metallicBones ? " metallic" : "").append(" bones=").append(this.bones[0].id);
            if (this.bones.length > 1) {
                b.append('+').append(this.bones[1].id);
            }
        }
        if (chrome) {
            b.append(" chrome");
        }
        if (luminous > 0) {
            b.append(" luminous").append(luminous);
        }
        if (prognathism > 0F) {
            b.append(" prognathous");
        }
        if (titanWings) {
            b.append(" titan_wings");
        }
        if (neonEyes) {
            b.append(" neon_eyes");
        }
        return b.append(']').toString();
    }
}
