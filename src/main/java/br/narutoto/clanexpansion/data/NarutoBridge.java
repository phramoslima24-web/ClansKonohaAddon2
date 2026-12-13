package br.narutoto.clanexpansion.data;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Ponte com o NarutoTo original. Tudo e feito por registry/tags/reflexao, de modo que o addon
 * compila sem o JAR original e continua funcionando se algum campo nao existir (valores padrao).
 */
public final class NarutoBridge {
    private static boolean initDone;
    private static Capability<Object> cap;
    private static Field fShowRank, fNinjaLevel, fMissing, fMoney;
    private static Method mSync;

    private NarutoBridge() {}

    @SuppressWarnings("unchecked")
    private static synchronized void init() {
        if (initDone) return;
        initDone = true;
        try {
            Class<?> vars = Class.forName("net.mcreator.narutoto.network.NarutotoModVariables");
            cap = (Capability<Object>) vars.getField("PLAYER_VARIABLES_CAPABILITY").get(null);
            Class<?> pv = Class.forName("net.mcreator.narutoto.network.NarutotoModVariables$PlayerVariables");
            fShowRank = field(pv, "show_rank");
            fNinjaLevel = field(pv, "ninja_level");
            fMissing = field(pv, "if_missing_nin");
            fMoney = field(pv, "money");
            try { mSync = pv.getMethod("syncPlayerVariables", Entity.class); } catch (Throwable ignored) { }
        } catch (Throwable t) {
            cap = null;
        }
    }

    private static Field field(Class<?> c, String n) {
        try { return c.getField(n); } catch (Throwable t) { return null; }
    }

    private static Object vars(Player p) {
        init();
        if (cap == null) return null;
        try { return p.getCapability(cap).resolve().orElse(null); } catch (Throwable t) { return null; }
    }

    public static boolean isLoaded() { init(); return cap != null; }

    public static double getDouble(Player p, Field f) {
        Object o = vars(p);
        if (o == null || f == null) return 0;
        try { return f.getDouble(o); } catch (Throwable t) { return 0; }
    }

    /** 0 = sem rank, 1 = Genin, 2 = Chunin, 3 = Jounin, 4 = Kage */
    public static int rankTier(Player p) {
        init();
        int r = (int) getDouble(p, fShowRank);
        if (p instanceof ServerPlayer sp) {
            if (r < 3 && hasAdvancement(sp, "narutoto:jonin")) r = 3;
            if (r < 2 && hasAdvancement(sp, "narutoto:chunin")) r = 2;
            if (r < 1 && hasAdvancement(sp, "narutoto:genin")) r = 1;
        }
        return Math.max(0, Math.min(4, r));
    }

    public static boolean isJounin(Player p) { return rankTier(p) >= 3; }

    public static int ninjaLevel(Player p) { init(); return (int) getDouble(p, fNinjaLevel); }

    public static boolean isMissingNin(Player p) {
        Object o = vars(p);
        if (o == null || fMissing == null) return false;
        try { return fMissing.getBoolean(o); } catch (Throwable t) { return false; }
    }

    public static void addMoney(Player p, double amount) {
        Object o = vars(p);
        if (o == null || fMoney == null) return;
        try {
            fMoney.setDouble(o, fMoney.getDouble(o) + amount);
            if (mSync != null) mSync.invoke(o, p);
        } catch (Throwable ignored) { }
    }

    public static boolean hasAdvancement(ServerPlayer sp, String id) {
        try {
            Advancement adv = sp.server.getAdvancements().getAdvancement(new ResourceLocation(id));
            return adv != null && sp.getAdvancements().getOrStartProgress(adv).isDone();
        } catch (Throwable t) {
            return false;
        }
    }

    public static String typeId(Entity e) {
        ResourceLocation rl = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return rl == null ? "" : rl.toString();
    }

    public static boolean hasEntityTag(Entity e, String tagId) {
        try {
            return e.getType().is(TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(tagId)));
        } catch (Throwable t) {
            return false;
        }
    }

    /** Ninja de Konoha original (nao conta NPCs criados pelo addon, que carregam a tag ce_clan). */
    public static boolean isKonohaNinja(Entity e) {
        if (e.getPersistentData().contains("ce_clan")) return false;
        if (hasEntityTag(e, "forge:konoha_ninja")) return true;
        String id = typeId(e);
        return id.startsWith("narutoto:konoha_");
    }

    public static boolean isMissingNinEntity(Entity e) {
        return hasEntityTag(e, "forge:missing_nin") || hasEntityTag(e, "forge:bad_ninja");
    }

    public static EntityType<?> entityType(String id) {
        try {
            ResourceLocation rl = new ResourceLocation(id);
            if (ForgeRegistries.ENTITY_TYPES.containsKey(rl)) return ForgeRegistries.ENTITY_TYPES.getValue(rl);
        } catch (Throwable ignored) { }
        return null;
    }

    public static Item item(String id) {
        try {
            Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
            return it == null ? Items.AIR : it;
        } catch (Throwable t) {
            return Items.AIR;
        }
    }
}
