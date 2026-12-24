package com.glitchcat.poisondragons.gametest;

import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Os dragões da cena, de perfil, num quadriculado de fundo liso: a matéria-prima das ilustrações do bestiário
 * (tools/bestiario_arte.py). A mesma cena é fotografada no preto e no branco, e da diferença sai a transparência.
 */
final class BookPortraits extends Screen {
    private final int background;
    private final int columns;
    private final int rows;

    BookPortraits(boolean white, int columns, int rows) {
        super(Component.empty());
        this.background = white ? 0xFFFFFFFF : 0xFF000000;
        this.columns = columns;
        this.rows = rows;
    }

    /** Congela o jogo: a pose é a mesma nas duas fotos. */
    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, width, height, background);
        Minecraft mc = Minecraft.getInstance();
        List<EntityDragonBase> dragons = new ArrayList<>();
        mc.level.entitiesForRendering().forEach(e -> {
            if (e instanceof EntityDragonBase d) {
                dragons.add(d);
            }
        });
        dragons.sort(Comparator.comparingDouble(EntityDragonBase::getX));
        float cellW = (float) width / columns, cellH = (float) height / rows;
        var dispatcher = mc.getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        Lighting.setupForEntityInInventory();
        for (int i = 0; i < Math.min(dragons.size(), columns * rows); i++) {
            EntityDragonBase d = dragons.get(i);
            d.yBodyRot = d.yBodyRotO = d.yHeadRot = d.yHeadRotO = 0F;
            d.setYRot(0F);
            d.yRotO = 0F;
            d.setXRot(0F);
            d.xRotO = 0F;
            float scale = cellW * 0.36F / d.getRenderSize();
            g.pose().pushPose();
            g.pose().translate((i % columns + 0.5F) * cellW, (i / columns + 0.89F) * cellH, 1000F);
            g.pose().mulPoseMatrix(new Matrix4f().scaling(scale, scale, -scale));
            g.pose().mulPose(Axis.ZP.rotationDegrees(180F));
            g.pose().mulPose(Axis.XP.rotationDegrees(-22F));
            g.pose().mulPose(Axis.YP.rotationDegrees(-68F));
            dispatcher.render(d, 0, 0, 0, 0F, 1F, g.pose(), g.bufferSource(), 0xF000F0);
            g.flush();
            g.pose().popPose();
        }
        dispatcher.setRenderShadow(true);
        Lighting.setupFor3DItems();
    }
}
