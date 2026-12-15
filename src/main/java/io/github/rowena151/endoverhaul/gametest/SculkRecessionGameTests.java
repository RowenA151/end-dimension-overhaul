package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.first.SculkRecession;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class SculkRecessionGameTests {
    private static BlockState vein(Direction... faces) {
        BlockState s = Blocks.SCULK_VEIN.defaultBlockState();
        for (Direction d : faces) s = s.setValue(MultifaceBlock.getFaceProperty(d), true);
        return s;
    }

    @GameTest(template = "empty5", batch = "sculk_recede")
    public static void veinsRecedeOneFaceAtATimeOnlyInAResummonedDomain(GameTestHelper h) {
        h.assertTrue(Blocks.SCULK_VEIN.defaultBlockState().isRandomlyTicking(), "sculk veins do not random-tick");
        BlockState two = vein(Direction.DOWN, Direction.NORTH);
        BlockState one = SculkRecession.recede(two, h.getLevel().random);
        int faces = 0;
        for (Direction d : Direction.values()) if (one.getValue(MultifaceBlock.getFaceProperty(d))) faces++;
        h.assertTrue(one.is(Blocks.SCULK_VEIN) && faces == 1, "a two-faced vein did not lose exactly one face");
        h.assertTrue(SculkRecession.recede(one, h.getLevel().random).isAir(), "a one-faced vein did not vanish");

        // Outside the End nothing happens.
        BlockPos here = new BlockPos(2, 1, 2);
        h.setBlock(new BlockPos(2, 0, 2), Blocks.END_STONE);
        h.setBlock(here, vein(Direction.DOWN));
        h.getBlockState(here).randomTick(h.getLevel(), h.absolutePos(here), h.getLevel().random);
        h.assertBlockPresent(Blocks.SCULK_VEIN, here);

        // A domain far from every other test's, killed and resummoned.
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        ClusterLattice l = EndLattice.get(end.getServer());
        int e = l.settings().endScale();
        Cluster c = l.nearestCluster(-90_000.0 / e, 90_000.0 / e);
        BlockPos at = new BlockPos(c.centerX() * e, 250, c.centerZ() * e);
        end.getChunk(at); // loads (or generates) the chunk
        DomainRegistry reg = DomainRegistry.get(end.getServer());
        long t = end.getGameTime();
        reg.touch(c.cell(), t);
        end.setBlock(at, vein(Direction.DOWN, Direction.UP), Block.UPDATE_CLIENTS);
        end.getBlockState(at).randomTick(end, at, end.random);
        h.assertTrue(end.getBlockState(at).is(Blocks.SCULK_VEIN) && end.getBlockState(at).getValue(MultifaceBlock.getFaceProperty(Direction.UP)),
                "a vein receded in a domain that never died");
        reg.setState(c.cell(), DomainState.SLAIN, t + 1);
        reg.setState(c.cell(), DomainState.ACTIVE, t + 2);
        h.assertTrue(SculkRecession.resummonedDomain(end, at.getX() + 0.5, at.getZ() + 0.5), "the resummoned domain is not seen");
        end.getBlockState(at).randomTick(end, at, end.random);
        h.assertTrue(end.getBlockState(at).is(Blocks.SCULK_VEIN), "the vein went all at once");
        end.getBlockState(at).randomTick(end, at, end.random);
        h.assertTrue(end.getBlockState(at).isAir(), "the vein did not recede to nothing");
        h.succeed();
    }
}
