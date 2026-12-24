package io.github.rowena151.endoverhaul.under;

import io.github.rowena151.endoverhaul.config.UnderConfig;
import io.github.rowena151.endoverhaul.domain.Domains;
import io.github.rowena151.endoverhaul.nest.Nests;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;

/**
 * What keeps a Lantern Hollow full of moths, on each of its roosts' ticks: a roost whose moths strayed far off after a night
 * out gets them back by day, as many as the life there now allows; ones killed or taken away only one a day ({@link RoostLosses}). And while a player is near a
 * few moths are always out fluttering in the hollow, day and night. Only for a hollow's own roosts: one a player hung
 * fills by moths coming home and hatching alone.
 */
public final class RoostLife {
    private RoostLife() {}

    /** The room a hollow's moths flutter in: its dome's box. */
    static AABB room(CaveSites.Site s) {
        double rx = s.rx() * 1.2, rz = s.rz() * 1.2;
        return new AABB(s.x() - rx, s.floor() - 1, s.z() - rz, s.x() + rx, s.top() + 4, s.z() + rz);
    }

    /** One tick of the roost at {@code pos} in hollow {@code s}. */
    static void tick(ServerLevel level, BlockPos pos, CaveSites.Site s, boolean night) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        boolean alive = Domains.life(level, s.x(), s.z()) >= UnderConfig.lanternAlivePotential() || flowerBelow(level, pos, s.floor());
        keep(level, pos, room(s), alive, playerNear(level, pos, UnderConfig.roostCompanyRange()), night);
    }

    /** What {@link #tick} does, for a hollow {@code room} with life or without, a player near or not. Public for tests. */
    public static void keep(ServerLevel level, BlockPos pos, AABB room, boolean alive, boolean near, boolean night) {
        int most = alive ? UnderConfig.mothsOutAlive() : UnderConfig.mothsOutQuiet();
        boolean sparse = near && flying(level, room) < most;
        if (!Nests.kept(level.getBlockState(pos)) && level.random.nextDouble() < UnderConfig.roostTickInterval() / (double) UnderConfig.roostRestockTicks()) {
            int lost = RoostLosses.get(level).lost(pos, level.getGameTime());
            // too few in the dome with someone there to see it: any roost may hold one more, whatever its share
            int allowed = (sparse ? Math.max(1, allowed(pos, alive)) : allowed(pos, alive)) - lost;
            if (!night) restock(level, pos, allowed);
            // by night the roost's own are up on the island: one that stays in the dome comes to an empty roost
            else if (sparse && lost < UnderConfig.roostCapacity() && level.getBlockState(pos).getValue(MothRoostBlock.MOTHS) == 0) add(level, pos);
        }
        if (near) company(level, pos, room, most);
    }

    /** The moths flying (or resting) in {@code room}, those on their way out for the night not counted. */
    private static int flying(ServerLevel level, AABB room) {
        return level.getEntitiesOfClass(ChorusMoth.class, room, m -> !MothFlights.leaving(m)).size();
    }

    private static void add(ServerLevel level, BlockPos pos) {
        var b = level.getBlockState(pos);
        level.setBlockAndUpdate(pos, b.setValue(MothRoostBlock.MOTHS, b.getValue(MothRoostBlock.MOTHS) + 1));
    }

    /** Whether a chorus flower stands under the roost, within {@code hatchFlowerRange} blocks to each side: planting some brings a quiet hollow's moths back. */
    private static boolean flowerBelow(ServerLevel level, BlockPos pos, int floor) {
        int r = UnderConfig.roostHatchFlowerRange();
        for (BlockPos p : BlockPos.betweenClosed(pos.getX() - r, floor, pos.getZ() - r, pos.getX() + r, pos.getY(), pos.getZ() + r))
            if (level.getBlockState(p).is(net.minecraft.world.level.block.Blocks.CHORUS_FLOWER)) return true;
        return false;
    }

    /** The moths a roost keeps: full where there is life (or a flower below), else a single one in {@code quietRoostShare} of them (by place) and none in the rest. */
    static int allowed(BlockPos pos, boolean alive) {
        if (alive) return UnderConfig.roostCapacity();
        long h = net.minecraft.util.Mth.getSeed(pos);
        return ((h >>> 16) & 1023) / 1024.0 < UnderConfig.lanternQuietShare() ? 1 : 0;
    }

    /** One moth back in the roost if it and those of its moths still about (not the ones that are somebody's now) are fewer than {@code allowed}. Public for tests. */
    public static boolean restock(ServerLevel level, BlockPos pos, int allowed) {
        var b = level.getBlockState(pos);
        if (!(b.getBlock() instanceof MothRoostBlock) || !MothRoostBlock.hasRoom(b)) return false;
        int in = b.getValue(MothRoostBlock.MOTHS);
        if (in >= allowed) return false;
        AABB about = new AABB(pos).inflate(MothFlights.homeRange()).setMinY(level.getMinBuildHeight()).setMaxY(level.getMaxBuildHeight());
        if (in + level.getEntitiesOfClass(ChorusMoth.class, about, m -> m.isAlive() && !m.isPersistenceRequired() && pos.equals(MothFlights.home(m))).size() >= allowed) return false;
        add(level, pos);
        return true;
    }

    /**
     * Lets one moth out of the roost to flutter about for a while, if fewer than {@code most} fly in {@code room} (those on
     * their way out for the night not counted). Returns it, or null. Public for tests.
     */
    @Nullable
    public static ChorusMoth company(ServerLevel level, BlockPos pos, AABB room, int most) {
        var b = level.getBlockState(pos);
        if (!(b.getBlock() instanceof MothRoostBlock) || b.getValue(MothRoostBlock.MOTHS) <= 0) return null;
        if (flying(level, room) >= most) return null;
        ChorusMoth m = MothRoostBlock.letOut(level, pos, MobSpawnType.TRIGGERED);
        if (m == null) return null;
        int stay = UnderConfig.mothStayTicks();
        MothFlights.stayOut(m, level.getGameTime() + stay + level.random.nextInt(stay));
        level.setBlockAndUpdate(pos, b.setValue(MothRoostBlock.MOTHS, b.getValue(MothRoostBlock.MOTHS) - 1));
        return m;
    }

    /** Any player, a spectator too: whoever looks should see the hollow alive. */
    private static boolean playerNear(ServerLevel level, BlockPos pos, double range) {
        for (ServerPlayer p : level.players()) if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < range * range) return true;
        return false;
    }
}
