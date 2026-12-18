package io.github.rowena151.endoverhaul.domain;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.EnderManAngerEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Two changes everywhere Endermen exist (docs/04): eye contact is a threshold, about three seconds of sustained
 * staring, rather than an instant trigger; and a dragon head worn or held in the offhand makes Endermen treat the
 * player as invisible. Staring is tracked on the player's own tick, so it is measured every tick however often the
 * Endermen's goals happen to ask. The Peeled read the same stares (Peeled#stareBack) with their own threshold. A
 * player holds one stare at a time, so a Peeled in front of an Enderman takes the stare (the nearest gazed wins).
 */
public final class EndermanCalm {
    private EndermanCalm() {}

    /** The Enderman a player is staring at and since when. */
    public record Stare(UUID enderman, long since, long last) {}

    private static final Map<UUID, Stare> STARES = new HashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) track(p, p.level().getGameTime());
        });
        NeoForge.EVENT_BUS.addListener((EnderManAngerEvent e) -> {
            if (!allowAnger(e.getEntity(), e.getPlayer(), e.getEntity().level().getGameTime())) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((LivingEvent.LivingVisibilityEvent e) -> {
            if (e.getLookingEntity() instanceof EnderMan && e.getEntity() instanceof Player p && wearsDragonHead(p))
                e.modifyVisibility(EndOverhaulConfig.dragonHeadVisibility());
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> STARES.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> STARES.clear());
    }

    public static boolean wearsDragonHead(Player p) {
        return p.getItemBySlot(EquipmentSlot.HEAD).is(Items.DRAGON_HEAD) || p.getOffhandItem().is(Items.DRAGON_HEAD);
    }

    /** Vanilla's gaze test (EnderMan.isLookingAtMe without the mask): the player looks the Enderman in the eye. */
    public static boolean gazes(Player p, EnderMan e) {
        Vec3 view = p.getViewVector(1.0F).normalize();
        Vec3 to = new Vec3(e.getX() - p.getX(), e.getEyeY() - p.getEyeY(), e.getZ() - p.getZ());
        double d = to.length();
        if (d < 1.0E-6) return false;
        return view.dot(to.normalize()) > 1.0 - 0.025 / d && p.hasLineOfSight(e);
    }

    /** Notes which Enderman (if any) this player is staring at on this tick. Public for tests. */
    public static void track(ServerPlayer p, long now) {
        if (p.isSpectator() || !p.isAlive() || !p.canBeSeenAsEnemy() || p.level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            STARES.remove(p.getUUID());
            return;
        }
        Stare s = STARES.get(p.getUUID());
        // Keep the current stare if it holds: the cheap check first.
        if (s != null && p.level() instanceof net.minecraft.server.level.ServerLevel sl
                && sl.getEntity(s.enderman()) instanceof EnderMan held && held.isAlive() && gazes(p, held)) {
            // A flicker off the gaze (a turning head, a jittering hand) within the grace keeps the count.
            long since = now - s.last() <= EndOverhaulConfig.stareGraceTicks() + 1 ? s.since() : now;
            STARES.put(p.getUUID(), new Stare(s.enderman(), since, now));
            return;
        }
        // Vanilla's gaze cone is under two blocks wide at 64: search only along the look ray.
        int r = EndOverhaulConfig.stareRange();
        Vec3 eye = p.getEyePosition();
        net.minecraft.world.phys.AABB ray = new net.minecraft.world.phys.AABB(eye, eye.add(p.getViewVector(1.0F).scale(r))).inflate(3.0);
        EnderMan found = null;
        double best = Double.MAX_VALUE;
        for (EnderMan e : p.level().getEntitiesOfClass(EnderMan.class, ray, EnderMan::isAlive)) {
            double d = e.distanceToSqr(p);
            if (d < best && gazes(p, e)) {
                best = d;
                found = e;
            }
        }
        if (found == null) {
            // Keep a stare that only flickered off, for the grace.
            if (s != null && now - s.last() > EndOverhaulConfig.stareGraceTicks()) STARES.remove(p.getUUID());
        } else if (s != null && s.enderman().equals(found.getUUID()) && now - s.last() <= EndOverhaulConfig.stareGraceTicks() + 1) {
            STARES.put(p.getUUID(), new Stare(s.enderman(), s.since(), now));
        } else STARES.put(p.getUUID(), new Stare(found.getUUID(), now, now));
    }

    /** How many ticks this player has held this Enderman's gaze, as of {@code now}; 0 if not. */
    public static long stareTicks(Player p, EnderMan e, long now) {
        Stare s = STARES.get(p.getUUID());
        // Players tick after the levels, so a stare stamped at G is read by the Endermen at G + 1; a tick of slack more
        // covers a late or doubled connection tick.
        if (s == null || !s.enderman().equals(e.getUUID()) || now - s.last() > 2) return 0;
        return s.last() - s.since() + 1;
    }

    /**
     * Whether this Enderman may react to this player's gaze now. The threshold only delays the first offence: one
     * already hostile to the player freezes and dodges under a look at once, as in vanilla. A dragon head, like a
     * carved pumpkin, hides the gaze entirely.
     */
    public static boolean allowAnger(EnderMan e, Player p, long now) {
        if (wearsDragonHead(p)) return false;
        if (e.getTarget() == p || e.isAngryAt(p)) return true;
        return stareTicks(p, e, now) >= EndOverhaulConfig.stareTicks();
    }
}
