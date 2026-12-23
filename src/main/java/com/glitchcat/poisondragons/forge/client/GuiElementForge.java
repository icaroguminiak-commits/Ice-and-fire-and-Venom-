package com.glitchcat.poisondragons.forge.client;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.forge.ContainerElementForge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * Tela das forjas dracônicas, com o mesmo layout do {@code GuiDragonForge} do Ice and Fire (176x166; barra de progresso
 * de 126x38 copiada de (0,166) da textura para (12,23)). Textura: {@code poisondragons:textures/gui/dragonforge_<dragão>.png}.
 */
public class GuiElementForge extends AbstractContainerScreen<ContainerElementForge> {
    private final ResourceLocation texture;

    public GuiElementForge(ContainerElementForge menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.texture = PoisonDragons.id("textures/gui/dragonforge_" + menu.dragon.id + ".png");
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 4210752, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 96 + 2, 4210752, false);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        graphics.blit(this.texture, x, y, 0, 0, this.imageWidth, this.imageHeight);
        int progress = this.menu.getCookProgress(126);
        if (progress > 0) {
            graphics.blit(this.texture, x + 12, y + 23, 0, 166, progress, 38);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
