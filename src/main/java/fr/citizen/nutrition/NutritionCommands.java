package fr.citizen.nutrition;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * /nutrition : le joueur voit ses jauges (fonctionne aussi pour les joueurs console).
 * /cnutrition : outils admin (niveau OP 2).
 */
public final class NutritionCommands {
    private static final List<String> JAUGES = List.of("proteines", "nutriments", "hydratation");

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("nutrition")
                .executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    show(ctx.getSource(), sp);
                    return 1;
                }));

        d.register(Commands.literal("cnutrition")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("voir")
                        .then(Commands.argument("joueur", EntityArgument.player())
                                .executes(ctx -> {
                                    show(ctx.getSource(), EntityArgument.getPlayer(ctx, "joueur"));
                                    return 1;
                                })))
                .then(Commands.literal("remplir")
                        .then(Commands.argument("joueur", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer sp = EntityArgument.getPlayer(ctx, "joueur");
                                    NutritionData data = sp.getData(CitizenNutrition.NUTRITION);
                                    data.protein = NutritionData.MAX;
                                    data.nutrients = NutritionData.MAX;
                                    data.hydration = NutritionData.MAX;
                                    data.thirstTicks = 0;
                                    data.deficitTicks = 0;
                                    data.forceSync = true;
                                    ctx.getSource().sendSuccess(() -> Component.literal("Jauges de "
                                            + sp.getGameProfile().getName() + " remplies."), true);
                                    return 1;
                                })))
                .then(Commands.literal("set")
                        .then(Commands.argument("joueur", EntityArgument.player())
                                .then(Commands.argument("jauge", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(JAUGES, b))
                                        .then(Commands.argument("valeur", FloatArgumentType.floatArg(0f, 100f))
                                                .executes(NutritionCommands::set)))))
                .then(Commands.literal("item")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            ItemStack stack = sp.getMainHandItem();
                            if (stack.isEmpty()) {
                                ctx.getSource().sendFailure(Component.literal("Tiens un aliment ou une boisson en main."));
                                return 0;
                            }
                            FoodRules.Gain g = FoodRules.gainFor(stack, sp);
                            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                            MutableComponent line = Component.literal(id + " : ").withStyle(ChatFormatting.GRAY);
                            line.append(g.isEmpty() ? Component.literal("n'apporte rien").withStyle(ChatFormatting.DARK_GRAY)
                                    : NutritionEvents.gainLine(g));
                            ctx.getSource().sendSuccess(() -> line, false);
                            return 1;
                        }))
                .then(Commands.literal("reload")
                        .executes(ctx -> {
                            boolean ok = NutritionConfig.load();
                            if (ok) {
                                ctx.getSource().sendSuccess(() -> Component.literal("config/citizennutrition.json rechargé."), true);
                                return 1;
                            }
                            ctx.getSource().sendFailure(Component.literal("Erreur dans config/citizennutrition.json (voir les logs)."));
                            return 0;
                        })));
    }

    private static int set(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer sp = EntityArgument.getPlayer(ctx, "joueur");
        String jauge = StringArgumentType.getString(ctx, "jauge");
        float v = FloatArgumentType.getFloat(ctx, "valeur");
        NutritionData d = sp.getData(CitizenNutrition.NUTRITION);
        switch (jauge) {
            case "proteines" -> d.protein = v;
            case "nutriments" -> d.nutrients = v;
            case "hydratation" -> d.hydration = v;
            default -> {
                ctx.getSource().sendFailure(Component.literal("Jauge inconnue : proteines, nutriments ou hydratation."));
                return 0;
            }
        }
        d.forceSync = true;
        ctx.getSource().sendSuccess(() -> Component.literal(jauge + " de " + sp.getGameProfile().getName()
                + " = " + NutritionEvents.fmt(v)), true);
        return 1;
    }

    private static void show(CommandSourceStack src, ServerPlayer sp) {
        NutritionData d = sp.getData(CitizenNutrition.NUTRITION);
        NutritionConfig.Data c = NutritionConfig.get();
        src.sendSuccess(() -> Component.literal("— Alimentation de " + sp.getGameProfile().getName() + " —")
                .withStyle(ChatFormatting.GOLD), false);
        src.sendSuccess(() -> bar("Protéines  ", d.protein, ChatFormatting.RED, c.seuilCarence), false);
        src.sendSuccess(() -> bar("Nutriments ", d.nutrients, ChatFormatting.GREEN, c.seuilCarence), false);
        src.sendSuccess(() -> bar("Hydratation", d.hydration, ChatFormatting.AQUA, 30f), false);
        src.sendSuccess(() -> Component.literal("Viande/poisson = protéines · fruits/légumes = nutriments · eau, jus, bière = hydratation")
                .withStyle(ChatFormatting.DARK_GRAY), false);
    }

    private static MutableComponent bar(String label, float value, ChatFormatting color, float low) {
        int filled = Math.round(value / 10f);
        MutableComponent line = Component.literal(label + " ").withStyle(ChatFormatting.GRAY);
        line.append(Component.literal("■".repeat(filled)).withStyle(value < low ? ChatFormatting.DARK_RED : color));
        line.append(Component.literal("■".repeat(10 - filled)).withStyle(ChatFormatting.DARK_GRAY));
        line.append(Component.literal(" " + Math.round(value) + "%").withStyle(ChatFormatting.WHITE));
        return line;
    }

    /** Ligne courte pour la barre d'action des joueurs sans le mod. */
    static MutableComponent compactLine(NutritionData d) {
        return Component.empty()
                .append(Component.literal("Protéines " + Math.round(d.protein) + "%").withStyle(ChatFormatting.RED))
                .append(Component.literal("  ·  ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal("Nutriments " + Math.round(d.nutrients) + "%").withStyle(ChatFormatting.GREEN))
                .append(Component.literal("  ·  ").withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal("Eau " + Math.round(d.hydration) + "%").withStyle(ChatFormatting.AQUA));
    }

    private NutritionCommands() { }
}
