package com.glitchcat.poisondragons.world;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityEndDragon;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.github.alexthe666.iceandfire.world.IafWorldRegistry;
import net.minecraft.server.level.WorldGenRegion;
import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.HomePosition;
import com.github.alexthe666.iceandfire.world.gen.WorldGenCaveStalactites;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.NotNull;

/** Caverna do dragão de end: as esferas escavadas do Ice and Fire com as paredes, o tesouro e os minérios dele. */
public class WorldGenEndDragonCave extends WorldGenNestCave {
    public static final ResourceLocation FEMALE_CHEST = PoisonDragons.id("chests/end_dragon_female_cave");
    public static final ResourceLocation MALE_CHEST = PoisonDragons.id("chests/end_dragon_male_cave");
    public static final TagKey<Block> CAVE_ORES = TagKey.create(Registries.BLOCK, PoisonDragons.id("end_dragon_cave_ores"));

    public WorldGenEndDragonCave(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
        this.DRAGON_CHEST = FEMALE_CHEST;
        this.DRAGON_MALE_CHEST = MALE_CHEST;
        this.CEILING_DECO = new WorldGenCaveStalactites(Blocks.END_STONE, 6);
        this.PALETTE_BLOCK1 = Blocks.END_STONE.defaultBlockState();
        this.PALETTE_BLOCK2 = Blocks.END_STONE_BRICKS.defaultBlockState();
        this.TREASURE_PILE = PDBlocks.PEARL_PILE.get().defaultBlockState();
        this.dragonTypeOreTag = CAVE_ORES;
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        // com /place a caverna nasce onde foi pedida; no terreno, só ao lado de uma estrutura abandonada
        if (level instanceof WorldGenRegion region && (!PDConfig.GENERATE_END_CAVES.get() || !IafWorldRegistry.isFarEnoughFromSpawn(level, origin)
                || !AbandonedPlaces.nestsHere(region, new ChunkPos(origin), PDConfig.END_CAVE_CHANCE.get())) || !PoisonNestGen.isAlone(level, origin, this)) {
            return false;
        }
        this.isMale = random.nextBoolean();
        ChunkPos chunk = level.getChunk(origin).getPos();
        int floor = 40;
        for (int x = 0; x < 20; x++) {
            for (int z = 0; z < 20; z++) {
                floor = Math.min(floor, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + x, origin.getZ() + z));
            }
        }
        floor -= 20 + random.nextInt(30);
        if (floor < level.getMinBuildHeight() + 20) {
            return false;
        }
        BlockPos center = new BlockPos((chunk.x << 4) + 8, floor, (chunk.z << 4) + 8);
        int dragonAge = 75 + random.nextInt(50);
        int radius = (int) (dragonAge * 0.2F) + random.nextInt(4);
        this.generateCave(level, radius, 3, center, random);
        EntityEndDragon dragon = PDEntities.END_DRAGON.get().create(level.getLevel());
        if (dragon != null) {
            dragon.setGender(this.isMale);
            dragon.growDragon(dragonAge);
            dragon.setAgingDisabled(true);
            dragon.setHealth(dragon.getMaxHealth());
            dragon.setVariant(random.nextInt(4));
            dragon.absMoveTo(center.getX() + 0.5D, center.getY() + 0.5D, center.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            dragon.setInSittingPose(true);
            dragon.homePos = new HomePosition(center, level.getLevel());
            dragon.setHunger(50);
            level.addFreshEntity(dragon);
        }
        return true;
    }

    @Override
    public EntityType<? extends EntityDragonBase> getDragonType() {
        return PDEntities.END_DRAGON.get();
    }
}
