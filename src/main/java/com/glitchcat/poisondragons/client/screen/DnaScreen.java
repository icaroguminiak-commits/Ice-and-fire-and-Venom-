package com.glitchcat.poisondragons.client.screen;

import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.transcend.AscendedLook;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.Transcendence;
import com.glitchcat.poisondragons.bond.BondPerk;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.glitchcat.poisondragons.bond.Personality;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.Minecraft;
import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.genetics.GeneSampling;
import com.github.alexthe666.iceandfire.item.IafItemRegistry;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.DragonMorphology;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;
import com.glitchcat.poisondragons.genetics.DragonRank;
import com.glitchcat.poisondragons.genetics.GeneTable;
import com.glitchcat.poisondragons.genetics.HornShape;
import com.glitchcat.poisondragons.genetics.MutationRarity;
import com.glitchcat.poisondragons.genetics.Mutations;
import com.glitchcat.poisondragons.genetics.Temperament;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela do Verificador de DNA, com três abas:
 * <ol>
 *     <li><b>Resumo</b>: o dragão girando, ficha (tipo, sexo, geração, pais) e a forma do corpo que os genes mostram,
 *     com os efeitos no jogo e as interações entre mutações.</li>
 *     <li><b>Genes</b>: um gene por linha — alelo da mãe e do pai (com dominante/recessivo), o que aparece, de quem veio
 *     e a chance que o filhote tinha de nascer assim. Passar o mouse explica o gene e o modo de herança.</li>
 *     <li><b>Cruzamento</b>: com o último dragão examinado (guardado no item), as chances de cada característica nos
 *     filhotes do casal.</li>
 * </ol>
 */
public class DnaScreen extends Screen {
    private static final int W = 300;
    private static final int H = 200;
    private static final int INK = VanillaGui.INK;
    private static final int FADED = VanillaGui.FADED;
    private static final int GREEN = VanillaGui.GREEN;
    private static final int GOLD = 0x7A5200;
    private static final int RED = 0x8E2A1E;
    private static final int PURPLE = 0x6A2C8C;
    private static final String[] TABS = {"summary", "genes", "cross"};
    private static final int PREVIEW_W = 104;
    private static final int PREVIEW_H = 88;

    private final DragonGenome genome;
    @Nullable
    private final Entity target;
    @Nullable
    private final CompoundTag partner;
    /** Amostras que ainda dá para tirar do dragão sem matar; -1 = ovo. */
    private final int samples;
    private final List<GeneTable.Row> rows;
    private int tab;
    private final double[] scroll = new double[3];
    private final List<List<Entry>> pages = new ArrayList<>();
    private int left;
    private int top;

    /** Uma linha desenhável de uma aba (altura fixa, desenho e dica opcional). */
    private interface Painter {
        void draw(GuiGraphics g, int x, int y, int w);
    }

    private record Entry(int height, Painter painter, @Nullable List<Component> tooltip) {
    }

    public DnaScreen(DragonGenome genome, @Nullable Entity target, Component title, @Nullable CompoundTag partner, int samples) {
        super(title);
        this.genome = genome;
        this.target = target;
        this.partner = partner;
        this.samples = samples;
        this.rows = GeneTable.rows(genome);
        this.tab = 0;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2 + VanillaGui.TAB_RISE / 2;
        pages.clear();
        pages.add(buildSummary());
        pages.add(buildGenes());
        pages.add(buildCross());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------------------------------------ desenho

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        for (int i = 0; i < TABS.length; i++) {
            if (i != tab) {
                VanillaGui.tab(g, tabX(i), top, false, tabIcon(i));
            }
        }
        VanillaGui.panel(g, left, top, W, H);
        VanillaGui.tab(g, tabX(tab), top, true, tabIcon(tab));
        g.drawString(font, getTitle(), left + 10, top + 8, INK, false);
        Component name = Component.translatable("poisondragons.dna.tab." + TABS[tab]);
        g.drawString(font, name, left + W - 10 - font.width(name), top + 8, FADED, false);

        int areaX;
        int areaY = top + 22;
        int areaW;
        int areaH = H - 32;
        if (tab == 0) {
            drawSheet(g);
            areaX = left + 122;
            areaW = W - 122 - 26;
        } else {
            areaX = left + 12;
            areaW = W - 12 - 26;
        }
        List<Entry> page = pages.get(tab);
        int total = page.stream().mapToInt(Entry::height).sum();
        double max = Math.max(0, total - areaH);
        scroll[tab] = Mth.clamp(scroll[tab], 0, max);
        int y = areaY - (int) scroll[tab];
        List<Component> tooltip = null;
        g.enableScissor(areaX - 2, areaY - 1, areaX + areaW + 2, areaY + areaH);
        for (Entry e : page) {
            if (y + e.height() >= areaY && y <= areaY + areaH) {
                e.painter().draw(g, areaX, y, areaW);
                if (e.tooltip() != null && mouseX >= areaX && mouseX < areaX + areaW && mouseY >= Math.max(y, areaY)
                        && mouseY < Math.min(y + e.height(), areaY + areaH)) {
                    tooltip = e.tooltip();
                    g.fill(areaX - 2, y - 1, areaX + areaW + 1, y + e.height() - 2, 0x50FFFFFF);
                }
            }
            y += e.height();
        }
        g.disableScissor();
        VanillaGui.scrollbar(g, left + W - 22, areaY - 2, areaH + 3, max > 0 ? scroll[tab] / max : 0, max > 0);
        super.render(g, mouseX, mouseY, partialTick);
        for (int i = 0; i < TABS.length; i++) {
            if (VanillaGui.overTab(mouseX, mouseY, tabX(i), top)) {
                g.renderTooltip(font, Component.translatable("poisondragons.dna.tab." + TABS[i]), mouseX, mouseY);
            }
        }
        if (tooltip != null) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            for (Component c : tooltip) {
                lines.addAll(font.split(c, 220));
            }
            g.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    private int tabX(int i) {
        return left + 6 + i * (VanillaGui.TAB_W + 2);
    }

    private static ItemStack tabIcon(int i) {
        return new ItemStack(switch (i) {
            case 0 -> PDItems.DNA_VERIFIER.get();
            case 1 -> PDItems.GENE_SAMPLE.get();
            default -> IafItemRegistry.DRAGONEGG_RED.get();
        });
    }

    /** Coluna esquerda do resumo: prévia girando e a ficha. */
    private void drawSheet(GuiGraphics g) {
        int bx = left + 12;
        int by = top + 20;
        VanillaGui.inset(g, bx - 1, by - 1, PREVIEW_W + 2, PREVIEW_H + 2, 0xFF000000);
        if (target instanceof LivingEntity living) {
            float size = target instanceof EntityDragonBase dragon ? Math.max(1.0F, dragon.getRenderSize()) : 0.5F;
            int scale = (int) Mth.clamp(60.0F / size, 3.0F, 52.0F);
            float spin = (System.currentTimeMillis() % 14000L) / 14000.0F;
            g.enableScissor(bx, by, bx + PREVIEW_W, by + PREVIEW_H);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, bx + 52, by + 78, scale,
                    (float) Math.sin(spin * Mth.TWO_PI) * 60.0F, -10.0F, living);
            g.disableScissor();
        } else {
            Component egg = Component.translatable("poisondragons.dna.egg_item");
            g.drawString(font, egg, bx + (PREVIEW_W - font.width(egg)) / 2, by + 40, 0xA0A0A0, false);
        }
        int x = bx;
        int y = by + PREVIEW_H + 5;
        g.drawString(font, fit(genome.ascension() != null ? genome.ascension().displayName() : Component.translatable("poisondragons.dragon_type." + genome.dragonType), 104), x, y, INK, false);
        if (target instanceof EntityDragonBase dragon) {
            g.drawString(font, fit(Component.translatable(dragon.isMale() ? "poisondragons.lens.male" : "poisondragons.lens.female")
                    .append(" · ").append(Component.translatable("poisondragons.lens.stage", Transcendence.stage(dragon))), 104), x, y + 10, INK, false);
        } else {
            g.drawString(font, Component.translatable("poisondragons.lens.egg"), x, y + 10, INK, false);
        }
        g.drawString(font, fit(Component.translatable("poisondragons.lens.generation", genome.generation), 104), x, y + 20, INK, false);
        g.drawString(font, fit(parent(genome.motherName).copy().append(" ♀"), 104), x, y + 32, INK, false);
        g.drawString(font, fit(parent(genome.fatherName).copy().append(" ♂"), 104), x, y + 42, INK, false);
        if (genome.mother() != null) {
            int n = GeneTable.mutationCount(genome);
            g.drawString(font, fit(Component.translatable("poisondragons.dna.mutations", n), 104), x, y + 54, n > 0 ? PURPLE : FADED, false);
        }
        if (samples >= 0) {
            // integridade do DNA: um coração por amostra que ainda dá para tirar
            Component dna = Component.translatable("poisondragons.dna.integrity");
            g.drawString(font, dna, x, y + 67, samples == 0 ? RED : INK, false);
            VanillaGui.hearts(g, x + font.width(dna) + 4, y + 66, samples, GeneSampling.SAFE);
        }
    }

    private Component parent(String name) {
        if (name != null && !name.isEmpty()) {
            return Component.literal(name);
        }
        return Component.translatable(genome.generation == 0 ? "poisondragons.lens.unknown" : "poisondragons.lens.wild");
    }

    // ------------------------------------------------------------------------------------------------ abas

    /** Amizade, jeito de ser e o bônus da espécie; a personalidade de um ovo já está nos genes. */
    private void buildBond(List<Entry> out) {
        Personality p = genome.personality();
        header(out, Component.translatable("poisondragons.dna.summary.bond"));
        if (target instanceof EntityDragonBase dragon && dragon.isTame()) {
            DragonBond bond = DragonBond.of(dragon);
            text(out, Component.translatable("poisondragons.bond.friendship", bond.percent()), bond.isBestFriend() ? GREEN : INK);
        }
        MutableComponent words = Component.translatable(p.mood().translationKey());
        for (String w : p.words()) {
            words.append(", ").append(Component.translatable("poisondragons.trait." + w));
        }
        wrapped(out, Component.translatable("poisondragons.bond.personality", words), INK, W - 148);
        text(out, Component.translatable("poisondragons.bond.favorite", Component.translatable(p.favorite().translationKey())), INK);
        for (com.glitchcat.poisondragons.bond.Quirk q : p.quirks()) {
            wrapped(out, Component.translatable("poisondragons.bond.quirk", Component.translatable(q.translationKey()), Component.translatable(q.translationKey() + ".desc")), INK, W - 148);
        }
        int mutagen = target instanceof EntityDragonBase fed ? com.glitchcat.poisondragons.genetics.Mutagen.tier(fed) : 0;
        if (mutagen > 0) {
            wrapped(out, Component.translatable("poisondragons.mutagen.active", Component.translatable(com.glitchcat.poisondragons.genetics.Mutagen.nameKey(mutagen)),
                    (int) com.glitchcat.poisondragons.genetics.Mutagen.chanceFactor(mutagen)), GREEN, W - 148);
        }
        BondPerk perk = BondPerk.ofType(genome.dragonType);
        if (perk != null) {
            boolean on = target instanceof EntityDragonBase dragon && dragon.isTame() && DragonBond.of(dragon).isBestFriend();
            wrapped(out, Component.translatable("poisondragons.bond.at_full", Component.translatable(perk.translationKey())), on ? GREEN : FADED, W - 148);
        }
        gap(out);
    }

    /** A forma transcendida e o que falta para o próximo estágio; num dragão comum, quando ele pode tentar. */
    private void buildForm(List<Entry> out) {
        if (!(target instanceof EntityDragonBase dragon)) {
            return;
        }
        Ascension form = Transcendence.form(dragon);
        int days = dragon.getAgeInDays();
        if (form == null && (dragon.getDragonStage() < Transcendence.STAGE_READY || Ascension.ofType(genome.dragonType) == null)) {
            return;
        }
        header(out, Component.translatable("poisondragons.dna.summary.form"));
        if (form == null) {
            boolean ready = days >= PDConfig.TRANSCEND_DAYS.get();
            wrapped(out, ready ? Component.translatable("poisondragons.dna.form.ready")
                    : Component.translatable("poisondragons.dna.form.young", PDConfig.TRANSCEND_DAYS.get(), days), ready ? GREEN : FADED, W - 148);
        } else {
            text(out, AscendedLook.of(dragon).fullName(), INK);
            wrapped(out, form.description(), INK, W - 148);
            boolean top = Transcendence.isStageSeven(dragon);
            wrapped(out, top ? Component.translatable("poisondragons.dna.form.stage_seven", Math.round(PDConfig.STAGE_SEVEN_BONUS.get() * 100D))
                    : Component.translatable("poisondragons.dna.form.stage_six", PDConfig.STAGE_SEVEN_DAYS.get(), days), top ? GREEN : FADED, W - 148);
        }
        gap(out);
    }

    private List<Entry> buildSummary() {
        List<Entry> out = new ArrayList<>();
        buildForm(out);
        DragonMorphology m = genome.morphology();
        DragonPhenotype ph = genome.phenotype();
        buildBond(out);
        if (genome.rank() != DragonRank.NONE) {
            DragonRank rank = genome.rank();
            header(out, Component.translatable("poisondragons.dna.summary.rank"));
            text(out, Component.translatable(rank.translationKey()), RED);
            wrapped(out, Component.translatable("poisondragons.dna.summary.rank.effects", oneDecimal((rank.size - 1F) * 100F), oneDecimal(rank.stats * 100D),
                    String.format(java.util.Locale.US, "%,d", rank.transcendOneIn(PDConfig.TRANSCEND_CHANCE.get()))), INK, W - 148);
            wrapped(out, Component.translatable(rank.translationKey() + ".desc"), FADED, W - 148);
            gap(out);
        }
        header(out, Component.translatable("poisondragons.dna.summary.body"));
        MutableComponent wings = Component.translatable("poisondragons.dna.summary.wings", m.wingPairs() * 2);
        if (m.wingPairs() > 1) {
            StringBuilder sizes = new StringBuilder(" (");
            for (int i = 0; i < m.wingPairs(); i++) {
                sizes.append(i == 0 ? "" : " / ").append(Math.round(m.wingScales()[i] * 100)).append('%');
            }
            wings.append(sizes.append(')').toString());
        }
        text(out, wings, INK);
        MutableComponent horns = Component.empty();
        for (int i = 0; i < m.horns().length; i++) {
            if (i > 0) {
                horns.append(" + ");
            }
            horns.append(Component.translatable(m.horns()[i].translationKey()));
        }
        if (m.crystalBones()) {
            MutableComponent bones = Component.translatable(m.bones()[0].translationKey());
            if (m.bones().length > 1) {
                bones.append(" + ").append(Component.translatable(m.bones()[1].translationKey()));
            }
            text(out, Component.translatable("poisondragons.dna.summary.bones", bones), INK);
        }
        boolean classicOnly = m.horns().length == 1 && m.horns()[0] == HornShape.CLASSIC;
        text(out, Component.translatable("poisondragons.dna.summary.horns", horns,
                classicOnly ? "100%" : Math.round(m.hornSize() * 100) + "%"), INK);
        text(out, Component.translatable("poisondragons.dna.summary.eyes_legs", m.eyes(), m.legs()), INK);
        text(out, Component.translatable("poisondragons.dna.summary.tails_heads", m.tails(), m.heads()), INK);
        if (m.forks() > 0) {
            text(out, Component.translatable("poisondragons.dna.summary.forks", m.forks()), INK);
        }
        MutableComponent temps = Component.empty();
        for (int i = 0; i < m.headTemperaments().length; i++) {
            if (i > 0) {
                temps.append(" / ");
            }
            Temperament t = m.headTemperaments()[i];
            temps.append(Component.translatable(t.translationKey()));
        }
        text(out, Component.translatable(m.heads() > 1 ? "poisondragons.dna.summary.temperaments" : "poisondragons.dna.summary.temperament", temps), INK);
        text(out, Component.translatable("poisondragons.dna.summary.covering", Component.translatable(m.covering().translationKey())), INK);
        Component hidden = genome.carriesHiddenPattern() ? Component.translatable(genome.hiddenPattern().translationKey())
                : Component.translatable("poisondragons.lens.none");
        text(out, Component.translatable("poisondragons.dna.summary.pattern", Component.translatable(ph.pattern().translationKey()), hidden), INK);
        List<Component> shine = new ArrayList<>();
        if (m.chrome()) {
            shine.add(Component.translatable("poisondragons.dna.allele.chrome"));
        }
        if (m.luminous() > 0) {
            shine.add(Component.translatable("poisondragons.dna.luminous." + m.luminous()));
        }
        if (ph.glow()) {
            shine.add(Component.translatable("poisondragons.dna.allele.glow"));
        }
        if (ph.albino()) {
            shine.add(Component.translatable("poisondragons.dna.allele.albino"));
        }
        if (ph.melanistic()) {
            shine.add(Component.translatable("poisondragons.dna.allele.melanistic"));
        }
        if (ph.heterochromic()) {
            shine.add(Component.translatable("poisondragons.dna.allele.heterochromia"));
        }
        if (ph.neonEyes()) {
            shine.add(Component.translatable("poisondragons.dna.allele.fluorescent_eyes"));
        }
        if (m.glowingBones()) {
            shine.add(Component.translatable("poisondragons.dna.allele.glowing_bones"));
        }
        if (m.metallicBones()) {
            shine.add(Component.translatable("poisondragons.dna.allele.metallic_bones"));
        }
        if (m.titanWings()) {
            shine.add(Component.translatable("poisondragons.dna.allele.titan_wings"));
        }
        if (m.prognathism() > 0F) {
            shine.add(Component.translatable("poisondragons.dna.allele.prognathism"));
        }
        MutableComponent shineText = Component.empty();
        for (int i = 0; i < shine.size(); i++) {
            if (i > 0) {
                shineText.append(", ");
            }
            shineText.append(shine.get(i));
        }
        text(out, Component.translatable("poisondragons.dna.summary.special",
                shine.isEmpty() ? Component.translatable("poisondragons.lens.none") : shineText), INK);
        if (!genome.expressed) {
            gap(out);
            text(out, Component.translatable("poisondragons.dna.summary.dormant"), GOLD);
        }

        gap(out);
        header(out, Component.translatable("poisondragons.dna.summary.mutations"));
        List<Mutations.Found> found = Mutations.of(genome);
        if (found.isEmpty()) {
            text(out, Component.translatable("poisondragons.dna.summary.no_mutations"), FADED);
        }
        for (Mutations.Found f : found) {
            mutationLine(out, f);
        }

        gap(out);
        header(out, Component.translatable("poisondragons.dna.summary.effects"));
        text(out, Component.translatable("poisondragons.dna.summary.speed", pct(m.groundSpeedMultiplier()), pct(m.flightSpeedMultiplier())), INK);
        text(out, Component.translatable("poisondragons.dna.summary.attack", pct(m.attackMultiplier()), "+" + (int) m.armorBonus()), INK);
        if (m.armorToughness() > 0 || m.knockbackResistance() > 0) {
            text(out, Component.translatable("poisondragons.dna.summary.toughness", "+" + Math.round(m.armorToughness() * 10) / 10.0,
                    Math.round(m.knockbackResistance() * 100) + "%"), INK);
        }
        if (m.lightLevel() > 0) {
            text(out, Component.translatable("poisondragons.dna.summary.light", m.lightLevel()), INK);
        }
        if (m.freezeImmune()) {
            text(out, Component.translatable("poisondragons.dna.summary.freeze"), INK);
        }

        gap(out);
        header(out, Component.translatable("poisondragons.dna.summary.interactions"));
        List<String> inter = new ArrayList<>(m.interactions());
        if (ph.albino()) {
            inter.add("poisondragons.interaction.albino_hides");
        }
        if (ph.melanistic() && m.chrome()) {
            inter.add("poisondragons.interaction.gunmetal");
        }
        if (inter.isEmpty()) {
            text(out, Component.translatable("poisondragons.dna.summary.no_interactions"), FADED);
        }
        for (String key : inter) {
            text(out, Component.literal("• ").append(Component.translatable(key)), GREEN);
        }
        return out;
    }

    /** "5.5" ou "10". */
    private static String oneDecimal(double v) {
        return new java.text.DecimalFormat("0.#", java.text.DecimalFormatSymbols.getInstance(java.util.Locale.US)).format(v);
    }

    private List<Entry> buildGenes() {
        List<Entry> out = new ArrayList<>();
        boolean known = genome.mother() != null && genome.father() != null;
        text(out, Component.translatable(known ? "poisondragons.dna.genes.known" : "poisondragons.dna.genes.unknown"), FADED);
        GeneTable.Group group = null;
        for (GeneTable.Row r : rows) {
            if (r.gene().group != group) {
                group = r.gene().group;
                gap(out);
                header(out, Component.translatable(group.translationKey()));
            }
            out.add(geneRow(r));
        }
        return out;
    }

    private Entry geneRow(GeneTable.Row r) {
        Painter p = (g, x, y, w) -> {
            Component name = Component.translatable(r.gene().translationKey());
            g.drawString(font, name, x, y, INK, false);
            int nx = x + font.width(name) + 4;
            Component mode = Component.translatable(r.gene().mode.translationKey());
            int rightW = expressedWidth(r);
            g.drawString(font, fit(mode, w - (nx - x) - rightW - 6), nx, y, modeColor(r.gene().mode), false);
            drawValue(g, x + w - rightW, y, r.expressed(), r.expressedColor(), ink(r.expressedRarity()));

            int y2 = y + 10;
            int half = (int) (w * 0.4F);
            drawAllele(g, x, y2, "♀", r.mother(), r.motherColor(), r.motherTag(), r.motherMutated(), half - 4, r.motherRarity());
            drawAllele(g, x + half, y2, "♂", r.father(), r.fatherColor(), r.fatherTag(), r.fatherMutated(), half - 4, r.fatherRarity());
            Component src = Component.translatable(r.source().translationKey() + ".short");
            g.drawString(font, src, x + half * 2, y2, FADED, false);
            Component chance = Float.isNaN(r.chance()) ? Component.literal("—")
                    : r.chance() == 0F && r.mutated() ? Component.literal("✦").withStyle(ChatFormatting.DARK_PURPLE)
                    : Component.literal(Math.round(r.chance() * 100) + "%");
            g.drawString(font, chance, x + w - font.width(chance), y2, chanceColor(r.chance()), false);
        };
        List<Component> tip = new ArrayList<>();
        tip.add(Component.translatable(r.gene().translationKey()).withStyle(ChatFormatting.GREEN));
        tip.add(Component.translatable(r.gene().descriptionKey()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable(r.gene().mode.translationKey()).withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(": ").append(Component.translatable(r.gene().mode.descriptionKey())).withStyle(ChatFormatting.GRAY)));
        tip.add(Component.translatable(r.source().translationKey()).withStyle(ChatFormatting.AQUA));
        if (r.expressedRarity() != null) {
            tip.add(Component.translatable("poisondragons.dna.rarity.shown", rarityName(r.expressedRarity())).withStyle(ChatFormatting.GRAY));
        }
        for (MutationRarity hidden : new MutationRarity[]{r.motherRarity(), r.fatherRarity()}) {
            if (hidden != null && hidden != r.expressedRarity()) {
                tip.add(Component.translatable("poisondragons.dna.rarity.carried", rarityName(hidden)).withStyle(ChatFormatting.GRAY));
                break;
            }
        }
        if (Float.isNaN(r.chance())) {
            tip.add(Component.translatable("poisondragons.dna.chance.unknown").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tip.add(Component.translatable("poisondragons.dna.chance.known", Math.round(r.chance() * 100) + "%").withStyle(ChatFormatting.GRAY));
        }
        if (r.mutated()) {
            tip.add(Component.translatable(r.motherMutated() && r.fatherMutated() ? "poisondragons.dna.mutated.both"
                    : r.motherMutated() ? "poisondragons.dna.mutated.mother" : "poisondragons.dna.mutated.father").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if ("recessive".equals(r.motherTag()) || "recessive".equals(r.fatherTag())) {
            tip.add(Component.translatable("poisondragons.dna.carrier").withStyle(ChatFormatting.GOLD));
        }
        tip.add(Component.translatable("poisondragons.dna.pass_on").withStyle(ChatFormatting.DARK_GRAY));
        return new Entry(23, p, tip);
    }

    private List<Entry> buildCross() {
        List<Entry> out = new ArrayList<>();
        if (partner == null || !partner.contains("Genes")) {
            wrapped(out, Component.translatable("poisondragons.dna.cross.none"), FADED);
            return out;
        }
        DragonGenome other = DragonGenome.fromTag(partner.getCompound("Genes"));
        String otherName = partner.getString("Name");
        boolean otherMale = partner.getBoolean("Male");
        boolean selfMale = target instanceof EntityDragonBase d && d.isMale();
        Component selfName = getTitle();
        DragonGenome mother = otherMale ? genome : other;
        DragonGenome father = otherMale ? other : genome;
        Component motherName = otherMale ? selfName : Component.literal(otherName);
        Component fatherName = otherMale ? Component.literal(otherName) : selfName;
        text(out, Component.literal("♀ ").append(motherName).append("  ×  ♂ ").append(fatherName), INK);
        if (!GeneTable.compatible(genome, other)) {
            wrapped(out, Component.translatable("poisondragons.dna.cross.incompatible"), RED);
            return out;
        }
        if (selfMale == otherMale) {
            wrapped(out, Component.translatable("poisondragons.dna.cross.same_sex"), RED);
        }
        wrapped(out, Component.translatable("poisondragons.dna.cross.note"), FADED);
        GeneTable.Group group = null;
        for (GeneTable.Gene<?, ?> gene : GeneTable.GENES) {
            if (gene.group != group) {
                group = gene.group;
                gap(out);
                header(out, Component.translatable(group.translationKey()));
            }
            out.add(outcomeRow(gene, gene.predict(mother, father)));
        }
        return out;
    }

    private Entry outcomeRow(GeneTable.Gene<?, ?> gene, List<GeneTable.Outcome> outcomes) {
        int labelW = 96;
        int areaW = W - 12 - 26 - labelW;
        // quebra os resultados em linhas que cabem na largura
        List<List<GeneTable.Outcome>> lines = new ArrayList<>();
        List<GeneTable.Outcome> cur = new ArrayList<>();
        int used = 0;
        for (GeneTable.Outcome o : outcomes) {
            int ow = outcomeWidth(o) + 8;
            if (!cur.isEmpty() && used + ow > areaW) {
                lines.add(cur);
                cur = new ArrayList<>();
                used = 0;
            }
            cur.add(o);
            used += ow;
        }
        lines.add(cur);
        Painter p = (g, x, y, w) -> {
            g.drawString(font, fit(Component.translatable(gene.translationKey()), labelW - 4), x, y, INK, false);
            int ly = y;
            for (List<GeneTable.Outcome> line : lines) {
                int ox = x + labelW;
                for (GeneTable.Outcome o : line) {
                    ox = drawValue(g, ox, ly, o.label(), o.color(), ink(o.rarity()));
                    Component c = Component.literal(" " + Math.round(o.chance() * 100) + "%");
                    g.drawString(font, c, ox, ly, chanceColor(o.chance()), false);
                    ox += font.width(c) + 8;
                }
                ly += 10;
            }
        };
        List<Component> tip = List.of(Component.translatable(gene.translationKey()).withStyle(ChatFormatting.GREEN),
                Component.translatable(gene.descriptionKey()).withStyle(ChatFormatting.GRAY),
                Component.translatable(gene.mode.translationKey()).withStyle(ChatFormatting.YELLOW)
                        .append(Component.literal(": ").append(Component.translatable(gene.mode.descriptionKey())).withStyle(ChatFormatting.GRAY)));
        return new Entry(lines.size() * 10 + 3, p, tip);
    }

    // ------------------------------------------------------------------------------------------------ peças

    /** "◆ 9 caudas ......... Lendário", na cor da raridade; as escondidas (portador) em tom apagado. */
    private void mutationLine(List<Entry> out, Mutations.Found f) {
        Component rarity = Component.translatable(f.rarity().translationKey());
        MutableComponent label = f.label().copy();
        if (!f.shown()) {
            label.append(Component.translatable("poisondragons.dna.summary.hidden_mark"));
        }
        out.add(new Entry(10, (g, x, y, w) -> {
            int gem = f.rarity().ink;
            int rw = font.width(rarity);
            g.drawString(font, "◆", x, y, f.shown() ? gem : FADED, false);
            int tx = x + font.width("◆ ");
            g.drawString(font, fit(label, w - (tx - x) - rw - 4), tx, y, f.shown() ? INK : FADED, false);
            g.drawString(font, rarity, x + w - rw, y, gem, false);
        }, List.of(f.label().copy().withStyle(f.rarity().chat),
                Component.translatable(f.rarity().translationKey()).withStyle(f.rarity().chat)
                        .append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
                        .append(Component.translatable("poisondragons.inheritance." + f.inheritance()).withStyle(ChatFormatting.YELLOW)),
                Component.translatable("poisondragons.inheritance." + f.inheritance() + ".desc").withStyle(ChatFormatting.GRAY),
                Component.translatable(f.shown() ? "poisondragons.dna.summary.shown.desc" : "poisondragons.dna.summary.hidden.desc")
                        .withStyle(ChatFormatting.DARK_GRAY))));
    }

    private void header(List<Entry> out, Component text) {
        out.add(new Entry(12, (g, x, y, w) -> {
            g.drawString(font, text, x, y + 1, GREEN, false);
            int tx = x + font.width(text) + 4;
            VanillaGui.line(g, tx, x + w, y + 5);
        }, null));
    }

    private void text(List<Entry> out, Component text, int color) {
        out.add(new Entry(10, (g, x, y, w) -> g.drawString(font, fit(text, w), x, y, color, false), font.width(text) > W - 148 ? List.of(text) : null));
    }

    private void wrapped(List<Entry> out, Component text, int color) {
        wrapped(out, text, color, W - 40);
    }

    private void wrapped(List<Entry> out, Component text, int color, int width) {
        for (FormattedCharSequence line : font.split(text, width)) {
            out.add(new Entry(10, (g, x, y, ww) -> g.drawString(font, line, x, y, color, false), null));
        }
    }

    private void gap(List<Entry> out) {
        out.add(new Entry(4, (g, x, y, w) -> {
        }, null));
    }

    private int expressedWidth(GeneTable.Row r) {
        return r.expressedColor() >= 0 ? 18 : Math.min(110, font.width(r.expressed()));
    }

    private int outcomeWidth(GeneTable.Outcome o) {
        return (o.color() >= 0 ? 14 : font.width(o.label())) + font.width(" 100%");
    }

    /** Valor de um gene: quadradinho de cor (cores) ou texto. Devolve o x depois do valor. */
    private int drawValue(GuiGraphics g, int x, int y, Component label, int color, int ink) {
        if (color >= 0) {
            g.fill(x, y, x + 14, y + 8, 0xFF373737);
            g.fill(x + 1, y + 1, x + 13, y + 7, 0xFF000000 | color);
            return x + 14;
        }
        Component fitted = fit(label, 110);
        g.drawString(font, fitted, x, y, ink, false);
        return x + font.width(fitted);
    }

    private void drawAllele(GuiGraphics g, int x, int y, String sign, Component label, int color, @Nullable String tag,
                            boolean mutated, int maxW, @Nullable MutationRarity rarity) {
        g.drawString(font, sign, x, y, sign.equals("♀") ? 0x9A3E6A : 0x2E5A9A, false);
        int ax = x + font.width(sign) + 2;
        Component tagText = tag == null ? null : Component.translatable("poisondragons.dna.tag." + tag);
        int tagW = tagText == null ? 0 : font.width(tagText) + 3;
        int mutW = mutated ? font.width("✦") + 2 : 0;
        int end;
        if (color >= 0) {
            end = drawValue(g, ax, y, label, color, INK);
        } else {
            Component fitted = fit(label, Math.max(12, maxW - (ax - x) - tagW - mutW));
            g.drawString(font, fitted, ax, y, ink(rarity), false);
            end = ax + font.width(fitted);
        }
        if (tagText != null) {
            g.drawString(font, tagText, end + 3, y, tagColor(tag), false);
            end += tagW;
        }
        if (mutated) {
            g.drawString(font, "✦", end + 2, y, PURPLE, false);
        }
    }

    private Component fit(Component text, int maxW) {
        if (font.width(text) <= maxW) {
            return text;
        }
        FormattedText cut = font.substrByWidth(text, Math.max(0, maxW - font.width("…")));
        return Component.literal(cut.getString() + "…").withStyle(text.getStyle());
    }

    /** Cor do texto de um valor: a da raridade, se for mutação. */
    private static int ink(@Nullable MutationRarity rarity) {
        return rarity == null ? INK : rarity.ink;
    }

    private static Component rarityName(MutationRarity rarity) {
        return Component.translatable(rarity.translationKey()).withStyle(rarity.chat);
    }

    private static int modeColor(GeneTable.Mode mode) {
        return switch (mode) {
            case RECESSIVE -> 0x8A4A1A;
            case DOMINANCE, DOMINANT, PER_HEAD -> 0x2E5A9A;
            case INCOMPLETE -> GOLD;
            default -> FADED;
        };
    }

    private static int tagColor(String tag) {
        return switch (tag) {
            case "dominant" -> 0x2E5A9A;
            case "recessive" -> 0x8A4A1A;
            case "mutant" -> PURPLE;
            case "partial" -> GOLD;
            default -> FADED;
        };
    }

    private static int chanceColor(float chance) {
        if (Float.isNaN(chance)) {
            return FADED;
        }
        return chance >= 0.75F ? GREEN : chance >= 0.5F ? 0x4F6B1F : chance >= 0.25F ? GOLD : RED;
    }

    private static String pct(double mul) {
        return Math.round(mul * 100) + "%";
    }

    // ------------------------------------------------------------------------------------------------ entrada

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < TABS.length; i++) {
            if (VanillaGui.overTab(mouseX, mouseY, tabX(i), top)) {
                tab = i;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll[tab] -= delta * 20;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 258) { // Tab
            tab = (tab + 1) % 3;
            return true;
        }
        if (key == 264) { // seta para baixo
            scroll[tab] += 20;
            return true;
        }
        if (key == 265) {
            scroll[tab] -= 20;
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Usado pela vitrine para fotografar cada aba. */
    public void setTab(int tab) {
        this.tab = Mth.clamp(tab, 0, 2);
    }

    public void setScroll(double value) {
        this.scroll[tab] = value;
    }
}
