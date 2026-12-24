package com.glitchcat.poisondragons.mixin;

import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.function.Supplier;

/** A ordem das features em cada etapa: é ela que dá a semente do sorteio de cada caverna. */
@Mixin(ChunkGenerator.class)
public interface ChunkGeneratorAccessor {
    @Accessor("featuresPerStep")
    Supplier<List<FeatureSorter.StepFeatureData>> poisondragons$features();
}
