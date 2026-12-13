package br.narutoto.clanexpansion.mission;

import br.narutoto.clanexpansion.clan.Achievements;
import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.clan.ClanService;
import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.npc.ClanRelations;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.List;

/** Extermínio do proprio cla (Jounin, /clan missão) e Revolta contra a vila (lider, /missão lider:Revolta contra a vila). */
public final class SpecialMissions {
    public static final int EXT_TARGET = 30;
    public static final int REVOLT_TARGET = 40;
    public static final String REVOLT_ARG = "lider:revolta contra a vila";

    private SpecialMissions() {}

    // ================= Extermínio =================

    public static void offerExtermination(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null) { ClanService.tell(p, "Voce nao pertence a nenhum cla.", ChatFormatting.RED); return; }
        if (!NarutoBridge.isJounin(p)) { ClanService.tell(p, "Esta missao so e oferecida a ninjas de rank Jounin ou superior.", ChatFormatting.RED); return; }
        if (pr.extState == 3) { ClanService.tell(p, "Voce ja cumpriu esta missao. O cla " + c.display + " jamais o perdoara.", ChatFormatting.DARK_RED); return; }
        if (pr.extState == 2) { ClanService.tell(p, "Extermínio em andamento: " + pr.extKills + "/" + EXT_TARGET + " membros do cla " + c.display + " derrotados.", ChatFormatting.RED); return; }
        ClanService.tell(p, "Missao especial de Konoha: derrote " + EXT_TARGET + " membros do seu proprio cla (" + c.display + ").", ChatFormatting.DARK_RED);
        ClanService.tell(p, "Ao concluir, todo o cla passara a ataca-lo, sua reputacao com o cla despencara, mas Konoha e sua fama o recompensarao.", ChatFormatting.GRAY);
        p.sendSystemMessage(ClanService.button("Aceitar", "/clan missão aceitar", ChatFormatting.RED).append(Component.literal(" "))
                .append(ClanService.button("Recusar", "/clan missão recusar", ChatFormatting.GREEN)));
    }

    public static void acceptExtermination(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null || !NarutoBridge.isJounin(p) || pr.extState == 3 || pr.extState == 2) { offerExtermination(p); return; }
        pr.extState = 2;
        pr.extKills = 0;
        ClanService.dirty(p);
        ClanService.tell(p, "Missao aceita. Derrote " + EXT_TARGET + " membros do cla " + c.display + ".", ChatFormatting.DARK_RED);
    }

    public static void refuseExtermination(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        if (pr.extState == 2) { ClanService.tell(p, "Use /clan missão abandonar para cancelar a missao em andamento.", ChatFormatting.YELLOW); return; }
        if (pr.extState != 3) pr.extState = 1;
        ClanService.dirty(p);
        ClanService.tell(p, "Voce recusou. Nada muda: sua jornada continua normalmente.", ChatFormatting.GREEN);
    }

    public static void abandonExtermination(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        if (pr.extState != 2) { ClanService.tell(p, "Nenhum extermínio em andamento.", ChatFormatting.GRAY); return; }
        pr.extState = 1;
        pr.extKills = 0;
        ClanService.dirty(p);
        ClanService.tell(p, "Missao cancelada, sem punicoes.", ChatFormatting.GREEN);
    }

    public static void onClanMemberKilled(ServerPlayer p, PlayerProfile pr, Clan clan) {
        if (pr.extState != 2 || pr.clan() != clan) return;
        pr.extKills++;
        ClanService.dirty(p);
        p.displayClientMessage(Component.literal("Extermínio " + pr.extKills + "/" + EXT_TARGET).withStyle(ChatFormatting.DARK_RED), true);
        if (pr.extKills >= EXT_TARGET) completeExtermination(p, pr, clan);
    }

    private static void completeExtermination(ServerPlayer p, PlayerProfile pr, Clan c) {
        pr.extState = 3;
        pr.traitor = true;
        pr.specialDone++;
        pr.hostileClans.add(c.id);
        pr.repClan = -1000;
        pr.repKonoha = PlayerProfile.clamp(pr.repKonoha + 300);
        pr.fame += 500;
        ClanSavedData d = ClanService.data(p);
        if (d.leaderOf(c).equals("player:" + p.getUUID())) d.setLeader(c, "", "");
        pr.rank = Math.min(pr.rank, 3);
        pr.duelActive = false;
        d.setDirty();
        ClanService.tell(p, "O cla " + c.display + " foi exterminado por suas maos. Konoha o considera um heroi... o cla jamais o perdoara.", ChatFormatting.DARK_RED);
        p.server.getPlayerList().broadcastSystemMessage(Component.literal(p.getName().getString() + " exterminou o cla " + c.display + "!").withStyle(ChatFormatting.GOLD), false);
        Achievements.check(p);
    }

    // ================= Revolta =================

    public static void startRevolt(ServerPlayer p, String arg) {
        if (!arg.trim().toLowerCase().equals(REVOLT_ARG)) {
            ClanService.tell(p, "Uso: /missão lider:Revolta contra a vila", ChatFormatting.YELLOW);
            return;
        }
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        ClanSavedData d = ClanService.data(p);
        if (c == null || !pr.isLeader() || !d.leaderOf(c).equals("player:" + p.getUUID())) {
            ClanService.tell(p, "Apenas o lider do cla pode iniciar uma revolta.", ChatFormatting.RED);
            return;
        }
        if (pr.traitor) { ClanService.tell(p, "O cla nao o segue: voce e um traidor.", ChatFormatting.RED); return; }
        if (pr.revoltState == 1) { ClanService.tell(p, "A revolta ja esta em andamento: " + pr.revoltKills + "/" + REVOLT_TARGET + ".", ChatFormatting.RED); return; }
        pr.revoltState = 1;
        pr.revoltKills = 0;
        d.rebelClans.add(c.id);
        pr.repKonoha = PlayerProfile.clamp(pr.repKonoha - 200);
        pr.fame += 100;
        d.setDirty();
        p.server.getPlayerList().broadcastSystemMessage(Component.literal("O cla " + c.display + " se revoltou contra Konoha sob a lideranca de " + p.getName().getString() + "!").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
        ClanService.tell(p, "Derrote " + REVOLT_TARGET + " ninjas de Konoha. Use /clan lider convocar para chamar os membros do cla.", ChatFormatting.RED);
        convoke(p);
        Achievements.check(p);
    }

    /** Membros do cla (NPCs) num raio de 48 blocos passam a seguir e defender o lider. */
    public static int convoke(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null || !pr.isLeader()) { ClanService.tell(p, "Apenas o lider pode convocar o cla.", ChatFormatting.RED); return 0; }
        List<Mob> list = p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48),
                m -> ClanRelations.clanOf(m) == c && ClanRelations.isAddonNpc(m) && !ClanRelations.roleOf(m).equals(br.narutoto.clanexpansion.npc.Role.LIDER)
                        && m.getPersistentData().getString("ce_follow").isEmpty());
        int n = 0;
        for (Mob m : list) {
            if (n >= 12) break;
            m.getPersistentData().putString("ce_follow", p.getUUID().toString());
            n++;
        }
        ClanService.tell(p, n + " membro(s) do cla agora o seguem.", ChatFormatting.GOLD);
        return n;
    }

    public static void dismiss(ServerPlayer p) {
        String me = p.getUUID().toString();
        int n = 0;
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(128), e -> me.equals(e.getPersistentData().getString("ce_follow")))) {
            m.getPersistentData().remove("ce_follow");
            n++;
        }
        ClanService.tell(p, n + " membro(s) dispensado(s).", ChatFormatting.GRAY);
    }

    public static void onKonohaNinjaKilled(ServerPlayer p, PlayerProfile pr) {
        ClanService.addRepKonoha(p, -15);
        if (pr.revoltState != 1) return;
        pr.revoltKills++;
        ClanService.dirty(p);
        p.displayClientMessage(Component.literal("Revolta " + pr.revoltKills + "/" + REVOLT_TARGET).withStyle(ChatFormatting.DARK_RED), true);
        if (pr.revoltKills >= REVOLT_TARGET) {
            pr.revoltState = 2;
            pr.specialDone++;
            pr.fame += 400;
            pr.repClan = PlayerProfile.clamp(pr.repClan + 150);
            pr.repKonoha = PlayerProfile.clamp(pr.repKonoha - 300);
            ClanService.dirty(p);
            p.server.getPlayerList().broadcastSystemMessage(Component.literal("A revolta liderada por " + p.getName().getString() + " abalou Konoha!").withStyle(ChatFormatting.GOLD), false);
            ClanService.tell(p, "A revolta foi um sucesso. O cla segue em guerra com Konoha ate voce declarar paz (/clan lider paz).", ChatFormatting.GOLD);
            Achievements.check(p);
        }
    }

    public static void makePeace(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        ClanSavedData d = ClanService.data(p);
        if (c == null || !pr.isLeader()) { ClanService.tell(p, "Apenas o lider pode negociar a paz.", ChatFormatting.RED); return; }
        if (!d.rebelClans.contains(c.id)) { ClanService.tell(p, "O cla nao esta em guerra com Konoha.", ChatFormatting.GRAY); return; }
        d.rebelClans.remove(c.id);
        pr.revoltState = 0;
        pr.repKonoha = Math.min(pr.repKonoha, -150);
        d.setDirty();
        ClanService.tell(p, "Paz negociada. Konoha nao esquece: sua reputacao continua manchada.", ChatFormatting.YELLOW);
    }

    /** Konoha envia cacadores (a cada ~30s) enquanto a revolta esta ativa. */
    public static void revoltTick(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        if (pr.revoltState != 1) return;
        ServerLevel level = p.serverLevel();
        String me = p.getUUID().toString();
        int alive = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(64), m -> m.getPersistentData().contains("ce_hunter")).size();
        if (alive >= 6) return;
        EntityType<?> et = NarutoBridge.entityType(level.random.nextBoolean() ? "narutoto:konoha_anbu" : "narutoto:konoha_jonin");
        if (et == null) et = NarutoBridge.entityType("narutoto:konoha_chunin");
        if (et == null) return;
        for (int i = 0; i < 2; i++) {
            Entity e = et.create(level);
            if (!(e instanceof Mob m)) { if (e != null) e.discard(); continue; }
            int x = p.getBlockX() + level.random.nextInt(25) - 12, z = p.getBlockZ() + (level.random.nextBoolean() ? 22 : -22);
            if (!level.hasChunkAt(new BlockPos(x, 64, z))) { m.discard(); continue; }
            BlockPos g = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            m.moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 0, 0);
            m.getPersistentData().putBoolean("ce_hunter", true);
            m.getPersistentData().putLong("ce_expire", level.getGameTime() + 4800);
            m.setTarget(p);
            level.addFreshEntity(m);
        }
        ClanService.tell(p, "Konoha enviou cacadores atras de voce!", ChatFormatting.RED);
    }
}
