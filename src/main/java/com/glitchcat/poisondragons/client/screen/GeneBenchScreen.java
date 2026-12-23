package com.glitchcat.poisondragons.client.screen;

import com.glitchcat.poisondragons.bench.EggSurgery;
import com.glitchcat.poisondragons.bench.GeneBenchMenu;
import com.glitchcat.poisondragons.genetics.GeneSampling;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela da bancada genética: o ovo em cima, a seringa embaixo e, à direita, quanto o ovo ainda aguenta (em %), quantas
 * incisões são seguras e o risco da próxima. Feita com as peças dos menus do jogo ({@link VanillaGui}), como as telas do
 * Verificador de DNA e da Lente de Linhagem.
 */
public class GeneBenchScreen extends AbstractContainerScreen<GeneBenchMenu> {
    private static final int RED = 0x8E2A1E, GOLD = 0x7A5200;
    private static final int X = 54, W = 114, BAR_Y = 30;
    private Button inject;

    public GeneBenchScreen(GeneBenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = GeneBenchMenu.INVENTORY_Y + 83;
        this.inventoryLabelY = GeneBenchMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        this.inject = this.addRenderableWidget(Button.builder(Component.translatable("poisondragons.bench.inject"), b -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, GeneBenchMenu.INJECT);
            }
        }).bounds(this.leftPos + X, this.topPos + 86, W, 20).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        this.updateButton();
    }

    private void updateButton() {
        boolean ready = this.menu.ready();
        this.inject.active = ready;
        float risk = ready ? EggSurgery.risk(this.menu.egg()) : 0.0F;
        this.inject.setMessage(risk > 0.0F
                ? Component.translatable("poisondragons.bench.inject_risk", Math.round(risk * 100)).withStyle(ChatFormatting.RED)
                : Component.translatable("poisondragons.bench.inject"));
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.updateButton();
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
        int x = mouseX - this.leftPos, y = mouseY - this.topPos;
        if (this.menu.getCarried().isEmpty() && x >= X && x < X + W && y >= 18 && y < 74 && !this.menu.egg().isEmpty()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("poisondragons.bench.help_0", EggSurgery.limit(this.menu.egg())));
            lines.add(Component.translatable("poisondragons.bench.help_1").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("poisondragons.bench.help_2").withStyle(ChatFormatting.GRAY));
            g.renderTooltip(this.font, lines.stream().flatMap(c -> this.font.split(c, 210).stream()).toList(), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        VanillaGui.panel(g, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
        for (Slot slot : this.menu.slots) {
            VanillaGui.inset(g, this.leftPos + slot.x - 1, this.topPos + slot.y - 1, 18, 18, 0xFF8B8B8B);
        }
        this.needle(g, this.leftPos + GeneBenchMenu.EGG_X + 8, this.topPos + GeneBenchMenu.EGG_Y + 19);
        int x = this.leftPos + X, y = this.topPos + BAR_Y;
        VanillaGui.inset(g, x, y, W, 9, 0xFF2B2B2B);
        ItemStack egg = this.menu.egg();
        if (egg.isEmpty()) {
            return;
        }
        int inner = W - 2;
        float now = EggSurgery.endurance(egg, 0);
        int full = Math.round(inner * now);
        int color = now > 0.5F ? 0xFF3FB34F : now > 0.0F ? 0xFFE0A020 : 0xFFB02A1E;
        g.fill(x + 1, y + 1, x + 1 + full, y + 8, color);
        g.fill(x + 1, y + 1, x + 1 + full, y + 3, 0x50FFFFFF);
        if (this.menu.ready()) {
            // o que a próxima incisão gasta, piscando
            int after = Math.round(inner * EggSurgery.endurance(egg, 1));
            float blink = 0.45F + 0.35F * Mth.sin(System.currentTimeMillis() % 1200L / 1200.0F * Mth.TWO_PI);
            g.fill(x + 1 + after, y + 1, x + 1 + full, y + 8, (int) (blink * 255) << 24 | 0xFFFFFF);
        }
        int limit = EggSurgery.limit(egg);
        for (int i = 1; i < limit; i++) {
            int at = x + 1 + Math.round(inner * i / (float) limit);
            g.fill(at, y + 1, at + 1, y + 8, 0x90000000);
        }
    }

    /** Um fio com gotas subindo da seringa para o ovo, quando os dois estão no lugar. */
    private void needle(GuiGraphics g, int x, int y) {
        boolean ready = this.menu.ready();
        g.fill(x - 1, y, x + 1, y + 20, 0xFF8B8B8B);
        g.fill(x, y, x + 1, y + 20, 0xFFFFFFFF);
        g.fill(x - 3, y + 1, x + 3, y + 2, 0xFF6E6E6E);
        g.fill(x - 2, y, x + 2, y + 1, 0xFF6E6E6E);
        if (ready) {
            int color = 0xFF000000 | com.glitchcat.poisondragons.item.ItemGeneSyringe.liquid(this.menu.syringe());
            int step = (int) (System.currentTimeMillis() / 90L % 7L);
            for (int d = step; d < 19; d += 7) {
                g.fill(x - 1, y + 18 - d, x + 1, y + 20 - d, color);
            }
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, VanillaGui.INK, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, VanillaGui.INK, false);
        ItemStack egg = this.menu.egg();
        g.drawString(this.font, Component.translatable("poisondragons.bench.endurance"), X, BAR_Y - 10, VanillaGui.INK, false);
        if (egg.isEmpty()) {
            boolean died = this.menu.result() == GeneBenchMenu.DIED;
            this.wrapped(g, Component.translatable(died ? "poisondragons.bench.died" : "poisondragons.bench.no_egg"), 46, died ? RED : VanillaGui.FADED);
            return;
        }
        Component percent = Component.literal(Math.round(EggSurgery.endurance(egg, 0) * 100) + "%");
        g.drawString(this.font, percent, X + W - this.font.width(percent), BAR_Y - 10, VanillaGui.INK, false);
        int left = EggSurgery.safeLeft(egg), limit = EggSurgery.limit(egg);
        g.drawString(this.font, Component.translatable("poisondragons.bench.safe", left, limit), X, 43, left > 1 ? VanillaGui.GREEN : left == 1 ? GOLD : RED, false);
        int risk = Math.round(EggSurgery.risk(egg) * 100);
        g.drawString(this.font, Component.translatable("poisondragons.bench.risk", risk), X, 54, risk > 0 ? RED : VanillaGui.INK, false);
        GeneSampling.Sample sample = EggSurgery.sample(this.menu.syringe());
        if (sample != null) {
            Component gene = Component.translatable(sample.gene().translationKey()).append(": ").append(sample.gene().alleleLabel(sample.carrier(), 0));
            this.wrapped(g, gene, 66, VanillaGui.INK);
        } else if (this.menu.result() == GeneBenchMenu.DONE) {
            this.wrapped(g, Component.translatable("poisondragons.bench.done"), 66, VanillaGui.GREEN);
        } else {
            this.wrapped(g, Component.translatable("poisondragons.bench.no_syringe"), 66, VanillaGui.FADED);
        }
    }

    private void wrapped(GuiGraphics g, Component text, int y, int color) {
        for (var line : this.font.split(text, W)) {
            if (y > 77) {
                return;
            }
            g.drawString(this.font, line, X, y, color, false);
            y += 9;
        }
    }
}
