package br.narutoto.clanexpansion.npc.goals;

import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.npc.ClanRelations;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/** Escolhe alvos para membros de cla: jogadores hostis, inimigos em guerra/revolta, nukenins e monstros. */
public class ClanTargetGoal extends Goal {
    private final Mob mob;
    private final Clan clan;
    private int cooldown;
    private LivingEntity found;

    public ClanTargetGoal(Mob mob, Clan clan) {
        this.mob = mob;
        this.clan = clan;
        this.cooldown = mob.getRandom().nextInt(20);
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (--cooldown > 0) return false;
        cooldown = 10 + mob.getRandom().nextInt(10);
        LivingEntity cur = mob.getTarget();
        if (cur != null && cur.isAlive()) return false;
        AABB box = mob.getBoundingBox().inflate(18, 6, 18);
        List<LivingEntity> list = mob.level().getEntitiesOfClass(LivingEntity.class, box, e -> ClanRelations.isEnemy(mob, clan, e));
        if (list.isEmpty()) return false;
        found = list.stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
        return found != null;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity t = mob.getTarget();
        return t != null && t.isAlive() && mob.distanceToSqr(t) < 40 * 40 && ClanRelations.isEnemy(mob, clan, t);
    }

    @Override
    public void start() { mob.setTarget(found); }

    @Override
    public void stop() {
        LivingEntity t = mob.getTarget();
        if (t == null || !t.isAlive() || !ClanRelations.isEnemy(mob, clan, t)) mob.setTarget(null);
        found = null;
    }
}
