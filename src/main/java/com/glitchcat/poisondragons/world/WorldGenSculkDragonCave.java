package com.glitchcat.poisondragons.world;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.util.HomePosition;
import com.github.alexthe666.iceandfire.world.IafWorldRegistry;
import com.github.alexthe666.iceandfire.world.gen.WorldGenCaveStalactites;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntitySculkDragon;
import com.glitchcat.poisondragons.entity.EntitySculkDragonEgg;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * Caverna do dragão de sculk, na Deep Dark: as esferas escavadas do Ice and Fire com paredes de sculk e ardósia,
 * estalactites de ardósia, pilhas de lascas de eco no lugar do ouro, veios, sensores, gritos e catalisadores de sculk. O
 * grito sônico daqui não invoca o Warden. Nunca nasce numa Cidade Ancestral.
 */
public class WorldGenSculkDragonCave extends WorldGenNestCave {
    public static final ResourceLocation FEMALE_CHEST = PoisonDragons.id("chests/sculk_dragon_female_cave");
    public static final ResourceLocation MALE_CHEST = PoisonDragons.id("chests/sculk_dragon_male_cave");
    public static final TagKey<Block> CAVE_ORES = TagKey.create(Registries.BLOCK, PoisonDragons.id("sculk_dragon_cave_ores"));

    public WorldGenSculkDragonCave(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
        this.DRAGON_CHEST = FEMALE_CHEST;
        this.DRAGON_MALE_CHEST = MALE_CHEST;
        this.CEILING_DECO = new WorldGenCaveStalactites(Blocks.DEEPSLATE, 6);
        this.PALETTE_BLOCK1 = Blocks.SCULK.defaultBlockState();
        this.PALETTE_BLOCK2 = Blocks.DEEPSLATE.defaultBlockState();
        this.TREASURE_PILE = PDBlocks.ECHO_PILE.get().defaultBlockState();
        this.dragonTypeOreTag = CAVE_ORES;
    }

    @Override
    public boolean place(@NotNull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!PDConfig.GENERATE_SCULK_CAVES.get() || random.nextInt(PDConfig.SCULK_CAVE_CHANCE.get()) != 0
                || !IafWorldRegistry.isFarEnoughFromSpawn(level, origin) || nearAncientCity(level, origin)
                || !SculkCaveData.claim(level.getLevel(), origin)) {
            return false;
        }
        this.isMale = random.nextBoolean();
        ChunkPos chunk = new ChunkPos(origin);
        int dragonAge = 75 + random.nextInt(50);
        int radius = (int) (dragonAge * 0.2F) + random.nextInt(4);
        // o fundo da esfera fica acima da rocha-mãe
        int y = Math.max(origin.getY(), level.getMinBuildHeight() + 8 + radius / 2);
        BlockPos center = new BlockPos((chunk.x << 4) + 8, y, (chunk.z << 4) + 8);
        this.generateCave(level, radius, 3, center, random);
        this.decorate(level, center, radius, random);
        EntitySculkDragon dragon = PDEntities.SCULK_DRAGON.get().create(level.getLevel());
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

    /** O Ice and Fire não tira blocos com block entity; os sensores e catalisadores que já existiam ficariam flutuando. */
    @Override
    protected void carve(LevelAccessor level, Set<BlockPos> positions) {
        for (BlockPos pos : positions) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && (!state.hasBlockEntity() || EntitySculkDragonEgg.isNestingBlock(state))) {
                level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), 2);
            }
        }
    }

    /** Uma Cidade Ancestral no chunk ou encostada nele. */
    private static boolean nearAncientCity(WorldGenLevel level, BlockPos origin) {
        Structure city = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(BuiltinStructures.ANCIENT_CITY);
        ChunkPos chunk = new ChunkPos(origin);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (city != null && !level.getChunk(chunk.x + x, chunk.z + z).getReferencesForStructure(city).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Veios de sculk nas paredes, e sensores, gritos e catalisadores no chão. */
    private void decorate(WorldGenLevel level, BlockPos center, int radius, RandomSource random) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int tries = radius * radius * 2;
        for (int i = 0; i < tries; i++) {
            pos.set(center.getX() + random.nextInt(radius * 2 + 1) - radius, center.getY() + random.nextInt(radius + 1) - radius / 2,
                    center.getZ() + random.nextInt(radius * 2 + 1) - radius);
            if (!level.isEmptyBlock(pos)) {
                continue;
            }
            BlockPos below = pos.below();
            boolean floor = level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                    && level.getBlockState(below).is(BlockTags.SCULK_REPLACEABLE_WORLD_GEN) || level.getBlockState(below).is(Blocks.SCULK);
            int roll = random.nextInt(100);
            if (floor && roll < 6) {
                level.setBlock(pos, Blocks.SCULK_SENSOR.defaultBlockState(), 2);
                level.setBlock(below, Blocks.SCULK.defaultBlockState(), 2);
            } else if (floor && roll < 9) {
                level.setBlock(pos, Blocks.SCULK_SHRIEKER.defaultBlockState().setValue(SculkShriekerBlock.CAN_SUMMON, false), 2);
                level.setBlock(below, Blocks.SCULK.defaultBlockState(), 2);
            } else if (floor && roll < 11) {
                level.setBlock(below, Blocks.SCULK_CATALYST.defaultBlockState(), 2);
            } else if (roll < 45) {
                placeVein(level, pos);
            }
        }
    }

    private static void placeVein(WorldGenLevel level, BlockPos pos) {
        BlockState vein = Blocks.SCULK_VEIN.defaultBlockState();
        boolean any = false;
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (level.getBlockState(next).isFaceSturdy(level, next, side.getOpposite())) {
                vein = vein.setValue(MultifaceBlock.getFaceProperty(side), true);
                any = true;
            }
        }
        if (any) {
            level.setBlock(pos, vein, 2);
        }
    }

    @Override
    public EntityType<? extends EntityDragonBase> getDragonType() {
        return PDEntities.SCULK_DRAGON.get();
    }
}
