package io.github.rowena151.endoverhaul.config;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * How a dragon minds what is around it when it is not attacking (docs/05, "Its temper"): what it watches, when it lifts
 * its head at someone and when it warns them off. In {@link EndOverhaulConfig}'s STARTUP spec under {@code dragonMood}.
 */
public final class DragonMoodConfig {
    private DragonMoodConfig() {}

    private static final List<DragonAttackConfig.Num> ALL = new ArrayList<>();

    private static DragonAttackConfig.Num n(String key, double def, double min, double max, boolean whole, String comment) {
        var n = new DragonAttackConfig.Num("", key, def, min, max, whole, comment);
        ALL.add(n);
        return n;
    }

    public static final DragonAttackConfig.Num WATCH = n("watchRadius", 48, 0, 256, true,
            "A calm dragon on its perch notices a player within this many blocks of it (0: never). It only watches: an attack or a step onto its perch still starts the fight.");
    public static final DragonAttackConfig.Num SNEAK = n("sneakShare", 0.5, 0, 1, false, "Share of watchRadius at which it notices a player who sneaks.");
    public static final DragonAttackConfig.Num WARN = n("warnRadius", 16, 0, 128, true,
            "A player this near a calm dragon's perch is warned off: it stands over them and growls (0: never). Inside eyrie.trespassRadius it attacks.");
    public static final DragonAttackConfig.Num WARN_EVERY = n("warnEveryTicks", 100, 20, 2400, true, "Ticks between two of its warning growls.");
    public static final DragonAttackConfig.Num NOTICE = n("noticeTicks", 200, 0, 12000, true,
            "Noticing someone, a sleeping dragon gets up and watches them this long; if they do no harm it lies down again, its eyes on them.");
    public static final DragonAttackConfig.Num FORGET = n("forgetTicks", 600, 0, 72000, true, "Ticks with no one near before it would get up for the next one.");
    public static final DragonAttackConfig.Num GLANCE_RANGE = n("glanceRange", 32, 0, 128, true, "Blocks within which other creatures catch its eye (0: only players do).");
    public static final DragonAttackConfig.Num GLANCE_MIN = n("glanceMinTicks", 40, 5, 2400, true, "Fewest ticks a dragon looks at one thing.");
    public static final DragonAttackConfig.Num GLANCE_MAX = n("glanceMaxTicks", 140, 5, 2400, true, "Most ticks a dragon looks at one thing.");
    public static final DragonAttackConfig.Num GLANCE_PLAYER = n("glancePlayerChance", 0.7, 0, 1, false, "Chance that its next look is at the nearest player, if one is near; else at another creature, or at nothing.");

    static void define(ModConfigSpec.Builder b) {
        b.comment("How dragons mind what is around them between their attacks: what they look at, and how they take a visitor.").push("dragonMood");
        for (var n : ALL) n.value = n.integer ? b.comment(n.comment).defineInRange(n.key, (int) n.def, (int) n.min, (int) n.max)
                : b.comment(n.comment).defineInRange(n.key, n.def, n.min, n.max);
        b.pop();
    }
}
