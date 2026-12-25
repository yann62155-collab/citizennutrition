package fr.citizen.nutrition;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** Gourdes et recette de purification au feu de camp. */
public final class NutritionItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CitizenNutrition.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, CitizenNutrition.MOD_ID);

    /** Nombre de gorgées dans une gourde pleine. */
    public static final int GORGEES = 5;

    public static final DeferredItem<GourdeItem> GOURDE_VIDE = ITEMS.registerItem("gourde",
            p -> new GourdeItem(p, GourdeItem.Kind.VIDE), new Item.Properties().stacksTo(16));
    public static final DeferredItem<GourdeItem> GOURDE_CROUPIE = ITEMS.registerItem("gourde_eau_croupie",
            p -> new GourdeItem(p, GourdeItem.Kind.CROUPIE), new Item.Properties().durability(GORGEES));
    public static final DeferredItem<GourdeItem> GOURDE_PURE = ITEMS.registerItem("gourde_eau_pure",
            p -> new GourdeItem(p, GourdeItem.Kind.PURE), new Item.Properties().durability(GORGEES));

    /** Cuisson au feu de camp qui garde le nombre de gorgées restantes. */
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCookingSerializer<PurificationRecipe>> PURIFICATION =
            SERIALIZERS.register("purification", () -> new SimpleCookingSerializer<>(PurificationRecipe::new, 600));

    public static List<DeferredItem<GourdeItem>> gourdes() {
        return List.of(GOURDE_VIDE, GOURDE_CROUPIE, GOURDE_PURE);
    }

    private NutritionItems() { }
}
