package com.glitchcat.poisondragons.compat;

import com.glitchcat.poisondragons.registry.PDItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.function.Predicate;

/** Os slots de acessório do Curios. O mod funciona sem ele: nada da API é tocado antes de conferir {@link #isLoaded}. */
public final class CuriosCompat {
    private static Boolean loaded;

    private CuriosCompat() {
    }

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = ModList.get().isLoaded("curios");
        }
        return loaded;
    }

    /** O primeiro acessório equipado que serve, ou vazio. */
    public static ItemStack find(LivingEntity entity, Predicate<ItemStack> wanted) {
        return isLoaded() ? Impl.find(entity, wanted) : ItemStack.EMPTY;
    }

    public static void setup() {
        if (isLoaded()) {
            Impl.setup();
        }
    }

    /** À parte: só é carregada quando o Curios existe. */
    private static final class Impl {
        static ItemStack find(LivingEntity entity, Predicate<ItemStack> wanted) {
            return CuriosApi.getCuriosInventory(entity).resolve().flatMap(inv -> inv.findFirstCurio(wanted)).map(SlotResult::stack).orElse(ItemStack.EMPTY);
        }

        static void setup() {
            ICurioItem amulet = new ICurioItem() {
                /** O clique direito equipa; agachado, ele cala o amuleto. */
                @Override
                public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
                    return !slot.entity().isShiftKeyDown();
                }
            };
            CuriosApi.registerCurio(PDItems.WYRMSEEKER_AMULET.get(), amulet);
            CuriosApi.registerCurio(PDItems.GREATER_WYRMSEEKER_AMULET.get(), amulet);
        }
    }
}
