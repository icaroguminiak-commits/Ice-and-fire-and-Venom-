package com.glitchcat.poisondragons.genetics;

import net.minecraft.util.RandomSource;

import java.util.Arrays;
import java.util.List;

/**
 * De que são feitos os ossos que aparecem por fora: chifres, espinhos, presas e garras. Osso comum domina; com dois alelos
 * mutantes eles cristalizam, e dois materiais diferentes crescem misturados.
 * <p>
 * A ordem (sem {@link #BONE}) é a das células de {@code textures/models/dragon/bones.png}, feita por {@code tools/ossos.py}.
 */
public enum BoneMaterial {
    /** Osso comum (tipo selvagem). */
    BONE("bone", MutationRarity.COMMON, 0xDCD2B8, false, 0F),
    /** Cristal da cor dos desenhos do próprio dragão. */
    CRYSTAL("crystal", MutationRarity.COMMON, 0xC4C4C4, false, 1F),
    QUARTZ("quartz", MutationRarity.COMMON, 0xEDE6DF, false, 1F),
    /** Drusas de ametista: brotos roxos que tilintam quando o dragão apanha, e brilham de leve como o aglomerado. */
    AMETHYST("amethyst", MutationRarity.RARE, 0x8663C0, false, 1F),
    PRISMARINE("prismarine", MutationRarity.UNCOMMON, 0x529283, false, 1.5F),
    COAL("coal", MutationRarity.COMMON, 0x1F1F22, false, 0.5F),
    COPPER("copper", MutationRarity.COMMON, 0xBA6E52, true, 1.5F),
    IRON("iron", MutationRarity.UNCOMMON, 0xD2C4B9, true, 2F),
    GOLD("gold", MutationRarity.RARE, 0xF1C437, true, 1F),
    REDSTONE("redstone", MutationRarity.UNCOMMON, 0xBA1B06, false, 1F),
    LAPIS("lapis", MutationRarity.UNCOMMON, 0x21488B, false, 1F),
    EMERALD("emerald", MutationRarity.EPIC, 0x27D15A, false, 2F),
    DIAMOND("diamond", MutationRarity.EPIC, 0x66F3E7, false, 3F),
    /** Placas de netherita sobre detritos ancestrais: a mais resistente (armadura e resistência a empurrão). */
    NETHERITE("netherite", MutationRarity.LEGENDARY, 0x484446, true, 4F);

    /** Os materiais cristalizados (sem o osso comum). */
    public static final List<BoneMaterial> MUTANTS = Arrays.stream(values()).filter(m -> m != BONE).toList();

    public final String id;
    /** Raridade da mutação: os mais valiosos mais raros. */
    public final MutationRarity rarity;
    /** Cor média (RGB): garras e dentes, que são pintados na textura do corpo. */
    public final int color;
    /** Reflete como metal mesmo sem o gene dos ossos metálicos. */
    public final boolean metal;
    /** Armadura a mais. */
    public final float armor;

    BoneMaterial(String id, MutationRarity rarity, int color, boolean metal, float armor) {
        this.id = id;
        this.rarity = rarity;
        this.color = color;
        this.metal = metal;
        this.armor = armor;
    }

    /** Dureza de armadura a mais, como nas armaduras do jogo: diamante 2, netherita 4. */
    public float toughness() {
        return this == NETHERITE ? 4F : this == DIAMOND ? 2F : 0F;
    }

    /** Célula da textura dos ossos. */
    public int cell() {
        return ordinal() - 1;
    }

    /** O que aparece com os dois alelos: um material, ou dois misturados. */
    public static BoneMaterial[] express(BoneMaterial a, BoneMaterial b) {
        if (a == BONE || b == BONE) {
            return new BoneMaterial[]{BONE};
        }
        if (a == b) {
            return new BoneMaterial[]{a};
        }
        return a.ordinal() < b.ordinal() ? new BoneMaterial[]{a, b} : new BoneMaterial[]{b, a};
    }

    /** Um material de osso cristalizado ao acaso, pela raridade ({@link MutationRarity#pick}). */
    public static BoneMaterial random(RandomSource r) {
        return MutationRarity.pick(MUTANTS, m -> m.rarity, r);
    }

    public static BoneMaterial byId(String id) {
        for (BoneMaterial m : values()) {
            if (m.id.equals(id)) {
                return m;
            }
        }
        return BONE;
    }

    public String translationKey() {
        return "poisondragons.bone." + id;
    }
}
