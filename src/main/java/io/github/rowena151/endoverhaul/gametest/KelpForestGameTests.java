package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Void Kelp Forest: climbable tendrils, Tendril Pods and the Tendril Mat. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class KelpForestGameTests {
    private static ServerPlayer survivor(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    @GameTest(template = "empty5")
    public static void voidTendrilsAreClimbable(GameTestHelper h) {
        BlockState t = ModWorldgen.VOID_TENDRIL.get().defaultBlockState();
        h.assertTrue(t.is(BlockTags.CLIMBABLE), "a Void Tendril is not climbable");
        h.assertTrue(t.setValue(VoidTendrilBlock.PODS, true).is(BlockTags.CLIMBABLE), "a podded tendril is not climbable");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void podsArePickedByHandAndTheTendrilStays(GameTestHelper h) {
        BlockPos top = new BlockPos(2, 4, 2), at = top.below();
        h.setBlock(top, Blocks.END_STONE);
        h.setBlock(at, ModWorldgen.VOID_TENDRIL.get().defaultBlockState().setValue(VoidTendrilBlock.PODS, true));
        BlockState podded = h.getBlockState(at);
        h.assertTrue(podded.getLightEmission() == 4, "a podded tendril gives light " + podded.getLightEmission() + ", not 4");
        ServerPlayer p = survivor(h);
        BlockPos abs = h.absolutePos(at);
        p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false));
        h.assertBlockState(at, s -> s.is(ModWorldgen.VOID_TENDRIL.get()) && !s.getValue(VoidTendrilBlock.PODS), () -> "picking left " + h.getBlockState(at));
        h.assertItemEntityPresent(ModWorldgen.TENDRIL_PODS.get(), at, 2.0);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void podsPlaceAPoddedTendrilWithoutTakingTheTendrilsItem(GameTestHelper h) {
        h.assertTrue(ModWorldgen.VOID_TENDRIL.get().asItem() == ModWorldgen.VOID_TENDRIL_ITEM.get(), "the tendril's item is now " + ModWorldgen.VOID_TENDRIL.get().asItem());
        BlockPos top = new BlockPos(2, 4, 2);
        h.setBlock(top, Blocks.END_STONE);
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModWorldgen.TENDRIL_PODS.get(), 2));
        BlockPos abs = h.absolutePos(top);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, -0.5, 0), Direction.DOWN, abs, false));
        h.assertBlockState(top.below(), s -> s.is(ModWorldgen.VOID_TENDRIL.get()) && s.getValue(VoidTendrilBlock.PODS), () -> "placing pods made " + h.getBlockState(top.below()));
        h.assertTrue(ModWorldgen.TENDRIL_PODS.get().getDefaultInstance().getFoodProperties(p) != null, "Tendril Pods are not food");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void podsBreedDriftersAndTearFrogs(GameTestHelper h) {
        ItemStack pods = new ItemStack(ModWorldgen.TENDRIL_PODS.get());
        VoidDrifter d = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        h.assertTrue(d.isFood(pods), "Drifters don't take Tendril Pods");
        var frog = ModTearPond.TEAR_FROG.get().create(h.getLevel());
        h.assertTrue(frog.isFood(pods), "Tear Frogs don't take Tendril Pods");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aDrifterTurnsTowardAPlayerHoldingPods(GameTestHelper h) {
        VoidDrifter d = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        d.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        d.setNoAi(true); // we call the lure by hand
        h.getLevel().addFreshEntity(d);
        ServerPlayer p = survivor(h);
        p.moveTo(at.x + 6, at.y, at.z); // due east
        h.assertFalse(d.followPods(), "a Drifter followed an empty hand");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModWorldgen.TENDRIL_PODS.get()));
        h.assertTrue(d.followPods(), "a Drifter ignored a player holding pods");
        // East is yaw -90 in Minecraft's convention.
        float yaw = net.minecraft.util.Mth.wrapDegrees(d.driftYaw());
        h.assertTrue(Math.abs(yaw + 90.0F) < 1.0F, "the Drifter heads " + yaw + ", not east (-90)");
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void tendrilMatCutsFallDamageAndIsCrafted(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        h.setBlock(floor, ModWorldgen.TENDRIL_MAT.get());
        var zombie = h.spawn(EntityType.ZOMBIE, floor.above());
        float before = zombie.getHealth();
        ModWorldgen.TENDRIL_MAT.get().fallOn(h.getLevel(), h.getBlockState(floor), h.absolutePos(floor), zombie, 10.0F);
        float lost = before - zombie.getHealth();
        // 10 blocks is 7 damage; 80% off leaves about 1.
        h.assertTrue(lost > 0 && lost <= 2.0F, "a 10-block fall onto the mat cost " + lost);
        ItemStack t = new ItemStack(ModWorldgen.VOID_TENDRIL_ITEM.get());
        var input = CraftingInput.of(2, 2, java.util.List.of(t, t.copy(), t.copy(), t.copy()));
        var r = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
        h.assertTrue(r.isPresent() && r.get().value().assemble(input, h.getLevel().registryAccess()).is(ModWorldgen.TENDRIL_MAT_ITEM.get()),
                "four tendrils don't craft a Tendril Mat");
        zombie.discard();
        h.succeed();
    }
}
