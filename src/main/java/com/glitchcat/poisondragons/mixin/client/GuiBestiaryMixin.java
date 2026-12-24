package com.glitchcat.poisondragons.mixin.client;

import com.github.alexthe666.iceandfire.client.gui.bestiary.GuiBestiary;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * O número da página no pé da folha. O Ice and Fire soma a margem da janela duas vezes, e os dois números caem um sobre o outro no
 * meio do texto. Só visual: se outro mod mexer no mesmo lugar, fica como era.
 */
@Mixin(GuiBestiary.class)
public abstract class GuiBestiaryMixin {

    @Redirect(method = "render", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;drawInBatch(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I"))
    private int poisondragons$pageNumber(Font font, String number, float x, float y, int color, boolean shadow, Matrix4f pose,
                                         MultiBufferSource buffer, Font.DisplayMode mode, int background, int light) {
        boolean right = Integer.parseInt(number) % 2 == 0;
        return font.drawInBatch(number, (right ? 294 : 96) - font.width(number) / 2F, 222, color, shadow, pose, buffer, mode, background, light);
    }
}
