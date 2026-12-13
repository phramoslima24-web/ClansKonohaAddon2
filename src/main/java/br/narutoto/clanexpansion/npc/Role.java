package br.narutoto.clanexpansion.npc;

/** Papel do NPC. O valor numerico e o que fica salvo no NBT da entidade. */
public enum Role {
    MEMBRO("Membro"), SUBCHEFE("Subchefe"), SUBCHEFE_2("Subchefe 2"), SUBCHEFE_3("Subchefe 3"), LIDER("Lider"), GUARDA("Guarda");

    public final String display;
    Role(String d) { display = d; }

    public static Role of(int i) {
        Role[] v = values();
        return v[Math.max(0, Math.min(v.length - 1, i))];
    }
}
