package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.StrongholdConfig;
import io.github.rowena151.endoverhaul.structure.StrongholdCampPiece;
import io.github.rowena151.endoverhaul.structure.StrongholdKind;
import io.github.rowena151.endoverhaul.structure.StrongholdPlan;
import io.github.rowena151.endoverhaul.structure.ThresholdStrongholdPiece;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The four kinds of Threshold Stronghold, built in the air: the way in, who holds them, and that they stay (the real ones: the smoke test). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class StrongholdGameTests {
    private StrongholdGameTests() {}

    /** {@code -Dendoverhaul.strongholdPlans=N}: how many plans of each kind to build and walk. */
    private static final int PLANS = Integer.getInteger("endoverhaul.strongholdPlans", 6);
    /** {@code -Dendoverhaul.strongholdStay=N}: how many ticks they are watched. */
    private static final int STAY = Integer.getInteger("endoverhaul.strongholdStay", 600);

    private static void build(ServerLevel level, ThresholdStrongholdPiece piece) {
        BoundingBox b = piece.getBoundingBox();
        for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
            for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                level.getChunk(cx, cz);
                ChunkPos cp = new ChunkPos(cx, cz);
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(1),
                        new BoundingBox(cp.getMinBlockX(), b.minY(), cp.getMinBlockZ(), cp.getMaxBlockX(), b.maxY(), cp.getMaxBlockZ()), cp, b.getCenter());
            }
    }

    private static void clear(ServerLevel level, ThresholdStrongholdPiece piece) {
        BoundingBox b = piece.getBoundingBox();
        for (var e : level.getEntities((net.minecraft.world.entity.Entity) null, AABB.of(b).inflate(2), e -> !(e instanceof Player))) e.discard();
        for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
            if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
    }

    /** Whatever the kind and wherever its rooms are, a player on foot gets from the stair to the frame, the chart and every room. */
    @GameTest(template = "empty", timeoutTicks = 1200, batch = "strongholds")
    public static void everyStrongholdCanBeWalked(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(BlockPos.ZERO).offset(3000, 160, 3000);
        List<String> bad = new ArrayList<>();
        for (StrongholdKind kind : StrongholdKind.values())
            for (int k = 0; k < PLANS; k++) {
                ThresholdStrongholdPiece piece = new ThresholdStrongholdPiece(at, 1000L * kind.ordinal() + k, 0, kind);
                build(level, piece);
                bad.addAll(StrongholdWalk.faults(level, at, piece));
                clear(level, piece);
            }
        h.assertTrue(bad.isEmpty(), bad.size() + " faults: " + String.join("; ", bad));
        h.succeed();
    }

    /** A piece saved half built comes back the same: its kind and its rooms are written with it. */
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void aStrongholdKeepsItsPlanWhenSaved(GameTestHelper h) {
        var ctx = StructurePieceSerializationContext.fromLevel(h.getLevel());
        for (StrongholdKind kind : StrongholdKind.values()) {
            var piece = new ThresholdStrongholdPiece(new BlockPos(40, 30, 20), 5, 2, kind);
            var back = new ThresholdStrongholdPiece(ctx, piece.createTag(ctx));
            h.assertTrue(back.kind() == kind && back.rooms().equals(piece.rooms()) && back.chest().equals(piece.chest()), "saved " + kind + " " + piece.rooms() + ", loaded " + back.kind() + " " + back.rooms());
        }
        h.succeed();
    }

    /** Vindicators, the Evoker and the Pillagers are all there, and half a minute later all still there, whole and inside; the Allays still shut in. */
    @GameTest(template = "empty", timeoutTicks = 6000, batch = "strongholds")
    public static void whoeverHoldsAStrongholdStaysInIt(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(BlockPos.ZERO).offset(3000, 160, -3000);
        List<ThresholdStrongholdPiece> built = new ArrayList<>();
        List<BlockPos> origins = new ArrayList<>();
        TestChunks.force(h, AABB.encapsulatingFullBlocks(base.offset(-32, 0, -20), base.offset(96 * 4 + 54, 0, 66)));
        for (StrongholdKind kind : new StrongholdKind[] {StrongholdKind.CAMP, StrongholdKind.HOLD, StrongholdKind.HOLD, StrongholdKind.STUDY, StrongholdKind.STUDY}) {
            BlockPos at = base.offset(96 * built.size(), 0, 0);
            ThresholdStrongholdPiece piece = new ThresholdStrongholdPiece(at, 77 + built.size(), 0, kind);
            build(level, piece);
            built.add(piece);
            origins.add(at);
        }
        h.runAfterDelay(10, () -> look(h, level, built, origins));
        h.runAfterDelay(STAY, () -> {
            look(h, level, built, origins);
            for (var p : built) clear(level, p);
            h.succeed();
        });
    }

    private static void look(GameTestHelper h, ServerLevel level, List<ThresholdStrongholdPiece> built, List<BlockPos> origins) {
        for (int i = 0; i < built.size(); i++) {
            ThresholdStrongholdPiece piece = built.get(i);
            List<AbstractIllager> in = StrongholdWalk.inside(level, origins.get(i));
            h.assertTrue(in.size() == piece.garrison(), piece.kind() + " " + i + " " + piece.rooms() + ": " + in.size() + " illagers of " + piece.garrison() + ": " + in);
            for (AbstractIllager m : in) {
                String wrong = StrongholdWalk.trouble(m);
                h.assertTrue(wrong == null, piece.kind() + " " + i + ": " + wrong);
            }
            long evokers = in.stream().filter(m -> m.getType() == EntityType.EVOKER).count(), vindicators = in.stream().filter(m -> m.getType() == EntityType.VINDICATOR).count();
            if (piece.kind() == StrongholdKind.HOLD) h.assertTrue(vindicators == in.size() && vindicators >= StrongholdConfig.holdVindicators(0), vindicators + " Vindicators in a hold");
            if (piece.kind() == StrongholdKind.STUDY) {
                h.assertTrue(evokers == StrongholdConfig.studyEvokers() && vindicators == StrongholdConfig.studyVindicators(), evokers + " Evokers and " + vindicators + " Vindicators in a study");
                var cells = piece.rooms().stream().filter(p -> p.room() == StrongholdPlan.Room.CELLS).findFirst().orElseThrow().walls();
                BlockPos o = origins.get(i);
                var allays = level.getEntitiesOfClass(Allay.class, AABB.encapsulatingFullBlocks(o.offset(cells[0], cells[1], cells[2]), o.offset(cells[3], cells[4], cells[5])));
                h.assertTrue(allays.size() == StrongholdConfig.studyAllays(), allays.size() + " Allays in a study's cells " + java.util.Arrays.toString(cells) + " from " + o.toShortString() + ", in all " + level.getEntitiesOfClass(Allay.class, AABB.of(piece.getBoundingBox()).inflate(20)));
            }
        }
    }

    /** One that was drawn out of its place goes back to it by itself. */
    @GameTest(template = "empty27", timeoutTicks = 1200)
    public static void anIllagerDrawnAwayGoesHome(GameTestHelper h) {
        var v = EntityType.VINDICATOR.create(h.getLevel());
        BlockPos home = h.absolutePos(new BlockPos(4, 1, 4));
        for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 26, 0, 26)) h.setBlock(p, Blocks.STONE);
        BlockPos far = h.absolutePos(new BlockPos(22, 1, 22));
        v.moveTo(far.getX() + 0.5, far.getY(), far.getZ() + 0.5, 0, 0);
        v.setPersistenceRequired();
        v.getPersistentData().putIntArray(StrongholdCampPiece.HOME_KEY, new int[] {home.getX(), home.getY(), home.getZ(), 5});
        h.getLevel().addFreshEntity(v);
        h.succeedWhen(() -> h.assertTrue(v.isWithinRestriction(), "still at " + v.blockPosition()));
    }
}
