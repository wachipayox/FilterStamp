package com.wachi.filterstamp;

import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;

@Mod(FilterStamp.MODID)
public class FilterStamp {
    public static final String MODID = "filter_stamp";
    public static final String NETWORK_VERSION = "1";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FilterStamp(IEventBus modEventBus, ModContainer modContainer) {
        //NeoForge.EVENT_BUS.register(this);

        //config
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        //data attachments
        FilterStampDataAttachments.register(modEventBus);
    }
}
