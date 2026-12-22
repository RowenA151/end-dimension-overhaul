package io.github.rowena151.endoverhaul.mount;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModMounts;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The Tether Lead (T17): a vanilla leash that holds on. Tied with a Tether Lead, a creature is marked (persistent data)
 * and its leash, which vanilla snaps at 10 blocks, holds out to tetherLead.breakDistance: past 10 blocks it is pulled
 * on, as within them, and past followDistance (a holder who blinked, pearled or drifted far in low gravity) it blinks
 * to its holder's side, Enderman-style, onto safe ground, into water or the tears, or (a flier) into the air; with
 * nowhere safe to land it stays where it is, held, rather than being dragged after its holder. A creature of the water
 * (a Void Drifter) blinks only into water or the tears near its holder, never onto land (T22c). Whatever
 * unties it (its holder, a fence knot, a snap, death) drops a Tether Lead, not a lead. Any creature a lead holds, a
 * Tether Lead holds, Void Drifters and Breath Grazers among them. A vanilla lead is unchanged.
 */
public final class Tether {
    private Tether() {}

    private static final String KEY = "endoverhaul:tether";

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Tether::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(Tether::onJoin);
    }

    /** Tied with a Tether Lead (its leash may since have gone: see {@link #onJoin}). */
    public static boolean tethered(Entity e) {
        return e.getPersistentData().getBoolean(KEY);
    }

    private static void mark(Entity e, boolean on) {
        if (on) e.getPersistentData().putBoolean(KEY, true);
        else e.getPersistentData().remove(KEY);
    }

    /** Ties {@code mob} to {@code holder} with a Tether Lead (server). */
    public static void tie(Mob mob, Entity holder) {
        mark(mob, true);
        io.github.rowena151.endoverhaul.alive.Keeping.keep(mob);
        mob.setLeashedTo(holder, true);
    }

    private static void onEntityInteract(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof Mob mob)) return;
        ItemStack held = e.getItemStack();
        Player player = e.getEntity();
        if (held.is(Items.LEAD) && mob.getLeashData() == null && tethered(mob)) {
            mark(mob, false); // untied by a creative hand (no lead dropped): a plain lead now ties a plain leash
            return;
        }
        if (!held.is(ModMounts.TETHER_LEAD.get()) || !mob.isAlive() || mob.getLeashHolder() == player || !mob.canHaveALeashAttachedToIt()) return;
        boolean client = e.getLevel().isClientSide;
        if (!client) {
            tie(mob, player);
            held.consume(1, player);
            e.getLevel().playSound(null, mob, SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 0.8F, 0.8F);
            mob.gameEvent(GameEvent.ENTITY_INTERACT, player);
        }
        e.setCancellationResult(InteractionResult.sidedSuccess(client));
        e.setCanceled(true);
    }

    /**
     * The lead an untied tethered creature drops is a Tether Lead: vanilla drops a lead at its feet (Leashable.dropLeash)
     * after clearing the leash, so a lead turning up exactly there, beside a marked creature with no leash, is its own.
     */
    private static void onJoin(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getEntity() instanceof ItemEntity item) || !(e.getLevel() instanceof ServerLevel sl)) return;
        ItemStack s = item.getItem();
        if (!s.is(Items.LEAD) || s.getCount() != 1) return;
        for (Mob m : sl.getEntitiesOfClass(Mob.class, item.getBoundingBox().inflate(1.0), Tether::tethered)) {
            if (m.isLeashed() || m.position().distanceToSqr(item.position()) > 1.0E-4) continue;
            mark(m, false);
            item.setItem(new ItemStack(ModMounts.TETHER_LEAD.get()));
            return;
        }
    }

    /**
     * Vanilla is about to snap {@code mob}'s leash (more than 10 blocks out; the Mob mixin asks). True keeps it: a
     * tethered creature within breakDistance is pulled on, and past followDistance blinks to its holder.
     */
    public static boolean holdFar(Mob mob) {
        if (!tethered(mob) || !(mob.level() instanceof ServerLevel sl)) return false;
        Entity holder = mob.getLeashHolder();
        if (holder == null || holder.level() != mob.level()) return false;
        float d = mob.distanceTo(holder);
        if (d > EndOverhaulConfig.tetherBreakDistance()) return false;
        if (d > EndOverhaulConfig.tetherFollowDistance()) {
            // Blinked over, or held where it is until there is somewhere to land: never dragged off an edge toward a
            // holder over the void (a lead would have snapped; this one waits).
            blink(sl, mob, holder);
            return true;
        }
        mob.elasticRangeLeashBehaviour(holder, d);
        mob.checkSlowFallDistance();
        return true;
    }

    /** Whether it flies, so it need not land on ground or in a fluid (a Breath Grazer, a bee, a ghast). */
    private static boolean floats(Mob mob) {
        return mob instanceof FlyingAnimal || mob instanceof net.minecraft.world.entity.FlyingMob;
    }

    /** Whether it lives in water or the tears and dries out on land (a Void Drifter, a fish, a squid). */
    public static boolean aquatic(Mob mob) {
        return mob instanceof io.github.rowena151.endoverhaul.entity.VoidDrifter || mob instanceof net.minecraft.world.entity.animal.WaterAnimal;
    }

    /**
     * Blinks {@code mob} to a free spot round {@code holder}: on ground, in a fluid, or (a flier) anywhere free. A
     * creature of the water (T22c) only ever blinks into water or the tears, the nearest within
     * tetherLead.waterSearchRadius of its holder; with none it is held where it is (false).
     */
    public static boolean blink(ServerLevel sl, Mob mob, Entity holder) {
        if (aquatic(mob)) return blinkWet(sl, mob, holder);
        RandomSource r = mob.getRandom();
        int radius = EndOverhaulConfig.tetherBlinkRadius();
        boolean floats = floats(mob);
        BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
        for (int i = 0; i < EndOverhaulConfig.tetherBlinkTries(); i++) {
            double x = Mth.floor(holder.getX() + (r.nextDouble() * 2 - 1) * radius) + 0.5;
            double z = Mth.floor(holder.getZ() + (r.nextDouble() * 2 - 1) * radius) + 0.5;
            for (int dy = 2; dy >= -3; dy--) {
                int y = holder.getBlockY() + dy;
                BlockPos at = BlockPos.containing(x, y, z);
                below.set(at.getX(), y - 1, at.getZ());
                boolean ground = sl.getBlockState(below).isFaceSturdy(sl, below, Direction.UP);
                boolean wet = safeWet(sl.getFluidState(at)) || safeWet(sl.getFluidState(below));
                if (!ground && !wet && !floats) continue;
                if (harmful(WalkNodeEvaluator.getPathTypeStatic(mob, at))) continue;
                Vec3 to = new Vec3(x, y, z);
                if (!sl.noCollision(mob, mob.getBoundingBox().move(to.subtract(mob.position())))) continue;
                move(sl, mob, to);
                return true;
            }
        }
        if (floats && sl.noCollision(mob, mob.getBoundingBox().move(holder.position().subtract(mob.position())))
                && !harmful(WalkNodeEvaluator.getPathTypeStatic(mob, holder.blockPosition()))) {
            move(sl, mob, holder.position());
            return true;
        }
        return false;
    }

    /** The nearest free wet spot round the holder for a creature of the water; a full scan every 10 ticks at most. */
    private static boolean blinkWet(ServerLevel sl, Mob mob, Entity holder) {
        if (mob.tickCount % 10 != 0) return false;
        int radius = EndOverhaulConfig.tetherWaterSearchRadius();
        BlockPos c = holder.blockPosition();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        boolean drifter = mob instanceof io.github.rowena151.endoverhaul.entity.VoidDrifter;
        Vec3 best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                for (int dy = 3; dy >= -radius; dy--) {
                    at.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    var fluid = sl.getFluidState(at);
                    // A Void Drifter lives only in the tears (in plain water it is stranded and dries out).
                    if (drifter ? !io.github.rowena151.endoverhaul.entity.VoidDrifter.isTears(fluid) : !safeWet(fluid)) continue;
                    Vec3 to = new Vec3(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                    double d = to.distanceToSqr(holder.position());
                    if (d >= bestD) continue;
                    if (!sl.noCollision(mob, mob.getBoundingBox().move(to.subtract(mob.position())))) continue;
                    best = to;
                    bestD = d;
                }
            }
        if (best == null) return false;
        move(sl, mob, best);
        return true;
    }

    /** Water or the tears, not lava. */
    private static boolean safeWet(net.minecraft.world.level.material.FluidState f) {
        return !f.isEmpty() && !f.is(FluidTags.LAVA);
    }

    /** A spot that would hurt it: lava, fire, magma, cactus, berry bushes, powder snow. */
    private static boolean harmful(PathType t) {
        return switch (t) {
            case LAVA, DAMAGE_FIRE, DANGER_FIRE, DAMAGE_OTHER, DANGER_OTHER, POWDER_SNOW, DAMAGE_CAUTIOUS -> true;
            default -> false;
        };
    }

    private static void move(ServerLevel sl, Mob mob, Vec3 to) {
        Vec3 from = mob.position();
        sl.sendParticles(ParticleTypes.PORTAL, from.x, from.y + mob.getBbHeight() * 0.5, from.z, 24, mob.getBbWidth() * 0.5, mob.getBbHeight() * 0.5, mob.getBbWidth() * 0.5, 0.2);
        sl.playSound(null, from.x, from.y, from.z, ModSounds.VOID_SLIP.get(), mob.getSoundSource(), 0.6F, 1.1F);
        mob.teleportTo(to.x, to.y, to.z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.resetFallDistance();
        mob.getNavigation().stop();
        sl.playSound(null, to.x, to.y, to.z, ModSounds.VOID_SLIP.get(), mob.getSoundSource(), 0.6F, 1.1F);
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), to.x, to.y + mob.getBbHeight() * 0.5, to.z, 24, mob.getBbWidth() * 0.5, mob.getBbHeight() * 0.5, mob.getBbWidth() * 0.5, 0.1);
    }
}
