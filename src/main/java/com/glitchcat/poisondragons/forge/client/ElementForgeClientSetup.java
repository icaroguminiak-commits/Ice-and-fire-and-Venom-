package com.glitchcat.poisondragons.forge.client;

import com.github.alexthe666.iceandfire.item.ItemSummoningCrystal;
import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.genetics.GeneticsHooks;
import com.glitchcat.poisondragons.registry.PDItems;
import com.glitchcat.poisondragons.registry.PDMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;

/**
 * SÓ CLIENTE (barramento do mod). Registra a tela das forjas e as propriedades de modelo dos itens:
 * <ul>
 *     <li>{@code minecraft:has_dragon} no cristal de invocação (igual ao Ice and Fire: modelo "cheio" quando vinculado);</li>
 *     <li>{@code poisondragons:bred} nos ovos de veneno (1 = o item tem genoma → modelo {@code dragonegg_bred}).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = PoisonDragons.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ElementForgeClientSetup {
    public static final ResourceLocation HAS_DRAGON = new ResourceLocation("has_dragon");
    public static final ResourceLocation BRED = PoisonDragons.id("bred");

    private ElementForgeClientSetup() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(PDMenus.DRAGONFORGE.get(), GuiElementForge::new);
            MenuScreens.register(PDMenus.GENE_BENCH.get(), com.glitchcat.poisondragons.client.screen.GeneBenchScreen::new);
            ItemProperties.register(PDItems.SUMMONING_CRYSTAL_POISON.get(), HAS_DRAGON,
                    (stack, level, entity, seed) -> ItemSummoningCrystal.hasDragon(stack) ? 1.0F : 0.0F);
            for (RegistryObject<Item> egg : PDItems.EGGS.values()) {
                ItemProperties.register(egg.get(), BRED, (stack, level, entity, seed) -> {
                    CompoundTag tag = stack.getTag();
                    return tag != null && tag.contains(GeneticsHooks.STACK_KEY) ? 1.0F : 0.0F;
                });
            }
        });
    }
}
