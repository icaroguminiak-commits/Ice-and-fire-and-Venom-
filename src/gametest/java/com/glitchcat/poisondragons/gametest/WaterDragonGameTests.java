package com.glitchcat.poisondragons.gametest;

import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityWaterDragon;
import com.glitchcat.poisondragons.entity.EntityWaterDragonEgg;
import com.glitchcat.poisondragons.entity.WaterBreathEffects;
import com.glitchcat.poisondragons.entity.WaterVariant;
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

/** Testes do dragão de água: registro, genoma, cruzamento, ovo, sopro, armadura, espada e tesouro. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class WaterDragonGameTests {

    private static EntityWaterDragon dragon(GameTestHelper h, WaterVariant v, boolean male, double x, double z, int age) {
        EntityWaterDragon d = PDEntities.WATER_DRAGON.get().create(h.getLevel());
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
    public static void waterTypeAndWildGenome(GameTestHelper h) {
        EntityWaterDragon d = dragon(h, WaterVariant.byIndex(2), true, 8.5, 8.5, 20);
        h.assertTrue("water".equals(DragonType.getNameFromInt(d.dragonType.getIntFromType())), "tipo errado: " + d.dragonType.getName());
        h.succeedWhen(() -> {
            DragonGenome g = DragonGenetics.get(d).orElse(null);
            h.assertTrue(g != null && g.expressed && "water".equals(g.dragonType), "o genoma selvagem deveria aparecer: " + g);
            float dist = ColorMath.distance(g.phenotype().primary(), WaterVariant.byIndex(2).primary());
            h.assertTrue(dist < 0.12F, "cor do dorso longe da variante: " + ColorMath.hex(g.phenotype().primary()));
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void waterBreedingLaysItsEgg(GameTestHelper h) {
        EntityWaterDragon male = dragon(h, WaterVariant.byIndex(0), true, 3.5, 8.5, 60);
        EntityWaterDragon female = dragon(h, WaterVariant.byIndex(1), false, 12.5, 8.5, 60);
        h.runAfterDelay(2, () -> {
            EntityDragonEgg egg = female.createEgg(male);
            h.assertTrue(egg instanceof EntityWaterDragonEgg, "ovo do tipo errado: " + egg);
            DragonGenome g = DragonGenetics.get(egg).orElse(null);
            h.assertTrue(g != null && g.generation == 1 && "water".equals(g.dragonType), "ovo sem genoma de filhote: " + g);
            h.succeed();
        });
    }

    /** O ovo choca no ninho e fica parado fora dele; o filhote herda genoma e variante. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void waterEggHatchesOnlyOnNest(GameTestHelper h) {
        h.setBlock(new BlockPos(8, 1, 8), ForgeRegistries.BLOCKS.tags().getTag(EntityWaterDragonEgg.NEST).stream().findFirst().orElseThrow());
        h.setBlock(new BlockPos(3, 1, 3), Blocks.OAK_PLANKS);
        DragonGenome genome = WildGenomes.create("water", 2, RandomSource.create(9));
        genome.seed = 9090L;
        EntityWaterDragonEgg nest = egg(h, 8.5, 8.5);
        EntityWaterDragonEgg floor = egg(h, 3.5, 3.5);
        DragonGenetics.set(nest, genome);
        Vec3 p = nest.position();
        h.runAfterDelay(100, () -> {
            List<EntityWaterDragon> born = h.getLevel().getEntitiesOfClass(EntityWaterDragon.class, new AABB(p, p).inflate(2));
            h.assertTrue(!born.isEmpty(), "o ovo no ninho não chocou");
            DragonGenome got = DragonGenetics.get(born.get(0)).orElse(null);
            h.assertTrue(got != null && got.seed == 9090L && born.get(0).getVariant() == 2, "o filhote não herdou o genoma ou a variante");
            h.assertTrue(floor.isAlive(), "o ovo fora do ninho não deveria chocar");
            h.succeed();
        });
    }

    private static EntityWaterDragonEgg egg(GameTestHelper h, double x, double z) {
        EntityWaterDragonEgg egg = PDEntities.WATER_DRAGON_EGG.get().create(h.getLevel());
        egg.setVariant(WaterVariant.byIndex(2));
        egg.setDragonAge(PDConfig.EGG_INCUBATION_TICKS.get() - 60);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        egg.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(egg);
        return egg;
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void waterBreathAndChargeHurt(GameTestHelper h) {
        Cow near = cow(h, 8, 8);
        Cow far = cow(h, 4, 13);
        EntityWaterDragon d = dragon(h, WaterVariant.byIndex(0), true, 4.5, 3.5, 50);
        h.runAfterDelay(3, () -> {
            WaterBreathEffects.breathImpact(h.getLevel(), h.absoluteVec(new Vec3(8.5, 2.5, 8.5)), d);
            h.assertTrue(near.getHealth() < near.getMaxHealth() && near.hasEffect(PDEffects.SOAKED.get()), "o sopro não feriu ou não deu o efeito");
            WaterBreathEffects.charge(h.getLevel(), h.absoluteVec(new Vec3(4.5, 2.7, 6.5)), new Vec3(0, 0, 1), d);
            h.assertTrue(far.getHealth() < far.getMaxHealth() || far.isDeadOrDying(), "a carga não acertou");
            h.assertTrue(!d.canBeAffected(new MobEffectInstance(PDEffects.SOAKED.get(), 100))
                    && d.isInvulnerableTo(WaterBreathEffects.damage(h.getLevel(), d)), "o dragão deveria ser imune ao próprio elemento");
            h.succeed();
        });
    }

    /** Conjunto completo (aqui misturando variantes): imune ao efeito e no máximo metade do dano. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void waterFullArmorProtects(GameTestHelper h) {
        Cow plain = cow(h, 4, 8);
        Cow armored = cow(h, 12, 8);
        armored.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(WaterVariant.byIndex(0)).get()));
        armored.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(WaterVariant.byIndex(1)).get()));
        armored.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(WaterVariant.byIndex(2)).get()));
        armored.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(WaterVariant.byIndex(3)).get()));
        h.runAfterDelay(2, () -> {
            for (Cow c : new Cow[]{plain, armored}) {
                c.addEffect(new MobEffectInstance(PDEffects.SOAKED.get(), 200));
                c.hurt(PDDamageTypes.source(h.getLevel(), PDDamageTypes.DRAGON_WATER), 6.0F);
            }
            h.assertTrue(plain.hasEffect(PDEffects.SOAKED.get()) && !armored.hasEffect(PDEffects.SOAKED.get()), "imunidade ao efeito errada");
            float lostPlain = plain.getMaxHealth() - plain.getHealth();
            float lostArmored = armored.getMaxHealth() - armored.getHealth();
            h.assertTrue(lostPlain > 0 && lostArmored <= lostPlain * 0.5F + 0.01F, "dano com o conjunto: " + lostArmored + " x " + lostPlain);
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void waterSwordHits(GameTestHelper h) {
        Cow target = cow(h, 8, 8);
        Cow attacker = cow(h, 8, 6);
        ItemStack sword = new ItemStack(PDItems.DRAGONBONE_SWORD_WATER.get());
        h.runAfterDelay(2, () -> {
            sword.getItem().hurtEnemy(sword, target, attacker);
            h.assertTrue(target.getHealth() <= target.getMaxHealth() - 2.9F && target.hasEffect(PDEffects.SOAKED.get()), "espada sem dano extra ou efeito");
            h.succeed();
        });
    }

    /** Morto, dá as partes dele, e o crânio colocado devolve o item certo. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void waterLootIsItsOwn(GameTestHelper h) {
        EntityWaterDragon d = dragon(h, WaterVariant.byIndex(3), true, 8.5, 8.5, 80);
        h.runAfterDelay(2, () -> {
            h.assertTrue(d.getVariantScale(d.getVariant()) == PDItems.SCALES.get(WaterVariant.byIndex(3)).get(), "escamas erradas");
            h.assertTrue(d.getBloodItem() == PDItems.WATER_DRAGON_BLOOD.get(), "sangue errado");
            h.assertTrue(PDEntities.WATER_DRAGON_SKULL.get().create(h.getLevel()).getDragonSkullItem() == d.getSkull().getItem(), "crânio errado");
            for (String table : new String[]{"entities/water_dragon_female", "entities/water_dragon_male", "entities/water_dragon_skeleton",
                    "chests/water_dragon_female_cave", "chests/water_dragon_male_cave"}) {
                h.assertTrue(h.getLevel().getServer().getLootData().getLootTable(PoisonDragons.id(table)) != LootTable.EMPTY, "sem loot table: " + table);
            }
            h.succeed();
        });
    }
}
