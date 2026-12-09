package br.com.clanexpansion;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ClanExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClanWorldSystem {
    private static final String[] CLANS = {"uchiha", "uzumaki", "hyuga", "nara"};
    private static final String[] DISPLAY = {"Uchiha", "Uzumaki", "Hyuga", "Nara"};
    private ClanWorldSystem() {}

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.level().isClientSide) return;
        if (player.tickCount % 100 == 0) {
            detectKonohaAndGenerate((ServerLevel) player.level(), player);
            updateSocialReactions(player);
            replenishDuringPurge((ServerLevel)player.level(),player);
        }
        if (player.tickCount % 1200 == 0) maybeStartWorldEvent((ServerLevel) player.level(), player);
    }

    private static void detectKonohaAndGenerate(ServerLevel level, ServerPlayer player) {
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(new ResourceLocation("narutoto", "konoha_village"));
        if (structure == null) return;
        StructureStart start = level.structureManager().getStructureAt(player.blockPosition(), structure);
        if (!start.isValid()) return;
        var box = start.getBoundingBox();
        int cx = (box.minX() + box.maxX()) / 2;
        int cz = (box.minZ() + box.maxZ()) / 2;
        ClanWorldData data = ClanWorldData.get(level);
        for (int i = 0; i < CLANS.length; i++) {
            String clan = CLANS[i];
            if (data.districtGenerated(clan)) continue;
            int[][] offsets = {{-42,-34},{42,-34},{-42,34},{42,34}};
            int x = cx + offsets[i][0], z = cz + offsets[i][1];
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(x - cx) < 20 || Math.abs(z - cz) < 20) continue;
            BlockPos center=new BlockPos(x,y,z);
            buildDistrict(level, center, clan, DISPLAY[i]);
            data.setDistrictCenter(clan,center);
            data.setDistrictGenerated(clan);
            player.sendSystemMessage(Component.literal("Bairro do clã " + DISPLAY[i] + " estabelecido nos arredores de Konoha."));
        }
    }

    private static void buildDistrict(ServerLevel level, BlockPos center, String clan, String display) {
        // Low-impact, surface-only settlement: only replaces air/vegetation, never existing buildings.
        BlockState[] palette = palette(clan);
        BlockPos ground=center.below();
        placeHouse(level,ground.offset(-9,0,-7),"konoha_village_house1",Rotation.NONE,palette);
        placeHouse(level,ground.offset(5,0,-7),"konoha_village_house2",Rotation.CLOCKWISE_90,palette);
        placeHouse(level,ground.offset(-9,0,7),"konoha_village_house3",Rotation.COUNTERCLOCKWISE_90,palette);
        buildTrainingYard(level, ground, palette[2]);
        spawnMember(level, center, clan, display + " — Líder", "leader");
        spawnMember(level, center.offset(-4, 0, 2), clan, display + " — Subchefe", "officer");
        spawnMember(level, center.offset(4, 0, 2), clan, display + " — Guarda", "guard");
        IronGolem guard=EntityType.IRON_GOLEM.create(level);
        if(guard!=null){guard.moveTo(center.getX()+5.5,center.getY(),center.getZ()+2.5,0,0);guard.setCustomName(Component.literal(display+" — Sentinela"));guard.setPersistenceRequired();guard.addTag("clanexpansion_guard");guard.getPersistentData().putString("ceClan",clan);level.addFreshEntity(guard);}
        spawnMember(level, center.offset(0, 0, 5), clan, display + " — Morador", "member");
        spawnMember(level, center.offset(2, 0, -1), clan, display + " — Morador", "member");
    }

    private static BlockState[] palette(String clan) {
        return switch (clan) {
            case "uchiha" -> new BlockState[]{Blocks.DARK_OAK_PLANKS.defaultBlockState(), Blocks.DARK_OAK_LOG.defaultBlockState(), Blocks.RED_WOOL.defaultBlockState()};
            case "uzumaki" -> new BlockState[]{Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.SPRUCE_LOG.defaultBlockState(), Blocks.ORANGE_WOOL.defaultBlockState()};
            case "hyuga" -> new BlockState[]{Blocks.BIRCH_PLANKS.defaultBlockState(), Blocks.BIRCH_LOG.defaultBlockState(), Blocks.WHITE_WOOL.defaultBlockState()};
            default -> new BlockState[]{Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_LOG.defaultBlockState(), Blocks.GREEN_WOOL.defaultBlockState()};
        };
    }

    private static boolean replaceable(BlockState s) { return s.isAir() || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN) || s.is(Blocks.DEAD_BUSH) || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.PODZOL); }
    private static void safeSet(ServerLevel level, BlockPos pos, BlockState state) {
        if (replaceable(level.getBlockState(pos))) level.setBlock(pos, state, 3);
    }
    private static boolean safeForTemplate(BlockState state) {
        return state.isAir() || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)
                || state.is(Blocks.DEAD_BUSH) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL) || state.is(Blocks.ROOTED_DIRT);
    }
    private static void placeHouse(ServerLevel level,BlockPos origin,String templateName,Rotation rotation,BlockState[] fallbackPalette) {
        var optional=level.getServer().getStructureManager().get(new ResourceLocation("narutoto",templateName));
        if(optional.isPresent()) {
            StructureTemplate template=optional.get();
            var size=template.getSize();
            boolean clear=true;
            for(int x=0;x<size.getX() && clear;x++) for(int y=0;y<size.getY() && clear;y++) for(int z=0;z<size.getZ();z++) {
                if(!safeForTemplate(level.getBlockState(origin.offset(x,y,z)))) { clear=false; break; }
            }
            if(clear) {
                StructurePlaceSettings settings=new StructurePlaceSettings().setRotation(rotation).setMirror(Mirror.NONE).setIgnoreEntities(false);
                if(template.placeInWorld(level,origin,origin,settings,level.random,3)) return;
            }
        }
        // Fallback keeps the district usable if a third-party NarutoTo build omits a template.
        clearAndBuildHouse(level,origin,fallbackPalette);
    }

    private static void clearAndBuildHouse(ServerLevel level, BlockPos base, BlockState[] p) {
        for (int x=0;x<7;x++) for(int z=0;z<7;z++) for(int y=0;y<5;y++) {
            BlockPos at=base.offset(x,y,z);
            boolean wall=x==0||x==6||z==0||z==6;
            if(y==0) safeSet(level,at,p[0]);
            else if(y<4 && wall) safeSet(level,at,p[0]);
            else if(y==4 && wall) safeSet(level,at,p[1]);
            else if(y>0 && y<4) safeSet(level,at,Blocks.AIR.defaultBlockState());
        }
        for(int x=0;x<7;x++) for(int z=0;z<7;z++) if(x==0||x==6||z==0||z==6) safeSet(level,base.offset(x,5,z),p[1]);
        safeSet(level,base.offset(3,1,0),Blocks.AIR.defaultBlockState());
        safeSet(level,base.offset(3,2,0),Blocks.AIR.defaultBlockState());
        safeSet(level,base.offset(3,1,3),Blocks.CRAFTING_TABLE.defaultBlockState());
    }
    private static void buildTrainingYard(ServerLevel level, BlockPos center, BlockState marker) {
        for(int x=-4;x<=4;x++) for(int z=-3;z<=3;z++) {
            BlockPos p=center.offset(x,0,z);
            BlockState existing=level.getBlockState(p);
            if(replaceable(existing) || existing.is(Blocks.GRASS_BLOCK) || existing.is(Blocks.DIRT)) level.setBlock(p, Blocks.PACKED_MUD.defaultBlockState(),3);
        }
        BlockPos markerA=center.offset(0,0,-3), markerB=center.offset(0,0,3);
        if(level.getBlockState(markerA).is(Blocks.PACKED_MUD)) level.setBlock(markerA,marker,3);
        if(level.getBlockState(markerB).is(Blocks.PACKED_MUD)) level.setBlock(markerB,marker,3);
    }
    private static void spawnMember(ServerLevel level, BlockPos pos, String clan, String name, String role) {
        EntityType<?> type=EntityType.VILLAGER;
        if(clan.equals("uchiha")) type=ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("narutoto","uchiha_npc_"+(1+level.random.nextInt(3))));
        if(clan.equals("hyuga")) type=ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("narutoto","hyuga_npc"));
        if(type==null) type=EntityType.VILLAGER;
        Entity npc=type.create(level); if(npc==null) return;
        npc.moveTo(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,level.random.nextFloat()*360,0);
        npc.setCustomName(Component.literal(name)); npc.setCustomNameVisible(true);
        npc.getPersistentData().putString("ceClan",clan); npc.getPersistentData().putString("ceRole",role); npc.addTag("clanexpansion_member");
        if(npc instanceof Mob mob) mob.setPersistenceRequired();
        level.addFreshEntity(npc);
        if("leader".equals(role)) ClanWorldData.get(level).setLeader(clan,npc.getUUID());
    }

    private static void updateSocialReactions(ServerPlayer player) {
        String clan=ClanProfile.clan(player); if(clan.isEmpty()) return;
        boolean traitor=ClanProfile.data(player).getBoolean("clanTraitor");
        AABB area=player.getBoundingBox().inflate(28);
        int clanRep=ClanProfile.reputation(player,"repClan");
        int konohaRep=ClanProfile.reputation(player,"repKonoha");
        for(Mob npc:player.level().getEntitiesOfClass(Mob.class,area,e->e.getTags().contains("clanexpansion_member"))) {
            String npcClan=npc.getPersistentData().getString("ceClan");
            if(npcClan.equals(clan) && (traitor || clanRep<=-100)) { npc.getPersistentData().putBoolean("ceHostileToPlayer",true); npc.setTarget(player); }
            else if(npcClan.equals(clan) && (clanRep>=25 || "Líder".equals(ClanProfile.rank(player))) && npc.distanceToSqr(player)<100 && npc.getNavigation().isDone()) npc.getNavigation().moveTo(player,0.65);
            else if(ClanProfile.reputation(player,"worldFame")>=100 && npc.distanceToSqr(player)<144 && npc.getNavigation().isDone()) npc.getNavigation().moveTo(player,0.45);
            if(konohaRep<=-100 && ForgeRegistries.ENTITY_TYPES.getKey(npc.getType())!=null && ForgeRegistries.ENTITY_TYPES.getKey(npc.getType()).getNamespace().equals("narutoto") && ForgeRegistries.ENTITY_TYPES.getKey(npc.getType()).getPath().startsWith("konoha_")) npc.setTarget(player);
        }
        if(traitor || clanRep<=-100) for(IronGolem golem:player.level().getEntitiesOfClass(IronGolem.class,area,e->e.getTags().contains("clanexpansion_guard") && clan.equals(e.getPersistentData().getString("ceClan")))) golem.setTarget(player);
    }


    private static void replenishDuringPurge(ServerLevel level,ServerPlayer player) {
        String clan=ClanProfile.clan(player); if(clan.isEmpty() || !ClanProfile.data(player).getBoolean("clanPurgeActive")) return;
        ClanWorldData data=ClanWorldData.get(level);
        if(level.getGameTime()-data.lastReplenish()<100) return;
        data.setLastReplenish(level.getGameTime());
        BlockPos center=data.districtCenter(clan);
        if(center.equals(BlockPos.ZERO)) return;
        int living=level.getEntitiesOfClass(Mob.class,new AABB(center).inflate(32),e->e.getTags().contains("clanexpansion_member") && clan.equals(e.getPersistentData().getString("ceClan"))).size();
        if(living<5) {
            BlockPos spawn=center.offset(level.random.nextInt(11)-5,0,level.random.nextInt(11)-5);
            spawn=level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,spawn);
            spawnMember(level,spawn,clan,clan.substring(0,1).toUpperCase(Locale.ROOT)+clan.substring(1)+" — Reforço","member");
        }
    }

    private static void maybeStartWorldEvent(ServerLevel level, ServerPlayer player) {
        ClanWorldData data=ClanWorldData.get(level);
        if(level.getGameTime()-data.lastEvent()<24000L || level.random.nextInt(5)!=0) return;
        data.setLastEvent(level.getGameTime());
        int event=level.random.nextInt(3);
        if(event==0) {
            player.sendSystemMessage(Component.literal("§cInvasão: um grupo de nukenins foi avistado nas proximidades!"));
            for(int i=0;i<4;i++) {
                BlockPos p=player.blockPosition().offset(level.random.nextInt(25)-12,0,level.random.nextInt(25)-12);
                p=level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p);
                Pillager raider=EntityType.PILLAGER.create(level);
                if(raider!=null){raider.moveTo(p.getX()+0.5,p.getY(),p.getZ()+0.5,0,0);raider.setCustomName(Component.literal("Nukenin"));raider.setPersistenceRequired();raider.addTag("clanexpansion_nukenin");level.addFreshEntity(raider);}
            }
        } else if(event==1) {
            player.sendSystemMessage(Component.literal("§6Evento: torneio de treinamento dos clãs! Você recebeu um bônus temporário."));
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST,1200,0));
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED,1200,0));
            ClanProfile.addReputation(player,"repClan",5);
        } else {
            player.sendSystemMessage(Component.literal("§eEvento: reunião dos representantes dos clãs. Sua reputação foi reconhecida."));
            ClanProfile.addReputation(player,"repClan",10);
            ClanProfile.addReputation(player,"worldFame",2);
        }
    }

    public static void assignPlayerLeader(ServerPlayer player) {
        String clan=ClanProfile.clan(player); if(clan.isEmpty()) return;
        ClanWorldData data=ClanWorldData.get(player.serverLevel());
        String old=data.leader(clan);
        if(!old.isEmpty()) try {
            Entity entity=player.serverLevel().getEntity(UUID.fromString(old));
            if(entity instanceof Mob mob && mob.getTags().contains("clanexpansion_member")) {
                mob.getPersistentData().putString("ceRole","member");
                mob.setCustomName(Component.literal(clan+" — Membro"));
            }
        } catch(IllegalArgumentException ignored) {}
        data.setLeader(clan,player.getUUID());
    }

    public static void callMembers(ServerPlayer player) {
        String clan=ClanProfile.clan(player); if(clan.isEmpty()) return;
        int moved=0;
        for(Mob npc:player.serverLevel().getEntitiesOfClass(Mob.class,player.getBoundingBox().inflate(64),e->clan.equals(e.getPersistentData().getString("ceClan")))) {
            if(npc.getNavigation().moveTo(player,1.15)) moved++;
        }
        player.sendSystemMessage(Component.literal("Membros convocados: "+moved));
    }

    @SubscribeEvent public static void onDeath(LivingDeathEvent event) {
        Entity victim=event.getEntity();
        if(victim instanceof Mob v && v.getTags().contains("clanexpansion_member") && "leader".equals(v.getPersistentData().getString("ceRole"))) {
            String clan=v.getPersistentData().getString("ceClan");
            List<Mob> candidates=v.level().getEntitiesOfClass(Mob.class,v.getBoundingBox().inflate(48),e->e.getTags().contains("clanexpansion_member") && clan.equals(e.getPersistentData().getString("ceClan")) && !e.isDeadOrDying());
            if(!candidates.isEmpty()) { Mob next=candidates.get(0); next.getPersistentData().putString("ceRole","leader"); next.setCustomName(Component.literal(clan.substring(0,1).toUpperCase(Locale.ROOT)+clan.substring(1)+" — Novo Líder")); if(v.level() instanceof ServerLevel sl) ClanWorldData.get(sl).setLeader(clan,next.getUUID()); }
            else if(v.level() instanceof ServerLevel sl2) { Villager next=EntityType.VILLAGER.create(sl2); if(next!=null){next.moveTo(v.getX(),v.getY(),v.getZ(),v.getYRot(),0);next.setCustomName(Component.literal(clan+" — Líder Sucessor"));next.setCustomNameVisible(true);next.setPersistenceRequired();next.addTag("clanexpansion_member");next.getPersistentData().putString("ceClan",clan);next.getPersistentData().putString("ceRole","leader");sl2.addFreshEntity(next);ClanWorldData.get(sl2).setLeader(clan,next.getUUID());} }
        }
        if(!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        var d=ClanProfile.data(killer); String own=ClanProfile.clan(killer);
        String id=ForgeRegistries.ENTITY_TYPES.getKey(victim.getType())==null?"":ForgeRegistries.ENTITY_TYPES.getKey(victim.getType()).toString();
        String victimClan=victim instanceof Villager v?v.getPersistentData().getString("ceClan"):"";
        boolean ownClanMember=own.equals(victimClan) && victim.getTags().contains("clanexpansion_member");
        if(own.equals("uchiha") && id.matches("narutoto:uchiha_npc_[123]")) ownClanMember=true;
        if(own.equals("hyuga") && id.equals("narutoto:hyuga_npc")) ownClanMember=true;
        if(d.getBoolean("clanPurgeActive") && ownClanMember) {
            int n=d.getInt("clanPurgeCount")+1; d.putInt("clanPurgeCount",n); killer.sendSystemMessage(Component.literal("Extermínio do clã: "+n+"/30"));
            if(n>=30){d.putBoolean("clanPurgeActive",false);d.putBoolean("clanPurgeDone",true);d.putBoolean("clanTraitor",true);d.putInt("repClan",-1000);d.putInt("repKonoha",Math.min(1000,d.getInt("repKonoha")+100));d.putInt("worldFame",Math.min(1000,d.getInt("worldFame")+100));if(d.getInt("worldFame")>=500)ClanAchievements.award(killer,"world_legend");ClanAchievements.award(killer,"traitor");killer.sendSystemMessage(Component.literal("Missão concluída: você foi marcado como traidor do clã."));}
        }
        if(ownClanMember) ClanProfile.addReputation(killer,"repClan",-25);
        boolean konoha=id.startsWith("narutoto:konoha_") || id.equals("narutoto:konoha_anbu");
        if(d.getBoolean("revoltActive") && konoha){int n=d.getInt("revoltCount")+1;d.putInt("revoltCount",n);killer.sendSystemMessage(Component.literal("Revolta: "+n+"/40"));if(n>=40){d.putBoolean("revoltActive",false);d.putBoolean("revoltDone",true);d.putInt("repKonoha",-1000);ClanProfile.addReputation(killer,"repClan",50);ClanProfile.addReputation(killer,"worldFame",100);ClanAchievements.award(killer,"enemy_of_leaf");killer.sendSystemMessage(Component.literal("Revolta concluída. Konoha agora considera você inimigo."));}}
        if(d.getBoolean("contractActive") && (victim.getType().getCategory()==net.minecraft.world.entity.MobCategory.MONSTER || victim.getTags().contains("clanexpansion_nukenin"))) {
            int n=d.getInt("contractCount")+1;d.putInt("contractCount",n);killer.sendSystemMessage(Component.literal("Contrato: "+n+"/5"));if(n>=5){d.putBoolean("contractActive",false);d.putInt("missionsCompleted",d.getInt("missionsCompleted")+1);ClanProfile.addReputation(killer,"repClan",10);ClanProfile.addReputation(killer,"worldFame",1);if(d.getInt("missionsCompleted")>=20)ClanAchievements.award(killer,"clan_pride");killer.sendSystemMessage(Component.literal("Contrato concluído: +1 missão, +10 reputação."));}}
    }
}
