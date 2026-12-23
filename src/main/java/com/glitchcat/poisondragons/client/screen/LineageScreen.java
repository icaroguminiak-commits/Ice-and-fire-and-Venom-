package com.glitchcat.poisondragons.client.screen;

import com.glitchcat.poisondragons.transcend.Transcendence;
import com.glitchcat.poisondragons.bond.DragonBond;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.genetics.DragonGenetics;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.DragonPhenotype;
import com.glitchcat.poisondragons.genetics.PatternType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Tela da Lente de Linhagem: o genoma de um dragão ou de um ovo — cores expressas e os dois alelos de cada gene,
 * desenho expresso e escondido, recessivos (albino, melânico, brilho), genes quantitativos, geração e pais.
 */
public class LineageScreen extends Screen {
    private static final int W = 256;
    private static final int H = 226;
    private static final int INK = VanillaGui.INK;
    private static final int FADED = VanillaGui.FADED;

    private final Entity target;
    @Nullable
    private final DragonGenome genome;

    public LineageScreen(Entity target) {
        super(Component.translatable("item.poisondragons.lineage_lens"));
        this.target = target;
        DragonGenome g = DragonGenetics.get(target).orElse(null);
        if (g == null && target instanceof EntityDragonBase dragon) {
            g = DragonGenetics.getOrCreate(dragon);
        }
        this.genome = g;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int left = (this.width - W) / 2;
        int top = (this.height - H) / 2;
        VanillaGui.panel(g, left, top, W, H);

        boolean egg = !(target instanceof EntityDragonBase);
        Component title = target.hasCustomName() ? target.getCustomName() : target.getType().getDescription();
        g.drawString(font, title, left + 10, top + 8, INK, false);

        if (genome == null) {
            Component none = Component.translatable("poisondragons.lens.no_genome");
            g.drawString(font, none, left + (W - font.width(none)) / 2, top + 110, FADED, false);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }
        DragonPhenotype ph = genome.phenotype();

        VanillaGui.inset(g, left + 10, top + 21, 102, 112, 0xFF000000);
        // prévia do dragão (ou do ovo) girando devagar
        if (target instanceof LivingEntity living) {
            int cx = left + 61;
            int cy = top + 108;
            // o modelo do dragão é bem maior que a caixa de colisão: escala pelo tamanho de renderização
            float size = target instanceof EntityDragonBase dragon ? Math.max(1.0F, dragon.getRenderSize()) : 0.5F;
            int scale = (int) Mth.clamp(70.0F / size, 3.0F, 60.0F);
            float spin = (System.currentTimeMillis() % 12000L) / 12000.0F;
            g.enableScissor(left + 11, top + 22, left + 111, top + 132);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, cy, scale, (float) Math.sin(spin * Mth.TWO_PI) * 60.0F, -10.0F, living);
            g.disableScissor();
        }

        // ficha à esquerda
        int x = left + 11;
        int y = top + 140;
        line(g, x, y, Component.translatable("poisondragons.dragon_type." + genome.dragonType), INK);
        if (target instanceof EntityDragonBase dragon) {
            line(g, x, y + 10, Component.translatable(dragon.isMale() ? "poisondragons.lens.male" : "poisondragons.lens.female")
                    .append(" · ").append(Component.translatable("poisondragons.lens.stage", Transcendence.stage(dragon))), INK);
        } else {
            line(g, x, y + 10, Component.translatable("poisondragons.lens.egg"), INK);
        }
        line(g, x, y + 20, Component.translatable("poisondragons.lens.generation", genome.generation), INK);
        line(g, x, y + 32, Component.translatable("poisondragons.lens.parents"), FADED);
        line(g, x, y + 42, parent(genome.motherName, genome.generation).copy().append(" ♀"), INK);
        line(g, x, y + 52, parent(genome.fatherName, genome.generation).copy().append(" ♂"), INK);

        if (target instanceof EntityDragonBase dragon && dragon.isTame()) {
            int friendship = DragonBond.of(dragon).percent();
            Component label = Component.translatable("poisondragons.bond.short");
            g.drawString(font, label, x, y + 66, INK, false);
            int bar = font.width(label) + 4, room = 102 - bar;
            VanillaGui.inset(g, x + bar, y + 66, room, 7, 0xFF8B8B8B);
            g.fill(x + bar + 1, y + 67, x + bar + 1 + friendship * (room - 2) / 100, y + 72, friendship >= 100 ? 0xFFE0488C : 0xFFC83C3C);
        }

        // genes à direita
        int rx = left + 118;
        int ry = top + 24;
        gene(g, rx, ry, "primary", ph.primary(), genome.primary);
        gene(g, rx, ry + 11, "secondary", ph.secondary(), genome.secondary);
        gene(g, rx, ry + 22, "pattern_color", ph.patternColor(), genome.patternColor);
        gene(g, rx, ry + 33, "eye", ph.eye(), genome.eye);
        gene(g, rx, ry + 44, "horn", ph.horn(), genome.horn);

        int py = ry + 60;
        line(g, rx, py, Component.translatable("poisondragons.lens.pattern").append(": ")
                .append(Component.translatable(ph.pattern().translationKey())), INK);
        PatternType hidden = genome.carriesHiddenPattern() ? genome.hiddenPattern() : null;
        line(g, rx, py + 10, Component.translatable("poisondragons.lens.hidden",
                hidden == null ? Component.translatable("poisondragons.lens.none") : Component.translatable(hidden.translationKey())), FADED);

        int ty = py + 24;
        trait(g, rx, ty, "albino", genome.albino);
        trait(g, rx, ty + 10, "melanistic", genome.melanistic);
        trait(g, rx, ty + 20, "glow", genome.glow);

        int by = ty + 34;
        bar(g, rx, by, "density", ph.density());
        bar(g, rx, by + 10, "scale", ph.scale());
        bar(g, rx, by + 20, "contrast", ph.contrast());
        bar(g, rx, by + 30, "countershade", ph.countershade());

        super.render(g, mouseX, mouseY, partialTick);
    }

    private Component parent(String name, int generation) {
        if (name != null && !name.isEmpty()) {
            return Component.literal(name);
        }
        return Component.translatable(generation == 0 ? "poisondragons.lens.unknown" : "poisondragons.lens.wild");
    }

    private void line(GuiGraphics g, int x, int y, Component text, int color) {
        g.drawString(font, text, x, y, color, false);
    }

    /** Rótulo, a cor expressa (quadrado maior) e os dois alelos (quadradinhos: mãe, pai). */
    private void gene(GuiGraphics g, int x, int y, String key, int expressed, int[] alleles) {
        g.drawString(font, Component.translatable("poisondragons.lens.gene." + key), x, y, INK, false);
        int sx = x + 64;
        swatch(g, sx, y - 1, 16, 9, expressed);
        swatch(g, sx + 20, y, 7, 7, alleles[0]);
        swatch(g, sx + 29, y, 7, 7, alleles[1]);
    }

    private static void swatch(GuiGraphics g, int x, int y, int w, int h, int rgb) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF373737);
        g.fill(x, y, x + w, y + h, 0xFF000000 | rgb);
    }

    private void trait(GuiGraphics g, int x, int y, String key, boolean[] alleles) {
        String state = alleles[0] && alleles[1] ? "expressed" : alleles[0] || alleles[1] ? "carrier" : "absent";
        int color = "expressed".equals(state) ? VanillaGui.GREEN : "carrier".equals(state) ? 0x7A5200 : FADED;
        g.drawString(font, Component.translatable("poisondragons.lens.trait." + key), x, y, INK, false);
        g.drawString(font, Component.translatable("poisondragons.lens." + state), x + 64, y, color, false);
    }

    private void bar(GuiGraphics g, int x, int y, String key, float value) {
        g.drawString(font, Component.translatable("poisondragons.lens." + key), x, y, INK, false);
        int bx = x + 64;
        int bw = 54;
        VanillaGui.inset(g, bx - 1, y, bw + 2, 7, 0xFF8B8B8B);
        g.fill(bx, y + 1, bx + Math.round(bw * Mth.clamp(value, 0.0F, 1.0F)), y + 6, 0xFF3FA84A);
    }
}
