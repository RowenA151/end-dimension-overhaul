package io.github.rowena151.endoverhaul.lith;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModLith;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Lith Moorings: a vanilla Lodestone with Worn End Stone on its four sides. A Lodestone Compass linked to one, used
 * on a docked Lith, moves the lane's far end to that Mooring; a redstone signal on the Lodestone holds the Lith there
 * while it is docked; a bell rung near one calls its Lith; a comparator on the frame reads whether it is docked.
 * Moorings are kept in LithLanes (with who built them), so a lane can be pointed at one in unloaded chunks.
 */
public final class LithMoorings {
    private LithMoorings() {}

    private static final int LAND = 8;
    private static final long NONE = Long.MIN_VALUE;

    public static boolean isMooring(Level level, BlockPos lodestone) {
        if (!level.getBlockState(lodestone).is(Blocks.LODESTONE)) return false;
        for (Direction d : Direction.Plane.HORIZONTAL)
            if (!level.getBlockState(lodestone.relative(d)).is(ModLith.WORN_END_STONE.get())) return false;
        return true;
    }

    /** Lodestones next to a frame block that make Moorings. */
    public static List<BlockPos> lodestonesBeside(Level level, BlockPos frame) {
        List<BlockPos> out = new ArrayList<>(1);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos m = frame.relative(d);
            if (isMooring(level, m)) out.add(m);
        }
        return out;
    }

    /** True while some lane's Lith is docked at the end that this Mooring holds. */
    public static boolean docked(ServerLevel end, BlockPos mooring) {
        long key = mooring.asLong(), now = end.getGameTime();
        for (LithLanes.Lane l : LithLanes.get(end).all()) {
            if (!l.alive() || l.dying || (l.mooringA != key && l.mooringB != key)) continue;
            LithPath.Dock dock = Lith.state(l, now).dock();
            if (dock == LithPath.Dock.A && l.mooringA == key || dock == LithPath.Dock.B && l.mooringB == key) return true;
        }
        return false;
    }

    // ---- building and breaking ----

    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getLevel() instanceof ServerLevel end) || end.dimension() != Level.END) return;
        BlockPos p = e.getPos();
        UUID owner = e.getEntity() instanceof Player pl ? pl.getUUID() : null;
        List<BlockPos> candidates = new ArrayList<>();
        if (e.getPlacedBlock().is(Blocks.LODESTONE)) candidates.add(p);
        if (e.getPlacedBlock().is(ModLith.WORN_END_STONE.get())) for (Direction d : Direction.Plane.HORIZONTAL) candidates.add(p.relative(d));
        for (BlockPos m : candidates)
            if (isMooring(end, m)) LithLanes.get(end).addMooring(m, owner);
    }

    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.isCanceled() || !(e.getLevel() instanceof ServerLevel end) || end.dimension() != Level.END) return;
        BlockPos p = e.getPos();
        LithLanes lanes = LithLanes.get(end);
        if (e.getState().is(Blocks.LODESTONE)) lanes.removeMooring(p);
        if (e.getState().is(ModLith.WORN_END_STONE.get())) for (Direction d : Direction.Plane.HORIZONTAL) lanes.removeMooring(p.relative(d));
    }

    // ---- retargeting with a Lodestone Compass ----

    /** A compass linked to a Lodestone in the End, or null. */
    @Nullable
    public static BlockPos compassTarget(ItemStack stack, Level level) {
        var tracker = stack.get(DataComponents.LODESTONE_TRACKER);
        if (tracker == null || tracker.target().isEmpty()) return null;
        GlobalPos g = tracker.target().get();
        return g.dimension() == level.dimension() ? g.pos() : null;
    }

    /**
     * Points {@code lane}'s far end at the Mooring {@code m}: the end the Lith is docked at stays. Says why not, if
     * not. Returns "retargeted", or the reason it wasn't (a message key under message.endoverhaul.lith).
     */
    public static String retarget(ServerLevel end, Lith lith, LithLanes.Lane lane, BlockPos m, Player player) {
        LithLanes lanes = LithLanes.get(end);
        long now = end.getGameTime();
        if (lane.wanders()) return say(player, "wanders");
        LithPath.Dock dock = Lith.state(lane, now).dock();
        if (dock == LithPath.Dock.NONE) return say(player, "not_docked");
        if (lane.dying) return say(player, "dying");
        // Range first, before any chunk is touched: the dock is never more than 48 + 3.5 blocks from its Mooring.
        Vec3 mc = Vec3.atCenterOf(m), keptEnd = dock == LithPath.Dock.A ? lane.a : lane.b;
        int range = EndOverhaulConfig.lithHomeRange();
        if (mc.distanceTo(lane.home) > range + 52) return say(player, "too_far");
        double span = new Vec3(mc.x - keptEnd.x, 0, mc.z - keptEnd.z).length();
        if (span > EndOverhaulConfig.lithMaxGap() + 16 + 52) return say(player, "bad_gap");
        // One try a second per player: each loads the chunks on the way.
        Long last = LAST_TRY.get(player.getUUID());
        if (last != null && end.getGameTime() - last < 20) return "cooldown";
        LAST_TRY.put(player.getUUID(), end.getGameTime());
        // Its chunk is loaded on demand; a Mooring someone took apart is forgotten here.
        end.getChunk(m.getX() >> 4, m.getZ() >> 4, ChunkStatus.FULL, true);
        if (!isMooring(end, m)) {
            lanes.removeMooring(m);
            return say(player, "no_mooring");
        }
        if (!lanes.hasMooring(m)) lanes.addMooring(m, null);
        UUID owner = lanes.mooringOwner(m);
        if (EndOverhaulConfig.serverPreset() == EndOverhaulConfig.Preset.PUBLIC && owner != null && !owner.equals(player.getUUID()))
            return say(player, "not_yours");
        boolean keepA = dock == LithPath.Dock.A;
        Vec3 kept = keepA ? lane.a : lane.b;
        double height = lith.getType().getDimensions().height();
        Vec3 dockAt = dockBeside(end, m, kept, height);
        if (dockAt == null) return say(player, "no_shore");
        if (dockAt.distanceTo(lane.home) > range || kept.distanceTo(lane.home) > range) return say(player, "too_far");
        if (kept.distanceTo(dockAt) < 8 || kept.distanceTo(dockAt) > EndOverhaulConfig.lithMaxGap() + 16
                || Math.abs(kept.y - dockAt.y) > EndOverhaulConfig.lithMaxClimb()) return say(player, "bad_gap");
        for (LithLanes.Lane other : lanes.near(dockAt.x, dockAt.z, 16))
            if (other != lane && (other.a.distanceTo(dockAt) < 8 || other.b.distanceTo(dockAt) < 8)) return say(player, "taken");
        if (!LithManager.clear(end, keepA ? kept : dockAt, keepA ? dockAt : kept, height, false, true)) return say(player, "blocked");
        if (keepA) {
            lane.b = dockAt;
            lane.mooringB = m.asLong();
        } else {
            lane.a = dockAt;
            lane.mooringA = m.asLong();
        }
        lane.calledToB = null;
        // Carry on from the dock it is at, at the start of its wait there.
        lane.held = now - (keepA ? 0 : LithPath.clockFor(lane.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), 1, true));
        lanes.changed();
        return say(player, "retargeted");
    }

    private static String say(Player p, String key) {
        p.displayClientMessage(Component.translatable("message.endoverhaul.lith." + key), true);
        return key;
    }

    /**
     * The dock beside the shore nearest a Mooring, facing the lane's kept end: from the Mooring walk toward that end to
     * the first open column; the Lith waits 2.5 blocks past it, its back flush with the last ground.
     */
    @Nullable
    static Vec3 dockBeside(ServerLevel end, BlockPos m, Vec3 toward, double height) {
        double dx = toward.x - (m.getX() + 0.5), dz = toward.z - (m.getZ() + 0.5), len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1) return null;
        dx /= len;
        dz /= len;
        int top = m.getY() + 1;
        for (int i = 1; i <= 48; i++) {
            int x = Mth.floor(m.getX() + 0.5 + dx * i), z = Mth.floor(m.getZ() + 0.5 + dz * i);
            end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
            int h = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x, z);
            if (h < LAND) return new Vec3(m.getX() + 0.5 + dx * (i + 2.5), top - height, m.getZ() + 0.5 + dz * (i + 2.5));
            top = h;
        }
        return null;
    }

    // ---- holds, calls and comparators, every tick ----

    /** Last time each player tried to retarget (a retarget loads chunks, so it is rate-limited). */
    private static final java.util.Map<UUID, Long> LAST_TRY = new java.util.WeakHashMap<>();

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel end) || end.dimension() != Level.END) return;
        tickLanes(end);
    }

    /** True where every block a Mooring check reads (the Lodestone, its frame and its neighbours) is loaded. */
    private static boolean loadedAround(ServerLevel end, BlockPos m) {
        return end.hasChunksAt(m.offset(-2, 0, -2), m.offset(2, 0, 2));
    }

    /** One tick of holds, bell calls and comparator updates for every lane in {@code end}. */
    public static void tickLanes(ServerLevel end) {
        LithLanes lanes = LithLanes.get(end);
        long now = end.getGameTime();
        java.util.Map<Long, Boolean> docked = new java.util.HashMap<>();
        for (LithLanes.Lane l : lanes.all()) {
            if (!l.alive() || l.dying) continue;
            LithPath.At st = Lith.state(l, now);
            if (l.mooringA != 0) docked.merge(l.mooringA, st.dock() == LithPath.Dock.A, Boolean::logicalOr);
            if (l.mooringB != 0) docked.merge(l.mooringB, st.dock() == LithPath.Dock.B, Boolean::logicalOr);
            // A powered Mooring holds its Lith while it is docked there (only while the Mooring is loaded).
            long here = st.dock() == LithPath.Dock.A ? l.mooringA : st.dock() == LithPath.Dock.B ? l.mooringB : 0L;
            if (here != 0L) {
                BlockPos m = BlockPos.of(here);
                if (loadedAround(end, m) && end.hasNeighborSignal(m) && isMooring(end, m)) {
                    l.held++;
                    lanes.changed();
                }
            }
            // Called from the far end: it cuts its wait short there and comes.
            if (l.calledToB != null) {
                boolean toB = l.calledToB;
                if (st.dock() == (toB ? LithPath.Dock.B : LithPath.Dock.A)) l.calledToB = null; // arrived
                else if (st.dock() == (toB ? LithPath.Dock.A : LithPath.Dock.B)) {
                    l.held = now - LithPath.clockFor(l.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), toB ? 0 : 1, toB);
                    l.calledToB = null;
                    lanes.changed();
                }
            }
        }
        // Comparators on a Mooring's frame read whether it is docked: tell them when that changes.
        docked.forEach((key, d) -> {
            BlockPos m = BlockPos.of(key);
            if (!loadedAround(end, m)) return;
            Boolean was = lanes.reported.put(key, d);
            if (was == null || was.booleanValue() != d)
                for (Direction dir : Direction.Plane.HORIZONTAL)
                    end.updateNeighbourForOutputSignal(m.relative(dir), ModLith.WORN_END_STONE.get());
        });
    }

    /** A bell rung within 8 blocks of a Mooring calls the Lith whose lane ends there. */
    public static void onGameEvent(VanillaGameEvent e) {
        if (!(e.getLevel() instanceof ServerLevel end) || end.dimension() != Level.END) return;
        if (!e.getVanillaEvent().is(GameEvent.BLOCK_CHANGE)) return;
        BlockPos at = BlockPos.containing(e.getEventPosition());
        if (!(end.getBlockState(at).getBlock() instanceof BellBlock)) return;
        call(end, at);
    }

    /** Calls the Liths whose lanes end at a Mooring within 8 blocks of the bell at {@code at}. */
    public static void call(ServerLevel end, BlockPos at) {
        LithLanes lanes = LithLanes.get(end);
        for (LithLanes.Lane l : lanes.all()) {
            if (!l.alive()) continue;
            for (boolean b : new boolean[] {false, true}) {
                long key = b ? l.mooringB : l.mooringA;
                if (key != 0 && BlockPos.of(key).distSqr(at) <= 64) {
                    BlockPos m = BlockPos.of(key);
                    if (loadedAround(end, m) && !isMooring(end, m)) {
                        lanes.removeMooring(m); // taken apart some way that broke no block event
                        continue;
                    }
                    l.calledToB = b;
                    lanes.changed();
                }
            }
        }
    }

    /**
     * The mod's own spawners (Grazers and Wyrms in the air above the ground, the Peeled and the Hollow on it) check
     * their spot through the position check: refused where the ground below is Worn End Stone.
     */
    public static void onPositionCheck(MobSpawnEvent.PositionCheck e) {
        if (!(e.getLevel() instanceof ServerLevel end) || end.dimension() != Level.END) return;
        BlockPos.MutableBlockPos p = e.getEntity().blockPosition().mutable();
        for (int i = 0; i < 16 && p.getY() > end.getMinBuildHeight(); i++) {
            p.move(Direction.DOWN);
            var st = end.getBlockState(p);
            if (st.isAir()) continue;
            if (st.is(ModLith.WORN_END_STONE.get())) e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
            return;
        }
    }

    /** Nothing spawns on Worn End Stone. */
    public static void onSpawnCheck(MobSpawnEvent.SpawnPlacementCheck e) {
        if (e.getLevel().getBlockState(e.getPos().below()).is(ModLith.WORN_END_STONE.get()))
            e.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
    }
}
