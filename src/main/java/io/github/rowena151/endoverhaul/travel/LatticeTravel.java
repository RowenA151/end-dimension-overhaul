package io.github.rowena151.endoverhaul.travel;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeGates;
import io.github.rowena151.endoverhaul.lattice.LatticeNav;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
 * Travel through the Lattice (docs/07). The traveller is parked, alone, in a small barrier cell in the Lattice
 * dimension; their trip (a virtual End position) moves by gaze each tick, loading no chunks on the way. Passing a gate
 * arrives there, in the End, three blocks out from its portal.
 */
public final class LatticeTravel {
    private LatticeTravel() {}

    /** Parking cells, one per slot along X, far enough apart that travellers never see each other. */
    private static final int PARK_Y = 100, PARK_SPACING = 1024, PARK_SLOTS = 4096; // beyond player tracking range (512)

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LatticeTravel::onTick);
        NeoForge.EVENT_BUS.addListener(LatticeTravel::onDamage);
        NeoForge.EVENT_BUS.addListener(LatticeTravel::onChangedDimension);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> AIMED.remove(e.getEntity().getUUID()));
    }

    public static boolean inLattice(Level level) {
        return level.dimension() == ModLattice.LATTICE;
    }

    /** The gate whose portal is at or near {@code pos} in the End. */
    public static Optional<LatticeGates.Gate> gateAt(ServerLevel end, BlockPos pos) {
        if (end.dimension() != Level.END) return Optional.empty();
        return EndLattice.gates(end.getSeed()).near(pos.getX(), pos.getZ(), 16).stream().findFirst();
    }

    public static void sealAt(ServerLevel level, BlockPos pos) {
        gateAt(level, pos).ifPresent(g -> {
            LatticeSeals seals = LatticeSeals.get(level.getServer());
            if (!seals.sealed(g.x(), g.z())) EndOverhaul.LOGGER.info("Lattice Gate at {} {} sealed", g.x(), g.z());
            seals.seal(g.x(), g.z());
        });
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

    /** The gate each traveller's gaze is locked on. */
    private static final java.util.Map<java.util.UUID, LatticeGates.Gate> AIMED = new java.util.concurrent.ConcurrentHashMap<>();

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

    /** Stepping through a gate's portal: into the Lattice, the trip starting at that gate. Null if it cannot. */
    public static DimensionTransition enter(ServerLevel from, ServerPlayer p, BlockPos portal) {
        ServerLevel lattice = from.getServer().getLevel(ModLattice.LATTICE);
        Optional<LatticeGates.Gate> gate = gateAt(from, portal);
        if (lattice == null || gate.isEmpty()) return null;
        if (LatticeSeals.get(from.getServer()).sealed(gate.get().x(), gate.get().z())) return null;
        int slot = freeSlot(lattice, p);
        Vec3 park = parking(slot);
        buildCell(lattice, park);
        LatticeGates.Gate g = gate.get();
        return new DimensionTransition(lattice, park, Vec3.ZERO, p.getYRot(), 0, entity -> {
            if (entity instanceof ServerPlayer sp) {
                sp.setData(ModLattice.TRIP, LatticeTrip.of(LatticeNav.State.at(g), slot));
                LatticeSeals.get(sp.server).know(g.x(), g.z());
                sp.setPortalCooldown();
            }
        });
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
    private static void guidedTick(ServerPlayer p, LatticeTrip trip, List<LatticeGates.Gate> visible, int crouched) {
        LatticeNav.State s = trip.nav();
        if (crouched >= EndOverhaulConfig.latticeLeaveTicks()) {
            CROUCHED.remove(p.getUUID());
            arriveAt(p, s.entryX(), s.entryZ());
            return;
        }
        LatticeGates.Gate target = new LatticeGates.Gate(Integer.MIN_VALUE, Integer.MIN_VALUE, trip.targetX(), trip.targetZ());
        LatticeNav.Step step = LatticeNav.step(s, target, List.of(target), EndOverhaulConfig.latticeNav());
        // Nearly there already (a star overhead): no trip to speak of.
        if (step.arrived() != null || Math.hypot(trip.targetX() + 0.5 - s.x(), trip.targetZ() + 0.5 - s.z()) <= EndOverhaulConfig.latticeNav().arrive()) {
            arriveAt(p, trip.targetX(), trip.targetZ());
            return;
        }
        if (step.state().speed() > 0 && p.tickCount % 30 == 0) {
            float f = (float) Math.max(0, Math.min(1, Math.log1p(step.state().speed()) / Math.log1p(EndOverhaulConfig.latticeNav().maxSpeed() * 100)));
            p.playNotifySound(net.minecraft.sounds.SoundEvents.BEACON_AMBIENT, net.minecraft.sounds.SoundSource.PLAYERS, 0.4F + 0.6F * f, 0.6F + 1.0F * f);
        }
        p.setData(ModLattice.TRIP, trip.next(step.state()));
        List<LatticeGates.Gate> shown = new ArrayList<>(visible);
        shown.add(0, target);
        send(p, step.state(), shown, target);
    }

    /** Out of the Lattice in the End at (x, z): the nearest island surface (endLandingSearchRadius), else a platform. */
    public static void arriveAt(ServerPlayer p, int x, int z) {
        ServerLevel end = p.server.getLevel(Level.END);
        if (end == null) return;
        BlockPos land = PositionalTravel.endLanding(end, x, z);
        p.setData(ModLattice.TRIP, LatticeTrip.NONE);
        p.changeDimension(new DimensionTransition(end, Vec3.atBottomCenterOf(land), Vec3.ZERO, p.getYRot(), 0, entity -> entity.setPortalCooldown()));
    }

    /** Gates the traveller can see: all within sight, and at speed those ahead out to far sight. Sealed gates are dark. */
    public static List<LatticeGates.Gate> visible(ServerLevel any, LatticeNav.State s) {
        LatticeGates gates = EndLattice.gates(any.getServer().getWorldData().worldGenOptions().seed());
        LatticeSeals seals = LatticeSeals.get(any.getServer());
        int sight = EndOverhaulConfig.latticeSight(), far = Math.max(sight, EndOverhaulConfig.latticeFarSight());
        boolean fast = s.speed() >= EndOverhaulConfig.latticeNav().maxSpeed() / 2;
        List<LatticeGates.Gate> out = new ArrayList<>();
        for (LatticeGates.Gate g : gates.near(s.x(), s.z(), fast ? far : sight)) {
            if (seals.sealed(g.x(), g.z())) continue;
            double dx = g.x() - s.x(), dz = g.z() - s.z(), d = Math.sqrt(dx * dx + dz * dz);
            if (d > sight && (dx * s.dirX() + dz * s.dirZ()) / d < Math.cos(Math.toRadians(EndOverhaulConfig.latticeFarCone()))) continue;
            out.add(g);
        }
        return out;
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
        LatticeNav.State s = trip.nav();
        List<LatticeGates.Gate> visible = visible(lattice, s);
        // Crouch a while (or find every gate in sight sealed) and the Lattice lets you out the way you came.
        int crouched = p.isShiftKeyDown() ? CROUCHED.merge(p.getUUID(), 1, Integer::sum) : 0;
        if (!p.isShiftKeyDown()) CROUCHED.remove(p.getUUID());
        // Holding crouch builds a rising chime, so a traveller learns that crouching is the way home.
        if (crouched > 0 && crouched % 10 == 1)
            p.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F,
                    0.5F + 1.5F * Math.min(1F, crouched / (float) EndOverhaulConfig.latticeLeaveTicks()));
        if (trip.guided()) {
            guidedTick(p, trip, visible, crouched);
            return;
        }
        if (crouched >= EndOverhaulConfig.latticeLeaveTicks() || visible.isEmpty()) {
            CROUCHED.remove(p.getUUID());
            LatticeGates.Gate entry = new LatticeGates.Gate(0, 0, s.entryX(), s.entryZ());
            if (!LatticeSeals.get(p.server).sealed(entry.x(), entry.z())) arrive(p, entry);
            else home(p);
            return;
        }
        // Aimed by where the constellation is drawn, pitch and all (a constellation sits up to the sky band above or
        // below the horizon and spans many degrees), with a lock that holds while the gaze stays near it.
        LatticeNav.Params nav = EndOverhaulConfig.latticeNav();
        LatticeGates.Gate held = AIMED.get(p.getUUID());
        if (held != null && !visible.contains(held)) held = null;
        Vec3 look = Vec3.directionFromRotation(p.getXRot(), p.getYHeadRot());
        LatticeGates.Gate aimed = Math.abs(p.getXRot()) > nav.steerPitch() ? null
                : LatticeNav.aimSky(s, look.x, look.y, look.z, visible, EndOverhaulConfig.latticeSky(), nav.aimDegrees(), held);
        if (aimed == null) AIMED.remove(p.getUUID());
        else AIMED.put(p.getUUID(), aimed);
        LatticeNav.Step step = LatticeNav.step(s, aimed, visible, nav);
        if (step.arrived() != null) {
            arrive(p, step.arrived());
            return;
        }
        // Moving is heard: a hum that rises with speed (the sky alone shows little motion while a gate is far).
        if (step.state().speed() > 0 && p.tickCount % 30 == 0) {
            // log scale: from a crawl to a hundred times top speed (cruise)
            float f = (float) Math.max(0, Math.min(1, Math.log1p(step.state().speed()) / Math.log1p(EndOverhaulConfig.latticeNav().maxSpeed() * 100)));
            p.playNotifySound(net.minecraft.sounds.SoundEvents.BEACON_AMBIENT, net.minecraft.sounds.SoundSource.PLAYERS, 0.4F + 0.6F * f, 0.6F + 1.0F * f);
        }
        if (step.aimed() != null && !step.aimed().equals(held)) // a new lock: heard, as it is seen (the constellation flares)
            p.playNotifySound(net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.5F);
        p.setData(ModLattice.TRIP, LatticeTrip.of(step.state(), trip.slot()));
        send(p, step.state(), visible, step.aimed());
    }

    /** The last view each traveller was sent; a view goes out only when the sky changed. */
    private static final java.util.Map<ServerPlayer, LatticeView> SENT = new java.util.WeakHashMap<>();

    /** The traveller's sky for this tick, to a client that can draw it, if it differs from what they have. */
    private static void send(ServerPlayer p, LatticeNav.State s, List<LatticeGates.Gate> visible, LatticeGates.Gate aimed) {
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

    /** Out of the Lattice at {@code gate}: in the End, three blocks out from its portal, facing away from it. */
    public static void arrive(ServerPlayer p, LatticeGates.Gate gate) {
        ServerLevel end = p.server.getLevel(Level.END);
        if (end == null) return;
        double[] at = LatticeGates.exit(gate);
        int y = EndOverhaulConfig.latticeFloorY();
        end.getChunk(gate.x() >> 4, gate.z() >> 4); // the gate island exists before the traveller does
        end.getChunk((int) Math.floor(at[0]) >> 4, (int) Math.floor(at[1]) >> 4);
        // The court may be mined away, or the gate older than its island: never arrive over the void.
        BlockPos stand = BlockPos.containing(at[0], y, at[1]);
        if (!end.getBlockState(stand.below()).isSolid()) {
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) end.setBlockAndUpdate(stand.offset(dx, -1, dz), Blocks.END_STONE.defaultBlockState());
        }
        for (int dy = 0; dy <= 1; dy++)
            if (!end.getBlockState(stand.above(dy)).getCollisionShape(end, stand.above(dy)).isEmpty()) end.destroyBlock(stand.above(dy), true);
        p.setData(ModLattice.TRIP, LatticeTrip.NONE);
        LatticeSeals.get(p.server).know(gate.x(), gate.z());
        p.changeDimension(new DimensionTransition(end, new Vec3(at[0], y, at[1]), Vec3.ZERO, (float) at[2], 0, entity -> entity.setPortalCooldown()));
    }

    private static void onDamage(LivingIncomingDamageEvent e) {
        // No survival in the Lattice; only what bypasses invulnerability (/kill) still lands.
        if (e.getEntity() instanceof ServerPlayer p && inLattice(p.level()) && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
            e.setCanceled(true);
    }

    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        AIMED.remove(e.getEntity().getUUID()); // a lock never carries into the next trip
        if (e.getFrom() == ModLattice.LATTICE && e.getEntity() instanceof ServerPlayer p) p.setData(ModLattice.TRIP, LatticeTrip.NONE);
    }
}
