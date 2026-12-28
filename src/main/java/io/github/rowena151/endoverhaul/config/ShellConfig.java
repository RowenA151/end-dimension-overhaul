package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** What is made of Shulker Shells: the Shell Lift and Shulker Bullets for a slingshot (Rowen 2026-12-28). STARTUP, under {@code shells}. */
public final class ShellConfig {
    private ShellConfig() {}

    private static ModConfigSpec.IntValue LIFT_TICKS, LIFT_LEVEL, LIFT_CHECK, BULLET_TICKS, BULLET_LEVEL, BULLET_LIFE;
    private static ModConfigSpec.DoubleValue BULLET_SPEED, BULLET_DAMAGE, BULLET_RANGE, BULLET_CONE, BULLET_PEACE, BULLET_TURN;

    static void define(ModConfigSpec.Builder b) {
        b.comment("The Shell Lift, and Shulker Bullets shot from a slingshot.").push("shells");
        LIFT_TICKS = b.comment("Ticks of Levitation a Shell Lift gives on a redstone signal of 15; a weaker signal gives its share of them.").defineInRange("liftTicks", 90, 1, 72000);
        LIFT_LEVEL = b.comment("Level of that Levitation (each is nearly a block a second).").defineInRange("liftLevel", 2, 1, 100);
        LIFT_CHECK = b.comment("Ticks between two looks of an open Shell Lift for somebody on it.").defineInRange("liftCheckTicks", 2, 1, 200);
        BULLET_SPEED = b.comment("Speed of a Shulker Bullet at full draw, blocks a tick (flint: slingshot.speed).").defineInRange("bulletSpeed", 0.9, 0.1, 10.0);
        BULLET_DAMAGE = b.comment("Damage of one at full draw (a Shulker's own: 4).").defineInRange("bulletDamage", 2.0, 0.0, 1000.0);
        BULLET_TICKS = b.comment("Ticks of Levitation it gives (a Shulker's own: 200). Never to a boss or a dragon (entity tag slingshot_leaves_alone).").defineInRange("bulletLiftTicks", 80, 0, 72000);
        BULLET_LEVEL = b.comment("Level of that Levitation.").defineInRange("bulletLiftLevel", 2, 1, 100);
        BULLET_RANGE = b.comment("Blocks from it to the farthest creature it goes after (0: it flies straight).").defineInRange("bulletSeekRange", 24.0, 0.0, 128.0);
        BULLET_CONE = b.comment("Degrees off its way a creature may be for it to go after it.").defineInRange("bulletSeekAngle", 35.0, 0.0, 180.0);
        BULLET_PEACE = b.comment("The same for a creature that is no monster and has no quarrel with who shot it: only one aimed straight at.").defineInRange("bulletPeacefulAngle", 4.0, 0.0, 180.0);
        BULLET_TURN = b.comment("Degrees it can turn in a tick.").defineInRange("bulletTurn", 14.0, 0.0, 180.0);
        BULLET_LIFE = b.comment("Ticks it flies before it goes out.").defineInRange("bulletLife", 100, 1, 72000);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int liftTicks() { return get(LIFT_TICKS, 90); }
    public static int liftLevel() { return get(LIFT_LEVEL, 2); }
    public static int liftCheckTicks() { return get(LIFT_CHECK, 2); }
    public static double bulletSpeed() { return get(BULLET_SPEED, 0.9); }
    public static double bulletDamage() { return get(BULLET_DAMAGE, 2.0); }
    public static int bulletLiftTicks() { return get(BULLET_TICKS, 80); }
    public static int bulletLiftLevel() { return get(BULLET_LEVEL, 2); }
    public static double bulletSeekRange() { return get(BULLET_RANGE, 24.0); }
    public static double bulletSeekAngle() { return get(BULLET_CONE, 35.0); }
    public static double bulletPeacefulAngle() { return get(BULLET_PEACE, 4.0); }
    public static double bulletTurn() { return get(BULLET_TURN, 14.0); }
    public static int bulletLife() { return get(BULLET_LIFE, 100); }
}
