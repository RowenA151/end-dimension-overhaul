package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chain.ChainAnchorBlock;
import io.github.rowena151.endoverhaul.chain.ChainShot;
import io.github.rowena151.endoverhaul.chain.ChainWard;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.domain.Grounding;
import io.github.rowena151.endoverhaul.registry.ModChains;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Change plan Dec 21 (dragon track, PR 3): the drawn chain shot. A Chain Post's chain flies at a flier and pulls them down
 * (elytra folded, no fall damage); cover stops it; a tower crystal winds up and chains a flier; a broken tower crystal
 * leaves a Chain Anchor; an anchor chains the dragon down once its crystals are gone, then is spent.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class ChainGameTests {
    private ChainGameTests() {}

    /** A survival-ish mock player hanging in the air, gliding. */
    private static ServerPlayer flier(GameTestHelper h, Vec3 at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.moveTo(at.x, at.y, at.z);
        p.setNoGravity(true);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA));
        p.startFallFlying();
        return p;
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aPostsChainFliesAtAFlierAndPullsThemDown(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos post = h.absolutePos(new BlockPos(13, 1, 13));
        ServerPlayer p = flier(h, h.absoluteVec(new Vec3(13.5, 14, 20.5)));
        ChainShot shot = Grounding.fireFrom(level, post, p);
        h.succeedWhen(() -> {
            h.assertTrue(shot.hasCaught(), "the chain has not caught the flier yet");
            h.assertFalse(p.isFallFlying(), "the caught flier still glides");
            h.assertTrue(Grounding.isFolded(p), "the caught flier's elytra are not held folded");
            h.assertTrue(shot.held() == p, "the chain does not hold the flier it caught");
            p.discard();
            shot.discard();
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void coverStopsAChain(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos post = h.absolutePos(new BlockPos(13, 1, 13));
        ServerPlayer p = flier(h, h.absoluteVec(new Vec3(13.5, 6, 22.5)));
        for (int x = 9; x <= 17; x++)
            for (int y = 1; y <= 12; y++) h.setBlock(new BlockPos(x, y, 17), Blocks.OBSIDIAN);
        ChainShot shot = Grounding.fireFrom(level, post, p);
        h.runAfterDelay(40, () -> {
            h.assertFalse(shot.hasCaught(), "a chain went through a wall");
            h.assertTrue(shot.isRemoved(), "a chain that hit cover was not drawn back");
            h.assertTrue(p.isFallFlying(), "the flier behind cover was grounded");
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aCrystalGoneMidWindUpDoesNotFireLater(GameTestHelper h) {
        var level = h.getLevel();
        EndCrystal c = EntityType.END_CRYSTAL.create(level);
        BlockPos at = h.absolutePos(new BlockPos(13, 2, 13));
        c.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        c.setShowBottom(true);
        level.addFreshEntity(c);
        ServerPlayer p = flier(h, h.absoluteVec(new Vec3(13.5, 14, 18.5)));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(ChainWard.windingUp(c), "the crystal does not wind up at the flier")).thenExecute(() -> {
            c.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
            h.assertFalse(ChainWard.windingUp(c), "an unloaded crystal keeps its wind-up");
            p.discard();
        }).thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aTowerCrystalWindsUpAndChainsAFlierAbove(GameTestHelper h) {
        var level = h.getLevel();
        EndCrystal c = EntityType.END_CRYSTAL.create(level);
        BlockPos at = h.absolutePos(new BlockPos(13, 2, 13));
        c.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        c.setShowBottom(true);
        level.addFreshEntity(c);
        ServerPlayer low = h.makeMockServerPlayerInLevel();
        low.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        low.moveTo(at.getX() + 3.5, at.getY(), at.getZ() + 0.5);
        h.assertFalse(ChainWard.wanted(level, c, low), "a player standing beside the crystal is a target");
        // someone its tower's lift carried up over it is no flier, until they spread their wings
        BlockPos lift = at.offset(5, 0, 0);
        level.setBlock(lift.below(), net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), 3);
        level.setBlock(lift, io.github.rowena151.endoverhaul.registry.ModGravity.UPFALL_CLUSTER.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock.FACING, net.minecraft.core.Direction.UP)
                .setValue(io.github.rowena151.endoverhaul.gravity.UpfallClusterBlock.SPAN, 3), 3);
        low.moveTo(lift.getX() + 0.5, at.getY() + 8, lift.getZ() + 0.5);
        h.assertTrue(ChainWard.wanted(level, c, low), "a player well above the crystal is not a target");
        io.github.rowena151.endoverhaul.gravity.Upfall.update(level, low);
        h.assertFalse(ChainWard.wanted(level, c, low), "a lift's rider above the crystal is a target");
        level.removeBlock(lift, false);
        low.discard();
        ServerPlayer p = flier(h, new Vec3(at.getX() + 6.5, at.getY() + 8, at.getZ() + 0.5));
        h.assertTrue(ChainWard.wanted(level, c, p), "a flier above the crystal is not a target (instabuild " + p.getAbilities().instabuild
                + ", d " + Math.sqrt(p.distanceToSqr(c)) + ", dy " + (p.getY() - c.getY()) + ")");
        h.succeedWhen(() -> {
            var shots = level.getEntitiesOfClass(ChainShot.class, new AABB(at).inflate(20), s -> s.kind() == ChainShot.Kind.CRYSTAL);
            h.assertTrue(shots.stream().anyMatch(ChainShot::hasCaught), "no crystal chain has caught the flier");
            h.assertFalse(p.isFallFlying(), "the caught flier still glides");
            shots.forEach(net.minecraft.world.entity.Entity::discard);
            c.discard();
            p.discard();
        });
    }

    @GameTest(template = "empty27", timeoutTicks = 60)
    public static void aBrokenTowerCrystalLeavesAChainAnchor(GameTestHelper h) {
        var level = h.getLevel();
        for (int x = 11; x <= 15; x++)
            for (int z = 11; z <= 15; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.OBSIDIAN);
        h.setBlock(new BlockPos(13, 2, 13), Blocks.BEDROCK);
        BlockPos seat = h.absolutePos(new BlockPos(13, 2, 13));
        EndCrystal c = EntityType.END_CRYSTAL.create(level);
        c.moveTo(seat.getX() + 0.5, seat.getY() + 1, seat.getZ() + 0.5);
        c.setShowBottom(true);
        level.addFreshEntity(c);
        // broken by no player: a player's blow would provoke every dragon of the neighbouring tests
        c.hurt(level.damageSources().magic(), 1.0F);
        int anchors = 0;
        for (BlockPos q : BlockPos.betweenClosed(seat.offset(-1, 0, -1), seat.offset(1, 0, 1)))
            if (level.getBlockState(q).is(ModChains.CHAIN_ANCHOR.get())) anchors++;
        h.assertTrue(anchors == 1, anchors + " Chain Anchors beside the broken crystal's seat");
        h.assertTrue(level.getBlockState(seat).is(Blocks.BEDROCK), "the seat is gone: a crystal cannot be set there again");
        h.succeed();
    }

    /** In a batch of its own: a neighbouring test's crystal or dragon would count as this fight's. */
    @GameTest(template = "empty27", timeoutTicks = 120, batch = "chain_anchor")
    public static void anAnchorChainsTheDragonDownThenIsSpent(GameTestHelper h) {
        var level = h.getLevel();
        h.setBlock(new BlockPos(13, 1, 13), ModChains.CHAIN_ANCHOR.get());
        BlockPos anchor = h.absolutePos(new BlockPos(13, 1, 13));
        ClusterDragon d = ModDragon.CLUSTER_DRAGON.get().create(level);
        d.moveTo(anchor.getX() + 12.5, anchor.getY() + 14, anchor.getZ() + 0.5);
        d.setNoAi(true);
        d.setFightOrigin(anchor);
        level.addFreshEntity(d);
        var p = h.makeMockServerPlayerInLevel();
        // with a tower crystal still standing it cannot be chained yet
        EndCrystal c = EntityType.END_CRYSTAL.create(level);
        c.moveTo(anchor.getX() + 0.5, anchor.getY() + 3, anchor.getZ() + 6.5);
        level.addFreshEntity(c);
        d.crystalsAlive(); // counted now
        h.assertFalse(ChainAnchorBlock.use(level, anchor, p), "an anchor chained the dragon while a crystal stood");
        c.discard();
        h.runAfterDelay(21, () -> {
            h.assertTrue(d.crystalsAlive() == 0, "a crystal still counted");
            // the anchors are phase 3's tool (dragonAttacks.phase3Health): not while it is still hale
            h.assertFalse(ChainAnchorBlock.use(level, anchor, p), "an anchor chained the dragon before phase 3");
            d.setHealth(d.getMaxHealth() * 0.3F);
            h.assertTrue(d.fightPhase() == io.github.rowena151.endoverhaul.dragon.DragonFightPlan.Phase.UNBOUND, "a dragon at 30% is not in phase 3");
            h.assertTrue(ChainAnchorBlock.use(level, anchor, p), "the anchor did not fire at the dragon");
            h.assertFalse(level.getBlockState(anchor).getValue(ChainAnchorBlock.CHARGED), "a fired anchor is still charged");
            h.assertFalse(ChainAnchorBlock.use(level, anchor, p), "a spent anchor fired again");
        });
        h.runAfterDelay(60, () -> {
            h.assertTrue(d.isBound(), "the anchor's chain did not bind the dragon");
            h.assertFalse(d.canBeAnchored(), "a bound dragon can be chained again");
            d.discard();
            p.discard();
            level.getEntitiesOfClass(ChainShot.class, new AABB(anchor).inflate(30)).forEach(net.minecraft.world.entity.Entity::discard);
            h.succeed();
        });
    }
}
