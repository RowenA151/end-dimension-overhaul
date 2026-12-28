package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusType;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * T22c systems check: the main player loops driven the way a player drives them, through the server's own item-use
 * path (ServerPlayerGameMode.useItemOn / useItem, events included), rather than by calling the block or item directly.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class SystemsCheckGameTests {
    private SystemsCheckGameTests() {}

    private static ServerPlayer survivor(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    private static void done(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    /** A right-click (or use) with what is in {@code p}'s main hand on the top of {@code abs}. */
    private static void use(ServerPlayer p, BlockPos abs, Direction face) {
        p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).relative(face, 0.5), face, abs, false));
    }

    private static int items(GameTestHelper h, Item item, double r) {
        int n = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(r)))
            if (e.getItem().is(item)) n += e.getItem().getCount();
        return n;
    }

    private static void clearItems(GameTestHelper h, double r) {
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(r))) e.discard();
    }

    // ---- chorus ----

    /** Every chorus type's ripe bud gives its own fruit to an empty-handed right-click and is reset, not broken. */
    @GameTest(template = "empty5", batch = "systems_harvest")
    public static void aRightClickHarvestsARipeBudOfEveryType(GameTestHelper h) {
        ServerPlayer p = survivor(h);
        ChorusType[] types = ChorusType.values();
        for (int i = 0; i < types.length; i++) {
            ChorusType t = types[i];
            BlockPos bud = new BlockPos(i * 2, 2, 2);
            h.setBlock(bud.below(), Blocks.END_STONE);
            h.setBlock(bud, t.flower().defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5));
            clearItems(h, 8);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(p, h.absolutePos(bud), Direction.UP);
            BlockState after = h.getBlockState(bud);
            h.assertTrue(after.is(t.flower()) && after.getValue(ChorusFlowerBlock.AGE) == EndOverhaulConfig.harvestResetAge(),
                    "the " + t + " bud was not picked and reset: " + after);
            h.assertTrue(items(h, t.fruit(), 8) >= EndOverhaulConfig.harvestFruitMin(), "the " + t + " bud gave no " + t.fruit());
        }
        clearItems(h, 8);
        done(h, p);
        h.succeed();
    }

    /** Bone meal used on a lone Grove Sprout of each type grows chorus of that type on its Breath Moss. */
    @GameTest(template = "empty5", batch = "systems_sprout")
    public static void boneMealGrowsALoneSproutOfEveryTypeIntoItsChorus(GameTestHelper h) {
        ServerPlayer p = survivor(h);
        ChorusType[] types = ChorusType.values();
        for (int i = 0; i < types.length; i++) {
            ChorusType t = types[i];
            BlockPos at = new BlockPos(i * 2, 2, 2);
            h.setBlock(at.below(), ModBloom.BREATH_MOSS.get());
            h.setBlock(at, t.sprout());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 64));
            for (int k = 0; k < 64 && h.getBlockState(at).is(t.sprout()); k++) use(p, h.absolutePos(at), Direction.UP);
            BlockState s = h.getBlockState(at);
            h.assertTrue(ChorusType.of(s) == t, "bone meal on the " + t + " sprout grew " + s);
            h.assertTrue(p.getMainHandItem().getCount() < 64, "no bone meal was used on the " + t + " sprout");
        }
        done(h, p);
        h.succeed();
    }

    /** Bone meal on one of a 2x2 of Grove Sprouts of each type grows a pith tree bearing that type's chorus. */
    @GameTest(template = "empty5", batch = "systems_trees", timeoutTicks = 100)
    public static void boneMealGrowsATwoByTwoOfEveryTypeIntoAPithTree(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(new BlockPos(2, 1, 2));
        for (BlockPos q : BlockPos.betweenClosed(abs.offset(-10, -1, -10), abs.offset(10, 64, 10)))
            if (level.getBlockState(q).is(Blocks.BARRIER)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        ServerPlayer p = survivor(h);
        try {
            for (ChorusType t : ChorusType.values()) {
                for (int dx = -3; dx <= 3; dx++)
                    for (int dz = -3; dz <= 3; dz++) level.setBlock(abs.offset(dx, -1, dz), ModBloom.BREATH_MOSS.get().defaultBlockState(), 2);
                for (int dx = -1; dx <= 0; dx++)
                    for (int dz = -1; dz <= 0; dz++) level.setBlock(abs.offset(dx, 0, dz), t.sprout().defaultBlockState(), 2);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 64));
                for (int k = 0; k < 64 && level.getBlockState(abs).is(t.sprout()); k++) use(p, abs, Direction.UP);
                h.assertTrue(count(level, abs, s -> s.is(ModChorusWood.CHORUS_PITH.get())) > 10, "no pith trunk from a 2x2 of " + t + " sprouts");
                h.assertTrue(count(level, abs, s -> ChorusType.living(s) == t) > 0, "the " + t + " tree bears no " + t + " chorus");
                h.assertTrue(count(level, abs, s -> s.getBlock() instanceof io.github.rowena151.endoverhaul.chorus.GroveSproutBlock) == 0,
                        "a sprout is left under the " + t + " tree");
                clear(level, abs);
            }
        } finally {
            clear(level, abs);
            done(h, p);
        }
        h.succeed();
    }

    private static int count(Level level, BlockPos abs, java.util.function.Predicate<BlockState> what) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(abs.offset(-10, 0, -10), abs.offset(10, 64, 10))) if (what.test(level.getBlockState(q))) n++;
        return n;
    }

    private static void clear(Level level, BlockPos abs) {
        for (BlockPos q : BlockPos.betweenClosed(abs.offset(-10, 0, -10), abs.offset(10, 64, 10)))
            level.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Bone meal used on Breath Moss spreads it onto the End Stone round it. */
    @GameTest(template = "empty5", batch = "systems_moss")
    public static void boneMealSpreadsBreathMoss(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.END_STONE);
                h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            }
        BlockPos m = new BlockPos(2, 1, 2);
        h.setBlock(m, ModBloom.BREATH_MOSS.get());
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 32));
        // Where a click spreads it is random, so four may all miss this small bed (it failed a merge now and then): click on until it has spread.
        int clicks = 0, n = 0;
        while (clicks < 24 && (clicks < 4 || n <= 1)) {
            // A click can sprout a Grove Sprout or lay a carpet on the clicked moss itself, and moss with something on it
            // is no bone-meal target (vanilla moss alike): a player would be clicking that instead. Each click is on bare moss.
            h.setBlock(m.above(), Blocks.AIR);
            use(p, h.absolutePos(m), Direction.UP);
            clicks++;
            n = 0;
            for (int x = 0; x < 5; x++)
                for (int z = 0; z < 5; z++) if (h.getBlockState(new BlockPos(x, 1, z)).is(ModBloom.BREATH_MOSS.get())) n++;
        }
        h.assertTrue(n > 1, "bone meal did not spread Breath Moss in " + clicks + " clicks");
        h.assertTrue(p.getMainHandItem().getCount() == 32 - clicks, clicks + " clicks left " + p.getMainHandItem().getCount() + " of 32 bone meal");
        done(h, p);
        h.succeed();
    }

    // ---- vaults ----

    /**
     * The Eyrie Vault takes a Dragon Scale and the satellite ruin's vault a Trial Key, through a real right-click (the
     * click events run, as the Eyrie's seal listens on them), each once per player and not the other's key.
     */
    @GameTest(template = "empty5", batch = "systems_vaults")
    public static void theKeyedVaultsOpenToARightClickWithTheirKey(GameTestHelper h) {
        var l = h.getLevel();
        Block[] vaults = {ModEnchanting.EYRIE_VAULT.get(), ModEnchanting.RUIN_VAULT.get()};
        Item[] keys = {ModItems.DRAGON_SCALE.get(), ModItems.TRIAL_KEY.get()};
        for (int i = 0; i < 2; i++) {
            BlockPos at = new BlockPos(1 + 2 * i, 1, 2);
            h.setBlock(at, vaults[i].defaultBlockState().setValue(VaultBlock.STATE, VaultState.ACTIVE));
            BlockPos abs = h.absolutePos(at);
            ServerPlayer p = survivor(h);
            p.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() - 1.5, 0, 0);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(keys[1 - i], 2));
            use(p, abs, Direction.NORTH);
            h.assertTrue(p.getMainHandItem().getCount() == 2, vaults[i] + " took the other vault's key");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(keys[i], 2));
            use(p, abs, Direction.NORTH);
            h.assertTrue(p.getMainHandItem().getCount() == 1, vaults[i] + " did not take its key from a right-click");
            h.assertTrue(l.getBlockState(abs).getValue(VaultBlock.STATE) != VaultState.ACTIVE, vaults[i] + " did not start to open");
            use(p, abs, Direction.NORTH);
            h.assertTrue(p.getMainHandItem().getCount() == 1, vaults[i] + " took a second key from the same player");
            done(h, p);
        }
        h.succeed();
    }

    /** A Guarded Vault stays shut to a right-click while its guard lives and opens to one when it is dead. */
    @GameTest(template = "empty5", batch = "systems_guarded", timeoutTicks = 400)
    public static void aGuardedVaultOpensToARightClickOnceItsGuardIsDead(GameTestHelper h) {
        TestChunks.force(h, (int) io.github.rowena151.endoverhaul.config.EndOverhaulConfig.vaultGuardRadius() + (int) io.github.rowena151.endoverhaul.config.EndOverhaulConfig.vaultGuardStray() + 1);
        // How far its guards may stray reaches past the test's own chunks, whose creatures load a little later: until then it can't tell (-1).
        h.startSequence().thenWaitUntil(() -> h.assertTrue(io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity.guards(h.getLevel(), h.absolutePos(new BlockPos(2, 1, 2))) >= 0,
                "the creatures round the vault never loaded")).thenExecute(() -> guardedVault(h)).thenSucceed();
    }

    private static void guardedVault(GameTestHelper h) {
        var l = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModEnchanting.GUARDED_VAULT.get());
        BlockPos abs = h.absolutePos(at);
        for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity.guardArea(abs),
                io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity::isGuard)) e.discard();
        var shulker = h.spawn(net.minecraft.world.entity.EntityType.SHULKER, new BlockPos(0, 1, 0));
        shulker.setPersistenceRequired();
        ServerPlayer p = survivor(h);
        try {
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(p, abs, Direction.UP);
            h.assertTrue(l.getBlockState(abs).getValue(io.github.rowena151.endoverhaul.block.GuardedVaultBlock.SEALED), "it opened with its guard alive");
            shulker.kill();
            AABB around = new AABB(abs).inflate(3);
            for (var e : l.getEntitiesOfClass(ItemEntity.class, around)) e.discard();
            use(p, abs, Direction.UP);
            h.assertFalse(l.getBlockState(abs).getValue(io.github.rowena151.endoverhaul.block.GuardedVaultBlock.SEALED), "the chains held with its guard dead");
            h.assertFalse(l.getEntitiesOfClass(ItemEntity.class, around).isEmpty(), "the opened vault gave nothing");
            for (var e : l.getEntitiesOfClass(ItemEntity.class, around)) e.discard();
        } finally {
            done(h, p);
        }
    }

    // ---- the void (docs/08) ----

    /** A Bottle of Void Tears drunk takes the drinker to their spawn point (a panic escape) and leaves a glass bottle. */
    @GameTest(template = "empty5", batch = "systems_tears_bottle", timeoutTicks = 40)
    public static void aBottleOfVoidTearsTakesYouToYourSpawnPoint(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = survivor(h);
        BlockPos home = h.absolutePos(new BlockPos(2, 1, 2));
        p.setRespawnPosition(h.getLevel().dimension(), home, 0.0F, true, false);
        Vec3 away = h.absoluteVec(new Vec3(2.5, 1, 2.5)).add(24, 0, 0);
        p.teleportTo(away.x, away.y, away.z);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.VOID_TEARS_BOTTLE.get()));
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.isUsingItem() && p.getUseItem().is(ModItems.VOID_TEARS_BOTTLE.get()), "the bottle was not raised to drink");
        // The drink's end (a mock player does not tick its use down).
        ItemStack rest = p.getUseItem().finishUsingItem(h.getLevel(), p);
        p.stopUsingItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, rest);
        h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "drinking left " + p.getMainHandItem());
        h.succeedWhen(() -> {
            h.assertTrue(p.blockPosition().closerThan(home, 2.0), "the drinker is at " + p.blockPosition() + ", not at their spawn point " + home);
            done(h, p);
        });
    }

    /** Drunk in the saddle it works too: within one dimension the mount used to pull its rider straight back. */
    @GameTest(template = "empty5", batch = "systems_tears_bottle", timeoutTicks = 40)
    public static void aBottleOfVoidTearsTakesARiderOutOfTheSaddle(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = survivor(h);
        BlockPos home = h.absolutePos(new BlockPos(0, 1, 0));
        p.setRespawnPosition(h.getLevel().dimension(), home, 0.0F, true, false);
        var pig = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(4, 1, 4));
        h.assertTrue(p.startRiding(pig, true), "could not mount");
        ModItems.VOID_TEARS_BOTTLE.get().getDefaultInstance().finishUsingItem(h.getLevel(), p);
        h.runAfterDelay(10, () -> {
            h.assertTrue(!p.isPassenger() && p.blockPosition().closerThan(home, 2.0), "the rider is at " + p.blockPosition() + ", not at their spawn point " + home);
            done(h, p);
            h.succeed();
        });
    }

    /** The Phase potion leaves the mount behind, without its rider on it. */
    @GameTest(template = "empty5", batch = "systems_tears_bottle", timeoutTicks = 200)
    public static void aPhasePotionLeavesTheMountBehind(GameTestHelper h) {
        ServerPlayer p = survivor(h);
        h.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        var pig = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(2, 1, 2));
        h.assertTrue(p.startRiding(pig, true), "could not mount");
        h.assertTrue(io.github.rowena151.endoverhaul.effect.DimensionalPhaseEffect.shift(h.getLevel(), p, 1, 1.0), "the potion fizzled");
        h.succeedWhen(() -> {
            h.assertTrue(p.level().dimension() == net.minecraft.world.level.Level.END, "still in " + p.level().dimension().location());
            h.assertTrue(!p.isPassenger() && pig.getPassengers().isEmpty(), "still in the saddle");
            done(h, p);
        });
    }

    /** Nobody comes home into a lava lake: they come down beside it. */
    @GameTest(template = "empty5", batch = "systems_tears_bottle")
    public static void anArrivalComesDownBesideLava(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(BlockPos.ZERO).offset(3000, 0, 3000);
        BlockPos ground = io.github.rowena151.endoverhaul.travel.PositionalTravel.landing(level, at.getX(), at.getZ()).below();
        for (BlockPos q : BlockPos.betweenClosed(ground.offset(-3, 0, -3), ground.offset(3, 0, 3))) level.setBlock(q, Blocks.LAVA.defaultBlockState(), 2);
        BlockPos land = io.github.rowena151.endoverhaul.travel.PositionalTravel.landing(level, at.getX(), at.getZ());
        h.assertTrue(land.getY() == ground.getY() + 1 && Math.max(Math.abs(land.getX() - at.getX()), Math.abs(land.getZ() - at.getZ())) == 4, "came down at " + land + ", the lava's middle is " + ground);
        for (BlockPos q : BlockPos.betweenClosed(ground.offset(-3, 0, -3), ground.offset(3, 0, 3))) level.setBlock(q, Blocks.POWDER_SNOW.defaultBlockState(), 2);
        land = io.github.rowena151.endoverhaul.travel.PositionalTravel.landing(level, at.getX(), at.getZ());
        h.assertTrue(Math.max(Math.abs(land.getX() - at.getX()), Math.abs(land.getZ() - at.getZ())) == 4, "came down in powder snow at " + land);
        h.succeed();
    }
}
