package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.compat.workstations.FurnaceUpgrades;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Crafting tables, furnaces and anvils, vanilla's and other mods' (Rowen 2026-12-23). Run with each set of
 * {@code -PwithWorkstations=...} to check the End against those mods; the tests hold without them too.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class WorkstationGameTests {
    /** No other recipe, vanilla's or a mod's, answers to the same items as one of ours with something else. */
    @GameTest(template = "empty", batch = "workstations")
    public static void workstationsLeaveOurRecipesAlone(GameTestHelper h) {
        var level = h.getLevel();
        var recipes = level.getRecipeManager();
        List<String> clashes = new ArrayList<>();
        int checked = 0;
        for (var ours : recipes.getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!ours.id().getNamespace().equals(EndOverhaul.MODID) || ours.value().isSpecial()) continue;
            List<ItemStack> grid = new ArrayList<>();
            for (Ingredient i : ours.value().getIngredients()) grid.add(i.getItems().length == 0 ? ItemStack.EMPTY : i.getItems()[0].copyWithCount(1));
            int w = ours.value() instanceof ShapedRecipe s ? s.getWidth() : Math.min(3, grid.size());
            if (w == 0) continue;
            while (grid.size() % w != 0) grid.add(ItemStack.EMPTY);
            var in = CraftingInput.of(w, grid.size() / w, grid);
            if (!ours.value().matches(in, level)) continue; // wants more than the plain items
            checked++;
            ItemStack made = ours.value().assemble(in, level.registryAccess());
            for (var other : recipes.getRecipesFor(RecipeType.CRAFTING, in, level))
                if (!other.value().assemble(in, level.registryAccess()).is(made.getItem())) clashes.add(ours.id() + " and " + other.id());
        }
        h.assertTrue(checked > 100, "only " + checked + " recipes checked");
        h.assertTrue(clashes.isEmpty(), "the same items make different things: " + clashes);
        h.succeed();
    }

    /** Mods with a table or chest for each wood narrow vanilla's recipe to oak: chorus still has to make one. */
    @GameTest(template = "empty", batch = "workstations")
    public static void workstationsStillComeFromEndMaterials(GameTestHelper h) {
        ItemStack p = new ItemStack(ModChorusWood.CHORUS_PLANKS_ITEM.get()), no = ItemStack.EMPTY;
        String table = id(craft(h, 2, 2, p, p, p, p)), chest = id(craft(h, 3, 3, p, p, p, p, no, p, p, p, p));
        h.assertTrue(table.endsWith("crafting_table"), "Chorus Planks make " + table + ", no crafting table");
        h.assertTrue(chest.endsWith("chest"), "Chorus Planks make " + chest + ", no chest");
        if (ModList.get().isLoaded("everycomp") && ModList.get().isLoaded("lolmct") || ModList.get().isLoaded("everycomp") && ModList.get().isLoaded("mctb"))
            h.assertTrue(table.contains("chorus"), "Every Compat made no chorus crafting table: " + table);
        // Better furnaces, a smoker, a blast furnace: all start from a plain furnace.
        ItemStack furnace = craft(h, 1, 1, new ItemStack(ModEndStone.END_FURNACE.get()));
        h.assertTrue(furnace.is(Items.FURNACE), "an End Furnace makes " + furnace + ", no furnace");
        if (ModList.get().isLoaded("sawmill")) {
            var cut = h.getLevel().getRecipeManager().getRecipes().stream()
                    .filter(r -> r.id().getNamespace().equals("sawmill") && r.value().getResultItem(h.getLevel().registryAccess()).is(ModChorusWood.CHORUS_STAIRS.asItem())).count();
            h.assertTrue(cut > 0, "the Sawmill cuts no Chorus Stairs");
        }
        h.succeed();
    }

    /** A much-worked Dragonwing is too expensive to mend, unless an anvil mod says otherwise. */
    @GameTest(template = "empty5", batch = "workstations")
    public static void workstationsAnvilMendsADragonwingByItsOwnRules(GameTestHelper h) {
        boolean easy = ModList.get().isLoaded("easyanvils");
        // Fixed Anvil Repair Cost has one price and one share for every repair, ours too: its owner's choice.
        boolean fixed = ModList.get().isLoaded("fixedanvilrepaircost");
        boolean lifted = easy || fixed || ModList.get().isLoaded("ante") || ModList.get().isLoaded("apothic_enchanting");
        // Not a connected player: some of these mods greet one with a payload the game tests can't take.
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.experienceLevel = 100;
        // The item's own block: Easy Anvils puts its anvil in vanilla's place.
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        h.setBlock(at, Block.byItem(Items.ANVIL));
        var opened = h.getBlockState(at).getMenuProvider(h.getLevel(), abs).createMenu(1, p.getInventory(), p);
        h.assertTrue(opened instanceof AnvilMenu, "the anvil opened " + opened);
        AnvilMenu anvil = (AnvilMenu) opened;
        ItemStack wings = new ItemStack(ModItems.DRAGONWING_ELYTRA.get());
        int max = wings.getMaxDamage();
        wings.setDamageValue(max - 1);
        wings.set(DataComponents.REPAIR_COST, 63);
        anvil.getSlot(0).set(wings);
        anvil.getSlot(1).set(new ItemStack(ModItems.WING_MEMBRANE.get(), 2));
        ItemStack out = anvil.getSlot(2).getItem();
        h.assertTrue(out.isEmpty() != lifted, "63 levels of prior work: the anvil gives " + out + " for " + anvil.getCost());
        if (lifted) h.assertTrue(anvil.getSlot(2).mayPickup(p), "the mended Dragonwing can't be taken");
        // Easy Anvils as it comes: a repair ignores prior work and adds none.
        if (easy) h.assertTrue(anvil.getCost() == 2 && out.getOrDefault(DataComponents.REPAIR_COST, 0) == 63,
                "Easy Anvils charges " + anvil.getCost() + " and leaves prior work " + out.get(DataComponents.REPAIR_COST));
        if (fixed) {
            h.succeed();
            return;
        }
        wings = wings.copy();
        wings.remove(DataComponents.REPAIR_COST);
        anvil.getSlot(0).set(wings);
        out = anvil.getSlot(2).getItem();
        int per = (int) Math.round(max * EndOverhaulConfig.dragonwingMembraneRepair());
        h.assertTrue(out.getDamageValue() == Math.max(0, max - 1 - 2 * per) && anvil.getCost() == 2, "two membranes mend to " + out.getDamageValue() + " for " + anvil.getCost());
        h.succeed();
    }

    /** A furnace upgrade used on a placed End Furnace works as on a plain one: nothing in the furnace is lost, and one that does nothing changes nothing. */
    @GameTest(template = "empty5", batch = "workstations")
    public static void workstationsUpgradeAPlacedEndFurnace(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        var level = h.getLevel();
        var placed = ModEndStone.END_FURNACE.get().defaultBlockState().setValue(AbstractFurnaceBlock.FACING, Direction.WEST).setValue(AbstractFurnaceBlock.LIT, true);
        List<Item> upgrades = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(FurnaceUpgrades.UPGRADES).forEach(i -> upgrades.add(i.value()));
        // Reburn's tool needs its rule written on it; without one it does nothing.
        upgrades.removeIf(i -> id(new ItemStack(i)).endsWith("upgrade_tool"));
        h.assertTrue(!ModList.get().isLoaded("ironfurnaces") || upgrades.contains(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ironfurnaces:upgrade_iron"))), "Iron Furnaces' iron upgrade is not in the tag");
        h.assertTrue(!ModList.get().isLoaded("betterfurnacesreforged") || upgrades.contains(BuiltInRegistries.ITEM.get(ResourceLocation.parse("betterfurnacesreforged:iron_upgrade"))), "Better Furnaces' iron upgrade is not in the tag");
        for (Item upgrade : upgrades) {
            String what = id(new ItemStack(upgrade));
            String plain = upgraded(h, at, upgrade, Blocks.FURNACE.withPropertiesOf(placed)), ours = upgraded(h, at, upgrade, placed);
            h.assertTrue(plain.startsWith("Block{" + what.substring(0, what.indexOf(':') + 1)), what + " turned a plain furnace into " + plain);
            h.assertTrue(plain.contains("raw_iron") && plain.contains("coal"), what + " lost a plain furnace's items: " + plain);
            EndOverhaul.LOGGER.info("UPGRADE {}: {}", what, ours);
            h.assertTrue(plain.equals(ours), what + " on an End Furnace gives " + ours + ", on a plain one " + plain);
        }
        h.setBlock(at, placed);
        CompoundTag before = fill(level.getBlockEntity(abs), level);
        FurnaceUpgrades.asFurnace(level, abs, () -> {
            h.assertTrue(h.getBlockState(at).is(Blocks.FURNACE) && level.getBlockEntity(abs) instanceof FurnaceBlockEntity, "no plain furnace stands in");
            return InteractionResult.PASS;
        });
        CompoundTag after = level.getBlockEntity(abs).saveCustomOnly(level.registryAccess());
        h.assertTrue(h.getBlockState(at) == placed && after.equals(before), "the End Furnace came back as " + h.getBlockState(at) + after);
        h.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2)).isEmpty(), "the swap dropped something");
        h.succeed();
    }

    /** What {@code upgrade} makes of a half-done {@code furnace}: the new block, what it holds and what dropped. */
    private static String upgraded(GameTestHelper h, BlockPos at, Item upgrade, BlockState furnace) {
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(at);
        h.setBlock(at, furnace);
        fill(level.getBlockEntity(abs), level);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.setPos(Vec3.atBottomCenterOf(abs.west(2)));
        ItemStack held = new ItemStack(upgrade);
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        held.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.WEST, abs, false)));
        var made = level.getBlockEntity(abs);
        StringBuilder out = new StringBuilder(h.getBlockState(at) + " " + (made == null ? "" : made.saveCustomOnly(level.registryAccess())) + " dropped");
        for (var e : level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2))) {
            out.append(' ').append(e.getItem());
            e.discard();
        }
        level.removeBlockEntity(abs);
        h.setBlock(at, Blocks.AIR);
        return out + (held.isEmpty() ? "" : ", not used up");
    }

    /** A furnace halfway through a batch. */
    private static CompoundTag fill(BlockEntity furnace, ServerLevel level) {
        var c = (Container) furnace;
        c.setItem(0, new ItemStack(Items.RAW_IRON, 5));
        c.setItem(1, new ItemStack(Items.COAL, 3));
        c.setItem(2, new ItemStack(Items.IRON_INGOT, 2));
        CompoundTag t = furnace.saveCustomOnly(level.registryAccess());
        t.putInt("BurnTime", 900);
        t.putInt("CookTime", 60);
        t.putInt("CookTimeTotal", 200);
        t.putString("CustomName", "\"Anvilside\"");
        CompoundTag used = new CompoundTag();
        used.putInt("minecraft:iron_ingot_from_smelting_raw_iron", 2);
        t.put("RecipesUsed", used);
        furnace.loadCustomOnly(t, level.registryAccess());
        return furnace.saveCustomOnly(level.registryAccess());
    }

    private static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    private static ItemStack craft(GameTestHelper h, int w, int ht, ItemStack... items) {
        var in = CraftingInput.of(w, ht, List.of(items));
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel())
                .map(r -> r.value().assemble(in, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }
}
