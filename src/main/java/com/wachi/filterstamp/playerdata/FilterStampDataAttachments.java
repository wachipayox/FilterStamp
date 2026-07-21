package com.wachi.filterstamp.playerdata;

import com.wachi.filterstamp.FilterStamp;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class FilterStampDataAttachments {

    // Create the DeferredRegister for attachment types
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister
            .create(NeoForgeRegistries.ATTACHMENT_TYPES, FilterStamp.MODID);

    // Serialization via INBTSerializable
    public static final Supplier<AttachmentType<PlayerFilterStampHandler>> HANDLER = ATTACHMENT_TYPES.register(
            "stamps_handler", () ->
                    AttachmentType.serializable(
                            () -> new PlayerFilterStampHandler()
                    )
                            .copyOnDeath()
                            .sync((holder, targetPlayer) -> holder == targetPlayer,
                                    PlayerFilterStampHandler.STREAM_CODEC)
                            .build()
    );

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }

}
