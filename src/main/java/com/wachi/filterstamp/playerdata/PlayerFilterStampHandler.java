package com.wachi.filterstamp.playerdata;

import com.wachi.filterstamp.client.hud.HudInfo;
import com.wachi.filterstamp.fstamp.FStampHolder;
import com.wachi.filterstamp.fstamp.FStampsHotbar;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.util.INBTSerializable;

import javax.annotation.Nullable;
import java.util.*;

public class PlayerFilterStampHandler implements INBTSerializable<CompoundTag> {

    private final Map<UUID, FStampsHotbar> hotbars = new HashMap<>();
    private UUID selectedHotbar = null;

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerFilterStampHandler> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, handler) -> buffer.writeNbt(handler.serializeForPayload(buffer.registryAccess())),
                    (buffer) -> new PlayerFilterStampHandler(buffer.registryAccess(), Objects.requireNonNull(buffer.readNbt()))
            );

    public PlayerFilterStampHandler(){
        createHotbar("Default", true);
    }

    public PlayerFilterStampHandler(HolderLookup.Provider provider, CompoundTag tag){
        deserializeNBT(provider, tag);
    }

    public void createHotbar(String name, boolean select){
        var id = UUID.randomUUID();
        hotbars.put(id, new FStampsHotbar(name));
        if(select) setSelectedHotbar(id);
    }

    public void removeHotbar(UUID id){
        hotbars.remove(id);
        if(selectedHotbar.equals(id)) setSelectedHotbar(null);
    }

    public int getSelectedStamp() {
        return isHotbarValid() ? getCurrentHotbar().getSelectedStamp() : 0;
    }

    public void newSlot(){
        if(isHotbarValid()) getCurrentHotbar().newSlot();
    }

    public void removeSlot(int i){
        if(isHotbarValid()) getCurrentHotbar().removeSlot(i);
    }

    public void moveSlot(int index, int direction) {
        if(isHotbarValid()) getCurrentHotbar().moveSlot(index, direction);
    }

    public boolean slotExists(int i){
        return isHotbarValid() && getCurrentHotbar().slotExists(i);
    }

    public @Nullable FStampHolder getSlot(int i){
        return isHotbarValid() ? getCurrentHotbar().getSlot(i) : null;
    }

    public FStampsHotbar getCurrentHotbar(){
        return selectedHotbar != null ? hotbars.getOrDefault(selectedHotbar,  null) :  null;
    }

    public List<FStampHolder> getCurrentHotbarStamps(){
        return getCurrentHotbar() instanceof FStampsHotbar hBar ? hBar.getStampHolders() : null;
    }

    public boolean isHotbarValid(){
        return getCurrentHotbar() != null;
    }

    public CompoundTag commonSerialization(){
        var cTag = new CompoundTag();
        cTag.putUUID("selectedHotbar", getSelectedHotbar());

        return cTag;
    }

    public CompoundTag serializeForPayload(HolderLookup.Provider provider){
        var cTag = commonSerialization();
        var hotbarsTag = new CompoundTag();

        hotbars.forEach((id, hotbar) ->
                hotbarsTag.put(
                        id.toString(),
                        id.equals(getSelectedHotbar())
                                ? hotbar.serializeNBT(provider)
                                : hotbar.simpleSerialization(provider)
                )
        );
        cTag.put("stampHotbars", hotbarsTag);

        return cTag;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        var cTag = commonSerialization();
        var hotbarsTag = new CompoundTag();

        hotbars.forEach((id, holder) ->
            hotbarsTag.put(id.toString(), holder.serializeNBT(provider))
        );
        cTag.put("stampHotbars", hotbarsTag);

        return cTag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag cTag) {
        hotbars.clear();

        for (String hotbarID : cTag.getCompound("stampHotbars").getAllKeys()) {
            hotbars.put(
                    UUID.fromString(hotbarID),
                    new FStampsHotbar(provider, cTag.getCompound(hotbarID))
            );
        }
        setSelectedHotbar(cTag.getUUID("selectedHotbar"));

        if(FMLEnvironment.dist.isClient()) {
            var slot = getSlot(getSelectedStamp());
            if(slot != null && slot.getItems().size() < HudInfo.getLastSize())
                HudInfo.changeVindex(null);
        }
    }

    public void selectRight(){
        if(isHotbarValid()) getCurrentHotbar().selectRight();
    }

    public void selectLeft(){
        if(isHotbarValid()) getCurrentHotbar().selectLeft();
    }

    public int getCurrentHotbarSize(){
        return isHotbarValid() ? getCurrentHotbar().getSize() : 0;
    }

    public UUID getSelectedHotbar() {
        return selectedHotbar;
    }

    public void setSelectedHotbar(UUID newSelection) {
        if(newSelection != null && !hotbars.containsKey(newSelection)) return;
        this.selectedHotbar = newSelection;
    }
}
