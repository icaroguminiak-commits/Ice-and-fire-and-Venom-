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
            h.assertTrue(NestTracker.of(h.getLevel()).nearest(h.getLevel(), wearer.position(), 12.0D, NestTracker.STAGE) == null, "continuou sentindo um dragão que não existe mais");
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
            h.assertTrue(NestTracker.of(h.getLevel()).nearest(h.getLevel(), wearer.position(), 12.0D, NestTracker.STAGE) == null, "sentiu um dragão jovem ou domado");
            h.assertTrue(NestAmuletEvents.interval(5, 256) < NestAmuletEvents.interval(100, 256)
                    && NestAmuletEvents.interval(100, 256) < NestAmuletEvents.interval(256, 256), "o tinido deveria acelerar de perto");
            young.discard();
            pet.discard();
            h.succeed();
        });
    }

    /** O maior sente o estágio 4, que o comum ignora; com os dois equipados, vale o maior. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "amulet4")
    public static void greaterAmuletSensesStageFour(GameTestHelper h) {
        EntityDragonBase d = dragon(h, 80);
        Player common = player(h), wearer = player(h);
        common.setItemInHand(InteractionHand.OFF_HAND, amulet());
        wearer.setItemInHand(InteractionHand.OFF_HAND, amulet());
        h.runAfterDelay(3, () -> {
            h.assertTrue(d.getDragonStage() == 4, "o dragão deveria ser de estágio 4");
            h.assertTrue(NestAmuletEvents.sense(common) == null, "o amuleto comum sentiu um dragão de estágio 4");
            ICuriosItemHandler curios = CuriosApi.getCuriosInventory(wearer).resolve().orElseThrow();
            h.assertTrue(CuriosApi.getItemStackSlots(greater(), h.getLevel()).containsKey("necklace"), "o amuleto maior não cabe no slot de colar");
            curios.setEquippedCurio("necklace", 0, greater());
            h.assertTrue(ItemNestAmulet.isGreater(ItemNestAmulet.worn(wearer)), "com os dois, deveria valer o maior");
            NestTracker.Found found = NestAmuletEvents.sense(wearer);
            h.assertTrue(found != null && found.dragon() == d, "o maior não sentiu o dragão de estágio 4: " + found);
            // anotado com o estágio, e de volta igual depois de salvo
            var saved = NestTracker.of(h.getLevel()).save(new net.minecraft.nbt.CompoundTag());
            h.assertTrue(saved.getList("nests", 10).stream().anyMatch(t -> ((net.minecraft.nbt.CompoundTag) t).getInt("stage") == 4), "o estágio não foi salvo");
            d.discard();
            h.succeed();
        });
    }

    private static ItemStack greater() {
        return new ItemStack(PDItems.GREATER_WYRMSEEKER_AMULET.get());
    }

    /** Todos os sete têm ninho de superfície: um dragão de estágio 3 do tipo certo, com tesouro e baú do tipo certo por perto. */
    @GameTest(template = "arena", timeoutTicks = 400, batch = "roosts")
    public static void everyDragonHasSurfaceRoost(GameTestHelper h) {
        String[] ids = {"poison", "sculk", "water", "bacteria", "ghost", "wind", "end"};
        var level = h.getLevel();
        for (int i = 0; i < ids.length; i++) {
            net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(20008 + i * 80, 0, 20008);
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
                    level.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
                }
            }
        }
        h.runAfterDelay(20, () -> {
            for (int i = 0; i < ids.length; i++) {
                net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(20008 + i * 80, 0, 20008);
                var feature = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE).get(PoisonDragons.id(ids[i] + "_dragon_roost"));
            h.assertTrue(feature != null && feature.place(level, level.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(5 + i), at), "o ninho não nasceu: " + ids[i]);
            }
        });
        h.runAfterDelay(40, () -> {
          for (int i = 0; i < ids.length; i++) {
            net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(20008 + i * 80, 0, 20008);
            var found = level.getEntitiesOfClass(EntityDragonBase.class, new net.minecraft.world.phys.AABB(at).inflate(6, 0, 6).expandTowards(0, 300, 0), d -> d.getDragonStage() == 3 && d.isAlive());
            h.assertTrue(found.size() == 1 && found.get(0).getDragonStage() == 3 && net.minecraft.world.entity.EntityType.getKey(found.get(0).getType()).getPath().equals(ids[i] + "_dragon"),
                    ids[i] + ": " + found);
            int piles = 0, chests = 0;
            for (var pos : net.minecraft.core.BlockPos.betweenClosed(found.get(0).blockPosition().offset(-18, -5, -18), found.get(0).blockPosition().offset(18, 6, 18))) {
                var state = level.getBlockState(pos);
                piles += state.getBlock() instanceof com.github.alexthe666.iceandfire.block.BlockGoldPile ? 1 : 0;
                if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                    String table = chest.saveWithoutMetadata().getString("LootTable");
                    if (!table.startsWith("poisondragons:")) {
                        continue; // o terreno daqui é de verdade: pode haver um ninho do Ice and Fire ao lado
                    }
                    chests++;
                    h.assertTrue(table.equals("poisondragons:chests/" + ids[i] + "_dragon_roost") && level.getServer().getLootData().getLootTable(new net.minecraft.resources.ResourceLocation(table))
                            != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "baú errado em " + ids[i] + ": " + table);
                }
            }
            h.assertTrue(piles > 10, ids[i] + " sem tesouro: " + piles + " pilhas, " + chests + " baús");
            found.forEach(net.minecraft.world.entity.Entity::discard);
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, false);
                }
            }
          }
          h.succeed();
        });
    }
}
