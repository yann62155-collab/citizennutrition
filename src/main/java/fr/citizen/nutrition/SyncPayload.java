package fr.citizen.nutrition;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Envoie les jauges au client PC pour l'affichage à l'écran. */
public record SyncPayload(float protein, float nutrients, float hydration) implements CustomPacketPayload {
    public static final Type<SyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CitizenNutrition.MOD_ID, "jauges"));

    public static final StreamCodec<ByteBuf, SyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, SyncPayload::protein,
            ByteBufCodecs.FLOAT, SyncPayload::nutrients,
            ByteBufCodecs.FLOAT, SyncPayload::hydration,
            SyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
