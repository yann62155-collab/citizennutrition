package fr.citizen.nutrition;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Calcule ce qu'apporte un aliment ou une boisson.
 * Ordre : valeurs fixes du fichier de config, puis tags communs des mods (c:foods/...), puis mots de l'identifiant.
 * Toute boisson (animation « boire ») hydrate, y compris celles des autres mods (jus, bières...).
 */
public final class FoodRules {

    public record Gain(float protein, float nutrients, float hydration) {
        public static final Gain NONE = new Gain(0f, 0f, 0f);

        public boolean isEmpty() {
            return protein <= 0f && nutrients <= 0f && hydration <= 0f;
        }
    }

    private static final TagKey<Item> RAW_MEAT = tag("foods/raw_meat");
    private static final TagKey<Item> COOKED_MEAT = tag("foods/cooked_meat");
    private static final TagKey<Item> RAW_FISH = tag("foods/raw_fish");
    private static final TagKey<Item> COOKED_FISH = tag("foods/cooked_fish");
    private static final TagKey<Item> FRUIT = tag("foods/fruit");
    private static final TagKey<Item> BERRY = tag("foods/berry");
    private static final TagKey<Item> VEGETABLE = tag("foods/vegetable");
    private static final TagKey<Item> SOUP = tag("foods/soup");

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Rien à garder en mémoire pour l'instant : le calcul est fait à chaque repas. */
    public static void clearCache() { }

    public static Gain gainFor(ItemStack stack, @Nullable LivingEntity eater) {
        if (stack.isEmpty()) return Gain.NONE;
        NutritionConfig.Data c = NutritionConfig.get();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());

        NutritionConfig.Valeurs fixed = c.aliments.get(id.toString());
        if (fixed != null) return new Gain(fixed.proteines, fixed.nutriments, fixed.hydratation);

        boolean drink = stack.getUseAnimation() == UseAnim.DRINK;
        FoodProperties food = stack.getFoodProperties(eater);
        if (food == null && !drink) return Gain.NONE;
        float nut = food == null ? 0f : food.nutrition();

        String path = id.getPath().toLowerCase(Locale.ROOT);
        Set<String> tokens = new HashSet<>(Arrays.asList(path.split("[_/\\-.]")));

        boolean raw = stack.is(RAW_MEAT) || stack.is(RAW_FISH) || matches(path, tokens, c.motsCru);
        boolean meat = stack.is(RAW_MEAT) || stack.is(COOKED_MEAT) || stack.is(RAW_FISH) || stack.is(COOKED_FISH)
                || matches(path, tokens, c.motsViande);
        boolean veg = stack.is(VEGETABLE) || matches(path, tokens, c.motsLegume);
        boolean potato = path.contains("potato") || path.contains("pomme_de_terre") || path.contains("patate");
        boolean fruit = !potato && (stack.is(FRUIT) || stack.is(BERRY) || matches(path, tokens, c.motsFruit));
        boolean soup = stack.is(SOUP) || tokens.contains("soup") || tokens.contains("soupe")
                || tokens.contains("stew") || tokens.contains("ragout");
        boolean dish = soup || matches(path, tokens, c.motsPlatComplet);

        float p = 0f, n = 0f, h = 0f;
        if (meat) p += nut * (raw ? c.facteurViandeCrue : c.facteurViande);
        if (fruit) {
            n += nut * c.facteurFruit;
            h += nut * c.hydratationParFruit;
        } else if (veg) {
            n += nut * c.facteurLegume;
        }
        if (dish) {
            p += nut * c.facteurPlatComplet;
            n += nut * c.facteurPlatComplet;
            if (soup) h += c.hydratationSoupe;
        }

        if (drink) {
            if (isWater(stack) || matches(path, tokens, c.motsEau)) {
                h += c.hydratationEau;
            } else if (stack.is(Items.MILK_BUCKET) || matches(path, tokens, c.motsLait)) {
                h += c.hydratationLait;
                p += c.proteinesLait;
            } else if (matches(path, tokens, c.motsAlcool)) {
                h += c.hydratationAlcool;
            } else if (matches(path, tokens, c.motsJus)) {
                h += c.hydratationJus;
                n += c.nutrimentsJus;
            } else {
                h += c.hydratationBoissonAutre;
            }
        }

        return new Gain(cap(p), cap(n), cap(h));
    }

    /** Eau non purifiée : gourde d'eau croupie, ou fiole d'eau si la config le dit. */
    public static boolean isImpureWater(ItemStack stack) {
        if (stack.is(NutritionItems.GOURDE_CROUPIE.get())) return true;
        return NutritionConfig.get().fioleEauCroupie && isWater(stack);
    }

    private static boolean isWater(ItemStack stack) {
        if (!stack.is(Items.POTION)) return false;
        PotionContents pc = stack.get(DataComponents.POTION_CONTENTS);
        return pc != null && pc.is(Potions.WATER);
    }

    /** Mot entier dans l'identifiant, ou morceau d'au moins 5 lettres (ex. « saumon » dans « filetdesaumon »). */
    private static boolean matches(String path, Set<String> tokens, List<String> words) {
        for (String w : words) {
            if (w == null || w.isEmpty()) continue;
            String k = w.toLowerCase(Locale.ROOT);
            if (tokens.contains(k)) return true;
            if ((k.length() >= 5 || k.contains("_")) && path.contains(k)) return true;
        }
        return false;
    }

    private static float cap(float v) {
        return Math.max(0f, Math.min(100f, Math.round(v)));
    }

    private FoodRules() { }
}
