package fr.citizen.nutrition;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/**
 * Gourde : se remplit d'eau croupie dans une source d'eau, se purifie sur un feu de camp.
 * La barre d'usure indique les gorgées restantes.
 */
public class GourdeItem extends Item {
    public enum Kind { VIDE, CROUPIE, PURE }

    private final Kind kind;

    public GourdeItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return kind == Kind.VIDE ? UseAnim.NONE : UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return kind == Kind.VIDE ? 0 : 32;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Remplir : gourde vide, gourde croupie entamée, ou gourde pure en restant accroupi
        boolean canFill = kind == Kind.VIDE
                || (kind == Kind.CROUPIE && stack.getDamageValue() > 0)
                || (kind == Kind.PURE && player.isShiftKeyDown());
        if (canFill) {
            BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            if (hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
                level.playSound(player, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.FLUID_PICKUP, hit.getBlockPos());
                ItemStack filled = new ItemStack(NutritionItems.GOURDE_CROUPIE.get());
                return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(stack, player, filled),
                        level.isClientSide());
            }
        }
        if (kind == Kind.VIDE) return InteractionResultHolder.pass(stack);
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (kind == Kind.VIDE) return stack;
        if (entity instanceof Player p && p.getAbilities().instabuild) return stack;
        int used = stack.getDamageValue() + 1;
        if (used >= stack.getMaxDamage()) {
            return new ItemStack(NutritionItems.GOURDE_VIDE.get());
        }
        stack.setDamageValue(used);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        switch (kind) {
            case VIDE -> tooltip.add(Component.literal("Clic droit sur une source d'eau pour la remplir.")
                    .withStyle(ChatFormatting.GRAY));
            case CROUPIE -> {
                tooltip.add(gorgees(stack));
                tooltip.add(Component.literal("Eau non purifiée : risque de nausée.").withStyle(ChatFormatting.DARK_GREEN));
                tooltip.add(Component.literal("Fais-la bouillir sur un feu de camp.").withStyle(ChatFormatting.GRAY));
            }
            case PURE -> {
                tooltip.add(gorgees(stack));
                tooltip.add(Component.literal("Eau bouillie, sans danger.").withStyle(ChatFormatting.AQUA));
            }
        }
    }

    private static Component gorgees(ItemStack stack) {
        int left = stack.getMaxDamage() - stack.getDamageValue();
        return Component.literal(left + " / " + stack.getMaxDamage() + " gorgées").withStyle(ChatFormatting.BLUE);
    }
}
