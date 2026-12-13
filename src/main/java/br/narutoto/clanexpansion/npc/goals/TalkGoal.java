package br.narutoto.clanexpansion.npc.goals;

import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.npc.ClanRelations;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.List;

/** Dois membros do mesmo cla param para conversar; jogadores proximos escutam a fala. */
public class TalkGoal extends Goal {
    private static final String[] LINES = {
            "Os treinos de hoje foram pesados.", "Voce viu o movimento perto dos portoes?",
            "O cla precisa de mais missoes na fronteira.", "Dizem que Nukenins rondam a floresta.",
            "O lider convocou uma reuniao em breve.", "Konoha esta tranquila... por enquanto."
    };
    private final Mob mob;
    private final Clan clan;
    private Mob partner;
    private int ticks;

    public TalkGoal(Mob mob, Clan clan) {
        this.mob = mob; this.clan = clan;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (mob.getTarget() != null || mob.getRandom().nextInt(300) != 0) return false;
        List<Mob> near = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(4),
                m -> m != mob && ClanRelations.isAddonNpc(m) && ClanRelations.clanOf(m) == clan);
        if (near.isEmpty()) return false;
        partner = near.get(0);
        return true;
    }

    @Override
    public boolean canContinueToUse() { return ticks < 80 && mob.getTarget() == null && partner != null && partner.isAlive(); }

    @Override
    public void start() {
        ticks = 0;
        mob.getNavigation().stop();
        if (mob.getRandom().nextInt(3) == 0) {
            String line = LINES[mob.getRandom().nextInt(LINES.length)];
            for (Player p : mob.level().players()) {
                if (p.distanceToSqr(mob) < 100) {
                    p.sendSystemMessage(Component.literal("<" + (mob.hasCustomName() ? mob.getCustomName().getString() : "Membro") + "> " + line));
                }
            }
        }
    }

    @Override
    public void tick() {
        ticks++;
        if (partner != null) mob.getLookControl().setLookAt(partner, 30, 30);
    }
}
