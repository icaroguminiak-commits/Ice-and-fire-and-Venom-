package com.glitchcat.poisondragons.mixin.client;

import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.iceandfire.client.model.animator.DragonTabulaModelAnimator;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.client.render.mutation.MutationRig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Depois que o Ice and Fire põe o modelo na pose do quadro, entram as partes extras das mutações. RETURN, e não TAIL: o
 * animador sai mais cedo com o dragão morto ou sem IA.
 */
@Mixin(value = DragonTabulaModelAnimator.class, remap = false)
public abstract class DragonAnimatorMixin {

    @Inject(method = "setRotationAngles(Lcom/github/alexthe666/citadel/client/model/TabulaModel;Lcom/github/alexthe666/iceandfire/entity/EntityDragonBase;FFFFFF)V",
            at = @At("RETURN"), require = 0)
    private void poisondragons$mutations(TabulaModel model, EntityDragonBase dragon, float limbSwing, float limbSwingAmount, float ageInTicks,
                                         float yaw, float pitch, float scale, CallbackInfo ci) {
        MutationRig.apply(model, dragon, ageInTicks);
    }
}
