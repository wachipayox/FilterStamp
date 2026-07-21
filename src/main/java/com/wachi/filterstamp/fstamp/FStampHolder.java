package com.wachi.filterstamp.fstamp;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class FStampHolder implements INBTSerializable<CompoundTag> {

    private final List<ItemStack> items = new ArrayList<>();

    public FStampHolder() {
        items.add(ItemStack.EMPTY);
    }

    public FStampHolder(HolderLookup.Provider provider, CompoundTag tag) {
        deserializeNBT(provider, tag);
    }

    public FStampHolder(List<ItemStack> items) {
        this.items.addAll(items.stream().map(ItemStack::copy).toList());
    }

    public int maxSize(){
        return 2;
    }

    public void addEmptyItemSlot(){addItemSlot(ItemStack.EMPTY);}

    public void addItemSlot(ItemStack itemStack) {
        if(items.size() < maxSize()) items.add(itemStack.copy());
    }

    public void removeItemSlot(int slot) {
        if (!slotExists(slot)) return;
        items.remove(slot);
    }

    public void emptyItemSlot(int slot) {
        if(slotExists(slot)) items.set(slot, ItemStack.EMPTY);
    }

    public void overrideItemSlot(int slot, ItemStack itemStack) {
        if(slotExists(slot)) items.set(slot, itemStack.copy());
    }

    public List<ItemStack> getItems() {
        return items.stream().map(ItemStack::copy).toList();
    }

    public ItemStack getItem(int slot) {
        return slotExists(slot) ? items.get(slot).copy() : ItemStack.EMPTY;
    }

    public boolean slotExists(int slot) {
        return slot >= 0 && items.size() > slot;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.@NotNull Provider provider) {
        var cTag = new CompoundTag();
        var lTag = new ListTag();

        items.forEach(stack -> lTag.add(stack.saveOptional(provider)));
        cTag.put("items", lTag);
        return cTag;
    }

    @Override
    public void deserializeNBT(HolderLookup.@NotNull Provider provider, CompoundTag cTag) {
        items.clear();
        cTag.getList("items", 10)
                .stream()
                .map(tag -> ItemStack.parseOptional(provider, ((CompoundTag)tag)))
                .forEach(items::add);
    }
}
