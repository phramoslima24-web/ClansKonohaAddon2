package br.narutoto.clanexpansion.mission;

import br.narutoto.clanexpansion.ClanConfig;
import br.narutoto.clanexpansion.clan.Achievements;
import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.clan.ClanService;
import br.narutoto.clanexpansion.clan.Promotion;
import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.npc.ClanRelations;
import br.narutoto.clanexpansion.npc.Role;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.*;

/** Quadro de missoes do cla: geracao, aceitar, progresso, entrega e recompensas (progresso salvo no perfil). */
public final class MissionManager {
    private static final Map<UUID, List<String>> OFFERS = new HashMap<>();

    private MissionManager() {}

    public static void clearTransient() { OFFERS.clear(); }

    private static double scale(int tier) { return 1.0 + 0.2 * Math.max(0, tier - 1); }

    private static int scaledCount(MissionTemplate t, int tier) {
        if (t.type() == MissionType.COLLECT || t.type() == MissionType.BOUNTY || t.type() == MissionType.INVESTIGATE) return t.count();
        return (int) Math.round(t.count() * scale(tier));
    }

    // ---------------- quadro ----------------

    public static void openBoard(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null) { ClanService.tell(p, "Voce nao pertence a nenhum cla do NarutoTo.", ChatFormatting.RED); return; }
        if (pr.traitor || pr.hostileClans.contains(c.id) || pr.repClan <= -100) {
            ClanService.tell(p, "O cla nao confia mais em voce. Nao ha missoes para voce aqui.", ChatFormatting.RED);
            return;
        }
        if (!ClanService.nearLeader(p, pr)) { ClanService.tell(p, "Fale com o lider do seu cla para receber missoes.", ChatFormatting.YELLOW); return; }
        if (pr.hasMission()) { status(p); return; }
        long now = p.serverLevel().getGameTime();
        if (now < pr.nextBoardTime) {
            ClanService.tell(p, "O lider ainda esta organizando novas missoes. Volte em " + ((pr.nextBoardTime - now) / 20 + 1) + "s.", ChatFormatting.YELLOW);
            return;
        }
        int lo = Math.max(0, pr.rank - 1);
        List<MissionTemplate> pool = new ArrayList<>();
        for (MissionTemplate t : MissionTemplate.ALL) if (t.minRank() <= pr.rank && t.minRank() >= lo && !t.id().equals(pr.lastTemplate)) pool.add(t);
        Collections.shuffle(pool, new Random(p.getRandom().nextLong()));
        List<MissionTemplate> pick = new ArrayList<>();
        Set<MissionType> used = new HashSet<>();
        for (MissionTemplate t : pool) if (pick.size() < 3 && used.add(t.type())) pick.add(t);
        for (MissionTemplate t : pool) if (pick.size() < 3 && !pick.contains(t)) pick.add(t);
        List<String> ids = new ArrayList<>();
        int tier = NarutoBridge.rankTier(p);
        p.sendSystemMessage(Component.literal("=== Missoes do cla " + c.display + " (" + ClanRankName(pr) + ") ===").withStyle(c.color, ChatFormatting.BOLD));
        for (int i = 0; i < pick.size(); i++) {
            MissionTemplate t = pick.get(i);
            ids.add(t.id());
            int need = scaledCount(t, tier);
            p.sendSystemMessage(Component.literal((i + 1) + ". " + t.title() + " - " + t.desc() + " (" + need + ") ").withStyle(ChatFormatting.WHITE)
                    .append(ClanService.button("Aceitar", "/clan aceitar " + (i + 1), ChatFormatting.GREEN)));
        }
        OFFERS.put(p.getUUID(), ids);
    }

    private static String ClanRankName(PlayerProfile pr) { return br.narutoto.clanexpansion.clan.ClanRank.of(pr.rank).display; }

    public static void accept(ServerPlayer p, int idx) {
        PlayerProfile pr = ClanService.profile(p);
        List<String> ids = OFFERS.get(p.getUUID());
        if (pr.hasMission()) { ClanService.tell(p, "Voce ja tem uma missao ativa.", ChatFormatting.YELLOW); return; }
        if (ids == null || idx < 1 || idx > ids.size()) { ClanService.tell(p, "Abra o quadro de missoes com o lider primeiro.", ChatFormatting.YELLOW); return; }
        MissionTemplate t = MissionTemplate.byId(ids.get(idx - 1));
        if (t == null) return;
        OFFERS.remove(p.getUUID());
        int tier = NarutoBridge.rankTier(p);
        CompoundTag m = new CompoundTag();
        m.putString("id", t.id());
        m.putString("type", t.type().name());
        m.putInt("need", scaledCount(t, tier));
        m.putInt("have", 0);
        m.putInt("phase", 0);
        m.putBoolean("done", false);
        ServerLevel level = p.serverLevel();
        switch (t.type()) {
            case INVESTIGATE, OPERATION -> {
                double ang = p.getRandom().nextDouble() * Math.PI * 2;
                int dist = (t.type() == MissionType.INVESTIGATE ? 60 : 80) + 15 * pr.rank;
                m.putInt("tx", (int) (p.getX() + Math.cos(ang) * dist));
                m.putInt("tz", (int) (p.getZ() + Math.sin(ang) * dist));
            }
            case BOUNTY -> {
                Entity e = spawnBounty(level, p, pr);
                if (e == null) { ClanService.tell(p, "Nao foi possivel preparar a caçada agora. Tente novamente.", ChatFormatting.RED); return; }
                m.putString("bounty", e.getUUID().toString());
                m.putInt("tx", e.getBlockX());
                m.putInt("tz", e.getBlockZ());
            }
            case PROTECT -> {
                Mob ally = spawnAlly(level, p, pr);
                if (ally == null) { ClanService.tell(p, "Nao foi possivel convocar o membro a proteger.", ChatFormatting.RED); return; }
                m.putString("ally", ally.getUUID().toString());
            }
            default -> { }
        }
        pr.mission = m;
        pr.lastTemplate = t.id();
        ClanService.dirty(p);
        ClanService.tell(p, "Missao aceita: " + t.title(), ChatFormatting.GREEN);
        status(p);
    }

    public static void abandon(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        if (!pr.hasMission()) { ClanService.tell(p, "Voce nao tem missao ativa.", ChatFormatting.YELLOW); return; }
        cleanup(p, pr);
        pr.mission = new CompoundTag();
        ClanService.addRepClan(p, -5);
        ClanService.tell(p, "Missao abandonada.", ChatFormatting.GRAY);
    }

    private static void cleanup(ServerPlayer p, PlayerProfile pr) {
        CompoundTag m = pr.mission;
        ServerLevel level = p.serverLevel();
        for (String key : new String[]{"ally", "bounty"}) {
            if (m.contains(key)) {
                try {
                    Entity e = level.getEntity(UUID.fromString(m.getString(key)));
                    if (e != null) e.discard();
                } catch (IllegalArgumentException ignored) { }
            }
        }
    }

    public static void status(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        if (!pr.hasMission()) { ClanService.tell(p, "Nenhuma missao ativa.", ChatFormatting.GRAY); return; }
        CompoundTag m = pr.mission;
        MissionTemplate t = MissionTemplate.byId(m.getString("id"));
        if (t == null) return;
        String prog = t.type() == MissionType.COLLECT ? "entregue " + m.getInt("need") + "x " + itemName(t.target())
                : m.getInt("have") + "/" + m.getInt("need");
        String extra = "";
        if ((t.type() == MissionType.INVESTIGATE || t.type() == MissionType.OPERATION) && m.getInt("phase") == 0)
            extra = " - va ate X " + m.getInt("tx") + " Z " + m.getInt("tz");
        ClanService.tell(p, "Missao: " + t.title() + " [" + prog + "]" + extra + (m.getBoolean("done") ? " - CONCLUIDA, entregue ao lider!" : ""), ChatFormatting.AQUA);
        p.sendSystemMessage(ClanService.button("Entregar", "/clan entregar", ChatFormatting.GREEN).append(Component.literal(" ")).append(ClanService.button("Abandonar", "/clan abandonar", ChatFormatting.RED)));
    }

    private static String itemName(String id) {
        Item it = NarutoBridge.item(id);
        return it == Items.AIR ? id : it.getDescription().getString();
    }

    // ---------------- entrega ----------------

    public static void turnIn(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        Clan c = pr.clan();
        if (c == null || !pr.hasMission()) { ClanService.tell(p, "Voce nao tem missao para entregar.", ChatFormatting.YELLOW); return; }
        if (!ClanService.nearLeader(p, pr)) { ClanService.tell(p, "Entregue a missao ao lider do cla.", ChatFormatting.YELLOW); return; }
        CompoundTag m = pr.mission;
        MissionTemplate t = MissionTemplate.byId(m.getString("id"));
        if (t == null) { pr.mission = new CompoundTag(); return; }
        if (t.type() == MissionType.COLLECT) {
            Item item = NarutoBridge.item(t.target());
            int need = m.getInt("need");
            if (item == Items.AIR || count(p, item) < need) {
                ClanService.tell(p, "Voce ainda nao tem " + need + "x " + itemName(t.target()) + ".", ChatFormatting.YELLOW);
                return;
            }
            remove(p, item, need);
        } else if (!m.getBoolean("done")) {
            ClanService.tell(p, "A missao ainda nao foi concluida.", ChatFormatting.YELLOW);
            return;
        }
        cleanup(p, pr);
        double mult = (pr.repClan >= 300 ? 1.2 : 1.0) * (1.0 + 0.1 * Math.max(0, NarutoBridge.rankTier(p) - 1));
        pr.mission = new CompoundTag();
        pr.missionsDone++;
        pr.techPoints += t.points();
        pr.nextBoardTime = p.serverLevel().getGameTime() + ClanConfig.MISSION_BOARD_COOLDOWN_TICKS.get();
        ClanService.addRepClan(p, (int) Math.round(t.repClan() * mult));
        if (t.repKonoha() > 0) ClanService.addRepKonoha(p, (int) Math.round(t.repKonoha() * mult));
        ClanService.addFame(p, t.fame());
        NarutoBridge.addMoney(p, Math.round(t.money() * mult));
        p.giveExperiencePoints(20 + 10 * pr.rank);
        ClanService.dirty(p);
        ClanService.tell(p, "Missao concluida: " + t.title() + "! +" + t.points() + " ponto(s) de tecnica.", ChatFormatting.GREEN);
        Achievements.check(p);
        String req = Promotion.requirement(p, pr);
        if (pr.rank < 3 && req != null && req.isEmpty()) ClanService.tell(p, "Voce ja pode pedir promocao: /clan promocao", ChatFormatting.GOLD);
    }

    private static int count(ServerPlayer p, Item item) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) if (s.is(item)) n += s.getCount();
        return n;
    }

    private static void remove(ServerPlayer p, Item item, int n) {
        for (ItemStack s : p.getInventory().items) {
            if (n <= 0) break;
            if (s.is(item)) { int r = Math.min(n, s.getCount()); s.shrink(r); n -= r; }
        }
    }

    // ---------------- progresso ----------------

    public static void onKill(ServerPlayer p, LivingEntity victim) {
        PlayerProfile pr = ClanService.profile(p);
        if (!pr.hasMission() || pr.mission.getBoolean("done")) return;
        CompoundTag m = pr.mission;
        MissionType type = MissionType.valueOf(m.getString("type"));
        String me = p.getUUID().toString();
        boolean hit = false;
        switch (type) {
            case KILL_MOBS -> hit = victim instanceof Enemy && !ClanRelations.isAddonNpc(victim) && !victim.getPersistentData().contains("ce_hunter");
            case KILL_NINJA -> hit = NarutoBridge.isMissingNinEntity(victim);
            case OPERATION -> hit = m.getInt("phase") == 1 && me.equals(victim.getPersistentData().getString("ce_mission"));
            case PROTECT -> hit = me.equals(victim.getPersistentData().getString("ce_mission"));
            case BOUNTY -> { if (me.equals(victim.getPersistentData().getString("ce_bounty"))) { m.putInt("have", 1); hit = false; finish(p, pr); return; } }
            default -> { }
        }
        if (hit) {
            m.putInt("have", m.getInt("have") + 1);
            check(p, pr);
        }
    }

    public static void onDamage(ServerPlayer p, float amount) {
        PlayerProfile pr = ClanService.profile(p);
        if (!pr.hasMission() || pr.mission.getBoolean("done")) return;
        if (!pr.mission.getString("type").equals(MissionType.TRAIN.name())) return;
        CompoundTag m = pr.mission;
        m.putInt("have", Math.min(m.getInt("need"), m.getInt("have") + Math.round(amount)));
        check(p, pr);
    }

    private static void check(ServerPlayer p, PlayerProfile pr) {
        CompoundTag m = pr.mission;
        int have = m.getInt("have"), need = m.getInt("need");
        if (have >= need) finish(p, pr);
        else {
            ClanService.dirty(p);
            if (have % Math.max(1, need / 5) == 0 || need <= 10) p.displayClientMessage(Component.literal("Missao: " + have + "/" + need).withStyle(ChatFormatting.AQUA), true);
        }
    }

    private static void finish(ServerPlayer p, PlayerProfile pr) {
        pr.mission.putBoolean("done", true);
        // protegido: o membro some quando a missao termina
        cleanupAlly(p, pr);
        ClanService.dirty(p);
        ClanService.tell(p, "Objetivo concluido! Volte ao lider do cla e use /clan entregar.", ChatFormatting.GREEN);
    }

    private static void cleanupAlly(ServerPlayer p, PlayerProfile pr) {
        if (!pr.mission.contains("ally")) return;
        try {
            Entity e = p.serverLevel().getEntity(UUID.fromString(pr.mission.getString("ally")));
            if (e != null) e.discard();
        } catch (IllegalArgumentException ignored) { }
    }

    // ---------------- tick (a cada 20 ticks) ----------------

    public static void tick(ServerPlayer p) {
        PlayerProfile pr = ClanService.profile(p);
        if (!pr.hasMission() || pr.mission.getBoolean("done")) return;
        CompoundTag m = pr.mission;
        MissionType type = MissionType.valueOf(m.getString("type"));
        ServerLevel level = p.serverLevel();
        String me = p.getUUID().toString();
        switch (type) {
            case INVESTIGATE -> {
                if (m.getInt("phase") == 0 && near(p, m)) {
                    m.putInt("phase", 1);
                    ClanService.tell(p, "Voce encontrou rastros... e uma emboscada!", ChatFormatting.RED);
                    for (int i = 0; i < 3; i++) spawnEnemy(level, p.blockPosition(), 10, me, null);
                    m.putInt("have", 1);
                    finish(p, pr);
                }
            }
            case OPERATION -> {
                if (m.getInt("phase") == 0 && near(p, m)) {
                    m.putInt("phase", 1);
                    ClanService.tell(p, "Alvo localizado! Elimine as forcas inimigas.", ChatFormatting.RED);
                }
                if (m.getInt("phase") == 1 && level.getGameTime() % 100 < 20) refill(level, p, m, me, p.blockPosition(), 3);
            }
            case PROTECT -> {
                Entity ally = null;
                try { ally = level.getEntity(UUID.fromString(m.getString("ally"))); } catch (IllegalArgumentException ignored) { }
                if (ally == null || !ally.isAlive()) {
                    ClanService.tell(p, "O membro que voce protegia caiu. Missao fracassada!", ChatFormatting.RED);
                    pr.mission = new CompoundTag();
                    ClanService.addRepClan(p, -10);
                    return;
                }
                if (level.getGameTime() % 300 < 20) refill(level, p, m, me, ally.blockPosition(), 2);
            }
            case BOUNTY -> {
                Entity b = null;
                try { b = level.getEntity(UUID.fromString(m.getString("bounty"))); } catch (IllegalArgumentException ignored) { }
                if (b != null && b.isAlive()) {
                    p.displayClientMessage(Component.literal("Alvo a " + (int) p.distanceTo(b) + " blocos (X " + b.getBlockX() + " Z " + b.getBlockZ() + ")").withStyle(ChatFormatting.GOLD), true);
                } else if (level.hasChunkAt(new BlockPos(m.getInt("tx"), 64, m.getInt("tz")))) {
                    Entity e = spawnBounty(level, p, pr);
                    if (e != null) m.putString("bounty", e.getUUID().toString());
                }
            }
            default -> { }
        }
    }

    private static boolean near(ServerPlayer p, CompoundTag m) {
        double dx = p.getX() - m.getInt("tx"), dz = p.getZ() - m.getInt("tz");
        return dx * dx + dz * dz < 64;
    }

    private static void refill(ServerLevel level, ServerPlayer p, CompoundTag m, String me, BlockPos center, int perWave) {
        int alive = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48), e -> me.equals(e.getPersistentData().getString("ce_mission"))).size();
        int missing = m.getInt("need") - m.getInt("have") - alive;
        for (int i = 0; i < Math.min(perWave, missing) && alive + i < 6; i++) spawnEnemy(level, center, 12, me, null);
    }

    // ---------------- spawns ----------------

    private static BlockPos ground(ServerLevel level, int x, int z) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    public static Mob spawnEnemy(ServerLevel level, BlockPos near, int radius, String missionOwner, String bountyOwner) {
        EntityType<?> et = NarutoBridge.entityType("narutoto:missing_nin");
        if (et == null) et = EntityType.ZOMBIE;
        Entity e = et.create(level);
        if (!(e instanceof Mob m)) { if (e != null) e.discard(); return null; }
        for (int tries = 0; tries < 6; tries++) {
            int x = near.getX() + level.random.nextInt(radius * 2 + 1) - radius;
            int z = near.getZ() + level.random.nextInt(radius * 2 + 1) - radius;
            if (!level.hasChunkAt(new BlockPos(x, 64, z))) continue;
            BlockPos g = ground(level, x, z);
            m.moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, level.random.nextFloat() * 360f, 0);
            if (missionOwner != null) m.getPersistentData().putString("ce_mission", missionOwner);
            if (bountyOwner != null) m.getPersistentData().putString("ce_bounty", bountyOwner);
            m.getPersistentData().putLong("ce_expire", level.getGameTime() + 24000);
            level.addFreshEntity(m);
            return m;
        }
        m.discard();
        return null;
    }

    private static Entity spawnBounty(ServerLevel level, ServerPlayer p, PlayerProfile pr) {
        BlockPos base = p.blockPosition().offset(level.random.nextInt(41) - 20, 0, 45 + level.random.nextInt(10));
        Mob m = spawnEnemy(level, base, 6, null, p.getUUID().toString());
        if (m == null) return null;
        AttributeInstance hp = m.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) { hp.setBaseValue(hp.getBaseValue() * 2.5); m.setHealth(m.getMaxHealth()); }
        m.setCustomName(Component.literal("Nukenin Procurado").withStyle(ChatFormatting.DARK_RED));
        m.setCustomNameVisible(true);
        m.setPersistenceRequired();
        m.getPersistentData().putLong("ce_expire", level.getGameTime() + 72000);
        return m;
    }

    private static Mob spawnAlly(ServerLevel level, ServerPlayer p, PlayerProfile pr) {
        Clan c = pr.clan();
        EntityType<?> et = NarutoBridge.entityType(c.memberType);
        if (et == null) et = NarutoBridge.entityType("narutoto:konoha_genin");
        if (et == null) return null;
        Entity e = et.create(level);
        if (!(e instanceof Mob m)) { if (e != null) e.discard(); return null; }
        m.moveTo(p.getX() + 1.5, p.getY(), p.getZ() + 1.5, p.getYRot(), 0);
        CompoundTag t = m.getPersistentData();
        t.putString("ce_clan", c.id);
        t.putInt("ce_role", Role.MEMBRO.ordinal());
        t.putString("ce_follow", p.getUUID().toString());
        t.putLong("ce_expire", level.getGameTime() + 36000);
        m.setCustomName(Component.literal("Membro a proteger").withStyle(c.color));
        m.setCustomNameVisible(true);
        m.setPersistenceRequired();
        level.addFreshEntity(m);
        return m;
    }
}
