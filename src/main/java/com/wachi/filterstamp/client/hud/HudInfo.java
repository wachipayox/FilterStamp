package com.wachi.filterstamp.client.hud;

import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.wachi.filterstamp.client.FilterStampKeys;
import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import javax.annotation.Nullable;

@EventBusSubscriber
public class HudInfo {

    public static FilteringBehaviour lookingAt_filterBehaviour = null;
    public static LinkBehaviour lookingAt_linkBehaviour = null;

    public static int hudShow = 0;

    private static Integer vIndex = null;
    private static int lastSize = 0;

    public static void changeVindex(Integer newVindex) {
        if(Minecraft.getInstance().player == null) return;

        var data = Minecraft.getInstance().player.getData(FilterStampDataAttachments.HANDLER);
        var slot = data.getSlot(data.getSelectedStamp());
        if(slot == null) return;

        vIndex = newVindex;

        if(vIndex != null && (vIndex >= slot.getItems().size() || vIndex < 0))
            vIndex = null;

        lastSize = slot.getItems().size();
    }

    public static Integer getvIndex() {
        return vIndex;
    }

    public static int getLastSize() {
        return lastSize;
    }

    @SubscribeEvent
    public static void onLogOut(ClientPlayerNetworkEvent.LoggingOut event){
        vIndex = null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPreTick(ClientTickEvent.Pre event) {
        if(lookingAt_filterBehaviour != null || lookingAt_linkBehaviour != null){
            lookingAt_filterBehaviour = null;
            lookingAt_linkBehaviour = null;

            if(hudShow < 20)
                hudShow++;

        } else if(hudShow > 0)
            hudShow--;
    }

    public static boolean hudShouldRender(){
        return hudShow > 0;
    }

    public static void setLookingAtFilter(FilteringBehaviour behaviour) {
        lookingAt_filterBehaviour = behaviour;
    }

    public static void setLookingAtLink(LinkBehaviour behaviour) {
        lookingAt_linkBehaviour = behaviour;
    }

    public static @Nullable MutableComponent getTooltip(boolean rLink){
        assert Minecraft.getInstance().level == null || Minecraft.getInstance().player == null;
        var data = Minecraft.getInstance().player.getData(FilterStampDataAttachments.HANDLER);

        if(
                !data.slotExists(data.getSelectedStamp())
                || data.getSlot(data.getSelectedStamp()).getItems().isEmpty()
        ) return null;

        MutableComponent mc = Component.translatable(
                "hud.filter_stamp.use_stamp",
                FilterStampKeys.USE_STAMP.get().getKey().getDisplayName()
        );

        int filters = (int) data.getSlot(data.getSelectedStamp()).getItems().stream()
                .filter(
                        stack -> stack.getItem() instanceof FilterItem
                ).count();

        if(filters > 0)
            mc.append(" ").append(
                    Component.translatable(
                            "hud.filter_stamp.filter_cost",
                            (rLink ? filters : 1)
                    )
            );

        return mc;
    }
}
