package com.wachi.filterstamp.network.payload.c2s;

import com.wachi.filterstamp.FilterStamp;
import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

@EventBusSubscriber(modid = FilterStamp.MODID)
public record RemoveHotbarPayload(UUID hotbar) implements CustomPacketPayload {

    public static final Type<RemoveHotbarPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(FilterStamp.MODID, "remove_hotbar")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, RemoveHotbarPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeUUID(payload.hotbar()),
                    (buffer) -> new RemoveHotbarPayload(buffer.readUUID())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RemoveHotbarPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        var data = player.getData(FilterStampDataAttachments.HANDLER);
        data.removeHotbar(payload.hotbar());

        player.syncData(FilterStampDataAttachments.HANDLER);
    }

    @SubscribeEvent
    public static void registerMessage(RegisterPayloadHandlersEvent event) {
        event.registrar(FilterStamp.NETWORK_VERSION)
                .playToServer(TYPE, STREAM_CODEC, RemoveHotbarPayload::handle);
    }
}
