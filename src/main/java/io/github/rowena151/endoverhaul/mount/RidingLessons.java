package io.github.rowena151.endoverhaul.mount;

import io.github.rowena151.endoverhaul.config.RidingConfig;
import io.github.rowena151.endoverhaul.mixin.LivingEntityJumpingAccessor;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * How a rider learns a mount's controls without a screen (Rowen 2026-12-22): one short line at a time on the action bar,
 * where vanilla says how to dismount, naming the rider's own keys. A lesson shows when it applies (the glide's while
 * gliding) and stops for good, for that player, once they have done what it says; someone who already knows never sees
 * it. A cue (no {@code doing}) says why the mount isn't answering, each time it applies. Each mount keeps one of these
 * and ticks it on the server. Text: {@code riding.endoverhaul.<id>}, its arguments the step's keys.
 */
public final class RidingLessons {
    /**
     * One line: shown while {@code ready}; learnt after {@code hold} ticks of {@code doing} (null: a cue, never learnt).
     * {@code keys} are key mapping names.
     */
    public record Step(String id, Predicate<ServerPlayer> ready, @Nullable Predicate<ServerPlayer> doing, int hold, String... keys) {
        Component line() {
            Object[] args = new Object[keys.length];
            for (int i = 0; i < keys.length; i++) args[i] = Component.keybind(keys[i]);
            return Component.translatable("riding.endoverhaul." + id, args);
        }
    }

    public static final String FORWARD = "key.forward", BACK = "key.back", JUMP = "key.jump", SPRINT = "key.sprint", SNEAK = "key.sneak";
    private static final String LEARNT = "endoverhaul_riding";
    /** Ticks the bar rests after a lesson is learnt, and between two sends that keep a line up (it fades after 60). */
    private static final int REST = 25, RESEND = 40, FADE = 60;

    private final Mob mount;
    private final List<Step> steps;
    /** Per step: ticks it has been done; when its line last came up, and was last sent (ticks aboard, 0 never). */
    private final int[] held, up, sent;
    @Nullable private ServerPlayer rider;
    @Nullable private Step current;
    private int aboard, rest;
    private double lastY;
    private boolean sinking;

    /** {@code steps} in the order they are taught, cues first. */
    public RidingLessons(Mob mount, List<Step> steps) {
        this.mount = mount;
        this.steps = steps;
        held = new int[steps.size()];
        up = new int[held.length];
        sent = new int[held.length];
    }

    /** Server, once a tick, whether or not anyone rides. */
    public void tick() {
        ServerPlayer p = mount.getFirstPassenger() instanceof ServerPlayer sp ? sp : null;
        if (p != rider) {
            rider = p;
            aboard = rest = 0;
            current = null;
            for (int[] a : new int[][] {held, up, sent}) java.util.Arrays.fill(a, 0);
        }
        // A ridden mount is moved by packets, not every tick: it is sinking until it is seen to rise.
        if (mount.getY() != lastY) sinking = mount.getY() < lastY;
        lastY = mount.getY();
        if (p == null || !RidingConfig.lessons()) return;
        aboard++;
        Step next = null;
        for (int i = 0; i < held.length; i++) {
            Step s = steps.get(i);
            if (s.doing != null) {
                if (learnt(p, s.id)) continue;
                if (s.doing.test(p) && ++held[i] >= s.hold) {
                    learn(p, s.id);
                    rest = REST;
                    if (sent[i] > 0 && aboard - sent[i] < FADE) p.displayClientMessage(Component.empty(), true); // done: it doesn't hang on for its last seconds
                    continue;
                }
            }
            if (next == null && s.ready.test(p)) next = s;
        }
        if (rest > 0) {
            rest--;
            current = null;
            return;
        }
        if (aboard < RidingConfig.lessonDelay()) return;
        // what it said can't be done now (the leap is off): take it down too
        if (next == null && current != null) {
            int was = steps.indexOf(current);
            if (sent[was] > 0 && aboard - sent[was] < FADE) p.displayClientMessage(Component.empty(), true);
        }
        current = next;
        if (current == null) return;
        // Counted per step, so one that comes and goes (a tapped key, a string of short leaps) still waits its turn.
        int i = steps.indexOf(current);
        if (up[i] == 0 || aboard - up[i] >= RidingConfig.lessonRepeat()) {
            up[i] = aboard;
            sent[i] = 0;
        }
        if (aboard - up[i] >= RidingConfig.lessonShow() || sent[i] > 0 && aboard - sent[i] < RESEND) return;
        sent[i] = aboard;
        p.displayClientMessage(current.line(), true);
    }

    /** Ticks aboard when lesson {@code id}'s line was last sent, 0 if it was not (tests). */
    public int lastSent(String id) {
        for (int i = 0; i < sent.length; i++) if (steps.get(i).id.equals(id)) return sent[i];
        return 0;
    }

    /** The line up now, or null (tests). */
    @Nullable
    public String showing() {
        return current == null ? null : current.id;
    }

    /** Whether the mount is on its way down, as the server sees it. */
    public boolean sinking() {
        return sinking;
    }

    /** Whether {@code p} has done lesson {@code id} (kept through death). */
    public static boolean learnt(Player p, String id) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(LEARNT).getBoolean(id);
    }

    private static void learn(Player p, String id) {
        CompoundTag kept = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG), all = kept.getCompound(LEARNT);
        all.putBoolean(id, true);
        kept.put(LEARNT, all);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    // ---- what a rider is doing, from the input their client sends ----

    public static boolean jumping(Player p) {
        return ((LivingEntityJumpingAccessor) p).endoverhaul$jumping();
    }

    /** Going forward on a mount that answers them (not, say, one that still wants a saddle). */
    public static boolean forward(Player p) {
        return p.zza > 0 && p.getControlledVehicle() != null;
    }

    /** Pushing any control a mount would answer. */
    public static boolean pushing(Player p) {
        return p.zza != 0 || p.xxa != 0 || jumping(p);
    }
}
