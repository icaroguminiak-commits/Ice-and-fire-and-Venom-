package com.glitchcat.poisondragons.client.gear;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.registry.PDParticles;
import com.glitchcat.poisondragons.transcend.Ascension;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * SÓ CLIENTE. O jeito de cada elemento nos equipamentos de dragão: as cores e a forma do rastro das espadas, e a cor do reflexo
 * do aço dracônico e da Liga. O item é reconhecido pelo nome de registro, então vale também para os do Ice and Fire.
 */
public final class GearLook {
    /** Como o rastro da espada se comporta. */
    public enum Element {
        FIRE("fire", 0xFF5A10, 0xFFE27A, () -> ParticleTypes.FLAME, 0.10F, 5F, 0F, 1),
        ICE("ice", 0x7CC8F0, 0xF4FDFF, () -> ParticleTypes.SNOWFLAKE, 0F, 0F, 0.16F, 1),
        LIGHTNING("lightning", 0x7A4CFF, 0xF2E9FF, () -> ParticleTypes.ELECTRIC_SPARK, 0F, 0F, 0.42F, 2),
        POISON("poison", 0x5FAF1E, 0xDDF56A, () -> PDParticles.VENOM_DRIP.get(), 0.07F, 3F, 0F, 1),
        SCULK("sculk", 0x0A5A66, 0x5FF4F6, () -> PDParticles.SCULK_MOTE.get(), 0F, 0F, 0F, 3),
        WATER("water", 0x2470D8, 0xC8F2FF, () -> ParticleTypes.SPLASH, 0.16F, 3F, 0F, 1),
        BACTERIA("bacteria", 0x8E1626, 0xF0788A, () -> ParticleTypes.CRIMSON_SPORE, 0.12F, 7F, 0.05F, 1),
        GHOST("ghost", 0x74D8C8, 0xE6FFF8, () -> ParticleTypes.SOUL, 0.05F, 2F, 0F, 3),
        WIND("wind", 0xC6E4EE, 0xFFFFFF, () -> ParticleTypes.CLOUD, 0.05F, 2F, 0F, 4),
        END("end", 0x7A1FC8, 0xFF9CF6, () -> ParticleTypes.REVERSE_PORTAL, 0F, 0F, 0.10F, 2);

        final String id;
        final int body, edge;
        final Supplier<ParticleOptions> spark;
        /** Ondulação do arco, quantas ondas ele tem, quanto ele quebra em ângulos e quantos riscos são. */
        final float wave, waves, jag;
        final int copies;

        Element(String id, int body, int edge, Supplier<ParticleOptions> spark, float wave, float waves, float jag, int copies) {
            this.id = id;
            this.body = body;
            this.edge = edge;
            this.spark = spark;
            this.wave = wave;
            this.waves = waves;
            this.jag = jag;
            this.copies = copies;
        }

        static Element of(String id) {
            for (Element e : values()) {
                if (e.id.equals(id)) {
                    return e;
                }
            }
            return null;
        }
    }

    private static final GearLook NONE = new GearLook(null, null);
    private static final Map<Item, GearLook> LOOKS = new IdentityHashMap<>();

    public final Element element;
    /** A forma transcendida, na Liga; {@code null} no osso e no aço. */
    @Nullable
    public final Ascension form;

    private GearLook(Element element, @Nullable Ascension form) {
        this.element = element;
        this.form = form;
    }

    /** O jeito do item, ou {@code null} se ele não é de osso elementar, aço dracônico ou Liga. Só na thread do cliente. */
    @Nullable
    public static GearLook of(Item item) {
        GearLook look = LOOKS.get(item);
        if (look == null) {
            look = resolve(item);
            LOOKS.put(item, look);
        }
        return look == NONE ? null : look;
    }

    private static GearLook resolve(Item item) {
        if (!(item instanceof TieredItem) && !(item instanceof ArmorItem)) {
            return NONE;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.getNamespace().equals(PoisonDragons.MOD_ID) && !id.getNamespace().equals("iceandfire")) {
            return NONE;
        }
        String path = id.getPath();
        if (path.startsWith("transcendence_alloy_")) {
            for (Ascension form : Ascension.values()) {
                if (path.startsWith("transcendence_alloy_" + form.id + "_")) {
                    return new GearLook(elementOf(form), form);
                }
            }
        }
        String name = path.startsWith("dragonbone_sword_") ? path.substring(17)
                : path.startsWith("dragonsteel_") && path.lastIndexOf('_') > 12 ? path.substring(12, path.lastIndexOf('_')) : "";
        Element element = Element.of(name);
        return element == null ? NONE : new GearLook(element, null);
    }

    private static Element elementOf(Ascension form) {
        return switch (form) {
            case MAGMA -> Element.FIRE;
            case PERMAFROST -> Element.ICE;
            case STORM -> Element.LIGHTNING;
            case DECAY -> Element.POISON;
            case ETHER -> Element.SCULK;
            case ABYSSAL -> Element.WATER;
            case PHYREXIAN -> Element.BACTERIA;
            case HOLLOW -> Element.GHOST;
            case TORNADO -> Element.WIND;
            case VOID -> Element.END;
        };
    }

    public boolean isSword(Item item) {
        return item instanceof SwordItem;
    }

    /** O osso de dragão já tem o brilho de encantamento do Ice and Fire; o reflexo é do aço e da Liga. */
    public static boolean hasSheen(Item item) {
        return of(item) != null && !BuiltInRegistries.ITEM.getKey(item).getPath().startsWith("dragonbone_");
    }

    public int body() {
        return this.form == Ascension.VOID ? 0x0A0A12 : this.form != null ? this.form.color : this.element.body;
    }

    public int edge() {
        return this.form == Ascension.VOID ? 0xF4F6FF : this.element.edge;
    }

    /** Nome da textura do reflexo ({@code textures/misc/sheen_<nome>.png}). */
    public String sheen() {
        return this.form != null ? this.form.id : this.element.id;
    }
}
