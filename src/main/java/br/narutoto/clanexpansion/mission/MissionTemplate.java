package br.narutoto.clanexpansion.mission;

import java.util.ArrayList;
import java.util.List;

/** Modelos de missao. minRank = rank minimo do cla (0 Recruta .. 4 Lider). */
public record MissionTemplate(String id, int minRank, MissionType type, String title, String desc, String target,
                              int count, int merit, int repClan, int repKonoha, int fame, int points, int money) {

    public static final List<MissionTemplate> ALL = new ArrayList<>();

    private static void add(String id, int rank, MissionType t, String title, String desc, String target, int count,
                            int repClan, int repKonoha, int fame, int points, int money) {
        ALL.add(new MissionTemplate(id, rank, t, title, desc, target, count, 1, repClan, repKonoha, fame, points, money));
    }

    static {
        // ---- Recruta ----
        add("r0_patrulha", 0, MissionType.KILL_MOBS, "Patrulha do bairro", "Derrote monstros hostis ao redor da vila.", "", 10, 12, 4, 2, 1, 40);
        add("r0_floresta", 0, MissionType.KILL_MOBS, "Limpeza da floresta", "Elimine criaturas hostis que ameacam os arredores.", "", 15, 15, 5, 3, 1, 60);
        add("r0_lenha", 0, MissionType.COLLECT, "Lenha para o cla", "Entregue toras de carvalho para o bairro.", "minecraft:oak_log", 24, 10, 2, 1, 1, 30);
        add("r0_ferro", 0, MissionType.COLLECT, "Ferro para kunais", "Entregue lingotes de ferro ao ferreiro do cla.", "minecraft:iron_ingot", 8, 14, 3, 2, 1, 60);
        add("r0_trigo", 0, MissionType.COLLECT, "Suprimentos de campo", "Entregue trigo para as provisoes do cla.", "minecraft:wheat", 20, 9, 2, 1, 1, 25);
        add("r0_fios", 0, MissionType.COLLECT, "Fios para armadilhas", "Entregue fios de linha para as armadilhas.", "minecraft:string", 12, 11, 3, 1, 1, 35);
        add("r0_treino1", 0, MissionType.TRAIN, "Treino basico", "Cause 250 de dano treinando contra criaturas.", "", 250, 10, 2, 1, 1, 20);
        add("r0_treino2", 0, MissionType.TRAIN, "Treino de resistencia", "Cause 400 de dano em combate de treino.", "", 400, 13, 3, 2, 1, 30);
        // ---- Subchefe ----
        add("r1_fronteira", 1, MissionType.KILL_MOBS, "Defesa das fronteiras", "Derrote inimigos mais fortes nas fronteiras.", "", 25, 22, 8, 5, 2, 120);
        add("r1_proteger", 1, MissionType.PROTECT, "Proteger um membro", "Escolte um membro do cla e derrote os atacantes.", "", 6, 25, 8, 6, 2, 140);
        add("r1_investigar", 1, MissionType.INVESTIGATE, "Rastros suspeitos", "Investigue um local suspeito fora da vila.", "", 1, 20, 10, 6, 2, 100);
        add("r1_ouro", 1, MissionType.COLLECT, "Fundos do cla", "Entregue lingotes de ouro.", "minecraft:gold_ingot", 10, 20, 5, 3, 2, 120);
        add("r1_redstone", 1, MissionType.COLLECT, "Selos e mecanismos", "Entregue po de redstone.", "minecraft:redstone", 24, 18, 4, 3, 2, 90);
        add("r1_treino", 1, MissionType.TRAIN, "Treino avancado", "Cause 700 de dano em combate de treino.", "", 700, 20, 5, 3, 2, 80);
        // ---- Subchefe 2 ----
        add("r2_operacao", 2, MissionType.OPERATION, "Operacao especial", "Va ate o ponto indicado e elimine a ameaca.", "", 12, 35, 12, 10, 3, 260);
        add("r2_nukenin", 2, MissionType.KILL_NINJA, "Ninjas renegados", "Derrote Nukenins que rondam a regiao.", "", 4, 38, 10, 14, 3, 280);
        add("r2_proteger", 2, MissionType.PROTECT, "Escolta de risco", "Proteja um membro contra ondas maiores de atacantes.", "", 10, 36, 12, 8, 3, 240);
        add("r2_diamante", 2, MissionType.COLLECT, "Tesouro do cla", "Entregue diamantes.", "minecraft:diamond", 4, 32, 6, 5, 3, 300);
        add("r2_obsidiana", 2, MissionType.COLLECT, "Materiais de selamento", "Entregue obsidiana.", "minecraft:obsidian", 8, 30, 6, 4, 3, 220);
        add("r2_investigar", 2, MissionType.INVESTIGATE, "Base inimiga", "Investigue uma base distante e sobreviva a emboscada.", "", 1, 34, 14, 10, 3, 230);
        // ---- Subchefe 3 ----
        add("r3_cacada", 3, MissionType.BOUNTY, "Caca ao Nukenin", "Cace um ninja renegado perigoso.", "", 1, 60, 20, 35, 5, 600);
        add("r3_nukenin", 3, MissionType.KILL_NINJA, "Purga de renegados", "Derrote varios Nukenins.", "", 10, 55, 18, 25, 4, 520);
        add("r3_alto_risco", 3, MissionType.OPERATION, "Operacao de alto risco", "Infiltre-se e elimine uma grande forca inimiga.", "", 20, 65, 20, 30, 5, 650);
        add("r3_defesa", 3, MissionType.PROTECT, "Protecao do cla", "Proteja um importante membro do cla de ataques massivos.", "", 14, 58, 20, 20, 4, 480);
        add("r3_diamantes", 3, MissionType.COLLECT, "Reserva de guerra", "Entregue diamantes para o fundo de guerra.", "minecraft:diamond", 8, 50, 10, 8, 4, 500);
        // ---- Lider ----
        add("r4_comando", 4, MissionType.OPERATION, "Comando de operacao", "Lidere uma operacao de grande escala.", "", 30, 80, 25, 40, 6, 900);
    }

    public static MissionTemplate byId(String id) {
        for (MissionTemplate t : ALL) if (t.id.equals(id)) return t;
        return null;
    }
}
