package br.narutoto.clanexpansion;

import br.narutoto.clanexpansion.command.ClanCommands;
import br.narutoto.clanexpansion.event.ClanEvents;
import br.narutoto.clanexpansion.npc.NpcEvents;
import br.narutoto.clanexpansion.world.VillageDetector;
import br.narutoto.clanexpansion.mission.MissionEvents;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

/** Addon independente: integra-se ao NarutoTo apenas em tempo de execucao (registry, tags, reflexao). */
@Mod("narutoto_clanexpansion")
public class ClanExpansionMod {
    public static final String MODID = "narutoto_clanexpansion";

    public ClanExpansionMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ClanConfig.SPEC);
        MinecraftForge.EVENT_BUS.register(new ClanCommands());
        MinecraftForge.EVENT_BUS.register(new VillageDetector());
        MinecraftForge.EVENT_BUS.register(new NpcEvents());
        MinecraftForge.EVENT_BUS.register(new MissionEvents());
        MinecraftForge.EVENT_BUS.register(new ClanEvents());
    }
}
