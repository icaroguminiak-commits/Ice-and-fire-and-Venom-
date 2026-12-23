package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.entity.PoisonVariant;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Aba criativa com todos os itens do mod, na ordem de registro. */
public final class PDCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PoisonDragons.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.poisondragons"))
            .icon(() -> new ItemStack(PDItems.EGGS.get(PoisonVariant.JADE).get()))
            .displayItems((params, output) -> PDItems.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    private PDCreativeTab() {
    }
}
