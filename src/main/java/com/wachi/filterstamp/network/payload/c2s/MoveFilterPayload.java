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
public record MoveFilterPayload(int index, int direction) implements CustomPacketPayload {

    public static final Type<MoveFilterPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(FilterStamp.MODID, "move_filter")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, MoveFilterPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        buffer.writeInt(payload.index());
                        buffer.writeByte(Integer.signum(payload.direction()));
                    },
                    buffer -> new MoveFilterPayload(buffer.readInt(), buffer.readByte())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MoveFilterPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || payload.direction() == 0) return;

        player.getData(FilterStampDataAttachments.HANDLER)
                .moveSlot(payload.index(), payload.direction());
        player.syncData(FilterStampDataAttachments.HANDLER);
    }

    @SubscribeEvent
    public static void registerMessage(RegisterPayloadHandlersEvent event) {
        event.registrar(FilterStamp.NETWORK_VERSION)
                .playToServer(TYPE, STREAM_CODEC, MoveFilterPayload::handle);
    }
}
