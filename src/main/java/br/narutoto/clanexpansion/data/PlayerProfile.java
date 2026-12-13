package br.narutoto.clanexpansion.data;

import br.narutoto.clanexpansion.clan.Clan;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.LinkedHashSet;
import java.util.Set;

/** Progressao independente do jogador (rank do cla, reputacoes, fama, conquistas, tecnicas, missoes). */
public class PlayerProfile {
    public String clanId = "";
    public int rank = 0;              // 0 Recruta .. 4 Lider
    public int missionsDone = 0;
    public int techPoints = 0;
    public int repKonoha = 0;
    public int repClan = 0;
    public int fame = 0;
    public boolean traitor = false;
    public final Set<String> achievements = new LinkedHashSet<>();
    public final Set<String> techs = new LinkedHashSet<>();
    public final Set<String> hostileClans = new LinkedHashSet<>();
    public CompoundTag mission = new CompoundTag();   // missao ativa (vazia = nenhuma)
    public long nextBoardTime = 0;
    public String lastTemplate = "";
    public long trainCooldown = 0;
    public int nukeninKills = 0;
    public int defenseWins = 0;
    public int specialDone = 0;
    // extermínio do proprio cla: 0 nada, 1 recusou, 2 ativa, 3 concluida
    public int extState = 0;
    public int extKills = 0;
    // revolta: 0 nada, 1 ativa, 2 concluida
    public int revoltState = 0;
    public int revoltKills = 0;
    public boolean duelActive = false;

    public Clan clan() { return Clan.byId(clanId); }
    public boolean isLeader() { return rank >= 4; }
    public boolean hasMission() { return !mission.isEmpty(); }

    public static int clamp(int v) { return Math.max(-1000, Math.min(1000, v)); }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("clan", clanId);
        t.putInt("rank", rank);
        t.putInt("missionsDone", missionsDone);
        t.putInt("techPoints", techPoints);
        t.putInt("repKonoha", repKonoha);
        t.putInt("repClan", repClan);
        t.putInt("fame", fame);
        t.putBoolean("traitor", traitor);
        t.put("achievements", strings(achievements));
        t.put("techs", strings(techs));
        t.put("hostile", strings(hostileClans));
        t.put("mission", mission.copy());
        t.putLong("nextBoard", nextBoardTime);
        t.putString("lastTemplate", lastTemplate);
        t.putLong("trainCd", trainCooldown);
        t.putInt("nukeninKills", nukeninKills);
        t.putInt("defenseWins", defenseWins);
        t.putInt("specialDone", specialDone);
        t.putInt("extState", extState);
        t.putInt("extKills", extKills);
        t.putInt("revoltState", revoltState);
        t.putInt("revoltKills", revoltKills);
        t.putBoolean("duel", duelActive);
        return t;
    }

    public static PlayerProfile load(CompoundTag t) {
        PlayerProfile p = new PlayerProfile();
        p.clanId = t.getString("clan");
        p.rank = t.getInt("rank");
        p.missionsDone = t.getInt("missionsDone");
        p.techPoints = t.getInt("techPoints");
        p.repKonoha = t.getInt("repKonoha");
        p.repClan = t.getInt("repClan");
        p.fame = t.getInt("fame");
        p.traitor = t.getBoolean("traitor");
        read(t.getList("achievements", Tag.TAG_STRING), p.achievements);
        read(t.getList("techs", Tag.TAG_STRING), p.techs);
        read(t.getList("hostile", Tag.TAG_STRING), p.hostileClans);
        p.mission = t.getCompound("mission");
        p.nextBoardTime = t.getLong("nextBoard");
        p.lastTemplate = t.getString("lastTemplate");
        p.trainCooldown = t.getLong("trainCd");
        p.nukeninKills = t.getInt("nukeninKills");
        p.defenseWins = t.getInt("defenseWins");
        p.specialDone = t.getInt("specialDone");
        p.extState = t.getInt("extState");
        p.extKills = t.getInt("extKills");
        p.revoltState = t.getInt("revoltState");
        p.revoltKills = t.getInt("revoltKills");
        p.duelActive = t.getBoolean("duel");
        return p;
    }

    private static ListTag strings(Set<String> s) {
        ListTag l = new ListTag();
        for (String x : s) l.add(StringTag.valueOf(x));
        return l;
    }

    private static void read(ListTag l, Set<String> out) {
        for (int i = 0; i < l.size(); i++) out.add(l.getString(i));
    }
}
