package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Shafts of light down through water (Rowen, 2026-12-23, from the trailers: "god rays that are going into the deep end water",
 * and "caused by some sort of block ... instead of being biome specific"). A Void Froglight with deep water under it casts
 * them, in its own colour, in any world: mine it and they are gone, set one over a pool and it has its own. The lamps are
 * looked for in the chunks near the camera, two chunks a tick; {@link LightShafts} draws them.
 */
public final class WaterShafts {
    private WaterShafts() {}

    /** A lamp that casts shafts: its block, its colour, how far down they reach. */
    private record Lamp(int x, int y, int z, int color, float length) {}

    /** Chunks round the camera that are looked through, and sections over and under it. */
    private static final int REACH = 4, TALL = 3, SIDE = 2 * REACH + 1;
    /** Shafts a lamp, the least water that shows one, the most air between a lamp and its water. */
    private static final int SHAFTS = 5, LEAST = 3, AIR = 6;
    /** How far a shaft leans at most, blocks per block down. */
    private static final double LEAN = 0.27;
    private static final Long2ObjectOpenHashMap<List<Lamp>> LAMPS = new Long2ObjectOpenHashMap<>();
    /** The lamps that cast now: the nearest of {@link #LAMPS}. */
    private static List<Lamp> lit = List.of();
    private static ClientLevel seen;
    private static int cursor, near;

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> forget(null));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        LightShafts.source(WaterShafts::cast);
    }

    private static void cast(Consumer<LightShafts.Shaft> out) {
        float glow = (float) HangingWatersConfig.shaftGlow();
        for (Lamp l : lit) {
            long h = BlockPos.asLong(l.x, l.y, l.z) * 0x9E3779B97F4A7C15L;
            h ^= h >>> 29;
            for (int k = 0; k < SHAFTS; k++) {
                double turn = (k + (h >>> k * 8 & 255) / 255.0) * Math.PI * 2 / SHAFTS, lean = LEAN * (0.25 + 0.75 * (h >>> k * 7 + 5 & 255) / 255.0);
                Vec3 dir = new Vec3(Math.cos(turn) * lean, -1, Math.sin(turn) * lean).normalize();
                out.accept(new LightShafts.Shaft(new Vec3(l.x + 0.5 + Math.cos(turn) * 0.3, l.y, l.z + 0.5 + Math.sin(turn) * 0.3), dir, l.length, 0.3, 1.7, l.color, glow, h >>> k * 9));
            }
        }
    }

    private static int color(BlockState s) {
        return s.is(ModTearPond.TEAL_FROGLIGHT.get()) ? 0x6FF0E0 : s.is(ModTearPond.VIOLET_FROGLIGHT.get()) ? 0xB98CFF : s.is(ModTearPond.PALE_FROGLIGHT.get()) ? 0xDCE6D8 : 0;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || HangingWatersConfig.shaftGlow() <= 0) {
            forget(null);
            return;
        }
        if (mc.level != seen) forget(mc.level); // another dimension: its lamps are not here
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        int cx = Mth.floor(cam.x) >> 4, cz = Mth.floor(cam.z) >> 4;
        LAMPS.keySet().removeIf((long k) -> Math.abs(ChunkPos.getX(k) - cx) > REACH || Math.abs(ChunkPos.getZ(k) - cz) > REACH);
        // the chunks round the camera within half a second, so a lamp set or mined there shows; the others in their turn
        near = (near + 1) % 9;
        cursor = (cursor + 1) % (SIDE * SIDE);
        scan(mc, cx - 1 + near % 3, cz - 1 + near / 3, Mth.floor(cam.y) >> 4);
        scan(mc, cx - REACH + cursor % SIDE, cz - REACH + cursor / SIDE, Mth.floor(cam.y) >> 4);
        if (cursor % 5 == 0) nearest(cam);
    }

    private static void forget(ClientLevel now) {
        LAMPS.clear();
        lit = List.of();
        seen = now;
    }

    private static void nearest(Vec3 cam) {
        List<Lamp> all = new ArrayList<>();
        LAMPS.values().forEach(all::addAll);
        int most = HangingWatersConfig.shaftLamps();
        if (all.size() > most) {
            all.sort(Comparator.comparingDouble(l -> cam.distanceToSqr(l.x, l.y, l.z)));
            all = all.subList(0, most);
        }
        lit = all;
    }

    private static void scan(Minecraft mc, int x, int z, int cy) {
        LevelChunk chunk = mc.level.getChunkSource().getChunk(x, z, false);
        List<Lamp> found = null;
        for (int sy = cy - TALL; chunk != null && sy <= cy + TALL; sy++) {
            int at = chunk.getSectionIndexFromSectionY(sy);
            if (at < 0 || at >= chunk.getSectionsCount()) continue;
            LevelChunkSection section = chunk.getSection(at);
            if (section.hasOnlyAir() || !section.maybeHas(s -> color(s) != 0)) continue;
            for (int i = 0; i < 4096; i++) {
                int color = color(section.getBlockState(i & 15, i >> 8, i >> 4 & 15));
                if (color == 0) continue;
                int bx = chunk.getPos().getMinBlockX() + (i & 15), by = (sy << 4) + (i >> 8), bz = chunk.getPos().getMinBlockZ() + (i >> 4 & 15);
                float length = length(chunk, bx, by, bz);
                if (length <= 0) continue;
                if (found == null) found = new ArrayList<>();
                // lamps side by side cast as one, or a cluster would blind
                if (found.stream().noneMatch(l -> Math.abs(l.x - bx) <= 3 && Math.abs(l.z - bz) <= 3 && Math.abs(l.y - by) <= 3)) found.add(new Lamp(bx, by, bz, color, length));
            }
        }
        long key = ChunkPos.asLong(x, z);
        if (found == null) LAMPS.remove(key);
        else LAMPS.put(key, found);
    }

    /** How far down a lamp's light shows: through a little air and then the water under it (0: no water there, or too little). */
    private static float length(LevelChunk chunk, int x, int y, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int air = 0, water = 0, most = HangingWatersConfig.shaftLength();
        while (air + water < most) {
            BlockState s = chunk.getBlockState(m.set(x, y - 1 - air - water, z));
            if (s.getFluidState().is(FluidTags.WATER)) water++;
            else if (s.isAir() && water == 0 && air < AIR) air++;
            else break;
        }
        return water < LEAST ? 0 : air + water;
    }
}
