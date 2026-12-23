package com.glitchcat.poisondragons;

import com.glitchcat.poisondragons.client.PDClientConfig;
import com.glitchcat.poisondragons.network.PDNetwork;
import com.glitchcat.poisondragons.registry.PDBlockEntities;
import com.glitchcat.poisondragons.registry.PDBlocks;
import com.glitchcat.poisondragons.registry.PDCreativeTab;
import com.glitchcat.poisondragons.registry.PDEffects;
import com.glitchcat.poisondragons.registry.PDEntities;
import com.glitchcat.poisondragons.registry.PDFeatures;
import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.registry.PDMenus;
import com.glitchcat.poisondragons.registry.PDParticles;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Ice and Fire: Poison Dragons.
 * <p>
 * Extensão do Ice and Fire (2.1.13) que adiciona o dragão de veneno (verde-claro ao amarelo), o sistema de cruzamento
 * com genética e texturas procedurais (escamas, manchas e desenhos) para todos os dragões, e o equipamento de veneno.
 * Ver DESIGN.md na raiz do projeto.
 */
@Mod(PoisonDragons.MOD_ID)
public class PoisonDragons {
    public static final String MOD_ID = "poisondragons";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PoisonDragons() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        PDBlocks.BLOCKS.register(bus);
        PDItems.ITEMS.register(bus);
        PDEntities.ENTITIES.register(bus);
        PDBlockEntities.BLOCK_ENTITIES.register(bus);
        PDMenus.MENUS.register(bus);
        PDEffects.EFFECTS.register(bus);
        PDParticles.PARTICLES.register(bus);
        PDFeatures.FEATURES.register(bus);
        PDCreativeTab.TABS.register(bus);
        com.glitchcat.poisondragons.collar.CollarRecipe.SERIALIZERS.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, PDConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, PDClientConfig.SPEC);
        bus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(PDNetwork::register);
        event.enqueueWork(com.glitchcat.poisondragons.compat.CuriosCompat::setup);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
