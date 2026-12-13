package br.narutoto.clanexpansion;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ClanConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MAX_VILLAGES;
    public static final ForgeConfigSpec.IntValue MEMBERS_PER_DISTRICT;
    public static final ForgeConfigSpec.IntValue GUARDS_PER_DISTRICT;
    public static final ForgeConfigSpec.IntValue POPULATE_INTERVAL_TICKS;
    public static final ForgeConfigSpec.IntValue ACTIVE_RADIUS;
    public static final ForgeConfigSpec.IntValue EVENT_INTERVAL_TICKS;
    public static final ForgeConfigSpec.BooleanValue GENERATE_DISTRICTS;
    public static final ForgeConfigSpec.BooleanValue EVENTS_ENABLED;
    public static final ForgeConfigSpec.IntValue MISSION_BOARD_COOLDOWN_TICKS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("mundo");
        GENERATE_DISTRICTS = b.comment("Gerar os bairros dos clas nas vilas de Konoha.").define("gerarBairros", true);
        MAX_VILLAGES = b.comment("Maximo de vilas de Konoha por mundo que recebem bairros (limita o peso no mundo).").defineInRange("maxVilas", 3, 1, 50);
        b.pop();
        b.push("npcs");
        MEMBERS_PER_DISTRICT = b.comment("Membros comuns por bairro (alem do lider, 3 subchefes e guardas).").defineInRange("membrosPorBairro", 5, 0, 12);
        GUARDS_PER_DISTRICT = b.defineInRange("guardasPorBairro", 4, 0, 8);
        POPULATE_INTERVAL_TICKS = b.comment("Intervalo entre reposicoes de NPCs de um bairro (so ocorre com jogador proximo).").defineInRange("intervaloReposicao", 1200, 200, 72000);
        ACTIVE_RADIUS = b.comment("Raio (blocos) em que um jogador ativa a geracao/reposicao de um bairro.").defineInRange("raioAtivo", 112, 48, 256);
        b.pop();
        b.push("eventos");
        EVENTS_ENABLED = b.define("eventosAtivos", true);
        EVENT_INTERVAL_TICKS = b.comment("Intervalo minimo entre eventos aleatorios (ticks).").defineInRange("intervaloEventos", 18000, 1200, 720000);
        b.pop();
        b.push("missoes");
        MISSION_BOARD_COOLDOWN_TICKS = b.comment("Tempo para o lider oferecer novas missoes depois de uma entrega.").defineInRange("cooldownMissao", 600, 0, 72000);
        b.pop();
        SPEC = b.build();
    }

    private ClanConfig() {}
}
