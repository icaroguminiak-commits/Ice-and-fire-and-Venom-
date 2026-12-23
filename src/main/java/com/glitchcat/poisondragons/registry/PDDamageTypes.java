package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.PoisonDragons;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Tipos de dano (data/poisondragons/damage_type/*.json). */
public final class PDDamageTypes {
    /** Sopro e cargas do dragão de veneno. */
    public static final ResourceKey<DamageType> DRAGON_POISON = ResourceKey.create(Registries.DAMAGE_TYPE, PoisonDragons.id("dragon_poison"));
    /** Dano por tick da Peçonha Dracônica. */
    public static final ResourceKey<DamageType> DRAGON_VENOM = ResourceKey.create(Registries.DAMAGE_TYPE, PoisonDragons.id("dragon_venom"));

    /** Sopro, explosão sônica e espada do dragão de sculk: ignora armadura e escudo. */
    public static final ResourceKey<DamageType> DRAGON_SONIC = ResourceKey.create(Registries.DAMAGE_TYPE, PoisonDragons.id("dragon_sonic"));
    /** Sopro, carga e espada do dragão de água. */
    public static final ResourceKey<DamageType> DRAGON_WATER = ResourceKey.create(Registries.DAMAGE_TYPE, PoisonDragons.id("dragon_water"));
    /** Sopro, carga e espada do dragão de bactéria. */
    public static final ResourceKey<DamageType> DRAGON_BACTERIA = ResourceKey.create(Registries.DAMAGE_TYPE, PoisonDragons.id("dragon_bacteria"));
    /** Sopro, carga e espada do dragão fantasma. */
    public static final ResourceKey<DamageType> DRAGON_GHOST = ResourceKey.create(Registries.DAMAGE_TYPE, PoisonDragons.id("dragon_ghost"));

    /** Quarta coleta de genes no mesmo dragão: ignora armadura, resistência e tudo mais. */
    public static final ResourceKey<DamageType> DNA_BREAKDOWN = ResourceKey.create(Registries.DAMAGE_TYPE, PoisonDragons.id("dna_breakdown"));
    /** Sopro, carga e espada do dragão de vento. */
    public static final ResourceKey<DamageType> DRAGON_WIND = ResourceKey.create(Registries.DAMAGE_TYPE, PoisonDragons.id("dragon_wind"));
    /** Sopro, carga e espada do dragão de end. */
    public static final ResourceKey<DamageType> DRAGON_END = ResourceKey.create(Registries.DAMAGE_TYPE, PoisonDragons.id("dragon_end"));

    private PDDamageTypes() {
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> key, @Nullable Entity direct, @Nullable Entity causing) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), direct, causing);
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> key) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }
}
