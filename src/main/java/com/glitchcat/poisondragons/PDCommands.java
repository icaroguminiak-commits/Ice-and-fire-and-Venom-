package com.glitchcat.poisondragons;

import net.minecraft.world.entity.LivingEntity;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.Transcendence;
import com.glitchcat.poisondragons.transcend.TranscendenceEvents;
import com.glitchcat.poisondragons.bond.Gesture;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.genetics.ColorMath;
import com.glitchcat.poisondragons.genetics.CountGene;
import com.glitchcat.poisondragons.genetics.Covering;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.DragonRank;
import com.glitchcat.poisondragons.genetics.BoneMaterial;
import com.glitchcat.poisondragons.genetics.HornShape;
import com.glitchcat.poisondragons.genetics.PatternType;
import com.glitchcat.poisondragons.genetics.Temperament;
import com.glitchcat.poisondragons.genetics.WildGenomes;
import com.github.alexthe666.iceandfire.enums.EnumBestiaryPages;
import com.github.alexthe666.iceandfire.item.IafItemRegistry;
import com.github.alexthe666.iceandfire.item.ItemBestiary;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Comandos de teste (op): {@code /venomdragons genes <dragão>} mostra o genoma no chat;
 * {@code /venomdragons mutate <dragão> <gene> <valor>} troca os dois alelos de um gene (asas, olhos, patas, caudas,
 * bifurcações, cabeças, chifres, ossos, revestimento, cromado, luminoso, heterocromia, olhos fluorescentes, prognatismo, desenho,
 * temperamento, degradê), {@code random} sorteia um mutante
 * e {@code wild} volta à forma selvagem. Serve para ver as mutações sem precisar cruzar gerações.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID)
public final class PDCommands {
    /** O nome do comando: o do mod, e não o id interno (que fica "poisondragons" para não quebrar os mundos já criados). */
    public static final String NAME = "venomdragons";
    private static final SimpleCommandExceptionType NOT_DRAGON = new SimpleCommandExceptionType(Component.translatable("commands.poisondragons.not_dragon"));
    private static final SimpleCommandExceptionType BAD_VALUE = new SimpleCommandExceptionType(Component.translatable("commands.poisondragons.bad_value"));
    private static final SimpleCommandExceptionType NOT_TAMED = new SimpleCommandExceptionType(Component.translatable("commands.poisondragons.not_tamed"));
    private static final SimpleCommandExceptionType NO_FORM = new SimpleCommandExceptionType(Component.translatable("commands.poisondragons.transcend.none"));

    private static final String[] COVERINGS = {"scales", "fur", "feathers", "down", "sculk", "sculk_fur", "sculk_feathers"};

    private PDCommands() {
    }

    /** Alelos de um revestimento pelo nome; os mistos são um alelo de cada. */
    private static Covering[] coveringAlleles(String id) {
        return switch (id) {
            case "down" -> new Covering[]{Covering.FUR, Covering.FEATHERS};
            case "sculk_fur" -> new Covering[]{Covering.SCULK, Covering.FUR};
            case "sculk_feathers" -> new Covering[]{Covering.SCULK, Covering.FEATHERS};
            default -> new Covering[]{Covering.byId(id), Covering.byId(id)};
        };
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> mutate = Commands.literal("mutate");
        var target = Commands.argument("dragon", EntityArgument.entity());
        for (CountGene gene : CountGene.values()) {
            target.then(Commands.literal(gene.id).then(Commands.argument("value", IntegerArgumentType.integer(gene.min, gene.max))
                    .executes(c -> edit(c, g -> {
                        int v = IntegerArgumentType.getInteger(c, "value");
                        gene.alleles(g)[0] = v;
                        gene.alleles(g)[1] = v;
                    }))));
        }
        target.then(Commands.literal("horns").then(Commands.argument("shape", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(HornShape.values()).map(h -> h.id), b))
                .executes(c -> edit(c, g -> {
                    HornShape h = HornShape.byId(StringArgumentType.getString(c, "shape"));
                    g.hornShape[0] = h;
                    g.hornShape[1] = h;
                }))
                .then(Commands.argument("second", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(HornShape.values()).map(h -> h.id), b))
                        .executes(c -> edit(c, g -> {
                            g.hornShape[0] = HornShape.byId(StringArgumentType.getString(c, "shape"));
                            g.hornShape[1] = HornShape.byId(StringArgumentType.getString(c, "second"));
                        })))));
        target.then(Commands.literal("horn_size").then(Commands.argument("value", FloatArgumentType.floatArg(0F, 1F))
                .executes(c -> edit(c, g -> {
                    float v = FloatArgumentType.getFloat(c, "value");
                    g.hornSize[0] = v;
                    g.hornSize[1] = v;
                }))));
        target.then(Commands.literal("bones").then(Commands.argument("material", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(BoneMaterial.values()).map(m -> m.id), b))
                .executes(c -> edit(c, g -> g.bones[0] = g.bones[1] = BoneMaterial.byId(StringArgumentType.getString(c, "material"))))
                .then(Commands.argument("second", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(BoneMaterial.values()).map(m -> m.id), b))
                        .executes(c -> edit(c, g -> {
                            g.bones[0] = BoneMaterial.byId(StringArgumentType.getString(c, "material"));
                            g.bones[1] = BoneMaterial.byId(StringArgumentType.getString(c, "second"));
                        })))));
        target.then(Commands.literal("covering").then(Commands.argument("type", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(COVERINGS, b))
                .executes(c -> edit(c, g -> {
                    Covering[] alleles = coveringAlleles(StringArgumentType.getString(c, "type"));
                    g.covering[0] = alleles[0];
                    g.covering[1] = alleles[1];
                }))));
        toggle(target, "chrome", g -> g.chrome);
        toggle(target, "heterochromia", g -> g.heterochromia);
        toggle(target, "fluorescent_eyes", g -> g.fluorescentEyes);
        toggle(target, "prognathism", g -> g.prognathism);
        toggle(target, "glowing_bones", g -> g.glowingBones);
        toggle(target, "metallic_bones", g -> g.metallicBones);
        toggle(target, "titan_wings", g -> g.titanWings);
        target.then(Commands.literal("rank").then(Commands.argument("rank", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(DragonRank.values()).map(r -> r.id), b))
                .executes(c -> {
                    int done = edit(c, g -> g.rank[0] = g.rank[1] = DragonRank.byId(StringArgumentType.getString(c, "rank")));
                    if (EntityArgument.getEntity(c, "dragon") instanceof EntityDragonBase dragon) {
                        TranscendenceEvents.updateStats(dragon);
                    }
                    return done;
                })));
        target.then(Commands.literal("luminous").then(Commands.argument("level", IntegerArgumentType.integer(0, 2))
                .executes(c -> edit(c, g -> {
                    int lv = IntegerArgumentType.getInteger(c, "level");
                    g.luminous[0] = lv >= 1;
                    g.luminous[1] = lv >= 2;
                }))));
        target.then(Commands.literal("pattern").then(Commands.argument("type", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(PatternType.values()).map(p -> p.id), b))
                .executes(c -> edit(c, g -> {
                    PatternType p = PatternType.byId(StringArgumentType.getString(c, "type"));
                    g.pattern[0] = p;
                    g.pattern[1] = p;
                }))));
        target.then(Commands.literal("temperament").then(Commands.argument("first", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Temperament.values()).map(t -> t.id), b))
                .then(Commands.argument("second", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Temperament.values()).map(t -> t.id), b))
                        .executes(c -> edit(c, g -> {
                            g.temperament[0] = Temperament.byId(StringArgumentType.getString(c, "first"));
                            g.temperament[1] = Temperament.byId(StringArgumentType.getString(c, "second"));
                        })))));
        target.then(Commands.literal("gradient").then(Commands.argument("color", StringArgumentType.word())
                .then(Commands.argument("strength", FloatArgumentType.floatArg(0F, 1F))
                        .executes(c -> {
                            int rgb = parseColor(StringArgumentType.getString(c, "color"));
                            return edit(c, g -> {
                                float s = FloatArgumentType.getFloat(c, "strength");
                                g.gradient[0] = rgb;
                                g.gradient[1] = rgb;
                                g.gradientStrength[0] = s;
                                g.gradientStrength[1] = s;
                            });
                        }))));
        target.then(Commands.literal("random").executes(c -> edit(c, g -> randomMutant(g, c.getSource().getLevel().getRandom()))));
        target.then(Commands.literal("wild").executes(c -> edit(c, PDCommands::wildMorph)));
        mutate.then(target);

        event.getDispatcher().register(Commands.literal(NAME)
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("genes").then(Commands.argument("dragon", EntityArgument.entity()).executes(PDCommands::show)))
                .then(mutate)
                .then(Commands.literal("friendship").then(Commands.argument("dragon", EntityArgument.entity())
                        .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100)).executes(PDCommands::friendship))))
                .then(Commands.literal("transcend").then(Commands.argument("dragon", EntityArgument.entity())
                        .executes(c -> transcend(c, true))
                        .then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> transcend(c, BoolArgumentType.getBool(c, "on"))))))
                .then(Commands.literal("bestiary").executes(PDCommands::bestiary))
                .then(Commands.literal("age").then(Commands.argument("dragon", EntityArgument.entity())
                        .then(Commands.argument("days", IntegerArgumentType.integer(1, 100000)).executes(PDCommands::age))))
                .then(Commands.literal("affection").then(Commands.argument("dragon", EntityArgument.entity())
                        .then(Commands.argument("gesture", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Gesture.values())
                                        .filter(g -> g != Gesture.NONE && g != Gesture.CARRY && g != Gesture.HAUL).map(g -> g.id), b))
                                .executes(PDCommands::affection)))));
    }

    /** Escreve todas as páginas no bestiário que o jogador segura; sem um na mão, dá um completo. */
    private static int bestiary(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ItemStack held = player.getMainHandItem();
        boolean mine = held.getItem() instanceof ItemBestiary;
        ItemStack book = mine ? held : new ItemStack(IafItemRegistry.BESTIARY.get());
        book.getOrCreateTag().putIntArray("Pages", EnumBestiaryPages.ALL_INDEXES);
        if (!mine) {
            player.getInventory().placeItemBackInInventory(book);
        }
        c.getSource().sendSuccess(() -> Component.translatable("commands.poisondragons.bestiary", EnumBestiaryPages.ALL_PAGES.size()), true);
        return EnumBestiaryPages.ALL_PAGES.size();
    }

    /** Ajusta a amizade de um dragão domesticado. */
    private static int friendship(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        EntityDragonBase dragon = tamed(EntityArgument.getEntity(c, "dragon"));
        int percent = IntegerArgumentType.getInteger(c, "percent");
        DragonBond.of(dragon).set(percent);
        c.getSource().sendSuccess(() -> Component.translatable("commands.poisondragons.friendship", dragon.getDisplayName(), percent), true);
        return percent;
    }

    /** Transcende um dragão sem sorteio nem requisitos, ou o traz de volta. */
    private static int transcend(CommandContext<CommandSourceStack> c, boolean on) throws CommandSyntaxException {
        EntityDragonBase dragon = dragon(EntityArgument.getEntity(c, "dragon"));
        if (on == Transcendence.isTranscended(dragon) || on && Ascension.ofType(dragon.dragonType.getName()) == null) {
            throw NO_FORM.create();
        }
        Component name = dragon.getDisplayName();
        if (on) {
            Transcendence.transcend(dragon);
            Ascension form = Transcendence.form(dragon);
            c.getSource().sendSuccess(() -> Component.translatable("commands.poisondragons.transcend.done", name, form == null ? "" : form.displayName()), true);
        } else {
            Transcendence.revert(dragon);
            c.getSource().sendSuccess(() -> Component.translatable("commands.poisondragons.transcend.reverted", name), true);
        }
        return 1;
    }

    /** Muda a idade, em dias. */
    private static int age(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        EntityDragonBase dragon = dragon(EntityArgument.getEntity(c, "dragon"));
        int days = IntegerArgumentType.getInteger(c, "days");
        dragon.setAgeInDays(days);
        TranscendenceEvents.updateStats(dragon);
        c.getSource().sendSuccess(() -> Component.translatable("commands.poisondragons.age", dragon.getDisplayName(), days), true);
        return days;
    }

    private static EntityDragonBase dragon(Entity e) throws CommandSyntaxException {
        if (e instanceof EntityDragonBase dragon) {
            return dragon;
        }
        throw NOT_TAMED.create();
    }

    /** Faz o dragão demonstrar um carinho agora, para quem chamou o comando. */
    private static int affection(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        EntityDragonBase dragon = tamed(EntityArgument.getEntity(c, "dragon"));
        Gesture gesture = Gesture.byId(StringArgumentType.getString(c, "gesture"));
        if (gesture == Gesture.NONE || gesture == Gesture.CARRY || gesture == Gesture.HAUL) {
            throw BAD_VALUE.create();
        }
        LivingEntity to = c.getSource().getEntity() instanceof LivingEntity e && e != dragon ? e : dragon.getOwner();
        if (to == null) {
            throw BAD_VALUE.create();
        }
        DragonBond.of(dragon).brain().begin(gesture, to, null);
        return 1;
    }

    private static EntityDragonBase tamed(Entity e) throws CommandSyntaxException {
        if (e instanceof EntityDragonBase dragon && dragon.isTame()) {
            return dragon;
        }
        throw NOT_TAMED.create();
    }

    /** Um gene recessivo simples: liga ou desliga nos dois alelos. */
    private static void toggle(ArgumentBuilder<CommandSourceStack, ?> target, String name, Function<DragonGenome, boolean[]> gene) {
        target.then(Commands.literal(name).then(Commands.argument("on", BoolArgumentType.bool())
                .executes(c -> edit(c, g -> both(gene.apply(g), BoolArgumentType.getBool(c, "on"))))));
    }

    private static int show(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Entity e = EntityArgument.getEntity(c, "dragon");
        DragonGenome g = genome(e);
        c.getSource().sendSuccess(() -> Component.literal(g.toString()), false);
        return 1;
    }

    private static int edit(CommandContext<CommandSourceStack> c, Consumer<DragonGenome> change) throws CommandSyntaxException {
        Entity e = EntityArgument.getEntity(c, "dragon");
        DragonGenome g = genome(e).copy();
        change.accept(g);
        g.expressed = true;
        g.invalidate();
        DragonGenetics.set(e, g);
        c.getSource().sendSuccess(() -> Component.translatable("commands.poisondragons.mutated", e.getDisplayName(), g.morphology().toString()), true);
        return 1;
    }

    private static DragonGenome genome(Entity e) throws CommandSyntaxException {
        if (e instanceof EntityDragonBase dragon) {
            return DragonGenetics.getOrCreate(dragon);
        }
        return DragonGenetics.get(e).orElseThrow(NOT_DRAGON::create);
    }

    private static int parseColor(String s) throws CommandSyntaxException {
        try {
            return Integer.parseInt(s.startsWith("#") ? s.substring(1) : s, 16) & 0xFFFFFF;
        } catch (NumberFormatException ex) {
            throw BAD_VALUE.create();
        }
    }

    /** Um mutante sorteado: forma do corpo, revestimento, brilhos, desenho e cores novas. */
    public static void randomMutant(DragonGenome g, RandomSource r) {
        int[] legs = {1, 2, 2, 3, 4, 4, 4, 5, 6, 6, 7, 8};
        setCount(g, CountGene.WINGS, 1 + r.nextInt(3));
        setCount(g, CountGene.EYES, 1 + r.nextInt(CountGene.EYES.max));
        setCount(g, CountGene.LEGS, legs[r.nextInt(legs.length)]);
        setCount(g, CountGene.TAILS, 1 + r.nextInt(r.nextBoolean() ? 3 : 9));
        setCount(g, CountGene.HEADS, 1 + r.nextInt(3));
        setCount(g, CountGene.FORKS, r.nextInt(3) == 0 ? 1 + r.nextInt(CountGene.FORKS.max) : 0);
        both(g.heterochromia, r.nextInt(3) == 0);
        both(g.fluorescentEyes, r.nextInt(3) == 0);
        both(g.prognathism, r.nextInt(4) == 0);
        boolean crystal = r.nextInt(3) == 0;
        g.bones[0] = crystal ? BoneMaterial.random(r) : BoneMaterial.BONE;
        g.bones[1] = crystal && r.nextInt(3) == 0 ? BoneMaterial.random(r) : g.bones[0];
        both(g.glowingBones, r.nextInt(3) == 0);
        both(g.metallicBones, r.nextInt(4) == 0);
        both(g.titanWings, r.nextInt(4) == 0);
        HornShape h = HornShape.values()[r.nextInt(HornShape.values().length)];
        g.hornShape[0] = h;
        g.hornShape[1] = r.nextInt(4) == 0 ? HornShape.values()[r.nextInt(HornShape.values().length)] : h;
        g.hornSize[0] = g.hornSize[1] = r.nextFloat();
        Covering[] cover = {Covering.SCALES, Covering.FUR, Covering.FEATHERS, Covering.SCULK};
        g.covering[0] = cover[r.nextInt(cover.length)];
        g.covering[1] = r.nextInt(3) == 0 ? cover[r.nextInt(cover.length)] : g.covering[0];
        both(g.chrome, r.nextInt(4) == 0);
        g.luminous[0] = r.nextBoolean();
        g.luminous[1] = r.nextInt(3) == 0;
        PatternType p = PatternType.values()[r.nextInt(PatternType.values().length)];
        g.pattern[0] = g.pattern[1] = p;
        for (int i = 0; i < 2; i++) {
            g.temperament[i] = Temperament.values()[r.nextInt(Temperament.values().length)];
            g.wingSizeB[i] = r.nextFloat();
            g.wingSizeC[i] = r.nextFloat();
        }
        float l = ColorMath.toOklab(g.primary[0])[0];
        g.patternColor[0] = g.patternColor[1] = DragonGenome.novelColor(r, l);
        g.gradient[0] = g.gradient[1] = DragonGenome.novelColor(r, l + 0.1F);
        g.gradientStrength[0] = g.gradientStrength[1] = 0.3F + r.nextFloat() * 0.6F;
        g.seed = r.nextLong();
    }

    private static void wildMorph(DragonGenome g) {
        for (CountGene gene : CountGene.values()) {
            setCount(g, gene, gene.wild);
        }
        g.hornShape[0] = g.hornShape[1] = HornShape.CLASSIC;
        g.covering[0] = g.covering[1] = WildGenomes.SCULK.equals(g.dragonType) ? Covering.SCULK : Covering.SCALES;
        both(g.chrome, false);
        both(g.luminous, false);
        both(g.heterochromia, false);
        both(g.fluorescentEyes, false);
        both(g.prognathism, false);
        g.bones[0] = g.bones[1] = BoneMaterial.BONE;
        both(g.glowingBones, false);
        both(g.metallicBones, false);
        both(g.titanWings, false);
        g.rank[0] = g.rank[1] = DragonRank.NONE;
    }

    private static void both(boolean[] gene, boolean value) {
        gene[0] = value;
        gene[1] = value;
    }

    private static void setCount(DragonGenome g, CountGene gene, int v) {
        gene.alleles(g)[0] = v;
        gene.alleles(g)[1] = v;
    }
}
