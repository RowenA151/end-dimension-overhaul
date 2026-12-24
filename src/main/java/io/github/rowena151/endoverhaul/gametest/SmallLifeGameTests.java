package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import io.github.rowena151.endoverhaul.config.SmallLifeConfig;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.mote.MoteSpawner;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.pond.TearFrog;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModFen;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Ticket D (gameplay audit 2026-12-19), small life pulls its weight: the fed Scutter digs up finds, frogs eat small Void
 * Drifters for froglights, a Tear Frog's mite catch, a bottled Tear Cube, Void Froglights luring motes, the Ingestor's wider
 * seeds and the Fen Ash recipes.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class SmallLifeGameTests {
    private SmallLifeGameTests() {}

    private static void floor(GameTestHelper h, Block b) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), b);
    }

    private static Set<Item> items(String... ids) {
        Set<Item> out = new java.util.HashSet<>();
        for (String id : ids) out.add(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        return out;
    }

    private static final Set<String> STONE_FINDS = Set.of("minecraft:popped_chorus_fruit", "endoverhaul:pebbled_loam", "endoverhaul:small_shelf_crystal_bud",
            "minecraft:ender_pearl", "endoverhaul:architectural_fragment", "endoverhaul:pinstone");
    private static final Set<String> MOSS_FINDS = Set.of("endoverhaul:driftberries", "endoverhaul:tendril_pods", "endoverhaul:duskcap", "endoverhaul:breath_gel",
            "endoverhaul:fen_ash", "endoverhaul:architectural_fragment");

    private static void clearItems(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8)).forEach(ItemEntity::discard);
    }

    @GameTest(template = "empty5", batch = "small_life")
    public static void aFedScutterDigsUpItsMealOfFindsThenTakesAnotherFruit(GameTestHelper h) {
        floor(h, Blocks.END_STONE);
        Scutter s = h.spawn(ModPrey.SCUTTER.get(), new Vec3(2.5, 1, 2.5));
        s.setNoAi(true);
        s.setAge(6000); // just bred: it can't fall in love, but it still eats for finds
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHORUS_FRUIT, 4));
        h.assertTrue(s.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "a Scutter that can't breed would not take a fruit");
        h.assertTrue(s.hungryForFinds() && s.digsLeft() == SmallLifeConfig.scutterDigsPerMeal(), "feeding did not give it a meal: " + s.digsLeft());
        h.assertTrue(s.isPersistenceRequired(), "a fed Scutter does not stay");
        Set<Item> allowed = items(STONE_FINDS.toArray(String[]::new));
        for (int i = 0; i < SmallLifeConfig.scutterDigsPerMeal(); i++) {
            List<ItemStack> found = s.dig(h.getLevel(), true);
            h.assertTrue(!found.isEmpty(), "dig " + i + " on End Stone found nothing");
            for (ItemStack st : found) h.assertTrue(allowed.contains(st.getItem()), "it dug up " + st + " from End Stone");
        }
        h.assertFalse(s.hungryForFinds(), "its meal never ran out");
        // Its meal dug up, it takes another fruit.
        h.assertTrue(s.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction() && s.hungryForFinds(), "a Scutter that had dug up its meal would not eat again");
        // While it has finds left it won't take more (no fruit wasted).
        h.assertFalse(s.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "a Scutter with a meal left ate another fruit");
        // Ground it doesn't dig in gives nothing.
        floor(h, Blocks.STONE);
        h.assertTrue(s.dig(h.getLevel(), true).isEmpty(), "it dug something out of plain stone");
        clearItems(h);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "small_life")
    public static void aScutterOnBreathMossDigsUpTheMossHaul(GameTestHelper h) {
        floor(h, ModBloom.BREATH_MOSS.get());
        Scutter s = h.spawn(ModPrey.SCUTTER.get(), new Vec3(2.5, 1, 2.5));
        s.setNoAi(true);
        Set<Item> allowed = items(MOSS_FINDS.toArray(String[]::new));
        for (int i = 0; i < 12; i++) {
            List<ItemStack> found = s.dig(h.getLevel(), false);
            h.assertTrue(!found.isEmpty(), "a dig on Breath Moss found nothing");
            for (ItemStack st : found) h.assertTrue(allowed.contains(st.getItem()), "it dug up " + st + " from Breath Moss");
        }
        clearItems(h);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "frog_drifter_meal")
    public static void frogsEatSmallDriftersNoOneKeepsForAFroglight(GameTestHelper h) {
        floor(h, Blocks.STONE);
        TearFrog frog = h.spawn(ModTearPond.TEAR_FROG.get(), new BlockPos(1, 1, 1));
        frog.setColour(TearFrog.Colour.TEAL);
        frog.setNoAi(true);
        VoidDrifter small = h.spawn(ModDrifters.VOID_DRIFTER.get(), new BlockPos(3, 1, 3));
        small.setNoAi(true);
        VoidDrifter large = h.spawn(ModDrifters.VOID_DRIFTER.get(), new BlockPos(3, 1, 1));
        large.setLarge(true);
        large.setNoAi(true);
        VoidDrifter named = h.spawn(ModDrifters.VOID_DRIFTER.get(), new BlockPos(1, 1, 3));
        named.setCustomName(Component.literal("Kept"));
        named.setNoAi(true);
        h.assertTrue(Frog.canEat(small), "a frog won't eat a small Void Drifter");
        h.assertFalse(Frog.canEat(large), "a frog would eat a large Void Drifter");
        h.assertFalse(Frog.canEat(named), "a frog would eat a named Void Drifter");
        frog.doHurtTarget(small);
        h.assertFalse(small.isAlive(), "the tongue did not swallow the small Drifter");
        h.runAfterDelay(2, () -> {
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8));
            h.assertTrue(drops.stream().anyMatch(i -> i.getItem().is(ModTearPond.TEAL_FROGLIGHT.get().asItem())),
                    "the eaten Drifter left no teal froglight: " + drops.stream().map(ItemEntity::getItem).toList());
            large.discard();
            named.discard();
            clearItems(h);
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "small_life")
    public static void aTearFrogsMiteCatchLeavesOnlyPearls(GameTestHelper h) {
        floor(h, Blocks.STONE);
        TearFrog frog = h.spawn(ModTearPond.TEAR_FROG.get(), new BlockPos(1, 1, 1));
        frog.setNoAi(true);
        clearItems(h);
        for (int i = 0; i < 40; i++) {
            Endermite mite = h.spawn(EntityType.ENDERMITE, new BlockPos(3, 1, 3));
            mite.setNoAi(true);
            frog.doHurtTarget(mite);
            if (mite.isAlive()) mite.discard();
        }
        h.runAfterDelay(2, () -> {
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8));
            h.assertTrue(drops.stream().allMatch(i -> i.getItem().is(Items.ENDER_PEARL)), "a mite left something other than a pearl");
            if (SmallLifeConfig.tearFrogMitePearlChance() >= 0.2) h.assertTrue(!drops.isEmpty(), "40 mites eaten and not one pearl");
            clearItems(h);
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(8))
                    .forEach(o -> o.discard());
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "small_life")
    public static void aGlassBottleCatchesATinyTearCube(GameTestHelper h) {
        floor(h, Blocks.STONE);
        TearCube tiny = h.spawn(ModTearPond.TEAR_CUBE.get(), new BlockPos(2, 1, 2));
        tiny.setSize(1, true);
        tiny.setNoAi(true);
        TearCube big = h.spawn(ModTearPond.TEAR_CUBE.get(), new BlockPos(1, 1, 1));
        big.setSize(2, true);
        big.setNoAi(true);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 2));
        h.assertFalse(big.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "a bottle caught a cube bigger than tiny");
        h.assertTrue(tiny.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "a bottle did not catch a tiny Tear Cube");
        h.assertTrue(tiny.isRemoved(), "the bottled cube is still there");
        h.assertTrue(p.getInventory().contains(new ItemStack(ModItems.VOID_TEARS_BOTTLE.get())), "no Bottle of Void Tears");
        big.discard();
        h.succeed();
    }

    // Alone: the lure looks 8 blocks round, which would reach other tests' froglights.
    @GameTest(template = "empty5", batch = "small_life_lure")
    public static void voidMotesLingerByAndGatherAtAVoidFroglight(GameTestHelper h) {
        BlockPos light = new BlockPos(2, 1, 2);
        h.setBlock(light, ModTearPond.PALE_FROGLIGHT.get());
        BlockPos abs = h.absolutePos(light);
        VoidMote m = h.spawn(ModMotes.VOID_MOTE.get(), new Vec3(4.5, 3, 4.5));
        m.setPersistenceRequired();
        m.checkLure();
        h.assertTrue(abs.equals(m.lure()), "the mote was not drawn to the froglight: " + m.lure());
        h.assertTrue(m.home().closerThan(abs, 3), "its home is not by the light: " + m.home());
        m.discard();
        AABB round = new AABB(abs).inflate(Math.max(2, SmallLifeConfig.froglightLureRange()));
        h.getLevel().getEntitiesOfClass(VoidMote.class, round).forEach(VoidMote::discard);
        int cap = SmallLifeConfig.froglightMoteCap();
        for (int i = 0; i < cap * 8; i++) MoteSpawner.trySpawnAtFroglight(h.getLevel(), abs, false);
        int n = h.getLevel().getEntitiesOfClass(VoidMote.class, round).size();
        h.assertTrue(n == cap, "expected " + cap + " motes by the froglight, saw " + n);
        h.getLevel().getEntitiesOfClass(VoidMote.class, round).forEach(VoidMote::discard);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "small_life")
    public static void theIngestorTakesEveryMobDropSeedAndFenAshHasRecipes(GameTestHelper h) {
        List<String> bad = new ArrayList<>();
        for (String id : List.of("endoverhaul:moth_dust", "endoverhaul:wyrm_scale", "endoverhaul:breath_gel", "endoverhaul:tendril_pods", "endoverhaul:driftberries",
                "endoverhaul:vaulter_husk"))
            if (!new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))).is(Ingestor.SEEDS)) bad.add(id + " is not an Ingestor seed");
        Map<String, Item> want = Map.of("breath_moss_from_fen_ash", ModBloom.BREATH_MOSS.get().asItem(), "breath_moss_from_ashen_moss",
                ModBloom.BREATH_MOSS.get().asItem(), "light_gray_dye_from_fen_ash", Items.LIGHT_GRAY_DYE);
        want.forEach((id, item) -> {
            var r = h.getLevel().getRecipeManager().byKey(EndOverhaul.id(id));
            if (r.isEmpty()) bad.add("no recipe " + id);
            else if (!r.get().value().getResultItem(h.getLevel().registryAccess()).is(item)) bad.add(id + " makes the wrong thing");
        });
        h.assertTrue(ModFen.FEN_ASH_ITEM.get() != null, "no Fen Ash item");
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }
}
