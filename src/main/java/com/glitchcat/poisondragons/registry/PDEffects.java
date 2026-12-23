package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.effect.AscendedEffects;
import com.glitchcat.poisondragons.effect.HauntingEffect;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.effect.DragonVenomEffect;
import com.glitchcat.poisondragons.effect.InfectionEffect;
import com.glitchcat.poisondragons.effect.SoakedEffect;
import com.glitchcat.poisondragons.effect.WindsweptEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Efeitos. */
public final class PDEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, PoisonDragons.MOD_ID);

    /** Peçonha Dracônica: veneno que PODE matar e corrói a armadura. Aplicado pelo sopro, cargas e armas de veneno. */
    public static final RegistryObject<MobEffect> DRAGON_VENOM = EFFECTS.register("dragon_venom", DragonVenomEffect::new);

    /** Encharcado: lento, não pega fogo e leva mais dano de raio. Aplicado pelo dragão de água e pelas armas dele. */
    public static final RegistryObject<MobEffect> SOAKED = EFFECTS.register("soaked", SoakedEffect::new);

    /** Infecção: dano que pode matar, cura pela metade e contágio. Aplicada pelo dragão de bactéria e pelas armas dele. */
    public static final RegistryObject<MobEffect> INFECTION = EFFECTS.register("infection", InfectionEffect::new);

    /** Assombração: mais lento, golpe mais fraco e sussurros. Aplicada pelo dragão fantasma e pelas armas dele. */
    public static final RegistryObject<MobEffect> HAUNTING = EFFECTS.register("haunting", HauntingEffect::new);

    /** Vendaval: rajadas que empurram e quedas que doem mais. Aplicado pelo dragão dos ventos e pelas armas dele. */
    public static final RegistryObject<MobEffect> VOID_TOUCH = EFFECTS.register("void_touch", com.glitchcat.poisondragons.effect.VoidTouchEffect::new);
    public static final RegistryObject<MobEffect> WINDSWEPT = EFFECTS.register("windswept", WindsweptEffect::new);

    // ---- formas transcendidas (ver effect/AscendedEffects)

    /** Derretido (Magma): a armadura amolece e a pele queima. */
    public static final RegistryObject<MobEffect> MOLTEN = EFFECTS.register("molten", AscendedEffects.Molten::new);
    /** Apodrecimento (Decadência): come a vida máxima. */
    public static final RegistryObject<MobEffect> DECAY = EFFECTS.register("decay", AscendedEffects.Decay::new);
    /** Corrupção Etérea (Ether): cinco níveis de contaminação. */
    public static final RegistryObject<MobEffect> ETHER_CORRUPTION = EFFECTS.register("ether_corruption", AscendedEffects.EtherCorruption::new);
    /** Pressão Abissal: esmaga e tira o ar. */
    public static final RegistryObject<MobEffect> ABYSSAL_PRESSURE = EFFECTS.register("abyssal_pressure", AscendedEffects.AbyssalPressure::new);
    /** Phyresis: marcadores de óleo, até dez. */
    public static final RegistryObject<MobEffect> PHYRESIS = EFFECTS.register("phyresis", AscendedEffects.Phyresis::new);
    /** Esvaziado (Vazio): sem mente, sem voz e, no quinto nível, sem vontade. */
    public static final RegistryObject<MobEffect> HOLLOWED = EFFECTS.register("hollowed", AscendedEffects.Hollowed::new);

    private PDEffects() {
    }
}
