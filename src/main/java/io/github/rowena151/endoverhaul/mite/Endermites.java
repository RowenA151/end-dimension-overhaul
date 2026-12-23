package io.github.rowena151.endoverhaul.mite;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Endermites (bestiary sphere 2) feed on the residue of dimensional travel: a Rift Gate crossing or a Phase or
 * Anchoring jump can leave one behind where the traveller left, more often at a cracked (degrading) gate, so a cluster
 * at a gate is the warning that it wants mending. They are drawn to thrown pearls, so they can be herded, and drop an
 * Eye of Ender now and then (loot table {@code minecraft:entities/endermite}), which closes the pearl-eye loop.
 */
public final class Endermites {
    private Endermites() {}

    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Endermites::onJoin);
    }

    private static void onJoin(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.getEntity() instanceof Endermite m) m.goalSelector.addGoal(1, new PearlLure(m)); // above the melee chase (2), so a pearl pulls a chasing mite away
    }

    /** Chance of a mite left at a Rift Gate crossing from a half at crack stage {@code stage} (0 to 3). */
    public static double gateChance(int stage) {
        return Math.min(1.0, EndOverhaulConfig.miteGateChance() + EndOverhaulConfig.miteCrackChance() * Math.max(0, stage));
    }

    /** Rolls {@code chance} and, on success, leaves one Endermite at {@code pos} (a standing spot). Returns it, or null. */
    @Nullable
    public static Endermite residue(ServerLevel level, BlockPos pos, double chance) {
        if (chance <= 0 || level.random.nextDouble() >= chance) return null;
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return null;
        if (io.github.rowena151.endoverhaul.home.Wards.warded(level, pos)) return null; // docs/08: a lit Ward Lantern by the gate
        if (level.getEntitiesOfClass(Endermite.class, new net.minecraft.world.phys.AABB(pos).inflate(16)).size() >= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.miteLocalCap())
            return null; // residue mites are kept: never let a busy gate fill up
        Endermite m = EntityType.ENDERMITE.create(level);
        if (m == null) return null;
        m.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(m)) return null; // no light rule: residue appears in daylight too
        net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(m, level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        if (m.isSpawnCancelled()) return null;
        // Kept past vanilla's two-minute lifespan, so mites gather at a gate that keeps degrading.
        m.setPersistenceRequired();
        return level.addFreshEntity(m) ? m : null;
    }

    /** A mite heads for the nearest thrown pearl in range, and keeps after its last position for a moment. */
    public static final class PearlLure extends Goal {
        private final Endermite mite;
        @Nullable private ThrownEnderpearl pearl;
        private double tx, ty, tz;
        private int linger;

        public PearlLure(Endermite mite) {
            this.mite = mite;
            setFlags(java.util.EnumSet.of(Flag.MOVE));
        }

        @Nullable
        private ThrownEnderpearl find() {
            int r = EndOverhaulConfig.miteLureRange();
            ThrownEnderpearl best = null;
            for (ThrownEnderpearl p : mite.level().getEntitiesOfClass(ThrownEnderpearl.class, new AABB(mite.blockPosition()).inflate(r)))
                if (best == null || p.distanceToSqr(mite) < best.distanceToSqr(mite)) best = p;
            return best;
        }

        private boolean biteAtHand() {
            return mite.getTarget() != null && mite.distanceToSqr(mite.getTarget()) < 16;
        }

        @Override
        public boolean canUse() {
            if (biteAtHand() || mite.getRandom().nextInt(reducedTickDelay(5)) != 0) return false; // a bite at hand comes first
            pearl = find();
            return pearl != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !biteAtHand() && (linger > 0 || (pearl != null && pearl.isAlive()));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            linger = 0;
        }

        @Override
        public void tick() {
            if (pearl != null && pearl.isAlive()) {
                tx = pearl.getX();
                ty = pearl.getY();
                tz = pearl.getZ();
                linger = 60; // where it came down: keep on for three seconds
            } else {
                pearl = find();
                if (pearl == null) linger--;
            }
            if (mite.tickCount % 5 == 0) mite.getNavigation().moveTo(tx, ty, tz, 1.2);
        }

        @Override
        public void stop() {
            pearl = null;
            linger = 0;
            mite.getNavigation().stop();
        }
    }
}
