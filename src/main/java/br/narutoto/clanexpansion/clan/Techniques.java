package br.narutoto.clanexpansion.clan;

import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.data.PlayerProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Arvore de tecnicas de cada cla. NAO recria jutsus: cada no concede o pergaminho original do NarutoTo
 * (item "*_scroll"), que ja contem toda a logica, animacao e custos da tecnica.
 */
public final class Techniques {
    public record Node(String id, Clan clan, String name, String branch, String scroll, int minRank, int minMissions, int cost, String advancement) {}

    public static final List<Node> ALL = new ArrayList<>();

    private static void n(String id, Clan c, String name, String branch, String scroll, int rank, int missions, int cost, String adv) {
        ALL.add(new Node(id, c, name, branch, scroll, rank, missions, cost, adv));
    }

    static {
        // Uchiha
        n("uchiha_katon", Clan.UCHIHA, "Katon: Goukakyuu", "Tecnicas de fogo", "narutoto:fireball_scroll", 0, 0, 1, "");
        n("uchiha_genjutsu", Clan.UCHIHA, "Sharingan: Genjutsu", "Genjutsu", "narutoto:sharingan_genjutsu_scroll", 1, 4, 2, "narutoto:learn_sharingan");
        n("uchiha_amaterasu", Clan.UCHIHA, "Amaterasu", "Tecnicas avancadas", "narutoto:amaterasu_scroll", 2, 10, 4, "narutoto:learn_sharingan");
        n("uchiha_kagutsuchi", Clan.UCHIHA, "Kagutsuchi", "Tecnicas avancadas", "narutoto:kagutsuchi_scroll", 3, 18, 5, "narutoto:learn_sharingan");
        n("uchiha_susanoo", Clan.UCHIHA, "Susanoo", "Progressao do Sharingan", "narutoto:sasuke_susanoo_scroll", 3, 22, 6, "narutoto:learn_sharingan");
        n("uchiha_kamui1", Clan.UCHIHA, "Kamui: Transferencia", "Progressao do Sharingan", "narutoto:kamui_transfer_scroll", 3, 28, 6, "narutoto:learn_sharingan");
        n("uchiha_kamui2", Clan.UCHIHA, "Kamui: Intangibilidade", "Progressao do Sharingan", "narutoto:kamui_intangible_scroll", 3, 32, 7, "narutoto:learn_sharingan");
        // Uzumaki
        n("uzumaki_kongo", Clan.UZUMAKI, "Kongou Fuusa (Correntes de Chakra)", "Correntes de chakra", "narutoto:kongo_fusa_scroll", 0, 0, 1, "");
        n("uzumaki_clone", Clan.UZUMAKI, "Kage Bunshin no Jutsu", "Controle de chakra", "narutoto:shadow_clone_scroll", 1, 4, 2, "");
        n("uzumaki_mesu", Clan.UZUMAKI, "Chakra no Mesu", "Controle de chakra", "narutoto:chakra_no_mesu_scroll", 2, 10, 3, "");
        n("uzumaki_fuin", Clan.UZUMAKI, "Hakke Fuuin (Selamento)", "Tecnicas de selamento", "narutoto:hakke_fuin_scroll", 2, 14, 4, "");
        n("uzumaki_hiraishin", Clan.UZUMAKI, "Hiraishin (Selo espaco-tempo)", "Tecnicas especiais do cla", "narutoto:hiraishin_scroll", 3, 25, 7, "");
        // Hyuga
        n("hyuga_byakugan", Clan.HYUGA, "Byakugan: Telescopio", "Byakugan", "narutoto:byakugan_telescope_scroll", 0, 0, 1, "");
        n("hyuga_juken", Clan.HYUGA, "Juuken (Punho Gentil)", "Punho Gentil", "narutoto:juken_scroll", 0, 2, 2, "");
        n("hyuga_kusho", Clan.HYUGA, "Hakke Kuushou", "Punho Gentil", "narutoto:hakke_kusho_scroll", 1, 6, 3, "");
        n("hyuga_kaiten", Clan.HYUGA, "Hakkesho Kaiten (Rotacao)", "Rotacao", "narutoto:hakkesho_kaiten_scroll", 2, 12, 4, "");
        n("hyuga_64", Clan.HYUGA, "Hakke Rokujuuyon Shou", "Tecnicas avancadas", "narutoto:hakke_rokujuyon_sho_scroll", 3, 24, 6, "");
        // Nara
        n("nara_kagemane", Clan.NARA, "Kagemane no Jutsu", "Manipulacao das sombras / Imobilizacao", "narutoto:kagemane_no_jutsu_scroll", 0, 0, 1, "");
        n("nara_nui", Clan.NARA, "Kage Nui no Jutsu", "Armadilhas", "narutoto:kage_nui_no_jutsu_scroll", 1, 5, 2, "");
        n("nara_kubishibari", Clan.NARA, "Kage Kubishibari no Jutsu", "Imobilizacao", "narutoto:kage_kubishibari_no_jutsu_scroll", 2, 12, 4, "");
        n("nara_mokusatsu", Clan.NARA, "Mokusatsu Shibari", "Estrategias / Tecnicas especiais", "narutoto:mokusatsu_shibari_scroll", 3, 22, 6, "");
    }

    private Techniques() {}

    public static List<Node> of(Clan c) {
        List<Node> l = new ArrayList<>();
        for (Node n : ALL) if (n.clan() == c) l.add(n);
        return l;
    }

    public static Node byId(String id) {
        for (Node n : ALL) if (n.id().equals(id)) return n;
        return null;
    }

    public static void list(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null) { ClanService.tell(p, "Voce nao pertence a nenhum cla.", ChatFormatting.RED); return; }
        p.sendSystemMessage(Component.literal("=== Tecnicas " + c.display + " | pontos: " + pr.techPoints + " ===").withStyle(c.color, ChatFormatting.BOLD));
        for (Node n : of(c)) {
            boolean has = pr.techs.contains(n.id());
            var line = Component.literal((has ? "[OK] " : "[ ] ") + n.name() + " - " + n.branch() + " (rank " + ClanRank.of(n.minRank()).display + ", " + n.minMissions() + " missoes, " + n.cost() + " pts) ")
                    .withStyle(has ? ChatFormatting.GREEN : ChatFormatting.GRAY);
            if (!has) line.append(ClanService.button("Desbloquear", "/clan tecnica " + n.id(), ChatFormatting.AQUA));
            p.sendSystemMessage(line);
        }
    }

    public static void unlock(ServerPlayer p, String id) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        Node n = byId(id);
        if (c == null || n == null || n.clan() != c) { ClanService.tell(p, "Tecnica invalida para o seu cla.", ChatFormatting.RED); return; }
        if (pr.traitor || pr.hostileClans.contains(c.id)) { ClanService.tell(p, "O cla nao ensina tecnicas a traidores.", ChatFormatting.RED); return; }
        if (pr.techs.contains(id)) { ClanService.tell(p, "Voce ja desbloqueou esta tecnica.", ChatFormatting.YELLOW); return; }
        if (pr.rank < n.minRank()) { ClanService.tell(p, "Requer rank " + ClanRank.of(n.minRank()).display + " no cla.", ChatFormatting.RED); return; }
        if (pr.missionsDone < n.minMissions()) { ClanService.tell(p, "Requer " + n.minMissions() + " missoes do cla concluidas.", ChatFormatting.RED); return; }
        if (!n.advancement().isEmpty() && !NarutoBridge.hasAdvancement(p, n.advancement())) {
            ClanService.tell(p, "Requer ter despertado a habilidade base do cla no NarutoTo (conquista " + n.advancement() + ").", ChatFormatting.RED);
            return;
        }
        if (pr.techPoints < n.cost()) { ClanService.tell(p, "Pontos de tecnica insuficientes (" + pr.techPoints + "/" + n.cost() + "). Faca missoes e treine.", ChatFormatting.RED); return; }
        Item item = NarutoBridge.item(n.scroll());
        if (item == Items.AIR) { ClanService.tell(p, "O pergaminho original desta tecnica nao existe nesta versao do NarutoTo.", ChatFormatting.RED); return; }
        pr.techPoints -= n.cost();
        pr.techs.add(id);
        ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(item));
        ClanService.dirty(p);
        ClanService.tell(p, "Tecnica desbloqueada: " + n.name() + "! Voce recebeu o pergaminho original do NarutoTo.", ChatFormatting.GREEN);
        Achievements.check(p);
    }

    public static boolean hasAll(PlayerProfile pr) {
        Clan c = pr.clan();
        if (c == null) return false;
        for (Node n : of(c)) if (!pr.techs.contains(n.id())) return false;
        return true;
    }
}
