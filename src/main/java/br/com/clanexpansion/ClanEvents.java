package br.com.clanexpansion;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=ClanExpansion.MOD_ID,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class ClanEvents {
    private ClanEvents() {}
    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone event) {
        CompoundTag oldRoot=event.getOriginal().getPersistentData();
        if(oldRoot.contains(ClanProfile.ROOT)) event.getEntity().getPersistentData().put(ClanProfile.ROOT,oldRoot.getCompound(ClanProfile.ROOT).copy());
    }
}
