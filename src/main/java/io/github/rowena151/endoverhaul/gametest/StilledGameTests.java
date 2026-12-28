package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.StilledConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.stilled.CastOff;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import io.github.rowena151.endoverhaul.stilled.StilledEvents;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Stilled (docs/12): they keep their walls, answer a blow together, and are free the day their dragon dies. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class StilledGameTests {
    private StilledGameTests() {}

    private static final BlockPos MIDDLE = new BlockPos(6, 1, 6);

    /** A purpur room, 9 across inside and 4 high. */
    private static void room(GameTestHelper h) {
        for (int x = 1; x <= 11; x++)
            for (int z = 1; z <= 11; z++)
                for (int y = 0; y <= 5; y++)
                    if (y == 0 || y == 5 || x == 1 || x == 11 || z == 1 || z == 11) h.setBlock(new BlockPos(x, y, z), Blocks.PURPUR_BLOCK);
    }

    private static Stilled stilled(GameTestHelper h, BlockPos at) {
        Stilled s = h.spawn(ModCityFolk.STILLED.get(), at);
        s.setHome(h.absolutePos(at));
        return s;
    }

    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 500)
    public static void itPutsBackAWallBlockSomeoneBroke(GameTestHelper h) {
        room(h);
        Stilled s = stilled(h, MIDDLE);
        BlockPos hole = new BlockPos(11, 2, 5);
        var stairs = Blocks.PURPUR_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
        h.setBlock(hole, Blocks.AIR);
        h.assertTrue(StilledEvents.remember(h.getLevel(), h.absolutePos(hole), stairs), "no Stilled remembered a purpur block broken in its room");
        h.assertFalse(StilledEvents.remember(h.getLevel(), h.absolutePos(hole), Blocks.STONE.defaultBlockState()), "it remembered plain stone");
        s.hurryUp();
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(hole).is(Blocks.PURPUR_STAIRS), "the hole is still open; " + s.remembered() + " remembered, carrying " + s.isCarrying() + " at " + h.relativePos(s.blockPosition()));
            h.assertTrue(h.getBlockState(hole).getValue(StairBlock.FACING) == Direction.WEST, "it put the stairs back the wrong way round");
            h.assertTrue(s.remembered() == 0 && !s.isCarrying(), "it still thinks the wall is open");
        });
    }

    /** With nothing to put back it still works, and leaves its room as it was. */
    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 700)
    public static void itCarriesBlocksToItsWallsAndAddsNone(GameTestHelper h) {
        room(h);
        Stilled s = stilled(h, MIDDLE);
        boolean[] carried = {false};
        h.succeedWhen(() -> {
            s.hurryUp();
            carried[0] |= s.isCarrying();
            h.assertTrue(carried[0] && !s.isCarrying(), "it never carried a block to a wall and set it");
            for (int x = 2; x <= 10; x++) for (int z = 2; z <= 10; z++) for (int y = 1; y <= 4; y++) h.assertBlockPresent(Blocks.AIR, new BlockPos(x, y, z));
        });
    }

    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 60)
    public static void strikeOneAndTheOthersCome(GameTestHelper h) {
        room(h);
        Stilled a = stilled(h, MIDDLE), b = stilled(h, new BlockPos(9, 1, 9));
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(3, 1, 3));
        a.setCarrying(true);
        a.hurt(h.getLevel().damageSources().mobAttack(pig), 1);
        h.assertTrue(a.getTarget() == pig && !a.isCarrying(), "the one that was struck does not turn on who did it, its load put down");
        h.assertTrue(b.getTarget() == pig, "the other one in the room pays it no mind");
        a.hurt(h.getLevel().damageSources().mobAttack(b), 1);
        h.assertTrue(a.getTarget() == pig, "they turned on each other");
        h.succeed();
    }

    /** It never follows out of its city, and goes back to its work. */
    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 60)
    public static void itLetsGoOfOneWhoLeaves(GameTestHelper h) {
        room(h);
        Stilled s = stilled(h, MIDDLE);
        Pig pig = h.spawn(EntityType.PIG, new BlockPos(8, 1, 6));
        s.setTarget(pig);
        h.assertTrue(s.getTarget() == pig, "it would not fight in its own room");
        pig.moveTo(pig.getX() + 60, pig.getY(), pig.getZ());
        pig.setNoGravity(true);
        h.runAfterDelay(3, () -> {
            h.assertTrue(s.getTarget() == null, "it still hunts something 60 blocks from its place");
            pig.discard();
            h.succeed();
        });
    }

    /** Struck from the other end of the hall it still comes, quicker than it works, for as long as it is angry and no longer. */
    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 600)
    public static void struckFromAfarItComesUntilItsAngerIsSpent(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.PURPUR_BLOCK);
        Stilled a = stilled(h, new BlockPos(2, 1, 2)), b = stilled(h, new BlockPos(2, 1, 6));
        double calm = a.getAttributeValue(Attributes.MOVEMENT_SPEED);
        ServerPlayer you = TestPlayers.survivor(h, new Vec3(24.5, 1, 20.5));
        you.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        you.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        you.setHealth(1000);
        double far = a.distanceTo(you);
        h.assertTrue(far > 25, "too near to tell: " + far);
        a.hurt(h.getLevel().damageSources().playerAttack(you), 1);
        h.assertTrue(a.getTarget() == you && b.getTarget() == you, "one struck from " + (int) far + " blocks off, and the one beside it, let it be");
        h.assertTrue(a.getAttributeValue(Attributes.MOVEMENT_SPEED) > calm, "anger does not make it quicker");
        double[] near = {far};
        h.onEachTick(() -> near[0] = Math.min(near[0], a.distanceTo(you)));
        h.runAfterDelay(StilledConfig.angerTicks() + 20, () -> {
            h.assertTrue(near[0] < 4, "it never got nearer than " + near[0]);
            h.assertTrue(a.getTarget() == null && a.getAttributeValue(Attributes.MOVEMENT_SPEED) == calm, "it is still angry");
            h.succeed();
        });
    }

    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 200)
    public static void itsDragonsDeathFreesIt(GameTestHelper h) {
        room(h);
        var l = h.getLevel();
        Stilled s = stilled(h, MIDDLE);
        long key = 0x571113DL, now = l.getGameTime();
        s.setDomainKey(key);
        s.setCarrying(true);
        var reg = DomainRegistry.get(l.getServer());
        h.runAfterDelay(50, () -> {
            h.assertFalse(s.isFree() || s.canBeLeashed(), "it is free with its dragon alive");
            reg.restore(key, new DomainRegistry.Entry(DomainState.SLAIN, now, now));
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(s.isFree() && !s.isCarrying(), "its dragon is dead and it is still in its irons");
            reg.restore(key, new DomainRegistry.Entry(DomainState.ACTIVE, now, now));
            // Saved and loaded, it is still free.
            CompoundTag tag = new CompoundTag();
            s.addAdditionalSaveData(tag);
            Stilled again = ModCityFolk.STILLED.get().create(l);
            again.readAdditionalSaveData(tag);
            h.assertTrue(again.isFree() && s.home().equals(again.home()), "a reload put it back in irons, or lost its place");
            for (CastOff.Part p : CastOff.Part.values()) h.assertTrue(again.wears(p) == s.wears(p), "a reload put back or took off its " + p);
            h.succeed();
        });
    }

    /** Its irons fall off one after another and lie on the floor; the block out of its hands does too when it is struck. */
    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 200)
    public static void whatFallsOffItLiesOnTheFloor(GameTestHelper h) {
        room(h);
        Stilled s = stilled(h, MIDDLE), struck = stilled(h, new BlockPos(9, 1, 9));
        s.setNoAi(true);
        struck.setCarrying(true);
        struck.setTarget(h.spawn(EntityType.PIG, new BlockPos(9, 1, 7)));
        var seen = new java.util.TreeSet<Integer>();
        h.runAfterDelay(1, () -> s.release(h.getLevel()));
        h.onEachTick(() -> seen.add((int) h.getEntities(ModCityFolk.CAST_OFF.get()).stream().filter(c -> c.part() != CastOff.Part.LOAD).count()));
        h.runAfterDelay(60, () -> {
            var fallen = h.getEntities(ModCityFolk.CAST_OFF.get());
            var parts = fallen.stream().map(CastOff::part).sorted().toList();
            h.assertTrue(parts.equals(java.util.List.of(CastOff.Part.values())), "on the floor lie " + parts);
            h.assertTrue(seen.equals(java.util.Set.of(0, 1, 2, 3, 4)), "the irons did not fall one by one: " + seen);
            for (CastOff c : fallen) h.assertTrue(c.onGround() && Math.abs(h.relativeVec(c.position()).y - 1) < 0.01, c.part() + " does not lie on the floor");
            for (CastOff.Part p : CastOff.Part.values()) h.assertFalse(p != CastOff.Part.LOAD && s.wears(p), "it still wears its " + p);
            h.succeed();
        });
    }

    /** A free one mends nothing where it was freed; led somewhere and let go, it mends what is there. */
    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 700)
    public static void ledSomewhereItMendsCrumbledPurpur(GameTestHelper h) {
        room(h);
        BlockPos worn = new BlockPos(1, 2, 6);
        var crumbled = ModCities.CRUMBLED_PURPUR_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
        h.setBlock(worn, crumbled);
        Stilled s = stilled(h, MIDDLE);
        s.setFree();
        Pig holder = h.spawn(EntityType.PIG, new BlockPos(5, 1, 6));
        holder.setNoAi(true);
        h.runAfterDelay(20, () -> {
            h.assertFalse(s.isSettled(), "it settled where no one led it");
            h.assertTrue(s.canBeLeashed(), "a free one can't be led");
            s.setLeashedTo(holder, true);
        });
        h.runAfterDelay(30, () -> {
            s.dropLeash(true, false);
            holder.discard();
        });
        h.runAfterDelay(32, () -> h.succeedWhen(() -> {
            h.assertTrue(s.isSettled(), "let off its lead, it did not settle");
            s.hurryUp();
            var now = h.getBlockState(worn);
            h.assertTrue(now.is(Blocks.PURPUR_STAIRS) && now.getValue(StairBlock.FACING) == Direction.NORTH, "the crumbled stairs are still " + now + "; it is at " + h.relativePos(s.blockPosition()) + ", carrying " + s.isCarrying() + ", home " + h.relativePos(s.home()));
        }));
    }

    /** A crumbled block it can't get to, the nearest one, does not keep it from the rest. */
    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 900)
    public static void itPassesOverACrumbledBlockItCannotReach(GameTestHelper h) {
        room(h);
        BlockPos at = new BlockPos(9, 1, 6), outside = new BlockPos(14, 1, 6), inside = new BlockPos(9, 2, 11);
        h.setBlock(outside, ModCities.CRUMBLED_PURPUR_STAIRS.get());
        h.setBlock(inside, ModCities.CRUMBLED_PURPUR_STAIRS.get());
        Stilled s = stilled(h, at);
        s.setFree();
        Pig holder = h.spawn(EntityType.PIG, at.west());
        holder.setNoAi(true);
        s.setLeashedTo(holder, true);
        h.runAfterDelay(5, () -> {
            s.dropLeash(true, false);
            holder.discard();
        });
        h.runAfterDelay(7, () -> h.succeedWhen(() -> {
            s.hurryUp();
            h.assertTrue(h.getBlockState(inside).is(Blocks.PURPUR_STAIRS), "it never got to the crumbled stairs in its own wall; home " + h.relativePos(s.home()) + ", at " + h.relativePos(s.blockPosition()));
            h.assertTrue(ModCities.isCrumbled(h.getBlockState(outside)), "it mended a block through the wall and three blocks beyond it");
        }));
    }

    /** Carried far off, a held one leaves its walls alone and a free one makes itself a new place. */
    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 60)
    public static void carriedOffItDoesNotReachForItsOldRooms(GameTestHelper h) {
        room(h);
        Stilled held = stilled(h, MIDDLE), free = stilled(h, new BlockPos(9, 1, 9));
        BlockPos old = h.absolutePos(MIDDLE).offset(0, 0, 400);
        held.setHome(old);
        free.setFree();
        free.setHome(old);
        h.onEachTick(() -> {
            held.hurryUp();
            h.assertFalse(held.isCarrying() || h.getLevel().hasChunkAt(old), "it still works at rooms 400 blocks away");
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(held.home().equals(old) && free.home().closerThan(free.blockPosition(), 12), "the held one changed its place, or the free one did not");
            h.succeed();
        });
    }

    /** An Enderman blinks before its eyes: in irons it tries to do it too, and stays; a free one doesn't. */
    @GameTest(template = "empty27", batch = "stilled", timeoutTicks = 500)
    public static void itTriesToBlinkAfterAnEnderman(GameTestHelper h) {
        room(h);
        Stilled s = stilled(h, MIDDLE), free = stilled(h, new BlockPos(9, 1, 9));
        for (Stilled one : List.of(s, free)) one.goalSelector.removeAllGoals(g -> true);
        free.setFree();
        EnderMan man = h.spawn(EntityType.ENDERMAN, new BlockPos(3, 1, 3));
        man.setNoAi(true);
        Vec3 stood = s.position();
        h.runAfterDelay(210, () -> { // it leaves it be for its first ten seconds
            Vec3 to = h.absoluteVec(new Vec3(3.5, 1, 9.5));
            NeoForge.EVENT_BUS.post(new EntityTeleportEvent.EnderEntity(man, to.x, to.y, to.z));
            h.runAfterDelay(3, () -> h.assertFalse("try_blink".equals(s.company().shown()), "it tries though nobody went anywhere"));
        });
        h.runAfterDelay(230, () -> {
            Vec3 to = h.absoluteVec(new Vec3(3.5, 1, 9.5));
            NeoForge.EVENT_BUS.post(new EntityTeleportEvent.EnderEntity(man, to.x, to.y, to.z));
            man.moveTo(to.x, to.y, to.z);
        });
        h.runAfterDelay(300, () -> {
            h.assertTrue("try_blink".equals(s.company().shown()), "it shows " + s.company().shown());
            h.assertFalse("try_blink".equals(free.company().shown()), "a free one tries");
            h.assertTrue(s.position().distanceTo(stood) < 0.5, "it went somewhere");
        });
        h.runAfterDelay(400, () -> {
            h.assertFalse(s.company().holding(), "it is still at it");
            h.assertFalse(s.tryToBlink(null), "it tries over and over");
            h.succeed();
        });
    }
}
