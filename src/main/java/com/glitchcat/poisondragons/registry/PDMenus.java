package com.glitchcat.poisondragons.registry;

import com.glitchcat.poisondragons.PoisonDragons;
import com.glitchcat.poisondragons.bench.GeneBenchMenu;
import com.glitchcat.poisondragons.forge.ContainerElementForge;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Menus. DONO: agente de itens/blocos. {@code dragonforge_poison}: tela de todas as forjas (o nome ficou de quando só havia a de veneno). */
public final class PDMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, PoisonDragons.MOD_ID);

    /** O cliente recebe a posição do núcleo e o dragão no buffer extra (ver {@code NetworkHooks.openScreen}). */
    public static final RegistryObject<MenuType<ContainerElementForge>> DRAGONFORGE = MENUS.register("dragonforge_poison",
            () -> IForgeMenuType.create(ContainerElementForge::fromNetwork));

    /** Bancada genética. */
    public static final RegistryObject<MenuType<GeneBenchMenu>> GENE_BENCH = MENUS.register("gene_bench",
            () -> IForgeMenuType.create((id, inventory, buf) -> new GeneBenchMenu(id, inventory)));

    private PDMenus() {
    }
}
