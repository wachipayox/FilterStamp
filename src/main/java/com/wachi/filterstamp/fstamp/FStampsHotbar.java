package com.wachi.filterstamp.fstamp;

import com.wachi.filterstamp.playerdata.PlayerFilterStampHandler;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FStampsHotbar implements INBTSerializable<CompoundTag> {

    private final List<FStampHolder> stampHolders = new ArrayList<>();
    private int selectedStamp = 0;

    private String name = "";

    public FStampsHotbar(String name) {
        this.name = name;
    }

    public FStampsHotbar(HolderLookup.Provider provider, CompoundTag tag){
        deserializeNBT(provider, tag);
    }

    public int getSelectedStamp() {
        return selectedStamp;
    }

    public void newSlot(){
        if(stampHolders.size() < PlayerFilterStampHandler.MAX_SLOTS_PER_HOTBAR) stampHolders.add(new FStampHolder());
    }

    public void removeSlot(int i){
        if(slotExists(i)) {
            stampHolders.remove(i);
            clampSelected(null);
        }
    }

    public void moveSlot(int index, int direction) {
        if (!slotExists(index) || stampHolders.size() < 2 || direction == 0) return;
        int dir = Integer.signum(direction);

        int dest = clampMovement(index, dir);
        FStampHolder source = stampHolders.get(index), destiny = stampHolders.get(dest);

        Collections.swap(stampHolders, index, dest);

        if(selectedStamp == index) clampSelected(stampHolders.indexOf(source));
        else if(selectedStamp == dest) clampSelected(stampHolders.indexOf(destiny));
    }

    public @Nullable FStampHolder getSlot(int i){
        return slotExists(i) ? stampHolders.get(i) : null;
    }

    public boolean slotExists(int i){
        return i >= 0 && stampHolders.size() > i;
    }

    public CompoundTag simpleSerialization(HolderLookup.Provider provider){
        var cTag = new CompoundTag();
        cTag.putString("name", name);
        return cTag;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        var cTag = simpleSerialization(provider);
        var lTag = new ListTag();

        stampHolders.forEach(holder ->
                lTag.add(holder.serializeNBT(provider))
        );
        cTag.put("stampHolders", lTag);

        cTag.putInt("selectedStamp", selectedStamp);

        return cTag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag cTag) {
        var list = new ArrayList<FStampHolder>();

        name = cTag.getString("name");

        if(cTag.contains("stampHolders"))
            cTag.getList("stampHolders", 10).forEach(tag -> {
                if(tag instanceof CompoundTag cTag1) {
                    FStampHolder holder = new FStampHolder(provider, cTag1);
                    if (!holder.getItems().isEmpty()) list.add(holder);
                }
            });

        stampHolders.clear();
        stampHolders.addAll(list);

        if(cTag.contains("selectedStamp"))
            clampSelected(cTag.getInt("selectedStamp"));
    }

    private int clampMovement(int x, int dir){
        dir = Integer.signum(dir);

        int dest = x + dir;
        if(dest >= stampHolders.size()) dest = 0;
        else if(dest < 0) dest = stampHolders.size() - 1;

        return dest;
    }

    public void clampSelected(Integer nw){
        if(nw != null) selectedStamp = nw;

        if(stampHolders.isEmpty()) {
            selectedStamp = 0;
            return;
        }

        selectedStamp = Math.clamp(selectedStamp, 0, stampHolders.size() - 1);
    }

    public void selectRight(){
        clampSelected(clampMovement(selectedStamp, 1));
    }

    public void selectLeft(){
        clampSelected(clampMovement(selectedStamp, -1));
    }

    public int getSize(){
        return stampHolders.size();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<FStampHolder> getStampHolders() {
        return stampHolders;
    }
}
