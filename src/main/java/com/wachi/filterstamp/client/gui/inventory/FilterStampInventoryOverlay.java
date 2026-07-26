package com.wachi.filterstamp.client.gui.inventory;

import com.wachi.filterstamp.FilterStamp;
import com.simibubi.create.content.logistics.filter.AttributeFilterScreen;
import com.simibubi.create.content.logistics.filter.FilterScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = FilterStamp.MODID, value = Dist.CLIENT)
public final class FilterStampInventoryOverlay {

    private static final Map<AbstractContainerScreen<?>, FilterStampDrawerWidget> WIDGETS = new WeakHashMap<>();
    private static final Map<CreativeModeInventoryScreen, Integer> CREATIVE_CAPTURED_BUTTONS = new WeakHashMap<>();

    private FilterStampInventoryOverlay() {}

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> containerScreen && isSupported(containerScreen)) {
            FilterStampDragState.setJeiDragging(false);
            AbstractWidget recipeButton = findRecipeButton(event, containerScreen);
            List<AbstractWidget> creativeWidgets = containerScreen instanceof CreativeModeInventoryScreen
                    ? event.getListenersList().stream()
                            .filter(AbstractWidget.class::isInstance)
                            .map(AbstractWidget.class::cast)
                            .toList()
                    : List.of();
            FilterStampDrawerWidget widget = new FilterStampDrawerWidget(
                    containerScreen, recipeButton, creativeWidgets
            );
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
            if (containerScreen instanceof CreativeModeInventoryScreen creativeScreen) {
                CREATIVE_CAPTURED_BUTTONS.remove(creativeScreen);
            }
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

        boolean capturedByDrawer = containerScreen instanceof CreativeModeInventoryScreen creativeScreen
                && releaseCapturedButton(creativeScreen, event.getButton());
        getWidget(containerScreen).ifPresent(widget -> {
            boolean copiedCarriedItem = event.getButton() == 0
                    && !containerScreen.getMenu().getCarried().isEmpty()
                    && widget.setItemAt(
                            event.getMouseX(), event.getMouseY(), containerScreen.getMenu().getCarried()
                    );
            widget.onAnyMouseReleased(event.getButton());
            if (copiedCarriedItem || capturedByDrawer) {
                event.setCanceled(true);
            }
        });
        FilterStampDragState.setJeiDragging(false);
    }

    /*
     * CreativeModeInventoryScreen handles tabs, scrolling and its search field
     * before delegating to child widgets (and sometimes never delegates). Give
     * the drawer first refusal so it behaves exactly like it does in survival.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCreativeMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof CreativeModeInventoryScreen creativeScreen)) return;
        getWidget(creativeScreen).ifPresent(widget -> {
            if (widget.mouseClicked(event.getMouseX(), event.getMouseY(), event.getButton())) {
                int mask = CREATIVE_CAPTURED_BUTTONS.getOrDefault(creativeScreen, 0);
                CREATIVE_CAPTURED_BUTTONS.put(creativeScreen, mask | (1 << event.getButton()));
                event.setCanceled(true);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCreativeMouseScrolled(ScreenEvent.MouseScrolled.Pre event) {
        if (!(event.getScreen() instanceof CreativeModeInventoryScreen creativeScreen)) return;
        getWidget(creativeScreen).ifPresent(widget -> {
            if (widget.mouseScrolled(event.getMouseX(), event.getMouseY(),
                    event.getScrollDeltaX(), event.getScrollDeltaY())) {
                event.setCanceled(true);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCreativeKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof CreativeModeInventoryScreen creativeScreen)) return;
        if (event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE) return;
        getWidget(creativeScreen).ifPresent(widget -> {
            if (widget.keyPressed(event.getKeyCode(), event.getScanCode(), event.getModifiers())) {
                event.setCanceled(true);
            }
        });
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCreativeCharacterTyped(ScreenEvent.CharacterTyped.Pre event) {
        if (!(event.getScreen() instanceof CreativeModeInventoryScreen creativeScreen)) return;
        getWidget(creativeScreen).ifPresent(widget -> {
            if (widget.charTyped(event.getCodePoint(), event.getModifiers())) {
                event.setCanceled(true);
            }
        });
    }

    public static Optional<FilterStampDrawerWidget> getWidget(AbstractContainerScreen<?> screen) {
        return Optional.ofNullable(WIDGETS.get(screen));
    }

    private static boolean releaseCapturedButton(CreativeModeInventoryScreen screen, int button) {
        int buttonMask = 1 << button;
        int captured = CREATIVE_CAPTURED_BUTTONS.getOrDefault(screen, 0);
        if ((captured & buttonMask) == 0) return false;

        int remaining = captured & ~buttonMask;
        if (remaining == 0) CREATIVE_CAPTURED_BUTTONS.remove(screen);
        else CREATIVE_CAPTURED_BUTTONS.put(screen, remaining);
        return true;
    }

    public static void renderStampBackgroundBelowContainer(AbstractContainerScreen<?> screen,
                                                           GuiGraphics guiGraphics) {
        getWidget(screen).ifPresent(widget -> widget.renderStampBackgroundBelowContainer(guiGraphics));
    }

    public static boolean isSupported(AbstractContainerScreen<?> screen) {
        return screen instanceof InventoryScreen
                || screen instanceof CreativeModeInventoryScreen
                || screen instanceof FilterScreen
                || screen instanceof AttributeFilterScreen;
    }
}
