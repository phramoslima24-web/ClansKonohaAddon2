package br.narutoto.clanexpansion.world;

import br.narutoto.clanexpansion.ClanConfig;
import br.narutoto.clanexpansion.clan.Clan;
import br.narutoto.clanexpansion.data.ClanSavedData;
import br.narutoto.clanexpansion.data.District;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Detecta vilas de Konoha (structure narutoto:konoha_village) ao carregar chunks e reserva
 * os quatro cantos para os bairros. So le dados (thread-safe); a construcao ocorre no tick do servidor.
 */
public class VillageDetector {
    private static final ResourceLocation KONOHA = new ResourceLocation("narutoto", "konoha_village");

    private record Found(String key, int minX, int minZ, int maxX, int maxZ, List<int[]> pieces) {}

    private static final ConcurrentLinkedQueue<Found> QUEUE = new ConcurrentLinkedQueue<>();
    private static final Set<String> SEEN = Collections.synchronizedSet(new HashSet<>());

    public static void clear() { QUEUE.clear(); SEEN.clear(); }

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load e) {
        try {
            if (!ClanConfig.GENERATE_DISTRICTS.get()) return;
            if (!(e.getLevel() instanceof ServerLevel level)) return;
            if (level.dimension() != Level.OVERWORLD) return;
            ChunkAccess chunk = e.getChunk();
            Structure s = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(KONOHA);
            if (s == null) return;
            StructureStart start = chunk.getStartForStructure(s);
            if (start == null || !start.isValid()) return;
            String key = level.dimension().location() + "@" + start.getChunkPos().toLong();
            if (!SEEN.add(key)) return;
            BoundingBox bb = start.getBoundingBox();
            List<int[]> boxes = new ArrayList<>();
            for (StructurePiece p : start.getPieces()) {
                BoundingBox b = p.getBoundingBox();
                boxes.add(new int[]{b.minX(), b.minZ(), b.maxX(), b.maxZ()});
            }
            QUEUE.add(new Found(key, bb.minX(), bb.minZ(), bb.maxX(), bb.maxZ(), boxes));
        } catch (Throwable ignored) {
            // nunca derrubar a thread de chunks por causa do addon
        }
    }

    /** Chamado no tick do servidor: transforma vilas detectadas em registros de bairro. */
    public static void tick(MinecraftServer server) {
        Found f = QUEUE.poll();
        if (f == null) return;
        ClanSavedData data = ClanSavedData.get(server);
        if (data.villages.contains(f.key)) return;
        if (data.villages.size() >= ClanConfig.MAX_VILLAGES.get()) return;
        data.villages.add(f.key);
        String dim = f.key.substring(0, f.key.indexOf('@'));
        List<int[]> taken = new ArrayList<>();
        for (Clan c : Clan.values()) {
            int[] pos = choose(f, c.corner, taken);
            District d = new District();
            d.id = data.nextId++;
            d.clan = c;
            d.dim = dim;
            d.x = pos[0];
            d.z = pos[1];
            d.baseY = Integer.MIN_VALUE;
            taken.add(new int[]{d.x, d.z, d.x + District.W, d.z + District.D});
            data.districts.put(d.id, d);
        }
        data.setDirty();
    }

    private static int[] choose(Found f, int corner, List<int[]> taken) {
        boolean east = (corner & 1) == 1, south = corner >= 2;
        int W = District.W, D = District.D;
        int baseX = east ? f.maxX - W - 1 : f.minX + 2;
        int baseZ = south ? f.maxZ - D - 1 : f.minZ + 2;
        int dirX = east ? -1 : 1, dirZ = south ? -1 : 1;
        // candidatos: canto interno, deslocando para dentro; depois fora da vila
        for (int step = 0; step <= 6; step++) {
            for (int sx = 0; sx <= step; sx++) {
                int sz = step - sx;
                int x = baseX + dirX * sx * 8, z = baseZ + dirZ * sz * 8;
                if (free(f, taken, x, z)) return new int[]{x, z};
            }
        }
        int x = east ? f.maxX + 8 : f.minX - W - 8;
        int z = south ? f.maxZ + 8 : f.minZ - D - 8;
        for (int i = 0; i < 6; i++) {
            if (free(f, taken, x, z)) break;
            x += east ? 10 : -10;
        }
        return new int[]{x, z};
    }

    private static boolean free(Found f, List<int[]> taken, int x, int z) {
        int x2 = x + District.W, z2 = z + District.D;
        for (int[] b : f.pieces) {
            if (x2 + 3 >= b[0] && x - 3 <= b[2] && z2 + 3 >= b[1] && z - 3 <= b[3]) return false;
        }
        for (int[] t : taken) {
            if (x2 + 4 >= t[0] && x - 4 <= t[2] && z2 + 4 >= t[1] && z - 4 <= t[3]) return false;
        }
        return true;
    }
}
