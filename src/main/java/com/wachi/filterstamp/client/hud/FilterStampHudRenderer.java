package com.wachi.filterstamp.client.hud;

import com.wachi.filterstamp.fstamp.FStampHolder;
import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import com.wachi.filterstamp.playerdata.PlayerFilterStampHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import java.util.List;

import static com.wachi.filterstamp.client.gui.inventory.FilterStampGuiRender.renderSmallItemFaded;
import static com.wachi.filterstamp.client.gui.inventory.FilterStampGuiRender.sprite;

@EventBusSubscriber(value = Dist.CLIENT)
public final class FilterStampHudRenderer {

    private static final int STAMP_HEIGHT = 15;
    private static final int ROW_STEP = 16;
    private static final int SLOT_WIDTH = 15;
    private static final int ONE_SLOT_WIDTH = 16;
    private static final int TWO_SLOTS_WIDTH = 31;
    private static final int TOP_OFFSET = 40;

    private static final ResourceLocation ONE_SLOT = sprite("hud_stamp_one_slot");
    private static final ResourceLocation TWO_SLOTS = sprite("hud_stamp_two_slots");
    private static final ResourceLocation SELECTED_STAMP = sprite("selected_marker");
    private static final ResourceLocation SELECTED_ITEM = sprite("hud_selected_item");

    private FilterStampHudRenderer() {}

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!HudInfo.hudShouldRender()
                || minecraft.player == null
                || minecraft.screen != null
                || minecraft.options.hideGui) {
            return;
        }

        PlayerFilterStampHandler handler =
                minecraft.player.getData(FilterStampDataAttachments.HANDLER);
        List<FStampHolder> stamps = handler.getCurrentHotbarStamps();
        if (stamps == null || stamps.isEmpty()) return;

        int visibleStamps = Math.min(stamps.size(), PlayerFilterStampHandler.MAX_SLOTS_PER_HOTBAR);
        int totalHeight = visibleStamps * ROW_STEP - 1;
        GuiGraphics graphics = event.getGuiGraphics();
        int y = Mth.clamp(
                graphics.guiHeight() / 2 - TOP_OFFSET,
                0,
                Math.max(0, graphics.guiHeight() - totalHeight)
        );

        float visibility = HudInfo.getVisibility();
        for (int stampIndex = 0; stampIndex < visibleStamps; stampIndex++) {
            renderStamp(graphics, handler, stamps.get(stampIndex), stampIndex, y, visibility);
            y += ROW_STEP;
        }
    }

    private static void renderStamp(GuiGraphics graphics, PlayerFilterStampHandler handler, FStampHolder stamp, int stampIndex, int y, float visibility) {
        List<ItemStack> items = stamp.getItems();
        boolean twoSlots = items.size() >= 2;
        int width = twoSlots ? TWO_SLOTS_WIDTH : ONE_SLOT_WIDTH;
        int x = graphics.guiWidth() - width;

        blitFaded(graphics, twoSlots ? TWO_SLOTS : ONE_SLOT,
                x, y, width, STAMP_HEIGHT, visibility);
        for (int itemIndex = 0; itemIndex < Math.min(items.size(), 2); itemIndex++) {
            ItemStack item = items.get(itemIndex);
            if (!item.isEmpty()) {
                renderSmallItemFaded(graphics, item,
                        new Rect2i(x + itemIndex * SLOT_WIDTH, y, SLOT_WIDTH, STAMP_HEIGHT),
                        visibility);
            }
        }

        if (stampIndex != handler.getSelectedStamp()) return;
        Integer selectedItem = HudInfo.getvIndex();
        if (selectedItem == null) {
            blitFaded(graphics, SELECTED_STAMP, x - 1, y + 1, 1, 13, visibility);
        } else if (selectedItem >= 0 && selectedItem < items.size()) {
            blitFaded(graphics, SELECTED_ITEM,
                    x + selectedItem * SLOT_WIDTH + 2, y + 2, 2, 2, visibility);
        }
    }

    private static void blitFaded(GuiGraphics graphics, ResourceLocation sprite,
                                  int x, int y, int width, int height, float alpha) {
        graphics.blit(x, y, 0, width, height,
                Minecraft.getInstance().getGuiSprites().getSprite(sprite),
                1.0F, 1.0F, 1.0F, alpha);
    }
}
