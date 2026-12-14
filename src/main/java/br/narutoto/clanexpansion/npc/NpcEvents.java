package br.narutoto.clanexpansion.npc;

import br.narutoto.clanexpansion.ClanConfig;
import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.clan.ClanService;
import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.mission.KillTracker;
import br.narutoto.clanexpansion.mission.MissionManager;
import br.narutoto.clanexpansion.npc.goals.KonohaLoyalGoal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

/** Eventos do Forge ligados aos NPCs de cla (entrada no mundo, interacao, dano e morte). */
public class NpcEvents {

    @SubscribeEvent
    public void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || !(e.getEntity() instanceof Mob m)) return;
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        var tag = m.getPersistentData();
        // entidades temporarias do addon (missoes/eventos/cacadores) expiram mesmo apos reiniciar o servidor
        if (tag.contains("ce_expire") && level.getGameTime() > tag.getLong("ce_expire")) {
            e.setCanceled(true);
            return;
        }
        if (tag.contains("ce_follow")) {
            // seguidores nao sobrevivem a reinicios: voltam ao bairro
            ClanFollowFix.clearIfOffline(m, level);
        }
        Clan clan = ClanRelations.clanOf(m);
        if (clan != null) {
            NpcManager.applyAi(m, clan);
        } else if (NarutoBridge.isKonohaNinja(m)
                && m.goalSelector.getAvailableGoals().stream().noneMatch(w -> w.getGoal() instanceof KonohaLoyalGoal)) {
            m.targetSelector.addGoal(2, new KonohaLoyalGoal(m));
        }
    }

    /** Interagir com NPCs do addon abre a conversa do cla (e substitui a interacao original). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (e.getLevel().isClientSide() || e.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getTarget() instanceof Mob m)) return;
        if (!ClanRelations.isAddonNpc(m)) return;
        Clan c = ClanRelations.clanOf(m);
        if (c == null) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        Dialogue.talk(p, m, c);
    }

    @SubscribeEvent
    public void onHurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide()) return;
        Entity src = e.getSource().getEntity();
        // Jutsus/ataques de um jogador nunca ferem membros do proprio cla (inclusive dano em area).
        if (src instanceof ServerPlayer attacker) {
            PlayerProfile attackerProfile = ClanService.profile(attacker);
            Clan attackerClan = attackerProfile.clan();
            boolean activeLeaderDuel = victim instanceof Mob duelMob
                    && attacker.getUUID().toString().equals(duelMob.getPersistentData().getString("ce_duel"));
            if (!activeLeaderDuel && attackerClan != null && ClanRelations.clanOf(victim) == attackerClan) {
                e.setCanceled(true);
                return;
            }
        }
        // 1) membros de cla atacados chamam o cla inteiro para defender
        Clan vc = ClanRelations.clanOf(victim);
        if (vc != null && src instanceof LivingEntity attacker && attacker != victim && ClanRelations.clanOf(attacker) != vc) {
            List<Mob> allies = victim.level().getEntitiesOfClass(Mob.class, victim.getBoundingBox().inflate(24, 8, 24),
                    m -> m != victim && ClanRelations.clanOf(m) == vc && ClanRelations.isAddonNpc(m));
            for (Mob m : allies) if (m.getTarget() == null) m.setTarget(attacker);
        }
        // 2) seguidores atacam o alvo do lider e o treino conta dano
        if (src instanceof ServerPlayer p && victim != p) {
            String me = p.getUUID().toString();
            for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(30),
                    f -> me.equals(f.getPersistentData().getString("ce_follow")))) {
                if (m != victim && m.getTarget() == null) m.setTarget(victim);
            }
            if (!(victim instanceof ServerPlayer) && !ClanRelations.isAddonNpc(victim)) MissionManager.onDamage(p, e.getAmount());
        }
        // 3) quem protege o lider: seguidores reagem a ataques contra ele
        if (victim instanceof ServerPlayer vp && src instanceof LivingEntity att) {
            String me = vp.getUUID().toString();
            for (Mob m : vp.level().getEntitiesOfClass(Mob.class, vp.getBoundingBox().inflate(30),
                    f -> me.equals(f.getPersistentData().getString("ce_follow")))) {
                if (m != att && m.getTarget() == null) m.setTarget(att);
            }
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        Entity killer = e.getSource().getEntity();
        // Recompensa individual por cada invasor morto; o marcador fica na entidade e evita farms duplicados.
        if (dead instanceof Mob mob && mob.getPersistentData().getBoolean("ce_invader")
                && !mob.getPersistentData().getBoolean("ce_invader_rewarded") && killer instanceof ServerPlayer player) {
            mob.getPersistentData().putBoolean("ce_invader_rewarded", true);
            ClanService.addFame(player, 50);
            ClanService.addRepClan(player, 100);
        }
        KillTracker.onDeath(dead, e.getSource());
        if (e.getEntity() instanceof ServerPlayer p) {
            PlayerProfile pr = ClanService.profile(p);
            pr.duelActive = false;
            Dialogue.clear(p.getUUID());
            ClanService.dirty(p);
        }
    }
    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.getPersistentData().contains("ce_duel_return_dim")) {
            br.narutoto.clanexpansion.clan.Succession.returnFromArena(p);
        }
    }

}
