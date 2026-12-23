package com.glitchcat.poisondragons.client.screen;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.collar.CollarSlot;
import com.github.alexthe666.iceandfire.client.gui.GuiDragon;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A moldura do slot do colar na tela do dragão (a textura do Ice and Fire não tem essa casa) e o colar-fantasma quando vazio. */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, value = Dist.CLIENT)
public final class CollarSlotFrame {
    private static final ResourceLocation GHOST = PoisonDragons.id("textures/gui/collar_slot.png");

    private CollarSlotFrame() {
    }

    @SubscribeEvent
    public static void onBackground(ContainerScreenEvent.Render.Background event) {
        if (!(event.getContainerScreen() instanceof GuiDragon screen)) {
            return;
        }
        Slot collar = null;
        for (Slot s : screen.getMenu().slots) {
            if (s instanceof CollarSlot) {
                collar = s;
                break;
            }
        }
        if (collar == null) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int x = screen.getGuiLeft() + collar.x - 1, y = screen.getGuiTop() + collar.y - 1;
        g.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        g.fill(x, y, x + 17, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + 17, 0xFF373737);
        g.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        if (!collar.hasItem()) {
            g.blit(GHOST, x + 1, y + 1, 0, 0, 16, 16, 16, 16);
        }
    }
}
