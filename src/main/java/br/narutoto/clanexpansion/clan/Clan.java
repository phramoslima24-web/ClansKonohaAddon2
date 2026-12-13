package br.narutoto.clanexpansion.clan;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.DyeColor;

/** Os quatro clas. Entidades "originais" sao tipos do NarutoTo que ja representam o cla. */
public enum Clan {
    UCHIHA("uchiha", "Uchiha", ChatFormatting.DARK_RED, DyeColor.RED, "narutoto:uchiha_clan", 0,
            new String[]{"narutoto:uchiha_npc_1", "narutoto:uchiha_npc_2", "narutoto:uchiha_npc_3", "narutoto:sasuke_npc", "narutoto:itachi_npc"},
            "narutoto:uchiha_npc_3", "narutoto:uchiha_npc_2", "narutoto:uchiha_npc_1", "narutoto:uchiha_npc_1",
            new String[]{"Fugaku", "Mikoto", "Shisui", "Kagami", "Teyaki", "Inabi", "Yashiro", "Tekka", "Hikaku", "Naka"}),
    UZUMAKI("uzumaki", "Uzumaki", ChatFormatting.GOLD, DyeColor.ORANGE, "narutoto:uzumaki_clan", 1,
            new String[]{},
            "narutoto:konoha_jonin", "narutoto:konoha_chunin", "narutoto:konoha_chunin", "narutoto:konoha_genin",
            new String[]{"Mito", "Kushina", "Karin", "Nagato", "Ashina", "Kakuta", "Tsuru", "Yasuko", "Rin", "Ume"}),
    HYUGA("hyuga", "Hyuga", ChatFormatting.WHITE, DyeColor.LIGHT_GRAY, "narutoto:hyuga_clan", 2,
            new String[]{"narutoto:hyuga_npc", "narutoto:neji_npc"},
            "narutoto:hyuga_npc", "narutoto:hyuga_npc", "narutoto:hyuga_npc", "narutoto:hyuga_npc",
            new String[]{"Hiashi", "Hizashi", "Hanabi", "Hinata", "Kou", "Ko", "Natsu", "Haru", "Akane", "Ren"}),
    NARA("nara", "Nara", ChatFormatting.GREEN, DyeColor.GREEN, "narutoto:nara_clan", 3,
            new String[]{},
            "narutoto:konoha_jonin", "narutoto:konoha_chunin", "narutoto:konoha_chunin", "narutoto:konoha_genin",
            new String[]{"Shikaku", "Shikamaru", "Yoshino", "Shikadai", "Shika", "Tsuyu", "Ren", "Hajime", "Mamoru", "Kaede"});

    public final String id;
    public final String display;
    public final ChatFormatting color;
    public final DyeColor dye;
    public final String advancement;
    /** Canto da vila: 0=NO, 1=NE, 2=SO, 3=SE */
    public final int corner;
    public final String[] originalTypes;
    public final String leaderType, subType, guardType, memberType;
    public final String[] names;

    Clan(String id, String display, ChatFormatting color, DyeColor dye, String advancement, int corner,
         String[] originalTypes, String leaderType, String subType, String guardType, String memberType, String[] names) {
        this.id = id; this.display = display; this.color = color; this.dye = dye; this.advancement = advancement;
        this.corner = corner; this.originalTypes = originalTypes; this.leaderType = leaderType; this.subType = subType;
        this.guardType = guardType; this.memberType = memberType; this.names = names;
    }

    public static Clan byId(String id) {
        for (Clan c : values()) if (c.id.equals(id)) return c;
        return null;
    }

    public boolean isOriginalType(String typeId) {
        for (String s : originalTypes) if (s.equals(typeId)) return true;
        return false;
    }
}
