package com.glitchcat.poisondragons.collar;

import com.glitchcat.poisondragons.PoisonDragons;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.NotNull;

/**
 * Receita sem forma que leva uma coleira e devolve outra: a cor do couro passa para o colar novo, para que trocar o
 * pingente não apague o tingimento. Fora isso, é a receita sem forma do jogo ({@code poisondragons:collar_shapeless}).
 */
public class CollarRecipe extends ShapelessRecipe {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, PoisonDragons.MOD_ID);
    public static final RegistryObject<RecipeSerializer<CollarRecipe>> SERIALIZER = SERIALIZERS.register("collar_shapeless", Serializer::new);

    public CollarRecipe(ShapelessRecipe base) {
        super(base.getId(), base.getGroup(), base.category(), base.getResultItem(RegistryAccess.EMPTY), base.getIngredients());
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingContainer grid, @NotNull RegistryAccess access) {
        ItemStack out = super.assemble(grid, access);
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack in = grid.getItem(i);
            if (in.getItem() instanceof ItemDragonCollar collar && collar.hasCustomColor(in) && out.getItem() instanceof ItemDragonCollar made) {
                made.setColor(out, collar.getColor(in));
                CompoundTag display = in.getTagElement("display");
                if (display != null && display.contains("Name")) {
                    out.getOrCreateTagElement("display").putString("Name", display.getString("Name"));
                }
                break;
            }
        }
        return out;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    private static final class Serializer implements RecipeSerializer<CollarRecipe> {
        @Override
        public @NotNull CollarRecipe fromJson(@NotNull ResourceLocation id, @NotNull JsonObject json) {
            return new CollarRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json));
        }

        @Override
        public CollarRecipe fromNetwork(@NotNull ResourceLocation id, @NotNull FriendlyByteBuf buf) {
            ShapelessRecipe base = RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf);
            return base == null ? null : new CollarRecipe(base);
        }

        @Override
        public void toNetwork(@NotNull FriendlyByteBuf buf, @NotNull CollarRecipe recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
        }
    }
}
