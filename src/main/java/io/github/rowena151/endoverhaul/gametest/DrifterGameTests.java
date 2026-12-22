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
        d.setPersistenceRequired(); // a wild one despawns at once when another test's mock player stands far off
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

    /** A full charge is a launch: about leapPower up and leapForward along the heading, and nothing that falls hurts. */
    @GameTest(template = "empty5")
    public static void aFullChargeLaunchesARiddenDrifterInATrueLeap(GameTestHelper h) {
        // One block of tears in a glass tray, so there is air above to leap into (the test has a ceiling).
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                boolean wall = x == 0 || z == 0 || x == 4 || z == 4;
                h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.GLASS);
                h.setBlock(new BlockPos(x, 1, z), wall ? net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState() : ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
            }
        VoidDrifter d = drifter(h, true, 1.5);
        d.setNoAi(true);
        d.noPhysics = true; // 4 blocks wide, it would sit wedged in the walls of any test template: the arc, not collisions, is tested
        ServerPlayer p = survivor(h);
        p.moveTo(d.position().add(0, 1, 0));
        p.startRiding(d, true);
        double power = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.drifterLeapPower(), forward = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.drifterLeapForward();
        double gravity = io.github.rowena151.endoverhaul.config.EndOverhaulConfig.drifterLeapGravity();
        var arc = io.github.rowena151.endoverhaul.entity.DrifterLeap.arc(power, forward, gravity);
        // From the sea (far below) up onto the islands: a full charge must clear about a hundred blocks.
        h.assertTrue(arc.height() >= 100 && arc.distance() >= 40, "a full leap is only " + arc.height() + " up and " + arc.distance() + " along");
        var tap = io.github.rowena151.endoverhaul.entity.DrifterLeap.arc(power * 0.4, forward * 0.4, gravity);
        h.assertTrue(tap.height() < arc.height() / 3, "a tap leaps as high as a full charge");
        double y0 = d.getY();
        d.handleStartJump(100); // what the rider's client tells the server: the sound and the burst
        d.onPlayerJump(100);
        d.steer(Vec3.ZERO); // the rider's client drives a ridden Drifter; here by hand
        Vec3 v = d.getDeltaMovement();
        h.assertTrue(v.y > power - 0.1, "a full charge launched it up at only " + v.y);
        h.assertTrue(v.z > forward * 0.9 && Math.abs(v.x) < 0.01, "a full charge launched it along its heading at only " + v);
        h.assertTrue(d.getY() > y0 + 1.0, "the launch did not lift it: " + y0 + " to " + d.getY());
        h.assertFalse(d.canJump(), "a Drifter in the air can leap again");
        for (int i = 0; i < 3; i++) d.steer(Vec3.ZERO);
        h.assertTrue(d.fallDistance == 0 && !d.causeFallDamage(20, 1, h.getLevel().damageSources().fall()), "a leaping Drifter would take fall damage");
        p.stopRiding();
        d.discard();
        h.succeed();
    }

    /** A leap never slows it: the speed it left the tears at is kept the whole way up, on top of the launch's fading push. */
    @GameTest(template = "empty5")
    public static void aLeapKeepsTheSpeedARiddenDrifterTookOffAt(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                boolean wall = x == 0 || z == 0 || x == 4 || z == 4;
                h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.GLASS);
                h.setBlock(new BlockPos(x, 1, z), wall ? net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState() : ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
            }
        VoidDrifter d = drifter(h, true, 1.5);
        d.setNoAi(true);
        d.noPhysics = true;
        ServerPlayer p = survivor(h);
        p.moveTo(d.position().add(0, 1, 0));
        p.startRiding(d, true);
        d.setSpeed(0.2F); // what tickRidden sets from getRiddenSpeed on the rider's side: a top speed of 0.5 blocks a tick
        double cruise = 0.43;
        d.setDeltaMovement(0, 0, cruise);
        d.onPlayerJump(100);
        d.steer(Vec3.ZERO);
        double launched = d.getDeltaMovement().z;
        h.assertTrue(launched > cruise + 0.5, "the launch did not add to its speed: " + launched);
        double last = launched;
        for (int i = 0; i < 60; i++) {
            d.steer(Vec3.ZERO);
            double z = d.getDeltaMovement().z;
            h.assertTrue(z >= cruise - 1.0E-6, "tick " + i + " of the leap: down to " + z + " from the " + cruise + " it took off at");
            h.assertTrue(z <= last + 1.0E-6, "tick " + i + ": the launch's push grew");
            last = z;
        }
        // Chained leaps cannot bank speed: whatever it is going at, a leap keeps no more than its own top speed.
        p.stopRiding();
        d.discard();
        VoidDrifter fast = drifter(h, true, 1.5);
        fast.setNoAi(true);
        fast.noPhysics = true;
        ServerPlayer q = survivor(h);
        q.moveTo(fast.position().add(0, 1, 0));
        q.startRiding(fast, true);
        fast.setSpeed(0.2F);
        fast.setDeltaMovement(0, 0, 3.0);
        fast.onPlayerJump(100);
        fast.steer(Vec3.ZERO);
        // Off the tray and falling (no physics): after 400 ticks the launch's push has faded to almost nothing; what is left is the carry.
        for (int i = 0; i < 400; i++) fast.steer(Vec3.ZERO);
        h.assertTrue(fast.getDeltaMovement().z <= 0.51, "a leap taken at 3 blocks a tick kept " + fast.getDeltaMovement().z + ", over its top speed of 0.5");
        q.stopRiding();
        fast.discard();
        h.succeed();
    }

    /** It floats like a boat: pushed under, it comes straight back up, and the tears do not spare a rider it took under. */
    @GameTest(template = "empty5")
    public static void aRiddenDrifterNeverStaysUnderTheTearsAndASubmergedRiderIsNotSpared(GameTestHelper h) {
        pool(h);
        VoidDrifter d = drifter(h, true, 1.2); // at the bottom of the pool, far under its float line
        d.setNoAi(true);
        d.noPhysics = true; // 4 blocks wide, it is wedged under the pool's glass rim: the float, not collisions, is tested
        ServerPlayer p = survivor(h);
        p.moveTo(d.position().add(0, 0.2, 0));
        p.startRiding(d, true);
        double surface = d.tearsSurface();
        h.assertTrue(!Double.isNaN(surface) && surface > d.getY() + 2, "a Drifter under the tears does not find their surface: " + surface);
        p.setPos(d.getX(), d.getY() + 0.2, d.getZ());
        h.assertTrue(io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.submerged(p), "a rider with their head under the tears does not count as submerged");
        for (int i = 0; i < 12; i++) d.steer(Vec3.ZERO);
        h.assertTrue(Math.abs(d.getY() - (surface - 0.35)) < 0.3, "after 12 ticks a Drifter pushed under sits at " + d.getY() + ", the surface is " + surface);
        // Diving is not a thing it does: no input takes it down from its float line.
        for (int i = 0; i < 10; i++) d.steer(new Vec3(0, -1, 1));
        h.assertTrue(d.getY() > surface - 0.7, "a steered Drifter dived to " + d.getY());
        p.setPos(d.getX(), d.getY() + 1.2, d.getZ());
        h.assertFalse(io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.submerged(p), "a rider on a floating Drifter counts as submerged");
        p.stopRiding();
        d.discard();
        h.succeed();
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
        // The Lith hangs past the template: hold its chunk, or on the edge of the test grid it is never there to be seen.
        net.minecraft.core.BlockPos above = h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        lith.moveTo(above.getX() + 20.5, above.getY() + 30, above.getZ() + 0.5); // 20 blocks east, high over the void
        var chunk = new net.minecraft.world.level.ChunkPos(lith.blockPosition());
        h.getLevel().setChunkForced(chunk.x, chunk.z, true);
        h.runAfterDelay(20, () -> {
            lith.setNoAi(true);
            h.getLevel().addFreshEntity(lith);
            boolean follows = d.followLithShadow();
            float yaw = d.driftYaw();
            lith.discard();
            h.getLevel().setChunkForced(chunk.x, chunk.z, false);
            h.assertTrue(follows, "a Drifter ignored a Lith 20 blocks off");
            // East is +x: yaw -90 in Minecraft's convention.
            h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw + 90.0F)) < 15.0F, "the Drifter turned to " + yaw + ", not east toward the Lith");
            d.discard();
            h.succeed();
        });
    }

    /** The loot table rolled with fixed seeds: a small Drifter gives one raw fillet, a large one one or two, a burning one cooked. */
    @GameTest(template = "empty5")
    public static void aDrifterDropsFilletsCookedIfItBurned(GameTestHelper h) {
        var table = h.getLevel().getServer().reloadableRegistries().getLootTable(ModDrifters.VOID_DRIFTER.get().getDefaultLootTable());
        VoidDrifter small = ModDrifters.VOID_DRIFTER.get().create(h.getLevel()), large = ModDrifters.VOID_DRIFTER.get().create(h.getLevel());
        large.setLarge(true);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        small.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        large.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        java.util.function.Function<VoidDrifter, net.minecraft.world.level.storage.loot.LootParams> params = d -> new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, d)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, d.position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, h.getLevel().damageSources().generic())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
        boolean sawTwo = false;
        for (long seed = 0; seed < 200; seed++) {
            var drops = table.getRandomItems(params.apply(small), seed);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(ModDrifters.DRIFTER_FILLET.get()) && drops.get(0).getCount() == 1, "a small Drifter dropped " + drops);
            drops = table.getRandomItems(params.apply(large), seed);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(ModDrifters.DRIFTER_FILLET.get()) && drops.get(0).getCount() <= 2, "a large Drifter dropped " + drops);
            sawTwo |= drops.get(0).getCount() == 2;
        }
        h.assertTrue(sawTwo, "a large Drifter never dropped two fillets in 200 kills");
        small.setRemainingFireTicks(100);
        var burnt = table.getRandomItems(params.apply(small), 7L);
        h.assertTrue(burnt.size() == 1 && burnt.get(0).is(ModDrifters.COOKED_DRIFTER_FILLET.get()), "a burning Drifter dropped " + burnt);
        h.assertTrue(new ItemStack(ModDrifters.DRIFTER_FILLET.get()).getFoodProperties(null).nutrition() == 2, "a raw fillet is not cod's food");
        h.assertTrue(new ItemStack(ModDrifters.COOKED_DRIFTER_FILLET.get()).getFoodProperties(null).nutrition() == 6, "a cooked fillet is not cooked salmon's food");
        var cook = h.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(ModDrifters.DRIFTER_FILLET.get())), h.getLevel());
        h.assertTrue(cook.isPresent() && cook.get().value().getResultItem(h.getLevel().registryAccess()).is(ModDrifters.COOKED_DRIFTER_FILLET.get()), "a fillet does not cook");
        small.discard();
        large.discard();
        h.succeed();
    }
}
