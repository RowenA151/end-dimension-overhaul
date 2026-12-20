package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.Pilgrims;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A First visiting the Overworld (docs/07): where and when it comes, its fade, its blink, its one gift. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class PilgrimGameTests {
    private static final long MIDNIGHT = 18000, NOON = 6000;

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
    }

    /** A visitor made by hand (the spawner's rules are tested on their own). */
    private static TheFirst visitor(GameTestHelper h) {
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(2, 1, 2));
        f.makePilgrim(h.absolutePos(new BlockPos(2, 1, 2)), h.getLevel().getGameTime() + 24000);
        f.setPersistenceRequired();
        f.setNoAi(true);
        return f;
    }

    @GameTest(template = "empty5", batch = "pilgrim_spawn")
    public static void aVisitorComesOnlyToTheOverworldAtNight(GameTestHelper h) {
        floor(h);
        BlockPos at = h.absolutePos(new BlockPos(2, 1, 2));
        h.assertTrue(Pilgrims.night(MIDNIGHT) && !Pilgrims.night(NOON) && Pilgrims.night(24000L * 5 + 14000) && !Pilgrims.night(23500),
                "night is not dusk to dawn");
        h.assertTrue(Pilgrims.spawnOn(h.getLevel(), at, at, NOON) == null, "a First came by day");
        var end = h.getLevel().getServer().getLevel(Level.END);
        if (end != null) h.assertTrue(Pilgrims.spawnOn(end, at, at, MIDNIGHT) == null, "a First 'visited' the End");
        var nether = h.getLevel().getServer().getLevel(Level.NETHER);
        if (nether != null) h.assertTrue(Pilgrims.spawnOn(nether, at, at, MIDNIGHT) == null, "a First visited the Nether");
        TheFirst f = Pilgrims.spawnOn(h.getLevel(), at, at, MIDNIGHT);
        h.assertTrue(f != null, "no First came to the Overworld at night under the sky");
        f.setPersistenceRequired();
        h.assertTrue(f.pilgrim() && f.well() == null && f.role() == io.github.rowena151.endoverhaul.first.FirstRole.NONE,
                "the visitor is not a plain pilgrim with no well");
        h.assertTrue(f.pilgrimUntil() == h.getLevel().getGameTime() + EndOverhaulConfig.visitStayTicks(), "it does not stay firstVisits.stayTicks");
        // Only one near a player.
        h.assertTrue(Pilgrims.spawnOn(h.getLevel(), at.east(), at, MIDNIGHT) == null, "a second visitor came beside the first");
        f.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "pilgrim", timeoutTicks = 400)
    public static void aVisitorFadesLeavingAnEchoShardAndSculk(GameTestHelper h) {
        floor(h);
        TheFirst f = visitor(h);
        f.setNoAi(false); // its own tick runs the fade
        f.startFade();
        h.assertTrue(f.fading() == EndOverhaulConfig.visitFadeTicks(), "the fade did not begin");
        h.runAfterDelay(EndOverhaulConfig.visitFadeTicks() + 10, () -> {
            h.assertTrue(f.isRemoved(), "the visitor did not fade");
            var shards = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(6),
                    i -> i.getItem().is(Items.ECHO_SHARD));
            h.assertTrue(shards.size() == 1, "a faded visitor left " + shards.size() + " Echo Shards, not one");
            h.assertBlockPresent(Blocks.SCULK, new BlockPos(2, 0, 2));
            shards.forEach(ItemEntity::discard);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "pilgrim")
    public static void aHurtVisitorBlinksAwayLeavingNothing(GameTestHelper h) {
        floor(h);
        TheFirst f = visitor(h);
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        f.hurt(h.getLevel().damageSources().playerAttack(p), 2F);
        h.assertTrue(f.isRemoved(), "a hurt visitor stayed");
        h.runAfterDelay(5, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(6)).isEmpty(),
                    "a hurt visitor left something behind");
            h.assertBlockPresent(Blocks.DIRT, new BlockPos(2, 0, 2));
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "pilgrim")
    public static void aVisitorTakesATrinketOnlyOnce(GameTestHelper h) {
        floor(h);
        TheFirst f = visitor(h);
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModFirst.FIRST_TRINKET.get(), 2));
        var r = io.github.rowena151.endoverhaul.first.TrinketOffer.offer(f, p, InteractionHand.MAIN_HAND, 0);
        h.assertTrue(r == InteractionResult.SUCCESS, "the visitor refused a trinket: " + r);
        r = io.github.rowena151.endoverhaul.first.TrinketOffer.offer(f, p, InteractionHand.MAIN_HAND, 0);
        h.assertTrue(r == InteractionResult.FAIL && p.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 1, "the visitor gave twice");
        h.assertTrue(f.trinketReadyAt() == Long.MAX_VALUE, "the visitor will give again some day");
        f.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "pilgrim")
    public static void mobsTakeNoNoticeOfAVisitor(GameTestHelper h) {
        floor(h);
        TheFirst f = visitor(h);
        var z = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        z.setPersistenceRequired();
        z.setTarget(f);
        h.assertTrue(z.getTarget() == null, "a zombie took a visitor for its target");
        z.discard();
        f.discard();
        h.succeed();
    }
}
