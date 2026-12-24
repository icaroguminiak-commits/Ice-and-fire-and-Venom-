package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.world.WorldGenElementRoost;
import com.glitchcat.poisondragons.world.WorldGenPoisonDragonCave;
import com.glitchcat.poisondragons.world.WorldGenPoisonDragonRoosts;
import com.glitchcat.poisondragons.world.WorldGenSculkDragonCave;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.glitchcat.poisondragons.world.WorldGenWaterDragonCave;
import com.glitchcat.poisondragons.world.WorldGenBacteriaDragonCave;
import com.glitchcat.poisondragons.world.WorldGenGhostDragonCave;
import com.glitchcat.poisondragons.world.WorldGenWindDragonCave;
import com.glitchcat.poisondragons.world.WorldGenEndDragonCave;

/**
 * Features de geração de mundo: os ninhos dos dragões do mod (subclasses dos geradores do Ice and Fire).
 */
public final class PDFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, PoisonDragons.MOD_ID);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> POISON_DRAGON_ROOST = FEATURES.register("poison_dragon_roost",
            () -> new WorldGenPoisonDragonRoosts(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> POISON_DRAGON_CAVE = FEATURES.register("poison_dragon_cave",
            () -> new WorldGenPoisonDragonCave(NoneFeatureConfiguration.CODEC));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SCULK_DRAGON_CAVE = FEATURES.register("sculk_dragon_cave",
            () -> new WorldGenSculkDragonCave(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> WATER_DRAGON_CAVE = FEATURES.register("water_dragon_cave",
            () -> new WorldGenWaterDragonCave(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> BACTERIA_DRAGON_CAVE = FEATURES.register("bacteria_dragon_cave",
            () -> new WorldGenBacteriaDragonCave(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GHOST_DRAGON_CAVE = FEATURES.register("ghost_dragon_cave",
            () -> new WorldGenGhostDragonCave(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> WIND_DRAGON_CAVE = FEATURES.register("wind_dragon_cave",
            () -> new WorldGenWindDragonCave(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> END_DRAGON_CAVE = FEATURES.register("end_dragon_cave",
            () -> new WorldGenEndDragonCave(NoneFeatureConfiguration.CODEC));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SCULK_DRAGON_ROOST = FEATURES.register("sculk_dragon_roost", WorldGenElementRoost::sculk);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> WATER_DRAGON_ROOST = FEATURES.register("water_dragon_roost", WorldGenElementRoost::water);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> BACTERIA_DRAGON_ROOST = FEATURES.register("bacteria_dragon_roost", WorldGenElementRoost::bacteria);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GHOST_DRAGON_ROOST = FEATURES.register("ghost_dragon_roost", WorldGenElementRoost::ghost);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> WIND_DRAGON_ROOST = FEATURES.register("wind_dragon_roost", WorldGenElementRoost::wind);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> END_DRAGON_ROOST = FEATURES.register("end_dragon_roost", WorldGenElementRoost::end);

    private PDFeatures() {
    }
}
