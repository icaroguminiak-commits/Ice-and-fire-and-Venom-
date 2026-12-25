package com.glitchcat.poisondragons.client.screen;

import com.github.alexthe666.iceandfire.IceAndFire;
import com.github.alexthe666.iceandfire.client.gui.GuiDragon;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.PDConfig;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.network.PDNetwork;
import com.glitchcat.poisondragons.network.TranscendPacket;
import com.glitchcat.poisondragons.transcend.AscendedLook;
import com.glitchcat.poisondragons.transcend.Ascension;
import com.glitchcat.poisondragons.transcend.Transcendence;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * O botão "Transcender" na tela do dragão (a do inventário dele), logo acima do painel. Só existe quando o dragão está
 * pronto e é do jogador; depois de transcender, no lugar dele aparece o nome da forma.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, value = Dist.CLIENT)
public final class TranscendButton {
    private static final int WIDTH = 100;
    /** Medidas do painel do Ice and Fire. */
    private static final int PANEL_HEIGHT = 214;

    @Nullable
    private static Button button;
    @Nullable
    private static Component answer;

    private TranscendButton() {
    }

    @Nullable
    private static EntityDragonBase dragon() {
        return IceAndFire.PROXY.getReferencedMob() instanceof EntityDragonBase dragon ? dragon : null;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof GuiDragon screen)) {
            return;
        }
        button = null;
        answer = null;
        EntityDragonBase dragon = dragon();
        Player player = Minecraft.getInstance().player;
        if (dragon == null || player == null || !Transcendence.canAttempt(player, dragon)) {
            return;
        }
        Ascension form = Ascension.ofType(dragon.dragonType.getName());
        if (form == null) {
            return;
        }
        button = Button.builder(Component.translatable("poisondragons.transcend.button"),
                        b -> PDNetwork.CHANNEL.sendToServer(new TranscendPacket(dragon.getId(), true)))
                .bounds((screen.width - WIDTH) / 2, top(screen) - 24, WIDTH, 20)
                .tooltip(tooltip(form, 1.0D / Transcendence.oneIn(dragon)))
                .build();
        event.addListener(button);
        // quantas vezes ele já falhou só o servidor sabe: a resposta acerta a chance da dica
        PDNetwork.CHANNEL.sendToServer(new TranscendPacket(dragon.getId(), false));
    }

    private static Tooltip tooltip(Ascension form, double chance) {
        // os números seguem o idioma do jogo, não o do Windows
        Locale locale = Locale.forLanguageTag(Minecraft.getInstance().getLanguageManager().getSelected().replace('_', '-'));
        double oneIn = 1.0D / Math.max(chance, 1.0E-12D);
        NumberFormat f = NumberFormat.getNumberInstance(locale);
        f.setMaximumFractionDigits(oneIn < 10.0D ? 1 : 0);
        NumberFormat percent = NumberFormat.getNumberInstance(locale);
        percent.setMaximumFractionDigits(1);
        return Tooltip.create(Component.translatable("poisondragons.transcend.tooltip", form.displayName(), f.format(oneIn),
                PDConfig.TRANSCEND_GROWTH_EVERY.get(), percent.format(PDConfig.TRANSCEND_GROWTH_PERCENT.get())));
    }

    private static int top(GuiDragon screen) {
        return Math.max(26, (screen.height - PANEL_HEIGHT) / 2);
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof GuiDragon screen)) {
            return;
        }
        EntityDragonBase dragon = dragon();
        Ascension form = dragon == null ? null : Transcendence.form(dragon);
        GuiGraphics g = event.getGuiGraphics();
        if (form != null) {
            if (button != null) {
                button.visible = false;
            }
            g.drawCenteredString(Minecraft.getInstance().font, AscendedLook.of(dragon).fullName(), screen.width / 2,
                    Math.max(2, (screen.height - PANEL_HEIGHT) / 2 - 11), 0xFF000000 | AscendedLook.of(dragon).color);
        } else if (button != null && answer != null) {
            g.drawCenteredString(Minecraft.getInstance().font, answer, screen.width / 2,
                    Math.min(screen.height - 10, (screen.height + PANEL_HEIGHT) / 2 + 5), 0xFFE0E0E0); // embaixo: em cima não sobra lugar
        }
    }

    /** Resposta do servidor. */
    public static void onResult(Transcendence.Result result, int tries, double chance) {
        EntityDragonBase dragon = dragon();
        Ascension form = dragon == null ? null : Ascension.ofType(dragon.dragonType.getName());
        if (button != null && form != null) {
            button.setTooltip(tooltip(form, chance));
        }
        answer = switch (result) {
            case FAILED -> Component.translatable("poisondragons.transcend.failed", tries);
            case RESTING -> Component.translatable("poisondragons.transcend.resting");
            case NOT_ALLOWED -> Component.translatable("poisondragons.transcend.not_allowed");
            case SUCCESS, ASKED -> null;
        };
    }
}
