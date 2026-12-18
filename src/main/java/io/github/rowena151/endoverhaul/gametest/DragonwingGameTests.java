package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragonwing.DragonwingElytraItem;
import io.github.rowena151.endoverhaul.dragonwing.DragonwingRepair;
import io.github.rowena151.endoverhaul.registry.ModItems;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Dragonwing Elytra (docs/05): crafted, worn, mended, and the chains' exception. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DragonwingGameTests {
    private DragonwingGameTests() {}

    @GameTest(template = "empty5", batch = "dragonwing")
    public static void anElytraAndTwoMembranesMakeADragonwingThatLastsTwiceAsLong(GameTestHelper h) {
        var level = h.getLevel();
        ItemStack m = new ItemStack(ModItems.WING_MEMBRANE.get());
        var in = CraftingInput.of(3, 1, List.of(new ItemStack(Items.ELYTRA), m, m.copy()));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, level);
        h.assertTrue(recipe.isPresent(), "an elytra and two membranes match no recipe");
        ItemStack out = recipe.get().value().assemble(in, level.registryAccess());
        h.assertTrue(out.is(ModItems.DRAGONWING_ELYTRA.get()), "the recipe made " + out);
        h.assertTrue(out.getMaxDamage() == EndOverhaulConfig.dragonwingDurability(), "it lasts " + out.getMaxDamage());
        // A worn, enchanted, named elytra keeps all three.
        ItemStack old = new ItemStack(Items.ELYTRA);
        old.setDamageValue(100);
        old.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Glide"));
        var unbreaking = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING);
        old.enchant(unbreaking, 3);
        var in2 = CraftingInput.of(3, 1, List.of(old, m.copy(), m.copy()));
        ItemStack kept = recipe.get().value().assemble(in2, level.registryAccess());
        h.assertTrue(kept.getDamageValue() == 100 && kept.getEnchantments().getLevel(unbreaking) == 3 && "Glide".equals(kept.getHoverName().getString()),
                "the Dragonwing lost the elytra's wear, enchantments or name: " + kept.getComponents());
        h.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(2, 1, List.of(new ItemStack(Items.ELYTRA), m.copy())), level).isEmpty(),
                "one membrane is enough");
        h.assertTrue(kept.is(net.minecraft.tags.ItemTags.DURABILITY_ENCHANTABLE), "it can't take Unbreaking or Mending");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "dragonwing")
    public static void outsideADomainItWearsLikeAnElytraAndIsMendedByMembraneAndScale(GameTestHelper h) {
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        ItemStack wings = new ItemStack(ModItems.DRAGONWING_ELYTRA.get());
        p.setItemSlot(EquipmentSlot.CHEST, wings);
        var item = (DragonwingElytraItem) wings.getItem();
        for (int t = 0; t < 40; t++) item.elytraFlightTick(wings, p, t);
        h.assertTrue(wings.getDamageValue() == 2, "40 ticks of gliding outside a domain wore " + wings.getDamageValue() + ", not 2");
        int max = wings.getMaxDamage();
        wings.setDamageValue(max - 1);
        var e = new AnvilUpdateEvent(wings, new ItemStack(ModItems.WING_MEMBRANE.get(), 5), "", 0, p);
        DragonwingRepair.onAnvil(e);
        int perMembrane = (int) Math.round(max * EndOverhaulConfig.dragonwingMembraneRepair());
        h.assertTrue(e.getOutput().getDamageValue() == Math.max(0, max - 1 - 2 * perMembrane) && e.getMaterialCost() == 2,
                "membranes mended to " + e.getOutput().getDamageValue() + " using " + e.getMaterialCost());
        var s = new AnvilUpdateEvent(wings, new ItemStack(ModItems.DRAGON_SCALE.get()), "", 0, p);
        DragonwingRepair.onAnvil(s);
        int perScale = (int) Math.round(max * EndOverhaulConfig.dragonwingScaleRepair());
        h.assertTrue(s.getOutput().getDamageValue() == max - 1 - perScale && s.getMaterialCost() == 1, "a scale mended to " + s.getOutput().getDamageValue());
        var phantom = new AnvilUpdateEvent(wings, new ItemStack(Items.PHANTOM_MEMBRANE), "", 0, p);
        DragonwingRepair.onAnvil(phantom);
        h.assertTrue(phantom.getOutput().isEmpty() && !item.isValidRepairItem(wings, new ItemStack(Items.PHANTOM_MEMBRANE)), "phantom membrane mends it");
        // Worn out, it no longer wears (nor carries anyone).
        wings.setDamageValue(max - 1);
        h.assertFalse(item.elytraFlightTick(wings, p, 19), "a worn-out Dragonwing still flies");
        h.assertTrue(wings.getDamageValue() == max - 1, "a worn-out Dragonwing wore further");
        h.succeed();
    }

    /** A vanilla Elytra mends with Wing Membrane and Wyrm Scale too (tag endoverhaul:elytra_repair); the Dragonwing keeps its own rule. */
    @GameTest(template = "empty5", batch = "dragonwing")
    public static void aVanillaElytraMendsWithWingMembraneAndWyrmScale(GameTestHelper h) {
        ItemStack elytra = new ItemStack(Items.ELYTRA);
        var item = Items.ELYTRA;
        h.assertTrue(item.isValidRepairItem(elytra, new ItemStack(Items.PHANTOM_MEMBRANE)), "phantom membrane no longer mends an elytra");
        h.assertTrue(item.isValidRepairItem(elytra, new ItemStack(ModItems.WING_MEMBRANE.get())), "wing membrane does not mend an elytra");
        h.assertTrue(item.isValidRepairItem(elytra, new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.WYRM_SCALE.get())), "wyrm scale does not mend an elytra");
        h.assertFalse(item.isValidRepairItem(elytra, new ItemStack(Items.LEATHER)), "leather mends an elytra");
        ItemStack wings = new ItemStack(ModItems.DRAGONWING_ELYTRA.get());
        h.assertFalse(wings.getItem().isValidRepairItem(wings, new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.WYRM_SCALE.get())), "wyrm scale mends the Dragonwing");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "dragonwing")
    public static void onlyAWorkingDragonwingCountsAsTheDragonsOwnWing(GameTestHelper h) {
        @SuppressWarnings("removal")
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        p.startFallFlying();
        h.assertFalse(DragonwingElytraItem.glidingOn(p), "a plain elytra counts as a Dragonwing");
        ItemStack wings = new ItemStack(ModItems.DRAGONWING_ELYTRA.get());
        p.setItemSlot(EquipmentSlot.CHEST, wings);
        h.assertTrue(DragonwingElytraItem.glidingOn(p), "a gliding Dragonwing is not exempt");
        wings.setDamageValue(wings.getMaxDamage() - 1);
        h.assertFalse(DragonwingElytraItem.glidingOn(p), "a worn-out Dragonwing is still exempt");
        h.succeed();
    }

    /** Aileron (optional): its tag lists the Dragonwing as an elytra, and with Aileron loaded both its enchantments fit it. */
    @GameTest(template = "empty5", batch = "dragonwing")
    public static void aileronTreatsTheDragonwingAsAnElytra(GameTestHelper h) {
        ItemStack wings = new ItemStack(ModItems.DRAGONWING_ELYTRA.get());
        h.assertTrue(wings.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("aileron", "elytra"))), "the Dragonwing is not in aileron:elytra");
        var enchants = h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        h.assertFalse(wings.supportsEnchantment(enchants.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS)), "Sharpness fits a Dragonwing");
        if (net.neoforged.fml.ModList.get().isLoaded("aileron")) {
            for (String id : List.of("cloudskipper", "smokestack")) {
                var e = enchants.getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT,
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("aileron", id)));
                h.assertTrue(wings.supportsEnchantment(e) && wings.isPrimaryItemFor(e), "Aileron's " + id + " doesn't fit a Dragonwing");
            }
        }
        h.succeed();
    }

    /**
     * Curios and Accessories (optional): the compass and spyglass are charms to both, and the Dragonwing is an Elytra Slot
     * elytra that, with Elytra Slot loaded, it flies from the back slot.
     */
    @GameTest(template = "empty5", batch = "dragonwing")
    public static void curiosAndAccessoriesTakeTheCharmsAndTheBackSlotWings(GameTestHelper h) {
        for (String ns : List.of("curios", "accessories")) {
            var charm = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ns, "charm"));
            h.assertTrue(new ItemStack(ModItems.DRACONIC_COMPASS.get()).is(charm) && new ItemStack(ModItems.AMETHYST_SPYGLASS.get()).is(charm), "not a " + ns + " charm");
        }
        h.assertTrue(new ItemStack(ModItems.DRAGONWING_ELYTRA.get()).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("elytraslot", "elytra"))), "the Dragonwing is not in elytraslot:elytra");
        // Curios sends its own payloads to every player and a game test's mock players have no mod channels, so the
        // worn half is checked on the item: Elytra Slot gives a curio only to elytras its providers fly.
        if (net.neoforged.fml.ModList.get().isLoaded("elytraslot"))
            h.assertTrue(io.github.rowena151.endoverhaul.compat.curios.CuriosBridge.isCurio(new ItemStack(ModItems.DRAGONWING_ELYTRA.get())),
                    "Elytra Slot doesn't fly the Dragonwing");
        h.succeed();
    }
}
