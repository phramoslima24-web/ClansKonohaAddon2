package br.narutoto.clanexpansion.clan;

public enum ClanRank {
    RECRUTA("Recruta"), SUBCHEFE("Subchefe"), SUBCHEFE_2("Subchefe 2"), SUBCHEFE_3("Subchefe 3"), LIDER("Lider");

    public final String display;
    ClanRank(String d) { display = d; }

    public static ClanRank of(int i) {
        ClanRank[] v = values();
        return v[Math.max(0, Math.min(v.length - 1, i))];
    }
}
