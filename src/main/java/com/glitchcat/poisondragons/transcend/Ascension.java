package com.glitchcat.poisondragons.transcend;

import com.glitchcat.poisondragons.entity.DragonElement;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

/**
 * As dez formas que um dragão assume ao transcender, uma por espécie. O elemento continua o mesmo (vantagens, forja,
 * armaduras de escama); mudam a aparência, o sopro ({@link AscendedBreath}) e o que acontece com quem o ataca.
 */
public enum Ascension {
    MAGMA("magma", WildGenomes.FIRE, DragonElement.FIRE, 0xFF7A1E),
    PERMAFROST("permafrost", WildGenomes.ICE, DragonElement.ICE, 0x9FE6FF),
    STORM("storm", WildGenomes.LIGHTNING, DragonElement.LIGHTNING, 0x8FB4FF),
    DECAY("decay", WildGenomes.POISON, DragonElement.POISON, 0x9A9550),
    ETHER("ether", WildGenomes.SCULK, DragonElement.SCULK, 0x5CFFB0),
    ABYSSAL("abyssal", WildGenomes.WATER, DragonElement.WATER, 0x3FC4FF),
    PHYREXIAN("phyrexian", WildGenomes.BACTERIA, DragonElement.BACTERIA, 0xE8DDD2),
    HOLLOW("hollow", WildGenomes.GHOST, DragonElement.GHOST, 0xE0243E),
    TORNADO("tornado", WildGenomes.WIND, DragonElement.WIND, 0xBFE8FF),
    VOID("void", WildGenomes.END, DragonElement.END, 0xC4CCE0);

    private static final Ascension[] ALL = values();

    public final String id;
    /** Nome do {@code DragonType} de onde ela vem. */
    public final String type;
    public final DragonElement element;
    /** Cor que identifica a forma nas telas. */
    public final int color;

    Ascension(String id, String type, DragonElement element, int color) {
        this.id = id;
        this.type = type;
        this.element = element;
        this.color = color;
    }

    @Nullable
    public static Ascension ofType(String dragonType) {
        for (Ascension a : ALL) {
            if (a.type.equals(dragonType)) {
                return a;
            }
        }
        return null;
    }

    public static Ascension byIndex(int index) {
        return ALL[Math.floorMod(index, ALL.length)];
    }

    /** "Dragão de Magma". */
    public MutableComponent displayName() {
        return Component.translatable("poisondragons.ascension." + this.id);
    }

    /** O que o sopro faz, em uma frase. */
    public MutableComponent description() {
        return Component.translatable("poisondragons.ascension." + this.id + ".desc");
    }

    /** Tinta das partículas da forma ({@code CorruptionParticleOptions}): {@code t} de 0 a 2 anda pelas três cores dela. */
    public float tint(float t) {
        return 5.0F + this.ordinal() * 3.0F + Math.max(0.0F, Math.min(1.999F, t));
    }
}
