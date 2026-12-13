package io.github.zunserz.santahiddenbase;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.lang.reflect.Method;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@Mod(value = "santa_hidden_base", dist = Dist.DEDICATED_SERVER)
public final class HiddenSantaBase {
    private static final System.Logger LOG = System.getLogger("Santa Hidden Base");
    private static final Random RANDOM = new SecureRandom();
    private static final String BASE_CLASS = "net.liukrast.santa.world.level.levelgen.SantaBase";
    private static final ThreadLocal<Boolean> SECRET = ThreadLocal.withInitial(() -> false);
    public static boolean secretPlacement() { return SECRET.get(); }

    public HiddenSantaBase() { NeoForge.EVENT_BUS.register(this); }

    @SubscribeEvent
    public void onStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        Path root = event.getServer().getWorldPath(LevelResource.ROOT);
        Path marker = root.resolve("santa_hidden_base.inprogress");
        try {
            Class<?> type = Class.forName(BASE_CLASS);
            Method getPos = type.getMethod("getPos", ServerLevel.class);
            Method generate = type.getMethod("generate", ServerLevel.class, BlockPos.class);
            if (getPos.invoke(null, level) != null) {
                LOG.log(System.Logger.Level.INFO, "Existing Santa base preserved.");
                if (!Files.notExists(marker)) LOG.log(System.Logger.Level.WARNING, "An interrupted placement marker remains; verify the world backup if needed.");
                return;
            }
            if (!Files.notExists(marker)) {
                LOG.log(System.Logger.Level.WARNING, "Previous placement was interrupted or marker inaccessible. Restore/check world backup before removing santa_hidden_base.inprogress.");
                return;
            }
            if (!event.getServer().getWorldData().worldGenOptions().generateStructures()) {
                LOG.log(System.Logger.Level.INFO, "World structure generation is disabled; no placement.");
                return;
            }
            var template = level.getStructureManager().get(ResourceLocation.fromNamespaceAndPath("santa_logistics", "santa_base"));
            if (template.isEmpty()) {
                LOG.log(System.Logger.Level.WARNING, "Original Santa base template is unavailable; no placement.");
                return;
            }
            Vec3i size = template.get().getSize();
            BlockPos candidate = choose(level, root.resolve("region"), size.getX(), size.getZ());
            if (candidate == null) {
                LOG.log(System.Logger.Level.WARNING, "No safe fresh terrain found. Existing land was not modified; retry on next server start.");
                return;
            }
            // Fail closed on interruption. Never automatically try a second placement after partial modification.
            Files.createFile(marker);
            SECRET.set(true);
            try {
                Object result = generate.invoke(null, level, candidate);
                if (result == null || getPos.invoke(null, level) == null) {
                    LOG.log(System.Logger.Level.WARNING, "Original generator did not confirm placement. Check backup; automatic retry blocked.");
                    return;
                }
                // Flush the actual generated chunks and native SavedData before clearing the marker.
                if (!event.getServer().saveEverything(true, true, true)) {
                    LOG.log(System.Logger.Level.WARNING, "World save did not confirm success; placement marker retained.");
                    return;
                }
                Files.deleteIfExists(marker);
                LOG.log(System.Logger.Level.INFO, "Santa base generated. Location hidden.");
            } finally { SECRET.remove(); }
        } catch (Exception | LinkageError e) {
            LOG.log(System.Logger.Level.ERROR, "Santa base placement stopped safely: " + e.getClass().getSimpleName() + ". If placement began, check backup before retrying.");
        }
    }

    private static BlockPos choose(ServerLevel level, Path region, int sx, int sz) {
        BlockPos spawn = level.getSharedSpawnPos();
        // Santa 1.1.2: template offset (-24,-5,-9), two 112-block channels,
        // channel half-width up to 32, fluid repair +10; plus 256-block safety margin.
        int left = 24 + 112 + 10 + 256;
        int right = Math.max(0, sx - 24) + 112 + 10 + 256;
        int north = Math.max(9, 32) + 10 + 256;
        int south = Math.max(sz - 9, 32) + 10 + 256;
        BlockPos fallback = null;
        // First prefer a nearby snowy area; only widen search if no safe land is available.
        for (int max : new int[]{6000, 10000, 16000}) {
            for (int attempt = 0; attempt < 384; attempt++) {
                double angle = RANDOM.nextDouble() * 2 * Math.PI;
                double radius = Math.sqrt(1200.0 * 1200.0 + RANDOM.nextDouble() * (max * (double) max - 1200.0 * 1200.0));
                int x = spawn.getX() + (int)Math.round(Math.cos(angle) * radius);
                int z = spawn.getZ() + (int)Math.round(Math.sin(angle) * radius);
                if (!fresh(level, region, x-left, z-north, x+right, z+south)) continue;
                var biome = level.getUncachedNoiseBiome(Math.floorDiv(x,4), 16, Math.floorDiv(z,4));
                if (biome.is(Tags.Biomes.IS_AQUATIC) || biome.is(Tags.Biomes.IS_BEACH)) continue;
                BlockPos pos = new BlockPos(x, 64, z); // native generator calculates actual Y
                if (biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.SNOWY_TAIGA)) return pos;
                if (fallback == null) fallback = pos;
            }
            if (fallback != null) return fallback;
        }
        return null;
    }

    static boolean fresh(ServerLevel level, Path region, int x0, int z0, int x1, int z1) {
        var border = level.getWorldBorder();
        if (!border.isWithinBounds(new BlockPos(x0,64,z0)) || !border.isWithinBounds(new BlockPos(x1,64,z1))) return false;
        // Fail closed: refuse every region that has a file, even if some of its chunks are empty.
        // This is deliberately stricter than checking only the center of the structure.
        for (int rx=Math.floorDiv(x0,512); rx<=Math.floorDiv(x1,512); rx++) {
            for (int rz=Math.floorDiv(z0,512); rz<=Math.floorDiv(z1,512); rz++) {
                if (!Files.notExists(region.resolve("r."+rx+"."+rz+".mca"))) return false;
            }
        }
        var cache = level.getChunkSource();
        for (int cx=Math.floorDiv(x0,16); cx<=Math.floorDiv(x1,16); cx++) {
            for (int cz=Math.floorDiv(z0,16); cz<=Math.floorDiv(z1,16); cz++) {
                if (cache.hasChunk(cx,cz)) return false;
            }
        }
        // No player should be in or near a candidate even on an integrated server.
        for (var player : level.players()) {
            if (player.getX() >= x0-256 && player.getX() <= x1+256 && player.getZ() >= z0-256 && player.getZ() <= z1+256) return false;
        }
        return true;
    }
}
