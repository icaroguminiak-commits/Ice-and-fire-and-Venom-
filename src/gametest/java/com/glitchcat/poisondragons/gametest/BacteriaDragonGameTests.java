package com.glitchcat.poisondragons.gametest;

import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityBacteriaDragon;
import com.glitchcat.poisondragons.entity.EntityBacteriaDragonEgg;
import com.glitchcat.poisondragons.entity.BacteriaBreathEffects;
import com.glitchcat.poisondragons.entity.BacteriaVariant;
import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import com.github.alexthe666.iceandfire.entity.DragonType;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Testes do dragão de bactéria: registro, genoma, cruzamento, ovo, sopro, armadura, espada e tesouro. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class BacteriaDragonGameTests {

    private static EntityBacteriaDragon dragon(GameTestHelper h, BacteriaVariant v, boolean male, double x, double z, int age) {
        EntityBacteriaDragon d = PDEntities.BACTERIA_DRAGON.get().create(h.getLevel());
        d.setVariant(v.ordinal());
        d.setGender(male);
        d.growDragon(age);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    private static Cow cow(GameTestHelper h, int x, int z) {
        Cow cow = h.spawn(EntityType.COW, new BlockPos(x, 2, z));
        cow.setNoAi(true);
        return cow;
    }

    /** Sem o mixin e a tabela, o Ice and Fire trata o dragão como de fogo. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void bacteriaTypeAndWildGenome(GameTestHelper h) {
        EntityBacteriaDragon d = dragon(h, BacteriaVariant.byIndex(2), true, 8.5, 8.5, 20);
        h.assertTrue("bacteria".equals(DragonType.getNameFromInt(d.dragonType.getIntFromType())), "tipo errado: " + d.dragonType.getName());
        h.succeedWhen(() -> {
            DragonGenome g = DragonGenetics.get(d).orElse(null);
            h.assertTrue(g != null && g.expressed && "bacteria".equals(g.dragonType), "o genoma selvagem deveria aparecer: " + g);
            float dist = ColorMath.distance(g.phenotype().primary(), BacteriaVariant.byIndex(2).primary());
            h.assertTrue(dist < 0.12F, "cor do dorso longe da variante: " + ColorMath.hex(g.phenotype().primary()));
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void bacteriaBreedingLaysItsEgg(GameTestHelper h) {
        EntityBacteriaDragon male = dragon(h, BacteriaVariant.byIndex(0), true, 3.5, 8.5, 60);
        EntityBacteriaDragon female = dragon(h, BacteriaVariant.byIndex(1), false, 12.5, 8.5, 60);
        h.runAfterDelay(2, () -> {
            EntityDragonEgg egg = female.createEgg(male);
            h.assertTrue(egg instanceof EntityBacteriaDragonEgg, "ovo do tipo errado: " + egg);
            DragonGenome g = DragonGenetics.get(egg).orElse(null);
            h.assertTrue(g != null && g.generation == 1 && "bacteria".equals(g.dragonType), "ovo sem genoma de filhote: " + g);
            h.succeed();
        });
    }

    /** O ovo choca no ninho e fica parado fora dele; o filhote herda genoma e variante. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void bacteriaEggHatchesOnlyOnNest(GameTestHelper h) {
        h.setBlock(new BlockPos(8, 1, 8), ForgeRegistries.BLOCKS.tags().getTag(EntityBacteriaDragonEgg.NEST).stream().findFirst().orElseThrow());
        h.setBlock(new BlockPos(3, 1, 3), Blocks.OAK_PLANKS);
        DragonGenome genome = WildGenomes.create("bacteria", 2, RandomSource.create(9));
        genome.seed = 9090L;
        EntityBacteriaDragonEgg nest = egg(h, 8.5, 8.5);
        EntityBacteriaDragonEgg floor = egg(h, 3.5, 3.5);
        DragonGenetics.set(nest, genome);
        Vec3 p = nest.position();
        h.runAfterDelay(100, () -> {
            List<EntityBacteriaDragon> born = h.getLevel().getEntitiesOfClass(EntityBacteriaDragon.class, new AABB(p, p).inflate(2));
            h.assertTrue(!born.isEmpty(), "o ovo no ninho não chocou");
            DragonGenome got = DragonGenetics.get(born.get(0)).orElse(null);
            h.assertTrue(got != null && got.seed == 9090L && born.get(0).getVariant() == 2, "o filhote não herdou o genoma ou a variante");
            h.assertTrue(floor.isAlive(), "o ovo fora do ninho não deveria chocar");
            h.succeed();
        });
    }

    private static EntityBacteriaDragonEgg egg(GameTestHelper h, double x, double z) {
        EntityBacteriaDragonEgg egg = PDEntities.BACTERIA_DRAGON_EGG.get().create(h.getLevel());
        egg.setVariant(BacteriaVariant.byIndex(2));
        egg.setDragonAge(PDConfig.EGG_INCUBATION_TICKS.get() - 60);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        egg.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(egg);
        return egg;
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void bacteriaBreathAndChargeHurt(GameTestHelper h) {
        Cow near = cow(h, 8, 8);
        Cow far = cow(h, 4, 13);
        EntityBacteriaDragon d = dragon(h, BacteriaVariant.byIndex(0), true, 4.5, 3.5, 50);
        h.runAfterDelay(3, () -> {
            BacteriaBreathEffects.breathImpact(h.getLevel(), h.absoluteVec(new Vec3(8.5, 2.5, 8.5)), d);
            h.assertTrue(near.getHealth() < near.getMaxHealth() && near.hasEffect(PDEffects.INFECTION.get()), "o sopro não feriu ou não deu o efeito");
            BacteriaBreathEffects.charge(h.getLevel(), h.absoluteVec(new Vec3(4.5, 2.7, 6.5)), new Vec3(0, 0, 1), d);
            h.assertTrue(far.getHealth() < far.getMaxHealth() || far.isDeadOrDying(), "a carga não acertou");
            h.assertTrue(!d.canBeAffected(new MobEffectInstance(PDEffects.INFECTION.get(), 100))
                    && d.isInvulnerableTo(BacteriaBreathEffects.damage(h.getLevel(), d)), "o dragão deveria ser imune ao próprio elemento");
            h.succeed();
        });
    }

    /** Conjunto completo (aqui misturando variantes): imune ao efeito e no máximo metade do dano. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void bacteriaFullArmorProtects(GameTestHelper h) {
        Cow plain = cow(h, 4, 8);
        Cow armored = cow(h, 12, 8);
        armored.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(BacteriaVariant.byIndex(0)).get()));
        armored.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(BacteriaVariant.byIndex(1)).get()));
        armored.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(BacteriaVariant.byIndex(2)).get()));
        armored.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(BacteriaVariant.byIndex(3)).get()));
        h.runAfterDelay(2, () -> {
            for (Cow c : new Cow[]{plain, armored}) {
                c.addEffect(new MobEffectInstance(PDEffects.INFECTION.get(), 200));
                c.hurt(PDDamageTypes.source(h.getLevel(), PDDamageTypes.DRAGON_BACTERIA), 6.0F);
            }
            h.assertTrue(plain.hasEffect(PDEffects.INFECTION.get()) && !armored.hasEffect(PDEffects.INFECTION.get()), "imunidade ao efeito errada");
            float lostPlain = plain.getMaxHealth() - plain.getHealth();
            float lostArmored = armored.getMaxHealth() - armored.getHealth();
            h.assertTrue(lostPlain > 0 && lostArmored <= lostPlain * 0.5F + 0.01F, "dano com o conjunto: " + lostArmored + " x " + lostPlain);
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void bacteriaSwordHits(GameTestHelper h) {
        Cow target = cow(h, 8, 8);
        Cow attacker = cow(h, 8, 6);
        ItemStack sword = new ItemStack(PDItems.DRAGONBONE_SWORD_BACTERIA.get());
        h.runAfterDelay(2, () -> {
            sword.getItem().hurtEnemy(sword, target, attacker);
            h.assertTrue(target.getHealth() <= target.getMaxHealth() - 2.9F && target.hasEffect(PDEffects.INFECTION.get()), "espada sem dano extra ou efeito");
            h.succeed();
        });
    }

    /** Morto, dá as partes dele, e o crânio colocado devolve o item certo. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void bacteriaLootIsItsOwn(GameTestHelper h) {
        EntityBacteriaDragon d = dragon(h, BacteriaVariant.byIndex(3), true, 8.5, 8.5, 80);
        h.runAfterDelay(2, () -> {
            h.assertTrue(d.getVariantScale(d.getVariant()) == PDItems.SCALES.get(BacteriaVariant.byIndex(3)).get(), "escamas erradas");
            h.assertTrue(d.getBloodItem() == PDItems.BACTERIA_DRAGON_BLOOD.get(), "sangue errado");
            h.assertTrue(PDEntities.BACTERIA_DRAGON_SKULL.get().create(h.getLevel()).getDragonSkullItem() == d.getSkull().getItem(), "crânio errado");
            for (String table : new String[]{"entities/bacteria_dragon_female", "entities/bacteria_dragon_male", "entities/bacteria_dragon_skeleton",
                    "chests/bacteria_dragon_female_cave", "chests/bacteria_dragon_male_cave"}) {
                h.assertTrue(h.getLevel().getServer().getLootData().getLootTable(PoisonDragons.id(table)) != LootTable.EMPTY, "sem loot table: " + table);
            }
            h.succeed();
        });
    }

    /** A Infecção fere, corta a cura e passa para quem está perto; o dragão de bactéria não pega. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void infectionSpreadsAndCutsHealing(GameTestHelper h) {
        Cow sick = cow(h, 4, 4);
        Cow near = cow(h, 5, 4);
        Cow far = cow(h, 12, 12);
        sick.addEffect(new MobEffectInstance(PDEffects.INFECTION.get(), 400, 0));
        sick.setHealth(5.0F);
        sick.heal(4.0F);
        h.assertTrue(Math.abs(sick.getHealth() - 7.0F) < 0.01F, "a cura não caiu pela metade: " + sick.getHealth());
        EntityBacteriaDragon d = dragon(h, BacteriaVariant.values()[0], true, 4.5, 6, 20);
        h.assertTrue(!d.canBeAffected(new MobEffectInstance(PDEffects.INFECTION.get(), 100)), "o dragão de bactéria pegou a infecção");
        h.runAfterDelay(90, () -> {
            h.assertTrue(sick.getHealth() < 7.0F, "a infecção não feriu");
            h.assertTrue(near.hasEffect(PDEffects.INFECTION.get()), "a infecção não passou para a vaca do lado");
            h.assertTrue(!far.hasEffect(PDEffects.INFECTION.get()), "a infecção pulou longe demais");
            h.assertTrue(!d.hasEffect(PDEffects.INFECTION.get()), "a infecção passou para o dragão de bactéria");
            h.succeed();
        });
    }

    /** O jato de corrupção: terra vira micélio, flor vira cogumelo, folha apodrece; pedra fica. */
    @GameTest(template = "arena")
    public static void corruptionTurnsSoilToMycelium(GameTestHelper h) {
        RandomSource r = RandomSource.create(3);
        h.assertTrue(BacteriaBreathEffects.corruptTarget(Blocks.GRASS_BLOCK.defaultBlockState(), r).is(Blocks.MYCELIUM), "grama não virou micélio");
        h.assertTrue(BacteriaBreathEffects.corruptTarget(Blocks.DIRT.defaultBlockState(), r).is(Blocks.MYCELIUM), "terra não virou micélio");
        h.assertTrue(BacteriaBreathEffects.corruptTarget(Blocks.OAK_LEAVES.defaultBlockState(), r).isAir(), "folha não apodreceu");
        net.minecraft.world.level.block.state.BlockState flower = BacteriaBreathEffects.corruptTarget(Blocks.POPPY.defaultBlockState(), r);
        h.assertTrue(flower != null && (flower.is(Blocks.RED_MUSHROOM) || flower.is(Blocks.BROWN_MUSHROOM)), "flor não virou cogumelo");
        h.assertTrue(BacteriaBreathEffects.corruptTarget(Blocks.STONE.defaultBlockState(), r) == null, "a corrupção mexeu na pedra");
        h.succeed();
    }

    /** Veneno e bactéria têm as marcas da espécie no fenótipo (veias, fungos, algemas); os outros não. */
    @GameTest(template = "arena")
    public static void speciesMarksInPhenotype(GameTestHelper h) {
        RandomSource r = RandomSource.create(5);
        com.glitchcat.poisondragons.genetics.DragonPhenotype poison = WildGenomes.create(WildGenomes.POISON, 0, r).phenotype();
        com.glitchcat.poisondragons.genetics.DragonPhenotype bacteria = WildGenomes.create(WildGenomes.BACTERIA, 0, r).phenotype();
        com.glitchcat.poisondragons.genetics.DragonPhenotype fire = WildGenomes.create(WildGenomes.FIRE, 0, r).phenotype();
        h.assertTrue(poison.fungal() && poison.veins() && !poison.bacterial() && poison.speciesParts(), "veneno sem fungos ou veias");
        h.assertTrue(bacteria.bacterial() && bacteria.veins() && !bacteria.fungal() && bacteria.speciesParts(), "bactéria sem algemas ou veias");
        h.assertTrue(!fire.veins() && !fire.speciesParts(), "o dragão de fogo ganhou peças de outra espécie");
        h.assertTrue(poison.atlas() != bacteria.atlas() && poison.textureKey() != bacteria.textureKey(), "atlas ou textura repetidos");
        h.succeed();
    }
}
