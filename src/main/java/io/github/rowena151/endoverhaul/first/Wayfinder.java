package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.LatticeGates;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The Wayfinder (research/end-ecosystem-blocks-v2-2026-12-15.md, "The First: roles"): give it a Bottled Void Mote and
 * it walks you to the nearest Lattice Gate within {@code first.wayfinderRange}, waiting when you fall behind and
 * phasing across the void where there is no ground to walk, then phases home to its well.
 */
public final class Wayfinder {
    private Wayfinder() {}

    /** The side a Wayfinder stone's rod points to reach (dx, dz) away, by the larger axis (ties go east or west). */
    public static net.minecraft.core.Direction pointing(int dx, int dz) {
        return Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.WEST)
                : (dz > 0 ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.NORTH);
    }

    /** The nearest Lattice Gate to (x, z) within {@code first.wayfinderRange}, skipping any closer than {@code ignoreWithin}; null if none. Pure lattice maths. */
    @Nullable
    public static LatticeGates.Gate nearestGate(long seed, int x, int z, double ignoreWithin) {
        LatticeGates.Gate best = null;
        double bestD = Double.MAX_VALUE;
        for (LatticeGates.Gate g : EndLattice.gates(seed).near(x, z, EndOverhaulConfig.wayfinderRange())) {
            double d = g.distance(x, z);
            if (d >= ignoreWithin && d < bestD) {
                best = g;
                bestD = d;
            }
        }
        return best;
    }

    /** A player used something on a Wayfinder: PASS unless it is a Bottled Void Mote. */
    public static InteractionResult offer(TheFirst f, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModMotes.BOTTLED_VOID_MOTE.get())) return InteractionResult.PASS;
        if (f.mourning()) return InteractionResult.FAIL;
        if (!(f.level() instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        if (f.escorting()) return InteractionResult.FAIL;
        if (!Level.END.equals(sl.dimension())) return InteractionResult.FAIL;
        var gates = EndLattice.gates(sl.getSeed()).near(f.getX(), f.getZ(), EndOverhaulConfig.wayfinderRange());
        if (gates.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.wayfinder.none"), true);
            f.playAction("flicker");
            return InteractionResult.FAIL;
        }
        double[] exit = LatticeGates.exit(gates.get(0));
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (stack.isEmpty()) player.setItemInHand(hand, bottle);
            else if (!player.getInventory().add(bottle)) player.drop(bottle, false);
        }
        f.escort(player, BlockPos.containing(exit[0], EndOverhaulConfig.latticeFloorY(), exit[1]));
        f.playAction("offering");
        f.speak();
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, f.getX(), f.getY() + 1.5, f.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
        return InteractionResult.SUCCESS;
    }

    /** Where to stand next on the way: up to {@code step} blocks toward the target, on top of the ground there; null over the void or in an active domain. */
    @Nullable
    static Vec3 waypoint(ServerLevel sl, Vec3 from, BlockPos to, double step) {
        Vec3 d = new Vec3(to.getX() + 0.5 - from.x, 0, to.getZ() + 0.5 - from.z);
        double len = d.length();
        Vec3 p = len <= step ? Vec3.atBottomCenterOf(to) : from.add(d.scale(step / len));
        BlockPos col = BlockPos.containing(p);
        if (!sl.isLoaded(col) || io.github.rowena151.endoverhaul.domain.Domains.isActive(sl, p.x, p.z)) return null; // never into a domain
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, col.getX(), col.getZ());
        if (y <= sl.getMinBuildHeight() + 1) return null;
        return new Vec3(col.getX() + 0.5, y, col.getZ() + 0.5);
    }

    /** Leads its player to the gate: walks, waits for them, phases over gaps, then goes home. */
    public static final class EscortGoal extends Goal {
        private final TheFirst f;
        private int stuck, repath, failed;
        @Nullable
        private Vec3 lastPos;

        public EscortGoal(TheFirst f) {
            this.f = f;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return f.escorting();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            f.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (!(f.level() instanceof ServerLevel sl)) return;
            BlockPos target = f.escortTarget();
            Player p = f.escortPlayer();
            int ticks = f.tickEscort();
            // Lost: the player left, died, went too far behind, or the walk went on too long.
            if (target == null || p == null || !p.isAlive() || p.level() != sl || p.distanceToSqr(f) > 96 * 96 || ticks > EndOverhaulConfig.wayfinderEscortTicks()) {
                finish(sl, false);
                return;
            }
            double toGate = Math.sqrt(f.distanceToSqr(Vec3.atBottomCenterOf(target)));
            if (toGate < 5) {
                finish(sl, true);
                return;
            }
            // Falling behind: it stops and turns to wait.
            if (p.distanceToSqr(f) > 14 * 14) {
                f.getNavigation().stop();
                f.getLookControl().setLookAt(p);
                stuck = 0;
                return;
            }
            f.getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 2, target.getZ() + 0.5);
            Vec3 here = f.position();
            if (lastPos != null && here.distanceToSqr(lastPos) < 0.01 && f.getNavigation().isDone()) stuck++;
            else stuck = 0;
            lastPos = here;
            if (--repath <= 0 || f.getNavigation().isDone()) {
                repath = 40;
                Vec3 w = waypoint(sl, here, target, 20);
                if (w == null || !f.getNavigation().moveTo(w.x, w.y, w.z, 1.0)) {
                    stuck += 10;
                    if (++failed > 30) { // no way on at all (a domain in the way): it gives up
                        finish(sl, false);
                        return;
                    }
                } else failed = 0;
            }
            // No ground to walk: a hop out of phase across, toward the gate, with the player close.
            if (stuck >= 40 && p.distanceToSqr(f) < 24 * 24) {
                stuck = 0;
                for (double step : new double[] {24, 16, 10, 32})
                    for (int i = 0; i < 4; i++) {
                        Vec3 w = waypoint(sl, here, target, step + i);
                        if (w != null && f.phaseTo(w.x, w.y, w.z)) {
                            f.getNavigation().stop();
                            return;
                        }
                    }
            }
        }

        private void finish(ServerLevel sl, boolean arrived) {
            Player p = f.escortPlayer();
            if (arrived && p != null) {
                p.displayClientMessage(Component.translatable("message.endoverhaul.wayfinder.here"), true);
                sl.playSound(null, f.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.2F, 0.7F);
            }
            // Home again, the way the First travel: out of phase, back by its well.
            BlockPos home = f.home();
            f.endEscort();
            if (home != null && f.distanceToSqr(Vec3.atCenterOf(home)) > 32 * 32 && sl.isLoaded(home))
                for (int i = 0; i < 16; i++) {
                    double x = home.getX() + f.getRandom().nextInt(9) - 4 + 0.5, z = home.getZ() + f.getRandom().nextInt(9) - 4 + 0.5;
                    if (!io.github.rowena151.endoverhaul.domain.Domains.isActive(sl, x, z) && f.phaseTo(x, home.getY() + 1, z)) break;
                }
        }
    }
}
