package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.config.HangingWatersConfig;
import io.github.rowena151.endoverhaul.config.LookConfig;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Shafts of light down through water (Rowen, 2026-12-23, from the trailers: "god rays that are going into the deep end water",
 * and "caused by some sort of block ... instead of being biome specific"). A Void Froglight with deep water under it casts
 * them, in its own colour, in any world: mine it and they are gone, set one over a pool and it has its own. The lamps are
 * looked for in the chunks near the camera, two chunks a tick; {@link LightShafts} draws them.
 * One in a ceiling, or hung over a drop, casts one through the dry air to the floor in the same way ({@code look.airShafts}).
 */
public final class WaterShafts {
    private WaterShafts() {}

    /** A lamp that casts shafts: its block, its colour, how far down they reach, and whether that is through air alone. */
    private record Lamp(int x, int y, int z, int color, float length, boolean dry) {}

    /** Chunks round the camera that are looked through, and sections over and under it. */
    private static final int REACH = 4, TALL = 3, SIDE = 2 * REACH + 1;
    /** Shafts a lamp, the least water that shows one, the most air between a lamp and its water. */
    private static final int SHAFTS = 5, LEAST = 3, AIR = 6;
    /** How far a shaft leans at most, blocks per block down. */
    private static final double LEAN = 0.27;
    /** How much of a dry shaft's light is left where it meets the floor. */
    private static final float FLOOR = 0.3F;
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
        float glow = (float) HangingWatersConfig.shaftGlow(), air = LookConfig.AIR_SHAFTS.f();
        for (Lamp l : lit) {
            long h = BlockPos.asLong(l.x, l.y, l.z) * 0x9E3779B97F4A7C15L;
            h ^= h >>> 29;
            if (l.dry) {
                dry(out, l, air, h);
                continue;
            }
            for (int k = 0; k < SHAFTS; k++) {
                double turn = (k + (h >>> k * 8 & 255) / 255.0) * Math.PI * 2 / SHAFTS, lean = LEAN * (0.25 + 0.75 * (h >>> k * 7 + 5 & 255) / 255.0);
                Vec3 dir = new Vec3(Math.cos(turn) * lean, -1, Math.sin(turn) * lean).normalize();
                out.accept(new LightShafts.Shaft(new Vec3(l.x + 0.5 + Math.cos(turn) * 0.3, l.y, l.z + 0.5 + Math.sin(turn) * 0.3), dir, l.length, 0.3, 1.7, l.color, glow, h >>> k * 9));
            }
        }
    }

    /** Through air it falls nearly upright, one broad shaft and two thin ones that lean out of it, and still lights the floor a little. */
    private static void dry(Consumer<LightShafts.Shaft> out, Lamp l, float glow, long h) {
        if (glow <= 0) return;
        Vec3 foot = new Vec3(l.x + 0.5, l.y, l.z + 0.5);
        double wide = 0.6 + 0.09 * l.length;
        // near its full length there may be no floor: it has faded out by then
        float left = FLOOR * Mth.clamp((LookConfig.AIR_SHAFT_LENGTH.i() - l.length) / 4F, 0, 1);
        out.accept(new LightShafts.Shaft(foot, new Vec3(0, -1, 0), l.length, 0.5, wide, l.color, glow, h, left));
        for (int k = 0; k < 2; k++) {
            double turn = (h >>> k * 8 + 8 & 255) / 255.0 * Math.PI + k * Math.PI, lean = 0.04 + 0.05 * (h >>> k * 7 + 5 & 255) / 255.0;
            out.accept(new LightShafts.Shaft(foot.add(Math.cos(turn) * 0.25, 0, Math.sin(turn) * 0.25), new Vec3(Math.cos(turn) * lean, -1, Math.sin(turn) * lean).normalize(),
                    l.length, 0.18, wide * 0.4, l.color, glow * 0.8F, h >>> k * 9 + 9, left));
        }
    }

    private static int color(BlockState s) {
        return s.is(ModTearPond.TEAL_FROGLIGHT.get()) ? 0x6FF0E0 : s.is(ModTearPond.VIOLET_FROGLIGHT.get()) ? 0xB98CFF : s.is(ModTearPond.PALE_FROGLIGHT.get()) ? 0xDCE6D8 : 0;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || HangingWatersConfig.shaftGlow() <= 0 && LookConfig.AIR_SHAFTS.get() <= 0) {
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
        // those over water, and those that hang in the dry
        List<Lamp> found = new ArrayList<>(), high = new ArrayList<>();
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
                boolean dry = length <= 0;
                if (dry && (length = drop(chunk, bx, by, bz)) <= 0) continue;
                // lamps side by side cast as one, or a cluster would blind
                List<Lamp> kind = dry ? high : found;
                if (clear(kind, bx, by, bz)) kind.add(new Lamp(bx, by, bz, color, length, dry));
            }
        }
        long key = ChunkPos.asLong(x, z);
        // a dry one next to one over water would only blur it
        for (Lamp l : high) if (clear(found, l.x, l.y, l.z)) found.add(l);
        if (found.isEmpty()) LAMPS.remove(key);
        else LAMPS.put(key, found);
    }

    private static boolean clear(List<Lamp> lamps, int x, int y, int z) {
        for (Lamp l : lamps) if (Math.abs(l.x - x) <= 3 && Math.abs(l.z - z) <= 3 && Math.abs(l.y - y) <= 3) return false;
        return true;
    }

    /** How far it is through open air, and what light passes, to the floor under a lamp, or as far as the light shows over a deep drop (0: too little of it). */
    private static float drop(LevelChunk chunk, int x, int y, int z) {
        if (LookConfig.AIR_SHAFTS.get() <= 0) return 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int air = 0, most = LookConfig.AIR_SHAFT_LENGTH.i(), least = LookConfig.AIR_SHAFT_LEAST.i();
        while (air < Math.max(most, least) && !stops(chunk.getBlockState(m.set(x, y - 1 - air, z)), chunk, m)) air++;
        return air < least ? 0 : Math.min(air, most);
    }

    /** What ends a shaft through air: a fluid, leaves, or a block that fills its top or bottom. Rods, chains, webs and glass let it by. */
    private static boolean stops(BlockState s, LevelChunk chunk, BlockPos at) {
        if (s.isAir()) return false;
        if (s.canOcclude() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES)) return true;
        if (s.getBlock() instanceof TransparentBlock) return false;
        VoxelShape shape = s.getCollisionShape(chunk, at);
        return Block.isFaceFull(shape, Direction.UP) || Block.isFaceFull(shape, Direction.DOWN);
    }

    /** How far down a lamp's light shows: through a little air and then the water under it (0: no water there, or too little). */
    private static float length(LevelChunk chunk, int x, int y, int z) {
        if (HangingWatersConfig.shaftGlow() <= 0) return 0;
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
