package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.crawler.SeamCaches;
import io.github.rowena151.endoverhaul.crawler.SeamCrawler;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.worldgen.CaveDecorFeature;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** w6 "Seams worth the dark": sealed caches behind a void-slate mark, the crawlers that answer them, sac string and seam mouths. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class SeamCacheGameTests {
    private SeamCacheGameTests() {}

    /**
     * A carving with cache share 1 in a solid end-stone block with a small room in front of the wall: the mark is
     * Polished Void Slate, the pot sits sealed behind it on the seam-cache table and tagged, and the table resolves and
     * always pays something (Ender Pearls at least), with every listed prize turning up in 400 rolls.
     */
    @GameTest(template = "empty5", batch = "seams", timeoutTicks = 40)
    public static void aCacheCarvingSealsAPotBehindAVoidSlateMark(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int x = 0; x < 5; x++)
            for (int y = 0; y < 5; y++)
                for (int z = 0; z < 5; z++) {
                    boolean room = x >= 1 && x <= 3 && y >= 1 && y <= 2 && z <= 1;
                    h.setBlock(new BlockPos(x, y, z), room ? Blocks.AIR : Blocks.END_STONE);
                }
        BlockPos wall = h.absolutePos(new BlockPos(2, 1, 2));
        h.assertTrue(CaveDecorFeature.carvingForTest(level, wall, Direction.SOUTH, RandomSource.create(7), 1.0), "the carving set nothing");
        h.assertBlockPresent(ModGround.POLISHED_VOID_SLATE.get(), new BlockPos(2, 1, 2));
        for (BlockPos f : new BlockPos[] {new BlockPos(2, 2, 2), new BlockPos(1, 0, 2), new BlockPos(3, 1, 2)})
            h.assertTrue(level.getBlockState(h.absolutePos(f)).is(Blocks.END_STONE_BRICKS)
                    || level.getBlockState(h.absolutePos(f)).is(io.github.rowena151.endoverhaul.registry.ModEndStone.CRACKED_END_STONE_BRICKS.get()), "the cache's frame has a gap at " + f);
        h.assertBlockPresent(io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get(), new BlockPos(2, 1, 3));
        var be = level.getBlockEntity(h.absolutePos(new BlockPos(2, 1, 3)));
        h.assertTrue(be instanceof DecoratedPotBlockEntity pot && SeamCaches.LOOT.equals(pot.getLootTable()), "the pot is not on chests/seam_cache: " + be);
        h.assertTrue(SeamCaches.isCache(be) && ((DecoratedPotBlockEntity) be).getPersistentData().getBoolean(SeamCaches.TAG), "the pot is not tagged as a cache");
        var table = level.getServer().reloadableRegistries().getLootTable(SeamCaches.LOOT);
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            LootParams p = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
            var got = table.getRandomItems(p);
            h.assertTrue(!got.isEmpty(), "a seam cache rolled nothing");
            all.addAll(got);
        }
        for (var item : new net.minecraft.world.item.Item[] {Items.ENDER_PEARL, Items.ECHO_SHARD, io.github.rowena151.endoverhaul.registry.ModFirst.ARCHITECTURAL_FRAGMENT.get()})
            h.assertTrue(all.stream().anyMatch(s -> s.is(item)), "400 seam caches gave no " + item);
        h.assertTrue(all.stream().noneMatch(s -> s.is(Items.ENDER_PEARL) && s.getCount() > 3), "a cache gave over 3 pearls");
        h.succeed();
    }

    /**
     * The First's urn is a decorated pot under its own look: it keeps its stack through a save, broken by hand it comes
     * away whole and spills the stack, and broken by a pickaxe it shatters into End Cobblestone.
     */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aFirstUrnHoldsAStackAndSpillsIt(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var urn = io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get();
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        for (boolean pick : new boolean[] {false, true}) {
            BlockPos at = new BlockPos(2, 1, 2), p = h.absolutePos(at);
            player.moveTo(h.absoluteVec(new Vec3(2.5, 1, 0.5)));
            h.setBlock(at, urn);
            var be = (DecoratedPotBlockEntity) level.getBlockEntity(p);
            be.setTheItem(new ItemStack(Items.ENDER_PEARL, 5));
            var pipe = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, p, net.minecraft.core.Direction.UP);
            h.assertTrue(pipe != null && pipe.getStackInSlot(0).getCount() == 5, "a pipe can't see into the urn");
            var saved = be.saveWithFullMetadata(level.registryAccess());
            var back = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(p, level.getBlockState(p), saved, level.registryAccess());
            h.assertTrue(back instanceof io.github.rowena151.endoverhaul.block.FirstUrnBlockEntity u && u.getTheItem().getCount() == 5, "the urn's stack was lost in a save: " + saved);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pick ? new ItemStack(Items.IRON_PICKAXE) : ItemStack.EMPTY);
            h.assertTrue(player.gameMode.destroyBlock(p), "the urn did not break");
            int pearls = 0, urns = 0, cobble = 0;
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(2))) {
                ItemStack s = e.getItem();
                if (s.is(Items.ENDER_PEARL)) pearls += s.getCount();
                else if (s.is(urn.asItem())) urns += s.getCount();
                else if (s.is(io.github.rowena151.endoverhaul.registry.ModEndStone.END_COBBLESTONE.get().asItem())) cobble += s.getCount();
                e.discard();
            }
            h.assertTrue(pearls == 5, "the urn spilled " + pearls + " of 5 pearls");
            h.assertTrue(pick ? urns == 0 && cobble >= 1 : urns == 1 && cobble == 0, (pick ? "by pickaxe" : "by hand") + " it left " + urns + " urns and " + cobble + " cobble");
        }
        h.succeed();
    }

    /**
     * In a dark sealed cave, a cache's alarm hatches the sac beside it; once the cave is lit, the same alarm hatches
     * nothing. Breaking a cache (out of the End here) pays its table at the pot once, and leaves an ordinary pot's state:
     * no tag, no table, so it can never sound again.
     */
    @GameTest(template = "empty5", batch = "seams", timeoutTicks = 200)
    @SuppressWarnings("deprecation")
    public static void breakingACacheHatchesTheSacsInTheDarkNotInLight(GameTestHelper h) {
        CaveGameTests.cave(h);
        ServerLevel level = h.getLevel();
        BlockPos sac = new BlockPos(1, 1, 2), light = new BlockPos(2, 1, 2), potAt = new BlockPos(3, 1, 3);
        BlockPos[] faces = {new BlockPos(1, 1, 1), new BlockPos(1, 1, 3), light};
        h.setBlock(sac, ModCaves.CRAWLER_SAC.get());
        h.setBlock(potAt, io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get());
        BlockPos pot = h.absolutePos(potAt);
        var player = h.makeMockServerPlayerInLevel();
        player.moveTo(h.absoluteVec(new Vec3(3.5, 1, 1.5)));
        CaveGameTests.stepped(h, () -> java.util.Arrays.stream(faces).allMatch(f -> CaveGameTests.lit(h, f, false)), () -> {
            int n = withSpawning(h, () -> SeamCaches.alarm(level, pot));
            h.assertTrue(n >= 1, "the cache's alarm hatched no sac in the dark");
            for (SeamCrawler c : level.getEntitiesOfClass(SeamCrawler.class, new AABB(pot).inflate(10))) {
                h.assertTrue(c.isHatchling(), "the alarm hatched a grown crawler");
                c.discard();
            }
            // a sealed cache pays its whole table once
            DecoratedPotBlockEntity be = (DecoratedPotBlockEntity) level.getBlockEntity(pot);
            be.setLootTable(SeamCaches.LOOT, 42L);
            be.getPersistentData().putBoolean(SeamCaches.TAG, true);
            h.assertTrue(SeamCaches.isCache(be), "a tagged pot is no cache");
            h.assertTrue(SeamCaches.broken(level, pot, be, player) == 0, "a cache out of the End sounded the alarm");
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pot).inflate(2));
            h.assertTrue(!drops.isEmpty(), "a broken cache paid nothing");
            drops.forEach(Entity::discard);
            h.assertFalse(SeamCaches.isCache(be), "a broken cache is still a cache");
            SeamCaches.payOut(level, pot, be, player);
            h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(pot).inflate(2)).isEmpty(), "a cache paid twice");
            h.setBlock(light, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15));
        }, t -> {
            for (BlockPos f : faces)
                if (!CaveGameTests.lit(h, f, true)) throw new GameTestAssertException("the new light never reached " + f);
            int n = withSpawning(h, () -> SeamCaches.alarm(level, pot));
            for (SeamCrawler c : level.getEntitiesOfClass(SeamCrawler.class, new AABB(pot).inflate(10))) c.discard();
            h.assertTrue(n == 0, "the alarm hatched a sac into bright light");
            level.getServer().getPlayerList().remove(player);
        });
    }

    private static int withSpawning(GameTestHelper h, java.util.function.IntSupplier f) {
        var rule = h.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean was = rule.get();
        rule.set(true, h.getLevel().getServer());
        try {
            return f.getAsInt();
        } finally {
            rule.set(was, h.getLevel().getServer());
        }
    }

    /** A Crawler Sac broken without Silk Touch drops 1 to 3 string (seamCrawler.sacStringMin..Max). */
    @GameTest(template = "empty5", batch = "seams", timeoutTicks = 40)
    public static void aBrokenCrawlerSacDropsString(GameTestHelper h) {
        BlockPos sac = new BlockPos(2, 1, 2);
        h.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        int total = 0;
        for (int i = 0; i < 6; i++) {
            h.setBlock(sac, ModCaves.CRAWLER_SAC.get());
            h.getLevel().destroyBlock(h.absolutePos(sac), true);
            for (ItemEntity d : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(sac)).inflate(3))) {
                h.assertTrue(d.getItem().is(Items.STRING), "a sac dropped " + d.getItem());
                total += d.getItem().getCount();
                d.discard();
            }
        }
        int lo = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.crawlerSacStringMin(), hi = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.crawlerSacStringMax();
        h.assertTrue(total >= 6 * lo && total <= 6 * hi, "six sacs dropped " + total + " string");
        h.succeed();
    }

    /**
     * A seam mouth in a built island (high over the test, inside one chunk): the shaft runs from the chamber spot to the
     * open sky, nothing above the chamber floor in its columns, and the rest of the roof stays whole.
     */
    @GameTest(template = "empty5", batch = "seams", timeoutTicks = 40)
    public static void aSeamMouthReachesFromAChamberToTheSky(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(0, 40, 0));
        int x0 = o.getX() & ~15, z0 = o.getZ() & ~15, base = o.getY();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        try {
            for (int x = 3; x <= 12; x++)
                for (int z = 3; z <= 12; z++)
                    for (int y = 0; y <= 16; y++) {
                        boolean chamber = x >= 5 && x <= 10 && z >= 5 && z <= 10 && y >= 2 && y <= 4;
                        level.setBlock(m.set(x0 + x, base + y, z0 + z), chamber ? Blocks.AIR.defaultBlockState() : Blocks.END_STONE.defaultBlockState(), 2);
                    }
            BlockPos spot = new BlockPos(x0 + 7, base + 2, z0 + 7);
            h.assertTrue(CaveDecorFeature.mouth(level, spot, x0, z0, RandomSource.create(3), Heightmap.Types.WORLD_SURFACE), "no mouth was cut");
            int open = 0;
            for (int x = 3; x <= 12; x++)
                for (int z = 3; z <= 12; z++) {
                    boolean clear = true;
                    for (int y = base + 2; y <= base + 16; y++) clear &= level.getBlockState(m.set(x0 + x, y, z0 + z)).isAir();
                    if (clear) {
                        open++;
                        h.assertTrue(x >= 5 && x <= 10 && z >= 5 && z <= 10, "the mouth opened outside the chamber at " + x + "," + z);
                    }
                }
            h.assertTrue(open >= 4 && open <= 9, "the mouth is " + open + " columns wide (2x2 to 3x3)");
            // Open to the sky: nothing over the chamber spot up to the build limit. Read from the blocks (the heightmap moves
            // with every setBlock), not from canSeeSky, whose sky light the light engine catches up on a tick or more later.
            int sky = level.getChunkAt(spot).getHeight(Heightmap.Types.WORLD_SURFACE, spot.getX() & 15, spot.getZ() & 15);
            h.assertTrue(sky <= spot.getY(), "the chamber under the mouth can't see the sky: the column's first open block is y " + sky + ", the chamber's " + spot.getY());
            h.succeed();
        } finally {
            for (int x = 2; x <= 13; x++)
                for (int z = 2; z <= 13; z++)
                    for (int y = 0; y <= 17; y++) level.setBlock(m.set(x0 + x, base + y, z0 + z), Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
