package com.wachi.filterstamp.compat.emi;

import com.wachi.filterstamp.client.gui.inventory.FilterStampDrawerWidget;
import com.wachi.filterstamp.client.gui.inventory.FilterStampDragState;
import com.wachi.filterstamp.client.gui.inventory.FilterStampInventoryOverlay;
import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

@EmiEntrypoint
public final class FilterStampEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        registry.addGenericExclusionArea((screen, consumer) -> {
            if (screen instanceof AbstractContainerScreen<?> containerScreen) {
                FilterStampInventoryOverlay.getWidget(containerScreen).ifPresent(widget -> {
                    var area = widget.getExtraArea();
                    if (area.getWidth() > 0 && area.getHeight() > 0) {
                        consumer.accept(new Bounds(
                                area.getX(), area.getY(), area.getWidth(), area.getHeight()
                        ));
                    }
                });
            }
        });
        registry.addGenericDragDropHandler(createDragDropHandler());
    }

    private static EmiDragDropHandler<Screen> createDragDropHandler() {
        return new EmiDragDropHandler.BoundsBased<Screen>(FilterStampEmiPlugin::getDropTargets) {
            @Override
            public boolean dropStack(Screen screen, EmiIngredient stack, int x, int y) {
                try {
                    return super.dropStack(screen, stack, x, y);
                } finally {
                    FilterStampDragState.setJeiDragging(false);
                }
            }

            @Override
            public void render(Screen screen, EmiIngredient dragged, GuiGraphics graphics,
                               int mouseX, int mouseY, float partialTick) {
                FilterStampDragState.setJeiDragging(true);
                super.render(screen, dragged, graphics, mouseX, mouseY, partialTick);
            }
        };
    }

    private static Map<Bounds, Consumer<EmiIngredient>> getDropTargets(Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?> containerScreen)
                || !FilterStampInventoryOverlay.isSupported(containerScreen)) {
            return Map.of();
        }

        return FilterStampInventoryOverlay.getWidget(containerScreen)
                .map(widget -> createDropTargets(widget))
                .orElseGet(Map::of);
    }

    private static Map<Bounds, Consumer<EmiIngredient>> createDropTargets(FilterStampDrawerWidget widget) {
        Map<Bounds, Consumer<EmiIngredient>> targets = new LinkedHashMap<>();
        for (FilterStampDrawerWidget.ItemTarget target : widget.getVisibleItemTargets()) {
            var area = target.area();
            Bounds bounds = new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight());
            targets.put(bounds, ingredient -> {
                ItemStack stack = getItemStack(ingredient);
                if (!stack.isEmpty()) {
                    widget.setItemAt(
                            area.getX() + area.getWidth() / 2.0,
                            area.getY() + area.getHeight() / 2.0,
                            stack
                    );
                }
            });
        }
        return targets;
    }

    private static ItemStack getItemStack(EmiIngredient ingredient) {
        return ingredient.getEmiStacks().stream()
                .map(EmiStack::getItemStack)
                .filter(stack -> !stack.isEmpty())
                .findFirst()
                .map(stack -> stack.copyWithCount(1))
                .orElse(ItemStack.EMPTY);
    }
}
