package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.RiftGateBlock;
import io.github.rowena151.endoverhaul.block.RiftGateBlockEntity;
import io.github.rowena151.endoverhaul.domain.HeartSync;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.Satellite;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.rift.RiftGates;
import io.github.rowena151.endoverhaul.rift.RiftNetwork;
import io.github.rowena151.endoverhaul.rift.RiftRegistry;
import io.github.rowena151.endoverhaul.sky.SkyGraph;
import io.github.rowena151.endoverhaul.structure.RiftCryptPiece;
import io.github.rowena151.endoverhaul.structure.RiftWaystonePiece;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** V1-F: a satellite's extra Rift Gates (their waystone and crypt built for real, linked and lit) and Heart clouds. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class RiftExtraGameTests {
    private RiftExtraGameTests() {}

    /** Builds a piece whole (every chunk it spans), as world generation would. */
    private static void build(ServerLevel level, StructurePiece piece) {
        BoundingBox b = piece.getBoundingBox();
        for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
            for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                ChunkPos cp = new ChunkPos(cx, cz);
                BoundingBox clip = new BoundingBox(cp.getMinBlockX(), b.minY(), cp.getMinBlockZ(), cp.getMaxBlockX(), b.maxY(), cp.getMaxBlockZ());
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(1), clip, cp, b.getCenter());
            }
    }

    private static BlockPos findGate(ServerLevel level, BoundingBox b, UUID pair) {
        for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
            if (level.getBlockEntity(p) instanceof RiftGateBlockEntity be && pair.equals(be.pair())) return p.immutable();
        return null;
    }

    private static void clear(ServerLevel level, BoundingBox b) {
        for (Entity e : level.getEntities((Entity) null, AABB.of(b).inflate(2), e -> !(e instanceof ServerPlayer))) e.discard();
        for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
            if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
    }

    /**
     * A satellite's waystone and an extra gate's crypt, built by their pieces high over the test: each sets its half
     * lit, carrying the pair and the gate's ref; touched, the pair joins the network unchained, a pearl carries a player
     * from the waystone into the crypt, and both halves are stars.
     */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void extraGateGeneratesAndLinks(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long seed = level.getSeed();
        Satellite sat = EndLattice.get(level.getServer()).cluster(0, 0).satellites().get(0);
        BlockPos base = h.absolutePos(new BlockPos(2, 140, 2));
        RiftExtras.Extra x = new RiftExtras.Extra(sat, 1, RiftExtras.Kind.CRYPT, base.getX(), base.getZ(), base.getX() + 48, base.getZ());
        UUID pair = x.pair(seed);
        RiftWaystonePiece near = new RiftWaystonePiece(base, seed, x, false, false);
        RiftCryptPiece crypt = new RiftCryptPiece(new BlockPos(base.getX() + 48, base.getY(), base.getZ()), seed, x, 10);
        try {
            build(level, near);
            build(level, crypt);
            BlockPos a = findGate(level, near.getBoundingBox(), pair), b = findGate(level, crypt.getBoundingBox(), pair);
            h.assertTrue(a != null && b != null, "a half is missing: waystone " + a + ", crypt " + b);
            h.assertTrue(!level.getBlockState(a).getValue(RiftGateBlock.CHAINED) && !level.getBlockState(b).getValue(RiftGateBlock.CHAINED), "an extra gate is chained");
            h.assertTrue(((RiftGateBlockEntity) level.getBlockEntity(b)).side() == 1 && x.ref().equals(((RiftGateBlockEntity) level.getBlockEntity(b)).extra()),
                    "the crypt's half is not side 1 of the extra gate");
            h.assertTrue(level.getEntitiesOfClass(Shulker.class, AABB.of(crypt.getBoundingBox())).size() >= 1, "no shulker lurks in the crypt");
            RiftGates.resolve(level, a);
            RiftGates.resolve(level, b);
            RiftNetwork.Pair p = RiftRegistry.network(level.getServer()).pair(pair).orElseThrow();
            h.assertTrue(x.ref().equals(p.extra()) && !p.chained() && p.lattice() == null, "the pair did not join as an extra gate");
            // In the test's Overworld it must be tuned there (in the End it works as it stands).
            RiftRegistry.edit(level.getServer(), n -> n.tune(pair, Level.OVERWORLD.location().toString()));
            h.assertTrue(RiftRegistry.network(level.getServer()).canTravel(pair, 0) == RiftNetwork.Refusal.NONE, "the link does not carry");
            @SuppressWarnings("removal")
            ServerPlayer pl = h.makeMockServerPlayerInLevel();
            pl.setGameMode(GameType.SURVIVAL);
            pl.teleportTo(level, a.getX() + 0.5, a.getY() + 1, a.getZ() + 0.5, 0, 0);
            h.assertTrue(RiftGates.travel(level, a, pl), "the waystone did not carry the player");
            h.assertTrue(pl.position().distanceTo(Vec3.atCenterOf(b)) < 4, "the player did not land at the crypt's gate: " + pl.position());
            level.getServer().getPlayerList().remove(pl);
            var stars = RiftExtraGates.stars(level.getServer());
            long id0 = SkyGraph.halfId(pair, 0), id1 = SkyGraph.halfId(pair, 1);
            h.assertTrue(stars.stream().anyMatch(s -> s.node().id() == id0) && stars.stream().anyMatch(s -> s.node().id() == id1),
                    "the extra gate's halves are not stars");
            // The network's own lights leave it to the extra gates' source: no star twice.
            h.assertTrue(io.github.rowena151.endoverhaul.sky.SkySync.placed(level.getServer()).stream().filter(s -> s.node().id() == id0).count() == 1,
                    "an extra gate shows twice in the sky");
            h.succeed();
        } finally {
            clear(level, near.getBoundingBox());
            clear(level, crypt.getBoundingBox());
            RiftRegistry.edit(level.getServer(), n -> {
                n.forget(pair, 0);
                n.forget(pair, 1);
                return null;
            });
        }
    }

    /** A shrine with nothing under it hangs over the void on its knot of End Stone, its gate lit at its middle. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void floatingShrineHoldsItsGate(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long seed = level.getSeed();
        Satellite sat = EndLattice.get(level.getServer()).cluster(0, 0).satellites().get(0);
        BlockPos base = h.absolutePos(new BlockPos(2, 160, 2));
        RiftExtras.Extra x = new RiftExtras.Extra(sat, 2, RiftExtras.Kind.SHRINE, base.getX() - 30, base.getZ(), base.getX(), base.getZ());
        RiftWaystonePiece shrine = new RiftWaystonePiece(base, seed, x, true, true);
        try {
            build(level, shrine);
            BlockPos g = findGate(level, shrine.getBoundingBox(), x.pair(seed));
            h.assertTrue(g != null && g.getX() == base.getX() && g.getZ() == base.getZ(), "the shrine's gate is not at its middle: " + g);
            h.assertTrue(level.getBlockState(g).is(ModRift.RIFT_GATE.get()), "no gate");
            h.assertTrue(!level.getBlockState(base.below(2)).isAir(), "the shrine has nothing under it");
            h.succeed();
        } finally {
            clear(level, shrine.getBoundingBox());
        }
    }

    private static int count(ServerLevel level, BoundingBox b, net.minecraft.world.level.block.Block block) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) if (level.getBlockState(p).is(block)) n++;
        return n;
    }

    /**
     * Gates that say what they are (2026-12-19): the Keeper's waystone is built apart (soul lanterns, chiselled End Stone,
     * a broken chain; no end rods), an ordinary one keeps its end rods; a far shrine has its builders' urn; and no crying
     * obsidian stands at any of them.
     */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void theKeepersWaystoneAndTheShrineUrnShow(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long seed = level.getSeed();
        Satellite sat = EndLattice.get(level.getServer()).cluster(0, 0).satellites().get(0);
        BlockPos base = h.absolutePos(new BlockPos(2, 180, 2));
        RiftExtras.Extra keeper = new RiftExtras.Extra(sat, 3, RiftExtras.Kind.TARGET, base.getX(), base.getZ(), base.getX() + 400, base.getZ() + 90);
        RiftExtras.Extra plain = new RiftExtras.Extra(sat, 1, RiftExtras.Kind.SHRINE, base.getX() + 20, base.getZ(), base.getX() + 60, base.getZ());
        RiftWaystonePiece k = new RiftWaystonePiece(base, seed, keeper, false, false);
        RiftWaystonePiece w = new RiftWaystonePiece(base.east(20), seed, plain, false, false);
        RiftWaystonePiece shrine = new RiftWaystonePiece(base.east(60), seed, plain, true, true);
        try {
            build(level, k);
            build(level, w);
            build(level, shrine);
            h.assertTrue(findGate(level, k.getBoundingBox(), keeper.pair(seed)) != null, "the Keeper's waystone has no gate");
            h.assertTrue(count(level, k.getBoundingBox(), Blocks.SOUL_LANTERN) == 5, "the Keeper's waystone has "
                    + count(level, k.getBoundingBox(), Blocks.SOUL_LANTERN) + " soul lanterns, not 5");
            h.assertTrue(count(level, k.getBoundingBox(), Blocks.END_ROD) == 0, "the Keeper's waystone burns end rods like any other");
            h.assertTrue(count(level, k.getBoundingBox(), Blocks.CHAIN) == 1, "no broken chain at the Keeper's waystone");
            h.assertTrue(count(level, w.getBoundingBox(), Blocks.END_ROD) == 4 && count(level, w.getBoundingBox(), Blocks.SOUL_LANTERN) == 0,
                    "an ordinary waystone lost its end rods");
            BlockPos urn = new BlockPos(base.getX() + 60 + RiftWaystonePiece.URN.getX(), base.getY() + RiftWaystonePiece.URN.getY(), base.getZ() + RiftWaystonePiece.URN.getZ());
            h.assertTrue(level.getBlockEntity(urn) instanceof net.minecraft.world.level.block.entity.DecoratedPotBlockEntity pot
                    && RiftWaystonePiece.SHRINE_URN.equals(pot.getLootTable()), "the shrine has no builders' urn at " + urn + ": " + level.getBlockState(urn));
            for (RiftWaystonePiece piece : new RiftWaystonePiece[] {k, w, shrine})
                h.assertTrue(count(level, piece.getBoundingBox(), Blocks.CRYING_OBSIDIAN) == 0, "crying obsidian at a gate's structure " + piece.getBoundingBox());
            h.succeed();
        } finally {
            clear(level, k.getBoundingBox());
            clear(level, w.getBoundingBox());
            clear(level, shrine.getBoundingBox());
        }
    }

    /** A planned Keeper route says where it leads (Jade and a right-click share it); a shrine's or crypt's gate says its own. */
    @GameTest(template = "empty5", timeoutTicks = 40)
    public static void aGateSaysWhereItLeads(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var l = EndLattice.get(server);
        RiftExtras.Extra target = null, other = null;
        for (int i = -3; i <= 3 && (target == null || other == null); i++)
            for (int j = -3; j <= 3 && (target == null || other == null); j++)
                for (Satellite s : l.cluster(i, j).satellites())
                    for (RiftExtras.Extra x : RiftExtraGates.plan(l, s)) {
                        if (x.kind() == RiftExtras.Kind.TARGET && target == null) target = x;
                        if (x.kind() != RiftExtras.Kind.TARGET && other == null) other = x;
                    }
        h.assertTrue(target != null && other != null, "no Keeper route or no shrine/crypt gate planned near the origin");
        h.assertTrue("keeper".equals(RiftGates.leads(server, target.ref(), 0)), "a Keeper's waystone says " + RiftGates.leads(server, target.ref(), 0));
        h.assertTrue("keeper_back".equals(RiftGates.leads(server, target.ref(), 1)), "a Keeper hall's half says " + RiftGates.leads(server, target.ref(), 1));
        String kind = other.kind().name().toLowerCase(java.util.Locale.ROOT);
        h.assertTrue(kind.equals(RiftGates.leads(server, other.ref(), 0)) && "back".equals(RiftGates.leads(server, other.ref(), 1)),
                "a " + kind + " gate says " + RiftGates.leads(server, other.ref(), 0) + " / " + RiftGates.leads(server, other.ref(), 1));
        h.assertTrue(RiftGates.leads(server, null, 0) == null, "a gate that is no extra one says where it leads");
        h.succeed();
    }

    /** A placed Dragon Heart becomes a cloud source the server sends; lifted, it is gone. */
    @GameTest(template = "empty5", timeoutTicks = 40)
    public static void placedHeartIsACloudSource(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos rel = new BlockPos(2, 1, 2), at = h.absolutePos(rel);
        h.setBlock(rel, ModDomain.DRAGON_HEART.get());
        h.assertTrue(HeartSync.sources(level, at).contains(at), "the placed Heart is not a cloud source");
        var cell = io.github.rowena151.endoverhaul.domain.HeartClouds.cell(io.github.rowena151.endoverhaul.domain.HeartClouds.seed(at.getX(), at.getY(), at.getZ()),
                0, level.getGameTime(), io.github.rowena151.endoverhaul.domain.HeartClouds.Params.DEFAULT);
        h.assertTrue(cell.distance() <= io.github.rowena151.endoverhaul.domain.HeartClouds.Params.DEFAULT.radius(), "its cloud is out of reach");
        h.setBlock(rel, Blocks.AIR);
        h.assertTrue(!HeartSync.sources(level, at).contains(at), "a lifted Heart still breathes");
        h.succeed();
    }
}
