package io.github.rowena151.endoverhaul.travel;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.LatticeStar;
import io.github.rowena151.endoverhaul.lattice.LatticeNav;
import io.github.rowena151.endoverhaul.registry.ModLattice;
import io.github.rowena151.endoverhaul.registry.ModSounds;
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
        LatticeStill.register();
        NeoForge.EVENT_BUS.addListener(LatticeTravel::onTick);
        NeoForge.EVENT_BUS.addListener(LatticeTravel::onDamage);
        NeoForge.EVENT_BUS.addListener(LatticeTravel::onChangedDimension);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            CROUCHED.remove(e.getEntity().getUUID());
            RELEASED.remove(e.getEntity().getUUID());
            WAITED.remove(e.getEntity().getUUID());
            LatticeRoad.forget(e.getEntity().getUUID());
        });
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
    /** Ticks each traveller's trip has waited for their game to load the Lattice; at most {@link #MAX_LOAD_WAIT}. */
    private static final java.util.Map<java.util.UUID, Integer> WAITED = new java.util.concurrent.ConcurrentHashMap<>();
    private static final int MAX_LOAD_WAIT = 600;
    /** Travellers seen not crouching since they came into the Lattice: only their crouch counts toward leaving. */
    private static final java.util.Set<java.util.UUID> RELEASED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Air blocks over the parking spot's floor: room for a jump (w5 B: a jump turns a trip aside), which a 2-high cell capped at 0.2. */
    public static final int CELL_HEIGHT = 3;

    /** A 1×{@link #CELL_HEIGHT} cell of barrier around the parking spot, so the traveller cannot walk off. */
    public static void buildCell(ServerLevel lattice, Vec3 at) {
        BlockPos b = BlockPos.containing(at);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                for (int dy = -1; dy <= CELL_HEIGHT; dy++) {
                    boolean inside = dx == 0 && dz == 0 && dy >= 0 && dy < CELL_HEIGHT;
                    lattice.setBlock(b.offset(dx, dy, dz), inside ? Blocks.AIR.defaultBlockState() : Blocks.BARRIER.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
    }

    /**
     * Into the Lattice from where {@code p} stands in the End, on a guided trip to End (tx, tz) (a Sealed First Liquid
     * drunk): the Lattice carries them there whatever their gaze, and they arrive on the island surface nearest it.
     * Crouching a while lets them out where they drank. False if there is no Lattice.
     */
    public static boolean enterGuided(ServerPlayer p, int tx, int tz) {
        if (p.level().dimension() != Level.END) return false;
        return enterGuided(p, p.getBlockX(), p.getBlockZ(), tx, tz);
    }

    /**
     * As {@link #enterGuided(ServerPlayer, int, int)}, from any dimension (a First-sight trip from the Overworld), the trip
     * starting at End (ex, ez): where the traveller stands in End space.
     */
    public static boolean enterGuided(ServerPlayer p, int ex, int ez, int tx, int tz) {
        ServerLevel lattice = p.server.getLevel(ModLattice.LATTICE);
        if (lattice == null || p.level() == lattice) return false;
        int slot = freeSlot(lattice, p);
        Vec3 park = parking(slot);
        buildCell(lattice, park);
        LatticeNav.State start = new LatticeNav.State(ex + 0.5, ez + 0.5, 0, 0, 0, false, ex, ez);
        // They come in looking the way they are carried: the nearest well can lie behind a drinker, and the sky they would face is all but empty.
        float yaw = tx == ex && tz == ez ? p.getYRot() : (float) Math.toDegrees(Math.atan2(ex - tx, tz - ez));
        if (p.isPassenger()) p.stopRiding();
        p.changeDimension(new DimensionTransition(lattice, park, Vec3.ZERO, yaw, 0, entity -> {
            if (entity instanceof ServerPlayer sp) {
                sp.setData(ModLattice.TRIP, LatticeTrip.guided(start, slot, tx, tz));
                sp.setPortalCooldown();
            }
        }));
        return p.level() == lattice;
    }

    /**
     * One tick of a guided trip: a flight of set length toward its target whatever the gaze (latticeTravel.flight*),
     * after a moment held still (holdSeconds); crouch a while to get out where it began. The clock waits while the
     * traveller's game is still loading the Lattice, so no trip is flown behind the loading screen (2026-12-20: "even
     * the liquid instantly forces you to exit").
     */
    private static void guidedTick(ServerPlayer p, LatticeTrip trip, int crouched) {
        LatticeNav.State s = trip.nav();
        if (crouched >= EndOverhaulConfig.latticeLeaveTicks()) {
            CROUCHED.remove(p.getUUID());
            arriveAt(p, s.entryX(), s.entryZ());
            return;
        }
        LatticeStar target = new LatticeStar(trip.targetX(), trip.targetZ());
        // The leg being flown: from the entry after the hold, or (turned aside to a passing well) from where it turned, at once.
        boolean turned = trip.diverts() > 0;
        double ax = turned ? trip.leg().fromX() : s.entryX() + 0.5, az = turned ? trip.leg().fromZ() : s.entryZ() + 0.5;
        double way = Math.hypot(trip.targetX() + 0.5 - ax, trip.targetZ() + 0.5 - az);
        int total = trip.total() > 0 ? trip.total() : EndOverhaulConfig.latticeFlight().ticks(way);
        // Not here yet on their screen (a game that never says so, as a stand-in player's, is waited for only so long).
        if (p.isChangingDimension() && WAITED.merge(p.getUUID(), 1, Integer::sum) <= MAX_LOAD_WAIT) {
            p.setData(ModLattice.TRIP, trip.next(s, trip.flown(), total));
            send(p, trip, s, target);
            return;
        }
        int flown = trip.flown() + 1, t = flown - (turned ? trip.leg().at() : EndOverhaulConfig.latticeHoldTicks());
        if (t >= total) {
            arriveAt(p, trip.targetX(), trip.targetZ());
            return;
        }
        LatticeNav.State now = t <= 0 ? s : LatticeNav.flownFrom(s, ax, az, trip.targetX(), trip.targetZ(), t, total);
        if (t > 0 && p.tickCount % 30 == 0) {
            float f = (float) Math.max(0, Math.min(1, now.speed() / Math.max(1e-6, LatticeNav.topSpeed(way, total))));
            p.playNotifySound(ModSounds.LATTICE_RUSH.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.4F + 0.6F * f, 0.6F + 1.0F * f);
        }
        LatticeTrip next = trip.next(now, flown, total);
        if (t > 0) {
            // A passing well or a Fixed Star looked at, then a jump: the trip turns aside to it from here, its flight timed afresh (w5 B).
            LatticeRoad.Aside w = LatticeRoad.divert(p, next, now, LatticeRoad.passing(p, next, now.x(), now.z()), parking(trip.slot()).y);
            if (w != null) {
                int legTicks = EndOverhaulConfig.latticeFlight().ticks(Math.hypot(w.x() + 0.5 - now.x(), w.z() + 0.5 - now.z()));
                next = next.diverted(now, w.x(), w.z(), flown, legTicks);
                p.playNotifySound(ModSounds.LATTICE_TURN.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
                p.displayClientMessage(net.minecraft.network.chat.Component.translatable(w.star() ? "message.endoverhaul.lattice.diverted_star" : "message.endoverhaul.lattice.diverted")
                        .withStyle(net.minecraft.ChatFormatting.DARK_AQUA), true);
                EndOverhaul.LOGGER.debug("{} turned aside in the Lattice to the {} at {} {}", p.getGameProfile().getName(), w.star() ? "Fixed Star" : "well", w.x(), w.z());
            }
        }
        p.setData(ModLattice.TRIP, next);
        send(p, next, now, new LatticeStar(next.targetX(), next.targetZ()));
    }

    /** Out of the Lattice in the End at (x, z): the nearest island surface (endLandingSearchRadius), else a platform. */
    public static void arriveAt(ServerPlayer p, int x, int z) {
        ServerLevel end = p.server.getLevel(Level.END);
        if (end == null) return;
        LatticeTrip trip = p.getData(ModLattice.TRIP);
        boolean home = x == trip.entryX() && z == trip.entryZ();
        double fx = !home && trip.diverts() > 0 ? trip.leg().fromX() : trip.entryX() + 0.5, fz = !home && trip.diverts() > 0 ? trip.leg().fromZ() : trip.entryZ() + 0.5;
        BlockPos land = besideWell(end, PositionalTravel.endLanding(end, x, z), fx, fz);
        p.setData(ModLattice.TRIP, LatticeTrip.NONE);
        io.github.rowena151.endoverhaul.first.WellSink.rest(p); // not straight back into the well they came up beside
        // A First-sight trip crouched out of goes back where it began (the Overworld too); friends land in a ring.
        if (home && io.github.rowena151.endoverhaul.firstsight.FirstSightTrip.home(p)) return;
        // At a Fixed Star all come out on the one spot: a step off its narrow ring is the land far below.
        if (io.github.rowena151.endoverhaul.skylayer.KnownStars.landingOf(p.server, x, z) == null)
            land = io.github.rowena151.endoverhaul.firstsight.FirstSightTrip.landing(p, end, land);
        p.changeDimension(new DimensionTransition(end, Vec3.atBottomCenterOf(land), Vec3.ZERO, p.getYRot(), 0, entity -> entity.setPortalCooldown()));
        io.github.rowena151.endoverhaul.firstsight.FirstSightTrip.arrived(p);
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
        LatticeStill.letGo(p);
        // Holding crouch builds a rising chime, so a traveller learns that crouching is the way home. Only a crouch begun
        // in the Lattice counts: one held from before (sneaking at the well, a sneak key stuck through the loading
        // screen) must be let go first, or the trip would end the moment it began.
        boolean down = p.isShiftKeyDown();
        if (!down) RELEASED.add(p.getUUID());
        int crouched = down && RELEASED.contains(p.getUUID()) ? CROUCHED.merge(p.getUUID(), 1, Integer::sum) : 0;
        if (crouched == 0) CROUCHED.remove(p.getUUID());
        if (crouched > 0 && crouched % 10 == 1)
            p.playNotifySound(ModSounds.LATTICE_LET_GO.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0F,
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
    private static void send(ServerPlayer p, LatticeTrip trip, LatticeNav.State s, LatticeStar aimed) {
        if (p.connection == null || !p.connection.hasChannel(LatticeView.TYPE)) return;
        int[] gates = {aimed.x(), aimed.z()};
        int[] wells = LatticeRoad.passing(p, trip, s.x(), s.z());
        LatticeRoad.Glimpse g = LatticeRoad.glimpse(p, aimed.x(), aimed.z());
        LatticeView v = new LatticeView(s.x(), s.z(), s.entryX(), s.entryZ(), true, aimed.x(), aimed.z(), gates, EndOverhaulConfig.latticeSky(),
                wells, g.signs(), g.place(), g.toWell(), LatticeRoad.canDivert(trip), io.github.rowena151.endoverhaul.config.LatticeSkyConfig.wellLook(),
                // A gate's figure shows its true links (1 + links stars); a well or a bare place keeps its seeded figure.
                g.toWell() ? -1 : io.github.rowena151.endoverhaul.sky.SkySync.linksAt(aimed.x() + 0.5, aimed.z() + 0.5),
                LatticeRoad.stars(p, trip), io.github.rowena151.endoverhaul.config.LatticeSkyConfig.starLook());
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
        RELEASED.remove(e.getEntity().getUUID());
        WAITED.remove(e.getEntity().getUUID());
        LatticeRoad.forget(e.getEntity().getUUID());
        if (e.getFrom() == ModLattice.LATTICE && e.getEntity() instanceof ServerPlayer p) p.setData(ModLattice.TRIP, LatticeTrip.NONE);
    }
}
