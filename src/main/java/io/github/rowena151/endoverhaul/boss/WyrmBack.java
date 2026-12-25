package io.github.rowena151.endoverhaul.boss;

import io.github.rowena151.endoverhaul.lith.LithCarry;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Standing on the True Wyrm. Its back is no block and no box but the line of its body itself, so one stands level on a
 * turning, climbing thing. At the end of each tick whoever is on it is moved as far as the place under their feet was, and
 * kept on top of it. A player's own client does this, since it decides where they are; the server only does for players
 * without the mod (game tests), and keeps the others from falling or floating in its books.
 *
 * <p>As it rolls, whoever sneaks holds on and goes round with it. Whoever doesn't is thrown off. Beside it a glider is
 * drawn along by the wind of it.
 */
public final class WyrmBack {
    private WyrmBack() {}

    /** Degrees of roll past which nobody stands who does not hold on. */
    static final double LOSES = 32;
    /** Blocks over its back in which one who jumped still goes along with it. */
    private static final double LEAP = 3.6;
    /** How steeply it may climb or dive where somebody gets on, and where who is on it stays on. */
    private static final double STEEP = 0.8, SLIDES = 0.93;
    /** How far the scales at its sides stand out from its trunk and still carry somebody. */
    private static final double EDGE = 0.6;
    /** Blocks from its hide in which it draws a glider along. */
    private static final double DRAWS = 7;

    /** Somebody on it, or close over it. */
    private static final class Seat {
        private TrueWyrm wyrm;
        private double behind, side, high = Double.NaN;
        private boolean on;
        private Vec3 spot;
        private double walked;
        /** Ticks since it threw them. */
        private int thrown = 100;
    }

    /** This client's own player's. */
    private static final Seat MINE = new Seat();
    private static final Map<UUID, Seat> THEIRS = new HashMap<>();

    /** Every wyrm in {@code level}. */
    public static List<TrueWyrm> in(Level level) {
        List<TrueWyrm> out = new ArrayList<>(1);
        for (TrueWyrm w : TrueWyrm.all(level.isClientSide)) if (w.level() == level && !w.isRemoved()) out.add(w);
        return out;
    }

    /** At the end of the client's tick, once it and the player have both moved. */
    public static void client(Player me) {
        step(me, MINE);
    }

    /** This client has left the world. */
    public static void leave() {
        MINE.wyrm = null;
        MINE.spot = null;
        MINE.high = Double.NaN;
        TrueWyrm.all(true).clear();
    }

    /** Whether this client's player stands on it, or has only just jumped. */
    public static boolean aboard() {
        return MINE.wyrm != null;
    }

    /** At the end of the server's tick. */
    static void server(ServerLevel level) {
        List<TrueWyrm> all = in(level);
        if (all.isEmpty()) return;
        for (ServerPlayer p : level.players()) {
            if (!modClient(p)) step(p, THEIRS.computeIfAbsent(p.getUUID(), id -> new Seat()));
            for (TrueWyrm w : all) {
                if (w.isDeadOrDying() || !p.isAlive() || p.isSpectator() || p.isPassenger() || p.isFallFlying() || p.getAbilities().flying || !w.reaches(p.position(), 6)) continue;
                double[] at = w.locate(p.position());
                double high = at[2] - WyrmRules.back(at[0]);
                // not whoever is before its jaws, nor whoever stands on an island it swims past
                if (!over(at[0]) || p.onGround() && !level.noBlockCollision(p, p.getBoundingBox().move(0, -0.1, 0))) continue;
                // the server's wyrm is a few ticks ahead of what they stand on
                if (Math.abs(at[1]) > WyrmRules.width(at[0]) / 2 + 1.5 || high < -3 || high > LEAP + 1) continue;
                w.carries(p);
                p.resetFallDistance();
                LithCarry.keepGrounded(p);
                if (high < 1.2) p.setOnGround(true);
            }
        }
    }

    /** For the game tests: the players there have no client that would do it. */
    public static void ride(ServerPlayer p) {
        step(p, THEIRS.computeIfAbsent(p.getUUID(), id -> new Seat()));
    }

    private static boolean modClient(ServerPlayer p) {
        return LithCarry.modClient(p);
    }

    private static void step(Player p, Seat s) {
        s.thrown++;
        if (p.isSpectator() || !p.isAlive() || p.isPassenger() || p.noPhysics || p.getAbilities().flying || p.isSleeping()) {
            s.wyrm = null;
            s.high = Double.NaN;
            return;
        }
        if (s.wyrm != null && (s.wyrm.isRemoved() || s.wyrm.level() != p.level() || s.wyrm.isDeadOrDying())) s.wyrm = null;
        if (s.wyrm != null) along(p, s);
        TrueWyrm w = s.wyrm;
        if (w == null) {
            double best = 12;
            for (TrueWyrm o : in(p.level())) {
                if (o.isDeadOrDying() || !o.reaches(p.position(), best)) continue;
                w = o;
                break;
            }
        }
        if (w == null) {
            s.high = Double.NaN;
            return;
        }
        if (s.wyrm != null && s.on && p.isShiftKeyDown() && w.rollAt(s.behind) > 4) {
            // round with it, wherever that is: the place they hold is the one they had
            s.behind = Mth.clamp(s.behind, 1, WyrmRules.LENGTH - 7);
            s.spot = w.top(s.behind, s.side, 0);
            p.setPos(w.top(s.behind, s.side, p.getBbHeight()));
            p.setDeltaMovement(Vec3.ZERO);
            s.high = 0;
            p.setOnGround(true);
            p.resetFallDistance();
            return;
        }
        double[] at = w.locate(p.position());
        double behind = at[0], side = at[1], high = at[2] - WyrmRules.back(behind), half = WyrmRules.width(behind) / 2, roll = w.rollAt(behind);
        double was = s.high;
        s.high = high;
        boolean holds = p.isShiftKeyDown() && s.wyrm != null && s.on;
        boolean over = (Math.abs(side) <= half + EDGE || holds) && over(behind); // nobody sneaks off an edge
        if (roll > LOSES && roll < 360 - LOSES / 2 && !holds) {
            if (s.wyrm != null && s.high < 1.5) hurl(p, s, w, behind);
            else s.wyrm = null;
            return;
        }
        WyrmTrail.Spot spot = w.spot(behind);
        boolean level = Math.abs(spot.fy) < (s.wyrm != null ? SLIDES : STEEP);
        Vec3 flow = w.flow(behind), v = p.getDeltaMovement();
        double falls = s.wyrm != null ? v.y : v.y - flow.y;
        boolean reaches = high <= 0.06 && (high > -1.1 || !Double.isNaN(was) && was > -0.2 && high > -4);
        if (over && (holds || level && falls <= 0.05 && reaches && s.thrown > 12)) {
            if (s.wyrm == null) {
                p.setDeltaMovement((v.x - flow.x) * 0.5, 0, (v.z - flow.z) * 0.5);
                if (p.isFallFlying()) p.stopFallFlying();
                s.walked = 0;
                if (p.level().isClientSide) p.displayClientMessage(Component.translatable("message.endoverhaul.true_wyrm.hold"), true);
                p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), ModSounds.TRUE_WYRM_STEP.get(), SoundSource.PLAYERS, 0.6F, 0.8F, false);
            } else {
                s.walked += Math.hypot(v.x, v.z);
                if (s.walked > 1.5) {
                    s.walked = 0;
                    p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), ModSounds.TRUE_WYRM_STEP.get(), SoundSource.PLAYERS, 0.25F, 0.95F + p.getRandom().nextFloat() * 0.15F, false);
                }
                p.setDeltaMovement(v.x, 0, v.z);
            }
            s.wyrm = w;
            s.on = true;
            s.behind = behind;
            s.side = Mth.clamp(side, -half - EDGE, half + EDGE);
            s.spot = w.top(behind, s.side, 0);
            place(p, s.spot);
            s.high = 0;
            p.setOnGround(true);
            p.resetFallDistance();
            return;
        }
        if (level && s.thrown > 12 && over(behind) && climbs(p, s, w, spot, behind, side, high, half)) return;
        s.on = false;
        if (s.wyrm != null) {
            // in the air over it: a jump comes down where it went up
            if (over && high > -0.5 && high < LEAP && !p.isFallFlying()) {
                s.behind = behind;
                s.side = side;
                s.spot = w.top(behind, side, 0);
                p.resetFallDistance();
                return;
            }
            s.wyrm = null;
            p.setDeltaMovement(v.add(flow));
            return;
        }
        double out = Math.hypot(Math.max(0, Math.abs(side) - half), Math.max(0, Math.abs(at[2]) - WyrmRules.height(behind) / 2));
        if (out <= 0) aside(p, w, spot, side, half);
        else if (p.isFallFlying() && out < DRAWS) {
            // the wind it draws after it, as strong as it is near
            Vec3 want = flow.scale(1.25), by = want.subtract(v).scale(0.05 * (1 - out / DRAWS));
            if (want.lengthSqr() > 0.1 && v.dot(flow) > 0) p.setDeltaMovement(v.add(by));
        }
    }

    /** Whether its back is broad enough there to be stood on. */
    private static boolean over(double behind) {
        return behind > 0.5 && behind < WyrmRules.LENGTH - 6;
    }

    /** Whoever walks at its side goes up it by the edges of its scales, and is carried along while they do. */
    private static boolean climbs(Player p, Seat s, TrueWyrm w, WyrmTrail.Spot at, double behind, double side, double high, double half) {
        double way = side < 0 ? -1 : 1, off = Math.abs(side) - half, look = p.getYRot() * Mth.DEG_TO_RAD;
        double in = (-Math.sin(look) * at.rx() + Math.cos(look) * at.rz()) * -way;
        if (p.zza <= 0 || in < 0.25 || off > 0.9 || high > 0 || high < -WyrmRules.height(behind) + 0.4) return false;
        if (s.wyrm == null && p.level().isClientSide) p.displayClientMessage(Component.translatable("message.endoverhaul.true_wyrm.hold"), true);
        double up = Math.min(0.02, high + 0.26);
        s.walked += 0.26;
        if (s.walked > 0.9) {
            s.walked = 0;
            p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), ModSounds.TRUE_WYRM_STEP.get(), SoundSource.PLAYERS, 0.4F, 0.9F + p.getRandom().nextFloat() * 0.2F, false);
        }
        s.wyrm = w;
        s.on = false;
        s.behind = behind;
        s.side = way * (up >= 0 ? half - 0.35 : half + 0.3);
        s.spot = w.top(behind, s.side, 0);
        place(p, s.spot.add(0, up, 0));
        s.high = up;
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        return true;
    }

    /** Moved, and turned, as the place under them was. */
    private static void along(Player p, Seat s) {
        Vec3 now = s.wyrm.top(s.behind, s.side, 0), by = now.subtract(s.spot);
        if (by.lengthSqr() > 64) { // it was put somewhere else
            s.wyrm = null;
            return;
        }
        float turn = s.wyrm.turnAt(s.behind);
        boolean rolls = s.on && p.isShiftKeyDown() && s.wyrm.rollAt(s.behind) > 4;
        if (rolls || p.level().noBlockCollision(p, p.getBoundingBox().move(by).deflate(0.05))) p.setPos(p.position().add(by));
        else {
            s.wyrm = null; // swept off by a rock
            return;
        }
        p.setYRot(p.getYRot() + turn);
        p.yRotO += turn;
        p.setYHeadRot(p.getYHeadRot() + turn);
        p.yBodyRot += turn;
        Vec3 v = p.getDeltaMovement().yRot(-turn * Mth.DEG_TO_RAD);
        p.setDeltaMovement(v);
    }

    private static void place(Player p, Vec3 at) {
        if (p.level().noBlockCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at).deflate(0.1))) p.setPos(at);
    }

    /** It rolls, and they were not holding on. */
    private static void hurl(Player p, Seat s, TrueWyrm w, double behind) {
        WyrmTrail.Spot at = w.spot(behind);
        double way = Math.signum(s.side == 0 ? 1 : s.side);
        Vec3 flow = w.flow(behind);
        s.wyrm = null;
        s.on = false;
        s.thrown = 0;
        p.setDeltaMovement(flow.x * 0.5 + at.rx() * way * 0.65, 1.05, flow.z * 0.5 + at.rz() * way * 0.65);
        p.hurtMarked = true;
    }

    /** Whoever is in its body is pushed out of its side. */
    private static void aside(Player p, TrueWyrm w, WyrmTrail.Spot at, double side, double half) {
        double way = side < 0 ? -1 : 1, by = Math.min(0.4, half + 0.35 - Math.abs(side));
        Vec3 to = new Vec3(at.rx() * way * by, 0, at.rz() * way * by);
        if (p.level().noBlockCollision(p, p.getBoundingBox().move(to))) p.setPos(p.position().add(to));
    }

    /** What this client's player stands on, for those who draw it. */
    @Nullable
    public static TrueWyrm mount() {
        return MINE.wyrm;
    }

    static void forget(UUID player) {
        THEIRS.remove(player);
    }

    static void clear() {
        TrueWyrm.all(false).clear();
        THEIRS.clear();
    }
}
