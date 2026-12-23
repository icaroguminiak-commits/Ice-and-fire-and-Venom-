package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.github.alexthe666.iceandfire.item.IafItemRegistry;
import com.github.alexthe666.iceandfire.misc.IafDamageRegistry;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.DragonElement;
import com.glitchcat.poisondragons.entity.ElementCycleEvents;
import com.glitchcat.poisondragons.entity.EntityWaterDragon;
import com.glitchcat.poisondragons.entity.WaterBreathEffects;
import com.glitchcat.poisondragons.registry.PDDamageTypes;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** O ciclo de vantagens entre os seis elementos, o Encharcado e o jato pressurizado do dragão de água. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class ElementCycleGameTests {

    /** Todo elemento vence pelo menos dois e perde para pelo menos dois; ninguém vence a si mesmo. */
    @GameTest(template = "arena", timeoutTicks = 20)
    public static void everyElementHasStrengthAndWeakness(GameTestHelper h) {
        for (DragonElement e : DragonElement.values()) {
            h.assertTrue(e.strongAgainst().size() >= 2, e + " vence poucos: " + e.strongAgainst());
            h.assertTrue(e.weakAgainst().size() >= 2, e + " perde para poucos: " + e.weakAgainst());
            h.assertTrue(!e.beats(e), e + " vence a si mesmo");
        }
        // as relações do Ice and Fire continuam
        h.assertTrue(DragonElement.FIRE.beats(DragonElement.ICE) && DragonElement.ICE.beats(DragonElement.FIRE)
                && DragonElement.LIGHTNING.beats(DragonElement.FIRE) && DragonElement.LIGHTNING.beats(DragonElement.ICE), "o ciclo do Ice and Fire mudou");
        h.succeed();
    }

    /** O sopro vale 1,5x contra quem ele vence e 1/1,5 contra quem o vence; neutro fica igual. */
    @GameTest(template = "arena", timeoutTicks = 20)
    public static void breathFollowsTheCycle(GameTestHelper h) {
        DamageSource water = PDDamageTypes.source(h.getLevel(), PDDamageTypes.DRAGON_WATER);
        DamageSource fire = PDDamageTypes.source(h.getLevel(), IafDamageRegistry.DRAGON_FIRE_TYPE);
        DamageSource venom = PDDamageTypes.source(h.getLevel(), PDDamageTypes.DRAGON_VENOM);
        assertNear(h, ElementCycleEvents.multiplier(water, DragonElement.FIRE), 1.5F, "água contra fogo");
        assertNear(h, ElementCycleEvents.multiplier(fire, DragonElement.WATER), 1F / 1.5F, "fogo contra água");
        assertNear(h, ElementCycleEvents.multiplier(venom, DragonElement.LIGHTNING), 1.5F, "peçonha contra raio");
        assertNear(h, ElementCycleEvents.multiplier(water, DragonElement.SCULK), 1F, "água contra sculk (neutro)");
        assertNear(h, ElementCycleEvents.multiplier(h.getLevel().damageSources().generic(), DragonElement.FIRE), 1F, "dano comum");
        h.succeed();
    }

    /** As espadas de osso dão o bônus contra quem o elemento delas vence, as do Ice and Fire inclusive. */
    @GameTest(template = "arena", timeoutTicks = 20)
    public static void boneSwordsFollowTheCycle(GameTestHelper h) {
        assertNear(h, ElementCycleEvents.swordBonus(new ItemStack(PDItems.DRAGONBONE_SWORD_WATER.get()), DragonElement.FIRE), 8F, "espada de água contra fogo");
        assertNear(h, ElementCycleEvents.swordBonus(new ItemStack(PDItems.DRAGONBONE_SWORD_POISON.get()), DragonElement.LIGHTNING), 8F, "espada de veneno contra raio");
        assertNear(h, ElementCycleEvents.swordBonus(new ItemStack(IafItemRegistry.DRAGONBONE_SWORD_FIRE.get()), DragonElement.SCULK), 8F, "espada de fogo contra sculk");
        assertNear(h, ElementCycleEvents.swordBonus(new ItemStack(IafItemRegistry.DRAGONBONE_SWORD_LIGHTNING.get()), DragonElement.WATER), 4F, "espada de raio contra água");
        assertNear(h, ElementCycleEvents.swordBonus(new ItemStack(PDItems.DRAGONBONE_SWORD_SCULK.get()), DragonElement.FIRE), 0F, "espada de sculk contra fogo");
        h.succeed();
    }

    /** Um dragão de fogo de verdade leva mais do jato de água do que um de sculk (neutro), com a mesma armadura. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void waterJetHurtsFireDragonsMore(GameTestHelper h) {
        EntityDragonBase fire = IafEntityRegistry.FIRE_DRAGON.get().create(h.getLevel());
        EntityDragonBase sculk = PDEntities.SCULK_DRAGON.get().create(h.getLevel());
        float[] lost = new float[2];
        int i = 0;
        for (EntityDragonBase d : new EntityDragonBase[]{fire, sculk}) {
            d.growDragon(40);
            d.setNoAi(true);
            Vec3 p = h.absoluteVec(new Vec3(3.5 + i * 8, 2, 8.5));
            d.moveTo(p.x, p.y, p.z, 0, 0);
            h.getLevel().addFreshEntity(d);
            float before = d.getHealth();
            d.hurt(PDDamageTypes.source(h.getLevel(), PDDamageTypes.DRAGON_WATER), 10F);
            lost[i++] = before - d.getHealth();
        }
        h.assertTrue(lost[0] > lost[1] * 1.3F, "o fogo deveria levar mais: fogo " + lost[0] + ", sculk " + lost[1]);
        h.succeed();
    }

    /** Encharcado: raio dói 50% a mais, o fogo apaga e não pega. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void soakedConductsLightning(GameTestHelper h) {
        Pig wet = h.spawn(EntityType.PIG, new BlockPos(4, 2, 8));
        Pig dry = h.spawn(EntityType.PIG, new BlockPos(12, 2, 8));
        wet.setNoAi(true);
        dry.setNoAi(true);
        Pig burning = h.spawn(EntityType.PIG, new BlockPos(8, 2, 12));
        burning.setNoAi(true);
        wet.addEffect(new MobEffectInstance(PDEffects.SOAKED.get(), 200));
        burning.addEffect(new MobEffectInstance(PDEffects.SOAKED.get(), 200));
        burning.setSecondsOnFire(10);
        h.runAfterDelay(2, () -> {
            h.assertTrue(!burning.isOnFire(), "Encharcado deveria apagar o fogo");
            wet.invulnerableTime = 0;
            dry.invulnerableTime = 0;
            DamageSource bolt = PDDamageTypes.source(h.getLevel(), IafDamageRegistry.DRAGON_LIGHTNING_TYPE);
            wet.hurt(bolt, 4F);
            dry.hurt(bolt, 4F);
            float wetLost = wet.getMaxHealth() - wet.getHealth();
            float dryLost = dry.getMaxHealth() - dry.getHealth();
            assertNear(h, wetLost, dryLost * ElementCycleEvents.SOAKED_LIGHTNING, "raio em encharcado");
            h.succeed();
        });
    }

    /** O jato apaga fogo e fogueira e endurece lava (fonte vira obsidiana). */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void waterJetDousesFireAndLava(GameTestHelper h) {
        BlockPos fire = new BlockPos(7, 2, 8);
        BlockPos lava = new BlockPos(9, 2, 8);
        BlockPos camp = new BlockPos(8, 2, 9);
        h.setBlock(fire.below(), Blocks.NETHERRACK);
        h.setBlock(fire, Blocks.FIRE);
        h.setBlock(lava, Blocks.LAVA);
        h.setBlock(camp, Blocks.CAMPFIRE);
        EntityWaterDragon d = PDEntities.WATER_DRAGON.get().create(h.getLevel());
        d.growDragon(40);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(3.5, 2, 3.5));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        h.runAfterDelay(2, () -> {
            WaterBreathEffects.douse(h.getLevel(), d, h.absolutePos(new BlockPos(8, 2, 8)), 2);
            h.assertBlockNotPresent(Blocks.FIRE, fire);
            h.assertBlockPresent(Blocks.OBSIDIAN, lava);
            h.assertTrue(!h.getBlockState(camp).getValue(net.minecraft.world.level.block.CampfireBlock.LIT), "a fogueira continuou acesa");
            h.succeed();
        });
    }

    /** O jato empurra na direção em que sai. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void waterJetPushes(GameTestHelper h) {
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(8, 2, 10));
        pig.setNoAi(true);
        EntityWaterDragon d = PDEntities.WATER_DRAGON.get().create(h.getLevel());
        d.growDragon(60);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(8.5, 2, 2.5));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        h.runAfterDelay(2, () -> {
            double z = pig.getZ();
            for (int k = 0; k < 4; k++) {
                WaterBreathEffects.breathImpact(h.getLevel(), pig.position().add(0, 0.4, 0), d);
            }
            h.assertTrue(pig.getDeltaMovement().z > 0.1D, "o jato deveria empurrar para longe do dragão: " + pig.getDeltaMovement());
            h.succeed();
        });
    }

    /** O dragão de água respira embaixo d'água, entra em modo de nado e não é levado pela correnteza. */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void waterDragonSwims(GameTestHelper h) {
        for (BlockPos q : BlockPos.betweenClosed(new BlockPos(2, 2, 2), new BlockPos(13, 6, 13))) {
            h.setBlock(q, Blocks.WATER);
        }
        EntityWaterDragon d = PDEntities.WATER_DRAGON.get().create(h.getLevel());
        d.growDragon(20);
        // sem IA: um dragão selvagem decola ou caça o que houver nas arenas vizinhas; o nado é decidido no aiStep do próprio
        // dragão, que roda assim mesmo
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(8, 3, 8));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        h.runAfterDelay(30, () -> {
            h.assertTrue(d.canBreatheUnderwater() && !d.isPushedByFluid(), "deveria respirar e não ser levado pela água");
            h.assertTrue(d.isSwimming(), "deveria estar nadando: água " + d.isInWater() + ", pairando " + d.isHovering() + ", voando "
                    + d.isFlying() + ", dormindo " + d.isSleeping() + ", y " + (d.getY() - h.absolutePos(BlockPos.ZERO).getY()));
            h.assertTrue(d.getAirSupply() == d.getMaxAirSupply(), "perdeu ar embaixo d'água");
            h.succeed();
        });
    }

    private static void assertNear(GameTestHelper h, float got, float want, String what) {
        h.assertTrue(Math.abs(got - want) < 0.01F, what + ": esperado " + want + ", veio " + got);
    }
}
