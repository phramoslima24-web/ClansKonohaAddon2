package br.com.clanexpansion;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

/** Clan skill trees implemented with vanilla status effects; no NarutoTo jutsu is duplicated. */
public final class ClanTechniques {
    private ClanTechniques() {}
    private static final String[][] SKILLS = {
        {"sharingan", "katon", "genjutsu", "mangekyo"},
        {"correntes", "fuinjutsu", "vitalidade", "chakra"},
        {"byakugan", "punho_gentil", "rotacao", "hakke"},
        {"kagemane", "kage_nui", "armadilha", "estrategia"}
    };
    private static final int[] REQUIREMENTS = {0, 3, 8, 15};

    public static String normalize(String s) { return s.toLowerCase(Locale.ROOT).replace('ã','a').replace('ç','c').replace('ú','u').replace('í','i').replace('ô','o').replace('é','e').replace(' ','_'); }
    public static boolean unlock(ServerPlayer p, String skill) {
        String clan=ClanProfile.clan(p); int index=java.util.Arrays.asList(ClanProfile.CLANS).indexOf(clan);
        if(index<0) return false;
        String key=normalize(skill); int pos=-1;
        for(int i=0;i<SKILLS[index].length;i++) if(SKILLS[index][i].equals(key)) pos=i;
        if(pos<0 || ClanProfile.data(p).getInt("missionsCompleted")<REQUIREMENTS[pos]) return false;
        ClanProfile.data(p).putBoolean("skill_"+key,true);
        boolean all=true; for(String candidate:SKILLS[index]) all &= ClanProfile.data(p).getBoolean("skill_"+candidate);
        if(all) ClanAchievements.award(p,clan+"_master");
        return true;
    }
    public static void list(ServerPlayer p) {
        String clan=ClanProfile.clan(p); int index=java.util.Arrays.asList(ClanProfile.CLANS).indexOf(clan);
        if(index<0){p.sendSystemMessage(Component.literal("Escolha um dos quatro clãs no NarutoTo primeiro."));return;}
        p.sendSystemMessage(Component.literal("Árvore "+clan+": missões concluídas "+ClanProfile.data(p).getInt("missionsCompleted")));
        for(int i=0;i<SKILLS[index].length;i++){
            String k=SKILLS[index][i]; boolean done=ClanProfile.data(p).getBoolean("skill_"+k);
            p.sendSystemMessage(Component.literal((done?"[DESBLOQUEADA] ":"[Bloqueada] ")+k+" — requisito: "+REQUIREMENTS[i]+" missões"));
        }
    }
    public static boolean use(ServerPlayer p,String skill) {
        String clan=ClanProfile.clan(p), key=normalize(skill);
        if(!ClanProfile.data(p).getBoolean("skill_"+key)) {p.sendSystemMessage(Component.literal("Técnica bloqueada. Use /clan tecnica desbloquear "+key+"."));return false;}
        switch(clan+":"+key) {
            case "uchiha:sharingan" -> {p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,2400,0));p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,600,1));}
            case "uchiha:katon" -> {p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,600,0));p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,300,1));}
            case "uchiha:genjutsu" -> affect(p, MobEffects.MOVEMENT_SLOWDOWN,160,1);
            case "uchiha:mangekyo" -> {p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,300,2));p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,300,1));p.addEffect(new MobEffectInstance(MobEffects.CONFUSION,100,0));}
            case "uzumaki:correntes" -> affect(p,MobEffects.MOVEMENT_SLOWDOWN,240,2);
            case "uzumaki:fuinjutsu" -> {p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,1200,1));p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,400,0));}
            case "uzumaki:vitalidade" -> p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,600,1));
            case "uzumaki:chakra" -> p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,1800,2));
            case "hyuga:byakugan" -> {p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,1800,0));p.addEffect(new MobEffectInstance(MobEffects.GLOWING,400,0));}
            case "hyuga:punho_gentil" -> {p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,300,1));affect(p,MobEffects.WEAKNESS,160,0);}
            case "hyuga:rotacao" -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,400,2));
            case "hyuga:hakke" -> {p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,400,2));p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,400,1));}
            case "nara:kagemane" -> affect(p,MobEffects.MOVEMENT_SLOWDOWN,240,3);
            case "nara:kage_nui" -> {affect(p,MobEffects.MOVEMENT_SLOWDOWN,300,2);affect(p,MobEffects.WEAKNESS,300,1);}
            case "nara:armadilha" -> affect(p,MobEffects.DIG_SLOWDOWN,300,2);
            case "nara:estrategia" -> {p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,600,1));p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,600,0));}
            default -> {p.sendSystemMessage(Component.literal("Essa técnica não pertence à árvore do seu clã."));return false;}
        }
        p.sendSystemMessage(Component.literal("Técnica ativada: "+key)); return true;
    }
    private static void affect(ServerPlayer p, net.minecraft.world.effect.MobEffect effect, int duration, int amp) {
        for(Mob mob:p.serverLevel().getEntitiesOfClass(Mob.class,new AABB(p.blockPosition()).inflate(6),m->m.isAlive() && m.getType().getCategory()==net.minecraft.world.entity.MobCategory.MONSTER)) mob.addEffect(new MobEffectInstance(effect,duration,amp));
    }
}
