package fr.citizen.nutrition.client;

import fr.citizen.nutrition.CitizenNutrition;
import fr.citizen.nutrition.ClientCache;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Petit cadre médiéval à côté de la jauge de poids : protéines, nutriments, hydratation. */
@EventBusSubscriber(modid = CitizenNutrition.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NutritionHud {
    private static final int BAR_W = 44;
    private static final int COLOR_BG = 0xC0201410;
    private static final int COLOR_BORDER = 0xFFB08D3C;
    private static final int COLOR_EMPTY = 0xFF3A2E22;
    private static final int COLOR_PROTEIN = 0xFFC0392B;
    private static final int COLOR_NUTRIENTS = 0xFF5FA83A;
    private static final int COLOR_HYDRATION = 0xFF3C8DD6;
    private static final int COLOR_ALERT = 0xFFFF4040;

    private static final boolean REALISME = ModList.get().isLoaded("citizenrealisme");

    private static ItemStack meat;
    private static ItemStack fruit;
    private static ItemStack water;

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent e) {
        e.registerAbove(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(CitizenNutrition.MOD_ID, "jauges"), NutritionHud::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !ClientCache.received) return;
        if (mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return; // pas en créatif / spectateur
        if (meat == null) {
            meat = new ItemStack(Items.COOKED_BEEF);
            fruit = new ItemStack(Items.APPLE);
            water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        }

        int w = BAR_W + 16;
        int h = 26;
        // À droite de la jauge de poids de Citizen Réalisme (qui commence à centre + 96)
        int offset = REALISME ? 96 + 66 : 96;
        int x = Math.min(g.guiWidth() / 2 + offset, g.guiWidth() - w - 2);
        int y = g.guiHeight() - h - 2;

        g.fill(x, y, x + w, y + h, COLOR_BG);
        g.renderOutline(x, y, w, h, COLOR_BORDER);

        boolean blink = (System.currentTimeMillis() / 400L) % 2L == 0L;
        row(g, x + 3, y + 2, meat, ClientCache.protein, COLOR_PROTEIN, 20f, blink);
        row(g, x + 3, y + 10, fruit, ClientCache.nutrients, COLOR_NUTRIENTS, 20f, blink);
        row(g, x + 3, y + 18, water, ClientCache.hydration, COLOR_HYDRATION, 15f, blink);
    }

    private static void row(GuiGraphics g, int x, int y, ItemStack icon, float value, int color, float low, boolean blink) {
        g.pose().pushPose();
        g.pose().translate(x, y - 1, 0);
        g.pose().scale(0.5f, 0.5f, 1f);
        g.renderItem(icon, 0, 0);
        g.pose().popPose();

        int bx = x + 10;
        int by = y + 2;
        g.fill(bx, by, bx + BAR_W, by + 4, COLOR_EMPTY);
        int filled = Math.round(BAR_W * Math.max(0f, Math.min(100f, value)) / 100f);
        int c = value < low && blink ? COLOR_ALERT : color;
        if (filled > 0) g.fill(bx, by, bx + filled, by + 4, c);
    }

    private NutritionHud() { }
}
