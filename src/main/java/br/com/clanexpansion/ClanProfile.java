package br.com.clanexpansion;

import java.util.Locale;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;

public final class ClanProfile {
    private ClanProfile() {}

    public static final String ROOT = "ClanExpansion";
    public static final String[] CLANS = {"uchiha", "uzumaki", "hyuga", "nara"};

    public static CompoundTag data(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT)) root.put(ROOT, new CompoundTag());
        return root.getCompound(ROOT);
    }

    public static String clan(ServerPlayer player) {
        CompoundTag tag = data(player);
        String saved = tag.getString("clan");
        if (isClan(saved)) return saved;

        for (String clan : CLANS) {
            Advancement advancement = player.server.getAdvancements()
                    .getAdvancement(new ResourceLocation("narutoto", clan + "_clan"));
            if (advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                tag.putString("clan", clan);
                return clan;
            }
        }
        return "";
    }

    public static boolean isClan(String value) {
        for (String clan : CLANS) if (clan.equals(value)) return true;
        return false;
    }

    public static boolean isJounin(ServerPlayer player) {
        Advancement advancement = player.server.getAdvancements()
                .getAdvancement(new ResourceLocation("narutoto", "jonin"));
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    public static boolean isKonohaNinja(String id) {
        return id.startsWith("narutoto:konoha_") || id.equals("narutoto:konoha_anbu");
    }

    public static boolean isClanNpc(String id, String clan) {
        return switch (clan) {
            case "uchiha" -> id.equals("narutoto:uchiha_npc_1") ||
                    id.equals("narutoto:uchiha_npc_2") || id.equals("narutoto:uchiha_npc_3");
            case "hyuga" -> id.equals("narutoto:hyuga_npc");
            default -> false; // O pacote 0.4.1 não contém NPCs registrados identificáveis de Nara/Uzumaki.
        };
    }

    public static String rank(ServerPlayer player) {
        return data(player).getString("clanRank").isEmpty() ? "Recruta" : data(player).getString("clanRank");
    }

    public static int reputation(ServerPlayer player, String key) {
        return data(player).getInt(key);
    }

    public static void addReputation(ServerPlayer player, String key, int amount) {
        CompoundTag tag = data(player);
        tag.putInt(key, Math.max(-1000, Math.min(1000, tag.getInt(key) + amount)));
        if ("worldFame".equals(key) && tag.getInt(key) >= 500) ClanAchievements.award(player,"world_legend");
    }

    public static void setClan(ServerPlayer player, String clan) {
        data(player).putString("clan", clan.toLowerCase(Locale.ROOT));
    }
}
