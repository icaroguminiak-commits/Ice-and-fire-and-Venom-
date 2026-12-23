package com.glitchcat.poisondragons.gametest;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import com.glitchcat.poisondragons.item.DragonsteelHits;
import com.glitchcat.poisondragons.api.IElementForgeInput;
import com.glitchcat.poisondragons.entity.ModDragon;
import com.github.alexthe666.iceandfire.block.IafBlockRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityPoisonDragon;
import com.glitchcat.poisondragons.entity.EntityPoisonDragonEgg;
import com.glitchcat.poisondragons.entity.PoisonBreathEffects;
import com.glitchcat.poisondragons.entity.PoisonVariant;
import com.glitchcat.poisondragons.forge.TileEntityElementForge;
import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.genetics.PatternType;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** Testes do dragão de veneno: genoma, cruzamento, ovo, sopro, peçonha, armadura e forja. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class PoisonDragonGameTests {

    private static EntityPoisonDragon poison(GameTestHelper h, PoisonVariant v, boolean male, double x, double z, int age) {
        EntityPoisonDragon d = PDEntities.POISON_DRAGON.get().create(h.getLevel());
        d.setVariant(v.ordinal());
        d.setGender(male);
        d.growDragon(age);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void wildPoisonDragonGetsExpressedGenome(GameTestHelper h) {
        EntityPoisonDragon d = poison(h, PoisonVariant.SULFUR, true, 8.5, 8.5, 20);
        h.succeedWhen(() -> {
            DragonGenome g = DragonGenetics.get(d).orElse(null);
            h.assertTrue(g != null, "sem genoma ainda");
            h.assertTrue(g.expressed && "poison".equals(g.dragonType), "genoma do dragão de veneno deve ser expresso: " + g);
            float dist = ColorMath.distance(g.phenotype().primary(), PoisonVariant.SULFUR.primary);
            h.assertTrue(dist < 0.12f, "cor do dorso longe da variante enxofre: " + ColorMath.hex(g.phenotype().primary()));
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void poisonBreedingLaysPoisonEggWithGenome(GameTestHelper h) {
        EntityPoisonDragon male = poison(h, PoisonVariant.JADE, true, 3.5, 8.5, 60);
        EntityPoisonDragon female = poison(h, PoisonVariant.SULFUR, false, 12.5, 8.5, 60);
        h.runAfterDelay(2, () -> {
            EntityDragonEgg egg = female.createEgg(male);
            h.assertTrue(egg instanceof EntityPoisonDragonEgg, "o dragão de veneno deveria botar um ovo de veneno");
            DragonGenome g = DragonGenetics.get(egg).orElse(null);
            h.assertTrue(g != null && g.expressed && g.generation == 1 && "poison".equals(g.dragonType), "ovo sem genoma de filhote: " + g);
            h.succeed();
        });
    }

    /** O ovo choca sobre lama e o filhote herda o genoma do ovo. */
    @GameTest(template = "arena", timeoutTicks = 200)
    public static void poisonEggHatchesOnMud(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        h.setBlock(new BlockPos(8, 1, 8), Blocks.MUD);
        DragonGenome genome = WildGenomes.create("poison", 1, RandomSource.create(9));
        genome.seed = 5550123L;
        EntityPoisonDragonEgg egg = PDEntities.POISON_DRAGON_EGG.get().create(level);
        egg.setVariant(PoisonVariant.PERIDOT);
        Vec3 p = h.absoluteVec(new Vec3(8.5, 2, 8.5));
        egg.moveTo(p.x, p.y, p.z, 0, 0);
        level.addFreshEntity(egg);
        DragonGenetics.set(egg, genome);
        egg.setDragonAge(PDConfig.EGG_INCUBATION_TICKS.get() - 30);
        h.succeedWhen(() -> {
            List<EntityPoisonDragon> dragons = level.getEntitiesOfClass(EntityPoisonDragon.class, new AABB(p, p).inflate(3));
            h.assertTrue(!dragons.isEmpty(), "o ovo ainda não chocou");
            EntityPoisonDragon d = dragons.get(0);
            DragonGenome got = DragonGenetics.get(d).orElse(null);
            h.assertTrue(got != null && got.seed == 5550123L, "o filhote não herdou o genoma");
            h.assertTrue(d.getVariant() == PoisonVariant.PERIDOT.ordinal(), "variante do filhote diferente da do ovo");
        });
    }

    /** Ovo quebrado vira item com genoma; o item colocado de volta devolve o genoma à entidade. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void poisonEggItemRoundTripKeepsGenome(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        DragonGenome genome = WildGenomes.create("poison", 2, RandomSource.create(4));
        genome.pattern[0] = genome.pattern[1] = PatternType.ROSETTES;
        genome.seed = 777L;
        EntityPoisonDragonEgg egg = PDEntities.POISON_DRAGON_EGG.get().create(level);
        egg.setVariant(PoisonVariant.CHARTREUSE);
        Vec3 p = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        egg.moveTo(p.x, p.y, p.z, 0, 0);
        level.addFreshEntity(egg);
        DragonGenetics.set(egg, genome);
        h.runAfterDelay(1, () -> {
            egg.hurt(level.damageSources().generic(), 1.0F);
            List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(p, p).inflate(2));
            h.assertTrue(!items.isEmpty(), "o ovo quebrado não dropou item");
            ItemStack stack = items.get(0).getItem();
            h.assertTrue(stack.is(PDItems.EGGS.get(PoisonVariant.CHARTREUSE).get()), "item do ovo errado: " + stack);
            DragonGenome onStack = GeneticsHooks.readStack(stack);
            h.assertTrue(onStack != null && onStack.seed == 777L, "o item perdeu o genoma");

            FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("ovo".getBytes()), "ovo"));
            player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
            BlockPos floor = h.absolutePos(new BlockPos(11, 1, 11));
            stack.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false)));
            List<EntityPoisonDragonEgg> placed = level.getEntitiesOfClass(EntityPoisonDragonEgg.class, new AABB(floor.above()).inflate(1));
            h.assertTrue(!placed.isEmpty(), "o item não colocou o ovo");
            DragonGenome back = DragonGenetics.get(placed.get(0)).orElse(null);
            h.assertTrue(back != null && back.seed == 777L && back.expressedPattern() == PatternType.ROSETTES, "o ovo colocado perdeu o genoma");
            h.succeed();
        });
    }

    /** O sopro contamina a grama, mata as flores e envenena quem está perto; o dragão de veneno é imune. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void breathBlightsGroundAndPoisons(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int x = 6; x <= 10; x++) {
            for (int z = 6; z <= 10; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
            }
        }
        h.setBlock(new BlockPos(8, 2, 9), Blocks.POPPY);
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(8, 2, 8));
        EntityPoisonDragon dragon = poison(h, PoisonVariant.JADE, true, 2.5, 2.5, 50);
        h.runAfterDelay(2, () -> {
            for (int i = 0; i < 12; i++) {
                PoisonBreathEffects.breathImpact(level, h.absoluteVec(new Vec3(8.5, 2.0, 8.5)), dragon);
            }
            int blighted = 0;
            for (int x = 6; x <= 10; x++) {
                for (int z = 6; z <= 10; z++) {
                    if (level.getBlockState(h.absolutePos(new BlockPos(x, 1, z))).is(PDBlocks.BLIGHTED_GRASS.get())) {
                        blighted++;
                    }
                }
            }
            h.assertTrue(blighted > 0, "o sopro não contaminou a grama");
            h.assertTrue(!level.getBlockState(h.absolutePos(new BlockPos(8, 2, 9))).is(Blocks.POPPY), "a flor sobreviveu ao sopro");
            h.assertTrue(pig.hasEffect(PDEffects.DRAGON_VENOM.get()) || pig.isDeadOrDying(), "o porco não foi envenenado");
            h.assertTrue(!dragon.canBeAffected(new MobEffectInstance(PDEffects.DRAGON_VENOM.get(), 100)), "dragão de veneno não deveria pegar peçonha");
            h.succeed();
        });
    }

    /** A Peçonha Dracônica pode matar (o veneno comum para em meio coração). */
    @GameTest(template = "arena", timeoutTicks = 400)
    public static void venomCanKill(GameTestHelper h) {
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(8, 2, 8));
        pig.setHealth(2.0F);
        pig.addEffect(new MobEffectInstance(PDEffects.DRAGON_VENOM.get(), 300, 1));
        h.succeedWhen(() -> h.assertTrue(pig.isDeadOrDying(), "o porco ainda vive"));
    }

    /** Conjunto completo de escamas de veneno: imune a veneno e à peçonha. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void fullScaleArmorGivesPoisonImmunity(GameTestHelper h) {
        Zombie zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(8, 2, 8));
        PoisonVariant v = PoisonVariant.JADE;
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.SCALE_HELMETS.get(v).get()));
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.SCALE_CHESTPLATES.get(v).get()));
        zombie.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.SCALE_LEGGINGS.get(v).get()));
        zombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.SCALE_BOOTS.get(v).get()));
        h.runAfterDelay(2, () -> {
            zombie.addEffect(new MobEffectInstance(PDEffects.DRAGON_VENOM.get(), 200));
            zombie.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            h.assertTrue(!zombie.hasEffect(PDEffects.DRAGON_VENOM.get()) && !zombie.hasEffect(MobEffects.POISON),
                    "o conjunto de escamas não deu imunidade");
            h.succeed();
        });
    }

    /** Forja montada (ossos nas quinas, tijolos do dragão, entrada) faz o aço dele com o sangue dele, e só com ele. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void forgeMakesPoisonDragonsteel(GameTestHelper h) {
        forgeMakesSteel(h, ModDragon.POISON, PDItems.POISON_DRAGON_BLOOD.get());
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void forgeMakesSculkDragonsteel(GameTestHelper h) {
        forgeMakesSteel(h, ModDragon.SCULK, PDItems.SCULK_DRAGON_BLOOD.get());
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void forgeMakesWaterDragonsteel(GameTestHelper h) {
        forgeMakesSteel(h, ModDragon.WATER, PDItems.WATER_DRAGON_BLOOD.get());
    }

    private static void forgeMakesSteel(GameTestHelper h, ModDragon dragon, Item blood) {
        BlockPos core = new BlockPos(8, 3, 8);
        ForgeBuilder.build(h.getLevel(), h.absolutePos(core), dragon);
        h.runAfterDelay(3, () -> {
            h.assertBlockPresent(PDBlocks.forge(dragon).core().get(), core);
            TileEntityElementForge forge = (TileEntityElementForge) h.getLevel().getBlockEntity(h.absolutePos(core));
            h.assertTrue(forge != null && forge.assembled() && forge.dragon() == dragon, "a forja deveria estar montada");
            forge.setItem(0, new ItemStack(Items.IRON_INGOT));
            // sangue de outro dragão não serve nesta forja
            Item other = dragon == ModDragon.POISON ? PDItems.SCULK_DRAGON_BLOOD.get() : PDItems.POISON_DRAGON_BLOOD.get();
            h.assertTrue(!forge.canPlaceItem(1, new ItemStack(other)), "a forja aceitou o sangue de outro dragão");
            forge.setItem(1, new ItemStack(blood));
            h.assertTrue(forge.canSmelt(), "a receita de aço dracônico não foi encontrada");
            forge.transferPower(5000);
            // o sopro do dragão certo chega pela abertura
            IElementForgeInput input = (IElementForgeInput) h.getLevel().getBlockEntity(h.absolutePos(core.east()));
            h.assertTrue(input != null && input.dragon() == dragon, "a abertura é de outro dragão");
        });
        h.runAfterDelay(8, () -> {
            TileEntityElementForge forge = (TileEntityElementForge) h.getLevel().getBlockEntity(h.absolutePos(core));
            ItemStack out = forge.getItem(2);
            h.assertTrue(out.is(PDItems.steel(dragon).ingot().get()), "a forja não produziu o lingote: " + out);
            h.succeed();
        });
    }

    /** Tijolo de um dragão não monta a forja de outro. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void forgeBricksDoNotMix(GameTestHelper h) {
        BlockPos core = new BlockPos(8, 3, 8);
        ForgeBuilder.build(h.getLevel(), h.absolutePos(core), ModDragon.SCULK);
        h.setBlock(core.north(), PDBlocks.forge(ModDragon.WATER).brick().get());
        h.runAfterDelay(3, () -> {
            h.assertBlockPresent(PDBlocks.forge(ModDragon.SCULK).coreDisabled().get(), core);
            h.succeed();
        });
    }

    /** As ferramentas de aço de cada dragão aplicam o golpe dele. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void dragonsteelHitsByElement(GameTestHelper h) {
        Zombie venom = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 2, 8));
        Zombie sonic = h.spawn(EntityType.ZOMBIE, new BlockPos(8, 2, 8));
        Zombie soaked = h.spawn(EntityType.ZOMBIE, new BlockPos(12, 2, 8));
        Zombie attacker = h.spawn(EntityType.ZOMBIE, new BlockPos(8, 2, 4));
        for (Zombie z : new Zombie[]{venom, sonic, soaked, attacker}) {
            z.setNoAi(true);
        }
        h.runAfterDelay(2, () -> {
            hit(PDItems.steel(ModDragon.POISON).sword().get(), venom, attacker);
            hit(PDItems.steel(ModDragon.SCULK).axe().get(), sonic, attacker);
            soaked.setSecondsOnFire(10);
            hit(PDItems.steel(ModDragon.WATER).pickaxe().get(), soaked, attacker);
            h.assertTrue(venom.hasEffect(PDEffects.DRAGON_VENOM.get()), "aço de veneno sem peçonha");
            h.assertTrue(sonic.hasEffect(MobEffects.DARKNESS) && sonic.getHealth() <= sonic.getMaxHealth() - DragonsteelHits.SCULK_PULSE + 0.01F,
                    "aço de sculk sem escuridão ou sem pulso: " + sonic.getHealth());
            h.assertTrue(soaked.hasEffect(PDEffects.SOAKED.get()), "aço de água sem Encharcado");
        });
        h.runAfterDelay(4, () -> {
            h.assertTrue(!soaked.isOnFire(), "Encharcado deveria apagar o fogo");
            h.succeed();
        });
    }

    private static void hit(Item tool, LivingEntity target, LivingEntity attacker) {
        ItemStack stack = new ItemStack(tool);
        stack.getItem().hurtEnemy(stack, target, attacker);
    }
}
