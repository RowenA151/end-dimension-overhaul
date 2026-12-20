package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModRelay;
import io.github.rowena151.endoverhaul.relay.EnderRelays;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Metal Bundles (optional): an empty bundle crafts into an Ender Bundle, and Metal Bundles' click handling (its Item
 * Interactions library) leaves the Ender Bundle's use alone. Every test runs with and without the mod: without it, the
 * recipe must be absent and vanilla's (feature-flagged) bundle stands in for the Leather Bundle. No Metal Bundles types
 * are referenced; its items are looked up by id.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class MetalBundlesGameTests {
    private static final ResourceLocation RECIPE = EndOverhaul.id("compat/metalbundles/ender_bundle_from_bundle");
    private static final TagKey<Item> BASES = TagKey.create(Registries.ITEM, EndOverhaul.id("ender_bundle_bases"));

    private static boolean loaded() {
        return ModList.get().isLoaded("metalbundles");
    }

    /** Metal Bundles' Leather Bundle when it is loaded, else vanilla's bundle (same BundleItem behaviour). */
    private static Item bundle() {
        return loaded() ? BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("metalbundles", "leather_bundle")) : Items.BUNDLE;
    }

    private static ItemStack filled(Item bundle) {
        ItemStack b = new ItemStack(bundle);
        b.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStack(Items.DIAMOND, 3))));
        return b;
    }

    private static ItemStack craft(GameTestHelper h, ItemStack base) {
        CraftingInput input = CraftingInput.of(3, 1, List.of(base, new ItemStack(Items.ECHO_SHARD), new ItemStack(ModFirst.ARCHITECTURAL_FRAGMENT.get())));
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .map(r -> r.value().assemble(input, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty5")
    public static void anEmptyBundleCraftsAnEnderBundleOnlyWithMetalBundles(GameTestHelper h) {
        boolean present = h.getLevel().getRecipeManager().byKey(RECIPE).isPresent();
        if (!loaded()) {
            h.assertFalse(present, "the bundle recipe loaded without Metal Bundles");
            h.assertTrue(craft(h, new ItemStack(Items.BUNDLE)).isEmpty(), "a bundle crafted an Ender Bundle without Metal Bundles");
            h.succeed();
            return;
        }
        h.assertTrue(present, "the bundle recipe did not load with Metal Bundles");
        h.assertTrue(new ItemStack(bundle()).is(BASES), "the Leather Bundle is not in endoverhaul:ender_bundle_bases");
        for (Item base : List.of(bundle(), Items.BUNDLE)) {
            ItemStack out = craft(h, new ItemStack(base));
            h.assertTrue(out.is(ModRelay.ENDER_BUNDLE.get()) && out.getCount() == 1, "an empty " + base + " did not craft an Ender Bundle: " + out);
            h.assertTrue(craft(h, filled(base)).isEmpty(), "a " + base + " with diamonds inside crafted an Ender Bundle (they would be lost)");
        }
        String copper = "metalbundles:copper_bundle";
        h.assertTrue(craft(h, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(copper)))).isEmpty(), "a Copper Bundle crafted an Ender Bundle (only the plain bundle does)");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anEnderBundleTakesAnEmptyBundleRefusesAFullOneAndWorksBesideIt(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        var store = EnderRelays.personal(p);
        store.clear();
        p.getInventory().clearContent();
        Item bundle = bundle();
        // A bundle with things in it stays in the hand: the store keeps kinds, not containers.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRelay.ENDER_BUNDLE.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, filled(bundle));
        p.setShiftKeyDown(true);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getOffhandItem().is(bundle) && p.getOffhandItem().get(DataComponents.BUNDLE_CONTENTS).size() == 1, "a filled bundle left the hand or lost its diamonds: " + p.getOffhandItem());
        h.assertTrue(store.isEmpty(), "the store took a filled bundle");
        // An empty one goes in and comes back as it went.
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(bundle));
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getOffhandItem().isEmpty() && store.total() == 1, "an empty bundle did not go into the store");
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.setShiftKeyDown(false);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(bundle) == 1 && store.isEmpty(), "the bundle did not come back from the store");
        h.assertTrue(p.getMainHandItem().is(ModRelay.ENDER_BUNDLE.get()), "the Ender Bundle left the hand");
        // Diamonds in and out with a (filled) bundle in the pack: the Ender Bundle's own use is untouched.
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.getInventory().add(filled(bundle));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 5));
        p.setShiftKeyDown(true);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getOffhandItem().isEmpty() && store.total() == 5, "the diamonds did not reach the store beside a bundle");
        p.getCooldowns().removeCooldown(ModRelay.ENDER_BUNDLE.get());
        p.setShiftKeyDown(false);
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 5 && store.isEmpty(), "the diamonds did not come back beside a bundle");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void bundleClicksInAnInventoryLeaveTheEnderBundleAlone(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        var store = EnderRelays.personal(p);
        store.clear();
        // The Ender Bundle on the cursor, right-clicked onto diamonds in a slot: no bundle-style pickup, nothing stored.
        Slot slot = new Slot(new SimpleContainer(1), 0, 0, 0);
        slot.set(new ItemStack(Items.DIAMOND, 4));
        ItemStack ender = new ItemStack(ModRelay.ENDER_BUNDLE.get());
        h.assertFalse(ender.overrideStackedOnOther(slot, ClickAction.SECONDARY, p), "the Ender Bundle picked up a slot like a bundle");
        ItemStack[] cursor = {new ItemStack(Items.DIAMOND, 4)};
        SlotAccess access = SlotAccess.of(() -> cursor[0], s -> cursor[0] = s);
        Slot enderSlot = new Slot(new SimpleContainer(1), 0, 0, 0);
        enderSlot.set(ender);
        h.assertFalse(ender.overrideOtherStackedOnMe(cursor[0], enderSlot, ClickAction.SECONDARY, p, access), "the Ender Bundle took the cursor like a bundle");
        h.assertTrue(slot.getItem().getCount() == 4 && cursor[0].getCount() == 4 && store.isEmpty(), "a click moved items into the Ender Bundle");
        // A bundle on the cursor, right-clicked onto the Ender Bundle: whatever the bundle does, the Ender Bundle is
        // neither lost nor doubled, and its store is untouched.
        ItemStack bag = new ItemStack(bundle());
        bag.overrideStackedOnOther(enderSlot, ClickAction.SECONDARY, p);
        BundleContents in = bag.get(DataComponents.BUNDLE_CONTENTS);
        long enders = (enderSlot.getItem().is(ModRelay.ENDER_BUNDLE.get()) ? 1 : 0)
                + (in == null ? 0 : in.itemCopyStream().filter(s -> s.is(ModRelay.ENDER_BUNDLE.get())).count());
        h.assertTrue(enders == 1, "a bundle click lost or doubled the Ender Bundle: " + enders);
        h.assertTrue(store.isEmpty(), "a bundle click reached the Relay store");
        h.succeed();
    }
}
