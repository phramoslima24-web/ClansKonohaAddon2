package br.narutoto.clanexpansion.event;

import br.narutoto.clanexpansion.ClanConfig;
import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.clan.ClanService;
import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.District;
import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.mission.MissionManager;
import br.narutoto.clanexpansion.npc.NpcManager;
import br.narutoto.clanexpansion.npc.Role;
import br.narutoto.clanexpansion.world.DistrictGenerator;
import br.narutoto.clanexpansion.world.VillageDetector;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

/** Tick central do addon + eventos aleatorios (invasao, ataque de Nukenins, reuniao, disputa, torneio, ajuda, conflito). */
public class ClanEvents {
    private enum Type { INVASAO, ATAQUE_NUKENIN, REUNIAO, DISPUTA, TORNEIO, AJUDA, CONFLITO }

    private static final class Active {
        Type type; Clan clan; ServerLevel level; BlockPos center; long end;
        final List<UUID> mobs = new ArrayList<>();
        UUID victim;
        final Set<UUID> present = new HashSet<>();
        final Set<UUID> mediated = new HashSet<>();
        Clan other;
    }

    private static final List<Active> ACTIVE = new ArrayList<>();
    private static final Map<String, Long> WARS = new HashMap<>();
    private static long lastEvent = 0;

    public static boolean atWar(Clan a, Clan b) {
        String k = key(a, b);
        Long end = WARS.get(k);
        if (end == null) return false;
        return end > lastKnownTime;
    }

    private static long lastKnownTime = 0;

    private static String key(Clan a, Clan b) {
        return a.ordinal() < b.ordinal() ? a.id + "|" + b.id : b.id + "|" + a.id;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer s = e.getServer();
        int t = s.getTickCount();
        lastKnownTime = s.overworld().getGameTime();
        VillageDetector.tick(s);
        if (t % 2 == 0) DistrictGenerator.tick(s);
        if (t % 40 == 0) NpcManager.tick(s);
        if (t % 20 == 0) tickEvents(s);
        if (t % 1200 == 0) maybeStart(s);
    }

    @SubscribeEvent
    public void onStopped(ServerStoppedEvent e) {
        ACTIVE.clear();
        WARS.clear();
        lastEvent = 0;
        VillageDetector.clear();
        MissionManager.clearTransient();
    }

    // ---------------- inicio ----------------

    private static void maybeStart(MinecraftServer s) {
        if (!ClanConfig.EVENTS_ENABLED.get() || ACTIVE.size() >= 2) return;
        ServerLevel ow = s.overworld();
        long now = ow.getGameTime();
        if (lastEvent != 0 && now - lastEvent < ClanConfig.EVENT_INTERVAL_TICKS.get()) return;
        ClanSavedData data = ClanSavedData.get(s);
        List<District> cand = new ArrayList<>();
        for (District d : data.districts.values()) {
            if (!d.built) continue;
            ServerLevel lv = DistrictGenerator.level(s, d);
            if (lv != null && DistrictGenerator.playerNear(lv, d)) cand.add(d);
        }
        if (cand.isEmpty()) return;
        District d = cand.get(ow.random.nextInt(cand.size()));
        ServerLevel lv = DistrictGenerator.level(s, d);
        Type[] weights = {Type.INVASAO, Type.INVASAO, Type.ATAQUE_NUKENIN, Type.ATAQUE_NUKENIN, Type.REUNIAO, Type.DISPUTA,
                Type.TORNEIO, Type.AJUDA, Type.AJUDA, Type.CONFLITO};
        Type type = weights[ow.random.nextInt(weights.length)];
        if (start(lv, d, type, now)) lastEvent = now;
    }

    private static boolean start(ServerLevel lv, District d, Type type, long now) {
        Active a = new Active();
        a.type = type; a.clan = d.clan; a.level = lv; a.center = d.center();
        switch (type) {
            case INVASAO -> {
                a.end = now + 3600;
                int n = 5 + lv.random.nextInt(3);
                for (int i = 0; i < n; i++) track(a, MissionManager.spawnEnemy(lv, d.gatePost(i % 2), 7, null, null));
                broadcast(lv, a, "Invasao no bairro " + d.clan.display + "! Nukenins atacam os portoes. Ajude a defender!", ChatFormatting.RED);
            }
            case ATAQUE_NUKENIN -> {
                a.end = now + 4200;
                int n = 6 + lv.random.nextInt(4);
                for (int i = 0; i < n; i++) track(a, MissionManager.spawnEnemy(lv, d.plazaPost(), 30, null, null));
                broadcast(lv, a, "Nukenins atacam Konoha perto do bairro " + d.clan.display + "! Defenda a vila!", ChatFormatting.RED);
            }
            case REUNIAO -> {
                a.end = now + 2400;
                broadcast(lv, a, "Os lideres dos cla se reunem na praca do bairro " + d.clan.display + ". Compareca para ganhar reconhecimento.", ChatFormatting.GOLD);
            }
            case DISPUTA -> {
                List<Clan> others = new ArrayList<>(List.of(Clan.values()));
                others.remove(d.clan);
                Clan o = others.get(lv.random.nextInt(others.size()));
                a.other = o;
                a.end = now + 2400;
                WARS.put(key(d.clan, o), now + 2400);
                for (int i = 0; i < 3; i++) track(a, spawnMember(lv, o, d.gatePost(i % 2).offset(0, 0, -4), "Provocador " + o.display, a));
                broadcast(lv, a, "Disputa entre os clas " + d.clan.display + " e " + o.display + "! Provocadores estao no portao.", ChatFormatting.GOLD);
            }
            case TORNEIO -> {
                a.end = now + 3600;
                Mob champ = spawnMember(lv, d.clan, d.plazaPost(), "Campeao do Torneio " + d.clan.display, a);
                if (champ == null) return false;
                champ.getPersistentData().putBoolean("ce_tournament", true);
                AttributeInstance hp = champ.getAttribute(Attributes.MAX_HEALTH);
                if (hp != null) { hp.setBaseValue(hp.getBaseValue() * 2); champ.setHealth(champ.getMaxHealth()); }
                track(a, champ);
                broadcast(lv, a, "Torneio do cla " + d.clan.display + "! Derrote o campeao na praca do bairro.", ChatFormatting.GOLD);
            }
            case AJUDA -> {
                a.end = now + 3000;
                BlockPos far = d.center().offset(lv.random.nextInt(61) - 30, 0, 55 + lv.random.nextInt(15));
                Mob v = spawnMember(lv, d.clan, far, "Membro em apuros", a);
                if (v == null) return false;
                a.victim = v.getUUID();
                a.center = v.blockPosition();
                v.getPersistentData().remove("ce_tournament");
                for (int i = 0; i < 3; i++) track(a, MissionManager.spawnEnemy(lv, v.blockPosition(), 5, null, null));
                broadcast(lv, a, "Pedido de ajuda! Um membro do cla " + d.clan.display + " esta sendo atacado perto de X " + a.center.getX() + " Z " + a.center.getZ() + ".", ChatFormatting.YELLOW);
            }
            case CONFLITO -> {
                a.end = now + 2400;
                broadcast(lv, a, "Dois membros do cla " + d.clan.display + " discutem na praca. Use /clan mediar perto deles para acalma-los.", ChatFormatting.YELLOW);
            }
        }
        ACTIVE.add(a);
        return true;
    }

    private static void track(Active a, Mob m) {
        if (m == null) return;
        m.getPersistentData().putString("ce_event", a.type.name());
        if (a.type == Type.INVASAO || a.type == Type.ATAQUE_NUKENIN || a.type == Type.AJUDA)
            m.getPersistentData().putBoolean("ce_invader", true);
        m.getPersistentData().putLong("ce_expire", a.level.getGameTime() + 6000);
        a.mobs.add(m.getUUID());
    }

    private static Mob spawnMember(ServerLevel lv, Clan c, BlockPos pos, String name, Active a) {
        EntityType<?> et = NarutoBridge.entityType(c.memberType);
        if (et == null) et = NarutoBridge.entityType("narutoto:konoha_genin");
        if (et == null) return null;
        Entity e = et.create(lv);
        if (!(e instanceof Mob m)) { if (e != null) e.discard(); return null; }
        BlockPos g = lv.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
        m.moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 0, 0);
        var t = m.getPersistentData();
        t.putString("ce_clan", c.id);
        t.putInt("ce_role", Role.MEMBRO.ordinal());
        t.putString("ce_event", a.type.name());
        t.putLong("ce_expire", lv.getGameTime() + 6000);
        m.setCustomName(Component.literal(name).withStyle(c.color));
        m.setCustomNameVisible(true);
        m.setPersistenceRequired();
        lv.addFreshEntity(m);
        return m;
    }

    // ---------------- andamento ----------------

    private static void tickEvents(MinecraftServer s) {
        Iterator<Active> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Active a = it.next();
            ServerLevel lv = a.level;
            long now = lv.getGameTime();
            boolean allDead = true;
            for (UUID id : a.mobs) {
                Entity e = lv.getEntity(id);
                if (e != null && e.isAlive()) allDead = false;
            }
            for (ServerPlayer p : lv.players()) {
                if (p.distanceToSqr(a.center.getX(), a.center.getY(), a.center.getZ()) < 40 * 40) a.present.add(p.getUUID());
            }
            boolean victimDead = false;
            if (a.type == Type.AJUDA && a.victim != null) {
                Entity v = lv.getEntity(a.victim);
                victimDead = v == null || !v.isAlive();
            }
            switch (a.type) {
                case INVASAO, ATAQUE_NUKENIN, DISPUTA, TORNEIO, AJUDA -> {
                    if (a.type == Type.AJUDA && victimDead) { finish(a, false); it.remove(); continue; }
                    if (allDead) { finish(a, true); it.remove(); continue; }
                    if (now >= a.end) { finish(a, false); it.remove(); }
                }
                case REUNIAO, CONFLITO -> { if (now >= a.end) { finish(a, true); it.remove(); } }
            }
        }
    }

    private static void finish(Active a, boolean success) {
        ServerLevel lv = a.level;
        // limpa o que sobrou (nao deixar entidades temporarias no mundo)
        for (UUID id : a.mobs) {
            Entity e = lv.getEntity(id);
            if (e != null && e.isAlive()) e.discard();
        }
        if (a.victim != null) {
            Entity v = lv.getEntity(a.victim);
            if (v != null) v.discard();
        }
        if (a.type == Type.DISPUTA && a.other != null) WARS.remove(key(a.clan, a.other));
        // Todo evento de combate pode deixar estruturas danificadas. Ao encerrar
        // (principalmente quando todos os inimigos foram derrotados), restaura o bairro.
        if (a.type == Type.INVASAO || a.type == Type.ATAQUE_NUKENIN
                || a.type == Type.DISPUTA || a.type == Type.TORNEIO || a.type == Type.AJUDA) {
            ClanSavedData saved = ClanSavedData.get(lv.getServer());
            District district = saved.districtOf(a.clan, lv.dimension().location().toString());
            if (district != null) DistrictGenerator.rebuildDistrict(lv, district);
        }
        if (success) {
            broadcast(lv, a, "Evento concluido com sucesso: " + title(a.type) + ".", ChatFormatting.GREEN);
            for (UUID id : a.present) {
                ServerPlayer p = lv.getServer().getPlayerList().getPlayer(id);
                if (p == null) continue;
                reward(p, a);
            }
        } else {
            broadcast(lv, a, "Evento fracassou: " + title(a.type) + ".", ChatFormatting.RED);
            if (a.type == Type.INVASAO || a.type == Type.ATAQUE_NUKENIN) {
                // consequencia: o bairro perde defensores
                ClanSavedData data = ClanSavedData.get(lv.getServer());
                District d = data.districtOf(a.clan, lv.dimension().location().toString());
                if (d != null) {
                    int lost = 0;
                    for (Mob m : NpcManager.membersOf(lv, d)) {
                        Role r = br.narutoto.clanexpansion.npc.ClanRelations.roleOf(m);
                        if (lost < 2 && (r == Role.MEMBRO || r == Role.GUARDA)) { m.kill(); lost++; }
                    }
                }
            }
        }
    }

    private static void reward(ServerPlayer p, Active a) {
        PlayerProfile pr = ClanService.profile(p);
        boolean member = pr.clan() == a.clan && !pr.traitor;
        switch (a.type) {
            case INVASAO, AJUDA -> {
                if (member) ClanService.addRepClan(p, 20);
                ClanService.addRepKonoha(p, 5);
                ClanService.addFame(p, 10);
                pr.defenseWins++;
            }
            case ATAQUE_NUKENIN -> { ClanService.addRepKonoha(p, 20); ClanService.addFame(p, 15); pr.defenseWins++; }
            case REUNIAO -> { ClanService.addRepKonoha(p, 5); ClanService.addFame(p, 5); }
            case DISPUTA -> { if (member) ClanService.addRepClan(p, 10); ClanService.addFame(p, 8); }
            case TORNEIO -> { if (member) ClanService.addRepClan(p, 15); ClanService.addFame(p, 30); }
            case CONFLITO -> { if (a.mediated.contains(p.getUUID())) { if (member) ClanService.addRepClan(p, 8); ClanService.addFame(p, 3); } }
        }
        NarutoBridge.addMoney(p, 100);
        br.narutoto.clanexpansion.clan.Achievements.check(p);
    }

    public static boolean mediate(ServerPlayer p) {
        for (Active a : ACTIVE) {
            if (a.type == Type.CONFLITO && a.level == p.level() && p.distanceToSqr(a.center.getX(), a.center.getY(), a.center.getZ()) < 40 * 40) {
                if (a.mediated.add(p.getUUID())) {
                    a.present.add(p.getUUID());
                    ClanService.tell(p, "Voce acalmou os animos. O cla reconhecera isso.", ChatFormatting.GREEN);
                } else ClanService.tell(p, "Voce ja mediou esta discussao.", ChatFormatting.GRAY);
                return true;
            }
        }
        return false;
    }

    private static String title(Type t) {
        return switch (t) {
            case INVASAO -> "Invasao do bairro";
            case ATAQUE_NUKENIN -> "Defesa de Konoha";
            case REUNIAO -> "Reuniao de lideres";
            case DISPUTA -> "Disputa entre clas";
            case TORNEIO -> "Torneio do cla";
            case AJUDA -> "Pedido de ajuda";
            case CONFLITO -> "Conflito entre membros";
        };
    }

    private static void broadcast(ServerLevel lv, Active a, String msg, ChatFormatting color) {
        for (ServerPlayer p : lv.players()) {
            if (p.distanceToSqr(a.center.getX(), a.center.getY(), a.center.getZ()) < 180 * 180) {
                p.sendSystemMessage(Component.literal("[Evento] " + msg).withStyle(color));
            }
        }
    }

    /** Usado pelo comando de administrador para testar eventos. */
    public static boolean forceStart(MinecraftServer s, ServerPlayer near) {
        ClanSavedData data = ClanSavedData.get(s);
        District best = null;
        double bd = Double.MAX_VALUE;
        for (District d : data.districts.values()) {
            if (!d.built || !d.dim.equals(near.level().dimension().location().toString())) continue;
            double dist = near.distanceToSqr(d.x, d.baseY, d.z);
            if (dist < bd) { bd = dist; best = d; }
        }
        if (best == null) return false;
        Type[] v = Type.values();
        ServerLevel lv = DistrictGenerator.level(s, best);
        return start(lv, best, v[lv.random.nextInt(v.length)], lv.getGameTime());
    }
}
