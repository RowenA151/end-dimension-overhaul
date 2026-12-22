package io.github.rowena151.endoverhaul.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.rowena151.endoverhaul.anim.grip.Grip;
import io.github.rowena151.endoverhaul.anim.grip.LegSolver;
import io.github.rowena151.endoverhaul.anim.grip.Surface;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4d;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.GeoModel;

/**
 * Puts a Crawler on the blocks it is really on ({@link Grip}): its body leans round edges and corners, its head and hind
 * part (or a Chorus Crawler's segments) bend after the ground, and where the ground is uneven each foot steps to a hold of its own. It
 * works on whatever its clips posed, so attacks and moods play on over it. Client only and only for looks: hit boxes,
 * paths and climbing are the server's.
 */
public final class CrawlerGrip<T extends LivingEntity & GeoAnimatable> {
    /** The bones of one kind. {@code joints}: bent after the ground, each after the one it hangs from; {@code ends}: how far along Z (px, + behind) each one's middle is from its hinge. */
    public record Rig(Grip.Build build, int pairs, int parts, String[] joints, double[] ends, double about, float limit, double feel) {}

    public static final Rig HUNTER = new Rig(new Grip.Build(0.35, 1.0, 0.42, 0.16), 3, 3, new String[] {"head", "abdomen"}, new double[] {-4, 5}, 0.5, 32, 1.9);
    public static final Rig TWINER = new Rig(new Grip.Build(0.16, 0.45, 0.18, 0.07), 7, 2, new String[] {"fore_2", "fore_1", "head", "tail_1", "tail_2", "tail_3", "tail_4"},
            new double[] {-1, -1, -1.5, 1, 1, 1, 1}, 0.28, 40, 0.9);

    private static final DataTicket<State> STATE = new DataTicket<>("endoverhaul_grip", State.class);

    /** One creature's hold, kept with its animations. */
    private static final class State {
        final Grip grip;
        final Surface ground = new Surface();
        float age = Float.NaN;
        double dt;
        int read = Integer.MIN_VALUE;
        long at;
        boolean on;

        State(Rig rig) {
            grip = new Grip(rig.build(), rig.pairs() * 2, rig.joints().length);
        }
    }

    private final Rig rig;
    private final Predicate<T> climbs, headDown;
    private final int legs;
    private final Vector3d[] rest, hips, restNow, hipsNow, clip, tips;
    private final int[] group;
    /** Each leg's bones, hip first: left and right of the front pair, then of the next. */
    private final String[][] names;
    private double legLength;
    /** The model these were measured on (a resource reload bakes another). */
    private GeoBone measured;

    private final LegSolver solver = new LegSolver();
    private final Matrix4d m = new Matrix4d(), inverse = new Matrix4d();
    private final Vector3d a = new Vector3d(), b = new Vector3d(), pole = new Vector3d();
    private final Quaterniond was = new Quaterniond();
    private final Vector3d euler = new Vector3d();

    /** {@code climbs}: it is on a wall; {@code headDown}: and going down it, its back turned to the wall. */
    public CrawlerGrip(Rig rig, Predicate<T> climbs, Predicate<T> headDown) {
        this.headDown = headDown;
        this.rig = rig;
        this.climbs = climbs;
        legs = rig.pairs() * 2;
        rest = points(legs);
        hips = points(legs);
        restNow = points(legs);
        hipsNow = points(legs);
        clip = points(legs);
        tips = points(legs);
        names = new String[legs][rig.parts()];
        for (int i = 0; i < legs; i++)
            for (int p = 0; p < rig.parts(); p++) names[i][p] = "leg_" + (i % 2 == 0 ? "left_" : "right_") + (i / 2 + 1) + "_" + (p + 1);
        group = new int[legs];
        for (int i = 0; i < legs; i++) group[i] = (i / 2 + i % 2) % 2; // one side's first with the other's second
    }

    private static Vector3d[] points(int n) {
        Vector3d[] v = new Vector3d[n];
        for (int i = 0; i < n; i++) v[i] = new Vector3d();
        return v;
    }

    /** Before the creature is turned to its yaw: seats and leans it. {@code scale}: how large it is drawn, all told. */
    public void lean(T e, long id, PoseStack pose, float age, float yaw, float partial, float scale) {
        State s = state(e, id);
        // Only in the world (not on a guide page), and near enough to see.
        double range = EndOverhaulConfig.crawlerGripRange();
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (range <= 0 || e.isPassenger() || e.level().getEntity(e.getId()) != e || eye.distanceToSqr(e.position()) > range * range) {
            s.on = false;
            s.age = Float.NaN;
            // Its climb clip pitches it up the wall it faces, so without a lean of ours it has to face it.
            if (headDown.test(e)) pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180));
            return;
        }
        double x = Mth.lerp(partial, e.xOld, e.getX()), y = Mth.lerp(partial, e.yOld, e.getY()), z = Mth.lerp(partial, e.zOld, e.getZ());
        if (age != s.age || !s.on) {
            if (!s.on || !(Math.abs(age - s.age) < 20)) { // new to us, or not seen for a while
                AnimatableManager<T> manager = e.getAnimatableInstanceCache().getManagerForId(id);
                manager.setData(STATE, s = new State(rig));
                s.age = age;
            }
            s.dt = Math.max(0, age - s.age) / 20;
            s.age = age;
            s.on = true;
            read(e, s, scale);
            s.grip.body(s.ground, new Grip.Body(x, y, z, yaw, scale, (e.getX() - e.xOld) * 20, (e.getY() - e.yOld) * 20, (e.getZ() - e.zOld) * 20,
                    e.onGround(), climbs.test(e)), s.dt);
        } else s.dt = 0; // drawn again (its glow)
        Vector3d o = s.grip.origin();
        pose.translate((o.x - x) / scale, (o.y - y) / scale, (o.z - z) / scale);
        pose.mulPose(new Quaternionf(s.grip.tilt()));
    }

    private State state(T e, long id) {
        AnimatableManager<T> manager = e.getAnimatableInstanceCache().getManagerForId(id);
        State s = manager.getData(STATE);
        if (s == null) manager.setData(STATE, s = new State(rig));
        return s;
    }

    /** Reads the blocks round it: when it has come to another block, and every few ticks in case they changed. */
    private void read(T e, State s, float scale) {
        long at = e.blockPosition().asLong();
        if (at == s.at && e.tickCount - s.read < 4 && e.tickCount >= s.read) return;
        s.at = at;
        s.read = e.tickCount;
        s.ground.clear();
        Level level = e.level();
        double r = rig.feel() * scale + 0.3;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(e.getX() - r); x <= Mth.floor(e.getX() + r); x++)
            for (int y = Mth.floor(e.getY() - r); y <= Mth.floor(e.getY() + r); y++)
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

    /** After its clips and life layer: bends its body after the ground and puts its feet on it. */
    public void pose(GeoModel<T> model, T e, long id) {
        State s = state(e, id);
        if (!s.on) return;
        Optional<GeoBone> root = model.getBone("root");
        if (root.isEmpty() || !measure(model, root.get())) return;
        level(root.get());
        float alive = e.deathTime > 0 ? Math.max(0, 1 - e.deathTime / 5F) : 1;

        // The body's parts, each hinge's bend carried on to what hangs from it. (As the model is made: its clips' own sway would trip the feet.)
        Matrix4d[] bent = new Matrix4d[rig.joints().length];
        double[] total = new double[bent.length];
        for (int j = 0; j < bent.length; j++) {
            GeoBone bone = model.getBone(rig.joints()[j]).orElse(null);
            if (bone == null) return;
            int on = joint(bone.getParent());
            Matrix4d hinge = on < 0 ? new Matrix4d() : new Matrix4d(bent[on]);
            double px = bone.getPivotX() / 16, py = bone.getPivotY() / 16, pz = bone.getPivotZ() / 16;
            double before = on < 0 ? 0 : total[on];
            hinge.transformPosition(a.set(px, py, pz + rig.ends()[j] / 16));
            double angle = s.grip.bend(j, s.ground, a, rig.about(), before, Math.toRadians(rig.limit())) * alive;
            total[j] = before + angle;
            bent[j] = hinge.translate(px, py, pz).rotateX(-angle).translate(-px, -py, -pz);
            if (Math.abs(angle) > 1.0E-4) {
                bone.setRotX((float) (bone.getRotX() - angle));
                bone.resetStateChanges();
            }
        }

        for (int i = 0; i < legs; i++) {
            GeoBone last = bone(model, i, rig.parts());
            int on = joint(bone(model, i, 1).getParent());
            restNow[i].set(rest[i]);
            hipsNow[i].set(hips[i]);
            if (on >= 0) {
                bent[on].transformPosition(restNow[i]);
                bent[on].transformPosition(hipsNow[i]);
            }
            chain(last, m.identity(), false).transformPosition(clip[i].set(tips[i]));
        }
        s.grip.feet(s.ground, restNow, hipsNow, clip, group, legLength);
        double w = s.grip.rough() * alive;
        if (w < 0.01) return;
        for (int i = 0; i < legs; i++) {
            // A foot its clip lifts high (a strike, a threat, grooming) is the clip's.
            double lifted = Mth.clamp((clip[i].y - restNow[i].y) * 16 - 4, 0, 3) / 3;
            double k = w * (1 - lifted * lifted * (3 - 2 * lifted));
            if (k > 0.01) reach(model, i, s.grip.foot(i, a), k);
        }
    }

    /** The clips that climb turn the whole model up the wall: the lean does that here, so that turn goes. */
    private static void level(GeoBone root) {
        if (root.getRotX() == 0) return;
        float share = Math.min(1, Math.abs(root.getRotX()) / (80 * Mth.DEG_TO_RAD));
        root.setRotX(0);
        root.updatePosition(root.getPosX(), root.getPosY() * (1 - share), root.getPosZ() * (1 - share));
        root.resetStateChanges();
    }

    /** Turns leg {@code i}'s hip and knee so its foot is at {@code foot} (on the model), {@code k} of the way from its clip. */
    private void reach(GeoModel<T> model, int i, Vector3d foot, double k) {
        GeoBone hip = bone(model, i, 1), knee = bone(model, i, 2);
        chain(hip.getParent(), m.identity(), false);
        double hx = hip.getPivotX() / 16, hy = hip.getPivotY() / 16, hz = hip.getPivotZ() / 16;
        m.invertAffine(inverse).transformPosition(foot).sub(hx, hy, hz);
        // The knee and what is past it, as the clip has the ankle.
        double thigh = (knee.getPivotX() - hip.getPivotX()) / 16;
        b.set(tips[i]);
        if (rig.parts() > 2) local(bone(model, i, 3), m.identity(), false).transformPosition(b);
        b.sub(knee.getPivotX() / 16, knee.getPivotY() / 16, knee.getPivotZ() / 16);
        pole.set(rest[i]).sub(hips[i]).setComponent(1, 0);
        pole.normalize(0.5).add(0, 1, 0);
        solver.solve(thigh, b.x, b.y, foot, pole);
        was.identity().rotateZYX(hip.getRotZ(), hip.getRotY(), hip.getRotX());
        was.slerp(solver.hip, k).getEulerAnglesZYX(euler);
        hip.updateRotation((float) euler.x, (float) euler.y, (float) euler.z);
        hip.resetStateChanges();
        knee.setRotZ((float) Mth.lerp(k, knee.getRotZ(), LegSolver.near(solver.knee, knee.getRotZ())));
        knee.resetStateChanges();
    }

    private int joint(GeoBone bone) {
        for (GeoBone b = bone; b != null; b = b.getParent())
            for (int j = 0; j < rig.joints().length; j++) if (rig.joints()[j].equals(b.getName())) return j;
        return -1;
    }

    private GeoBone bone(GeoModel<T> model, int leg, int part) {
        return model.getBone(names[leg][part - 1]).orElseThrow();
    }

    /** Measures the legs as the model is made: where each hip is and each foot stands. False if this model has no such legs. */
    private boolean measure(GeoModel<T> model, GeoBone root) {
        if (measured == root) return true;
        for (String[] leg : names) for (String part : leg) if (model.getBone(part).isEmpty()) return false;
        for (int i = 0; i < legs; i++) {
            GeoBone hip = bone(model, i, 1), last = bone(model, i, rig.parts());
            tip(last, tips[i]);
            hips[i].set(hip.getPivotX() / 16, hip.getPivotY() / 16, hip.getPivotZ() / 16);
            chain(last, m.identity(), true).transformPosition(rest[i].set(tips[i]));
            rest[i].y = 0; // flat on the ground, where its clips stand
            legLength = Math.abs(tips[i].x - hips[i].x);
        }
        measured = root;
        return true;
    }

    /** The far end of a leg's last part (its first cube), as it is made. */
    private static void tip(GeoBone bone, Vector3d to) {
        double px = bone.getPivotX() / 16, far = -1;
        for (GeoQuad quad : bone.getCubes().getFirst().quads()) {
            if (quad == null) continue;
            for (GeoVertex v : quad.vertices()) {
                Vector3f p = v.position();
                if (Math.abs(p.x() - px) <= far) continue;
                far = Math.abs(p.x() - px);
                to.set(p.x(), bone.getPivotY() / 16, bone.getPivotZ() / 16);
            }
        }
    }

    /** {@code bone}'s place on the model after {@code to}, with every bone it hangs from: posed as now, or as made. */
    private static Matrix4d chain(GeoBone bone, Matrix4d to, boolean made) {
        List<GeoBone> up = new ArrayList<>(8);
        for (GeoBone b = bone; b != null; b = b.getParent()) up.add(b);
        for (int i = up.size() - 1; i >= 0; i--) local(up.get(i), to, made);
        return to;
    }

    /** One bone's own turn, as GeckoLib draws it (RenderUtil.prepMatrixForBone), in blocks. */
    private static Matrix4d local(GeoBone b, Matrix4d to, boolean made) {
        double px = b.getPivotX() / 16, py = b.getPivotY() / 16, pz = b.getPivotZ() / 16;
        if (made) {
            var s = b.getInitialSnapshot();
            return to.translate(px, py, pz).rotateZYX(s.getRotZ(), s.getRotY(), s.getRotX()).translate(-px, -py, -pz);
        }
        return to.translate(-b.getPosX() / 16 + px, b.getPosY() / 16 + py, b.getPosZ() / 16 + pz).rotateZYX(b.getRotZ(), b.getRotY(), b.getRotX())
                .scale(b.getScaleX(), b.getScaleY(), b.getScaleZ()).translate(-px, -py, -pz);
    }
}
