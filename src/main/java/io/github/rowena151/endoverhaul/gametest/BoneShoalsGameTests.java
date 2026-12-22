package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.BonePlumeBlock;
import io.github.rowena151.endoverhaul.boneshoals.DragonMarrow;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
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
}
