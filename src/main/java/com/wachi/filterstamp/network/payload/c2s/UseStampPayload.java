package com.wachi.filterstamp.network.payload.c2s;

import com.wachi.filterstamp.FilterStamp;
import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import com.wachi.filterstamp.server.ServerEvents;
import net.minecraft.network.FriendlyByteBuf;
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
public record UseStampPayload(Integer vIndex) implements CustomPacketPayload {

    public static final Type<UseStampPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(FilterStamp.MODID, "use_stamp")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, UseStampPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeNullable(payload.vIndex(), FriendlyByteBuf::writeInt),
                    (buffer) -> new UseStampPayload(buffer.readNullable(FriendlyByteBuf::readInt))
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UseStampPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        ServerEvents.useStamp(player, payload.vIndex());
    }

    @SubscribeEvent
    public static void registerMessage(RegisterPayloadHandlersEvent event) {
        event.registrar(FilterStamp.NETWORK_VERSION)
                .playToServer(TYPE, STREAM_CODEC, UseStampPayload::handle);
    }
}
