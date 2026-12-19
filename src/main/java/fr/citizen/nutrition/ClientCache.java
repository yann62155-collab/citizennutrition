package fr.citizen.nutrition;

/** Dernières valeurs reçues du serveur (côté client uniquement, sans classe client ici). */
public final class ClientCache {
    public static volatile boolean received;
    public static volatile float protein;
    public static volatile float nutrients;
    public static volatile float hydration;

    public static void set(SyncPayload p) {
        protein = p.protein();
        nutrients = p.nutrients();
        hydration = p.hydration();
        received = true;
    }

    private ClientCache() { }
}
