package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidTendrilBlock;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.worldgen.KelpFloor;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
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

    /** Runners and young kelp (Dec 23): joined face to face, whole inside their chunk, every tendril held, and a runner one can walk under. */
    @GameTest(template = "empty27")
    public static void kelpOnTheFloorHoldsTogether(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos mid = h.absolutePos(new BlockPos(13, 43, 13)); // over the plots: the chunk may reach a little past this one
        int x0 = mid.getX() >> 4 << 4, z0 = mid.getZ() >> 4 << 4, y0 = mid.getY();
        BlockPos lo = new BlockPos(x0, y0, z0), hi = new BlockPos(x0 + 15, y0 + 9, z0 + 15);
        int runners = 0, arches = 0;
        for (int k = 0; k < 40; k++) {
            for (BlockPos p : BlockPos.betweenClosed(lo, hi)) level.setBlock(p, (p.getY() == y0 ? Blocks.END_STONE : Blocks.AIR).defaultBlockState(), 2);
            boolean runner = k % 2 == 0, arch = false;
            BlockPos foot = runner ? lo.offset(2, 0, 2) : lo.offset(k % 16, 0, k * 7 % 16);
            int n = runner ? KelpFloor.runner(level, foot, Math.PI / 4 + (k - 20) * 0.03, k) : KelpFloor.young(level, foot, k, k);
            if (runner && n > 0) runners++;
            Set<BlockPos> mat = new HashSet<>();
            for (BlockPos p : BlockPos.betweenClosed(lo, hi)) {
                BlockState s = level.getBlockState(p);
                if (s.is(ModWorldgen.VOID_TENDRIL.get())) h.assertTrue(s.canSurvive(level, p), "a tendril hangs from nothing at " + p + ", roll " + k);
                if (!s.is(ModWorldgen.TENDRIL_MAT.get())) continue;
                mat.add(p.immutable());
                arch |= p.getY() >= y0 + 4 && !level.getBlockState(p.below()).isSolid() && !level.getBlockState(p.below(2)).isSolid() && !level.getBlockState(p.below(3)).isSolid();
            }
            if (runner && arch) arches++;
            ArrayDeque<BlockPos> todo = new ArrayDeque<>(mat.stream().limit(1).toList());
            Set<BlockPos> joined = new HashSet<>(todo);
            while (!todo.isEmpty()) {
                BlockPos at = todo.poll();
                for (Direction d : Direction.values()) if (mat.contains(at.relative(d)) && joined.add(at.relative(d))) todo.add(at.relative(d));
            }
            h.assertTrue(joined.size() == mat.size() && (runner || mat.size() >= 3), "roll " + k + ": " + joined.size() + " of " + mat.size() + " blocks of kelp hold together");
        }
        for (BlockPos p : BlockPos.betweenClosed(lo, hi)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        h.assertTrue(runners >= 12 && arches == runners, runners + " of 20 runners grew on open ground, " + arches + " to walk under");
        h.succeed();
    }

    /** The few tendrils under ordinary islands (Rowen 2026-12-22) hang from the island's very underside, not a cave's ceiling, and each is held. */
    @GameTest(template = "empty27")
    public static void strayTendrilsHangFromTheUnderside(GameTestHelper h) {
        var level = h.getLevel();
        // every column counts as clear: a test plot can land on a fallen dragon's ground, where none may hang
        // an island with a hollow in it: End Stone at 23 and 26, air between
        for (int x = 8; x < 19; x++)
            for (int z = 8; z < 19; z++) for (int y = 1; y <= 26; y++) h.setBlock(new BlockPos(x, y, z), y == 23 || y == 26 ? Blocks.END_STONE : Blocks.AIR); // the plot's barrier ceiling too
        BlockPos at = h.absolutePos(new BlockPos(13, 0, 13));
        int placed = io.github.rowena151.endoverhaul.worldgen.StrayTendrilsFeature.clump(level, at.getX(), at.getZ(), at.getY(), net.minecraft.util.RandomSource.create(5), (sx, sz) -> true);
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 26, 25, 26)) {
            if (!h.getBlockState(p).is(ModWorldgen.VOID_TENDRIL.get())) continue;
            n++;
            h.assertTrue(p.getY() < 23, "a tendril hangs inside the island at " + p);
            h.assertTrue(h.getBlockState(p).canSurvive(level, h.absolutePos(p)), "a tendril hangs from nothing at " + p);
        }
        h.assertValueEqual(n, placed, "tendrils found");
        h.assertTrue(n >= 3, "only " + n + " tendrils hang under the island");
        // where the underside is another rock, none: the hollow's ceiling above it is no underside
        for (int x = 8; x < 19; x++)
            for (int z = 8; z < 19; z++) for (int y = 1; y <= 25; y++) h.setBlock(new BlockPos(x, y, z), y == 9 ? Blocks.OBSIDIAN : Blocks.AIR);
        h.assertValueEqual(io.github.rowena151.endoverhaul.worldgen.StrayTendrilsFeature.clump(level, at.getX(), at.getZ(), at.getY(), net.minecraft.util.RandomSource.create(5), (sx, sz) -> true), 0,
                "tendrils in a hollow");
        h.succeed();
    }

    /** The forest from above (2026-12-22): a Kelp Crown stands on its End Stone with tendrils off it, inside its reach, and kelp hangs over a rim. */
    @GameTest(template = "empty27")
    public static void kelpCrownsStandAndKelpHangsOverTheRim(GameTestHelper h) {
        var level = h.getLevel();
        for (int x = 0; x < 27; x++)
            for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
        for (int k = 0; k < 4; k++) {
            BlockPos foot = h.absolutePos(new BlockPos(6 + k % 2 * 13, 0, 6 + k / 2 * 13));
            h.assertTrue(io.github.rowena151.endoverhaul.worldgen.KelpCrownFeature.crown(level, 7 + k, foot) > 20, "a Crown did not grow");
        }
        int mat = 0, kelp = 0;
        for (int x = 0; x < 27; x++)
            for (int z = 0; z < 27; z++)
                for (int y = 1; y < 13; y++) { // a Crown is at most 11 high; the plot is not cleared far above that
                    BlockPos p = h.absolutePos(new BlockPos(x, y, z));
                    BlockState s = level.getBlockState(p);
                    if (s.isAir()) continue;
                    boolean in = false;
                    for (int k = 0; k < 4; k++) in |= Math.abs(x - 6 - k % 2 * 13) <= 4 && Math.abs(z - 6 - k / 2 * 13) <= 4;
                    h.assertTrue(in, "a Crown reaches past its four blocks, at " + x + " " + y + " " + z);
                    if (s.is(ModWorldgen.TENDRIL_MAT.get())) mat++;
                    if (s.is(ModWorldgen.VOID_TENDRIL.get())) {
                        kelp++;
                        h.assertTrue(s.canSurvive(level, p), "a tendril hangs from nothing at " + x + " " + y + " " + z);
                    }
                }
        h.assertTrue(mat > 40 && kelp > 20, "four Crowns have " + mat + " mat and " + kelp + " tendrils");
        BlockPos rim = h.absolutePos(new BlockPos(13, 22, 13));
        int n = io.github.rowena151.endoverhaul.worldgen.KelpCrownFeature.over(level, 7, rim, 0);
        h.assertTrue(n >= 1 + io.github.rowena151.endoverhaul.config.KelpBellConfig.fringeMin() && level.getBlockState(rim).is(ModWorldgen.TENDRIL_MAT.get())
                && level.getBlockState(rim.below()).is(ModWorldgen.VOID_TENDRIL.get()), "kelp over the rim laid " + n + " blocks");
        h.assertTrue(io.github.rowena151.endoverhaul.worldgen.KelpCrownFeature.over(level, 7, rim, 1) == 0, "kelp grew into a full spot");
        h.succeed();
    }

    /** Tall kelp (Dec 23): each stands whole, its tendrils all hang from something, and one of them runs from the ground to its crown. */
    @GameTest(template = "empty27")
    public static void tallKelpStandsAndCanBeClimbed(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos foot = h.absolutePos(new BlockPos(8, 0, 11));
        int grown = 0;
        for (int k = 0; k < 12; k++) {
            for (int x = 0; x < 27; x++)
                for (int z = 0; z < 27; z++) for (int y = 0; y < 27; y++) h.setBlock(new BlockPos(x, y, z), y == 0 ? Blocks.END_STONE : Blocks.AIR);
            if (io.github.rowena151.endoverhaul.worldgen.KelpCrownFeature.tower(level, 7, foot, io.github.rowena151.endoverhaul.worldgen.KelpCrownFeature.shape(70 + k)) == 0) continue; // the plot has a ceiling
            grown++;
            int crown = 0, way = 0;
            for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 26, 26, 26)) {
                BlockState s = h.getBlockState(p);
                if (s.is(ModWorldgen.TENDRIL_MAT.get())) crown = Math.max(crown, p.getY());
                if (!s.is(ModWorldgen.VOID_TENDRIL.get())) continue;
                h.assertTrue(s.canSurvive(level, h.absolutePos(p)), "a tendril hangs from nothing at " + p);
                if (p.getY() > 1) continue;
                int y = 1;
                while (h.getBlockState(p.atY(y)).is(ModWorldgen.VOID_TENDRIL.get())) y++;
                way = Math.max(way, y);
            }
            h.assertTrue(crown >= io.github.rowena151.endoverhaul.config.KelpBellConfig.towerMin(), "tall kelp " + k + " is " + crown + " high");
            h.assertTrue(way >= crown - 2, "the way up kelp " + k + " ends at " + way + " under a crown at " + crown);
            h.assertTrue(io.github.rowena151.endoverhaul.worldgen.KelpCrownFeature.tower(level, 7, foot, io.github.rowena151.endoverhaul.worldgen.KelpCrownFeature.shape(70 + k)) == 0, "tall kelp grew into itself");
        }
        h.assertTrue(grown > 6, "only " + grown + " tall kelp grew");
        h.succeed();
    }

    /** In water a tendril also rises from the ground; cut at its foot the whole strand goes and leaves the water, and dry it can't stand. */
    @GameTest(template = "empty5")
    public static void tendrilsRiseUnderWater(GameTestHelper h) {
        for (int y = 1; y <= 4; y++) for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, y, z), x == 2 && z == 2 && y > 1 ? Blocks.WATER : Blocks.END_STONE);
        ServerPlayer p = survivor(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModWorldgen.VOID_TENDRIL_ITEM.get(), 8));
        for (int y = 2; y <= 3; y++) {
            BlockPos on = h.absolutePos(new BlockPos(2, y - 1, 2));
            p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), Direction.UP, on, false));
            h.assertBlockState(new BlockPos(2, y, 2), s -> s.is(ModWorldgen.VOID_TENDRIL.get()) && s.getValue(VoidTendrilBlock.RISING) && s.getFluidState().isSource(), () -> "no rising tendril in the water");
        }
        h.assertFalse(ModWorldgen.VOID_TENDRIL.get().defaultBlockState().setValue(VoidTendrilBlock.RISING, true).canSurvive(h.getLevel(), h.absolutePos(new BlockPos(1, 5, 1))), "a dry tendril stands up");
        BlockPos tip = h.absolutePos(new BlockPos(2, 3, 2));
        ModWorldgen.VOID_TENDRIL.get().pickupBlock(p, h.getLevel(), tip, h.getLevel().getBlockState(tip));
        h.assertBlockNotPresent(ModWorldgen.VOID_TENDRIL.get(), new BlockPos(2, 3, 2));
        h.setBlock(new BlockPos(2, 3, 2), ModWorldgen.VOID_TENDRIL.get().defaultBlockState().setValue(VoidTendrilBlock.RISING, true).setValue(VoidTendrilBlock.WATERLOGGED, true));
        h.getLevel().destroyBlock(h.absolutePos(new BlockPos(2, 2, 2)), false);
        h.assertBlockPresent(Blocks.WATER, new BlockPos(2, 2, 2));
        h.assertBlockPresent(Blocks.WATER, new BlockPos(2, 3, 2));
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
