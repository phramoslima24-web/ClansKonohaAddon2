package br.com.clanexpansion;

import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class ClanAchievements {
    private ClanAchievements() {}
    public static void award(ServerPlayer player,String id) {
        Advancement advancement=player.server.getAdvancements().getAdvancement(new ResourceLocation(ClanExpansion.MOD_ID,id));
        if(advancement!=null) player.getAdvancements().award(advancement,"done");
    }
}
