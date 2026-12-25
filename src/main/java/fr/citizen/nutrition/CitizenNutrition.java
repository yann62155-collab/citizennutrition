package fr.citizen.nutrition;

import com.mojang.logging.LogUtils;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

import java.util.function.Supplier;

/** Citizen Nutrition : protéines, nutriments et soif pour le serveur Citizen. */
@Mod(CitizenNutrition.MOD_ID)
public final class CitizenNutrition {
    public static final String MOD_ID = "citizennutrition";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MOD_ID);

    /** Jauges du joueur, sauvegardées avec ses données. Remises à la valeur de départ à la mort. */
    public static final Supplier<AttachmentType<NutritionData>> NUTRITION = ATTACHMENTS.register("nutrition",
            () -> AttachmentType.builder(() -> new NutritionData()).serialize(NutritionData.CODEC).build());

    public CitizenNutrition(IEventBus modBus, ModContainer container) {
        ATTACHMENTS.register(modBus);
        NutritionItems.ITEMS.register(modBus);
        NutritionItems.SERIALIZERS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
                NutritionItems.gourdes().forEach(g -> e.accept(g.get()));
            }
        });
        NutritionConfig.load();

        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(SyncPayload.TYPE, SyncPayload.STREAM_CODEC,
                        (payload, ctx) -> ctx.enqueueWork(() -> ClientCache.set(payload))));

        NeoForge.EVENT_BUS.addListener((ServerStartingEvent e) -> NutritionConfig.load());
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> NutritionCommands.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.register(NutritionEvents.class);

        LOGGER.info("Citizen Nutrition chargé.");
    }
}
