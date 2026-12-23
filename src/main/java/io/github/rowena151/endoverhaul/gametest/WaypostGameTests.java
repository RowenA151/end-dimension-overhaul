package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock;
import io.github.rowena151.endoverhaul.config.WaypostConfig;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.structure.WaypostLayout;
import io.github.rowena151.endoverhaul.structure.WaypostPiece;
import io.github.rowena151.endoverhaul.structure.WaypostStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Wayposts (Ribbons landmark, Dec 21): the tower between two strips, its stair, doors and lantern, the kept anchor. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class WaypostGameTests {
    private static final int UPPER = 14, LIFT = 5;

    /**
     * Built between two slabs of End Stone (a lower strip and an upper one 14 over it): the shaft is open through the
     * upper strip, every step is a stair with two blocks of air over it (three where another follows), both doors open onto a landing, and the lantern
     * holds a fixed End Respawn Anchor under a lamp and an End Rod; the rod points toward the given well.
     */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aWaypostClimbsFromTheLowerStripToItsLantern(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(2, 140, 2));
        WaypostPiece piece = new WaypostPiece(o, 20261214L, 1, UPPER, LIFT, true, o.getX() - 500, o.getZ() + 20).ending(WaypostPiece.LIT);
        WaypostLayout l = piece.layout();
        BoundingBox b = piece.getBoundingBox();
        try {
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-6, -5, -6), o.offset(6, -1, 6))) level.setBlock(p, Blocks.END_STONE.defaultBlockState(), 2 | 16);
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-6, UPPER - 4, -6), o.offset(6, UPPER - 1, 6))) level.setBlock(p, Blocks.END_STONE.defaultBlockState(), 2 | 16);
            for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
                for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                    ChunkPos cp = new ChunkPos(cx, cz);
                    piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(1),
                            new BoundingBox(cp.getMinBlockX(), b.minY(), cp.getMinBlockZ(), cp.getMaxBlockX(), b.maxY(), cp.getMaxBlockZ()), cp, b.getCenter());
                }
            for (int k = 0; k < l.steps(); k++) {
                int[] c = l.cell(k);
                BlockPos s = o.offset(c[0], l.stepY(k), c[1]);
                BlockState st = level.getBlockState(s);
                h.assertTrue(st.is(Blocks.END_STONE_BRICK_STAIRS), "step " + k + " at " + s + " is " + st);
                int[] hd = l.heading(k);
                h.assertTrue(st.getValue(StairBlock.FACING).getStepX() == hd[0] && st.getValue(StairBlock.FACING).getStepZ() == hd[1], "step " + k + " faces the wrong way");
                h.assertTrue(level.getBlockState(s.above()).isAir() && level.getBlockState(s.above(2)).isAir(), "no headroom over step " + k);
                h.assertTrue(k + 1 == l.steps() || level.getBlockState(s.above(3)).isAir(), "whoever goes on from step " + k + " hits their head");
            }
            // the shaft is open where it passes through the upper strip
            for (int y = UPPER - 4; y < UPPER; y++) {
                int air = 0;
                for (int[] c : WaypostLayout.RING) if (!level.getBlockState(o.offset(c[0], y, c[1])).isSolid()) air++;
                h.assertTrue(air >= 7, "the shaft is shut at y+" + y);
            }
            int[] lo = l.lowerDoor(), up = l.upperDoor();
            int sill = l.upperSill() + 1;
            for (int dy = 0; dy <= 2; dy++) {
                h.assertTrue(level.getBlockState(o.offset(lo[0] * 2, dy, lo[1] * 2)).isAir(), "the bottom door is shut");
                h.assertTrue(level.getBlockState(o.offset(up[0] * 2, sill + dy, up[1] * 2)).isAir(), "the upper door is shut");
            }
            h.assertTrue(level.getBlockState(o.offset(lo[0] * 3, -1, lo[1] * 3)).isSolid(), "no landing at the bottom door");
            h.assertTrue(level.getBlockState(o.offset(up[0] * 3, sill - 1, up[1] * 3)).isSolid(), "no landing at the upper door");
            BlockPos a = piece.anchorPos();
            BlockState anchor = level.getBlockState(a);
            h.assertTrue(anchor.is(ModFirst.END_RESPAWN_ANCHOR.get()) && anchor.getValue(EndRespawnAnchorBlock.FIXED), "no fixed anchor at " + a + ": " + anchor);
            h.assertTrue(level.getBlockState(a.above(6)).is(ModTearPond.PALE_FROGLIGHT.get()) && level.getBlockState(a.above(8)).is(Blocks.END_ROD), "no lamp on the lantern");
            int[] p = piece.pointer();
            h.assertTrue(p != null && p[0] == -1 && p[1] == 0, "the rod does not point toward the well (west)");
            h.assertTrue(level.getBlockState(o.offset(-3, l.lantern - 1, 0)).is(Blocks.END_ROD), "no rod under the lantern toward the well");
            // lit all the way up: a lamp in the wall at each turn, none in a doorway, and light on every step and round the anchor
            var lamps = l.lamps(WaypostConfig.lampEvery());
            h.assertTrue(lamps.size() >= (l.lantern - 4) / 6, "only " + lamps.size() + " wall lamps up " + l.lantern + " steps");
            for (int[] q : lamps) h.assertTrue(level.getBlockState(o.offset(q[0], q[1], q[2])).is(ModTearPond.TEAL_FROGLIGHT.get()), "no lamp in the wall at " + java.util.Arrays.toString(q));
            h.assertTrue(level.getBlockState(a.above(3)).is(ModTearPond.TEAL_FROGLIGHT.get()) && level.getBlockState(a.offset(1, 2, 1)).is(Blocks.SOUL_LANTERN), "the anchor's room is not lit");
            // a walker on the last step stands at the lantern's floor beside the anchor
            int[] last = l.cell(l.steps() - 1);
            h.assertTrue(Math.abs(last[0]) + Math.abs(last[1]) >= 1 && l.stepY(l.steps() - 1) + 1 == l.lantern, "the stair does not reach the lantern");
            h.succeed();
        } finally {
            for (BlockPos p : BlockPos.betweenClosed(b.minX() - 2, b.minY(), b.minZ() - 2, b.maxX() + 2, b.maxY(), b.maxZ() + 2))
                if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    /** Every lantern of a Waypost hangs from something, whichever way its well lies and however high its upper strip. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void everyLanternOfAWaypostHangs(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(2, 200, 2));
        int[][] ways = {{0, -500}, {500, 0}, {0, 500}, {-500, 0}};
        for (int upper = UPPER; upper <= UPPER + 3; upper++)
            for (int[] w : ways) {
                WaypostPiece piece = new WaypostPiece(o, 20261214L, 1, upper, LIFT, true, o.getX() + w[0], o.getZ() + w[1]).ending((upper + w[0] / 500 + 1) % 3);
                BoundingBox b = piece.getBoundingBox();
                String what = "upper strip " + upper + ", well at " + java.util.Arrays.toString(w);
                try {
                    piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(1), b, new ChunkPos(o), b.getCenter());
                    int hung = 0;
                    for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
                        BlockState s = level.getBlockState(p);
                        if (!s.is(Blocks.SOUL_LANTERN)) continue;
                        hung++;
                        h.assertTrue(s.canSurvive(level, p), what + ": the lantern at " + p.subtract(o) + " hangs from " + level.getBlockState(p.above()));
                    }
                    int due = piece.form() == WaypostPiece.LIT ? 6 : piece.form() == WaypostPiece.DARK ? 2 : 3; // the doors' two, and what hangs in the lantern
                    h.assertTrue(hung == due, what + ", form " + piece.form() + ": " + hung + " lanterns, not " + due);
                } finally {
                    for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
                        if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
        h.succeed();
    }

    /**
     * However a tower ended, on land that falls away from one door and rises to the other: you can walk out of both doors to
     * the end of the way a step at a time, up the stair to the anchor, there is a bench at the foot, and nothing stands in the doors.
     */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void everyWaypostCanBeWalked(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(2, 160, 2));
        for (int form = 0; form < 3; form++)
            for (int slope = -1; slope <= 1; slope++) {
                int tilt = slope;
                // two strips; each falls or rises one block every two from five blocks out, up to four
                java.util.function.IntBinaryOperator lie = (x, z) -> tilt * Math.min(4, Math.max(0, (Math.max(Math.abs(x), Math.abs(z)) - 4) / 2));
                WaypostPiece piece = new WaypostPiece(o, 20261214L + form, form, UPPER, LIFT, true, o.getX() - 500, o.getZ() + 20).ending(form).lying((x, y, z) -> {
                    int g = lie.applyAsInt(x - o.getX(), z - o.getZ()) + o.getY();
                    return java.util.OptionalInt.of(Math.abs(g - y) <= Math.abs(g + UPPER - y) ? g : g + UPPER);
                });
                WaypostLayout l = piece.layout();
                BoundingBox b = piece.getBoundingBox();
                String what = "form " + form + ", slope " + slope;
                try {
                    for (int x = -18; x <= 18; x++)
                        for (int z = -18; z <= 18; z++)
                            for (int k = 0; k <= UPPER; k += UPPER)
                                for (int d = 1; d <= 3; d++) level.setBlock(o.offset(x, k + lie.applyAsInt(x, z) - d, z), Blocks.END_STONE.defaultBlockState(), 2 | 16);
                    piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(1), b, new ChunkPos(o), b.getCenter());
                    int[][] outs = {l.lowerDoor(), l.upperDoor()};
                    for (int k = 0; k < 2; k++) {
                        double feet = k == 0 ? 0 : l.upperSill() + 1;
                        for (int d = 2; d <= 4 + WaypostConfig.trackLength(); d++) {
                            BlockPos at = o.offset(outs[k][0] * d, 0, outs[k][1] * d);
                            Double next = null;
                            for (int y = (int) Math.floor(feet) + 1; y >= Math.floor(feet) - 1 && next == null; y--) {
                                var under = level.getBlockState(at.above(y - 1)).getCollisionShape(level, at.above(y - 1));
                                if (!under.isEmpty() && level.getBlockState(at.above(y)).getCollisionShape(level, at.above(y)).isEmpty()
                                        && level.getBlockState(at.above(y + 1)).getCollisionShape(level, at.above(y + 1)).isEmpty()) next = y - 1 + under.max(net.minecraft.core.Direction.Axis.Y);
                            }
                            h.assertTrue(next != null, what + ": the way from the " + (k == 0 ? "bottom" : "upper") + " door is shut or gone " + d + " out, at feet " + feet);
                            feet = next;
                        }
                    }
                    for (int k = 0; k < l.steps(); k++) {
                        int[] c = l.cell(k);
                        for (int up = 1; up <= (k + 1 < l.steps() ? 3 : 2); up++) h.assertTrue(level.getBlockState(o.offset(c[0], l.stepY(k) + up, c[1])).isAir(), what + ": no headroom over step " + k);
                    }
                    h.assertTrue(level.getBlockState(piece.anchorPos()).is(ModFirst.END_RESPAWN_ANCHOR.get()), what + ": no anchor");
                    int[] s = piece.haltSide();
                    h.assertTrue(s != null && level.getBlockState(o.offset(s[0] * 3, 0, s[1] * 3)).is(Blocks.PURPUR_STAIRS), what + ": no bench at the foot");
                } finally {
                    for (BlockPos p : BlockPos.betweenClosed(o.offset(-19, -14, -19), o.offset(19, l.lantern + 10, 19)))
                        if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
        h.succeed();
    }

    /** The Waypost's anchor drops nothing when mined and can't be blown up or pushed; a placed one can, and both take a charge. */
    @GameTest(template = "empty5", timeoutTicks = 20)
    public static void theWaypostAnchorIsKept(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos fixedAt = h.absolutePos(new BlockPos(1, 1, 1)), placedAt = h.absolutePos(new BlockPos(3, 1, 1));
        BlockState fixed = ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().setValue(EndRespawnAnchorBlock.FIXED, true);
        level.setBlock(fixedAt, fixed, 3);
        level.setBlock(placedAt, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState(), 3);
        var p = h.makeMockServerPlayerInLevel();
        p.getAbilities().instabuild = false;
        h.assertTrue(WaypostConfig.anchorFixed(), "waypost.anchorFixed is off");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE));
        h.assertTrue(level.getBlockState(fixedAt).getDestroyProgress(p, level, fixedAt) > 0.0F, "the Waypost's anchor can't be broken");
        h.assertTrue(net.minecraft.world.level.block.Block.getDrops(level.getBlockState(fixedAt), level, fixedAt, null, p, p.getMainHandItem()).isEmpty(), "the Waypost's anchor drops something");
        h.assertTrue(!net.minecraft.world.level.block.Block.getDrops(level.getBlockState(placedAt), level, placedAt, null, p, p.getMainHandItem()).isEmpty(), "a placed anchor drops nothing");
        h.assertTrue(level.getBlockState(placedAt).getDestroyProgress(p, level, placedAt) > 0.0F, "a placed anchor can't be broken");
        h.assertTrue(level.getBlockState(fixedAt).getExplosionResistance(level, fixedAt, null) >= 1_000_000F, "the Waypost's anchor can be blown up");
        h.assertTrue(level.getBlockState(fixedAt).getPistonPushReaction() == net.minecraft.world.level.material.PushReaction.BLOCK, "a piston can push the Waypost's anchor");
        h.assertFalse(level.getBlockState(fixedAt).canEntityDestroy(level, fixedAt, net.minecraft.world.entity.EntityType.WITHER.create(level)), "a Wither can break the Waypost's anchor");
        // Sealed First Liquid fills it, and it stays kept
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModFirst.SEALED_FIRST_LIQUID.get()));
        level.getBlockState(fixedAt).useItemOn(p.getMainHandItem(), level, p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(fixedAt), net.minecraft.core.Direction.UP, fixedAt, false));
        BlockState after = level.getBlockState(fixedAt);
        h.assertTrue(after.getValue(EndRespawnAnchorBlock.CHARGE) == EndRespawnAnchorBlock.maxCharge() && after.getValue(EndRespawnAnchorBlock.FIXED),
                "Sealed First Liquid did not fill the kept anchor: " + after);
        h.succeed();
    }

    /** The structure stands only on the Ribbons, on the Waypost placement. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void waypostsAreRegisteredForTheRibbons(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        var structure = access.registryOrThrow(Registries.STRUCTURE).getHolder(WaypostStructure.KEY);
        h.assertTrue(structure.isPresent(), "no endoverhaul:waypost structure");
        var ribbons = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(ResourceKey.create(Registries.BIOME, EndOverhaul.id("ribbons")));
        var wastes = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(ResourceKey.create(Registries.BIOME, EndOverhaul.id("end_wastes")));
        h.assertTrue(structure.get().value().biomes().contains(ribbons), "Wayposts may not stand on the Ribbons");
        h.assertTrue(!structure.get().value().biomes().contains(wastes), "Wayposts may stand off the Ribbons");
        var set = access.registryOrThrow(Registries.STRUCTURE_SET).get(EndOverhaul.id("waypost"));
        h.assertTrue(set != null && set.placement() instanceof io.github.rowena151.endoverhaul.worldgen.WaypostPlacement pl && pl.spacing() == WaypostConfig.spacingChunks(),
                "the waypost set's placement is not the configured squares");
        h.succeed();
    }
}
