package com.wachi.filterstamp.client.gui.inventory;

import com.simibubi.create.content.logistics.filter.AbstractFilterScreen;
import com.simibubi.create.content.logistics.filter.AttributeFilterScreen;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.menu.GhostItemSubmitPacket;
import com.wachi.filterstamp.client.ClientEvents;
import com.wachi.filterstamp.fstamp.FStampHolder;
import com.wachi.filterstamp.mixins.client.AbstractContainerScreenAccessor;
import com.wachi.filterstamp.network.payload.c2s.AddFilterPayload;
import com.wachi.filterstamp.network.payload.c2s.AddSlotToFilterPayload;
import com.wachi.filterstamp.network.payload.c2s.MoveFilterPayload;
import com.wachi.filterstamp.network.payload.c2s.RemoveFilterPayload;
import com.wachi.filterstamp.network.payload.c2s.RemoveSlotFromFilterPayload;
import com.wachi.filterstamp.network.payload.c2s.SetItemFromFilterSlotPayload;
import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import com.wachi.filterstamp.playerdata.PlayerFilterStampHandler;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static com.wachi.filterstamp.client.gui.inventory.FilterStampGuiRender.*;

public class FilterStampDrawerWidget extends AbstractWidget {

    private static final float DRAWER_Z = 300.0F;

    private static final int CONTROLS_WIDTH = 7;
    private static final int CONTROLS_HEIGHT = 15;
    private static final int CONTROL_ICON_SIZE = 3;
    private static final int CONTROL_ICON_STEP = 4;
    private static final int PANEL_GAP = 4;
    private static final int COMPACT_STAMP_HEIGHT = 15;
    private static final int COMPACT_ROW_STEP = 16;
    private static final int COMPACT_SLOT_SIZE = 15;
    private static final int COMPACT_ADD_SLOT_WIDTH = 8;
    private static final int COMPACT_ADD_STAMP_WIDTH = 11;
    private static final int COMPACT_ONE_SLOT_WIDTH = 26;
    private static final int COMPACT_TWO_SLOTS_WIDTH = 33;
    private static final int COMPACT_HIDDEN_OVERLAP = 3;
    private static final int COMPACT_CONTROLS_WIDTH = CONTROLS_WIDTH;
    private static final ResourceLocation ADD_STAMP_SPRITE = sprite("add_stamp");
    private static final ResourceLocation ONE_SLOT_SPRITE = sprite("stamp_one_slot");
    private static final ResourceLocation TWO_SLOTS_SPRITE = sprite("stamp_two_slots");
    private static final ResourceLocation VIEW_SELECTOR_SPRITE = sprite("view_selector");
    private static final ResourceLocation VIEW_CURRENT_SPRITE = sprite("view_current");
    private static final ResourceLocation VIEW_HIDDEN_SPRITE = sprite("view_hidden");
    private static final ResourceLocation VIEW_HOVERED_SPRITE = sprite("view_hovered");
    private static final ResourceLocation SELECTED_MARKER_SPRITE = sprite("selected_marker");
    private static final ResourceLocation CONTROLS_SPRITE = sprite("stamp_controls");
    private static final ResourceLocation ARROW_DOWN_SPRITE = sprite("stamp_arrow_down");
    private static final ResourceLocation ARROW_DOWN_HOVERED_SPRITE = sprite("stamp_arrow_down_hovered");
    private static final ResourceLocation DELETE_SPRITE = sprite("stamp_delete");
    private static final ResourceLocation DELETE_HOVERED_SPRITE = sprite("stamp_delete_hovered");
    private static final ResourceLocation CONFIRM_SPRITE = sprite("stamp_confirm");
    private static final ResourceLocation CONFIRM_HOVERED_SPRITE = sprite("stamp_confirm_hovered");
    private static final ResourceLocation SLOT_DELETE_SPRITE = sprite("slot_delete");

    private static final long DELETE_CONFIRM_MS = 1_000L;
    private static final long SLOT_DELETE_HOLD_MS = 500L;
    private static final long SLOT_DELETE_PREVIEW_MS = 180L;
    private static final double DRAG_DISTANCE_SQUARED = 9.0;

    private static ViewMode rememberedInventoryMode = ViewMode.HIDDEN;

    private final AbstractContainerScreen<?> screen;
    private final @Nullable InventoryScreen inventoryScreen;
    private final @Nullable CreativeModeInventoryScreen creativeScreen;
    private final @Nullable AbstractWidget recipeButton;
    private final List<AbstractWidget> creativeWidgets;
    private final FilterStampHotbarSelector selector;

    private ViewMode mode;
    private Rect2i modeTarget;
    private Rect2i panel;
    private Rect2i extraArea;
    private List<FStampHolder> filters = List.of();
    private StampTargets stampTargets = StampTargets.EMPTY;

    private int pendingFilterDelete = -1;
    private long pendingFilterDeleteUntil;

    private int heldFilterIndex = -1;
    private int heldSlotIndex = -1;
    private int heldMouseButton = -1;
    private long slotDeleteStarted;
    private long slotDeletePreviewUntil;
    private boolean slotDeleteHolding;

    private ItemStack draggedSavedStack = ItemStack.EMPTY;
    private double savedDragStartX;
    private double savedDragStartY;
    private boolean savedItemDragging;
    private boolean ownsInventoryPosition;
    private boolean hiddenForRecipeBook;
    private boolean recipeBookWasVisible;
    private ViewMode recipeBookReturnMode = ViewMode.HIDDEN;

    public FilterStampDrawerWidget(AbstractContainerScreen<?> screen, @Nullable AbstractWidget recipeButton,
                                   List<AbstractWidget> creativeWidgets) {
        super(0, 0, screen.width, screen.height, Component.translatable("gui.filter_stamp.drawer"));
        this.screen = screen;
        this.inventoryScreen = screen instanceof InventoryScreen inventory ? inventory : null;
        this.creativeScreen = screen instanceof CreativeModeInventoryScreen creative ? creative : null;
        this.recipeButton = recipeButton;
        this.creativeWidgets = List.copyOf(creativeWidgets);
        this.mode = isPlayerInventoryScreen() ? rememberedInventoryMode : ViewMode.CURRENT;
        this.selector = new FilterStampHotbarSelector(this::getHandler, this::playClickSound);
        if (inventoryScreen != null && inventoryScreen.getRecipeBookComponent().isVisible()) {
            recipeBookWasVisible = true;
            if (mode != ViewMode.HIDDEN) {
                recipeBookReturnMode = mode;
                hiddenForRecipeBook = true;
                mode = ViewMode.HIDDEN;
            }
        }
        refreshState();
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (screen instanceof AbstractFilterScreen<?>) return;
        renderInterface(guiGraphics, mouseX, mouseY, partialTick);
    }

    public void renderOverCreateContainer(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (screen instanceof AbstractFilterScreen<?>) renderInterface(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderInterface(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        refreshState();
        expireConfirmations();
        updateSlotDeleteHold(mouseX, mouseY);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0F, 0.0F, DRAWER_Z);
        try {
            if (modeTarget != null) renderModeSwitch(guiGraphics, mouseX, mouseY);
            if (mode == ViewMode.HIDDEN || panel == null) return;

            if (mode == ViewMode.SELECTOR) {
                selector.render(guiGraphics, mouseX, mouseY, partialTick);
            } else {
                renderCurrentHotbar(guiGraphics, mouseX, mouseY);
            }

            renderSavedItemDrag(guiGraphics, mouseX, mouseY);
            if (!isPlayerInventoryScreen() && draggedSavedStack.isEmpty()) {
                renderHoveredTooltip(guiGraphics, mouseX, mouseY);
            }
        } finally {
            guiGraphics.pose().popPose();
        }
    }

    public void renderTooltipOverContainer(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!isPlayerInventoryScreen() || !draggedSavedStack.isEmpty()) return;
        refreshState();
        if (mode == ViewMode.HIDDEN) return;

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0F, 0.0F, DRAWER_Z + 200.0F);
        try {
            renderHoveredTooltip(guiGraphics, mouseX, mouseY);
        } finally {
            guiGraphics.pose().popPose();
        }
    }

    public void renderStampBackgroundBelowContainer(GuiGraphics guiGraphics) {
        refreshState();
        if (mode != ViewMode.CURRENT) return;
        for (FilterControlsTarget target : stampTargets.controls()) {
            FStampHolder stamp = filters.get(target.filterIndex());
            ResourceLocation sprite = stamp.getItems().size() >= 2 ? TWO_SLOTS_SPRITE : ONE_SLOT_SPRITE;
            Rect2i area = target.row();
            guiGraphics.blitSprite(sprite, area.getX(), area.getY(), area.getWidth(), area.getHeight());
        }
        Rect2i addFilter = stampTargets.addFilter();
        if (addFilter != null) {
            guiGraphics.blitSprite(ADD_STAMP_SPRITE, addFilter.getX(), addFilter.getY(),
                    addFilter.getWidth(), addFilter.getHeight());
        }
    }

    private void renderModeSwitch(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        ResourceLocation sprite = switch (mode) {
            case SELECTOR -> VIEW_SELECTOR_SPRITE;
            case CURRENT -> VIEW_CURRENT_SPRITE;
            case HIDDEN -> VIEW_HIDDEN_SPRITE;
        };
        if (FilterStampPanelLayout.contains(modeTarget, mouseX, mouseY)) {
            sprite = VIEW_HOVERED_SPRITE;
        }
        guiGraphics.blitSprite(sprite, modeTarget.getX(), modeTarget.getY(), 14, 14);
    }

    private void renderCurrentHotbar(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int selected = getHandler().map(PlayerFilterStampHandler::getSelectedStamp).orElse(-1);
        for (FilterControlsTarget target : stampTargets.controls()) {
            Rect2i area = target.row();
            if (target.filterIndex() == selected) {
                guiGraphics.blitSprite(SELECTED_MARKER_SPRITE, area.getX() - 1, area.getY() + 1, 1, 13);
            }
            boolean showControls = FilterStampPanelLayout.contains(area, mouseX, mouseY)
                    || FilterStampPanelLayout.contains(target.background(), mouseX, mouseY)
                    || isFilterDeletePending(target.filterIndex());
            if (showControls) renderFilterControls(guiGraphics, target, mouseX, mouseY);
        }
        for (ItemTarget target : stampTargets.items()) {
            if (target.stack().isEmpty()) renderSlotDeleteAffordance(guiGraphics, target, mouseX, mouseY);
            else renderSmallItem(guiGraphics, target.stack(), target.area());
        }
    }

    private void renderFilterControls(GuiGraphics guiGraphics, FilterControlsTarget target, int mouseX, int mouseY) {
        Rect2i background = target.background();
        guiGraphics.blitSprite(CONTROLS_SPRITE, background.getX(), background.getY(),
                background.getWidth(), background.getHeight());
        renderControlIcon(guiGraphics, ARROW_DOWN_SPRITE, ARROW_DOWN_HOVERED_SPRITE,
                target.up(), mouseX, mouseY, true);
        if (isFilterDeletePending(target.filterIndex())) {
            renderControlIcon(guiGraphics, CONFIRM_SPRITE, CONFIRM_HOVERED_SPRITE,
                    target.delete(), mouseX, mouseY, false);
        } else {
            renderControlIcon(guiGraphics, DELETE_SPRITE, DELETE_HOVERED_SPRITE,
                    target.delete(), mouseX, mouseY, false);
        }
        renderControlIcon(guiGraphics, ARROW_DOWN_SPRITE, ARROW_DOWN_HOVERED_SPRITE,
                target.down(), mouseX, mouseY, false);
    }

    private void renderSlotDeleteAffordance(GuiGraphics guiGraphics, ItemTarget target, int mouseX, int mouseY) {
        if (!canDeleteSlot(target)) return;
        boolean hovered = FilterStampPanelLayout.contains(target.area(), mouseX, mouseY);
        boolean tracked = matchesHeldSlot(target) && (slotDeleteHolding || Util.getMillis() < slotDeletePreviewUntil);
        if (!hovered && !tracked) return;

        float progress = getSlotDeleteProgress(target);
        if (progress > 0) {
            int innerHeight = target.area().getHeight() - 5;
            int filledHeight = Math.max(1, Mth.ceil(innerHeight * progress));
            int fillBottom = target.area().getY() + target.area().getHeight() - 2;
            guiGraphics.fill(target.area().getX() + 3,
                    fillBottom - filledHeight,
                    target.area().getX() + target.area().getWidth() - 2,
                    fillBottom, 0xAA555555);
        }
        guiGraphics.blitSprite(SLOT_DELETE_SPRITE, target.area().getX() + 1, target.area().getY(),
                target.area().getWidth(), target.area().getHeight());
    }

    private void renderSavedItemDrag(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (draggedSavedStack.isEmpty() || !hasSavedDragMoved(mouseX, mouseY)) return;
        savedItemDragging = true;
        for (CreateSlotTarget target : getCreateSlotTargets()) {
            boolean hovered = FilterStampPanelLayout.contains(target.area(), mouseX, mouseY);
            guiGraphics.fill(target.area().getX(), target.area().getY(),
                    target.area().getX() + target.area().getWidth(), target.area().getY() + target.area().getHeight(),
                    hovered ? 0x994CC919 : 0x5513C90A);
        }
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0F, 0.0F, 500.0F);
        guiGraphics.renderItem(draggedSavedStack, mouseX - 8, mouseY - 8);
        guiGraphics.pose().popPose();
    }

    private void renderHoveredTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        var font = Minecraft.getInstance().font;
        if (modeTarget != null && FilterStampPanelLayout.contains(modeTarget, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, Component.translatable("gui.filter_stamp.mode." + mode.name().toLowerCase(Locale.ROOT)), mouseX, mouseY);
            return;
        }
        if (mode == ViewMode.SELECTOR) {
            selector.renderTooltip(guiGraphics, mouseX, mouseY);
            return;
        }
        for (ItemTarget target : stampTargets.items()) {
            if (!target.stack().isEmpty() && FilterStampPanelLayout.contains(target.area(), mouseX, mouseY)) {
                guiGraphics.renderTooltip(font, target.stack(), mouseX, mouseY);
                return;
            }
        }
        for (AddSlotTarget target : stampTargets.addSlots()) {
            if (FilterStampPanelLayout.contains(target.area(), mouseX, mouseY)) {
                guiGraphics.renderTooltip(font, Component.translatable("gui.filter_stamp.add_slot", target.filterIndex() + 1), mouseX, mouseY);
                return;
            }
        }
        for (FilterControlsTarget target : stampTargets.controls()) {
            if (FilterStampPanelLayout.contains(target.up(), mouseX, mouseY)) {
                guiGraphics.renderTooltip(font, Component.translatable("gui.filter_stamp.move_up"), mouseX, mouseY);
                return;
            }
            if (FilterStampPanelLayout.contains(target.delete(), mouseX, mouseY)) {
                guiGraphics.renderTooltip(font, Component.translatable(isFilterDeletePending(target.filterIndex())
                        ? "gui.filter_stamp.confirm_delete" : "gui.filter_stamp.delete_filter"), mouseX, mouseY);
                return;
            }
            if (FilterStampPanelLayout.contains(target.down(), mouseX, mouseY)) {
                guiGraphics.renderTooltip(font, Component.translatable("gui.filter_stamp.move_down"), mouseX, mouseY);
                return;
            }
        }
        if (FilterStampPanelLayout.contains(stampTargets.addFilter(), mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, Component.translatable("gui.filter_stamp.add_filter"), mouseX, mouseY);
            return;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!active || !visible) return false;
        refreshState();

        if (handleRecipeBookClick(mouseX, mouseY, button)) return true;
        if (modeTarget != null && button == 0 && FilterStampPanelLayout.contains(modeTarget, mouseX, mouseY)) {
            cycleMode();
            playClickSound();
            return true;
        }
        if (mode == ViewMode.HIDDEN || panel == null) return false;
        if (mode == ViewMode.SELECTOR) return selector.mouseClicked(mouseX, mouseY, button);

        if (button == 0 && handleFilterControlClick(mouseX, mouseY)) return true;
        Optional<ItemTarget> clicked = getItemTargetAt(mouseX, mouseY);
        if (clicked.isPresent()) {
            ItemTarget target = clicked.get();
            ItemStack carried = screen.getMenu().getCarried();
            if (button == 1 && !target.stack().isEmpty()) {
                setItem(target, ItemStack.EMPTY);
                playClickSound();
                return true;
            }
            if (target.stack().isEmpty() && carried.isEmpty() && canDeleteSlot(target)) {
                beginSlotDeleteHold(target, button);
                return true;
            }
            if (button == 0 && !carried.isEmpty()) {
                setItem(target, carried);
                playClickSound();
                return true;
            }
            if (button == 0 && !target.stack().isEmpty() && screen instanceof AbstractFilterScreen<?>) {
                beginSavedItemDrag(target.stack(), mouseX, mouseY);
                return true;
            }
            return true;
        }

        if (button == 0 && FilterStampPanelLayout.contains(stampTargets.addFilter(), mouseX, mouseY)) {
            PacketDistributor.sendToServer(AddFilterPayload.INSTANCE);
            playClickSound();
            return true;
        }
        if (button == 0) {
            for (AddSlotTarget target : stampTargets.addSlots()) {
                if (FilterStampPanelLayout.contains(target.area(), mouseX, mouseY)) {
                    PacketDistributor.sendToServer(new AddSlotToFilterPayload(target.filterIndex()));
                    playClickSound();
                    return true;
                }
            }
        }
        return isOverCurrentHotbar(mouseX, mouseY);
    }

    private boolean handleRecipeBookClick(double mouseX, double mouseY, int button) {
        if (inventoryScreen == null || recipeButton == null || mode == ViewMode.HIDDEN || button != 0) return false;
        Rect2i area = new Rect2i(recipeButton.getX(), recipeButton.getY(), recipeButton.getWidth(), recipeButton.getHeight());
        if (!FilterStampPanelLayout.contains(area, mouseX, mouseY)) return false;

        recipeBookReturnMode = mode;
        hiddenForRecipeBook = true;
        mode = ViewMode.HIDDEN;
        resetTransientInteractions();
        inventoryScreen.getRecipeBookComponent().toggleVisibility();
        recipeBookWasVisible = true;
        restoreVanillaInventoryPosition();
        playClickSound();
        return true;
    }

    private boolean handleFilterControlClick(double mouseX, double mouseY) {
        for (FilterControlsTarget target : stampTargets.controls()) {
            if (FilterStampPanelLayout.contains(target.up(), mouseX, mouseY)) {
                moveFilter(target.filterIndex(), -1);
                return true;
            }
            if (FilterStampPanelLayout.contains(target.down(), mouseX, mouseY)) {
                moveFilter(target.filterIndex(), 1);
                return true;
            }
            if (FilterStampPanelLayout.contains(target.delete(), mouseX, mouseY)) {
                long now = Util.getMillis();
                if (pendingFilterDelete == target.filterIndex() && now <= pendingFilterDeleteUntil) {
                    PacketDistributor.sendToServer(new RemoveFilterPayload(target.filterIndex()));
                    pendingFilterDelete = -1;
                } else {
                    pendingFilterDelete = target.filterIndex();
                    pendingFilterDeleteUntil = now + DELETE_CONFIRM_MS;
                }
                playClickSound();
                return true;
            }
        }
        return false;
    }

    private boolean isOverCurrentHotbar(double mouseX, double mouseY) {
        if (FilterStampPanelLayout.contains(stampTargets.addFilter(), mouseX, mouseY)) return true;
        for (ItemTarget target : stampTargets.items()) {
            if (FilterStampPanelLayout.contains(target.area(), mouseX, mouseY)) return true;
        }
        for (AddSlotTarget target : stampTargets.addSlots()) {
            if (FilterStampPanelLayout.contains(target.area(), mouseX, mouseY)) return true;
        }
        for (FilterControlsTarget target : stampTargets.controls()) {
            if (FilterStampPanelLayout.contains(target.row(), mouseX, mouseY)
                    || FilterStampPanelLayout.contains(target.background(), mouseX, mouseY)) return true;
        }
        return false;
    }

    private void moveFilter(int filterIndex, int direction) {
        PacketDistributor.sendToServer(new MoveFilterPayload(filterIndex, direction));
        pendingFilterDelete = -1;
        playClickSound();
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && !draggedSavedStack.isEmpty() && hasSavedDragMoved(mouseX, mouseY)) {
            savedItemDragging = true;
            return true;
        }
        return slotDeleteHolding && button == heldMouseButton;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && !draggedSavedStack.isEmpty()) {
            if (savedItemDragging || hasSavedDragMoved(mouseX, mouseY)) acceptSavedItemOnCreate(mouseX, mouseY);
            resetSavedItemDrag();
            return true;
        }
        onAnyMouseReleased(button);
        return mode == ViewMode.SELECTOR
                ? FilterStampPanelLayout.contains(panel, mouseX, mouseY)
                : isOverCurrentHotbar(mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        refreshState();
        return mode == ViewMode.SELECTOR && selector.mouseScrolled(mouseX, mouseY, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!active || !visible || mode == ViewMode.HIDDEN) return false;
        if (mode == ViewMode.SELECTOR) {
            if (selector.keyPressed(keyCode, scanCode, modifiers)) return true;
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                setMode(ViewMode.HIDDEN);
                return true;
            }
            return false;
        }
        if (keyCode == GLFW.GLFW_KEY_UP) {
            ClientEvents.moveSelectedStamp(true);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN) {
            ClientEvents.moveSelectedStamp(false);
            return true;
        }
        if (isPlayerInventoryScreen() && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            setMode(ViewMode.HIDDEN);
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return mode == ViewMode.SELECTOR && selector.charTyped(codePoint, modifiers);
    }

    public void onAnyMouseReleased(int button) {
        if (slotDeleteHolding && button == heldMouseButton) {
            slotDeleteHolding = false;
            slotDeletePreviewUntil = Util.getMillis() + SLOT_DELETE_PREVIEW_MS;
            heldMouseButton = -1;
        }
    }

    public Rect2i getExtraArea() {
        refreshState();
        return extraArea;
    }

    public List<ItemTarget> getVisibleItemTargets() {
        refreshState();
        return stampTargets.items();
    }

    public Optional<ItemTarget> getItemTargetAt(double mouseX, double mouseY) {
        return getVisibleItemTargets().stream()
                .filter(target -> FilterStampPanelLayout.contains(target.area(), mouseX, mouseY))
                .findFirst();
    }

    public boolean setItemAt(double mouseX, double mouseY, ItemStack stack) {
        if (stack.isEmpty()) return false;
        Optional<ItemTarget> target = getItemTargetAt(mouseX, mouseY);
        if (target.isEmpty()) return false;
        setItem(target.get(), stack);
        return true;
    }

    private void setItem(ItemTarget target, ItemStack stack) {
        PacketDistributor.sendToServer(new SetItemFromFilterSlotPayload(
                target.filterIndex(), target.slotIndex(), stack.copyWithCount(1)));
    }

    private void beginSlotDeleteHold(ItemTarget target, int button) {
        heldFilterIndex = target.filterIndex();
        heldSlotIndex = target.slotIndex();
        heldMouseButton = button;
        slotDeleteStarted = Util.getMillis();
        slotDeletePreviewUntil = 0;
        slotDeleteHolding = true;
    }

    private void updateSlotDeleteHold(int mouseX, int mouseY) {
        if (!slotDeleteHolding) return;
        Optional<ItemTarget> target = getItemTargetAt(mouseX, mouseY);
        if (target.isEmpty() || !matchesHeldSlot(target.get()) || !canDeleteSlot(target.get())) {
            slotDeleteHolding = false;
            slotDeletePreviewUntil = Util.getMillis() + SLOT_DELETE_PREVIEW_MS;
            return;
        }
        if (getSlotDeleteProgress(target.get()) >= 1.0F) {
            PacketDistributor.sendToServer(new RemoveSlotFromFilterPayload(heldFilterIndex, heldSlotIndex));
            clearSlotDeleteHold();
            playClickSound();
        }
    }

    private float getSlotDeleteProgress(ItemTarget target) {
        if (!matchesHeldSlot(target)) return 0;
        if (slotDeleteHolding) {
            float elapsed = (Util.getMillis() - slotDeleteStarted) / (float) SLOT_DELETE_HOLD_MS;
            return Mth.clamp(0.05F + elapsed * 0.95F, 0.05F, 1.0F);
        }
        return Util.getMillis() < slotDeletePreviewUntil ? 0.05F : 0;
    }

    private boolean canDeleteSlot(ItemTarget target) {
        if (!target.stack().isEmpty() || !screen.getMenu().getCarried().isEmpty()
                || FilterStampDragState.isJeiDragging() || !draggedSavedStack.isEmpty()) return false;
        return target.filterIndex() >= 0 && target.filterIndex() < filters.size();
    }

    private boolean matchesHeldSlot(ItemTarget target) {
        return heldFilterIndex == target.filterIndex() && heldSlotIndex == target.slotIndex();
    }

    private void clearSlotDeleteHold() {
        heldFilterIndex = -1;
        heldSlotIndex = -1;
        heldMouseButton = -1;
        slotDeleteHolding = false;
        slotDeletePreviewUntil = 0;
    }

    private void beginSavedItemDrag(ItemStack stack, double mouseX, double mouseY) {
        draggedSavedStack = stack.copyWithCount(1);
        savedDragStartX = mouseX;
        savedDragStartY = mouseY;
        savedItemDragging = false;
    }

    private boolean hasSavedDragMoved(double mouseX, double mouseY) {
        double x = mouseX - savedDragStartX;
        double y = mouseY - savedDragStartY;
        return x * x + y * y >= DRAG_DISTANCE_SQUARED;
    }

    private List<CreateSlotTarget> getCreateSlotTargets() {
        if (!(screen instanceof AbstractFilterScreen<?> createScreen)) return List.of();
        List<CreateSlotTarget> result = new ArrayList<>();
        boolean attributeFilter = screen instanceof AttributeFilterScreen;
        for (int menuSlot = 36; menuSlot < createScreen.getMenu().slots.size(); menuSlot++) {
            Slot slot = createScreen.getMenu().slots.get(menuSlot);
            if (slot.isActive()) {
                result.add(new CreateSlotTarget(
                        new Rect2i(screen.getGuiLeft() + slot.x, screen.getGuiTop() + slot.y, 16, 16), menuSlot - 36));
            }
            if (attributeFilter) break;
        }
        return result;
    }

    private void acceptSavedItemOnCreate(double mouseX, double mouseY) {
        if (!(screen instanceof AbstractFilterScreen<?> createScreen)) return;
        for (CreateSlotTarget target : getCreateSlotTargets()) {
            if (!FilterStampPanelLayout.contains(target.area(), mouseX, mouseY)) continue;
            ItemStack stack = draggedSavedStack.copyWithCount(1);
            createScreen.getMenu().ghostInventory.setStackInSlot(target.slotIndex(), stack);
            if (!(screen instanceof AttributeFilterScreen)) {
                CatnipServices.NETWORK.sendToServer(new GhostItemSubmitPacket(stack, target.slotIndex()));
            }
            return;
        }
    }

    private void resetSavedItemDrag() {
        draggedSavedStack = ItemStack.EMPTY;
        savedItemDragging = false;
    }

    private void refreshState() {
        syncRecipeBookState();
        PlayerFilterStampHandler handler = getHandler().orElse(null);
        if (isPlayerInventoryScreen() && mode == ViewMode.CURRENT && (handler == null || !handler.isHotbarValid())) {
            mode = ViewMode.HIDDEN;
            rememberedInventoryMode = ViewMode.HIDDEN;
            resetTransientInteractions();
        }
        filters = handler != null && handler.getCurrentHotbarStamps() != null
                ? List.copyOf(handler.getCurrentHotbarStamps()) : List.of();

        if (isPlayerInventoryScreen()) refreshInventoryLayout();
        else refreshCreateLayout(handler != null && handler.isHotbarValid());

        if (mode == ViewMode.CURRENT) refreshStampTargets();
        else {
            stampTargets = StampTargets.EMPTY;
        }
        if (mode == ViewMode.SELECTOR) selector.refresh(panel);
        else selector.reset();
        setRectangle(screen.width, screen.height, 0, 0);
    }

    private void syncRecipeBookState() {
        if (inventoryScreen == null) return;
        boolean visible = inventoryScreen.getRecipeBookComponent().isVisible();
        if (visible && !recipeBookWasVisible && mode != ViewMode.HIDDEN) {
            recipeBookReturnMode = mode;
            hiddenForRecipeBook = true;
            mode = ViewMode.HIDDEN;
            resetTransientInteractions();
        } else if (!visible && recipeBookWasVisible && hiddenForRecipeBook) {
            mode = canUseMode(recipeBookReturnMode) ? recipeBookReturnMode : ViewMode.HIDDEN;
            hiddenForRecipeBook = false;
        }
        recipeBookWasVisible = visible;
    }

    private void refreshInventoryLayout() {
        if (mode == ViewMode.HIDDEN) {
            if (ownsInventoryPosition) restoreVanillaInventoryPosition();
            panel = null;
            extraArea = new Rect2i(screen.getGuiLeft(), screen.getGuiTop(), 0, 0);
        } else if (mode == ViewMode.SELECTOR) {
            closeRecipeBook();
            int panelWidth = FilterStampHotbarSelector.WIDTH;
            int totalWidth = panelWidth + PANEL_GAP + screen.getXSize();
            boolean fitsBesideInventory = totalWidth + 4 <= screen.width;
            int desiredLeft = fitsBesideInventory
                    ? (screen.width - totalWidth) / 2 + panelWidth + PANEL_GAP
                    : (screen.width - screen.getXSize()) / 2;
            moveInventoryTo(desiredLeft);
            ownsInventoryPosition = true;

            int panelX = fitsBesideInventory ? screen.getGuiLeft() - PANEL_GAP - panelWidth : 2;
            int panelY = Mth.clamp(screen.getGuiTop(), 2,
                    Math.max(2, screen.height - FilterStampHotbarSelector.HEIGHT - 2));
            panel = new Rect2i(panelX, panelY, panelWidth, FilterStampHotbarSelector.HEIGHT);
            extraArea = panel;
        } else {
            closeRecipeBook();
            if (ownsInventoryPosition) restoreVanillaInventoryPosition();
            int rows = filters.size() + (filters.size() < PlayerFilterStampHandler.MAX_SLOTS_PER_HOTBAR ? 1 : 0);
            rows = Math.max(1, rows);
            int panelHeight = rows * COMPACT_ROW_STEP - 1;
            int contentWidth = COMPACT_TWO_SLOTS_WIDTH;
            int panelWidth = COMPACT_CONTROLS_WIDTH + contentWidth;
            int panelX = Math.max(2, screen.getGuiLeft() + COMPACT_HIDDEN_OVERLAP - panelWidth);
            int maxTopOffset = Math.max(2, screen.getYSize() - panelHeight - 2);
            int panelY = screen.getGuiTop() + Math.min(36, maxTopOffset);
            panel = new Rect2i(panelX, panelY, panelWidth, panelHeight);
            extraArea = panel;
        }
        modeTarget = getModeTarget();
    }

    private @Nullable Rect2i getModeTarget() {
        if (inventoryScreen != null) {
            return new Rect2i(screen.getGuiLeft() + 26, screen.getGuiTop() + 64, 14, 14);
        }
        if (creativeScreen != null && creativeScreen.isInventoryOpen()) {
            return new Rect2i(screen.getGuiLeft() + 73, screen.getGuiTop() + 35, 14, 14);
        }
        return null;
    }

    private void refreshCreateLayout(boolean validHotbar) {
        mode = validHotbar ? ViewMode.CURRENT : ViewMode.HIDDEN;
        modeTarget = null;
        if (!validHotbar) {
            panel = null;
            extraArea = new Rect2i(screen.getGuiLeft(), screen.getGuiTop(), 0, 0);
            return;
        }

        int visibleRows = Math.min(PlayerFilterStampHandler.MAX_SLOTS_PER_HOTBAR,
                filters.size() + (filters.size() < PlayerFilterStampHandler.MAX_SLOTS_PER_HOTBAR ? 1 : 0));
        visibleRows = Math.max(1, visibleRows);
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (int index = 0; index < visibleRows; index++) {
            Rect2i row = getStampArea(index, COMPACT_TWO_SLOTS_WIDTH);
            minX = Math.min(minX, row.getX() - COMPACT_CONTROLS_WIDTH);
            minY = Math.min(minY, row.getY());
            maxX = Math.max(maxX, row.getX() + row.getWidth());
            maxY = Math.max(maxY, row.getY() + row.getHeight());
        }
        panel = new Rect2i(minX, minY, maxX - minX, maxY - minY);
        extraArea = panel;
    }

    private int getCreateBackgroundWidth() {
        return screen instanceof AttributeFilterScreen
                ? AllGuiTextures.ATTRIBUTE_FILTER.getWidth()
                : AllGuiTextures.FILTER.getWidth();
    }

    private int getCreateBackgroundHeight() {
        return screen instanceof AttributeFilterScreen
                ? AllGuiTextures.ATTRIBUTE_FILTER.getHeight()
                : AllGuiTextures.FILTER.getHeight();
    }

    private void refreshStampTargets() {
        List<ItemTarget> newItems = new ArrayList<>();
        List<AddSlotTarget> newAddSlots = new ArrayList<>();
        List<FilterControlsTarget> newControls = new ArrayList<>();

        for (int filterIndex = 0; filterIndex < filters.size(); filterIndex++) {
            FStampHolder filter = filters.get(filterIndex);
            boolean twoSlots = filter.getItems().size() >= 2;
            int rowWidth = twoSlots ? COMPACT_TWO_SLOTS_WIDTH : COMPACT_ONE_SLOT_WIDTH;
            Rect2i row = getStampArea(filterIndex, rowWidth);
            int controlsX = row.getX() - COMPACT_CONTROLS_WIDTH;
            int controlsY = row.getY() + (COMPACT_STAMP_HEIGHT - CONTROLS_HEIGHT) / 2;
            Rect2i controlsBackground = new Rect2i(controlsX, controlsY, CONTROLS_WIDTH, CONTROLS_HEIGHT);
            int iconX = controlsX + 2;
            int iconY = controlsY + 2;
            newControls.add(new FilterControlsTarget(filterIndex,
                    controlsBackground,
                    new Rect2i(iconX, iconY, CONTROL_ICON_SIZE, CONTROL_ICON_SIZE),
                    new Rect2i(iconX, iconY + CONTROL_ICON_STEP, CONTROL_ICON_SIZE, CONTROL_ICON_SIZE),
                    new Rect2i(iconX, iconY + CONTROL_ICON_STEP * 2, CONTROL_ICON_SIZE, CONTROL_ICON_SIZE),
                    row)
            );

            List<ItemStack> items = filter.getItems();
            for (int slotIndex = 0; slotIndex < filter.maxSize(); slotIndex++) {
                int targetWidth = slotIndex == 1 && !twoSlots ? COMPACT_ADD_SLOT_WIDTH : COMPACT_SLOT_SIZE;
                Rect2i area = new Rect2i(row.getX() + slotIndex * COMPACT_SLOT_SIZE, row.getY(),
                        targetWidth, COMPACT_STAMP_HEIGHT);
                if (slotIndex < items.size()) {
                    newItems.add(new ItemTarget(area, filterIndex, slotIndex, items.get(slotIndex)));
                } else if (slotIndex == items.size()) {
                    newAddSlots.add(new AddSlotTarget(area, filterIndex, slotIndex));
                }
            }
        }

        Rect2i addFilter = null;
        if (filters.size() < PlayerFilterStampHandler.MAX_SLOTS_PER_HOTBAR) {
            int index = filters.size();
            addFilter = new Rect2i(getStampVisibleRight(index) + COMPACT_HIDDEN_OVERLAP - COMPACT_ADD_STAMP_WIDTH,
                    getStampY(index), COMPACT_ADD_STAMP_WIDTH, COMPACT_STAMP_HEIGHT);
        }
        stampTargets = new StampTargets(List.copyOf(newItems), List.copyOf(newAddSlots),
                List.copyOf(newControls), addFilter);
    }

    private Rect2i getStampArea(int index, int width) {
        return new Rect2i(getStampVisibleRight(index) + COMPACT_HIDDEN_OVERLAP - width,
                getStampY(index), width, COMPACT_STAMP_HEIGHT);
    }

    private int getStampVisibleRight(int index) {
        if (isPlayerInventoryScreen() || index < 2) return screen.getGuiLeft();
        int inventoryX = screen.getGuiLeft()
                + (getCreateBackgroundWidth() - AllGuiTextures.PLAYER_INVENTORY.getWidth()) / 2;
        return inventoryX + 11;
    }

    private int getStampY(int index) {
        if (isPlayerInventoryScreen()) return panel.getY() + index * COMPACT_ROW_STEP;
        int backgroundBottom = screen.getGuiTop() + getCreateBackgroundHeight();
        return index < 2
                ? backgroundBottom - 31 + index * COMPACT_ROW_STEP
                : backgroundBottom + 8 + (index - 2) * COMPACT_ROW_STEP;
    }

    private Optional<PlayerFilterStampHandler> getHandler() {
        var player = Minecraft.getInstance().player;
        return player == null ? Optional.empty() : Optional.of(player.getData(FilterStampDataAttachments.HANDLER));
    }

    private boolean isPlayerInventoryScreen() {
        return inventoryScreen != null || creativeScreen != null;
    }

    private void cycleMode() {
        boolean validHotbar = getHandler().map(PlayerFilterStampHandler::isHotbarValid).orElse(false);
        ViewMode next = switch (mode) {
            case HIDDEN -> validHotbar ? ViewMode.CURRENT : ViewMode.SELECTOR;
            case CURRENT -> ViewMode.SELECTOR;
            case SELECTOR -> ViewMode.HIDDEN;
        };
        setMode(next);
    }

    private void setMode(ViewMode newMode) {
        if (!canUseMode(newMode)) {
            newMode = ViewMode.HIDDEN;
        }
        closeRecipeBook();
        mode = newMode;
        if (isPlayerInventoryScreen()) rememberedInventoryMode = newMode;
        resetTransientInteractions();
        refreshState();
    }

    private boolean canUseMode(ViewMode candidate) {
        return candidate != ViewMode.CURRENT
                || getHandler().map(PlayerFilterStampHandler::isHotbarValid).orElse(false);
    }

    private void closeRecipeBook() {
        if (inventoryScreen != null && inventoryScreen.getRecipeBookComponent().isVisible()) {
            hiddenForRecipeBook = false;
            inventoryScreen.getRecipeBookComponent().toggleVisibility();
            recipeBookWasVisible = false;
            restoreVanillaInventoryPosition();
        }
    }

    private void restoreVanillaInventoryPosition() {
        int left;
        if (inventoryScreen != null) {
            left = inventoryScreen.getRecipeBookComponent().updateScreenPosition(screen.width, screen.getXSize());
        } else if (creativeScreen != null) {
            left = (screen.width - screen.getXSize()) / 2;
        } else {
            return;
        }
        moveInventoryTo(left);
        ownsInventoryPosition = false;
    }

    private void moveInventoryTo(int left) {
        int offset = left - screen.getGuiLeft();
        if (offset != 0) {
            ((AbstractContainerScreenAccessor) screen).filterStamp$setLeftPos(left);
            if (creativeScreen != null) {
                for (AbstractWidget widget : creativeWidgets) {
                    widget.setX(widget.getX() + offset);
                }
            }
        }
        if (inventoryScreen != null) {
            moveRecipeButton();
        }
    }

    private void moveRecipeButton() {
        if (recipeButton != null) recipeButton.setPosition(screen.getGuiLeft() + 104, screen.height / 2 - 22);
    }

    private boolean isFilterDeletePending(int filterIndex) {
        return pendingFilterDelete == filterIndex && Util.getMillis() <= pendingFilterDeleteUntil;
    }

    private void expireConfirmations() {
        long now = Util.getMillis();
        if (pendingFilterDelete != -1 && now > pendingFilterDeleteUntil) pendingFilterDelete = -1;
        selector.expireConfirmation();
    }

    private void resetTransientInteractions() {
        pendingFilterDelete = -1;
        clearSlotDeleteHold();
        resetSavedItemDrag();
        selector.reset();
    }

    private void playClickSound() {
        playDownSound(Minecraft.getInstance().getSoundManager());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        defaultButtonNarrationText(narrationElementOutput);
    }

    private enum ViewMode { HIDDEN, CURRENT, SELECTOR }

    public record ItemTarget(Rect2i area, int filterIndex, int slotIndex, ItemStack stack) {}
    private record AddSlotTarget(Rect2i area, int filterIndex, int slotIndex) {}
    private record FilterControlsTarget(int filterIndex, Rect2i background, Rect2i up,
                                        Rect2i delete, Rect2i down, Rect2i row) {}
    private record StampTargets(List<ItemTarget> items, List<AddSlotTarget> addSlots,
                                List<FilterControlsTarget> controls, @Nullable Rect2i addFilter) {
        private static final StampTargets EMPTY = new StampTargets(List.of(), List.of(), List.of(), null);
    }
    private record CreateSlotTarget(Rect2i area, int slotIndex) {}
}
