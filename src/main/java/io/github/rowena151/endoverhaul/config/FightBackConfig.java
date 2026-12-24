package io.github.rowena151.endoverhaul.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Config (STARTUP) for the peaceful creatures that strike back once when they are struck (Rowen 2026-12-23). */
public final class FightBackConfig {
    private FightBackConfig() {}

    private static ModConfigSpec.BooleanValue ENABLED;
    private static ModConfigSpec.IntValue VAULTER_WINDUP, VAULTER_LOCK, VAULTER_WINDED, VAULTER_COOLDOWN, VAULTER_GUARD_COOLDOWN, VAULTER_ANGER_TICKS, VAULTER_PATIENCE, VAULTER_RUN_TICKS, SKYLANCE_COOLDOWN, SKYLANCE_FEWEST, SKYLANCE_POISE, SKYLANCE_LOCK, SKYLANCE_STUCK_TICKS, SKYLANCE_ANGER_TICKS, REEDLANCE_SLIP_TICKS, REEDLANCE_COIL, REEDLANCE_LOCK, REEDLANCE_COOLDOWN, TIDERAY_POISON_TICKS, TIDERAY_WINDUP, TIDERAY_LOCK, TIDERAY_COOLDOWN, ELDER_PATIENCE, ELDER_LOCK, ELDER_COOLDOWN, DRIFTER_PATIENCE, DRIFTER_LOCK, DRIFTER_COOLDOWN;
    private static ModConfigSpec.DoubleValue VAULTER_DAMAGE, VAULTER_KNOCKBACK, VAULTER_RANGE, VAULTER_GUARD_RANGE, SKYLANCE_DAMAGE, SKYLANCE_RANGE, SKYLANCE_CIRCLE, SKYLANCE_SPEED, SKYLANCE_REACH, REEDLANCE_DAMAGE, REEDLANCE_RANGE, TIDERAY_DAMAGE, TIDERAY_RANGE, TIDERAY_REACH, TIDERAY_SURGE, ELDER_DAMAGE, ELDER_SHOVE, ELDER_RANGE, ELDER_REACH, ELDER_HURRY, DRIFTER_DAMAGE, DRIFTER_SHOVE, DRIFTER_LIFT, DRIFTER_RANGE, DRIFTER_REACH;

    /** Defines the section; called while the STARTUP spec is built. */
    static void define(ModConfigSpec.Builder b) {
        b.comment("Peaceful creatures that strike back when they are struck, each in its own way, and then leave it at that. Never one that is",
                "tame, named, ridden or on a lead.").push("fightBack");
        ENABLED = b.comment("Whether they do. Off, they only flee.").define("enabled", true);
        b.comment("A wild, grown Vaulter struck from close by, or whose young was: it draws itself into its arch, the nubs lighting one by one, and butts you, once.").push("vaulter");
        VAULTER_DAMAGE = b.comment("Damage of the butt.").defineInRange("damage", 5.0, 0.0, 1000.0);
        VAULTER_KNOCKBACK = b.comment("How hard it throws you (less where the ground ends behind you).").defineInRange("knockback", 1.2, 0.0, 8.0);
        VAULTER_WINDUP = b.comment("Ticks it draws into its arch.").defineInRange("windup", 26, 6, 200);
        VAULTER_LOCK = b.comment("Ticks before the spring at which it stops turning with you.").defineInRange("lock", 5, 1, 20);
        VAULTER_RANGE = b.comment("Blocks away from which it still dares.").defineInRange("range", 7.0, 1.0, 24.0);
        VAULTER_WINDED = b.comment("Ticks it lies flat after a miss, open to a blow.").defineInRange("winded", 30, 0, 400);
        VAULTER_COOLDOWN = b.comment("Ticks before it stands its ground again; until then it runs.").defineInRange("cooldown", 160, 0, 72000);
        VAULTER_GUARD_RANGE = b.comment("Blocks within which the grown ones come to a struck calf, and a calf near keeps them from running.").defineInRange("guardRange", 10.0, 0.0, 32.0);
        VAULTER_GUARD_COOLDOWN = b.comment("Ticks between two butts of one with its young near.").defineInRange("guardCooldown", 45, 0, 72000);
        VAULTER_ANGER_TICKS = b.comment("Ticks one with its young near keeps at it after the last blow.").defineInRange("angerTicks", 200, 0, 72000);
        VAULTER_PATIENCE = b.comment("Ticks after a blow in which one without young near still butts, if it can't at once.").defineInRange("patience", 40, 1, 72000);
        VAULTER_RUN_TICKS = b.comment("Ticks it runs once it has.").defineInRange("runTicks", 80, 0, 72000);
        b.pop();
        b.comment("A school of Skylances one of which was struck: they wheel round you, and each comes at you once, bill first.").push("skylance");
        SKYLANCE_DAMAGE = b.comment("Damage of one lance.").defineInRange("damage", 3.0, 0.0, 1000.0);
        SKYLANCE_FEWEST = b.comment("Fewest that dare it; fewer only scatter.").defineInRange("fewest", 3, 1, 40);
        SKYLANCE_RANGE = b.comment("Blocks from the one struck within which they turn on whoever did it.").defineInRange("range", 24.0, 1.0, 64.0);
        SKYLANCE_CIRCLE = b.comment("Blocks from you they wheel at.").defineInRange("circle", 8.0, 3.0, 24.0);
        SKYLANCE_POISE = b.comment("Ticks one hangs still, pointing at you, before it comes.").defineInRange("poise", 20, 4, 200);
        SKYLANCE_LOCK = b.comment("Ticks before that at which it stops turning with you.").defineInRange("lock", 5, 1, 20);
        SKYLANCE_SPEED = b.comment("How fast it comes, blocks a tick.").defineInRange("speed", 1.1, 0.1, 3.0);
        SKYLANCE_REACH = b.comment("How far it goes at most.").defineInRange("reach", 16.0, 2.0, 48.0);
        SKYLANCE_STUCK_TICKS = b.comment("Ticks its bill stays stuck in what it hit instead of you.").defineInRange("stuckTicks", 50, 0, 400);
        SKYLANCE_ANGER_TICKS = b.comment("Ticks after which they leave it at that.").defineInRange("angerTicks", 500, 0, 72000);
        SKYLANCE_COOLDOWN = b.comment("Ticks before the same school turns on anyone again; until then it only scatters.").defineInRange("cooldown", 300, 0, 72000);
        b.pop();
        b.comment("A Reedlance struck by somebody in the water: it slips off a little, turns, coils and strikes once.").push("reedlance");
        REEDLANCE_DAMAGE = b.comment("Damage of its bite.").defineInRange("damage", 5.0, 0.0, 1000.0);
        REEDLANCE_RANGE = b.comment("Blocks away from which it still turns.").defineInRange("range", 10.0, 1.0, 32.0);
        REEDLANCE_SLIP_TICKS = b.comment("Ticks it slips off before it turns.").defineInRange("slipTicks", 14, 0, 200);
        REEDLANCE_COIL = b.comment("Ticks it draws back before it strikes.").defineInRange("coil", 18, 4, 200);
        REEDLANCE_LOCK = b.comment("Ticks before the strike at which it stops following you.").defineInRange("lock", 4, 1, 20);
        REEDLANCE_COOLDOWN = b.comment("Ticks before it turns on anyone again; until then it only flees.").defineInRange("cooldown", 200, 0, 72000);
        b.pop();
        b.comment("A Tideray struck from close by: it curls its tail up over its back and stings, then it is gone.").push("tideray");
        TIDERAY_DAMAGE = b.comment("Damage of the sting.").defineInRange("damage", 3.0, 0.0, 1000.0);
        TIDERAY_POISON_TICKS = b.comment("Ticks of Poison it leaves.").defineInRange("poisonTicks", 80, 0, 72000);
        TIDERAY_RANGE = b.comment("Blocks away from which it still turns.").defineInRange("range", 4.5, 1.0, 16.0);
        TIDERAY_REACH = b.comment("Blocks from its body the sting reaches.").defineInRange("reach", 0.8, 0.0, 8.0);
        TIDERAY_SURGE = b.comment("How fast it throws itself forward with it, blocks a tick.").defineInRange("surge", 0.6, 0.0, 2.0);
        TIDERAY_WINDUP = b.comment("Ticks its tail stands over its back.").defineInRange("windup", 16, 4, 34);
        TIDERAY_LOCK = b.comment("Ticks before the sting at which it stops turning with you.").defineInRange("lock", 4, 1, 20);
        TIDERAY_COOLDOWN = b.comment("Ticks before it does that again; until then it only flees.").defineInRange("cooldown", 120, 0, 72000);
        b.pop();
        b.comment("A wild Elder Wyrm struck in the air: it comes over, draws one long breath and blows you away.").push("elderWyrm");
        ELDER_DAMAGE = b.comment("Damage of its breath.").defineInRange("damage", 2.0, 0.0, 1000.0);
        ELDER_SHOVE = b.comment("How hard it throws you (less where the ground ends behind you).").defineInRange("shove", 1.5, 0.0, 8.0);
        ELDER_RANGE = b.comment("Blocks away from which it still comes over.").defineInRange("range", 28.0, 1.0, 64.0);
        ELDER_REACH = b.comment("Blocks its breath reaches.").defineInRange("reach", 10.0, 2.0, 32.0);
        ELDER_HURRY = b.comment("How hard it hurries over (1: at its usual pace; the pace grows with about the square of this).").defineInRange("hurry", 2.0, 0.1, 4.0);
        ELDER_PATIENCE = b.comment("Ticks after which it gives up coming over.").defineInRange("patience", 240, 0, 72000);
        ELDER_LOCK = b.comment("Ticks before the blow at which it stops turning to you.").defineInRange("lock", 8, 0, 20);
        ELDER_COOLDOWN = b.comment("Ticks before it does that again.").defineInRange("cooldown", 300, 0, 72000);
        b.pop();
        b.comment("A pod of wild Void Drifters one of which was struck: the nearest large one rears up out of the tears and slams down before you.").push("voidDrifter");
        DRIFTER_DAMAGE = b.comment("Damage of the wave.").defineInRange("damage", 4.0, 0.0, 1000.0);
        DRIFTER_SHOVE = b.comment("How hard it throws you away (less where the ground ends behind you, or open tears begin).").defineInRange("shove", 0.6, 0.0, 8.0);
        DRIFTER_LIFT = b.comment("How hard it throws you up, blocks a tick.").defineInRange("lift", 0.6, 0.0, 3.0);
        DRIFTER_RANGE = b.comment("Blocks from whoever struck one of its pod within which a large one stands up to them.").defineInRange("range", 20.0, 1.0, 64.0);
        DRIFTER_REACH = b.comment("Blocks from its side the wave runs.").defineInRange("reach", 5.0, 1.0, 16.0);
        DRIFTER_PATIENCE = b.comment("Ticks after which it gives up swimming at them.").defineInRange("patience", 160, 0, 72000);
        DRIFTER_LOCK = b.comment("Ticks before the blow at which it stops turning to you.").defineInRange("lock", 8, 0, 20);
        DRIFTER_COOLDOWN = b.comment("Ticks before the same one does that again.").defineInRange("cooldown", 300, 0, 72000);
        b.pop();
        b.pop();
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T fallback) {
        try {
            return v == null ? fallback : v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean enabled() { return get(ENABLED, true); }

    public static double vaulterDamage() { return get(VAULTER_DAMAGE, 5.0); }
    public static double vaulterKnockback() { return get(VAULTER_KNOCKBACK, 1.2); }
    public static int vaulterWindup() { return get(VAULTER_WINDUP, 26); }
    public static int vaulterLock() { return get(VAULTER_LOCK, 5); }
    public static double vaulterRange() { return get(VAULTER_RANGE, 7.0); }
    public static int vaulterWinded() { return get(VAULTER_WINDED, 30); }
    public static int vaulterCooldown() { return get(VAULTER_COOLDOWN, 160); }
    public static double vaulterGuardRange() { return get(VAULTER_GUARD_RANGE, 10.0); }
    public static int vaulterGuardCooldown() { return get(VAULTER_GUARD_COOLDOWN, 45); }
    public static int vaulterAngerTicks() { return get(VAULTER_ANGER_TICKS, 200); }
    public static int vaulterPatience() { return get(VAULTER_PATIENCE, 40); }
    public static int vaulterRunTicks() { return get(VAULTER_RUN_TICKS, 80); }

    public static double skylanceDamage() { return get(SKYLANCE_DAMAGE, 3.0); }
    public static int skylanceFewest() { return get(SKYLANCE_FEWEST, 3); }
    public static double skylanceRange() { return get(SKYLANCE_RANGE, 24.0); }
    public static double skylanceCircle() { return get(SKYLANCE_CIRCLE, 8.0); }
    public static int skylancePoise() { return get(SKYLANCE_POISE, 20); }
    public static int skylanceLock() { return get(SKYLANCE_LOCK, 5); }
    public static double skylanceSpeed() { return get(SKYLANCE_SPEED, 1.1); }
    public static double skylanceReach() { return get(SKYLANCE_REACH, 16.0); }
    public static int skylanceStuckTicks() { return get(SKYLANCE_STUCK_TICKS, 50); }
    public static int skylanceAngerTicks() { return get(SKYLANCE_ANGER_TICKS, 500); }
    public static int skylanceCooldown() { return get(SKYLANCE_COOLDOWN, 300); }

    public static double reedlanceDamage() { return get(REEDLANCE_DAMAGE, 5.0); }
    public static double reedlanceRange() { return get(REEDLANCE_RANGE, 10.0); }
    public static int reedlanceSlipTicks() { return get(REEDLANCE_SLIP_TICKS, 14); }
    public static int reedlanceCoil() { return get(REEDLANCE_COIL, 18); }
    public static int reedlanceLock() { return get(REEDLANCE_LOCK, 4); }
    public static int reedlanceCooldown() { return get(REEDLANCE_COOLDOWN, 200); }

    public static double tiderayDamage() { return get(TIDERAY_DAMAGE, 3.0); }
    public static int tiderayPoisonTicks() { return get(TIDERAY_POISON_TICKS, 80); }
    public static double tiderayRange() { return get(TIDERAY_RANGE, 4.5); }
    public static double tiderayReach() { return get(TIDERAY_REACH, 0.8); }
    public static double tideraySurge() { return get(TIDERAY_SURGE, 0.6); }
    public static int tiderayWindup() { return get(TIDERAY_WINDUP, 16); }
    public static int tiderayLock() { return get(TIDERAY_LOCK, 4); }
    public static int tiderayCooldown() { return get(TIDERAY_COOLDOWN, 120); }

    public static double elderDamage() { return get(ELDER_DAMAGE, 2.0); }
    public static double elderShove() { return get(ELDER_SHOVE, 1.5); }
    public static double elderRange() { return get(ELDER_RANGE, 28.0); }
    public static double elderReach() { return get(ELDER_REACH, 10.0); }
    public static double elderHurry() { return get(ELDER_HURRY, 2.0); }
    public static int elderPatience() { return get(ELDER_PATIENCE, 240); }
    public static int elderLock() { return get(ELDER_LOCK, 8); }
    public static int elderCooldown() { return get(ELDER_COOLDOWN, 300); }

    public static double drifterDamage() { return get(DRIFTER_DAMAGE, 4.0); }
    public static double drifterShove() { return get(DRIFTER_SHOVE, 0.6); }
    public static double drifterLift() { return get(DRIFTER_LIFT, 0.6); }
    public static double drifterRange() { return get(DRIFTER_RANGE, 20.0); }
    public static double drifterReach() { return get(DRIFTER_REACH, 5.0); }
    public static int drifterPatience() { return get(DRIFTER_PATIENCE, 160); }
    public static int drifterLock() { return get(DRIFTER_LOCK, 8); }
    public static int drifterCooldown() { return get(DRIFTER_COOLDOWN, 300); }
}
