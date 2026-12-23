package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.block.BlockGoldPile;
import com.glitchcat.poisondragons.PDCommands;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityPoisonDragon;
import com.glitchcat.poisondragons.entity.PoisonVariant;
import com.glitchcat.poisondragons.genetics.BoneMaterial;
import com.glitchcat.poisondragons.genetics.CountGene;
import com.glitchcat.poisondragons.genetics.Covering;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.DragonMorphology;
import com.glitchcat.poisondragons.genetics.GeneTable;
import com.glitchcat.poisondragons.genetics.HornShape;
import com.glitchcat.poisondragons.genetics.MutationRarity;
import com.glitchcat.poisondragons.genetics.Mutations;
import com.glitchcat.poisondragons.genetics.Trait;
import com.glitchcat.poisondragons.genetics.Temperament;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import com.glitchcat.poisondragons.item.ItemDnaVerifier;
import com.glitchcat.poisondragons.item.emerald.EmeraldGear;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Testes das mutações (genoma v2), do Verificador de DNA e do kit de esmeralda. */
@GameTestHolder(PoisonDragons.MOD_ID)
@PrefixGameTestTemplate(false)
public class MutationGameTests {

    private static DragonGenome base(long seed) {
        DragonGenome g = WildGenomes.fallback("poison", 0);
        g.seed = seed;
        g.expressed = true;
        g.invalidate();
        return g;
    }

    private static EntityPoisonDragon poison(GameTestHelper h, boolean male, double x, double z) {
        EntityPoisonDragon d = PDEntities.POISON_DRAGON.get().create(h.getLevel());
        d.setVariant(PoisonVariant.JADE.ordinal());
        d.setGender(male);
        d.growDragon(40);
        d.setNoAi(true);
        Vec3 p = h.absoluteVec(new Vec3(x, 2, z));
        d.moveTo(p.x, p.y, p.z, 0, 0);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    /** Cada número mutante é dominante ou recessivo ao selvagem; dois mutantes da mesma força fazem a média. */
    @GameTest(template = "arena")
    public static void countGenesFollowDominance(GameTestHelper h) {
        h.assertTrue(CountGene.LEGS.express(2, 3) == 2, "3 patas é recessivo: 2 e 3 deveria dar 2");
        h.assertTrue(CountGene.LEGS.express(2, 4) == 2, "4 patas é recessivo: o selvagem esconde");
        h.assertTrue(CountGene.LEGS.express(4, 4) == 4, "4 e 4 patas deveria dar 4");
        h.assertTrue(CountGene.LEGS.express(1, 2) == 2, "1 e 2 patas deveria dar 2");
        h.assertTrue(CountGene.WINGS.express(1, 2) == 1, "1 e 2 pares de asas deveria dar 1");
        h.assertTrue(CountGene.EYES.express(2, 3) == 3, "3 olhos é dominante: aparece com um alelo");
        h.assertTrue(CountGene.EYES.express(1, 5) == 3, "1 e 5 olhos (dois recessivos) deveria dar a média, 3");
        h.assertTrue(CountGene.EYES.express(1, 4) == 2, "1 e 4 olhos deveria dar 2 (mais perto do selvagem)");
        h.assertTrue(CountGene.EYES.express(3, 4) == 3, "o dominante ganha do recessivo");
        h.assertTrue(CountGene.EYES.clamp(6) == 5, "seis olhos não existe mais");
        h.assertTrue(CountGene.FORKS.express(0, 1) == 1 && CountGene.FORKS.clamp(9) == 3, "uma bifurcação é dominante; no máximo 3");
        h.assertTrue(CountGene.HEADS.express(1, 2) == 2 && CountGene.HEADS.express(1, 3) == 1, "2 cabeças domina, 3 é recessivo");
        h.assertTrue(CountGene.TAILS.express(9, 9) == 9 && CountGene.TAILS.express(1, 2) == 2, "caudas: 9 e 9 dá 9; 2 caudas domina");
        h.assertTrue(CountGene.HEADS.clamp(5) == 3 && CountGene.LEGS.clamp(0) == 1, "limites dos números");
        h.assertTrue(CountGene.TAILS.rarity(9) == MutationRarity.LEGENDARY && CountGene.HEADS.rarity(3) == MutationRarity.LEGENDARY,
                "nove caudas e três cabeças são lendárias");
        h.succeed();
    }

    /**
     * A raridade pesa no sorteio: entre os ossos cristalizados, a netherita (lendária) sai perto de 3%, e os comuns juntos
     * perto de 45%. Nos selvagens portadores, mutações lendárias são as mais raras.
     */
    @GameTest(template = "arena")
    public static void rarityDrivesMutationOdds(GameTestHelper h) {
        RandomSource r = RandomSource.create(2024);
        int total = 20000;
        int netherite = 0;
        int common = 0;
        for (int i = 0; i < total; i++) {
            BoneMaterial m = BoneMaterial.random(r);
            h.assertTrue(m != BoneMaterial.BONE, "o osso comum não é mutação");
            if (m == BoneMaterial.NETHERITE) {
                netherite++;
            }
            if (m.rarity == MutationRarity.COMMON) {
                common++;
            }
        }
        h.assertTrue(netherite > total * 0.015 && netherite < total * 0.045, "netherita deveria sair perto de 3%: " + netherite);
        h.assertTrue(common > total * 0.40 && common < total * 0.50, "os comuns deveriam sair perto de 45%: " + common);
        h.assertTrue(BoneMaterial.AMETHYST.rarity == MutationRarity.RARE && BoneMaterial.NETHERITE.rarity == MutationRarity.LEGENDARY,
                "ametista é rara e netherita lendária");

        int[] byRarity = new int[MutationRarity.values().length];
        for (int i = 0; i < 3000; i++) {
            DragonGenome g = WildGenomes.fallback("poison", 0);
            WildGenomes.addMorphCarriers(g, r, 1.0);
            g.invalidate();
            for (Mutations.Found f : Mutations.of(g)) {
                byRarity[f.rarity().ordinal()]++;
            }
        }
        h.assertTrue(byRarity[MutationRarity.LEGENDARY.ordinal()] > 0, "nenhum portador lendário em 3000 selvagens");
        h.assertTrue(byRarity[MutationRarity.LEGENDARY.ordinal()] < byRarity[MutationRarity.EPIC.ordinal()]
                        && byRarity[MutationRarity.EPIC.ordinal()] < byRarity[MutationRarity.RARE.ordinal()]
                        && byRarity[MutationRarity.RARE.ordinal()] < byRarity[MutationRarity.COMMON.ordinal()],
                "a contagem deveria cair com a raridade: " + java.util.Arrays.toString(byRarity));
        h.assertTrue(Trait.CHROME.rarity.factor() < Trait.PROGNATHISM.rarity.factor(), "cromado (épico) deveria surgir menos que prognatismo");

        DragonGenome carrier = base(31);
        carrier.bones[0] = BoneMaterial.BONE;
        carrier.bones[1] = BoneMaterial.NETHERITE;
        carrier.invalidate();
        h.assertTrue(Mutations.of(carrier).stream().anyMatch(f -> !f.shown() && f.rarity() == MutationRarity.LEGENDARY),
                "o portador de netherita deveria listar o alelo escondido lendário");
        h.succeed();
    }

    /** Ametista tilinta e brilha (luz 5); netherita dá dureza e resistência a empurrão, como a armadura. */
    @GameTest(template = "arena")
    public static void amethystAndNetheriteBones(GameTestHelper h) {
        DragonGenome g = base(32);
        g.bones[0] = g.bones[1] = BoneMaterial.NETHERITE;
        g.invalidate();
        DragonMorphology m = g.morphology();
        h.assertTrue(m.armorToughness() == 4.0 && Math.abs(m.knockbackResistance() - 0.4) < 1.0E-6, "netherita: dureza 4 e 40%: " + m);
        h.assertTrue(m.interactions().contains("poisondragons.interaction.netherite_bones"), "interação da netherita faltando");
        g.bones[1] = BoneMaterial.AMETHYST;
        g.invalidate();
        m = g.morphology();
        h.assertTrue(m.amethystBones() && m.lightLevel() == 5, "ametista deveria brilhar com luz 5: " + m.lightLevel());
        h.assertTrue(m.armorToughness() == 2.0, "metade netherita: dureza 2");
        h.succeed();
    }

    /** O genoma v2 inteiro (forma do corpo, revestimento, brilhos, degradê) sobrevive ao NBT. */
    @GameTest(template = "arena")
    public static void mutantGenomeNbtRoundTrip(GameTestHelper h) {
        RandomSource r = RandomSource.create(99);
        for (int i = 0; i < 20; i++) {
            DragonGenome g = base(i);
            PDCommands.randomMutant(g, r);
            g.invalidate();
            DragonGenome back = DragonGenome.fromTag(g.save());
            h.assertTrue(back.morphology().toString().equals(g.morphology().toString()),
                    "morfologia mudou no NBT: " + g.morphology() + " -> " + back.morphology());
            h.assertTrue(back.phenotype().textureKey() == g.phenotype().textureKey(), "fenótipo mudou no NBT");
            for (CountGene gene : CountGene.values()) {
                h.assertTrue(gene.alleles(back)[0] == gene.alleles(g)[0] && gene.alleles(back)[1] == gene.alleles(g)[1],
                        "alelos de " + gene.id + " mudaram");
            }
        }
        h.succeed();
    }

    /** Um genoma salvo pela versão 1 (sem os genes novos) carrega como dragão de forma selvagem. */
    @GameTest(template = "arena")
    public static void version1GenomeLoadsAsWildMorph(GameTestHelper h) {
        DragonGenome g = WildGenomes.create("fire", 1, RandomSource.create(5));
        CompoundTag tag = g.save();
        tag.putInt("V", 1);
        for (String k : List.copyOf(tag.getAllKeys())) {
            boolean v2 = k.startsWith("Count_") || k.startsWith("Gradient") || k.startsWith("Covering") || k.startsWith("WingSize")
                    || k.startsWith("Temperament") || k.equals("HornA") || k.equals("HornB") || k.startsWith("HornSize")
                    || k.equals("Chrome") || k.equals("Luminous") || k.equals("Heterochromia") || k.equals("FluorescentEyes")
                    || k.equals("Prognathism") || k.startsWith("Bones") || k.equals("GlowingBones") || k.equals("MetallicBones");
            if (v2) {
                tag.remove(k);
            }
        }
        DragonGenome back = DragonGenome.fromTag(tag);
        back.expressed = true;
        back.invalidate();
        DragonMorphology m = back.morphology();
        h.assertTrue(m.wingPairs() == 1 && m.eyes() == 2 && m.legs() == 2 && m.tails() == 1 && m.heads() == 1,
                "genoma v1 deveria virar forma selvagem: " + m);
        h.assertTrue(m.covering() == Covering.SCALES && !m.chrome() && m.luminous() == 0, "v1 sem revestimento/brilho novos: " + m);
        h.assertTrue(!m.crystalBones(), "v1 sem ossos cristalizados: " + m);
        h.assertTrue(back.primary[0] == g.primary[0], "cores do v1 se perderam");
        h.succeed();
    }

    /** Pelagem é recessiva: dois portadores (escamas/pelo) dão ~25% de filhotes peludos; pelo × penas = penugem. */
    @GameTest(template = "arena")
    public static void furIsRecessiveAndMixesWithFeathers(GameTestHelper h) {
        RandomSource r = RandomSource.create(321);
        DragonGenome mother = base(1);
        DragonGenome father = base(2);
        mother.covering[0] = Covering.SCALES;
        mother.covering[1] = Covering.FUR;
        father.covering[0] = Covering.FUR;
        father.covering[1] = Covering.SCALES;
        h.assertTrue(mother.expressedCovering() == Covering.SCALES, "portador de pelagem deveria ter escamas");
        int furry = 0;
        int total = 800;
        for (int i = 0; i < total; i++) {
            if (DragonGenome.cross(mother, father, r, 0.0, 0.0).expressedCovering() == Covering.FUR) {
                furry++;
            }
        }
        float ratio = furry / (float) total;
        h.assertTrue(ratio > 0.18f && ratio < 0.32f, "proporção de pelagem fora de ~25%: " + ratio);
        h.assertTrue(Covering.express(Covering.FUR, Covering.FEATHERS) == Covering.DOWN, "pelo + penas deveria dar penugem");
        h.succeed();
    }

    /** Uma mutação molda outra: pelagem dá cauda felpuda, galhada com pelo vira veludo, muitas patas correm mais. */
    @GameTest(template = "arena")
    public static void mutationsInfluenceEachOther(GameTestHelper h) {
        DragonGenome g = base(3);
        g.covering[0] = g.covering[1] = Covering.FUR;
        g.hornShape[0] = g.hornShape[1] = HornShape.ANTLER;
        g.legs[0] = g.legs[1] = 6;
        g.invalidate();
        DragonMorphology m = g.morphology();
        h.assertTrue(m.fluffyTail() && m.velvetHorns(), "pelagem deveria dar cauda felpuda e chifres de veludo: " + m);
        h.assertTrue(m.interactions().contains("poisondragons.interaction.fluffy_tail"), "interação da cauda felpuda faltando");
        h.assertTrue(m.freezeImmune(), "pelagem deveria proteger do congelamento");
        h.assertTrue(m.groundSpeedMultiplier() > 1.1F, "6 patas deveriam correr mais: " + m.groundSpeedMultiplier());

        DragonGenome one = base(4);
        one.legs[0] = one.legs[1] = 1;
        one.invalidate();
        h.assertTrue(one.morphology().groundSpeedMultiplier() < 0.8F, "uma pata só deveria ser lenta");

        DragonGenome wings = base(5);
        wings.wings[0] = wings.wings[1] = 3;
        wings.invalidate();
        h.assertTrue(wings.morphology().flightSpeedMultiplier() > 1.2F, "6 asas deveriam voar mais rápido");

        DragonGenome heads = base(6);
        heads.heads[0] = heads.heads[1] = 3;
        heads.temperament[0] = Temperament.AGGRESSIVE;
        heads.temperament[1] = Temperament.SLEEPY;
        heads.invalidate();
        Temperament[] t = heads.morphology().headTemperaments();
        h.assertTrue(t.length == 3 && t[0] == Temperament.AGGRESSIVE && t[2] == Temperament.SLEEPY,
                "cada cabeça deveria ter um temperamento: " + java.util.Arrays.toString(t));
        h.succeed();
    }

    /** A tabela do verificador acha de quem veio cada traço e a chance de Punnett pelos genes guardados dos pais. */
    @GameTest(template = "arena")
    public static void geneTableShowsSourceAndOdds(GameTestHelper h) {
        DragonGenome mother = base(7);
        DragonGenome father = base(8);
        mother.covering[0] = Covering.SCALES;
        mother.covering[1] = Covering.FUR;
        father.covering[0] = Covering.SCALES;
        father.covering[1] = Covering.FUR;
        mother.legs[0] = mother.legs[1] = 4;
        father.legs[0] = father.legs[1] = 2;
        mother.invalidate();
        father.invalidate();
        RandomSource r = RandomSource.create(17);
        DragonGenome child = null;
        for (int i = 0; i < 200 && child == null; i++) {
            DragonGenome c = DragonGenome.cross(mother, father, r, 0.0, 0.0);
            if (c.expressedCovering() == Covering.FUR) {
                child = c;
            }
        }
        h.assertTrue(child != null, "nenhum filhote peludo em 200 tentativas");
        DragonGenome kid = DragonGenome.fromTag(child.save());
        GeneTable.Row covering = GeneTable.rows(kid).stream().filter(row -> row.gene().id.equals("covering")).findFirst().orElseThrow();
        h.assertTrue(Math.abs(covering.chance() - 0.25F) < 0.001F, "chance de pelagem deveria ser 25%: " + covering.chance());
        h.assertTrue(covering.source() == GeneTable.Source.BOTH, "pelagem veio dos dois pais: " + covering.source());
        GeneTable.Row legs = GeneTable.rows(kid).stream().filter(row -> row.gene().id.equals("legs")).findFirst().orElseThrow();
        h.assertTrue(legs.chance() == 1F && legs.source() == GeneTable.Source.FATHER && legs.expressedRarity() == null,
                "patas: 4 (recessivo) × 2 sempre dá 2, o selvagem do pai: " + legs);
        h.assertTrue(legs.motherRarity() == MutationRarity.COMMON, "4 patas é comum: " + legs.motherRarity());
        List<GeneTable.Outcome> odds = GeneTable.GENES.stream().filter(gene -> gene.id.equals("covering")).findFirst().orElseThrow()
                .predict(mother, father);
        h.assertTrue(odds.size() == 2 && Math.abs(odds.get(0).chance() - 0.75F) < 0.001F, "previsão deveria ser 75% escamas / 25% pelo");
        h.succeed();
    }

    /** Um dragão de seis olhos salvo por uma versão antiga carrega com cinco. */
    @GameTest(template = "arena")
    public static void oldSixEyedDragonLoadsWithFive(GameTestHelper h) {
        DragonGenome g = base(9);
        g.eyes[0] = g.eyes[1] = 6;
        g.invalidate();
        DragonGenome back = DragonGenome.fromTag(g.save());
        back.invalidate();
        h.assertTrue(back.morphology().eyes() == 5, "seis olhos deveria virar cinco: " + back.morphology().eyes());
        h.succeed();
    }

    /** Heterocromia e olhos fluorescentes são recessivos; o prognatismo é dominante (um alelo basta). */
    @GameTest(template = "arena")
    public static void faceMutationsFollowInheritance(GameTestHelper h) {
        DragonGenome g = base(10);
        g.eye[0] = 0x2F6BFF;
        g.eye[1] = 0xFF8A1E;
        g.heterochromia[0] = g.fluorescentEyes[0] = g.prognathism[0] = true;
        g.heterochromia[1] = g.fluorescentEyes[1] = g.prognathism[1] = false;
        g.invalidate();
        h.assertTrue(!g.phenotype().heterochromic() && !g.phenotype().neonEyes(), "portador não deveria mostrar as mutações recessivas do rosto");
        h.assertTrue(g.morphology().prognathism() > 0F, "o prognatismo é dominante: um alelo já projeta a mandíbula");
        long carrier = g.phenotype().textureKey();
        g.heterochromia[1] = g.fluorescentEyes[1] = g.prognathism[1] = true;
        g.invalidate();
        h.assertTrue(g.phenotype().heterochromic() && g.phenotype().eye() != g.phenotype().eyeRight(), "heterocromia deveria dar duas cores de olho");
        h.assertTrue(g.phenotype().neonEyes(), "olhos fluorescentes não apareceram");
        h.assertTrue(g.morphology().prognathism() > 0F && g.morphology().attackMultiplier() > 1F, "a mandíbula prognata deveria morder mais forte");
        h.assertTrue(g.phenotype().textureKey() != carrier, "a textura deveria mudar com os olhos novos");
        h.succeed();
    }

    /** Escamas de sculk são recessivas para as escamas comuns e se misturam com pelo e penas. */
    @GameTest(template = "arena")
    public static void sculkCoveringMixes(GameTestHelper h) {
        h.assertTrue(Covering.express(Covering.SCALES, Covering.SCULK) == Covering.SCALES, "um alelo só não mostra o sculk");
        h.assertTrue(Covering.express(Covering.SCULK, Covering.SCULK) == Covering.SCULK, "dois alelos mostram o sculk");
        h.assertTrue(Covering.express(Covering.SCULK, Covering.FUR) == Covering.SCULK_FUR, "sculk + pelo");
        h.assertTrue(Covering.express(Covering.FEATHERS, Covering.SCULK) == Covering.SCULK_FEATHERS, "sculk + penas");
        h.succeed();
    }

    /** Dragão de uma pata anda mais devagar (modificador de atributo aplicado pelo servidor). */
    @GameTest(template = "arena", timeoutTicks = 80)
    public static void oneLeggedDragonIsSlower(GameTestHelper h) {
        EntityPoisonDragon d = poison(h, true, 8.5, 8.5);
        h.runAfterDelay(3, () -> {
            DragonGenome g = DragonGenetics.getOrCreate(d).copy();
            g.legs[0] = g.legs[1] = 1;
            g.chrome[0] = g.chrome[1] = true;
            g.invalidate();
            DragonGenetics.set(d, g);
        });
        h.succeedWhen(() -> {
            AttributeInstance speed = d.getAttribute(Attributes.MOVEMENT_SPEED);
            AttributeInstance armor = d.getAttribute(Attributes.ARMOR);
            h.assertTrue(speed != null && speed.getValue() < speed.getBaseValue() * 0.8, "velocidade não caiu com uma pata");
            h.assertTrue(armor != null && armor.getValue() >= armor.getBaseValue() + 3.9, "cromado deveria dar armadura");
        });
    }

    /** O verificador lembra o último dragão examinado (para prever o cruzamento). */
    @GameTest(template = "arena", timeoutTicks = 60)
    public static void dnaVerifierRemembersPartner(GameTestHelper h) {
        EntityPoisonDragon d = poison(h, false, 8.5, 8.5);
        Player player = h.makeMockPlayer();
        ItemStack stack = new ItemStack(PDItems.DNA_VERIFIER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        h.runAfterDelay(3, () -> {
            stack.getItem().interactLivingEntity(stack, player, d, InteractionHand.MAIN_HAND);
            CompoundTag partner = stack.getTagElement(ItemDnaVerifier.PARTNER);
            h.assertTrue(partner != null && partner.hasUUID("Id") && partner.getUUID("Id").equals(d.getUUID()),
                    "o verificador não guardou o dragão examinado");
            h.assertTrue(DragonGenome.fromTag(partner.getCompound("Genes")).primary[0] == DragonGenetics.getOrCreate(d).primary[0],
                    "genes guardados diferentes do dragão");
            h.assertTrue(!partner.getBoolean("Male"), "sexo do parceiro errado");
            h.succeed();
        });
    }

    /** Pilha de pepitas de esmeralda: 2 pepitas por camada ao quebrar. */
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void emeraldPileDropsNuggets(GameTestHelper h) {
        BlockPos rel = new BlockPos(8, 2, 8);
        h.setBlock(rel, PDBlocks.EMERALD_PILE.get().defaultBlockState().setValue(BlockGoldPile.LAYERS, 3));
        h.runAfterDelay(1, () -> {
            BlockPos abs = h.absolutePos(rel);
            h.getLevel().destroyBlock(abs, true);
            h.startSequence().thenExecuteAfter(2, () -> {
                int nuggets = 0;
                for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2))) {
                    if (e.getItem().is(PDItems.EMERALD_NUGGET.get())) {
                        nuggets += e.getItem().getCount();
                    }
                }
                h.assertTrue(nuggets == 6, "3 camadas deveriam dar 6 pepitas, deram " + nuggets);
                h.succeed();
            });
        });
    }

    /** O conjunto completo de esmeralda é reconhecido (e uma peça a menos não conta). */
    @GameTest(template = "arena")
    public static void emeraldSetIsRecognized(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(PDItems.EMERALD_HELMET.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PDItems.EMERALD_CHESTPLATE.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(PDItems.EMERALD_LEGGINGS.get()));
        h.assertFalse(EmeraldGear.hasFullSet(player), "três peças não são o conjunto");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(PDItems.EMERALD_BOOTS.get()));
        h.assertTrue(EmeraldGear.hasFullSet(player), "quatro peças deveriam formar o conjunto");
        h.succeed();
    }
}
