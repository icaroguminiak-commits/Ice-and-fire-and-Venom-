package com.glitchcat.poisondragons.world;

import com.github.alexthe666.iceandfire.world.IafWorldData;
import com.github.alexthe666.iceandfire.world.IafWorldRegistry;
import com.github.alexthe666.iceandfire.world.gen.TypedFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Regras comuns dos ninhos de veneno. Substitui o {@code WorldUtil.canGenerate} do Ice and Fire (que usa as chances do
 * {@code IafConfig}) pelas chances do {@code PDConfig}, mas mantém as mesmas proteções do Ice and Fire: longe do spawn
 * e longe de outras estruturas perigosas (a lista é compartilhada com os ninhos de fogo/gelo/raio).
 */
final class PoisonNestGen {
    private PoisonNestGen() {
    }

    static boolean canGenerate(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.IntValue chance, WorldGenLevel level,
                               RandomSource random, BlockPos origin, TypedFeature feature, boolean checkFluid) {
        if (!enabled.get() || random.nextInt(chance.get()) != 0 || !IafWorldRegistry.isFarEnoughFromSpawn(level, origin)) {
            return false;
        }
        return isAlone(level, origin, feature) && (!checkFluid || level.getFluidState(origin.below()).isEmpty());
    }

    /** Longe dos outros ninhos. Só pergunte quando o ninho for mesmo nascer: o Ice and Fire guarda o lugar da pergunta. */
    static boolean isAlone(WorldGenLevel level, BlockPos origin, TypedFeature feature) {
        IafWorldData.FeatureType type = feature.getFeatureType();
        return IafWorldRegistry.isFarEnoughFromDangerousGen(level, origin, feature.getId(), type);
    }
}
