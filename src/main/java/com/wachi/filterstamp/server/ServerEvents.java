package com.wachi.filterstamp.server;

import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.SidedFilteringBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import com.wachi.filterstamp.playerdata.FilterStampDataAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class ServerEvents {

    public static void useStamp(ServerPlayer player, Integer vIndex){
        var gamemode = player.gameMode.getGameModeForPlayer();
        if(gamemode.equals(GameType.SPECTATOR)) return;

        var level = player.level();
        var inv = player.getInventory();
        var data = player.getData(FilterStampDataAttachments.HANDLER);
        var slot = data.getSlot(data.getSelectedStamp());
        if(slot == null) return;

        var stacks = slot.getItems();
        if(stacks.isEmpty()) return;

        Integer clampedIndex = vIndex != null ? Math.clamp(vIndex, 0, stacks.size() - 1) : null;

        // this code was made to linked behavior cause dumb ass me though they require the filters in inventory
        // note: nope, they dont require them cause they don't store them
        // I let it here just in case in the future create changes that, or it comes another filterBehaviour with multiple filters in the same face
//        Map<Item, Integer> filterCost = new HashMap<>();
//        if(clampedIndex == null){
//            for (ItemStack stack : stacks) {
//                var item = stack.getItem();
//                if(item instanceof FilterItem)
//                    filterCost.compute(item, (k, v) -> v == null ? 1 : v + 1);
//            }
//        } else if(
//                stacks.get(clampedIndex).getItem() instanceof FilterItem item
//        ) {
//            filterCost.put(item, 1);
//        }
//        if(!filterCost.isEmpty())
//            for (Map.Entry<Item, Integer> entry : filterCost.entrySet()) {
//                if(inv.countItem(entry.getKey()) < entry.getValue())
//                    return;
//            }

        var hitResult = player.pick(player.blockInteractionRange(), 1.0f, false);
        if((!(hitResult instanceof BlockHitResult blockHitResult))) return;

        var blockPos = blockHitResult.getBlockPos();
        var direction = blockHitResult.getDirection();
        var blockEntity = level.getBlockEntity(blockPos);
        if(!(blockEntity instanceof SmartBlockEntity smartBE)) return;

        var pos = blockHitResult.getLocation();
        for (BlockEntityBehaviour behavior : smartBE.getAllBehaviours()) {
            if(behavior instanceof LinkBehaviour linkBehavior) {
                boolean doingBoth = vIndex == null && stacks.size() > 1;

                boolean hitFirst = linkBehavior.testHit(true, pos);
                boolean hitSecond = linkBehavior.testHit(false, pos);
                if(!hitFirst && !hitSecond) continue;

                if(!doingBoth) {
                    ItemStack selStack = stacks.get(clampedIndex != null ? clampedIndex : 0);
                    linkBehavior.setFrequency(hitFirst, selStack);
                } else {
                    linkBehavior.setFrequency(true, stacks.get(0));
                    linkBehavior.setFrequency(false, stacks.get(1));
                }

            } else if(behavior instanceof FilteringBehaviour){
                var filteringBehavior = behavior instanceof SidedFilteringBehaviour sFB
                                ? sFB.get(direction)
                                : (FilteringBehaviour) behavior;

                if(!filteringBehavior.canShortInteract(stacks.getFirst()) || !filteringBehavior.isActive())
                    continue;

                if (filteringBehavior.getSlotPositioning() instanceof ValueBoxTransform.Sided sidedSlot)
                    sidedSlot.fromSide(direction);

                if(filteringBehavior.testHit(pos)) {
                    ItemStack sel = stacks.get(clampedIndex != null ? clampedIndex : 0);

                    //if stamp has a filter item, removes one from inventory to use it.
                    if(!gamemode.equals(GameType.CREATIVE) && sel.getItem() instanceof FilterItem && !successfullyShrinked(inv, sel.getItem(), 1))
                        continue;

                    //if there was a filter item in the block's filter slot, give it to the player
                    handleAlreadyFilterItem(player, filteringBehavior.getFilter(direction));

                    filteringBehavior.setFilter(sel);
                    break;
                }
            }
        }
    }

    private static boolean successfullyShrinked(Inventory inv, Item sel, int maxCount) {
        //prevents shrinking when isn't enough
        if(inv.countItem(sel) < maxCount) return false;

        return inv.clearOrCountMatchingItems(
                itemStack -> itemStack.getItem().equals(sel),
                maxCount,
                inv
        )
                >= maxCount;
    }

    private static void handleAlreadyFilterItem(ServerPlayer player, ItemStack filter) {
        if (filter.getItem() instanceof FilterItem) {
            if (!player.isCreative() || ItemHelper
                    .extract(new InvWrapper(player.getInventory()),
                            stack -> ItemStack.isSameItemSameComponents(stack, filter), true)
                    .isEmpty())
                player.getInventory()
                        .placeItemBackInInventory(filter.copy());
        }
    }
}
