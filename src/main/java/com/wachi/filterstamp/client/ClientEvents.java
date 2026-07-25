package com.wachi.filterstamp.client;

import com.wachi.filterstamp.client.hud.HudInfo;
import com.wachi.filterstamp.network.payload.c2s.UpdateSelectedStampPayload;
import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

public class ClientEvents {

    public static void moveSelectedStamp(boolean up){
        if(!(Minecraft.getInstance().player instanceof Player pl)) return;
        var data = pl.getData(FilterStampDataAttachments.HANDLER);

        if(
                (!HudInfo.hudShouldRender() && Minecraft.getInstance().screen == null)
                || data.getCurrentHotbarSize() < 2
        ) return;

        if(up) data.selectUp();
        else data.selectDown();

        HudInfo.changeVindex(null);

        PacketDistributor.sendToServer(new UpdateSelectedStampPayload(data.getSelectedStamp()));
    }

    public static void moveSelectedItem(boolean left){
        if(!(Minecraft.getInstance().player instanceof Player pl)) return;
        var data = pl.getData(FilterStampDataAttachments.HANDLER);

        if(!HudInfo.hudShouldRender() || Minecraft.getInstance().screen != null)
            return;

        var slot = data.getSlot(data.getSelectedStamp());
        if(slot == null) return;

        Integer v = HudInfo.getvIndex();
        if(v == null) v = left ? slot.getItems().size() : -1;
        if(left) v--;
        else v++;

        HudInfo.changeVindex(v);
    }
}
