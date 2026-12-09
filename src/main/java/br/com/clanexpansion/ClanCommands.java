
package br.com.clanexpansion;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ClanExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClanCommands {

    private ClanCommands() {}

    @FunctionalInterface
    private interface CommandAction {
        int execute(CommandSourceStack source) throws Exception;
    }

    private static int executeSafely(
            CommandContext<CommandSourceStack> ctx,
            CommandAction action
    ) {
        try {
            return action.execute(ctx.getSource());
        } catch (Exception e) {
            ctx.getSource().sendFailure(
                Component.literal("Erro ao executar comando: " + e.getMessage())
            );
            return 0;
        }
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("clan")
            .then(Commands.literal("status")
                .executes(ctx -> executeSafely(ctx, ClanCommands::status)))
            .then(Commands.literal("missao")
                .executes(ctx -> executeSafely(ctx, ClanCommands::startClanPurge))
                .then(Commands.literal("aceitar")
                    .executes(ctx -> executeSafely(ctx, ClanCommands::accept)))
                .then(Commands.literal("recusar")
                    .executes(ctx -> executeSafely(ctx, ClanCommands::decline))))
            .then(Commands.literal("missão")
                .executes(ctx -> executeSafely(ctx, ClanCommands::startClanPurge))
                .then(Commands.literal("aceitar")
                    .executes(ctx -> executeSafely(ctx, ClanCommands::accept)))
                .then(Commands.literal("recusar")
                    .executes(ctx -> executeSafely(ctx, ClanCommands::decline))))
            .then(Commands.literal("contrato")
                .executes(ctx -> executeSafely(ctx, ClanCommands::startContract)))
            .then(Commands.literal("promover")
                .executes(ctx -> executeSafely(ctx, ClanCommands::promote)))
            .then(Commands.literal("lider")
                .executes(ctx -> executeSafely(ctx, ClanCommands::becomeLeader)))
        );

        event.getDispatcher().register(Commands.literal("missao")
            .then(Commands.literal("lider:Revolta")
                .then(Commands.literal("contra")
                    .then(Commands.literal("a")
                        .then(Commands.literal("vila")
                            .executes(ctx -> executeSafely(ctx, ClanCommands::startRevolt))))))
            .then(Commands.literal("lider:Revolta_contra_a_vila")
                .executes(ctx -> executeSafely(ctx, ClanCommands::startRevolt)))
        );

        event.getDispatcher().register(Commands.literal("missão")
            .then(Commands.literal("lider:Revolta")
                .then(Commands.literal("contra")
                    .then(Commands.literal("a")
                        .then(Commands.literal("vila")
                            .executes(ctx -> executeSafely(ctx, ClanCommands::startRevolt)))))
            )
        );
    }

    private static ServerPlayer player(CommandSourceStack source) throws Exception {
        return source.getPlayerOrException();
    }

    private static int status(CommandSourceStack source) throws Exception {
        ServerPlayer p = player(source);
        String clan = ClanProfile.clan(p);
        CompoundTag d = ClanProfile.data(p);

        if (clan.isEmpty()) {
            source.sendFailure(Component.literal(
                "Nenhum clã NarutoTo foi detectado. Escolha um clã no sistema original primeiro."
            ));
            return 0;
        }

        source.sendSuccess(() -> Component.literal(
            "Clã: " + clan.toUpperCase() +
            " | Hierarquia: " + ClanProfile.rank(p) +
            " | Reputação do clã: " + d.getInt("repClan") +
            " | Reputação de Konoha: " + d.getInt("repKonoha") +
            " | Fama mundial: " + d.getInt("worldFame")
        ), false);

        return Command.SINGLE_SUCCESS;
    }

    private static int startClanPurge(CommandSourceStack source) throws Exception {
        ServerPlayer p = player(source);
        String clan = ClanProfile.clan(p);

        if (clan.isEmpty()) {
            source.sendFailure(Component.literal(
                "Você precisa pertencer a um clã do NarutoTo."
            ));
            return 0;
        }

        if (!ClanProfile.isJounin(p)) {
            source.sendFailure(Component.literal(
                "A missão especial exige o avanço Jonin do NarutoTo."
            ));
            return 0;
        }

        CompoundTag d = ClanProfile.data(p);

        if (d.getBoolean("clanPurgeDone") || d.getBoolean("clanPurgeActive")) {
            source.sendFailure(Component.literal(
                "A missão especial já foi iniciada ou concluída."
            ));
            return 0;
        }

        d.putBoolean("clanPurgePending", true);

        source.sendSuccess(() -> Component.literal(
            "Missão especial: você recebeu uma proposta extrema contra o próprio clã. Use /clan missao aceitar ou /clan missao recusar."
        ), false);

        return Command.SINGLE_SUCCESS;
    }

    private static int accept(CommandSourceStack source) throws Exception {
        ServerPlayer p = player(source);
        CompoundTag d = ClanProfile.data(p);

        if (!d.getBoolean("clanPurgePending")) {
            source.sendFailure(Component.literal(
                "Você não possui uma missão especial pendente."
            ));
            return 0;
        }

        d.putBoolean("clanPurgePending", false);
        d.putBoolean("clanPurgeActive", true);
        d.putInt("clanPurgeCount", 0);

        source.sendSuccess(() -> Component.literal(
            "Missão aceita. Progresso: 0/30 membros do seu clã identificados pelo addon."
        ), false);

        return Command.SINGLE_SUCCESS;
    }

    private static int decline(CommandSourceStack source) throws Exception {
        ServerPlayer p = player(source);
        CompoundTag d = ClanProfile.data(p);

        if (!d.getBoolean("clanPurgePending")) {
            source.sendFailure(Component.literal(
                "Você não possui uma missão especial pendente."
            ));
            return 0;
        }

        d.putBoolean("clanPurgePending", false);

        source.sendSuccess(() -> Component.literal(
            "Missão recusada. Nenhuma reputação ou progressão foi penalizada."
        ), false);

        return Command.SINGLE_SUCCESS;
    }

    private static int startRevolt(CommandSourceStack source) throws Exception {
        ServerPlayer p = player(source);
        String clan = ClanProfile.clan(p);
        CompoundTag d = ClanProfile.data(p);

        if (clan.isEmpty() || !"Líder".equals(ClanProfile.rank(p))) {
            source.sendFailure(Component.literal(
                "Somente o líder de um clã pode iniciar esta operação."
            ));
            return 0;
        }

        if (d.getBoolean("revoltActive") || d.getBoolean("revoltDone")) {
            source.sendFailure(Component.literal(
                "A operação já foi iniciada ou concluída."
            ));
            return 0;
        }

        d.putBoolean("revoltActive", true);
        d.putInt("revoltCount", 0);

        source.sendSuccess(() -> Component.literal(
            "Revolta iniciada. Objetivo: derrotar 40 ninjas registrados de Konoha."
        ), false);

        return Command.SINGLE_SUCCESS;
    }

    private static int startContract(CommandSourceStack source) throws Exception {
        ServerPlayer p = player(source);

        if (ClanProfile.clan(p).isEmpty()) {
            source.sendFailure(Component.literal(
                "Você precisa pertencer a um clã do NarutoTo."
            ));
            return 0;
        }

        CompoundTag d = ClanProfile.data(p);

        if (d.getBoolean("contractActive")) {
            source.sendFailure(Component.literal(
                "Você já possui um contrato ativo."
            ));
            return 0;
        }

        d.putBoolean("contractActive", true);
        d.putInt("contractCount", 0);

        source.sendSuccess(() -> Component.literal(
            "Contrato do clã iniciado: derrote 5 criaturas hostis. Progresso 0/5."
        ), false);

        return Command.SINGLE_SUCCESS;
    }

    private static int promote(CommandSourceStack source) throws Exception {
        ServerPlayer p = player(source);
        CompoundTag d = ClanProfile.data(p);
        int missions = d.getInt("missionsCompleted");
        String rank = ClanProfile.rank(p);
        String next = null;

        if ("Recruta".equals(rank) && missions >= 5) next = "Subchefe";
        else if ("Subchefe".equals(rank) && missions >= 12) next = "Subchefe 2";
        else if ("Subchefe 2".equals(rank) && missions >= 20) next = "Subchefe 3";
        else if ("Subchefe 3".equals(rank) && missions >= 30) next = "Líder";

        if (next == null) {
            source.sendFailure(Component.literal(
                "Promoção indisponível. Missões concluídas: " + missions +
                ". Próximo requisito: 5/12/20/30 conforme sua hierarquia."
            ));
            return 0;
        }

        d.putString("clanRank", next);
        final String promotedRank = next;

        source.sendSuccess(() -> Component.literal(
            "Nova hierarquia do clã: " + promotedRank
        ), false);

        return Command.SINGLE_SUCCESS;
    }

    private static int becomeLeader(CommandSourceStack source) throws Exception {
        ServerPlayer p = player(source);
        CompoundTag d = ClanProfile.data(p);

        if (!"Subchefe 3".equals(ClanProfile.rank(p))
                || d.getInt("missionsCompleted") < 30) {
            source.sendFailure(Component.literal(
                "É necessário ser Subchefe 3 e concluir 30 missões do clã."
            ));
            return 0;
        }

        d.putString("clanRank", "Líder");

        source.sendSuccess(() -> Component.literal(
            "Você assumiu a liderança do seu clã. A sucessão por NPCs ainda depende da implementação de população do addon."
        ), false);

        return Command.SINGLE_SUCCESS;
    }
}
