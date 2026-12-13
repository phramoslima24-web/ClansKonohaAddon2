package br.narutoto.clanexpansion.clan;

import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.data.PlayerProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;

/** Promocoes de Recruta ate Subchefe 3 (o cargo de Lider tem regras proprias em Succession). */
public final class Promotion {
    private Promotion() {}

    private static final int[] MISSIONS = {5, 12, 25};
    private static final int[] REP = {50, 150, 300};
    private static final int[] TIER = {0, 2, 2};

    public static String requirement(ServerPlayer p, PlayerProfile pr) {
        if (pr.rank >= 3) return null;
        int i = pr.rank;
        StringBuilder sb = new StringBuilder();
        if (pr.missionsDone < MISSIONS[i]) sb.append("missoes ").append(pr.missionsDone).append("/").append(MISSIONS[i]).append("  ");
        if (pr.repClan < REP[i]) sb.append("reputacao do cla ").append(pr.repClan).append("/").append(REP[i]).append("  ");
        if (NarutoBridge.rankTier(p) < TIER[i]) sb.append("rank ninja Chunin ou superior  ");
        return sb.toString().trim();
    }

    public static void request(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null) { ClanService.tell(p, "Voce nao pertence a um cla.", ChatFormatting.RED); return; }
        if (pr.traitor) { ClanService.tell(p, "Traidores nao sao promovidos.", ChatFormatting.RED); return; }
        if (pr.rank >= 4) { ClanService.tell(p, "Voce ja e o lider.", ChatFormatting.YELLOW); return; }
        if (pr.rank == 3) {
            ClanService.tell(p, "Voce e Subchefe 3. Para liderar, use /clan candidatar (eleicao/reconhecimento) ou /clan desafiar.", ChatFormatting.YELLOW);
            return;
        }
        String req = requirement(p, pr);
        if (req != null && !req.isEmpty()) { ClanService.tell(p, "Ainda nao: falta " + req, ChatFormatting.YELLOW); return; }
        pr.rank++;
        ClanService.dirty(p);
        ClanService.tell(p, "Promocao! Voce agora e " + ClanRank.of(pr.rank).display + " do cla " + c.display + ".", c.color);
        br.narutoto.clanexpansion.clan.Achievements.check(p);
    }
}
