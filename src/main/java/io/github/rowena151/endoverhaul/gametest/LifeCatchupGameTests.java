package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.config.LifeCatchupConfig;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.fen.FenLife;
import io.github.rowena151.endoverhaul.life.ChunkLife;
import io.github.rowena151.endoverhaul.life.Crumbled;
import io.github.rowena151.endoverhaul.life.LifeCatchup;
import io.github.rowena151.endoverhaul.life.LifeEnv;
import io.github.rowena151.endoverhaul.life.LifeEpoch;
import io.github.rowena151.endoverhaul.life.LifeLook;
import io.github.rowena151.endoverhaul.life.LifeRules;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModLife;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Life catch-up (Dec 21): loaded land follows the life when it changes, a few scattered columns at a time, within its
 * budget, and remembers what it shows. The superflat Overworld has no dragons' life, so each test hands in a patch env
 * whose life it sets (or, for the Heart, the real life rules: a placed Heart's zone). Each test has its own batch, so
 * two patches never share a chunk at once.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class LifeCatchupGameTests {
    private LifeCatchupGameTests() {}

    private static final int R = 10;

    /** A test patch: life set by the test (or real, for a Heart), a fen, a Grove too if asked; fast paces. */
    static final class Patch implements LifeEnv {
        final int x0, z0, x1, z1;
        volatile double life, gen;
        final boolean real, grove;
        io.github.rowena151.endoverhaul.life.LifeFront front;
        double newMinutes = 0, dieMinutes = 0.05, reviveMinutes = 0.05;

        Patch(BlockPos centre, int r, double life, double gen, boolean real, boolean grove) {
            x0 = centre.getX() - r;
            z0 = centre.getZ() - r;
            x1 = centre.getX() + r;
            z1 = centre.getZ() + r;
            this.life = life;
            this.gen = gen;
            this.real = real;
            this.grove = grove;
        }

        List<ChunkPos> chunks() {
            List<ChunkPos> out = new ArrayList<>();
            for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
                for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) out.add(new ChunkPos(cx, cz));
            return out;
        }

        @Override
        public boolean covers(int x, int z) {
            return x >= x0 && x <= x1 && z >= z0 && z <= z1;
        }

        @Override
        public boolean inFen(BlockPos pos) {
            return true;
        }

        @Override
        public boolean inGrove(BlockPos pos) {
            return grove;
        }

        @Override
        public int look(ServerLevel level, BlockPos pos, LifeLook.Thresholds t) {
            if (real) return LifeLook.look(FenLife.life(level, pos), Destabilisation.inHeartZone(level, Vec3.atCenterOf(pos)), 0, t);
            return LifeLook.look(life, life >= 0.5, life, t);
        }

        @Override
        public double life(ServerLevel level, BlockPos pos) {
            return real ? FenLife.life(level, pos) : life;
        }

        @Override
        public int genLook(ServerLevel level, int x, int z, LifeLook.Thresholds t) {
            return LifeLook.genLook(gen, gen >= 0.5, t);
        }

        @Override
        public long key(ServerLevel level, ChunkPos pos) {
            return LifeEnv.mix(LifeEpoch.get(), Double.doubleToLongBits(life));
        }

        @Override
        public boolean end() {
            return false;
        }

        @Override
        public io.github.rowena151.endoverhaul.life.LifeFront front(ServerLevel level, BlockPos at) {
            return front;
        }

        @Override
        public double minutes(boolean fresh, boolean dying) {
            return fresh ? newMinutes : dying ? dieMinutes : reviveMinutes;
        }
    }

    /** End Stone under a cleared 2r+1 square with {@code top} on it (1..layers high), centred in the plot. */
    private static BlockPos lay(GameTestHelper h, int r, BlockState top, int layers) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(13, 1, 13));
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-r, -1, -r), base.offset(r, -1, r))) level.setBlock(q, Blocks.END_STONE.defaultBlockState(), 2);
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-r, 0, -r), base.offset(r, layers + 2, r))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        for (int y = 0; y < layers; y++)
            for (BlockPos q : BlockPos.betweenClosed(base.offset(-r, y, -r), base.offset(r, y, r))) level.setBlock(q, top, 2);
        return base;
    }

    /** How many of the patch's top blocks (layer 0) are still {@code b}. */
    private static int count(GameTestHelper h, BlockPos base, int r, Block b) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-r, 0, -r), base.offset(r, 0, r))) if (h.getLevel().getBlockState(q).is(b)) n++;
        return n;
    }

    private static boolean settled(ServerLevel level, Patch p) {
        for (ChunkPos c : p.chunks()) {
            if (LifeCatchup.catchingUp(level, c) || LifeCatchup.checkPending(level, c)) return false;
            LevelChunk chunk = level.getChunkSource().getChunkNow(c.x, c.z);
            if (chunk == null || chunk.getExistingDataOrNull(ModLife.CHUNK_LIFE.get()) == null) return false;
        }
        return true;
    }

    private static void done(GameTestHelper h, Patch p, BlockPos base, int r, int layers) {
        LifeCatchup.unwatch(h.getLevel(), p);
        // The next batch stands on the same plot: what crumbled here (wider in the budget test) is not its own.
        for (ChunkPos c : p.chunks()) h.getLevel().getChunk(c.x, c.z).removeData(ModLife.CRUMBLED.get());
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-r, 0, -r), base.offset(r, layers + 2, r))) h.getLevel().setBlock(q, Blocks.AIR.defaultBlockState(), 2);
    }

    /** A dragon dies over an alive fen: the loaded moss greys over the pace, scattered (part grey, part green half way), then all of it. */
    @GameTest(template = "empty27", timeoutTicks = 400, batch = "lifeCatchupDying")
    public static void aSlainDragonsPatchGoesQuietOverTime(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = lay(h, R, ModBloom.BREATH_MOSS.get().defaultBlockState(), 1);
        Patch p = new Patch(base, R, 1, 1, false, false);
        p.dieMinutes = 100 / 1200.0; // 100 ticks for a whole chunk
        LifeCatchup.watch(level, p, p.chunks(), true);
        int total = (2 * R + 1) * (2 * R + 1);
        h.runAfterDelay(20, () -> {
            h.assertTrue(settled(level, p), "the alive patch's chunks did not settle");
            h.assertTrue(count(h, base, R, ModBloom.BREATH_MOSS.get()) == total, "alive moss changed while its dragon lived");
            p.life = 0; // the dragon is slain (its domain's state is in every chunk's life key)
        });
        int[] half = {-1};
        h.runAfterDelay(20 + 55, () -> half[0] = count(h, base, R, ModBloom.BREATH_MOSS.get()));
        h.succeedWhen(() -> {
            h.assertTrue(half[0] >= 0, "not half way yet");
            h.assertTrue(half[0] > total / 20 && half[0] < total - total / 20,
                    "half way through the pace " + half[0] + " of " + total + " moss blocks were still green: not a gradual change");
            h.assertTrue(count(h, base, R, ModBloom.BREATH_MOSS.get()) == 0, "green moss is left");
            h.assertTrue(settled(level, p), "still catching up");
            for (ChunkPos c : p.chunks()) {
                ChunkLife d = level.getChunkAt(c.getWorldPosition()).getExistingDataOrNull(ModLife.CHUNK_LIFE.get());
                h.assertTrue(LifeLook.moss(LifeLook.at(d.shown(), 4)) == LifeLook.DEAD, "a chunk does not record that it shows a dead fen");
            }
            done(h, p, base, R, 1);
        });
    }

    /** A chunk the front has not reached yet stays as it was, its blocks' own random ticks included; then it turns. */
    @GameTest(template = "empty27", timeoutTicks = 500, batch = "lifeCatchupFront")
    public static void blocksWaitForTheFront(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var quiet = io.github.rowena151.endoverhaul.under.TearspoutBlock.QUIET;
        BlockPos base = lay(h, 0, io.github.rowena151.endoverhaul.registry.ModUnder.ABYSS_MOSS.get().defaultBlockState().setValue(quiet, false), 1);
        Patch p = new Patch(base, 0, 1, 1, false, false);
        ChunkPos c = new ChunkPos(base);
        // Its middle lies 3 blocks along the front: 100 ticks at the 0.6 blocks a second it goes at.
        p.front = new io.github.rowena151.endoverhaul.life.LifeFront(c.getMinBlockX() + 11, c.getMinBlockZ() + 8, 6);
        LifeCatchup.watch(level, p, p.chunks(), true);
        h.runAfterDelay(20, () -> {
            h.assertTrue(settled(level, p), "the patch did not settle");
            p.life = 0;
        });
        boolean[] waited = {false};
        h.runAfterDelay(20 + 60, () -> {
            h.assertTrue(LifeCatchup.holds(level, base), "no catch-up waits for the front");
            for (int i = 0; i < 20; i++) level.getBlockState(base).randomTick(level, base, level.random);
            h.assertFalse(level.getBlockState(base).getValue(quiet), "the moss went quiet ahead of the front");
            waited[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertTrue(waited[0], "not checked yet");
            h.assertTrue(level.getBlockState(base).getValue(quiet) && settled(level, p), "the front never turned the moss");
            done(h, p, base, 0, 1);
        });
    }

    /** Life comes back half way through a dying: the columns already grey come back too (Ashen Moss greens), none stays grey. */
    @GameTest(template = "empty27", timeoutTicks = 500, batch = "lifeCatchupTurnBack")
    public static void lifeComingBackHalfWayTurnsTheWholePatchBack(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = lay(h, R, ModBloom.BREATH_MOSS.get().defaultBlockState(), 1);
        Patch p = new Patch(base, R, 1, 1, false, false);
        p.dieMinutes = 100 / 1200.0;
        p.reviveMinutes = 100 / 1200.0;
        LifeCatchup.watch(level, p, p.chunks(), true);
        int total = (2 * R + 1) * (2 * R + 1);
        h.runAfterDelay(20, () -> p.life = 0);
        int[] grey = {-1};
        h.runAfterDelay(20 + 60, () -> {
            grey[0] = total - count(h, base, R, ModBloom.BREATH_MOSS.get());
            p.life = 1;
        });
        h.succeedWhen(() -> {
            h.assertTrue(grey[0] > 0, "nothing greyed before the life came back");
            h.assertTrue(count(h, base, R, ModFen.ASHEN_MOSS.get()) == 0, "grey moss is left after the life came back");
            h.assertTrue(settled(level, p), "still catching up");
            done(h, p, base, R, 1);
        });
    }

    /**
     * A fen that dies all the way and lives again ends as full as it began (2026-12-22): the spots that crumbled to bare End
     * Stone grow back, but for one somebody built on.
     */
    @GameTest(template = "empty27", timeoutTicks = 500, batch = "lifeCatchupCrumbled")
    public static void revivedLandEndsAsFullAsLandBornAlive(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = lay(h, R, ModBloom.BREATH_MOSS.get().defaultBlockState(), 1);
        Patch p = new Patch(base, R, 1, 1, false, false);
        LifeCatchup.watch(level, p, p.chunks(), true);
        int total = (2 * R + 1) * (2 * R + 1);
        int[] step = {0};
        BlockPos[] built = {null};
        h.succeedWhen(() -> {
            h.assertTrue(settled(level, p), "still catching up");
            if (step[0] == 0) {
                p.life = 0;
                step[0] = 1;
            }
            if (step[0] == 1) {
                h.assertTrue(count(h, base, R, ModBloom.BREATH_MOSS.get()) == 0, "green moss is left");
                int bare = count(h, base, R, Blocks.END_STONE);
                h.assertTrue(bare > total / 10, "only " + bare + " of " + total + " spots crumbled");
                for (BlockPos q : BlockPos.betweenClosed(base.offset(-R, 0, -R), base.offset(R, 0, R)))
                    if (level.getBlockState(q).is(Blocks.END_STONE)) built[0] = q.immutable();
                level.setBlock(built[0], Blocks.OAK_PLANKS.defaultBlockState(), 2);
                // what the chunk saves is what it knows
                var c = level.getChunkAt(built[0]);
                var saved = Crumbled.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, c.getData(ModLife.CRUMBLED.get())).getOrThrow();
                c.setData(ModLife.CRUMBLED.get(), Crumbled.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, saved).getOrThrow());
                h.assertTrue(Crumbled.has(c, built[0]), "a saved chunk forgot what crumbled");
                p.life = 1;
                step[0] = 2;
            }
            int moss = count(h, base, R, ModBloom.BREATH_MOSS.get());
            h.assertTrue(moss == total - 1, "the revived patch has " + moss + " of " + (total - 1) + " moss blocks");
            h.assertTrue(level.getBlockState(built[0]).is(Blocks.OAK_PLANKS), "the moss grew over what was built");
            for (ChunkPos c : p.chunks()) h.assertFalse(Crumbled.any(level.getChunk(c.x, c.z)), "a chunk still remembers crumbled moss");
            done(h, p, base, R, 1);
        });
    }

    /** A Dragon Heart set down by a quiet patch (real life rules: its zone gives life) brings the grey moss back. */
    @GameTest(template = "empty27", timeoutTicks = 400, batch = "lifeCatchupHeart")
    public static void aHeartRevivesAQuietPatch(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = lay(h, R, ModFen.ASHEN_MOSS.get().defaultBlockState(), 1);
        Patch p = new Patch(base, R, 0, 0, true, false);
        LifeCatchup.watch(level, p, p.chunks(), true);
        String dim = level.dimension().location().toString();
        BlockPos heart = base.above(3);
        boolean[] set = {false};
        h.succeedWhen(() -> {
            if (!set[0]) { // first the quiet patch settles (however long a busy machine takes), then the Heart goes down
                h.assertTrue(settled(level, p), "the quiet patch's chunks did not settle");
                h.assertTrue(count(h, base, R, ModBloom.BREATH_MOSS.get()) == 0, "grey moss greened with no life");
                HeartRegistry.get(level.getServer()).add(dim, heart); // bumps the life-spot epoch
                set[0] = true;
            }
            h.assertTrue(count(h, base, R, ModFen.ASHEN_MOSS.get()) == 0, "grey moss is left by the Heart");
            h.assertTrue(settled(level, p), "still catching up");
            HeartRegistry.get(level.getServer()).remove(dim, heart);
            done(h, p, base, R, 1);
        });
    }

    /** A big patch converted at once: no tick changes more blocks than blocksPerTick, and the time stays near budgetMicros. */
    @GameTest(template = "empty27", timeoutTicks = 600, batch = "lifeCatchupBudget")
    public static void catchUpKeepsItsBudget(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int layers = 6;
        BlockPos base = lay(h, 13, ModBloom.BREATH_MOSS.get().defaultBlockState(), layers);
        Patch p = new Patch(base, 13, 1, 1, false, false);
        p.dieMinutes = 0; // all due at once: only the budget holds it back
        LifeCatchup.watch(level, p, p.chunks(), true);
        int cap = LifeCatchupConfig.blocksPerTick();
        long budget = LifeCatchupConfig.budgetMicros() * 1000L;
        int[] ticks = {0}, over = {0}, overWall = {0};
        long[] worst = {0}, worstCpu = {0};
        h.runAfterDelay(10, () -> {
            h.assertTrue(settled(level, p), "the patch did not settle");
            LifeCatchup.resetStats(level);
            p.life = 0;
        });
        h.onEachTick(() -> {
            long[] s = LifeCatchup.stats(level);
            if (s[5] > 0) {
                ticks[0]++;
                worst[0] = Math.max(worst[0], s[3]);
                worstCpu[0] = Math.max(worstCpu[0], s[15]);
                if (s[3] > 2 * budget) overWall[0]++;
                if (s[15] > 2 * budget) over[0]++; // the server thread's own CPU time: a busy machine's stalls are not catch-up's

            }
            // A block's own change may spill one past the cap (grey moss and the ash it gathers).
            h.assertTrue(s[5] <= cap + 1, "a tick changed " + s[5] + " blocks, over blocksPerTick " + cap);
        });
        int total = 27 * 27 * layers;
        h.succeedWhen(() -> {
            int left = 0;
            for (int y = 0; y < layers; y++)
                for (BlockPos q : BlockPos.betweenClosed(base.offset(-13, y, -13), base.offset(13, y, 13))) if (level.getBlockState(q).is(ModBloom.BREATH_MOSS.get())) left++;
            h.assertTrue(left == 0, left + " of " + total + " moss blocks still green");
            long[] s = LifeCatchup.stats(level);
            h.assertTrue(s[6] <= cap + 1, "worst tick changed " + s[6] + " blocks");
            h.assertTrue(ticks[0] >= total / cap, "converted " + total + " blocks in " + ticks[0] + " ticks: the budget did not spread them");
            // The time is checked before every block, so a tick runs past it by one block's work at most. Counted in the thread's CPU
            // time, as a shared machine (other builds, GC) stalls the wall clock: nearly every tick within twice the budget, none wildly over.
            h.assertTrue(over[0] * 10 <= ticks[0], over[0] + " of " + ticks[0] + " ticks spent over twice the budget of " + budget / 1000 + " us of CPU");
            h.assertTrue(worst[0] <= budget + 50_000_000L, "worst tick took " + worst[0] / 1000 + " us against a budget of " + budget / 1000 + " us");
            EndOverhaul.LOGGER.info("Life catch-up budget: {} blocks in {} ticks, {} over twice the budget in CPU ({} by the wall clock), worst tick {} us CPU, {} us wall (budget {} us), cap {} blocks",
                    total, ticks[0], over[0], overWall[0], worstCpu[0] / 1000, worst[0] / 1000, budget / 1000, cap);
            done(h, p, base, 13, layers);
        });
    }

    /** A chunk keeps the life it shows (and a catch-up's progress) through a save and a load. */
    @GameTest(template = "empty5", batch = "lifeCatchupSave")
    public static void aChunkKeepsItsAppliedLifeThroughASave(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        LevelChunk chunk = level.getChunkAt(h.absolutePos(BlockPos.ZERO));
        ChunkLife before = chunk.getExistingDataOrNull(ModLife.CHUNK_LIFE.get());
        ChunkLife mine = new ChunkLife(0x2A2A2AL, 77L, 0x151515L, 133, 4242L);
        chunk.setData(ModLife.CHUNK_LIFE.get(), mine);
        h.assertTrue(chunk.isUnsaved(), "setting the life did not mark the chunk for saving");
        CompoundTag tag = chunk.writeAttachmentsToNBT(level.registryAccess());
        h.assertTrue(tag != null && tag.contains(EndOverhaul.MODID + ":chunk_life"), "the chunk's life is not written with it");
        chunk.removeData(ModLife.CHUNK_LIFE.get());
        chunk.readAttachmentsFromNBT(level.registryAccess(), tag);
        ChunkLife after = chunk.getExistingDataOrNull(ModLife.CHUNK_LIFE.get());
        h.assertTrue(mine.equals(after), "read back " + after + ", wrote " + mine);
        h.assertTrue(after.catchingUp() && after.progress() == 133, "the catch-up's progress was lost");
        if (before == null) chunk.removeData(ModLife.CHUNK_LIFE.get());
        else chunk.setData(ModLife.CHUNK_LIFE.get(), before);
        h.succeed();
    }

    /** A new chunk (no stored life) generated alive where the dragon is dead takes the life of the moment at once. */
    @GameTest(template = "empty27", timeoutTicks = 100, batch = "lifeCatchupNew")
    public static void aNewChunkIsBornAtTheLifeOfTheMoment(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = lay(h, R, ModBloom.BREATH_MOSS.get().defaultBlockState(), 1);
        Patch p = new Patch(base, R, 0, 1, false, false); // gen laid it alive; the life now is none
        LifeCatchup.watch(level, p, p.chunks(), true);
        h.succeedWhen(() -> {
            h.assertTrue(settled(level, p), "the new chunks did not settle");
            h.assertTrue(count(h, base, R, ModBloom.BREATH_MOSS.get()) == 0, "a new chunk kept the alive look world gen laid");
            done(h, p, base, R, 1);
        });
    }

    /** A new chunk whose gen look is the live look needs no catch-up: checked once, no job, nothing changed. */
    @GameTest(template = "empty27", timeoutTicks = 100, batch = "lifeCatchupNewAlive")
    public static void aNewChunkAtItsGeneratedLifeNeedsNoCatchUp(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = lay(h, R, ModBloom.BREATH_MOSS.get().defaultBlockState(), 1);
        Patch p = new Patch(base, R, 1, 1, false, false);
        LifeCatchup.watch(level, p, p.chunks(), true);
        h.onEachTick(() -> {
            for (ChunkPos c : p.chunks()) h.assertFalse(LifeCatchup.catchingUp(level, c), "a chunk born at the life of the moment started a catch-up");
        });
        h.runAfterDelay(20, () -> {
            h.assertTrue(settled(level, p), "the new chunks were not checked");
            h.assertTrue(count(h, base, R, ModBloom.BREATH_MOSS.get()) == (2 * R + 1) * (2 * R + 1), "alive moss changed");
            done(h, p, base, R, 1);
            h.succeed();
        });
    }

    /** A Grove's chorus withers (whole plant, litter) where life dies, and turns plain again where it comes back. */
    @GameTest(template = "empty27", timeoutTicks = 300, batch = "lifeCatchupGrove")
    public static void aGroveWithersAndRecovers(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = lay(h, 4, Blocks.AIR.defaultBlockState(), 1);
        BlockState stem = Blocks.CHORUS_PLANT.defaultBlockState().setValue(ChorusPlantBlock.DOWN, true).setValue(ChorusPlantBlock.UP, true);
        for (int i = 0; i < 3; i++) level.setBlock(base.above(i), stem, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(base.above(3), Blocks.CHORUS_FLOWER.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        BlockPos litter = base.offset(2, 0, 2);
        level.setBlock(litter, ChorusType.PLAIN.litter().defaultBlockState(), Block.UPDATE_CLIENTS);
        Patch p = new Patch(base, 4, 1, 1, false, true);
        LifeCatchup.watch(level, p, p.chunks(), true);
        h.runAfterDelay(10, () -> p.life = 0);
        boolean[] withered = {false};
        h.runAfterDelay(100, () -> {
            h.assertTrue(level.getBlockState(base).is(ChorusType.UNSTABLE.plant()) && level.getBlockState(base.above(3)).is(ChorusType.UNSTABLE.flower()),
                    "the plant did not wither whole");
            h.assertTrue(level.getBlockState(litter).is(ChorusType.UNSTABLE.litter()), "the litter did not wither");
            withered[0] = true;
            p.life = 1;
        });
        h.succeedWhen(() -> {
            h.assertTrue(withered[0], "not withered yet");
            h.assertTrue(level.getBlockState(base.above(1)).is(Blocks.CHORUS_PLANT) && level.getBlockState(base.above(3)).is(Blocks.CHORUS_FLOWER),
                    "the plant did not recover");
            h.assertTrue(level.getBlockState(litter).is(ChorusType.PLAIN.litter()), "the litter did not recover");
            h.assertTrue(level.getBlockState(base.above(1)).getValue(ChorusPlantBlock.UP), "the stem lost its joins");
            done(h, p, base, 4, 4);
        });
    }

    /** A Duskcap cap dims whole where life dies and lights whole where it comes back (one rule, the whole cap at once, never half lit). */
    /** A fen willow's crown withers with its fen and comes back pale, not a grove's purple. */
    @GameTest(template = "empty5")
    public static void aFenWillowsCrownFollowsTheLife(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        var stable = io.github.rowena151.endoverhaul.registry.ModChorusWood.CHORUS_FRONDS.get().defaultBlockState()
                .setValue(io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock.TYPE, ChorusType.STABLE);
        for (int k = 0; k < 3; k++) level.setBlock(at.offset(k - 1, 0, 0), stable, 2);
        // A player's own plain frond and chorus plant, joined to the crown, are left alone.
        BlockPos own = at.offset(2, 0, 0), plant = own.above();
        level.setBlock(own, stable.setValue(io.github.rowena151.endoverhaul.chorus.ChorusFrondsBlock.TYPE, ChorusType.PLAIN), 2);
        level.setBlock(plant, Blocks.CHORUS_PLANT.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(at.above(), Blocks.CHORUS_PLANT.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        Patch fen = new Patch(at, 4, 0, 1, false, false);
        for (double life : new double[] {0, 1}) {
            fen.life = life;
            var spot = new LifeRules.Spot();
            spot.look = fen.look(level, at, new LifeLook.Thresholds(0.1, 0.3, 0.1, 0.3, 0.3, 0.2, 0.2));
            LifeRules.settle(level, at, level.getBlockState(at), spot, fen);
            h.assertTrue(LifeRules.settle(level, own, level.getBlockState(own), spot, fen) == 0, "a player's plain frond turned at life " + life);
            h.assertTrue(ChorusType.living(level.getBlockState(own)) == ChorusType.PLAIN && level.getBlockState(plant).is(Blocks.CHORUS_PLANT)
                    && level.getBlockState(at.above()).is(Blocks.CHORUS_PLANT), "the crown's turn spread into a player's chorus at life " + life);
            for (int k = 0; k < 3; k++)
                h.assertTrue(ChorusType.living(level.getBlockState(at.offset(k - 1, 0, 0))) == (life == 0 ? ChorusType.UNSTABLE : ChorusType.STABLE),
                        "at life " + life + " the crown is " + level.getBlockState(at.offset(k - 1, 0, 0)));
        }
        h.succeed();
    }

    @GameTest(template = "empty27", timeoutTicks = 300, batch = "lifeCatchupDuskcap")
    public static void aDuskcapDimsAndLightsWhole(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = lay(h, 4, Blocks.AIR.defaultBlockState(), 1);
        BlockState lit = ModPatchBiomes.DUSKCAP.get().defaultBlockState().setValue(DuskcapBlock.LIT, true);
        List<BlockPos> cap = new ArrayList<>();
        for (BlockPos q : BlockPos.betweenClosed(base.offset(-3, 2, -3), base.offset(3, 2, 3))) cap.add(q.immutable());
        cap.add(base.offset(4, 1, 0)); // a drooping rim block, joined by an edge
        for (BlockPos q : cap) level.setBlock(q, lit, Block.UPDATE_CLIENTS);
        Patch p = new Patch(base, 4, 1, 1, false, false);
        p.dieMinutes = 60 / 1200.0;
        p.reviveMinutes = 60 / 1200.0;
        LifeCatchup.watch(level, p, p.chunks(), true);
        h.runAfterDelay(10, () -> {
            for (BlockPos q : cap) h.assertTrue(level.getBlockState(q).getValue(DuskcapBlock.LIT), "a cap went dim while its dragon lived");
            p.life = 0;
        });
        h.onEachTick(() -> {
            int on = 0;
            for (BlockPos q : cap) if (level.getBlockState(q).getValue(DuskcapBlock.LIT)) on++;
            h.assertTrue(on == 0 || on == cap.size(), on + " of " + cap.size() + " cap blocks lit: the cap switched block by block");
        });
        boolean[] dimmed = {false};
        h.runAfterDelay(120, () -> {
            for (BlockPos q : cap) h.assertFalse(level.getBlockState(q).getValue(DuskcapBlock.LIT), "a cap stayed lit with no life");
            dimmed[0] = true;
            p.life = 1;
        });
        h.succeedWhen(() -> {
            h.assertTrue(dimmed[0], "not dimmed yet");
            for (BlockPos q : cap) h.assertTrue(level.getBlockState(q).getValue(DuskcapBlock.LIT), "a cap stayed dim with life back");
            h.assertTrue(settled(level, p), "still catching up");
            for (BlockPos q : cap) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            done(h, p, base, 4, 1);
        });
    }
}
