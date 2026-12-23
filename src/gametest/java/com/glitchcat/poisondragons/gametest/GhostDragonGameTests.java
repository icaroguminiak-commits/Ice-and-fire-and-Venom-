package com.glitchcat.poisondragons.gametest;

import com.glitchcat.poisondragons.entity.EntityEctoplasmShot;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityGhostDragon;
import com.glitchcat.poisondragons.entity.EntityGhostDragonEgg;
import com.glitchcat.poisondragons.entity.GhostBreathEffects;
import com.glitchcat.poisondragons.entity.GhostVariant;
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

/** Testes do dragão fantasma: registro, genoma, cruzamento, ovo, sopro, armadura, espada e tesouro. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class GhostDragonGameTests {

    private static EntityGhostDragon dragon(GameTestHelper h, GhostVariant v, boolean male, double x, double z, int age) {
        EntityGhostDragon d = PDEntities.GHOST_DRAGON.get().create(h.getLevel());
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
    public static void ghostTypeAndWildGenome(GameTestHelper h) {
        EntityGhostDragon d = dragon(h, GhostVariant.byIndex(2), true, 8.5, 8.5, 20);
        h.assertTrue("ghost".equals(DragonType.getNameFromInt(d.dragonType.getIntFromType())), "tipo errado: " + d.dragonType.getName());
        h.succeedWhen(() -> {
            DragonGenome g = DragonGenetics.get(d).orElse(null);
            h.assertTrue(g != null && g.expressed && "ghost".equals(g.dragonType), "o genoma selvagem deveria aparecer: " + g);
            float dist = ColorMath.distance(g.phenotype().primary(), GhostVariant.byIndex(2).primary());
            h.assertTrue(dist < 0.12F, "cor do dorso longe da variante: " + ColorMath.hex(g.phenotype().primary()));
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void ghostBreedingLaysItsEgg(GameTestHelper h) {
        EntityGhostDragon male = dragon(h, GhostVariant.byIndex(0), true, 3.5, 8.5, 60);
        EntityGhostDragon female = dragon(h, GhostVariant.byIndex(1), false, 12.5, 8.5, 60);
        h.runAfterDelay(2, () -> {
            EntityDragonEgg egg = female.createEgg(male);
            h.assertTrue(egg instanceof EntityGhostDragonEgg, "ovo do tipo errado: " + egg);
            DragonGenome g = DragonGenetics.get(egg).orElse(null);
            h.assertTrue(g != null && g.generation == 1 && "ghost".equals(g.dragonType), "ovo sem genoma de filhote: " + g);
            h.succeed();
        });
    }

    /** O ovo choca no ninho e fica parado fora dele; o filhote herda genoma e variante. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void ghostEggHatchesOnlyOnNest(GameTestHelper h) {
        h.setBlock(new BlockPos(8, 1, 8), ForgeRegistries.BLOCKS.tags().getTag(EntityGhostDragonEgg.NEST).stream().findFirst().orElseThrow());
        h.setBlock(new BlockPos(3, 1, 3), Blocks.OAK_PLANKS);
        DragonGenome genome = WildGenomes.create("ghost", 2, RandomSource.create(9));
        genome.seed = 9090L;
        EntityGhostDragonEgg nest = egg(h, 8.5, 8.5);
        EntityGhostDragonEgg floor = egg(h, 3.5, 3.5);
        DragonGenetics.set(nest, genome);
        Vec3 p = nest.position();
        h.runAfterDelay(100, () -> {
            List<EntityGhostDragon> born = h.getLevel().getEntitiesOfClass(EntityGhostDragon.class, new AABB(p, p).inflate(2));
            h.assertTrue(!born.isEmpty(), "o ovo no ninho não chocou");
            DragonGenome got = DragonGenetics.get(born.get(0)).orElse(null);
            h.assertTrue(got != null && got.seed == 9090L && born.get(0).getVariant() == 2, "o filhote não herdou o genoma ou a variante");
            h.assertTrue(floor.isAlive(), "o ovo fora do ninho não deveria chocar");
            h.succeed();
        });
    }

    private static EntityGhostDragonEgg egg(GameTestHelper h, double x, double z) {
        EntityGhostDragonEgg egg = PDEntities.GHOST_DRAGON_EGG.get().create(h.getLevel());
        egg.setVariant(GhostVariant.byIndex(2));
        egg.setDragonAge(PDConfig.EGG_INCUBATION_TICKS.get() - 60);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        egg.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(egg);
        return egg;
    }

    /** O tiro para no alvo, implode (puxando quem está em volta) e só então explode, com dano e Assombração. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void ghostShotImplodesThenExplodes(GameTestHelper h) {
        Cow hit = cow(h, 8, 10);
        Cow near = cow(h, 11, 10);
        EntityGhostDragon d = dragon(h, GhostVariant.byIndex(0), true, 4.5, 3.5, 50);
        d.setNoAi(true);
        EntityEctoplasmShot[] fired = {null};
        boolean[] pulled = {false};
        h.onEachTick(() -> pulled[0] |= fired[0] != null && fired[0].isAlive() && fired[0].imploding() && near.getHealth() == near.getMaxHealth()
                && near.getDeltaMovement().horizontalDistance() > 0.05D);
        h.runAfterDelay(3, () -> {
            Vec3 from = h.absoluteVec(new Vec3(8.5, 2.8, 5.0));
            Vec3 to = hit.getBoundingBox().getCenter();
            EntityEctoplasmShot shot = EntityEctoplasmShot.shoot(d, from, to.subtract(from).normalize(), false);
            fired[0] = shot;
            h.startSequence().thenExecuteAfter(30, () -> {
                h.assertTrue(!shot.isAlive(), "o tiro não explodiu");
                h.assertTrue(pulled[0], "a implosão não puxou quem estava em volta");
                h.assertTrue(hit.getHealth() < hit.getMaxHealth() && (hit.isDeadOrDying() || hit.hasEffect(PDEffects.HAUNTING.get())),
                        "a explosão não feriu ou não assombrou");
                h.assertTrue(near.getHealth() < near.getMaxHealth(), "quem foi puxado não levou a explosão");
                h.assertTrue(!d.canBeAffected(new MobEffectInstance(PDEffects.HAUNTING.get(), 100))
                        && d.isInvulnerableTo(GhostBreathEffects.damage(h.getLevel(), d)), "o dragão deveria ser imune ao próprio elemento");
                h.succeed();
            });
        });
    }

    /** O sopro contínuo vira uma sequência de tiros espaçados, e a carga, um tiro maior. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void ghostBreathShootsInBursts(GameTestHelper h) {
        EntityGhostDragon d = dragon(h, GhostVariant.byIndex(1), true, 4.5, 3.5, 50);
        d.setNoAi(true);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (int t = 3; t < 33; t++) {
            h.runAfterDelay(t, () -> {
                Vec3 at = h.absoluteVec(new Vec3(12.5, 2.5, 12.5));
                d.stimulateFire(at.x, at.y, at.z, 1);
                shots(h, d).forEach(s -> seen.add(s.getId()));
            });
        }
        h.runAfterDelay(34, () -> {
            h.assertTrue(seen.size() >= 2 && seen.size() <= 5, "tiros em 30 tiques: " + seen.size());
            GhostBreathEffects.charge(h.getLevel(), h.absoluteVec(new Vec3(8, 4, 8)), new Vec3(0, 1, 0), d);
            h.assertTrue(shots(h, d).stream().anyMatch(EntityEctoplasmShot::heavy), "a carga não saiu");
            h.succeed();
        });
    }

    private static List<EntityEctoplasmShot> shots(GameTestHelper h, EntityGhostDragon d) {
        return h.getLevel().getEntitiesOfClass(EntityEctoplasmShot.class, d.getBoundingBox().inflate(30), s -> s.getOwner() == d);
    }

    /** Conjunto completo (aqui misturando variantes): imune ao efeito e no máximo metade do dano. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void ghostFullArmorProtects(GameTestHelper h) {
        Cow plain = cow(h, 4, 8);
        Cow armored = cow(h, 12, 8);
        armored.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(GhostVariant.byIndex(0)).get()));
        armored.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(GhostVariant.byIndex(1)).get()));
        armored.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(GhostVariant.byIndex(2)).get()));
        armored.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(GhostVariant.byIndex(3)).get()));
        h.runAfterDelay(2, () -> {
            for (Cow c : new Cow[]{plain, armored}) {
                c.addEffect(new MobEffectInstance(PDEffects.HAUNTING.get(), 200));
                c.hurt(PDDamageTypes.source(h.getLevel(), PDDamageTypes.DRAGON_GHOST), 6.0F);
            }
            h.assertTrue(plain.hasEffect(PDEffects.HAUNTING.get()) && !armored.hasEffect(PDEffects.HAUNTING.get()), "imunidade ao efeito errada");
            float lostPlain = plain.getMaxHealth() - plain.getHealth();
            float lostArmored = armored.getMaxHealth() - armored.getHealth();
            h.assertTrue(lostPlain > 0 && lostArmored <= lostPlain * 0.5F + 0.01F, "dano com o conjunto: " + lostArmored + " x " + lostPlain);
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void ghostSwordHits(GameTestHelper h) {
        Cow target = cow(h, 8, 8);
        Cow attacker = cow(h, 8, 6);
        ItemStack sword = new ItemStack(PDItems.DRAGONBONE_SWORD_GHOST.get());
        h.runAfterDelay(2, () -> {
            sword.getItem().hurtEnemy(sword, target, attacker);
            h.assertTrue(target.getHealth() <= target.getMaxHealth() - 2.9F && target.hasEffect(PDEffects.HAUNTING.get()), "espada sem dano extra ou efeito");
            h.succeed();
        });
    }

    /** Morto, dá as partes dele, e o crânio colocado devolve o item certo. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void ghostLootIsItsOwn(GameTestHelper h) {
        EntityGhostDragon d = dragon(h, GhostVariant.byIndex(3), true, 8.5, 8.5, 80);
        h.runAfterDelay(2, () -> {
            h.assertTrue(d.getVariantScale(d.getVariant()) == PDItems.SCALES.get(GhostVariant.byIndex(3)).get(), "escamas erradas");
            h.assertTrue(d.getBloodItem() == PDItems.GHOST_DRAGON_BLOOD.get(), "sangue errado");
            h.assertTrue(PDEntities.GHOST_DRAGON_SKULL.get().create(h.getLevel()).getDragonSkullItem() == d.getSkull().getItem(), "crânio errado");
            for (String table : new String[]{"entities/ghost_dragon_female", "entities/ghost_dragon_male", "entities/ghost_dragon_skeleton",
                    "chests/ghost_dragon_female_cave", "chests/ghost_dragon_male_cave"}) {
                h.assertTrue(h.getLevel().getServer().getLootData().getLootTable(PoisonDragons.id(table)) != LootTable.EMPTY, "sem loot table: " + table);
            }
            h.succeed();
        });
    }
}
