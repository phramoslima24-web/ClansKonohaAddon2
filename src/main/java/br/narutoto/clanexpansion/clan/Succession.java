package br.narutoto.clanexpansion.clan;

import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.District;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.npc.ClanRelations;
import br.narutoto.clanexpansion.npc.NpcManager;
import br.narutoto.clanexpansion.npc.Role;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;

import java.util.List;

/** Sucessao e disputa pela lideranca: eleicao, reconhecimento, desafio, vacancia e abdicacao. */
public final class Succession {
    private Succession() {}

    private static Mob leaderNpcNear(ServerPlayer p, Clan c, int r) {
        List<Mob> l = p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(r, 8, r),
                m -> ClanRelations.clanOf(m) == c && ClanRelations.isAddonNpc(m) && ClanRelations.roleOf(m) == Role.LIDER);
        return l.isEmpty() ? null : l.get(0);
    }

    private static boolean playerLeaderTaken(ServerPlayer p, Clan c) {
        String rec = ClanService.data(p).leaderOf(c);
        return rec.startsWith("player:") && !rec.equals("player:" + p.getUUID());
    }

    public static void becomeLeader(ServerPlayer p, Clan c, String how) {
        ClanSavedData d = ClanService.data(p);
        PlayerProfile pr = ClanService.profile(p);
        // o antigo lider NPC vira Subchefe 3 (evita duplicacao do cargo)
        String rec = d.leaderOf(c);
        if (rec.startsWith("npc:")) {
            for (District dist : d.districtsOf(p.level().dimension().location().toString())) {
                if (dist.clan != c) continue;
                ServerLevel lv = p.serverLevel();
                for (Mob m : NpcManager.membersOf(lv, dist)) {
                    if (ClanRelations.roleOf(m) == Role.LIDER) {
                        m.getPersistentData().remove("ce_duel");
                        NpcManager.setRole(m, Role.SUBCHEFE_3, c, m.getPersistentData().getString("ce_name").isEmpty() ? "Ancião" : m.getPersistentData().getString("ce_name"));
                    }
                }
            }
        }
        d.setLeader(c, "player:" + p.getUUID(), p.getName().getString());
        d.leaderNames.remove(c.id + "#vacant");
        pr.rank = 4;
        pr.duelActive = false;
        d.setDirty();
        p.server.getPlayerList().broadcastSystemMessage(Component.literal(p.getName().getString() + " tornou-se o novo lider do cla " + c.display + " (" + how + ")!").withStyle(c.color, ChatFormatting.BOLD), false);
        Achievements.check(p);
    }

    /** Eleicao pelos membros OU reconhecimento por fama. */
    public static void candidate(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null || pr.traitor) { ClanService.tell(p, "Voce nao pode se candidatar.", ChatFormatting.RED); return; }
        if (pr.isLeader()) { ClanService.tell(p, "Voce ja e o lider.", ChatFormatting.YELLOW); return; }
        if (playerLeaderTaken(p, c)) { ClanService.tell(p, "O cargo e ocupado por " + ClanService.data(p).leaderNames.getOrDefault(c.id, "outro jogador") + ".", ChatFormatting.RED); return; }
        if (pr.rank >= 3 && pr.missionsDone >= 40 && pr.repClan >= 600) {
            becomeLeader(p, c, "eleito pelos membros");
        } else if (pr.rank >= 2 && pr.fame >= 600 && pr.repClan >= 400) {
            becomeLeader(p, c, "por reconhecimento");
        } else {
            ClanService.tell(p, "Eleicao: Subchefe 3, 40 missoes, reputacao do cla 600 (voce: rank " + pr.rank + ", " + pr.missionsDone + " missoes, rep " + pr.repClan + ").", ChatFormatting.YELLOW);
            ClanService.tell(p, "Reconhecimento: Subchefe 2+, fama 600, reputacao do cla 400 (voce: fama " + pr.fame + ").", ChatFormatting.YELLOW);
            ClanService.tell(p, "Ou desafie o lider em duelo: /clan desafiar", ChatFormatting.YELLOW);
        }
    }

    /** Desafio ao lider NPC: se o jogador (ou seus seguidores) o derrotar, assume o cargo. */
    public static void challenge(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null || pr.traitor) { ClanService.tell(p, "Voce nao pode desafiar o lider.", ChatFormatting.RED); return; }
        if (pr.rank < 2) { ClanService.tell(p, "Apenas Subchefe 2 ou superior pode desafiar o lider.", ChatFormatting.RED); return; }
        if (pr.isLeader()) { ClanService.tell(p, "Voce ja e o lider.", ChatFormatting.YELLOW); return; }
        if (playerLeaderTaken(p, c)) { ClanService.tell(p, "O lider atual e um jogador; so NPCs podem ser desafiados.", ChatFormatting.RED); return; }
        Mob leader = leaderNpcNear(p, c, 20);
        if (leader == null) { ClanService.tell(p, "Aproxime-se do lider do cla (20 blocos) para desafia-lo.", ChatFormatting.YELLOW); return; }
        leader.setHealth(leader.getMaxHealth());
        leader.getPersistentData().putString("ce_duel", p.getUUID().toString());
        pr.duelActive = true;
        // Arena isolada no mesmo mundo/dimensao, com piso e paredes de bedrock.
        var data = p.getPersistentData();
        data.putString("ce_duel_return_dim", p.level().dimension().location().toString());
        data.putDouble("ce_duel_return_x", p.getX()); data.putDouble("ce_duel_return_y", p.getY());
        data.putDouble("ce_duel_return_z", p.getZ());
        int ax = 300000 + Math.floorMod(p.getUUID().hashCode(), 100000);
        int az = 300000 + Math.floorMod((int)(p.getUUID().getMostSignificantBits() >>> 16), 100000);
        int ay = Math.max(p.serverLevel().getMinBuildHeight() + 5, Math.min(120, p.serverLevel().getMaxBuildHeight() - 10));
        BlockPos origin = new BlockPos(ax, ay, az);
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            for (int y = 0; y <= 6; y++) {
                boolean edge = Math.abs(x) == 10 || Math.abs(z) == 10;
                p.serverLevel().setBlock(origin.offset(x, y, z), edge || y == 0 ? Blocks.BEDROCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
            }
        }
        // Carrega o chunk da arena antes de mover qualquer entidade. Sem isso,
        // um NPC distante pode continuar no chunk antigo ou nao acompanhar o jogador.
        p.serverLevel().getChunkAt(origin);
        double playerX = ax + 0.5, playerY = ay + 1.0, playerZ = az + 0.5;
        double leaderX = ax + 3.5, leaderY = ay + 1.0, leaderZ = az + 0.5;
        p.teleportTo(p.serverLevel(), playerX, playerY, playerZ, p.getYRot(), p.getXRot());
        leader.teleportTo(leaderX, leaderY, leaderZ);
        leader.setPos(leaderX, leaderY, leaderZ);
        leader.setDeltaMovement(0.0, 0.0, 0.0);
        leader.setTarget(p);
        ClanService.addRepClan(p, -20);
        p.sendSystemMessage(Component.literal(leader.getName().getString() + ": \"Se quer meu lugar, tome-o a forca!\"").withStyle(c.color));
    }

    public static void duelWon(ServerPlayer p, Mob leader, Clan c) {
        PlayerProfile pr = ClanService.profile(p);
        if (!pr.duelActive || pr.clan() != c) return;
        ClanSavedData d = ClanService.data(p);
        d.setLeader(c, "", ""); // cargo vago -> evita dois lideres
        becomeLeader(p, c, "vencendo o duelo");
        returnFromArena(p);
    }

    /** Devolve o desafiante ao local/dimensao de origem após vitória ou derrota. */
    public static void returnFromArena(ServerPlayer p) {
        var tag = p.getPersistentData();
        if (!tag.contains("ce_duel_return_dim")) return;
        try {
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(tag.getString("ce_duel_return_dim")));
            ServerLevel destination = p.server.getLevel(key);
            if (destination != null) p.teleportTo(destination, tag.getDouble("ce_duel_return_x"),
                    tag.getDouble("ce_duel_return_y"), tag.getDouble("ce_duel_return_z"), p.getYRot(), p.getXRot());
        } catch (Throwable ignored) { }
        tag.remove("ce_duel_return_dim"); tag.remove("ce_duel_return_x");
        tag.remove("ce_duel_return_y"); tag.remove("ce_duel_return_z");
    }

    /** Lider NPC morreu: cargo fica vago por um tempo (jogadores podem assumir); depois um Subchefe 3 assume. */
    public static void npcLeaderDied(Mob leader, Clan c, ServerPlayer killer) {
        if (leader.level().getServer() == null) return;
        ClanSavedData d = ClanSavedData.get(leader.level().getServer());
        String rec = d.leaderOf(c);
        if (!rec.equals("npc:" + leader.getUUID())) return;
        if (killer != null) {
            PlayerProfile pr = ClanService.profile(killer);
            if (pr.duelActive && pr.clan() == c && leader.getPersistentData().getString("ce_duel").equals(killer.getUUID().toString())) {
                duelWon(killer, leader, c);
                return;
            }
        }
        d.setLeader(c, "", "");
        d.leaderNames.put(c.id + "#vacant", String.valueOf(leader.level().getGameTime()));
        d.setDirty();
        leader.level().getServer().getPlayerList().broadcastSystemMessage(Component.literal("O lider do cla " + c.display + " caiu! O cargo esta vago.").withStyle(c.color), false);
    }

    /** Jogador reivindica cargo vago (Subchefe 3 ou superior). */
    public static void claim(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        ClanSavedData d = ClanService.data(p);
        if (c == null || pr.traitor) { ClanService.tell(p, "Voce nao pode assumir o cargo.", ChatFormatting.RED); return; }
        if (!d.leaderOf(c).isEmpty()) { ClanService.tell(p, "O cargo de lider nao esta vago.", ChatFormatting.YELLOW); return; }
        if (pr.rank < 3) { ClanService.tell(p, "Apenas Subchefe 3 pode assumir um cargo vago.", ChatFormatting.RED); return; }
        becomeLeader(p, c, "assumindo o cargo vago");
    }

    public static void abdicate(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        ClanSavedData d = ClanService.data(p);
        if (c == null || !pr.isLeader() || !d.leaderOf(c).equals("player:" + p.getUUID())) { ClanService.tell(p, "Voce nao e o lider.", ChatFormatting.RED); return; }
        d.setLeader(c, "", "");
        d.leaderNames.put(c.id + "#vacant", String.valueOf(p.serverLevel().getGameTime()));
        pr.rank = 3;
        d.rebelClans.remove(c.id);
        pr.revoltState = 0;
        d.setDirty();
        ClanService.tell(p, "Voce deixou o cargo de lider. Um sucessor sera escolhido.", ChatFormatting.YELLOW);
    }
}
