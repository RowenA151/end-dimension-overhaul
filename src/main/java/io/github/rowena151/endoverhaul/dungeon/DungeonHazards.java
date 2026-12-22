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
 *   <li><b>Blink traps</b>: ringed violet wells on the arena floor. A player who steps on one sets it winding up
 *       ({@code dungeons.blinkWindupTicks}: its ring closes, humming higher); whoever still stands on it then is blinked
 *       away like a chorus fruit (up to {@code dungeons.blinkRange}), often out of the fight or next to a waiting
 *       creature. The trap then goes dark for {@code dungeons.blinkRearmSeconds}.</li>
 *   <li><b>Pushing beams</b>: a lane across the arena lights for {@code dungeons.beamWarnTicks}, chevrons on it running
 *       the way it will shove, then fires: every player within {@code dungeons.beamWidth} of it is shoved away from the
 *       core, toward the rim and the drop past it.</li>
 * </ul>
 * Kept in memory only (a reload or restart lays fresh traps); runs on the server thread with the core's tick, and is
 * sent to clients in the core's update tag, where {@code client.DungeonHazardRenderer} draws it.
 */
public final class DungeonHazards {
    /** One blink trap: its floor spot (the block a player stands in) and the tick it may blink again. */
    public static final class Trap {
        public final BlockPos at;
        long armedAt;
        /** The tick it blinks whoever stands on it, or -1 while nobody has set it off. */
        long blinkAt = -1;

        Trap(BlockPos at) {
            this.at = at;
        }

        public boolean armed(long now) {
            return now >= armedAt;
        }

        public long armedAt() {
            return armedAt;
        }

        public long blinkAt() {
            return blinkAt;
        }
    }

    /** One pushing beam: a line through the arena (ends {@code a}, {@code b} at floor height, where fighters' feet are) that fires at {@code firesAt}. */
    public record Beam(Vec3 a, Vec3 b, long firesAt) {}

    /** Beams that have fired and are still drawn (firing tick on each). */
    private final List<Beam> fired = new ArrayList<>();
    private boolean changed;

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

    /** Beams that just fired, still to be drawn. */
    public List<Beam> fired() {
        return fired;
    }

    /** Whether anything clients draw changed since last asked. */
    public boolean takeChanged() {
        boolean c = changed;
        changed = false;
        return c;
    }

    /** What clients need to draw the traps and beams. */
    public net.minecraft.nbt.CompoundTag write() {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        net.minecraft.nbt.ListTag ts = new net.minecraft.nbt.ListTag();
        for (Trap t : traps) {
            net.minecraft.nbt.CompoundTag c = new net.minecraft.nbt.CompoundTag();
            c.putLong("at", t.at.asLong());
            c.putLong("armedAt", t.armedAt);
            c.putLong("blinkAt", t.blinkAt);
            ts.add(c);
        }
        tag.put("traps", ts);
        net.minecraft.nbt.ListTag bs = new net.minecraft.nbt.ListTag();
        for (Beam b : beams) bs.add(write(b, false));
        for (Beam b : fired) bs.add(write(b, true));
        tag.put("beams", bs);
        return tag;
    }

    private static net.minecraft.nbt.CompoundTag write(Beam b, boolean done) {
        net.minecraft.nbt.CompoundTag c = new net.minecraft.nbt.CompoundTag();
        c.putDouble("ax", b.a.x);
        c.putDouble("ay", b.a.y);
        c.putDouble("az", b.a.z);
        c.putDouble("bx", b.b.x);
        c.putDouble("by", b.b.y);
        c.putDouble("bz", b.b.z);
        c.putLong("firesAt", b.firesAt);
        c.putBoolean("fired", done);
        return c;
    }

    /** Client side: takes what {@link #write()} sent. */
    public void read(net.minecraft.nbt.CompoundTag tag) {
        traps.clear();
        beams.clear();
        fired.clear();
        for (net.minecraft.nbt.Tag e : tag.getList("traps", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            net.minecraft.nbt.CompoundTag c = (net.minecraft.nbt.CompoundTag) e;
            Trap t = new Trap(BlockPos.of(c.getLong("at")));
            t.armedAt = c.getLong("armedAt");
            t.blinkAt = c.getLong("blinkAt");
            traps.add(t);
        }
        for (net.minecraft.nbt.Tag e : tag.getList("beams", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            net.minecraft.nbt.CompoundTag c = (net.minecraft.nbt.CompoundTag) e;
            (c.getBoolean("fired") ? fired : beams).add(new Beam(new Vec3(c.getDouble("ax"), c.getDouble("ay"), c.getDouble("az")),
                    new Vec3(c.getDouble("bx"), c.getDouble("by"), c.getDouble("bz")), c.getLong("firesAt")));
        }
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
        changed = true;
        nextBeamAt = kind.beams() > 0 ? sl.getGameTime() + DungeonConfig.beamIntervalTicks() : -1;
    }

    public void clear() {
        changed |= !traps.isEmpty() || !beams.isEmpty() || !fired.isEmpty();
        traps.clear();
        beams.clear();
        fired.clear();
        kind = ThemeTable.Hazards.NONE;
        nextBeamAt = -1;
    }

    /** Starts a beam along a–b that fires {@code warn} ticks from now (game tests aim one with this). */
    public Beam aim(ServerLevel sl, Vec3 a, Vec3 b, int warn) {
        Beam beam = new Beam(a, b, sl.getGameTime() + Math.max(0, warn));
        beams.add(beam);
        changed = true;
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
            if (t.blinkAt < 0) {
                if (players.stream().noneMatch(p -> hazardous(p) && on(p, mid, r))) continue;
                setOff(t, now);
                sl.playSound(null, t.at, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.9F, 1.7F);
            }
            if (now < t.blinkAt) continue;
            for (ServerPlayer p : players) if (hazardous(p) && on(p, mid, r)) blink(sl, p);
            t.blinkAt = -1;
            t.armedAt = now + DungeonConfig.blinkRearmTicks();
            changed = true;
        }
        if (kind.beams() > 0 && nextBeamAt >= 0 && now >= nextBeamAt) {
            int arena = DungeonConfig.arenaRadius();
            for (int i = 0; i < kind.beams(); i++) {
                double ang = sl.random.nextDouble() * Math.PI, off = (sl.random.nextDouble() * 2 - 1) * DungeonConfig.beamOffset() * arena;
                Vec3 c = Vec3.atBottomCenterOf(core).add(-Math.sin(ang) * off, 0, Math.cos(ang) * off);
                Vec3 along = new Vec3(Math.cos(ang), 0, Math.sin(ang)).scale(Math.min(arena, halfLength(off)));
                aim(sl, c.subtract(along), c.add(along), DungeonConfig.beamWarnTicks());
            }
            nextBeamAt = now + DungeonConfig.beamWarnTicks() + DungeonConfig.beamIntervalTicks();
        }
        beams.removeIf(b -> {
            if (now < b.firesAt()) return false;
            fire(sl, core, b, players);
            fired.add(b);
            changed = true;
            return true;
        });
        if (fired.removeIf(b -> now > b.firesAt() + DungeonConfig.beamShowTicks() + 20)) changed = true;
    }

    /** Half the length of a beam that passes {@code off} blocks from the core: the stretch over the arena's floor, where it is drawn and where it catches. */
    public static double halfLength(double off) {
        double reach = DungeonConfig.islandRadius() + 1.0;
        return Math.sqrt(Math.max(1, reach * reach - off * off));
    }

    /** Whether {@code p} stands on the trap at {@code mid}. */
    private static boolean on(ServerPlayer p, Vec3 mid, double r) {
        double dx = p.getX() - mid.x, dz = p.getZ() - mid.z, dy = p.getY() - mid.y;
        return dx * dx + dz * dz <= r * r && dy > -0.5 && dy < 1.5;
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
        line(sl, b, ParticleTypes.GUST, 3.0);
        sl.playSound(null, BlockPos.containing(b.a().add(b.b()).scale(0.5)), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.BLOCKS, 1.2F, 0.8F);
        Vec3 centre = Vec3.atBottomCenterOf(core);
        double w = DungeonConfig.beamWidth();
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!hazardous(p)) continue;
            double[] push = push(b.a().x, b.a().z, b.b().x, b.b().z, p.getX(), p.getZ(), centre.x, centre.z, w);
            // as tall as it is drawn, and a step down off the floor
            double up = p.getY() - b.a().y;
            if (push == null || up < -1.1 || up > DungeonConfig.beamHeight()) continue;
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

    /** Something stepped on {@code t}: it winds up {@code blinkWindupTicks}, then blinks whoever is still on it. */
    public void setOff(Trap t, long now) {
        t.blinkAt = now + DungeonConfig.blinkWindupTicks();
        changed = true;
    }
}
