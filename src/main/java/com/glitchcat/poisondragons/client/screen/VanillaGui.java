package com.glitchcat.poisondragons.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * As peças das telas do jogo: painel cinza, encaixe de slot, abas e barra de rolagem do inventário criativo e corações.
 * Usa as texturas do próprio Minecraft, então um pacote de recursos que muda os menus muda estas telas também.
 */
final class VanillaGui {
    private static final ResourceLocation PANEL = new ResourceLocation("textures/gui/demo_background.png");
    private static final ResourceLocation TABS = new ResourceLocation("textures/gui/container/creative_inventory/tabs.png");
    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");

    /** Cor dos títulos dos menus do jogo. */
    static final int INK = 0x404040;
    static final int FADED = 0x666666;
    static final int GREEN = 0x1D5E22;

    static final int TAB_W = 26;
    /** Quanto da aba aparece acima do painel. */
    static final int TAB_RISE = 28;

    private VanillaGui() {
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.blitNineSliced(PANEL, x, y, w, h, 4, 248, 166, 0, 0);
    }

    /** Rebaixo como o de um slot. */
    static void inset(GuiGraphics g, int x, int y, int w, int h, int fill) {
        g.fill(x, y, x + w - 1, y + h - 1, 0xFF373737);
        g.fill(x + 1, y + 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + w - 1, y, x + w, y + 1, 0xFF8B8B8B);
        g.fill(x, y + h - 1, x + 1, y + h, 0xFF8B8B8B);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    /** Fio em relevo, como a emenda entre as partes de um menu. */
    static void line(GuiGraphics g, int x0, int x1, int y) {
        g.fill(x0, y, x1, y + 1, 0xFF8B8B8B);
        g.fill(x0, y + 1, x1, y + 2, 0xFFFFFFFF);
    }

    /** Aba do inventário criativo, com um item de ícone. {@code y} é o topo do painel. */
    static void tab(GuiGraphics g, int x, int y, boolean active, ItemStack icon) {
        g.blit(TABS, x, y - TAB_RISE, TAB_W, active ? 32 : 0, TAB_W, active ? 32 : TAB_RISE);
        g.renderItem(icon, x + 5, y - TAB_RISE + 9);
    }

    static boolean overTab(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + TAB_W && mouseY >= y - TAB_RISE && mouseY < y;
    }

    /** Trilho e botão da barra de rolagem; {@code at} vai de 0 a 1. */
    static void scrollbar(GuiGraphics g, int x, int y, int h, double at, boolean enabled) {
        inset(g, x, y, 14, h, 0xFF8B8B8B);
        g.blit(TABS, x + 1, y + 1 + (int) Math.round((h - 17) * at), enabled ? 232 : 244, 0, 12, 15);
    }

    /** Fileira de corações: {@code full} cheios de {@code total}. */
    static void hearts(GuiGraphics g, int x, int y, int full, int total) {
        for (int i = 0; i < total; i++) {
            g.blit(ICONS, x + i * 9, y, 16, 0, 9, 9);
            if (i < full) {
                g.blit(ICONS, x + i * 9, y, 52, 0, 9, 9);
            }
        }
    }
}
