package br.narutoto.clanexpansion.command;

import br.narutoto.clanexpansion.clan.*;
import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.District;
import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.event.ClanEvents;
import br.narutoto.clanexpansion.mission.MissionManager;
import br.narutoto.clanexpansion.mission.SpecialMissions;
import br.narutoto.clanexpansion.npc.ClanRelations;
import br.narutoto.clanexpansion.npc.Dialogue;
import br.narutoto.clanexpansion.npc.NpcManager;
import br.narutoto.clanexpansion.world.DistrictGenerator;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.function.Consumer;

/** /clan ..., /clan missão ..., /missão lider:Revolta contra a vila e comandos de administrador. */
public class ClanCommands {

    private interface Action { void run(ServerPlayer p) throws CommandSyntaxException; }

    private static int run(CommandContext<CommandSourceStack> c, Consumer<ServerPlayer> a) throws CommandSyntaxException {
        a.accept(c.getSource().getPlayerOrException());
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> lit(String n) { return Commands.literal(n); }

    private static LiteralArgumentBuilder<CommandSourceStack> special(String name) {
        return lit(name)
                .executes(c -> run(c, SpecialMissions::offerExtermination))
                .then(lit("aceitar").executes(c -> run(c, SpecialMissions::acceptExtermination)))
                .then(lit("recusar").executes(c -> run(c, SpecialMissions::refuseExtermination)))
                .then(lit("abandonar").executes(c -> run(c, SpecialMissions::abandonExtermination)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> revolt(String name) {
        return lit(name).then(Commands.argument("tipo", StringArgumentType.greedyString())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(new String[]{"lider:Revolta contra a vila"}, b))
                .executes(c -> {
                    SpecialMissions.startRevolt(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "tipo"));
                    return 1;
                }));
    }

    @SubscribeEvent
    public void register(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();

        LiteralArgumentBuilder<CommandSourceStack> clan = lit("clan")
                .executes(c -> run(c, ClanCommands::help))
                .then(lit("status").executes(c -> run(c, ClanCommands::status)))
                .then(lit("reputacao").executes(c -> run(c, ClanCommands::status)))
                .then(lit("missoes").executes(c -> run(c, MissionManager::openBoard)))
                .then(lit("aceitar").then(Commands.argument("n", IntegerArgumentType.integer(1, 3))
                        .executes(c -> { MissionManager.accept(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "n")); return 1; })))
                .then(lit("entregar").executes(c -> run(c, MissionManager::turnIn)))
                .then(lit("abandonar").executes(c -> run(c, MissionManager::abandon)))
                .then(lit("promocao").executes(c -> run(c, Promotion::request)))
                .then(lit("tecnicas").executes(c -> run(c, Techniques::list)))
                .then(lit("tecnica").then(Commands.argument("id", StringArgumentType.word())
                        .executes(c -> { Techniques.unlock(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "id")); return 1; })))
                .then(lit("treinar").executes(c -> run(c, Dialogue::startTraining)))
                .then(lit("conquistas").executes(c -> run(c, Achievements::list)))
                .then(lit("candidatar").executes(c -> run(c, Succession::candidate)))
                .then(lit("desafiar").executes(c -> run(c, Succession::challenge)))
                .then(lit("assumir").executes(c -> run(c, Succession::claim)))
                .then(lit("abdicar").executes(c -> run(c, Succession::abdicate)))
                .then(lit("mediar").executes(c -> run(c, p -> {
                    if (!ClanEvents.mediate(p)) ClanService.tell(p, "Nao ha conflito para mediar aqui.", ChatFormatting.GRAY);
                })))
                .then(special("missão"))
                .then(special("missao"))
                .then(lit("lider")
                        .then(lit("convocar").executes(c -> run(c, SpecialMissions::convoke)))
                        .then(lit("dispensar").executes(c -> run(c, SpecialMissions::dismiss)))
                        .then(lit("paz").executes(c -> run(c, SpecialMissions::makePeace)))
                        .then(lit("defesa").executes(c -> run(c, ClanCommands::defense))))
                .then(admin());
        d.register(clan);
        d.register(revolt("missão"));
        d.register(revolt("missao"));
    }

    // ---------------- administrador ----------------

    private static LiteralArgumentBuilder<CommandSourceStack> admin() {
        return lit("admin").requires(s -> s.hasPermission(2))
                .then(lit("setclan").then(Commands.argument("jogador", EntityArgument.player())
                        .then(Commands.argument("clan", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(new String[]{"uchiha", "uzumaki", "hyuga", "nara"}, b))
                                .executes(c -> {
                                    ServerPlayer t = EntityArgument.getPlayer(c, "jogador");
                                    Clan cl = Clan.byId(StringArgumentType.getString(c, "clan").toLowerCase());
                                    if (cl == null) { c.getSource().sendFailure(Component.literal("Cla invalido.")); return 0; }
                                    ClanService.profile(t).clanId = cl.id;
                                    ClanService.dirty(t);
                                    c.getSource().sendSuccess(() -> Component.literal(t.getName().getString() + " agora e do cla " + cl.display), true);
                                    return 1;
                                }))))
                .then(lit("setrank").then(Commands.argument("jogador", EntityArgument.player())
                        .then(Commands.argument("rank", IntegerArgumentType.integer(0, 4)).executes(c -> {
                            ServerPlayer t = EntityArgument.getPlayer(c, "jogador");
                            PlayerProfile pr = ClanService.profile(t);
                            pr.rank = IntegerArgumentType.getInteger(c, "rank");
                            Clan cl = pr.clan();
                            if (cl != null && pr.rank == 4) ClanService.data(t).setLeader(cl, "player:" + t.getUUID(), t.getName().getString());
                            ClanService.dirty(t);
                            c.getSource().sendSuccess(() -> Component.literal("Rank do cla definido."), true);
                            return 1;
                        }))))
                .then(lit("pontos").then(Commands.argument("jogador", EntityArgument.player())
                        .then(Commands.argument("valor", IntegerArgumentType.integer(0, 1000)).executes(c -> {
                            ServerPlayer t = EntityArgument.getPlayer(c, "jogador");
                            ClanService.profile(t).techPoints += IntegerArgumentType.getInteger(c, "valor");
                            ClanService.dirty(t);
                            return 1;
                        }))))
                .then(lit("rep").then(Commands.argument("jogador", EntityArgument.player())
                        .then(Commands.argument("tipo", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(new String[]{"konoha", "clan", "fama"}, b))
                                .then(Commands.argument("valor", IntegerArgumentType.integer(-1000, 1000)).executes(c -> {
                                    ServerPlayer t = EntityArgument.getPlayer(c, "jogador");
                                    int v = IntegerArgumentType.getInteger(c, "valor");
                                    switch (StringArgumentType.getString(c, "tipo")) {
                                        case "konoha" -> ClanService.addRepKonoha(t, v);
                                        case "clan" -> ClanService.addRepClan(t, v);
                                        default -> ClanService.addFame(t, v);
                                    }
                                    return 1;
                                })))))
                .then(lit("resetar").then(Commands.argument("jogador", EntityArgument.player()).executes(c -> {
                    ServerPlayer t = EntityArgument.getPlayer(c, "jogador");
                    ClanSavedData data = ClanService.data(t);
                    data.profiles.put(t.getUUID(), new PlayerProfile());
                    data.rebelClans.removeIf(id -> data.leaderOf(Clan.byId(id)).equals("player:" + t.getUUID()));
                    data.leaders.values().removeIf(v -> v.equals("player:" + t.getUUID()));
                    data.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("Perfil de cla resetado."), true);
                    return 1;
                })))
                .then(lit("gerar").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    ClanSavedData data = ClanService.data(p);
                    int n = 0;
                    for (District dist : data.districts.values()) {
                        if (dist.built) continue;
                        ServerLevel lv = DistrictGenerator.level(p.server, dist);
                        if (lv == null || !DistrictGenerator.playerNear(lv, dist)) continue;
                        DistrictGenerator.buildAllNow(lv, dist);
                        if (dist.built) NpcManager.populate(lv, dist, data);
                        n++;
                    }
                    int total = n;
                    data.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal(total + " bairro(s) gerado(s) agora."), true);
                    return 1;
                }))
                .then(lit("evento").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    boolean ok = ClanEvents.forceStart(p.server, p);
                    if (!ok) c.getSource().sendFailure(Component.literal("Nenhum bairro pronto por perto."));
                    return ok ? 1 : 0;
                }))
                .then(lit("bairros").executes(c -> {
                    ClanSavedData data = ClanSavedData.get(c.getSource().getServer());
                    for (District dist : data.districts.values()) {
                        c.getSource().sendSuccess(() -> Component.literal(dist.clan.display + " @ " + dist.x + "," + dist.z + " (" + (dist.built ? "pronto" : "etapa " + dist.stage) + ")"), false);
                    }
                    return data.districts.size();
                }));
    }

    // ---------------- acoes ----------------

    private static void help(ServerPlayer p) {
        ClanService.tell(p, "/clan status | missoes | entregar | abandonar | promocao | tecnicas | treinar | conquistas | candidatar | desafiar | assumir | abdicar | mediar", ChatFormatting.AQUA);
        ClanService.tell(p, "/clan missão (Jounin: extermínio do proprio cla) | /missão lider:Revolta contra a vila | /clan lider convocar|dispensar|defesa|paz", ChatFormatting.AQUA);
    }

    private static void status(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        ClanSavedData d = ClanService.data(p);
        p.sendSystemMessage(Component.literal("=== Perfil de cla ===").withStyle(ChatFormatting.GOLD));
        if (c == null) { ClanService.tell(p, "Voce nao pertence a nenhum cla do NarutoTo.", ChatFormatting.GRAY); }
        else {
            ClanService.tell(p, "Cla: " + c.display + " | Rank do cla: " + ClanRank.of(pr.rank).display + (d.leaderOf(c).equals("player:" + p.getUUID()) ? " (lider atual)" : ""), c.color);
            ClanService.tell(p, "Lider atual: " + (d.leaderNames.getOrDefault(c.id, "vago")) + " | Missoes: " + pr.missionsDone + " | Pontos de tecnica: " + pr.techPoints, ChatFormatting.WHITE);
            ClanService.tell(p, "Reputacao do cla: " + pr.repClan + " (" + ClanService.repTitle(pr.repClan) + ")" + (pr.traitor ? " - TRAIDOR" : ""), ChatFormatting.WHITE);
        }
        ClanService.tell(p, "Reputacao com Konoha: " + pr.repKonoha + " (" + ClanService.repTitle(pr.repKonoha) + ")", ChatFormatting.WHITE);
        ClanService.tell(p, "Fama mundial: " + pr.fame + " (" + ClanService.fameTitle(pr.fame) + ")", ChatFormatting.WHITE);
        String[] tiers = {"Sem rank", "Genin", "Chunin", "Jounin", "Kage"};
        ClanService.tell(p, "Rank ninja (NarutoTo): " + tiers[NarutoBridge.rankTier(p)] + " | Conquistas: " + pr.achievements.size() + " | Tecnicas: " + pr.techs.size(), ChatFormatting.WHITE);
        if (pr.extState == 2) ClanService.tell(p, "Extermínio: " + pr.extKills + "/" + SpecialMissions.EXT_TARGET, ChatFormatting.RED);
        if (pr.revoltState == 1) ClanService.tell(p, "Revolta: " + pr.revoltKills + "/" + SpecialMissions.REVOLT_TARGET, ChatFormatting.RED);
        if (pr.hasMission()) MissionManager.status(p);
    }

    private static void defense(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null || !pr.isLeader()) { ClanService.tell(p, "Apenas o lider organiza a defesa.", ChatFormatting.RED); return; }
        ClanSavedData d = ClanService.data(p);
        District dist = d.districtOf(c, p.level().dimension().location().toString());
        if (dist == null) { ClanService.tell(p, "Nao ha bairro do seu cla neste mundo.", ChatFormatting.RED); return; }
        int n = 0;
        for (Mob m : NpcManager.membersOf(p.serverLevel(), dist)) {
            if (ClanRelations.roleOf(m) == br.narutoto.clanexpansion.npc.Role.LIDER) continue;
            var g = dist.gatePost(n % 2);
            m.getNavigation().moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 1.2);
            n++;
        }
        ClanService.tell(p, "Defesa organizada: " + n + " membros assumiram posicao nos portoes do bairro.", ChatFormatting.GOLD);
    }
}
