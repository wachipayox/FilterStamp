package com.wachi.filterstamp.client.gui.inventory;

import net.minecraft.Util;

public final class FilterStampDragState {

    private static final long HEARTBEAT_TIMEOUT_MS = 250L;
    private static boolean jeiDragging;
    private static long lastHeartbeat;

    private FilterStampDragState() {}

    public static boolean isJeiDragging() {
        if (jeiDragging && Util.getMillis() - lastHeartbeat > HEARTBEAT_TIMEOUT_MS) {
            jeiDragging = false;
        }
        return jeiDragging;
    }

    public static void setJeiDragging(boolean dragging) {
        jeiDragging = dragging;
        lastHeartbeat = dragging ? Util.getMillis() : 0L;
    }
}
