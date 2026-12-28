package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.config.DragonMoodConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What a dragon looks at. The server picks it (one per dragon: {@link #glance}) and the dragon syncs its id; each client
 * turns the dragon's head to it ({@link #turn}), which the life layer spreads down the neck.
 */
public final class Gaze {
    /** The synced id for looking at nothing. */
    public static final int NOTHING = -1;
    /** Degrees off its nose at which it loses sight of something behind it, and (nearer its nose) sees it again. */
    static final float LOSES = 150, FINDS = 125;

    /** Blocks up to a full-sized dragon's head as it stands (its hit boxes lie much lower there). */
    public static final double STANDING = 8.5;

    @Nullable private Entity at;
    private int left;

    /**
     * The next thing to look at, {@code every} ticks after the last call: a while at one thing, then at another. Mostly
     * the nearest player within {@code range}, else some creature near, or nothing.
     */
    @Nullable
    public Entity glance(LivingEntity self, double range, int every) {
        if (at != null && (!at.isAlive() || at.isSpectator() || at.level() != self.level() || at.distanceTo(self) > range * 1.5 + self.getBbWidth())) left = 0;
        if ((left -= every) > 0) return at;
        var random = self.getRandom();
        int lo = DragonMoodConfig.GLANCE_MIN.i(), hi = Math.max(lo, DragonMoodConfig.GLANCE_MAX.i());
        left = lo + random.nextInt(hi - lo + 1);
        Player p = noticed(self, range);
        if (p != null && random.nextDouble() < DragonMoodConfig.GLANCE_PLAYER.get()) return at = p;
        double r = range > 0 ? Math.min(range, DragonMoodConfig.GLANCE_RANGE.get()) : DragonMoodConfig.GLANCE_RANGE.get();
        List<LivingEntity> others = r <= 0 ? List.of() : self.level().getEntitiesOfClass(LivingEntity.class, self.getBoundingBox().inflate(r),
                e -> e != self && !(e instanceof Player) && e.isAlive() && !e.isInvisible() && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand));
        LivingEntity other = others.isEmpty() || random.nextInt(3) == 0 ? null : others.get(random.nextInt(others.size()));
        return at = other != null && self.hasLineOfSight(other) ? other : null;
    }

    /** The nearest player within {@code range} whom {@code self} sees; one who sneaks, only within {@code dragonMood.sneakShare} of it. */
    @Nullable
    public static Player noticed(LivingEntity self, double range) {
        Player best = null;
        double nearest = Double.MAX_VALUE;
        if (range > 0) for (Player p : self.level().players()) {
            double d = p.distanceTo(self), r = p.isShiftKeyDown() ? range * DragonMoodConfig.SNEAK.get() : range;
            if (d > r || d >= nearest || !p.isAlive() || p.isSpectator() || !self.hasLineOfSight(p)) continue;
            best = p;
            nearest = d;
        }
        return best;
    }

    /** Looks at {@code e} from now on, until the next glance is due. */
    @Nullable
    public Entity fix(@Nullable Entity e) {
        at = e;
        left = 0;
        return e;
    }

    /** Degrees its head turns from {@code facing} to look along {@code want} (both yaws); 0 for what is behind it. */
    public static float side(float facing, float want, boolean had) {
        float off = Mth.wrapDegrees(want - facing);
        return Math.abs(off) > (had ? LOSES : FINDS) ? 0 : off;
    }

    /** The yaw and pitch (vanilla's) from {@code from} to {@code to}. */
    static float yaw(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    static float pitch(Vec3 from, Vec3 to) {
        return (float) -(Mth.atan2(to.y - from.y, Math.hypot(to.x - from.x, to.z - from.z)) * Mth.RAD_TO_DEG);
    }

    /**
     * Client, at the end of its tick: turns {@code self}'s head (not its body) to the entity {@code id}. {@code facing}: the
     * yaw its body is drawn at; {@code head}: where its head is. With nothing to look at it looks straight ahead.
     */
    public static void turn(LivingEntity self, int id, float facing, Vec3 head) {
        float[] look = look(self, id, facing, head, Math.abs(Mth.wrapDegrees(self.yHeadRotO - self.yBodyRotO)) > 0.01F);
        self.yHeadRot = self.yBodyRot + look[0];
        self.setXRot(look[1]);
    }

    /** Degrees its head turns to its right and down to look at the entity {@code id} ({@code had}: it already does); the same on both sides. */
    static float[] look(LivingEntity self, int id, float facing, Vec3 head, boolean had) {
        Entity e = id == NOTHING ? null : self.level().getEntity(id);
        if (e == null) return new float[2];
        Vec3 to = e.getEyePosition();
        float off = side(facing, yaw(head, to), had);
        return new float[] {off, off == 0 ? 0 : pitch(head, to)};
    }

    /** A dragon's body keeps to its own heading: a mob's usual control would swing it round after its head. */
    public static BodyRotationControl body(Mob self) {
        return new BodyRotationControl(self) {
            @Override
            public void clientTick() {
                self.yBodyRot = self.getYRot();
            }
        };
    }
}
