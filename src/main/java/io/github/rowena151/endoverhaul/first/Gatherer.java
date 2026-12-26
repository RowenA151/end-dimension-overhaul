package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import java.util.Comparator;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * The Gatherer (research/end-ecosystem-blocks-v2-2026-12-15.md, "The First: roles"; "The First's lands run on XP"): it
 * gathers stray XP orbs near its village that have lain a while (never within 8 blocks of a player, never a player's
 * death drop), carries them glowing in its hands to the well, and pours them in, a stream of green you can watch. A
 * village with a Gatherer halves its well's rest after a Bottle o' Enchanting.
 */
public final class Gatherer {
    private Gatherer() {}

    /** Persistent tag on an orb a player dropped by dying: never gathered. */
    public static final String DEATH_DROP = "endoverhaul_death_drop";

    /** Orbs that appear beside a dying player are its death drop. */
    public static void onJoin(EntityJoinLevelEvent e) {
        if (!(e.getEntity() instanceof ExperienceOrb orb) || e.getLevel().isClientSide()) return;
        for (Player p : e.getLevel().players())
            if (p.isDeadOrDying() && p.distanceToSqr(orb) < 9) {
                orb.getPersistentData().putBoolean(DEATH_DROP, true);
                return;
            }
    }

    /** Where players died lately, by level, with the game time: an orb there may be a death drop merged into another. */
    private static final java.util.Map<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>, java.util.List<long[]>> DEATHS = new java.util.concurrent.ConcurrentHashMap<>();

    public static void onDeath(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Player p) || p.level().isClientSide()) return;
        var list = DEATHS.computeIfAbsent(p.level().dimension(), k -> new java.util.concurrent.CopyOnWriteArrayList<>());
        long now = p.level().getGameTime();
        list.removeIf(d -> now - d[1] > 6000);
        list.add(new long[] {p.blockPosition().asLong(), now});
        // Orbs already lying there take the player's into themselves (vanilla merges them): they count as the drop too.
        for (ExperienceOrb o : p.level().getEntitiesOfClass(ExperienceOrb.class, p.getBoundingBox().inflate(3)))
            o.getPersistentData().putBoolean(DEATH_DROP, true);
    }

    private static boolean nearDeath(ServerLevel level, ExperienceOrb orb) {
        var list = DEATHS.get(level.dimension());
        if (list == null) return false;
        long now = level.getGameTime();
        for (long[] d : list)
            if (now - d[1] <= 6000 && BlockPos.of(d[0]).distSqr(orb.blockPosition()) < 16) return true;
        return false;
    }

    /** The orb's own age (it lives 6000 ticks; kept across saves, reset when orbs merge). */
    public static int age(ExperienceOrb orb) {
        return orb.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getShort("Age");
    }

    /** Whether {@code orb} is one a Gatherer may take now: lain a while, no player near, not a death drop, not in an active domain. */
    public static boolean stray(ServerLevel level, ExperienceOrb orb) {
        if (!orb.isAlive() || orb.getPersistentData().getBoolean(DEATH_DROP)) return false;
        if (age(orb) < EndOverhaulConfig.gathererOrbAge()) return false;
        if (io.github.rowena151.endoverhaul.domain.Domains.isActive(level, orb.getX(), orb.getZ())) return false;
        if (level.getNearestPlayer(orb, 8) != null) return false;
        return !nearDeath(level, orb);
    }

    /** Looks for stray orbs, fetches them, carries them home and pours them into the well. */
    public static final class GatherGoal extends Goal {
        private final TheFirst f;
        @Nullable
        private ExperienceOrb orb;
        private int cooldown, giveUp, repath;

        public GatherGoal(TheFirst f) {
            this.f = f;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (f.role() != FirstRole.GATHERER || f.mourning() || f.escorting() || f.well() == null || !(f.level() instanceof ServerLevel sl)) return false;
            if (f.carried() > 0) return true;
            if (--cooldown > 0) return false;
            cooldown = 40;
            BlockPos w = f.well();
            orb = sl.getEntitiesOfClass(ExperienceOrb.class, new AABB(w).inflate(EndOverhaulConfig.gathererRadius()), o -> stray(sl, o)).stream()
                    .min(Comparator.comparingDouble(o -> o.distanceToSqr(f))).orElse(null);
            return orb != null;
        }

        @Override
        public boolean canContinueToUse() {
            return f.role() == FirstRole.GATHERER && !f.mourning() && f.well() != null && giveUp > 0 && (f.carried() > 0 || orb != null && orb.isAlive());
        }

        @Override
        public void start() {
            giveUp = 1200;
            repath = 0;
            f.setFetching(true);
        }

        @Override
        public void stop() {
            if (orb != null && giveUp <= 0) cooldown = 200; // a failed fetch: a while before it looks again
            orb = null;
            f.setFetching(false);
            f.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!(f.level() instanceof ServerLevel sl)) return;
            giveUp--;
            BlockPos w = f.well();
            if (f.carried() > 0) {
                Vec3 well = Vec3.atBottomCenterOf(w);
                f.getLookControl().setLookAt(well.x, well.y, well.z);
                if (f.distanceToSqr(well) < 4.5 * 4.5) {
                    pour(sl, f, w);
                    giveUp = 0;
                } else if (f.getNavigation().isDone() && --repath <= 0) {
                    repath = 20;
                    f.getNavigation().moveTo(well.x, well.y + 1, well.z, 1.0);
                }
                return;
            }
            if (orb == null || !orb.isAlive()) return;
            if (!stray(sl, orb)) { // a player came near it meanwhile: it's theirs
                orb = null;
                giveUp = 0;
                return;
            }
            f.getLookControl().setLookAt(orb);
            if (f.distanceToSqr(orb) < 2.0 * 2.0) {
                take(sl, f, orb);
                orb = null;
            } else if (f.getNavigation().isDone() && --repath <= 0) {
                repath = 20;
                if (!f.getNavigation().moveTo(orb, 1.0)) giveUp -= 200; // out of reach: it soon gives up on this one
            }
        }
    }

    /** It takes the orb into its hands: the orb goes, the green glows at its hands. */
    public static void take(ServerLevel sl, TheFirst f, ExperienceOrb orb) {
        // A merged orb stands for several ("Count" is private but saved).
        int count = Math.max(1, orb.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getInt("Count"));
        f.carry(f.carried() + orb.getValue() * count);
        sl.sendParticles(ParticleTypes.COMPOSTER, orb.getX(), orb.getY() + 0.2, orb.getZ(), 6, 0.15, 0.15, 0.15, 0.0);
        sl.playSound(null, orb.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.4F, 0.6F);
        orb.discard();
    }

    /** It pours what it carries into the well: a stream of green from its hands down into the surface. */
    public static void pour(ServerLevel sl, TheFirst f, BlockPos well) {
        Vec3 from = f.position().add(0, f.getBbHeight() * 0.45, 0), to = Vec3.atCenterOf(well).add(0, 0.6, 0);
        for (int i = 0; i <= 12; i++) {
            Vec3 p = from.lerp(to, i / 12.0);
            sl.sendParticles(ParticleTypes.COMPOSTER, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
        }
        sl.sendParticles(ParticleTypes.SCULK_SOUL, to.x, to.y, to.z, 4, 0.3, 0.1, 0.3, 0.01);
        sl.playSound(null, well, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.8F, 0.5F);
        f.playAction("offering");
        WellHeartBlockEntity heart = WellHeartBlockEntity.near(sl, well);
        if (heart != null) heart.gathered(f.carried());
        VillageSculk.bloom(sl, well, VillageSculk.chargeFor(f.carried())); // the court's catalyst drinks it (T19)
        f.carry(0);
    }
}
