package io.github.rowena151.endoverhaul.fray;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** What one creature holds against another (server only, never saved). Kept by {@link Frays}. */
final class Grudge {
    /** Whom it fights; null for nobody. */
    @Nullable Mob foe;
    /** The last blow either way. */
    long lastBlow = FrayRules.NEVER;
    /** How often its own ways dropped the foe since that blow (it lost sight, blinked off, ended a swoop). */
    int letGo;
    /** The one it gave up on, and until when it leaves them be if they don't strike again. */
    @Nullable Mob shunned;
    long shunUntil = FrayRules.NEVER;
    /** An Enderman too far from its foe blinks to it then; 0: it is near enough. */
    long blinkAt;
    /** The player it was after when it began. */
    @Nullable LivingEntity before;
    /** It has won and gets its breath until then; 0: it isn't. */
    long restUntil;
    /** The last player to hit it (or to have a hand in what hit it), and when. */
    @Nullable UUID hand;
    long handAt = FrayRules.NEVER;
    /** It sees no one it should until then, and whether its foe was picked blindly and has not struck back. */
    long dazzledUntil = FrayRules.NEVER;
    boolean blind;
    /** It was flung at this speed, and may crash into another until then. */
    double flung;
    long flungUntil = FrayRules.NEVER;
}
