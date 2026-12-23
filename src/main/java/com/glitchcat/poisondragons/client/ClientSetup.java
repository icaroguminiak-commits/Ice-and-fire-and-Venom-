package com.glitchcat.poisondragons.client;

import com.glitchcat.poisondragons.item.ItemGeneSyringe;
import com.glitchcat.poisondragons.client.render.RenderAscendedShot;
import com.glitchcat.poisondragons.client.render.RenderEctoplasmShot;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.client.compat.ShaderCompat;
import com.glitchcat.poisondragons.client.particle.PoisonParticles;
import com.glitchcat.poisondragons.client.particle.SculkParticles;
import com.glitchcat.poisondragons.client.render.GeneticDragonModel;
import com.glitchcat.poisondragons.client.render.RenderGeneticDragon;
import com.glitchcat.poisondragons.client.render.RenderModDragonSkull;
import com.glitchcat.poisondragons.client.render.RenderPoisonDragonCharge;
import com.glitchcat.poisondragons.client.render.RenderVariantEgg;
import com.glitchcat.poisondragons.client.render.mutation.MutationRig;
import com.glitchcat.poisondragons.client.texture.ProceduralDragonTextures;
import com.glitchcat.poisondragons.entity.EntityElementalDragon;
import com.glitchcat.poisondragons.genetics.DragonGenome;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.item.emerald.ItemEmeraldBow;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.registry.PDParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;

/** Registro do cliente: renderizadores, partículas, cores dos ovos de cruzamento e limpeza do cache de texturas. */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(PDEntities.POISON_DRAGON.get(), ctx -> new RenderGeneticDragon(ctx, GeneticDragonModel.POISON));
        event.registerEntityRenderer(PDEntities.POISON_DRAGON_EGG.get(), RenderVariantEgg::new);
        event.registerEntityRenderer(PDEntities.POISON_DRAGON_CHARGE.get(), RenderPoisonDragonCharge::new);
        event.registerEntityRenderer(PDEntities.ECTOPLASM_SHOT.get(), RenderEctoplasmShot::new);
        event.registerEntityRenderer(PDEntities.ASCENDED_SHOT.get(), RenderAscendedShot::new);
        event.registerEntityRenderer(PDEntities.VOID_SHADE.get(), com.glitchcat.poisondragons.client.render.RenderVoidShade::new);
        event.registerEntityRenderer(PDEntities.POISON_DRAGON_SKULL.get(), RenderModDragonSkull::new);
        event.registerEntityRenderer(PDEntities.SCULK_DRAGON.get(), ctx -> new RenderGeneticDragon(ctx, GeneticDragonModel.SCULK));
        event.registerEntityRenderer(PDEntities.SCULK_DRAGON_EGG.get(), RenderVariantEgg::new);
        event.registerEntityRenderer(PDEntities.SCULK_DRAGON_SKULL.get(), RenderModDragonSkull::new);
        event.registerEntityRenderer(PDEntities.WATER_DRAGON.get(), ctx -> new RenderGeneticDragon(ctx, GeneticDragonModel.WATER));
        event.registerEntityRenderer(PDEntities.WATER_DRAGON_EGG.get(), RenderVariantEgg::new);
        event.registerEntityRenderer(PDEntities.WATER_DRAGON_SKULL.get(), RenderModDragonSkull::new);
        event.registerEntityRenderer(PDEntities.BACTERIA_DRAGON.get(), ctx -> new RenderGeneticDragon(ctx, GeneticDragonModel.BACTERIA));
        event.registerEntityRenderer(PDEntities.BACTERIA_DRAGON_EGG.get(), RenderVariantEgg::new);
        event.registerEntityRenderer(PDEntities.BACTERIA_DRAGON_SKULL.get(), RenderModDragonSkull::new);
        event.registerEntityRenderer(PDEntities.GHOST_DRAGON.get(), ctx -> new RenderGeneticDragon(ctx, GeneticDragonModel.GHOST));
        event.registerEntityRenderer(PDEntities.GHOST_DRAGON_EGG.get(), RenderVariantEgg::new);
        event.registerEntityRenderer(PDEntities.GHOST_DRAGON_SKULL.get(), RenderModDragonSkull::new);
        event.registerEntityRenderer(PDEntities.WIND_DRAGON.get(), ctx -> new RenderGeneticDragon(ctx, GeneticDragonModel.WIND));
        event.registerEntityRenderer(PDEntities.WIND_DRAGON_EGG.get(), RenderVariantEgg::new);
        event.registerEntityRenderer(PDEntities.WIND_DRAGON_SKULL.get(), RenderModDragonSkull::new);
        event.registerEntityRenderer(PDEntities.END_DRAGON.get(), ctx -> new RenderGeneticDragon(ctx, GeneticDragonModel.END));
        event.registerEntityRenderer(PDEntities.END_DRAGON_EGG.get(), RenderVariantEgg::new);
        event.registerEntityRenderer(PDEntities.END_DRAGON_SKULL.get(), RenderModDragonSkull::new);
    }

    /** Animação de puxar do arco de esmeralda (mesmas propriedades "pull"/"pulling" do arco comum). */
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ShaderCompat.init();
            com.glitchcat.poisondragons.client.gear.SwordEffects.init();
            if (com.glitchcat.poisondragons.compat.CuriosCompat.isLoaded()) {
                com.glitchcat.poisondragons.client.compat.CuriosAmuletRenderer.register();
            }
            EntityElementalDragon.particleDetail = ClientSetup::particleDetail;
            Item bow = PDItems.EMERALD_BOW.get();
            ItemProperties.register(bow, new ResourceLocation("pull"), (stack, level, entity, seed) ->
                    entity == null || entity.getUseItem() != stack ? 0.0F
                            : (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / (float) ItemEmeraldBow.FULL_DRAW);
            ItemProperties.register(bow, new ResourceLocation("pulling"), (stack, level, entity, seed) ->
                    entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
        });
    }

    /** Partículas dos dragões: todas até 32 blocos, com ou sem shaders; dali em diante, menos e maiores ({@code swell}). */
    private static double particleDetail(Vec3 at) {
        double d = at.distanceTo(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        return d < 32.0D ? 1.0D : Math.max(0.35D, 32.0D / d);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(PDParticles.POISON_GAS.get(), PoisonParticles.Gas.Provider::new);
        event.registerSpriteSet(PDParticles.VENOM_DRIP.get(), PoisonParticles.Drip.Provider::new);
        event.registerSpriteSet(PDParticles.ECHO_WAVE.get(), SculkParticles.Wave.Provider::new);
        event.registerSpriteSet(PDParticles.SCULK_MOTE.get(), SculkParticles.Mote.Provider::new);
        event.registerSpriteSet(PDParticles.WATER_JET.get(), com.glitchcat.poisondragons.client.particle.WaterParticles.Jet.Provider::new);
        event.registerSpriteSet(PDParticles.CORRUPTION.get(), com.glitchcat.poisondragons.client.particle.BacteriaParticles.Corruption.Provider::new);
    }

    /** Ovos com genoma usam o modelo "bred": casca tingida com a cor do dorso do filhote e manchas com a cor do desenho. */
    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 1 ? ItemGeneSyringe.liquid(stack) : 0xFFFFFF, PDItems.GENE_SAMPLE.get());
        // colares: a coleira na cor do tingimento; no de pingente, a pedra na cor dela
        event.register((stack, layer) -> layer == 0 && stack.getItem() instanceof com.glitchcat.poisondragons.collar.ItemDragonCollar c ? c.getColor(stack)
                        : layer == 1 && stack.is(PDItems.COLLAR_PENDANT.get()) ? com.glitchcat.poisondragons.collar.ItemDragonCollar.Gem.of(stack).color : -1,
                PDItems.COLLAR.get(), PDItems.COLLAR_BELL.get(), PDItems.COLLAR_PENDANT.get(), PDItems.COLLAR_TOTEM.get(), PDItems.COLLAR_BULWARK.get(),
                PDItems.COLLAR_FURY.get(), PDItems.COLLAR_VITALITY.get(), PDItems.COLLAR_WIND.get());
        Item[] eggs = PDItems.EGGS.values().stream().map(RegistryObject::get).toArray(Item[]::new);
        event.register((stack, tintIndex) -> {
            DragonGenome g = GeneticsHooks.readStack(stack);
            if (g == null) {
                return -1;
            }
            return tintIndex == 0 ? g.phenotype().primary() : tintIndex == 1 ? g.phenotype().patternColor() : -1;
        }, eggs);
    }

    @SubscribeEvent
    public static void reloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            ProceduralDragonTextures.clear();
            MutationRig.clear();
        });
    }
}
