package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.IafConfig;
import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.DragonType;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.entity.EntityFireDragon;
import com.github.alexthe666.iceandfire.entity.EntityIceDragon;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.github.alexthe666.iceandfire.entity.tile.TileEntityEggInIce;
import com.github.alexthe666.iceandfire.enums.EnumDragonEgg;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.PoisonDragonType;
import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.genetics.GenomeCarrier;
import com.glitchcat.poisondragons.genetics.PatternType;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Testes da genética (dados, herança) e dos mixins que a ligam aos dragões do Ice and Fire. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class GeneticsGameTests {

    private static DragonGenome carrier(String type, PatternType hidden, long seed) {
        DragonGenome g = WildGenomes.fallback(type, 0);
        g.pattern[0] = PatternType.SOLID;
        g.pattern[1] = hidden;
        g.seed = seed;
        g.invalidate();
        return g;
    }

    @GameTest(template = "arena")
    public static void genomeNbtRoundTrip(GameTestHelper h) {
        DragonGenome g = WildGenomes.create("poison", 2, RandomSource.create(42));
        g.motherName = "Vespa";
        g.generation = 3;
        DragonGenome back = DragonGenome.fromTag(g.save());
        h.assertTrue(back.phenotype().textureKey() == g.phenotype().textureKey(), "fenótipo mudou no NBT");
        h.assertTrue(back.pattern[0] == g.pattern[0] && back.pattern[1] == g.pattern[1], "alelos de padrão mudaram");
        h.assertTrue("Vespa".equals(back.motherName) && back.generation == 3, "linhagem mudou");
        h.assertTrue(back.expressed, "genoma de veneno deve ser expresso");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void childAllelesComeFromParents(GameTestHelper h) {
        RandomSource r = RandomSource.create(7);
        DragonGenome mother = WildGenomes.create("fire", 0, r);
        DragonGenome father = WildGenomes.create("fire", 2, r);
        for (int i = 0; i < 64; i++) {
            DragonGenome c = DragonGenome.cross(mother, father, r, 0.0);
            h.assertTrue(c.primary[0] == mother.primary[0] || c.primary[0] == mother.primary[1], "alelo materno de cor não veio da mãe");
            h.assertTrue(c.primary[1] == father.primary[0] || c.primary[1] == father.primary[1], "alelo paterno de cor não veio do pai");
            h.assertTrue(c.pattern[0] == mother.pattern[0] || c.pattern[0] == mother.pattern[1], "alelo materno de padrão inválido");
            h.assertTrue(c.generation == 1 && c.expressed, "filhote deve ser geração 1 e expresso");
        }
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void colorsBlendBetweenParents(GameTestHelper h) {
        RandomSource r = RandomSource.create(11);
        DragonGenome green = WildGenomes.fallback("poison", 0);
        DragonGenome yellow = WildGenomes.fallback("poison", 3);
        int a = green.phenotype().primary();
        int b = yellow.phenotype().primary();
        float parentsApart = ColorMath.distance(a, b);
        boolean sawHybrid = false;
        for (int i = 0; i < 40; i++) {
            int c = DragonGenome.cross(green, yellow, r, 0.0).phenotype().primary();
            float da = ColorMath.distance(c, a);
            float db = ColorMath.distance(c, b);
            h.assertTrue(da <= parentsApart + 0.01f && db <= parentsApart + 0.01f, "cor do filhote fora do degradê dos pais");
            sawHybrid |= da > 0.02f && db > 0.02f;
        }
        h.assertTrue(sawHybrid, "nenhum filhote com cor intermediária (verde-amarelo)");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void recessivePatternRevealedInQuarterOfCarrierChicks(GameTestHelper h) {
        RandomSource r = RandomSource.create(1234);
        DragonGenome mother = carrier("poison", PatternType.STRIPES, 1);
        DragonGenome father = carrier("poison", PatternType.STRIPES, 2);
        h.assertTrue(mother.expressedPattern() == PatternType.SOLID, "portador não deveria mostrar listras");
        int striped = 0;
        int total = 800;
        for (int i = 0; i < total; i++) {
            if (DragonGenome.cross(mother, father, r, 0.0).expressedPattern() == PatternType.STRIPES) {
                striped++;
            }
        }
        float ratio = striped / (float) total;
        h.assertTrue(ratio > 0.18f && ratio < 0.32f, "proporção de listras fora de ~25%: " + ratio);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void dominantSpotsShowInHeterozygote(GameTestHelper h) {
        DragonGenome g = carrier("poison", PatternType.SPOTS, 3);
        h.assertTrue(g.expressedPattern() == PatternType.SPOTS, "manchas são dominantes sobre o liso");
        h.assertTrue(g.carriesHiddenPattern() && g.hiddenPattern() == PatternType.SOLID, "o alelo liso fica escondido");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void poisonTypeHasOwnId(GameTestHelper h) {
        h.assertTrue(PoisonDragonType.POISON.getIntFromType() == PoisonDragonType.INT_ID, "getIntFromType do veneno deveria ser 3");
        h.assertTrue("poison".equals(DragonType.getNameFromInt(PoisonDragonType.INT_ID)), "getNameFromInt(3) deveria ser poison");
        h.assertTrue(DragonType.FIRE.getIntFromType() == 0 && DragonType.LIGHTNING.getIntFromType() == 2, "tipos nativos mudaram");
        h.succeed();
    }

    private static EntityFireDragon fireDragon(GameTestHelper h, boolean male, int x) {
        EntityFireDragon d = IafEntityRegistry.FIRE_DRAGON.get().create(h.getLevel());
        d.setGender(male);
        d.growDragon(60);
        d.setVariant(male ? 0 : 2);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(x + 0.5, 2, 8.5));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    /** Cruzamento nativo: createEgg (mixin) dá ao ovo o genoma do filhote e escolhe a cor do ovo pela cor herdada. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void nativeBreedingGivesEggAGenome(GameTestHelper h) {
        EntityFireDragon male = fireDragon(h, true, 3);
        EntityFireDragon female = fireDragon(h, false, 11);
        h.runAfterDelay(2, () -> {
            DragonGenome mg = DragonGenetics.getOrCreate(male);
            DragonGenome fg = DragonGenetics.getOrCreate(female);
            EntityDragonEgg egg = male.createEgg(female);
            h.assertTrue(egg != null, "createEgg devolveu null");
            DragonGenome child = DragonGenetics.get(egg).orElse(null);
            h.assertTrue(child != null, "ovo sem genoma (mixin de createEgg não rodou)");
            h.assertTrue(child.expressed && child.generation == 1 && "fire".equals(child.dragonType), "genoma do ovo inválido: " + child);
            // sem mutação, o alelo materno (índice 0) vem da fêmea; com a chance padrão (6%) pode ter mutado um pouco
            float fromMother = Math.min(ColorMath.distance(child.primary[0], fg.primary[0]), ColorMath.distance(child.primary[0], fg.primary[1]));
            float fromFather = Math.min(ColorMath.distance(child.primary[0], mg.primary[0]), ColorMath.distance(child.primary[0], mg.primary[1]));
            h.assertTrue(fromMother <= fromFather + 0.15f, "alelo materno deveria vir da fêmea");
            h.assertTrue(egg.getEggType().dragonType == DragonType.FIRE, "ovo de dragão de fogo deveria ser de fogo");
            h.succeed();
        });
    }

    /** Ovo nativo com genoma: chocar passa o genoma ao dragão; quebrar devolve o item com o genoma. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void nativeEggHatchesAndDropsWithGenome(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        DragonGenome genome = DragonGenome.cross(WildGenomes.fallback("fire", 0), WildGenomes.fallback("fire", 1), RandomSource.create(5), 0.0);
        genome.seed = 99887766L;

        EntityDragonEgg hatching = IafEntityRegistry.DRAGON_EGG.get().create(level);
        hatching.setEggType(EnumDragonEgg.RED);
        Vec3 p1 = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        hatching.moveTo(p1.x, p1.y, p1.z, 0, 0);
        level.addFreshEntity(hatching);
        DragonGenetics.set(hatching, genome.copy());

        EntityDragonEgg broken = IafEntityRegistry.DRAGON_EGG.get().create(level);
        broken.setEggType(EnumDragonEgg.GREEN);
        Vec3 p2 = h.absoluteVec(new Vec3(12.5, 2, 12.5));
        broken.moveTo(p2.x, p2.y, p2.z, 0, 0);
        level.addFreshEntity(broken);
        DragonGenetics.set(broken, genome.copy());

        h.runAfterDelay(1, () -> {
            h.assertTrue(!hatching.isRemoved(), "o ovo sumiu antes da hora: " + hatching.getRemovalReason()
                    + " pos=" + hatching.position() + " bloco=" + level.getBlockState(hatching.blockPosition()));
            h.assertTrue(DragonGenetics.get(hatching).isPresent(), "o ovo perdeu o genoma antes de chocar");
            hatching.setDragonAge(IafConfig.dragonEggTime + 1);
            hatching.updateEggCondition();
            List<EntityFireDragon> dragons = level.getEntitiesOfClass(EntityFireDragon.class, new AABB(p1, p1).inflate(3));
            h.assertTrue(!dragons.isEmpty(), "o ovo não chocou");
            DragonGenome got = DragonGenetics.get(dragons.get(0)).orElse(null);
            h.assertTrue(got != null && got.seed == 99887766L && got.expressed, "o filhote não herdou o genoma do ovo: "
                    + dragons.size() + " dragões, genoma=" + got + " seed=" + (got == null ? 0 : got.seed)
                    + " ovo=" + DragonGenetics.get(hatching).map(g -> g.seed).orElse(-1L));

            broken.hurt(level.damageSources().generic(), 1.0F);
            List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(p2, p2).inflate(2));
            h.assertTrue(!items.isEmpty(), "o ovo quebrado não dropou item");
            DragonGenome onStack = GeneticsHooks.readStack(items.get(0).getItem());
            h.assertTrue(onStack != null && onStack.seed == 99887766L, "o item do ovo perdeu o genoma");
            h.succeed();
        });
    }

    /** Ovo de gelo congelado (block entity do Ice and Fire): o genoma sobrevive e passa ao filhote. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void eggInIceKeepsGenome(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(8, 2, 8));
        level.setBlockAndUpdate(pos, IafBlockRegistry.EGG_IN_ICE.get().defaultBlockState());
        TileEntityEggInIce tile = (TileEntityEggInIce) level.getBlockEntity(pos);
        h.assertTrue(tile != null, "sem block entity de ovo no gelo");
        DragonGenome genome = WildGenomes.create("ice", 1, RandomSource.create(3));
        genome.seed = 424242L;
        genome.expressed = true;
        ((GenomeCarrier) tile).poisondragons$setGenome(genome);
        tile.type = EnumDragonEgg.WHITE;
        tile.age = IafConfig.dragonEggTime;
        BlockState state = level.getBlockState(pos);
        TileEntityEggInIce.tickEgg(level, pos, state, tile);
        h.runAfterDelay(2, () -> {
            List<EntityIceDragon> dragons = level.getEntitiesOfClass(EntityIceDragon.class, new AABB(pos).inflate(3));
            h.assertTrue(!dragons.isEmpty(), "o ovo no gelo não chocou");
            DragonGenome got = DragonGenetics.get(dragons.get(0)).orElse(null);
            h.assertTrue(got != null && got.seed == 424242L && "ice".equals(got.dragonType), "o dragão de gelo não herdou o genoma");
            h.succeed();
        });
    }

    /** Dragão nativo selvagem ganha um genoma não expresso (textura original) no primeiro tick. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void wildNativeGetsHiddenGenome(GameTestHelper h) {
        EntityDragonBase d = fireDragon(h, true, 8);
        h.succeedWhen(() -> {
            DragonGenome g = DragonGenetics.get(d).orElse(null);
            h.assertTrue(g != null, "sem genoma ainda");
            h.assertTrue(!g.expressed && "fire".equals(g.dragonType) && g.generation == 0, "genoma selvagem nativo inválido: " + g);
        });
    }
}
