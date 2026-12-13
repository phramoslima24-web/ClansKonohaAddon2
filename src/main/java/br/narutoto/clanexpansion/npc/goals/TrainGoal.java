package br.narutoto.clanexpansion.npc.goals;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Membros vao ate a area de treino do bairro e treinam golpes. */
public class TrainGoal extends Goal {
    private final Mob mob;
    private final BlockPos spot;
    private int ticks;

    public TrainGoal(Mob mob, BlockPos spot) {
        this.mob = mob; this.spot = spot;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() == null && mob.getPersistentData().getString("ce_follow").isEmpty() && mob.getRandom().nextInt(400) == 0;
    }

    @Override
    public boolean canContinueToUse() { return mob.getTarget() == null && ticks < 400; }

    @Override
    public void start() {
        ticks = 0;
        mob.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
    }

    @Override
    public void tick() {
        ticks++;
        if (mob.blockPosition().distSqr(spot) < 9) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(spot.getX() + 0.5, spot.getY() + 1.5, spot.getZ() - 3.5);
            if (ticks % 20 == 0) mob.swing(InteractionHand.MAIN_HAND);
        }
    }
}
