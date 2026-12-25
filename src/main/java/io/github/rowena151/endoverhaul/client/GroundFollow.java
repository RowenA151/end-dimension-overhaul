package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.rowena151.endoverhaul.alive.Mind;
import io.github.rowena151.endoverhaul.anim.grip.Grip;
import io.github.rowena151.endoverhaul.anim.grip.Sag;
import io.github.rowena151.endoverhaul.anim.grip.Stance;
import io.github.rowena151.endoverhaul.anim.grip.Surface;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.GeoModel;

/**
 * Makes a walker's body follow the blocks it is really on. One that holds on like a crawler ({@link Grip}) leans round edges and
 * corners, bends its parts after the ground one after another and gives each foot a hold; one that stands on its legs ({@link Stance})
 * tips a little, and puts each foot on the ground under it or draws it back from an edge. It works on whatever its clips and life
 * layer posed, so moods, attacks and antics play on over it. Client only and only for looks: hit boxes and paths are the server's.
 */
public final class GroundFollow<T extends LivingEntity & GeoAnimatable> {
    private static final DataTicket<State> STATE = new DataTicket<>("endoverhaul_ground", State.class);

    /** One creature's footing, kept with its animations. */
    private static final class State {
        final Grip grip;
        final Stance stance;
        final Surface ground = new Surface();
        float age = Float.NaN;
        double dt;
        /** How much of it shows, 0 to 1. */
        double share;
        int read = Integer.MIN_VALUE;
        long at;
        boolean on;
        Sag sag;

        State(GroundRig rig) {
            grip = rig.crawl() == null ? null : new Grip(rig.crawl(), rig.legs().length, rig.joints().length);
            stance = rig.stand() == null ? null : new Stance(rig.stand(), rig.legs().length, rig.joints().length);
        }
    }

    /** Off only while {@link FilmGround} films a creature with nothing but its clips. */
    static volatile boolean shown = true;

    private final GroundRig rig;
    private final GroundPose pose;
    private Predicate<T> climbs = e -> false, headDown = e -> false, still = e -> false, stands = LivingEntity::onGround;
    private Facing<T> facing = (e, partial) -> Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
    private ToDoubleFunction<T> size = BabyLook::size;
    /** Whether the renderer turns a crawler to its lean ({@link #lean}); else its root bone does. */
    private boolean turnsAll;
    private Lies<T> lies;
    private double soft;
    private final Vector3d v = new Vector3d();
    private final Quaterniond q = new Quaterniond();

    /** Where a creature that turns itself to a face is drawn, and how it is turned. */
    public interface Lies<T> {
        Vec3 at(T e, float partial);

        Quaternionf turn(T e, float partial);
    }

    public GroundFollow(GroundRig rig) {
        this.rig = rig;
        pose = new GroundPose(rig);
    }

    /** {@code climbs}: it is on a wall; {@code headDown}: and going down it, its back turned to the wall. Its renderer calls {@link #lean}. */
    public GroundFollow<T> climbing(Predicate<T> climbs, Predicate<T> headDown) {
        this.climbs = climbs;
        this.headDown = headDown;
        turnsAll = true;
        return this;
    }

    /** When it stands on something (by default: when the game says it is on the ground). */
    public GroundFollow<T> standing(Predicate<T> stands) {
        this.stands = stands;
        return this;
    }

    /** Which way its renderer turns it, for one that doesn't go by its body's yaw. */
    public GroundFollow<T> facing(Facing<T> facing) {
        this.facing = facing;
        return this;
    }

    public interface Facing<T> {
        float yaw(T e, float partial);
    }

    /** While this holds its clips have it alone: rolled up, dug in, hanging. */
    public GroundFollow<T> except(Predicate<T> still) {
        this.still = still;
        return this;
    }

    /** How large it is drawn beside its scale attribute (by default: half, for a young one). */
    public GroundFollow<T> sized(ToDoubleFunction<T> size) {
        this.size = size;
        return this;
    }

    public GroundFollow<T> lying(Lies<T> lies) {
        this.lies = lies;
        return this;
    }

    /** A soft body, {@code half} its width from its middle to its side (blocks): it slumps over an edge ({@link #sag}). */
    public GroundFollow<T> soft(double half) {
        soft = half;
        return this;
    }

    /** How a soft one slumps now, or null if it lies flat. */
    @Nullable
    Sag sag(T e, long id) {
        State s = e.getAnimatableInstanceCache().getManagerForId(id).getData(STATE);
        return s != null && s.on && s.sag != null && s.sag.any() ? s.sag : null;
    }

    /** Hooks it on a model: it runs last, over the clips and the life layer. */
    public GroundFollow<T> on(NamedGeoModel<T> model) {
        model.ground((e, id, partial) -> pose(model, e, id, partial));
        return this;
    }

    /** In the world (not on a guide page), near enough to see, and with its own weight on its feet. */
    private boolean near(T e) {
        double range = EndOverhaulConfig.groundFollowRange() * Math.max(1, rig.feel() * scale(e) / 2); // a dragon is seen from farther off
        return shown && range > 0 && !e.isPassenger() && e.level().getEntity(e.getId()) == e
                && Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(e.position()) <= range * range;
    }

    /** For a climber, before it is turned to its yaw: seats and leans it. */
    public void lean(T e, long id, PoseStack stack, float age, float yaw, float partial) {
        if (!near(e)) {
            State s = state(e, id);
            s.on = false;
            s.age = Float.NaN;
            // Its climb clip pitches it up the wall it faces, so without a lean of ours it has to face it.
            if (headDown.test(e)) stack.mulPose(Axis.YP.rotationDegrees(180));
            return;
        }
        State s = begin(e, id, age, partial);
        if (s.dt > 0) grip(e, s, yaw, partial);
        Vector3d o = s.grip.origin();
        double x = Mth.lerp(partial, e.xOld, e.getX()), y = Mth.lerp(partial, e.yOld, e.getY()), z = Mth.lerp(partial, e.zOld, e.getZ()), scale = scale(e);
        stack.translate((o.x - x) / scale, (o.y - y) / scale, (o.z - z) / scale);
        stack.mulPose(new Quaternionf(s.grip.tilt()));
    }

    private double scale(T e) {
        return e.getScale() * size.applyAsDouble(e);
    }

    private void grip(T e, State s, float yaw, float partial) {
        s.grip.body(s.ground, new Grip.Body(Mth.lerp(partial, e.xOld, e.getX()), Mth.lerp(partial, e.yOld, e.getY()), Mth.lerp(partial, e.zOld, e.getZ()), yaw, scale(e),
                (e.getX() - e.xOld) * 20, (e.getY() - e.yOld) * 20, (e.getZ() - e.zOld) * 20, e.onGround(), climbs.test(e)), s.dt);
    }

    private State state(T e, long id) {
        AnimatableManager<T> manager = e.getAnimatableInstanceCache().getManagerForId(id);
        State s = manager.getData(STATE);
        if (s == null) manager.setData(STATE, s = new State(rig));
        return s;
    }

    /** Moves its clock on ({@code dt} 0: drawn again, as for its glow) and reads the ground. */
    private State begin(T e, long id, float age, float partial) {
        State s = state(e, id);
        if (age == s.age && s.on) {
            s.dt = 0;
            return s;
        }
        if (!s.on || !(Math.abs(age - s.age) < 20)) { // new to us, or not seen for a while
            e.getAnimatableInstanceCache().getManagerForId(id).setData(STATE, s = new State(rig));
            s.age = age;
            s.share = turnsAll || !clipsOnly(e) ? 1 : 0;
        }
        s.dt = Math.max(1.0E-9, (age - s.age) / 20);
        s.age = age;
        s.on = true;
        read(e, s, scale(e));
        return s;
    }

    /** When its clips have it to themselves. */
    private boolean clipsOnly(T e) {
        return e.isVehicle() || e.isInWater() || e.isSleeping() || e.getPose() == Mind.DOZING || still.test(e);
    }

    /** Reads the blocks round it: when it has come to another block, and every few ticks in case they changed. */
    private void read(T e, State s, double scale) {
        long at = e.blockPosition().asLong();
        if (at == s.at && e.tickCount - s.read < 4 && e.tickCount >= s.read) return;
        s.at = at;
        s.read = e.tickCount;
        s.ground.clear();
        Level level = e.level();
        // One on its legs needs only the ground, not what stands round it at the height of its head.
        double r = rig.feel() * scale + 0.3, up = rig.stand() == null ? r : rig.stand().step() * scale + 0.1, down = rig.stand() == null ? r : Math.max(rig.stand().step(), rig.stand().brink()) * scale + 0.1;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(e.getX() - r); x <= Mth.floor(e.getX() + r); x++)
            for (int y = Mth.floor(e.getY() - down); y <= Mth.floor(e.getY() + up); y++)
                for (int z = Mth.floor(e.getZ() - r); z <= Mth.floor(e.getZ() + r); z++) {
                    BlockState state = level.getBlockState(q.set(x, y, z));
                    if (state.isAir()) continue;
                    VoxelShape shape = state.getCollisionShape(level, q);
                    if (shape.isEmpty()) continue;
                    if (shape == Shapes.block()) {
                        s.ground.add(x, y, z, x + 1, y + 1, z + 1);
                        continue;
                    }
                    int bx = x, by = y, bz = z;
                    shape.forAllBoxes((x0, y0, z0, x1, y1, z1) -> s.ground.add(bx + x0, by + y0, bz + z0, bx + x1, by + y1, bz + z1));
                }
    }

    /** After its clips and life layer. */
    void pose(GeoModel<T> model, T e, long id, float partial) {
        State s = state(e, id);
        if (!turnsAll) {
            if (!near(e)) {
                s.on = false;
                return;
            }
            s = begin(e, id, e.tickCount + partial, partial);
        } else if (!s.on) return;
        if (!pose.measure(model.getBone("root").orElse(null), b -> model.getBone(b).orElse(null))) return;
        float alive = e.deathTime > 0 ? Math.max(0, 1 - e.deathTime / 5F) : 1;
        if (turnsAll) {
            pose.level();
            pose.crawl(s.grip, s.ground, alive, 0, 0);
            return;
        }
        s.share += ((clipsOnly(e) || e.isDeadOrDying() ? 0 : 1) - s.share) * (1 - Math.exp(-7 * s.dt));
        double share = Math.min(alive, s.share), x = Mth.lerp(partial, e.xOld, e.getX()), y = Mth.lerp(partial, e.yOld, e.getY()), z = Mth.lerp(partial, e.zOld, e.getZ()), scale = scale(e);
        float yaw = facing.yaw(e, partial);
        if (s.stance != null) {
            s.stance.body(s.ground, x, y, z, yaw, scale, stands.test(e), s.dt);
            if (soft > 0) {
                if (s.sag == null) s.sag = new Sag();
                s.sag.update(s.ground, x, y, z, yaw, scale, soft, 0.6 * soft, share > 0.5 && s.stance.contact() > 0.5, s.dt);
            }
            if (share > 0.01) pose.stand(s.stance, s.ground, share);
            return;
        }
        if (lies != null) {
            Vec3 at = lies.at(e, partial);
            s.grip.lie(v.set(at.x, at.y, at.z), q.set(lies.turn(e, partial)), scale, !still.test(e), s.dt);
        } else grip(e, s, yaw, partial);
        if (share <= 0.01) return;
        // Its two feelers tap in turn, and never quite in time.
        float t = (e.tickCount % 24000 + partial) / 20F + (e.getId() & 63) * 0.37F;
        pose.crawl(s.grip, s.ground, share, tap(t), tap(t * 1.13F + 0.4F));
        if (lies == null) pose.lean(s.grip.tilt(), Math.toRadians(180 - yaw), v.set(s.grip.origin()).sub(x, y, z).div(scale), share);
    }

    /** A feeler's reach down, 0 to 1: a few quick taps, then held still a while. */
    private static double tap(float t) {
        double in = t % 2.3;
        return in < 1.25 ? 0.5 + 0.5 * Math.sin(in / 1.25 * 3 * Math.PI * 2 - Math.PI / 2) : 0.35 * Mth.smoothstep(Math.min(1, (in - 1.25) * 4)) * (1 - Mth.smoothstep(Mth.clamp((in - 2.0) * 4, 0, 1)));
    }
}
