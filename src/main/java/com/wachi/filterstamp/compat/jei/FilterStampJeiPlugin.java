package com.wachi.filterstamp.compat.jei;

import com.wachi.filterstamp.FilterStamp;
import com.wachi.filterstamp.client.gui.inventory.FilterStampDragState;
import com.wachi.filterstamp.client.gui.inventory.FilterStampDrawerWidget;
import com.wachi.filterstamp.client.gui.inventory.FilterStampInventoryOverlay;
import com.simibubi.create.content.logistics.filter.AttributeFilterScreen;
import com.simibubi.create.content.logistics.filter.FilterScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;
import java.util.Optional;

@JeiPlugin
public final class FilterStampJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(FilterStamp.MODID, "jei");
    private final FilterStampJeiDragHandler dragHandler = new FilterStampJeiDragHandler();
    private boolean dragHandlerRegistered;

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        IIngredientManager ingredientManager = registration.getJeiHelpers().getIngredientManager();

        registration.addGuiContainerHandler(InventoryScreen.class, createGuiHandler(ingredientManager));
        registration.addGuiContainerHandler(CreativeModeInventoryScreen.class, createGuiHandler(ingredientManager));
        registration.addGuiContainerHandler(FilterScreen.class, createGuiHandler(ingredientManager));
        registration.addGuiContainerHandler(AttributeFilterScreen.class, createGuiHandler(ingredientManager));
    }

    private static <T extends AbstractContainerScreen<?>> IGuiContainerHandler<T> createGuiHandler(
            IIngredientManager ingredientManager
    ) {
        return new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(T screen) {
                return FilterStampInventoryOverlay.getWidget(screen)
                        .map(widget -> List.of(widget.getExtraArea()))
                        .orElseGet(List::of);
            }

            @Override
            public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(
                    T screen, double mouseX, double mouseY
            ) {
                return FilterStampInventoryOverlay.getWidget(screen)
                        .flatMap(widget -> widget.getItemTargetAt(mouseX, mouseY))
                        .flatMap(target -> ingredientManager
                                .createClickableIngredient(VanillaTypes.ITEM_STACK, target.stack(), target.area(), true)
                                .map(clickable -> (IClickableIngredient<?>) clickable));
            }
        };
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        dragHandler.setRuntime(jeiRuntime);
        if (!dragHandlerRegistered) {
            NeoForge.EVENT_BUS.register(dragHandler);
            dragHandlerRegistered = true;
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        dragHandler.setRuntime(null);
    }

    private static final class FilterStampJeiDragHandler {

        private static final double DRAG_DISTANCE_SQUARED = 9.0;

        private IJeiRuntime runtime;
        private AbstractContainerScreen<?> sourceScreen;
        private ItemStack draggedStack = ItemStack.EMPTY;
        private double startX;
        private double startY;
        private boolean dragging;

        public void setRuntime(IJeiRuntime runtime) {
            this.runtime = runtime;
            if (runtime == null) {
                reset();
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
            reset();
            if (runtime == null || event.getButton() != 0
                    || !(event.getScreen() instanceof AbstractContainerScreen<?> containerScreen)
                    || !FilterStampInventoryOverlay.isSupported(containerScreen)) {
                return;
            }

            if (!containerScreen.getMenu().getCarried().isEmpty()) {
                return;
            }

            boolean hasTargets = FilterStampInventoryOverlay.getWidget(containerScreen)
                    .map(widget -> !widget.getVisibleItemTargets().isEmpty())
                    .orElse(false);
            if (!hasTargets) {
                return;
            }

            ItemStack hoveredStack = runtime.getIngredientListOverlay()
                    .getIngredientUnderMouse(VanillaTypes.ITEM_STACK);
            if (hoveredStack == null || hoveredStack.isEmpty()) {
                return;
            }

            sourceScreen = containerScreen;
            draggedStack = hoveredStack.copyWithCount(1);
            startX = event.getMouseX();
            startY = event.getMouseY();
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onMouseDragged(ScreenEvent.MouseDragged.Pre event) {
            if (event.getMouseButton() != 0 || event.getScreen() != sourceScreen || draggedStack.isEmpty()) {
                return;
            }

            if (hasMoved(event.getMouseX(), event.getMouseY())) {
                dragging = true;
                FilterStampDragState.setJeiDragging(true);
                event.setCanceled(true);
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) {
            if (event.getButton() != 0 || event.getScreen() != sourceScreen || draggedStack.isEmpty()) {
                reset();
                return;
            }

            boolean completedDrag = dragging || hasMoved(event.getMouseX(), event.getMouseY());
            if (completedDrag) {
                FilterStampInventoryOverlay.getWidget(sourceScreen)
                        .ifPresent(widget -> widget.setItemAt(event.getMouseX(), event.getMouseY(), draggedStack));
                event.setCanceled(true);
            }
            reset();
        }

        @SubscribeEvent
        public void onRender(ScreenEvent.Render.Post event) {
            if (event.getScreen() != sourceScreen || draggedStack.isEmpty()) {
                return;
            }

            if (!dragging && !hasMoved(event.getMouseX(), event.getMouseY())) {
                return;
            }
            dragging = true;
            FilterStampDragState.setJeiDragging(true);

            var guiGraphics = event.getGuiGraphics();
            FilterStampInventoryOverlay.getWidget(sourceScreen).ifPresent(widget -> {
                for (FilterStampDrawerWidget.ItemTarget target : widget.getVisibleItemTargets()) {
                    boolean hovered = target.area().contains(event.getMouseX(), event.getMouseY());
                    int color = hovered ? 0x994CC919 : 0x5513C90A;
                    guiGraphics.fill(
                            target.area().getX(), target.area().getY(),
                            target.area().getX() + target.area().getWidth(),
                            target.area().getY() + target.area().getHeight(), color
                    );
                }
            });

            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0F, 0.0F, 500.0F);
            guiGraphics.renderItem(draggedStack, event.getMouseX() - 8, event.getMouseY() - 8);
            guiGraphics.pose().popPose();
        }

        @SubscribeEvent
        public void onScreenClosed(ScreenEvent.Closing event) {
            if (event.getScreen() == sourceScreen) {
                reset();
            }
        }

        private boolean hasMoved(double mouseX, double mouseY) {
            double deltaX = mouseX - startX;
            double deltaY = mouseY - startY;
            return deltaX * deltaX + deltaY * deltaY >= DRAG_DISTANCE_SQUARED;
        }

        private void reset() {
            FilterStampDragState.setJeiDragging(false);
            sourceScreen = null;
            draggedStack = ItemStack.EMPTY;
            dragging = false;
        }
    }
}
