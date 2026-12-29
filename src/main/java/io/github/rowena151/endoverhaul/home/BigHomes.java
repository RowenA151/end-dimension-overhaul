package io.github.rowena151.endoverhaul.home;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.dragon.RagwingNest;
import io.github.rowena151.endoverhaul.dragon.WildNest;
import io.github.rowena151.endoverhaul.registry.ModHomes;
import io.github.rowena151.endoverhaul.skylife.SkySpawner;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Lays hearts in nests, brings owners out of them, and sends them after whoever breaks a heart. Server thread only. */
public final class BigHomes {
    private BigHomes() {}

    /** The Ragwing nest just laid at {@code nest} gets its heart, the first time only: a nest whose heart is gone stays without. */
    public static void ragwing(ServerLevel end, long domainKey, BlockPos nest) {
        Homes homes = Homes.get(end);
        if (homes.peek(Homes.ragwing(domainKey)) != null) return;
        BlockPos heart = heartIn(end, nest, WildNest.way(end.getSeed(), nest.getX(), nest.getZ()), WildNest.radius(), (x, z) -> WildNest.ground(end, x, z));
        homes.laid(homes.of(Homes.ragwing(domainKey), HomeKind.RAGWING, 1), nest, place(end, heart, HomeKind.RAGWING));
    }

    /**
     * A place for a heart in a nest of boughs round {@code nest}: against the rim across from the way in, clear of the bare
     * middle where the dragon lies; in the very middle where there is no other room, so that no nest is without.
     */
    static BlockPos heartIn(ServerLevel level, BlockPos nest, double way, int radius, IntBinaryOperator ground) {
        for (double out = RagwingNest.BARE + 1.2; out < radius - 1.5; out += 0.8)
            for (int k = 0; k < 12; k++) {
                double a = way + Math.PI + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * 0.3;
                int x = nest.getX() + (int) Math.round(Math.cos(a) * out), z = nest.getZ() + (int) Math.round(Math.sin(a) * out);
                BlockPos at = new BlockPos(x, ground.applyAsInt(x, z), z);
                if (Math.abs(at.getY() - nest.getY()) <= 3 && room(level, at)) return at;
            }
        return nest;
    }

    /** Whether a heart can lie at {@code at}: on something solid, and nothing there but air or what lies loose. */
    static boolean room(ServerLevel level, BlockPos at) {
        BlockState s = level.getBlockState(at);
        return !s.hasBlockEntity() && s.getFluidState().isEmpty() && (s.isAir() || s.getCollisionShape(level, at).isEmpty() || WildNest.loose(s))
                && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP);
    }

    static BlockPos place(ServerLevel level, BlockPos at, HomeKind kind) {
        level.setBlock(at, ModHomes.BROOD_HEART.get().defaultBlockState().setValue(BroodHeartBlock.KIND, kind).setValue(BroodHeartBlock.OWNER, BroodHeartBlock.Owner.LIVING), Block.UPDATE_CLIENTS);
        return at;
    }

    /** Those owners of {@code h} that live and are not about already, brought in by {@code spots} (each asked where it may come; null: nowhere). */
    public static <T extends Mob & HomeTie.Dweller> List<T> bring(ServerLevel level, Homes.Home h, EntityType<T> type, java.util.function.IntFunction<Vec3> spots) {
        Homes homes = Homes.get(level);
        List<T> out = new ArrayList<>();
        if (!homes.lived(h, level.getGameTime()) || level.getGameTime() < h.lentUntil) return out;
        for (int i = 0; i < h.state.owners(); i++) {
            if (!h.state.alive(i) || homes.out(level, h, i) != null) continue;
            Vec3 at = spots.apply(i);
            T m = at == null ? null : SkySpawner.add(level, type, at);
            if (m == null) continue;
            if (h.state.health(i) < m.getHealth()) m.setHealth(h.state.health(i));
            m.setTrust(h.trust[i]);
            HomeTie.tie(level, m, h, i);
            out.add(m);
        }
        return out;
    }

    /** {@code by} is about to break or take the heart at {@code pos}: its living owners come for them. */
    static void heartBroken(ServerLevel level, BlockPos pos, Player by) {
        Homes homes = Homes.get(level);
        Homes.Home h = homes.byHeart(pos);
        if (h == null || by.isCreative() || by.isSpectator() || level.getDifficulty() == Difficulty.PEACEFUL
                || homes.pulse(level, pos).owner() != BroodHeartBlock.Owner.LIVING) return;
        comeFor(level, h, pos, by);
        EndOverhaul.LOGGER.debug("The heart of {} was broken; its owners go for {}", h.key, by.getScoreboardName());
    }

    /** {@code h}'s living owners come for {@code by}, to the heart at {@code pos}. */
    static void comeFor(ServerLevel level, Homes.Home h, BlockPos pos, Player by) {
        Homes homes = Homes.get(level);
        if (h.kind == HomeKind.RAGWING) {
            ClusterDragon d = ClusterFights.find(level, Homes.domainOf(h));
            if (d != null && d.isAlive()) d.huntFor(by, h.nest, HomesConfig.angerTicks());
            return;
        }
        // one that is away comes back for this, also one too far off to hunt (over an empty Eyrie far below)
        for (int i = 0; i < h.state.owners(); i++)
            if (homes.out(level, h, i) instanceof io.github.rowena151.endoverhaul.skylife.SkyDragon d && d.level() == level && !d.isHunting() && !d.isVehicle()
                    && d.distanceToSqr(Vec3.atCenterOf(pos)) > net.minecraft.util.Mth.square((double) io.github.rowena151.endoverhaul.config.SkyLifeConfig.huntRange())) d.discard();
        SkyHomes.callHome(level, h, pos);
        for (int i = 0; i < h.state.owners(); i++)
            if (homes.out(level, h, i) instanceof HomeTie.Dweller d) d.avenge(by);
    }
}
