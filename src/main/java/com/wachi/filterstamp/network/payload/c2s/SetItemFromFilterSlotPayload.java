package com.wachi.filterstamp.network.payload.c2s;

import com.wachi.filterstamp.FilterStamp;
import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@EventBusSubscriber(modid = FilterStamp.MODID)
public record SetItemFromFilterSlotPayload(int index, int subIndex, ItemStack stack) implements CustomPacketPayload {

    public static final Type<SetItemFromFilterSlotPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(FilterStamp.MODID, "set_filter_slot_item")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, SetItemFromFilterSlotPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        buffer.writeInt(payload.index());
                        buffer.writeInt(payload.subIndex());
                        ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, payload.stack());
                    },
                    (buffer) -> new SetItemFromFilterSlotPayload(
                            buffer.readInt(),
                            buffer.readInt(),
                            ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer)
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SetItemFromFilterSlotPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        var slot = player.getData(FilterStampDataAttachments.HANDLER).getSlot(payload.index());
        if(slot == null) return;

        slot.overrideItemSlot(payload.subIndex(), payload.stack().copyWithCount(1));
        
        player.syncData(FilterStampDataAttachments.HANDLER);
    }

    @SubscribeEvent
    public static void registerMessage(RegisterPayloadHandlersEvent event) {
        event.registrar(FilterStamp.NETWORK_VERSION)
                .playToServer(TYPE, STREAM_CODEC, SetItemFromFilterSlotPayload::handle);
    }
}
