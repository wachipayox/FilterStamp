package com.wachi.filterstamp.mixins.client;

import com.wachi.filterstamp.client.gui.inventory.FilterStampInventoryOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenBackgroundMixin {

    @Inject(
            method = "renderBackground",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V"
            )
    )
    private void filterStamp$renderStampBackgroundBelowContainer(GuiGraphics guiGraphics, int mouseX, int mouseY,
                                                                  float partialTick, CallbackInfo ci) {
        FilterStampInventoryOverlay.renderStampBackgroundBelowContainer(
                (AbstractContainerScreen<?>)(Object)this, guiGraphics
        );
    }
}
