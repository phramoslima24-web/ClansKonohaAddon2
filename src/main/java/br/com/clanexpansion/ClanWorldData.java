package br.com.clanexpansion;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.util.datafix.DataFixTypes;

/** World-persistent addon state: generated districts, clan leaders and event cooldowns. */
public final class ClanWorldData extends SavedData {
    private static final String ID = "narutoto_clanexpansion";
    private final CompoundTag state = new CompoundTag();

    public ClanWorldData() {}
    public static ClanWorldData load(CompoundTag tag) {
        ClanWorldData data = new ClanWorldData();
        data.state.merge(tag.copy());
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) { tag.merge(state.copy()); return tag; }
    public static ClanWorldData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(ClanWorldData::new, ClanWorldData::load, DataFixTypes.LEVEL), ID);
    }
    public boolean districtGenerated(String key) { return state.getBoolean("district_" + key); }
    public void setDistrictGenerated(String key) { state.putBoolean("district_" + key, true); setDirty(); }
    public String leader(String clan) { return state.getString("leader_" + clan); }
    public void setLeader(String clan, UUID id) { state.putString("leader_" + clan, id.toString()); setDirty(); }
    public void setDistrictCenter(String clan, net.minecraft.core.BlockPos pos) { state.putInt("center_x_"+clan,pos.getX()); state.putInt("center_y_"+clan,pos.getY()); state.putInt("center_z_"+clan,pos.getZ()); setDirty(); }
    public net.minecraft.core.BlockPos districtCenter(String clan) { return new net.minecraft.core.BlockPos(state.getInt("center_x_"+clan),state.getInt("center_y_"+clan),state.getInt("center_z_"+clan)); }
    public long lastReplenish() { return state.getLong("last_replenish"); }
    public void setLastReplenish(long tick) { state.putLong("last_replenish",tick); setDirty(); }
    public long lastEvent() { return state.getLong("last_event"); }
    public void setLastEvent(long tick) { state.putLong("last_event", tick); setDirty(); }
    public boolean isDistrictsDone(String key) { return districtGenerated(key); }
}
