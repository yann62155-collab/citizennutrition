package fr.citizen.nutrition;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Logique côté serveur : baisse des jauges, repas, nausée, perte de cœurs, alertes. */
public final class NutritionEvents {
    private static final int SOIF_BASSE = 1;
    private static final int SOIF_A_SEC = 2;
    private static final int CARENCE_PROTEINES = 4;
    private static final int CARENCE_NUTRIMENTS = 8;

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        NutritionConfig.Data c = NutritionConfig.get();
        NutritionData d = sp.getData(CitizenNutrition.NUTRITION);
        if (c.actif && c.remplacerFaimMinecraft) lockVanillaHunger(sp, d, c);
        if (sp.tickCount % 20 != 0) return; // une fois par seconde

        boolean exempt = !c.actif || sp.isCreative() || sp.isSpectator() || !sp.isAlive();
        if (!exempt) {
            // --- Baisse des jauges ---
            float soif = c.soifParMinute / 60f;
            if (sp.isSprinting()) soif *= c.multiplicateurCourse;
            if (sp.level().dimension() == Level.NETHER) {
                soif *= c.multiplicateurNether;
            } else if (sp.level().getBiome(sp.blockPosition()).value().getBaseTemperature() >= c.temperatureChaude) {
                soif *= c.multiplicateurChaleur;
            }
            d.hydration = NutritionData.clamp(d.hydration - soif);
            d.protein = NutritionData.clamp(d.protein - c.proteinesParMinute / 60f);
            d.nutrients = NutritionData.clamp(d.nutrients - c.nutrimentsParMinute / 60f);

            int degatsTicks = Math.max(20, Math.round(c.minutesEntreDegatsSoif * 1200f));
            boolean carence = d.protein < c.seuilCarence || d.nutrients < c.seuilCarence;

            // --- Soif : 1 cœur toutes les 10 minutes à 0 ---
            boolean aSec = d.hydration <= 0f;
            if (aSec || (c.carencePerdCoeurs && carence)) {
                d.thirstTicks += 20;
                if (d.thirstTicks >= degatsTicks) {
                    d.thirstTicks = 0;
                    hurt(sp, c);
                }
            } else {
                d.thirstTicks = 0;
            }

            // --- Carence : nausée ---
            if (carence) {
                d.deficitTicks += 20;
                if (d.deficitTicks >= c.secondesEntreNausees * 20) {
                    d.deficitTicks = 0;
                    boolean critique = d.protein <= c.seuilCritique || d.nutrients <= c.seuilCritique;
                    float chance = critique ? 1f : c.chanceNausee;
                    if (sp.getRandom().nextFloat() < chance) {
                        sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, c.dureeNauseeSecondes * 20, 0, false, true, true));
                        if (c.messagesAlertes) {
                            sp.sendSystemMessage(msg("Ton estomac se retourne… ton corps manque de "
                                    + manque(d, c) + ".", ChatFormatting.DARK_GREEN));
                        }
                    }
                }
            } else {
                d.deficitTicks = 0;
            }

            alerts(sp, d, c);
        }

        sync(sp, d, c);
    }

    /**
     * Faim de Minecraft figée : 19 (on peut manger, la vie remonte doucement) quand le corps est bien nourri,
     * 17 (plus de régénération, le sprint reste possible) en carence ou à sec. Jamais de saturation.
     */
    private static void lockVanillaHunger(ServerPlayer sp, NutritionData d, NutritionConfig.Data c) {
        boolean healthy = d.hydration > 0f && d.protein >= c.seuilCarence && d.nutrients >= c.seuilCarence;
        FoodData food = sp.getFoodData();
        int target = healthy ? 19 : 17;
        if (food.getFoodLevel() != target) food.setFoodLevel(target);
        if (food.getSaturationLevel() != 0f) food.setSaturation(0f);
    }

    private static void hurt(ServerPlayer sp, NutritionConfig.Data c) {
        if (sp.level().getDifficulty() == Difficulty.PEACEFUL) return;
        float amount = Math.max(0.5f, c.coeursPerdusSoif * 2f);
        if (!c.soifPeutTuer) {
            amount = Math.min(amount, sp.getHealth() - 1f);
            if (amount <= 0f) return;
        }
        sp.hurt(sp.damageSources().dryOut(), amount);
    }

    private static String manque(NutritionData d, NutritionConfig.Data c) {
        boolean p = d.protein < c.seuilCarence;
        boolean n = d.nutrients < c.seuilCarence;
        if (p && n) return "viande et de fruits";
        return p ? "viande (protéines)" : "fruits (nutriments)";
    }

    private static void alerts(ServerPlayer sp, NutritionData d, NutritionConfig.Data c) {
        if (!c.messagesAlertes) return;
        // Soif basse
        if (d.hydration < 30f && (d.warnFlags & SOIF_BASSE) == 0) {
            d.warnFlags |= SOIF_BASSE;
            sp.sendSystemMessage(msg("Ta gorge est sèche… pense à boire (eau, jus, bière).", ChatFormatting.AQUA));
        } else if (d.hydration >= 35f) {
            d.warnFlags &= ~SOIF_BASSE;
        }
        // À sec
        if (d.hydration <= 0f && (d.warnFlags & SOIF_A_SEC) == 0) {
            d.warnFlags |= SOIF_A_SEC;
            sp.sendSystemMessage(msg("Tu meurs de soif ! Tu perdras " + coeurs(c) + " toutes les "
                    + fmt(c.minutesEntreDegatsSoif) + " minutes tant que tu ne bois pas.", ChatFormatting.RED));
        } else if (d.hydration >= 5f) {
            d.warnFlags &= ~SOIF_A_SEC;
        }
        // Protéines
        if (d.protein < c.seuilCarence && (d.warnFlags & CARENCE_PROTEINES) == 0) {
            d.warnFlags |= CARENCE_PROTEINES;
            sp.sendSystemMessage(msg("Ton corps réclame de la viande ou du poisson (protéines).", ChatFormatting.GOLD));
        } else if (d.protein >= c.seuilCarence + 5f) {
            d.warnFlags &= ~CARENCE_PROTEINES;
        }
        // Nutriments
        if (d.nutrients < c.seuilCarence && (d.warnFlags & CARENCE_NUTRIMENTS) == 0) {
            d.warnFlags |= CARENCE_NUTRIMENTS;
            sp.sendSystemMessage(msg("Ton corps réclame des fruits ou des légumes (nutriments).", ChatFormatting.GREEN));
        } else if (d.nutrients >= c.seuilCarence + 5f) {
            d.warnFlags &= ~CARENCE_NUTRIMENTS;
        }
    }

    private static String coeurs(NutritionConfig.Data c) {
        return c.coeursPerdusSoif == 1f ? "1 cœur" : fmt(c.coeursPerdusSoif) + " cœurs";
    }

    static String fmt(float v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.valueOf(v);
    }

    static MutableComponent msg(String text, ChatFormatting color) {
        return Component.literal("[Citizen] ").withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal(text).withStyle(color));
    }

    /** PC avec le mod : envoie les jauges pour l'affichage. Console / sans mod : rappel dans la barre d'action. */
    static void sync(ServerPlayer sp, NutritionData d, NutritionConfig.Data c) {
        if (sp.connection == null) return;
        if (sp.connection.hasChannel(SyncPayload.TYPE)) {
            boolean changed = Math.abs(d.protein - d.sentProtein) >= 0.5f
                    || Math.abs(d.nutrients - d.sentNutrients) >= 0.5f
                    || Math.abs(d.hydration - d.sentHydration) >= 0.5f;
            if (d.forceSync || changed) {
                d.forceSync = false;
                d.sentProtein = d.protein;
                d.sentNutrients = d.nutrients;
                d.sentHydration = d.hydration;
                PacketDistributor.sendToPlayer(sp, new SyncPayload(d.protein, d.nutrients, d.hydration));
            }
            return;
        }
        if (!c.actif || c.rappelConsoleSecondes <= 0 || sp.isCreative() || sp.isSpectator()) return;
        d.consoleHintTicks += 20;
        boolean bas = d.hydration < 30f || d.protein < c.seuilCarence || d.nutrients < c.seuilCarence;
        if (bas && d.consoleHintTicks >= c.rappelConsoleSecondes * 20) {
            d.consoleHintTicks = 0;
            sp.displayClientMessage(NutritionCommands.compactLine(d), true);
        }
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        NutritionConfig.Data c = NutritionConfig.get();
        if (!c.actif) return;
        if (FoodRules.isImpureWater(e.getItem()) && sp.getRandom().nextFloat() < c.chanceNauseeEauCroupie) {
            sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, c.dureeNauseeEauSecondes * 20, 0, false, true, true));
            if (c.messagesAlertes) {
                sp.sendSystemMessage(msg("Cette eau n'était pas propre… fais-la bouillir sur un feu de camp.",
                        ChatFormatting.DARK_GREEN));
            }
        }
        FoodRules.Gain g = FoodRules.gainFor(e.getItem(), sp);
        if (g.isEmpty()) return;
        NutritionData d = sp.getData(CitizenNutrition.NUTRITION);
        d.add(g);
        if (c.messagesGains) sp.displayClientMessage(gainLine(g), true);
        sync(sp, d, c);
    }

    static MutableComponent gainLine(FoodRules.Gain g) {
        MutableComponent line = Component.empty();
        boolean first = true;
        if (g.protein() > 0f) {
            line.append(Component.literal("+" + fmt(g.protein()) + " protéines").withStyle(ChatFormatting.RED));
            first = false;
        }
        if (g.nutrients() > 0f) {
            if (!first) line.append(Component.literal("  ·  ").withStyle(ChatFormatting.DARK_GRAY));
            line.append(Component.literal("+" + fmt(g.nutrients()) + " nutriments").withStyle(ChatFormatting.GREEN));
            first = false;
        }
        if (g.hydration() > 0f) {
            if (!first) line.append(Component.literal("  ·  ").withStyle(ChatFormatting.DARK_GRAY));
            line.append(Component.literal("+" + fmt(g.hydration()) + " hydratation").withStyle(ChatFormatting.AQUA));
        }
        return line;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            NutritionData d = sp.getData(CitizenNutrition.NUTRITION);
            d.forceSync = true;
            sync(sp, d, NutritionConfig.get());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            sp.getData(CitizenNutrition.NUTRITION).forceSync = true;
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            sp.getData(CitizenNutrition.NUTRITION).forceSync = true;
        }
    }

    private NutritionEvents() { }
}
