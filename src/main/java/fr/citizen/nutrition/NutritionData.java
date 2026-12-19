package fr.citizen.nutrition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Les trois jauges d'un joueur (0 à 100) et ses minuteurs. */
public final class NutritionData {
    public static final Codec<NutritionData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("proteines").forGetter(d -> d.protein),
            Codec.FLOAT.fieldOf("nutriments").forGetter(d -> d.nutrients),
            Codec.FLOAT.fieldOf("hydratation").forGetter(d -> d.hydration),
            Codec.INT.optionalFieldOf("soifTicks", 0).forGetter(d -> d.thirstTicks),
            Codec.INT.optionalFieldOf("carenceTicks", 0).forGetter(d -> d.deficitTicks)
    ).apply(i, NutritionData::new));

    public static final float MAX = 100f;

    public float protein;
    public float nutrients;
    public float hydration;
    /** Temps passé à 0 d'hydratation depuis le dernier cœur perdu. */
    public int thirstTicks;
    /** Temps passé en carence depuis le dernier jet de nausée. */
    public int deficitTicks;

    // Non sauvegardé
    public boolean forceSync = true;
    public float sentProtein = -1, sentNutrients = -1, sentHydration = -1;
    public int warnFlags;
    public int consoleHintTicks;

    public NutritionData() {
        float start = NutritionConfig.get().valeurDepart;
        this.protein = start;
        this.nutrients = start;
        this.hydration = start;
    }

    public NutritionData(float protein, float nutrients, float hydration, int thirstTicks, int deficitTicks) {
        this.protein = clamp(protein);
        this.nutrients = clamp(nutrients);
        this.hydration = clamp(hydration);
        this.thirstTicks = thirstTicks;
        this.deficitTicks = deficitTicks;
    }

    public void add(FoodRules.Gain g) {
        protein = clamp(protein + g.protein());
        nutrients = clamp(nutrients + g.nutrients());
        hydration = clamp(hydration + g.hydration());
        forceSync = true;
    }

    public static float clamp(float v) {
        return Math.max(0f, Math.min(MAX, v));
    }
}
