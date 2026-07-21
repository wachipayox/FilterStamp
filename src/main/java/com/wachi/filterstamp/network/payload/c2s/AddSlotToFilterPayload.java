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
public record AddSlotToFilterPayload(int index) implements CustomPacketPayload {

    public static final Type<AddSlotToFilterPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(FilterStamp.MODID, "add_filter_slot")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, AddSlotToFilterPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeInt(payload.index()),
                    (buffer) -> new AddSlotToFilterPayload(buffer.readInt())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AddSlotToFilterPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        var slot = player.getData(FilterStampDataAttachments.HANDLER).getSlot(payload.index());
        if(slot == null) return;

        slot.addEmptyItemSlot();

        player.syncData(FilterStampDataAttachments.HANDLER);
    }

    @SubscribeEvent
    public static void registerMessage(RegisterPayloadHandlersEvent event) {
        event.registrar(FilterStamp.NETWORK_VERSION)
                .playToServer(TYPE, STREAM_CODEC, AddSlotToFilterPayload::handle);
    }
}
