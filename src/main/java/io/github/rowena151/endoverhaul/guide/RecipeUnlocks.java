package io.github.rowena151.endoverhaul.guide;

import io.github.rowena151.endoverhaul.EndOverhaul;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Puts the End's recipes in the recipe book as a player finds what they are made of, as vanilla does with an advancement
 * per recipe. Read from the live recipes instead, so a new recipe needs nothing of its own (and {@code
 * doLimitedCrafting} doesn't lock the End's recipes for good). A recipe unlocks on holding any End item it takes; one
 * made of vanilla things only, on holding one that is in {@code #endoverhaul:recipe_hints}. Stonecutting is left out:
 * the stonecutter lists its own recipes.
 */
public final class RecipeUnlocks {
    private RecipeUnlocks() {}

    /** Vanilla items that unlock the End recipes made of nothing but vanilla items. */
    public static final TagKey<Item> HINTS = TagKey.create(Registries.ITEM, EndOverhaul.id("recipe_hints"));

    private static final Set<RecipeType<?>> TYPES = Set.of(RecipeType.CRAFTING, RecipeType.SMELTING, RecipeType.BLASTING,
            RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING, RecipeType.SMITHING);

    /** What each item unlocks, and the recipe manager it was read from: a data reload makes a new manager. */
    private record Index(RecipeManager of, Map<Item, List<RecipeHolder<?>>> byItem) {}

    private static volatile Index index;

    public static void register() {
        // A respawned player is a new entity with a new inventory menu.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> watch(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> watch(e.getEntity()));
        // While a chest or vault is open the inventory's own listeners stay silent, and on closing it is taken as already seen.
        NeoForge.EVENT_BUS.addListener((PlayerContainerEvent.Close e) -> scan(e.getEntity()));
        // After /reload, for the recipes it brought.
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent e) -> { if (e.getPlayer() == null) e.getPlayerList().getPlayers().forEach(RecipeUnlocks::scan); });
    }

    /** Everything the player carries now. */
    public static void scan(Player player) {
        if (!(player instanceof ServerPlayer p)) return;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (!stack.isEmpty()) found(p, stack.getItem());
        }
    }

    /** Listens to what lands in the player's own inventory from now on, and takes stock of what is in it already. */
    private static void watch(Player player) {
        if (!(player instanceof ServerPlayer p)) return;
        p.inventoryMenu.addSlotListener(new ContainerListener() {
            @Override
            public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {
                if (!stack.isEmpty()) found(p, stack.getItem());
            }

            @Override
            public void dataChanged(AbstractContainerMenu menu, int data, int value) {}
        });
        scan(p);
    }

    /** The player holds {@code item}: every recipe it unlocks that they don't know goes in their book. */
    public static void found(ServerPlayer p, Item item) {
        List<RecipeHolder<?>> recipes = unlockedBy(p.server.getRecipeManager(), item);
        if (!recipes.isEmpty()) p.awardRecipes(recipes);
    }

    /** The End recipes that holding {@code item} unlocks. */
    public static List<RecipeHolder<?>> unlockedBy(RecipeManager manager, Item item) {
        Index i = index;
        if (i == null || i.of() != manager) index = i = new Index(manager, read(manager));
        return i.byItem().getOrDefault(item, List.of());
    }

    /** Whether the recipe is one this class looks after. */
    public static boolean covers(RecipeHolder<?> r) {
        return r.id().getNamespace().equals(EndOverhaul.MODID) && TYPES.contains(r.value().getType()) && !r.value().isSpecial();
    }

    private static Map<Item, List<RecipeHolder<?>>> read(RecipeManager manager) {
        Map<Item, List<RecipeHolder<?>>> out = new IdentityHashMap<>();
        for (RecipeHolder<?> r : manager.getRecipes())
            if (covers(r)) for (Item item : triggers(r.value())) out.computeIfAbsent(item, k -> new ArrayList<>()).add(r);
        return out;
    }

    /** The End items the recipe takes, or the hint items if it takes none. */
    private static Set<Item> triggers(Recipe<?> recipe) {
        Set<Item> end = new LinkedHashSet<>(), hints = new LinkedHashSet<>();
        for (Item item : ingredients(recipe)) {
            if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(EndOverhaul.MODID)) end.add(item);
            else if (item.builtInRegistryHolder().is(HINTS)) hints.add(item);
        }
        return end.isEmpty() ? hints : end;
    }

    private static Set<Item> ingredients(Recipe<?> recipe) {
        Set<Item> out = new LinkedHashSet<>();
        if (recipe instanceof SmithingRecipe s) {
            // A smithing recipe lists no ingredients. Its base is left out: it can be any gear at all.
            for (Item item : BuiltInRegistries.ITEM) {
                ItemStack stack = new ItemStack(item);
                if (s.isTemplateIngredient(stack) || s.isAdditionIngredient(stack)) out.add(item);
            }
            return out;
        }
        for (Ingredient in : recipe.getIngredients()) for (ItemStack stack : in.getItems()) out.add(stack.getItem());
        return out;
    }
}
