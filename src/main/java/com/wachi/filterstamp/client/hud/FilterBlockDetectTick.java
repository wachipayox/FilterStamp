package com.wachi.filterstamp.client.hud;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

//@EventBusSubscriber
public class FilterBlockDetectTick {

//    @SubscribeEvent
//    public static void onClientTick(ClientTickEvent event) {
//        if(
//                !(Minecraft.getInstance().player instanceof Player pl)
//                || !(Minecraft.getInstance().level instanceof Level level)
//                || !(Minecraft.getInstance().hitResult instanceof BlockHitResult hitResult)
//        ) return;
//
//        BlockPos pos = hitResult.getBlockPos();
//        BlockState state = level.getBlockState(pos);
//
//        if (mc.player.isShiftKeyDown())
//            return;
//        if (!(world.getBlockEntity(pos) instanceof SmartBlockEntity sbe))
//            return;
//    }
}
