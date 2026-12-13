package br.narutoto.clanexpansion.npc;

import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.event.ClanEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

/** Regras de quem e inimigo de quem (jogadores hostis, guerras, revolta, monstros, nukenins). */
public final class ClanRelations {
    private ClanRelations() {}

    /** Cla de uma entidade: NPC do addon (tag ce_clan) ou NPC original do NarutoTo que representa um cla. */
    public static Clan clanOf(Entity e) {
        CompoundTag t = e.getPersistentData();
        if (t.contains("ce_clan")) return Clan.byId(t.getString("ce_clan"));
        String id = NarutoBridge.typeId(e);
        if (id.isEmpty()) return null;
        for (Clan c : Clan.values()) if (c.isOriginalType(id)) return c;
        return null;
    }

    public static boolean isAddonNpc(Entity e) { return e.getPersistentData().contains("ce_clan"); }

    public static Role roleOf(Entity e) { return Role.of(e.getPersistentData().getInt("ce_role")); }

    public static boolean isEnemy(Mob mob, Clan clan, LivingEntity e) {
        if (e == mob || !e.isAlive()) return false;
        if (e instanceof ServerPlayer p) {
            if (p.isCreative() || p.isSpectator()) return false;
            ClanSavedData data = ClanSavedData.get(p.server);
            PlayerProfile pr = data.profiles.get(p.getUUID());
            if (pr != null && pr.hostileClans.contains(clan.id)) return true;
            CompoundTag t = mob.getPersistentData();
            if (t.getBoolean("ce_tournament") && mob.distanceToSqr(p) < 144) return true;
            return t.contains("ce_duel") && t.getString("ce_duel").equals(p.getUUID().toString());
        }
        if (e instanceof Mob other) {
            Clan oc = clanOf(other);
            if (oc != null) return oc != clan && ClanEvents.atWar(clan, oc);
            if (NarutoBridge.isKonohaNinja(other)) {
                return mob.level().getServer() != null && ClanSavedData.get(mob.level().getServer()).rebelClans.contains(clan.id);
            }
            if (NarutoBridge.isMissingNinEntity(other)) return true;
        }
        return e instanceof Enemy;
    }
}
