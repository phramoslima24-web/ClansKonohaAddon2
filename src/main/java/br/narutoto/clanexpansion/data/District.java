package br.narutoto.clanexpansion.data;

import br.narutoto.clanexpansion.clan.Clan;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/** Um bairro de cla dentro de uma vila de Konoha. */
public class District {
    public static final int W = 46;   // largura (x)
    public static final int D = 44;   // profundidade (z)

    public long id;
    public Clan clan;
    public String dim;
    public int x, z, baseY;     // canto minimo e altura do solo
    public int stage = 0;       // proxima tarefa de construcao
    public boolean built = false;
    public long lastPopulate = 0;

    public BlockPos center() { return new BlockPos(x + W / 2, baseY + 1, z + D / 2); }
    public BlockPos leaderPost() { return new BlockPos(x + 9, baseY + 1, z + 14); }
    public BlockPos gatePost(int i) { return new BlockPos(x + (i == 0 ? W / 2 - 4 : W / 2 + 4), baseY + 1, z + D - 3); }
    public BlockPos trainPost() { return new BlockPos(x + 9, baseY + 1, z + 34); }
    public BlockPos plazaPost() { return new BlockPos(x + 30, baseY + 1, z + 36); }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putLong("id", id); t.putString("clan", clan.id); t.putString("dim", dim);
        t.putInt("x", x); t.putInt("z", z); t.putInt("y", baseY);
        t.putInt("stage", stage); t.putBoolean("built", built); t.putLong("lastPop", lastPopulate);
        return t;
    }

    public static District load(CompoundTag t) {
        District d = new District();
        d.id = t.getLong("id"); d.clan = Clan.byId(t.getString("clan")); d.dim = t.getString("dim");
        d.x = t.getInt("x"); d.z = t.getInt("z"); d.baseY = t.getInt("y");
        d.stage = t.getInt("stage"); d.built = t.getBoolean("built"); d.lastPopulate = t.getLong("lastPop");
        return d;
    }
}
