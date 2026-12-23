package com.glitchcat.poisondragons.forge;

import com.github.alexthe666.iceandfire.recipe.DragonForgeRecipe;
import com.github.alexthe666.iceandfire.recipe.IafRecipeRegistry;
import com.glitchcat.poisondragons.entity.ModDragon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Receitas das forjas deste mod. Usamos o TIPO de receita e o serializador do Ice and Fire
 * ({@code "type": "iceandfire:dragonforge"}, com {@code "dragon_type"} igual ao id do {@link ModDragon}), mas o
 * {@code DragonForgeRecipe#matches} só aceita o block entity do Ice and Fire, então a correspondência é feita aqui. As
 * forjas do Ice and Fire comparam {@code dragon_type} com fire/ice/lightning e ignoram as nossas; o plugin JEI dele
 * também filtra por tipo e simplesmente não as mostra.
 */
public final class ElementForgeRecipes {
    private ElementForgeRecipes() {
    }

    public static List<DragonForgeRecipe> all(Level level, ModDragon dragon) {
        return level.getRecipeManager().getAllRecipesFor(IafRecipeRegistry.DRAGON_FORGE_TYPE.get()).stream()
                .filter(r -> dragon.id.equals(r.getDragonType()))
                .toList();
    }

    public static Optional<DragonForgeRecipe> find(Level level, ModDragon dragon, ItemStack input, ItemStack blood) {
        if (input.isEmpty()) {
            return Optional.empty();
        }
        for (DragonForgeRecipe recipe : all(level, dragon)) {
            if (recipe.getInput().test(input) && recipe.getBlood().test(blood)) {
                return Optional.of(recipe);
            }
        }
        return Optional.empty();
    }

    public static boolean isValidBlood(Level level, ModDragon dragon, ItemStack stack) {
        return !stack.isEmpty() && all(level, dragon).stream().anyMatch(r -> r.isValidBlood(stack));
    }
}
