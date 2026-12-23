package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.particle.CorruptionParticleOptions;
import com.mojang.serialization.Codec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Partículas. O cliente (agente de renderização) registra os providers; as definições ficam em
 * assets/poisondragons/particles/*.json.
 */
public final class PDParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, PoisonDragons.MOD_ID);

    /** Nuvem de gás tóxico do sopro (verde-amarelada, cresce e some). */
    public static final RegistryObject<SimpleParticleType> POISON_GAS = PARTICLES.register("poison_gas", () -> new SimpleParticleType(false));
    /** Gota de peçonha que pinga da boca do dragão e das armas de veneno. */
    public static final RegistryObject<SimpleParticleType> VENOM_DRIP = PARTICLES.register("venom_drip", () -> new SimpleParticleType(false));

    /** Anel de som do sopro sônico: cresce na direção em que viaja. */
    public static final RegistryObject<SimpleParticleType> ECHO_WAVE = PARTICLES.register("echo_wave", () -> new SimpleParticleType(true));
    /** Fagulha ciano do sculk. */
    public static final RegistryObject<SimpleParticleType> SCULK_MOTE = PARTICLES.register("sculk_mote", () -> new SimpleParticleType(false));

    /** Gota esticada do jato pressurizado do dragão de água: rápida, translúcida, alongada na direção em que voa. */
    public static final RegistryObject<SimpleParticleType> WATER_JET = PARTICLES.register("water_jet", () -> new SimpleParticleType(false));

    /** Gota do jato de corrupção do dragão de bactéria: núcleo esticado ou fio da espiral dupla de sangue e bactéria. */
    public static final RegistryObject<ParticleType<CorruptionParticleOptions>> CORRUPTION = PARTICLES.register("corruption",
            () -> new ParticleType<CorruptionParticleOptions>(false, CorruptionParticleOptions.DESERIALIZER) {
                @Override
                public Codec<CorruptionParticleOptions> codec() {
                    return CorruptionParticleOptions.CODEC;
                }
            });

    private PDParticles() {
    }
}
