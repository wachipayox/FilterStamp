package com.wachi.filterstamp.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.jarjar.nio.util.Lazy;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

@EventBusSubscriber(value = Dist.CLIENT)
public class FilterStampKeys {

    public static final Lazy<KeyMapping> USE_STAMP = Lazy.of(() ->
            new KeyMapping(
                    "key.filter_stamp.use",
                    KeyConflictContext.IN_GAME,
                    InputConstants.Type.KEYSYM,
                    InputConstants.KEY_G,
                    "key.categories.filter_stamp"
            )
    ),
    SELECT_ITEM_RIGHT = Lazy.of(() ->
            new KeyMapping(
                    "key.filter_stamp.sel_right",
                    InputConstants.Type.KEYSYM,
                    InputConstants.KEY_RIGHT,
                    "key.categories.filter_stamp"
            )
    ),
    SELECT_ITEM_LEFT = Lazy.of(() ->
            new KeyMapping(
                    "key.filter_stamp.sel_left",
                    InputConstants.Type.KEYSYM,
                    InputConstants.KEY_LEFT,
                    "key.categories.filter_stamp"
            )
    ),
    SELECT_STAMP_UP = Lazy.of(() ->
            new KeyMapping(
                    "key.filter_stamp.sel_up",
                    InputConstants.Type.KEYSYM,
                    InputConstants.KEY_UP,
                    "key.categories.filter_stamp"
            )
    ),
    SELECT_STAMP_DOWN = Lazy.of(() ->
            new KeyMapping(
                    "key.filter_stamp.sel_down",
                    InputConstants.Type.KEYSYM,
                    InputConstants.KEY_DOWN,
                    "key.categories.filter_stamp"
            )
    )

    ;



    @SubscribeEvent
    public static void registerBindings(RegisterKeyMappingsEvent event) {
        event.register(USE_STAMP.get());
        event.register(SELECT_ITEM_RIGHT.get());
        event.register(SELECT_ITEM_LEFT.get());
        event.register(SELECT_STAMP_UP.get());
        event.register(SELECT_STAMP_DOWN.get());
    }
}
