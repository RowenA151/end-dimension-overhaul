package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The slingshots, what they shoot, and the bottles that turn a fight (Rowen 2026-12-22). STARTUP, under {@code slingshot}. */
public final class SlingConfig {
    private SlingConfig() {}

    private static ModConfigSpec.IntValue DURABILITY, PITH_DURABILITY, DRAW, BOUNCES, CLING, STUCK, STUCK_LEVEL, BURN, DAZZLE_TICKS;
    private static ModConfigSpec.DoubleValue SPEED, BOTTLE_SPEED, PITH_REACH, SPREAD, FLINT_DAMAGE, FLINT_KNOCK, SWAT, SWAT_FALL, FLINT_KEPT, MOB_SPEED, MOB_DAMAGE, BALL_KNOCK, CLING_SHARE, SOAK, SOAK_DAMAGE, DAZZLE, MOTE_THROW, FLOAT_KNOCK, WEIGHT_SINK, WEIGHT_CRASH, WEIGHT_FREE, MOB_GRAVITY, BOUNCE_KEPT;

    static void define(ModConfigSpec.Builder b) {
        b.comment("Slingshots, small creatures shot from them, thrown Void Motes, and what Floating and Weight do to mobs.").push("slingshot");
        DURABILITY = b.comment("Shots a Slingshot lasts.").defineInRange("durability", 256, 1, 100000);
        PITH_DURABILITY = b.comment("Shots a Pith Slingshot lasts.").defineInRange("pithDurability", 512, 1, 100000);
        DRAW = b.comment("Ticks a full draw takes (a bow takes 20).").defineInRange("drawTicks", 12, 1, 200);
        SPEED = b.comment("Speed at full draw of flint, snowballs, eggs, pearls and the like, blocks a tick (thrown by hand: 1.5, which goes about half as far).").defineInRange("speed", 2.2, 0.1, 10.0);
        BOTTLE_SPEED = b.comment("Speed at full draw of splash and lingering potions, Bottles o' Enchanting and Bottled Void Motes.").defineInRange("bottleSpeed", 1.1, 0.1, 10.0);
        PITH_REACH = b.comment("Times the Pith Slingshot's shots are as fast.").defineInRange("pithReach", 1.15, 0.1, 10.0);
        SPREAD = b.comment("How far a shot strays from your aim (a bow's arrow: 1).").defineInRange("spread", 0.6, 0.0, 20.0);
        FLINT_DAMAGE = b.comment("Damage of slung flint at full draw.").defineInRange("flintDamage", 3.0, 0.0, 1000.0);
        FLINT_KNOCK = b.comment("Push of slung flint at full draw.").defineInRange("flintKnockback", 0.35, 0.0, 10.0);
        SWAT = b.comment("Times flint hurts a mob it catches in mid-leap or in flight.").defineInRange("swatDamage", 1.5, 0.0, 100.0);
        SWAT_FALL = b.comment("Blocks a tick such a mob is knocked down at (0: flint knocks nothing out of the air).").defineInRange("swatFall", 0.7, 0.0, 10.0);
        FLINT_KEPT = b.comment("Chance flint that hit a block can be picked up again.").defineInRange("flintKept", 0.6, 0.0, 1.0);
        MOB_SPEED = b.comment("Speed at full draw of a creature shot from the Pith Slingshot.").defineInRange("mobSpeed", 1.5, 0.1, 10.0);
        MOB_DAMAGE = b.comment("Damage a slung creature's landing does to what it hits; it isn't hurt itself.").defineInRange("mobDamage", 2.0, 0.0, 1000.0);
        BALL_KNOCK = b.comment("Push of a slung Scutter, rolled up, at full draw (Knockback II: about 1).").defineInRange("scutterKnockback", 2.0, 0.0, 20.0);
        BOUNCES = b.comment("Times a slung Scutter bounces off walls and floors before it stops.").defineInRange("scutterBounces", 2, 0, 20);
        CLING = b.comment("Ticks an Endermite or Silverfish holds on to the mob it was shot at, out of its reach, before that shakes it off alive (0: it lets go at once).").defineInRange("clingShakeOffTicks", 160, 0, 72000);
        CLING_SHARE = b.comment("Share of an Enderman's blow at a clinging Endermite that its host takes instead.").defineInRange("clingEndermanDamage", 1.0, 0.0, 100.0);
        SOAK = b.comment("Blocks round it that a slung Tear Cube soaks as it bursts.").defineInRange("tearCubeSoak", 4.0, 0.0, 64.0);
        SOAK_DAMAGE = b.comment("Damage that does to mobs water hurts, such as Endermen (a splash of water: 1).").defineInRange("tearCubeSoakDamage", 4.0, 0.0, 1000.0);
        STUCK = b.comment("Ticks a slung Slime slows what it hits.").defineInRange("slimeStuckTicks", 80, 0, 72000);
        STUCK_LEVEL = b.comment("Level of that Slowness.").defineInRange("slimeStuckLevel", 3, 1, 10);
        BOUNCE_KEPT = b.comment("Share of its speed a slung Scutter keeps at each bounce.").defineInRange("scutterBounceKept", 0.7, 0.0, 1.0);
        MOB_GRAVITY = b.comment("Pull on a slung creature, blocks a tick a tick (a snowball: 0.03).").defineInRange("mobGravity", 0.04, 0.0, 1.0);
        BURN = b.comment("Ticks a slung Magma Cube sets what it hits alight.").defineInRange("magmaCubeBurnTicks", 80, 0, 72000);
        DAZZLE = b.comment("Blocks round it that a thrown Bottled Void Mote dazzles mobs which can see it burst.").defineInRange("dazzleRange", 5.0, 0.0, 64.0);
        DAZZLE_TICKS = b.comment("Ticks they stay dazzled.").defineInRange("dazzleTicks", 80, 0, 72000);
        MOTE_THROW = b.comment("Speed of a Bottled Void Mote thrown by hand, blocks a tick.").defineInRange("moteThrowSpeed", 0.6, 0.05, 10.0);
        FLOAT_KNOCK = b.comment("Times as far a blow pushes a mob that has Floating (bosses and players: no change).").defineInRange("floatingKnockback", 3.0, 0.0, 100.0);
        WEIGHT_SINK = b.comment("Blocks a tick a flying mob with Weight is dragged down (0: Weight grounds nothing).").defineInRange("weightSink", 0.55, 0.0, 10.0);
        WEIGHT_CRASH = b.comment("Damage for each block past weightCrashFree such a mob falls.").defineInRange("weightCrashDamage", 1.0, 0.0, 100.0);
        WEIGHT_FREE = b.comment("Blocks it falls unhurt.").defineInRange("weightCrashFree", 3.0, 0.0, 1000.0);
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static int durability() { return get(DURABILITY, 256); }
    public static int pithDurability() { return get(PITH_DURABILITY, 512); }
    public static int drawTicks() { return get(DRAW, 12); }
    public static double speed() { return get(SPEED, 2.2); }
    public static double bottleSpeed() { return get(BOTTLE_SPEED, 1.1); }
    public static double pithReach() { return get(PITH_REACH, 1.15); }
    public static double spread() { return get(SPREAD, 0.6); }
    public static double flintDamage() { return get(FLINT_DAMAGE, 3.0); }
    public static double flintKnockback() { return get(FLINT_KNOCK, 0.35); }
    public static double swatDamage() { return get(SWAT, 1.5); }
    public static double swatFall() { return get(SWAT_FALL, 0.7); }
    public static double flintKept() { return get(FLINT_KEPT, 0.6); }
    public static double mobSpeed() { return get(MOB_SPEED, 1.5); }
    public static double mobDamage() { return get(MOB_DAMAGE, 2.0); }
    public static double scutterKnockback() { return get(BALL_KNOCK, 2.0); }
    public static int scutterBounces() { return get(BOUNCES, 2); }
    public static int clingShakeOffTicks() { return get(CLING, 160); }
    public static double clingEndermanDamage() { return get(CLING_SHARE, 1.0); }
    public static double tearCubeSoak() { return get(SOAK, 4.0); }
    public static double tearCubeSoakDamage() { return get(SOAK_DAMAGE, 4.0); }
    public static int slimeStuckTicks() { return get(STUCK, 80); }
    public static int magmaCubeBurnTicks() { return get(BURN, 80); }
    public static double dazzleRange() { return get(DAZZLE, 5.0); }
    public static int dazzleTicks() { return get(DAZZLE_TICKS, 80); }
    public static double moteThrowSpeed() { return get(MOTE_THROW, 0.6); }
    public static int slimeStuckLevel() { return get(STUCK_LEVEL, 3); }
    public static double scutterBounceKept() { return get(BOUNCE_KEPT, 0.7); }
    public static double mobGravity() { return get(MOB_GRAVITY, 0.04); }
    public static double weightCrashFree() { return get(WEIGHT_FREE, 3.0); }
    public static double floatingKnockback() { return get(FLOAT_KNOCK, 3.0); }
    public static double weightSink() { return get(WEIGHT_SINK, 0.55); }
    public static double weightCrashDamage() { return get(WEIGHT_CRASH, 1.0); }
}
