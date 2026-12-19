package io.github.rowena151.endoverhaul.onlooker;

import io.github.rowena151.endoverhaul.config.OnlookerConfig;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * The one sight all Onlookers share (docs/19): each player's XP ledger, in points. It is a player attachment
 * ({@link ModOnlookers#LEDGER}), so it is saved in the same file as the player's own XP bar: a crash, a restart or a
 * logout can never save one side of a transfer without the other. It is copied to the new body on death (and kept
 * through every change of dimension, which keeps the same player). Every change happens on the server thread in one
 * step that takes from one side exactly what it adds to the other, so nothing is made or lost.
 */
public final class OnlookerLedger {
    private OnlookerLedger() {}

    /** The game time of each player's last transfer: one level per transferTicks however many Onlookers they hold. */
    private static final Map<UUID, Long> LAST_MOVE = new HashMap<>();
    /** Points banked at a player's death, shown once they are back on their feet. */
    private static final Map<UUID, Long> DEATH_NOTICE = new HashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, OnlookerLedger::onExperienceDrop);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            Long banked = DEATH_NOTICE.remove(e.getEntity().getUUID());
            if (banked != null && e.getEntity() instanceof ServerPlayer p) notice(p, "message.endoverhaul.onlooker.death", banked);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            LAST_MOVE.remove(e.getEntity().getUUID());
            DEATH_NOTICE.remove(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            LAST_MOVE.clear();
            DEATH_NOTICE.clear();
        });
    }

    // ---- the ledger ----

    public static long balance(Player p) {
        return Math.max(0, p.getData(ModOnlookers.LEDGER));
    }

    /** Sets a player's ledger. Public for tests and the admin command. */
    public static void setBalance(Player p, long points) {
        p.setData(ModOnlookers.LEDGER, Math.max(0, points));
    }

    /** The ledger's cap in points ({@code onlooker.ledgerCap} levels' worth). */
    public static long cap() {
        return LedgerMath.capPoints(OnlookerConfig.ledgerCapLevels());
    }

    /** A player's XP bar in points, from its level and progress (totalExperience drifts: enchanting never lowers it). */
    public static long points(Player p) {
        return LedgerMath.total(p.experienceLevel, progress(p));
    }

    private static int progress(Player p) {
        return Math.round(p.experienceProgress * p.getXpNeededForNextLevel());
    }

    /** Sets a player's XP bar to exactly {@code points} (level, progress and the total the client is sent). */
    public static void setPoints(ServerPlayer p, long points) {
        long pts = Math.max(0, Math.min(Integer.MAX_VALUE, points));
        int level = LedgerMath.levelOf(pts);
        p.setExperienceLevels(level);
        p.setExperiencePoints(LedgerMath.remainder(pts));
        p.totalExperience = (int) pts;
    }

    // ---- paying in and drawing out, one level a step ----

    /** What a step did: moved points, or why it moved none. */
    public enum Step { MOVED, WAIT, EMPTY, FULL, NOTHING }

    /** Whether this player may move another level now (one per transferTicks, across every Onlooker they hold). */
    static boolean ready(ServerPlayer p, long now) {
        Long last = LAST_MOVE.get(p.getUUID());
        return last == null || now - last >= OnlookerConfig.transferTicks() || now < last;
    }

    /** Pays about one level of {@code p}'s bar into their ledger. */
    public static Step deposit(ServerPlayer p, long now) {
        if (!p.isAlive() || p.isRemoved() || p.hasDisconnected()) return Step.NOTHING;
        if (!ready(p, now)) return Step.WAIT;
        long bal = balance(p), cap = cap();
        if (bal >= cap) return Step.FULL;
        long have = points(p);
        // A bar past what an int holds (only commands make one) could not be set back exactly: leave it alone.
        if (have <= 0 || have > Integer.MAX_VALUE) return Step.NOTHING;
        long take = LedgerMath.depositStep(p.experienceLevel, progress(p), bal, cap);
        take = Math.min(take, have);
        if (take <= 0) return Step.NOTHING;
        setPoints(p, have - take);
        setBalance(p, bal + take);
        LAST_MOVE.put(p.getUUID(), now);
        return Step.MOVED;
    }

    /** Pays about one level back from {@code p}'s ledger onto their bar. */
    public static Step withdraw(ServerPlayer p, long now) {
        if (!p.isAlive() || p.isRemoved() || p.hasDisconnected()) return Step.NOTHING;
        if (!ready(p, now)) return Step.WAIT;
        long bal = balance(p);
        if (bal <= 0) return Step.EMPTY;
        long have = points(p);
        long give = LedgerMath.withdrawStep(p.experienceLevel, progress(p), bal);
        give = Math.min(give, Integer.MAX_VALUE - have);
        if (give <= 0) return Step.NOTHING;
        setBalance(p, bal - give);
        setPoints(p, have + give);
        LAST_MOVE.put(p.getUUID(), now);
        return Step.MOVED;
    }

    /** The action bar line for a ledger: how many levels' worth it holds, in points of the cap. */
    public static void report(ServerPlayer p) {
        long bal = balance(p);
        p.displayClientMessage(Component.translatable("message.endoverhaul.onlooker.ledger", LedgerMath.levelOf(bal), bal, cap()), true);
    }

    static void notice(ServerPlayer p, String key, long points) {
        p.displayClientMessage(Component.translatable(key, LedgerMath.levelOf(points), points), true);
    }

    // ---- a death in sight ----

    /**
     * A player who dies within {@code onlooker.deathRange} of an Onlooker, with a clear line to it, has their whole bar
     * banked instead of dropping vanilla's few levels. Run last, and skipped when another mod has already taken any of
     * the XP (cancelled the drop, or lowered it), so nothing is kept twice. With keepInventory nothing drops and the
     * bar is kept anyway, so nothing changes.
     */
    static void onExperienceDrop(LivingExperienceDropEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel level)) return;
        // Another mod that took any of the drop (a grave, a soulbound bar) has the XP already: banking too would copy it.
        if (e.isCanceled() || e.getDroppedExperience() < e.getOriginalExperience()) return;
        if (p.isSpectator() || level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        Onlooker witness = witness(level, p);
        if (witness == null) return;
        long whole = points(p);
        if (whole <= 0) return;
        var d = LedgerMath.death(whole, balance(p), cap());
        int level0 = p.experienceLevel;
        setBalance(p, balance(p) + d.banked());
        setPoints(p, 0); // the dying body keeps nothing: it can only be had back from the ledger
        e.setDroppedExperience(Math.min(e.getDroppedExperience(), LedgerMath.deathDrop(d, level0)));
        witness.sawDeath(p);
        if (d.banked() > 0) DEATH_NOTICE.put(p.getUUID(), d.banked());
    }

    /** The nearest living Onlooker that sees {@code p}: within deathRange with a clear line between them; null if none. */
    @Nullable
    public static Onlooker witness(ServerLevel level, Player p) {
        double r = OnlookerConfig.deathRange();
        if (r <= 0) return null;
        Onlooker best = null;
        double bestSq = r * r;
        for (Onlooker o : level.getEntitiesOfClass(Onlooker.class, new AABB(p.blockPosition()).inflate(r), Onlooker::isAlive)) {
            double d = o.distanceToSqr(p);
            if (d <= bestSq && o.sees(p)) {
                best = o;
                bestSq = d;
            }
        }
        return best;
    }

    /** The sound of XP going into the eye or coming out of it. */
    static void sound(ServerLevel level, Onlooker o, boolean in, int step) {
        level.playSound(null, o.getX(), o.getY(), o.getZ(), in ? ModOnlookers.DRAW.get() : ModOnlookers.PAY.get(), SoundSource.NEUTRAL, 0.6F,
                (in ? 0.8F : 1.1F) + 0.04F * (step % 6));
    }
}
