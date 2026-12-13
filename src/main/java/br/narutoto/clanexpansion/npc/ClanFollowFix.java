package br.narutoto.clanexpansion.npc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

import java.util.UUID;

final class ClanFollowFix {
    private ClanFollowFix() {}

    static void clearIfOffline(Mob m, ServerLevel level) {
        try {
            UUID id = UUID.fromString(m.getPersistentData().getString("ce_follow"));
            if (level.getServer().getPlayerList().getPlayer(id) == null) m.getPersistentData().remove("ce_follow");
        } catch (IllegalArgumentException ex) {
            m.getPersistentData().remove("ce_follow");
        }
    }
}
