package com.wachi.filterstamp.client;

import com.wachi.filterstamp.client.hud.HudInfo;
import com.wachi.filterstamp.network.payload.c2s.UseStampPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber
public class ClientKeyPress {

    @SubscribeEvent
    public static void detectKeyPress(ClientTickEvent.Post event) {
        while(FilterStampKeys.SELECT_STAMP_DOWN.get().consumeClick())
            ClientEvents.moveSelectedStamp(false);
        while(FilterStampKeys.SELECT_STAMP_UP.get().consumeClick())
            ClientEvents.moveSelectedStamp(true);
        while(FilterStampKeys.SELECT_ITEM_RIGHT.get().consumeClick())
            ClientEvents.moveSelectedItem(false);
        while(FilterStampKeys.SELECT_ITEM_LEFT.get().consumeClick())
            ClientEvents.moveSelectedItem(true);

        while(FilterStampKeys.USE_STAMP.get().consumeClick())
            useStampKeyPressed();
    }

    private static void useStampKeyPressed(){
        PacketDistributor.sendToServer(
                new UseStampPayload(HudInfo.getvIndex())
        );
    }

}
