package br.narutoto.clanexpansion.mission;

import br.narutoto.clanexpansion.clan.Achievements;
import br.narutoto.clanexpansion.clan.ClanService;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.npc.Dialogue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Ticks por jogador (a cada segundo) para missoes, treino, duelo e perseguicao da revolta. */
public class MissionEvents {

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 != 0) return;
        MissionManager.tick(p);
        Dialogue.tickTraining(p);
        PlayerProfile pr = ClanService.profile(p);
        if (pr.duelActive) {
            String me = p.getUUID().toString();
            boolean any = !p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(64),
                    m -> me.equals(m.getPersistentData().getString("ce_duel")) && m.isAlive()).isEmpty();
            if (!any) { pr.duelActive = false; ClanService.dirty(p); }
        }
        if (p.tickCount % 600 == 0) SpecialMissions.revoltTick(p);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ClanService.profile(p);
        Achievements.check(p);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Dialogue.clear(p.getUUID());
    }
}
