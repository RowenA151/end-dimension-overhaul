package io.github.rowena151.endoverhaul.effect;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Potion of Ascent (docs/09): the drinker is launched to the cloud layer (at its current tide) plus a margin in
 * whatever dimension they are in, phantom wings deploy (the fall-flying flag, no fake elytra, so armour stays on),
 * fall damage is off for the duration, and if it ends in the air Slow Falling carries them down. The launch is a
 * hidden Levitation, so client and server both move the player; it stops at the target, against a ceiling, or after
 * a time limit. Dimensions with a ceiling (the Nether) give wings but no launch.
 *
 * <p>Effect events fire while the entity iterates its effects, so nothing here changes effects inside one: an end is
 * only noted, and handled on the player's next tick.
 */
public final class Ascent {
    private Ascent() {}

    /** On a player whose Ascent ended in the air: the game tick our Slow Falling runs out, so touchdown ends only it. */
    public static final String LANDING = "endoverhaul_ascent_landing";

    /** A launch under way: the height to reach, where it started, the highest point so far, ticks spent and stalled. */
    public record Launch(double target, double start, double best, int ticks, int stalled) {}

    private static final Map<UUID, Launch> LAUNCHES = new HashMap<>();
    private static final Set<UUID> ENDED = new HashSet<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener((MobEffectEvent.Added e) -> {
            if (e.getEffectInstance().getEffect().is(ModPotions.ASCENT) && e.getEntity() instanceof ServerPlayer p && bySelf(p, e.getEffectSource())) {
                ENDED.remove(p.getUUID());
                // Queued (execute would run it now, on the server thread): the effect is not on the player yet.
                p.server.tell(new net.minecraft.server.TickTask(p.server.getTickCount(), () -> launch(p)));
            }
        });
        NeoForge.EVENT_BUS.addListener((MobEffectEvent.Expired e) -> {
            if (e.getEffectInstance() != null && e.getEffectInstance().getEffect().is(ModPotions.ASCENT)) ENDED.add(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((MobEffectEvent.Remove e) -> {
            if (e.getEffectInstance() != null && e.getEffect().is(ModPotions.ASCENT)) ENDED.add(e.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((LivingFallEvent e) -> {
            if (e.getEntity().hasEffect(ModPotions.ASCENT)) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) tick(p);
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) forget(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            // A new sky: aim again from here.
            if (e.getEntity() instanceof ServerPlayer p && LAUNCHES.containsKey(p.getUUID())) {
                stopLaunch(p);
                launch(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            // A launch cut short by a crash leaves its hidden Levitation saved on the player.
            if (e.getEntity() instanceof ServerPlayer p && !LAUNCHES.containsKey(p.getUUID())) stripLaunchLevitation(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) forget(p);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            LAUNCHES.clear();
            ENDED.clear();
        });
    }

    /** Drunk, or thrown or shot by the player themselves (a splash, a lingering cloud of theirs, an arrow). */
    private static boolean bySelf(ServerPlayer p, Entity source) {
        return source == null || source == p || source instanceof AreaEffectCloud cloud && cloud.getOwner() == p;
    }

    /** Whether an entity has phantom wings now: Ascent, and not still being launched. */
    public static boolean hasWings(LivingEntity e) {
        return e.hasEffect(ModPotions.ASCENT) && !e.hasEffect(MobEffects.LEVITATION);
    }

    /** The height Ascent launches to in {@code level}, or NaN where there is no sky to climb into. */
    public static double targetHeight(Level level) {
        if (level.dimensionType().hasCeiling()) return Double.NaN;
        double cloud = level.dimension() == Level.END ? Domains.cloudHeight(level) : EndOverhaulConfig.ascentCloudHeight();
        return Math.min(level.getMaxBuildHeight() - 2, cloud + EndOverhaulConfig.ascentAbove());
    }

    /** Starts the launch for a player who just drank Ascent; returns whether one started. */
    public static boolean launch(ServerPlayer p) {
        if (p.isRemoved() || p.hasDisconnected() || !p.isAlive() || !p.hasEffect(ModPotions.ASCENT) || p.isSpectator()
                || LAUNCHES.containsKey(p.getUUID())) return false;
        double target = targetHeight(p.level());
        if (Double.isNaN(target) || p.getY() >= target) {
            wings(p);
            return false;
        }
        LAUNCHES.put(p.getUUID(), new Launch(target, p.getY(), p.getY(), 0, 0));
        p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, EndOverhaulConfig.ascentMaxLaunchTicks() + 20,
                EndOverhaulConfig.ascentLift() - 1, false, false, false));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.SKY_GUST.get(), SoundSource.PLAYERS, 1.3F, 0.8F);
        return true;
    }

    /** One tick of a player's Ascent: an end noted last tick, the launch, and the soft landing. Public for tests. */
    public static void tick(ServerPlayer p) {
        if (ENDED.remove(p.getUUID()) && !p.hasEffect(ModPotions.ASCENT)) ended(p);
        Launch l = LAUNCHES.get(p.getUUID());
        if (l != null) {
            boolean higher = p.getY() > l.best() + 0.05;
            // The server sees the climb only once the client's moves arrive: stalls count after a grace, or once it climbs.
            boolean counting = higher || l.best() > l.start() + 0.5 || l.ticks() >= EndOverhaulConfig.ascentGraceTicks();
            Launch next = new Launch(l.target(), l.start(), Math.max(l.best(), p.getY()), l.ticks() + 1, higher ? 0 : counting ? l.stalled() + 1 : 0);
            boolean done = p.getY() >= l.target() || !p.hasEffect(ModPotions.ASCENT)
                    || next.ticks() >= EndOverhaulConfig.ascentMaxLaunchTicks() || next.stalled() >= EndOverhaulConfig.ascentStallTicks();
            if (done) {
                stopLaunch(p);
                if (p.hasEffect(ModPotions.ASCENT)) wings(p);
            } else LAUNCHES.put(p.getUUID(), next);
        }
        CompoundTag data = p.getPersistentData();
        if (data.contains(LANDING) && (p.onGround() || p.isInWater() || p.isInLava() || p.isPassenger() || p.getAbilities().flying)) {
            long expires = data.getLong(LANDING);
            data.remove(LANDING);
            MobEffectInstance sf = p.getEffect(MobEffects.SLOW_FALLING);
            // Only our Slow Falling: one from a potion of the player's own lasts on.
            if (sf != null && !sf.isVisible() && Math.abs(p.level().getGameTime() + sf.getDuration() - expires) <= 2) p.removeEffect(MobEffects.SLOW_FALLING);
        }
    }

    /** The launch under way for this player, or null (tests). */
    public static Launch launchOf(Player p) {
        return LAUNCHES.get(p.getUUID());
    }

    private static void stopLaunch(ServerPlayer p) {
        if (LAUNCHES.remove(p.getUUID()) != null) stripLaunchLevitation(p);
    }

    /** Removes the launch's hidden Levitation (a shulker's visible one is left alone). */
    private static void stripLaunchLevitation(ServerPlayer p) {
        MobEffectInstance lev = p.getEffect(MobEffects.LEVITATION);
        if (lev != null && !lev.isVisible() && lev.getAmplifier() == EndOverhaulConfig.ascentLift() - 1) p.removeEffect(MobEffects.LEVITATION);
    }

    private static void forget(ServerPlayer p) {
        stopLaunch(p);
        ENDED.remove(p.getUUID());
        p.getPersistentData().remove(LANDING);
    }

    /** Deploys the phantom wings: the player glides from here (they can re-open them with jump, as with an elytra). */
    private static void wings(ServerPlayer p) {
        if (!p.onGround() && !p.isInWater() && !p.isPassenger() && p.isAlive()) p.startFallFlying();
    }

    /** Ascent ended (ran out or removed): in the air, Slow Falling carries the player down until they touch down. */
    private static void ended(ServerPlayer p) {
        stopLaunch(p);
        if (!p.isAlive() || p.onGround() || p.isInWater() || p.isSpectator() || p.getAbilities().flying) return;
        int ticks = EndOverhaulConfig.ascentLandingTicks();
        MobEffectInstance had = p.getEffect(MobEffects.SLOW_FALLING);
        if (had != null && (had.isInfiniteDuration() || had.getDuration() >= ticks)) return; // their own will do
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks, 0, false, false, true));
        // With Slow Falling of their own (now stretched to the ground), touchdown leaves it be.
        if (had == null) p.getPersistentData().putLong(LANDING, p.level().getGameTime() + ticks);
    }
}
