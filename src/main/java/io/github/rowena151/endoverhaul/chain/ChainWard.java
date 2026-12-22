package io.github.rowena151.endoverhaul.chain;

import io.github.rowena151.endoverhaul.config.ChainConfig;
import io.github.rowena151.endoverhaul.dragon.MarkParticle;
import io.github.rowena151.endoverhaul.registry.ModChains;
import io.github.rowena151.endoverhaul.telegraph.Telegraph;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The crystal towers' chains (dragon attacks, Phase 1 "Crystal Ward Chain"): a tower's crystal (one that shows its base:
 * the fight's own) winds up for {@code chains.crystalWardTelegraphTicks} (a pale-gold ring of links spins round it, a
 * rising rattle), then shoots a drawn chain at a player flying near it, riding a flier, or standing well above it, who
 * is pulled down. The counter: land, drop below it, break line of sight, or pop it. And once a tower's crystal is
 * broken, its top becomes a {@link ChainAnchorBlock}.
 */
public final class ChainWard {
    private ChainWard() {}

    /** Pale star-gold (#E8DFAE): chains and anchors. */
    public static final Vector3f GOLD = new Vector3f(0xE8 / 255F, 0xDF / 255F, 0xAE / 255F);

    /** Per crystal (server): game time it may next wind up, and the wind-up in progress (target, ticks left). */
    private static final class Ward {
        long readyAt;
        @Nullable UUID target;
        int windup;
    }

    private static final Map<UUID, Ward> WARDS = new HashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post e) -> {
            if (e.getEntity() instanceof EndCrystal c && c.level() instanceof ServerLevel server && c.showsBottom()) tick(server, c);
        });
        // unloaded or removed mid wind-up: its line comes down, and it does not fire unannounced when it loads again
        NeoForge.EVENT_BUS.addListener((EntityLeaveLevelEvent e) -> {
            if (e.getEntity() instanceof EndCrystal c && e.getLevel() instanceof ServerLevel server) drop(server, c);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> WARDS.clear());
    }

    /** Forgets a crystal's ward, and takes its line down if it was winding up. */
    private static void drop(ServerLevel level, EndCrystal c) {
        Ward w = WARDS.remove(c.getUUID());
        if (w != null && w.windup > 0) Telegraph.cancel(level, c);
    }

    /** One tick of a tower crystal's ward. */
    public static void tick(ServerLevel level, EndCrystal c) {
        if (!ChainConfig.crystalWard() || c.isRemoved()) return;
        Ward w = WARDS.computeIfAbsent(c.getUUID(), k -> new Ward());
        long now = level.getGameTime();
        if (w.windup > 0) {
            ServerPlayer t = w.target == null ? null : level.getServer().getPlayerList().getPlayer(w.target);
            if (t == null || !wanted(level, c, t)) {
                w.windup = 0; // they landed, dropped below it or hid: the chain is not thrown
                Telegraph.cancel(level, c);
                w.target = null;
                return;
            }
            telegraph(level, c, w.windup);
            if (--w.windup == 0) {
                ChainShot.fire(level, ChainShot.Kind.CRYSTAL, c.position().add(0, 1.0, 0), t, ChainConfig.crystalWardSpeed(),
                        (float) ChainConfig.crystalWardDamage(), ChainConfig.elytraFoldTicks(), null);
                w.readyAt = now + ChainConfig.crystalWardCooldown();
                w.target = null;
            }
            return;
        }
        if (now < w.readyAt || c.tickCount % 5 != 0) return;
        ServerPlayer best = null;
        double bestD = Double.MAX_VALUE;
        for (ServerPlayer p : level.players()) {
            if (!wanted(level, c, p)) continue;
            double d = p.distanceToSqr(c);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        if (best == null) return;
        w.target = best.getUUID();
        w.windup = Math.max(1, ChainConfig.crystalWardTelegraphTicks());
        // a line of gold light reaching for them: whom it wants, and how long they have to land or hide
        Telegraph.beam(level, c, c.position().add(0, 1.0, 0), best, ChainConfig.crystalWardAimWidth(), Telegraph.GOLD, w.windup + 1); // one more, so slipping it on the last tick still takes it down
        level.playSound(null, c.blockPosition(), ModSounds.CHAIN_RATTLE.get(), SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    /** Whether the crystal's ward goes for {@code p}: in reach and sight, and flying, riding, or well above it. */
    public static boolean wanted(ServerLevel level, EndCrystal c, ServerPlayer p) {
        if (p.level() != level || !p.isAlive() || p.isSpectator() || p.getAbilities().instabuild) return false;
        int r = ChainConfig.crystalWardRange();
        if (p.distanceToSqr(c) > (double) r * r) return false;
        boolean flier = p.isFallFlying() || p.getVehicle() != null && !p.getVehicle().onGround()
                // not someone the tower's own lift just carried over its top
                || p.getY() > c.getY() + ChainConfig.crystalWardTriggerAbove() && !io.github.rowena151.endoverhaul.gravity.Upfall.carried(p);
        if (!flier) return false;
        Vec3 from = c.position().add(0, 1.0, 0), to = p.position().add(0, p.getBbHeight() * 0.5, 0); // where its chain aims
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, c)).getType() == HitResult.Type.MISS;
    }

    /** The wind-up: a ring of pale-gold links spins round the crystal, the rattle rising. */
    private static void telegraph(ServerLevel level, EndCrystal c, int left) {
        double a = left * 0.6;
        for (int i = 0; i < 3; i++) {
            double t = a + i * Math.PI * 2 / 3;
            level.sendParticles(new MarkParticle(GOLD, 1.2F), c.getX() + Math.cos(t) * 1.4, c.getY() + 1.0, c.getZ() + Math.sin(t) * 1.4,
                    1, 0, 0, 0, 0);
        }
        if (left % 5 == 0) level.playSound(null, c.blockPosition(), ModSounds.CHAIN_RATTLE.get(), SoundSource.HOSTILE, 1.5F, 0.6F + 0.06F * (20 - Math.min(20, left)));
    }

    /**
     * A tower's crystal was broken (EndCrystalMixin): its top becomes a Chain Anchor, set on the tower's top beside the
     * crystal's bedrock seat (the seat itself stays free, so a crystal can be set there again for a resummon).
     * Returns where, or null if the top has no room (or the crystal stood on no tower).
     */
    @Nullable
    public static BlockPos anchorTower(ServerLevel level, EndCrystal c) {
        drop(level, c);
        if (!c.showsBottom()) return null;
        BlockPos seat = c.blockPosition().below();
        if (!level.getBlockState(seat).is(net.minecraft.world.level.block.Blocks.BEDROCK)) return null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos at = seat.relative(d);
            if (level.getBlockState(at).is(ModChains.CHAIN_ANCHOR.get())) return at; // already anchored
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos at = seat.relative(d);
            if (level.getBlockState(at).isAir() && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) {
                level.setBlock(at, ModChains.CHAIN_ANCHOR.get().defaultBlockState(), Block.UPDATE_ALL);
                level.sendParticles(new MarkParticle(GOLD, 1.5F), at.getX() + 0.5, at.getY() + 0.8, at.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0);
                level.playSound(null, at, ModSounds.CHAIN_ANCHOR_READY.get(), SoundSource.BLOCKS, 1.2F, 0.8F);
                return at;
            }
        }
        return null;
    }

    /** Tests: whether this crystal is winding up now. */
    public static boolean windingUp(Entity crystal) {
        Ward w = WARDS.get(crystal.getUUID());
        return w != null && w.windup > 0;
    }

    /** Tests: forgets every crystal's ward. */
    public static void resetForTests(Entity crystal) {
        WARDS.remove(crystal.getUUID());
    }
}
