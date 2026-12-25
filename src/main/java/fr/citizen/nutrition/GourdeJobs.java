package fr.citizen.nutrition;

import java.lang.reflect.Method;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Le joueur travaille-t-il à la taverne ou à la menuiserie ?
 * 1. Citizen Métiers présent : on réutilise sa détection (emblèmes TAV / MEN, forçages, mots-clés).
 * 2. Sinon : entreprises ACTIVES de Citizen Economy (emblème ou mot-clé).
 * Tout passe par réflexion : le mod se charge même sans ces deux mods.
 */
public final class GourdeJobs {
    private record Entry(Boolean allowed, long at) { }

    private static final long MAX_AGE_MS = 20_000;
    private static final Map<UUID, Entry> CACHE = new ConcurrentHashMap<>();
    private static volatile boolean warned;

    /** true = autorisé ; false = non ; null = impossible à savoir (économie absente). */
    public static Boolean canCraft(UUID player) {
        NutritionConfig.Data c = NutritionConfig.get();
        Set<String> metiers = fromMetiers(player);
        if (metiers != null) {
            for (String m : c.metiersGourde) if (metiers.contains(norm(m))) return true;
            return false;
        }
        Entry e = CACHE.get(player);
        if (e != null && System.currentTimeMillis() - e.at < MAX_AGE_MS) return e.allowed;
        Boolean r = fromEconomy(player, c);
        CACHE.put(player, new Entry(r, System.currentTimeMillis()));
        return r;
    }

    public static void clearAll() {
        CACHE.clear();
    }

    @SuppressWarnings("unchecked")
    private static Set<String> fromMetiers(UUID player) {
        try {
            Class<?> jobs = Class.forName("fr.citizen.metiers.Jobs");
            Object r = jobs.getMethod("of", UUID.class).invoke(null, player);
            return r == null ? null : (Set<String>) r;
        } catch (ClassNotFoundException e) {
            return null;
        } catch (Throwable t) {
            warnOnce(t);
            return null;
        }
    }

    private static Boolean fromEconomy(UUID player, NutritionConfig.Data c) {
        try {
            Class<?> rt;
            try {
                rt = Class.forName("fr.citizen.economy.platform.EconomyRuntime");
            } catch (ClassNotFoundException e) {
                return null;
            }
            Object cur = rt.getMethod("current").invoke(null);
            if (cur == null) return null;
            Object eco = rt.getMethod("economy").invoke(cur);
            Object companies = eco.getClass().getField("companies").get(eco);
            Method m = companies.getClass().getMethod("companiesOf", UUID.class);
            List<?> list = (List<?>) ((CompletableFuture<?>) m.invoke(companies, player)).get(1500, TimeUnit.MILLISECONDS);
            for (Object co : list) {
                if (!"ACTIVE".equals(String.valueOf(call(co, "status")))) continue;
                String emblem = norm(call(co, "emblem"));
                for (String e : c.emblemesGourde) if (emblem.equals(norm(e))) return true;
                if (!emblem.isEmpty() && !emblem.equals("null")) continue;
                String text = norm(call(co, "sector")) + " " + norm(call(co, "name"));
                for (String k : c.motsClesGourde) if (!k.isBlank() && text.contains(norm(k))) return true;
            }
            return false;
        } catch (Throwable t) {
            warnOnce(t);
            return null;
        }
    }

    private static void warnOnce(Throwable t) {
        if (!warned) {
            warned = true;
            CitizenNutrition.LOGGER.warn("Citizen Nutrition : lecture des entreprises impossible", t);
        }
    }

    private static Object call(Object o, String method) {
        try {
            return o.getClass().getMethod(method).invoke(o);
        } catch (Exception e) {
            return null;
        }
    }

    static String norm(Object o) {
        String s = o == null ? "" : String.valueOf(o);
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return s.toLowerCase(Locale.ROOT).trim();
    }

    private GourdeJobs() { }
}
