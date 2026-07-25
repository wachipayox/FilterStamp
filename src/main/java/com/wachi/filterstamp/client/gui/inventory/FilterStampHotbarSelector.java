package com.wachi.filterstamp.client.gui.inventory;

import com.wachi.filterstamp.fstamp.FStampsHotbar;
import com.wachi.filterstamp.network.payload.c2s.CreateHotbarPayload;
import com.wachi.filterstamp.network.payload.c2s.RemoveHotbarPayload;
import com.wachi.filterstamp.network.payload.c2s.SelectHotbarPayload;
import com.wachi.filterstamp.playerdata.PlayerFilterStampHandler;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static com.wachi.filterstamp.client.gui.inventory.FilterStampGuiRender.*;

final class FilterStampHotbarSelector {

    static final int WIDTH = 147;
    static final int HEIGHT = 166;

    private static final int ROW_HEIGHT = 18;
    private static final int HEADER_HEIGHT = 32;
    private static final int VISIBLE_ROWS = 7;
    private static final long DELETE_CONFIRM_MS = 1_000L;
    private static final int TEXT = 0xFF303030;
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.withDefaultNamespace("textures/gui/recipe_book.png");
    private static final ResourceLocation BUTTON = sprite("extended_button");
    private static final ResourceLocation CREATE_HOTBAR = sprite("hotbar_create");
    private static final ResourceLocation SELECT_HOTBAR = sprite("hotbar_select");
    private static final ResourceLocation DELETE_HOTBAR = sprite("hotbar_delete");
    private static final ResourceLocation CONFIRM_DELETE_HOTBAR = sprite("hotbar_delete_confirm");
    private static final ResourceLocation DESELECT_HOTBAR = sprite("hotbar_deselect");

    private final Supplier<Optional<PlayerFilterStampHandler>> handler;
    private final Runnable clickSound;
    private final EditBox searchBox;

    private Rect2i panel;
    private Rect2i createTarget;
    private List<HotbarTarget> hotbars = List.of();
    private int scroll;
    private UUID pendingDelete;
    private long pendingDeleteUntil;

    FilterStampHotbarSelector(Supplier<Optional<PlayerFilterStampHandler>> handler, Runnable clickSound) {
        this.handler = handler;
        this.clickSound = clickSound;
        searchBox = new EditBox(Minecraft.getInstance().font, 0, 0, 80, 14,
                Component.translatable("gui.filter_stamp.search"));
        searchBox.setMaxLength(PlayerFilterStampHandler.MAX_NAME_LENGTH);
        searchBox.setHint(Component.translatable("gui.filter_stamp.search_hint"));
    }

    void refresh(Rect2i panel) {
        this.panel = panel;
        createTarget = new Rect2i(panel.getX() + 113, panel.getY() + 14, 20, 12);
        searchBox.setPosition(panel.getX() + 25, panel.getY() + 13);
        searchBox.setWidth(81);

        List<Map.Entry<UUID, FStampsHotbar>> filtered = filteredHotbars();
        scroll = Mth.clamp(scroll, 0, Math.max(0, filtered.size() - VISIBLE_ROWS));
        List<HotbarTarget> targets = new ArrayList<>();
        for (int row = 0; row < VISIBLE_ROWS && scroll + row < filtered.size(); row++) {
            Map.Entry<UUID, FStampsHotbar> entry = filtered.get(scroll + row);
            int y = panel.getY() + HEADER_HEIGHT + row * ROW_HEIGHT;
            Rect2i rowArea = new Rect2i(panel.getX() + 9, y, 126, ROW_HEIGHT - 1);
            Rect2i delete = new Rect2i(rowArea.getX() + rowArea.getWidth() - 15, y + 2, 13, 13);
            Rect2i select = new Rect2i(delete.getX() - 15, y + 2, 13, 13);
            targets.add(new HotbarTarget(entry.getKey(), entry.getValue().getName(), rowArea, select, delete));
        }
        hotbars = List.copyOf(targets);
    }

    void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blit(BACKGROUND, panel.getX(), panel.getY(), 1, 1, WIDTH, HEIGHT);
        searchBox.render(graphics, mouseX, mouseY, partialTick);
        graphics.blitSprite(CREATE_HOTBAR, createTarget.getX(), createTarget.getY(),
                createTarget.getWidth(), createTarget.getHeight());

        UUID selected = selectedHotbar();
        for (HotbarTarget target : hotbars) {
            boolean hovered = FilterStampPanelLayout.contains(target.row(), mouseX, mouseY);
            graphics.blitSprite(BUTTON, target.row().getX(), target.row().getY(),
                    target.row().getWidth(), target.row().getHeight());
            if (hovered) {
                graphics.fill(target.row().getX() + 1, target.row().getY() + 1,
                        target.row().getX() + target.row().getWidth() - 1,
                        target.row().getY() + target.row().getHeight() - 1, 0x22FFFFFF);
            }

            int textLeft = target.row().getX() + 5;
            renderHoverScrollingText(graphics, Minecraft.getInstance().font, Component.literal(target.name()),
                    new Rect2i(textLeft, target.row().getY() + 1,
                            target.select().getX() - 3 - textLeft, target.row().getHeight() - 2),
                    TEXT, hovered);

            boolean isSelected = target.id().equals(selected);
            ResourceLocation selectSprite = isSelected ? DESELECT_HOTBAR : SELECT_HOTBAR;
            graphics.blitSprite(selectSprite, target.select().getX(), target.select().getY(),
                    target.select().getWidth(), target.select().getHeight());
            ResourceLocation deleteSprite = isDeletePending(target.id())
                    ? CONFIRM_DELETE_HOTBAR : DELETE_HOTBAR;
            graphics.blitSprite(deleteSprite, target.delete().getX(), target.delete().getY(),
                    target.delete().getWidth(), target.delete().getHeight());
        }
        renderScrollbar(graphics);
    }

    boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean searchHandled = searchBox.mouseClicked(mouseX, mouseY, button);
        searchBox.setFocused(searchHandled);
        if (searchHandled) return true;
        if (!FilterStampPanelLayout.contains(panel, mouseX, mouseY)) return false;
        if (button != 0) return true;

        if (FilterStampPanelLayout.contains(createTarget, mouseX, mouseY)) {
            String name = searchBox.getValue().trim();
            PacketDistributor.sendToServer(new CreateHotbarPayload(name.isEmpty() ? "Hotbar" : name));
            searchBox.setValue("");
            scroll = 0;
            clickSound.run();
            return true;
        }

        UUID selected = selectedHotbar();
        for (HotbarTarget target : hotbars) {
            if (FilterStampPanelLayout.contains(target.select(), mouseX, mouseY)) {
                select(target.id().equals(selected) ? null : target.id());
                return true;
            }
            if (FilterStampPanelLayout.contains(target.delete(), mouseX, mouseY)) {
                delete(target.id());
                return true;
            }
            if (FilterStampPanelLayout.contains(target.row(), mouseX, mouseY)) {
                if (!target.id().equals(selected)) select(target.id());
                return true;
            }
        }
        return true;
    }

    boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (!FilterStampPanelLayout.contains(panel, mouseX, mouseY)) return false;
        int maxScroll = Math.max(0, filteredHotbars().size() - VISIBLE_ROWS);
        scroll = Mth.clamp(scroll + (scrollY < 0 ? 1 : -1), 0, maxScroll);
        refresh(panel);
        return true;
    }

    boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return searchBox.keyPressed(keyCode, scanCode, modifiers)
                || searchBox.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE;
    }

    boolean charTyped(char codePoint, int modifiers) {
        return searchBox.charTyped(codePoint, modifiers);
    }

    boolean renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (FilterStampPanelLayout.contains(createTarget, mouseX, mouseY)) {
            graphics.renderTooltip(Minecraft.getInstance().font,
                    Component.translatable("gui.filter_stamp.create_hotbar"), mouseX, mouseY);
            return true;
        }
        for (HotbarTarget target : hotbars) {
            if (FilterStampPanelLayout.contains(target.select(), mouseX, mouseY)) {
                boolean selected = target.id().equals(selectedHotbar());
                graphics.renderTooltip(Minecraft.getInstance().font, Component.translatable(selected
                        ? "gui.filter_stamp.deselect_hotbar" : "gui.filter_stamp.select_hotbar"), mouseX, mouseY);
                return true;
            }
            if (FilterStampPanelLayout.contains(target.delete(), mouseX, mouseY)) {
                graphics.renderTooltip(Minecraft.getInstance().font, Component.translatable(isDeletePending(target.id())
                        ? "gui.filter_stamp.confirm_delete" : "gui.filter_stamp.delete_hotbar"), mouseX, mouseY);
                return true;
            }
        }
        return false;
    }

    void expireConfirmation() {
        if (pendingDelete != null && Util.getMillis() > pendingDeleteUntil) pendingDelete = null;
    }

    void reset() {
        pendingDelete = null;
        scroll = 0;
        searchBox.setFocused(false);
    }

    private void select(UUID id) {
        PacketDistributor.sendToServer(new SelectHotbarPayload(id));
        pendingDelete = null;
        clickSound.run();
    }

    private void delete(UUID id) {
        long now = Util.getMillis();
        if (id.equals(pendingDelete) && now <= pendingDeleteUntil) {
            PacketDistributor.sendToServer(new RemoveHotbarPayload(id));
            pendingDelete = null;
        } else {
            pendingDelete = id;
            pendingDeleteUntil = now + DELETE_CONFIRM_MS;
        }
        clickSound.run();
    }

    private void renderScrollbar(GuiGraphics graphics) {
        int total = filteredHotbars().size();
        if (total <= VISIBLE_ROWS) return;
        int trackY = panel.getY() + HEADER_HEIGHT;
        int trackHeight = panel.getHeight() - HEADER_HEIGHT - 8;
        int thumbHeight = Math.max(8, trackHeight * VISIBLE_ROWS / total);
        int thumbY = trackY + (trackHeight - thumbHeight) * scroll / (total - VISIBLE_ROWS);
        int x = panel.getX() + panel.getWidth() - 10;
        graphics.fill(x, trackY, x + 2, trackY + trackHeight, 0xFF5A5A5A);
        graphics.fill(x, thumbY, x + 2, thumbY + thumbHeight, 0xFFE0E0E0);
    }

    private boolean isDeletePending(UUID id) {
        return id.equals(pendingDelete) && Util.getMillis() <= pendingDeleteUntil;
    }

    private UUID selectedHotbar() {
        return handler.get().map(PlayerFilterStampHandler::getSelectedHotbar).orElse(null);
    }

    private List<Map.Entry<UUID, FStampsHotbar>> filteredHotbars() {
        String query = searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        return handler.get().map(value -> value.getHotbars().entrySet().stream()
                        .filter(entry -> query.isEmpty()
                                || entry.getValue().getName().toLowerCase(Locale.ROOT).contains(query))
                        .toList())
                .orElse(List.of());
    }

    private record HotbarTarget(UUID id, String name, Rect2i row, Rect2i select, Rect2i delete) {}
}
