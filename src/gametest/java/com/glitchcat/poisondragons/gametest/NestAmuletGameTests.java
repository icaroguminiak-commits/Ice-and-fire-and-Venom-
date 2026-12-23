package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.amulet.ItemNestAmulet;
import com.glitchcat.poisondragons.amulet.NestAmuletEvents;
import com.glitchcat.poisondragons.amulet.NestTracker;
import com.glitchcat.poisondragons.entity.EntityEndDragon;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/** O Amuleto Farejador: segunda mão, slot de colar do Curios, contorno e o que conta como ninho de nível 5. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class NestAmuletGameTests {
    private static EntityEndDragon dragon(GameTestHelper h, int age) {
        EntityEndDragon d = PDEntities.END_DRAGON.get().create(h.getLevel());
        d.growDragon(age);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(8.5, 2, 8.5));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    private static Player player(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        player.setPos(h.absoluteVec(new Vec3(3.5, 2, 3.5)));
        return player;
    }

    private static ItemStack amulet() {
        return new ItemStack(PDItems.WYRMSEEKER_AMULET.get());
    }

    @GameTest(template = "arena", timeoutTicks = 60, batch = "amulet1")
    public static void amuletInOffhandOutlinesElderDragon(GameTestHelper h) {
        EntityDragonBase d = dragon(h, 110);
        Player bare = player(h), wearer = player(h);
        wearer.setItemInHand(InteractionHand.OFF_HAND, amulet());
        h.runAfterDelay(3, () -> {
            h.assertTrue(NestAmuletEvents.sense(bare) == null && !d.hasEffect(MobEffects.GLOWING), "sem amuleto não deveria sentir nada");
            NestTracker.Found found = NestAmuletEvents.sense(wearer);
            h.assertTrue(found != null && found.dragon() == d, "não sentiu o dragão: " + found);
            h.assertTrue(d.hasEffect(MobEffects.GLOWING) && d.getEffect(MobEffects.GLOWING).getDuration() == NestAmuletEvents.GLOW_TICKS, "sem o contorno de 5 segundos");
            d.discard();
            h.assertTrue(NestTracker.of(h.getLevel()).nearest(h.getLevel(), wearer.position(), 12.0D) == null, "continuou sentindo um dragão que não existe mais");
            h.succeed();
        });
    }

    /** No slot de colar do Curios funciona igual. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "amulet2")
    public static void amuletWorksInCuriosNecklaceSlot(GameTestHelper h) {
        EntityDragonBase d = dragon(h, 110);
        Player wearer = player(h);
        h.runAfterDelay(3, () -> {
            ICuriosItemHandler curios = CuriosApi.getCuriosInventory(wearer).resolve().orElse(null);
            h.assertTrue(curios != null && curios.getCurios().containsKey("necklace"), "o jogador não tem o slot de colar");
            h.assertTrue(CuriosApi.getItemStackSlots(amulet(), h.getLevel()).containsKey("necklace"), "o amuleto não cabe no slot de colar");
            curios.setEquippedCurio("necklace", 0, amulet());
            h.assertTrue(!ItemNestAmulet.worn(wearer).isEmpty(), "o amuleto no colar não foi visto");
            NestTracker.Found found = NestAmuletEvents.sense(wearer);
            h.assertTrue(found != null && found.dragon() == d && d.hasEffect(MobEffects.GLOWING), "no colar não funcionou: " + found);
            d.discard();
            h.succeed();
        });
    }

    /** Dragão jovem ou domado não conta. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "amulet3")
    public static void amuletIgnoresYoungAndTamed(GameTestHelper h) {
        EntityDragonBase young = dragon(h, 60), pet = dragon(h, 110);
        Player wearer = player(h);
        h.runAfterDelay(3, () -> {
            pet.setTame(true);
            h.assertTrue(NestTracker.of(h.getLevel()).nearest(h.getLevel(), wearer.position(), 12.0D) == null, "sentiu um dragão jovem ou domado");
            h.assertTrue(NestAmuletEvents.interval(5, 256) < NestAmuletEvents.interval(100, 256)
                    && NestAmuletEvents.interval(100, 256) < NestAmuletEvents.interval(256, 256), "o tinido deveria acelerar de perto");
            young.discard();
            pet.discard();
            h.succeed();
        });
    }
}
