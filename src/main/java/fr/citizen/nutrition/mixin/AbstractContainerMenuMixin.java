package fr.citizen.nutrition.mixin;

import fr.citizen.nutrition.GourdeGuard;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Empêche de retirer une gourde de la case de sortie de l'établi si le joueur n'a pas le métier. */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void citizennutrition$clicked(int slotId, int button, ClickType clickType, Player player, CallbackInfo ci) {
        if (GourdeGuard.blockClick((AbstractContainerMenu) (Object) this, slotId, clickType, player)) ci.cancel();
    }
}
