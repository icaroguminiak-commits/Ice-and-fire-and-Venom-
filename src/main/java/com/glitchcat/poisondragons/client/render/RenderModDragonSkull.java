package com.glitchcat.poisondragons.client.render;

import com.github.alexthe666.iceandfire.client.IafClientSetup;
import com.github.alexthe666.iceandfire.client.render.entity.RenderDragonSkull;
import com.github.alexthe666.iceandfire.entity.EntityDragonSkull;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.EntityModDragonSkull;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import com.glitchcat.poisondragons.entity.ModDragon;
import java.util.EnumMap;
import java.util.Map;

/**
 * Crânio dos dragões deste mod: o renderizador do Ice and Fire (os modelos base são lidos na criação). O do veneno usa a
 * textura do dragão de raio; os outros, o osso do próprio esqueleto.
 */
public class RenderModDragonSkull extends RenderDragonSkull {
    private static final Map<ModDragon, ResourceLocation[]> BONES = new EnumMap<>(ModDragon.class);

    static {
        for (ModDragon dragon : ModDragon.values()) {
            ResourceLocation[] stages = new ResourceLocation[5];
            for (int stage = 1; stage <= 5; stage++) {
                stages[stage - 1] = PoisonDragons.id("textures/models/" + dragon.id + "dragon/skeleton_" + stage + ".png");
            }
            BONES.put(dragon, stages);
        }
    }

    public RenderModDragonSkull(EntityRendererProvider.Context context) {
        super(context, IafClientSetup.FIRE_DRAGON_BASE_MODEL, IafClientSetup.ICE_DRAGON_BASE_MODEL, IafClientSetup.LIGHTNING_DRAGON_BASE_MODEL);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(EntityDragonSkull skull) {
        if (skull instanceof EntityModDragonSkull own && own.dragon() != ModDragon.POISON) {
            return BONES.get(own.dragon())[Mth.clamp(skull.getDragonStage(), 1, 5) - 1];
        }
        return super.getTextureLocation(skull);
    }
}
