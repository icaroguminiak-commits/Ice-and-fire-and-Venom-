package com.glitchcat.poisondragons.gametest;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityEndDragon;
import com.glitchcat.poisondragons.entity.EntityEndDragonEgg;
import com.glitchcat.poisondragons.entity.EndBreathEffects;
import com.glitchcat.poisondragons.entity.EndBreathCloud;
import com.glitchcat.poisondragons.entity.EndVariant;
import com.glitchcat.poisondragons.world.AbandonedPlaces;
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
import com.glitchcat.poisondragons.registry.PDEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/** Testes do dragão do End: registro, genoma, cruzamento, ovo, sopro, armadura, espada e tesouro. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class EndDragonGameTests {

    private static EntityEndDragon dragon(GameTestHelper h, EndVariant v, boolean male, double x, double z, int age) {
        EntityEndDragon d = PDEntities.END_DRAGON.get().create(h.getLevel());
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
    public static void endTypeAndWildGenome(GameTestHelper h) {
        EntityEndDragon d = dragon(h, EndVariant.byIndex(2), true, 8.5, 8.5, 20);
        h.assertTrue("end".equals(DragonType.getNameFromInt(d.dragonType.getIntFromType())), "tipo errado: " + d.dragonType.getName());
        h.succeedWhen(() -> {
            DragonGenome g = DragonGenetics.get(d).orElse(null);
            h.assertTrue(g != null && g.expressed && "end".equals(g.dragonType), "o genoma selvagem deveria aparecer: " + g);
            float dist = ColorMath.distance(g.phenotype().primary(), EndVariant.byIndex(2).primary());
            h.assertTrue(dist < 0.12F, "cor do dorso longe da variante: " + ColorMath.hex(g.phenotype().primary()));
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void endBreedingLaysItsEgg(GameTestHelper h) {
        EntityEndDragon male = dragon(h, EndVariant.byIndex(0), true, 3.5, 8.5, 60);
        EntityEndDragon female = dragon(h, EndVariant.byIndex(1), false, 12.5, 8.5, 60);
        h.runAfterDelay(2, () -> {
            EntityDragonEgg egg = female.createEgg(male);
            h.assertTrue(egg instanceof EntityEndDragonEgg, "ovo do tipo errado: " + egg);
            DragonGenome g = DragonGenetics.get(egg).orElse(null);
            h.assertTrue(g != null && g.generation == 1 && "end".equals(g.dragonType), "ovo sem genoma de filhote: " + g);
            h.succeed();
        });
    }

    /** O ovo choca no ninho e fica parado fora dele; o filhote herda genoma e variante. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void endEggHatchesOnlyOnNest(GameTestHelper h) {
        h.setBlock(new BlockPos(8, 1, 8), ForgeRegistries.BLOCKS.tags().getTag(EntityEndDragonEgg.NEST).stream().findFirst().orElseThrow());
        h.setBlock(new BlockPos(3, 1, 3), Blocks.OAK_PLANKS);
        DragonGenome genome = WildGenomes.create("end", 2, RandomSource.create(9));
        genome.seed = 9090L;
        EntityEndDragonEgg nest = egg(h, 8.5, 8.5);
        EntityEndDragonEgg floor = egg(h, 3.5, 3.5);
        DragonGenetics.set(nest, genome);
        Vec3 p = nest.position();
        h.runAfterDelay(100, () -> {
            List<EntityEndDragon> born = h.getLevel().getEntitiesOfClass(EntityEndDragon.class, new AABB(p, p).inflate(9, 4, 9), e -> e.getAgeInTicks() < 100); // ele já sai andando
            h.assertTrue(!born.isEmpty(), "o ovo no ninho não chocou: ovo vivo " + nest.isAlive() + ", idade " + nest.getDragonAge() + ", em " + h.relativeVec(nest.position()) + ", filhotes "
                    + h.getLevel().getEntitiesOfClass(EntityEndDragon.class, new AABB(p, p).inflate(30)).stream().map(e -> h.relativeVec(e.position()) + " idade " + e.getAgeInTicks()).toList());
            DragonGenome got = DragonGenetics.get(born.get(0)).orElse(null);
            h.assertTrue(got != null && got.seed == 9090L && born.get(0).getVariant() == 2, "o filhote não herdou o genoma ou a variante");
            h.assertTrue(floor.isAlive(), "o ovo fora do ninho não deveria chocar");
            h.succeed();
        });
    }

    private static EntityEndDragonEgg egg(GameTestHelper h, double x, double z) {
        EntityEndDragonEgg egg = PDEntities.END_DRAGON_EGG.get().create(h.getLevel());
        egg.setVariant(EndVariant.byIndex(2));
        egg.setDragonAge(PDConfig.EGG_INCUBATION_TICKS.get() - 60);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        egg.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(egg);
        return egg;
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void endBreathAndChargeHurt(GameTestHelper h) {
        Cow near = cow(h, 8, 8);
        Cow far = cow(h, 4, 13);
        EntityEndDragon d = dragon(h, EndVariant.byIndex(0), true, 4.5, 3.5, 50);
        float[] start = new float[1];
        h.runAfterDelay(3, () -> {
            start[0] = d.getHealth();
            EndBreathEffects.breathImpact(h.getLevel(), h.absoluteVec(new Vec3(8.5, 2.5, 8.5)), d);
            h.assertTrue(near.getHealth() < near.getMaxHealth() && near.hasEffect(PDEffects.VOID_TOUCH.get()), "o sopro não feriu ou não deu o efeito");
            EndBreathEffects.charge(h.getLevel(), h.absoluteVec(new Vec3(4.5, 2.7, 6.5)), new Vec3(0, 0, 1), d);
            h.assertTrue(!d.canBeAffected(new MobEffectInstance(PDEffects.VOID_TOUCH.get(), 100))
                    && d.isInvulnerableTo(EndBreathEffects.damage(h.getLevel(), d)), "o dragão deveria ser imune ao próprio elemento");
        });
        h.runAfterDelay(35, () -> {
            h.assertTrue(far.getHealth() < far.getMaxHealth() || far.isDeadOrDying(), "a bola não acertou");
            h.assertTrue(d.getHealth() >= start[0], "a bola feriu quem a cuspiu: " + start[0] + " -> " + d.getHealth());
            h.succeed();
        });
    }

    /** Conjunto completo (aqui misturando variantes): imune ao efeito e no máximo metade do dano. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void endFullArmorProtects(GameTestHelper h) {
        Cow plain = cow(h, 4, 8);
        Cow armored = cow(h, 12, 8);
        armored.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(EndVariant.byIndex(0)).get()));
        armored.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(EndVariant.byIndex(1)).get()));
        armored.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(EndVariant.byIndex(2)).get()));
        armored.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(EndVariant.byIndex(3)).get()));
        h.runAfterDelay(2, () -> {
            for (Cow c : new Cow[]{plain, armored}) {
                c.addEffect(new MobEffectInstance(PDEffects.VOID_TOUCH.get(), 200));
                c.hurt(PDDamageTypes.source(h.getLevel(), PDDamageTypes.DRAGON_END), 6.0F);
            }
            h.assertTrue(plain.hasEffect(PDEffects.VOID_TOUCH.get()) && !armored.hasEffect(PDEffects.VOID_TOUCH.get()), "imunidade ao efeito errada");
            float lostPlain = plain.getMaxHealth() - plain.getHealth();
            float lostArmored = armored.getMaxHealth() - armored.getHealth();
            h.assertTrue(lostPlain > 0 && lostArmored <= lostPlain * 0.5F + 0.01F, "dano com o conjunto: " + lostArmored + " x " + lostPlain);
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void endSwordHits(GameTestHelper h) {
        Cow target = cow(h, 8, 8);
        Cow attacker = cow(h, 8, 6);
        ItemStack sword = new ItemStack(PDItems.DRAGONBONE_SWORD_END.get());
        h.runAfterDelay(2, () -> {
            sword.getItem().hurtEnemy(sword, target, attacker);
            h.assertTrue(target.getHealth() <= target.getMaxHealth() - 2.9F && target.hasEffect(PDEffects.VOID_TOUCH.get()), "espada sem dano extra ou efeito");
            h.succeed();
        });
    }

    /** Morto, dá as partes dele, e o crânio colocado devolve o item certo. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void endLootIsItsOwn(GameTestHelper h) {
        EntityEndDragon d = dragon(h, EndVariant.byIndex(3), true, 8.5, 8.5, 80);
        h.runAfterDelay(2, () -> {
            h.assertTrue(d.getVariantScale(d.getVariant()) == PDItems.SCALES.get(EndVariant.byIndex(3)).get(), "escamas erradas");
            h.assertTrue(d.getBloodItem() == PDItems.END_DRAGON_BLOOD.get(), "sangue errado");
            h.assertTrue(PDEntities.END_DRAGON_SKULL.get().create(h.getLevel()).getDragonSkullItem() == d.getSkull().getItem(), "crânio errado");
            for (String table : new String[]{"entities/end_dragon_female", "entities/end_dragon_male", "entities/end_dragon_skeleton",
                    "chests/end_dragon_female_cave", "chests/end_dragon_male_cave"}) {
                h.assertTrue(h.getLevel().getServer().getLootData().getLootTable(PoisonDragons.id(table)) != LootTable.EMPTY, "sem loot table: " + table);
            }
            h.succeed();
        });
    }

    /** A nuvem do Ender Dragon: fere quem fica dentro, poupa o dragão e enche o frasco. */
    @GameTest(template = "arena", timeoutTicks = 80, batch = "endCloud")
    public static void endCloudHurtsAndFillsBottles(GameTestHelper h) {
        Cow cow = cow(h, 8, 8);
        EntityEndDragon d = dragon(h, EndVariant.byIndex(0), true, 3.5, 3.5, 50);
        Player player = h.makeMockPlayer();
        float[] start = new float[1];
        h.runAfterDelay(3, () -> {
            start[0] = d.getHealth();
            EndBreathCloud cloud = EndBreathEffects.cloud(h.getLevel(), h.absoluteVec(new Vec3(8.5, 2.5, 8.5)), d, 3.0F, 200);
            h.assertTrue(cloud != null, "o sopro não deixou a nuvem");
            player.setPos(cloud.position());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            ForgeHooks.onItemRightClick(player, InteractionHand.MAIN_HAND);
            h.assertTrue(player.getMainHandItem().is(Items.DRAGON_BREATH), "o frasco não encheu: " + player.getMainHandItem());
        });
        h.runAfterDelay(60, () -> {
            h.assertTrue(cow.getHealth() < cow.getMaxHealth() || cow.isDeadOrDying(), "a nuvem não feriu");
            h.assertTrue(d.getHealth() >= start[0], "a nuvem feriu o dragão: " + start[0] + " -> " + d.getHealth());
            h.succeed();
        });
    }

    /** Um Cristal do End por perto o cura, como ao Ender Dragon. */
    @GameTest(template = "arena", timeoutTicks = 80)
    public static void endCrystalHeals(GameTestHelper h) {
        EntityEndDragon d = dragon(h, EndVariant.byIndex(3), true, 8.5, 8.5, 60);
        EndCrystal crystal = h.spawn(EntityType.END_CRYSTAL, new BlockPos(3, 3, 3));
        float[] start = new float[1];
        h.runAfterDelay(3, () -> {
            d.setHealth(d.getMaxHealth() * 0.5F);
            start[0] = d.getHealth();
        });
        h.runAfterDelay(45, () -> {
            h.assertTrue(d.getHealth() >= start[0] + EntityEndDragon.CRYSTAL_HEALING * 3, "não curou: " + start[0] + " -> " + d.getHealth());
            h.assertTrue(crystal.getBeamTarget() != null, "o raio do cristal não aponta para o dragão");
            crystal.discard();
            h.succeed();
        });
    }

    /** O Toque do Vazio prende: um enderman não se teletransporta e a cura cai pela metade. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void voidTouchPinsAndHalvesHealing(GameTestHelper h) {
        Cow plain = cow(h, 4, 8), touched = cow(h, 12, 8);
        h.runAfterDelay(2, () -> {
            for (Cow c : new Cow[]{plain, touched}) {
                c.setHealth(2.0F);
            }
            touched.addEffect(new MobEffectInstance(PDEffects.VOID_TOUCH.get(), 200));
            plain.heal(4.0F);
            touched.heal(4.0F);
            h.assertTrue(plain.getHealth() == 6.0F && touched.getHealth() == 4.0F, "cura: " + plain.getHealth() + " e " + touched.getHealth());
            h.assertTrue(ForgeEventFactory.onEnderTeleport(touched, 0, 0, 0).isCanceled() && !ForgeEventFactory.onEnderTeleport(plain, 0, 0, 0).isCanceled(),
                    "o teletransporte deveria falhar só com o efeito");
            h.succeed();
        });
    }

    /** O ninho sorteado fica perto da estrutura e com a caverna toda fora dela, seja qual for a planta. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void endNestStandsClearOfRuins(GameTestHelper h) {
        RandomSource random = RandomSource.create(77);
        for (int i = 0; i < 300; i++) {
            ChunkPos start = new ChunkPos(random.nextInt(2000) - 1000, random.nextInt(2000) - 1000);
            List<BoundingBox> pieces = new ArrayList<>();
            for (int k = 0; k <= random.nextInt(6); k++) {
                int x = start.getMinBlockX() + random.nextInt(80) - 40, z = start.getMinBlockZ() + random.nextInt(80) - 40;
                pieces.add(new BoundingBox(x, 20, z, x + 4 + random.nextInt(24), 40, z + 4 + random.nextInt(24)));
            }
            Long nest = AbandonedPlaces.nestFor(start, pieces, random);
            h.assertTrue(nest != null, "uma ruína pequena ficou sem lugar");
            double d = AbandonedPlaces.distance(new ChunkPos(nest), pieces);
            h.assertTrue(d >= AbandonedPlaces.CAVE_REACH + 2 && d <= AbandonedPlaces.FARTHEST, "ninho a " + d + " blocos");
        }
        h.succeed();
    }
}
