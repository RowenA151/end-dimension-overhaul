package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.anim.grip.Grip;
import io.github.rowena151.endoverhaul.anim.grip.Stance;
import javax.annotation.Nullable;

/**
 * Which bones of a kind follow the ground, and how ({@link GroundPose}). It either holds on like a crawler ({@code crawl}) or stands
 * on its legs ({@code stand}).
 *
 * @param joints the bones that bend after the ground, each after the one it hangs from
 * @param ends   how far along Z (px, + behind) each one's middle (crawling) or far end (standing) is from its hinge
 * @param about  how far (blocks) round its middle a crawling part feels for its ground
 * @param limit  the most (degrees) a joint bends
 * @param feel   how far round itself it reads the blocks, at scale 1
 * @param feelers what it feels down the face below with, as it hangs over a brink: left and right
 */
public record GroundRig(@Nullable Grip.Build crawl, @Nullable Stance.Build stand, Leg[] legs, String[] joints, double[] ends, double about, float limit, double feel, String[] feelers) {
    /** How a leg gets its foot to another place. */
    public enum Way {
        /** A knee that hinges on Z and points up, the leg out to the side ({@link io.github.rowena151.endoverhaul.anim.grip.LegSolver}). */
        SPREAD,
        /** Hip and knee ({@link io.github.rowena151.endoverhaul.anim.grip.Limb}). */
        JOINTED,
        /** The same, bending the other way: a foreleg that is an arm. */
        ELBOW,
        /** A soft stump: it turns, and grows longer or shorter. */
        STUMP,
        /** Too short to bend: it moves a little in its socket. */
        SOCKET
    }

    /** One leg, hip first. {@code level}: its last bone is a foot that stays as flat as its clip has it. {@code half}: which half of the feet step together. */
    public record Leg(Way way, String[] bones, boolean level, int half) {}

    private static final String[] NONE = {};

    /** The bones of leg 0 to {@code pairs} - 1 of either side: {@code names} with # for the pair and @ for the side. */
    private static Leg[] legs(Way way, boolean level, int first, int pairs, String left, String right, String... names) {
        Leg[] all = new Leg[pairs * 2];
        for (int i = 0; i < all.length; i++) {
            String[] b = new String[names.length];
            for (int k = 0; k < b.length; k++) b[k] = names[k].replace("#", "" + (first + i / 2)).replace("@", i % 2 == 0 ? left : right);
            all[i] = new Leg(way, b, level, (i / 2 + i % 2) % 2); // one side's first with the other's second
        }
        return all;
    }

    private static Leg[] and(Leg[] a, Leg[] b) {
        Leg[] all = java.util.Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, all, a.length, b.length);
        return all;
    }

    private static String[] of(String names) {
        return names.isEmpty() ? NONE : names.split(" ");
    }

    private static GroundRig crawl(Grip.Build b, Leg[] legs, String joints, double[] ends, double about, float limit, double feel, String feelers) {
        return new GroundRig(b, null, legs, of(joints), ends, about, limit, feel, of(feelers));
    }

    private static GroundRig stand(Stance.Build b, Leg[] legs, String joints, double[] ends, float limit) {
        double feel = Math.max(b.pull(), b.sink()) + Math.max(b.side(), Math.max(b.front(), b.back()));
        for (double e : ends) feel = Math.max(feel, b.front() + Math.abs(e) / 16);
        return new GroundRig(null, b, legs, of(joints), ends, 0, limit, feel, NONE);
    }

    public static final GroundRig HUNTER = crawl(new Grip.Build(0.35, 1.0, 0.42, 0.16), legs(Way.SPREAD, false, 1, 3, "left", "right", "leg_@_#_1", "leg_@_#_2", "leg_@_#_3"),
            "head abdomen", new double[] {-4, 5}, 0.5, 32, 1.9, "");
    public static final GroundRig TWINER = crawl(new Grip.Build(0.16, 0.45, 0.18, 0.07), legs(Way.SPREAD, false, 1, 7, "left", "right", "leg_@_#_1", "leg_@_#_2"),
            "fore_2 fore_1 head tail_1 tail_2 tail_3 tail_4", new double[] {-1, -1, -1.5, 1, 1, 1, 1}, 0.28, 40, 0.9, "");

    /** Plate after plate over the brink, its feelers down the face. */
    public static final GroundRig SCUTTER = crawl(new Grip.Build(0.17, 0.45, 0.14, 0.05, 50, 0.8), legs(Way.SPREAD, false, 0, 3, "l", "r", "leg_#_@", "shin_#_@"),
            "plate_2 plate_1 plate_0 head plate_4 plate_5 plate_6 tail", new double[] {-1.2, -1.2, -1.2, -1.6, 1.2, 1.2, 1.2, 1.6}, 0.38, 34, 1.2, "antenna_l antenna_r");
    public static final GroundRig KNUCKLEBONE = crawl(new Grip.Build(0.2, 0.5, 0.2, 0.07, 32, 0.8), legs(Way.SPREAD, false, 0, 3, "l", "r", "leg_#_@", "shin_#_@"),
            "body head", new double[] {-3.5, -1.5}, 0.36, 26, 1.2, "antenna_l antenna_r");
    public static final GroundRig VAULTER = crawl(new Grip.Build(0.42, 0.9, 0.3, 0.1, 30, 0.8), new Leg[0],
            "seg_f1 seg_f2 seg_f3 head seg_b1 seg_b2 seg_b3 tail", new double[] {-4, -4, -4, -5, 4, 4, 4, 5}, 0.6, 30, 3.1, "feeler_l feeler_r");
    /** On whatever face it lies: only its ends bend. */
    public static final GroundRig RASP = crawl(new Grip.Build(0.15, 0.45, 0.2, 0.05, 180, 0.8), new Leg[0],
            "neck head hips tail_1 tail_2 tail_3 tail_4", new double[] {-1, -2, 2, 2, 2, 2, 2.5}, 0.27, 34, 1.5, "");

    public static final GroundRig SHARDMOLE = stand(new Stance.Build(0.5, 0.4, 0.28, 1, 30, 0.5, 0.55, 0.22, 0.12),
            and(legs(Way.SOCKET, false, 0, 1, "l", "r", "arm_@", "claw_@"), legs(Way.SOCKET, false, 0, 1, "l", "r", "hind_@", "foot_@")),
            "head tail tail_tip", new double[] {-5, 2.5, 2.5}, 34);
    public static final GroundRig TEAR_FROG = stand(new Stance.Build(0.35, 0.35, 0.25, 1, 26, 0.5, 0.55, 0.2, 0.12),
            and(legs(Way.SOCKET, false, 0, 1, "left", "right", "arm_@", "hand_@"), legs(Way.JOINTED, true, 0, 1, "left", "right", "thigh_@", "shin_@", "foot_@")),
            "head", new double[] {-4}, 22);
    public static final GroundRig SHELLLESS = stand(new Stance.Build(0.25, 0.25, 0.25, 1, 20, 0.5, 0.55, 0.2, 0.06),
            and(legs(Way.STUMP, false, 0, 1, "left", "right", "foot_front_@"), legs(Way.STUMP, false, 0, 1, "left", "right", "foot_back_@")), "", new double[0], 0);
    public static final GroundRig SHELLWARD = stand(new Stance.Build(0.42, 0.42, 0.42, 0.8, 14, 0.5, 0.55, 0.3, 0.3),
            and(legs(Way.JOINTED, true, 0, 1, "l", "r", "leg_f@", "shin_f@", "foot_f@"), legs(Way.JOINTED, true, 0, 1, "l", "r", "leg_b@", "shin_b@", "foot_b@")), "", new double[0], 0);
    public static final GroundRig YOKED = stand(new Stance.Build(0.8, 0.8, 0.45, 0.8, 11, 0.8, 1.05, 0.55, 0.5),
            and(legs(Way.ELBOW, true, 0, 1, "left", "right", "upper_arm_@", "forearm_@", "hand_@"), legs(Way.JOINTED, true, 0, 1, "left", "right", "thigh_@", "shin_@", "foot_@")),
            "neck head", new double[] {-6, -8}, 12);
    /** No legs: it slumps ({@link io.github.rowena151.endoverhaul.anim.grip.Sag}); this only tips it a little. */
    public static final GroundRig TEAR_CUBE = stand(new Stance.Build(0.26, 0.26, 0.26, 1, 9, 0.5, 0.55, 0, 0), new Leg[0], "", new double[0], 0);
    public static final GroundRig END_BREWER = stand(new Stance.Build(0.28, 0.3, 0.25, 0.8, 10, 0.4, 0.55, 0.2, 0.06),
            new Leg[] {new Leg(Way.STUMP, of("leg_front_left"), false, 0), new Leg(Way.STUMP, of("leg_front_right"), false, 0), new Leg(Way.STUMP, of("leg_back"), false, 0)}, "", new double[0], 0);
    public static final GroundRig OVERFULL = stand(new Stance.Build(0.45, 0.45, 0.4, 0.8, 10, 0.4, 0.55, 0.25, 0.06), new Leg[] {new Leg(Way.STUMP, of("leg_l leg_l_foot"), false, 0),
            new Leg(Way.STUMP, of("leg_r leg_r_foot"), false, 0), new Leg(Way.STUMP, of("leg_b leg_b_foot"), false, 0)}, "", new double[0], 0);
    public static final GroundRig INGESTOR = stand(new Stance.Build(1, 1, 1, 0.7, 7, 0.8, 1.05, 0.5, 0.2),
            and(legs(Way.STUMP, true, 0, 1, "left", "right", "leg_front_@", "foot_front_@"), legs(Way.STUMP, true, 0, 1, "left", "right", "leg_back_@", "foot_back_@")), "", new double[0], 0);

    /** Every dragon's (they have the same bones), at the Sovereign's size; standing or lying on uneven rock its feet find it. */
    public static final GroundRig DRAGON = stand(new Stance.Build(1.8, 1.6, 0.9, 0.5, 4, 1.2, 1.6, 1, 0.9),
            and(legs(Way.ELBOW, true, 0, 1, "left", "right", "foreleg_upper_@", "foreleg_lower_@", "forefoot_@"),
                    legs(Way.JOINTED, true, 0, 1, "left", "right", "hindleg_upper_@", "hindleg_lower_@", "hindleg_hock_@", "hindfoot_@")), "", new double[0], 0);

    /** On two legs: it leans away from a drop, its feet drawn back onto the edge. {@code leg}: how long they are; {@code pull}: how far back they come, more than half its box. */
    private static GroundRig biped(double leg, double pull, boolean foot) {
        String[] bones = foot ? new String[] {"thigh_@", "shin_@", "foot_@"} : new String[] {"thigh_@", "shin_@"};
        return stand(new Stance.Build(0.3, 0.3, 0.3, -0.14, 5, 1, Math.min(0.62, 0.7 * leg), pull, 0.4 * leg), legs(Way.JOINTED, foot, 0, 1, "left", "right", bones), "", new double[0], 0);
    }

    public static final GroundRig PEELED = biped(1.7, 0.5, false);
    public static final GroundRig TALL = biped(1.56, 0.62, true);
    public static final GroundRig STILLED = biped(0.78, 0.55, true);
    public static final GroundRig WICK = biped(0.68, 0.5, true);
    public static final GroundRig KEEPER = biped(1.0, 0.95, true);
}
