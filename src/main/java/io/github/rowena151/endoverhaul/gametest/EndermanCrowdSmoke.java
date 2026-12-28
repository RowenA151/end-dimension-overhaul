package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.config.EndFolkConfig;
import io.github.rowena151.endoverhaul.endfolk.EndermanCrowd;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.EventHooks;

/**
 * {@link EndermanCrowd}: Endermen are offered near a player until there are as many as the land's life allows, whatever
 * stands near another player; another mod's monsters up to the number vanilla's mix would hold.
 */
final class EndermanCrowdSmoke {
    private EndermanCrowdSmoke() {}

    private static boolean offered(ServerLevel end, BlockPos at, EntityType<?> type) {
        var list = WeightedRandomList.create(new SpawnerData(EntityType.ENDERMAN, 10, 4, 4), new SpawnerData(EntityType.ENDERMITE, 1, 1, 1));
        EventHooks.getPotentialSpawns(end, MobCategory.MONSTER, at, list); // what the game asks before each pick
        return !EndermanCrowd.refuses(end, at, type);
    }

    /** Sets {@code type} down at {@code at} until none is offered there any more; how many that took. */
    private static int fill(ServerLevel end, BlockPos at, EntityType<? extends Mob> type, List<Mob> set) {
        int n = 0;
        for (; offered(end, at, type); n++) {
            if (n > 80) throw new IllegalStateException("no end to " + type + " at " + at);
            Mob m = type.create(end);
            m.moveTo(at.getX() + 0.5, 150, at.getZ() + 0.5, 0, 0);
            if (!end.addFreshEntity(m)) throw new IllegalStateException("could not set down " + type);
            set.add(m);
        }
        return n;
    }

    private static void same(String what, int is, int should) {
        if (is != should) throw new IllegalStateException(what + ": " + is + " instead of " + should);
    }

    static void check(ServerLevel end, ClusterLattice l) {
        var c = l.cluster(0, 0);
        int e = l.settings().endScale();
        BlockPos alive = new BlockPos(c.centerX() * e + 200, 80, c.centerZ() * e), quiet = null;
        for (int r = 2000; r < 20000 && quiet == null; r += 500)
            for (int k = 0; k < 16 && quiet == null; k++) {
                BlockPos p = BlockPos.containing(Math.cos(k * Math.PI / 8) * r, 80, Math.sin(k * Math.PI / 8) * r);
                if (EndermanCrowd.landLife(end, p.getX(), p.getZ()) == 0) quiet = p;
            }
        if (quiet == null || EndermanCrowd.landLife(end, alive.getX(), alive.getZ()) < 0.9) throw new IllegalStateException("no place to look at: alive " + alive + ", quiet " + quiet);
        double few = EndFolkConfig.endermanShareAlive(), many = EndFolkConfig.endermanShareQuiet();
        int cap = MobCategory.MONSTER.getMaxInstancesPerChunk();
        ChunkPos in = new ChunkPos(alive);
        int atAlive = EndermanCrowd.most(EndermanCrowd.landLife(end, in.getMiddleBlockX(), in.getMiddleBlockZ()), cap, many, few);
        end.getChunk(alive);
        end.getChunk(quiet);
        List<Mob> set = new ArrayList<>();
        List<FakeGuest> guests = new ArrayList<>();
        try {
            for (BlockPos at : List.of(alive, quiet)) {
                FakeGuest g = new FakeGuest(end.getServer(), end, "crowd_" + guests.size(), GameType.CREATIVE);
                guests.add(g);
                g.player.teleportTo(end, at.getX() + 0.5, 200, at.getZ() + 0.5, 0, 0);
                g.player.hasChangedDimension();
            }
            if (offered(end, alive, EntityType.ENDERMAN)) throw new IllegalStateException("they spawn round one who has only just come, before those already there are loaded");
            offered(end, alive, EntityType.ENDERMITE); // the first asking notes it as on offer
            if (!offered(end, alive, EntityType.ENDERMITE)) throw new IllegalStateException("another mod's monsters wait with them");
            for (FakeGuest g : guests) EndermanCrowd.settle(g.player);
            // some may live in the land the checks before this one made
            int here = EndermanCrowd.near(guests.get(0).player), there = EndermanCrowd.near(guests.get(1).player);
            int put = fill(end, alive, EntityType.ENDERMAN, set);
            same("Endermen in a living domain", here + put, Math.max(here, atAlive));
            same("counted anew", EndermanCrowd.near(guests.get(0).player), here + put);
            if (there < EndermanCrowd.most(0, cap, many, few) && !offered(end, quiet, EntityType.ENDERMAN)) throw new IllegalStateException("one player's Endermen keep them from another");
            if (!offered(end, alive, EntityType.ENDERMITE)) throw new IllegalStateException("another mod's monsters are held back with them");
            fill(end, alive, EntityType.ENDERMITE, set);
            int others = (int) set.stream().filter(m -> m.getType() == EntityType.ENDERMITE).count();
            if (others > EndermanCrowd.mostOthers(cap, 10, 1)) throw new IllegalStateException(others + " others took the room the Endermen left");
            if (there < atAlive) same("Endermen in quiet land", there + fill(end, quiet, EntityType.ENDERMAN, set), EndermanCrowd.most(0, cap, many, few));
            // the game itself brings no more either
            int full = EndermanCrowd.near(guests.get(1).player);
            for (int i = 0; i < 400; i++) {
                int x = quiet.getX() + end.random.nextInt(96) - 48, z = quiet.getZ() + end.random.nextInt(96) - 48;
                NaturalSpawner.spawnCategoryForPosition(MobCategory.MONSTER, end, new BlockPos(x, end.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15) + 1, z));
            }
            if (full >= EndermanCrowd.most(0, cap, many, few)) same("Endermen after 400 tries of the game's own", EndermanCrowd.near(guests.get(1).player), full);
            // one that dies makes room at once
            if (put > 0) {
                set.get(0).discard();
                if (!offered(end, alive, EntityType.ENDERMAN)) throw new IllegalStateException("one is gone and none may follow");
            }
        } finally {
            set.forEach(Mob::discard);
            guests.forEach(g -> end.getServer().getPlayerList().remove(g.player));
        }
    }
}
