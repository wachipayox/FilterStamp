package com.wachi.filterstamp.mixins.create;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.content.redstone.link.LinkRenderer;
import com.wachi.filterstamp.client.hud.HudInfo;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(LinkRenderer.class)
public class RedstoneLinkHUDRenderMixin {

    @Inject(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/simibubi/create/foundation/blockEntity/behaviour/"
                            + "ValueSettingsClient;showHoverTip(Ljava/util/List;)V"
            )
    )
    private static void filterstamp$addTooltipLines(
            CallbackInfo ci,
            @Local(name = "tip") List<MutableComponent> tip,
            @Local(name= "behaviour") LinkBehaviour behaviour
            ) {
        MutableComponent extraLine = HudInfo.getTooltip(true);

        if (extraLine != null) {
            tip.add(extraLine);
            HudInfo.setLookingAtLink(behaviour);
        }
    }

}
