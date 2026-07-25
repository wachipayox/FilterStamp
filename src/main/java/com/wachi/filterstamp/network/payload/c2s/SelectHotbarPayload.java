package com.wachi.filterstamp.network.payload.c2s;

import com.wachi.filterstamp.FilterStamp;
import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import net.minecraft.network.FriendlyByteBuf;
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
public record SelectHotbarPayload(UUID hotbar) implements CustomPacketPayload {

    public static final Type<SelectHotbarPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(FilterStamp.MODID, "select_hotbar")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectHotbarPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeNullable(payload.hotbar(), (subBuffer, v) -> subBuffer.writeUUID(v)),
                    (buffer) -> new SelectHotbarPayload(buffer.readNullable(subBuffer -> subBuffer.readUUID()))
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelectHotbarPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        var data = player.getData(FilterStampDataAttachments.HANDLER);
        data.setSelectedHotbar(payload.hotbar());

        player.syncData(FilterStampDataAttachments.HANDLER);
    }

    @SubscribeEvent
    public static void registerMessage(RegisterPayloadHandlersEvent event) {
        event.registrar(FilterStamp.NETWORK_VERSION)
                .playToServer(TYPE, STREAM_CODEC, SelectHotbarPayload::handle);
    }
}
