package com.wachi.filterstamp.mixins.create;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import com.wachi.filterstamp.client.hud.HudInfo;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(FilteringRenderer.class)
public class FilteringRendererMixin {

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
            @Local(name= "behaviour") FilteringBehaviour behaviour
    ) {
        MutableComponent extraLine = HudInfo.getTooltip(false);

        if (extraLine != null) {
            tip.add(extraLine);
            HudInfo.setLookingAtFilter(behaviour);
        }
    }
}
