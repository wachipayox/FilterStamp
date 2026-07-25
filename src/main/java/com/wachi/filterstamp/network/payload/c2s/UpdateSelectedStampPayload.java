package com.wachi.filterstamp.network.payload.c2s;

import com.wachi.filterstamp.FilterStamp;
import com.wachi.filterstamp.fstamp.FStampsHotbar;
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
public record UpdateSelectedStampPayload(int selected) implements CustomPacketPayload {

    public static final Type<UpdateSelectedStampPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(FilterStamp.MODID, "sel_stamp")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateSelectedStampPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeInt(payload.selected()),
                    (buffer) -> new UpdateSelectedStampPayload(buffer.readInt())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UpdateSelectedStampPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        if(player.getData(FilterStampDataAttachments.HANDLER)
                .getCurrentHotbar() instanceof FStampsHotbar hBar)
            hBar.clampSelected(payload.selected);
    }

    @SubscribeEvent
    public static void registerMessage(RegisterPayloadHandlersEvent event) {
        event.registrar(FilterStamp.NETWORK_VERSION)
                .playToServer(TYPE, STREAM_CODEC, UpdateSelectedStampPayload::handle);
    }
}
