package io.github.rowena151.endoverhaul.travel;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.LatticeStar;
import io.github.rowena151.endoverhaul.lattice.LatticeNav;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Travel through the Lattice (docs/07): only the guided trip a Sealed First Liquid opens (the Lattice Gates were cut).
 * The traveller is parked, alone, in a small barrier cell in the Lattice dimension; their trip (a virtual End position)
 * is carried toward its target each tick, loading no chunks on the way, and ends on the island surface nearest it.
 */
public final class LatticeTravel {
    private LatticeTravel() {}

    /** Parking cells, one per slot along X, far enough apart that travellers never see each other. */
    private static final int PARK_Y = 100, PARK_SPACING = 1024, PARK_SLOTS = 4096; // beyond player tracking range (512)

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LatticeTravel::onTick);
        NeoForge.EVENT_BUS.addListener(LatticeTravel::onDamage);
        NeoForge.EVENT_BUS.addListener(LatticeTravel::onChangedDimension);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> CROUCHED.remove(e.getEntity().getUUID()));
    }

    public static boolean inLattice(Level level) {
        return level.dimension() == ModLattice.LATTICE;
    }

    public static Vec3 parking(int slot) {
        return new Vec3(slot * PARK_SPACING + 0.5, PARK_Y, 0.5);
    }

    /** A parking cell no traveller now in the Lattice holds, starting from one the player's id suggests. */
    private static int freeSlot(ServerLevel lattice, ServerPlayer p) {
        java.util.Set<Integer> taken = new java.util.HashSet<>();
        for (ServerPlayer other : lattice.players())
            if (other != p && other.getData(ModLattice.TRIP).active()) taken.add(other.getData(ModLattice.TRIP).slot());
        int start = Math.floorMod(p.getUUID().getLeastSignificantBits() ^ p.getUUID().getMostSignificantBits(), PARK_SLOTS);
        for (int k = 0; k < PARK_SLOTS; k++) if (!taken.contains((start + k) % PARK_SLOTS)) return (start + k) % PARK_SLOTS;
        return start;
    }

    /** Ticks each traveller has held crouch, to leave the way they came. */
    private static final java.util.Map<java.util.UUID, Integer> CROUCHED = new java.util.concurrent.ConcurrentHashMap<>();

    /** A 1×2 cell of barrier around the parking spot, so the traveller cannot walk off. */
    private static void buildCell(ServerLevel lattice, Vec3 at) {
        BlockPos b = BlockPos.containing(at);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int dy = -1; dy <= 2; dy++) {
                    boolean inside = dx == 0 && dz == 0 && (dy == 0 || dy == 1);
                    lattice.setBlock(b.offset(dx, dy, dz), inside ? Blocks.AIR.defaultBlockState() : Blocks.BARRIER.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
    }

    /**
     * Into the Lattice from where {@code p} stands in the End, on a guided trip to End (tx, tz) (a Sealed First Liquid
     * drunk): the Lattice carries them there whatever their gaze, and they arrive on the island surface nearest it.
     * Crouching a while lets them out where they drank. False if there is no Lattice.
     */
    public static boolean enterGuided(ServerPlayer p, int tx, int tz) {
        ServerLevel lattice = p.server.getLevel(ModLattice.LATTICE);
        if (lattice == null || p.level().dimension() != Level.END) return false;
        int slot = freeSlot(lattice, p);
        Vec3 park = parking(slot);
        buildCell(lattice, park);
        int ex = p.getBlockX(), ez = p.getBlockZ();
        LatticeNav.State start = new LatticeNav.State(ex + 0.5, ez + 0.5, 0, 0, 0, false, ex, ez);
        p.changeDimension(new DimensionTransition(lattice, park, Vec3.ZERO, p.getYRot(), 0, entity -> {
            if (entity instanceof ServerPlayer sp) {
                sp.setData(ModLattice.TRIP, LatticeTrip.guided(start, slot, tx, tz));
                sp.setPortalCooldown();
            }
        }));
        return p.level() == lattice;
    }

    /** One tick of a guided trip: on toward its target whatever the gaze; crouch a while to get out where it began. */
    private static void guidedTick(ServerPlayer p, LatticeTrip trip, int crouched) {
        LatticeNav.State s = trip.nav();
        if (crouched >= EndOverhaulConfig.latticeLeaveTicks()) {
            CROUCHED.remove(p.getUUID());
            arriveAt(p, s.entryX(), s.entryZ());
            return;
        }
        LatticeStar target = new LatticeStar(trip.targetX(), trip.targetZ());
        LatticeNav.Step step = LatticeNav.step(s, target, EndOverhaulConfig.latticeNav());
        // Nearly there already (a star overhead): no trip to speak of.
        if (step.arrived() || Math.hypot(trip.targetX() + 0.5 - s.x(), trip.targetZ() + 0.5 - s.z()) <= EndOverhaulConfig.latticeNav().arrive()) {
            arriveAt(p, trip.targetX(), trip.targetZ());
            return;
        }
        if (step.state().speed() > 0 && p.tickCount % 30 == 0) {
            float f = (float) Math.max(0, Math.min(1, Math.log1p(step.state().speed()) / Math.log1p(EndOverhaulConfig.latticeNav().maxSpeed() * 100)));
            p.playNotifySound(net.minecraft.sounds.SoundEvents.BEACON_AMBIENT, net.minecraft.sounds.SoundSource.PLAYERS, 0.4F + 0.6F * f, 0.6F + 1.0F * f);
        }
        p.setData(ModLattice.TRIP, trip.next(step.state()));
        send(p, step.state(), List.of(target), target);
    }

    /** Out of the Lattice in the End at (x, z): the nearest island surface (endLandingSearchRadius), else a platform. */
    public static void arriveAt(ServerPlayer p, int x, int z) {
        ServerLevel end = p.server.getLevel(Level.END);
        if (end == null) return;
        LatticeTrip trip = p.getData(ModLattice.TRIP);
        BlockPos land = besideWell(end, PositionalTravel.endLanding(end, x, z), trip.entryX() + 0.5, trip.entryZ() + 0.5);
        p.setData(ModLattice.TRIP, LatticeTrip.NONE);
        io.github.rowena151.endoverhaul.first.WellSink.rest(p); // not straight back into the well they came up beside
        p.changeDimension(new DimensionTransition(end, Vec3.atBottomCenterOf(land), Vec3.ZERO, p.getYRot(), 0, entity -> entity.setPortalCooldown()));
    }

    /**
     * A landing in a First well's basin (a trip bound for a well, or back out where one was entered) moves out onto its
     * rim, {@code firstWells.entryLandDistance} from the Heart on the side the trip came from (2026-12-20).
     */
    public static BlockPos besideWell(ServerLevel end, BlockPos land, double fromX, double fromZ) {
        // The landing stands on the Heart, the liquid or the rim (or a block over them): look from one to three below it.
        var heart = io.github.rowena151.endoverhaul.block.WellHeartBlockEntity.near(end, land.below(2));
        if (heart == null) return land;
        BlockPos h = heart.getBlockPos();
        double dx = fromX - h.getX() - 0.5, dz = fromZ - h.getZ() - 0.5, len = Math.hypot(dx, dz);
        if (len < 2) {
            dx = 1;
            dz = 0;
        } else {
            dx /= len;
            dz /= len;
        }
        int d = io.github.rowena151.endoverhaul.config.WellEntryConfig.landDistance();
        for (int turn = 0; turn < 4; turn++) {
            double rx = turn % 2 == 0 ? dx : -dz, rz = turn % 2 == 0 ? dz : dx;
            if (turn >= 2) {
                rx = -rx;
                rz = -rz;
            }
            BlockPos at = PositionalTravel.endLanding(end, (int) Math.floor(h.getX() + 0.5 + rx * d), (int) Math.floor(h.getZ() + 0.5 + rz * d));
            if (Math.abs(at.getX() - h.getX()) > 1 || Math.abs(at.getZ() - h.getZ()) > 1) return at;
        }
        return land;
    }

    private static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !inLattice(p.level())) return;
        tick(p);
    }

    /** One tick of a traveller in the Lattice: steer, move, and arrive (or go home if there is no trip). */
    public static void tick(ServerPlayer p) {
        if (!p.isAlive()) return;
        ServerLevel lattice = p.serverLevel();
        LatticeTrip trip = p.getData(ModLattice.TRIP);
        if (!trip.active()) { // no trip (lost, or brought here by command): back to their spawn
            home(p);
            return;
        }
        Vec3 park = parking(trip.slot());
        if (p.position().distanceToSqr(park) > 2.25) {
            buildCell(lattice, park);
            p.teleportTo(park.x, park.y, park.z);
        }
        p.resetFallDistance();
        // Holding crouch builds a rising chime, so a traveller learns that crouching is the way home.
        int crouched = p.isShiftKeyDown() ? CROUCHED.merge(p.getUUID(), 1, Integer::sum) : 0;
        if (!p.isShiftKeyDown()) CROUCHED.remove(p.getUUID());
        if (crouched > 0 && crouched % 10 == 1)
            p.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F,
                    0.5F + 1.5F * Math.min(1F, crouched / (float) EndOverhaulConfig.latticeLeaveTicks()));
        if (!trip.guided()) { // a free trip from a Lattice Gate, saved before the gates were cut: out where it began
            CROUCHED.remove(p.getUUID());
            arriveAt(p, trip.entryX(), trip.entryZ());
            return;
        }
        guidedTick(p, trip, crouched);
    }

    /** The last view each traveller was sent; a view goes out only when the sky changed. */
    private static final java.util.Map<ServerPlayer, LatticeView> SENT = new java.util.WeakHashMap<>();

    /** The traveller's sky for this tick, to a client that can draw it, if it differs from what they have. */
    private static void send(ServerPlayer p, LatticeNav.State s, List<LatticeStar> visible, LatticeStar aimed) {
        if (p.connection == null || !p.connection.hasChannel(LatticeView.TYPE)) return;
        int n = Math.min(visible.size(), LatticeView.MAX_GATES);
        int[] gates = new int[n * 2];
        for (int i = 0; i < n; i++) {
            gates[2 * i] = visible.get(i).x();
            gates[2 * i + 1] = visible.get(i).z();
        }
        LatticeView v = new LatticeView(s.x(), s.z(), s.entryX(), s.entryZ(), aimed != null, aimed == null ? 0 : aimed.x(), aimed == null ? 0 : aimed.z(),
                gates, EndOverhaulConfig.latticeSky());
        LatticeView last = SENT.get(p);
        // Resent now and then even when still, so a client that came back from a reconnect or a dimension hop gets its sky.
        if (v.same(last) && p.tickCount % 40 != 0) return;
        SENT.put(p, v);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, v);
    }

    /** Back to the player's spawn, without spending a respawn anchor's charge. */
    private static void home(ServerPlayer p) {
        p.setData(ModLattice.TRIP, LatticeTrip.NONE);
        p.changeDimension(p.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING));
    }

    private static void onDamage(LivingIncomingDamageEvent e) {
        // No survival in the Lattice; only what bypasses invulnerability (/kill) still lands.
        if (e.getEntity() instanceof ServerPlayer p && inLattice(p.level()) && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
            e.setCanceled(true);
    }

    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        CROUCHED.remove(e.getEntity().getUUID()); // a crouch never carries into the next trip
        if (e.getFrom() == ModLattice.LATTICE && e.getEntity() instanceof ServerPlayer p) p.setData(ModLattice.TRIP, LatticeTrip.NONE);
    }
}
