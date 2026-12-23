package com.glitchcat.poisondragons.mixin.client;

import com.github.alexthe666.iceandfire.client.gui.GuiDragon;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.transcend.Transcendence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Na tela do dragão, o estágio que aparece é o de verdade, com o 6 e o 7. "m_7286_" é o nome do método no jogo. */
@Mixin(value = GuiDragon.class, remap = false)
public abstract class GuiDragonMixin {
    @Redirect(method = {"renderBg", "m_7286_"}, at = @At(value = "INVOKE",
            target = "Lcom/github/alexthe666/iceandfire/entity/EntityDragonBase;getDragonStage()I"))
    private int poisondragons$realStage(EntityDragonBase dragon) {
        return Transcendence.stage(dragon);
    }
}
