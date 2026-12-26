package io.github.rowena151.endoverhaul.lith;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.MobUsesConfig;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.state.BlockState;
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
 * They work in every dimension. Dragon's Breath poured on one grows a Lith between it and the nearest free Mooring
 * ({@link #wake}), so a ferry can be had anywhere, over a lake or a ravine as over the void.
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
        if (!(e.getLevel() instanceof ServerLevel end)) return;
        BlockPos p = e.getPos();
        UUID owner = e.getEntity() instanceof Player pl ? pl.getUUID() : null;
        List<BlockPos> candidates = new ArrayList<>();
        if (e.getPlacedBlock().is(Blocks.LODESTONE)) candidates.add(p);
        if (e.getPlacedBlock().is(ModLith.WORN_END_STONE.get())) for (Direction d : Direction.Plane.HORIZONTAL) candidates.add(p.relative(d));
        for (BlockPos m : candidates)
            if (isMooring(end, m)) LithLanes.get(end).addMooring(m, owner);
    }

    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.isCanceled() || !(e.getLevel() instanceof ServerLevel end)) return;
        BlockPos p = e.getPos();
        LithLanes lanes = LithLanes.get(end);
        if (e.getState().is(Blocks.LODESTONE)) lanes.removeMooring(p);
        if (e.getState().is(ModLith.WORN_END_STONE.get())) for (Direction d : Direction.Plane.HORIZONTAL) lanes.removeMooring(p.relative(d));
    }

    // ---- retargeting with a Lodestone Compass ----

    /** A compass linked to a Lodestone in this dimension, or null. */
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
        boolean[] shallow = new boolean[1];
        Vec3 dockAt = dockBeside(end, m, kept, height, shallow);
        if (dockAt == null) return say(player, shallow[0] ? "too_shallow" : "no_shore");
        if (dockAt.distanceTo(lane.home) > range || kept.distanceTo(lane.home) > range) return say(player, "too_far");
        if (shallow[0] && kept.distanceTo(dockAt) < 8) return say(player, "too_shallow");
        if (kept.distanceTo(dockAt) < 8 || kept.distanceTo(dockAt) > EndOverhaulConfig.lithMaxGap() + 16
                || Math.abs(kept.y - dockAt.y) > EndOverhaulConfig.lithMaxClimb()) return say(player, "bad_gap");
        for (LithLanes.Lane other : lanes.near(dockAt.x, dockAt.z, 16))
            if (other != lane && (other.a.distanceTo(dockAt) < 8 || other.b.distanceTo(dockAt) < 8)) return say(player, "taken");
        if (!clearWay(end, keepA ? kept : dockAt, keepA ? dockAt : kept, height)) return blocked(end, obstacle(end, keepA ? kept : dockAt, keepA ? dockAt : kept, height), player);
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
     * the first open column; the Lith waits 2.5 blocks past it, its back flush with the last ground, or a little over it
     * if that is right at the water. {@code shallow} is set if it came through 8 blocks or more, on this side
     * of {@code toward}, of water with its floor too high for a Lith: no puddle, but a crossing were it deeper.
     */
    @Nullable
    static Vec3 dockBeside(ServerLevel end, BlockPos m, Vec3 toward, double height, boolean[] shallow) {
        double dx = toward.x - (m.getX() + 0.5), dz = toward.z - (m.getZ() + 0.5), len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1) return null;
        dx /= len;
        dz /= len;
        int top = m.getY() + 1, ford = 0;
        boolean void_ = end.dimension() == Level.END;
        for (int i = 1; i <= 48; i++) {
            int x = Mth.floor(m.getX() + 0.5 + dx * i), z = Mth.floor(m.getZ() + 0.5 + dz * i);
            end.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
            if (!void_) {
                int g = ground(end, x, z, top - 1, top - Mth.ceil(height) - 1);
                boolean step = solid(end, x, top, z), over = solid(end, x, top + 1, z) || solid(end, x, top + 2, z);
                if (step) { // a step up is still the shore; a wall, a tree or a hedge just stands on it
                    BlockState s = end.getBlockState(new BlockPos(x, top, z));
                    if (!over && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS)) top++;
                    continue;
                }
                if (g == OPEN && over) continue;
                if (g == OPEN) return new Vec3(m.getX() + 0.5 + dx * (i + 2.5), top - height + (washes(end, x, top - 1, z) ? MobUsesConfig.lithFreeboard() : 0), m.getZ() + 0.5 + dz * (i + 2.5));
                // Down a slope with it, but not under the water: it keeps to the height of the shore.
                if (end.getFluidState(new BlockPos(x, g, z)).isEmpty()) top = g;
                else if (i < len && ++ford >= 8) shallow[0] = true;
                continue;
            }
            int h = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.WORLD_SURFACE, x, z);
            if (h < LAND) return new Vec3(m.getX() + 0.5 + dx * (i + 2.5), top - height, m.getZ() + 0.5 + dz * (i + 2.5));
            top = h;
        }
        return null;
    }

    private static final int OPEN = Integer.MIN_VALUE;

    /** Whether the water (or ice) at that shore would wash over a Lith's back held level with it. */
    private static boolean washes(ServerLevel level, int x, int y, int z) {
        BlockState s = level.getBlockState(new BlockPos(x, y, z));
        return !s.getFluidState().isEmpty() || breaks(level, s);
    }

    /** Whether a Lith goes through {@code s} as it swims: the ice that frost lays on open water, not an iceberg's. */
    static boolean breaks(ServerLevel level, BlockState s) {
        return (s.is(Blocks.ICE) || s.is(Blocks.FROSTED_ICE)) && MobUsesConfig.lithBreaksIce() && level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
    }

    /** The height of the first ground in the column from {@code from} down to {@code to}; OPEN if a Lith would fit there (water and thin ice are no hindrance). */
    private static int ground(ServerLevel level, int x, int z, int from, int to) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 0, z);
        for (int y = from; y >= to; y--) {
            BlockState s = level.getBlockState(p.setY(y));
            if (!s.getCollisionShape(level, p).isEmpty() && !breaks(level, s)) return y + 1;
        }
        return OPEN;
    }

    private static boolean solid(ServerLevel level, int x, int y, int z) {
        return ground(level, x, z, y, y) != OPEN;
    }

    /** What solid block first stands in the way of a Lith (and of who sits on it) from dock to dock, away from the shores; null if the way is clear. */
    @Nullable
    private static BlockPos obstacle(ServerLevel level, Vec3 a, Vec3 b, double height) {
        if (level.dimension() == Level.END) return null; // LithManager.clear looks there
        double len = a.distanceTo(b);
        Vec3 dir = b.subtract(a).normalize(), side = new Vec3(-dir.z, 0, dir.x).normalize();
        double ends = Math.min(4.5, len / 2);
        for (double s = ends; s <= len - ends; s += 1.0) {
            Vec3 p = a.add(dir.scale(s));
            for (int k = -3; k <= 3; k++) {
                int x = Mth.floor(p.x + side.x * k), z = Mth.floor(p.z + side.z * k);
                level.getChunk(x >> 4, z >> 4, ChunkStatus.FULL, true);
                int g = ground(level, x, z, Mth.floor(p.y + height) + 1, Mth.floor(p.y));
                if (g != OPEN) return new BlockPos(x, g - 1, z);
            }
        }
        return null;
    }

    private static boolean clearWay(ServerLevel level, Vec3 a, Vec3 b, double height) {
        return level.dimension() == Level.END ? LithManager.clear(level, a, b, height, false, true) : obstacle(level, a, b, height) == null;
    }

    // ---- growing one ----

    /** Dragon's Breath poured on a Mooring (its Lodestone or its frame). */
    public static void onUse(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        ItemStack held = e.getItemStack();
        if (e.getEntity().isSpectator() || !held.is(net.minecraft.world.item.Items.DRAGON_BREATH) || !MobUsesConfig.mooringsGrowLiths()) return;
        Level level = e.getLevel();
        BlockPos m = isMooring(level, e.getPos()) ? e.getPos() : level.getBlockState(e.getPos()).is(ModLith.WORN_END_STONE.get())
                ? lodestonesBeside(level, e.getPos()).stream().findFirst().orElse(null) : null;
        if (m == null) return;
        e.setCanceled(true);
        e.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide));
        if (!(level instanceof ServerLevel sl) || !"woken".equals(wake(sl, m, e.getEntity()))) return;
        Player p = e.getEntity();
        if (!p.getAbilities().instabuild) p.setItemInHand(e.getHand(), net.minecraft.world.item.ItemUtils.createFilledResult(held, p, new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE)));
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, m.getX() + 0.5, m.getY() + 1.1, m.getZ() + 0.5, 40, 0.8, 0.15, 0.8, 0.02);
        sl.playSound(null, m, io.github.rowena151.endoverhaul.registry.ModSounds.LITH_UNDOCK.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1.5F, 1.3F);
    }

    /**
     * Grows a small Lith at the Mooring {@code m}, on a lane to the nearest other Mooring nobody's Lith docks at that it
     * can reach. One whose Lith is gone gets it back at once. Returns "woken", or why not (a message key).
     */
    public static String wake(ServerLevel level, BlockPos m, Player player) {
        LithLanes lanes = LithLanes.get(level);
        long now = level.getGameTime(), key = m.asLong();
        boolean guarded = EndOverhaulConfig.serverPreset() == EndOverhaulConfig.Preset.PUBLIC;
        UUID mine = lanes.mooringOwner(m);
        if (guarded && mine != null && !mine.equals(player.getUUID())) return say(player, "not_yours");
        for (LithLanes.Lane l : List.copyOf(lanes.all())) {
            if (l.mooringA != key && l.mooringB != key) continue;
            if (l.alive()) return say(player, "taken");
            if (l.entity != null && level.getEntity(l.entity) instanceof Lith gone && !gone.isRemoved()) return say(player, "dying"); // still crumbling
            if (l.grown && (l.mooringA == 0 || l.mooringB == 0)) { // its other Mooring is gone, and it with that
                lanes.removeLane(l.id);
                continue;
            }
            l.regrowAt = 0;
            l.bornAt = now;
            l.held = now - (l.mooringA == key ? 0 : LithPath.clockFor(l.length(), EndOverhaulConfig.lithSpeed(), EndOverhaulConfig.lithPause(), 1, true));
            lanes.changed();
            return say(player, "woken");
        }
        Long last = LAST_TRY.get(player.getUUID()); // it loads the chunks on the way
        if (last != null && now - last < 20) return "cooldown";
        LAST_TRY.put(player.getUUID(), now);
        lanes.addMooring(m, player.getUUID());
        double height = ModLith.LITH.get().getDimensions().height();
        int reach = EndOverhaulConfig.lithMaxGap() + 16;
        String why = "alone";
        BlockPos inWay = null; // what stands before the nearest it could else have reached
        int tried = 0;
        for (BlockPos o : lanes.freeMoorings(m, reach + 96)) {
            if (++tried > 4) break;
            level.getChunk(o.getX() >> 4, o.getZ() >> 4, ChunkStatus.FULL, true);
            if (!isMooring(level, o)) {
                lanes.removeMooring(o);
                continue;
            }
            UUID owner = lanes.mooringOwner(o);
            if (guarded && owner != null && !owner.equals(player.getUUID())) {
                why = "not_yours";
                continue;
            }
            boolean[] shallow = new boolean[1];
            Vec3 a = dockBeside(level, m, Vec3.atCenterOf(o), height, shallow), b = dockBeside(level, o, Vec3.atCenterOf(m), height, shallow);
            if (a == null || b == null) {
                why = shallow[0] ? "too_shallow" : "no_shore";
                continue;
            }
            double gap = a.distanceTo(b);
            // Docks that passed each other: the open ground between the two is no wider than a Lith.
            Vec3 way = Vec3.atCenterOf(o).subtract(Vec3.atCenterOf(m)).multiply(1, 0, 1);
            boolean passed = gap < 8 || b.subtract(a).multiply(1, 0, 1).dot(way) <= 0;
            if (passed || gap > reach || Math.abs(a.y - b.y) > EndOverhaulConfig.lithMaxClimb()) {
                why = passed && shallow[0] ? "too_shallow" : "bad_gap";
                continue;
            }
            if (lanes.near(a.x, a.z, 16).stream().anyMatch(l -> l.a.distanceTo(a) < 8 || l.b.distanceTo(a) < 8)
                    || lanes.near(b.x, b.z, 16).stream().anyMatch(l -> l.a.distanceTo(b) < 8 || l.b.distanceTo(b) < 8)) {
                why = "taken";
                continue;
            }
            if (!clearWay(level, a, b, height)) {
                if (inWay == null) inWay = obstacle(level, a, b, height);
                why = "blocked";
                continue;
            }
            LithLanes.Lane lane = lanes.add(a, b, LithVariant.of(level.getBlockState(m.below())), (float) EndOverhaulConfig.lithHealth(), now);
            lane.placed = lane.grown = true;
            lane.mooringA = key;
            lane.mooringB = o.asLong();
            lane.held = now; // at the start of its wait here
            lanes.changed();
            return say(player, "woken");
        }
        return why.equals("blocked") ? blocked(level, inWay, player) : say(player, why);
    }

    /** Tells {@code player} what stands in the way and how far off, and marks it with a wisp of breath; {@code at} null: only that something does (the End's own check). */
    private static String blocked(ServerLevel level, @Nullable BlockPos at, Player player) {
        if (at == null) return say(player, "blocked");
        player.displayClientMessage(Component.translatable("message.endoverhaul.lith.blocked_at", level.getBlockState(at).getBlock().getName(), (int) Math.sqrt(at.distToCenterSqr(player.position()))), true);
        if (player instanceof net.minecraft.server.level.ServerPlayer p)
            level.sendParticles(p, net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH, true, at.getX() + 0.5, at.getY() + 1.5, at.getZ() + 0.5, 60, 0.3, 0.8, 0.3, 0.01);
        return "blocked";
    }

    // ---- holds, calls and comparators, every tick ----

    /** Last time each player tried to retarget (a retarget loads chunks, so it is rate-limited). */
    private static final java.util.Map<UUID, Long> LAST_TRY = new java.util.WeakHashMap<>();

    public static void onLevelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel end)) return;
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
        if (!(e.getLevel() instanceof ServerLevel end)) return;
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
