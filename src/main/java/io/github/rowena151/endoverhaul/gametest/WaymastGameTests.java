package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.structure.FirstWellPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The First Margin's Waymast (Dec 21): a mast at every well's court, its lamp at most 16 up; a border well's is a stump. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class WaymastGameTests {
    private WaymastGameTests() {}

    private static final BlockPos CENTRE = new BlockPos(13, 1, 13);

    private static void ground(GameTestHelper h) {
        for (int x = 0; x < 27; x++)
            for (int z = 0; z < 27; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
                for (int y = 1; y < 48; y++) {
                    BlockPos p = h.absolutePos(new BlockPos(x, y, z));
                    if (!h.getLevel().getBlockState(p).isAir()) h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
            }
    }

    private static FirstWellPiece build(ServerLevel level, BlockPos heart, FirstWellSites.Age age) {
        var piece = new FirstWellPiece(heart, level.getSeed(), false, age);
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(), new ChunkPos(heart), heart);
        return piece;
    }

    @GameTest(template = "empty27", timeoutTicks = 100)
    public static void aWellRaisesAWaymastWithItsLampAtMost16Up(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos heart = h.absolutePos(CENTRE);
        for (FirstWellSites.Age age : new FirstWellSites.Age[] {FirstWellSites.Age.COMMON, FirstWellSites.Age.OLD}) {
            ground(h);
            var piece = build(level, heart, age);
            int[] m = piece.layout().mast();
            h.assertTrue(m != null, age + " well has no Waymast planned");
            BlockPos lamp = piece.lampPos();
            h.assertTrue(lamp != null && level.getBlockState(lamp).is(ModTearPond.PALE_FROGLIGHT.get()), age + " well's lamp is missing at " + lamp);
            h.assertTrue(lamp.getY() - heart.getY() + 1 <= 16 && piece.mastHeight() <= 16, age + " mast stands " + piece.mastHeight());
            double off = Math.hypot(m[0], m[1]);
            h.assertTrue(off >= 8 && off <= 12.5, age + " mast stands " + off + " from the Heart");
            for (int y = 2; y < piece.mastHeight() - 2; y++)
                h.assertFalse(level.getBlockState(heart.offset(m[0], y, m[1])).isAir(), age + " mast's shaft is broken at " + y);
        }
        ground(h);
        var border = build(level, heart, FirstWellSites.Age.BORDER);
        h.assertTrue(border.lampPos() == null, "a border well's stump carries a lamp");
        int[] m = border.layout().mast();
        h.assertTrue(m != null && level.getBlockState(heart.offset(m[0], 2, m[1])).is(Blocks.PURPUR_PILLAR), "a border well has no stump");
        ground(h);
        h.succeed();
    }
}
