package br.narutoto.clanexpansion.npc.goals;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Guardas patrulham entre dois pontos da entrada do bairro e voltam ao posto. */
public class GuardGoal extends Goal {
    private final Mob mob;
    private final BlockPos a, b;
    private boolean toB;
    private int wait;

    public GuardGoal(Mob mob, BlockPos a, BlockPos b) {
        this.mob = mob; this.a = a; this.b = b;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.getTarget() != null) return false;
        if (--wait > 0) return false;
        wait = 60 + mob.getRandom().nextInt(100);
        return true;
    }

    @Override
    public boolean canContinueToUse() { return mob.getTarget() == null && !mob.getNavigation().isDone(); }

    @Override
    public void start() {
        toB = !toB;
        BlockPos t = toB ? b : a;
        mob.getNavigation().moveTo(t.getX() + 0.5, t.getY(), t.getZ() + 0.5, 1.0);
    }
}
