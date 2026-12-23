package com.glitchcat.poisondragons.client.render;

import com.github.alexthe666.iceandfire.client.model.ModelDragonEgg;
import com.github.alexthe666.iceandfire.entity.EntityDragonEgg;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.DragonVariant;
import com.glitchcat.poisondragons.entity.EntityVariantEgg;
import com.glitchcat.poisondragons.entity.PoisonVariant;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * Ovos dos dragões deste mod: o modelo de ovo do Ice and Fire com a textura da variante. O ovo de um cruzamento já recebe
 * a variante mais próxima da cor herdada (GeneticsHooks), então a casca dá uma pista do filhote.
 */
public class RenderVariantEgg extends LivingEntityRenderer<EntityDragonEgg, ModelDragonEgg<EntityDragonEgg>> {
    private static final Map<DragonVariant, ResourceLocation> TEXTURES = new HashMap<>();

    public RenderVariantEgg(EntityRendererProvider.Context context) {
        super(context, new ModelDragonEgg<>(), 0.3F);
    }

    @Override
    protected boolean shouldShowName(EntityDragonEgg egg) {
        return egg.shouldShowName() && egg.hasCustomName();
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull EntityDragonEgg egg) {
        return TEXTURES.computeIfAbsent(egg instanceof EntityVariantEgg own ? own.getVariant() : PoisonVariant.JADE,
                v -> PoisonDragons.id("textures/models/" + v.dragonType() + "dragon/egg_" + v.id() + ".png"));
    }
}
