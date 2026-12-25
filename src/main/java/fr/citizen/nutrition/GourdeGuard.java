package fr.citizen.nutrition;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Empêche de sortir une gourde neuve d'une case de fabrication si le joueur n'est pas à la taverne ou à la menuiserie. */
public final class GourdeGuard {
    private static final Map<UUID, Long> LAST_MSG = new ConcurrentHashMap<>();

    /** Appelé par le mixin au début de AbstractContainerMenu#clicked. true = clic annulé. */
    public static boolean blockClick(AbstractContainerMenu menu, int slotId, ClickType type, Player player) {
        try {
            if (!(player instanceof ServerPlayer sp)) return false;
            if (type == ClickType.PICKUP_ALL) {
                ItemStack carried = menu.getCarried();
                if (!isGourde(carried)) return false;
                for (Slot s : menu.slots) {
                    if (isOutput(s) && isGourde(s.getItem()) && denied(sp)) return true;
                }
                return false;
            }
            if (slotId < 0 || slotId >= menu.slots.size()) return false;
            Slot slot = menu.slots.get(slotId);
            if (!isOutput(slot) || !isGourde(slot.getItem())) return false;
            return denied(sp);
        } catch (Throwable t) {
            CitizenNutrition.LOGGER.error("Citizen Nutrition : erreur pendant la vérification d'un clic", t);
            return false;
        }
    }

    private static boolean isGourde(ItemStack stack) {
        return !stack.isEmpty() && stack.is(NutritionItems.GOURDE_VIDE.get());
    }

    /** Case de sortie : hors inventaire du joueur et on ne peut pas y déposer d'objet. */
    private static boolean isOutput(Slot slot) {
        if (slot == null || slot.container instanceof Inventory) return false;
        ItemStack st = slot.getItem();
        return !st.isEmpty() && !slot.mayPlace(st);
    }

    private static boolean denied(ServerPlayer sp) {
        NutritionConfig.Data c = NutritionConfig.get();
        if (c.adminsPassent && sp.hasPermissions(2)) return false;
        Boolean ok = GourdeJobs.canCraft(sp.getUUID());
        if (ok == null) {
            if (!c.bloquerSansEconomie) return false;
        } else if (ok) {
            return false;
        }
        long now = System.currentTimeMillis();
        Long last = LAST_MSG.get(sp.getUUID());
        if (last == null || now - last > 2500) {
            LAST_MSG.put(sp.getUUID(), now);
            sp.sendSystemMessage(Component.literal("✦ ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("La ").withStyle(ChatFormatting.RED))
                    .append(Component.literal("gourde").withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(" ne peut être fabriquée que par la ").withStyle(ChatFormatting.RED))
                    .append(Component.literal("Taverne").withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(" ou la ").withStyle(ChatFormatting.RED))
                    .append(Component.literal("Menuiserie").withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(".").withStyle(ChatFormatting.RED)));
        }
        return true;
    }

    private GourdeGuard() { }
}
