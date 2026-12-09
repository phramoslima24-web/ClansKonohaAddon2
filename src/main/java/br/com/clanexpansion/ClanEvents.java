package br.com.clanexpansion;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.nbt.CompoundTag;

@Mod.EventBusSubscriber(modid = ClanExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClanEvents {
    private ClanEvents() {}

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        Entity victim = event.getEntity();
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(victim.getType());
        if (key == null) return;
        String id = key.toString();
        CompoundTag d = ClanProfile.data(killer);
        String clan = ClanProfile.clan(killer);

        if (d.getBoolean("clanPurgeActive") && ClanProfile.isClanNpc(id, clan)) {
            int count = d.getInt("clanPurgeCount") + 1;
            d.putInt("clanPurgeCount", count);
            killer.sendSystemMessage(net.minecraft.network.chat.Component.literal("Missão do clã: " + count + "/30"));
            if (count >= 30) {
                d.putBoolean("clanPurgeActive", false);
                d.putBoolean("clanPurgeDone", true);
                d.putBoolean("clanTraitor", true);
                d.putInt("repClan", -1000);
                d.putInt("repKonoha", d.getInt("repKonoha") + 100);
                d.putInt("worldFame", d.getInt("worldFame") + 100);
                killer.sendSystemMessage(net.minecraft.network.chat.Component.literal("Missão concluída. Sua reputação com o clã foi destruída."));
            }
        }

        if (d.getBoolean("revoltActive") && ClanProfile.isKonohaNinja(id)) {
            int count = d.getInt("revoltCount") + 1;
            d.putInt("revoltCount", count);
            killer.sendSystemMessage(net.minecraft.network.chat.Component.literal("Revolta: " + count + "/40"));
            if (count >= 40) {
                d.putBoolean("revoltActive", false);
                d.putBoolean("revoltDone", true);
                d.putInt("repKonoha", -1000);
                d.putInt("repClan", d.getInt("repClan") + 50);
                d.putInt("worldFame", d.getInt("worldFame") + 100);
                killer.sendSystemMessage(net.minecraft.network.chat.Component.literal("Revolta concluída. Sua reputação com Konoha caiu ao mínimo."));
            }
        }

        if (d.getBoolean("contractActive") && victim.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER) {
            int count = d.getInt("contractCount") + 1;
            d.putInt("contractCount", count);
            killer.sendSystemMessage(net.minecraft.network.chat.Component.literal("Contrato do clã: " + count + "/5"));
            if (count >= 5) {
                d.putBoolean("contractActive", false);
                d.putInt("missionsCompleted", d.getInt("missionsCompleted") + 1);
                ClanProfile.addReputation(killer, "repClan", 10);
                ClanProfile.addReputation(killer, "worldFame", 1);
                killer.sendSystemMessage(net.minecraft.network.chat.Component.literal("Contrato concluído. +1 missão registrada e +10 de reputação do clã."));
            }
        }
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        CompoundTag oldRoot = event.getOriginal().getPersistentData();
        if (oldRoot.contains(ClanProfile.ROOT)) {
            event.getEntity().getPersistentData().put(ClanProfile.ROOT, oldRoot.getCompound(ClanProfile.ROOT).copy());
        }
    }
}
