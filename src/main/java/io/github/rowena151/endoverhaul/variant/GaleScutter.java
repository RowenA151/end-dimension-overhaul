package io.github.rowena151.endoverhaul.variant;

import io.github.rowena151.endoverhaul.boneshoals.SkyCrabs;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.VariantConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModVariants;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Gale Scutter (2026-12-23): the Scutter of the sky's islets, its side plates grown into sails. Frightened or hurt it rolls up like any
 * Scutter, and the wind takes the ball over the gap to the next islet, those beside it along with it. It never falls hard: it sinks, and
 * blown out over the void it is carried back to the nearest ground. Where there is nothing out of reach to fly to it only rolls up and runs.
 * From a Pith Slingshot it flies straight before it drops ({@code sling/SlungMob}).
 */
public class GaleScutter extends Scutter {
    /** Its flight (server): from where to where, how high over the straight line, and how far along of how many ticks. */
    @Nullable private Vec3 from;
    private Vec3 to = Vec3.ZERO;
    private double arc;
    private int t, ticks, again, falling;

    public GaleScutter(EntityType<? extends GaleScutter> type, Level level) {
        super(type, level);
    }

    /** Carried by the wind (server side). */
    public boolean flying() {
        return from != null;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive() || isNoAi()) return;
        if (again > 0) again--;
        if (flying()) {
            if (t % 2 == 0) sl.sendParticles(ModWeather.WIND_DUST.get(), getX(), getY() + 0.2, getZ(), 3, 0.35, 0.2, 0.35, 0.02);
            return;
        }
        if (isPassenger() || isLeashed() || isInWater()) {
            falling = 0;
            return;
        }
        falling = onGround() ? 0 : falling + 1;
        if (falling > 10 && falling % 10 == 1 && overNothing(sl)) {
            Vec3 land = landing(sl, null, false);
            if (land != null) fly(sl, land);
        } else if (onGround() && again == 0 && (tickCount + getId()) % 5 == 0) {
            LivingEntity by = scarer(sl);
            if (by != null) blowAway(sl, by);
        }
    }

    /** The food in a hand counts for more than its owner. */
    @Override
    protected boolean shies(Player p) {
        return !p.isHolding(this::isFood);
    }

    /** Who frightens it now: a player near it who doesn't sneak, unless it was fed; null for nobody. */
    @Nullable
    private LivingEntity scarer(ServerLevel sl) {
        float r = EndOverhaulConfig.scutterScareRange();
        if (r <= 0 || fedTicks() > 0) return null;
        return sl.getNearestPlayer(getX(), getY(), getZ(), r, e -> e instanceof Player p && !p.isDiscrete() && shies(p) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(p));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && level() instanceof ServerLevel sl && onGround() && !isNoAi() && !flying() && !isPassenger() && !isLeashed())
            blowAway(sl, source.getEntity() instanceof LivingEntity by && by != this ? by : null);
        return hit;
    }

    /** The wind takes it, and those of its kind beside it, to other ground away from {@code by}; false if there is none. Public for tests. */
    public boolean blowAway(ServerLevel sl, @Nullable LivingEntity by) {
        Vec3 land = landing(sl, by, true);
        if (land == null) {
            again = 40; // it looks again in a while: a player who stays near must not make it search all the time
            return false;
        }
        Stir.blow(sl, position(), 1.6, 0.7);
        for (GaleScutter g : sl.getEntitiesOfClass(GaleScutter.class, getBoundingBox().inflate(5, 2, 5), g -> g != this && g.isAlive() && g.onGround() && !g.flying() && !g.isPassenger() && !g.isLeashed() && !g.isNoAi() && g.fedTicks() <= 0)) {
            // every column within three blocks, from a random one on: none is left behind while there is room
            for (int i = 0, first = random.nextInt(49); i < 49 && !g.flying(); i++) {
                int c = (first + i * 17) % 49;
                BlockPos beside = SkyCrabs.floor(sl, Mth.floor(land.x) + c % 7 - 3, Mth.floor(land.z) + c / 7 - 3, (int) land.y - 3);
                if (beside != null && beside.getY() < land.y + 3 && g.clearWay(sl, Vec3.atBottomCenterOf(beside))) g.fly(sl, Vec3.atBottomCenterOf(beside));
            }
        }
        fly(sl, land);
        return true;
    }

    private void fly(ServerLevel sl, Vec3 land) {
        from = position();
        to = land;
        t = 0;
        ticks = flightTicks(from, land);
        arc = arc(from, land);
        curl(ticks + 25);
        float yaw = (float) (Mth.atan2(land.z - getZ(), land.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
        playSound(ModSounds.GALE_SCUTTER_GUST.get(), 1.0F, 0.9F + random.nextFloat() * 0.2F);
    }

    private static int flightTicks(Vec3 a, Vec3 b) {
        return Math.max(12, (int) Math.ceil(a.distanceTo(b) * 1.15 / VariantConfig.GALE_SPEED.get()));
    }

    private static double arc(Vec3 a, Vec3 b) {
        return 1.8 + a.distanceTo(b) * 0.16;
    }

    private static Vec3 along(Vec3 a, Vec3 b, double arc, double s) {
        return a.lerp(b, s).add(0, arc * 4 * s * (1 - s), 0);
    }

    /**
     * Ground the wind could set it down on: away from {@code by} if it can be, with a clear way through the air, and, if {@code gap}, only
     * ground it could not simply walk to; null for none. Never waits for a chunk.
     */
    @Nullable
    private Vec3 landing(ServerLevel sl, @Nullable LivingEntity by, boolean gap) {
        double lo = gap ? VariantConfig.GALE_NEAREST.get() : 1, hi = Math.max(lo, VariantConfig.GALE_FARTHEST.get()) * (gap ? 1 : 1.5), rise = VariantConfig.GALE_RISE.get() * (gap ? 1 : 2);
        double away = by == null ? random.nextDouble() * Math.PI * 2 : Math.atan2(getZ() - by.getZ(), getX() - by.getX());
        // every third column round it: islets are small, and a few guesses would miss most of them
        List<BlockPos> grounds = new ArrayList<>();
        int reach = Mth.ceil(hi), ox = random.nextInt(3), oz = random.nextInt(3);
        for (int dx = ox - reach; dx <= reach; dx += 3)
            for (int dz = oz - reach; dz <= reach; dz += 3) {
                int d2 = dx * dx + dz * dz, x = getBlockX() + dx, z = getBlockZ() + dz;
                if (d2 < lo * lo || d2 > hi * hi) continue;
                int y = SkyCrabs.top(sl, x, z);
                if (y > sl.getMinBuildHeight() && Math.abs(y - getY()) <= rise) grounds.add(new BlockPos(dx, y, dz));
            }
        // straight off first, with some chance in it
        Map<BlockPos, Double> turn = new HashMap<>();
        for (BlockPos p : grounds) turn.put(p, Math.abs(Mth.wrapDegrees((Math.atan2(p.getZ(), p.getX()) - away) * Mth.RAD_TO_DEG)) + random.nextInt(50));
        grounds.sort(Comparator.comparingDouble(turn::get));
        int left = 60;
        for (BlockPos g : grounds) {
            if (left-- == 0) break;
            BlockPos p = SkyCrabs.floor(sl, getBlockX() + g.getX(), getBlockZ() + g.getZ(), sl.getMinBuildHeight());
            if (p == null || Math.abs(p.getY() - getY()) > rise) continue;
            Vec3 land = Vec3.atBottomCenterOf(p);
            if (by != null && land.distanceToSqr(by.position()) < position().distanceToSqr(by.position())) continue;
            if ((!gap || overGap(sl, land)) && clearWay(sl, land)) return land;
        }
        return null;
    }

    /** Whether the ground between here and {@code land} drops away, so nobody follows on foot. */
    private boolean overGap(ServerLevel sl, Vec3 land) {
        double low = Math.min(getY(), land.y) - VariantConfig.GALE_GAP.get();
        int n = (int) Math.ceil(position().distanceTo(land));
        for (int i = 1; i < n; i++) {
            Vec3 p = position().lerp(land, i / (double) n);
            int y = SkyCrabs.top(sl, Mth.floor(p.x), Mth.floor(p.z));
            if (y != Integer.MIN_VALUE && y < low) return true;
        }
        return false;
    }

    private boolean clearWay(ServerLevel sl, Vec3 land) {
        Vec3 a = position();
        double arc = arc(a, land);
        int n = (int) Math.ceil(a.distanceTo(land) * 2);
        for (int i = 1; i <= n; i++) {
            Vec3 p = along(a, land, arc, i / (double) n);
            if (SkyCrabs.top(sl, Mth.floor(p.x), Mth.floor(p.z)) == Integer.MIN_VALUE || !sl.noBlockCollision(this, AABB.ofSize(p.add(0, 0.25, 0), 0.6, 0.4, 0.6))) return false;
        }
        return true;
    }

    private boolean overNothing(ServerLevel sl) {
        int y = SkyCrabs.top(sl, getBlockX(), getBlockZ());
        return y != Integer.MIN_VALUE && y < getY() - 16;
    }

    @Override
    public void travel(Vec3 input) {
        if (level().isClientSide || !flying()) {
            super.travel(input);
            // the sails hold it up
            if (!level().isClientSide && !onGround() && !isInWater() && getDeltaMovement().y < -VariantConfig.GALE_FALL.get())
                setDeltaMovement(getDeltaMovement().x, -VariantConfig.GALE_FALL.get(), getDeltaMovement().z);
            return;
        }
        Vec3 way = along(from, to, arc, Math.min(1, ++t / (double) ticks)).subtract(position());
        if (way.lengthSqr() > 9) { // moved by something else: a piston, a pearl
            down();
            return;
        }
        setDeltaMovement(way);
        move(MoverType.SELF, way);
        resetFallDistance();
        if (t >= ticks || t > 5 && (onGround() || horizontalCollision)) down();
    }

    private void down() {
        from = null;
        again = VariantConfig.GALE_AGAIN.i();
        setDeltaMovement(getDeltaMovement().scale(0.35));
        curl(20); // it rolls out, and looks up
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean startRiding(net.minecraft.world.entity.Entity vehicle, boolean force) {
        from = null;
        return super.startRiding(vehicle, force);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        GaleScutter child = ModVariants.GALE_SCUTTER.get().create(level);
        if (child != null) child.setPersistenceRequired();
        return child;
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(Voice.of(this, sound), volume, pitch);
    }
}
