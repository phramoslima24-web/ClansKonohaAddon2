package br.narutoto.clanexpansion.clan;

import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.npc.ClanRelations;
import br.narutoto.clanexpansion.npc.Role;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/** Utilidades comuns: perfil do jogador, reputacao, mensagens e botoes clicaveis. */
public final class ClanService {
    private ClanService() {}

    public static ClanSavedData data(ServerPlayer p) { return ClanSavedData.get(p.server); }

    /** Perfil do jogador; detecta o cla pelo advancement do NarutoTo na primeira vez. */
    public static PlayerProfile profile(ServerPlayer p) {
        ClanSavedData d = data(p);
        PlayerProfile pr = d.profile(p.getUUID());
        if (pr.clanId.isEmpty()) {
            for (Clan c : Clan.values()) {
                if (NarutoBridge.hasAdvancement(p, c.advancement)) {
                    pr.clanId = c.id;
                    d.setDirty();
                    break;
                }
            }
        }
        return pr;
    }

    public static void dirty(ServerPlayer p) { data(p).setDirty(); }

    public static void addRepKonoha(ServerPlayer p, int delta) {
        PlayerProfile pr = profile(p);
        pr.repKonoha = PlayerProfile.clamp(pr.repKonoha + delta);
        dirty(p);
        if (delta != 0) p.displayClientMessage(Component.literal("Reputacao com Konoha " + signed(delta) + " (" + pr.repKonoha + ")").withStyle(delta > 0 ? ChatFormatting.GREEN : ChatFormatting.RED), true);
    }

    public static void addRepClan(ServerPlayer p, int delta) {
        PlayerProfile pr = profile(p);
        pr.repClan = PlayerProfile.clamp(pr.repClan + delta);
        // trair o cla: reputacao muito baixa torna o jogador hostil ao proprio cla
        Clan c = pr.clan();
        if (c != null && pr.repClan <= -500 && !pr.hostileClans.contains(c.id)) {
            pr.hostileClans.add(c.id);
            pr.traitor = true;
            p.sendSystemMessage(Component.literal("O clã " + c.display + " agora ve voce como traidor!").withStyle(ChatFormatting.DARK_RED));
        }
        dirty(p);
        if (delta != 0) p.displayClientMessage(Component.literal("Reputacao com o cla " + signed(delta) + " (" + pr.repClan + ")").withStyle(delta > 0 ? ChatFormatting.GREEN : ChatFormatting.RED), true);
    }

    public static void addFame(ServerPlayer p, int delta) {
        PlayerProfile pr = profile(p);
        pr.fame = Math.max(0, pr.fame + delta);
        dirty(p);
        if (delta != 0) p.displayClientMessage(Component.literal("Fama mundial " + signed(delta) + " (" + pr.fame + ")").withStyle(ChatFormatting.GOLD), true);
    }

    public static String signed(int v) { return v >= 0 ? "+" + v : String.valueOf(v); }

    public static String repTitle(int rep) {
        if (rep >= 500) return "Honrado";
        if (rep >= 200) return "Respeitado";
        if (rep >= 0) return "Aceito";
        if (rep > -200) return "Desconfiado";
        if (rep > -500) return "Desprezado";
        return "Traidor";
    }

    public static String fameTitle(int fame) {
        if (fame >= 800) return "Lenda do mundo ninja";
        if (fame >= 400) return "Famoso";
        if (fame >= 150) return "Conhecido";
        if (fame >= 40) return "Promissor";
        return "Desconhecido";
    }

    public static MutableComponent button(String label, String command, ChatFormatting color) {
        return Component.literal("[" + label + "]").withStyle(Style.EMPTY.withColor(color).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }

    public static void tell(ServerPlayer p, String msg, ChatFormatting color) {
        p.sendSystemMessage(Component.literal(msg).withStyle(color));
    }

    /** Lider do cla do jogador (NPC) por perto, ou o proprio jogador se for o lider. */
    public static boolean nearLeader(ServerPlayer p, PlayerProfile pr) {
        Clan c = pr.clan();
        if (c == null) return false;
        if (pr.isLeader() && data(p).leaderOf(c).equals("player:" + p.getUUID())) return true;
        return !p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(12, 6, 12),
                m -> ClanRelations.clanOf(m) == c && ClanRelations.isAddonNpc(m) && ClanRelations.roleOf(m) == Role.LIDER).isEmpty();
    }
}
