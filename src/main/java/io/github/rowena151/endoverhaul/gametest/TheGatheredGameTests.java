package io.github.rowena151.endoverhaul.gametest;

import net.minecraft.world.level.Level;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boss.BossBlock;
import io.github.rowena151.endoverhaul.boss.BossCalls;
import io.github.rowena151.endoverhaul.boss.GatheredHand;
import io.github.rowena151.endoverhaul.boss.GatheredHeartBlock;
import io.github.rowena151.endoverhaul.boss.GatheredRules;
import io.github.rowena151.endoverhaul.boss.TheGathered;
import io.github.rowena151.endoverhaul.config.BossConfig;
import io.github.rowena151.endoverhaul.registry.ModBosses;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Gathered and its Gathered Heart (Rowen 2026-12-25): called at a ring filled again, led by noise, and what it leaves keeps what the dead drop. It hears 40 blocks far, so those that count on silence are batches of their own. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class TheGatheredGameTests {
    private static final BlockPos MID = new BlockPos(13, 1, 13);

    private static TheGathered gathered(GameTestHelper h) {
        floor(h);
        return h.spawn(ModBosses.THE_GATHERED.get(), MID);
    }

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
    }

    private static ServerPlayer tough(GameTestHelper h, Vec3 at) {
        ServerPlayer p = TestPlayers.survivor(h, at);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
        p.setHealth(1024);
        return p;
    }

    private static List<BlockPos> places(BlockPos heart) {
        List<BlockPos> all = new ArrayList<>();
        for (int k = 0; k < 7; k++) all.add(heart.offset((int) Math.round(4 * Math.cos(k * Math.PI * 2 / 7)), 3, (int) Math.round(4 * Math.sin(k * Math.PI * 2 / 7))));
        return all;
    }

    /** A sunk ring's catalyst blown up gives back the shards that stood there; a Wind Charge, which breaks nothing, does not. */
    @GameTest(template = "empty27", batch = "the_gathered")
    public static void aBlastGivesTheShardsBack(GameTestHelper h) {
        floor(h);
        BlockPos heart = h.absolutePos(MID.below());
        h.setBlock(MID.below(), Blocks.SCULK_CATALYST);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 25.5));
        ItemStack echo = new ItemStack(Items.ECHO_SHARD, 3);
        for (int i = 0; i < 3; i++) BossCalls.stand(h.getLevel(), heart, places(heart), p, echo);
        Vec3 at = Vec3.atCenterOf(heart).add(0, 1, 0);
        h.getLevel().explode(null, at.x, at.y, at.z, 1.2F, Level.ExplosionInteraction.TRIGGER);
        h.assertTrue(h.getLevel().getEntitiesOfClass(Display.ItemDisplay.class, h.getBounds()).size() == 3, "a Wind Charge brought the shards down");
        h.getLevel().explode(null, at.x, at.y, at.z, 3, Level.ExplosionInteraction.TNT);
        h.assertBlockNotPresent(Blocks.SCULK_CATALYST, MID.below());
        int fallen = h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds(), i -> i.getItem().is(Items.ECHO_SHARD)).stream().mapToInt(i -> i.getItem().getCount()).sum();
        h.assertTrue(fallen == 3 && h.getLevel().getEntitiesOfClass(Display.ItemDisplay.class, h.getBounds()).isEmpty(), "of three shards " + fallen + " came back");
        h.succeed();
    }

    @GameTest(template = "empty27", batch = "the_gathered", timeoutTicks = 300)
    public static void sevenShardsAndLiquidCallIt(GameTestHelper h) {
        floor(h);
        BlockPos heart = h.absolutePos(MID.below());
        List<BlockPos> places = places(heart);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 22.5));
        ItemStack echo = new ItemStack(Items.ECHO_SHARD, 9), liquid = new ItemStack(ModFirst.FIRST_LIQUID.get(), 2);
        for (int i = 0; i < 6; i++) h.assertTrue(BossCalls.stand(h.getLevel(), heart, places, p, echo), "no shard would stand");
        BossCalls.pour(h.getLevel(), heart, p, liquid);
        h.assertTrue(find(h).isEmpty() && liquid.getCount() == 2, "six were enough");
        for (int i = 0; i < 2; i++) BossCalls.stand(h.getLevel(), heart, places, p, echo);
        h.assertTrue(echo.getCount() == 2, "seven should have been used of nine, left: " + echo.getCount());
        h.assertTrue(BossCalls.take(h.getLevel(), heart, p) && p.getInventory().countItem(Items.ECHO_SHARD) == 1, "it can't be taken back");
        BossCalls.pour(h.getLevel(), heart, p, liquid);
        h.assertTrue(find(h).isEmpty(), "it came with one taken away");
        BossCalls.fall(h.getLevel(), heart);
        List<ItemEntity> fallen = h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds(), i -> i.getItem().is(Items.ECHO_SHARD));
        h.assertTrue(fallen.size() == 6, "of six shards " + fallen.size() + " fell with the catalyst gone");
        fallen.forEach(ItemEntity::discard);
        echo.setCount(8);
        for (int i = 0; i < 7; i++) BossCalls.stand(h.getLevel(), heart, places, p, echo);
        BossCalls.pour(h.getLevel(), heart, p, liquid);
        h.assertTrue(find(h).size() == 1, "nobody got up");
        h.assertTrue(liquid.getCount() == 1 && p.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "the bottle was not poured");
        h.assertTrue(h.getLevel().getEntitiesOfClass(Display.ItemDisplay.class, h.getBounds()).isEmpty(), "the shards still stand");
        TheGathered g = find(h).getFirst();
        h.assertTrue(!g.hurt(h.getLevel().damageSources().generic(), 10), "it can be hurt while it arrives");
        h.succeedWhen(() -> {
            h.assertTrue(g.act() != TheGathered.ARRIVE, "it never got done arriving");
            h.assertTrue(g.hurt(h.getLevel().damageSources().generic(), 10), "it can't be hurt after it came");
            g.discard();
        });
    }

    /** Getting up, it turns on the nearest it may fight: not on nobody because a friend in creative stands nearer. */
    @GameTest(template = "empty27", batch = "the_gathered_friend")
    public static void aCreativeFriendHidesNobodyFromIt(GameTestHelper h) {
        ServerPlayer friend = TestPlayers.survivor(h, new Vec3(13.5, 1, 16.5));
        friend.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        ServerPlayer p = tough(h, new Vec3(13.5, 1, 22.5));
        TheGathered g = gathered(h);
        g.arrive();
        h.assertTrue(g.getTarget() == p, "it turned on " + g.getTarget());
        g.discard();
        h.succeed();
    }

    private static List<TheGathered> find(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(TheGathered.class, h.getBounds().inflate(4));
    }

    /** Somebody who keeps quiet is left alone, even a few blocks off, while it strikes at a noise on its other side. */
    @GameTest(template = "empty27", batch = "the_gathered_noise", timeoutTicks = 500)
    public static void itGoesForTheNoise(GameTestHelper h) {
        TheGathered g = gathered(h);
        ServerPlayer p = tough(h, new Vec3(13.5, 1, 22.5));
        p.setShiftKeyDown(true);
        Vec3 noise = h.absoluteVec(new Vec3(13.5, 1, 5.5));
        boolean[] struck = {false};
        int[] t = {0};
        h.onEachTick(() -> {
            t[0]++;
            // what an arrow does where it lands: told through the game's own event
            if (t[0] % 20 == 0) h.getLevel().gameEvent(null, GameEvent.PROJECTILE_LAND, noise);
            struck[0] |= g.act() == TheGathered.GRASP || g.act() == TheGathered.GROPE;
            h.assertTrue(p.getHealth() == 1024, "it found somebody who made no noise");
        });
        h.succeedWhen(() -> {
            h.assertTrue(struck[0] && t[0] > 160, "it struck at nothing");
            h.assertTrue(g.position().distanceTo(noise) < 9.5, "it is not where the noise was");
            g.discard();
        });
    }

    /** It listens. Nobody moves: it hangs open, and a blow counts double. */
    @GameTest(template = "empty27", batch = "the_gathered_silence", timeoutTicks = 260)
    public static void silenceOpensIt(GameTestHelper h) {
        TheGathered g = gathered(h);
        g.getAttribute(Attributes.ARMOR).setBaseValue(0);
        ServerPlayer p = tough(h, new Vec3(13.5, 1, 20.5));
        g.setTarget(p);
        g.begin(TheGathered.HUSH, "hush");
        h.succeedWhen(() -> {
            h.assertTrue(g.act() != TheGathered.SCREAM, "it heard somebody who stood still");
            h.assertTrue(g.open(), "it does not hang open");
            float before = g.getHealth();
            g.invulnerableTime = 0;
            g.hurt(h.getLevel().damageSources().playerAttack(p), 20);
            float took = before - g.getHealth();
            h.assertTrue(Math.abs(took - 20 * BossConfig.bareDamage()) < 0.01, "open, a blow of 20 took " + took);
            g.discard();
        });
    }

    /** It listens, and somebody makes a noise: it screams, and hands come up under them that hurt whoever stays. */
    @GameTest(template = "empty27", batch = "the_gathered_hands", timeoutTicks = 260)
    public static void aNoiseInTheHushCallsHands(GameTestHelper h) {
        TheGathered g = gathered(h);
        ServerPlayer p = tough(h, new Vec3(13.5, 1, 23.5));
        g.setTarget(p);
        g.begin(TheGathered.HUSH, "hush");
        h.runAfterDelay(30, () -> h.getLevel().gameEvent(p, GameEvent.STEP, p.position()));
        boolean[] hands = {false};
        h.onEachTick(() -> hands[0] |= !h.getLevel().getEntitiesOfClass(GatheredHand.class, p.getBoundingBox().inflate(2)).isEmpty());
        h.succeedWhen(() -> {
            h.assertTrue(hands[0], "no hand came up");
            h.assertTrue(p.getHealth() < 1024, "the hand let them be");
            h.assertTrue(g.act() == TheGathered.NONE, "still at it");
            g.discard();
        });
    }

    /** A horn right beside it does what silence does, but not twice in a row. */
    @GameTest(template = "empty27", batch = "the_gathered_horn", timeoutTicks = 260)
    public static void aHornStunsIt(GameTestHelper h) {
        TheGathered g = gathered(h);
        ServerPlayer p = tough(h, new Vec3(13.5, 1, 20.5));
        h.runAfterDelay(5, () -> {
            h.getLevel().gameEvent(p, GameEvent.INSTRUMENT_PLAY, p.position());
            h.assertTrue(g.act() == TheGathered.SLUMP, "it heard no horn");
            g.begin(TheGathered.SEEK, null);
            h.getLevel().gameEvent(p, GameEvent.INSTRUMENT_PLAY, p.position());
            h.assertTrue(g.act() == TheGathered.SEEK, "a second horn did it again at once");
            g.discard();
            h.succeed();
        });
    }

    /** Left with somebody noisy it does all it knows, by itself, and none of it leaves it stuck in one act. */
    @GameTest(template = "empty27", batch = "the_gathered_fight", timeoutTicks = 4000)
    public static void itFightsAWholeFight(GameTestHelper h) {
        TheGathered g = gathered(h);
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) if (x == 0 || z == 0 || x == 26 || z == 26) for (int y = 1; y < 5; y++) h.setBlock(new BlockPos(x, y, z), Blocks.END_STONE);
        ServerPlayer p = tough(h, new Vec3(13.5, 1, 20.5));
        Set<Integer> seen = new HashSet<>();
        int[] ticks = {0};
        g.setTarget(p);
        h.onEachTick(() -> {
            if (!g.isAlive()) return;
            int t = ticks[0]++;
            p.setHealth(1024);
            p.setDeltaMovement(Vec3.ZERO);
            seen.add(g.act());
            if (t == 900) g.setHealth(g.getMaxHealth() * 0.5F);
            boolean quiet = t % 1000 > 520; // now noisy, now not a sound
            if (!quiet && t % 9 == 0) h.getLevel().gameEvent(p, GameEvent.STEP, p.position());
            if (t % 90 == 0) {
                Vec3 to = t % 270 == 180 ? g.position().add(1.8, 0, 0) : h.absoluteVec(new Vec3(5 + t / 90 * 5 % 17, 1, 5 + t / 90 * 7 % 17)); // at times right under it
                p.moveTo(to.x, to.y, to.z);
                p.connection.resetPosition();
            }
            h.assertTrue(g.actTicks() < 200 || g.act() == TheGathered.NONE, "stuck in act " + g.act());
        });
        h.succeedWhen(() -> {
            Set<Integer> left = new HashSet<>(Set.of(TheGathered.SNAP, TheGathered.GRASP, TheGathered.GROPE, TheGathered.HUSH, TheGathered.SCREAM, TheGathered.SLUMP, TheGathered.SINK, TheGathered.UNDER,
                    TheGathered.RISE, TheGathered.SEEK));
            left.removeAll(seen);
            h.assertTrue(left.isEmpty(), "in " + ticks[0] + " ticks it never did " + left);
            h.assertTrue(h.getBounds().inflate(3).contains(g.position()), "it left the place");
            g.discard();
        });
    }

    @GameTest(template = "empty27", batch = "the_gathered", timeoutTicks = 260)
    public static void itLeavesOneHeart(GameTestHelper h) {
        TheGathered g = gathered(h);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(13.5, 1, 20.5));
        g.hurt(h.getLevel().damageSources().playerAttack(p), 1);
        h.assertTrue(g.bar() != null, "no bar");
        g.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        h.assertTrue(g.isDeadOrDying(), "it lives");
        h.succeedWhen(() -> {
            h.assertTrue(g.isRemoved(), "it is still dying");
            int n = h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(3), e -> e.getItem().is(ModBosses.GATHERED_HEART_ITEM.get())).size();
            h.assertTrue(n == 1, n + " hearts");
        });
    }

    // ---------------------------------------------------------------- the Gathered Heart

    private static GatheredHeartBlock.Entity heart(GameTestHelper h, BlockPos at) {
        return (GatheredHeartBlock.Entity) h.getBlockEntity(at);
    }

    private static GatheredHeartBlock.Entity heartOf(GameTestHelper h, BlockPos at, ServerPlayer p) {
        h.setBlock(at, ModBosses.GATHERED_HEART.get());
        heart(h, at).bind(h.getLevel(), p);
        return heart(h, at);
    }

    private static void use(GameTestHelper h, BlockPos at, ServerPlayer p) {
        BlockPos abs = h.absolutePos(at);
        p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND, new BlockHitResult(abs.getCenter(), net.minecraft.core.Direction.UP, abs, false));
    }

    private static int lying(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds()).size();
    }

    @GameTest(template = "empty27", batch = "gathered_heart", timeoutTicks = 60)
    public static void theHeartKeepsWhatTheDeadDrop(GameTestHelper h) {
        floor(h);
        BlockPos at = new BlockPos(4, 1, 4);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(20.5, 1, 20.5));
        GatheredHeartBlock.Entity e = heartOf(h, at, p);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(7);
        p.getInventory().setItem(3, sword);
        p.getInventory().setItem(12, new ItemStack(Items.COBBLESTONE, 40));
        p.getInventory().setItem(5, new ItemStack(Items.ELYTRA)); // carried, not worn
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        p.setExperienceLevels(30);
        int points = GatheredRules.points(30, 0);
        p.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        h.assertTrue(p.isDeadOrDying(), "they live");
        h.assertTrue(e.kept().size() == 4 && lying(h) == 0, "it keeps " + e.kept() + ", and " + lying(h) + " lie about");
        h.assertBlockProperty(at, GatheredHeartBlock.FULL, true);
        h.runAfterDelay(25, () -> {
            h.assertTrue(e.xp() == GatheredRules.kept(points, 0.5), "of " + points + " points it keeps " + e.xp());
            ServerPlayer other = TestPlayers.survivor(h, new Vec3(5.5, 1, 6.5));
            use(h, at, other);
            h.assertTrue(e.kept().size() == 4, "it gave them to somebody else");
            p.setHealth(20); // the same one back, as a respawn makes them
            p.getInventory().clearContent();
            p.setExperienceLevels(0);
            p.setExperiencePoints(0);
            use(h, at, p);
            h.assertTrue(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "the armor is not on");
            h.assertTrue(p.getInventory().countItem(Items.COBBLESTONE) == 40 && p.getInventory().contains(s -> s.is(Items.DIAMOND_SWORD) && s.getDamageValue() == 7), "something is missing");
            h.assertTrue(GatheredRules.points(p.experienceLevel, p.experienceProgress) == GatheredRules.kept(points, 0.5), "the experience is not back: level " + p.experienceLevel);
            h.assertTrue(e.empty(), "it still holds something");
            h.assertBlockProperty(at, GatheredHeartBlock.FULL, false);
            h.succeed();
        });
    }

    /** A grave mod that listens last: it gets what they drop only if no heart of theirs stands (with -PwithQuark: a real one). */
    @GameTest(template = "empty27", batch = "gathered_heart")
    public static void theHeartComesBeforeAGrave(GameTestHelper h) {
        floor(h);
        BlockPos at = new BlockPos(4, 1, 4);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(20.5, 1, 20.5)), q = TestPlayers.survivor(h, new Vec3(18.5, 1, 20.5));
        GatheredHeartBlock.Entity e = heartOf(h, at, p);
        boolean quark = net.neoforged.fml.ModList.get().isLoaded("quark");
        int[] buried = {0};
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.living.LivingDropsEvent> grave = d -> {
            if (d.isCanceled() || d.getEntity() != p && d.getEntity() != q || d.getDrops().isEmpty()) return;
            buried[0] += d.getDrops().size();
            d.setCanceled(true);
        };
        if (!quark) net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.living.LivingDropsEvent.class, grave); // at NORMAL, as Quark's
        try {
            for (ServerPlayer one : new ServerPlayer[] {p, q}) {
                one.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
                one.getInventory().setItem(9, new ItemStack(Items.EMERALD, 2));
                one.die(h.getLevel().damageSources().generic());
                if (quark) buried[0] = h.getLevel().getEntities((net.minecraft.world.entity.Entity) null, h.getBounds(), t -> net.minecraft.world.entity.EntityType.getKey(t.getType()).getNamespace().equals("quark")).size() * 2;
                h.assertTrue(e.kept().size() == 2 && lying(h) == 0, "the heart has " + e.kept() + ", and " + lying(h) + " lie about");
                h.assertTrue(buried[0] == (one == p ? 0 : 2), buried[0] + " went to the grave of the one " + (one == p ? "with" : "without") + " a heart");
            }
        } finally {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(grave);
        }
        h.succeed();
    }

    /** What another mod adds to the drops after the heart has taken them comes along too. */
    @GameTest(template = "empty27", batch = "gathered_heart")
    public static void theHeartTakesWhatIsAddedLater(GameTestHelper h) {
        floor(h);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(20.5, 1, 20.5));
        GatheredHeartBlock.Entity e = heartOf(h, new BlockPos(4, 1, 4), p);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
        AnchorGameTests.withLateDrop(p, () -> p.die(h.getLevel().damageSources().generic()));
        h.assertTrue(e.kept().size() == 2 && lying(h) == 0, "the heart has " + e.kept() + ", and " + lying(h) + " lie about");
        h.succeed();
    }

    /** The last one set down counts; a broken one spills what it holds and keeps nothing after. */
    @GameTest(template = "empty27", batch = "gathered_heart")
    public static void oneHeartAtATime(GameTestHelper h) {
        floor(h);
        BlockPos a = new BlockPos(4, 1, 4), b = new BlockPos(9, 1, 4);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(20.5, 1, 20.5));
        GatheredHeartBlock.Entity first = heartOf(h, a, p), second = heartOf(h, b, p);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
        p.die(h.getLevel().damageSources().generic());
        h.assertTrue(first.empty() && second.kept().size() == 1, "not the last one");
        h.setBlock(b, Blocks.AIR);
        h.assertTrue(lying(h) == 1, "broken, it swallowed what it held");
        p.getInventory().setItem(0, new ItemStack(Items.EMERALD));
        p.die(h.getLevel().damageSources().generic());
        h.assertTrue(first.kept().size() == 1, "the one before it does not count again");
        for (ItemEntity i : h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds())) i.discard();
        ServerPlayer q = TestPlayers.survivor(h, new Vec3(18.5, 1, 20.5));
        heartOf(h, b, q);
        h.setBlock(b, Blocks.AIR);
        q.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
        q.die(h.getLevel().damageSources().generic());
        boolean grave = net.neoforged.fml.ModList.get().isLoaded("quark"); // then it lies in a totem
        h.assertTrue(first.kept().size() == 1 && lying(h) == (grave ? 0 : 1), "a heart that is gone still took something");
        h.succeed();
    }

    /** A beacon that was loaded a moment ago, as when somebody dies far away, has not counted its layers yet. */
    @GameTest(template = "empty27", batch = "gathered_heart")
    public static void aBeaconJustLoadedCounts(GameTestHelper h) {
        BlockPos at = new BlockPos(13, 6, 13);
        for (int layer = 1; layer <= 4; layer++) for (int x = -layer; x <= layer; x++) for (int z = -layer; z <= layer; z++) h.setBlock(at.offset(x, -1 - layer, z), Blocks.IRON_BLOCK);
        h.setBlock(at.below(), Blocks.BEACON);
        h.setBlock(at, ModBosses.GATHERED_HEART.get());
        h.assertTrue(BossBlock.crowned(h.getLevel(), h.absolutePos(at)), "the beacon under it does not count yet");
        h.setBlock(at.offset(4, -5, 4), Blocks.STONE);
        h.assertFalse(BossBlock.crowned(h.getLevel(), h.absolutePos(at)), "a layer with a hole counts");
        h.succeed();
    }

    /** Only its owner can hand it on. */
    @GameTest(template = "empty27", batch = "gathered_heart")
    public static void onlyItsOwnerHandsItOn(GameTestHelper h) {
        floor(h);
        BlockPos at = new BlockPos(4, 1, 4);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(5.5, 1, 6.5)), q = TestPlayers.survivor(h, new Vec3(3.5, 1, 6.5));
        GatheredHeartBlock.Entity e = heartOf(h, at, p);
        q.setShiftKeyDown(true);
        use(h, at, q);
        h.assertTrue(p.getUUID().equals(e.owner()), "somebody else took it");
        p.setShiftKeyDown(true);
        use(h, at, p);
        h.assertTrue(e.owner() == null, "its owner can't let go of it");
        use(h, at, q);
        h.assertTrue(q.getUUID().equals(e.owner()), "nobody can take it up");
        h.succeed();
    }

    /** A catalyst right by does not eat the experience first. */
    @GameTest(template = "empty27", batch = "gathered_heart")
    public static void aCatalystDoesNotTakeIt(GameTestHelper h) {
        floor(h);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(20.5, 1, 20.5));
        GatheredHeartBlock.Entity e = heartOf(h, new BlockPos(4, 1, 4), p);
        h.setBlock(new BlockPos(21, 0, 21), Blocks.SCULK_CATALYST);
        p.setExperienceLevels(3); // so little that half of it is less than would lie there
        p.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        h.assertTrue(e.xp() == 21, "of three levels it keeps " + e.xp());
        h.succeed();
    }

    /** On a full beacon it keeps every point. */
    @GameTest(template = "empty27", batch = "gathered_heart", timeoutTicks = 300)
    public static void onABeaconItKeepsEveryPoint(GameTestHelper h) {
        BlockPos at = new BlockPos(13, 6, 13);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(24.5, 1, 24.5));
        floor(h);
        GatheredHeartBlock.Entity e = heartOf(h, at, p);
        for (int layer = 1; layer <= 4; layer++) for (int x = -layer; x <= layer; x++) for (int z = -layer; z <= layer; z++) h.setBlock(at.offset(x, -1 - layer, z), Blocks.IRON_BLOCK);
        h.setBlock(at.below(), Blocks.BEACON);
        p.setExperienceLevels(20);
        boolean[] dead = {false};
        h.succeedWhen(() -> {
            h.assertTrue(BossBlock.crowned(h.getLevel(), h.absolutePos(at)), "the beacon under it does not count");
            if (!dead[0]) p.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
            dead[0] = true;
            h.assertTrue(e.xp() == GatheredRules.points(20, 0), "it keeps " + e.xp());
        });
    }

    /** The world saved and loaded: what it holds, and whose it is. */
    @GameTest(template = "empty27", batch = "gathered_heart")
    public static void itIsStillThereAfterASave(GameTestHelper h) {
        floor(h);
        BlockPos at = new BlockPos(4, 1, 4);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(20.5, 1, 20.5));
        GatheredHeartBlock.Entity e = heartOf(h, at, p);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
        p.die(h.getLevel().damageSources().generic());
        var r = h.getLevel().registryAccess();
        var again = new GatheredHeartBlock.Entity(e.getBlockPos(), e.getBlockState());
        again.loadWithComponents(e.saveWithFullMetadata(r), r);
        h.assertTrue(again.kept().size() == 1 && again.kept().getFirst().getCount() == 5 && p.getUUID().equals(again.owner()), "lost in the saving");
        h.succeed();
    }
}
