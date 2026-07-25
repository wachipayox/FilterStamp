package com.wachi.filterstamp.client.gui.inventory;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class FilterStampGuiRender {

    private static final int CONTROL_SOURCE_SIZE = 15;
    private static final double FAST_SCROLL_PIXELS_PER_SECOND = 60.0;
    private static final double SCROLL_PAUSE_DISTANCE = 12.0;

    private FilterStampGuiRender() {}

    public static void renderSmallItem(GuiGraphics graphics, ItemStack stack, Rect2i area) {
        graphics.pose().pushPose();
        graphics.pose().translate(area.getX() + 3.0F, area.getY() + 3F, 1.0F);

        float scale = 0.6015F;
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
    }

    public static void renderSmallItemFaded(GuiGraphics graphics, ItemStack stack, Rect2i area, float alpha) {
        if (alpha >= 1.0F) {
            renderSmallItem(graphics, stack, area);
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        var itemRenderer = minecraft.getItemRenderer();
        var model = itemRenderer.getModel(stack, minecraft.level, minecraft.player, 0);
        MultiBufferSource fadedBuffers = renderType -> new FadedVertexConsumer(
                graphics.bufferSource().getBuffer(translucentItemType(renderType)), alpha);

        graphics.pose().pushPose();
        graphics.pose().translate(area.getX() + 3.0F, area.getY() + 3.0F, 151.0F);
        graphics.pose().scale(0.6015F, 0.6015F, 1.0F);
        graphics.pose().translate(8.0F, 8.0F, 0.0F);
        graphics.pose().scale(16.0F, -16.0F, 16.0F);

        boolean flatLighting = !model.usesBlockLight();
        if (flatLighting) Lighting.setupForFlatItems();
        try {
            itemRenderer.render(stack, ItemDisplayContext.GUI, false, graphics.pose(),
                    fadedBuffers, 15728880, OverlayTexture.NO_OVERLAY, model);
            graphics.flush();
        } finally {
            if (flatLighting) Lighting.setupFor3DItems();
            graphics.pose().popPose();
        }
    }

    private static RenderType translucentItemType(RenderType original) {
        return original == Sheets.solidBlockSheet()
                || original == Sheets.cutoutBlockSheet()
                || original == Sheets.translucentCullBlockSheet()
                ? Sheets.translucentItemSheet()
                : original;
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

    public static ResourceLocation sprite(String name) {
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

    private record FadedVertexConsumer(VertexConsumer delegate, float alpha) implements VertexConsumer {

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int originalAlpha) {
            delegate.setColor(red, green, blue, Math.round(originalAlpha * alpha));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            delegate.setNormal(normalX, normalY, normalZ);
            return this;
        }
    }

}
