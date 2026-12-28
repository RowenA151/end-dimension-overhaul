package io.github.rowena151.endoverhaul.dungeon;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.fx.Ray;
import io.github.rowena151.endoverhaul.fx.RayMath;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * An arena's traps while a run is fought, for themes with {@link ThemeTable.Hazards} (plan, Chorus Grove 23:51Z: the
 * quiet Hollow Pith keeps a few blink traps, plus pushing beams that shove players into something hard to escape).
 *
 * <p>They are things the room does, never marks drawn on it (docs/THEME.md): each warns by what it moves. A beam and a pulse are
 * seen whole from the moment they are let go ({@link Ray}).
 *
 * <ul>
 *   <li><b>Blink traps</b>: holes worn through the floor with the void showing in them. A player who steps on one sets it
 *       winding up ({@code dungeons.blinkWindupTicks}: it gapes, and drags the grit round it in, humming higher); whoever
 *       still stands on it then is blinked away like a chorus fruit (up to {@code dungeons.blinkRange}), often out of the
 *       fight or next to a waiting creature. The hole then closes for {@code dungeons.blinkRearmSeconds}.</li>
 *   <li><b>Pushing beams</b>: breath gathers at the arena's rim and a wind rises across the floor, its dust running the
 *       way it will blow ({@code dungeons.beamWarnTicks}); then the beam fires, and every player within
 *       {@code dungeons.beamWidth} of its line is swept along with it, toward the rim and the drop past it.</li>
 *   <li><b>Pulses</b>: the core drags the floor's grit to it, then slams, and a low wall of light runs outward from it over the heaving floor; whoever has
 *       their feet on the ground as it passes is hurt and knocked outward. Jump it.</li>
 *   <li><b>Falls</b>: a loose block of the arena shakes over a fighter, crumbs trickling off it onto the ground it will
 *       hit, and comes down on players and creatures alike.</li>
 *   <li><b>Lifts</b>: the ground's grit floats up off a spot, faster and faster, then it throws whoever stands on it into the
 *       air, players and creatures alike.</li>
 * </ul>
 * Beams, pulses, falls and lifts take turns ({@code dungeons.volleyIntervalSeconds}), from the run's second wave on
 * ({@code volleysFromWave}). Kept in memory only (a reload or restart lays fresh traps); runs on the server thread with the core's tick.
 * Its holes and loose blocks are sent to clients in the core's update tag, where {@code client.DungeonHazardRenderer} draws them.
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

    /** One pushing beam: a line through the arena (ends {@code a}, {@code b} at floor height, where fighters' feet are) that blows from a to b at {@code firesAt}. */
    public record Beam(Vec3 a, Vec3 b, long firesAt) {}

    public enum Kind {
        PULSE, FALL, LIFT
    }

    /** A pulse, fall or lift: its middle on the floor, the tick its mark showed, and the tick it lands (a pulse: leaves the core); a fall's block hangs {@code hang} blocks over the floor until it lets go. */
    public record Strike(Kind kind, Vec3 at, long marked, long lands, double hang) {
        /** How far from the core a pulse's front is at {@code now} (under 0 before it leaves). */
        public double front(double now) {
            return now < lands ? -1 : RayMath.front(PULSE_START, DungeonConfig.pulseSpeed(), now - lands);
        }
    }

    /** How far from the core's middle a pulse starts, just past the core's own corners. */
    public static final double PULSE_START = 1.0;

    /** The floor at a column of the arena: the block a creature would stand in, or null. */
    @FunctionalInterface
    public interface Floor {
        BlockPos at(int x, int z);
    }

    private final List<Strike> strikes = new ArrayList<>();
    /** Players each pulse has already caught (by its landing tick). */
    private final java.util.Map<Strike, java.util.Set<java.util.UUID>> caught = new java.util.HashMap<>();
    /** Beams that have fired and still blow (they shove only as they fire). */
    private final List<Beam> fired = new ArrayList<>();
    private boolean changed;

    private final List<Trap> traps = new ArrayList<>();
    private final List<Beam> beams = new ArrayList<>();
    private ThemeTable.Hazards kind = ThemeTable.Hazards.NONE;
    private long nextVolleyAt = -1;
    /** Which kind the next volley is, counted through the theme's kinds. */
    private int turn;
    private long lastTick = -1;

    public List<Trap> traps() {
        return traps;
    }

    public List<Beam> beams() {
        return beams;
    }

    /** Pulses, falls and lifts coming or under way. */
    public List<Strike> strikes() {
        return strikes;
    }

    /** The block this arena's falls drop. */
    public String fall() {
        return kind.fall();
    }

    /** Whether anything clients draw changed since last asked. */
    public boolean takeChanged() {
        boolean c = changed;
        changed = false;
        return c;
    }

    /** What clients need to draw the holes and the loose blocks. */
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
        net.minecraft.nbt.ListTag ss = new net.minecraft.nbt.ListTag();
        for (Strike s : strikes) {
            if (s.kind != Kind.FALL) continue; // the rest is all ground and air (fx.Stir)
            net.minecraft.nbt.CompoundTag c = new net.minecraft.nbt.CompoundTag();
            c.putInt("kind", s.kind.ordinal());
            c.putDouble("x", s.at.x);
            c.putDouble("y", s.at.y);
            c.putDouble("z", s.at.z);
            c.putLong("marked", s.marked);
            c.putLong("lands", s.lands);
            c.putDouble("hang", s.hang);
            ss.add(c);
        }
        tag.put("strikes", ss);
        tag.putString("fall", kind.fall());
        return tag;
    }

    /** Client side: takes what {@link #write()} sent. */
    public void read(net.minecraft.nbt.CompoundTag tag) {
        traps.clear();
        strikes.clear();
        kind = new ThemeTable.Hazards(0, 0, 0, 0, 0, tag.getString("fall"));
        for (net.minecraft.nbt.Tag e : tag.getList("strikes", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            net.minecraft.nbt.CompoundTag c = (net.minecraft.nbt.CompoundTag) e;
            strikes.add(new Strike(Kind.values()[Math.floorMod(c.getInt("kind"), Kind.values().length)], new Vec3(c.getDouble("x"), c.getDouble("y"), c.getDouble("z")),
                    c.getLong("marked"), c.getLong("lands"), c.getDouble("hang")));
        }
        for (net.minecraft.nbt.Tag e : tag.getList("traps", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            net.minecraft.nbt.CompoundTag c = (net.minecraft.nbt.CompoundTag) e;
            Trap t = new Trap(BlockPos.of(c.getLong("at")));
            t.armedAt = c.getLong("armedAt");
            t.blinkAt = c.getLong("blinkAt");
            traps.add(t);
        }
    }

    public boolean laid() {
        return kind.any();
    }

    /** Lays the traps of {@code h} round {@code core} (blink traps on standing spots; the first volley after one interval). */
    public void lay(ServerLevel sl, BlockPos core, ThemeTable.Hazards h, java.util.function.Supplier<BlockPos> spot) {
        clear();
        kind = h == null ? ThemeTable.Hazards.NONE : h;
        for (int i = 0; i < kind.blinkTraps(); i++) {
            for (int tries = 0; tries < 8; tries++) {
                BlockPos p = spot.get();
                if (p.equals(core.above()) || traps.stream().anyMatch(t -> t.at.distSqr(p) < 9)) continue; // not on the core, not in a heap
                traps.add(new Trap(p));
                break;
            }
        }
        changed = true;
        nextVolleyAt = kind.volleys() ? sl.getGameTime() + DungeonConfig.volleyIntervalTicks() : -1;
        turn = 0;
    }

    public void clear() {
        changed |= !traps.isEmpty() || !beams.isEmpty() || !fired.isEmpty() || !strikes.isEmpty();
        strikes.clear();
        caught.clear();
        traps.clear();
        beams.clear();
        fired.clear();
        kind = ThemeTable.Hazards.NONE;
        nextVolleyAt = -1;
        lastTick = -1;
    }

    /** Starts a beam along a–b that fires {@code warn} ticks from now (game tests aim one with this). */
    public Beam aim(ServerLevel sl, Vec3 a, Vec3 b, int warn) {
        Beam beam = new Beam(a, b, sl.getGameTime() + Math.max(0, warn));
        beams.add(beam);
        sl.playSound(null, BlockPos.containing(a.add(b).scale(0.5)), ModSounds.HAZARD_ARM.get(), SoundSource.BLOCKS, 1.0F, ModSounds.armPitch(warn));
        return beam;
    }

    /**
     * One check of the traps: sets off blink traps under {@code players}, marks a volley when it is due ({@code volleys}:
     * a wave is being fought that has them), and lands what was marked on {@code players} and {@code creatures}.
     */
    public void tick(ServerLevel sl, BlockPos core, List<ServerPlayer> players, List<net.minecraft.world.entity.Entity> creatures, Floor floor, boolean volleys) {
        if (!kind.any()) return;
        long now = sl.getGameTime();
        double r = DungeonConfig.blinkTrapRadius();
        for (Trap t : traps) {
            Vec3 mid = Vec3.atBottomCenterOf(t.at);
            if (!t.armed(now)) continue;
            if (now % 10 < DungeonConfig.hazardTicks()) drawnIn(sl, mid, r * 1.6, 5, 0.5);
            if (t.blinkAt >= 0) {
                double f = 1 - Math.max(0, t.blinkAt - now) / (double) Math.max(1, DungeonConfig.blinkWindupTicks());
                Stir.pull(sl, mid, r * 2.4, 0.5 + f, mid.add(0, -0.4, 0));
                drawnIn(sl, mid, r * 2.2, 6, 1 + f);
            }
            if (t.blinkAt < 0) {
                if (players.stream().noneMatch(p -> hazardous(p) && on(p, mid, r))) continue;
                setOff(t, now);
                sl.playSound(null, t.at, ModSounds.HAZARD_ARM.get(), SoundSource.BLOCKS, 1.0F, ModSounds.armPitch((int) (t.blinkAt - now)));
            }
            if (now < t.blinkAt) continue;
            for (ServerPlayer p : players) if (hazardous(p) && on(p, mid, r)) blink(sl, p);
            t.blinkAt = -1;
            t.armedAt = now + DungeonConfig.blinkRearmTicks();
            changed = true;
        }
        if (nextVolleyAt >= 0 && now >= nextVolleyAt) {
            if (volleys && !players.isEmpty()) nextVolleyAt = volley(sl, core, players, floor) + DungeonConfig.volleyIntervalTicks();
            else nextVolleyAt = now + DungeonConfig.volleyIntervalTicks() / 2; // a breath after a wave comes in
        }
        for (Strike s : strikes) if (now < s.lands) warn(sl, s, now);
        for (Beam b : beams) if (now < b.firesAt) blow(sl, b, 0.12 + 0.4 * (1 - (b.firesAt - now) / (double) Math.max(1, DungeonConfig.beamWarnTicks())), false);
        for (Beam b : fired) blow(sl, b, 1.6 * (1 - (now - b.firesAt) / (double) (DungeonConfig.beamShowTicks() + 1)), true);
        long before = lastTick < 0 ? now - DungeonConfig.hazardTicks() : lastTick;
        lastTick = now;
        strikes.removeIf(s -> {
            if (now < s.lands) return false;
            if (s.kind == Kind.PULSE) return pulse(sl, s, before, now, players);
            land(sl, s, players, creatures);
            changed |= s.kind == Kind.FALL;
            return true;
        });
        beams.removeIf(b -> {
            if (now < b.firesAt()) return false;
            fire(sl, b, players);
            blow(sl, b, 1.6, true);
            fired.add(b);
            return true;
        });
        fired.removeIf(b -> now > b.firesAt() + DungeonConfig.beamShowTicks());
    }

    /** Sparks of the void slipping in over the floor to {@code mid}. */
    private static void drawnIn(ServerLevel sl, Vec3 mid, double reach, int n, double pace) {
        for (int i = 0; i < n; i++) {
            double turn = sl.random.nextDouble() * Math.PI * 2, out = reach * (0.4 + 0.6 * sl.random.nextDouble()), dx = Math.cos(turn) * out, dz = Math.sin(turn) * out;
            // no count: the three offsets are its velocity
            sl.sendParticles(ModWeather.VOID_SPARK.get(), mid.x + dx, mid.y + 0.15, mid.z + dz, 0, -dx * 0.06 * pace, 0.01, -dz * 0.06 * pace, 1);
        }
    }

    /** What a pulse, fall or lift does to the arena before it lands, more of it as it nears. */
    private void warn(ServerLevel sl, Strike s, long now) {
        double f = Math.min(1, (now - s.marked) / (double) Math.max(1, s.lands - s.marked));
        switch (s.kind) {
            case PULSE -> {
                Stir.pull(sl, s.at, 4.5, 0.25 + 0.6 * f, s.at.add(0, 0.6, 0));
                Stir.shake(sl, s.at, 3, 0.2 + 0.6 * f);
                Stir.inhale(sl, s.at.add(0, 0.8, 0), 4, 0.4 + f, s.at.add(0, 0.6, 0));
            }
            case FALL -> {
                double r = DungeonConfig.fallRadius();
                Stir.shake(sl, s.at, r, 0.8 + 1.4 * f);
                var crumbs = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, fallState(kind.fall()));
                // off the block, and lower down where a fighter looks
                for (double y : new double[] {s.hang, Math.min(s.hang, 2.2)})
                    sl.sendParticles(crumbs, s.at.x, s.at.y + y, s.at.z, 4 + (int) (8 * f), r * 0.4, 0.2, r * 0.4, 0.02);
            }
            case LIFT -> {
                double r = DungeonConfig.liftRadius();
                Stir.pull(sl, s.at, r, 0.7 + 1.3 * f, s.at.add(0, 2 + 3 * f, 0));
                for (int i = 0; i < 4 + (int) (8 * f); i++) {
                    double turn = sl.random.nextDouble() * Math.PI * 2, out = r * Math.sqrt(sl.random.nextDouble());
                    sl.sendParticles(ModWeather.VOID_SPARK.get(), s.at.x + Math.cos(turn) * out, s.at.y + 0.1, s.at.z + Math.sin(turn) * out, 0, 0, 0.08 + 0.22 * f, 0, 1);
                }
                if (f > 0.4) sl.sendParticles(ModWeather.BILLOW.get(), s.at.x + (sl.random.nextDouble() - 0.5) * r, s.at.y + 0.2, s.at.z + (sl.random.nextDouble() - 0.5) * r, 0, 0, 1, 0, 0.1 + 0.25 * f);
            }
        }
    }

    /** One tick of a beam's wind: dust along its line, breath welling out of the rim it blows from and creeping farther along it as the {@code power} grows, and, once it has {@code fired}, breath rolling down the whole of it. */
    private static void blow(ServerLevel sl, Beam b, double power, boolean fired) {
        if (power <= 0) return;
        double w = DungeonConfig.beamWidth();
        Stir.gust(sl, b.a, b.b, 0, w, power);
        Vec3 d = b.b.subtract(b.a), way = d.normalize(), side = new Vec3(-way.z, 0, way.x);
        for (int i = 0; i < (fired ? 22 : 5); i++) {
            double far = sl.random.nextDouble() * (fired ? 1 : power), off = (sl.random.nextDouble() * 2 - 1) * w;
            Vec3 q = b.a.add(d.scale(far)).add(side.scale(off));
            // over raised ground, and straight across a trench
            q = new Vec3(q.x, Math.max(q.y, ground(sl, q)), q.z).add(0, 0.3 + sl.random.nextDouble() * (fired ? DungeonConfig.beamHeight() - 0.6 : 0.5), 0);
            double pace = fired ? 0.55 + 0.35 * sl.random.nextDouble() : 0.08 + 0.3 * power;
            sl.sendParticles(i % 3 == 2 ? ModWeather.ABYSS_BREATH.get() : ModWeather.BILLOW.get(), q.x, q.y, q.z, 0, way.x, 0.03, way.z, pace);
        }
    }

    /** Marks the next of the theme's kinds in turn; returns the tick the last of it lands. */
    private long volley(ServerLevel sl, BlockPos core, List<ServerPlayer> players, Floor floor) {
        List<Runnable> kinds = new ArrayList<>();
        long now = sl.getGameTime();
        long[] last = {now};
        if (kind.beams() > 0) kinds.add(() -> {
            int arena = DungeonConfig.arenaRadius();
            for (int i = 0; i < kind.beams(); i++) {
                double ang = sl.random.nextDouble() * Math.PI * 2, off = (sl.random.nextDouble() * 2 - 1) * DungeonConfig.beamOffset() * arena;
                Vec3 c = Vec3.atBottomCenterOf(core).add(-Math.sin(ang) * off, 0, Math.cos(ang) * off);
                Vec3 along = new Vec3(Math.cos(ang), 0, Math.sin(ang)).scale(Math.min(arena, halfLength(off)));
                last[0] = aim(sl, c.subtract(along), c.add(along), DungeonConfig.beamWarnTicks()).firesAt();
            }
        });
        if (kind.pulses() > 0) kinds.add(() -> {
            for (int i = 0; i < kind.pulses(); i++)
                last[0] = mark(sl, Kind.PULSE, Vec3.atBottomCenterOf(core), DungeonConfig.pulseWarnTicks() + i * DungeonConfig.pulseGapTicks()).lands();
        });
        if (kind.falls() > 0) kinds.add(() -> last[0] = scatter(sl, Kind.FALL, kind.falls(), DungeonConfig.fallWarnTicks(), DungeonConfig.fallRadius(), players, floor, now));
        if (kind.lifts() > 0) kinds.add(() -> last[0] = scatter(sl, Kind.LIFT, kind.lifts(), DungeonConfig.liftWarnTicks(), DungeonConfig.liftRadius(), players, floor, now));
        if (kinds.isEmpty()) return now;
        kinds.get(turn++ % kinds.size()).run();
        return last[0];
    }

    /** Marks {@code n} strikes, the first under a fighter and the rest round the fighters, none over another, landing one after the other. */
    private long scatter(ServerLevel sl, Kind k, int n, int warn, double radius, List<ServerPlayer> players, Floor floor, long now) {
        long last = now;
        List<Vec3> taken = new ArrayList<>();
        for (int i = 0; i < n; i++)
            for (int tries = 0; tries < 8; tries++) {
                ServerPlayer p = players.get((i + tries) % players.size());
                double a = sl.random.nextDouble() * Math.PI * 2, r = i < players.size() && tries == 0 ? 0 : radius * (1.5 + sl.random.nextDouble() * 2.5);
                BlockPos at = floor.at(net.minecraft.util.Mth.floor(p.getX() + Math.cos(a) * r), net.minecraft.util.Mth.floor(p.getZ() + Math.sin(a) * r));
                if (at == null) continue;
                Vec3 v = Vec3.atBottomCenterOf(at);
                if (taken.stream().anyMatch(t -> t.distanceTo(v) < radius * 2)) continue;
                taken.add(v);
                last = mark(sl, k, v, warn + (taken.size() - 1) * DungeonConfig.strikeStaggerTicks()).lands();
                break;
            }
        return last;
    }

    /** How big a falling block is, blocks: about what it hits. */
    public static double fallSize() {
        return DungeonConfig.fallRadius() * 1.3;
    }

    /** How far a falling block still is over the floor with {@code left} ticks to go. */
    public static double drop(double left) {
        return 0.04 * left * left + 0.1 * left;
    }

    /** How high over {@code at} a falling block can hang: under the lowest ceiling over it, or {@code fallTicks} of falling up in the open. */
    private static double hang(ServerLevel sl, Vec3 at) {
        double most = drop(DungeonConfig.fallTicks()), size = fallSize();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int up = 2; up < most + size; up++)
            for (int[] c : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                p.set(at.x + c[0], at.y + up, at.z + c[1]);
                if (!sl.getBlockState(p).getCollisionShape(sl, p).isEmpty()) return Math.max(0.5, up - size);
            }
        return most;
    }

    /** Marks a strike of {@code k} at {@code at} that lands {@code warn} ticks from now (game tests place one with this). */
    public Strike mark(ServerLevel sl, Kind k, Vec3 at, int warn) {
        long now = sl.getGameTime();
        Strike s = new Strike(k, at, now, now + Math.max(0, warn), k == Kind.FALL ? hang(sl, at) : 0);
        strikes.add(s);
        changed |= k == Kind.FALL;
        switch (k) {
            case PULSE -> sl.playSound(null, BlockPos.containing(at), ModSounds.HAZARD_ARM.get(), SoundSource.BLOCKS, 1.0F, ModSounds.armPitch(warn));
            case FALL -> sl.playSound(null, BlockPos.containing(at), ModSounds.HAZARD_CRUMBLE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            case LIFT -> sl.playSound(null, BlockPos.containing(at), ModSounds.HAZARD_LIFT.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return s;
    }

    /** A pulse's front has run from where it was at {@code before} to where it is at {@code now}: catches players on the ground it passed. True once it is past the rim. */
    private boolean pulse(ServerLevel sl, Strike s, long before, long now, List<ServerPlayer> players) {
        double from = before < s.lands ? 0 : s.front(before), to = s.front(now), rim = DungeonConfig.islandRadius() + 1.0;
        Stir.burst(sl, s.at, Math.max(0, to - 1.1), Math.min(to + 0.3, rim), 1.2); // the floor heaves as it passes, breath rolling out with it
        for (int i = 0, n = 4 + (int) (to * 1.6); i < n && to < rim; i++) {
            double turn = (i + sl.random.nextDouble()) * Math.PI * 2 / n, cx = Math.cos(turn), cz = Math.sin(turn);
            sl.sendParticles(i % 2 == 0 ? ModWeather.BILLOW.get() : ModWeather.ABYSS_BREATH.get(), s.at.x + cx * to, ground(sl, s.at.add(cx * to, 0, cz * to)) + 0.25, s.at.z + cz * to, 0, cx, 0.02, cz, DungeonConfig.pulseSpeed());
        }
        if (before < s.lands) {
            sl.playSound(null, BlockPos.containing(s.at), ModSounds.HAZARD_SLAM.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            // the wall to jump: as high as it catches, and where it catches
            new Ray(Ray.Kind.WAVE, -1, -1, s.at, s.at.add(rim, 0, 0), (float) DungeonConfig.pulseSpeed(), (float) DungeonConfig.pulseHeight(), (float) to, (int) Math.ceil((rim - to) / DungeonConfig.pulseSpeed()), 4).send(sl);
        }
        java.util.Set<java.util.UUID> hit = caught.computeIfAbsent(s, x -> new java.util.HashSet<>());
        for (ServerPlayer p : players) {
            if (!hazardous(p) || hit.contains(p.getUUID())) continue;
            double dx = p.getX() - s.at.x, dz = p.getZ() - s.at.z, d = Math.hypot(dx, dz);
            if (d < from - 0.3 || d > to + 0.3 || Math.abs(p.getY() - s.at.y) > 5 || !grounded(sl, p, DungeonConfig.pulseHeight())) continue;
            hit.add(p.getUUID());
            p.hurt(io.github.rowena151.endoverhaul.entity.DeathLines.nobodys(sl, "trial_floor"), (float) DungeonConfig.pulseDamage());
            if (d > 0.01) p.push(dx / d * DungeonConfig.pulsePush(), DungeonConfig.pulseToss(), dz / d * DungeonConfig.pulsePush());
            p.hurtMarked = true;
        }
        if (to < rim) return false;
        caught.remove(s);
        return true;
    }

    /** How high the arena's floor lies at {@code q}: the top of the highest full block with air over it, from three over q's own height to four under; q's own when there is none. */
    private static double ground(ServerLevel sl, Vec3 q) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int x = net.minecraft.util.Mth.floor(q.x), y = net.minecraft.util.Mth.floor(q.y), z = net.minecraft.util.Mth.floor(q.z);
        boolean air = sl.getBlockState(m.set(x, y + 3, z)).isAir();
        for (int i = 2; i >= -4; i--) {
            boolean free = sl.getBlockState(m.set(x, y + i, z)).isAir();
            if (air && !free) return y + i + 1;
            air = free;
        }
        return q.y;
    }

    /** Whether there is ground within {@code within} blocks under {@code p}'s feet, however high the arena's floor lies there. */
    private static boolean grounded(ServerLevel sl, ServerPlayer p, double within) {
        return !sl.noCollision(p, p.getBoundingBox().expandTowards(0, -within, 0));
    }

    /** A fall or lift lands on whoever is within its mark. */
    private void land(ServerLevel sl, Strike s, List<ServerPlayer> players, List<net.minecraft.world.entity.Entity> creatures) {
        BlockPos at = BlockPos.containing(s.at);
        double r = s.kind == Kind.FALL ? DungeonConfig.fallRadius() : DungeonConfig.liftRadius();
        List<net.minecraft.world.entity.Entity> in = new ArrayList<>(creatures);
        for (ServerPlayer p : players) if (hazardous(p)) in.add(p);
        in.removeIf(e -> Math.hypot(e.getX() - s.at.x, e.getZ() - s.at.z) > r || Math.abs(e.getY() - s.at.y) > 2.5);
        Stir.burst(sl, s.at, 0, r, s.kind == Kind.FALL ? 1.6 : 1.0);
        if (s.kind == Kind.FALL) {
            sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, fallState(kind.fall())), s.at.x, s.at.y + 0.3, s.at.z, 40, r * 0.5, 0.25, r * 0.5, 0.15);
            sl.playSound(null, at, fallState(kind.fall()).getSoundType(sl, at, null).getBreakSound(), SoundSource.BLOCKS, 1.4F, 0.7F);
            // nobody's doing: with the victim as its own attacker, a player would shrug it off
            var squash = new net.minecraft.world.damagesource.DamageSource(sl.registryAccess().holderOrThrow(net.minecraft.world.damagesource.DamageTypes.FALLING_BLOCK));
            for (var e : in) e.hurt(squash, (float) DungeonConfig.fallDamage());
            return;
        }
        sl.sendParticles(ParticleTypes.GUST, s.at.x, s.at.y + 0.6, s.at.z, 2, 0.3, 0.3, 0.3, 0);
        sl.playSound(null, at, ModSounds.HAZARD_GUST.get(), SoundSource.BLOCKS, 1.1F, 1.0F);
        for (var e : in) {
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(v.x, Math.max(v.y, DungeonConfig.liftSpeed()), v.z);
            e.hasImpulse = true;
            e.hurtMarked = true;
        }
    }

    /** The block of {@code id}, End Stone when there is none by that name. */
    public static net.minecraft.world.level.block.state.BlockState fallState(String id) {
        var rl = net.minecraft.resources.ResourceLocation.tryParse(id);
        return (rl == null ? java.util.Optional.<net.minecraft.world.level.block.Block>empty() : net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(rl))
                .orElse(net.minecraft.world.level.block.Blocks.END_STONE).defaultBlockState();
    }

    /** Half the length of a beam that passes {@code off} blocks from the core: the stretch over the arena's floor. */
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

    /** The beam's gust comes: each player within its width is swept along with it and up a little. */
    public static int fire(ServerLevel sl, Beam b, List<ServerPlayer> players) {
        sl.playSound(null, BlockPos.containing(b.a().add(b.b()).scale(0.5)), ModSounds.HAZARD_GUST.get(), SoundSource.BLOCKS, 1.4F, 1.0F);
        double w = DungeonConfig.beamWidth();
        // whole as it shoves, then thinning away
        int show = DungeonConfig.beamShowTicks(), whole = Math.min(3, show);
        new Ray(Ray.Kind.GUST, -1, -1, b.a(), b.b(), (float) w * 2, (float) DungeonConfig.beamHeight(), 0, whole, show - whole).send(sl);
        int hit = 0;
        for (ServerPlayer p : players) {
            if (!hazardous(p)) continue;
            double[] push = push(b.a().x, b.a().z, b.b().x, b.b().z, p.getX(), p.getZ(), w);
            // as tall as its breath rolls over the ground, and a step down off the floor: a trench two deep is out of the wind
            double up = p.getY() - b.a().y;
            if (push == null || up < -1.1 || up > DungeonConfig.beamHeight() && !grounded(sl, p, DungeonConfig.beamHeight())) continue;
            p.push(push[0] * DungeonConfig.beamPush(), DungeonConfig.beamLift(), push[1] * DungeonConfig.beamPush());
            p.hurtMarked = true;
            hit++;
        }
        return hit;
    }

    /**
     * The unit direction (x, z) a beam from (ax, az) to (bx, bz) sweeps a player at (px, pz): the way it blows; null when
     * the player is farther than {@code width} from its line or past its ends.
     */
    public static double[] push(double ax, double az, double bx, double bz, double px, double pz, double width) {
        double dx = bx - ax, dz = bz - az, len = Math.hypot(dx, dz);
        if (len < 1.0e-4) return null;
        double ux = dx / len, uz = dz / len, along = (px - ax) * ux + (pz - az) * uz, off = (px - ax) * uz - (pz - az) * ux;
        return along < 0 || along > len || Math.abs(off) > width ? null : new double[] {ux, uz};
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
                sl.playSound(null, fx, fy, fz, ModSounds.VOID_SLIP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                sl.sendParticles(ModWeather.VOID_SPARK.get(), fx, fy + 1, fz, 24, 0.3, 0.6, 0.3, 0.05);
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
