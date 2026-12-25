package fr.citizen.nutrition;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/** Faire bouillir une gourde d'eau croupie sur un feu de camp : elle ressort pure avec le même nombre de gorgées. */
public class PurificationRecipe extends CampfireCookingRecipe {

    public PurificationRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result,
                              float experience, int cookingTime) {
        super(group, category, ingredient, result, experience, cookingTime);
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        ItemStack out = super.assemble(input, registries);
        if (out.isDamageableItem() && input.item().isDamageableItem()) {
            out.setDamageValue(Math.min(input.item().getDamageValue(), out.getMaxDamage() - 1));
        }
        return out;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return NutritionItems.PURIFICATION.get();
    }
}
