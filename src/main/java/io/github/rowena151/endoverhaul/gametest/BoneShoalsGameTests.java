package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.BonePlumeBlock;
import io.github.rowena151.endoverhaul.boneshoals.DragonMarrow;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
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
}
