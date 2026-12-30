package io.github.rowena151.endoverhaul.firstsight;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.TripConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.first.Wells;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.scale.DimensionScale;
import io.github.rowena151.endoverhaul.sky.SkyGraph;
import io.github.rowena151.endoverhaul.sky.SkyLore;
import io.github.rowena151.endoverhaul.sky.SkyNames;
import io.github.rowena151.endoverhaul.sky.SkySync;
import io.github.rowena151.endoverhaul.sky.StarLock;
import io.github.rowena151.endoverhaul.travel.LatticeTravel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The First-sight trip (Rowen, 2026-12-21; change plan "Feature decisions: First-sight trip"). Through a First-sight
 * spyglass, in the End or the Overworld (never the Nether), a well, gate, Eyrie or star held for {@code firstSight.scanTicks}
 * is locked ({@link StarLock}); the action bar names it, its kind, its links, how far and the price. Holding on for
 * {@code tripChargeTicks} drains the price in levels, then the existing guided Lattice trip flies there
 * ({@link LatticeTravel#enterGuided(ServerPlayer, int, int, int, int)}) and lands (a well: on its rim; inside a living
 * domain: at its storm wall). Before launch, lowering the glass, moving, being hurt or losing the light cancels and
 * refunds; too little XP spends nothing. No charge within {@code tripCombatTicks} of being hurt; {@code tripCooldownTicks}
 * per player. A ridden mount and up to {@code tripLeashMax} leashed creatures come along (stashed on the player while the
 * trip lasts), and up to {@code tripCompanionMax} friends crouching close by join, each paying their share. The glass
 * names every light, but carries only to places the player has been ({@link #been}); friends need not have been there.
 */
public final class FirstSightTrip {
    private FirstSightTrip() {}

    /** What an End target is. */
    public enum Kind { WELL, GATE, EYRIE, WAYPOST }

    /** A light that can be locked and travelled to: its id, kind, End place and real links (-1: not a gate). */
    public record Target(long id, Kind kind, double x, double z, int links) {}

    /** A lock's working-out: the target, where it lands (End x, z), whether at a storm wall, and the km off a well there. */
    public record Lock(Target target, double landX, double landZ, boolean walled, double offWell) {}

    /** The price for {@code p} now: its base, the leader's whole price, length, and what comes along. */
    public record Quote(int base, int cost, double distance, boolean mount, int leashed) {}

    private record Friend(UUID id, int cost, int drained, Vec3 start, int joinedAt) {
        Friend drain(int d) {
            return new Friend(id, cost, d, start, joinedAt);
        }
    }

    private static final class Charge {
        final UUID leader;
        final Lock lock;
        final int cost, base;
        final boolean mount;
        final Vec3 start;
        final int startTick;
        final ResourceKey<Level> dim;
        int drained, lastPing;
        boolean hotkey;
        final List<Friend> friends = new ArrayList<>();
        final Set<UUID> hinted = new HashSet<>();

        Charge(UUID leader, Lock lock, Quote q, Vec3 start, int now, ResourceKey<Level> dim, boolean hotkey) {
            this.leader = leader;
            this.lock = lock;
            this.cost = q.cost();
            this.base = q.base();
            this.mount = q.mount();
            this.start = start;
            this.startTick = now;
            this.lastPing = now;
            this.dim = dim;
            this.hotkey = hotkey;
        }
    }

    private static final Map<UUID, Lock> LOCKS = new HashMap<>();
    private static final Map<UUID, Charge> CHARGES = new HashMap<>();
    private static final Map<UUID, Integer> HURT = new HashMap<>(), SAID = new HashMap<>();
    private static final Map<UUID, List<Target>> SENT = new HashMap<>();
    /** Players whose charge was cancelled: no new charge until their glass leaves the light (the pings pause), by tick of the last ping. */
    private static final Map<UUID, Integer> CANCELLED = new HashMap<>();

    /** Persistent tags: the game time of a player's last launch, and what a trip under way carries (mount, creatures, ring). */
    public static final String COOLDOWN = "endoverhaul_trip_launched", STASH = "endoverhaul_trip";

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").optional()
                .playToClient(Targets.TYPE, Targets.STREAM_CODEC, (payload, ctx) -> clientTargets = payload)
                .playToClient(State.TYPE, State.STREAM_CODEC, (payload, ctx) -> clientState = payload)
                .playToServer(Scan.TYPE, Scan.STREAM_CODEC, (payload, ctx) -> {
                    if (ctx.player() instanceof ServerPlayer p) scanEnd(p, payload.id(), payload.hotkey());
                })
                .playToServer(Hold.TYPE, Hold.STREAM_CODEC, (payload, ctx) -> {
                    if (ctx.player() instanceof ServerPlayer p) hold(p, payload.id(), payload.hotkey());
                }));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            tick(e.getServer());
            if (e.getServer().getTickCount() % EndOverhaulConfig.firstSightSyncTicks() == 0) sendTargets(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) hurt(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                cancelAll(p, "lost");
                LOCKS.remove(p.getUUID());
                CANCELLED.remove(p.getUUID());
                SENT.remove(p.getUUID());
                HURT.remove(p.getUUID());
                SAID.remove(p.getUUID());
            }
        });
        // Whatever way a traveller leaves the Lattice (a landing, a crouch home, no trip left, a command), what they carry
        // comes out with them, so a stash never lingers to hijack a later trip.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getFrom() == io.github.rowena151.endoverhaul.registry.ModLattice.LATTICE && e.getEntity() instanceof ServerPlayer p) arrived(p);
        });
        // A death (only what bypasses the Lattice's invulnerability) keeps the cooldown and the stash on the new player,
        // and the mount and creatures come back at the respawn point: never lost, never doubled.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone e) -> {
            var from = e.getOriginal().getPersistentData();
            var to = e.getEntity().getPersistentData();
            if (from.contains(COOLDOWN)) to.putLong(COOLDOWN, from.getLong(COOLDOWN));
            if (from.contains(STASH, Tag.TAG_COMPOUND)) to.put(STASH, from.getCompound(STASH).copy());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) arrived(p);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            LOCKS.clear();
            CANCELLED.clear();
            CHARGES.clear();
            HURT.clear();
            SAID.clear();
            SENT.clear();
        });
    }

    // ---- targets ----

    /** The id of the well at End (x, z): its own id space, beside the sky's. */
    public static long wellId(int x, int z) {
        return SkyNames.mix(((long) x * 0x9E3779B97F4A7C15L ^ z) + 0x57E11_7A1BL);
    }

    private static boolean travelDimension(ServerPlayer p) {
        return p.level().dimension() == Level.END || p.level().dimension() == Level.OVERWORLD;
    }

    /** Where {@code p} stands in End space. */
    public static double[] endPos(ServerPlayer p) {
        return EndOverhaulConfig.scale().scale(p.level().dimension().location().toString(), DimensionScale.END, p.getX(), p.getZ())
                .orElse(new double[] {p.getX(), p.getZ()});
    }

    private static double range(ServerPlayer p) {
        boolean amethyst = false;
        for (var hand : net.minecraft.world.InteractionHand.values())
            amethyst |= p.getItemInHand(hand).getItem() instanceof io.github.rowena151.endoverhaul.item.AmethystSpyglassItem;
        return amethyst ? EndOverhaulConfig.skyAmethystRange() : EndOverhaulConfig.skySpyglassRange();
    }

    /**
     * The End targets {@code p} can see from where they stand: standing First wells, Wayposts and the sky's gate lights within the
     * glass's sky range, nearest first, at most {@code firstSight.maxTargets}. Seeded sites and the sky graph only.
     */
    public static List<Target> targets(ServerPlayer p) {
        ServerLevel end = p.server.getLevel(Level.END);
        if (end == null) return List.of();
        double[] at = endPos(p);
        double range = range(p);
        List<Target> out = new ArrayList<>();
        int max = TripConfig.maxTargets();
        for (FirstWellSites.Site s : EndLattice.wells(end.getSeed()).near(at[0], at[1], range)) {
            if (out.size() >= max * 2) break;
            if (Wells.stands(end, s)) out.add(new Target(wellId(s.x(), s.z()), Kind.WELL, s.x() + 0.5, s.z() + 0.5, -1));
        }
        // Wayposts on the Ribbons (Dec 21): seeded sites within waypost.starRange; the trip lands on the upper strip by the door.
        for (io.github.rowena151.endoverhaul.worldgen.WaypostSites.Site w : io.github.rowena151.endoverhaul.worldgen.WaypostSites.near(EndLattice.get(p.server), at[0], at[1],
                Math.min(range, io.github.rowena151.endoverhaul.config.WaypostConfig.starRange()))) {
            if (out.size() >= max * 3) break;
            out.add(new Target(w.id(), Kind.WAYPOST, w.landX() + 0.5, w.landZ() + 0.5, -1));
        }
        for (SkyGraph.Node n : SkySync.shown()) {
            if (Math.hypot(n.x() - at[0], n.z() - at[1]) > range) continue;
            out.add(new Target(n.id(), n.kind() == SkyGraph.Kind.EYRIE ? Kind.EYRIE : Kind.GATE, n.x(), n.z(), -1));
        }
        out.sort(java.util.Comparator.comparingDouble(t -> Math.hypot(t.x() - at[0], t.z() - at[1])));
        // Link counts only for the targets sent (each is a scan of the sky's stars).
        List<Target> kept = new ArrayList<>(Math.min(max, out.size()));
        for (Target t : out.size() > max ? out.subList(0, max) : out)
            kept.add(t.kind() == Kind.WELL || t.kind() == Kind.WAYPOST ? t : new Target(t.id(), t.kind(), t.x(), t.z(), SkySync.linksAt(t.x(), t.z())));
        return List.copyOf(kept);
    }

    private static void sendTargets(MinecraftServer server) {
        if (!TripConfig.enabled()) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level().dimension() != Level.END || !FirstSight.carries(p)) {
                if (SENT.remove(p.getUUID()) != null && canReceive(p)) PacketDistributor.sendToPlayer(p, new Targets(List.of()));
                continue;
            }
            List<Target> t = targets(p);
            SENT.put(p.getUUID(), t);
            if (canReceive(p)) PacketDistributor.sendToPlayer(p, new Targets(t));
        }
    }

    private static boolean canReceive(ServerPlayer p) {
        return p.connection != null && p.connection.hasChannel(Targets.TYPE);
    }

    // ---- locking ----

    /** A client held a First-sight glass on End target {@code id} long enough: locked, if the server sent it that target. */
    public static void scanEnd(ServerPlayer p, long id, boolean hotkey) {
        if (p.level().dimension() != Level.END || !SkyLore.canScan(p, hotkey)) return;
        List<Target> sent = SENT.get(p.getUUID());
        if (sent == null) return;
        for (Target t : sent)
            if (t.id() == id) {
                lockEnd(p, t);
                return;
            }
    }

    /** Locks End target {@code t} for {@code p} (tests call this directly): the lock, the scan, and the line. */
    public static Lock lockEnd(ServerPlayer p, Target t) {
        StarLock was = p.getData(io.github.rowena151.endoverhaul.registry.ModLattice.STAR_LOCK);
        boolean fresh = !StarLock.of(p).isPresent() || was.id() != t.id();
        StarLock.set(p, t.id(), t.x(), t.z());
        Lock l = lock(p, t);
        SkyLore.read(p, t.id());
        announce(p, l);
        if (fresh) p.playNotifySound(ModSounds.SKY_STAR.get(), SoundSource.PLAYERS, 0.8F, 1.6F);
        return l;
    }

    /**
     * A sky light locked through the Overworld's sky ({@link StarLock#aim}): recorded as a trip target and announced.
     * False if the trip is off (the plain "Aimed at" line then shows).
     */
    public static boolean lockSky(ServerPlayer p, SkyGraph.Node node) {
        if (!TripConfig.enabled() || !travelDimension(p)) return false;
        Target t = new Target(node.id(), node.kind() == SkyGraph.Kind.EYRIE ? Kind.EYRIE : Kind.GATE, node.x(), node.z(), SkySync.linksAt(node.x(), node.z()));
        announce(p, lock(p, t));
        return true;
    }

    /** Whether {@code p} has been to {@code t}, so the glass will carry them there (docs/06). With visits off nobody could have been: all count then. */
    public static boolean been(ServerPlayer p, Target t) {
        if (!io.github.rowena151.endoverhaul.config.TravelConfig.onlyKnown() || t.kind() != Kind.WELL && EndOverhaulConfig.skyVisitRadius() <= 0) return true;
        SkyLore lore = SkyLore.get(p.server);
        if (lore.hasVisited(p.getUUID(), t.id())) return true;
        if (t.kind() != Kind.GATE && t.kind() != Kind.EYRIE) return false;
        // A star of the Overworld's sky holds every gate this near and goes by the name of one of them: having been to any of them will do.
        double r = Math.max(0, EndOverhaulConfig.skyStarMergeBlocks());
        for (SkyGraph.Node n : SkySync.shown())
            if (Math.hypot(n.x() - t.x(), n.z() - t.z()) <= r && lore.hasVisited(p.getUUID(), n.id())) return true;
        return false;
    }

    /** Works out where a lock on {@code t} lands and how far off a well that is; remembered for {@code p}. */
    public static Lock lock(ServerPlayer p, Target t) {
        double[] from = endPos(p);
        double lx = t.x(), lz = t.z();
        boolean walled = false;
        MinecraftServer server = p.server;
        ClusterLattice l = EndLattice.get(server);
        int e = l.settings().endScale();
        var d = l.domainAt(t.x() / e, t.z() / e);
        if (d.isPresent()) {
            DomainRegistry.Entry entry = DomainRegistry.get(server).peek(d.get());
            if (entry == null || entry.state() == DomainState.ACTIVE) {
                double[] w = TripCost.stormWall(t.x(), t.z(), d.get().centerX() * (double) e, d.get().centerZ() * (double) e, d.get().radius() * (double) e,
                        from[0], from[1], TripConfig.stormWallMargin());
                lx = w[0];
                lz = w[1];
                walled = true;
            }
        }
        ServerLevel end = server.getLevel(Level.END);
        if (end != null) {
            int[] c = StarLock.clamp(lx, lz, end.getWorldBorder().getCenterX(), end.getWorldBorder().getCenterZ(), end.getWorldBorder().getSize(), StarLock.BORDER_MARGIN);
            lx = c[0] + 0.5;
            lz = c[1] + 0.5;
        }
        double offWell = 0;
        if (t.kind() != Kind.WELL || walled) {
            double fx = lx, fz = lz;
            offWell = end == null ? 0 : Wells.locateFar(end, fx, fz, 0).map(s -> s.distance(fx, fz)).orElse((double) EndOverhaulConfig.wellLocateFar());
        }
        Lock lock = new Lock(t, lx, lz, walled, offWell);
        LOCKS.put(p.getUUID(), lock);
        return lock;
    }

    /** {@code p}'s lock as the trip knows it, if the {@link StarLock} still holds it. */
    public static Optional<Lock> locked(ServerPlayer p) {
        Lock l = LOCKS.get(p.getUUID());
        Optional<StarLock> s = StarLock.of(p);
        return l != null && s.isPresent() && s.get().id() == l.target().id() ? Optional.of(l) : Optional.empty();
    }

    /** The price of {@code lock} for {@code p} from where they stand now (creative: free). */
    public static Quote quote(ServerPlayer p, Lock lock) {
        double[] from = endPos(p);
        double dist = Math.hypot(lock.landX() - from[0], lock.landZ() - from[1]);
        TripCost.Params c = TripConfig.cost();
        int base = TripCost.base(c, dist, lock.offWell(), p.level().dimension() == Level.OVERWORLD);
        boolean mount = mount(p) != null;
        int leashed = leashed(p).size();
        int cost = TripCost.leader(c, base, mount, leashed);
        if (p.getAbilities().instabuild) return new Quote(0, 0, dist, mount, leashed);
        return new Quote(base, cost, dist, mount, leashed);
    }

    @Nullable
    private static Entity mount(ServerPlayer p) {
        Entity v = p.getVehicle();
        // Never another player's ride: a vehicle carrying anyone else stays (and so do they).
        return v == null || v instanceof Player || !v.isAlive() || v.countPlayerPassengers() > 1 ? null : v;
    }

    private static List<Entity> leashed(ServerPlayer p) {
        int max = TripConfig.leashMax();
        if (max <= 0) return List.of();
        double r = TripConfig.leashRadius();
        List<Entity> out = new ArrayList<>(p.serverLevel().getEntities((Entity) null, p.getBoundingBox().inflate(r),
                e -> e instanceof Leashable l && l.getLeashHolder() == p && e.isAlive() && e != p.getVehicle()
                        // A creature riding something (the mount it would come with anyway) or carrying a player stays: no double stash.
                        && !e.isPassenger() && e.countPlayerPassengers() == 0));
        out.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        return out.size() > max ? out.subList(0, max) : out;
    }

    private static Component kindName(Lock l) {
        Target t = l.target();
        MutableComponent kind = Component.translatable("trip.endoverhaul.kind." + t.kind().name().toLowerCase(java.util.Locale.ROOT));
        if (t.links() >= 0) kind = Component.translatable(t.links() == 1 ? "trip.endoverhaul.link" : "trip.endoverhaul.links", kind, t.links());
        if (l.walled()) kind = Component.translatable("trip.endoverhaul.walled", kind);
        return kind;
    }

    /** The lock line: "Velith: Eyrie, 4 links · 3,240 blocks · 8 levels", or why it cannot be paid. */
    private static void announce(ServerPlayer p, Lock l) {
        Quote q = quote(p, l);
        String dist = String.format(java.util.Locale.ROOT, "%,d", Math.round(q.distance()));
        Component price = !been(p, l.target()) ? Component.translatable("trip.endoverhaul.not_been").withStyle(ChatFormatting.GRAY) : q.cost() <= 0 ? Component.translatable("trip.endoverhaul.free")
                : p.experienceLevel < q.cost() ? Component.translatable("trip.endoverhaul.poor", q.cost(), p.experienceLevel).withStyle(ChatFormatting.GRAY)
                : Component.translatable("trip.endoverhaul.levels", q.cost());
        p.displayClientMessage(Component.translatable("trip.endoverhaul.lock", StarLock.name(p, l.target().id()), kindName(l), dist, price)
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        state(p, l, q, null);
    }

    // ---- charging ----

    /** Game time of {@code p}'s last launch + the cooldown, less now: ticks still to wait (0: ready). */
    public static int cooling(ServerPlayer p) {
        var d = p.getPersistentData();
        if (!d.contains(COOLDOWN)) return 0;
        long since = p.server.overworld().getGameTime() - d.getLong(COOLDOWN);
        return since < 0 ? 0 : (int) Math.max(0, TripConfig.cooldownTicks() - since);
    }

    private static int shaken(ServerPlayer p) {
        Integer at = HURT.get(p.getUUID());
        if (at == null) return 0;
        return Math.max(0, TripConfig.combatTicks() - (p.server.getTickCount() - at));
    }

    /** Says {@code msg} on the action bar at most once a second (a held glass pings often). */
    private static void say(ServerPlayer p, Component msg, boolean clink) {
        int now = p.server.getTickCount();
        Integer last = SAID.get(p.getUUID());
        if (last != null && now - last < 20 && now >= last) return;
        SAID.put(p.getUUID(), now);
        p.displayClientMessage(msg, true);
        if (clink) p.playNotifySound(ModSounds.CRYSTAL_RING.get(), SoundSource.PLAYERS, 0.8F, 0.5F);
    }

    /** Why a charge did not start, or STARTED. */
    public enum Start { STARTED, CHARGING, CANCELLED, OFF, NO_LOCK, NO_GLASS, UNKNOWN, COOLING, SHAKEN, POOR }

    /**
     * The client says {@code p} still holds the glass on locked light {@code id}: starts the charge (if it may) or keeps
     * it alive ({@code tripLoseTicks}).
     */
    public static Start hold(ServerPlayer p, long id, boolean hotkey) {
        if (!TripConfig.enabled() || !travelDimension(p)) return Start.OFF;
        Charge c = CHARGES.get(p.getUUID());
        if (c != null) {
            if (c.lock.target().id() == id) {
                c.lastPing = p.server.getTickCount();
                c.hotkey = hotkey;
            }
            return Start.CHARGING;
        }
        if (friendOf(p) != null) return Start.CHARGING;
        // Just cancelled: the glass must leave the light (lowered, or looked away a moment) before it charges again.
        Integer cut = CANCELLED.get(p.getUUID());
        int nowTick = p.server.getTickCount();
        if (cut != null) {
            if (nowTick - cut <= PAUSE) {
                CANCELLED.put(p.getUUID(), nowTick);
                return Start.CANCELLED;
            }
            CANCELLED.remove(p.getUUID());
        }
        Optional<Lock> lock = locked(p);
        if (lock.isEmpty() || lock.get().target().id() != id) return Start.NO_LOCK;
        if (!SkyLore.canScan(p, hotkey)) return Start.NO_GLASS;
        Lock l = lock.get();
        if (!been(p, l.target())) {
            say(p, Component.translatable("trip.endoverhaul.unknown", StarLock.name(p, id)).withStyle(ChatFormatting.GRAY), true);
            return Start.UNKNOWN;
        }
        int cool = cooling(p);
        if (cool > 0) {
            say(p, Component.translatable("trip.endoverhaul.cooling", (cool + 19) / 20).withStyle(ChatFormatting.GRAY), false);
            state(p, l, quote(p, l), null);
            return Start.COOLING;
        }
        int shaken = shaken(p);
        if (shaken > 0) {
            say(p, Component.translatable("trip.endoverhaul.shaken", (shaken + 19) / 20).withStyle(ChatFormatting.GRAY), true);
            return Start.SHAKEN;
        }
        Quote q = quote(p, l);
        if (p.experienceLevel < q.cost()) {
            say(p, Component.translatable("trip.endoverhaul.poor", q.cost(), p.experienceLevel).withStyle(ChatFormatting.GRAY), true);
            return Start.POOR;
        }
        c = new Charge(p.getUUID(), l, q, p.position(), p.server.getTickCount(), p.level().dimension(), hotkey);
        CHARGES.put(p.getUUID(), c);
        p.displayClientMessage(Component.translatable("trip.endoverhaul.charging", StarLock.name(p, l.target().id()), q.cost())
                .withStyle(ChatFormatting.AQUA), true);
        state(p, l, q, c);
        return Start.STARTED;
    }

    /** Whether {@code p} is charging a trip (as its leader). */
    public static boolean charging(ServerPlayer p) {
        return CHARGES.containsKey(p.getUUID());
    }

    /** The friends who have joined {@code leader}'s charge. */
    public static List<UUID> friends(ServerPlayer leader) {
        Charge c = CHARGES.get(leader.getUUID());
        return c == null ? List.of() : c.friends.stream().map(Friend::id).toList();
    }

    @Nullable
    private static Charge friendOf(ServerPlayer p) {
        for (Charge c : CHARGES.values()) for (Friend f : c.friends) if (f.id().equals(p.getUUID())) return c;
        return null;
    }

    private static void hurt(ServerPlayer p) {
        HURT.put(p.getUUID(), p.server.getTickCount());
        if (CHARGES.containsKey(p.getUUID())) cancel(p.server, CHARGES.get(p.getUUID()), "hurt");
        Charge f = friendOf(p);
        if (f != null) dropFriend(p, f, "hurt");
    }

    /** Cancels any charge {@code p} leads or has joined, refunding (game tests; logging out). */
    public static void cancelAll(ServerPlayer p, String why) {
        Charge c = CHARGES.get(p.getUUID());
        if (c != null) cancel(p.server, c, why);
        Charge f = friendOf(p);
        if (f != null) dropFriend(p, f, why);
    }

    /** Takes up to {@code levels} levels from {@code p}; returns how many it really took (a bar spent mid-charge pays less). */
    private static int take(ServerPlayer p, int levels) {
        int before = p.experienceLevel;
        p.giveExperienceLevels(-levels);
        return Math.max(0, before - p.experienceLevel);
    }

    private static void refund(ServerPlayer p, int levels) {
        if (levels > 0 && TripConfig.refundOnCancel()) p.giveExperienceLevels(levels);
    }

    /** Ticks without a ping (the glass off the light) that let a cancelled player charge again. */
    private static final int PAUSE = 10;

    private static void cancel(MinecraftServer server, Charge c, String why) {
        CHARGES.remove(c.leader);
        CANCELLED.put(c.leader, server.getTickCount());
        EndOverhaul.LOGGER.debug("A First-sight trip's charge was cancelled ({})", why);
        ServerPlayer p = server.getPlayerList().getPlayer(c.leader);
        for (Friend f : List.copyOf(c.friends)) {
            ServerPlayer fp = server.getPlayerList().getPlayer(f.id());
            if (fp != null) {
                refund(fp, f.drained());
                fp.displayClientMessage(Component.translatable("trip.endoverhaul.friend.dropped").withStyle(ChatFormatting.GRAY), true);
            }
        }
        c.friends.clear();
        if (p == null) return;
        refund(p, c.drained);
        p.displayClientMessage(Component.translatable("trip.endoverhaul.cancelled." + why).withStyle(ChatFormatting.GRAY), true);
        p.playNotifySound(ModSounds.SKY_STAR.get(), SoundSource.PLAYERS, 0.8F, 0.6F);
        locked(p).ifPresentOrElse(l -> state(p, l, quote(p, l), null), () -> clearState(p));
    }

    private static void dropFriend(ServerPlayer fp, Charge c, String why) {
        for (Friend f : List.copyOf(c.friends))
            if (f.id().equals(fp.getUUID())) {
                c.friends.remove(f);
                refund(fp, f.drained());
                fp.displayClientMessage(Component.translatable("trip.endoverhaul.friend.dropped").withStyle(ChatFormatting.GRAY), true);
                fp.playNotifySound(ModSounds.SKY_STAR.get(), SoundSource.PLAYERS, 0.6F, 0.6F);
            }
    }

    /** One server tick of every charge under way (the tick event calls it; game tests may too). */
    public static void tick(MinecraftServer server) {
        if (CHARGES.isEmpty()) return;
        int now = server.getTickCount();
        for (Charge c : List.copyOf(CHARGES.values())) {
            if (CHARGES.get(c.leader) != c) continue;
            ServerPlayer p = server.getPlayerList().getPlayer(c.leader);
            if (p == null || !p.isAlive() || p.level().dimension() != c.dim) {
                if (p != null) cancel(server, c, "lost");
                else CHARGES.remove(c.leader);
                continue;
            }
            if (!SkyLore.canScan(p, c.hotkey)) {
                cancel(server, c, "lowered");
                continue;
            }
            if (p.position().distanceTo(c.start) > TripConfig.moveTolerance() && p.getVehicle() == null
                    || p.getVehicle() != null && p.getVehicle().position().distanceTo(c.start) > TripConfig.moveTolerance() + 2) {
                cancel(server, c, "moved");
                continue;
            }
            if (now - c.lastPing > TripConfig.loseTicks() || locked(p).map(l -> l.target().id() != c.lock.target().id()).orElse(true)) {
                cancel(server, c, "lost");
                continue;
            }
            int t = now - c.startTick, total = TripConfig.chargeTicks();
            friends(server, p, c, t);
            int want = TripCost.drainedBy(c.cost, t, total);
            if (want > c.drained) {
                // Only what was really taken is ever given back: levels spent elsewhere mid-charge cancel it.
                int need = want - c.drained, took = take(p, need);
                c.drained += took;
                if (took < need) {
                    cancel(server, c, "poor");
                    continue;
                }
                p.playNotifySound(ModSounds.SKY_STAR.get(), SoundSource.PLAYERS, 0.7F, 0.8F + 1.0F * want / Math.max(1, c.cost));
            }
            for (Friend f : List.copyOf(c.friends)) {
                ServerPlayer fp = server.getPlayerList().getPlayer(f.id());
                if (fp == null) continue;
                drainFriend(c, f, fp, TripCost.drainedBy(f.cost(), t - f.joinedAt(), Math.max(1, total - f.joinedAt())));
            }
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 2, false, false, false));
            if (t % 3 == 0) {
                Vec3 eye = p.getEyePosition().add(p.getViewVector(1.0F).scale(0.6));
                p.serverLevel().sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1.0, p.getZ(), 2, 0.3, 0.4, 0.3, 0.02);
                p.serverLevel().sendParticles(ParticleTypes.END_ROD, eye.x, eye.y, eye.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
            state(p, c.lock, null, c);
            if (t >= total) launch(server, p, c);
        }
    }

    /** Drains friend {@code f} up to {@code want} levels; one who cannot pay it is dropped (refunded what they paid). False if dropped. */
    private static boolean drainFriend(Charge c, Friend f, ServerPlayer fp, int want) {
        if (want <= f.drained()) return true;
        int need = want - f.drained(), took = take(fp, need);
        c.friends.set(c.friends.indexOf(f), f.drain(f.drained() + took));
        if (took < need) {
            dropFriend(fp, c, "poor");
            return false;
        }
        return true;
    }

    /** Friends crouching near the leader join (if they can pay); those who stop crouching, wander or leave drop out. */
    private static void friends(MinecraftServer server, ServerPlayer p, Charge c, int t) {
        double r = TripConfig.companionRadius(), tol = TripConfig.moveTolerance();
        for (Friend f : List.copyOf(c.friends)) {
            ServerPlayer fp = server.getPlayerList().getPlayer(f.id());
            if (fp == null) {
                c.friends.remove(f);
                continue;
            }
            if (!fp.isAlive() || fp.level() != p.level() || !fp.isShiftKeyDown() || fp.position().distanceTo(f.start()) > tol || fp.distanceTo(p) > r + tol)
                dropFriend(fp, c, "moved");
        }
        int baseShare = TripCost.companion(TripConfig.cost(), c.base == 0 && c.cost == 0 ? quoteBase(p, c) : c.base);
        for (ServerPlayer fp : p.serverLevel().players()) {
            if (fp == p || !fp.isShiftKeyDown() || fp.isSpectator() || !fp.isAlive() || fp.isPassenger() || fp.distanceTo(p) > r) continue;
            if (CHARGES.containsKey(fp.getUUID()) || friendOf(fp) != null) continue;
            if (c.friends.size() >= TripConfig.companionMax()) {
                if (c.hinted.add(fp.getUUID())) fp.displayClientMessage(Component.translatable("trip.endoverhaul.friend.full").withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            int cost = fp.getAbilities().instabuild ? 0 : baseShare;
            if (fp.experienceLevel < cost || shaken(fp) > 0 || cooling(fp) > 0) {
                if (c.hinted.add(fp.getUUID()))
                    fp.displayClientMessage(Component.translatable("trip.endoverhaul.friend.poor", cost, fp.experienceLevel).withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            c.friends.add(new Friend(fp.getUUID(), cost, 0, fp.position(), t));
            fp.displayClientMessage(Component.translatable("trip.endoverhaul.friend.joined", p.getDisplayName(), cost).withStyle(ChatFormatting.AQUA), true);
            p.displayClientMessage(Component.translatable("trip.endoverhaul.friend.with", fp.getDisplayName()).withStyle(ChatFormatting.AQUA), true);
            fp.playNotifySound(ModSounds.SKY_STAR.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
        }
    }

    /** A creative leader's trip is free; their friends still pay their share of what it would cost. */
    private static int quoteBase(ServerPlayer p, Charge c) {
        double[] from = endPos(p);
        return TripCost.base(TripConfig.cost(), Math.hypot(c.lock.landX() - from[0], c.lock.landZ() - from[1]), c.lock.offWell(),
                p.level().dimension() == Level.OVERWORLD);
    }

    // ---- launch, flight and landing ----

    private static void launch(MinecraftServer server, ServerPlayer p, Charge c) {
        CHARGES.remove(c.leader);
        List<ServerPlayer> travellers = new ArrayList<>();
        List<Integer> paid = new ArrayList<>();
        travellers.add(p);
        paid.add(c.drained);
        // A friend who joined late (even on the last tick) pays their whole share before they go, or stays.
        for (Friend f : List.copyOf(c.friends)) {
            ServerPlayer fp = server.getPlayerList().getPlayer(f.id());
            if (fp != null && drainFriend(c, f, fp, f.cost())) {
                travellers.add(fp);
                paid.add(f.cost());
            }
        }
        int tx = (int) Math.floor(c.lock.landX()), tz = (int) Math.floor(c.lock.landZ());
        long time = server.overworld().getGameTime();
        boolean leaderGone = false;
        for (int i = 0; i < travellers.size(); i++) {
            ServerPlayer tp = travellers.get(i);
            double[] at = endPos(tp);
            Vec3 pos = tp.position();
            ServerLevel from = tp.serverLevel();
            stash(tp, i, travellers.size(), paid.get(i), i == 0);
            if (!LatticeTravel.enterGuided(tp, (int) Math.floor(at[0]), (int) Math.floor(at[1]), tx, tz)) {
                EndOverhaul.LOGGER.debug("The Lattice did not take {} on a First-sight trip", tp.getGameProfile().getName());
                unstash(tp, from, pos);
                refund(tp, paid.get(i));
                tp.displayClientMessage(Component.translatable("trip.endoverhaul.no_lattice").withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            tp.getPersistentData().putLong(COOLDOWN, time);
            if (i == 0) leaderGone = true;
            from.playSound(null, pos.x, pos.y, pos.z, ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 0.7F);
            from.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), pos.x, pos.y + 1, pos.z, 30, 0.4, 0.8, 0.4, 0.05);
            clearState(tp);
        }
        if (!leaderGone) return; // the lock stays for another way there
        StarLock.clear(p);
        LOCKS.remove(p.getUUID());
        EndOverhaul.LOGGER.debug("{} took a First-sight trip to {} {} with {} friend(s)", p.getGameProfile().getName(), tx, tz, travellers.size() - 1);
    }

    /**
     * Writes what {@code p} brings (their ridden mount and leashed creatures, if {@code leader}), where they started and
     * their place in the landing ring onto the player before the creatures are taken from the world: a crash mid-flight
     * loses nothing, and the trip resumes with it after a logout.
     */
    private static void stash(ServerPlayer p, int ring, int count, int paid, boolean leader) {
        CompoundTag s = new CompoundTag();
        s.putInt("ring", ring);
        s.putInt("count", count);
        s.putInt("paid", paid);
        CompoundTag origin = new CompoundTag();
        origin.putString("dim", p.level().dimension().location().toString());
        origin.putDouble("x", p.getX());
        origin.putDouble("y", p.getY());
        origin.putDouble("z", p.getZ());
        s.put("origin", origin);
        List<Entity> take = new ArrayList<>();
        if (leader) {
            Entity m = mount(p);
            if (m != null) {
                CompoundTag mt = new CompoundTag();
                p.stopRiding();
                if (m.saveAsPassenger(mt)) {
                    s.put("mount", mt);
                    take.add(m);
                    for (Entity e : m.getIndirectPassengers()) if (!(e instanceof Player)) take.add(e);
                }
            }
            ListTag leashes = new ListTag();
            for (Entity e : leashed(p)) {
                ((Leashable) e).dropLeash(true, false);
                CompoundTag lt = new CompoundTag();
                if (e.saveAsPassenger(lt)) {
                    leashes.add(lt);
                    take.add(e);
                }
            }
            if (!leashes.isEmpty()) s.put("leashed", leashes);
        }
        p.getPersistentData().put(STASH, s);
        for (Entity e : take) e.discard();
    }

    /** Puts back what {@code p} carries at their feet in {@code level}, and forgets it. */
    private static void unstash(ServerPlayer p, ServerLevel level, Vec3 at) {
        CompoundTag s = p.getPersistentData().getCompound(STASH);
        p.getPersistentData().remove(STASH);
        if (s.isEmpty()) return;
        if (s.contains("mount", Tag.TAG_COMPOUND)) {
            Entity m = EntityType.loadEntityRecursive(s.getCompound("mount"), level, e -> {
                e.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
                return e;
            });
            if (m != null && level.tryAddFreshEntityWithPassengers(m)) p.startRiding(m, true);
        }
        for (Tag t : s.getList("leashed", Tag.TAG_COMPOUND)) {
            Entity e = EntityType.loadEntityRecursive((CompoundTag) t, level, x -> {
                x.moveTo(at.x + (level.random.nextDouble() - 0.5) * 2, at.y, at.z + (level.random.nextDouble() - 0.5) * 2, x.getYRot(), 0);
                return x;
            });
            if (e != null && level.tryAddFreshEntityWithPassengers(e) && e instanceof Leashable l) l.setLeashedTo(p, true);
        }
    }

    /**
     * Where traveller {@code p} of a First-sight trip sets down near the trip's landing {@code land} in the End: the
     * leader on it, each friend in a ring round it, {@code tripCompanionSpacing} apart. Any other trip: {@code land}.
     */
    public static BlockPos landing(ServerPlayer p, ServerLevel end, BlockPos land) {
        CompoundTag s = p.getPersistentData().getCompound(STASH);
        int ring = s.getInt("ring"), count = s.getInt("count");
        if (ring <= 0 || count <= 1) return land;
        double[] o = TripCost.ring(ring, count, TripConfig.spacing());
        return io.github.rowena151.endoverhaul.travel.PositionalTravel.endLanding(end, (int) Math.floor(land.getX() + 0.5 + o[0]),
                (int) Math.floor(land.getZ() + 0.5 + o[1]));
    }

    /** Whether {@code p} is on a First-sight trip (it carries a stash). */
    public static boolean onTrip(ServerPlayer p) {
        return p.getPersistentData().contains(STASH, Tag.TAG_COMPOUND);
    }

    /** Out of the Lattice at the end of a trip: the mount under them, the leashed creatures by them. */
    public static void arrived(ServerPlayer p) {
        if (onTrip(p)) unstash(p, p.serverLevel(), p.position());
    }

    /**
     * Crouched out of the Lattice: a First-sight trip goes back where it began (the Overworld too), with its mount and
     * creatures, refunding only with {@code tripRefundOnCrouch}. False if this was no First-sight trip.
     */
    public static boolean home(ServerPlayer p) {
        if (!onTrip(p)) return false;
        CompoundTag s = p.getPersistentData().getCompound(STASH);
        CompoundTag o = s.getCompound("origin");
        ResourceLocation dim = ResourceLocation.tryParse(o.getString("dim"));
        ServerLevel level = dim == null ? null : p.server.getLevel(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dim));
        if (level == null) return false;
        Vec3 at = new Vec3(o.getDouble("x"), o.getDouble("y"), o.getDouble("z"));
        if (TripConfig.refundOnCrouch()) p.giveExperienceLevels(s.getInt("paid"));
        p.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(level, at, Vec3.ZERO, p.getYRot(), p.getXRot(), e -> e.setPortalCooldown()));
        unstash(p, p.serverLevel(), p.position());
        return true;
    }

    // ---- client sync ----

    /** Sends {@code p} the lock's price and the charge's progress (the XP bar's ghost section and the glass's ring). */
    private static void state(ServerPlayer p, Lock l, @Nullable Quote q, @Nullable Charge c) {
        if (p.connection == null || !p.connection.hasChannel(State.TYPE)) return;
        int cost = c != null ? c.cost : q == null ? 0 : q.cost();
        int t = c == null ? -1 : p.server.getTickCount() - c.startTick;
        PacketDistributor.sendToPlayer(p, new State(l.target().id(), cost, p.experienceLevel + (c == null ? 0 : c.drained), cooling(p), t, TripConfig.chargeTicks()));
    }

    private static void clearState(ServerPlayer p) {
        if (p.connection != null && p.connection.hasChannel(State.TYPE)) PacketDistributor.sendToPlayer(p, State.NONE);
    }

    /** On the client: the End targets in sight, and this player's lock, price and charge. */
    public static volatile Targets clientTargets = new Targets(List.of());
    public static volatile State clientState = State.NONE;

    /** The End targets round the player (S to C, every {@code firstSight.syncTicks} while they carry a First-sight glass in the End). */
    public record Targets(List<Target> targets) implements CustomPacketPayload {
        public static final Type<Targets> TYPE = new Type<>(EndOverhaul.id("trip_targets"));
        public static final StreamCodec<FriendlyByteBuf, Targets> STREAM_CODEC = StreamCodec.of((buf, v) -> {
            int n = Math.min(v.targets().size(), 512);
            buf.writeVarInt(n);
            for (int i = 0; i < n; i++) {
                Target t = v.targets().get(i);
                buf.writeLong(t.id());
                buf.writeByte(t.kind().ordinal());
                buf.writeDouble(t.x());
                buf.writeDouble(t.z());
                buf.writeVarInt(t.links() + 1);
            }
        }, buf -> {
            int n = buf.readVarInt();
            if (n < 0 || n > 512) throw new IllegalArgumentException("Too many trip targets: " + n);
            List<Target> out = new ArrayList<>(n);
            Kind[] kinds = Kind.values();
            for (int i = 0; i < n; i++) {
                long id = buf.readLong();
                Kind k = kinds[Math.floorMod(buf.readByte(), kinds.length)];
                double x = buf.readDouble(), z = buf.readDouble();
                out.add(new Target(id, k, x, z, Math.min(buf.readVarInt(), 4096) - 1));
            }
            return new Targets(List.copyOf(out));
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * The player's lock as the trip sees it: the locked light ({@code id}, 0: none), its price in levels, the levels they
     * had before any drained, ticks of cooldown left, and how far the charge is ({@code chargeTick} of {@code chargeTicks};
     * -1: not charging).
     */
    public record State(long id, int price, int have, int cooling, int chargeTick, int chargeTicks) implements CustomPacketPayload {
        public static final State NONE = new State(0, 0, 0, 0, -1, 40);
        public static final Type<State> TYPE = new Type<>(EndOverhaul.id("trip_state"));
        public static final StreamCodec<FriendlyByteBuf, State> STREAM_CODEC = StreamCodec.of((buf, s) -> {
            buf.writeLong(s.id());
            buf.writeVarInt(s.price());
            buf.writeVarInt(s.have());
            buf.writeVarInt(s.cooling());
            buf.writeVarInt(s.chargeTick() + 1);
            buf.writeVarInt(s.chargeTicks());
        }, buf -> new State(buf.readLong(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt() - 1, buf.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** A client held its First-sight glass on End target {@code id} for the scan time (C to S). */
    public record Scan(long id, boolean hotkey) implements CustomPacketPayload {
        public static final Type<Scan> TYPE = new Type<>(EndOverhaul.id("trip_scan"));
        public static final StreamCodec<FriendlyByteBuf, Scan> STREAM_CODEC = StreamCodec.of((buf, s) -> {
            buf.writeLong(s.id());
            buf.writeBoolean(s.hotkey());
        }, buf -> new Scan(buf.readLong(), buf.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** A client still holds its glass on the locked light {@code id} (C to S, every few ticks): charge, or keep charging. */
    public record Hold(long id, boolean hotkey) implements CustomPacketPayload {
        public static final Type<Hold> TYPE = new Type<>(EndOverhaul.id("trip_hold"));
        public static final StreamCodec<FriendlyByteBuf, Hold> STREAM_CODEC = StreamCodec.of((buf, s) -> {
            buf.writeLong(s.id());
            buf.writeBoolean(s.hotkey());
        }, buf -> new Hold(buf.readLong(), buf.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
