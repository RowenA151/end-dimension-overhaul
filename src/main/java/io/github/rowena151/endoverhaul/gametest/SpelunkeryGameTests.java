package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Spelunkery (optional, data only): its chisel and blast miner leave the End's set pieces alone, its grindstone polishes
 * Void Slate and wears End Stone smooth, its salt burns Tear Cubes and Shellless, a Breath Gel glowstick, and Tear
 * Cubes don't eat its slime foods. Every test passes with and without Spelunkery (run with -PwithSpelunkery).
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class SpelunkeryGameTests {
    private SpelunkeryGameTests() {}

    private static boolean loaded() {
        return ModList.get().isLoaded("spelunkery");
    }

    /**
     * A fake player, not a mock one: Moonlight (Spelunkery's library) sends its own payloads to every player that joins
     * and crashes the server on a game-test mock player, which has no mod channels. A fake player never joins.
     */
    private static net.neoforged.neoforge.common.util.FakePlayer player(GameTestHelper h) {
        var p = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        p.getInventory().clearContent();
        return p;
    }

    private static TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("spelunkery", path));
    }

    @GameTest(template = "empty5", batch = "compat")
    public static void setPiecesAreChiselAndBlastMinerImmune(GameTestHelper h) {
        var chisel = blockTag("chisel_immune");
        var blast = blockTag("blast_miner_immune");
        for (String id : new String[] {"rift_gate", "threshold_frame", "lattice_portal", "void_well", "guarded_vault"}) {
            var state = BuiltInRegistries.BLOCK.get(EndOverhaul.id(id)).defaultBlockState();
            h.assertTrue(state.is(chisel), id + " is not chisel_immune");
            h.assertTrue(state.is(blast), id + " is not blast_miner_immune");
        }
        h.assertTrue(BuiltInRegistries.BLOCK.get(EndOverhaul.id("brewer_cage")).defaultBlockState().is(chisel), "brewer_cage is chiselable");
        h.assertTrue(BuiltInRegistries.BLOCK.get(EndOverhaul.id("dragon_heart")).defaultBlockState().is(blast), "dragon_heart is blast-minable");
        h.assertTrue(ModGround.VOID_SLATE.get().defaultBlockState().is(blockTag("base_stone_end")), "void_slate is not base_stone_end");
        h.assertTrue(io.github.rowena151.endoverhaul.registry.ModHoard.STEEPED_END_STONE.get().defaultBlockState().is(blockTag("base_stone_end")),
                "steeped_end_stone is not base_stone_end");
        h.assertTrue(ModTearPond.TEAR_CUBE.get().is(TagKey.create(Registries.ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath("spelunkery", "hurt_by_salt"))), "tear_cube is not hurt_by_salt");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "compat")
    public static void glowstickRecipeAndPolishingTablesLoadOnlyWithSpelunkery(GameTestHelper h) {
        boolean sp = loaded();
        var recipe = EndOverhaul.id("compat/spelunkery/glowstick_from_breath_gel");
        h.assertTrue(h.getLevel().getRecipeManager().byKey(recipe).isPresent() == sp, recipe + (sp ? " didn't load with" : " loaded without") + " Spelunkery");
        var key = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("spelunkery", "gameplay/grindstone_polishing/void_slate"));
        boolean table = h.getLevel().getServer().reloadableRegistries().lookup().lookup(Registries.LOOT_TABLE)
                .flatMap(l -> l.get(key)).isPresent();
        h.assertTrue(table == sp, "void_slate polishing table " + (sp ? "missing with" : "present without") + " Spelunkery");
        h.succeed();
    }

    /** With Spelunkery, Void Slate used on a grindstone comes back polished, End Stone worn, End Cobblestone smoothed to End Stone. */
    @GameTest(template = "empty5", batch = "compat")
    public static void grindstonePolishesTheEndsStones(GameTestHelper h) {
        if (!loaded()) {
            h.succeed();
            return;
        }
        BlockPos rel = new BlockPos(2, 1, 2);
        h.setBlock(rel, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR));
        BlockPos abs = h.absolutePos(rel);
        var p = player(h);
        for (var pair : new ItemStack[][] {
                {new ItemStack(ModGround.VOID_SLATE.get()), new ItemStack(BuiltInRegistries.ITEM.get(EndOverhaul.id("polished_void_slate")))},
                {new ItemStack(Items.END_STONE), new ItemStack(BuiltInRegistries.ITEM.get(EndOverhaul.id("worn_end_stone")))},
                {new ItemStack(BuiltInRegistries.ITEM.get(EndOverhaul.id("end_cobblestone"))), new ItemStack(Items.END_STONE)}}) {
            p.setItemInHand(InteractionHand.MAIN_HAND, pair[0].copy());
            p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
            h.assertTrue(p.getInventory().contains(pair[1]), pair[0].getItem() + " on a grindstone didn't give " + pair[1].getItem());
        }
        p.getInventory().clearContent();
        h.succeed();
    }

    /** With Spelunkery, a Tear Cube standing in a salt line is burned by it. */
    @GameTest(template = "empty5", batch = "compat", timeoutTicks = 100)
    public static void saltBurnsTearCubes(GameTestHelper h) {
        if (!loaded()) {
            h.succeed();
            return;
        }
        BlockPos rel = new BlockPos(2, 1, 2);
        h.setBlock(rel.below(), Blocks.STONE);
        h.setBlock(rel, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("spelunkery", "salt")));
        TearCube cube = h.spawn(ModTearPond.TEAR_CUBE.get(), rel);
        cube.setSize(1, true);
        cube.setPersistenceRequired();
        float full = cube.getHealth();
        h.succeedWhen(() -> h.assertTrue(cube.getHealth() < full || !cube.isAlive(), "the salt didn't burn the Tear Cube"));
    }

    /** Spelunkery lets slimes eat its slime foods; a Tear Cube is a Slime in code but eats nothing (with or without it). */
    @GameTest(template = "empty5", batch = "compat")
    public static void tearCubesDontEatSlimeFoods(GameTestHelper h) {
        TearCube cube = h.spawn(ModTearPond.TEAR_CUBE.get(), new BlockPos(2, 1, 2));
        cube.setPersistenceRequired();
        var p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEETROOT, 4));
        InteractionResult r = cube.mobInteract(p, InteractionHand.MAIN_HAND);
        h.assertTrue(!r.consumesAction(), "the Tear Cube took the beetroot: " + r);
        h.assertTrue(p.getMainHandItem().getCount() == 4, "the beetroot was eaten");
        h.assertTrue(!cube.canPickUpLoot(), "the Tear Cube picks up dropped food");
        p.getInventory().clearContent();
        h.succeed();
    }
}
