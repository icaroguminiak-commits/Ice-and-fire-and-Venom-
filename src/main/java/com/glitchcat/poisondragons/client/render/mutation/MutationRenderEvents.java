package com.glitchcat.poisondragons.client.render.mutation;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.iceandfire.entity.EntityDragonBase;
import com.github.alexthe666.iceandfire.entity.IafEntityRegistry;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.compat.ShaderCompat;
import com.glitchcat.poisondragons.client.render.DragonRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Liga o {@link MutationLayer} aos renderizadores dos dragões de fogo, gelo e raio do Ice and Fire e devolve o modelo ao
 * normal no fim de cada desenho. Quem monta as mutações é o {@link MutationRig}, chamado depois da animação pelo mixin
 * {@code DragonAnimatorMixin}.
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MutationRenderEvents {
    private MutationRenderEvents() {
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        // os renderizadores (e os modelos) acabaram de ser recriados
        MutationRig.clear();
        List<EntityType<? extends EntityDragonBase>> types = List.of(IafEntityRegistry.FIRE_DRAGON.get(),
                IafEntityRegistry.ICE_DRAGON.get(), IafEntityRegistry.LIGHTNING_DRAGON.get());
        for (EntityType<? extends EntityDragonBase> type : types) {
            LivingEntityRenderer renderer = event.getRenderer((EntityType) type);
            if (renderer != null) {
                renderer.addLayer(new MutationLayer((RenderLayerParent<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>>) renderer));
                renderer.addLayer(new AffectionLayer((RenderLayerParent<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>>) renderer));
                renderer.addLayer(new CollarLayer((RenderLayerParent<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>>) renderer));
            }
        }
    }

    /** Barramento do Forge. */
    @Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, value = Dist.CLIENT)
    public static final class ForgeEvents {
        private ForgeEvents() {
        }

        @SubscribeEvent
        public static void onTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.START) {
                ShaderCompat.tick();
            }
        }

        @SubscribeEvent
        public static void onFrame(TickEvent.RenderTickEvent event) {
            if (event.phase == TickEvent.Phase.START) {
                DragonSkinner.frame();
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onPre(RenderLivingEvent.Pre<?, ?> event) {
            if (event.getEntity() instanceof EntityDragonBase dragon && DragonRenderState.waiting(dragon)) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onPost(RenderLivingEvent.Post<?, ?> event) {
            if (event.getEntity() instanceof EntityDragonBase) {
                EntityModel<?> model = event.getRenderer().getModel();
                if (model instanceof TabulaModel tabula) {
                    MutationRig.release(tabula);
                }
            }
        }
    }
}
