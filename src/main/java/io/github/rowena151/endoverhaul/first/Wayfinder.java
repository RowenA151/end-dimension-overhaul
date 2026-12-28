package io.github.rowena151.endoverhaul.first;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModSounds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
 * Being led (research/end-ecosystem-blocks-v2-2026-12-15.md, "The First: roles"; 1.0.0: wells, not gates): give any of
 * the First a Bottled Void Mote and one walks you to the next First well within {@code firstWells.wayfinderRange}, waiting when
 * you fall behind and phasing across the void where there is no ground to walk, then phases home to its own well.
 */
public final class Wayfinder {
    private Wayfinder() {}

    /** The side a Wayfinder stone's rod points to reach (dx, dz) away, by the larger axis (ties go east or west). */
    public static net.minecraft.core.Direction pointing(int dx, int dz) {
        return Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.WEST)
                : (dz > 0 ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.NORTH);
    }

    /** Where {@code f} would lead a player: the next well on, never its own (or the one it stands by); null if none is in reach. */
    @Nullable
    public static BlockPos target(ServerLevel sl, TheFirst f) {
        BlockPos from = f.home() != null ? f.home() : f.blockPosition();
        return Wells.nearest(sl, from.getX(), from.getZ(), EndOverhaulConfig.rodWayfinderIgnoreWithin())
                .map(w -> new BlockPos(w.x(), (int) f.getY(), w.z())).orElse(null);
    }

    /** A player used something on one of the First: PASS unless it is a Bottled Void Mote, in the End. */
    public static InteractionResult offer(TheFirst asked, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModMotes.BOTTLED_VOID_MOTE.get())) return InteractionResult.PASS;
        if (!Level.END.equals(asked.level().dimension())) return InteractionResult.PASS;
        if (!(asked.level() instanceof ServerLevel sl)) return InteractionResult.SUCCESS; // before any refusal: a client told FAIL goes on to throw the mote
        if (asked.mourning()) return InteractionResult.FAIL;
        TheFirst f = guide(sl, asked);
        if (f.escorting()) return InteractionResult.FAIL;
        BlockPos next = target(sl, f);
        if (next == null) {
            player.displayClientMessage(Component.translatable("message.endoverhaul.wayfinder.none"), true);
            f.playAction("flicker");
            return InteractionResult.FAIL;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (stack.isEmpty()) player.setItemInHand(hand, bottle);
            else if (!player.getInventory().add(bottle)) player.drop(bottle, false);
        }
        f.escort(player, next);
        f.playAction("offering");
        f.speak();
        sl.sendParticles(io.github.rowena151.endoverhaul.registry.ModWeather.VOID_SPARK.get(), f.getX(), f.getY() + 1.5, f.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
        return InteractionResult.SUCCESS;
    }

    /** Who sets off when {@code asked} is given a mote: itself, but for a Wellkeeper, who stays by its well, another of its First if one is free. */
    public static TheFirst guide(ServerLevel sl, TheFirst asked) {
        var heart = asked.role() == FirstRole.WELLKEEPER ? asked.heart() : null;
        if (heart == null) return asked;
        return heart.first(sl).stream().filter(k -> k != asked && k.isAlive() && !k.mourning() && !k.escorting())
                .min(java.util.Comparator.<TheFirst>comparingInt(k -> k.distanceToSqr(asked) > 12 * 12 ? 2 : k.role() == FirstRole.WAYFINDER ? 0 : 1).thenComparingDouble(k -> k.distanceToSqr(asked)))
                .orElse(asked);
    }

    /** Where to stand next on the way: up to {@code step} blocks toward the target, on top of the ground there; null over the void or in an active domain. */
    @Nullable
    static Vec3 waypoint(ServerLevel sl, Vec3 from, BlockPos to, double step) {
        Vec3 d = new Vec3(to.getX() + 0.5 - from.x, 0, to.getZ() + 0.5 - from.z);
        double len = d.length();
        Vec3 p = len <= step ? Vec3.atBottomCenterOf(to) : from.add(d.scale(step / len));
        BlockPos col = BlockPos.containing(p);
        if (!sl.isLoaded(col) || io.github.rowena151.endoverhaul.domain.Domains.isActive(sl, p.x, p.z)) return null; // never into a domain
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(sl, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, col.getX(), col.getZ());
        if (y <= sl.getMinBuildHeight() + 1) return null;
        return new Vec3(col.getX() + 0.5, y, col.getZ() + 0.5);
    }

    /** Leads its player to the next well: walks, waits for them, phases over gaps, then goes home. */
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
            double toGate = Math.hypot(f.getX() - target.getX() - 0.5, f.getZ() - target.getZ() - 0.5);
            if (toGate < 6) {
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
                sl.playSound(null, f.blockPosition(), ModSounds.FIRST_BLESS.get(), SoundSource.NEUTRAL, 1.2F, 1.0F);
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
