package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModFoods;
import io.github.rowena151.endoverhaul.young.YoungDragon;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the End's creatures leave (Rowen 2026-12-23): a meat of their own from those with flesh, Bone Meal from fish and fliers. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class CreatureDropGameTests {
    private CreatureDropGameTests() {}

    private static final int KILLS = 200;

    /** Small seeds in a row all start on nearly the same roll, and 0 means the world's own random: spread them out. */
    static long mix(long seed) {
        return (seed + 1) * 0x9E3779B97F4A7C15L;
    }

    private static LivingEntity make(GameTestHelper h, String id) {
        LivingEntity e = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(id)).create(h.getLevel());
        e.setPos(h.absoluteVec(new BlockPos(2, 2, 2).getCenter()));
        return e;
    }

    private static List<ItemStack> kill(GameTestHelper h, LivingEntity e, long seed) {
        LootTable table = h.getLevel().getServer().reloadableRegistries().getLootTable(e.getLootTable());
        return table.getRandomItems(new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.THIS_ENTITY, e)
                .withParameter(LootContextParams.ORIGIN, e.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, h.getLevel().damageSources().generic())
                .create(LootContextParamSets.ENTITY), mix(seed));
    }

    private static int count(List<ItemStack> drops, Item item) {
        return drops.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "empty5")
    public static void creaturesWithFleshLeaveTheirOwnMeat(GameTestHelper h) {
        for (String id : new String[] {"skyray", "skylance", "gloamfish", "tideray", "bellfish", "reedlance", "scutter", "gale_scutter", "hushed_scutter", "knucklebone", "eggshell_knucklebone"}) {
            Item[] meat = id.endsWith("scutter") ? new Item[] {ModFoods.SHELLMEAT.get(), ModFoods.COOKED_SHELLMEAT.get()}
                    : id.endsWith("knucklebone") ? new Item[] {ModFoods.KNUCKLEBONE_CLAW.get(), ModFoods.COOKED_KNUCKLEBONE_CLAW.get()}
                    : id.startsWith("sky") ? new Item[] {ModFoods.SKYFIN.get(), ModFoods.COOKED_SKYFIN.get()}
                    : new Item[] {ModFoods.VOIDFISH.get(), ModFoods.COOKED_VOIDFISH.get()};
            Item raw = meat[0], cooked = meat[1];
            int most = id.equals("reedlance") ? 2 : 1;
            LivingEntity e = make(h, id);
            boolean one = false, two = false;
            for (long seed = 0; seed < KILLS; seed++) {
                List<ItemStack> drops = kill(h, e, seed);
                int n = count(drops, raw);
                h.assertTrue(n >= 1 && n <= most, id + " left " + drops);
                one |= n == 1;
                two |= n == 2;
                h.assertTrue(drops.stream().noneMatch(s -> s.is(Items.COD) || s.is(Items.PUFFERFISH) || s.is(Items.CHORUS_FRUIT)), id + " still left " + drops);
            }
            h.assertTrue(one && two == (most == 2), id + " never left " + (one ? "two" : "one"));
            e.setRemainingFireTicks(100);
            List<ItemStack> burnt = kill(h, e, 7L);
            h.assertTrue(count(burnt, cooked) >= 1 && count(burnt, raw) == 0, "a burning " + id + " left " + burnt);
            e.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void fishAndFliersLeaveBoneMealNowAndThen(GameTestHelper h) {
        for (String id : new String[] {"skyray", "skylance", "gloamfish", "moonfish", "tideray", "bellfish", "reedlance", "void_drifter", "breath_grazer", "rasp"}) {
            LivingEntity e = make(h, id);
            int n = 0;
            for (long seed = 0; seed < KILLS; seed++) n += count(kill(h, e, seed), Items.BONE_MEAL);
            h.assertTrue(n > KILLS / 10 && n < KILLS / 2, id + " left Bone Meal " + n + " times in " + KILLS);
            e.discard();
        }
        LivingEntity veilwing = make(h, "sky_dragon");
        h.assertTrue(count(kill(h, veilwing, 1L), Items.BONE) >= 2, "a Veilwing left no bones");
        veilwing.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theHollowOnesLeaveNoMeat(GameTestHelper h) {
        for (String id : new String[] {"moonfish", "puffwisp", "deepwisp", "onlooker", "lith", "vaulter", "chorus_moth", "wyrm_shadow", "tear_cube"}) {
            LivingEntity e = make(h, id);
            for (long seed = 0; seed < 50; seed++)
                for (ItemStack s : kill(h, e, seed)) h.assertTrue(s.getFoodProperties(null) == null || !s.is(ItemTags.MEAT) && !s.is(ItemTags.FISHES), id + " left " + s);
            e.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theMeatsCookAndFeed(GameTestHelper h) {
        Item[][] pairs = {{ModFoods.VOIDFISH.get(), ModFoods.COOKED_VOIDFISH.get()}, {ModFoods.SHELLMEAT.get(), ModFoods.COOKED_SHELLMEAT.get()},
                {ModFoods.SKYFIN.get(), ModFoods.COOKED_SKYFIN.get()}, {ModFoods.KNUCKLEBONE_CLAW.get(), ModFoods.COOKED_KNUCKLEBONE_CLAW.get()}};
        var recipes = h.getLevel().getRecipeManager();
        for (Item[] p : pairs) {
            SingleRecipeInput in = new SingleRecipeInput(new ItemStack(p[0]));
            var made = List.of(recipes.getRecipeFor(RecipeType.SMELTING, in, h.getLevel()).map(r -> r.value().assemble(in, h.getLevel().registryAccess())),
                    recipes.getRecipeFor(RecipeType.SMOKING, in, h.getLevel()).map(r -> r.value().assemble(in, h.getLevel().registryAccess())),
                    recipes.getRecipeFor(RecipeType.CAMPFIRE_COOKING, in, h.getLevel()).map(r -> r.value().assemble(in, h.getLevel().registryAccess())));
            for (var m : made) h.assertTrue(m.isPresent() && m.get().is(p[1]), p[0] + " cooks to " + m);
        }
        for (ItemStack fish : List.of(new ItemStack(ModFoods.VOIDFISH.get()), new ItemStack(ModFoods.SKYFIN.get()))) h.assertTrue(fish.is(ItemTags.CAT_FOOD) && fish.is(ItemTags.OCELOT_FOOD) && fish.is(ItemTags.FISHES) && fish.is(YoungDragon.FOOD), fish + " is not fish to cats, dolphins or an Eyas");
        ItemStack shell = new ItemStack(ModFoods.COOKED_SHELLMEAT.get());
        h.assertTrue(shell.is(ItemTags.WOLF_FOOD), "wolves don't eat Shellmeat");
        h.assertTrue(shell.getFoodProperties(null).eatDurationTicks() * 2 == new ItemStack(Items.COOKED_BEEF).getFoodProperties(null).eatDurationTicks(), "Shellmeat is not quick to eat");
        h.succeed();
    }
}
