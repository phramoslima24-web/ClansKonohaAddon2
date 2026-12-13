package br.narutoto.clanexpansion.data;

import br.narutoto.clanexpansion.clan.Clan;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** Estado global salvo com o mundo (perfis, lideres, bairros, guerras). Fica no armazenamento do Overworld. */
public class ClanSavedData extends SavedData {
    private static final String NAME = "narutoto_clanexpansion";

    public final Map<UUID, PlayerProfile> profiles = new HashMap<>();
    /** Lider de cada cla: "player:<uuid>", "npc:<uuid>" ou vazio. */
    public final Map<String, String> leaders = new HashMap<>();
    public final Map<String, String> leaderNames = new HashMap<>();
    public final Map<Long, District> districts = new LinkedHashMap<>();
    public final Set<String> villages = new LinkedHashSet<>();
    /** Clas rebelados contra Konoha (NPCs do cla atacam ninjas da Folha). */
    public final Set<String> rebelClans = new LinkedHashSet<>();
    public long nextId = 1;

    public static ClanSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        return overworld.getDataStorage().computeIfAbsent(ClanSavedData::load, ClanSavedData::new, NAME);
    }

    public PlayerProfile profile(UUID id) {
        return profiles.computeIfAbsent(id, k -> new PlayerProfile());
    }

    public String leaderOf(Clan c) { return leaders.getOrDefault(c.id, ""); }

    public void setLeader(Clan c, String value, String name) {
        if (value == null || value.isEmpty()) { leaders.remove(c.id); leaderNames.remove(c.id); }
        else { leaders.put(c.id, value); leaderNames.put(c.id, name == null ? "" : name); }
        setDirty();
    }

    public List<District> districtsOf(String dim) {
        List<District> out = new ArrayList<>();
        for (District d : districts.values()) if (d.dim.equals(dim)) out.add(d);
        return out;
    }

    public District districtOf(Clan c, String dim) {
        for (District d : districts.values()) if (d.clan == c && d.dim.equals(dim)) return d;
        return null;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag pl = new ListTag();
        for (Map.Entry<UUID, PlayerProfile> e : profiles.entrySet()) {
            CompoundTag t = e.getValue().save();
            t.putUUID("uuid", e.getKey());
            pl.add(t);
        }
        tag.put("profiles", pl);
        CompoundTag ld = new CompoundTag();
        for (Map.Entry<String, String> e : leaders.entrySet()) ld.putString(e.getKey(), e.getValue());
        tag.put("leaders", ld);
        CompoundTag ln = new CompoundTag();
        for (Map.Entry<String, String> e : leaderNames.entrySet()) ln.putString(e.getKey(), e.getValue());
        tag.put("leaderNames", ln);
        ListTag dl = new ListTag();
        for (District d : districts.values()) dl.add(d.save());
        tag.put("districts", dl);
        tag.put("villages", strings(villages));
        tag.put("rebels", strings(rebelClans));
        tag.putLong("nextId", nextId);
        return tag;
    }

    public static ClanSavedData load(CompoundTag tag) {
        ClanSavedData s = new ClanSavedData();
        ListTag pl = tag.getList("profiles", Tag.TAG_COMPOUND);
        for (int i = 0; i < pl.size(); i++) {
            CompoundTag t = pl.getCompound(i);
            s.profiles.put(t.getUUID("uuid"), PlayerProfile.load(t));
        }
        CompoundTag ld = tag.getCompound("leaders");
        for (String k : ld.getAllKeys()) s.leaders.put(k, ld.getString(k));
        CompoundTag ln = tag.getCompound("leaderNames");
        for (String k : ln.getAllKeys()) s.leaderNames.put(k, ln.getString(k));
        ListTag dl = tag.getList("districts", Tag.TAG_COMPOUND);
        for (int i = 0; i < dl.size(); i++) {
            District d = District.load(dl.getCompound(i));
            if (d.clan != null) s.districts.put(d.id, d);
        }
        ListTag v = tag.getList("villages", Tag.TAG_STRING);
        for (int i = 0; i < v.size(); i++) s.villages.add(v.getString(i));
        ListTag r = tag.getList("rebels", Tag.TAG_STRING);
        for (int i = 0; i < r.size(); i++) s.rebelClans.add(r.getString(i));
        s.nextId = Math.max(1, tag.getLong("nextId"));
        return s;
    }

    private static ListTag strings(Set<String> set) {
        ListTag l = new ListTag();
        for (String x : set) l.add(StringTag.valueOf(x));
        return l;
    }
}
