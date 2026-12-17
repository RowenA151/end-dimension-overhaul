package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.bloom.BreathbloomBlock;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.structure.RiftShrine;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T8: the Breathbloom's XP orb and the Rift Gate shrine. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class FloraGameTests {
    private static int orbsNear(GameTestHelper h, Vec3 at) {
        int xp = 0;
        for (ExperienceOrb o : h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(at, at).inflate(0.6))) xp += o.getValue();
        return xp;
    }

    @GameTest(template = "empty5", batch = "flora_xp")
    public static void anOpenBloomDropsXpBelowItsSoil(GameTestHelper h) {
        BlockPos soil = new BlockPos(2, 2, 2), bloom = soil.above();
        h.setBlock(soil, ModBloom.BREATH_MOSS.get());
        h.setBlock(soil.below(), Blocks.AIR);
        h.setBlock(bloom, ModBloom.BREATHBLOOM.get().defaultBlockState().setValue(BreathbloomBlock.OPEN, true));
        Vec3 under = BreathbloomBlock.condense(h.getLevel(), h.absolutePos(bloom));
        h.assertTrue(under.y < h.absolutePos(soil).getY(), "the orb did not drop under the soil: " + under);
        h.assertTrue(orbsNear(h, under) == EndOverhaulConfig.bloomXpAmount(), "no orb of the configured size under the bed");
        // With the space under the soil closed, it drops at the bloom's foot instead.
        h.setBlock(soil.below(), Blocks.STONE);
        Vec3 foot = BreathbloomBlock.condense(h.getLevel(), h.absolutePos(bloom));
        h.assertTrue(foot.y >= h.absolutePos(bloom).getY(), "the orb went into solid ground: " + foot);
        h.assertTrue(orbsNear(h, foot) > 0, "no orb at the bloom's foot");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "flora_shrine")
    public static void theRiftShrineLeavesTheGateFloating(GameTestHelper h) {
        RiftShrine.build((x, y, z, s) -> h.setBlock(new BlockPos(x, y, z), s), 2, 0, 2, 3L);
        BlockPos gate = new BlockPos(2, RiftShrine.GATE_DY, 2);
        h.assertTrue(h.getBlockState(gate.below()).isAir(), "no air under the floating gate");
        h.assertTrue(h.getBlockState(gate).isAir(), "the shrine filled the gate's own spot");
        h.assertTrue(h.getBlockState(new BlockPos(2, 0, 2)).is(ModGround.VOID_SLATE_TILES.get()), "no Void Slate under the centre");
        h.assertTrue(h.getBlockState(new BlockPos(0, 3, 0)).is(Blocks.END_ROD), "no End Rod on a corner pillar");
        for (int dy = RiftShrine.GATE_DY + 1; dy <= RiftShrine.GATE_DY + 3; dy++)
            h.assertTrue(h.getBlockState(new BlockPos(2, dy, 2)).isAir(), "the chain column's space is blocked at " + dy);
        h.succeed();
    }

    /**
     * The Eyrie's shrine keeps the half floating with its chain column open under the canopy's keystone, and stays on
     * its 5x5 plinth so a full ring of halves fits round the Eyrie.
     */
    @GameTest(template = "empty5", batch = "flora_shrine")
    public static void theEyrieShrineHangsTheGateUnderItsCanopy(GameTestHelper h) {
        for (long salt = 0; salt < 6; salt++) {
            java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> put = new java.util.HashMap<>();
            io.github.rowena151.endoverhaul.structure.EyrieShrine.build((x, y, z, st) -> put.put(new BlockPos(x, y, z), st), 0, 0, 0,
                    net.minecraft.core.Direction.Plane.HORIZONTAL.stream().toList().get((int) (salt % 4)), salt);
            int gy = io.github.rowena151.endoverhaul.structure.EyrieShrine.GATE_DY, roof = io.github.rowena151.endoverhaul.structure.EyrieShrine.ROOF;
            for (int dy = gy - 1; dy < roof; dy++) {
                var st = put.get(new BlockPos(0, dy, 0));
                h.assertTrue(st == null || st.isAir(), "salt " + salt + ": the gate's column holds " + st + " at " + dy);
            }
            h.assertTrue(put.get(new BlockPos(0, roof, 0)).is(Blocks.CRYING_OBSIDIAN), "salt " + salt + ": no keystone over the gate");
            for (var e : put.entrySet())
                h.assertTrue(e.getValue().isAir() || Math.abs(e.getKey().getX()) <= io.github.rowena151.endoverhaul.structure.EyrieShrine.R
                        && Math.abs(e.getKey().getZ()) <= io.github.rowena151.endoverhaul.structure.EyrieShrine.R, "salt " + salt + ": a block off the plinth at " + e.getKey());
        }
        h.succeed();
    }
}
