package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.BonePlumeBlock;
import io.github.rowena151.endoverhaul.boneshoals.DragonMarrow;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.boneshoals.BreathBoneBlock;
import io.github.rowena151.endoverhaul.boneshoals.MarrowBoneBlock;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModBoneShoals;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Bone Shoals' blocks and Dragon Marrow (docs/21). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class BoneShoalsGameTests {
    private static final BlockPos AT = new BlockPos(2, 1, 2);

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 to = h.absoluteVec(at);
        p.moveTo(to.x, to.y, to.z, 0, 0);
        return p;
    }

    private static void use(GameTestHelper h, ServerPlayer p) {
        BlockPos abs = h.absolutePos(AT);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(abs.getCenter().add(0, 0.5, 0), Direction.UP, abs, false));
    }

    /** Dragon's Breath fills a dim one and gives the bottle back; a bare hand scoops one marrow out; a dim one gives nothing. */
    @GameTest(template = "empty5")
    public static void breathFillsAMarrowBoneAndAHandEmptiesIt(GameTestHelper h) {
        h.setBlock(AT, ModBoneShoals.MARROW_BONE.get());
        ServerPlayer p = player(h, new Vec3(2.5, 2, 1.5));
        use(h, p);
        h.assertItemEntityNotPresent(ModBoneShoals.DRAGON_MARROW.get(), AT, 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DRAGON_BREATH));
        use(h, p);
        h.assertBlockProperty(AT, MarrowBoneBlock.MARROW, MarrowBoneBlock.FULL);
        h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle was not given back");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(h, p);
        h.assertBlockProperty(AT, MarrowBoneBlock.MARROW, MarrowBoneBlock.DIM);
        h.assertItemEntityCountIs(ModBoneShoals.DRAGON_MARROW.get(), AT, 3, 1);
        p.discard();
        h.succeed();
    }

    /** On a signal a Breath Bone blows what stands before it away, lights the marrow that touches it, and both go out again; held by the signal it is still. */
    @GameTest(template = "empty5", timeoutTicks = 400, batch = "breath_bone")
    public static void aBreathBoneBlowsAndLightsItsMarrow(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        BlockPos bone = new BlockPos(1, 1, 2), marrow = new BlockPos(1, 2, 2), lever = new BlockPos(1, 1, 3);
        h.setBlock(bone, ModBoneShoals.BREATH_BONE.get().defaultBlockState().setValue(BreathBoneBlock.FACING, Direction.EAST));
        h.setBlock(marrow, ModBoneShoals.MARROW_BONE.get());
        ItemEntity thing = h.spawnItem(Items.STICK, new Vec3(2.4, 1.1, 2.5));
        thing.setDeltaMovement(Vec3.ZERO);
        double[] from = new double[1];
        h.startSequence()
                .thenExecuteAfter(5, () -> {
                    from[0] = thing.getX();
                    h.setBlock(lever, Blocks.REDSTONE_BLOCK);
                    h.assertBlockProperty(bone, BreathBoneBlock.BREATHING, true);
                    h.assertBlockProperty(marrow, MarrowBoneBlock.MARROW, MarrowBoneBlock.LIT);
                })
                .thenExecuteAfter(BoneShoalsConfig.boneInhale() + BoneShoalsConfig.boneBlow() + 4, () -> {
                    h.assertTrue(thing.getX() > from[0] + 1, "it blew the stick only " + (thing.getX() - from[0]));
                    h.assertBlockProperty(bone, BreathBoneBlock.BREATHING, false);
                    h.assertBlockProperty(bone, BreathBoneBlock.POWERED, true);
                })
                .thenWaitUntil(() -> h.assertBlockProperty(marrow, MarrowBoneBlock.MARROW, MarrowBoneBlock.DIM))
                .thenExecute(() -> thing.discard())
                .thenSucceed();
    }

    /** A Breath Bone set down breathes by itself, again and again, with no signal. */
    @GameTest(template = "empty5", batch = "breath_bone")
    public static void aBreathBoneBreathesByItself(GameTestHelper h) {
        BlockPos at = h.absolutePos(AT);
        h.setBlock(AT, ModBoneShoals.BREATH_BONE.get().defaultBlockState().setValue(BreathBoneBlock.FACING, Direction.UP));
        h.assertTrue(h.getLevel().getBlockTicks().hasScheduledTick(at, ModBoneShoals.BREATH_BONE.get()), "no first breath is due");
        h.getLevel().getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(at));
        h.getBlockState(AT).tick(h.getLevel(), at, h.getLevel().random);
        h.assertBlockProperty(AT, BreathBoneBlock.BREATHING, true);
        h.assertTrue(h.getLevel().getBlockTicks().hasScheduledTick(at, ModBoneShoals.BREATH_BONE.get()), "no next breath is due");
        h.runAfterDelay(BoneShoalsConfig.boneInhale() + BoneShoalsConfig.boneBlow() + 4, () -> {
            h.assertBlockProperty(AT, BreathBoneBlock.BREATHING, false);
            h.succeed();
        });
    }

    /** A plume is out by itself, draws in when a player comes near, and looks out again once they have gone. */
    @GameTest(template = "empty5", timeoutTicks = 300, batch = "bone_plumes")
    public static void aBonePlumeDrawsInWhenAPlayerComesNear(GameTestHelper h) {
        BlockPos up = AT.above();
        h.setBlock(AT, Blocks.BONE_BLOCK);
        h.setBlock(up, ModBoneShoals.BONE_PLUME.get());
        ServerPlayer p = player(h, new Vec3(2.5, 2, 20));
        h.startSequence()
                .thenExecuteAfter(12, () -> h.assertBlockProperty(up, BonePlumeBlock.OPEN, true))
                .thenExecute(() -> {
                    Vec3 near = h.absoluteVec(new Vec3(2.5, 2, 4.5));
                    p.moveTo(near.x, near.y, near.z, 0, 0);
                })
                .thenExecuteAfter(12, () -> {
                    h.assertBlockProperty(up, BonePlumeBlock.OPEN, false);
                    BlockState s = h.getBlockState(up);
                    h.assertTrue(s.getAnalogOutputSignal(h.getLevel(), h.absolutePos(up)) == 0, "a comparator still reads it");
                    Vec3 far = h.absoluteVec(new Vec3(2.5, 2, 24));
                    p.moveTo(far.x, far.y, far.z, 0, 0);
                })
                .thenWaitUntil(() -> h.assertBlockProperty(up, BonePlumeBlock.OPEN, true))
                .thenExecute(() -> {
                    // no bone, no plume
                    h.setBlock(AT, Blocks.AIR);
                    h.assertBlockNotPresent(ModBoneShoals.BONE_PLUME.get(), up);
                    p.discard();
                })
                .thenSucceed();
    }

    /** Marrow makes a tame wolf hardier, five times and no more, and a wild one won't have it. */
    @GameTest(template = "empty5")
    public static void dragonMarrowMakesABeastHardier(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = player(h, new Vec3(2.5, 1, 1.5));
        Wolf wolf = h.spawnWithNoFreeWill(EntityType.WOLF, AT);
        ItemStack marrow = new ItemStack(ModBoneShoals.DRAGON_MARROW.get(), 16);
        p.setItemInHand(InteractionHand.MAIN_HAND, marrow);
        h.assertFalse(DragonMarrow.takes(wolf), "a wild wolf takes marrow");
        p.interactOn(wolf, InteractionHand.MAIN_HAND);
        h.assertTrue(marrow.getCount() == 16, "a wild wolf ate it");
        wolf.tame(p);
        float before = wolf.getMaxHealth();
        int most = BoneShoalsConfig.marrowMost();
        for (int i = 0; i < most + 3; i++) p.interactOn(wolf, InteractionHand.MAIN_HAND);
        double grown = wolf.getMaxHealth() - before;
        h.assertTrue(Math.abs(grown - most * BoneShoalsConfig.marrowHealth()) < 1e-3, "it grew by " + grown);
        h.assertTrue(marrow.getCount() == 16 - most, "it took " + (16 - marrow.getCount()) + " marrow");
        h.assertTrue(wolf.getHealth() == wolf.getMaxHealth(), "it is not healed");
        p.discard();
        h.succeed();
    }

    /** A wild Void Drifter that ate marrow stays, and a bucket keeps what the marrow gave it. */
    @GameTest(template = "empty5")
    public static void aDrifterKeepsItsMarrow(GameTestHelper h) {
        VoidDrifter fed = h.spawnWithNoFreeWill(ModDrifters.VOID_DRIFTER.get(), AT);
        h.assertTrue(DragonMarrow.takes(fed), "a Drifter won't take marrow");
        DragonMarrow.feed(h.getLevel(), fed);
        h.assertTrue(fed.isPersistenceRequired(), "it would still vanish");
        ItemStack bucket = fed.getBucketItemStack();
        fed.saveToBucketTag(bucket);
        VoidDrifter out = h.spawnWithNoFreeWill(ModDrifters.VOID_DRIFTER.get(), AT);
        out.loadFromBucketTag(bucket.get(DataComponents.BUCKET_ENTITY_DATA).copyTag());
        h.assertTrue(Math.abs(DragonMarrow.added(out) - BoneShoalsConfig.marrowHealth()) < 1e-6, "the bucket kept " + DragonMarrow.added(out));
        h.assertTrue(out.getHealth() == fed.getHealth(), "it came out with " + out.getHealth() + " health");
        fed.discard();
        out.discard();
        h.succeed();
    }

    // ---------------------------------------------------------------- the Knucklebone
    /** One on a floor of stone, in a knuckle, that never wanders off. */
    private static Knucklebone knucklebone(GameTestHelper h, BlockPos at) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        Knucklebone k = h.spawn(ModBoneShoals.KNUCKLEBONE.get(), at);
        k.setHouse(Knucklebone.House.KNUCKLE);
        k.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        k.setPersistenceRequired();
        return k;
    }

    private static int lying(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds().inflate(1)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    /** It shuts itself in when a player walks up, looks out once they sneak, and shut in it takes little hurt and stands like a block. */
    @GameTest(template = "empty5", timeoutTicks = 300, batch = "knucklebone_hides")
    public static void aKnuckleboneHidesFromWhoeverDoesNotSneak(GameTestHelper h) {
        Knucklebone k = knucklebone(h, AT);
        ServerPlayer p = player(h, new Vec3(2.5, 1, 4.5));
        h.startSequence()
                .thenExecuteAfter(12, () -> {
                    h.assertTrue(k.shut(), "it is still out");
                    h.assertTrue(k.canBeCollidedWith(), "one could walk through it");
                    float before = k.getHealth();
                    k.hurt(h.getLevel().damageSources().generic(), 4);
                    h.assertTrue(before - k.getHealth() > 0 && before - k.getHealth() < 1, "shut in, it took " + (before - k.getHealth()));
                    p.setShiftKeyDown(true);
                })
                .thenWaitUntil(() -> h.assertFalse(k.shut(), "it never looks out"))
                .thenExecuteAfter(15, () -> {
                    h.assertFalse(k.shut(), "it hides from someone who sneaks");
                    p.setShiftKeyDown(false);
                    p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_BLOCK));
                })
                .thenExecuteAfter(15, () -> {
                    h.assertFalse(k.shut(), "it hides from someone who holds out a house");
                    p.discard();
                    k.discard();
                })
                .thenSucceed();
    }

    /** Shut in, it still looks out at somebody who stands by it for long, without being asked to; and it knows its other two. */
    @GameTest(template = "empty5", timeoutTicks = 700, batch = "knucklebone_tricks")
    public static void aBoneHasTricksOfItsOwn(GameTestHelper h) {
        Knucklebone k = knucklebone(h, AT);
        player(h, new Vec3(2.5, 1, 4.5));
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue("shut_peek".equals(k.tricks().at()), "nobody looks out of the bone; it is at " + k.tricks().at() + ", shut " + k.shut()))
                .thenExecuteAfter(75, () -> {
                    h.assertTrue(k.shut() && k.tricks().at() == null, "it never gets done with looking out");
                    k.tricks().ask("shut_knock");
                })
                .thenWaitUntil(() -> h.assertTrue("shut_knock".equals(k.tricks().at()), "it does not knock"))
                .thenExecuteAfter(55, () -> k.tricks().ask("shut_sidle"))
                .thenWaitUntil(() -> h.assertTrue("shut_sidle".equals(k.tricks().at()), "it does not walk off"))
                .thenExecuteAfter(50, k::discard)
                .thenSucceed();
    }

    /** Given a Bone Block it moves in, leaves its hoard once, and takes no other house until it has hoarded again; a saved one remembers. */
    @GameTest(template = "empty5", timeoutTicks = 300, batch = "knucklebone_moves")
    public static void aKnuckleboneMovesHouseAndLeavesItsHoard(GameTestHelper h) {
        Knucklebone k = knucklebone(h, AT);
        ServerPlayer p = player(h, new Vec3(2.5, 1, 4.5));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_BLOCK, 3));
        p.interactOn(k, InteractionHand.MAIN_HAND);
        h.assertTrue(k.moving() && p.getMainHandItem().getCount() == 2, "it did not take the house");
        p.interactOn(k, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().getCount() == 2, "it took a second house while it moved");
        int[] hoard = new int[1];
        h.startSequence()
                .thenExecuteAfter(Knucklebone.SWAP_AT - 6, () -> h.assertTrue(k.house() == Knucklebone.House.KNUCKLE && lying(h) == 0, "it moved too soon"))
                .thenExecuteAfter(12, () -> {
                    hoard[0] = lying(h) + p.getInventory().items.stream().mapToInt(ItemStack::getCount).sum() - 2;
                    h.assertTrue(k.house() == Knucklebone.House.BLOCK, "it is still in its knuckle");
                    h.assertTrue(hoard[0] >= 2, "its hoard held " + hoard[0]);
                })
                .thenExecuteAfter(Knucklebone.MOVE_TICKS, () -> {
                    h.assertFalse(k.moving() || k.ready(), "it wants to move again at once");
                    p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SKELETON_SKULL));
                    p.interactOn(k, InteractionHand.MAIN_HAND);
                    h.assertTrue(!k.moving() && p.getMainHandItem().is(Items.SKELETON_SKULL), "it took a house it had no hoard for");
                    CompoundTag tag = new CompoundTag();
                    k.addAdditionalSaveData(tag);
                    Knucklebone again = ModBoneShoals.KNUCKLEBONE.get().create(h.getLevel());
                    again.readAdditionalSaveData(tag);
                    h.assertTrue(again.house() == Knucklebone.House.BLOCK && !again.ready() && !again.moving(), "a saved one forgets its house or its hoard");
                    tag.putInt("HoardWait", 0);
                    again.readAdditionalSaveData(tag);
                    h.assertTrue(again.ready(), "it never hoards again");
                    p.discard();
                    k.discard();
                })
                .thenSucceed();
    }

    /** Hurt one among others: it shuts itself in and they come for whoever did it. Hurt one alone and it comes itself. */
    @GameTest(template = "empty5", timeoutTicks = 200, batch = "knucklebone_rouses")
    public static void hurtOneKnuckleboneAndTheOthersGetUp(GameTestHelper h) {
        Knucklebone hit = knucklebone(h, AT), other = knucklebone(h, new BlockPos(0, 1, 0));
        ServerPlayer p = player(h, new Vec3(2.5, 1, 4.5));
        h.startSequence()
                .thenExecuteAfter(12, () -> {
                    h.assertTrue(hit.shut() && other.shut(), "they are out");
                    hit.hurt(h.getLevel().damageSources().playerAttack(p), 2);
                    h.assertTrue(other.getTarget() == p && !other.shut(), "the other one lies there");
                    h.assertTrue(hit.getTarget() == null && hit.shut(), "the one that was hit did not shut itself in");
                    other.discard();
                })
                .thenExecuteAfter(25, () -> {
                    hit.hurt(h.getLevel().damageSources().playerAttack(p), 2);
                    h.assertTrue(hit.getTarget() == p && !hit.shut(), "alone, it does not fight");
                    p.discard();
                })
                .thenExecuteAfter(5, () -> {
                    h.assertTrue(hit.getTarget() == null, "it is still angry at someone who has gone");
                    hit.discard();
                })
                .thenSucceed();
    }

    /** In a fight already, one that somebody else hits turns on them: it does not shut itself in, though others stand by. */
    @GameTest(template = "empty5", batch = "knucklebone_two")
    public static void anAngryKnuckleboneTurnsOnWhoeverHitsIt(GameTestHelper h) {
        Knucklebone k = knucklebone(h, AT), other = knucklebone(h, new BlockPos(0, 1, 0));
        ServerPlayer a = player(h, new Vec3(2.5, 1, 4.5)), b = player(h, new Vec3(4.5, 1, 2.5));
        other.hurt(h.getLevel().damageSources().playerAttack(a), 1);
        h.assertTrue(k.getTarget() == a, "it did not get up");
        k.hurt(h.getLevel().damageSources().playerAttack(b), 1);
        h.assertTrue(k.getTarget() == b && !k.shut(), "it shut itself in mid-fight");
        a.discard();
        b.discard();
        k.discard();
        other.discard();
        h.succeed();
    }

    /** Killed while it moves house, it drops every house it was given, also when it was saved and loaded in between. */
    @GameTest(template = "empty5", timeoutTicks = 200, batch = "knucklebone_dies")
    public static void aKnuckleboneKilledMovingHouseLosesNoHouse(GameTestHelper h) {
        Knucklebone before = knucklebone(h, AT);
        before.setHouse(Knucklebone.House.BLOCK);
        before.startMoving(Knucklebone.House.SKULL, null);
        CompoundTag tag = new CompoundTag();
        before.addAdditionalSaveData(tag);
        before.discard();
        Knucklebone k = knucklebone(h, AT);
        k.readAdditionalSaveData(tag);
        h.assertTrue(k.moving() && k.house() == Knucklebone.House.BLOCK, "a saved one stops moving house");
        k.kill();
        h.assertItemEntityCountIs(Items.BONE_BLOCK, AT, 4, 1);
        h.assertItemEntityCountIs(Items.SKELETON_SKULL, AT, 4, 1);
        h.killAllEntitiesOfClass(ItemEntity.class);
        Knucklebone after = knucklebone(h, AT);
        after.readAdditionalSaveData(tag);
        h.startSequence()
                .thenExecuteAfter(Knucklebone.SWAP_AT + 6, () -> {
                    h.assertTrue(after.house() == Knucklebone.House.SKULL, "loaded, it never gets into its new house");
                    h.assertItemEntityCountIs(Items.BONE_BLOCK, AT, 4, 1);
                    after.kill();
                    h.assertItemEntityCountIs(Items.BONE_BLOCK, AT, 4, 1);
                    h.assertItemEntityCountIs(Items.SKELETON_SKULL, AT, 4, 1);
                })
                .thenSucceed();
    }

    // ---------------------------------------------------------------- Knucklebones among themselves
    /** What earlier tests left standing about would draw them away: a player who sneaks, another of their kind. Their batches are their own. */
    private static void alone(GameTestHelper h) {
        TestChunks.force(h, 8);
        for (Entity e : h.getLevel().getEntities((Entity) null, new net.minecraft.world.phys.AABB(h.absolutePos(AT)).inflate(40), e -> e instanceof net.minecraft.world.entity.LivingEntity)) e.discard();
    }

    /** One on a wide floor, that goes nowhere unasked. */
    private static Knucklebone out(GameTestHelper h, double x, double z, Knucklebone.House house) {
        for (int i = -3; i < 8; i++) for (int j = -3; j < 8; j++) {
            h.setBlock(new BlockPos(i, 0, j), Blocks.STONE);
            for (int y = 1; y < 4; y++) h.setBlock(new BlockPos(i, y, j), Blocks.AIR);
        }
        Knucklebone k = h.spawn(ModBoneShoals.KNUCKLEBONE.get(), new Vec3(x, 1, z));
        k.setHouse(house);
        k.setPersistenceRequired();
        k.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal);
        return k;
    }

    /** Two in houses of different kinds come together, greet and trade: both draw in, both look out again, and each has kept house and hoard. */
    @GameTest(template = "empty5", timeoutTicks = 700, batch = "knucklebone_trades")
    public static void twoKnucklebonesTradeHouses(GameTestHelper h) {
        alone(h);
        Knucklebone a = out(h, 0.5, 2.5, Knucklebone.House.KNUCKLE), b = out(h, 5.5, 2.5, Knucklebone.House.SKULL);
        boolean[] traded = {false};
        double[] gap = {0};
        h.onEachTick(() -> {
            if (!a.company().busy() && !traded[0] && h.getTick() > 5 && a.free() && b.free()) a.company().meetToTrade(b);
            if (!a.company().trading()) return;
            traded[0] = true;
            gap[0] = Math.max(gap[0], Math.abs(a.distanceTo(b) - io.github.rowena151.endoverhaul.boneshoals.CrabCompany.GAP));
        });
        h.succeedWhen(() -> {
            h.assertTrue(traded[0], "they never traded: " + h.relativeVec(a.position()) + a.company().about() + "; " + h.relativeVec(b.position()) + b.company().about());
            h.assertTrue(!a.company().busy() && !b.company().busy() && a.free() && b.free(), "they are still at it");
            h.assertTrue(gap[0] < 0.06, "they stood " + gap[0] + " off the distance the clip is drawn for");
            h.assertTrue(a.house() == Knucklebone.House.KNUCKLE && b.house() == Knucklebone.House.SKULL && a.ready() && b.ready(), "a house or a hoard is gone");
            a.discard();
            b.discard();
        });
    }

    /** One of two is lost in the middle of a trade: the other shuts itself in, and looks out as ever. */
    @GameTest(template = "empty5", timeoutTicks = 700, batch = "knucklebone_trade_cut")
    public static void aTradeCutShortLeavesAWholeCrab(GameTestHelper h) {
        alone(h);
        Knucklebone a = out(h, 1.5, 2.5, Knucklebone.House.KNUCKLE), b = out(h, 3.8, 2.5, Knucklebone.House.SKULL);
        boolean[] gone = {false};
        h.onEachTick(() -> {
            if (gone[0]) return;
            if (!a.company().busy() && h.getTick() > 5 && a.free() && b.free()) a.company().meetToTrade(b);
            if (a.company().trading() && (gone[0] = true)) h.runAfterDelay(30, () -> {
                b.discard();
                h.runAfterDelay(3, () -> h.assertTrue(a.shut() && !a.moving() && !a.company().busy(), "it is still out for a house that is gone"));
            });
        });
        h.succeedWhen(() -> {
            h.assertTrue(gone[0] && b.isRemoved() && a.free(), "it never looks out again: traded " + gone[0] + ", shut " + a.shut() + ", moving " + a.moving() + ", busy " + a.company().busy() + ", by it " + h.getLevel().getEntities(a, a.getBoundingBox().inflate(16)));
            a.discard();
        });
    }

    /** Somebody who sneaks and keeps still is looked at from close by. */
    @GameTest(template = "empty5", timeoutTicks = 500, batch = "knucklebone_visits")
    public static void aKnuckleboneComesToLookAtSomebodyStill(GameTestHelper h) {
        alone(h);
        ServerPlayer p = player(h, new Vec3(6.5, 1, 2.5));
        p.setShiftKeyDown(true);
        Knucklebone k = out(h, -0.5, 2.5, Knucklebone.House.KNUCKLE);
        // a fence: off after a pastime it could drop over the floor's edge, out of sight of them
        for (int i = -3; i < 8; i++) for (int y = 1; y < 4; y++) for (BlockPos q : java.util.List.of(new BlockPos(i, y, -3), new BlockPos(i, y, 7), new BlockPos(-3, y, i), new BlockPos(7, y, i))) h.setBlock(q, Blocks.STONE);
        h.succeedWhen(() -> {
            h.assertTrue(k.company().visiting() && Math.hypot(k.getX() - p.getX(), k.getZ() - p.getZ()) < 2.2, "it keeps away: " + k.distanceTo(p) + ", shut " + k.shut() + ", " + k.company().about() + ", from " + h.relativeVec(k.position()) + ", doing "
                    + k.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList() + ", pastime " + io.github.rowena151.endoverhaul.alive.antic.Pastimes.at(k));
            p.discard();
            k.discard();
        });
    }

    /** It comes in short scuttles, ducks when they stir, comes on to their feet; they stand up, and it leaps and is a bone again. */
    @GameTest(template = "empty5", timeoutTicks = 700, batch = "knucklebone_visit_startled")
    public static void aVisitingKnuckleboneDucksAndIsStartled(GameTestHelper h) {
        alone(h);
        ServerPlayer p = player(h, new Vec3(5.5, 1, 2.5));
        p.setShiftKeyDown(true);
        Knucklebone k = out(h, 1, 2.5, Knucklebone.House.KNUCKLE);
        int[] stops = {0}, ducked = {0};
        boolean[] ran = {false}, stood = {false}, leapt = {false};
        double[] nearest = {9};
        float health = p.getHealth();
        h.onEachTick(() -> {
            var c = k.company();
            if (!c.visiting() && !stood[0] && h.getTick() > 5) c.visit(p);
            boolean runs = c.visiting() && k.getNavigation().isInProgress();
            if (ran[0] && !runs) stops[0]++;
            ran[0] = runs;
            if (stops[0] > 0 && ducked[0] == 0 && c.visiting() && !runs) {
                p.moveTo(p.getX() + 0.1, p.getY(), p.getZ(), 0, 0);
            }
            if (c.ducking()) ducked[0]++;
            if (c.beside() && !stood[0]) {
                stood[0] = true;
                nearest[0] = Math.hypot(k.getX() - p.getX(), k.getZ() - p.getZ());
                p.setShiftKeyDown(false);
            }
            leapt[0] |= c.startled() && !k.onGround();
        });
        h.succeedWhen(() -> {
            h.assertTrue(stops[0] >= 2 && ducked[0] > 10, "it stopped " + stops[0] + " times and ducked for " + ducked[0] + " ticks; by it " + h.getLevel().getEntities(k, k.getBoundingBox().inflate(16)));
            h.assertTrue(stood[0] && nearest[0] < 2, "it never came to their feet: " + k.distanceTo(p));
            h.assertTrue(leapt[0] && k.shut() && !k.company().busy() && k.distanceTo(p) > nearest[0], "startled it leapt " + leapt[0] + ", shut " + k.shut() + ", " + k.distanceTo(p) + " off");
            h.assertTrue(p.getHealth() == health && k.house() == Knucklebone.House.KNUCKLE && k.ready(), "it cost somebody something");
            p.discard();
            k.discard();
        });
    }

    /** Two that a dragon goes over look up and shut themselves in one after the other; one eye comes out, and when it is gone so do they. */
    @GameTest(template = "empty5", timeoutTicks = 900, batch = "knucklebone_dread")
    public static void knucklebonesHideFromADragonAndLookWhetherItIsGone(GameTestHelper h) {
        alone(h);
        Knucklebone a = out(h, 1, 2.5, Knucklebone.House.KNUCKLE), b = out(h, 4, 2.5, Knucklebone.House.SKULL);
        for (BlockPos p : BlockPos.betweenClosed(-3, 4, -3, 7, 26, 7)) h.setBlock(p.immutable(), Blocks.AIR);
        Entity d = EntityType.ENDER_DRAGON.create(h.getLevel());
        d.setPos(h.absoluteVec(new Vec3(2.5, 14, 2.5)));
        ((net.minecraft.world.entity.Mob) d).setNoAi(true);
        h.getLevel().addFreshEntity(d);
        long[] shut = new long[2];
        boolean[] up = new boolean[2], spied = {false};
        h.onEachTick(() -> {
            Knucklebone[] k = {a, b};
            for (int i = 0; i < 2; i++) {
                up[i] |= k[i].company().dreading();
                if (shut[i] == 0 && k[i].shut()) shut[i] = h.getTick();
                spied[0] |= k[i].company().spying();
            }
            if (spied[0] && !d.isRemoved()) d.discard();
        });
        h.succeedWhen(() -> {
            h.assertTrue(up[0] && up[1] && shut[0] > 0 && shut[1] > 0, "they take no notice: looked up " + up[0] + " " + up[1] + ", shut at " + shut[0] + " " + shut[1]);
            h.assertTrue(Math.abs(shut[0] - shut[1]) >= 5, "they shut in the same moment, at " + shut[0] + " and " + shut[1] + "; players " + h.getLevel().players().stream().map(p -> p.position().subtract(a.position())).toList());
            h.assertTrue(spied[0] && a.free() && b.free(), "they stay in, looked " + spied[0]);
            a.discard();
            b.discard();
        });
    }

    /** A Seam Crawler makes it hide, knocks, gives up and goes; then it looks out. */
    @GameTest(template = "empty5", timeoutTicks = 700, batch = "knucklebone_prodded")
    public static void aSeamCrawlerKnocksAndGivesUp(GameTestHelper h) {
        TestChunks.force(h, 16);
        Knucklebone k = out(h, 2.5, 2.5, Knucklebone.House.KNUCKLE);
        var c = h.spawn(io.github.rowena151.endoverhaul.registry.ModCaves.SEAM_CRAWLER.get(), new Vec3(-1.5, 1, 2.5));
        c.setPersistenceRequired();
        c.goalSelector.removeAllGoals(g -> g.getClass().getSimpleName().equals("FleeLightGoal")); // the floor is in broad daylight
        float health = k.getHealth();
        int[] met = {0};
        h.onEachTick(() -> {
            boolean at = io.github.rowena151.endoverhaul.alive.Encounters.at(c, "prod");
            if (met[0] < 60 && !at && h.getTick() % 20 == 10) io.github.rowena151.endoverhaul.alive.Encounters.ask(c, "prod", k);
            if (at && c.distanceTo(k) < 2.2 && k.shut()) met[0]++;
        });
        h.succeedWhen(() -> {
            h.assertTrue(met[0] >= 60, "it never stood knocking: " + met[0] + ", " + c.distanceTo(k) + " away, shut " + k.shut());
            c.discard();
            h.assertTrue(k.free() && k.getHealth() == health, "it does not look out again, or was hurt");
            k.discard();
        });
    }
}
