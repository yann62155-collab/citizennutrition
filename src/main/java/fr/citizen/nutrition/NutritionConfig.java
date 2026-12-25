package fr.citizen.nutrition;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.neoforged.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fichier config/citizennutrition.json (modifiable par FTP, puis /cnutrition reload). */
public final class NutritionConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** Valeurs données par un aliment ou une boisson précise. */
    public static final class Valeurs {
        public float proteines;
        public float nutriments;
        public float hydratation;

        public Valeurs() { }

        public Valeurs(float proteines, float nutriments, float hydratation) {
            this.proteines = proteines;
            this.nutriments = nutriments;
            this.hydratation = hydratation;
        }
    }

    public static final class Data {
        /** Active ou coupe tout le système. */
        public boolean actif = true;

        // --- Jauges (0 à 100) ---
        /** Valeur des trois jauges à la première connexion et après une mort. */
        public float valeurDepart = 70f;
        /** Version du fichier (sert à mettre à jour les anciennes valeurs). */
        public int versionConfig = VERSION;

        /** Points perdus par minute de jeu. 100 / 2 = 50 min avant d'être à sec. */
        public float soifParMinute = 2.0f;
        /** 100 / 1.3 = environ 1 h 15. */
        public float proteinesParMinute = 1.3f;
        /** 100 / 1.0 = 1 h 40. */
        public float nutrimentsParMinute = 1.0f;

        // --- Faim de Minecraft ---
        /**
         * Remplace la faim de Minecraft : la barre de faim reste fixe, seules les jauges Citizen comptent.
         * Le joueur ne régénère sa vie que s'il n'est ni en carence ni assoiffé.
         */
        public boolean remplacerFaimMinecraft = true;

        // --- Ce qui donne plus soif ---
        public float multiplicateurCourse = 2.0f;
        public float multiplicateurChaleur = 1.5f;
        public float multiplicateurNether = 2.0f;
        /** Température de biome à partir de laquelle il fait chaud (désert, savane, badlands = 2.0). */
        public float temperatureChaude = 1.0f;

        // --- Soif : perte de cœurs ---
        /** Toutes les X minutes passées à 0 d'hydratation, le joueur perd des cœurs. */
        public float minutesEntreDegatsSoif = 10f;
        public float coeursPerdusSoif = 1f;
        /** Si false, la soif s'arrête à un demi-cœur et ne tue pas. */
        public boolean soifPeutTuer = true;

        // --- Carences : nausée ---
        /** En dessous de ce seuil (protéines OU nutriments), le joueur est en carence. */
        public float seuilCarence = 20f;
        /** En dessous de ce seuil, la nausée arrive à coup sûr. */
        public float seuilCritique = 5f;
        /** Toutes les X secondes en carence, on tente une nausée. */
        public int secondesEntreNausees = 120;
        /** Chance (0 à 1) d'avoir la nausée à chaque tentative, entre le seuil critique et le seuil de carence. */
        public float chanceNausee = 0.5f;
        public int dureeNauseeSecondes = 12;
        /** Si true, une carence fait aussi perdre des cœurs comme la soif. */
        public boolean carencePerdCoeurs = false;

        // --- Eau croupie (gourde remplie dans une source, fiole d'eau) ---
        /** Chance (0 à 1) d'avoir la nausée en buvant de l'eau non purifiée. */
        public float chanceNauseeEauCroupie = 0.35f;
        public int dureeNauseeEauSecondes = 10;
        /** Les fioles d'eau de Minecraft comptent aussi comme de l'eau croupie. */
        public boolean fioleEauCroupie = true;

        // --- Fabrication de la gourde ---
        /** Métiers de Citizen Métiers autorisés à fabriquer la gourde. */
        public List<String> metiersGourde = new ArrayList<>(List.of("taverne", "menuisier"));
        /** Emblèmes d'entreprise (Citizen Economy) autorisés si Citizen Métiers est absent. */
        public List<String> emblemesGourde = new ArrayList<>(List.of("TAV", "MEN"));
        /** Mots reconnus dans le secteur / le nom d'une entreprise sans emblème. */
        public List<String> motsClesGourde = new ArrayList<>(List.of("taverne", "auberge", "menuiserie", "menuisier"));
        /** Les OP (niveau 2) peuvent fabriquer la gourde sans métier. */
        public boolean adminsPassent = true;
        /** Si Citizen Economy est absent : true = personne ne fabrique, false = tout le monde fabrique. */
        public boolean bloquerSansEconomie = false;

        // --- Messages ---
        public boolean messagesAlertes = true;
        /** Affiche les gains (+protéines, +eau...) au-dessus de la barre après avoir mangé ou bu. */
        public boolean messagesGains = true;
        /** Rappel dans la barre d'action pour les joueurs sans le mod (console) quand une jauge est basse, en secondes. */
        public int rappelConsoleSecondes = 30;

        // --- Calcul automatique à partir de la valeur de faim de l'aliment ---
        public float facteurViande = 6f;
        public float facteurViandeCrue = 3f;
        public float facteurFruit = 8f;
        public float facteurLegume = 5f;
        public float facteurPlatComplet = 3f;
        public float hydratationEau = 30f;
        public float hydratationJus = 30f;
        public float nutrimentsJus = 15f;
        public float hydratationAlcool = 15f;
        public float hydratationLait = 25f;
        public float proteinesLait = 10f;
        public float hydratationBoissonAutre = 20f;
        public float hydratationSoupe = 10f;
        /** Les fruits juteux hydratent un peu (x valeur de faim). */
        public float hydratationParFruit = 1.5f;

        // --- Mots reconnus dans l'identifiant des objets des autres mods ---
        public List<String> motsViande = new ArrayList<>(List.of(
                "beef", "boeuf", "steak", "chicken", "poulet", "pork", "porc", "porkchop", "bacon", "ham", "jambon",
                "mutton", "mouton", "lamb", "agneau", "rabbit", "lapin", "meat", "viande", "sausage", "saucisse",
                "fish", "poisson", "cod", "morue", "salmon", "saumon", "tuna", "thon", "trout", "truite",
                "venison", "gibier", "egg", "oeuf", "oeufs", "eggs", "drumstick", "cuisse", "patty"));
        public List<String> motsCru = new ArrayList<>(List.of("raw", "cru", "crue"));
        public List<String> motsFruit = new ArrayList<>(List.of(
                "apple", "pomme", "berry", "berries", "baie", "baies", "fruit", "fruits", "melon", "orange",
                "cherry", "cerise", "grape", "raisin", "pear", "poire", "peach", "peche", "strawberry", "fraise",
                "banana", "banane", "lemon", "citron", "mango", "mangue", "pineapple", "ananas", "plum", "prune",
                "blueberry", "myrtille", "raspberry", "framboise", "chorus", "coconut", "coco", "kiwi", "fig", "figue"));
        public List<String> motsLegume = new ArrayList<>(List.of(
                "carrot", "carotte", "potato", "patate", "pomme_de_terre", "beetroot", "betterave", "salad", "salade",
                "lettuce", "laitue", "tomato", "tomate", "cabbage", "chou", "onion", "oignon", "vegetable", "legume",
                "legumes", "rice", "riz", "corn", "mais", "pumpkin", "citrouille", "frites", "fries", "bean", "haricot",
                "pea", "pois", "pepper", "poivron", "mushroom", "champignon"));
        public List<String> motsPlatComplet = new ArrayList<>(List.of(
                "burger", "sandwich", "stew", "ragout", "soup", "soupe", "plat", "saute", "pie", "tourte", "kebab",
                "skewer", "brochette", "pasta", "pates", "dish", "meal", "repas", "curry", "roast", "roti", "wrap"));
        public List<String> motsEau = new ArrayList<>(List.of("water", "eau"));
        public List<String> motsJus = new ArrayList<>(List.of("juice", "jus", "smoothie", "lemonade", "limonade"));
        public List<String> motsAlcool = new ArrayList<>(List.of(
                "beer", "biere", "ale", "lager", "stout", "wine", "vin", "mead", "hydromel", "cider", "cidre",
                "rum", "rhum", "whisky", "whiskey", "vodka", "brandy", "liqueur", "sake", "alcohol", "alcool"));
        public List<String> motsLait = new ArrayList<>(List.of("milk", "lait"));

        /**
         * Valeurs fixes par objet (prioritaires sur le calcul automatique).
         * Ajoute ici les boissons de tes mods de taverne, ex : "monmod:biere_blonde".
         */
        public Map<String, Valeurs> aliments = defaultsAliments();
    }

    private static Map<String, Valeurs> defaultsAliments() {
        Map<String, Valeurs> m = new LinkedHashMap<>();
        m.put("citizennutrition:gourde_eau_pure", new Valeurs(0f, 0f, 25f));
        m.put("citizennutrition:gourde_eau_croupie", new Valeurs(0f, 0f, 20f));
        m.put("citizennourriture:burger_dragonnier", new Valeurs(40f, 20f, 0f));
        m.put("citizennourriture:filet_de_saumon", new Valeurs(40f, 25f, 0f));
        m.put("citizennourriture:saute_de_poulet", new Valeurs(40f, 15f, 0f));
        m.put("minecraft:rabbit_stew", new Valeurs(25f, 25f, 10f));
        m.put("minecraft:beetroot_soup", new Valeurs(0f, 30f, 15f));
        m.put("minecraft:mushroom_stew", new Valeurs(5f, 20f, 15f));
        m.put("minecraft:suspicious_stew", new Valeurs(0f, 15f, 10f));
        m.put("minecraft:golden_apple", new Valeurs(0f, 40f, 5f));
        m.put("minecraft:enchanted_golden_apple", new Valeurs(30f, 100f, 30f));
        m.put("minecraft:golden_carrot", new Valeurs(0f, 35f, 0f));
        m.put("minecraft:honey_bottle", new Valeurs(0f, 10f, 15f));
        m.put("minecraft:rotten_flesh", new Valeurs(5f, 0f, 0f));
        m.put("minecraft:spider_eye", new Valeurs(3f, 0f, 0f));
        m.put("minecraft:pufferfish", new Valeurs(5f, 0f, 0f));
        m.put("minecraft:dried_kelp", new Valeurs(0f, 5f, 0f));
        m.put("minecraft:cookie", new Valeurs(0f, 2f, 0f));
        m.put("minecraft:pumpkin_pie", new Valeurs(3f, 15f, 0f));
        return m;
    }

    public static final int VERSION = 3;

    private static volatile Data data = new Data();

    public static Data get() {
        return data;
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("citizennutrition.json");
    }

    /** Relit le fichier (le crée s'il n'existe pas) et complète les champs manquants. */
    public static synchronized boolean load() {
        Path f = file();
        boolean ok = true;
        try {
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                    JsonObject json = JsonParser.parseReader(r).getAsJsonObject();
                    int version = json.has("versionConfig") ? json.get("versionConfig").getAsInt() : 1;
                    Data d = GSON.fromJson(json, Data.class);
                    if (d != null) {
                        if (version < 2) {
                            // Version 2 : consommation plus rapide
                            Data def = new Data();
                            d.soifParMinute = def.soifParMinute;
                            d.proteinesParMinute = def.proteinesParMinute;
                            d.nutrimentsParMinute = def.nutrimentsParMinute;
                        }
                        if (version < 3) {
                            // Version 3 : consommation un peu plus lente, gourdes
                            Data def = new Data();
                            d.soifParMinute = def.soifParMinute;
                            d.proteinesParMinute = def.proteinesParMinute;
                            d.nutrimentsParMinute = def.nutrimentsParMinute;
                            if (d.aliments != null) {
                                d.aliments.putIfAbsent("citizennutrition:gourde_eau_pure", def.aliments.get("citizennutrition:gourde_eau_pure"));
                                d.aliments.putIfAbsent("citizennutrition:gourde_eau_croupie", def.aliments.get("citizennutrition:gourde_eau_croupie"));
                            }
                        }
                        Data defs = new Data();
                        if (d.metiersGourde == null) d.metiersGourde = defs.metiersGourde;
                        if (d.emblemesGourde == null) d.emblemesGourde = defs.emblemesGourde;
                        if (d.motsClesGourde == null) d.motsClesGourde = defs.motsClesGourde;
                        d.versionConfig = VERSION;
                        Data def = new Data();
                        if (d.aliments == null) d.aliments = def.aliments;
                        if (d.motsViande == null) d.motsViande = def.motsViande;
                        if (d.motsCru == null) d.motsCru = def.motsCru;
                        if (d.motsFruit == null) d.motsFruit = def.motsFruit;
                        if (d.motsLegume == null) d.motsLegume = def.motsLegume;
                        if (d.motsPlatComplet == null) d.motsPlatComplet = def.motsPlatComplet;
                        if (d.motsEau == null) d.motsEau = def.motsEau;
                        if (d.motsJus == null) d.motsJus = def.motsJus;
                        if (d.motsAlcool == null) d.motsAlcool = def.motsAlcool;
                        if (d.motsLait == null) d.motsLait = def.motsLait;
                        if (d.minutesEntreDegatsSoif <= 0) d.minutesEntreDegatsSoif = 10f;
                        if (d.secondesEntreNausees <= 0) d.secondesEntreNausees = 120;
                        data = d;
                    }
                }
            }
            save();
        } catch (Exception e) {
            ok = false;
            CitizenNutrition.LOGGER.error("Citizen Nutrition : lecture de {} impossible, valeurs précédentes conservées", f, e);
        }
        FoodRules.clearCache();
        GourdeJobs.clearAll();
        return ok;
    }

    private static void save() throws Exception {
        Path f = file();
        Files.createDirectories(f.getParent());
        try (Writer w = Files.newBufferedWriter(f, StandardCharsets.UTF_8)) {
            GSON.toJson(data, w);
        }
    }

    private NutritionConfig() { }
}
