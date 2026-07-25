package com.wachi.filterstamp.network.payload.c2s;

import com.wachi.filterstamp.FilterStamp;
import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import com.wachi.filterstamp.playerdata.PlayerFilterStampHandler;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@EventBusSubscriber(modid = FilterStamp.MODID)
public record CreateHotbarPayload(String name) implements CustomPacketPayload {

    public static final Type<CreateHotbarPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(FilterStamp.MODID, "create_hotbar")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, CreateHotbarPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeUtf(payload.name(), PlayerFilterStampHandler.MAX_NAME_LENGTH),
                    (buffer) -> new CreateHotbarPayload(buffer.readUtf(PlayerFilterStampHandler.MAX_NAME_LENGTH))
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CreateHotbarPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        var data = player.getData(FilterStampDataAttachments.HANDLER);
        data.createHotbar(payload.name(), true);

        player.syncData(FilterStampDataAttachments.HANDLER);
    }

    @SubscribeEvent
    public static void registerMessage(RegisterPayloadHandlersEvent event) {
        event.registrar(FilterStamp.NETWORK_VERSION)
                .playToServer(TYPE, STREAM_CODEC, CreateHotbarPayload::handle);
    }
}
