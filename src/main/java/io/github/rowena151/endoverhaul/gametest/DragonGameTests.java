package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.mixin.EnderDragonAccessor;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.pathfinder.Node;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M3 #17: a cluster dragon flies around its own perch, and a crystal broken while healing it hurts it. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DragonGameTests {
    private DragonGameTests() {}

    private static ClusterDragon still(GameTestHelper h, BlockPos rel) {
        ClusterDragon d = h.spawn(ModDragon.CLUSTER_DRAGON.get(), rel);
        d.setNoAi(true); // no flight here: it would wreck the neighbouring tests
        d.setFightOrigin(h.absolutePos(new BlockPos(2, 1, 2)));
        return d;
    }

    @GameTest(template = "empty5")
    public static void flightNodesCircleThePerch(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        d.findClosestNode();
        BlockPos o = d.getFightOrigin();
        for (Node n : ((EnderDragonAccessor) d).endoverhaul$nodes()) {
            double r = Math.sqrt(Math.pow(n.x - o.getX(), 2) + Math.pow(n.z - o.getZ(), 2));
            h.assertTrue(r <= 61, "node " + n + " is " + Math.round(r) + " from the perch");
            h.assertTrue(n.y > o.getY(), "node " + n + " is not above the perch " + o);
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void brokenHealingCrystalHurtsTheDragon(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 30, 2));
        EndCrystal c = h.spawn(EntityType.END_CRYSTAL, new BlockPos(2, 2, 2));
        d.nearestCrystal = c;
        float before = d.getHealth();
        c.hurt(h.getLevel().damageSources().explosion(null, null), 1.0F);
        h.assertTrue(c.isRemoved(), "crystal survived");
        h.assertTrue(d.getHealth() < before, "dragon not hurt: " + d.getHealth() + " of " + before);
        d.discard();
        h.succeed();
    }
}
