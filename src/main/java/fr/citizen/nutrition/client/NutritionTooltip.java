package fr.citizen.nutrition.client;

import fr.citizen.nutrition.CitizenNutrition;
import fr.citizen.nutrition.FoodRules;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Indique dans l'infobulle des aliments et boissons ce qu'ils apportent. */
@EventBusSubscriber(modid = CitizenNutrition.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class NutritionTooltip {

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        FoodRules.Gain g = FoodRules.gainFor(e.getItemStack(), e.getEntity());
        if (g.isEmpty()) return;
        if (g.protein() > 0f) e.getToolTip().add(line("Protéines", g.protein(), ChatFormatting.RED));
        if (g.nutrients() > 0f) e.getToolTip().add(line("Nutriments", g.nutrients(), ChatFormatting.GREEN));
        if (g.hydration() > 0f) e.getToolTip().add(line("Hydratation", g.hydration(), ChatFormatting.AQUA));
    }

    private static Component line(String label, float v, ChatFormatting color) {
        return Component.literal("+" + Math.round(v) + " " + label).withStyle(color);
    }

    private NutritionTooltip() { }
}
