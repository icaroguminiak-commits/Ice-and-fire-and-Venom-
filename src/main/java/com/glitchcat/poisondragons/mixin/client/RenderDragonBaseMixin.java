package com.glitchcat.poisondragons.mixin.client;

import com.github.alexthe666.iceandfire.client.render.entity.RenderDragonBase;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.glitchcat.poisondragons.client.render.DragonRenderState;
import com.glitchcat.poisondragons.client.texture.ProceduralDragonTextures;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dragões de fogo, gelo e raio nascidos de cruzamento (genoma expresso) usam a textura procedural; os selvagens ficam
 * com a textura original do Ice and Fire.
 */
@Mixin(value = RenderDragonBase.class, remap = false)
public abstract class RenderDragonBaseMixin {

    @Inject(method = {"getTextureLocation(Lcom/github/alexthe666/iceandfire/entity/EntityDragonBase;)Lnet/minecraft/resources/ResourceLocation;",
            "m_5478_(Lcom/github/alexthe666/iceandfire/entity/EntityDragonBase;)Lnet/minecraft/resources/ResourceLocation;"},
            at = @At("HEAD"), cancellable = true, require = 0)
    private void poisondragons$proceduralTexture(EntityDragonBase dragon, CallbackInfoReturnable<ResourceLocation> cir) {
        DragonRenderState state = DragonRenderState.of(dragon);
        ProceduralDragonTextures.Textures t = state == null ? null : state.textures(dragon);
        if (t != null) {
            cir.setReturnValue(t.body);
        }
    }
}
