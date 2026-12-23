package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityWindDragon;
import com.glitchcat.poisondragons.entity.WindBreathEffects;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.DragonRank;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.transcend.Transcendence;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Categorias genéticas (Alfa, Tau, Gama, Ômega), Asas de Titã e o vórtice do dragão dos ventos. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class RankGameTests {
    private static DragonGenome genome(DragonRank a, DragonRank b, boolean titan) {
        DragonGenome g = WildGenomes.create("fire", 0, RandomSource.create(5));
        g.rank[0] = a;
        g.rank[1] = b;
        g.titanWings[0] = g.titanWings[1] = titan;
        g.expressed = true;
        g.invalidate();
        return g;
    }

    private static EntityDragonBase dragon(GameTestHelper h, double x, DragonGenome g) {
        EntityDragonBase d = IafEntityRegistry.FIRE_DRAGON.get().create(h.getLevel());
        d.setVariant(0);
        d.growDragon(30);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, 8.5));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        DragonGenetics.set(d, g);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    /** Os números pedidos: tamanho, atributos e chance de transcender de cada categoria. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void ranksHaveTheirSizeStatsAndOdds(GameTestHelper h) {
        DragonRank[] ranks = DragonRank.values();
        double[] size = {1, 1.05, 1.10, 1.105, 1.155}, stats = {0, 0.055, 0.105, 0.15, 0.155};
        int[] odds = {409600, 309600, 300300, 200300, 100055};
        EntityDragonBase[] d = new EntityDragonBase[ranks.length];
        for (int i = 0; i < ranks.length; i++) {
            d[i] = dragon(h, 2.5 + i * 2.7, genome(ranks[i], ranks[i], false));
        }
        h.runAfterDelay(45, () -> {
            double life = d[0].getAttributeValue(Attributes.MAX_HEALTH), bite = d[0].getAttributeValue(Attributes.ATTACK_DAMAGE);
            for (int i = 0; i < ranks.length; i++) {
                h.assertTrue(Transcendence.oneIn(d[i]) == odds[i], ranks[i] + ": chance 1 em " + Transcendence.oneIn(d[i]));
                near(h, Transcendence.sizeFactor(d[i]), size[i], ranks[i] + ": tamanho");
                near(h, d[i].getAttributeValue(Attributes.MAX_HEALTH) / life, 1 + stats[i], ranks[i] + ": vida");
                near(h, d[i].getAttributeValue(Attributes.ATTACK_DAMAGE) / bite, 1 + stats[i], ranks[i] + ": ataque");
            }
            h.succeed();
        });
    }

    private static void near(GameTestHelper h, double got, double want, String what) {
        h.assertTrue(Math.abs(got - want) < 0.004, what + " " + got + ", esperado " + want);
    }

    /** Vale o alelo mais baixo; dois pais Ômega dão filhote Ômega; e tudo sobrevive ao salvamento. */
    @GameTest(template = "arena", timeoutTicks = 20)
    public static void rankIsInherited(GameTestHelper h) {
        h.assertTrue(genome(DragonRank.OMEGA, DragonRank.NONE, false).rank() == DragonRank.NONE, "um Ômega só deveria ficar escondido");
        h.assertTrue(genome(DragonRank.GAMMA, DragonRank.ALPHA, false).rank() == DragonRank.ALPHA, "vale o alelo mais baixo");
        DragonGenome omega = genome(DragonRank.OMEGA, DragonRank.OMEGA, true);
        RandomSource r = RandomSource.create(9);
        for (int i = 0; i < 20; i++) {
            DragonGenome child = DragonGenome.cross(omega, omega, r, 0.0);
            h.assertTrue(child.rank() == DragonRank.OMEGA && child.hasTitanWings(), "filhote de dois Ômegas com Asas de Titã saiu sem elas");
        }
        int climbed = 0;
        DragonGenome alpha = genome(DragonRank.ALPHA, DragonRank.ALPHA, false);
        for (int i = 0; i < 400; i++) {
            DragonRank born = DragonGenome.cross(alpha, alpha, r, 0.5).rank();
            h.assertTrue(born == DragonRank.ALPHA || born == DragonRank.TAU, "subiu mais de um degrau: " + born);
            climbed += born == DragonRank.TAU ? 1 : 0;
        }
        h.assertTrue(climbed > 0, "nenhum subiu de categoria");
        DragonGenome back = DragonGenome.fromTag(omega.save());
        h.assertTrue(back.rank() == DragonRank.OMEGA && back.hasTitanWings(), "perdeu-se no salvamento");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void titanWingsFlyMuchFaster(GameTestHelper h) {
        DragonGenome plain = genome(DragonRank.NONE, DragonRank.NONE, false), titan = genome(DragonRank.NONE, DragonRank.NONE, true);
        double ratio = titan.morphology().flightSpeedMultiplier() / plain.morphology().flightSpeedMultiplier();
        h.assertTrue(ratio > 1.5, "voo só " + ratio + " vezes mais rápido");
        EntityDragonBase a = dragon(h, 4.5, plain), b = dragon(h, 11.5, titan);
        h.onEachTick(() -> {
            a.setHovering(true);
            b.setHovering(true);
        });
        h.runAfterDelay(25, () -> {
            // montado, o jogo usa o atributo de velocidade; sozinho, o impulso do controle de voo
            double ridden = b.getAttributeValue(Attributes.MOVEMENT_SPEED) / a.getAttributeValue(Attributes.MOVEMENT_SPEED);
            h.assertTrue(ridden > 1.5, "montado, só " + ridden + " vezes mais rápido");
            double alone = thrust(b) / thrust(a);
            h.assertTrue(alone > 1.5, "sozinho, só " + alone + " vezes mais rápido");
            h.succeed();
        });
    }

    /** O impulso de um tique de voo sozinho, reto para a frente. */
    private static double thrust(EntityDragonBase d) {
        try {
            var fly = EntityDragonBase.class.getDeclaredMethod("switchNavigator", int.class);
            fly.setAccessible(true);
            fly.invoke(d, 1);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        d.setYRot(0F);
        d.horizontalCollision = false;
        d.setDeltaMovement(Vec3.ZERO);
        d.flightManager.setFlightTarget(d.position().add(0, 5, 80));
        d.getMoveControl().tick();
        return d.getDeltaMovement().length();
    }

    /** O vórtice carrega bicho e item na direção do sopro, e puxa para o eixo quem está ao lado. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "pd_breath")
    public static void windBreathIsAVortex(GameTestHelper h) {
        EntityWindDragon d = PDEntities.WIND_DRAGON.get().create(h.getLevel());
        d.growDragon(40);
        d.setNoAi(true);
        Vec3 at = h.absoluteVec(new Vec3(8.5, 2, 2.5));
        d.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        Cow cow = h.spawn(EntityType.COW, new BlockPos(9, 2, 10));
        Vec3 hit = h.absoluteVec(new Vec3(8.5, 2.7, 10.5));
        ItemEntity item = new ItemEntity(h.getLevel(), hit.x, hit.y, hit.z, new ItemStack(Items.FEATHER), 0, 0, 0);
        h.getLevel().addFreshEntity(item);
        h.runAfterDelay(5, () -> {
            Vec3 before = cow.getDeltaMovement(), itemBefore = item.getDeltaMovement();
            Vec3 dir = hit.subtract(d.getHeadPosition()).normalize();
            WindBreathEffects.breathImpact(h.getLevel(), hit, d);
            h.assertTrue(cow.getDeltaMovement().subtract(before).dot(dir) > 0.1, "a vaca não foi carregada: " + cow.getDeltaMovement());
            h.assertTrue(item.getDeltaMovement().subtract(itemBefore).dot(dir) > 0.1, "o item não foi carregado");
            h.assertTrue(cow.hasEffect(PDEffects.WINDSWEPT.get()), "faltou o Vendaval");
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void windsweptMakesFallsWorse(GameTestHelper h) {
        Cow a = h.spawn(EntityType.COW, new BlockPos(5, 2, 8)), b = h.spawn(EntityType.COW, new BlockPos(10, 2, 8));
        b.addEffect(new MobEffectInstance(PDEffects.WINDSWEPT.get(), 200, 0));
        h.runAfterDelay(3, () -> {
            a.hurt(h.getLevel().damageSources().fall(), 4F);
            b.hurt(h.getLevel().damageSources().fall(), 4F);
            near(h, a.getMaxHealth() - a.getHealth(), 4, "queda normal");
            near(h, b.getMaxHealth() - b.getHealth(), 6, "queda no vendaval");
            h.succeed();
        });
    }
}
