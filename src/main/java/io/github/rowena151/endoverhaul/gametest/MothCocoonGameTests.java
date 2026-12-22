package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.city.EndCities;
import io.github.rowena151.endoverhaul.config.CocoonConfig;
import io.github.rowena151.endoverhaul.moth.MothCocoonBlock;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Moth Cocoon (Rowen 2026-12-22): a fed Chorus Moth turns into an Elytra; an End Ship's hangs in an open one. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class MothCocoonGameTests {
    private MothCocoonGameTests() {}

    private static final BlockPos AT = new BlockPos(2, 3, 2), WALL = new BlockPos(2, 3, 3);

    private static BlockState cocoon(int stage) {
        return ModUnder.MOTH_COCOON.get().defaultBlockState().setValue(MothCocoonBlock.STAGE, stage); // faces north: its wall to the south
    }

    private static void hang(GameTestHelper h, BlockState s) {
        h.setBlock(WALL, Blocks.END_STONE);
        h.setBlock(AT, s);
    }

    private static List<ChorusMoth> moths(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ChorusMoth.class, new AABB(h.absolutePos(AT)).inflate(3));
    }

    @GameTest(template = "empty5")
    public static void aMothTakesOneMealAtATimeAndIsFull(GameTestHelper h) {
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 2.5, 2.5));
        m.setNoAi(true);
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHORUS_FRUIT, 4));
        m.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(m.meals() == 0 && p.getMainHandItem().getCount() == 4, "it ate plain Chorus Fruit");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STABILISED_CHORUS_FRUIT.get(), 4));
        m.interact(p, InteractionHand.MAIN_HAND);
        m.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(m.meals() == 1 && p.getMainHandItem().getCount() == 3, "fed twice at once: " + m.meals() + " meals, " + p.getMainHandItem().getCount() + " left");
        h.assertTrue(m.isPersistenceRequired() && !m.huntable(), "a fed moth may despawn or be hunted");
        h.runAfterDelay(CocoonConfig.mealRest() + 1, () -> {
            m.interact(p, InteractionHand.MAIN_HAND);
            h.assertTrue(m.meals() == 2, "it took no second meal after its rest");
            m.setMeals(CocoonConfig.meals());
            h.assertTrue(m.full(), "it is not full after all its meals");
            m.interact(p, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getMainHandItem().getCount() == 2, "a full moth ate more");
            var tag = new net.minecraft.nbt.CompoundTag();
            m.saveWithoutId(tag);
            ChorusMoth back = ModPrey.CHORUS_MOTH.get().create(h.getLevel());
            back.load(tag);
            h.assertTrue(back.full(), "its meals were lost on reload");
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 700)
    public static void aFullMothHangsItselfOnAWall(GameTestHelper h) {
        for (int y = 1; y <= 4; y++) for (int x = 0; x < 5; x++) h.setBlock(new BlockPos(x, y, 4), Blocks.END_STONE);
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 2.5, 1.5));
        m.setMeals(CocoonConfig.meals());
        m.setPersistenceRequired();
        h.succeedWhen(() -> {
            h.assertFalse(m.isAlive(), "the moth still flies");
            boolean hung = false;
            for (BlockPos p : BlockPos.betweenClosed(h.absolutePos(new BlockPos(-2, 0, -2)), h.absolutePos(new BlockPos(7, 6, 7)))) {
                BlockState s = h.getLevel().getBlockState(p);
                if (s.is(ModUnder.MOTH_COCOON.get()) && s.getValue(MothCocoonBlock.STAGE) == 0 && s.canSurvive(h.getLevel(), p)) hung = true;
            }
            h.assertTrue(hung, "no cocoon on a wall");
        });
    }

    /** A light in the hand draws moths, but a full one has a cocoon to spin. */
    @GameTest(template = "empty5", timeoutTicks = 700)
    public static void aFullMothCocoonsBesideAHeldLight(GameTestHelper h) {
        for (int y = 1; y <= 4; y++) for (int x = 0; x < 5; x++) h.setBlock(new BlockPos(x, y, 4), Blocks.END_STONE);
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(h.absoluteVec(new Vec3(2.5, 1, 1.5)));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        ChorusMoth m = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(2.5, 2.5, 2.5));
        m.setPersistenceRequired();
        h.runAfterDelay(60, () -> { // time enough to start circling the light
            m.setMeals(CocoonConfig.meals());
            h.succeedWhen(() -> {
                h.assertFalse(m.isAlive(), "the moth still circles the light");
                p.discard();
            });
        });
    }

    @GameTest(template = "empty5")
    public static void aFedMothStaysOutOfARoostAndTwoCocoonsDontShareASpot(GameTestHelper h) {
        var level = h.getLevel();
        ChorusMoth a = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(1.5, 2.5, 1.5)), b = h.spawn(ModPrey.CHORUS_MOTH.get(), new Vec3(3.5, 2.5, 1.5));
        a.setNoAi(true);
        b.setNoAi(true);
        a.setMeals(CocoonConfig.meals());
        b.setMeals(CocoonConfig.meals());
        BlockPos roost = new BlockPos(2, 4, 1);
        h.setBlock(roost, ModUnder.MOTH_ROOST.get());
        h.assertFalse(io.github.rowena151.endoverhaul.under.MothRoostBlock.enter(level, h.absolutePos(roost), a), "a cocoon moth went into the roost with its meals");
        h.setBlock(WALL, Blocks.END_STONE);
        a.cocoon(level, h.absolutePos(AT), Direction.NORTH);
        b.cocoon(level, h.absolutePos(AT), Direction.NORTH);
        h.assertTrue(a.isRemoved() && !b.isRemoved(), "the second moth was lost on the first one's cocoon");
        b.discard();
        h.succeed();
    }

    /** Decay works a chunk at a time: the wall of a cocoon just over the border is spared too. */
    @GameTest(template = "empty5")
    public static void decaySparesACocoonsWallInTheNextChunk(GameTestHelper h) {
        hang(h, cocoon(MothCocoonBlock.OPEN));
        BlockPos wall = h.absolutePos(WALL);
        h.assertTrue(io.github.rowena151.endoverhaul.city.CityRuntimeDecay.held(h.getLevel(), new BoundingBox(wall)).contains(wall), "the wall is not held from the slice beside its cocoon");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void itGrowsToOpenAndGivesOneElytraToAHand(GameTestHelper h) {
        hang(h, cocoon(0));
        BlockPos abs = h.absolutePos(AT);
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        for (int s = 0; s < MothCocoonBlock.OPEN; s++) {
            h.assertTrue(h.getBlockState(AT).useWithoutItem(h.getLevel(), p, hit) == InteractionResult.PASS, "stage " + s + " could be taken");
            MothCocoonBlock.grow(h.getLevel(), abs, h.getBlockState(AT));
        }
        h.assertTrue(h.getBlockState(AT).getValue(MothCocoonBlock.STAGE) == MothCocoonBlock.OPEN, "it did not open");
        h.assertFalse(h.getBlockState(AT).isRandomlyTicking(), "an open one still ticks");
        h.getBlockState(AT).useWithoutItem(h.getLevel(), p, hit);
        h.assertBlockNotPresent(ModUnder.MOTH_COCOON.get(), AT);
        h.assertTrue(p.getInventory().countItem(Items.ELYTRA) == 1, "not one Elytra in hand: " + p.getInventory().countItem(Items.ELYTRA));
        for (ItemStack w : p.getInventory().items) h.assertFalse(w.is(Items.ELYTRA) && w.isDamaged(), "a grown Elytra is damaged");
        h.succeed();
    }

    /** At growthTicks 36000, three stages take that many ticks on average, and quietSlow times as many where there is no life. */
    @GameTest(template = "empty5")
    public static void itGrowsSlowerWithoutLife(GameTestHelper h) {
        double lit = 3 * 4096 / 3.0 / MothCocoonBlock.chance(true);
        h.assertTrue(Math.abs(lit - CocoonConfig.growthTicks()) < 1, "a living cocoon takes " + lit + " ticks");
        h.assertTrue(Math.abs(MothCocoonBlock.chance(true) / MothCocoonBlock.chance(false) - CocoonConfig.quietSlow()) < 1e-6, "no slower without life");
        h.assertTrue(cocoon(1).setValue(MothCocoonBlock.LIT, true).getLightEmission() == CocoonConfig.glow() && cocoon(1).getLightEmission() == 0, "wrong light");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void brokenEarlyTheMothFliesOffStillFed(GameTestHelper h) {
        hang(h, cocoon(1));
        h.setBlock(WALL, Blocks.AIR); // its wall goes, and it with it
        h.assertBlockNotPresent(ModUnder.MOTH_COCOON.get(), AT);
        h.assertTrue(moths(h).size() == 1 && moths(h).get(0).full(), "no full moth flew off: " + moths(h));
        h.assertItemEntityNotPresent(Items.ELYTRA, AT, 4);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anOpenOneThatFallsDropsItsElytraAndSilkTouchTakesAClosedOne(GameTestHelper h) {
        hang(h, cocoon(MothCocoonBlock.OPEN));
        h.setBlock(WALL, Blocks.AIR);
        h.assertItemEntityCountIs(Items.ELYTRA, AT, 4, 1);
        h.assertTrue(moths(h).isEmpty(), "an open cocoon let a moth out");
        var level = h.getLevel();
        ItemStack silk = new ItemStack(Items.DIAMOND_AXE);
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        var drops = Block.getDrops(cocoon(2), level, h.absolutePos(AT), null, null, silk);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModUnder.MOTH_COCOON_ITEM.get()), "Silk Touch dropped " + drops);
        cocoon(2).spawnAfterBreak(level, h.absolutePos(AT), silk, true);
        h.assertTrue(moths(h).isEmpty(), "Silk Touch let the moth out as well");
        h.succeed();
    }

    /** The ship's marker: a whole Elytra in a Domain City; a wreck's damaged, on a wall patched where it had fallen away. No frame. */
    @GameTest(template = "empty5")
    public static void aShipsElytraHangsInAnOpenCocoonNotAFrame(GameTestHelper h) {
        BlockPos abs = h.absolutePos(AT);
        var level = h.getLevel();
        EndCities.wings(abs, level, new BoundingBox(abs), new StructurePlaceSettings(), true);
        BlockState s = level.getBlockState(abs);
        h.assertTrue(s.is(ModUnder.MOTH_COCOON.get()) && s.getValue(MothCocoonBlock.STAGE) == MothCocoonBlock.OPEN && s.getValue(MothCocoonBlock.FACING) == Direction.SOUTH, "the wreck has " + s);
        h.assertTrue(s.canSurvive(level, abs), "its fallen wall was not patched");
        ItemStack worn = Block.getDrops(s, level, abs, null).get(0);
        double left = 1 - worn.getDamageValue() / (double) worn.getMaxDamage();
        h.assertTrue(worn.is(Items.ELYTRA) && left > 0 && left <= 0.31, "a wreck's Elytra has " + left + " of its durability left");
        EndCities.wings(abs, level, new BoundingBox(abs), new StructurePlaceSettings(), false);
        ItemStack whole = Block.getDrops(level.getBlockState(abs), level, abs, null).get(0);
        h.assertTrue(whole.is(Items.ELYTRA) && !whole.isDamaged(), "a Domain City's Elytra is damaged");
        h.assertTrue(level.getEntitiesOfClass(ItemFrame.class, new AABB(abs).inflate(3)).isEmpty(), "an item frame was hung");
        h.succeed();
    }
}
