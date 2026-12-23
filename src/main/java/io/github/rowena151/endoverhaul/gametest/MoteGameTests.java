package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.mote.BottledVoidMoteItem;
import io.github.rowena151.endoverhaul.mote.MoteSpawner;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class MoteGameTests {
    private static final BlockPos WELL = new BlockPos(2, 1, 2);

    @SuppressWarnings("removal")
    private static ServerPlayer survivor(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(0.5, 1, 0.5));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        return p;
    }

    private static int motes(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(VoidMote.class, new AABB(h.absolutePos(WELL)).inflate(EndOverhaulConfig.moteCapRadius())).size();
    }

    @GameTest(template = "empty5", batch = "motes")
    public static void aGlassBottleCatchesAMote(GameTestHelper h) {
        VoidMote m = h.spawn(ModMotes.VOID_MOTE.get(), new BlockPos(1, 2, 1));
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 2));
        p.interactOn(m, InteractionHand.MAIN_HAND);
        h.assertTrue(m.isRemoved(), "the mote was not caught");
        h.assertTrue(p.getInventory().countItem(ModMotes.BOTTLED_VOID_MOTE.get()) == 1, "no Bottled Void Mote");
        h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE) && p.getMainHandItem().getCount() == 1, "the bottle was not used up");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "motes")
    public static void aMotesHitboxCoversItsModel(GameTestHelper h) {
        VoidMote m = h.spawn(ModMotes.VOID_MOTE.get(), new BlockPos(1, 2, 1));
        // The model's lattice frame: 3.6 px wide, from 1.2 to 4.8 px up; its core at 3 px (void_mote.geo.json).
        float px = VoidMote.MODEL_SCALE / 16.0F;
        h.assertTrue(m.getBbWidth() >= 3.6F * px && m.getBbWidth() <= 4.6F * px, "box width " + m.getBbWidth() + " is not the frame's " + 3.6F * px);
        h.assertTrue(m.getBbHeight() >= 4.8F * px && m.getBbHeight() <= 5.8F * px, "box height " + m.getBbHeight() + " does not reach the frame's top " + 4.8F * px);
        h.assertTrue(Math.abs(m.getEyeHeight() - 3.0F * px) < 0.05F, "eye height " + m.getEyeHeight() + " is not at the core");
        m.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "motes")
    public static void moteCannotBeHurt(GameTestHelper h) {
        VoidMote m = h.spawn(ModMotes.VOID_MOTE.get(), new BlockPos(1, 2, 1));
        m.setPersistenceRequired();
        m.hurt(h.getLevel().damageSources().generic(), 100);
        h.assertTrue(m.isAlive(), "a mote died to ordinary damage");
        m.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "motes")
    public static void releasingAMoteByAWellMakesTheFirstReceptive(GameTestHelper h) {
        h.setBlock(WELL, ModFirst.VOID_WELL.get());
        h.setBlock(WELL.east(), ModFirst.WELL_HEART.get());
        WellHeartBlockEntity heart = (WellHeartBlockEntity) h.getBlockEntity(WELL.east());
        long now = h.getLevel().getGameTime();
        h.assertTrue(heart.moteGenerosity(now) == 0, "receptive before any mote");
        ServerPlayer p = survivor(h);
        // Through the real use path: it is thrown at the ground by the well, and what comes of it happens where it breaks.
        p.setXRot(80);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMotes.BOTTLED_VOID_MOTE.get()));
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().isEmpty(), "the thrown bottle is still in the hand: " + p.getMainHandItem());
        h.succeedWhen(() -> {
            var freed = h.getLevel().getEntitiesOfClass(VoidMote.class, p.getBoundingBox().inflate(4), VoidMote::released);
            h.assertTrue(freed.size() == 1, "expected one released mote by the player, saw " + freed.size());
            // A mote a well was given can't be caught again.
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            p.interactOn(freed.get(0), InteractionHand.MAIN_HAND);
            h.assertTrue(freed.get(0).isAlive() && p.getMainHandItem().is(Items.GLASS_BOTTLE), "a mote given to a well was caught again");
            long then = h.getLevel().getGameTime();
            h.assertTrue(heart.moteGenerosity(then) == EndOverhaulConfig.moteGenerosity(), "the well is not receptive after a release");
            h.assertTrue(heart.moteGenerosity(then + EndOverhaulConfig.moteReceptiveTicks()) == 0, "receptivity does not wear off");
            freed.forEach(VoidMote::discard);
        });
    }

    // Alone in its batch: the sense range would reach the wells the other mote tests place.
    @GameTest(template = "empty5", batch = "motes_alone")
    public static void shakingPointsAtAWellOrLiesStill(GameTestHelper h) {
        ServerPlayer p = survivor(h);
        // Wells left by earlier test batches may be in range; none may be closer than the one placed below.
        var before = BottledVoidMoteItem.shake(h.getLevel(), p);
        h.assertTrue(before.isEmpty() || before.get().distSqr(p.blockPosition()) > h.absolutePos(WELL).distSqr(p.blockPosition()),
                "a mote felt a well inside the test: " + before);
        h.setBlock(WELL, ModFirst.VOID_WELL.get());
        var found = BottledVoidMoteItem.shake(h.getLevel(), p);
        h.assertTrue(found.isPresent() && found.get().equals(h.absolutePos(WELL)), "the mote did not feel the well: " + found);
        h.succeed();
    }

    // Alone in its batch: it clears every mote within the cap's 32 blocks, and tests start as their chunks load, so it took a
    // neighbour's just freed one.
    @GameTest(template = "empty5", batch = "motes_cap")
    public static void motesGatherByAWellUpToTheCap(GameTestHelper h) {
        h.setBlock(WELL, ModFirst.VOID_WELL.get());
        BlockPos near = h.absolutePos(WELL);
        int cap = EndOverhaulConfig.moteCap();
        h.getLevel().getEntitiesOfClass(VoidMote.class, new AABB(near).inflate(EndOverhaulConfig.moteCapRadius())).forEach(VoidMote::discard);
        int spawned = 0;
        for (int i = 0; i < cap * 4 && motes(h) < cap; i++) spawned += MoteSpawner.trySpawn(h.getLevel(), near, false).size();
        h.assertTrue(motes(h) == cap, "expected " + cap + " motes by the well, saw " + motes(h) + " (spawned " + spawned + ")");
        h.assertTrue(MoteSpawner.trySpawn(h.getLevel(), near, false).isEmpty(), "the spawner went past the cap");
        h.getLevel().getEntitiesOfClass(VoidMote.class, new AABB(near).inflate(EndOverhaulConfig.moteCapRadius())).forEach(VoidMote::discard);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "motes")
    public static void bottledMotesFuelTheEndRespawnAnchor(GameTestHelper h) {
        BlockPos anchor = new BlockPos(3, 1, 3);
        h.setBlock(anchor, ModFirst.END_RESPAWN_ANCHOR.get());
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMotes.BOTTLED_VOID_MOTE.get(), 4));
        for (int i = 0; i < 4; i++) h.useBlock(anchor, p);
        h.assertTrue(EndRespawnAnchorBlock.charge(h.getBlockState(anchor)) == 1, "four bottled motes are not a charge: " + h.getBlockState(anchor));
        h.assertTrue(p.getInventory().countItem(Items.GLASS_BOTTLE) == 4, "the bottles did not come back");
        h.succeed();
    }
}
