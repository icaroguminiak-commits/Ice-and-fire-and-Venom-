package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.bench.EggSurgery;
import com.glitchcat.poisondragons.bench.GeneBenchMenu;
import com.glitchcat.poisondragons.forge.TileEntityElementForge;
import com.glitchcat.poisondragons.entity.EntityElementalDragon;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.GeneSampling;
import com.glitchcat.poisondragons.genetics.GeneTable;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import com.glitchcat.poisondragons.item.ItemGeneSyringe;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.transcend.AscendedBreath;
import com.glitchcat.poisondragons.transcend.AscendedBreath;
import com.glitchcat.poisondragons.transcend.AscendedLook;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.AscensionState;
import com.glitchcat.poisondragons.transcend.EntityVoidShade;
import com.glitchcat.poisondragons.transcend.EntityAscendedShot;
import com.glitchcat.poisondragons.transcend.Fear;
import com.glitchcat.poisondragons.transcend.Transcendence;
import com.glitchcat.poisondragons.transcend.TranscendenceEvents;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Testes da transcendência (sorteio, estágios 6 e 7, medo, os dez sopros), da bancada genética e das pilhas dos ninhos. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class TranscendenceGameTests {
    /** O medo alcança 48 blocos: os testes dele rodam sem os outros em volta. */
    private static final String ALONE = "transcendencia_medo";

    /** Os sopros são grandes e acertariam os ovos e os bichos dos testes vizinhos. */
    private static final String BREATHS = "transcendencia_sopros";

    /** De noite, quando os dragões selvagens dormem: o medo tem de acordar quem está dormindo. */
    @BeforeBatch(batch = ALONE)
    public static void clearBeforeFear(ServerLevel level) {
        BondGameTests.clearMobs(level);
        level.setDayTime(18000L);
    }

    @AfterBatch(batch = ALONE)
    public static void dayAfterFear(ServerLevel level) {
        level.setDayTime(6000L);
    }

    @BeforeBatch(batch = BREATHS)
    public static void clearBeforeBreaths(ServerLevel level) {
        BondGameTests.clearMobs(level);
    }

    private static EntityType<?> type(Ascension form) {
        return switch (form) {
            case MAGMA -> IafEntityRegistry.FIRE_DRAGON.get();
            case PERMAFROST -> IafEntityRegistry.ICE_DRAGON.get();
            case STORM -> IafEntityRegistry.LIGHTNING_DRAGON.get();
            case DECAY -> PDEntities.POISON_DRAGON.get();
            case ETHER -> PDEntities.SCULK_DRAGON.get();
            case ABYSSAL -> PDEntities.WATER_DRAGON.get();
            case PHYREXIAN -> PDEntities.BACTERIA_DRAGON.get();
            case HOLLOW -> PDEntities.GHOST_DRAGON.get();
            case TORNADO -> PDEntities.WIND_DRAGON.get();
            case VOID -> PDEntities.END_DRAGON.get();
        };
    }

    private static EntityDragonBase dragon(GameTestHelper h, Ascension form, double x, double z, int age) {
        EntityDragonBase d = (EntityDragonBase) type(form).create(h.getLevel());
        d.setVariant(0);
        d.setGender(true);
        d.growDragon(age);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    /** Um dragão pequeno já transcendido: a forma não depende do tamanho, e assim cabe na arena. */
    private static EntityDragonBase ascended(GameTestHelper h, Ascension form, double x, double z, int age) {
        EntityDragonBase d = dragon(h, form, x, z, age);
        Transcendence.transcend(d);
        return d;
    }

    private static Cow cow(GameTestHelper h, int x, int z) {
        Cow cow = h.spawn(EntityType.COW, new BlockPos(x, 2, z));
        cow.setNoAi(true);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0D);
        cow.setHealth(400.0F);
        return cow;
    }

    private static ServerPlayer player(GameTestHelper h, double x, double z) {
        ServerPlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "pd-teste"));
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(x, 2, z));
        p.moveTo(at.x, at.y, at.z, 0F, 0F);
        return p;
    }

    private static MobEffect effect(Ascension form) {
        return switch (form) {
            case MAGMA -> PDEffects.MOLTEN.get();
            case PERMAFROST -> net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN;
            case STORM -> net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN;
            case DECAY -> PDEffects.DECAY.get();
            case ETHER -> PDEffects.ETHER_CORRUPTION.get();
            case ABYSSAL -> PDEffects.ABYSSAL_PRESSURE.get();
            case PHYREXIAN -> PDEffects.PHYRESIS.get();
            case HOLLOW -> PDEffects.HAUNTING.get();
            case TORNADO -> PDEffects.WINDSWEPT.get();
            case VOID -> PDEffects.HOLLOWED.get();
        };
    }

    // ------------------------------------------------------------------------------------------------ a tentativa

    /** Só o dono, só no estágio 5 e só com 700 dias; o sorteio usa a chance da configuração, que é de 1 em 409.600. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void transcendNeedsOwnerStageAndAge(GameTestHelper h) {
        h.assertTrue(PDConfig.TRANSCEND_CHANCE.getDefault() == 409600 && PDConfig.TRANSCEND_DAYS.getDefault() == 700
                && PDConfig.STAGE_SEVEN_DAYS.getDefault() == 1000, "números padrão diferentes dos pedidos");
        EntityDragonBase d = dragon(h, Ascension.PHYREXIAN, 8.5, 8.5, 699);
        ServerPlayer owner = player(h, 8.5, 3.5), stranger = player(h, 9.5, 3.5);
        h.assertTrue(!Transcendence.canAttempt(owner, d), "dragão selvagem não obedece");
        d.tame(owner);
        h.assertTrue(d.getDragonStage() == 5 && !Transcendence.isReady(d), "com 699 dias ainda não pode");
        d.setAgeInDays(700);
        h.assertTrue(Transcendence.canAttempt(owner, d) && !Transcendence.canAttempt(stranger, d), "com 700 dias, só o dono pode");
        h.assertTrue(Transcendence.attempt(stranger, d) == Transcendence.Result.NOT_ALLOWED, "o servidor aceitou o pedido de um estranho");
        // a chance vai por parâmetro: mudar a configuração aqui a deixaria gravada no disco
        h.assertTrue(Transcendence.attempt(owner, d, 0.0D) == Transcendence.Result.FAILED && Transcendence.tries(d) == 1,
                "a tentativa deveria falhar e contar");
        h.assertTrue(Transcendence.attempt(owner, d, 1.0D) == Transcendence.Result.RESTING, "duas tentativas no mesmo instante");
        h.runAfterDelay(PDConfig.TRANSCEND_COOLDOWN.get() + 2, () -> {
            h.assertTrue(Transcendence.attempt(owner, d, 1.0D) == Transcendence.Result.SUCCESS, "com chance de 1 em 1 deveria dar certo");
            h.assertTrue(Transcendence.tries(d) == 0, "as falhas antigas deveriam ser esquecidas");
            h.assertTrue(Transcendence.form(d) == Ascension.PHYREXIAN && Transcendence.stage(d) == 6, "não virou Phyrexian de estágio 6");
            h.assertTrue(!Transcendence.canAttempt(owner, d), "não se transcende duas vezes");
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void transcendRollFollowsTheChance(GameTestHelper h) {
        RandomSource r = RandomSource.create(4096);
        int wins = 0;
        for (int i = 0; i < 40000; i++) {
            wins += Transcendence.roll(r, 1.0D / 100) ? 1 : 0;
        }
        h.assertTrue(wins > 330 && wins < 470, "1 em 100 deu " + wins + " em 40000");
        int rare = 0;
        for (int i = 0; i < 4096000; i++) {
            rare += Transcendence.roll(r, 1.0D / 409600) ? 1 : 0;
        }
        h.assertTrue(rare >= 1 && rare <= 25, "1 em 409.600 deu " + rare + " em 4.096.000 (o esperado é 10)");
        h.succeed();
    }

    /** A cada 10 falhas, a chance daquele dragão cresce 10,5% sobre a que já tinha, até virar certeza; o save guarda a conta. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void transcendChanceGrowsEveryTenFailures(GameTestHelper h) {
        h.assertTrue(PDConfig.TRANSCEND_GROWTH_PERCENT.getDefault() == 10.5D && PDConfig.TRANSCEND_GROWTH_EVERY.getDefault() == 10,
                "crescimento padrão diferente do pedido");
        double base = 1.0D / 409600;
        double[][] want = {{0, 1}, {9, 1}, {10, 1.105}, {19, 1.105}, {20, 1.105 * 1.105}, {100, Math.pow(1.105, 10)}};
        for (double[] w : want) {
            double got = Transcendence.chanceAfter(409600, (int) w[0], 10, 10.5D);
            h.assertTrue(Math.abs(got / base - w[1]) < 1.0E-9, (int) w[0] + " falhas: " + got / base + " vezes a chance inicial");
        }
        h.assertTrue(Transcendence.chanceAfter(409600, 1290, 10, 10.5D) < 1.0D && Transcendence.chanceAfter(409600, 1300, 10, 10.5D) == 1.0D
                && Transcendence.chanceAfter(409600, Integer.MAX_VALUE, 10, 10.5D) == 1.0D, "deveria virar certeza na falha 1.300");
        h.assertTrue(Transcendence.chanceAfter(409600, 5000, 10, 0.0D) == base, "com 0% a chance não deveria mudar");

        EntityDragonBase d = dragon(h, Ascension.MAGMA, 8.5, 8.5, 700);
        ServerPlayer owner = player(h, 8.5, 3.5);
        d.tame(owner);
        double before = Transcendence.chance(d);
        for (int i = 1; i <= 10; i++) {
            h.assertTrue(Math.abs(Transcendence.chance(d) - before) < 1.0E-15, "a chance mudou antes da décima falha");
            AscensionState.of(d).rest();
            h.assertTrue(Transcendence.attempt(owner, d, 0.0D) == Transcendence.Result.FAILED && Transcendence.tries(d) == i, "falha " + i + " não contou");
        }
        h.assertTrue(Math.abs(Transcendence.chance(d) / before - 1.105D) < 1.0E-9, "depois de 10 falhas: " + Transcendence.chance(d) / before);
        CompoundTag tag = new CompoundTag();
        d.save(tag);
        h.assertTrue(tag.getCompound("ForgeData").getInt("PoisonDragonsTranscendTries") == 10, "as falhas não foram para o save");
        h.succeed();
    }

    /** Cada espécie tem a sua forma, com nome próprio; a forma fica no save e não passa para o ovo. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void everySpeciesHasItsForm(GameTestHelper h) {
        int i = 0;
        for (Ascension form : Ascension.values()) {
            EntityDragonBase d = ascended(h, form, 2.5 + (i % 4) * 4, 4.5 + (i / 4) * 7, 20);
            i++;
            DragonGenome g = DragonGenetics.get(d).orElseThrow();
            h.assertTrue(Transcendence.form(d) == form && g.phenotype().form() == form && g.expressed, form + ": forma errada: " + Transcendence.form(d));
            h.assertTrue(d.getName().getString().equals(form.displayName().getString()), form + ": nome errado: " + d.getName().getString());
            DragonGenome loaded = DragonGenome.fromTag(g.save());
            h.assertTrue(loaded.ascension() == form && loaded.phenotype().textureKey() == g.phenotype().textureKey(), form + ": a forma não ficou no save");
            DragonGenome child = DragonGenome.cross(g, g, RandomSource.create(5), 0.0D);
            h.assertTrue(child.ascension() == null && child.phenotype().form() == null, form + ": a transcendência passou para o filhote");
            Transcendence.revert(d);
            h.assertTrue(Transcendence.form(d) == null, form + ": não voltou à forma comum");
        }
        h.succeed();
    }

    /** Quatro colorações por forma, vindas da variante de antes, guardadas no save e nas quarenta peles diferentes. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void formsKeepTheColorVariant(GameTestHelper h) {
        java.util.Set<Integer> atlases = new java.util.HashSet<>(), colors = new java.util.HashSet<>();
        java.util.Set<Long> skins = new java.util.HashSet<>();
        for (Ascension form : Ascension.values()) {
            for (int v = 0; v < AscendedLook.VARIANTS; v++) {
                EntityDragonBase d = dragon(h, form, 8.5, 8.5, 20);
                d.setVariant(v);
                DragonGenome g = com.glitchcat.poisondragons.genetics.WildGenomes.create(form.type, v, RandomSource.create(31 + v));
                g.seed = 9L;
                DragonGenetics.set(d, g);
                Transcendence.transcend(d);
                g = DragonGenetics.get(d).orElseThrow();
                h.assertTrue(g.ascendedVariant == v && g.phenotype().formVariant() == v, form + " " + v + ": a coloração virou " + g.ascendedVariant);
                AscendedLook look = AscendedLook.of(d);
                h.assertTrue(look == AscendedLook.of(form, v) && look == AscendedLook.byIndex(look.index()), form + " " + v + ": coloração errada");
                h.assertTrue(atlases.add(g.phenotype().atlas()) && skins.add(g.phenotype().textureKey()) && colors.add(look.color), form + " " + v + ": igual a outra");
                DragonGenome loaded = DragonGenome.fromTag(g.save());
                h.assertTrue(loaded.ascendedVariant == v && loaded.phenotype().textureKey() == g.phenotype().textureKey(), form + " " + v + ": não ficou no save");
                // quem transcendeu antes de elas existirem não tem a marca: vale a cor que ele tem
                g.ascendedVariant = -1;
                g.invalidate();
                h.assertTrue(DragonGenome.fromTag(g.save()).phenotype().formVariant() == g.nearestVariant(), form + " " + v + ": o antigo ficou sem coloração");
                float tint = look.tint(1.5F);
                h.assertTrue((int) ((tint - 5F) / 3F) == look.index(), form + " " + v + ": tinta das partículas fora do lugar");
                Transcendence.revert(d);
                h.assertTrue(DragonGenetics.get(d).orElseThrow().ascendedVariant == -1 && AscendedLook.of(d) == null, form + ": não voltou à forma comum");
                d.discard();
            }
        }
        h.assertTrue(atlases.size() == 40, "são " + atlases.size() + " folhas, e não 40");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void eggOfTranscendedDragonIsCommon(GameTestHelper h) {
        EntityDragonBase male = ascended(h, Ascension.DECAY, 3.5, 8.5, 60), female = ascended(h, Ascension.DECAY, 12.5, 8.5, 60);
        h.runAfterDelay(2, () -> {
            EntityDragonEgg egg = female.createEgg(male);
            DragonGenome g = DragonGenetics.get(egg).orElse(null);
            h.assertTrue(g != null && g.ascendedAt == 0L, "o ovo saiu transcendido: " + g);
            h.succeed();
        });
    }

    /** Estágio 6: um pouco maior. Estágio 7: +75% em cada atributo, sem crescer mais; desfazer tira tudo. */
    @GameTest(template = "arena", timeoutTicks = 300)
    public static void stageSixGrowsAndStageSevenIsStronger(GameTestHelper h) {
        EntityDragonBase d = dragon(h, Ascension.ABYSSAL, 8.5, 8.5, 700);
        double[] was = new double[5];
        h.startSequence().thenExecuteAfter(3, () -> {
            was[0] = d.getRenderSize();
            was[1] = d.getMaxHealth();
            Transcendence.transcend(d);
            h.assertTrue(near(d.getRenderSize(), was[0]), "o tamanho deveria mudar aos poucos, sem salto");
        }).thenExecuteAfter(Transcendence.GROWTH_TICKS + 2, () -> {
            double size = was[0] * (1F + Transcendence.GROWTH);
            h.assertTrue(Transcendence.stage(d) == 6 && near(d.getRenderSize(), size), "estágio 6 deveria ser só um pouco maior: " + was[0] + " -> " + d.getRenderSize());
            h.assertTrue(near(d.getMaxHealth(), was[1]), "o estágio 6 não muda os atributos: " + was[1] + " -> " + d.getMaxHealth());
            d.setHealth((float) was[1] / 2F);
            was[2] = d.getAttributeValue(Attributes.ATTACK_DAMAGE); // as mutações dele também contam
            was[3] = d.getAttributeValue(Attributes.MOVEMENT_SPEED);
            was[4] = d.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            d.setAgeInDays(1000);
            TranscendenceEvents.updateStats(d);
            h.assertTrue(Transcendence.isStageSeven(d) && near(d.getRenderSize(), size), "o estágio 7 não cresce mais");
            h.assertTrue(near(d.getMaxHealth(), was[1] * 1.75D) && near(d.getAttributeValue(Attributes.ATTACK_DAMAGE), was[2] * 1.75D)
                            && near(d.getAttributeValue(Attributes.MOVEMENT_SPEED), was[3] * 1.75D)
                            && d.getAttributeValue(Attributes.ARMOR_TOUGHNESS) >= was[4] * 1.75D - 0.01D,
                    "faltou bônus: vida " + was[1] + " -> " + d.getMaxHealth() + ", ataque " + was[2] + " -> " + d.getAttributeValue(Attributes.ATTACK_DAMAGE));
            h.assertTrue(near(d.getHealth(), d.getMaxHealth() / 2F), "a fração da vida deveria continuar a mesma");
            Transcendence.revert(d);
            TranscendenceEvents.updateStats(d);
            h.assertTrue(near(d.getMaxHealth(), was[1]) && near(d.getRenderSize(), was[0]), "desfazer deveria tirar o bônus e o tamanho");
        }).thenSucceed();
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) <= Math.max(0.02D, Math.abs(b) * 0.01D);
    }

    /** O sopro do estágio 7 também fere 75% a mais. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void stageSevenBreathHurtsMore(GameTestHelper h) {
        Cow a = cow(h, 5, 12), b = cow(h, 11, 12);
        EntityDragonBase six = ascended(h, Ascension.MAGMA, 5.5, 3.5, 700), seven = ascended(h, Ascension.MAGMA, 11.5, 3.5, 1000);
        h.runAfterDelay(2, () -> {
            float before = a.getHealth();
            a.hurt(AscendedBreath.source(Ascension.MAGMA, six), 40F);
            b.hurt(AscendedBreath.source(Ascension.MAGMA, seven), 40F);
            float low = before - a.getHealth(), high = before - b.getHealth();
            h.assertTrue(low > 0F && near(high / low, 1.75D), "dano do estágio 6 e do 7: " + low + " e " + high);
            h.succeed();
        });
    }

    // ------------------------------------------------------------------------------------------------ medo

    /** Um dragão de estágio 7 afugenta os de estágio 5 para baixo, menos os do mesmo dono e os transcendidos. */
    @GameTest(template = "arena", timeoutTicks = 200, batch = ALONE)
    public static void lesserDragonsFearStageSeven(GameTestHelper h) {
        ServerPlayer owner = player(h, 8.5, 1.5);
        EntityDragonBase terror = ascended(h, Ascension.HOLLOW, 8.5, 8.5, 1000);
        terror.tame(owner);
        EntityDragonBase wild = dragon(h, Ascension.DECAY, 12.5, 8.5, 6);
        wild.setNoAi(false);
        EntityDragonBase friend = dragon(h, Ascension.ETHER, 3.5, 8.5, 6);
        friend.tame(owner);
        EntityDragonBase peer = ascended(h, Ascension.STORM, 8.5, 13.5, 6);
        double start = wild.distanceTo(terror);
        Cow prey = cow(h, 13, 3);
        double[] farthest = {start};
        h.onEachTick(() -> farthest[0] = Math.max(farthest[0], wild.distanceTo(terror)));
        h.runAfterDelay(45, () -> {
            h.assertTrue(Fear.isAfraid(wild), "o selvagem deveria estar com medo");
            h.assertTrue(!Fear.isAfraid(friend), "o do mesmo dono não tem medo");
            h.assertTrue(!Fear.isAfraid(peer), "o que também transcendeu não tem medo");
            wild.setTarget(prey);
            h.assertTrue(wild.getTarget() == null, "com medo, não deveria atacar");
        });
        h.runAfterDelay(110, () -> {
            // a arena é pequena e o ponto de fuga é sorteado: ele pode dar a volta, então vale o mais longe a que chegou
            h.assertTrue(farthest[0] > start + 1.0D, "não fugiu: " + start + " -> " + farthest[0]);
            Transcendence.revert(terror);
        });
        h.runAfterDelay(195, () -> {
            h.assertTrue(!Fear.isAfraid(wild), "sem o dragão de estágio 7, o medo passa");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------------------------------------ sopros

    /** O jato de cada forma fere e deixa o efeito dela; passa pelo caminho de verdade (o dos dragões do jogo inclusive). */
    @GameTest(template = "arena", timeoutTicks = 100, batch = BREATHS)
    public static void nativeFormsBreatheTheirOwnBreath(GameTestHelper h) {
        breathe(h, Ascension.MAGMA, Ascension.PERMAFROST, Ascension.STORM);
    }

    @GameTest(template = "arena", timeoutTicks = 100, batch = BREATHS)
    public static void modFormsBreatheTheirOwnBreath(GameTestHelper h) {
        breathe(h, Ascension.DECAY, Ascension.ETHER, Ascension.ABYSSAL);
    }

    @GameTest(template = "arena", timeoutTicks = 100, batch = BREATHS)
    public static void lastFormsBreatheTheirOwnBreath(GameTestHelper h) {
        breathe(h, Ascension.PHYREXIAN, Ascension.HOLLOW, Ascension.TORNADO);
    }

    @GameTest(template = "arena", timeoutTicks = 100, batch = BREATHS)
    public static void voidBreathHollows(GameTestHelper h) {
        breathe(h, Ascension.VOID);
    }

    private static void breathe(GameTestHelper h, Ascension... forms) {
        Cow[] cows = new Cow[forms.length];
        EntityDragonBase[] dragons = new EntityDragonBase[forms.length];
        for (int i = 0; i < forms.length; i++) {
            int x = 2 + i * 5;
            cows[i] = cow(h, x, 12);
            dragons[i] = ascended(h, forms[i], x + 0.5, 4.5, 30);
        }
        h.startSequence().thenExecuteAfter(3, () -> {
        }).thenExecuteFor(12, () -> {
            for (int i = 0; i < forms.length; i++) {
                dragons[i].burnProgress = 40;
                dragons[i].setBreathingFire(true);
                dragons[i].stimulateFire(cows[i].getX(), cows[i].getY() + 0.7D, cows[i].getZ(), 1);
            }
        }).thenExecute(() -> {
            for (int i = 0; i < forms.length; i++) {
                h.assertTrue(cows[i].getHealth() < 400F, forms[i] + ": o jato não feriu");
                afflicted(h, forms[i], cows[i]);
            }
        }).thenSucceed();
    }

    private static void afflicted(GameTestHelper h, Ascension form, LivingEntity target) {
        if (form == Ascension.PERMAFROST) {
            h.assertTrue(target.getTicksFrozen() > 0 || !target.getActiveEffects().isEmpty(), form + ": o alvo não congelou");
        } else {
            h.assertTrue(target.hasEffect(effect(form)), form + ": faltou o efeito, tem " + target.getActiveEffects());
        }
    }

    /** O ataque carregado de cada forma chega ao alvo e o fere. */
    @GameTest(template = "arena", timeoutTicks = 160, batch = BREATHS)
    public static void nativeFormsLaunchTheirCharge(GameTestHelper h) {
        launch(h, 100, Ascension.MAGMA, Ascension.PERMAFROST);
    }

    @GameTest(template = "arena", timeoutTicks = 160, batch = BREATHS)
    public static void stormChargeStaysAndStrikes(GameTestHelper h) {
        launch(h, 120, Ascension.STORM);
    }

    @GameTest(template = "arena", timeoutTicks = 160, batch = BREATHS)
    public static void modFormsLaunchTheirCharge(GameTestHelper h) {
        launch(h, 110, Ascension.DECAY, Ascension.PHYREXIAN);
    }

    @GameTest(template = "arena", timeoutTicks = 160, batch = BREATHS)
    public static void pullingChargesHurt(GameTestHelper h) {
        launch(h, 120, Ascension.ETHER);
    }

    @GameTest(template = "arena", timeoutTicks = 160, batch = BREATHS)
    public static void whirlpoolAndCeroHurt(GameTestHelper h) {
        launch(h, 120, Ascension.ABYSSAL, Ascension.HOLLOW);
    }

    @GameTest(template = "arena", timeoutTicks = 180, batch = BREATHS)
    public static void tornadoChargeHurts(GameTestHelper h) {
        launch(h, 140, Ascension.TORNADO);
    }

    /** A poça segura e fere, e o grito do fim deixa sombras do dragão. */
    @GameTest(template = "arena", timeoutTicks = 180, batch = BREATHS)
    public static void voidChargeHurts(GameTestHelper h) {
        launch(h, 140, Ascension.VOID);
    }

    /** Quem morre esvaziado pelo dragão deixa uma sombra, até o limite; ela não ataca o dono e volta com vida para o dragão. */
    @GameTest(template = "arena", timeoutTicks = 120, batch = BREATHS)
    public static void hollowedDeathLeavesShade(GameTestHelper h) {
        EntityDragonBase d = ascended(h, Ascension.VOID, 8.5, 8.5, 30);
        Cow empty = cow(h, 8, 12), whole = cow(h, 12, 12);
        h.runAfterDelay(3, () -> {
            AscendedBreath.afflict(Ascension.VOID, empty, d, 5, 400);
            h.assertTrue(empty.getEffect(PDEffects.HOLLOWED.get()).getAmplifier() == 4, "deveria estar no nível V");
            whole.hurt(AscendedBreath.source(Ascension.VOID, d), 5000F);
            h.assertTrue(EntityVoidShade.count(d) == 0, "quem não estava esvaziado não deixa sombra");
            empty.hurt(AscendedBreath.source(Ascension.VOID, d), 5000F);
            h.assertTrue(EntityVoidShade.count(d) == 1, "faltou a sombra");
            for (int i = 0; i < 30; i++) {
                EntityVoidShade.rise(d, d.position().add(0, 3, 0), 1F);
            }
            h.assertTrue(EntityVoidShade.count(d) == PDConfig.VOID_SHADES.get(), "passou do limite: " + EntityVoidShade.count(d));
            d.setHealth(d.getMaxHealth() * 0.2F);
        });
        float[] low = new float[1];
        h.runAfterDelay(6, () -> {
            low[0] = d.getHealth();
            d.level().getEntitiesOfClass(EntityVoidShade.class, d.getBoundingBox().inflate(40)).forEach(s -> s.tickCount = EntityVoidShade.LIFE + 1);
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(EntityVoidShade.count(d) == 0, "as sombras deveriam ter voltado");
            h.assertTrue(d.getHealth() >= low[0] + d.getMaxHealth() * 0.05F, "não devolveram vida: " + low[0] + " -> " + d.getHealth());
            h.succeed();
        });
    }

    /** A sombra de um jogador leva o perfil dele e toma o lugar de outra quando o dragão já tem todas; a de bicho não. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void playerShadeIsACopy(GameTestHelper h) {
        EntityDragonBase d = ascended(h, Ascension.VOID, 8.5, 8.5, 30);
        h.runAfterDelay(3, () -> {
            EntityVoidShade beast = EntityVoidShade.riseFrom(d, cow(h, 8, 12));
            h.assertTrue(beast != null && beast.likeness() == null, "a sombra de uma vaca não copia ninguém");
            for (int i = 0; i < 30; i++) {
                EntityVoidShade.rise(d, d.position().add(0, 3, 0), 1F);
            }
            net.minecraft.world.entity.player.Player dead = h.makeMockPlayer();
            dead.setPos(d.position().add(3, 0, 0));
            EntityVoidShade copy = EntityVoidShade.riseFrom(d, dead);
            h.assertTrue(copy != null && copy.likeness() != null, "faltou a sombra do jogador");
            h.assertTrue(copy.likeness().getId().equals(dead.getGameProfile().getId()), "a sombra é de outra pessoa");
            h.assertTrue(Math.abs(copy.getBbHeight() - 1.8F) < 0.05F, "altura errada: " + copy.getBbHeight());
            h.assertTrue(EntityVoidShade.count(d) == PDConfig.VOID_SHADES.get(), "passou do limite: " + EntityVoidShade.count(d));
            h.succeed();
        });
    }

    /** Atacado, o Dragão do Vazio vira sombra: o primeiro golpe passa, e logo depois do descanso curto ele volta a apanhar. */
    @GameTest(template = "arena", timeoutTicks = 80, batch = BREATHS)
    public static void voidDragonDodgesAsShade(GameTestHelper h) {
        EntityDragonBase d = ascended(h, Ascension.VOID, 8.5, 8.5, 30);
        d.setNoAi(false);
        d.setOrderedToSit(true);
        ServerPlayer p = player(h, 8.5, 4.5);
        h.runAfterDelay(5, () -> {
            float full = d.getHealth();
            d.hurt(d.damageSources().playerAttack(p), 10F);
            h.assertTrue(d.getHealth() >= full, "o golpe deveria atravessar a sombra");
        });
        h.runAfterDelay(30, () -> {
            float full = d.getHealth();
            d.hurt(d.damageSources().playerAttack(p), 10F);
            h.assertTrue(d.getHealth() < full, "sem a sombra, o golpe tinha de ferir");
            h.succeed();
        });
    }

    private static void launch(GameTestHelper h, int wait, Ascension... forms) {
        boolean blocks = PDConfig.ASCENDED_BREATH_CHANGES_BLOCKS.get();
        for (int x = 0; x < 16; x++) {
            for (int y = 2; y < 8; y++) {
                h.setBlock(new BlockPos(x, y, 15), Blocks.BEDROCK); // o que atravessa os alvos para aqui
            }
        }
        Cow[] cows = new Cow[forms.length];
        for (int i = 0; i < forms.length; i++) {
            int x = 4 + i * 8;
            cows[i] = cow(h, x, 11);
            cows[i].getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
            EntityDragonBase d = ascended(h, forms[i], x + 0.5, 3.5, 25);
            Ascension form = forms[i];
            Cow target = cows[i];
            h.runAfterDelay(3 + i, () -> {
                Vec3 from = target.position().add(0D, 0.9D, -5D);
                AscendedBreath.charge(form, d, from, new Vec3(0D, -0.03D, 1D));
            });
        }
        h.runAfterDelay(wait, () -> {
            for (int i = 0; i < forms.length; i++) {
                h.assertTrue(cows[i].getHealth() < 400F, forms[i] + ": a carga não feriu");
            }
            h.assertTrue(PDConfig.ASCENDED_BREATH_CHANGES_BLOCKS.get() == blocks, "a configuração mudou no meio");
            AABB arena = new AABB(h.absolutePos(BlockPos.ZERO)).expandTowards(16, 10, 16);
            h.assertTrue(h.getLevel().getEntitiesOfClass(EntityAscendedShot.class, arena).isEmpty(), "sobrou tiro no mundo");
            h.succeed();
        });
    }

    /** Dez marcadores de óleo completam a criatura; a Corrupção Etérea vai até o quinto nível e não passa dele. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = BREATHS)
    public static void oilAndEtherStackUp(GameTestHelper h) {
        Cow a = cow(h, 4, 8), b = cow(h, 11, 8);
        EntityDragonBase d = ascended(h, Ascension.PHYREXIAN, 8.5, 3.5, 20);
        h.runAfterDelay(2, () -> {
            for (int i = 0; i < 9; i++) {
                AscendedBreath.afflict(Ascension.PHYREXIAN, a, d, 1, 200);
            }
            h.assertTrue(a.isAlive() && a.getEffect(PDEffects.PHYRESIS.get()).getAmplifier() == 8, "nove marcadores: " + a.getEffect(PDEffects.PHYRESIS.get()));
            float before = a.getHealth();
            AscendedBreath.afflict(Ascension.PHYREXIAN, a, d, 1, 200);
            h.assertTrue(!a.isAlive() || a.getHealth() < before, "o décimo marcador deveria completar a criatura");
            for (int i = 0; i < 8; i++) {
                AscendedBreath.afflict(Ascension.ETHER, b, d, 1, 200);
            }
            h.assertTrue(b.getEffect(PDEffects.ETHER_CORRUPTION.get()).getAmplifier() == 4, "a corrupção vai de 1 a 5");
            h.succeed();
        });
    }

    /** Um dragão de veneno transcendido continua acendendo a forja de veneno com o sopro. */
    @GameTest(template = "arena", timeoutTicks = 120, batch = BREATHS)
    public static void ascendedBreathStillFeedsTheForge(GameTestHelper h) {
        BlockPos core = new BlockPos(12, 3, 8);
        ForgeBuilder.build(h.getLevel(), h.absolutePos(core), ModDragon.POISON);
        EntityElementalDragon d = (EntityElementalDragon) ascended(h, Ascension.DECAY, 15.5, 8.5, 30);
        h.startSequence().thenExecuteAfter(4, () -> {
            TileEntityElementForge forge = (TileEntityElementForge) h.getLevel().getBlockEntity(h.absolutePos(core));
            h.assertTrue(forge != null && forge.assembled(), "a forja deveria estar montada");
            forge.setItem(0, new ItemStack(Items.IRON_INGOT));
            forge.setItem(1, new ItemStack(PDItems.POISON_DRAGON_BLOOD.get()));
        }).thenExecuteFor(20, () -> {
            Vec3 to = Vec3.atCenterOf(h.absolutePos(core.east()));
            d.burnProgress = 40;
            d.setBreathingFire(true);
            d.stimulateFire(to.x, to.y, to.z, 1);
        }).thenExecute(() -> {
            TileEntityElementForge forge = (TileEntityElementForge) h.getLevel().getBlockEntity(h.absolutePos(core));
            h.assertTrue(forge != null && forge.cookTime > 0, "o sopro transcendido não chegou à forja");
        }).thenSucceed();
    }

    // ------------------------------------------------------------------------------------------------ bancada genética

    private static ItemStack egg() {
        return new ItemStack(PDItems.EGGS.values().iterator().next().get());
    }

    private static ItemStack syringe(GeneTable.Gene<?, ?> gene, DragonGenome carrier) {
        ItemStack stack = new ItemStack(PDItems.GENE_SAMPLE.get());
        stack.getOrCreateTag().put(ItemGeneSyringe.SAMPLE, new GeneSampling.Sample(gene, carrier, "Teste").save());
        return stack;
    }

    /** Dentro do limite o ovo nunca morre; depois dele o risco sobe, e a conta vai e volta com o ovo no mundo. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void eggSurvivesOnlyItsSafeIncisions(GameTestHelper h) {
        RandomSource r = RandomSource.create(77);
        DragonGenome carrier = WildGenomes.create("water", 1, r);
        GeneSampling.Sample sample = new GeneSampling.Sample(GeneTable.GENES.get(0), carrier, "Teste");
        for (int round = 0; round < 40; round++) {
            ItemStack egg = egg();
            int limit = EggSurgery.limit(egg);
            h.assertTrue(limit >= EggSurgery.MIN && limit <= EggSurgery.MAX, "limite fora da faixa: " + limit);
            for (int i = 0; i < limit; i++) {
                h.assertTrue(EggSurgery.risk(egg) == 0F && EggSurgery.inject(egg, sample, r), "o ovo morreu dentro do limite");
            }
            h.assertTrue(EggSurgery.safeLeft(egg) == 0 && EggSurgery.endurance(egg, 0) == 0F && near(EggSurgery.risk(egg), 0.35D), "passado o limite, o risco começa em 35%");
        }
        ItemStack egg = egg();
        int over = 0;
        while (EggSurgery.inject(egg, sample, r) && over < 200) {
            over++;
        }
        h.assertTrue(over < 200, "um ovo não pode aguentar incisões para sempre");

        ItemStack some = egg();
        EggSurgery.inject(some, sample, r);
        EntityDragonEgg placed = (EntityDragonEgg) PDEntities.POISON_DRAGON_EGG.get().create(h.getLevel());
        EggSurgery.toEntity(some, placed);
        ItemStack back = egg();
        EggSurgery.toStack(placed, back);
        h.assertTrue(EggSurgery.done(back) == 1 && EggSurgery.limit(back) == EggSurgery.limit(some), "a conta se perdeu ao colocar e recolher o ovo");
        h.succeed();
    }

    /** O botão da bancada gasta a seringa, muda o gene do ovo e devolve tudo ao fechar. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void benchInjectsTheGene(GameTestHelper h) {
        BlockPos rel = new BlockPos(8, 2, 8);
        h.setBlock(rel, PDBlocks.GENE_BENCH.get());
        ServerPlayer p = player(h, 8.5, 6.5);
        GeneBenchMenu menu = new GeneBenchMenu(1, p.getInventory(), ContainerLevelAccess.create(h.getLevel(), h.absolutePos(rel)));
        h.assertTrue(menu.stillValid(p), "a bancada deveria abrir de perto");
        h.assertTrue(!menu.clickMenuButton(p, GeneBenchMenu.INJECT), "sem ovo nem seringa não há incisão");
        DragonGenome carrier = WildGenomes.create("bacteria", 0, RandomSource.create(3));
        carrier.wings[0] = carrier.wings[1] = 2;
        GeneTable.Gene<?, ?> gene = GeneTable.byId("wings");
        h.assertTrue(gene != null, "não achei o gene das asas");
        menu.slots.get(0).set(egg());
        menu.slots.get(1).set(syringe(gene, carrier));
        h.assertTrue(menu.ready() && menu.clickMenuButton(p, GeneBenchMenu.INJECT), "a incisão deveria acontecer");
        h.assertTrue(menu.result() == GeneBenchMenu.DONE && EggSurgery.done(menu.egg()) == 1, "resultado errado: " + menu.result());
        h.assertTrue(menu.syringe().is(PDItems.GENE_SYRINGE.get()), "a seringa deveria voltar vazia");
        DragonGenome g = GeneticsHooks.readStack(menu.egg());
        h.assertTrue(g != null && (g.wings[0] == 2 || g.wings[1] == 2), "o gene não entrou no ovo");
        menu.removed(p);
        h.assertTrue(p.getInventory().contains(new ItemStack(PDItems.GENE_SYRINGE.get())), "ao fechar, os itens deveriam voltar ao jogador");
        h.succeed();
    }

    /** Fora da bancada a seringa não entra no ovo. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void syringeNeedsTheBench(GameTestHelper h) {
        EntityDragonEgg placed = (EntityDragonEgg) PDEntities.WATER_DRAGON_EGG.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(8.5, 2, 8.5));
        placed.moveTo(at.x, at.y, at.z, 0F, 0F);
        h.getLevel().addFreshEntity(placed);
        ServerPlayer p = player(h, 8.5, 6.5);
        ItemStack stack = syringe(GeneTable.byId("wings"), WildGenomes.create("fire", 0, RandomSource.create(3)));
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        h.runAfterDelay(2, () -> {
            long before = DragonGenetics.get(placed).map(g -> g.phenotype().textureKey()).orElse(0L);
            p.interactOn(placed, net.minecraft.world.InteractionHand.MAIN_HAND);
            h.assertTrue(p.getMainHandItem().is(PDItems.GENE_SAMPLE.get()), "a seringa foi gasta fora da bancada");
            h.assertTrue(placed.isAlive() && before == DragonGenetics.get(placed).map(g -> g.phenotype().textureKey()).orElse(0L), "o ovo mudou fora da bancada");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------------------------------------ pilhas dos ninhos

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void nestPilesDropTheirTreasure(GameTestHelper h) {
        pile(h, new BlockPos(4, 2, 8), PDBlocks.COAL_PILE.get(), 5, Items.COAL, 5, 5);
        pile(h, new BlockPos(11, 2, 8), PDBlocks.ECTOPLASM_PILE.get(), 4,
                net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("iceandfire", "ectoplasm")), 2, 2);
        pile(h, new BlockPos(8, 2, 12), PDBlocks.PRISMARINE_PILE.get(), 6, Items.PRISMARINE_SHARD, 6, 6);
        pile(h, new BlockPos(4, 2, 12), PDBlocks.IRON_PILE.get(), 5, Items.IRON_NUGGET, 10, 10);
        h.runAfterDelay(20, h::succeed);
    }

    /** Cada caverna espalha a pilha dela sobre os dois blocos do próprio chão (o Ice and Fire só aceita os dele). */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void nestCavesScatterTheirTreasure(GameTestHelper h) {
        java.util.Map<String, Block> piles = java.util.Map.of(
                "poison_dragon_cave", PDBlocks.EMERALD_PILE.get(), "sculk_dragon_cave", PDBlocks.ECHO_PILE.get(),
                "water_dragon_cave", PDBlocks.PRISMARINE_PILE.get(),
                "bacteria_dragon_cave", PDBlocks.COAL_PILE.get(), "ghost_dragon_cave", PDBlocks.ECTOPLASM_PILE.get(),
                "wind_dragon_cave", PDBlocks.IRON_PILE.get());
        RandomSource random = RandomSource.create(700);
        piles.forEach((id, pile) -> {
            var cave = (com.glitchcat.poisondragons.world.WorldGenNestCave) net.minecraftforge.registries.ForgeRegistries.FEATURES
                    .getValue(new net.minecraft.resources.ResourceLocation("poisondragons", id));
            h.assertTrue(cave != null, "sem a caverna " + id);
            for (var floor : new net.minecraft.world.level.block.state.BlockState[]{cave.PALETTE_BLOCK1, cave.PALETTE_BLOCK2}) {
                int found = 0;
                for (int round = 0; round < 4; round++) {
                    java.util.Set<BlockPos> air = new java.util.HashSet<>();
                    for (BlockPos rel : BlockPos.betweenClosed(2, 2, 2, 13, 2, 13)) {
                        h.setBlock(rel.below(), floor);
                        h.setBlock(rel, net.minecraft.world.level.block.Blocks.AIR);
                        air.add(h.absolutePos(rel).immutable());
                    }
                    cave.scatterTreasure(h.getLevel(), random, air, h.absolutePos(new BlockPos(8, 6, 8)));
                    for (BlockPos pos : air) {
                        found += h.getLevel().getBlockState(pos).is(pile) ? 1 : 0;
                        h.getLevel().setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                // 576 lugares, 60% sorteados e 1 em 8 (fêmea) ou 1 em 4 (macho) com pilha: de 43 a 87
                // sobre pedra comum (ardósia) quem espalha é o próprio Ice and Fire: aqui sortearia duas vezes
                boolean theirs = floor.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD);
                h.assertTrue(theirs ? found == 0 : found >= 15 && found <= 140, id + " sobre " + floor.getBlock() + " deu " + found + " pilhas");
            }
        });
        h.succeed();
    }

    private static void pile(GameTestHelper h, BlockPos rel, Block pile, int layers, Item drop, int min, int max) {
        h.setBlock(rel, pile.defaultBlockState().setValue(BlockGoldPile.LAYERS, layers));
        h.runAfterDelay(1, () -> h.getLevel().destroyBlock(h.absolutePos(rel), true));
        h.runAfterDelay(4, () -> {
            int n = 0;
            for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(2))) {
                n += e.getItem().is(drop) ? e.getItem().getCount() : 0;
            }
            h.assertTrue(n >= min && n <= max, pile + " com " + layers + " camadas deu " + n + " de " + drop);
        });
    }
}
