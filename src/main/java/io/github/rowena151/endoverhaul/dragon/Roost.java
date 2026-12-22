package io.github.rowena151.endoverhaul.dragon;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.lattice.CellPos;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * The Roost, while its dragon lives and someone stands in it: an End storm of lightning on the pillars and the perch,
 * faster as crystals fall, and a Dragon Scale shed once a perch cycle. (The dragon trails its XP itself; thicker
 * breath is in {@code domain.Breath}.)
 */
public final class Roost {
    private Roost() {}

    /** How far players see and hear the storm. */
    private static final double STORM_SEEN = 256;

    /** Per-fight timers in ticks, and counts for tests. */
    public static final class Timers {
        int storm = -1;
        int scale = -1;
        int crystals = -1;
        public int strikes;
        public int shed;
    }

    /**
     * Runs {@code ticks} ticks of the Roost around the perch at End (x, z) = {@code perch} of cell {@code cell}, whose
     * living dragon is {@code d}. Only call it while a player is in the Roost and the perch's chunk is loaded.
     */
    public static void tick(ServerLevel end, CellPos cell, int[] perch, ClusterDragon d, Timers t, int ticks) {
        int crystals = d.crystalsAlive();
        if (t.storm < 0 || crystals != t.crystals) {
            // A falling crystal quickens the storm at once, not after the strike already due.
            int next = nextStorm(end, crystals);
            t.storm = t.storm < 0 ? next : Math.min(t.storm, next);
            t.crystals = crystals;
        }
        if ((t.storm -= ticks) <= 0) {
            BlockPos at = stormTarget(end, cell, perch);
            if (at != null) {
                strike(end, at);
                t.strikes++;
            }
            t.storm = nextStorm(end, crystals);
        }
        shedOverTime(end, perch, d, t, ticks);
    }

    /** Now and then a scale falls from {@code d} at its perch or nest, unless enough lie there already. A wild dragon's nest runs only this. */
    public static void shedOverTime(ServerLevel end, int[] perch, ClusterDragon d, Timers t, int ticks) {
        if (t.scale < 0) t.scale = nextScale(end);
        if ((t.scale -= ticks) <= 0) {
            if (looseScales(end, perch) < EndOverhaulConfig.maxLooseScales() && shedScale(end, d, perch) != null) t.shed++;
            t.scale = nextScale(end);
        }
    }

    private static int nextStorm(ServerLevel end, int crystals) {
        int base = DragonArena.stormInterval(crystals, EndOverhaulConfig.pillarCount(), EndOverhaulConfig.stormCalm(), EndOverhaulConfig.stormWild());
        return base / 2 + end.random.nextInt(base + 1);
    }

    private static int nextScale(ServerLevel end) {
        int min = EndOverhaulConfig.scaleShedMin(), max = EndOverhaulConfig.scaleShedMax();
        return min + end.random.nextInt(max - min + 1);
    }

    private static int looseScales(ServerLevel end, int[] perch) {
        int r = EndOverhaulConfig.roostRadius();
        AABB box = new AABB(perch[0] - r, end.getMinBuildHeight(), perch[1] - r, perch[0] + r, end.getMaxBuildHeight(), perch[1] + r);
        return end.getEntitiesOfClass(ItemEntity.class, box, i -> i.getItem().is(ModItems.DRAGON_SCALE.get())).size();
    }

    /** A pillar top or the perch, picked at random; null if its column is not loaded or is void. */
    public static BlockPos stormTarget(ServerLevel end, CellPos cell, int[] perch) {
        List<DragonArena.Pillar> pillars = io.github.rowena151.endoverhaul.worldgen.EyriePillars.of(end.getSeed(),
                io.github.rowena151.endoverhaul.lattice.EndLattice.get(end.getServer()).cluster(cell));
        int pick = end.random.nextInt(pillars.size() + 1);
        int x = perch[0], z = perch[1];
        if (pick < pillars.size()) {
            x += pillars.get(pick).dx();
            z += pillars.get(pick).dz();
        }
        return ground(end, x, z);
    }

    /** Top of the loaded, non-void column at (x, z), or null. */
    public static BlockPos ground(ServerLevel end, int x, int z) {
        if (!end.hasChunk(x >> 4, z >> 4)) return null;
        int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING, x, z);
        return y <= end.getMinBuildHeight() + 5 ? null : new BlockPos(x, y, z);
    }

    /**
     * A storm strike: a lightning bolt shown only to players near the Roost. No server entity exists, so there is no
     * fire, no damage, no conversions, no lightning rods or copper, and no advancement; the client's bolt removes itself.
     */
    public static int strike(ServerLevel end, BlockPos at) {
        return strike(end, at, EntityType.LIGHTNING_BOLT);
    }

    /** As {@link #strike(ServerLevel, BlockPos)}, with a bolt of {@code type} (a Dragon Storm's purple lightning). */
    public static int strike(ServerLevel end, BlockPos at, EntityType<? extends LightningBolt> type) {
        LightningBolt bolt = type.create(end);
        if (bolt == null) return 0;
        bolt.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        var packet = new ClientboundAddEntityPacket(bolt, 0, at);
        int sent = 0;
        for (ServerPlayer p : end.players()) {
            if (p.distanceToSqr(bolt) <= STORM_SEEN * STORM_SEEN) {
                p.connection.send(packet);
                sent++;
            }
        }
        return sent;
    }

    /** One Dragon Scale falls onto the perch (or under the dragon, if it is over the Roost); null if nowhere is loaded. */
    public static ItemEntity shedScale(ServerLevel end, ClusterDragon d, int[] perch) {
        BlockPos at = null;
        if (DragonArena.inRoost(d.getX(), d.getZ(), perch[0], perch[1], EndOverhaulConfig.roostRadius())) at = ground(end, d.getBlockX(), d.getBlockZ());
        if (at == null) at = ground(end, perch[0], perch[1]);
        if (at == null) return null;
        ItemEntity item = new ItemEntity(end, at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5, new ItemStack(ModItems.DRAGON_SCALE.get()));
        item.setExtendedLifetime();
        end.addFreshEntity(item);
        d.playAction("shed_scale");
        return item;
    }
}
