package com.glitchcat.poisondragons.gametest;

import java.util.ArrayList;
import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.gametest.framework.BeforeBatch;
import com.mojang.authlib.GameProfile;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.bond.AffectionBrain;
import com.glitchcat.poisondragons.bond.BondEvents;
import com.glitchcat.poisondragons.bond.BondPerk;
import com.glitchcat.poisondragons.bond.DragonAdoption;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.glitchcat.poisondragons.bond.ItemAdoptionPapers;
import com.glitchcat.poisondragons.bond.Quirk;
import com.glitchcat.poisondragons.bond.QuirkBrain;
import com.glitchcat.poisondragons.bond.DragonGifts;
import com.glitchcat.poisondragons.bond.Gesture;
import com.glitchcat.poisondragons.bond.Personality;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.GeneSampling;
import com.glitchcat.poisondragons.genetics.Temperament;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import com.glitchcat.poisondragons.item.ItemGeneSyringe;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Testes da amizade com os dragões, dos bônus, das personalidades, dos carinhos e da seringa de genes. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class BondGameTests {
    /** Os lotes anteriores deixam dragões e monstros soltos, que entram na frente (ou atiram) e atrapalham quem tem de andar até o dono. */
    @BeforeBatch(batch = "carinho")
    public static void clearBeforeAffection(ServerLevel level) {
        clearMobs(level);
    }

    @BeforeBatch(batch = "noite")
    public static void clearBeforeNight(ServerLevel level) {
        clearMobs(level);
    }

    @BeforeBatch(batch = "aninhado1")
    public static void clearBeforeCuddle(ServerLevel level) {
        clearMobs(level);
    }

    @BeforeBatch(batch = "aninhado2")
    public static void clearBeforeCarry(ServerLevel level) {
        clearMobs(level);
    }

    @BeforeBatch(batch = "aninhado3")
    public static void clearBeforeRefusal(ServerLevel level) {
        clearMobs(level);
    }

    static void clearMobs(ServerLevel level) {
        List<Mob> left = new ArrayList<>();
        level.getAllEntities().forEach(e -> {
            if (e instanceof Mob mob) {
                left.add(mob);
            }
        });
        left.forEach(Mob::discard);
    }


    private static EntityDragonBase dragon(GameTestHelper h, EntityType<? extends EntityDragonBase> type, double x, double z, int age, boolean ai) {
        EntityDragonBase d = type.create(h.getLevel());
        d.setVariant(0);
        d.setGender(true);
        d.growDragon(age);
        d.setNoAi(!ai);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    private static EntityDragonBase friend(GameTestHelper h, EntityType<? extends EntityDragonBase> type, double x, double z, int age, boolean ai, Player owner, float friendship) {
        EntityDragonBase d = dragon(h, type, x, z, age, ai);
        d.tame(owner);
        DragonBond.of(d).add(0.01F); // anota quem é o dono
        DragonBond.of(d).set(friendship);
        return d;
    }

    /**
     * Um jogador que está mesmo no mundo: o dragão só acha o dono na lista de jogadores do nível. O do próprio GameTest não
     * serve, porque a conexão dele não tem canal e o Forge não a aceita.
     */
    private static ServerPlayer owner(GameTestHelper h, double x, double z) {
        ServerPlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "pd-teste"));
        p.setGameMode(GameType.SURVIVAL);
        put(p, h.absoluteVec(new Vec3(x, 2, z)), 0F, 0F);
        h.getLevel().addNewPlayer(p);
        return p;
    }

    private static void put(ServerPlayer p, Vec3 at, float yaw, float pitch) {
        p.moveTo(at.x, at.y, at.z, yaw, pitch);
        p.setYHeadRot(yaw);
    }

    private static void put(EntityDragonBase d, Vec3 at) {
        d.setDeltaMovement(Vec3.ZERO);
        d.setPos(at.x, at.y, at.z);
    }

    private static void leave(ServerPlayer p) {
        p.serverLevel().removePlayerImmediately(p, Entity.RemovalReason.DISCARDED);
    }

    private static void hit(Cow cow, DamageSource source, float amount) {
        cow.setHealth(cow.getMaxHealth());
        cow.invulnerableTime = 0;
        cow.hurt(source, amount);
    }

    // ------------------------------------------------------------------------------------------------ amizade

    /** Carinho conta uma vez por minuto, comida soma, apanhar tira e magoa; fica no save; dono novo começa do início. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void friendshipGrowsFallsAndIsSaved(GameTestHelper h) {
        ServerPlayer owner = owner(h, 8.5, 5.5);
        EntityDragonBase d = friend(h, PDEntities.WATER_DRAGON.get(), 8.5, 9.5, 30, false, owner, 40F);
        DragonBond bond = DragonBond.of(d);
        BondEvents.pet(owner, d, false, ItemStack.EMPTY);
        float once = bond.friendship();
        h.assertTrue(once > 41F && once < 43F, "carinho deveria somar perto de 2: " + once);
        BondEvents.pet(owner, d, false, ItemStack.EMPTY);
        h.assertTrue(bond.friendship() == once, "o segundo carinho no mesmo minuto não deveria contar");
        d.eatFoodBonus(new ItemStack(Items.BEEF));
        float fed = bond.friendship();
        h.assertTrue(fed > once + 1F, "comida deveria somar: " + fed);

        d.invulnerableTime = 0;
        d.hurt(h.getLevel().damageSources().playerAttack(owner), 2F);
        h.assertTrue(Math.abs(bond.friendship() - (fed + BondEvents.HIT)) < 0.01F, "bater no dragão deveria tirar 8: " + bond.friendship());
        h.assertTrue(bond.brain().sulking(), "o dragão deveria ficar magoado");

        CompoundTag saved = new CompoundTag();
        d.saveWithoutId(saved);
        EntityDragonBase copy = PDEntities.WATER_DRAGON.get().create(h.getLevel());
        copy.load(saved);
        h.assertTrue(Math.abs(DragonBond.of(copy).friendship() - bond.friendship()) < 0.01F, "a amizade não foi salva com o dragão");
        copy.setOwnerUUID(UUID.randomUUID());
        DragonBond.of(copy).add(0.01F);
        h.assertTrue(DragonBond.of(copy).friendship() < 15F, "com outro dono a amizade deveria recomeçar: " + DragonBond.of(copy).friendship());
        leave(owner);
        h.succeed();
    }

    /** O clique de mão vazia na cabeça é carinho; no corpo, segue para o Ice and Fire. O pincel vale em qualquer parte. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void emptyHandOnHeadPets(GameTestHelper h) {
        ServerPlayer owner = owner(h, 8.5, 12.5);
        EntityDragonBase d = friend(h, PDEntities.BACTERIA_DRAGON.get(), 8.5, 5.5, 80, false, owner, 40F);
        DragonBond bond = DragonBond.of(d);
        h.runAfterDelay(3, () -> {
            d.setYRot(0F);
            Vec3 head = d.getHeadPosition();
            put(owner, new Vec3(head.x, head.y - owner.getEyeHeight() + 0.1, head.z + 4), 180F, 0F);
            h.assertTrue(ForgeHooks.onInteractEntity(owner, d, InteractionHand.MAIN_HAND) != null, "a mão vazia na cabeça deveria virar carinho");
            float petted = bond.friendship();
            h.assertTrue(petted > 41F, "o carinho não contou: " + petted);
            put(owner, new Vec3(head.x, head.y - owner.getEyeHeight() + 0.1, head.z + 4), 140F, 0F); // olhando 40 graus para o lado
            h.assertTrue(ForgeHooks.onInteractEntity(owner, d, InteractionHand.MAIN_HAND) == null, "fora da cabeça, o clique é do Ice and Fire");
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BRUSH));
            h.assertTrue(ForgeHooks.onInteractEntity(owner, d, InteractionHand.MAIN_HAND) != null, "o pincel deveria escovar");
            h.assertTrue(bond.friendship() > petted + 2F, "escovar não contou: " + bond.friendship());
            leave(owner);
            h.succeed();
        });
    }

    // ------------------------------------------------------------------------------------------------ bônus

    /** Os bônus certos (sem sorteio) valem em 100% e não em 99%. */
    @GameTest(template = "arena", timeoutTicks = 80)
    public static void perksOnlyWithFullFriendship(GameTestHelper h) {
        Player owner = h.makeMockPlayer();
        Cow cow = h.spawn(EntityType.COW, new BlockPos(2, 2, 2));
        cow.setNoAi(true);
        var sources = h.getLevel().damageSources();

        EntityDragonBase bacteria = friend(h, PDEntities.BACTERIA_DRAGON.get(), 4.5, 12.5, 30, false, owner, 99F);
        bacteria.setHealth(30F);
        hit(cow, sources.mobAttack(bacteria), 8F);
        h.assertTrue(bacteria.getHealth() == 30F, "com 99% não deveria roubar vida");
        DragonBond.of(bacteria).set(100F);
        hit(cow, sources.mobAttack(bacteria), 8F);
        h.assertTrue(Math.abs(bacteria.getHealth() - 30.2F) < 0.01F, "roubo de vida de 2,5%: " + bacteria.getHealth());

        EntityDragonBase water = friend(h, PDEntities.WATER_DRAGON.get(), 8.5, 12.5, 30, false, owner, 100F);
        water.setHealth(30F);
        water.heal(10F);
        h.assertTrue(Math.abs(water.getHealth() - 40.5F) < 0.01F, "regeneração 5% maior: " + water.getHealth());

        EntityDragonBase ice = friend(h, IafEntityRegistry.ICE_DRAGON.get(), 12.5, 12.5, 30, false, owner, 99F);
        float full = loss(ice, sources.magic());
        DragonBond.of(ice).set(100F);
        float less = loss(ice, sources.magic());
        h.assertTrue(full > 0F && Math.abs(less / full - 0.95F) < 0.01F, "5% menos dano: " + less + " de " + full);

        EntityDragonBase sculk = friend(h, PDEntities.SCULK_DRAGON.get(), 4.5, 6.5, 30, false, owner, 100F);
        boolean dark = h.getLevel().getMaxLocalRawBrightness(sculk.blockPosition()) < 8;
        hit(cow, sources.mobAttack(sculk), 5F);
        float took = cow.getMaxHealth() - cow.getHealth();
        h.assertTrue(Math.abs(took - (dark ? 5.5F : 5F)) < 0.01F, "dano no escuro (" + dark + "): " + took);

        EntityDragonBase lightning = friend(h, IafEntityRegistry.LIGHTNING_DRAGON.get(), 12.5, 6.5, 30, false, owner, 100F);
        h.runAfterDelay(30, () -> {
            boolean fast = lightning.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().stream().anyMatch(m -> m.getName().equals("pd_friendship_speed"));
            h.assertTrue(fast, "o dragão de raio deveria ficar mais rápido");
            h.succeed();
        });
    }

    private static float loss(EntityDragonBase d, DamageSource source) {
        d.setHealth(d.getMaxHealth());
        d.invulnerableTime = 0;
        d.hurt(source, 10F);
        return d.getMaxHealth() - d.getHealth();
    }

    /** Os bônus de sorteio, por amostragem: 10% de crítico, 10% de veneno e 5% de esquiva. */
    @GameTest(template = "arena", timeoutTicks = 80)
    public static void luckyPerksHappenAtTheRightRate(GameTestHelper h) {
        ServerPlayer owner = owner(h, 8.5, 8.5);
        Cow cow = h.spawn(EntityType.COW, new BlockPos(2, 2, 2));
        cow.setNoAi(true);
        var sources = h.getLevel().damageSources();
        EntityDragonBase fire = friend(h, IafEntityRegistry.FIRE_DRAGON.get(), 4.5, 12.5, 30, false, owner, 100F);
        EntityDragonBase poison = friend(h, PDEntities.POISON_DRAGON.get(), 8.5, 12.5, 30, false, owner, 100F);
        EntityDragonBase ghost = friend(h, PDEntities.GHOST_DRAGON.get(), 12.5, 12.5, 30, false, owner, 100F);
        cow.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        hit(cow, sources.mobAttack(poison), 4F);
        h.assertTrue(Math.abs(cow.getMaxHealth() - cow.getHealth() - 4.2F) < 0.01F, "5% mais dano no envenenado: " + (cow.getMaxHealth() - cow.getHealth()));
        // o dono perto dos três amigos ganha os três bônus; o dragão concede uma vez por segundo
        h.runAfterDelay(30, () -> {
            int n = 800, crits = 0, venoms = 0, dodges = 0;
            for (int i = 0; i < n; i++) {
                cow.removeAllEffects();
                hit(cow, sources.mobAttack(fire), 2F);
                crits += cow.getMaxHealth() - cow.getHealth() > 2.5F ? 1 : 0;
                cow.removeAllEffects();
                hit(cow, sources.playerAttack(owner), 1F);
                venoms += cow.hasEffect(PDEffects.DRAGON_VENOM.get()) ? 1 : 0;
                ghost.setHealth(ghost.getMaxHealth());
                ghost.invulnerableTime = 0;
                dodges += ghost.hurt(sources.mobAttack(cow), 5F) ? 0 : 1;
            }
            leave(owner);
            h.assertTrue(crits > n * 0.06 && crits < n * 0.145, "críticos do dragão de fogo: " + crits + " de " + n);
            h.assertTrue(venoms > n * 0.06 && venoms < n * 0.145, "venenos do dono: " + venoms + " de " + n);
            h.assertTrue(dodges > n * 0.02 && dodges < n * 0.09, "esquivas do dragão fantasma: " + dodges + " de " + n);
            h.succeed();
        });
    }

    // ------------------------------------------------------------------------------------------------ personalidade

    /** Procedural, estável e hereditária: muda de dragão para dragão, não muda para o mesmo, e segue os genes. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void personalitiesAreProceduralAndStable(GameTestHelper h) {
        RandomSource r = RandomSource.create(77);
        Set<Gesture> favorites = EnumSet.noneOf(Gesture.class);
        Set<Temperament> moods = EnumSet.noneOf(Temperament.class);
        Set<List<String>> words = new java.util.HashSet<>();
        for (BondPerk species : BondPerk.values()) {
            for (int i = 0; i < 60; i++) {
                DragonGenome g = WildGenomes.create(species.type, i % 4, r);
                Personality p = g.personality();
                favorites.add(p.favorite());
                moods.add(p.mood());
                words.add(p.words());
                Personality again = DragonGenome.fromTag(g.save()).personality();
                h.assertTrue(again.favorite() == p.favorite() && java.util.Arrays.equals(again.traits(), p.traits()), "a personalidade mudou ao salvar");
            }
        }
        h.assertTrue(favorites.size() == 7, "jeitos de mostrar carinho que apareceram: " + favorites);
        h.assertTrue(moods.size() == Temperament.values().length, "temperamentos que apareceram: " + moods);
        h.assertTrue(words.size() > 40, "poucas personalidades diferentes: " + words.size());

        DragonGenome g = WildGenomes.create("water", 0, r);
        g.temperament[0] = g.temperament[1] = Temperament.NEEDY;
        g.invalidate();
        float needy = g.personality().affection();
        g.temperament[0] = g.temperament[1] = Temperament.GRUMPY;
        g.invalidate();
        h.assertTrue(needy > g.personality().affection() + 0.5F, "o carente deveria ser bem mais apegado que o rabugento");
        h.succeed();
    }

    /** Toda espécie tem presentes, e nenhuma tabela aponta para item que não existe. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void everySpeciesHasGifts(GameTestHelper h) {
        EntityDragonBase d = dragon(h, PDEntities.GHOST_DRAGON.get(), 8.5, 8.5, 30, false);
        for (BondPerk species : BondPerk.values()) {
            var table = h.getLevel().getServer().getLootData().getLootTable(DragonGifts.table(species.type));
            h.assertTrue(table != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "sem presentes: " + species.type);
        }
        for (int i = 0; i < 40; i++) {
            h.assertFalse(DragonGifts.roll(d, 100F).isEmpty(), "presente vazio");
        }
        h.succeed();
    }

    // ------------------------------------------------------------------------------------------------ manias

    /** Põe no dragão um genoma cuja mania principal é a pedida (a do temperamento, com a semente que servir). */
    private static void force(EntityDragonBase d, Quirk quirk, Temperament mood) {
        DragonGenome g = com.glitchcat.poisondragons.genetics.DragonGenetics.getOrCreate(d);
        g.temperament[0] = g.temperament[1] = mood;
        for (long s = 1; s < 5000; s++) {
            g.seed = s;
            g.invalidate();
            List<Quirk> quirks = g.personality().quirks();
            if (quirk == Quirk.CUDDLER ? quirks.contains(quirk) && (quirks.contains(Quirk.HOMESICK) || quirks.contains(Quirk.COMPANION)) : quirks.equals(List.of(quirk))) {
                return;
            }
        }
        throw new net.minecraft.gametest.framework.GameTestAssertException("nenhuma semente deu a mania " + quirk);
    }

    /** Toda mania existe em toda espécie, não muda ao salvar, nunca se contradiz, e segue o temperamento. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void quirksAreStableAndFollowGenes(GameTestHelper h) {
        RandomSource r = RandomSource.create(5);
        for (BondPerk species : BondPerk.values()) {
            Set<Quirk> seen = EnumSet.noneOf(Quirk.class);
            for (int i = 0; i < 400; i++) {
                DragonGenome g = WildGenomes.create(species.type, i % 4, r);
                List<Quirk> quirks = g.personality().quirks();
                seen.addAll(quirks);
                h.assertTrue(quirks.size() == 1 || quirks.size() == 2 && quirks.get(0) != quirks.get(1), "manias demais: " + quirks);
                h.assertTrue(quirks.get(0) != Quirk.CUDDLER, "o aninhado só vem como segunda mania");
                h.assertFalse(quirks.contains(Quirk.SHY) && quirks.contains(Quirk.TERRITORIAL), "tímido e territorialista ao mesmo tempo");
                h.assertTrue(quirks.equals(DragonGenome.fromTag(g.save()).personality().quirks()), "a mania mudou ao salvar");
            }
            h.assertTrue(seen.size() == Quirk.values().length, species.type + " só mostrou " + seen);
        }
        int shy = 0;
        for (int i = 0; i < 200; i++) {
            DragonGenome g = WildGenomes.create("water", 0, r);
            g.temperament[0] = g.temperament[1] = Temperament.TIMID;
            g.invalidate();
            shy += g.personality().has(Quirk.SHY) ? 1 : 0;
        }
        h.assertTrue(shy > 160, "tímidos de dois alelos com a mania: " + shy + " de 200");
        h.succeed();
    }

    /** O ninho sai em chão natural e plano, a até 125 blocos da cama, vira o lar dele, e nada construído é trocado. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void nesterBuildsNearTheBed(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer owner = owner(h, 2.5, 2.5);
        EntityDragonBase d = friend(h, PDEntities.WATER_DRAGON.get(), 8.5, 8.5, 60, false, owner, 50F);
        BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, h.absolutePos(new BlockPos(8, 2, 8)));
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                level.setBlockAndUpdate(top.offset(x, -1, z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState());
                for (int y = 0; y < 8; y++) {
                    level.setBlockAndUpdate(top.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()); // o terreno em volta pode ter morro ou árvore
                }
            }
        }
        QuirkBrain q = DragonBond.of(d).quirks();
        h.assertTrue(q.fitNest(level, top, top.offset(126, 0, 0)) == null, "a mais de 125 blocos da cama não pode");
        h.assertTrue(q.fitNest(level, top, top.offset(4, 0, 0)) == null, "em cima da cama também não");
        h.assertTrue(top.equals(q.fitNest(level, top, top.offset(100, 0, 0))), "este lugar deveria servir");
        level.setBlockAndUpdate(top.offset(1, -1, 0), net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState());
        h.assertTrue(q.fitNest(level, top, top.offset(100, 0, 0)) == null, "em cima de obra de jogador não pode");
        level.setBlockAndUpdate(top.offset(1, -1, 0), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState());

        CompoundTag tag = d.getPersistentData().getCompound("PoisonDragonsBond");
        tag.putLong("Nest", top.asLong());
        q.load(tag);
        level.setBlockAndUpdate(top.offset(-1, -1, 0), net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState());
        q.buildNest();
        var straw = com.github.alexthe666.iceandfire.block.IafBlockRegistry.NEST.get();
        h.assertTrue(level.getBlockState(top.below()).is(straw), "o meio deveria ser ninho");
        h.assertTrue(level.getBlockState(top.offset(-1, -1, 0)).is(net.minecraft.world.level.block.Blocks.OAK_PLANKS), "trocou um bloco construído");
        h.assertTrue(level.getBlockState(top).isAir(), "o meio tem de ficar livre para ele deitar");
        leave(owner);
        h.succeed();
    }

    /** O dorminhoco dorme de dia e acorda sozinho quando o cochilo acaba. */
    @GameTest(template = "arena", timeoutTicks = 260, batch = "carinho")
    public static void sleepyheadNapsByDay(GameTestHelper h) {
        h.getLevel().setDayTime(6000);
        ServerPlayer owner = owner(h, 8.5, 14.5);
        EntityDragonBase d = friend(h, PDEntities.WATER_DRAGON.get(), 8.5, 6.5, 30, true, owner, 10F);
        d.setCommand(0);
        h.runAfterDelay(20, () -> DragonBond.of(d).quirks().startNap(100));
        h.runAfterDelay(110, () -> h.assertTrue(d.isSleeping(), "deveria estar cochilando"));
        h.runAfterDelay(200, () -> {
            h.assertFalse(d.isSleeping(), "deveria ter acordado");
            leave(owner);
            h.succeed();
        });
    }

    /** O companheiro escolhe outro dragão do mesmo dono, nunca o de outra pessoa. */
    @GameTest(template = "arena", timeoutTicks = 200, batch = "carinho")
    public static void companionPicksAnotherOfYours(GameTestHelper h) {
        ServerPlayer owner = owner(h, 14.5, 14.5), other = owner(h, 1.5, 14.5);
        EntityDragonBase d = friend(h, PDEntities.WATER_DRAGON.get(), 4.5, 4.5, 30, true, owner, 10F);
        EntityDragonBase theirs = friend(h, PDEntities.WATER_DRAGON.get(), 6.5, 6.5, 30, false, other, 10F);
        EntityDragonBase mine = friend(h, PDEntities.GHOST_DRAGON.get(), 13.5, 8.5, 30, false, owner, 10F);
        d.setCommand(0);
        force(d, Quirk.COMPANION, Temperament.PLAYFUL);
        h.runAfterDelay(120, () -> {
            leave(owner);
            leave(other);
            h.assertTrue(mine.getUUID().equals(DragonBond.of(d).quirks().buddy()), "deveria ter escolhido o outro dragão do dono, e não " + theirs);
            h.succeed();
        });
    }

    /** O protetor ataca quem deixou o dono com metade da vida. */
    @GameTest(template = "arena", timeoutTicks = 300, batch = "carinho")
    public static void protectiveDragonDefendsWoundedOwner(GameTestHelper h) {
        ServerPlayer owner = owner(h, 8.5, 12.5);
        EntityDragonBase d = friend(h, PDEntities.WATER_DRAGON.get(), 8.5, 4.5, 40, true, owner, 30F);
        force(d, Quirk.PROTECTIVE, Temperament.JEALOUS);
        Mob cow = h.spawn(EntityType.COW, new BlockPos(3, 2, 12));
        cow.setNoAi(true);
        owner.setHealth(6F);
        owner.setLastHurtByMob(cow);
        h.runAfterDelay(50, () -> h.assertTrue(owner.hasEffect(MobEffects.DAMAGE_RESISTANCE), "o dono deveria estar protegido"));
        h.succeedWhen(() -> {
            h.assertTrue(!cow.isAlive() || cow.getLastHurtByMob() == d || cow.getHealth() < cow.getMaxHealth(), "deveria ter atacado quem o feriu: alvo " + d.getTarget() + ", gesto "
                    + DragonBond.of(d).brain().intent() + ", tarefa " + DragonBond.of(d).quirks().task() + ", dormindo " + d.isSleeping() + ", vaca " + h.relativeVec(cow.position())
                    + ", dragão " + h.relativeVec(d.position()) + ", vê " + d.getSensing().hasLineOfSight(cow));
            leave(owner);
        });
    }

    /** O tímido se afasta de estranho; do dono, não. */
    @GameTest(template = "arena", timeoutTicks = 160, batch = "carinho")
    public static void shyDragonHidesFromStrangers(GameTestHelper h) {
        ServerPlayer owner = owner(h, 8.5, 9.5);
        EntityDragonBase d = friend(h, PDEntities.WATER_DRAGON.get(), 8.5, 5.5, 30, true, owner, 10F);
        d.setCommand(0);
        force(d, Quirk.SHY, Temperament.TIMID);
        boolean[] hid = new boolean[2];
        ServerPlayer[] stranger = new ServerPlayer[1];
        h.onEachTick(() -> hid[stranger[0] == null ? 0 : 1] |= DragonBond.of(d).quirks().task() == QuirkBrain.Task.HIDE);
        h.runAfterDelay(50, () -> stranger[0] = owner(h, 5.5, 5.5));
        h.runAfterDelay(130, () -> {
            leave(owner);
            leave(stranger[0]);
            h.assertFalse(hid[0], "não deveria se esconder do dono");
            h.assertTrue(hid[1], "deveria se esconder do estranho");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------------------------------------ adoção

    /** Só com o termo assinado pelo dono, para o dragão certo, acima do estágio 1 e sem apego demais; a amizade recomeça. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void dragonCanBeGivenToAnotherPlayer(GameTestHelper h) {
        ServerPlayer from = owner(h, 4.5, 4.5), to = owner(h, 12.5, 4.5);
        EntityDragonBase baby = friend(h, PDEntities.WATER_DRAGON.get(), 3.5, 12.5, 5, false, from, 30F);
        EntityDragonBase loved = friend(h, PDEntities.WATER_DRAGON.get(), 12.5, 12.5, 30, false, from, 90F);
        EntityDragonBase d = friend(h, PDEntities.WATER_DRAGON.get(), 8.5, 8.5, 30, false, from, 40F);
        ItemStack papers = new ItemStack(com.glitchcat.poisondragons.registry.PDItems.ADOPTION_PAPERS.get());

        h.assertFalse(DragonAdoption.use(to, d, papers), "sem assinatura não pode");
        DragonAdoption.use(from, baby, papers);
        h.assertTrue(ItemAdoptionPapers.signed(papers) == null, "filhote de estágio 1 não pode ser dado");
        DragonAdoption.use(from, loved, papers);
        h.assertTrue(ItemAdoptionPapers.signed(papers) == null, "apegado demais não pode ser dado");
        DragonAdoption.use(from, d, papers);
        h.assertTrue(ItemAdoptionPapers.signed(papers) != null, "o dono deveria conseguir assinar");
        h.assertFalse(DragonAdoption.use(to, loved, papers), "o termo é de outro dragão");
        h.assertTrue(d.isOwnedBy(from), "assinar ainda não troca o dono");

        // a amizade subiu depois de assinar: já não aceita
        DragonBond.of(d).set(90F);
        h.assertFalse(DragonAdoption.use(to, d, papers), "ficou apegado depois da assinatura");
        DragonBond.of(d).set(40F);
        d.setOrderedToSit(true);
        to.setItemInHand(InteractionHand.MAIN_HAND, papers);
        h.assertTrue(ForgeHooks.onInteractEntity(to, d, InteractionHand.MAIN_HAND) != null, "o clique deveria aceitar o termo");
        h.assertTrue(d.isOwnedBy(to) && !d.isOwnedBy(from), "o dono deveria ter mudado");
        h.assertTrue(DragonBond.of(d).friendship() <= DragonBond.START, "a amizade deveria recomeçar: " + DragonBond.of(d).friendship());
        h.assertTrue(to.getMainHandItem().isEmpty() && !d.isOrderedToSit() && !d.hasHomePosition, "o termo se gasta e as ordens antigas somem");
        leave(from);
        leave(to);
        h.succeed();
    }

    // ------------------------------------------------------------------------------------------------ carinhos

    /** O dragão vai até o dono, faz o carinho e volta a ficar livre; a amizade cresce. */
    @GameTest(template = "arena", timeoutTicks = 500, batch = "carinho")
    public static void dragonWalksUpAndNuzzles(GameTestHelper h) {
        h.getLevel().setDayTime(6000);
        ServerPlayer owner = owner(h, 8.5, 13.5);
        EntityDragonBase d = friend(h, PDEntities.WATER_DRAGON.get(), 8.5, 3.5, 30, true, owner, 60F);
        DragonBond bond = DragonBond.of(d);
        boolean[] seen = new boolean[1];
        bond.brain().begin(Gesture.NUZZLE, owner, null);
        h.onEachTick(() -> {
            seen[0] |= bond.brain().gesture() == Gesture.NUZZLE;
            h.assertFalse(bond.brain().busy() && d.isAllowedToTriggerFlight(), "no meio do carinho, não pode levantar voo");
        });
        h.succeedWhen(() -> {
            h.assertTrue(seen[0], "não chegou a esfregar a cabeça; intenção " + bond.brain().intent() + ", distância " + d.distanceTo(owner));
            h.assertFalse(bond.brain().busy(), "não terminou");
            h.assertTrue(bond.friendship() > 60.5F, "um carinho completo deveria valer amizade: " + bond.friendship());
            leave(owner);
        });
    }

    @GameTest(template = "arena", timeoutTicks = 500, batch = "carinho")
    public static void dragonDeliversGift(GameTestHelper h) {
        h.getLevel().setDayTime(6000);
        ServerPlayer owner = owner(h, 8.5, 13.5);
        EntityDragonBase d = friend(h, PDEntities.BACTERIA_DRAGON.get(), 8.5, 4.5, 30, true, owner, 60F);
        DragonBond.of(d).brain().begin(Gesture.GIFT, owner, null);
        h.succeedWhen(() -> {
            boolean gift = !h.getLevel().getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(3)).isEmpty() || !owner.getInventory().isEmpty();
            h.assertTrue(gift, "o presente não chegou; gesto " + DragonBond.of(d).brain().intent() + ", distância " + d.distanceTo(owner));
            leave(owner);
        });
    }

    /** De guarda, ele não dorme e parte para cima do monstro que chega perto da cama. */
    @GameTest(template = "arena", timeoutTicks = 400, batch = "noite")
    public static void guardAttacksIntruder(GameTestHelper h) {
        ServerPlayer owner = owner(h, 8.5, 12.5);
        EntityDragonBase d = friend(h, PDEntities.SCULK_DRAGON.get(), 8.5, 8.5, 30, true, owner, 80F);
        BlockPos bed = h.absolutePos(new BlockPos(8, 2, 12));
        h.getLevel().setDayTime(18000);
        DragonBond.of(d).brain().begin(Gesture.GUARD, owner, bed);
        Husk[] husk = new Husk[1]; // agendar um passo dentro de outro quebra o GameTest: tudo sai deste
        h.runAfterDelay(120, () -> {
            h.assertTrue(DragonBond.of(d).keepsAwake() && !d.isSleeping(), "deveria estar de guarda e acordado: " + DragonBond.of(d).brain().intent());
            d.roar();
            h.assertTrue(d.getAnimation() != EntityDragonBase.ANIMATION_ROAR && d.getAnimation() != EntityDragonBase.ANIMATION_EPIC_ROAR,
                    "de guarda, não deveria rugir ao acaso");
            husk[0] = h.spawn(EntityType.HUSK, new BlockPos(13, 2, 5));
            husk[0].setNoAi(true);
        });
        h.succeedWhen(() -> {
            h.assertTrue(husk[0] != null, "o monstro ainda não chegou");
            h.assertTrue(d.getTarget() == husk[0] || !husk[0].isAlive(), "o guarda ignorou o monstro; alvo " + d.getTarget()
                    + ", intenção " + DragonBond.of(d).brain().intent() + ", vê " + d.getSensing().hasLineOfSight(husk[0]) + ", pode " + d.canAttack(husk[0])
                    + ", sentado " + d.isOrderedToSit() + ", dormindo " + d.isSleeping() + ", posição " + h.relativeVec(d.position()));
            h.getLevel().setDayTime(6000);
            leave(owner);
        });
    }

    /** Um dragão com a mania de dormir aninhado, à noite. */
    private static EntityDragonBase cuddler(GameTestHelper h, double x, double z, int age, ServerPlayer owner) {
        EntityDragonBase d = friend(h, PDEntities.WATER_DRAGON.get(), x, z, age, true, owner, 60F);
        force(d, Quirk.CUDDLER, Temperament.NEEDY);
        return d;
    }

    /** As arenas ficam debaixo da terra, e ele só busca o dono a céu aberto: duas plataformas no alto, uma delas com o ninho. */
    private static BlockPos openSky(GameTestHelper h, ServerPlayer owner, EntityDragonBase d) {
        platforms(h, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), true);
        BlockPos at = h.absolutePos(new BlockPos(8, 0, 8)).atY(180);
        put(owner, Vec3.atBottomCenterOf(at.south(5)), 0F, 0F);
        d.moveTo(at.getX() + 0.5, at.getY(), at.getZ() - 2.5, 0F, 0F);
        return at.south(64);
    }

    private static void closeSky(GameTestHelper h) {
        platforms(h, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), false);
    }

    private static void platforms(GameTestHelper h, net.minecraft.world.level.block.state.BlockState state, boolean load) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(8, 0, 8)).atY(179);
        for (int z = -16; z <= 96; z += 16) {
            for (int x = -16; x <= 16; x += 16) {
                BlockPos c = at.offset(x, 0, z);
                level.setChunkForced(c.getX() >> 4, c.getZ() >> 4, load);
                level.getChunk(c);
            }
        }
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-9, 0, -9), at.offset(9, 0, 9))) {
            level.setBlockAndUpdate(p, state);
            level.setBlockAndUpdate(p.south(64), state);
        }
    }

    /** O dono chega perto da cama à noite: o aninhado vem, deita em volta e fica até amanhecer; os dois acordam melhor. */
    @GameTest(template = "arena", timeoutTicks = 700, batch = "aninhado1")
    public static void cuddlerSleepsAroundTheOwner(GameTestHelper h) {
        h.getLevel().setDayTime(18000);
        ServerPlayer owner = owner(h, 8.5, 12.5);
        BlockPos bed = h.absolutePos(new BlockPos(8, 2, 13));
        h.setBlock(new BlockPos(8, 2, 13), net.minecraft.world.level.block.Blocks.RED_BED);
        owner.setRespawnPosition(h.getLevel().dimension(), bed, 0F, true, false);
        EntityDragonBase d = cuddler(h, 8.5, 4.5, 30, owner);
        DragonBond bond = DragonBond.of(d);
        int[] phase = new int[1];
        float[] before = new float[1];
        h.onEachTick(() -> {
            if (phase[0] == 0 && !bond.brain().busy()) {
                // solto, ele poderia sair voando para dentro da terra em volta da arena antes de decidir
                d.setFlying(false);
                d.setHovering(false);
                put(d, h.absoluteVec(new Vec3(8.5, 2, 4.5)));
            }
            if (phase[0] == 0 && bond.brain().gesture() == Gesture.SNUGGLE) {
                h.assertTrue(bond.keepsAwake() && !d.isSleeping(), "enrolado no dono, o sono do Ice and Fire fica de fora");
                h.assertTrue(d.position().distanceTo(Vec3.atBottomCenterOf(bed)) < AffectionBrain.reach(d, Gesture.SNUGGLE) + 1.5, "deitou longe da cama: " + d.position().distanceTo(Vec3.atBottomCenterOf(bed)));
                owner.startSleeping(bed);
                before[0] = bond.friendship();
                phase[0] = 1;
            } else if (phase[0] >= 1 && phase[0]++ == 40) {
                h.assertTrue(bond.brain().gesture() == Gesture.SNUGGLE, "parou antes de amanhecer: " + bond.brain().intent());
                h.getLevel().setDayTime(24000 * 3 + 1000);
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(phase[0] > 41, "não se aninhou: " + bond.brain().intent() + ", noite " + h.getLevel().isNight() + ", manias " + bond.personality().quirks());
            h.assertFalse(bond.brain().busy(), "amanheceu e ele continua deitado");
            h.assertTrue(bond.friendship() > before[0] + 2F && owner.hasEffect(MobEffects.REGENERATION), "dormir junto deveria valer: " + before[0] + " e " + bond.friendship());
            leave(owner);
        });
    }

    /** Crescido, pega o dono pela gola, voa até o ninho sem machucá-lo e se deita em volta dele. */
    @GameTest(template = "arena", timeoutTicks = 1500, batch = "aninhado2")
    public static void grownCuddlerCarriesTheOwnerHome(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        level.setDayTime(18000);
        ServerPlayer owner = owner(h, 8.5, 12.5);
        EntityDragonBase d = cuddler(h, 8.5, 6.5, 60, owner);
        DragonBond bond = DragonBond.of(d);
        BlockPos home = openSky(h, owner, d);
        d.homePos = new com.github.alexthe666.iceandfire.entity.util.HomePosition(home, level);
        d.hasHomePosition = true;
        boolean[] seen = new boolean[3];
        h.onEachTick(() -> {
            seen[0] |= bond.brain().gesture() == Gesture.SCRUFF;
            if (bond.quirks().carrying() && owner.getVehicle() == d) {
                seen[1] = true;
                seen[2] |= d.isFlying() && owner.getY() > home.getY() + 5;
                h.assertTrue(d.getControllingPassenger() == null, "o dono na boca não pilota");
                h.assertTrue(d.getAnimation() != EntityDragonBase.ANIMATION_SHAKEPREY, "sacudiu o dono como uma presa");
                h.assertTrue(owner.position().distanceTo(d.getHeadPosition()) < 3.5, "o dono não está na boca: " + owner.position().distanceTo(d.getHeadPosition()));
            }
        });
        h.succeedWhen(() -> {
            String how = " (pegou " + seen[0] + ", levou " + seen[1] + ", voou " + seen[2] + ", intenção " + bond.brain().intent() + ", dragão " + h.relativeVec(d.position())
                    + ", dono " + h.relativeVec(owner.position()) + ", voando " + d.isFlying() + ", à toa " + QuirkBrain.idle(owner) + ", noite " + level.isNight() + ", estágio " + d.getDragonStage()
                    + ", ordem " + d.getCommand() + ", alvo " + d.getTarget() + ", manias " + bond.personality().quirks() + ", dono dele " + (d.getOwner() == owner) + ", amizade " + bond.friendship() + ")";
            h.assertTrue(seen[0] && seen[1] && seen[2], "ainda não levou" + how);
            h.assertTrue(!owner.isPassenger() && owner.position().distanceTo(Vec3.atBottomCenterOf(home)) < 3.5, "não deixou o dono no ninho" + how);
            h.assertTrue(bond.brain().gesture() == Gesture.SNUGGLE, "não se deitou em volta dele" + how);
            h.assertTrue(owner.getHealth() >= owner.getMaxHealth(), "machucou o dono: " + owner.getHealth());
            level.setDayTime(6000);
            closeSky(h);
            leave(owner);
            d.discard();
        });
    }

    /** Agachar recusa o convite, e soltar-se no ar não machuca; ele não insiste na mesma noite. */
    @GameTest(template = "arena", timeoutTicks = 700, batch = "aninhado3")
    public static void sneakingRefusesTheCarry(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        level.setDayTime(18000);
        ServerPlayer owner = owner(h, 8.5, 12.5);
        EntityDragonBase d = cuddler(h, 8.5, 6.5, 60, owner);
        DragonBond bond = DragonBond.of(d);
        BlockPos home = openSky(h, owner, d);
        d.homePos = new com.github.alexthe666.iceandfire.entity.util.HomePosition(home, level);
        d.hasHomePosition = true;
        int[] phase = new int[2];
        h.onEachTick(() -> {
            boolean asking = bond.brain().intent() == Gesture.SCRUFF || bond.quirks().steering();
            if (phase[0] == 0 && asking) {
                owner.setShiftKeyDown(true);
                phase[0] = 1;
            } else if (phase[0] == 1 && !asking) {
                owner.setShiftKeyDown(false);
                h.assertFalse(bond.quirks().carrying(), "pegou mesmo com o dono agachado");
                phase[0] = 2;
            } else if (phase[0] == 2 && phase[1]++ == 160) {
                h.assertTrue(!asking && !bond.quirks().carrying(), "insistiu na mesma noite");
                bond.brain().stop();
                d.setFlying(false);
                d.setHovering(false);
                d.moveTo(owner.getX(), home.getY(), owner.getZ() - 6.0, 0F, 0F); // ele foi dormir no ninho
                h.assertTrue(bond.quirks().carry(owner), "não pegou o dono");
                phase[0] = 3;
            } else if (phase[0] == 3 && d.isFlying() && owner.getY() > home.getY() + 4) {
                owner.stopRiding();
                phase[0] = 4;
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(phase[0] == 4, "fase " + phase[0] + ", intenção " + bond.brain().intent() + ", dono " + h.relativeVec(owner.position()));
            h.assertFalse(bond.quirks().carrying(), "continua carregando ninguém");
            h.assertTrue(owner.hasEffect(MobEffects.SLOW_FALLING), "solto no ar, deveria cair devagar");
            level.setDayTime(6000);
            closeSky(h);
            leave(owner);
            d.discard();
        });
    }

    // ------------------------------------------------------------------------------------------------ seringa

    /** Três coletas sem risco; a quarta só de propósito (agachado), e mata pela quebra do DNA. */
    @GameTest(template = "arena", timeoutTicks = 80)
    public static void fourthGeneSampleKills(GameTestHelper h) {
        ServerPlayer player = owner(h, 8.5, 3.5);
        EntityDragonBase d = friend(h, PDEntities.GHOST_DRAGON.get(), 8.5, 8.5, 60, false, player, 100F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PDItems.GENE_SYRINGE.get(), 8));
        h.runAfterDelay(3, () -> {
            for (int i = 1; i <= 3; i++) {
                draw(player, d);
                h.assertTrue(GeneSampling.taken(d) == i && d.isAlive(), "coleta " + i + ": " + GeneSampling.taken(d));
            }
            h.assertTrue(player.getInventory().countItem(PDItems.GENE_SAMPLE.get()) == 3, "deveria ter três amostras");
            h.assertTrue(DragonBond.of(d).friendship() == 100F + 3 * BondEvents.SYRINGE, "a agulhada custa amizade: " + DragonBond.of(d).friendship());
            draw(player, d);
            h.assertTrue(GeneSampling.taken(d) == 3 && !d.isModelDead(), "de pé, a quarta coleta deveria só avisar");
            player.setShiftKeyDown(true);
            draw(player, d);
            h.assertTrue(d.isModelDead() || !d.isAlive() || d.getHealth() <= 0F, "a quarta coleta deveria matar: vida " + d.getHealth());
            leave(player);
            h.succeed();
        });
    }

    private static void draw(Player player, EntityDragonBase d) {
        player.getCooldowns().removeCooldown(PDItems.GENE_SYRINGE.get());
        ItemStack stack = player.getMainHandItem();
        stack.getItem().interactLivingEntity(stack, player, d, InteractionHand.MAIN_HAND);
    }

    /** O gene da amostra passa para o outro dragão, e o item volta a ser uma seringa vazia. */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void injectedGeneChangesTheDragon(GameTestHelper h) {
        ServerPlayer player = owner(h, 8.5, 3.5);
        EntityDragonBase d = friend(h, PDEntities.POISON_DRAGON.get(), 8.5, 8.5, 60, false, player, 50F);
        h.runAfterDelay(3, () -> {
            DragonGenome donor = WildGenomes.create("water", 1, RandomSource.create(5));
            donor.primary[0] = donor.primary[1] = 0x123456;
            GeneSampling.Sample sample = GeneSampling.of(com.glitchcat.poisondragons.genetics.GeneTable.byId("primary"), donor, 0, "Doador");
            ItemStack stack = new ItemStack(PDItems.GENE_SAMPLE.get());
            stack.getOrCreateTag().put(ItemGeneSyringe.SAMPLE, sample.save());
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            stack.getItem().interactLivingEntity(stack, player, d, InteractionHand.MAIN_HAND);
            DragonGenome g = DragonGenetics.genomeOf(d);
            h.assertTrue(g != null && (g.primary[0] == 0x123456 ^ g.primary[1] == 0x123456), "um dos dois alelos deveria ser o da amostra");
            h.assertTrue(player.getMainHandItem().is(PDItems.GENE_SYRINGE.get()), "a seringa deveria voltar vazia: " + player.getMainHandItem());
            leave(player);
            h.succeed();
        });
    }

    /** A Infecção traz junto o Enjoo do jogo (só em jogadores). */
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void infectionMakesPlayersNauseous(GameTestHelper h) {
        ServerPlayer player = owner(h, 8.5, 8.5);
        player.addEffect(new MobEffectInstance(PDEffects.INFECTION.get(), 400, 0));
        Cow cow = h.spawn(EntityType.COW, new BlockPos(3, 2, 3));
        cow.addEffect(new MobEffectInstance(PDEffects.INFECTION.get(), 400, 0));
        h.onEachTick(player::doTick);
        h.succeedWhen(() -> {
            h.assertTrue(player.hasEffect(MobEffects.CONFUSION), "o jogador infectado deveria ficar enjoado");
            h.assertFalse(cow.hasEffect(MobEffects.CONFUSION), "bicho não enjoa");
            leave(player);
        });
    }
}
