package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class DrifterGameTests {
    /** A glass-walled pool of void tears, 3 by 3, from y 1 to 3: its surface is near relative y 3.9. Nothing spills. */
    private static void pool(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++)
                for (int y = 1; y <= 4; y++) {
                    boolean wall = x == 0 || z == 0 || x == 4 || z == 4;
                    h.setBlock(new BlockPos(x, y, z), wall ? net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState()
                            : y <= 3 ? ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                }
    }

    private static VoidDrifter drifter(GameTestHelper h, boolean large, double y) {
        VoidDrifter d = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        d.setLarge(large);
        Vec3 at = h.absoluteVec(new Vec3(2.5, y, 2.5));
        d.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    private static ServerPlayer survivor(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aDrifterFloatsAtTheTearsSurface(GameTestHelper h) {
        pool(h);
        // A small one: a large Drifter (4 blocks wide) does not fit this 3 by 3 pool. Same float code, its own draft.
        VoidDrifter d = drifter(h, false, 1.2); // with its AI: a NoAI mob does not move at all
        h.succeedWhen(() -> {
            double surface = d.tearsSurface();
            h.assertTrue(!Double.isNaN(surface), "the Drifter is off the tears");
            h.assertTrue(Math.abs(d.getY() - (surface - 1.2)) < 0.2, "a small Drifter sits at " + d.getY() + ", the surface is " + surface);
            d.discard();
        });
    }

    @GameTest(template = "empty5")
    public static void aLargeDrifterIsRiddenLikeAHorseAndUrgedOnWithChorusOnAStick(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, true, 3.5);
        d.setNoAi(true);
        ServerPlayer p = survivor(h);
        p.moveTo(d.position().add(0, 1, 0));
        p.interactOn(d, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getVehicle() == d, "an empty hand did not mount the large Drifter");
        h.assertTrue(d.getControllingPassenger() == p, "the rider does not steer with an empty hand");
        h.assertTrue(d.canSprint(), "a rider cannot sprint on a large Drifter");
        h.assertTrue(d.canJump(), "a large Drifter in the tears cannot leap");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModDrifters.CHORUS_FRUIT_ON_A_STICK.get()));
        ItemStack stick = p.getMainHandItem();
        ModDrifters.CHORUS_FRUIT_ON_A_STICK.get().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(stick.getDamageValue() == 1, "urging it on cost " + stick.getDamageValue() + " durability, not 1");
        h.assertFalse(d.boost(), "a Drifter boosted while already boosting");
        p.stopRiding();
        h.assertTrue(d.isPersistenceRequired(), "a ridden Drifter is still ethereal");
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 60)
    public static void aLeapThatComesDownOverLandThrowsTheRiderAshore(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState());
        VoidDrifter d = drifter(h, true, 2.0);
        ServerPlayer p = survivor(h);
        p.moveTo(d.position().add(0, 1, 0));
        p.startRiding(d, true);
        h.assertTrue(d.overLand(), "a Drifter standing on end stone is not over land");
        d.handleStartJump(100); // what the rider's leap tells the server
        h.succeedWhen(() -> {
            h.assertTrue(p.getVehicle() == null, "the rider was not put off");
            // The throw goes out the tick after the dismount (the dismount's teleport would wipe it).
            h.assertTrue(p.getDeltaMovement().y > 0.3 && p.getDeltaMovement().horizontalDistance() > 0.3, "the rider was not thrown: " + p.getDeltaMovement());
            h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "the thrown rider would take fall damage");
            d.discard();
        });
    }

    @GameTest(template = "empty5")
    public static void aDrifterInTheTearsIsNotOverLand(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, true, 3.5);
        d.setNoAi(true);
        h.assertFalse(d.overLand(), "a Drifter in the tears counts as over land");
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "drifter_bucket")
    public static void aSmallDrifterIsCaughtInABucketOfVoidTears(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, false, 2.5);
        d.setNoAi(true);
        h.assertFalse(d.shouldBeSaved(), "a wild Drifter would be saved");
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModDrifters.VOID_TEARS_BUCKET.get()));
        p.interactOn(d, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(ModDrifters.VOID_DRIFTER_BUCKET.get()), "the bucket holds " + p.getMainHandItem());
        h.assertTrue(d.isRemoved(), "the caught Drifter is still out");
        // Released, it is someone's: saved with its chunk.
        ModDrifters.VOID_DRIFTER_BUCKET.get().checkExtraContent(p, h.getLevel(), p.getMainHandItem(), h.absolutePos(new BlockPos(1, 2, 1)));
        var released = h.getLevel().getEntitiesOfClass(VoidDrifter.class, new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).inflate(6));
        h.assertTrue(released.size() == 1 && released.get(0).fromBucket() && released.get(0).shouldBeSaved(), "the released Drifter is not kept: " + released);
        h.assertFalse(released.get(0).isLarge(), "a bucketed Drifter came out large");
        released.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aLargeDrifterCannotBeBucketed(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, true, 3.5);
        d.setNoAi(true);
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModDrifters.VOID_TEARS_BUCKET.get()));
        p.setShiftKeyDown(true);
        p.interactOn(d, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(ModDrifters.VOID_TEARS_BUCKET.get()) && d.isAlive(), "a large Drifter went into a bucket");
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 200, batch = "drifter_breeding")
    public static void chorusFruitBreedsDrifters(GameTestHelper h) {
        pool(h);
        VoidDrifter a = drifter(h, true, 3.5), b = drifter(h, true, 3.5);
        b.moveTo(a.getX() + 1.0, a.getY(), a.getZ());
        ServerPlayer p = survivor(h);
        for (VoidDrifter d : new VoidDrifter[] {a, b}) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHORUS_FRUIT));
            p.interactOn(d, InteractionHand.MAIN_HAND);
            h.assertTrue(d.isInLove(), "Chorus Fruit did not put a Drifter in love");
        }
        var box = new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).inflate(12);
        h.succeedWhen(() -> {
            var all = h.getLevel().getEntitiesOfClass(VoidDrifter.class, box);
            h.assertTrue(all.size() == 3, "there are " + all.size() + " Drifters, not 3");
            for (VoidDrifter d : all) {
                h.assertTrue(d.shouldBeSaved(), "a bred or fed Drifter is ethereal");
                d.discard();
            }
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).forEach(net.minecraft.world.entity.Entity::discard);
        });
    }

    @GameTest(template = "empty5")
    public static void chorusFruitOnAStickHasARecipe(GameTestHelper h) {
        var recipe = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(EndOverhaul.MODID, "chorus_fruit_on_a_stick"));
        h.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(h.getLevel().registryAccess()).is(ModDrifters.CHORUS_FRUIT_ON_A_STICK.get()), "no recipe");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aSmallDrifterIsSmall(GameTestHelper h) {
        VoidDrifter small = ModDrifters.VOID_DRIFTER.get().create(h.getLevel()), large = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        large.setLarge(true);
        h.assertTrue(small.getBbWidth() < 2.0F, "a small Drifter is " + small.getBbWidth() + " wide");
        h.assertTrue(large.getBbWidth() > 3.0F, "a large Drifter is " + large.getBbWidth() + " wide");
        // Loaded from a save, too.
        var tag = new net.minecraft.nbt.CompoundTag();
        small.saveWithoutId(tag);
        VoidDrifter loaded = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        loaded.load(tag);
        h.assertTrue(loaded.getBbWidth() < 2.0F, "a reloaded small Drifter is " + loaded.getBbWidth() + " wide");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void onlyAGrownLargeDrifterKeepsItsRider(GameTestHelper h) {
        VoidDrifter small = ModDrifters.VOID_DRIFTER.get().create(h.getLevel()), large = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        large.setLarge(true);
        VoidDrifter calf = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        calf.setLarge(true);
        calf.setBaby(true);
        h.assertTrue(VoidDrifter.carries(large), "a large Drifter does not carry");
        h.assertFalse(VoidDrifter.carries(small), "a small Drifter carries");
        h.assertFalse(VoidDrifter.carries(calf), "a baby Drifter carries");
        h.succeed();
    }

    /** Drifters gather under a Lith's shadow: one above steers a wild Drifter toward the point beneath it. */
    @GameTest(template = "empty5")
    public static void aDrifterSteersUnderAPassingLith(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, false, 1.5);
        d.setNoAi(true);
        h.assertFalse(d.followLithShadow(), "a Drifter followed a shadow with no Lith about");
        var lith = io.github.rowena151.endoverhaul.registry.ModLith.LITH.get().create(h.getLevel());
        net.minecraft.core.BlockPos above = h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        lith.moveTo(above.getX() + 20.5, above.getY() + 30, above.getZ() + 0.5); // 20 blocks east, high over the void
        lith.setNoAi(true);
        h.getLevel().addFreshEntity(lith);
        boolean follows = d.followLithShadow();
        float yaw = d.driftYaw();
        lith.discard();
        h.assertTrue(follows, "a Drifter ignored a Lith 20 blocks off");
        // East is +x: yaw -90 in Minecraft's convention.
        h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw + 90.0F)) < 15.0F, "the Drifter turned to " + yaw + ", not east toward the Lith");
        d.discard();
        h.succeed();
    }
}
