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

@EventBusSubscriber(modid = FilterStamp.MODID)
public record RemoveSlotFromFilterPayload(int index, int subIndex) implements CustomPacketPayload {

    public static final Type<RemoveSlotFromFilterPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(FilterStamp.MODID, "remove_filter_slot")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, RemoveSlotFromFilterPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        buffer.writeInt(payload.index());
                        buffer.writeInt(payload.subIndex());
                    },
                    (buffer) -> new RemoveSlotFromFilterPayload(
                            buffer.readInt(),
                            buffer.readInt()
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RemoveSlotFromFilterPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        var handler = player.getData(FilterStampDataAttachments.HANDLER);
        var slot = handler.getSlot(payload.index());
        if(slot == null || !slot.slotExists(payload.subIndex())) return;

        if (slot.getItems().size() == 1) {
            handler.removeSlot(payload.index());
        } else {
            slot.removeItemSlot(payload.subIndex());
        }
        
        player.syncData(FilterStampDataAttachments.HANDLER);
    }

    @SubscribeEvent
    public static void registerMessage(RegisterPayloadHandlersEvent event) {
        event.registrar(FilterStamp.NETWORK_VERSION)
                .playToServer(TYPE, STREAM_CODEC, RemoveSlotFromFilterPayload::handle);
    }
}
