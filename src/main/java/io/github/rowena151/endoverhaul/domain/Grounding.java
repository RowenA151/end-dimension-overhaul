package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.sound.DragonVoice;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Chain Posts ground fliers. A survival player who fall-flies under the breath cloud, inside an active domain and
 * within a post's horizontal reach, for longer than a short burst, is dragged to the ground: elytra folded, pulled down
 * with no fall damage, a chain trail from the post, the dragon's roar. Above the cloud there is no grounding. Leaving
 * an active domain fires "The Air Clears".
 */
public final class Grounding {
    private Grounding() {}

    private static final class State {
        int flying;
        int drag;
        /** Set when a drag starts; no fall damage until the player next stands on something. */
        boolean safe;
        BlockPos post;
        /** Game time until which the player's elytra stay folded (a chain caught them). */
        long foldUntil;
        /** Game time until which a Chain Post's chain is in flight at this player (no second one meanwhile). */
        long shotUntil;
        /** The domain the player was last seen in, or null; null "synced" until the first check after joining. */
        Long domain;
        boolean synced;
        /** The domain whose breath layer the client was last told to draw, or null, and what its storm was doing. */
        Long layer;
        DomainSync.Storm storm = DomainSync.Storm.WHOLE;
        /** The life sources the client was last sent. */
        java.util.List<io.github.rowena151.endoverhaul.lattice.DomainLife.Source> sources = java.util.List.of();
    }

    private static final String DRAGGED_TAG = "endoverhaul_dragged";
    private static final Map<UUID, State> STATES = new HashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) tick(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            State s = STATES.remove(e.getEntity().getUUID());
            // Logging out mid-drag does not shake the chains: the drag resumes on return.
            if (s != null && (s.drag > 0 || s.safe)) e.getEntity().getPersistentData().putBoolean(DRAGGED_TAG, true);
        });
        NeoForge.EVENT_BUS.addListener((LivingFallEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                State s = STATES.get(p.getUUID());
                if (s != null && s.safe) e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> STATES.clear());
    }

    private static void tick(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        State s = STATES.get(p.getUUID());
        // A chain's pull runs wherever it caught you (a tower crystal's chain need not be in a domain, tests run elsewhere).
        if (s != null && level.dimension() != Level.END && (s.drag > 0 || s.safe || s.foldUntil > level.getGameTime())) {
            pull(p, s, level);
            return;
        }
        if (level.dimension() != Level.END) {
            if (s != null) {
                // Leaving the End clears everything the client was told: domain, layer and life sources alike.
                if (s.synced || s.domain != null || s.layer != null || !s.sources.isEmpty()) DomainSync.send(p, false, null);
                STATES.remove(p.getUUID());
            }
            return;
        }
        if (s == null) {
            STATES.put(p.getUUID(), s = new State());
            if (p.getPersistentData().getBoolean(DRAGGED_TAG)) {
                p.getPersistentData().remove(DRAGGED_TAG);
                s.safe = true;
                s.drag = EndOverhaulConfig.dragTicks();
                s.post = nearestPost(level, p.position(), EndOverhaulConfig.postRange()).orElse(null);
            }
        }

        if (pull(p, s, level)) return;

        if (p.tickCount % 20 == 0 || !s.synced) {
            var c = Domains.activeAt(level, p.getX(), p.getZ());
            Long now = c == null ? null : c.key();
            // Leaving a living dragon's domain, not the domain dying around you.
            if (s.domain != null && now == null && !p.isSpectator()
                    && DomainRegistry.get(level.getServer()).touch(s.domain, level.getGameTime()).state() == DomainState.ACTIVE) {
                io.github.rowena151.endoverhaul.ModAdvancements.moment(p, io.github.rowena151.endoverhaul.advancement.Moment.THE_AIR_CLEARS);
            }
            // Into a living dragon's domain (also on arriving in the End inside one).
            if (s.domain == null && now != null && !p.isSpectator()) io.github.rowena151.endoverhaul.ModAdvancements.moment(p, io.github.rowena151.endoverhaul.advancement.Moment.DOMAIN_ENTERED);
            var near = c != null ? c : Domains.stormSeen(level, p.getX(), p.getZ());
            var storm = near == null ? DomainSync.Storm.WHOLE : DomainSync.Storm.of(DomainRegistry.get(level.getServer()).peek(near), level.getGameTime());
            Long layer = near == null ? null : near.key();
            // The life round the player (V1-A) is sent too, when it changes enough to show.
            var sources = DomainSync.quantise(Domains.sources(level, p.getX(), p.getZ()));
            if (!s.synced || (s.domain == null) != (now == null) || !java.util.Objects.equals(layer, s.layer) || !storm.equals(s.storm)
                    || !sources.equals(s.sources))
                DomainSync.send(p, now != null, near == null ? null : Domains.layerOf(level, near), storm, sources);
            s.sources = sources;
            s.domain = now;
            s.layer = layer;
            s.storm = storm;
            s.synced = true;
        }

        if (!p.isFallFlying() || p.isCreative() || p.isSpectator()) {
            s.flying = 0;
            return;
        }
        // The Dragonwing Elytra is the dragon's own wing: its chains don't hold it.
        if (io.github.rowena151.endoverhaul.dragonwing.DragonwingElytraItem.glidingOn(p)) {
            s.flying = 0;
            return;
        }
        if (++s.flying < EndOverhaulConfig.groundingDelay() || p.tickCount % 4 != 0) return;
        Optional<BlockPos> post = holdingPost(level, p.position());
        if (post.isEmpty() || s.shotUntil > level.getGameTime()) return;
        // The post shoots its chain: a real chain, drawn from its top, that pulls the flier down when it catches them
        // (a sharp turn or cover can still slip it).
        fireFrom(level, post.get(), p);
        s.shotUntil = level.getGameTime() + (long) (io.github.rowena151.endoverhaul.config.ChainConfig.maxRange()
                / io.github.rowena151.endoverhaul.config.ChainConfig.postShotSpeed()) + 20;
        s.flying = 0;
    }

    /** A Chain Post at {@code post} shoots its chain at {@code p}. Public for tests and admin commands. */
    public static io.github.rowena151.endoverhaul.chain.ChainShot fireFrom(ServerLevel level, BlockPos post, ServerPlayer p) {
        level.playSound(null, post, io.github.rowena151.endoverhaul.registry.ModSounds.DOMAIN_GROUNDED.get(), SoundSource.BLOCKS, 2.0F, 1.0F);
        return io.github.rowena151.endoverhaul.chain.ChainShot.fire(level, io.github.rowena151.endoverhaul.chain.ChainShot.Kind.POST,
                Vec3.atCenterOf(post).add(0, 0.6, 0), p, io.github.rowena151.endoverhaul.config.ChainConfig.postShotSpeed(), 0.0F,
                io.github.rowena151.endoverhaul.config.ChainConfig.elytraFoldTicks(), post);
    }

    /** The pull of a chain that caught the player: folded elytra, dragged down, no fall damage. True while it drags. */
    private static boolean pull(ServerPlayer p, State s, ServerLevel level) {
        if (s.foldUntil > level.getGameTime() && p.isFallFlying()) p.stopFallFlying();
        if (p.onGround() || p.isInWater() || p.isInLava() || p.isPassenger() || p.isCreative() || p.isSpectator()) {
            s.safe = false;
            s.drag = 0;
        }
        if (s.drag > 0) {
            drag(p, s.post);
            s.drag--;
            return true;
        }
        if (s.safe) p.resetFallDistance();
        return false;
    }

    /**
     * A drawn chain caught the player ({@link io.github.rowena151.endoverhaul.chain.ChainShot}): elytra folded and kept folded
     * for {@code foldTicks}, pulled to the ground with no fall damage (toward {@code post} over a void gap, if it hangs
     * from one), and the {@code growl} of the dragon whose chain it is. Works anywhere, not only in a domain.
     */
    public static void chainGround(ServerPlayer p, @org.jetbrains.annotations.Nullable BlockPos post, int foldTicks, SoundEvent growl) {
        // Over the void with nothing to be drawn toward (a crystal's or the dragon's chain with no land under its fixing
        // either), folding the elytra would only drop the player into the void: the chain rattles off and lets them fly.
        if (overVoid(p.serverLevel(), p.getBlockX(), p.getBlockZ())
                && (post == null || overVoid(p.serverLevel(), post.getX(), post.getZ()))) {
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.0F, 1.4F);
            return;
        }
        State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        s.foldUntil = p.serverLevel().getGameTime() + foldTicks;
        s.post = post;
        s.drag = EndOverhaulConfig.dragTicks();
        s.safe = true;
        s.flying = 0;
        p.stopFallFlying();
        drag(p, post);
        p.serverLevel().playSound(null, p.blockPosition(), growl, SoundSource.HOSTILE, 1.5F, 1.2F);
        io.github.rowena151.endoverhaul.ModAdvancements.moment(p, io.github.rowena151.endoverhaul.advancement.Moment.GROUNDED);
    }

    /** Whether column (x, z) has no ground to land on (the void), as {@link #drag} judges it. */
    private static boolean overVoid(ServerLevel level, int x, int z) {
        return io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, x, z) <= level.getMinBuildHeight() + 5;
    }

    /** Whether the player's elytra are held folded by a chain now. */
    public static boolean isFolded(ServerPlayer p) {
        State s = STATES.get(p.getUUID());
        return s != null && s.foldUntil > p.serverLevel().getGameTime();
    }

    /**
     * The Chain Post that holds a flier at {@code at}, if any: only under the cloud, only inside an active domain, the
     * nearest post within horizontal reach. Public so tests and other systems ask the same question.
     */
    public static Optional<BlockPos> holdingPost(ServerLevel level, Vec3 at) {
        if (at.y >= Domains.cloudHeight(level)) return Optional.empty();
        if (Domains.activeAt(level, at.x, at.z) == null) return Optional.empty();
        return nearestPost(level, at, EndOverhaulConfig.postRange());
    }

    /** The nearest Chain Post within {@code range} blocks horizontally of {@code at}, at any height. */
    public static Optional<BlockPos> nearestPost(ServerLevel level, Vec3 at, int range) {
        BlockPos center = BlockPos.containing(at);
        double r2 = (double) range * range;
        return level.getPoiManager()
                .getInSquare(h -> h.is(ModDomain.CHAIN_POST_POI), center, range, PoiManager.Occupancy.ANY)
                .map(poi -> poi.getPos())
                .filter(pos -> horizontal2(pos, at) <= r2)
                .min(Comparator.comparingDouble(pos -> horizontal2(pos, at)));
    }

    private static double horizontal2(BlockPos pos, Vec3 at) {
        double dx = pos.getX() + 0.5 - at.x, dz = pos.getZ() + 0.5 - at.z;
        return dx * dx + dz * dz;
    }

    /** Folds the elytra and starts the pull down. Public for tests and admin commands. */
    public static void startDrag(ServerPlayer p, BlockPos post) {
        ServerLevel level = p.serverLevel();
        p.stopFallFlying();
        drag(p, post);
        Vec3 from = Vec3.atCenterOf(post).add(0, 0.5, 0), to = p.position().add(0, 1, 0);
        int n = (int) Math.min(64, from.distanceTo(to) / 1.5);
        for (int i = 0; i <= n; i++) {
            Vec3 q = from.lerp(to, i / (double) Math.max(1, n));
            level.sendParticles(new io.github.rowena151.endoverhaul.dragon.MarkParticle(io.github.rowena151.endoverhaul.chain.ChainWard.GOLD, 0.8F), q.x, q.y, q.z, 2, 0.05, 0.05, 0.05, 0.0);
        }
        level.playSound(null, post, io.github.rowena151.endoverhaul.registry.ModSounds.DOMAIN_GROUNDED.get(), SoundSource.BLOCKS, 2.0F, 1.0F);
        level.playSound(null, p.blockPosition(), DragonVoice.at(level, post.getX(), post.getZ(), io.github.rowena151.endoverhaul.registry.ModSounds.CLUSTER_DRAGON_GROWL.get()), SoundSource.HOSTILE, 1.5F, 1.2F);
        io.github.rowena151.endoverhaul.ModAdvancements.moment(p, io.github.rowena151.endoverhaul.advancement.Moment.GROUNDED);
        EndOverhaul.LOGGER.debug("{} grounded by the Chain Post at {}", p.getName().getString(), post);
    }

    /**
     * One tick of the pull: straight down over land; over a void gap, down and across toward the post, so the chains
     * drag the flier onto the post's island instead of into the void.
     */
    private static void drag(ServerPlayer p, BlockPos post) {
        if (p.isFallFlying()) p.stopFallFlying();
        ServerLevel level = p.serverLevel();
        Vec3 v = p.getDeltaMovement();
        double speed = EndOverhaulConfig.dragSpeed();
        int ground = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ());
        if (post != null && ground <= level.getMinBuildHeight() + 5) {
            Vec3 to = Vec3.atCenterOf(post).add(0, 2, 0).subtract(p.position());
            Vec3 across = new Vec3(to.x, 0, to.z);
            double len = across.length();
            across = len > 1e-3 ? across.scale(Math.min(speed, len) / len) : Vec3.ZERO;
            double down = p.getY() > post.getY() + 4 ? -speed * 0.5 : 0.0;
            p.setDeltaMovement(across.x, down, across.z);
        } else {
            p.setDeltaMovement(v.x * 0.6, Math.min(v.y, -speed), v.z * 0.6);
        }
        p.hurtMarked = true;
        p.resetFallDistance();
        level.sendParticles(new io.github.rowena151.endoverhaul.dragon.MarkParticle(io.github.rowena151.endoverhaul.chain.ChainWard.GOLD, 0.8F), p.getX(), p.getY() + 1.5, p.getZ(), 3, 0.2, 0.4, 0.2, 0.0);
    }

    /** Whether the player is being dragged down right now. */
    public static boolean isDragged(ServerPlayer p) {
        State s = STATES.get(p.getUUID());
        return s != null && s.drag > 0;
    }

    /** Whether the player is still protected from fall damage after a drag. */
    public static boolean isSafe(ServerPlayer p) {
        State s = STATES.get(p.getUUID());
        return s != null && s.safe;
    }

}
