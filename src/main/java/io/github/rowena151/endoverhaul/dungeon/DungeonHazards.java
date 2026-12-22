package io.github.rowena151.endoverhaul.dungeon;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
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
 * <ul>
 *   <li><b>Blink traps</b>: ringed violet wells on the arena floor. A player who steps on one sets it winding up
 *       ({@code dungeons.blinkWindupTicks}: its ring closes, humming higher); whoever still stands on it then is blinked
 *       away like a chorus fruit (up to {@code dungeons.blinkRange}), often out of the fight or next to a waiting
 *       creature. The trap then goes dark for {@code dungeons.blinkRearmSeconds}.</li>
 *   <li><b>Pushing beams</b>: a lane across the arena lights for {@code dungeons.beamWarnTicks}, chevrons on it running
 *       the way it will shove, then fires: every player within {@code dungeons.beamWidth} of it is shoved away from the
 *       core, toward the rim and the drop past it.</li>
 *   <li><b>Pulses</b>: the core's ring glows, then a low wall of light runs out from it over the floor; whoever has their
 *       feet on the ground as it passes is hurt and knocked outward. Jump it.</li>
 *   <li><b>Falls</b>: a spot by a fighter is marked and a loose block of the arena comes down on it, on players and
 *       creatures alike.</li>
 *   <li><b>Lifts</b>: a marked spot throws whoever stands on it into the air, players and creatures alike.</li>
 * </ul>
 * Beams, pulses, falls and lifts take turns ({@code dungeons.volleyIntervalSeconds}), from the run's second wave on
 * ({@code volleysFromWave}). Kept in memory only (a reload or restart lays fresh traps); runs on the server thread with the core's tick, and is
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

    public enum Kind {
        PULSE, FALL, LIFT
    }

    /** A pulse, fall or lift: its middle on the floor, the tick its mark showed, and the tick it lands (a pulse: leaves the core). */
    public record Strike(Kind kind, Vec3 at, long marked, long lands) {
        /** How far from the core a pulse's front is at {@code now} (under 0 before it leaves). */
        public double front(double now) {
            return now < lands ? -1 : PULSE_START + (now - lands) * DungeonConfig.pulseSpeed();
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
    /** Beams that have fired and are still drawn (firing tick on each). */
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

    /** Pulses, falls and lifts marked or under way. */
    public List<Strike> strikes() {
        return strikes;
    }

    /** The block this arena's falls drop. */
    public String fall() {
        return kind.fall();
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
        net.minecraft.nbt.ListTag ss = new net.minecraft.nbt.ListTag();
        for (Strike s : strikes) {
            net.minecraft.nbt.CompoundTag c = new net.minecraft.nbt.CompoundTag();
            c.putInt("kind", s.kind.ordinal());
            c.putDouble("x", s.at.x);
            c.putDouble("y", s.at.y);
            c.putDouble("z", s.at.z);
            c.putLong("marked", s.marked);
            c.putLong("lands", s.lands);
            ss.add(c);
        }
        tag.put("strikes", ss);
        tag.putString("fall", kind.fall());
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
        strikes.clear();
        kind = new ThemeTable.Hazards(0, 0, 0, 0, 0, tag.getString("fall"));
        for (net.minecraft.nbt.Tag e : tag.getList("strikes", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            net.minecraft.nbt.CompoundTag c = (net.minecraft.nbt.CompoundTag) e;
            strikes.add(new Strike(Kind.values()[Math.floorMod(c.getInt("kind"), Kind.values().length)], new Vec3(c.getDouble("x"), c.getDouble("y"), c.getDouble("z")),
                    c.getLong("marked"), c.getLong("lands")));
        }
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

    /** Lays the traps of {@code h} round {@code core} (blink traps on standing spots; the first volley after one interval). */
    public void lay(ServerLevel sl, BlockPos core, ThemeTable.Hazards h, java.util.function.Supplier<BlockPos> spot) {
        clear();
        kind = h == null ? ThemeTable.Hazards.NONE : h;
        for (int i = 0; i < kind.blinkTraps(); i++) {
            BlockPos p = spot.get();
            if (p.equals(core.above()) || traps.stream().anyMatch(t -> t.at.distSqr(p) < 9)) continue; // not on the core, not in a heap
            traps.add(new Trap(p));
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
        changed = true;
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
            if (now % 10 < DungeonConfig.hazardTicks())
                sl.sendParticles(ModWeather.VOID_SPARK.get(), mid.x, mid.y + 0.1, mid.z, 6, 0.35, 0.05, 0.35, 0.01);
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
        long before = lastTick < 0 ? now - DungeonConfig.hazardTicks() : lastTick;
        lastTick = now;
        strikes.removeIf(s -> {
            if (now < s.lands) return false;
            if (s.kind == Kind.PULSE) return pulse(sl, s, before, now, players);
            land(sl, s, players, creatures);
            return changed = true;
        });
        beams.removeIf(b -> {
            if (now < b.firesAt()) return false;
            fire(sl, core, b, players);
            fired.add(b);
            changed = true;
            return true;
        });
        if (fired.removeIf(b -> now > b.firesAt() + DungeonConfig.beamShowTicks() + 20)) changed = true;
    }

    /** Marks the next of the theme's kinds in turn; returns the tick the last of it lands. */
    private long volley(ServerLevel sl, BlockPos core, List<ServerPlayer> players, Floor floor) {
        List<Runnable> kinds = new ArrayList<>();
        long now = sl.getGameTime();
        long[] last = {now};
        if (kind.beams() > 0) kinds.add(() -> {
            int arena = DungeonConfig.arenaRadius();
            for (int i = 0; i < kind.beams(); i++) {
                double ang = sl.random.nextDouble() * Math.PI, off = (sl.random.nextDouble() * 2 - 1) * DungeonConfig.beamOffset() * arena;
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

    /** Marks a strike of {@code k} at {@code at} that lands {@code warn} ticks from now (game tests place one with this). */
    public Strike mark(ServerLevel sl, Kind k, Vec3 at, int warn) {
        long now = sl.getGameTime();
        Strike s = new Strike(k, at, now, now + Math.max(0, warn));
        strikes.add(s);
        changed = true;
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
        if (before < s.lands) sl.playSound(null, BlockPos.containing(s.at), ModSounds.HAZARD_SLAM.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        java.util.Set<java.util.UUID> hit = caught.computeIfAbsent(s, x -> new java.util.HashSet<>());
        for (ServerPlayer p : players) {
            if (!hazardous(p) || hit.contains(p.getUUID())) continue;
            double dx = p.getX() - s.at.x, dz = p.getZ() - s.at.z, d = Math.hypot(dx, dz), up = p.getY() - s.at.y;
            if (d < from - 0.3 || d > to + 0.3 || up > DungeonConfig.pulseHeight() || up < -1.1) continue;
            hit.add(p.getUUID());
            p.hurt(sl.damageSources().magic(), (float) DungeonConfig.pulseDamage());
            if (d > 0.01) p.push(dx / d * DungeonConfig.pulsePush(), DungeonConfig.pulseToss(), dz / d * DungeonConfig.pulsePush());
            p.hurtMarked = true;
        }
        if (to < rim) return false;
        caught.remove(s);
        return changed = true;
    }

    /** A fall or lift lands on whoever is within its mark. */
    private void land(ServerLevel sl, Strike s, List<ServerPlayer> players, List<net.minecraft.world.entity.Entity> creatures) {
        BlockPos at = BlockPos.containing(s.at);
        double r = s.kind == Kind.FALL ? DungeonConfig.fallRadius() : DungeonConfig.liftRadius();
        List<net.minecraft.world.entity.Entity> in = new ArrayList<>(creatures);
        for (ServerPlayer p : players) if (hazardous(p)) in.add(p);
        in.removeIf(e -> Math.hypot(e.getX() - s.at.x, e.getZ() - s.at.z) > r || Math.abs(e.getY() - s.at.y) > 2.5);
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
        sl.playSound(null, BlockPos.containing(b.a().add(b.b()).scale(0.5)), ModSounds.HAZARD_GUST.get(), SoundSource.BLOCKS, 1.2F, 1.0F);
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
