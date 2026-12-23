package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntitySculkDragon;
import com.glitchcat.poisondragons.entity.EntitySculkDragonEgg;
import com.glitchcat.poisondragons.entity.SculkVariant;
import com.glitchcat.poisondragons.entity.SonicBreathEffects;
import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.Covering;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Testes do dragão de sculk: genoma, cruzamento, ovo, som, armadura, espada e tesouro. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class SculkDragonGameTests {

    private static EntitySculkDragon sculk(GameTestHelper h, SculkVariant v, boolean male, double x, double z, int age) {
        EntitySculkDragon d = PDEntities.SCULK_DRAGON.get().create(h.getLevel());
        d.setVariant(v.ordinal());
        d.setGender(male);
        d.growDragon(age);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    private static void wearSet(LivingEntity entity, SculkVariant v) {
        entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(v).get()));
        entity.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(v).get()));
        entity.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(v).get()));
        entity.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(v).get()));
    }

    /** Selvagem, ele já mostra o genoma: pele de sculk e a cor da variante. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void wildSculkDragonWearsSculk(GameTestHelper h) {
        EntitySculkDragon d = sculk(h, SculkVariant.ECHO, true, 8.5, 8.5, 20);
        h.succeedWhen(() -> {
            DragonGenome g = DragonGenetics.get(d).orElse(null);
            h.assertTrue(g != null && g.expressed && "sculk".equals(g.dragonType), "genoma do dragão de sculk deveria aparecer: " + g);
            h.assertTrue(g.morphology().covering() == Covering.SCULK, "revestimento deveria ser sculk: " + g.morphology().covering());
            float dist = ColorMath.distance(g.phenotype().primary(), SculkVariant.ECHO.primary());
            h.assertTrue(dist < 0.12F, "cor do dorso longe da variante eco: " + ColorMath.hex(g.phenotype().primary()));
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void sculkBreedingLaysSculkEgg(GameTestHelper h) {
        EntitySculkDragon male = sculk(h, SculkVariant.SCULK, true, 3.5, 8.5, 60);
        EntitySculkDragon female = sculk(h, SculkVariant.WARDEN, false, 12.5, 8.5, 60);
        h.runAfterDelay(2, () -> {
            EntityDragonEgg egg = female.createEgg(male);
            h.assertTrue(egg instanceof EntitySculkDragonEgg, "o dragão de sculk deveria botar um ovo de sculk");
            DragonGenome g = DragonGenetics.get(egg).orElse(null);
            h.assertTrue(g != null && g.generation == 1 && "sculk".equals(g.dragonType), "ovo sem genoma de filhote: " + g);
            h.succeed();
        });
    }

    /** O ovo só choca no escuro e sobre sculk; o filhote herda o genoma. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void sculkEggHatchesInTheDark(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // uma toca fechada de ardósia com chão de catalisador
        for (int x = 6; x <= 10; x++) {
            for (int y = 1; y <= 5; y++) {
                for (int z = 6; z <= 10; z++) {
                    boolean shell = x == 6 || x == 10 || y == 1 || y == 5 || z == 6 || z == 10;
                    h.setBlock(new BlockPos(x, y, z), shell ? Blocks.DEEPSLATE : Blocks.AIR);
                }
            }
        }
        h.setBlock(new BlockPos(8, 1, 8), Blocks.SCULK_CATALYST);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.SCULK);
        // a arena dos testes não recebe luz do céu: o ovo no claro precisa de uma lâmpada
        h.setBlock(new BlockPos(3, 2, 2), Blocks.SEA_LANTERN);
        DragonGenome genome = WildGenomes.create("sculk", 2, RandomSource.create(9));
        genome.seed = 9090L;
        EntitySculkDragonEgg dark = egg(h, SculkVariant.ECHO, 8.5, 8.5);
        EntitySculkDragonEgg lit = egg(h, SculkVariant.SCULK, 2.5, 2.5);
        DragonGenetics.set(dark, genome);
        Vec3 p = dark.position();
        h.runAfterDelay(20, () -> {
            // a luz da toca recém-fechada já foi recalculada
            dark.setDragonAge(PDConfig.EGG_INCUBATION_TICKS.get() - 60);
            lit.setDragonAge(PDConfig.EGG_INCUBATION_TICKS.get() - 60);
        });
        h.runAfterDelay(100, () -> {
            List<EntitySculkDragon> dragons = level.getEntitiesOfClass(EntitySculkDragon.class, new AABB(p, p).inflate(2));
            h.assertTrue(!dragons.isEmpty(), "o ovo no escuro não chocou");
            DragonGenome got = DragonGenetics.get(dragons.get(0)).orElse(null);
            h.assertTrue(got != null && got.seed == 9090L, "o filhote não herdou o genoma");
            h.assertTrue(dragons.get(0).getVariant() == SculkVariant.ECHO.ordinal(), "variante do filhote errada");
            h.assertTrue(lit.isAlive(), "o ovo no claro não deveria chocar");
            h.succeed();
        });
    }

    private static EntitySculkDragonEgg egg(GameTestHelper h, SculkVariant v, double x, double z) {
        EntitySculkDragonEgg egg = PDEntities.SCULK_DRAGON_EGG.get().create(h.getLevel());
        egg.setVariant(v);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        egg.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(egg);
        return egg;
    }

    /** O jato sônico fere quem está de armadura, escurece a visão e espalha sculk; o próprio dragão é imune. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void sonicBreathIgnoresArmorAndSpreadsSculk(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int x = 6; x <= 10; x++) {
            for (int z = 6; z <= 10; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        Zombie zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(8, 2, 8));
        zombie.setNoAi(true);
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        EntitySculkDragon dragon = sculk(h, SculkVariant.SCULK, true, 3.5, 3.5, 50);
        h.runAfterDelay(3, () -> {
            float before = zombie.getHealth();
            for (int i = 0; i < 10; i++) {
                SonicBreathEffects.breathImpact(level, h.absoluteVec(new Vec3(8.5, 2.0, 8.5)), dragon);
            }
            float damage = before - zombie.getHealth();
            h.assertTrue(damage >= PDConfig.SONIC_BREATH_DAMAGE.get() * dragon.getDragonStage() - 0.01F,
                    "a armadura não deveria segurar o som: " + damage);
            h.assertTrue(zombie.hasEffect(MobEffects.DARKNESS), "faltou a Escuridão");
            int grown = 0;
            for (int x = 6; x <= 10; x++) {
                for (int z = 6; z <= 10; z++) {
                    if (level.getBlockState(h.absolutePos(new BlockPos(x, 1, z))).is(Blocks.SCULK)) {
                        grown++;
                    }
                }
            }
            h.assertTrue(grown > 0, "o sopro não espalhou sculk");
            h.assertTrue(!dragon.canBeAffected(new MobEffectInstance(MobEffects.DARKNESS, 100)), "o dragão de sculk não deveria pegar Escuridão");
            h.assertTrue(dragon.isInvulnerableTo(level.damageSources().sonicBoom(zombie)), "o dragão de sculk deveria ser imune ao som");
            h.succeed();
        });
    }

    /** A explosão sônica atravessa paredes. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void sonicBoomGoesThroughWalls(GameTestHelper h) {
        EntitySculkDragon dragon = sculk(h, SculkVariant.DEEPSLATE, true, 8.5, 2.5, 50);
        for (int x = 5; x <= 11; x++) {
            for (int y = 2; y <= 5; y++) {
                h.setBlock(new BlockPos(x, y, 8), Blocks.DEEPSLATE);
            }
        }
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(8, 2, 11));
        pig.setNoAi(true);
        h.runAfterDelay(3, () -> {
            float before = pig.getHealth();
            SonicBreathEffects.sonicBoom(h.getLevel(), h.absoluteVec(new Vec3(8.5, 2.6, 4.5)), new Vec3(0, 0, 1), dragon);
            h.assertTrue(pig.getHealth() < before || pig.isDeadOrDying(), "a parede segurou a explosão sônica");
            h.succeed();
        });
    }

    /** Conjunto completo de escamas de sculk: sem Escuridão e metade do dano sônico. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void fullSculkArmorMufflesSound(GameTestHelper h) {
        Zombie plain = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 8));
        Zombie armored = h.spawn(EntityType.ZOMBIE, new BlockPos(12, 2, 8));
        plain.setNoAi(true);
        armored.setNoAi(true);
        wearSet(armored, SculkVariant.WARDEN);
        h.runAfterDelay(2, () -> {
            for (Zombie z : new Zombie[]{plain, armored}) {
                z.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200));
                z.hurt(PDDamageTypes.source(h.getLevel(), PDDamageTypes.DRAGON_SONIC, null, null), 8.0F);
            }
            h.assertTrue(plain.hasEffect(MobEffects.DARKNESS) && !armored.hasEffect(MobEffects.DARKNESS), "imunidade à Escuridão errada");
            float lostPlain = plain.getMaxHealth() - plain.getHealth();
            float lostArmored = armored.getMaxHealth() - armored.getHealth();
            h.assertTrue(Math.abs(lostArmored - lostPlain * 0.5F) < 0.6F, "dano sônico com o conjunto: " + lostArmored + " x " + lostPlain);
            h.succeed();
        });
    }

    /** A espada ecoante soma o pulso sônico ao golpe e escurece a visão. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void echoingSwordPulses(GameTestHelper h) {
        Zombie target = h.spawn(EntityType.ZOMBIE, new BlockPos(8, 2, 8));
        Zombie attacker = h.spawn(EntityType.ZOMBIE, new BlockPos(8, 2, 6));
        target.setNoAi(true);
        attacker.setNoAi(true);
        ItemStack sword = new ItemStack(PDItems.DRAGONBONE_SWORD_SCULK.get());
        h.runAfterDelay(2, () -> {
            float before = target.getHealth();
            sword.getItem().hurtEnemy(sword, target, attacker);
            h.assertTrue(before - target.getHealth() >= 2.9F, "o pulso sônico não feriu: " + (before - target.getHealth()));
            h.assertTrue(target.hasEffect(MobEffects.DARKNESS), "faltou a Escuridão da espada");
            h.succeed();
        });
    }

    /** Pilha de eco: 2 lascas por camada. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void echoPileDropsSplinters(GameTestHelper h) {
        BlockPos rel = new BlockPos(8, 2, 8);
        h.setBlock(rel, PDBlocks.ECHO_PILE.get().defaultBlockState().setValue(BlockGoldPile.LAYERS, 4));
        h.runAfterDelay(1, () -> {
            BlockPos abs = h.absolutePos(rel);
            h.getLevel().destroyBlock(abs, true);
            h.startSequence().thenExecuteAfter(2, () -> {
                int splinters = 0;
                for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2))) {
                    if (e.getItem().is(PDItems.ECHO_SPLINTER.get())) {
                        splinters += e.getItem().getCount();
                    }
                }
                h.assertTrue(splinters == 8, "4 camadas deveriam dar 8 lascas, deram " + splinters);
                h.succeed();
            });
        });
    }

    /** Morto, dá carne, sangue e escamas dele, e não os de fogo (o Ice and Fire troca pelos itens do próprio dragão). */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void sculkLootIsItsOwn(GameTestHelper h) {
        EntitySculkDragon d = sculk(h, SculkVariant.DEEPSLATE, true, 8.5, 8.5, 80);
        h.runAfterDelay(2, () -> {
            h.assertTrue(d.getVariantScale(d.getVariant()) == PDItems.SCALES.get(SculkVariant.DEEPSLATE).get(), "escamas erradas");
            h.assertTrue(d.getVariantEgg(d.getVariant()) == PDItems.EGGS.get(SculkVariant.DEEPSLATE).get(), "ovo errado");
            h.assertTrue(d.getBloodItem() == PDItems.SCULK_DRAGON_BLOOD.get() && d.getSkull().is(PDItems.DRAGON_SKULL_SCULK.get()), "sangue ou crânio errado");
            for (String kind : new String[]{"female", "male", "skeleton"}) {
                h.assertTrue(h.getLevel().getServer().getLootData().getLootTable(PoisonDragons.id("entities/sculk_dragon_" + kind))
                        != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "sem loot table: " + kind);
            }
            h.succeed();
        });
    }
}
