package io.github.rowena151.endoverhaul.dungeon;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * An arena's traps while a run is fought, for themes with {@link ThemeTable.Hazards} (plan, Chorus Grove 23:51Z: the
 * quiet Hollow Pith keeps a few blink traps, plus pushing beams that shove players into something hard to escape).
 *
 * <ul>
 *   <li><b>Blink traps</b>: spots on the arena floor that shimmer like unstable chorus. A player who steps on one is
 *       blinked away like a chorus fruit (up to {@code dungeons.blinkRange}), often out of the fight or next to a
 *       waiting creature; the trap then goes dark for {@code dungeons.blinkRearmSeconds}.</li>
 *   <li><b>Pushing beams</b>: a line across the arena glows for {@code dungeons.beamWarnTicks}, then fires: every player
 *       within {@code dungeons.beamWidth} of it is shoved away from the core, toward the rim and the drop past it.</li>
 * </ul>
 * Kept in memory only (a reload or restart lays fresh traps); runs on the server thread with the core's tick.
 */
public final class DungeonHazards {
    /** One blink trap: its floor spot (the block a player stands in) and the tick it may blink again. */
    public static final class Trap {
        public final BlockPos at;
        long armedAt;

        Trap(BlockPos at) {
            this.at = at;
        }

        public boolean armed(long now) {
            return now >= armedAt;
        }
    }

    /** One pushing beam: a line through the arena (ends {@code a}, {@code b} at floor height) that fires at {@code firesAt}. */
    public record Beam(Vec3 a, Vec3 b, long firesAt) {}

    private final List<Trap> traps = new ArrayList<>();
    private final List<Beam> beams = new ArrayList<>();
    private ThemeTable.Hazards kind = ThemeTable.Hazards.NONE;
    private long nextBeamAt = -1;

    public List<Trap> traps() {
        return traps;
    }

    public List<Beam> beams() {
        return beams;
    }

    public boolean laid() {
        return kind.any();
    }

    /** Lays the traps of {@code h} round {@code core} (blink traps on standing spots; the first beams after one interval). */
    public void lay(ServerLevel sl, BlockPos core, ThemeTable.Hazards h, java.util.function.Supplier<BlockPos> spot) {
        clear();
        kind = h == null ? ThemeTable.Hazards.NONE : h;
        for (int i = 0; i < kind.blinkTraps(); i++) {
            BlockPos p = spot.get();
            if (p.equals(core.above()) || traps.stream().anyMatch(t -> t.at.distSqr(p) < 9)) continue; // not on the core, not in a heap
            traps.add(new Trap(p));
        }
        nextBeamAt = kind.beams() > 0 ? sl.getGameTime() + DungeonConfig.beamIntervalTicks() : -1;
    }

    public void clear() {
        traps.clear();
        beams.clear();
        kind = ThemeTable.Hazards.NONE;
        nextBeamAt = -1;
    }

    /** Starts a beam along a–b that fires {@code warn} ticks from now (game tests aim one with this). */
    public Beam aim(ServerLevel sl, Vec3 a, Vec3 b, int warn) {
        Beam beam = new Beam(a, b, sl.getGameTime() + Math.max(0, warn));
        beams.add(beam);
        sl.playSound(null, BlockPos.containing(a.add(b).scale(0.5)), SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.8F, 1.6F);
        return beam;
    }

    /** One check of the traps: sets off blink traps under {@code players}, glows and fires beams. */
    public void tick(ServerLevel sl, BlockPos core, List<ServerPlayer> players) {
        if (!kind.any()) return;
        long now = sl.getGameTime();
        double r = DungeonConfig.blinkTrapRadius();
        for (Trap t : traps) {
            Vec3 mid = Vec3.atBottomCenterOf(t.at);
            if (!t.armed(now)) continue;
            if (now % 10 < DungeonConfig.hazardTicks())
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, mid.x, mid.y + 0.1, mid.z, 6, 0.35, 0.05, 0.35, 0.01);
            for (ServerPlayer p : players) {
                if (!hazardous(p)) continue;
                double dx = p.getX() - mid.x, dz = p.getZ() - mid.z, dy = p.getY() - mid.y;
                if (dx * dx + dz * dz <= r * r && dy > -0.5 && dy < 1.5) {
                    blink(sl, p);
                    t.armedAt = now + DungeonConfig.blinkRearmTicks();
                    break;
                }
            }
        }
        if (kind.beams() > 0 && nextBeamAt >= 0 && now >= nextBeamAt) {
            int arena = DungeonConfig.arenaRadius();
            for (int i = 0; i < kind.beams(); i++) {
                double ang = sl.random.nextDouble() * Math.PI, off = (sl.random.nextDouble() * 2 - 1) * DungeonConfig.beamOffset() * arena;
                Vec3 c = Vec3.atBottomCenterOf(core.above()).add(-Math.sin(ang) * off, 0, Math.cos(ang) * off);
                Vec3 along = new Vec3(Math.cos(ang), 0, Math.sin(ang)).scale(arena);
                aim(sl, c.subtract(along), c.add(along), DungeonConfig.beamWarnTicks());
            }
            nextBeamAt = now + DungeonConfig.beamWarnTicks() + DungeonConfig.beamIntervalTicks();
        }
        beams.removeIf(b -> {
            if (now < b.firesAt()) {
                line(sl, b, ParticleTypes.END_ROD, 0.6);
                return false;
            }
            fire(sl, core, b, players);
            return true;
        });
    }

    /** Players the traps catch: not spectators, not creative builders. */
    private static boolean hazardous(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.getAbilities().instabuild;
    }

    private static void line(ServerLevel sl, Beam b, net.minecraft.core.particles.ParticleOptions particle, double spacing) {
        Vec3 d = b.b().subtract(b.a());
        int n = (int) Math.ceil(d.length() / spacing);
        for (int i = 0; i <= n; i++) {
            Vec3 q = b.a().add(d.scale(i / (double) n));
            sl.sendParticles(particle, q.x, q.y + 0.6, q.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
    }

    /** The beam fires: each player within its width is shoved away from the core (sideways off its line) and up a little. */
    public static int fire(ServerLevel sl, BlockPos core, Beam b, List<ServerPlayer> players) {
        line(sl, b, ParticleTypes.SONIC_BOOM, 3.0);
        sl.playSound(null, BlockPos.containing(b.a().add(b.b()).scale(0.5)), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.BLOCKS, 1.2F, 0.8F);
        Vec3 centre = Vec3.atBottomCenterOf(core);
        double w = DungeonConfig.beamWidth();
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!hazardous(p)) continue;
            double[] push = push(b.a().x, b.a().z, b.b().x, b.b().z, p.getX(), p.getZ(), centre.x, centre.z, w);
            if (push == null || Math.abs(p.getY() - b.a().y) > 3) continue;
            p.push(push[0] * DungeonConfig.beamPush(), DungeonConfig.beamLift(), push[1] * DungeonConfig.beamPush());
            p.hurtMarked = true;
            hit++;
        }
        return hit;
    }

    /**
     * The unit sideways direction (x, z) a beam from (ax, az) to (bx, bz) shoves a player at (px, pz): off the line, on
     * the side away from the core at (cx, cz) (the player's own side when the line runs through the core); null when the
     * player is farther than {@code width} from the line or past its ends.
     */
    public static double[] push(double ax, double az, double bx, double bz, double px, double pz, double cx, double cz, double width) {
        double dx = bx - ax, dz = bz - az, len2 = dx * dx + dz * dz;
        if (len2 < 1.0e-9) return null;
        double t = ((px - ax) * dx + (pz - az) * dz) / len2;
        if (t < 0 || t > 1) return null;
        double qx = ax + dx * t, qz = az + dz * t, ox = px - qx, oz = pz - qz;
        if (ox * ox + oz * oz > width * width) return null;
        double len = Math.sqrt(len2), nx = -dz / len, nz = dx / len;
        // Away from the core: the normal pointing from the core's foot on the line out past the player.
        double side = nx * (px - cx) + nz * (pz - cz);
        if (Math.abs(side) < 1.0e-6) side = nx * (qx - cx) + nz * (qz - cz);
        if (Math.abs(side) < 1.0e-6) side = 1;
        return side >= 0 ? new double[] {nx, nz} : new double[] {-nx, -nz};
    }

    /** Throws {@code p} like a chorus fruit, up to {@code dungeons.blinkRange} away; true if it landed somewhere. */
    public static boolean blink(ServerLevel sl, ServerPlayer p) {
        int range = DungeonConfig.blinkRange();
        double fx = p.getX(), fy = p.getY(), fz = p.getZ();
        for (int i = 0; i < 16; i++) {
            double x = fx + (sl.random.nextDouble() - 0.5) * 2 * range, z = fz + (sl.random.nextDouble() - 0.5) * 2 * range;
            double y = Math.max(sl.getMinBuildHeight(), Math.min(fy + sl.random.nextInt(9) - 4, sl.getMaxBuildHeight() - 1));
            if (Math.hypot(x - fx, z - fz) < 2) continue;
            if (p.isPassenger()) p.stopRiding();
            if (p.randomTeleport(x, y, z, true)) {
                sl.playSound(null, fx, fy, fz, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, fx, fy + 1, fz, 24, 0.3, 0.6, 0.3, 0.05);
                p.resetFallDistance();
                return true;
            }
        }
        return false;
    }
}
