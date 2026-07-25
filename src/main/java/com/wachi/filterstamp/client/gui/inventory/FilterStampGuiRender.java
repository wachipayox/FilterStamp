package com.wachi.filterstamp.client.gui.inventory;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class FilterStampGuiRender {

    private static final int CONTROL_SOURCE_SIZE = 15;
    private static final double FAST_SCROLL_PIXELS_PER_SECOND = 60.0;
    private static final double SCROLL_PAUSE_DISTANCE = 12.0;

    private FilterStampGuiRender() {}

    static void renderSmallItem(GuiGraphics graphics, ItemStack stack, Rect2i area) {
        graphics.pose().pushPose();
        graphics.pose().translate(area.getX() + 3.0F, area.getY() + 3F, 1.0F);

        float scale = 0.6015F;
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
    }

    static void renderHoverScrollingText(GuiGraphics graphics, Font font, Component text, Rect2i area,
                                         int color, boolean hovered) {
        int textWidth = font.width(text);
        int availableWidth = area.getWidth();
        int y = (area.getY() + area.getY() + area.getHeight() - 9) / 2 + 1;
        if (!hovered || textWidth <= availableWidth) {
            String visible = font.plainSubstrByWidth(text.getString(), availableWidth);
            graphics.drawString(font, visible, area.getX(), y, color, false);
            return;
        }

        int overflow = textWidth - availableWidth;
        double phaseLength = overflow * 2.0 + SCROLL_PAUSE_DISTANCE * 2.0;
        double phase = (Util.getMillis() / 1000.0 * FAST_SCROLL_PIXELS_PER_SECOND) % phaseLength;
        double offset;
        if (phase < SCROLL_PAUSE_DISTANCE) offset = 0;
        else if (phase < SCROLL_PAUSE_DISTANCE + overflow) offset = phase - SCROLL_PAUSE_DISTANCE;
        else if (phase < SCROLL_PAUSE_DISTANCE * 2.0 + overflow) offset = overflow;
        else offset = overflow - (phase - SCROLL_PAUSE_DISTANCE * 2.0 - overflow);

        graphics.enableScissor(area.getX(), area.getY(), area.getX() + area.getWidth(), area.getY() + area.getHeight());
        graphics.drawString(font, text, area.getX() - (int)offset, y, color, false);
        graphics.disableScissor();
    }

    static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath("filter_stamp", "filter_stamp/" + name);
    }

    static void renderControlIcon(GuiGraphics graphics, ResourceLocation sprite,
                                  ResourceLocation hoveredSprite, Rect2i area,
                                  int mouseX, int mouseY, boolean flipVertically) {
        ResourceLocation selectedSprite = FilterStampPanelLayout.contains(area, mouseX, mouseY)
                ? hoveredSprite : sprite;
        if (!flipVertically) {
            graphics.blitSprite(selectedSprite, area.getX(), area.getY(), area.getWidth(), area.getHeight());
            return;
        }

        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(selectedSprite.getNamespace(),
                "textures/gui/sprites/" + selectedSprite.getPath() + ".png");
        graphics.blit(texture, area.getX(), area.getY(), area.getWidth(), area.getHeight(),
                0.0F, CONTROL_SOURCE_SIZE, CONTROL_SOURCE_SIZE, -CONTROL_SOURCE_SIZE,
                CONTROL_SOURCE_SIZE, CONTROL_SOURCE_SIZE);
    }

}
