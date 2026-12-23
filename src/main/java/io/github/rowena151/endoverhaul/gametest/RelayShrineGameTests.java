package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.RelayShrineConfig;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.structure.EnderRelayPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Ender Relays' shrines (Dec 23): a claw, a needle and a fallen needle, each with an open way in to its Relay. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class RelayShrineGameTests {
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void everyRelayShrineLetsYouInAndStandsAsItsShape(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(2, 170, 2));
        BlockPos lo = o.offset(-16, -4, -16), hi = o.offset(16, 30, 16);
        boolean[] seen = new boolean[EnderRelayPiece.FORMS];
        int urns = 0;
        boolean wantsUrn = RelayShrineConfig.urnChance() >= 0.3;
        try {
            // what a shrine is like also hangs on where the test stands, so six in a row may well have no urn: build on until one has
            for (long seed = 1, built = 0; seed < 400 && (built < 6 || !(seen[0] && seen[1] && seen[2]) || wantsUrn && urns == 0); seed++) {
                EnderRelayPiece piece = new EnderRelayPiece(o, seed);
                if (built >= 6 && seen[piece.form()] && (!wantsUrn || urns > 0)) continue;
                built++;
                seen[piece.form()] = true;
                for (BlockPos p : BlockPos.betweenClosed(lo, hi)) level.setBlock(p, (p.getY() < o.getY() ? Blocks.END_STONE : Blocks.AIR).defaultBlockState(), 2 | 16);
                piece.bedded((x, z) -> o.getY(), level.getMinBuildHeight());
                BoundingBox b = piece.getBoundingBox();
                for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
                    for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                        ChunkPos cp = new ChunkPos(cx, cz);
                        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(1),
                                new BoundingBox(cp.getMinBlockX(), b.minY(), cp.getMinBlockZ(), cp.getMaxBlockX(), b.maxY(), cp.getMaxBlockZ()), cp, b.getCenter());
                    }
                String at = "form " + piece.form() + " seed " + seed + ": ";
                h.assertTrue(level.getBlockState(o).is(ModRelay.ENDER_RELAY.get()) && level.getBlockState(o.below()).is(Blocks.OBSIDIAN), at + "no Relay on its heart");
                Direction in = piece.facing();
                for (int k = 1; k <= RelayShrineConfig.floorRadius() + 2; k++) {
                    BlockPos under = o.relative(in, k).below();
                    h.assertTrue(!level.getBlockState(under).getCollisionShape(level, under).isEmpty(), at + "a pit in the way in " + k + " out");
                    for (int up = 0; up <= 1; up++) {
                        BlockPos p = o.relative(in, k).above(up);
                        h.assertTrue(level.getBlockState(p).getCollisionShape(level, p).isEmpty(), at + "the way in is blocked " + k + " out by " + level.getBlockState(p));
                    }
                }
                int top = 0, far = 0;
                for (BlockPos p : BlockPos.betweenClosed(o.offset(-16, 0, -16), hi)) {
                    if (level.getBlockState(p).isAir()) continue;
                    h.assertTrue(b.isInside(p), at + level.getBlockState(p) + " outside the shrine's box at " + p.subtract(o));
                    top = Math.max(top, p.getY() - o.getY());
                    far = Math.max(far, Math.max(Math.abs(p.getX() - o.getX()), Math.abs(p.getZ() - o.getZ())));
                    if (level.getBlockState(p).is(ModEndStone.FIRST_URN.get())) urns++;
                }
                switch (piece.form()) {
                    case EnderRelayPiece.CLAW -> h.assertTrue(top >= RelayShrineConfig.clawHeight(), at + "the claw is only " + top + " high");
                    case EnderRelayPiece.NEEDLE -> h.assertTrue(top >= RelayShrineConfig.needleHeight(), at + "the needle is only " + top + " high");
                    default -> h.assertTrue(far >= 13 && top < RelayShrineConfig.needleHeight(), at + "no shaft lies across the ground (" + far + " out, " + top + " high)");
                }
            }
            h.assertTrue(seen[0] && seen[1] && seen[2], "not every shape came up");
            h.assertTrue(urns > 0 || !wantsUrn, "no urn by any of the shrines");
        } finally {
            for (BlockPos p : BlockPos.betweenClosed(lo, hi)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        h.succeed();
    }
}
