package br.narutoto.clanexpansion.npc.goals;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.UUID;

/** Membros convocados seguem o jogador (lider) e se teletransportam se ficarem muito para tras. */
public class FollowLeaderGoal extends Goal {
    private final Mob mob;
    private Player owner;
    private int repath;

    public FollowLeaderGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private Player find() {
        String s = mob.getPersistentData().getString("ce_follow");
        if (s.isEmpty()) return null;
        try {
            Player p = mob.level().getPlayerByUUID(UUID.fromString(s));
            return p != null && p.isAlive() ? p : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public boolean canUse() {
        owner = find();
        return owner != null && mob.distanceToSqr(owner) > 36;
    }

    @Override
    public boolean canContinueToUse() {
        owner = find();
        return owner != null && mob.distanceToSqr(owner) > 12;
    }

    @Override
    public void tick() {
        if (owner == null) return;
        if (mob.distanceToSqr(owner) > 900) {
            mob.teleportTo(owner.getX() + 1.5, owner.getY(), owner.getZ() + 1.5);
            mob.getNavigation().stop();
            return;
        }
        if (--repath <= 0) {
            repath = 10;
            mob.getNavigation().moveTo(owner, 1.3);
        }
    }
}
