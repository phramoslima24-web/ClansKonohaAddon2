package br.narutoto.clanexpansion.world;

import br.narutoto.clanexpansion.ClanConfig;
import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.District;
import br.narutoto.clanexpansion.npc.NpcManager;
import com.google.common.collect.ImmutableList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Optional;

/**
 * Constroi os bairros em pequenas tarefas (uma por tick no maximo), somente com chunks carregados
 * e jogador por perto. O progresso e salvo em District.stage, entao a obra continua apos reiniciar.
 */
public final class DistrictGenerator {
    private static final int SLICES = 11;          // 44 linhas / 4
    private static final int TOTAL_TASKS = SLICES + 11;
    private static int cursor = 0;

    private DistrictGenerator() {}

    public static void tick(MinecraftServer server) {
        ClanSavedData data = ClanSavedData.get(server);
        if (data.districts.isEmpty()) return;
        District[] all = data.districts.values().toArray(new District[0]);
        for (int n = 0; n < all.length; n++) {
            District d = all[(cursor + n) % all.length];
            if (d.built) continue;
            ServerLevel level = level(server, d);
            if (level == null) continue;
            // Reconstrucao/build nao depende de jogador por perto: basta os chunks
            // do bairro estarem carregados. Assim o trabalho pendente continua
            // quando a regiao voltar a carregar, mesmo sem jogador no raio ativo.
            BlockPos a = new BlockPos(d.x, level.getMinBuildHeight(), d.z);
            BlockPos b = new BlockPos(d.x + District.W, level.getMinBuildHeight(), d.z + District.D);
            if (!level.hasChunksAt(a, b)) continue;
            cursor = (cursor + n + 1) % all.length;
            try {
                step(level, d);
            } catch (Throwable t) {
                // Nao avancar o estagio em caso de erro: isso marcaria como
                // reconstruido um bairro cuja casa/portao ainda esta faltando.
                System.err.println("[NarutoTo ClanExpansion] Falha ao construir/reconstruir bairro "
                        + d.clan.id + " (stage " + d.stage + "): " + t.getMessage());
                continue;
            }
            if (d.stage >= TOTAL_TASKS) {
                d.built = true;
                NpcManager.populate(level, d, data);
            }
            data.setDirty();
            return; // uma tarefa por tick
        }
    }

    public static ServerLevel level(MinecraftServer server, District d) {
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(d.dim));
        return server.getLevel(key);
    }

    public static boolean playerNear(ServerLevel level, District d) {
        int r = ClanConfig.ACTIVE_RADIUS.get();
        double cx = d.x + District.W / 2.0, cz = d.z + District.D / 2.0;
        for (ServerPlayer p : level.players()) {
            double dx = p.getX() - cx, dz = p.getZ() - cz;
            if (dx * dx + dz * dz <= (double) r * r) return true;
        }
        return false;
    }

    /** Reconstrói as estruturas padronizadas do bairro após uma invasão/evento. */
    public static void rebuildDistrict(ServerLevel level, District d) {
        if (level == null) return;
        // Se os chunks descarregaram, agenda a reconstrução. O tick do gerador
        // continua assim que esses chunks voltarem a carregar, sem exigir jogador perto.
        if (!level.hasChunksAt(new BlockPos(d.x, level.getMinBuildHeight(), d.z),
                new BlockPos(d.x + District.W, level.getMinBuildHeight(), d.z + District.D))) {
            d.stage = 0;
            d.built = false;
            ClanSavedData.get(level.getServer()).setDirty();
            return;
        }
        d.stage = 0;
        d.built = false;
        int guard = 0;
        while (!d.built && guard++ < TOTAL_TASKS + 2) {
            step(level, d);
            if (d.stage >= TOTAL_TASKS) d.built = true;
        }
        ClanSavedData.get(level.getServer()).setDirty();
    }

    /** Forca a geracao imediata de tudo (comando de administrador). */
    public static void buildAllNow(ServerLevel level, District d) {
        int guard = 0;
        while (!d.built && guard++ < 64) {
            step(level, d);
            if (d.stage >= TOTAL_TASKS) d.built = true;
        }
    }

    private static void step(ServerLevel level, District d) {
        if (d.baseY == Integer.MIN_VALUE) d.baseY = computeBaseY(level, d);
        int s = d.stage;
        if (s < SLICES) flatten(level, d, s);
        else switch (s - SLICES) {
            case 0 -> house(level, d, "konoha_village_house1", 2, 2);
            case 1 -> house(level, d, "konoha_village_house3", 22, 2);
            case 2 -> house(level, d, "konoha_village_house4", 35, 2);
            case 3 -> house(level, d, "konoha_village_house2", 2, 18);
            case 4 -> house(level, d, "konoha_village_house2", 12, 18);
            case 5 -> house(level, d, "konoha_village_house3", 22, 18);
            case 6 -> training(level, d);
            case 7 -> plaza(level, d);
            case 8 -> gate(level, d);
            case 9 -> paths(level, d);
            default -> decorate(level, d);
        }
        d.stage++;
    }

    private static int computeBaseY(ServerLevel level, District d) {
        int sum = 0, n = 0;
        for (int i = 0; i <= 2; i++) for (int j = 0; j <= 2; j++) {
            int x = d.x + i * (District.W / 2), z = d.z + j * (District.D / 2);
            sum += level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            n++;
        }
        return sum / n;
    }

    // ---------- tarefas ----------

    private static void flatten(ServerLevel level, District d, int slice) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        for (int dz = slice * 4; dz < Math.min(District.D, slice * 4 + 4); dz++) {
            for (int dx = 0; dx < District.W; dx++) {
                int x = d.x + dx, z = d.z + dz;
                for (int y = d.baseY + 18; y > d.baseY; y--) {
                    p.set(x, y, z);
                    if (!level.getBlockState(p).isAir()) level.setBlock(p, air, 2);
                }
                p.set(x, d.baseY, z);
                level.setBlock(p, grass, 2);
                for (int y = d.baseY - 1; y >= d.baseY - 14; y--) {
                    p.set(x, y, z);
                    BlockState st = level.getBlockState(p);
                    if (st.isAir() || !st.getFluidState().isEmpty() || st.canBeReplaced()) level.setBlock(p, dirt, 2);
                    else break;
                }
            }
        }
    }

    private static void house(ServerLevel level, District d, String name, int ox, int oz) {
        BlockPos pos = new BlockPos(d.x + ox, d.baseY + 1, d.z + oz);
        Optional<StructureTemplate> t = Optional.empty();
        try { t = level.getStructureManager().get(new ResourceLocation("narutoto", name)); } catch (Throwable ignored) { }
        if (t.isPresent()) {
            StructurePlaceSettings ps = new StructurePlaceSettings().setIgnoreEntities(true)
                    .addProcessor(new BlockIgnoreProcessor(ImmutableList.of(Blocks.STRUCTURE_BLOCK, Blocks.BEDROCK)));
            t.get().placeInWorld(level, pos, pos, ps, level.getRandom(), 2);
        } else {
            fallbackHouse(level, pos, d);
        }
    }

    /** Casa simples usada apenas se o modelo original do NarutoTo nao puder ser carregado. */
    private static void fallbackHouse(ServerLevel level, BlockPos o, District d) {
        BlockState wall = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState roof = block(d.clan.dye.getName() + "_terracotta", Blocks.TERRACOTTA);
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
            for (int y = 0; y < 5; y++) {
                boolean edge = x == 0 || z == 0 || x == 6 || z == 6;
                BlockPos p = o.offset(x, y, z);
                if (y == 0) level.setBlock(p, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                else if (y == 4) level.setBlock(p, roof, 2);
                else if (edge && !(x == 3 && z == 0 && y < 3)) level.setBlock(p, y == 2 && (x == 3 || z == 3) ? Blocks.GLASS_PANE.defaultBlockState() : wall, 2);
            }
        }
    }

    private static void training(ServerLevel level, District d) {
        int x0 = d.x + 2, z0 = d.z + 28, y = d.baseY;
        for (int x = 0; x < 14; x++) for (int z = 0; z < 10; z++) {
            level.setBlock(new BlockPos(x0 + x, y, z0 + z), Blocks.SAND.defaultBlockState(), 2);
            boolean edge = x == 0 || z == 0 || x == 13 || z == 9;
            if (edge && !(z == 0 && x >= 5 && x <= 8)) level.setBlock(new BlockPos(x0 + x, y + 1, z0 + z), Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
        }
        for (int i = 0; i < 3; i++) {
            BlockPos dummy = new BlockPos(x0 + 3 + i * 4, y + 1, z0 + 6);
            level.setBlock(dummy, Blocks.OAK_FENCE.defaultBlockState(), 2);
            level.setBlock(dummy.above(), Blocks.HAY_BLOCK.defaultBlockState(), 2);
            level.setBlock(dummy.above(2), Blocks.TARGET.defaultBlockState(), 2);
        }
    }

    private static void plaza(ServerLevel level, District d) {
        int cx = d.x + 34, cz = d.z + 34, y = d.baseY;
        BlockState ring = block(d.clan.dye.getName() + "_terracotta", Blocks.TERRACOTTA);
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            double r = Math.sqrt(dx * dx + dz * dz);
            if (r > 5.2) continue;
            level.setBlock(new BlockPos(cx + dx, y, cz + dz), r >= 4 ? ring : Blocks.SMOOTH_STONE.defaultBlockState(), 2);
        }
        level.setBlock(new BlockPos(cx, y + 1, cz), Blocks.CAMPFIRE.defaultBlockState(), 2);
        int[][] posts = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}};
        for (int[] p : posts) {
            BlockPos b = new BlockPos(cx + p[0], y + 1, cz + p[1]);
            level.setBlock(b, Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
            level.setBlock(b.above(), Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
            level.setBlock(b.above(2), Blocks.LANTERN.defaultBlockState(), 2);
        }
        for (int dx = -2; dx <= 2; dx += 4) {
            level.setBlock(new BlockPos(cx + dx, y + 1, cz + 2), Blocks.SPRUCE_STAIRS.defaultBlockState(), 2);
        }
    }

    private static void gate(ServerLevel level, District d) {
        int y = d.baseY + 1, z = d.z + D_GATE;
        BlockState brick = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState banner = block(d.clan.dye.getName() + "_banner", Blocks.WHITE_BANNER);
        for (int side = 0; side < 2; side++) {
            int x = d.x + (side == 0 ? 18 : 28);
            for (int h = 0; h < 5; h++) level.setBlock(new BlockPos(x, y + h, z), brick, 2);
            level.setBlock(new BlockPos(x, y + 5, z), Blocks.LANTERN.defaultBlockState(), 2);
            level.setBlock(new BlockPos(x, y + 5 + 1, z), banner, 2);
        }
        for (int x = d.x + 18; x <= d.x + 28; x++) level.setBlock(new BlockPos(x, y + 4, z), Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2);
    }

    private static final int D_GATE = 40;

    private static void paths(ServerLevel level, District d) {
        BlockState path = Blocks.DIRT_PATH.defaultBlockState();
        // portao -> plaza -> casa do lider -> treino
        line(level, d, 22, 40, 22, 34, path);
        line(level, d, 22, 34, 30, 34, path);
        line(level, d, 22, 34, 22, 14, path);
        line(level, d, 9, 14, 22, 14, path);
        line(level, d, 9, 14, 9, 27, path);
    }

    private static void line(ServerLevel level, District d, int x1, int z1, int x2, int z2, BlockState st) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                BlockPos p = new BlockPos(d.x + x, d.baseY, d.z + z);
                if (level.getBlockState(p).is(Blocks.GRASS_BLOCK) || level.getBlockState(p).is(Blocks.DIRT)) level.setBlock(p, st, 2);
            }
    }

    private static void decorate(ServerLevel level, District d) {
        BlockState banner = block(d.clan.dye.getName() + "_banner", Blocks.WHITE_BANNER);
        BlockState wool = block(d.clan.dye.getName() + "_wool", Blocks.WHITE_WOOL);
        // marcos do cla: coluna de la com bandeira no patio da casa do lider e nos cantos
        int[][] spots = {{7, 13}, {13, 13}, {1, 1}, {District.W - 2, 1}, {1, District.D - 2}, {District.W - 2, District.D - 2}};
        for (int[] s : spots) {
            BlockPos b = new BlockPos(d.x + s[0], d.baseY + 1, d.z + s[1]);
            if (!level.getBlockState(b).isAir()) continue;
            level.setBlock(b, Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
            level.setBlock(b.above(), wool, 2);
            level.setBlock(b.above(2), banner, 2);
        }
    }

    private static BlockState block(String id, Block fallback) {
        Block b = BuiltInRegistries.BLOCK.get(new ResourceLocation(id));
        return (b == null ? fallback : b).defaultBlockState();
    }
}
