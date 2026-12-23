package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.OnlookerConfig;
import io.github.rowena151.endoverhaul.config.ThrownConfig;
import io.github.rowena151.endoverhaul.onlooker.CrystalBeds;
import io.github.rowena151.endoverhaul.onlooker.KeptXp;
import io.github.rowena151.endoverhaul.onlooker.Onlooker;
import io.github.rowena151.endoverhaul.onlooker.XpMath;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import io.github.rowena151.endoverhaul.registry.ModOnlookers;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Onlooker (docs/19): it draws XP out of sculk without ever changing a block of it, fills a Hoard Crystal, guards
 * its bed with a beam that pulls levels into a stone before it hurts, and sets a death in its sight into a stone that
 * gives back every point; and a hostile creature near its player draws its eye.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class OnlookerGameTests {
    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 abs = h.absoluteVec(at);
        p.moveTo(abs.x, abs.y, abs.z);
        return p;
    }

    private static Onlooker eye(GameTestHelper h, Vec3 at) {
        Onlooker o = h.spawn(ModOnlookers.ONLOOKER.get(), at);
        o.setNoAi(true);
        o.setPersistenceRequired();
        return o;
    }

    private static void done(GameTestHelper h, ServerPlayer... ps) {
        for (ServerPlayer p : ps) h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static void floor(GameTestHelper h, int size, net.minecraft.world.level.block.Block b) {
        for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) h.setBlock(new BlockPos(x, 0, z), b);
    }

    private static int points(GameTestHelper h, BlockPos abs) {
        return h.getLevel().getBlockEntity(abs) instanceof SteepedEndStoneBlockEntity be ? be.points() : -1;
    }

    /** The stones brimming with XP within {@code r} of {@code at}. */
    private static List<BlockPos> kept(GameTestHelper h, BlockPos at, int r) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r))) if (KeptXp.kept(h.getLevel(), p)) out.add(p.immutable());
        return out;
    }

    private static int orbs(GameTestHelper h, BlockPos at) {
        var all = h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(at).inflate(3));
        int n = all.stream().mapToInt(x -> x.getValue() * ((io.github.rowena151.endoverhaul.mixin.ExperienceOrbAccessor) x).endoverhaul$count()).sum();
        all.forEach(ExperienceOrb::discard);
        return n;
    }

    @GameTest(template = "empty5", batch = "onlooker_death", timeoutTicks = 100)
    public static void aDeathInSightSetsTheWholeBarIntoAStone(GameTestHelper h) {
        floor(h, 5, Blocks.END_STONE);
        Onlooker o = eye(h, new Vec3(2.5, 2.0, 4.5));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 0.5));
        long whole = XpMath.total(30, 50);
        KeptXp.setPoints(p, whole);
        h.assertTrue(KeptXp.witness(h.getLevel(), p) != null, "no Onlooker sees the player");
        p.die(h.getLevel().damageSources().generic());
        List<BlockPos> at = kept(h, p.blockPosition(), 4);
        h.assertTrue(at.size() == 1 && points(h, at.get(0)) == whole, "the bar of " + whole + " was not set into one stone: " + at);
        h.assertTrue(KeptXp.points(p) == 0, "the dead body still holds XP");
        h.assertTrue(orbs(h, p.blockPosition()) == 0, "the death dropped XP as well as keeping it");
        h.getLevel().destroyBlock(at.get(0), true);
        int back = orbs(h, at.get(0));
        h.assertTrue(back == whole, "the stone gave back " + back + " of " + whole);
        o.discard();
        done(h, p);
    }

    @GameTest(template = "empty5", batch = "onlooker_strike", timeoutTicks = 200)
    public static void theBeamPullsLevelsIntoOneStoneAndHurtsOnlyWithNoneLeft(GameTestHelper h) {
        floor(h, 5, Blocks.END_STONE);
        Onlooker o = eye(h, new Vec3(2.5, 2.0, 4.5));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 0.5));
        h.runAfterDelay(70, () -> { // past the mercy a fresh player gets
            long start = XpMath.total(2, 4);
            KeptXp.setPoints(p, start);
            float health = p.getHealth();
            for (int i = 0; i < 3; i++) o.strike(h.getLevel(), p);
            List<BlockPos> at = kept(h, p.blockPosition(), 5);
            h.assertTrue(KeptXp.points(p) == 0 && p.getHealth() == health, "three hits did not take two levels and a part, or hurt already: " + KeptXp.points(p) + ", " + p.getHealth());
            h.assertTrue(at.size() == 1 && points(h, at.get(0)) == start, "what was pulled out is not in one stone: " + at);
            o.strike(h.getLevel(), p);
            h.assertTrue(p.getHealth() < health, "with no XP left the beam did not hurt");
            h.getLevel().removeBlock(at.get(0), false);
            orbs(h, at.get(0));
            o.discard();
            done(h, p);
        });
    }

    @GameTest(template = "empty27", batch = "onlooker_beam", timeoutTicks = 600)
    public static void struckItAimsFiresAndRockStopsIt(GameTestHelper h) {
        floor(h, 27, Blocks.END_STONE);
        Onlooker o = h.spawn(ModOnlookers.ONLOOKER.get(), new Vec3(13.5, 6, 6.5));
        ServerPlayer p = player(h, new Vec3(13.5, 1, 16.5));
        long start = XpMath.pointsAtLevel(20);
        KeptXp.setPoints(p, start);
        h.assertTrue(o.provoke(p), "it did not turn on a survival player");
        boolean[] seen = new boolean[2];
        h.onEachTick(() -> {
            seen[0] |= o.state() == Onlooker.AIM;
            seen[1] |= o.beamEnd() != null;
        });
        h.runAfterDelay(OnlookerConfig.beamAimTicks() - 5, () -> h.assertTrue(KeptXp.points(p) == start, "it took XP before it had aimed"));
        long[] then = new long[1];
        h.runAfterDelay(160, () -> {
            h.assertTrue(seen[0] && seen[1], "it never aimed (" + seen[0] + ") or never fired (" + seen[1] + ")");
            h.assertTrue(KeptXp.points(p) < start, "its beam took nothing from someone standing still");
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y < 4; y++) // a hut of rock round them
                if (x != 0 || z != 0 || y > 2) h.setBlock(new BlockPos(13 + x, 1 + y, 16 + z), Blocks.STONE);
            then[0] = KeptXp.points(p);
        });
        h.runAfterDelay(160 + OnlookerConfig.angerTicks() + 60, () -> {
            h.assertTrue(KeptXp.points(p) == then[0], "the beam went through rock");
            h.assertTrue(!o.angry(), "it is still angry at someone it has not seen for long");
            for (BlockPos at : kept(h, p.blockPosition(), 9)) h.getLevel().removeBlock(at, false);
            h.getLevel().getEntitiesOfClass(ExperienceOrb.class, h.getBounds().inflate(8)).forEach(ExperienceOrb::discard);
            o.discard();
            done(h, p);
        });
    }

    /** A sprinting blow in the middle of its beam breaks it off, and it rests before it aims again (anim/Tossed). */
    @GameTest(template = "empty27", batch = "onlooker_broken_beam", timeoutTicks = 400)
    public static void aHardBlowBreaksItsBeamOff(GameTestHelper h) {
        floor(h, 27, Blocks.END_STONE);
        Onlooker o = h.spawn(ModOnlookers.ONLOOKER.get(), new Vec3(13.5, 6, 6.5));
        ServerPlayer p = player(h, new Vec3(13.5, 1, 16.5));
        h.assertTrue(o.provoke(p), "it did not turn on a survival player");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(o.beamEnd() != null, "it never fired"))
                .thenExecute(() -> {
                    o.knockback(0.4, 0, 1);
                    o.knockback(0.5, 0, 1);
                }).thenIdle(3)
                .thenExecuteFor(ThrownConfig.tumbleTicks() + OnlookerConfig.beamRestTicks() - 15, () -> h.assertTrue(o.beamEnd() == null && o.state() != Onlooker.AIM, "it fires on, or aims again without a rest"))
                .thenExecute(() -> h.assertTrue(o.angry(), "one blow made it forget them"))
                .thenExecute(() -> {
                    for (BlockPos at : kept(h, p.blockPosition(), 9)) h.getLevel().removeBlock(at, false);
                    h.getLevel().getEntitiesOfClass(ExperienceOrb.class, h.getBounds().inflate(8)).forEach(ExperienceOrb::discard);
                    o.discard();
                    done(h, p);
                });
    }

    private static final BlockPos HEART = new BlockPos(5, 0, 5);

    /** Open End Stone with a well in one corner, a bed founded by it, and a patch of sculk. */
    private static CrystalBeds.Bed bed(GameTestHelper h, int sculk) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
            for (int y = 14; y < 48; y++) {
                BlockPos p = h.absolutePos(new BlockPos(x, y, z));
                if (!h.getLevel().getBlockState(p).isAir()) h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        h.setBlock(HEART, ModFirst.WELL_HEART.get());
        BlockPos well = h.absolutePos(HEART);
        for (int x = 0; x < sculk; x++) for (int z = 0; z < sculk; z++) h.setBlock(new BlockPos(1 + x, 0, 9 + z), Blocks.SCULK);
        h.assertTrue(CrystalBeds.found(h.getLevel(), well), "no bed was laid out on open End Stone");
        CrystalBeds.Bed bed = CrystalBeds.get(h.getLevel()).bedIfAny(well);
        // They come in all round the bed, some of them past the barrier walls of the test's plot, where they see and reach nothing in it.
        var in = h.getBounds().deflate(4, 0, 4);
        for (Onlooker o : bed.live(h.getLevel()))
            o.moveTo(Math.clamp(o.getX(), in.minX, in.maxX), o.getY(), Math.clamp(o.getZ(), in.minZ, in.maxZ), o.getYRot(), 0);
        return bed;
    }

    private static long crystals(GameTestHelper h, CrystalBeds.Bed bed) {
        return bed.stones.stream().filter(s -> h.getLevel().getBlockState(s).is(ModHoard.HOARD_CRYSTAL.get())).count();
    }

    private static void clear(GameTestHelper h, CrystalBeds.Bed bed) {
        bed.live(h.getLevel()).forEach(Onlooker::discard);
        for (BlockPos s : List.copyOf(bed.stones)) h.getLevel().setBlockAndUpdate(s, Blocks.END_STONE.defaultBlockState());
        h.getLevel().getEntitiesOfClass(ExperienceOrb.class, h.getBounds().inflate(8)).forEach(ExperienceOrb::discard);
    }

    @GameTest(template = "empty27", batch = "onlooker_rob", timeoutTicks = 200)
    public static void whoeverRobsABedInItsSightIsFiredOnButNotWhileItFeeds(GameTestHelper h) {
        CrystalBeds.Bed bed = bed(h, 4);
        h.assertTrue(crystals(h, bed) == OnlookerConfig.bedStart() && bed.live(h.getLevel()).size() == OnlookerConfig.makers(),
                "a new bed has " + crystals(h, bed) + " crystals and " + bed.live(h.getLevel()).size() + " eyes");
        ServerPlayer p = player(h, new Vec3(13.5, 1, 13.5));
        CrystalBeds.feed(h.getLevel(), bed);
        h.assertTrue(bed.phase == CrystalBeds.Phase.FEED, "with sculk beside it, it does not go down to feed");
        BlockPos first = bed.stones.get(0), second = bed.stones.get(1);
        p.gameMode.destroyBlock(first);
        h.assertTrue(h.getLevel().getBlockState(first).isAir() && bed.live(h.getLevel()).stream().noneMatch(Onlooker::angry), "eyes down at the sculk turned on a robber");
        bed.phase = CrystalBeds.Phase.WATCH;
        p.gameMode.destroyBlock(second);
        h.assertTrue(bed.live(h.getLevel()).stream().allMatch(Onlooker::angry), "not every eye turned on whoever mined the bed");
        // It survives a save, eyes and stones and all.
        CrystalBeds.Bed back = CrystalBeds.load(CrystalBeds.get(h.getLevel()).save(new net.minecraft.nbt.CompoundTag(), h.getLevel().registryAccess()), h.getLevel().registryAccess()).bedIfAny(bed.well);
        h.assertTrue(back != null && back.stones.equals(bed.stones) && back.eyes.equals(bed.eyes) && bed.centre.equals(back.centre), "the bed was not saved as it was");
        Onlooker one = bed.live(h.getLevel()).get(0), copy = ModOnlookers.ONLOOKER.get().create(h.getLevel());
        copy.load(one.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(one.shouldBeSaved() && bed.well.equals(copy.bed()), "an eye of a bed is not saved as one");
        clear(h, bed);
        done(h, p);
    }

    @GameTest(template = "empty27", batch = "onlooker_swallow", timeoutTicks = 100)
    public static void aStoneThatKeepsXpIsNeverPouredIntoACrystal(GameTestHelper h) {
        CrystalBeds.Bed bed = bed(h, 1);
        BlockPos at = h.absolutePos(new BlockPos(20, 0, 20));
        h.assertTrue(at.equals(KeptXp.keep(h.getLevel(), at, 5000)), "no stone was set on open End Stone");
        bed.phase = CrystalBeds.Phase.FILL;
        bed.filling = at;
        h.assertTrue(CrystalBeds.pour(h.getLevel(), bed, 100) == 0 && points(h, at) == 5000, "an eye poured into a fallen player's stone: " + points(h, at));
        h.getLevel().destroyBlock(at, true);
        h.assertTrue(orbs(h, at) == 5000, "the stone did not give all of it back");
        clear(h, bed);
        h.succeed();
    }

    /** With no ground for a stone it carries what fits and takes no more: nothing is lost. */
    @GameTest(template = "empty27", batch = "onlooker_void", timeoutTicks = 200)
    public static void overTheVoidTheBeamTakesOnlyWhatTheEyeCanCarry(GameTestHelper h) {
        Onlooker o = eye(h, new Vec3(13.5, 80, 13.5));
        ServerPlayer p = player(h, new Vec3(13.5, 78, 9.5));
        h.runAfterDelay(70, () -> {
            Vec3 up = h.absoluteVec(new Vec3(13.5, 78, 9.5));
            p.moveTo(up.x, up.y, up.z);
            long start = XpMath.pointsAtLevel(50);
            KeptXp.setPoints(p, start);
            for (int i = 0; i < 12; i++) o.strike(h.getLevel(), p);
            h.assertTrue(o.stray() == OnlookerConfig.strayMax(), "it carries " + o.stray());
            h.assertTrue(KeptXp.points(p) + o.stray() == start, "XP was lost: " + KeptXp.points(p) + " + " + o.stray() + " of " + start);
            h.assertTrue(o.shouldBeSaved(), "an eye carrying a player's XP is not saved");
            o.discard();
            done(h, p);
        });
    }

    @GameTest(template = "empty27", batch = "onlooker_make", timeoutTicks = 4000)
    public static void theyDrawOnSculkAndFillACrystal(GameTestHelper h) {
        CrystalBeds.Bed bed = bed(h, 6);
        long before = crystals(h, bed);
        CrystalBeds.feed(h.getLevel(), bed);
        h.onEachTick(() -> {
            if (h.getTick() % 20 == 0) CrystalBeds.step(h.getLevel(), bed);
        });
        h.succeedWhen(() -> {
            h.assertTrue(crystals(h, bed) > before, "no new crystal: " + bed.phase + ", carrying " + bed.live(h.getLevel()).stream().map(Onlooker::stray).toList());
            h.assertTrue(sculk(h) == 36, "sculk was lost: " + sculk(h) + " of 36 left");
            clear(h, bed);
        });
    }

    private static int sculk(GameTestHelper h) {
        int n = 0;
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) if (h.getBlockState(new BlockPos(x, 0, z)).is(Blocks.SCULK)) n++;
        return n;
    }

    /** Rowen, 2026-12-23: they must not destroy the sculk. Twenty hungry eyes over one field for four days leave every block of it. */
    @GameTest(template = "empty27", batch = "onlooker_sculk", timeoutTicks = 100000)
    public static void manyOnlookersOverASculkFieldLeaveEveryBlockOfIt(GameTestHelper h) {
        floor(h, 27, Blocks.SCULK);
        List<Onlooker> eyes = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Onlooker o = eye(h, new Vec3(3.5 + 5 * (i % 5), 5 + i % 3, 3.5 + 6 * (i / 5)));
            o.setNoAi(false);
            eyes.add(o);
        }
        int before = sculk(h);
        long[] drawn = new long[1];
        h.onEachTick(() -> {
            for (Onlooker o : eyes) if (o.full()) { // always hungry
                drawn[0] += o.stray();
                o.setStray(0);
            }
        });
        h.runAfterDelay(96000, () -> {
            int spots = (int) (drawn[0] / Math.max(1, OnlookerConfig.sculkXp()));
            h.assertTrue(before == 27 * 27 && sculk(h) == before, "the field lost sculk: " + sculk(h) + " of " + before);
            h.assertTrue(spots > before, "they hardly fed, so this proves nothing: " + spots + " spots drawn on");
            eyes.forEach(Onlooker::discard);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "onlooker", timeoutTicks = 100)
    public static void aDeathOutOfSightDropsAsUsual(GameTestHelper h) {
        Onlooker o = eye(h, new Vec3(2.5, 2.0, 4.5));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 0.5));
        // A wall between them: the eye cannot see the player.
        for (int x = 0; x < 5; x++) for (int y = 0; y < 5; y++) h.setBlock(new BlockPos(x, y, 2), Blocks.STONE);
        h.assertTrue(!o.sees(p), "the eye sees through stone");
        h.assertTrue(KeptXp.witness(h.getLevel(), p) != o, "the walled-off eye counts as a witness");
        KeptXp.setPoints(p, XpMath.pointsAtLevel(10));
        p.die(h.getLevel().damageSources().generic());
        h.assertTrue(kept(h, p.blockPosition(), 4).isEmpty(), "a death out of sight was set into a stone");
        h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(p.blockPosition()).inflate(4)).forEach(ExperienceOrb::discard);
        o.discard();
        done(h, p);
    }

    @GameTest(template = "empty5", batch = "onlooker", timeoutTicks = 100)
    public static void aThreatNearItsPlayerDrawsItsEye(GameTestHelper h) {
        Onlooker o = eye(h, new Vec3(2.5, 2.0, 4.5));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 0.5));
        o.chooseFocus(h.getLevel());
        h.assertTrue(o.lookTarget() != null, "it watches nobody");
        // An Enderman minding its own business is no threat.
        var man = h.spawn(EntityType.ENDERMAN, new Vec3(0.5, 1, 0.5));
        man.setNoAi(true);
        man.setPersistenceRequired();
        o.chooseFocus(h.getLevel());
        h.assertTrue(!(o.lookTarget() instanceof net.minecraft.world.entity.monster.EnderMan), "it warned of a calm Enderman");
        man.discard();
        Zombie z = h.spawn(EntityType.ZOMBIE, new Vec3(4.5, 1, 0.5));
        z.setNoAi(true);
        z.setPersistenceRequired();
        o.chooseFocus(h.getLevel());
        h.assertTrue(o.lookTarget() instanceof Zombie, "a zombie beside its player did not draw its eye: " + o.lookTarget());
        h.assertTrue(Onlooker.threatNear(h.getLevel(), p) != null, "no threat near the player");
        z.discard();
        o.chooseFocus(h.getLevel());
        h.assertTrue(!(o.lookTarget() instanceof Zombie), "it kept looking at a zombie that is gone");
        o.discard();
        h.runAfterDelay(2, () -> done(h, p));
    }

    @GameTest(template = "empty5", batch = "onlooker", timeoutTicks = 100)
    public static void hitItSpillsAQuarterAndBlinksKilledItPoursOut(GameTestHelper h) {
        TestChunks.force(h, OnlookerConfig.blinkRange() + 8); // XP that pours out in a chunk not yet ticking can't be found there
        Onlooker o = eye(h, new Vec3(2.5, 2.0, 2.5));
        o.setStray(400);
        Vec3 before = o.position();
        o.hurt(h.getLevel().damageSources().generic(), 1.0F);
        h.assertTrue(o.stray() == 400 && o.position().distanceTo(before) < 0.5, "a sourceless graze spilled or blinked it");
        o.invulnerableTime = 0;
        Zombie striker = h.spawn(EntityType.ZOMBIE, new Vec3(0.5, 1.0, 0.5));
        o.hurt(h.getLevel().damageSources().mobAttack(striker), 1.0F);
        striker.discard();
        h.assertTrue(o.stray() == 300, "a hit did not spill a quarter: " + o.stray());
        h.assertTrue(o.position().distanceTo(before) > OnlookerConfig.blinkRange() - 3, "a hit did not blink it away");
        o.kill();
        // Counted in the same tick: death drops its orbs at once, and left lying they are fair game for the other
        // Onlookers of this batch (strayRange reaches the neighbouring tests), which pulled one in and failed this test.
        int orbs = h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(o.blockPosition()).inflate(3)).stream()
                .mapToInt(x -> x.getValue() * ((io.github.rowena151.endoverhaul.mixin.ExperienceOrbAccessor) x).endoverhaul$count()).sum();
        h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(o.blockPosition()).inflate(6)).forEach(x -> x.discard());
        h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(before, before).inflate(6)).forEach(x -> x.discard());
        h.assertTrue(orbs == 300, "killed, it poured out " + orbs + " XP, not its 300");
        done(h);
    }
}
