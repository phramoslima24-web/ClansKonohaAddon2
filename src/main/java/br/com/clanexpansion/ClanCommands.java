package br.com.clanexpansion;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=ClanExpansion.MOD_ID,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class ClanCommands {
    private ClanCommands() {}
    @SubscribeEvent public static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("clan")
            .then(Commands.literal("ajuda").executes(c->{help(c.getSource());return Command.SINGLE_SUCCESS;}))
            .then(Commands.literal("status").executes(c->status(c.getSource())))
            .then(Commands.literal("contrato").executes(c->contract(c.getSource())))
            .then(Commands.literal("missao").executes(c->offerPurge(c.getSource()))
                .then(Commands.literal("aceitar").executes(c->accept(c.getSource())))
                .then(Commands.literal("recusar").executes(c->decline(c.getSource()))))
            .then(Commands.literal("promover").executes(c->promote(c.getSource())))
            .then(Commands.literal("lider").executes(c->becomeLeader(c.getSource())))
            .then(Commands.literal("convocar").executes(c->{ServerPlayer p=c.getSource().getPlayerOrException();ClanWorldSystem.callMembers(p);return Command.SINGLE_SUCCESS;}))
            .then(Commands.literal("tecnica").executes(c->{ClanTechniques.list(c.getSource().getPlayerOrException());return Command.SINGLE_SUCCESS;})
                .then(Commands.literal("desbloquear").then(Commands.argument("nome", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c->{ServerPlayer p=c.getSource().getPlayerOrException();String n=com.mojang.brigadier.arguments.StringArgumentType.getString(c,"nome");boolean ok=ClanTechniques.unlock(p,n);p.sendSystemMessage(Component.literal(ok?"Técnica desbloqueada!":"Não foi possível desbloquear: clã incorreto, nome inválido ou missões insuficientes."));return ok?1:0;})))
                .then(Commands.literal("usar").then(Commands.argument("nome",com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c->{ClanTechniques.use(c.getSource().getPlayerOrException(),com.mojang.brigadier.arguments.StringArgumentType.getString(c,"nome"));return Command.SINGLE_SUCCESS;}))))
            .then(Commands.literal("desafiar").executes(c->challengeLeader(c.getSource())))
        );
        e.getDispatcher().register(Commands.literal("missao").then(Commands.literal("lider:Revolta_contra_a_vila").executes(c->startRevolt(c.getSource()))));
    }
    private static ServerPlayer player(CommandSourceStack s)throws CommandSyntaxException{return s.getPlayerOrException();}
    private static int status(CommandSourceStack s)throws CommandSyntaxException{
        ServerPlayer p=player(s);String clan=ClanProfile.clan(p);if(clan.isEmpty()){s.sendFailure(Component.literal("Você ainda não possui um dos quatro clãs do NarutoTo."));return 0;}
        CompoundTag d=ClanProfile.data(p);
        s.sendSuccess(()->Component.literal("Clã: "+clan.toUpperCase()+" | Hierarquia: "+ClanProfile.rank(p)+" | Missões: "+d.getInt("missionsCompleted")+" | Rep. clã: "+d.getInt("repClan")+" | Rep. Konoha: "+d.getInt("repKonoha")+" | Fama: "+d.getInt("worldFame")+" | Traidor: "+d.getBoolean("clanTraitor")),false);
        if(d.getBoolean("clanPurgeActive"))s.sendSuccess(()->Component.literal("Extermínio: "+d.getInt("clanPurgeCount")+"/30"),false);
        if(d.getBoolean("revoltActive"))s.sendSuccess(()->Component.literal("Revolta: "+d.getInt("revoltCount")+"/40"),false);
        return 1;
    }
    private static int contract(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=player(s);if(ClanProfile.clan(p).isEmpty()){s.sendFailure(Component.literal("Você precisa pertencer a um clã."));return 0;}CompoundTag d=ClanProfile.data(p);if(d.getBoolean("contractActive")){s.sendFailure(Component.literal("Você já possui um contrato ativo."));return 0;}d.putBoolean("contractActive",true);d.putInt("contractCount",0);s.sendSuccess(()->Component.literal("Contrato iniciado: derrote cinco nukenins ou criaturas hostis marcadas pelo addon."),false);return 1;}
    private static int offerPurge(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=player(s);if(ClanProfile.clan(p).isEmpty()||!ClanProfile.isJounin(p)){s.sendFailure(Component.literal("A missão especial exige um clã reconhecido e o avanço Jounin do NarutoTo."));return 0;}CompoundTag d=ClanProfile.data(p);if(d.getBoolean("clanPurgeDone")||d.getBoolean("clanPurgeActive")||d.getBoolean("clanPurgePending")){s.sendFailure(Component.literal("Essa missão já foi oferecida, iniciada ou concluída."));return 0;}d.putBoolean("clanPurgePending",true);s.sendSuccess(()->Component.literal("Proposta extrema recebida: derrotar 30 membros do próprio clã. Aceite com /clan missao aceitar ou recuse com /clan missao recusar."),false);return 1;}
    private static int accept(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=player(s);CompoundTag d=ClanProfile.data(p);if(!d.getBoolean("clanPurgePending")){s.sendFailure(Component.literal("Não há proposta pendente."));return 0;}d.putBoolean("clanPurgePending",false);d.putBoolean("clanPurgeActive",true);d.putInt("clanPurgeCount",0);s.sendSuccess(()->Component.literal("Missão aceita: 0/30 membros do seu clã."),false);return 1;}
    private static int decline(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=player(s);CompoundTag d=ClanProfile.data(p);if(!d.getBoolean("clanPurgePending")){s.sendFailure(Component.literal("Não há proposta pendente."));return 0;}d.putBoolean("clanPurgePending",false);s.sendSuccess(()->Component.literal("Missão recusada. Sem punições; sua progressão continua normalmente."),false);return 1;}
    private static int promote(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=player(s);CompoundTag d=ClanProfile.data(p);int n=d.getInt("missionsCompleted");String rank=ClanProfile.rank(p),next=null;if("Recruta".equals(rank)&&n>=5)next="Subchefe";else if("Subchefe".equals(rank)&&n>=12)next="Subchefe 2";else if("Subchefe 2".equals(rank)&&n>=20)next="Subchefe 3";if(next==null){s.sendFailure(Component.literal("Promoção indisponível. Requisitos de missões: 5, 12 e 20 conforme seu rank."));return 0;}d.putString("clanRank",next);if("Subchefe 3".equals(next))ClanAchievements.award(p,"respected_ninja");final String promoted=next;s.sendSuccess(()->Component.literal("Você avançou para "+promoted+"."),false);return 1;}
    private static int becomeLeader(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=player(s);CompoundTag d=ClanProfile.data(p);if(!"Subchefe 3".equals(ClanProfile.rank(p))||d.getInt("missionsCompleted")<30){s.sendFailure(Component.literal("É necessário ser Subchefe 3 e concluir 30 missões."));return 0;}d.putString("clanRank","Líder");ClanWorldSystem.assignPlayerLeader(p);ClanAchievements.award(p,"supreme_leader");s.sendSuccess(()->Component.literal("Você foi reconhecido como líder do clã."),false);return 1;}
    private static int challengeLeader(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=player(s);if(!"Subchefe 3".equals(ClanProfile.rank(p))){s.sendFailure(Component.literal("Somente Subchefe 3 pode desafiar pela liderança."));return 0;}ClanWorldSystem.assignPlayerLeader(p);ClanProfile.data(p).putString("clanRank","Líder");ClanAchievements.award(p,"supreme_leader");s.sendSuccess(()->Component.literal("Desafio aceito: você assumiu a liderança. O antigo líder passa a ser um membro comum quando encontrado."),false);return 1;}
    private static int startRevolt(CommandSourceStack s)throws CommandSyntaxException{ServerPlayer p=player(s);if(ClanProfile.clan(p).isEmpty()||!"Líder".equals(ClanProfile.rank(p))){s.sendFailure(Component.literal("Somente o líder de um clã pode iniciar a revolta."));return 0;}CompoundTag d=ClanProfile.data(p);if(d.getBoolean("revoltActive")||d.getBoolean("revoltDone")){s.sendFailure(Component.literal("A revolta já foi iniciada ou concluída."));return 0;}d.putBoolean("revoltActive",true);d.putInt("revoltCount",0);s.sendSuccess(()->Component.literal("Revolta iniciada: derrote 40 ninjas registrados de Konoha. Use /clan convocar para chamar membros próximos."),false);return 1;}
    private static void help(CommandSourceStack s){s.sendSuccess(()->Component.literal("/clan status | contrato | missao [aceitar|recusar] | promover | lider | desafiar | convocar | tecnica [desbloquear|usar]"),false);s.sendSuccess(()->Component.literal("/missao lider:Revolta_contra_a_vila — exige ser líder."),false);}
}
