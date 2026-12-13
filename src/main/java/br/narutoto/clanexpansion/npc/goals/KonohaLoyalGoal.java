package br.narutoto.clanexpansion.npc.goals;

import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.PlayerProfile;
import br.narutoto.clanexpansion.npc.ClanRelations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/** Ninjas originais de Konoha reagem a rebeldes: jogadores em revolta/muito mal vistos e NPCs de clas rebelados. */
public class KonohaLoyalGoal extends Goal {
    private final Mob mob;
    private int cooldown;
    private LivingEntity found;

    public KonohaLoyalGoal(Mob mob) {
        this.mob = mob;
        this.cooldown = mob.getRandom().nextInt(40);
        setFlags(EnumSet.of(Flag.TARGET));
    }

    private boolean enemy(LivingEntity e) {
        if (!e.isAlive() || e == mob) return false;
        if (mob.level().getServer() == null) return false;
        ClanSavedData data = ClanSavedData.get(mob.level().getServer());
        if (e instanceof ServerPlayer p) {
            if (p.isCreative() || p.isSpectator()) return false;
            PlayerProfile pr = data.profiles.get(p.getUUID());
            return pr != null && (pr.revoltState == 1 || pr.repKonoha <= -300);
        }
        if (e instanceof Mob m) {
            Clan c = ClanRelations.clanOf(m);
            return c != null && ClanRelations.isAddonNpc(m) && data.rebelClans.contains(c.id);
        }
        return false;
    }

    @Override
    public boolean canUse() {
        if (--cooldown > 0) return false;
        cooldown = 20 + mob.getRandom().nextInt(20);
        if (mob.getTarget() != null && mob.getTarget().isAlive()) return false;
        AABB box = mob.getBoundingBox().inflate(16, 5, 16);
        List<LivingEntity> list = mob.level().getEntitiesOfClass(LivingEntity.class, box, this::enemy);
        found = list.stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
        return found != null;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity t = mob.getTarget();
        return t != null && t.isAlive() && mob.distanceToSqr(t) < 32 * 32 && enemy(t);
    }

    @Override
    public void start() { mob.setTarget(found); }

    @Override
    public void stop() {
        LivingEntity t = mob.getTarget();
        if (t == null || !enemy(t)) mob.setTarget(null);
    }
}
