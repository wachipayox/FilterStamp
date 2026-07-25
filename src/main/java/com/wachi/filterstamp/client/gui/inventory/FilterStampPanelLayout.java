package com.wachi.filterstamp.client.gui.inventory;

import net.minecraft.client.renderer.Rect2i;

/** Small geometry helpers shared by the inventory and Create layouts. */
public final class FilterStampPanelLayout {

    private FilterStampPanelLayout() {}

    public static boolean contains(Rect2i rectangle, double mouseX, double mouseY) {
        return rectangle != null
                && mouseX >= rectangle.getX()
                && mouseY >= rectangle.getY()
                && mouseX < rectangle.getX() + rectangle.getWidth()
                && mouseY < rectangle.getY() + rectangle.getHeight();
    }
}
