package br.narutoto.clanexpansion.clan;

import br.narutoto.clanexpansion.data.PlayerProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Predicate;

/** Conquistas do sistema de clas (gerais e exclusivas por cla). Salvas no perfil. */
public enum Achievements {
    ORGULHO("Orgulho do Cla", "Complete 20 missoes do proprio cla.", null, p -> p.missionsDone >= 20),
    NINJA_RESPEITADO("Ninja Respeitado", "Alcance Subchefe 3.", null, p -> p.rank >= 3),
    LIDER_SUPREMO("Lider Supremo", "Torne-se lider do cla.", null, p -> p.rank >= 4),
    TRAIDOR("Traidor", "Complete o extermínio do proprio cla.", null, p -> p.extState == 3),
    INIMIGO_FOLHA("Inimigo da Folha", "Inicie uma revolta contra Konoha.", null, p -> p.revoltState >= 1),
    LENDA_CLA("Lenda do Cla", "Desbloqueie todas as tecnicas do proprio cla.", null, Techniques::hasAll),
    HEROI_FOLHA("Heroi da Folha", "Alcance 500 de reputacao com Konoha.", null, p -> p.repKonoha >= 500),
    FAMOSO("Nome Lendario", "Alcance 500 de fama mundial.", null, p -> p.fame >= 500),
    CACADOR("Cacador de Renegados", "Derrote 10 Nukenins.", null, p -> p.nukeninKills >= 10),
    DEFENSOR("Defensor do Bairro", "Vença 3 eventos de defesa.", null, p -> p.defenseWins >= 3),
    UCHIHA_OLHOS("Olhos Rubros", "Uchiha: desbloqueie o Amaterasu.", Clan.UCHIHA, p -> p.techs.contains("uchiha_amaterasu")),
    UCHIHA_SUSANOO("Guardiao Carmesim", "Uchiha: desbloqueie o Susanoo.", Clan.UCHIHA, p -> p.techs.contains("uchiha_susanoo")),
    UZUMAKI_SELO("Selo Inquebravel", "Uzumaki: desbloqueie o Hakke Fuuin.", Clan.UZUMAKI, p -> p.techs.contains("uzumaki_fuin")),
    UZUMAKI_CORRENTES("Correntes Vermelhas", "Uzumaki: desbloqueie as Correntes de Chakra.", Clan.UZUMAKI, p -> p.techs.contains("uzumaki_kongo")),
    HYUGA_64("Sessenta e Quatro Golpes", "Hyuga: desbloqueie o Hakke Rokujuuyon Shou.", Clan.HYUGA, p -> p.techs.contains("hyuga_64")),
    HYUGA_KAITEN("Defesa Absoluta", "Hyuga: desbloqueie a Rotacao.", Clan.HYUGA, p -> p.techs.contains("hyuga_kaiten")),
    NARA_MENTE("Mente Estrategica", "Nara: desbloqueie o Kage Kubishibari.", Clan.NARA, p -> p.techs.contains("nara_kubishibari")),
    NARA_SOMBRAS("Mestre das Sombras", "Nara: desbloqueie o Kagemane no Jutsu.", Clan.NARA, p -> p.techs.contains("nara_kagemane"));

    public final String title, description;
    public final Clan clan;
    private final Predicate<PlayerProfile> test;

    Achievements(String title, String description, Clan clan, Predicate<PlayerProfile> test) {
        this.title = title; this.description = description; this.clan = clan; this.test = test;
    }

    public static void check(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        for (Achievements a : values()) {
            if (pr.achievements.contains(a.name())) continue;
            if (a.clan != null && pr.clan() != a.clan) continue;
            boolean ok;
            try { ok = a.test.test(pr); } catch (RuntimeException e) { ok = false; }
            if (ok) {
                pr.achievements.add(a.name());
                ClanService.dirty(p);
                p.sendSystemMessage(Component.literal("Conquista de cla: " + a.title + " - " + a.description).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
    }

    public static void list(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        p.sendSystemMessage(Component.literal("=== Conquistas de cla ===").withStyle(ChatFormatting.GOLD));
        for (Achievements a : values()) {
            if (a.clan != null && pr.clan() != a.clan) continue;
            boolean has = pr.achievements.contains(a.name());
            p.sendSystemMessage(Component.literal((has ? "[x] " : "[ ] ") + a.title + " - " + a.description).withStyle(has ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
    }
}
