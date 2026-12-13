package br.narutoto.clanexpansion.npc;

import br.narutoto.clanexpansion.ClanConfig;
import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.District;
import br.narutoto.clanexpansion.data.NarutoBridge;
import br.narutoto.clanexpansion.npc.goals.*;
import br.narutoto.clanexpansion.world.DistrictGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;

import java.util.*;

/** Cria e repoe os NPCs dos bairros (com limites), reaproveitando os tipos de entidade do NarutoTo. */
public final class NpcManager {
    private NpcManager() {}

    public static void tick(MinecraftServer server) {
        ClanSavedData data = ClanSavedData.get(server);
        long now = server.overworld().getGameTime();
        int interval = ClanConfig.POPULATE_INTERVAL_TICKS.get();
        for (District d : data.districts.values()) {
            if (!d.built || now - d.lastPopulate < interval) continue;
            ServerLevel level = DistrictGenerator.level(server, d);
            if (level == null || !DistrictGenerator.playerNear(level, d)) continue;
            BlockPos a = new BlockPos(d.x, level.getMinBuildHeight(), d.z);
            BlockPos b = new BlockPos(d.x + District.W, level.getMinBuildHeight(), d.z + District.D);
            if (!level.hasChunksAt(a, b)) continue;
            populate(level, d, data);
            return; // um bairro por tick
        }
    }

    public static List<Mob> membersOf(ServerLevel level, District d) {
        AABB box = new AABB(d.x - 24, d.baseY - 12, d.z - 24, d.x + District.W + 24, d.baseY + 48, d.z + District.D + 24);
        return level.getEntitiesOfClass(Mob.class, box, m -> m.getPersistentData().getLong("ce_district") == d.id
                && m.getPersistentData().getString("ce_clan").equals(d.clan.id));
    }

    public static void populate(ServerLevel level, District d, ClanSavedData data) {
        d.lastPopulate = level.getGameTime();
        data.setDirty();
        List<Mob> list = new ArrayList<>(membersOf(level, d));
        int[] count = new int[Role.values().length];
        String rec = data.leaderOf(d.clan);

        // ---- lider (sem duplicar) ----
        List<Mob> leaders = new ArrayList<>();
        for (Mob m : list) if (ClanRelations.roleOf(m) == Role.LIDER) leaders.add(m);
        Mob keep = null;
        if (rec.startsWith("npc:")) {
            for (Mob m : leaders) if (m.getUUID().toString().equals(rec.substring(4))) keep = m;
        }
        if (rec.startsWith("player:")) {
            // lider jogador: nenhum NPC pode ocupar o cargo
        } else if (keep == null && !vacancyWindow(data, d.clan, level.getGameTime())) {
            keep = leaders.isEmpty() ? null : leaders.get(0);
            if (keep == null) {
                // sucessao: promove um Subchefe 3, senao cria novo lider
                for (Mob m : list) if (ClanRelations.roleOf(m) == Role.SUBCHEFE_3) { keep = m; break; }
                if (keep != null) { promoteToLeader(keep, d, data); }
                else {
                    keep = spawn(level, d, Role.LIDER, d.leaderPost());
                    if (keep != null) { list.add(keep); data.setLeader(d.clan, "npc:" + keep.getUUID(), keep.getName().getString()); }
                }
            } else {
                data.setLeader(d.clan, "npc:" + keep.getUUID(), keep.getName().getString());
            }
        }
        for (Mob m : leaders) {
            if (m != keep) demote(m, d); // remove duplicacoes
        }
        for (Mob m : list) if (m.isAlive()) count[ClanRelations.roleOf(m).ordinal()]++;
        if (keep != null && count[Role.LIDER.ordinal()] == 0) count[Role.LIDER.ordinal()] = 1;

        // ---- subchefes, guardas e membros ----
        Role[] subs = {Role.SUBCHEFE, Role.SUBCHEFE_2, Role.SUBCHEFE_3};
        for (Role r : subs) if (count[r.ordinal()] < 1) spawn(level, d, r, d.leaderPost().offset(-3 + r.ordinal() * 3, 0, 3));
        int guards = ClanConfig.GUARDS_PER_DISTRICT.get();
        for (int i = count[Role.GUARDA.ordinal()]; i < guards; i++) spawn(level, d, Role.GUARDA, d.gatePost(i % 2).offset(0, 0, -(i / 2)));
        int members = ClanConfig.MEMBERS_PER_DISTRICT.get();
        for (int i = count[Role.MEMBRO.ordinal()]; i < members; i++) spawn(level, d, Role.MEMBRO, d.plazaPost().offset(level.random.nextInt(9) - 4, 0, level.random.nextInt(9) - 4));
    }

    private static boolean vacancyWindow(ClanSavedData data, Clan c, long now) {
        String v = data.leaderNames.get(c.id + "#vacant");
        if (v == null) return false;
        try {
            if (now - Long.parseLong(v) < 2400) return true; // 2 minutos para um jogador assumir
        } catch (NumberFormatException ignored) { }
        data.leaderNames.remove(c.id + "#vacant");
        return false;
    }

    private static void demote(Mob m, District d) {
        setRole(m, Role.SUBCHEFE_3, d.clan, nameBase(m));
    }

    public static void promoteToLeader(Mob m, District d, ClanSavedData data) {
        setRole(m, Role.LIDER, d.clan, nameBase(m));
        data.setLeader(d.clan, "npc:" + m.getUUID(), m.getName().getString());
    }

    private static String nameBase(Mob m) {
        String n = m.getPersistentData().getString("ce_name");
        return n.isEmpty() ? "Ninja" : n;
    }

    public static Mob spawn(ServerLevel level, District d, Role role, BlockPos pos) {
        Clan c = d.clan;
        String type = switch (role) {
            case LIDER -> c.leaderType;
            case GUARDA -> c.guardType;
            case MEMBRO -> c.memberType;
            default -> c.subType;
        };
        EntityType<?> et = NarutoBridge.entityType(type);
        if (et == null) et = NarutoBridge.entityType("narutoto:konoha_genin");
        if (et == null) return null;
        Entity e = et.create(level);
        if (!(e instanceof Mob m)) { if (e != null) e.discard(); return null; }
        BlockPos spot = safeSpot(level, pos, d);
        m.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.random.nextFloat() * 360f, 0f);
        String name = c.names[level.random.nextInt(c.names.length)] + " " + c.display;
        CompoundTag t = m.getPersistentData();
        t.putLong("ce_district", d.id);
        t.putLong("ce_home", d.center().asLong());
        t.putLong("ce_post", d.gatePost(0).asLong());
        t.putLong("ce_post2", d.gatePost(1).asLong());
        t.putLong("ce_train", d.trainPost().asLong());
        setRole(m, role, c, name);
        m.setPersistenceRequired();
        m.setCanPickUpLoot(false);
        level.addFreshEntity(m);
        return m;
    }

    public static void setRole(Mob m, Role role, Clan c, String baseName) {
        CompoundTag t = m.getPersistentData();
        t.putString("ce_clan", c.id);
        t.putInt("ce_role", role.ordinal());
        t.putString("ce_name", baseName);
        String shown = (role == Role.LIDER ? "Lider " : role == Role.GUARDA ? "Guarda " : role == Role.MEMBRO ? "" : role.display + " ") + baseName;
        m.setCustomName(Component.literal(shown.trim()).withStyle(c.color));
        m.setCustomNameVisible(true);
        double mult = switch (role) { case LIDER -> 2.0; case SUBCHEFE_3 -> 1.6; case SUBCHEFE_2 -> 1.35; case SUBCHEFE -> 1.15; case GUARDA -> 1.2; default -> 1.0; };
        scale(m, Attributes.MAX_HEALTH, mult);
        scale(m, Attributes.ATTACK_DAMAGE, 1.0 + (mult - 1.0) * 0.5);
        m.setHealth(m.getMaxHealth());
    }

    private static void scale(Mob m, Attribute a, double mult) {
        AttributeInstance inst = m.getAttribute(a);
        if (inst == null) return;
        CompoundTag t = m.getPersistentData();
        String key = "ce_base_" + a.getDescriptionId();
        if (!t.contains(key)) t.putDouble(key, inst.getBaseValue());
        inst.setBaseValue(t.getDouble(key) * mult);
    }

    private static BlockPos safeSpot(ServerLevel level, BlockPos p, District d) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 8; i++) {
            int dx = i == 0 ? 0 : level.random.nextInt(5) - 2;
            int dz = i == 0 ? 0 : level.random.nextInt(5) - 2;
            m.set(p.getX() + dx, d.baseY + 1, p.getZ() + dz);
            if (level.getBlockState(m).isAir() && level.getBlockState(m.above()).isAir() && !level.getBlockState(m.below()).isAir()) return m.immutable();
        }
        return new BlockPos(p.getX(), d.baseY + 1, p.getZ());
    }

    /** Instala comportamentos e restricoes quando a entidade entra no mundo (goals nao sao salvos no NBT). */
    public static void applyAi(Mob m, Clan clan) {
        boolean addon = ClanRelations.isAddonNpc(m);
        boolean has = m.targetSelector.getAvailableGoals().stream().anyMatch(w -> w.getGoal() instanceof ClanTargetGoal);
        if (has) return;
        m.targetSelector.addGoal(1, new ClanTargetGoal(m, clan));
        if (!addon) return;
        CompoundTag t = m.getPersistentData();
        Role role = ClanRelations.roleOf(m);
        if (t.contains("ce_home")) m.restrictTo(BlockPos.of(t.getLong("ce_home")), role == Role.LIDER ? 12 : 24);
        m.goalSelector.addGoal(2, new FollowLeaderGoal(m));
        if (role == Role.GUARDA && t.contains("ce_post")) {
            m.goalSelector.addGoal(3, new GuardGoal(m, BlockPos.of(t.getLong("ce_post")), BlockPos.of(t.getLong("ce_post2"))));
        }
        if ((role == Role.MEMBRO || role == Role.SUBCHEFE) && t.contains("ce_train")) {
            m.goalSelector.addGoal(6, new TrainGoal(m, BlockPos.of(t.getLong("ce_train"))));
        }
        m.goalSelector.addGoal(7, new TalkGoal(m, clan));
    }

    public static void announce(ServerLevel level, Component c) {
        for (var p : level.players()) p.sendSystemMessage(c.copy().withStyle(ChatFormatting.GRAY));
    }
}
