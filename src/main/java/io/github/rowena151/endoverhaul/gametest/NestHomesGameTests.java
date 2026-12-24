package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.HomesConfig;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.crawler.ChorusHiveBlockEntity;
import io.github.rowena151.endoverhaul.crawler.CrawlerSacBlock;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import io.github.rowena151.endoverhaul.lith.LithVariant;
import io.github.rowena151.endoverhaul.nest.Nests;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModCrawlers;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.under.MothFlights;
import io.github.rowena151.endoverhaul.under.MothRoostBlock;
import io.github.rowena151.endoverhaul.under.RoostLife;
import io.github.rowena151.endoverhaul.under.RoostLosses;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Rowen 2026-12-23: wild nests make up their losses slowly, ones a player set down never do, and named or fed creatures stay. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class NestHomesGameTests {
    private NestHomesGameTests() {}

    private static final BlockPos AT = new BlockPos(2, 2, 2);

    /** {@code block} as a player sets it down at {@link #AT}. */
    private static BlockState setDown(GameTestHelper h, Block block) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        BlockPos abs = h.absolutePos(AT);
        BlockState s = block.getStateForPlacement(new BlockPlaceContext(p, InteractionHand.MAIN_HAND, new ItemStack(block),
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
        h.setBlock(AT, s);
        return s;
    }

    @GameTest(template = "empty5")
    public static void onlyAPlayersNestIsKept(GameTestHelper h) {
        for (Block b : List.of(ModCaves.CRAWLER_SAC.get(), ModUnder.CHIME_NEST.get(), ModUnder.MOTH_ROOST.get(), ModCrawlers.CHORUS_NEST.get())) {
            h.assertFalse(Nests.kept(b.defaultBlockState()), b + " grown wild counts as a player's");
            h.assertTrue(Nests.kept(setDown(h, b)), b + " set down by a player counts as wild");
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aKeptSacLaysOnlyWhenFed(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(AT);
        RandomSource r = RandomSource.create(7);
        for (boolean kept : new boolean[] {false, true}) {
            h.setBlock(AT, ModCaves.CRAWLER_SAC.get().defaultBlockState().setValue(CrawlerSacBlock.EGGS, 0).setValue(Nests.KEPT, kept));
            for (int i = 0; i < 600 && h.getBlockState(AT).getValue(CrawlerSacBlock.EGGS) == 0; i++) h.getBlockState(AT).randomTick(level, abs, r);
            int eggs = h.getBlockState(AT).getValue(CrawlerSacBlock.EGGS);
            h.assertTrue(kept ? eggs == 0 : eggs == 1, (kept ? "a kept" : "a wild") + " sac grew back " + eggs + " eggs");
        }
        CrawlerSacBlock.feed(level, abs, new ItemStack(net.minecraft.world.item.Items.BEEF));
        h.assertTrue(h.getBlockState(AT).getValue(CrawlerSacBlock.EGGS) == 1 && Nests.kept(h.getBlockState(AT)), "meat laid no egg: " + h.getBlockState(AT));
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "homes_nest")
    public static void aMovedChorusNestGrowsNoNewCrawlersAndSavesItsOwn(GameTestHelper h) {
        setDown(h, ModCrawlers.CHORUS_NEST.get());
        ChorusHiveBlockEntity nest = (ChorusHiveBlockEntity) h.getBlockEntity(AT);
        h.assertFalse(nest.wild(), "a moved nest still counts as wild");
        nest.storeNew(0);
        var out = nest.releaseAll(false, true);
        h.assertTrue(out.size() == 1 && out.get(0).isPersistenceRequired() && out.get(0).shouldBeSaved(), "a kept nest's Crawler is not saved");
        out.forEach(ChorusCrawler::discard);
        h.setBlock(AT, ModCrawlers.CHORUS_NEST.get());
        ChorusHiveBlockEntity wild = (ChorusHiveBlockEntity) h.getBlockEntity(AT);
        h.assertTrue(wild.wild(), "a wild nest counts as a player's");
        h.succeed();
    }

    private static BlockState roost(int moths, boolean kept) {
        return ModUnder.MOTH_ROOST.get().defaultBlockState().setValue(MothRoostBlock.MOTHS, moths).setValue(Nests.KEPT, kept);
    }

    /** A killed moth is made up for after a day, not in half a minute; one a creature ate or that strayed costs the roost nothing. */
    @GameTest(template = "empty5", batch = "homes_roost")
    public static void aRoostMakesUpForAKilledMothInADay(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(AT.above(2));
        level.setBlockAndUpdate(abs, roost(3, false));
        MothRoostBlock.release(level, abs, false);
        var out = level.getEntitiesOfClass(ChorusMoth.class, new AABB(abs).inflate(3));
        h.assertTrue(out.size() == 3, out.size() + " moths out");
        out.get(0).discard(); // strayed
        out.get(1).hurt(level.damageSources().playerAttack(h.makeMockPlayer(GameType.SURVIVAL)), 1000);
        out.get(2).setCustomName(Component.literal("Lampwick"));
        out.get(2).setPersistenceRequired(); // as a name tag does
        long now = level.getGameTime();
        RoostLosses losses = RoostLosses.get(level);
        h.assertTrue(losses.lost(abs, now) == 2, "the roost counts " + losses.lost(abs, now) + " lost, not the killed and the named one");
        h.assertTrue(losses.lost(abs, now + HomesConfig.mothReturnTicks() + 1) == 1, "none was made up for after a day");
        h.assertTrue(losses.lost(abs, now + 2L * HomesConfig.mothReturnTicks() + 1) == 0, "one is still missing after two days");
        AABB room = new AABB(abs).inflate(1);
        for (int i = 0; i < 2000; i++) RoostLife.keep(level, abs, room, true, false, false);
        int in = level.getBlockState(abs).getValue(MothRoostBlock.MOTHS);
        out.forEach(ChorusMoth::discard);
        h.assertTrue(in == 1, "the roost holds " + in + " after two real losses out of three");
        h.succeed();
    }

    /**
     * World gen sets a moth by a hollow's roost and makes it stay before it is in the world. Nobody took it: it keeps its home, and
     * the world is not read (that froze the server for good, 2026-12-24).
     */
    @GameTest(template = "empty5", batch = "homes_roost")
    public static void aMothStillBeingMadeIsNotTakenFromItsRoost(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos roost = h.absolutePos(AT).offset(1 << 20, 0, 0); // land that was never made
        ChorusMoth m = ModPrey.CHORUS_MOTH.get().create(level);
        MothFlights.setHome(m, roost);
        m.setPersistenceRequired();
        h.assertTrue(roost.equals(MothFlights.home(m)), "the moth lost its home");
        h.assertTrue(RoostLosses.get(level).lost(roost, level.getGameTime()) == 0, "the roost counts it as lost");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "homes_roost")
    public static void aKeptRoostIsNeverRestockedAndItsMothsAreSaved(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(AT.above(2));
        level.setBlockAndUpdate(abs, roost(0, true));
        for (int i = 0; i < 2000; i++) RoostLife.keep(level, abs, new AABB(abs).inflate(1), true, false, false);
        h.assertTrue(level.getBlockState(abs).getValue(MothRoostBlock.MOTHS) == 0, "a kept roost made moths out of nothing");
        level.setBlockAndUpdate(abs, roost(1, true));
        MothRoostBlock.release(level, abs, false);
        var out = level.getEntitiesOfClass(ChorusMoth.class, new AABB(abs).inflate(3));
        h.assertTrue(out.size() == 1 && out.get(0).isPersistenceRequired(), "a kept roost's moth can vanish");
        h.assertTrue(MothRoostBlock.enter(level, abs, out.get(0)), "it can't go home");
        ChorusMoth named = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 2.5, 2.5));
        named.setCustomName(Component.literal("Lampwick"));
        MothFlights.setHome(named, abs);
        h.assertFalse(MothRoostBlock.enter(level, abs, named), "a named moth went in and lost its name");
        named.discard();
        // a moth that moves between two wild roosts is lost to neither; one led off on a lead is lost, once
        BlockPos other = abs.east(2);
        level.setBlockAndUpdate(other, roost(0, false));
        level.setBlockAndUpdate(abs, roost(0, false));
        long now = level.getGameTime();
        ChorusMoth moved = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 2.5, 2.5));
        MothFlights.setHome(moved, other);
        h.assertTrue(MothRoostBlock.enter(level, abs, moved) && RoostLosses.get(level).lost(other, now) == 0, "a moth that moved next door counts as lost");
        ChorusMoth led = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 2.5, 2.5));
        MothFlights.setHome(led, other);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        led.setLeashedTo(player, false);
        led.setLeashedTo(player, false);
        h.assertTrue(RoostLosses.get(level).lost(other, now) == 1, "a moth on a lead counts as " + RoostLosses.get(level).lost(other, now) + " lost");
        led.discard();
        level.setBlockAndUpdate(other, Blocks.AIR.defaultBlockState());
        // full, a kept roost hatches no more
        level.setBlockAndUpdate(abs, roost(3, true));
        level.setBlockAndUpdate(other, Blocks.CHORUS_FLOWER.defaultBlockState());
        h.assertFalse(MothRoostBlock.hatch(level, abs), "a full kept roost hatched another");
        level.setBlockAndUpdate(other, Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aFedCrawlerAndFrogStay(GameTestHelper h) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        for (var type : List.of(ModCrawlers.CHORUS_CRAWLER.get(), io.github.rowena151.endoverhaul.registry.ModTearPond.TEAR_FROG.get())) {
            var a = type.create(h.getLevel()); // h.spawn would keep it by itself
            a.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
            h.assertFalse(a.shouldBeSaved(), a + " is saved before anyone fed it");
            a.setInLove(p);
            h.assertTrue(a.shouldBeSaved() && !a.removeWhenFarAway(1e6) || a.isPersistenceRequired(), a + " is not kept after it was fed");
            a.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "homes_lith")
    public static void aLithsLaneRemembersItsName(GameTestHelper h) {
        var level = h.getLevel();
        LithLanes lanes = LithLanes.get(level);
        Vec3 a = h.absoluteVec(new Vec3(0, 2, 0));
        LithLanes.Lane lane = lanes.add(a, a.add(30, 0, 0), LithVariant.values()[0], (float) EndOverhaulConfig.lithHealth(), 0);
        try {
            Lith l = ModLith.LITH.get().create(level);
            l.bind(lane, level.getGameTime());
            l.setCustomName(Component.literal("Ferry"));
            LithLanes read = LithLanes.load(lanes.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
            h.assertTrue(read.lane(lane.id).name != null && read.lane(lane.id).name.getString().equals("Ferry"), "the lane saved no name");
            Lith again = ModLith.LITH.get().create(level);
            again.bind(read.lane(lane.id), level.getGameTime());
            h.assertTrue(again.hasCustomName() && again.getCustomName().getString().equals("Ferry"), "the Lith came back without its name");
        } finally {
            lanes.removeLane(lane.id);
        }
        h.succeed();
    }
}
