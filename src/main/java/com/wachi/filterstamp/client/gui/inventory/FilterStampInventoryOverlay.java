package com.wachi.filterstamp.client.gui.inventory;

import com.wachi.filterstamp.FilterStamp;
import com.simibubi.create.content.logistics.filter.AttributeFilterScreen;
import com.simibubi.create.content.logistics.filter.FilterScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = FilterStamp.MODID, value = Dist.CLIENT)
public final class FilterStampInventoryOverlay {

    private static final Map<AbstractContainerScreen<?>, FilterStampDrawerWidget> WIDGETS = new WeakHashMap<>();

    private FilterStampInventoryOverlay() {}

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> containerScreen && isSupported(containerScreen)) {
            FilterStampDragState.setJeiDragging(false);
            AbstractWidget recipeButton = findRecipeButton(event, containerScreen);
            FilterStampDrawerWidget widget = new FilterStampDrawerWidget(containerScreen, recipeButton);
            WIDGETS.put(containerScreen, widget);

            // The Filter Stamp widget must see the recipe-book button first so it can
            // close its own panel before vanilla changes the inventory position.
            if (recipeButton != null) event.removeListener(recipeButton);
            event.addListener(widget);
            if (recipeButton != null) event.addListener(recipeButton);
        }
    }

    private static AbstractWidget findRecipeButton(ScreenEvent.Init.Post event,
                                                   AbstractContainerScreen<?> screen) {
        if (!(screen instanceof InventoryScreen)) return null;
        int expectedY = screen.height / 2 - 22;
        return event.getListenersList().stream()
                .filter(ImageButton.class::isInstance)
                .map(ImageButton.class::cast)
                .filter(button -> button.getWidth() == 20 && button.getHeight() == 18)
                .filter(button -> button.getY() == expectedY)
                .findFirst()
                .orElse(null);
    }

    @SubscribeEvent
    public static void onScreenClose(ScreenEvent.Closing event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> containerScreen) {
            WIDGETS.remove(containerScreen);
            FilterStampDragState.setJeiDragging(false);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onContainerForeground(ContainerScreenEvent.Render.Foreground event) {
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        if (!isSupported(screen)) return;

        getWidget(screen).ifPresent(widget -> {
            var pose = event.getGuiGraphics().pose();
            pose.pushPose();
            try {
                pose.translate(-screen.getGuiLeft(), -screen.getGuiTop(), 0.0F);
                if (screen instanceof FilterScreen || screen instanceof AttributeFilterScreen) {
                    widget.renderOverCreateContainer(
                            event.getGuiGraphics(), event.getMouseX(), event.getMouseY(), 0.0F
                    );
                } else {
                    widget.renderTooltipOverContainer(
                            event.getGuiGraphics(), event.getMouseX(), event.getMouseY()
                    );
                }
            } finally {
                pose.popPose();
            }
        });
    }

    @SubscribeEvent
    public static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> containerScreen)) {
            return;
        }

        getWidget(containerScreen).ifPresent(widget -> {
            boolean copiedCarriedItem = event.getButton() == 0
                    && !containerScreen.getMenu().getCarried().isEmpty()
                    && widget.setItemAt(
                            event.getMouseX(), event.getMouseY(), containerScreen.getMenu().getCarried()
                    );
            widget.onAnyMouseReleased(event.getButton());
            if (copiedCarriedItem) {
                event.setCanceled(true);
            }
        });
        FilterStampDragState.setJeiDragging(false);
    }

    public static Optional<FilterStampDrawerWidget> getWidget(AbstractContainerScreen<?> screen) {
        return Optional.ofNullable(WIDGETS.get(screen));
    }

    public static void renderStampBackgroundBelowContainer(AbstractContainerScreen<?> screen,
                                                           GuiGraphics guiGraphics) {
        getWidget(screen).ifPresent(widget -> widget.renderStampBackgroundBelowContainer(guiGraphics));
    }

    public static boolean isSupported(AbstractContainerScreen<?> screen) {
        return screen instanceof InventoryScreen
                || screen instanceof FilterScreen
                || screen instanceof AttributeFilterScreen;
    }
}
