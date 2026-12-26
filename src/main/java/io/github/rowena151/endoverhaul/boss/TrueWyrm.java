package io.github.rowena151.endoverhaul.boss;

import io.github.rowena151.endoverhaul.alive.Manners;
import io.github.rowena151.endoverhaul.anim.Anims;
import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.fx.Stir;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import io.github.rowena151.endoverhaul.registry.ModWeather;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The True Wyrm (docs/25): eighty blocks of the sky's oldest creature, with ground grown on its back and three stars burning
 * in it. It never lands. Everything it does is a way it swims: the head steers and the body goes where the head went
 * ({@link WyrmTrail}), so what one sees coming is what comes. It has to be fought from its own back ({@link WyrmBack}) or in the air beside it.
 */
public class TrueWyrm extends SummonedBoss implements IEntityWithComplexSpawn {
    public static final String MODEL = "true_wyrm";
    /**
     * Its acts. {@code TO_RUSH}: getting into line with somebody; {@code ROAR}: on the line, jaws opening; {@code RUSH}. {@code TO_PASS}, {@code PASS}: slowly by
     * somebody, its back level with their feet. {@code INHALE}, {@code BREATHE}. {@code COIL}: round and round them. {@code CLIMB}, {@code DIVE}. {@code SHAKE}: rolls off
     * whoever is on it. {@code WRITHE}: a star has gone out.
     */
    public static final int TO_RUSH = 2, ROAR = 3, RUSH = 4, TO_PASS = 5, PASS = 6, INHALE = 7, BREATHE = 8, COIL = 9, CLIMB = 10, DIVE = 11, SHAKE = 12, WRITHE = 13;
    /** Ticks of each warning, and of what has a length of its own. */
    public static final int ROARS = 24, INHALES = 28, BREATHES = 56, SHAKE_WARNS = 26, WRITHES = 70, DEATH_TICKS = 150;
    /** How high the middle of its head is over the bottom of its box. */
    static final double HALF = 1.6;
    /** Ticks into its death at which its tail begins to go, and between one link and the next. */
    public static final int FADES = 34, FADE_EACH = 3;

    private static final EntityDataAccessor<Integer> STARS = SynchedEntityData.defineId(TrueWyrm.class, EntityDataSerializers.INT);
    /** Which way its head looks, or nothing: along its body. */
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(TrueWyrm.class, EntityDataSerializers.VECTOR3);
    private static final TicketType<ChunkPos> KEEP = TicketType.create("endoverhaul_true_wyrm", Comparator.comparingLong(ChunkPos::toLong), 60);

    /** Every one there is, this side's and the client's apart: the two of one creature are equal, as their ids are. */
    private static final List<TrueWyrm> HERE = new CopyOnWriteArrayList<>(), SHOWN = new CopyOnWriteArrayList<>();

    public static List<TrueWyrm> all(boolean client) {
        return client ? SHOWN : HERE;
    }

    private final WyrmTrail trail = new WyrmTrail(WyrmRules.LENGTH + 8);
    private final WyrmPart[] parts;
    /** What each star has left, 1 to 0. */
    private final double[] stars = {1, 1, 1};
    /** Which way its body turned at each link in the last tick is read off these. */
    private final float[] yaws = new float[WyrmRules.LINKS + 1], turns = new float[WyrmRules.LINKS + 1];
    private Vec3 dir = new Vec3(0, 0, 1);
    private double speed = 0.5;
    /** Degrees its head is turned off the way it swims, now and a tick ago. */
    private float lookYaw, lookPitch, lookYawO, lookPitchO;
    @Nullable
    private WyrmPart struck;

    // ---- server
    @Nullable
    private Vec3 home, from, along, crystal;
    private int rest = 60, spin = 1, lastAct, lull, ridden, shakeAt, freeAt;
    /** A way round something in its way, kept for a moment. */
    @Nullable
    private Vec3 detour;
    private final Set<UUID> hit = new HashSet<>();
    /** Who is on its back, by the tick they last were, and who has just been thrown. */
    private final Map<UUID, Integer> aboard = new HashMap<>();
    /** Where each fighter last stood on something that is no wyrm, and who the wind has hold of. */
    private final Map<UUID, Vec3> ground = new HashMap<>();
    private final Map<UUID, Integer> borne = new HashMap<>();
    @Nullable
    private DamageSource killedBy;

    public TrueWyrm(EntityType<? extends TrueWyrm> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        noCulling = false;
        List<WyrmPart> all = new ArrayList<>();
        for (int i = 0; i < WyrmRules.LINKS; i++) {
            double at = WyrmRules.middle(i);
            all.add(new WyrmPart(this, i, -1, Math.max(WyrmRules.LINK, WyrmRules.width(at) * 0.95), WyrmRules.height(at)));
        }
        for (int s = 0; s < WyrmRules.STARS.length; s++) all.add(new WyrmPart(this, WyrmRules.STARS[s], s, 1.7, 1.9));
        parts = all.toArray(new WyrmPart[0]);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1); // part ids follow its own, as the dragon's do
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 480).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 96)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 14).add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void measure() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(BossConfig.wyrmHealth());
        getAttribute(Attributes.ARMOR).setBaseValue(BossConfig.wyrmArmor());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BossConfig.rushDamage());
        xpReward = BossConfig.wyrmXp();
    }

    @Override
    protected void registerGoals() {}

    @Override
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.WHITE;
    }

    // ---------------------------------------------------------------- its body

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(STARS, 0xFFFFFF);
        b.define(AIM, new Vector3f());
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public WyrmPart[] getParts() {
        return parts;
    }

    /** The middle of its head. */
    public Vec3 centre() {
        return position().add(0, HALF, 0);
    }

    /** Its body {@code behind} blocks behind its head, as of this tick. */
    public WyrmTrail.Spot spot(double behind) {
        return spot(behind, 1, new WyrmTrail.Spot());
    }

    /** The same for a frame {@code partial} of the way from the last tick to this one. */
    public WyrmTrail.Spot spot(double behind, float partial, WyrmTrail.Spot to) {
        if (trail.isEmpty()) lay();
        return trail.at(behind, 1 - partial, to);
    }

    public void lay() {
        double r = getYRot() * Mth.DEG_TO_RAD;
        dir = new Vec3(-Math.sin(r), 0, Math.cos(r));
        trail.lay(getX(), getY() + HALF, getZ(), dir.x, dir.z);
    }

    /** Degrees its body has rolled about itself {@code behind} blocks back. */
    public double rollAt(double behind) {
        return rollAt(behind, 0);
    }

    public double rollAt(double behind, float ahead) {
        int act = act();
        if (act != SHAKE && act != WRITHE) return 0;
        return WyrmRules.roll((behind - WyrmRules.NECK) / WyrmRules.LINK, actTicks() + ahead - (act == SHAKE ? SHAKE_WARNS : 8));
    }

    /** A place on its back: {@code side} blocks to the right of the middle, turned with it as it rolls; {@code tall}: how tall whoever hangs there is. */
    public Vec3 top(double behind, double side, double tall) {
        return top(behind, side, tall, 1);
    }

    public Vec3 top(double behind, double side, double tall, float partial) {
        WyrmTrail.Spot s = spot(behind, partial, new WyrmTrail.Spot());
        double a = Math.toRadians(rollAt(behind, partial)), c = Math.cos(a), n = Math.sin(a), h = WyrmRules.back(behind);
        double rx = s.rx(), ry = s.ry(), rz = s.rz();
        double ux = s.ux * c + rx * n, uy = s.uy * c + ry * n, uz = s.uz * c + rz * n;
        double qx = rx * c - s.ux * n, qy = ry * c - s.uy * n, qz = rz * c - s.uz * n;
        return new Vec3(s.x + ux * h + qx * side, s.y + uy * h + qy * side + Math.min(0, uy) * tall, s.z + uz * h + qz * side);
    }

    /** How fast, and which way, what is at that place of its body goes. */
    public Vec3 flow(double behind) {
        WyrmTrail.Spot a = spot(behind), b = spot(behind, 0, new WyrmTrail.Spot());
        return new Vec3(a.x - b.x, a.y - b.y, a.z - b.z);
    }

    float turnAt(double behind) {
        int i = Mth.clamp((int) Math.round((behind - WyrmRules.NECK) / WyrmRules.LINK), 0, WyrmRules.LINKS);
        return turns[i];
    }

    /** Whether any of it is within {@code far} blocks of {@code at}, roughly. */
    public boolean reaches(Vec3 at, double far) {
        AABB b = outline;
        return at.x > b.minX - far && at.x < b.maxX + far && at.y > b.minY - far && at.y < b.maxY + far && at.z > b.minZ - far && at.z < b.maxZ + far;
    }

    /** Where {@code at} is beside its body: how far behind its head, how far to its right, how far over its middle. */
    public double[] locate(Vec3 at) {
        WyrmTrail.Spot s = new WyrmTrail.Spot();
        double best = Double.MAX_VALUE, behind = 0;
        for (double b = 0; b <= WyrmRules.LENGTH; b += WyrmRules.LINK / 2) {
            spot(b, 1, s);
            // its back counts, not its middle: of two bends one over the other, whoever is between them is on the lower
            double dx = at.x - s.x, dy = at.y - s.y - 1, dz = at.z - s.z, d = dx * dx + dy * dy + dz * dz;
            if (d < best) {
                best = d;
                behind = b;
            }
        }
        double[] on = under(at, behind);
        // where it twists as it climbs, two places of its back can lie on one line straight up and down: whoever stands on the
        // other one is there (one in the middle of a jump is over the first, however far)
        for (int way = -1; way <= 1 && Math.abs(on[2] - WyrmRules.back(on[0])) > STANDS; way += 2) {
            double[] other = under(at, Mth.clamp(behind + way * TWISTS, 0, WyrmRules.LENGTH));
            if (Math.abs(other[1]) < WyrmRules.LINK && Math.abs(other[2] - WyrmRules.back(other[0])) < STANDS) on = other;
        }
        return on;
    }

    /** How far on from the nearest place {@link #locate} looks for another one, and how near its back somebody's feet are who stands on it. */
    private static final double TWISTS = 1.2, STANDS = 0.05;

    /**
     * So far along its body from {@code behind}, and so far aside, that only a way straight up or down is left between
     * {@code at} and that place: one who jumps stays over it, and one who stands where it climbs or leans does not slide.
     */
    private double[] under(Vec3 at, double behind) {
        WyrmTrail.Spot s = new WyrmTrail.Spot();
        double side = 0, high = 0, go = 0.9, last = 0;
        for (int i = 0; i < 24; i++) {
            spot(behind, 1, s);
            double h = WyrmRules.back(behind), dx = at.x - s.x - s.ux * h, dz = at.z - s.z - s.uz * h, rx = s.rx(), rz = s.rz();
            double by = s.fx * rz - s.fz * rx; // how upright it is there
            if (Math.abs(by) < 0.35) by = by < 0 ? -0.35 : 0.35;
            side = (s.fx * dz - s.fz * dx) / by;
            high = at.y - s.y - s.uy * h - side * s.ry() + h;
            double step = (dx * rz - dz * rx) / by;
            if (Math.abs(step) < 0.005) break;
            if (step * last < 0) go = Math.max(0.1, go * 0.6); // it went past: where its body twists, its back turns away under each step
            last = step;
            double next = Mth.clamp(behind - step * go, 0, WyrmRules.LENGTH);
            if (next == behind) break; // off its nose or its tail
            behind = next;
        }
        return new double[] {behind, side, high};
    }

    private AABB outline = new AABB(0, 0, 0, 0, 0, 0);

    /** Everything of it. */
    public AABB outline() {
        return outline;
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return outline.inflate(4);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double sq) {
        return sq < 256 * 256;
    }

    private void placeParts() {
        WyrmTrail.Spot s = new WyrmTrail.Spot();
        AABB all = getBoundingBox();
        for (WyrmPart p : parts) {
            double at = WyrmRules.middle(p.link);
            p.xo = p.xOld = p.getX();
            p.yo = p.yOld = p.getY();
            p.zo = p.zOld = p.getZ();
            if (p.star < 0) {
                spot(at, 1, s);
                p.setPos(s.x, s.y - p.getBbHeight() / 2, s.z);
            } else {
                Vec3 on = top(at, 0, 0), mid = new Vec3(spot(at, 1, s).x, s.y, s.z);
                Vec3 out = on.subtract(mid).normalize().scale(0.75);
                p.setPos(on.x + out.x, on.y + out.y - p.getBbHeight() / 2, on.z + out.z);
            }
            all = all.minmax(p.getBoundingBox());
        }
        outline = all;
        for (int i = 0; i <= WyrmRules.LINKS; i++) {
            spot(WyrmRules.NECK + i * WyrmRules.LINK, 1, s);
            float yaw = (float) (Mth.atan2(s.fz, s.fx) * Mth.RAD_TO_DEG) - 90;
            turns[i] = Math.abs(s.fy) > 0.9 ? 0 : Mth.wrapDegrees(yaw - yaws[i]);
            yaws[i] = yaw;
        }
    }

    @Override
    public void tick() {
        if (trail.isEmpty()) lay();
        super.tick();
        trail.push(getX(), getY() + HALF, getZ());
        placeParts();
        lookYawO = lookYaw;
        lookPitchO = lookPitch;
        Vector3f aim = entityData.get(AIM);
        float yaw = 0, pitch = 0;
        if (aim.lengthSquared() > 0.1F && !isDeadOrDying()) {
            WyrmTrail.Spot s = spot(0);
            double f = aim.x * s.fx + aim.y * s.fy + aim.z * s.fz, r = aim.x * s.rx() + aim.y * s.ry() + aim.z * s.rz(), u = aim.x * s.ux + aim.y * s.uy + aim.z * s.uz;
            yaw = Mth.clamp((float) (Mth.atan2(r, f) * Mth.RAD_TO_DEG), -75, 75);
            pitch = Mth.clamp((float) (Mth.atan2(u, Math.sqrt(f * f + r * r)) * Mth.RAD_TO_DEG), -50, 50);
        }
        lookYaw += Mth.clamp((yaw - lookYaw) * 0.25F, -6, 6);
        lookPitch += Mth.clamp((pitch - lookPitch) * 0.25F, -5, 5);
    }

    /** Degrees its head is turned to its right, and up, off the way it swims. */
    public float lookYaw(float partial) {
        return Mth.lerp(partial, lookYawO, lookYaw);
    }

    public float lookPitch(float partial) {
        return Mth.lerp(partial, lookPitchO, lookPitch);
    }

    /** Which way its face points. */
    public Vec3 facing() {
        WyrmTrail.Spot s = spot(0);
        double y = lookYaw * Mth.DEG_TO_RAD, p = lookPitch * Mth.DEG_TO_RAD, f = Math.cos(y) * Math.cos(p), r = Math.sin(y) * Math.cos(p), u = Math.sin(p);
        return new Vec3(s.fx * f + s.rx() * r + s.ux * u, s.fy * f + s.ry() * r + s.uy * u, s.fz * f + s.rz() * r + s.uz * u);
    }

    /** Its open mouth. */
    public Vec3 mouth() {
        return centre().add(facing().scale(4.2));
    }

    private void look(@Nullable Vec3 way) {
        Vector3f v = way == null ? new Vector3f() : way.normalize().toVector3f();
        if (!v.equals(entityData.get(AIM), 0.01F)) entityData.set(AIM, v);
    }

    /** What star {@code i} has left, 1 to 0. */
    public float star(int i) {
        return (entityData.get(STARS) >> 8 * i & 0xFF) / 255F;
    }

    public boolean burns(int i) {
        return star(i) > 0;
    }

    public int burning() {
        int n = 0;
        for (int i = 0; i < stars.length; i++) if (burns(i)) n++;
        return n;
    }

    private void syncStars() {
        int v = 0;
        for (int i = 0; i < stars.length; i++) v |= (stars[i] <= 0 ? 0 : Math.max(1, (int) Math.round(stars[i] * 255))) << 8 * i;
        entityData.set(STARS, v);
    }

    @Override
    public void writeSpawnData(@NotNull RegistryFriendlyByteBuf buf) {
        if (trail.isEmpty()) lay();
        float[] way = trail.save(getX(), getY() + HALF, getZ(), 3);
        buf.writeVarInt(way.length);
        for (float v : way) buf.writeFloat(v);
    }

    @Override
    public void readSpawnData(@NotNull RegistryFriendlyByteBuf buf) {
        float[] way = new float[Math.min(6000, buf.readVarInt())];
        for (int i = 0; i < way.length; i++) way[i] = buf.readFloat();
        trail.load(way, getX(), getY() + HALF, getZ());
        placeParts();
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        List<TrueWyrm> all = all(level().isClientSide);
        all.removeIf(w -> w == this || w.level() != level() && w.level().isClientSide);
        all.add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        all(level().isClientSide).removeIf(w -> w == this);
    }

    // ---------------------------------------------------------------- how it swims

    /** It goes where {@link #swim} puts it, and nothing else moves it. */
    @Override
    public void travel(@NotNull Vec3 input) {}

    @Override
    public void push(double x, double y, double z) {}

    @Override
    protected void doPush(@NotNull Entity e) {}

    @Override
    protected void pushEntities() {}

    @Override
    protected boolean solid() {
        return false; // WyrmBack keeps them out of it
    }

    /** One tick toward {@code goal}, turning at most {@code turn} degrees; {@code round}: not into rock. */
    private void swim(ServerLevel sl, Vec3 goal, double want, double turn, boolean round) {
        Vec3 to = goal.subtract(centre());
        Vec3 way = to.lengthSqr() < 1e-4 ? dir : to.normalize();
        if (Math.abs(way.y) > 0.5 && laden()) way = new Vec3(way.x, 0, way.z).lengthSqr() < 1e-4 ? dir : new Vec3(way.x, 0, way.z).normalize().scale(0.87).add(0, Math.signum(way.y) * 0.5, 0); // never so steep that nobody could stay on
        if (round) way = around(sl, way, to.length());
        double a = Math.acos(Mth.clamp(dir.dot(way), -1, 1)), most = Math.toRadians(turn);
        if (a > 1e-4) {
            Vec3 side = way.subtract(dir.scale(dir.dot(way)));
            if (side.lengthSqr() < 1e-6) side = new Vec3(dir.z, 0.2, -dir.x);
            double by = Math.min(a, most);
            dir = dir.scale(Math.cos(by)).add(side.normalize().scale(Math.sin(by))).normalize();
        }
        speed += Mth.clamp(want - speed, -0.045, 0.06);
        Vec3 at = position().add(dir.scale(speed));
        setPos(at.x, at.y, at.z);
        setYRot((float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90);
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
        setXRot((float) -(Math.asin(Mth.clamp(dir.y, -1, 1)) * Mth.RAD_TO_DEG));
    }

    /** Whether {@code at} is something it can't go through: skins hung in the air give way to it. */
    private static boolean rock(ServerLevel sl, BlockPos.MutableBlockPos p, double x, double y, double z) {
        p.set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        if (!sl.isLoaded(p)) return false;
        BlockState s = sl.getBlockState(p);
        return !s.isAir() && !s.is(ModMoult.DRAGON_SLOUGH.get()) && !s.is(ModMoult.SLOUGH_TATTERS.get()) && !s.getCollisionShape(sl, p).isEmpty();
    }

    /** Whether it could swim {@code far} blocks from {@code at} along {@code way} without touching rock. */
    private static boolean free(ServerLevel sl, Vec3 at, Vec3 way, double far) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        Vec3 side = new Vec3(-way.z, 0, way.x);
        side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(way);
        for (double d = 2; d <= far; d += 2.5) {
            Vec3 c = at.add(way.scale(d));
            if (rock(sl, p, c.x, c.y, c.z)) return false;
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3, u = Math.cos(a) * 2.5, v = Math.sin(a) * 2.3;
                if (rock(sl, p, c.x + side.x * u + up.x * v, c.y + side.y * u + up.y * v, c.z + side.z * u + up.z * v)) return false;
            }
        }
        return true;
    }

    private static final double[][] ROUND = {{25, 0}, {-25, 0}, {0, 25}, {0, -25}, {50, 10}, {-50, 10}, {0, 50}, {80, 20}, {-80, 20}, {0, -50}, {0, 80}, {120, 30}, {-120, 30}};

    /** {@code way}, or the nearest way to it that is free. */
    private Vec3 around(ServerLevel sl, Vec3 way, double far) {
        double look = Math.min(22, far + 4);
        if (free(sl, centre(), way, look)) {
            detour = null;
            return way;
        }
        if (detour != null && tickCount % 6 != 0) return detour;
        double yaw = Math.atan2(way.z, way.x), pitch = Math.asin(Mth.clamp(way.y, -1, 1));
        for (double[] r : ROUND) {
            double y = yaw + Math.toRadians(r[0]), p = Mth.clamp(pitch + Math.toRadians(r[1]), -1.45, 1.45);
            Vec3 t = new Vec3(Math.cos(y) * Math.cos(p), Math.sin(p), Math.sin(y) * Math.cos(p));
            if (free(sl, centre(), t, look)) return detour = t;
        }
        return detour = new Vec3(way.x * 0.3, 1, way.z * 0.3).normalize();
    }

    /** Round {@code middle} at {@code r} blocks, at its height. */
    private void round(ServerLevel sl, Vec3 middle, double r, double want, double turn) {
        Vec3 c = centre();
        double a = Math.atan2(c.z - middle.z, c.x - middle.x), now = Math.hypot(c.x - middle.x, c.z - middle.z);
        double ahead = Mth.clamp(9 / r, 0.25, 0.9);
        if (now < r * 0.6) ahead = 0.3;
        // it slithers: a wave in the way it goes, which runs down all of it
        double sway = laden() ? 0.4 : 2.2, wave = Math.sin(tickCount * 0.085) * sway;
        double g = a + spin * ahead;
        swim(sl, new Vec3(middle.x + Math.cos(g) * (r + wave), middle.y, middle.z + Math.sin(g) * (r + wave)), want, turn, true);
    }

    // ---------------------------------------------------------------- being called

    @Override
    protected Vec3 stage() {
        return home == null ? position() : home;
    }

    @Override
    protected boolean tooFar(Entity e) {
        double r = Math.max(110, BossConfig.forgetRange());
        return e.position().distanceToSqr(stage()) > r * r;
    }

    /**
     * It comes up out of the dark below {@code at}, winds itself round whatever stands there and takes {@code light} in its
     * jaws. Null if something would not have it.
     */
    @Nullable
    public static TrueWyrm call(ServerLevel level, Vec3 at, @Nullable EndCrystal light, @Nullable Player by) {
        TrueWyrm w = ModBosses.TRUE_WYRM.get().create(level);
        if (w == null) return null;
        double a = by == null ? 0 : Math.atan2(by.getLookAngle().z, by.getLookAngle().x);
        w.home = at;
        w.crystal = light == null ? at.add(0, 3, 0) : light.position();
        w.moveTo(at.x + Math.cos(a) * 58, Math.max(level.getMinBuildHeight() + 8, at.y - 62), at.z + Math.sin(a) * 58, (float) Math.toDegrees(a) + 90 - 90, 0);
        w.lay();
        w.placeParts();
        if (by != null) w.ground.put(by.getUUID(), by.position());
        w.footing = by == null ? at : by.position();
        level.getChunkSource().addRegionTicket(KEEP, w.chunkPosition(), 3, w.chunkPosition());
        if (!level.addFreshEntity(w)) return null;
        w.arrive();
        return w;
    }

    @Override
    public void arrive() {
        if (home == null) home = position();
        Vec3 stays = footing;
        super.arrive();
        if (stays != null) footing = stays;
        speed = 1;
    }

    private void arriving(ServerLevel sl, int t) {
        if (t == 1) say(ModSounds.TRUE_WYRM_ANSWER, 6, 1);
        if (crystal == null) crystal = home.add(0, 3, 0);
        // up in a widening wind round the place, and in at the light
        double left = crystal.y + 12 - centre().y;
        if (from == null && left > 0 && t < 260) {
            double r = 30;
            Vec3 c = centre();
            double a = Math.atan2(c.z - crystal.z, c.x - crystal.x) + spin * 0.35;
            swim(sl, new Vec3(crystal.x + Math.cos(a) * r, c.y + 6.5, crystal.z + Math.sin(a) * r), 1.25, 4, true);
            look(null);
            return;
        }
        if (from == null) {
            from = centre();
            begin(ARRIVE, null);
            actAt = 0;
        }
        actAt++;
        Vec3 to = crystal.subtract(centre());
        look(to);
        if (to.length() > 5 && actAt < 160) {
            swim(sl, crystal, to.length() < 26 ? 0.8 : 1.1, 5, to.length() > 14);
            if (to.length() < 24 && !gaped) {
                gaped = true;
                triggerAnim(Anims.ACTION, "swallow");
            }
            return;
        }
        sl.getEntitiesOfClass(EndCrystal.class, new AABB(crystal, crystal).inflate(1.5)).forEach(Entity::discard);
        sl.sendParticles(ModWeather.VOID_SPARK.get(), crystal.x, crystal.y + 1, crystal.z, 50, 0.6, 0.8, 0.6, 0.12);
        say(ModSounds.TRUE_WYRM_SWALLOW, 3, 1);
        say(ModSounds.TRUE_WYRM_ROAR, 7, 0.9F);
        from = null;
        rest = 70;
        lull = 60;
        done();
    }

    private int actAt;
    /** {@code again}: it was saved as it arrived, and has to begin that anew. */
    private boolean gaped, again;

    // ---------------------------------------------------------------- the fight

    @Override
    protected void fight(ServerLevel sl) {
        if (again) {
            again = false;
            arrive();
        }
        if (home == null) home = position().add(0, -4, 0);
        if (footing == null) footing = home;
        keep(sl);
        int t = actTicks();
        if (act() == ARRIVE) {
            arriving(sl, t);
            return;
        }
        passengers(sl);
        fallen(sl);
        if (tickCount % 15 == 0 && act() == NONE) choose(sl);
        LivingEntity foe = getTarget();
        boolean alone = foe == null;
        double cruise = BossConfig.wyrmSpeed() * (burning() == 0 ? 1.25 : 1);
        if (act() != NONE && act() != SHAKE && act() != WRITHE && alone) done();
        switch (act()) {
            case TO_RUSH -> toRush(sl, foe, t, cruise);
            case ROAR -> roar(sl, foe, t);
            case RUSH -> rush(sl, foe, t);
            case TO_PASS -> toPass(sl, foe, t, cruise);
            case PASS -> pass(sl, t);
            case INHALE, BREATHE -> breath(sl, foe, t, cruise);
            case COIL -> coil(sl, foe, t);
            case CLIMB -> climb(sl, foe, t);
            case DIVE -> dive(sl, foe, t);
            case SHAKE -> shake(sl, t, cruise);
            case WRITHE -> writhe(sl, t);
            default -> circle(sl, foe, cruise);
        }
    }

    /** Swims round them, looking, until it has made up its mind. */
    private void circle(ServerLevel sl, @Nullable LivingEntity foe, double cruise) {
        Vec3 mid = foe == null ? home.add(0, 8, 0) : home.lerp(foe.position(), 0.75);
        double y = (foe == null ? home.y + 10 : foe.getY() + 1) + 4 * Math.sin(tickCount * 0.012);
        if (laden()) y = Math.max(y, centre().y - 1); // it does not go down with somebody on it for no reason
        double pace = lull > 0 ? cruise * 0.8 : cruise;
        round(sl, new Vec3(mid.x, y, mid.z), foe == null ? 40 : 32, pace, 2.6);
        look(foe == null || foe.distanceToSqr(this) > 60 * 60 ? null : foe.getEyePosition().subtract(centre()));
        if (lull > 0) {
            lull--;
            return;
        }
        if (foe == null || --rest > 0) return;
        if (laden(foe)) return; // it can't get at its own back: it will shake itself
        attack(sl, foe);
    }

    private void attack(ServerLevel sl, LivingEntity foe) {
        List<Integer> could = new ArrayList<>(List.of(TO_RUSH, INHALE, COIL));
        if (burning() <= 1) could.addAll(List.of(CLIMB, CLIMB));
        could.removeIf(a -> a == lastAct);
        int next = could.get(random.nextInt(could.size()));
        begin(sl, next, foe);
    }

    /** The same against whom it is after, for the film. */
    public void take(int next) {
        if (level() instanceof ServerLevel sl && getTarget() != null) begin(sl, next, getTarget());
    }

    /** Begins {@code next} against {@code foe}. Public for tests and the tour. */
    public void begin(ServerLevel sl, int next, LivingEntity foe) {
        lastAct = next;
        hit.clear();
        detour = null;
        if (next == TO_RUSH && !line(sl, foe, 0) || next == CLIMB && !line(sl, foe, 50)) next = INHALE;
        if (next == TO_PASS && !passage(sl, foe)) {
            lull = 60;
            rest = rested();
            done();
            return;
        }
        if (next == INHALE) {
            begin(INHALE, "inhale");
            say(ModSounds.TRUE_WYRM_INHALE, 4, 1);
        } else {
            begin(next, null);
            if (next == COIL) {
                from = foe.position();
                say(ModSounds.TRUE_WYRM_COIL, 4, 1);
            }
        }
    }

    private int rested() {
        return burning() == 0 ? BossConfig.wyrmRest() / 2 : BossConfig.wyrmRest();
    }

    /** A blow is over: it comes by, slowly, before the next. */
    private void after(ServerLevel sl, LivingEntity foe) {
        rest = rested();
        if (foe == null || laden(foe)) done();
        else begin(sl, TO_PASS, foe);
    }

    /** Finds a way in at {@code foe}, {@code down} degrees from above, with nothing in it: {@link #from} there, {@link #along} it. */
    private boolean line(ServerLevel sl, LivingEntity foe, double down) {
        Vec3 at = foe.getBoundingBox().getCenter();
        double here = Math.atan2(getZ() - at.z, getX() - at.x), far = down > 0 ? 34 : 36;
        for (int k = 0; k < 16; k++) {
            double a = here + (k % 2 == 0 ? 1 : -1) * (k + 1) / 2 * Math.PI / 8;
            for (double tilt : down > 0 ? new double[] {down, down + 15} : new double[] {4, 16, 30}) {
                double p = Math.toRadians(tilt);
                Vec3 out = new Vec3(Math.cos(a) * Math.cos(p), Math.sin(p), Math.sin(a) * Math.cos(p));
                Vec3 start = at.add(out.scale(far));
                if (!free(sl, start, out.scale(-1), far - 5)) continue;
                from = start;
                along = out.scale(-1);
                return true;
            }
        }
        return false;
    }

    private void toRush(ServerLevel sl, LivingEntity foe, int t, double cruise) {
        look(foe.getEyePosition().subtract(centre()));
        // the line goes with them, to a point
        Vec3 at = foe.getBoundingBox().getCenter(), start = at.subtract(along.scale(36));
        if (t < 200 && start.distanceTo(from) < 10) from = start;
        swim(sl, from.subtract(along.scale(6)), cruise * 1.5, 4.5, true);
        if (centre().distanceTo(from) > 11 && t < 160) return;
        if (!free(sl, centre(), at.subtract(centre()).normalize(), Math.max(4, at.distanceTo(centre()) - 5))) { // out of line after all
            if (t < 220) begin(sl, line(sl, foe, 0) && random.nextInt(3) > 0 ? TO_RUSH : INHALE, foe);
            else after(sl, foe);
            return;
        }
        begin(ROAR, "roar");
        say(ModSounds.TRUE_WYRM_ROAR, 7, 1);
    }

    private void roar(ServerLevel sl, LivingEntity foe, int t) {
        Vec3 at = foe.getBoundingBox().getCenter();
        swim(sl, at, 0.4, 6, false);
        look(at.subtract(centre()));
        if (t % 4 == 0) Stir.inhale(sl, mouth(), 7, 0.5 + t / (double) ROARS, mouth());
        if (t < ROARS) return;
        begin(RUSH, null);
        say(ModSounds.TRUE_WYRM_RUSH, 6, 1);
        along = at.subtract(centre()).normalize();
        from = at;
    }

    private void rush(ServerLevel sl, LivingEntity foe, int t) {
        if (along == null) along = dir;
        Vec3 at = foe.getBoundingBox().getCenter(), to = at.subtract(centre());
        boolean before = to.dot(along) > 0 && t < 60;
        if (before || from == null) from = centre();
        Vec3 goal = before ? at.add(foe.getDeltaMovement().multiply(4, 0, 4)) : centre().add(along.scale(20)).add(0, 3, 0);
        swim(sl, goal, BossConfig.rushSpeed(), before ? 1.5 : 3, !before);
        look(null);
        bite(sl, 3.1, BossConfig.rushDamage(), 1.5);
        if (before || centre().distanceTo(from) < 16) return;
        after(sl, foe);
    }

    /** Whoever its head runs into, once each. */
    private void bite(ServerLevel sl, double r, double damage, double push) {
        Vec3 at = centre().add(dir.scale(2.2));
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r + 1), this::mayHurt)) {
            AABB b = e.getBoundingBox();
            Vec3 near = new Vec3(Mth.clamp(at.x, b.minX, b.maxX), Mth.clamp(at.y, b.minY, b.maxY), Mth.clamp(at.z, b.minZ, b.maxZ));
            if (near.distanceTo(at) > r || !hit.add(e.getUUID())) continue;
            triggerAnim(Anims.ACTION, "snap");
            say(ModSounds.TRUE_WYRM_SNAP, 3, 1);
            strike(e, damage, new Vec3(dir.x * push, 0.5, dir.z * push));
        }
    }

    /** Finds a straight line by {@code foe}, its back at their feet, as near as rock allows. */
    private boolean passage(ServerLevel sl, LivingEntity foe) {
        double[] sides = {3.2, 4.5, 6, 8, 10, 12.5, 15, 19, 24};
        Vec3 stands = foe.onGround() ? foe.position() : ground.getOrDefault(foe.getUUID(), foe.position()); // not where a blow has just thrown them
        met = stands;
        double here = Math.atan2(getZ() - stands.z, getX() - stands.x);
        double y = stands.y - WyrmRules.back(WyrmRules.middle(8)) - 0.3;
        for (double side : sides) for (int k = 0; k < 16; k++) {
            double a = here + k * Math.PI / 8;
            Vec3 by = new Vec3(stands.x + Math.cos(a) * side, y, stands.z + Math.sin(a) * side);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 way = new Vec3(-Math.sin(a) * s, 0, Math.cos(a) * s);
                Vec3 start = by.subtract(way.scale(26));
                if (start.distanceTo(centre()) > 90 || !free(sl, start, way, 46)) continue;
                from = by;
                along = way;
                return true;
            }
        }
        return false;
    }

    /** Where they stood when it chose its way by them. */
    private Vec3 met = Vec3.ZERO;

    private void toPass(ServerLevel sl, LivingEntity foe, int t, double cruise) {
        if (t % 10 == 9 && t < 200 && foe.onGround() && !laden(foe) && foe.position().distanceToSqr(met) > 9) passage(sl, foe);
        look(foe.getEyePosition().subtract(centre()));
        Vec3 start = from.subtract(along.scale(30));
        double off = centre().distanceTo(start);
        swim(sl, off > 16 ? start.subtract(along.scale(8)) : start.add(along.scale(8)), cruise * (off > 30 ? 1.5 : 1), 4, true);
        if (off < 7 || t > 260) {
            if (t > 260) {
                lull = 40;
                done();
            } else begin(PASS, null);
        }
    }

    private void pass(ServerLevel sl, int t) {
        double done = centre().subtract(from).dot(along);
        LivingEntity foe = getTarget();
        look(foe != null && done < 4 ? foe.getEyePosition().subtract(centre()) : null);
        // back onto the line, then along it
        swim(sl, from.add(along.scale(done + 14)), done > -12 ? 0.42 : 0.7, 3.5, false);
        if (done < 14 && t < 200) return;
        lull = 150; // the rest of it is still going by
        done();
    }

    /** Whether it sees to it that nobody by its side is struck by the wall of it. */
    private void breath(ServerLevel sl, LivingEntity foe, int t, double cruise) {
        Vec3 at = foe.getBoundingBox().getCenter();
        round(sl, new Vec3(at.x, at.y + 5, at.z), 21, act() == INHALE ? cruise * 0.7 : cruise * 0.85, 3.5);
        Vec3 want = at.subtract(centre()).normalize();
        if (act() == INHALE) {
            look(want);
            if (t % 2 == 0) Stir.inhale(sl, mouth(), 12, 0.4 + 0.9 * t / INHALES, mouth());
            if (t < INHALES) return;
            begin(BREATHE, null);
            say(ModSounds.TRUE_WYRM_BLAST, 5, 1);
            aimed = want;
            return;
        }
        // it follows them slower than they can run round it
        double a = Math.acos(Mth.clamp(aimed.dot(want), -1, 1)), by = Math.min(1, Math.toRadians(2.6) / Math.max(1e-4, a));
        aimed = aimed.lerp(want, by).normalize();
        look(aimed);
        Vec3 mouth = mouth();
        double far = 30;
        for (int i = 0; i < 9; i++) {
            Vec3 way = aimed.add(random.nextGaussian() * 0.075, random.nextGaussian() * 0.075, random.nextGaussian() * 0.075).normalize().scale(1.1 + random.nextDouble() * 0.6);
            for (ServerPlayer p : sl.players()) sl.sendParticles(p, i % 3 == 0 ? ModWeather.BILLOW.get() : ModWeather.ABYSS_BREATH.get(), true, mouth.x, mouth.y, mouth.z, 0, way.x, way.y, way.z, 1);
        }
        if (t % 3 == 0) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (double d = 2; d < far; d++) {
                Vec3 c = mouth.add(aimed.scale(d));
                p.set(Mth.floor(c.x), Mth.floor(c.y), Mth.floor(c.z));
                if (sl.getBlockState(p).getCollisionShape(sl, p).isEmpty()) continue;
                Stir.blow(sl, c, 4, 0.9);
                break;
            }
        }
        if (t % 10 == 4) // no sooner: a second blow of the same strength would not be felt
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth.add(aimed.scale(far))).inflate(4), this::mayHurt)) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(mouth);
                double d = to.dot(aimed);
                if (d < 0 || d > far || to.subtract(aimed.scale(d)).length() > 1.4 + d * 0.11 || !hasLineOfSight(e)) continue;
                if (e.hurt(damageSources().source(DamageTypes.DRAGON_BREATH, this), (float) BossConfig.breathDamage())) {
                    e.push(aimed.x * 0.5, 0.12, aimed.z * 0.5);
                    e.hurtMarked = true;
                }
            }
        if (t < BREATHES) return;
        after(sl, foe);
    }

    private Vec3 aimed = new Vec3(0, 0, 1);

    /** Round and round them, closer and closer, and then straight across. */
    private void coil(ServerLevel sl, LivingEntity foe, int t) {
        Vec3 at = foe.position();
        from = from.add(at.subtract(from).scale(0.04));
        double r = Math.max(11.5, 21 - t * 0.09);
        for (; r < 24; r += 2) if (clearRing(sl, new Vec3(from.x, from.y - 1, from.z), r)) break;
        round(sl, new Vec3(from.x, from.y - 1.2, from.z), r, 0.85, 5.5);
        look(foe.getEyePosition().subtract(centre()));
        if (t % 40 == 20) say(ModSounds.TRUE_WYRM_COIL, 3, 1 + t * 0.001F);
        if (t < 190) return;
        rest = 10;
        lastAct = COIL;
        if (!laden(foe) && line(sl, foe, 0)) begin(TO_RUSH, null);
        else after(sl, foe);
    }

    /** Whether there is no rock on the next stretch of a ring. */
    private boolean clearRing(ServerLevel sl, Vec3 mid, double r) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double a = Math.atan2(getZ() - mid.z, getX() - mid.x);
        for (int k = 1; k <= 8; k++) {
            double b = a + spin * k * 0.22;
            for (double e = -2; e <= 2; e += 2) if (rock(sl, p, mid.x + Math.cos(b) * (r + e), mid.y, mid.z + Math.sin(b) * (r + e))) return false;
        }
        return true;
    }

    private void climb(ServerLevel sl, LivingEntity foe, int t) {
        Vec3 at = foe.position();
        Vec3 over = at.subtract(along.scale(40));
        swim(sl, over, 1.15, 4.5, true);
        look(t < 30 ? null : at.subtract(centre()));
        if (centre().distanceTo(over) > 9 && t < 170) return;
        begin(DIVE, "roar");
        say(ModSounds.TRUE_WYRM_DIVE, 8, 1);
        from = null;
    }

    private void dive(ServerLevel sl, LivingEntity foe, int t) {
        Vec3 at = foe.position().add(0, 1.8, 0);
        if (t < ROARS) {
            swim(sl, at, 0.35, 8, false);
            look(at.subtract(centre()));
            return;
        }
        look(null);
        Vec3 c = centre();
        double flat = Math.hypot(at.x - c.x, at.z - c.z), high = c.y - at.y;
        if (from == null) {
            // straight at them, and level just over the ground they stand on
            Vec3 goal = high < 9 ? new Vec3(c.x + dir.x * 14, Math.min(c.y, at.y + 0.6), c.z + dir.z * 14) : at;
            swim(sl, goal, BossConfig.rushSpeed() * 1.15, high < 9 ? 7 : 2, false);
            bite(sl, 3.2, BossConfig.diveDamage(), 1.4);
            if (high > 2.6 && flat > 3 && t < 120) return;
            from = c;
            say(ModSounds.TRUE_WYRM_SNAP, 4, 0.7F);
            Vec3 ground = new Vec3(c.x, at.y - 1.8, c.z);
            Stir.blow(sl, ground, 11, 1.8);
            Stir.burst(sl, ground, 0, 3, 1.2);
            for (LivingEntity e : within(c, BossConfig.diveRadius(), 4)) {
                if (!hit.add(e.getUUID())) continue;
                Vec3 away = e.position().subtract(c).multiply(1, 0, 1).normalize();
                strike(e, BossConfig.diveDamage() * 0.6, new Vec3(away.x * 1.1, 0.7, away.z * 1.1));
            }
            return;
        }
        swim(sl, c.add(dir.x * 20, 7, dir.z * 20), 1.1, 4, true);
        if (c.distanceTo(from) > 22) after(sl, foe);
    }

    // ---- those on its back

    /** Told by {@link WyrmBack}: {@code p} stands on it. */
    void carries(ServerPlayer p) {
        aboard.put(p.getUUID(), tickCount);
    }

    /** Whether anybody is on its back. */
    public boolean laden() {
        return !aboard.isEmpty();
    }

    private boolean laden(LivingEntity e) {
        return aboard.containsKey(e.getUUID());
    }

    private void passengers(ServerLevel sl) {
        aboard.values().removeIf(t -> tickCount - t > 8);
        if (aboard.isEmpty()) {
            ridden = Math.max(0, ridden - 2);
            return;
        }
        ridden++;
        if (ridden < BossConfig.shakesAfter() || tickCount < shakeAt || act() == SHAKE || act() == WRITHE || act() == RUSH || act() == DIVE || act() == ROAR) return;
        begin(SHAKE, "rattle");
        say(ModSounds.TRUE_WYRM_RATTLE, 5, 1);
    }

    private void shake(ServerLevel sl, int t, double cruise) {
        LivingEntity foe = getTarget();
        Vec3 mid = foe == null ? home : home.lerp(foe.position(), 0.75);
        round(sl, new Vec3(mid.x, centre().y + 0.5, mid.z), 32, cruise, 2.4);
        look(null);
        rolling(sl, t - SHAKE_WARNS, true);
        if (t < SHAKE_WARNS + WyrmRules.rollEnds() + 6) return;
        ridden = 0;
        shakeAt = tickCount + 90;
        rest = Math.min(rest, 25);
        done();
    }

    /** What its rolling does to whoever is on it, link by link as it gets to them; {@code rakes}: its scales are up. */
    private void rolling(ServerLevel sl, int t, boolean rakes) {
        if (t == 0) {
            hit.clear();
            say(ModSounds.TRUE_WYRM_ROLL, 5, 1);
        }
        if (t < 0) return;
        for (UUID id : aboard.keySet()) {
            Player p = sl.getPlayerByUUID(id);
            if (p == null || hit.contains(id)) continue;
            double[] at = locate(p.position());
            double roll = rollAt(at[0]);
            if (roll < WyrmBack.LOSES + 20) continue;
            hit.add(id);
            if (p.isShiftKeyDown()) {
                if (rakes) p.hurt(damageSources().mobAttack(this), (float) BossConfig.rakeDamage());
            } else p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90, 0, false, false, true));
        }
    }

    private void writhe(ServerLevel sl, int t) {
        // over itself in the air, screaming
        Vec3 c = centre();
        double a = t * 0.16 * spin;
        Vec3 flat = new Vec3(dir.x, 0, dir.z).normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x);
        swim(sl, c.add(flat.scale(9)).add(side.scale(Math.cos(a) * 7)).add(0, Math.sin(a) * 6 + (c.y < home.y + 14 ? 2 : -1), 0), 1.05, 7, true);
        look(null);
        rolling(sl, t - 8, false);
        if (t < WRITHES) return;
        ridden = 0;
        rest = rested() + 20;
        lull = 50;
        done();
    }

    // ---- those who fall

    /** The wind of it bears up whoever it is fighting and has fallen off the place, and sets them down again where they stood. */
    private void fallen(ServerLevel sl) {
        for (ServerPlayer p : sl.players()) {
            UUID id = p.getUUID();
            if (!canFight(p) || tooFar(p) || p.isPassenger() || p.isShiftKeyDown() && !laden(p)) { // whoever sneaks wants to fall
                borne.remove(id);
                continue;
            }
            boolean on = laden(p);
            if (p.onGround() && !on && Math.abs(p.getY() - home.y) < 60 && !sl.noBlockCollision(p, p.getBoundingBox().move(0, -0.1, 0))) {
                ground.put(id, p.position());
                borne.remove(id);
                if (p == getTarget()) footing = p.position();
            }
            Vec3 back = ground.get(id);
            if (back == null || on || !BossConfig.bearsTheFallen()) continue;
            Integer since = borne.get(id);
            if (since == null) {
                if (p.isFallFlying() || p.getAbilities().flying || p.getDeltaMovement().y > -0.5 && p.fallDistance < 12 || p.getY() > back.y - 26) continue;
                borne.put(id, since = tickCount);
                say(p, ModSounds.TRUE_WYRM_COIL.get(), 1.5F, 1.5F);
            }
            Vec3 to = back.add(0, 1.6, 0).subtract(p.position());
            if (to.y > 0.6) { // up beside the place, never against the bottom of it
                Vec3 out = open(sl, p, back.y + 2.5);
                to = new Vec3(out.x - p.getX(), to.y, out.z - p.getZ());
            }
            boolean there = to.y < 0.6 && Math.hypot(to.x, to.z) < 1.2;
            if (there || p.isFallFlying() || tickCount - since > 300) {
                borne.remove(id);
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, there ? 15 + (int) Math.max(0, -to.y * 12) : 80, 0, false, false, true));
                if (there) {
                    p.setDeltaMovement(0, -0.1, 0);
                    p.hurtMarked = true;
                }
                continue;
            }
            double up = Mth.clamp(to.y * 0.12 + 0.27, -0.45, 1.35), over = 0.12; // 0.27: what they fall meanwhile
            if (to.y > 0.6 && Math.hypot(to.x, to.z) > 1.5) up = Math.min(up, 0.25);
            Vec3 flat = new Vec3(to.x, 0, to.z);
            double pace = Math.min(0.9, flat.length() * over);
            flat = flat.lengthSqr() < 0.01 ? Vec3.ZERO : flat.normalize().scale(pace);
            p.setDeltaMovement(flat.x, Mth.lerp(0.3, p.getDeltaMovement().y, up), flat.z);
            p.hurtMarked = true;
            p.resetFallDistance();
            io.github.rowena151.endoverhaul.lith.LithCarry.keepGrounded(p);
            sl.sendParticles(ModWeather.ABYSS_BREATH.get(), p.getX(), p.getY() - 1, p.getZ(), 6, 0.7, 0.4, 0.7, 0.04);
            if (tickCount % 3 == 0) sl.sendParticles(ModWeather.BILLOW.get(), p.getX(), p.getY() - 1.6, p.getZ(), 1, 0.5, 0.2, 0.5, 0.02);
        }
    }

    /** The nearest place to {@code p} with nothing over it up to {@code y}. */
    private static Vec3 open(ServerLevel sl, Player p, double y) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int r = 0; r <= 42; r += 3)
            for (int k = 0; k < (r == 0 ? 1 : 12); k++) {
                double x = p.getX() + Math.cos(k * Math.PI / 6) * r, z = p.getZ() + Math.sin(k * Math.PI / 6) * r;
                boolean clear = true;
                for (double h = p.getY(); clear && h < y; h++) clear = !rock(sl, at, x + 0.7, h, z) && !rock(sl, at, x - 0.7, h, z) && !rock(sl, at, x, h, z + 0.7) && !rock(sl, at, x, h, z - 0.7);
                if (clear) return new Vec3(x, y, z);
            }
        return p.position();
    }

    private void say(Player at, SoundEvent what, float volume, float pitch) {
        level().playSound(null, at.getX(), at.getY(), at.getZ(), what, getSoundSource(), volume, pitch);
    }

    /** Whom it goes for: one it can get at rather than one on its back, and not always the same. */
    private void choose(ServerLevel sl) {
        List<ServerPlayer> all = sl.getPlayers(p -> canFight(p) && canAttack(p) && !tooFar(p));
        List<ServerPlayer> off = all.stream().filter(p -> !laden(p)).toList();
        if (off.isEmpty()) off = all;
        if (off.isEmpty()) return;
        if (getTarget() instanceof ServerPlayer p && off.contains(p) && (tickCount < freeAt || off.size() == 1)) return;
        freeAt = tickCount + 260;
        setTarget(off.get(random.nextInt(off.size())));
    }

    @Override
    protected boolean spares(LivingEntity e) {
        return e instanceof ServerPlayer p && laden(p) || e instanceof io.github.rowena151.endoverhaul.entity.Wyrm;
    }

    // ---------------------------------------------------------------- blows it takes

    /** A blow on one of its parts. */
    boolean hurt(WyrmPart part, DamageSource source, float amount) {
        struck = part;
        try {
            return hurt(source, amount);
        } finally {
            struck = null;
        }
    }

    @Override
    protected float share(DamageSource source) {
        boolean star = struck != null && struck.star >= 0 && burns(struck.star);
        return (float) WyrmRules.share(star, source.is(DamageTypeTags.IS_PROJECTILE), struck == null, burning(), BossConfig.onStar(), BossConfig.starShot(), BossConfig.onScales(), BossConfig.onHead());
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        WyrmPart at = struck;
        float before = getHealth();
        boolean took = super.hurt(source, amount);
        if (!took || !(level() instanceof ServerLevel sl) || !isAlive()) return took;
        float by = before - getHealth();
        if (at == null || at.star < 0 || stars[at.star] <= 0 || by <= 0) return true;
        // as much more of it for as many as fight it as its health
        double whole = BossConfig.wyrmStar() * getMaxHealth() / Math.max(1, BossConfig.wyrmHealth());
        stars[at.star] = Math.max(0, stars[at.star] - by / whole);
        Vec3 c = at.getBoundingBox().getCenter();
        sl.sendParticles(ModWeather.VOID_SPARK.get(), c.x, c.y, c.z, 10, 0.4, 0.4, 0.4, 0.1);
        syncStars();
        if (stars[at.star] <= 0) dim(sl, c);
        return true;
    }

    /** A star goes out. */
    private void dim(ServerLevel sl, Vec3 at) {
        sl.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        sl.sendParticles(ModWeather.VOID_SPARK.get(), at.x, at.y, at.z, 70, 0.7, 0.7, 0.7, 0.35);
        flakes(sl, at, 30, 1);
        level().playSound(null, at.x, at.y, at.z, ModSounds.TRUE_WYRM_DIM.get(), getSoundSource(), 5, 1);
        say(ModSounds.TRUE_WYRM_WRITHE, 7, 1);
        hit.clear();
        begin(WRITHE, "writhe");
    }

    private static void flakes(ServerLevel sl, Vec3 at, int n, double wide) {
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModMoult.DRAGON_SLOUGH.get().defaultBlockState()), at.x, at.y, at.z, n, wide, wide, wide, 0.1);
    }

    @Override
    public boolean isInvulnerableTo(@NotNull DamageSource source) {
        return source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FLY_INTO_WALL) || source.is(DamageTypes.CRAMMING) || super.isInvulnerableTo(source);
    }

    // ---------------------------------------------------------------- its end

    @Override
    protected int deathTicks() {
        return DEATH_TICKS;
    }

    /** What it leaves, it leaves when it has gone, by whoever fought it. */
    @Override
    protected void dropAllDeathLoot(@NotNull ServerLevel level, @NotNull DamageSource source) {
        if (deathTime < DEATH_TICKS - 2) killedBy = source;
        else super.dropAllDeathLoot(level, source);
    }

    @Override
    protected boolean leavesAtFooting() {
        return true;
    }

    @Override
    protected void dropExperience(@Nullable Entity by) {
        if (level() instanceof ServerLevel sl && footing != null && !wasExperienceConsumed()) ExperienceOrb.award(sl, footing.add(0, 0.5, 0), getExperienceReward(sl, by));
    }

    /** How many links of it are still there. */
    public int linksLeft(float partial) {
        if (!isDeadOrDying()) return WyrmRules.LINKS;
        return Mth.clamp(WyrmRules.LINKS - (int) ((deathTime + partial - FADES) / FADE_EACH), 0, WyrmRules.LINKS);
    }

    /** While anybody fights it the land where it is stays awake, however near they have set their world to end: it would hang there, or never leave a thing. */
    private void keep(ServerLevel sl) {
        if (tickCount % 20 != 0) return;
        if (act() == ARRIVE || isDeadOrDying() || getTarget() != null || struckIn(600)) sl.getChunkSource().addRegionTicket(KEEP, chunkPosition(), 3, chunkPosition());
    }

    /** It turns its face up, slows, and comes apart from the tail on, as a skin does that nobody is in. */
    @Override
    protected void dying(ServerLevel sl, int t) {
        keep(sl);
        if (t == 1) {
            // it was fought from its back: whoever is there is set down where they came from
            for (UUID id : aboard.keySet()) if (ground.containsKey(id)) borne.putIfAbsent(id, tickCount);
            aboard.clear();
            stars[0] = stars[1] = stars[2] = 0;
            syncStars();
            look(null);
        }
        fallen(sl);
        Vec3 c = centre(), flat = new Vec3(dir.x, 0, dir.z);
        flat = flat.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : flat.normalize();
        swim(sl, c.add(flat.scale(10)).add(0, t < 40 ? 8 : 16, 0), Math.max(0.16, 0.6 - t * 0.006), 2, true);
        int left = linksLeft(0);
        if (left < WyrmRules.LINKS && left > 0 && t % 2 == 0) {
            WyrmTrail.Spot s = spot(WyrmRules.middle(left - 1));
            Vec3 at = new Vec3(s.x, s.y, s.z);
            flakes(sl, at, 16, WyrmRules.width(WyrmRules.middle(left - 1)) / 3);
            sl.sendParticles(ModWeather.VOID_SPARK.get(), at.x, at.y, at.z, 5, 0.9, 0.9, 0.9, 0.04);
        }
        if (t == 118 || t == 132) say(ModSounds.TRUE_WYRM_AMBIENT, 4, t == 118 ? 0.9F : 0.7F);
        if (t != DEATH_TICKS - 2) return;
        flakes(sl, c, 60, 1.6);
        sl.sendParticles(ModWeather.VOID_SPARK.get(), c.x, c.y, c.z, 60, 1, 1, 1, 0.2);
        for (UUID id : borne.keySet()) if (sl.getPlayerByUUID(id) instanceof ServerPlayer p) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false, true));
        footing = leaves(footing == null ? stage() : footing);
        deathTime = DEATH_TICKS - 2;
        dropAllDeathLoot(sl, killedBy == null ? damageSources().generic() : killedBy);
        sl.sendParticles(ModWeather.VOID_SPARK.get(), footing.x, footing.y + 1, footing.z, 40, 0.3, 1.6, 0.3, 0.03);
        level().playSound(null, footing.x, footing.y, footing.z, ModSounds.WYRM_STAR_LIFT.get(), getSoundSource(), 1.5F, 0.9F);
    }

    // ---------------------------------------------------------------- animation and voice

    /** No moments of its own beyond what it does about a player (alive/antic): it lives to fight. */
    private final Manners manners = new Manners(this, Map.of());

    @Override
    public Manners manners() {
        return manners;
    }

    private static final RawAnimation SWIM = Anims.loop(MODEL, "swim"), GAPE = Anims.loop(MODEL, "gape"), BREATHING = Anims.loop(MODEL, "breathe"), DEATH = Anims.hold(MODEL, "death");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "base", 6, state -> {
            if (isDeadOrDying()) return state.setAndContinue(DEATH);
            String tour = Anims.tourPose(this);
            if (tour != null) return state.setAndContinue(Anims.loopOrHold(MODEL, tour));
            return state.setAndContinue(switch (act()) {
                case ROAR, RUSH, DIVE -> GAPE;
                case BREATHE -> BREATHING;
                default -> SWIM;
            });
        }));
        controllers.add(Anims.manners(this, MODEL, false, (g, clip) -> !g.isAggressive() && g.act() == NONE, List.of()));
        controllers.add(Anims.fightActions(this, MODEL, "swallow", "roar", "snap", "inhale", "rattle", "writhe"));
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        for (int i = 0; i < stars.length; i++) tag.putDouble("Star" + i, stars[i]);
        if (act() == ARRIVE && crystal != null) {
            tag.putDouble("LightX", crystal.x);
            tag.putDouble("LightY", crystal.y);
            tag.putDouble("LightZ", crystal.z);
        }
        if (home != null) {
            tag.putDouble("HomeX", home.x);
            tag.putDouble("HomeY", home.y);
            tag.putDouble("HomeZ", home.z);
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (int i = 0; i < stars.length; i++) if (tag.contains("Star" + i)) stars[i] = tag.getDouble("Star" + i);
        syncStars();
        if (tag.contains("LightY")) {
            crystal = new Vec3(tag.getDouble("LightX"), tag.getDouble("LightY"), tag.getDouble("LightZ"));
            again = true;
        }
        if (tag.contains("HomeY")) home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
    }

    /** Its wounds close when everybody has gone, and its stars are lit again. */
    @Override
    public void heal(float amount) {
        super.heal(amount);
        if (level().isClientSide || getHealth() < getMaxHealth() || Arrays.stream(stars).allMatch(s -> s >= 1)) return;
        Arrays.fill(stars, 1);
        syncStars();
    }

    @Override
    protected void onBelowWorld() {} // the sky's bottom is nothing to it

    @Override
    protected SoundEvent getAmbientSound() {
        return act() == NONE ? ModSounds.TRUE_WYRM_AMBIENT.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return ModSounds.TRUE_WYRM_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TRUE_WYRM_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 4;
    }
}
