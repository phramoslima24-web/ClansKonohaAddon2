package br.narutoto.clanexpansion.mission;

import br.narutoto.clanexpansion.clan.Achievements;
import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.clan.ClanService;
import br.narutoto.clanexpansion.clan.Succession;
import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.npc.ClanRelations;
import br.narutoto.clanexpansion.npc.Role;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.UUID;

/** Centraliza as consequencias de uma morte: reputacao, extermino, revolta, missoes e sucessao. */
public final class KillTracker {
    private KillTracker() {}

    /** Jogador que merece o credito: o atacante ou o dono de um seguidor. */
    public static ServerPlayer credited(LivingEntity victim, DamageSource src) {
        Entity a = src.getEntity();
        if (a instanceof ServerPlayer sp) return sp;
        if (a instanceof Mob m) {
            String f = m.getPersistentData().getString("ce_follow");
            if (!f.isEmpty() && m.level().getServer() != null) {
                try { return m.level().getServer().getPlayerList().getPlayer(UUID.fromString(f)); } catch (IllegalArgumentException ignored) { }
            }
        }
        return null;
    }

    public static void onDeath(LivingEntity victim, DamageSource src) {
        if (victim.level().isClientSide) return;
        ServerPlayer p = credited(victim, src);
        Clan vc = ClanRelations.clanOf(victim);
        boolean addon = ClanRelations.isAddonNpc(victim);
        // lider NPC morreu (qualquer causa): sucessao
        if (addon && victim instanceof Mob m && ClanRelations.roleOf(m) == Role.LIDER && vc != null) {
            Succession.npcLeaderDied(m, vc, p);
        }
        if (p == null || victim == p) return;
        PlayerProfile pr = ClanService.profile(p);
        if (vc != null) {
            if (pr.clan() == vc) {
                if (pr.extState == 2) SpecialMissions.onClanMemberKilled(p, pr, vc);
                else if (addon && !pr.hostileClans.contains(vc.id)) ClanService.addRepClan(p, -25);
            }
        } else if (NarutoBridge.isKonohaNinja(victim)) {
            SpecialMissions.onKonohaNinjaKilled(p, pr);
        } else if (NarutoBridge.isMissingNinEntity(victim)) {
            pr.nukeninKills++;
            ClanService.addRepKonoha(p, 3);
            ClanService.addFame(p, 2);
        }
        MissionManager.onKill(p, victim);
        Achievements.check(p);
    }
}
