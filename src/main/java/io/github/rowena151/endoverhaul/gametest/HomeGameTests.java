package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.HomeConfig;
import io.github.rowena151.endoverhaul.home.LivingLoamBlock;
import io.github.rowena151.endoverhaul.home.VoidAnchorBlock;
import io.github.rowena151.endoverhaul.home.VoidCatch;
import io.github.rowena151.endoverhaul.home.WardLanternBlock;
import io.github.rowena151.endoverhaul.home.Wards;
import io.github.rowena151.endoverhaul.registry.ModHome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The home blocks (docs/08): the Void Anchor's catch, the Ward Lantern's ward, Living Loam's spread and its crops. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class HomeGameTests {
    private static final BlockPos MID = new BlockPos(2, 1, 2);

    private static void floor(GameTestHelper h, net.minecraft.world.level.block.Block of) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), of);
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    private static void use(GameTestHelper h, ServerPlayer p, BlockPos at) {
        BlockPos a = h.absolutePos(at);
        p.gameMode.useItemOn(p, h.getLevel(), p.getItemInHand(InteractionHand.MAIN_HAND), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(a), Direction.UP, a, false));
    }

    @GameTest(template = "empty5", batch = "home")
    public static void aVoidAnchorHoldsFourPearlsAndGivesThemBack(GameTestHelper h) {
        floor(h, Blocks.STONE);
        h.setBlock(MID, ModHome.VOID_ANCHOR.get());
        ServerPlayer p = player(h);
        p.moveTo(h.absoluteVec(new Vec3(0.5, 1, 0.5)));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ENDER_PEARL, 6));
        for (int i = 0; i < 6; i++) use(h, p, MID);
        h.assertTrue(h.getBlockState(MID).getValue(VoidAnchorBlock.PEARLS) == 4, "it does not hold four pearls");
        h.assertTrue(p.getMainHandItem().getCount() == 2, "a full anchor took or threw a pearl: " + p.getMainHandItem());
        h.assertTrue(h.getBlockState(MID).getAnalogOutputSignal(h.getLevel(), h.absolutePos(MID)) == 15, "a full anchor's comparator signal is not 15");
        h.getLevel().destroyBlock(h.absolutePos(MID), true);
        h.assertItemEntityCountIs(Items.ENDER_PEARL, MID, 2, 4);
        h.assertItemEntityCountIs(ModHome.VOID_ANCHOR_ITEM.get(), MID, 2, 1);
        p.getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "home")
    public static void aPushedVoidAnchorKeepsItsPearlsAndDropsNone(GameTestHelper h) {
        floor(h, Blocks.STONE);
        h.setBlock(MID, ModHome.VOID_ANCHOR.get().defaultBlockState().setValue(VoidAnchorBlock.PEARLS, 4));
        h.setBlock(MID.west(), Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, Direction.EAST));
        h.setBlock(MID.west(2), Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(10, () -> {
            BlockState s = h.getBlockState(MID.east());
            h.assertTrue(s.is(ModHome.VOID_ANCHOR.get()) && s.getValue(VoidAnchorBlock.PEARLS) == 4, "the pushed anchor is " + s);
            h.assertItemEntityNotPresent(Items.ENDER_PEARL, MID, 4);
            h.setBlock(MID.east(), Blocks.AIR);
            h.killAllEntities();
            h.succeed();
        });
    }

    /** Whatever block can stand on End Stone and lets loam under it can stand on the loam too. */
    @GameTest(template = "empty5", batch = "home")
    public static void livingLoamKillsNothingItGoesUnder(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(MID);
        StringBuilder bad = new StringBuilder();
        for (var b : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            BlockState s = b.defaultBlockState();
            if (s.isFaceSturdy(level, at, Direction.DOWN) || !s.getFluidState().isEmpty()) continue;
            h.setBlock(MID.below(), Blocks.END_STONE);
            if (!s.canSurvive(level, at)) continue;
            h.setBlock(MID.below(), ModHome.LIVING_LOAM.get());
            if (!s.canSurvive(level, at)) bad.append(' ').append(b);
        }
        h.assertTrue(bad.isEmpty(), "loam under these destroys them:" + bad);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "home")
    public static void aVoidAnchorCatchesOnlyAFallNobodyChose(GameTestHelper h) {
        floor(h, Blocks.STONE);
        BlockState one = ModHome.VOID_ANCHOR.get().defaultBlockState().setValue(VoidAnchorBlock.PEARLS, 1);
        // The test world's floor is far down only in the air: the anchor stands on a pillar's top and the player falls beside it.
        BlockPos top = MID.above(30);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 30, z), Blocks.STONE);
        h.setBlock(top, one);
        ServerPlayer p = player(h);
        Vec3 low = h.absoluteVec(new Vec3(2.5, 8, 2.5));
        try {
            p.moveTo(low);
            p.setOnGround(false);
            p.fallDistance = HomeConfig.anchorMinFall() - 1;
            h.assertFalse(VoidCatch.tryCatch(p), "it caught a short fall");
            p.fallDistance = HomeConfig.anchorMinFall() + 5;
            p.setShiftKeyDown(true);
            h.assertFalse(VoidCatch.tryCatch(p), "it caught someone who sneaks");
            p.setShiftKeyDown(false);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100));
            h.assertFalse(VoidCatch.tryCatch(p), "it caught someone falling slowly");
            p.removeAllEffects();
            p.startFallFlying();
            h.assertFalse(VoidCatch.tryCatch(p), "it caught someone gliding");
            p.stopFallFlying();
            p.moveTo(low.add(0, 20, 0));
            h.assertFalse(VoidCatch.tryCatch(p), "it caught someone hardly below it");
            p.moveTo(low);
            h.setBlock(top, one.setValue(VoidAnchorBlock.PEARLS, 0));
            h.assertFalse(VoidCatch.tryCatch(p), "an empty anchor caught someone");
            h.setBlock(top, one);
            h.assertTrue(VoidCatch.tryCatch(p), "it did not catch a fall");
            h.assertTrue(p.position().distanceTo(Vec3.atBottomCenterOf(h.absolutePos(top))) < 3 && p.fallDistance == 0, "it set the player down at " + p.position());
            h.assertTrue(h.getLevel().noCollision(p), "it set the player down in a block");
            h.assertTrue(h.getBlockState(top).getValue(VoidAnchorBlock.PEARLS) == 0, "the catch cost no pearl");
        } finally {
            h.setBlock(top, Blocks.AIR);
            p.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    private static boolean refused(GameTestHelper h, EntityType<? extends Mob> type, BlockPos at, MobSpawnType why) {
        ServerLevel level = h.getLevel();
        Mob m = type.create(level);
        m.moveTo(Vec3.atBottomCenterOf(at));
        boolean no = NeoForge.EVENT_BUS.post(new MobSpawnEvent.PositionCheck(m, level, why, null)).getResult() == MobSpawnEvent.PositionCheck.Result.FAIL;
        m.discard();
        return no;
    }

    @GameTest(template = "empty5", batch = "home")
    public static void aLitWardLanternKeepsHostileSpawnsAway(GameTestHelper h) {
        floor(h, Blocks.STONE);
        h.setBlock(MID, ModHome.WARD_LANTERN.get());
        BlockPos at = h.absolutePos(MID), near = at.offset(10, 3, 10), far = at.offset(HomeConfig.wardRadius() + 2, 0, 0);
        try {
            h.assertTrue(refused(h, EntityType.ENDERMAN, near, MobSpawnType.NATURAL), "an Enderman may spawn by the lantern");
            h.assertTrue(refused(h, io.github.rowena151.endoverhaul.registry.ModCaves.SEAM_CRAWLER.get(), near, MobSpawnType.NATURAL), "a Seam Crawler may spawn by the lantern");
            h.assertFalse(refused(h, EntityType.ENDERMAN, near, MobSpawnType.SPAWNER), "the lantern stops spawners");
            h.assertFalse(refused(h, EntityType.COW, near, MobSpawnType.NATURAL), "the lantern keeps cows away");
            h.assertTrue(io.github.rowena151.endoverhaul.mite.Endermites.residue(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1)), 1.0) == null, "a gate leaves a mite by the lantern");
            h.assertFalse(Wards.warded(h.getLevel(), far), "the ward reaches past its radius");
            h.setBlock(MID.east(), Blocks.REDSTONE_BLOCK);
            h.assertFalse(WardLanternBlock.lit(h.getBlockState(MID)), "a signal did not put the lantern out");
            h.assertFalse(Wards.warded(h.getLevel(), near), "a lantern that is out still wards");
            h.setBlock(MID.east(), Blocks.AIR);
            h.assertTrue(Wards.warded(h.getLevel(), near), "the ward did not come back");
        } finally {
            h.setBlock(MID.east(), Blocks.AIR);
            h.setBlock(MID, Blocks.AIR);
        }
        h.succeed();
    }

    /** With the Amendments mod a lantern hung on a wall is that mod's block; it wards all the same. Without it there is nothing to check. */
    @GameTest(template = "empty5", batch = "home")
    public static void aWardLanternOnAWallWardsWithAmendments(GameTestHelper h) {
        var hung = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(Wards.ON_WALL).orElse(null);
        h.assertTrue(hung != null || !net.neoforged.fml.ModList.get().isLoaded("amendments"), "Amendments no longer hangs a Ward Lantern as " + Wards.ON_WALL);
        if (hung == null) {
            h.succeed();
            return;
        }
        floor(h, Blocks.STONE);
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) h.setBlock(MID.relative(d), Blocks.STONE);
        h.setBlock(MID, hung);
        BlockPos near = h.absolutePos(MID).offset(10, 3, 10);
        try {
            h.assertTrue(refused(h, EntityType.ENDERMAN, near, MobSpawnType.NATURAL), "an Enderman may spawn by a lantern on a wall");
            h.setBlock(MID.east(), Blocks.REDSTONE_BLOCK);
            h.assertFalse(Wards.warded(h.getLevel(), near), "a signal did not stop a lantern on a wall");
        } finally {
            h.setBlock(MID, Blocks.AIR);
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) h.setBlock(MID.relative(d), Blocks.AIR);
        }
        h.succeed();
    }

    /**
     * One block with a reach of three on a wide End Stone floor: it spreads, never more than three steps, and not under a wall.
     * How big one patch gets is luck (a step may use up two of its reach), so the size is checked over eight, on fixed rolls.
     */
    @GameTest(template = "empty5", batch = "home")
    public static void livingLoamSpreadsOnlySoFar(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(2, 20, 2));
        level.setBlockAndUpdate(o.offset(1, 1, 0), Blocks.STONE.defaultBlockState());
        BlockState loam = ModHome.LIVING_LOAM.get().defaultBlockState();
        int patches = 8, all = 0;
        try {
            for (int patch = 0; patch < patches; patch++) {
                RandomSource random = RandomSource.create(patch);
                for (BlockPos q : BlockPos.betweenClosed(o.offset(-7, 0, -7), o.offset(7, 0, 7))) level.setBlockAndUpdate(q, Blocks.END_STONE.defaultBlockState());
                level.setBlockAndUpdate(o, loam.setValue(LivingLoamBlock.SPREAD, 3));
                for (int i = 0; i < 4000; i++) {
                    BlockPos q = o.offset(random.nextInt(15) - 7, 0, random.nextInt(15) - 7);
                    level.getBlockState(q).randomTick(level, q, random);
                }
                int n = 0;
                for (BlockPos q : BlockPos.betweenClosed(o.offset(-7, 0, -7), o.offset(7, 0, 7))) {
                    if (!level.getBlockState(q).is(loam.getBlock())) continue;
                    n++;
                    h.assertTrue(q.distManhattan(o) <= 3, "the loam went " + q.distManhattan(o) + " steps");
                }
                h.assertTrue(n > 1, "patch " + patch + " never spread");
                h.assertTrue(level.getBlockState(o.offset(1, 0, 0)).is(Blocks.END_STONE), "the loam went under a wall");
                all += n;
            }
            h.assertTrue(all > 6 * patches, "the loam hardly spread: " + all + " blocks in " + patches + " patches");
        } finally {
            for (BlockPos q : BlockPos.betweenClosed(o.offset(-7, 0, -7), o.offset(7, 1, 7))) level.setBlockAndUpdate(q, Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "home")
    public static void cropsAndSaplingsLiveOnLivingLoam(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        floor(h, ModHome.LIVING_LOAM.get());
        h.setBlock(new BlockPos(0, 0, 0), Blocks.DIRT);
        h.setBlock(new BlockPos(4, 1, 4), Blocks.GLOWSTONE);
        BlockPos at = h.absolutePos(MID);
        for (var b : new net.minecraft.world.level.block.Block[] {Blocks.WHEAT, Blocks.CARROTS, Blocks.PUMPKIN_STEM, Blocks.OAK_SAPLING, Blocks.POPPY, Blocks.CHORUS_FLOWER, Blocks.CHORUS_PLANT})
            h.assertTrue(b.defaultBlockState().canSurvive(level, at), b + " can't live on Living Loam");
        h.assertFalse(Blocks.WHEAT.defaultBlockState().canSurvive(level, h.absolutePos(new BlockPos(0, 1, 0))), "wheat lives on plain dirt");
        h.assertFalse(ModHome.LIVING_LOAM.get().defaultBlockState().is(BlockTags.ENDERMAN_HOLDABLE), "an Enderman may carry the garden off");
        ServerPlayer p = player(h);
        p.moveTo(h.absoluteVec(new Vec3(0.5, 1, 0.5)));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS));
        use(h, p, MID.below());
        p.getServer().getPlayerList().remove(p);
        h.assertBlockPresent(Blocks.WHEAT, MID);
        h.runAfterDelay(5, () -> { // the light has settled
            for (int i = 0; i < 3000; i++) {
                BlockState s = level.getBlockState(at);
                if (s.is(Blocks.WHEAT)) s.randomTick(level, at, level.random);
            }
            h.assertTrue(h.getBlockState(MID).is(Blocks.WHEAT) && h.getBlockState(MID).getValue(CropBlock.AGE) == 7, "wheat did not ripen: " + h.getBlockState(MID));
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "home")
    public static void boneMealHurriesLivingLoam(GameTestHelper h) {
        floor(h, Blocks.END_STONE);
        ServerPlayer p = player(h);
        p.moveTo(h.absoluteVec(new Vec3(0.5, 1, 0.5)));
        // Placed by hand it has its whole reach.
        h.setBlock(MID.below(), Blocks.AIR);
        h.setBlock(MID.below(2), Blocks.STONE);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModHome.LIVING_LOAM_ITEM.get()));
        BlockPos under = h.absolutePos(MID.below(2));
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(under).add(0, 0.5, 0), Direction.UP, under, false));
        h.assertTrue(h.getBlockState(MID.below()).is(ModHome.LIVING_LOAM.get()) && h.getBlockState(MID.below()).getValue(LivingLoamBlock.SPREAD) == HomeConfig.loamReach(),
                "a placed Living Loam lacks its reach: " + h.getBlockState(MID.below()));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 4));
        use(h, p, MID.below());
        p.getServer().getPlayerList().remove(p);
        int n = 0;
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) if (h.getBlockState(new BlockPos(x, 0, z)).is(ModHome.LIVING_LOAM.get())) n++;
        h.assertTrue(n >= 4, "bone meal made only " + n + " blocks of loam");
        h.assertTrue(p.getMainHandItem().getCount() == 3, "the bone meal was not used");
        floor(h, ModHome.LIVING_LOAM.get());
        h.setBlock(MID.below(), ModHome.LIVING_LOAM.get().defaultBlockState().setValue(LivingLoamBlock.SPREAD, 6));
        h.assertFalse(ModHome.LIVING_LOAM.get().isValidBonemealTarget(h.getLevel(), h.absolutePos(MID.below()), h.getBlockState(MID.below())), "a finished patch takes bone meal");
        h.succeed();
    }
}
