package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidWellBlock;
import io.github.rowena151.endoverhaul.block.WellHeartBlockEntity;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.first.WellCloud;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class WellGameTests {
    private static final BlockPos HEART = new BlockPos(2, 1, 2);

    private static WellHeartBlockEntity well(GameTestHelper h) {
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++) h.setBlock(HEART.offset(x, 0, z), ModFirst.VOID_WELL.get());
        h.setBlock(HEART, ModFirst.WELL_HEART.get());
        WellHeartBlockEntity be = (WellHeartBlockEntity) h.getBlockEntity(HEART);
        be.settle(h.getLevel());
        return be;
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(4.5, 1, 4.5));
        p.moveTo(at.x, at.y, at.z);
        return p;
    }

    private static boolean bottleOn(GameTestHelper h, ServerPlayer p, BlockPos rel) {
        BlockPos abs = h.absolutePos(rel);
        var state = h.getLevel().getBlockState(abs);
        var r = state.useItemOn(p.getMainHandItem(), h.getLevel(), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        return r.consumesAction();
    }

    @GameTest(template = "empty5")
    public static void aBottleDrainsTheWholeWellOnceAndItRefillsInADay(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 2));
        h.assertTrue(bottleOn(h, p, HEART.east()), "a bottle on the full well did nothing");
        h.assertTrue(p.getInventory().countItem(ModFirst.FIRST_LIQUID.get()) == 1, "no First Liquid from the well");
        h.assertFalse(be.full(), "the well is still full");
        h.assertFalse(h.getBlockState(HEART.north()).getValue(VoidWellBlock.FULL), "the surface still shows full");
        h.assertFalse(bottleOn(h, p, HEART.east()), "a dry well gave a second bottle");
        be.rewind(23000);
        be.update(h.getLevel());
        h.assertFalse(be.full(), "refilled before the day was out");
        be.rewind(1000);
        be.update(h.getLevel());
        h.assertTrue(be.full() && h.getBlockState(HEART.south()).getValue(VoidWellBlock.FULL), "a day on, the well did not refill");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theCloudFillsABottleSlowlyAndLeavesTheWellAlone(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 3));
        int passes = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellCloudPasses();
        for (int i = 0; i < passes - 1; i++) {
            WellCloud.resetPasses();
            h.assertTrue(WellCloud.gather(h.getLevel(), p, InteractionHand.MAIN_HAND), "not in the cloud");
        }
        h.assertTrue(p.getInventory().countItem(ModFirst.FIRST_LIQUID.get()) == 0, "filled too soon");
        WellCloud.resetPasses();
        WellCloud.gather(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(ModFirst.FIRST_LIQUID.get()) == 1, "the cloud never filled a bottle");
        h.assertTrue(be.full(), "bottling from the cloud drained the well");
        // The cloud is thin: it holds only a couple of bottles, shared by everyone.
        int got = 1;
        for (int i = 0; i < passes * 4; i++) {
            WellCloud.resetPasses();
            WellCloud.gather(h.getLevel(), p, InteractionHand.MAIN_HAND);
        }
        got = p.getInventory().countItem(ModFirst.FIRST_LIQUID.get());
        h.assertTrue(got == io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellCloudBottles(), "the cloud gave " + got + " bottles at once");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void strikingTheHeartShrieksAndTheVillageVanishesUntilDay(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        be.adopt(f);
        ServerPlayer p = player(h);
        Vec3 before = p.position();
        h.getBlockState(HEART).attack(h.getLevel(), h.absolutePos(HEART), p);
        h.assertTrue(p.hasEffect(MobEffects.DARKNESS), "no Darkness from the shriek");
        h.assertTrue(p.position().distanceTo(before) > 8, "the attacker was not phased away");
        h.assertTrue(p.getHealth() == p.getMaxHealth(), "the shriek did harm");
        h.assertTrue(f.isRemoved(), "the village's First did not vanish");
        h.assertTrue(be.hidden(h.getLevel().getGameTime()), "the village is not hidden until day");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theVillageKnowsItsOwnAndCannotBeMultiplied(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        TestChunks.force(h, 16); // the census puts First up to 8 out, past the structure's own chunks
        be.count(h.getLevel());
        int n = be.population();
        h.assertTrue(be.members().size() == n, "the census did not fill the village: " + be.members().size() + " of " + n);
        TheFirst stranger = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(0, 1, 0));
        stranger.setWell(h.absolutePos(HEART));
        TheFirst member = be.first(h.getLevel()).stream().findFirst().orElse(null);
        h.assertTrue(member != null && !member.canBeLeashed(), "a First can be leashed");
        member.discard(); // led off and lost from sight
        TestChunks.force(h, 16); // the census puts First up to 8 out, past the structure's own chunks
        be.count(h.getLevel());
        h.assertTrue(stranger.isRemoved(), "a stranger claiming the well stayed");
        h.assertTrue(be.population() == n - 1 && be.members().size() == n - 1, "a lost First was replaced: " + be.population() + "/" + be.members().size());
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aKillOrRepeatedDrainingMakesTheVillageLess(GameTestHelper h) {
        WellHeartBlockEntity be = well(h);
        int start = be.population();
        TestChunks.force(h, 16); // the census puts First up to 8 out, past the structure's own chunks
        be.count(h.getLevel());
        // One of its First that is here (a member placed in a far chunk may not be found by UUID).
        TheFirst f = be.first(h.getLevel()).stream().findFirst().orElse(null);
        h.assertTrue(f != null, "the census placed none of the village's First nearby");
        f.kill();
        h.assertTrue(be.population() == start - 1, "a kill did not make the village smaller: " + be.population());
        int before = be.population();
        int shrink = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.wellShrinkDrains();
        for (int i = 0; i < shrink; i++) {
            h.assertTrue(be.drain(h.getLevel()), "drain " + i + " failed");
            be.rewind(24000);
            be.update(h.getLevel());
        }
        h.assertTrue(be.drains() >= shrink, "drains were not remembered: " + be.drains());
        h.assertTrue(be.population() < before, "draining again and again did not make the village smaller");
        h.succeed();
    }
}
