package br.narutoto.clanexpansion.npc;

import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.clan.ClanRank;
import br.narutoto.clanexpansion.clan.ClanService;
import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.PlayerProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Conversa com NPCs de cla: as falas dependem de cla, rank, reputacoes, fama e traicao. */
public final class Dialogue {
    private static final Map<UUID, Long> TRAINING_END = new ConcurrentHashMap<>();
    private static final Map<UUID, Mob> TRAINING_NPC = new ConcurrentHashMap<>();

    private Dialogue() {}

    private static void say(ServerPlayer p, Mob npc, String text, Clan c) {
        String name = npc.hasCustomName() ? npc.getCustomName().getString() : "Ninja";
        p.sendSystemMessage(Component.literal("<" + name + "> " + text).withStyle(c.color));
    }

    public static void talk(ServerPlayer p, Mob npc, Clan npcClan) {
        PlayerProfile pr = ClanService.profile(p);
        ClanSavedData data = ClanService.data(p);
        Role role = ClanRelations.roleOf(npc);
        // 1) hostilidade persistente / traicao
        if (pr.hostileClans.contains(npcClan.id) || (pr.clan() == npcClan && pr.traitor)) {
            say(p, npc, pr.fame >= 400 ? "Voce! O destruidor do nosso cla! Nao vai escapar!" : "Traidor! Voce ousa mostrar o rosto aqui?", npcClan);
            npc.setTarget(p);
            return;
        }
        // 2) outro cla: reage a fama e a Konoha
        if (pr.clan() != npcClan) {
            if (pr.extState == 3 && pr.fame >= 300) say(p, npc, "Dizem que voce exterminou o seu proprio cla... Mantenha distancia.", npcClan);
            else if (pr.revoltState >= 1 || pr.repKonoha <= -300) say(p, npc, "Voce e procurado por Konoha. Nao quero problemas.", npcClan);
            else if (pr.fame >= 400) say(p, npc, "Seu nome e conhecido ate aqui. E uma honra.", npcClan);
            else if (pr.repKonoha >= 300) say(p, npc, "Os ninjas da Folha falam bem de voce.", npcClan);
            else say(p, npc, "Bem-vindo ao bairro " + npcClan.display + ". Respeite nossas tradicoes.", npcClan);
            return;
        }
        // 3) mesmo cla
        String titulo = ClanService.repTitle(pr.repClan);
        if (role == Role.LIDER) {
            say(p, npc, switch (titulo) {
                case "Honrado" -> "Meu orgulho, " + ClanRank.of(pr.rank).display + ". O cla confia em voce.";
                case "Respeitado" -> "Bom ver voce, " + ClanRank.of(pr.rank).display + ". O que o cla precisa de voce hoje?";
                case "Aceito" -> "Fale, jovem " + ClanRank.of(pr.rank).display + ".";
                default -> "Voce ainda precisa provar seu valor ao cla.";
            }, npcClan);
            menu(p, pr);
        } else if (role == Role.GUARDA) {
            say(p, npc, pr.fame >= 150 ? "Ninguem passa por aqui sem a sua permissao, " + ClanRank.of(pr.rank).display + "." : "Siga em frente, membro do cla.", npcClan);
        } else {
            say(p, npc, switch (titulo) {
                case "Honrado", "Respeitado" -> "E uma honra, " + ClanRank.of(pr.rank).display + ". Quer treinar comigo?";
                case "Aceito" -> "Ola. O lider tem missoes para quem as merece.";
                default -> "Ando de olho em voce.";
            }, npcClan);
            if (role == Role.MEMBRO || role == Role.SUBCHEFE || role == Role.SUBCHEFE_2 || role == Role.SUBCHEFE_3) {
                p.sendSystemMessage(ClanService.button("Treinar", "/clan treinar", ChatFormatting.AQUA));
            }
        }
    }

    private static void menu(ServerPlayer p, PlayerProfile pr) {
        var l1 = Component.literal("");
        l1.append(ClanService.button("Missoes", "/clan missoes", ChatFormatting.GREEN)).append(Component.literal(" "))
                .append(ClanService.button("Entregar", "/clan entregar", ChatFormatting.GREEN)).append(Component.literal(" "))
                .append(ClanService.button("Promocao", "/clan promocao", ChatFormatting.GOLD)).append(Component.literal(" "))
                .append(ClanService.button("Tecnicas", "/clan tecnicas", ChatFormatting.AQUA));
        p.sendSystemMessage(l1);
        var l2 = Component.literal("");
        l2.append(ClanService.button("Status", "/clan status", ChatFormatting.GRAY)).append(Component.literal(" "))
                .append(ClanService.button("Candidatar-se a lider", "/clan candidatar", ChatFormatting.YELLOW)).append(Component.literal(" "))
                .append(ClanService.button("Desafiar lider", "/clan desafiar", ChatFormatting.RED));
        p.sendSystemMessage(l2);
    }

    // ---------- treinamento ----------

    public static void startTraining(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null || pr.traitor) { ClanService.tell(p, "Ninguem do cla treina voce agora.", ChatFormatting.RED); return; }
        long now = p.serverLevel().getGameTime();
        if (now < pr.trainCooldown) { ClanService.tell(p, "Voce esta cansado. Volte em " + ((pr.trainCooldown - now) / 20 + 1) + "s.", ChatFormatting.YELLOW); return; }
        var list = p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(8),
                m -> ClanRelations.clanOf(m) == c && ClanRelations.isAddonNpc(m) && ClanRelations.roleOf(m) != Role.GUARDA);
        if (list.isEmpty()) { ClanService.tell(p, "Aproxime-se de um membro do seu cla para treinar.", ChatFormatting.YELLOW); return; }
        TRAINING_END.put(p.getUUID(), now + 400);
        TRAINING_NPC.put(p.getUUID(), list.get(0));
        ClanService.tell(p, "Treinamento iniciado: permaneça perto do instrutor por 20 segundos.", ChatFormatting.AQUA);
    }

    /** Chamado a cada 20 ticks para jogadores em treino. */
    public static void tickTraining(ServerPlayer p) {
        Long end = TRAINING_END.get(p.getUUID());
        if (end == null) return;
        Mob npc = TRAINING_NPC.get(p.getUUID());
        if (npc == null || !npc.isAlive() || npc.distanceToSqr(p) > 100) {
            TRAINING_END.remove(p.getUUID()); TRAINING_NPC.remove(p.getUUID());
            ClanService.tell(p, "Treinamento interrompido.", ChatFormatting.RED);
            return;
        }
        npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        long now = p.serverLevel().getGameTime();
        if (now >= end) {
            TRAINING_END.remove(p.getUUID()); TRAINING_NPC.remove(p.getUUID());
            PlayerProfile pr = ClanService.profile(p);
            pr.techPoints += 1;
            pr.trainCooldown = now + 3600;
            ClanService.addRepClan(p, 2);
            ClanService.tell(p, "Treinamento concluido! +1 ponto de tecnica.", ChatFormatting.GREEN);
        } else {
            p.displayClientMessage(Component.literal("Treinando... " + (end - now) / 20 + "s").withStyle(ChatFormatting.AQUA), true);
        }
    }

    public static void clear(UUID id) { TRAINING_END.remove(id); TRAINING_NPC.remove(id); }
}
