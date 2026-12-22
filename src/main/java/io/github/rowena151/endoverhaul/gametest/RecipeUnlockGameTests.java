package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.guide.RecipeUnlocks;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The End's recipes reach the recipe book ({@link RecipeUnlocks}): every one can, and each as its ingredients turn up. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class RecipeUnlockGameTests {
    private RecipeUnlockGameTests() {}

    @GameTest(template = "empty5")
    public static void everyEndRecipeCanBeUnlocked(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        Set<ResourceLocation> unlocked = new HashSet<>();
        BuiltInRegistries.ITEM.forEach(i -> RecipeUnlocks.unlockedBy(manager, i).forEach(r -> unlocked.add(r.id())));
        Set<String> never = new TreeSet<>();
        int n = 0;
        for (RecipeHolder<?> r : manager.getRecipes()) {
            if (!RecipeUnlocks.covers(r)) continue;
            n++;
            if (!unlocked.contains(r.id())) never.add(r.id().getPath());
        }
        if (n < 100) throw new GameTestAssertException("only " + n + " recipes are looked after");
        if (!never.isEmpty()) throw new GameTestAssertException("nothing unlocks these recipes (add a vanilla ingredient to #endoverhaul:recipe_hints): " + never);
        h.succeed();
    }

    /** Picking an ingredient up unlocks its recipes; a vanilla item shared with the Overworld (leather) unlocks none. */
    @GameTest(template = "empty5")
    public static void holdingAnIngredientUnlocksItsRecipes(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        ResourceLocation relay = EndOverhaul.id("crafted_ender_relay"), bundle = EndOverhaul.id("ender_bundle");
        p.getInventory().add(new ItemStack(Items.LEATHER));
        p.getInventory().add(new ItemStack(Items.OBSIDIAN));
        p.inventoryMenu.broadcastChanges();
        h.assertFalse(p.getRecipeBook().contains(relay) || p.getRecipeBook().contains(bundle), "leather or obsidian unlocked an End recipe");
        p.getInventory().add(new ItemStack(ModFirst.ARCHITECTURAL_FRAGMENT.get()));
        p.inventoryMenu.broadcastChanges();
        h.assertTrue(p.getRecipeBook().contains(relay), "an Architectural Fragment did not unlock the Ender Relay");
        h.assertTrue(p.getRecipeBook().contains(bundle), "an Architectural Fragment did not unlock the Ender Bundle");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Most End ingredients come from chests and vaults: one moved out of an open chest counts once it is closed. */
    @GameTest(template = "empty5")
    public static void lootTakenFromAChestUnlocksItsRecipes(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        ResourceLocation relay = EndOverhaul.id("crafted_ender_relay");
        SimpleContainer chest = new SimpleContainer(27);
        chest.setItem(0, new ItemStack(ModFirst.ARCHITECTURAL_FRAGMENT.get()));
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> ChestMenu.threeRows(id, inv, chest), Component.literal("chest")));
        p.containerMenu.quickMoveStack(p, 0);
        p.containerMenu.broadcastChanges();
        p.closeContainer();
        h.assertTrue(p.getInventory().countItem(ModFirst.ARCHITECTURAL_FRAGMENT.get()) == 1, "the fragment did not leave the chest");
        h.assertTrue(p.getRecipeBook().contains(relay), "a fragment taken from a chest did not unlock the Ender Relay");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
