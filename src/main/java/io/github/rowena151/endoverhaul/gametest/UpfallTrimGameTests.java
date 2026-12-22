package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.gravity.UpfallTrim;
import io.github.rowena151.endoverhaul.registry.ModGravity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterials;
import net.minecraft.world.item.armortrim.TrimPatterns;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Upfall Shards as an armor trim: made at a Smithing Table, and what it does to a fall. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class UpfallTrimGameTests {
    private UpfallTrimGameTests() {}

    private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final List<Item> IRON = List.of(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);

    private static ItemStack smith(GameTestHelper h, Item armor, Item material) {
        var input = new SmithingRecipeInput(new ItemStack(Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE), new ItemStack(armor), new ItemStack(material));
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, h.getLevel())
                .map(r -> r.value().assemble(input, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    /** A zombie in iron, its first {@code trimmed} pieces trimmed with {@code material}. */
    private static Zombie wearer(GameTestHelper h, int trimmed, Item material) {
        Zombie z = h.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        z.setNoAi(true);
        for (int i = 0; i < 4; i++) z.setItemSlot(SLOTS.get(i), i < trimmed ? smith(h, IRON.get(i), material) : new ItemStack(IRON.get(i)));
        return z;
    }

    private static float hurt(Zombie z, float blocks) {
        float before = z.getHealth();
        z.causeFallDamage(blocks, 1.0F, z.damageSources().fall());
        return before - z.getHealth();
    }

    @GameTest(template = "empty5")
    public static void anUpfallShardTrimsArmorAtASmithingTable(GameTestHelper h) {
        ItemStack made = smith(h, Items.DIAMOND_CHESTPLATE, ModGravity.UPFALL_SHARD.get());
        h.assertTrue(made.is(Items.DIAMOND_CHESTPLATE) && UpfallTrim.trimmed(made), "the Smithing Table made " + made + " with " + made.get(DataComponents.TRIM));
        ArmorTrim trim = made.get(DataComponents.TRIM);
        h.assertTrue(trim.pattern().is(TrimPatterns.SILENCE), "the trim lost its pattern: " + trim.pattern());
        h.assertFalse(UpfallTrim.trimmed(smith(h, Items.DIAMOND_CHESTPLATE, Items.AMETHYST_SHARD)), "an amethyst trim counts as an Upfall one");
        long ours = h.getLevel().registryAccess().registryOrThrow(Registries.TRIM_MATERIAL).registryKeySet().stream().filter(k -> k.location().getNamespace().equals(EndOverhaul.MODID)).count();
        h.assertTrue(ours == 1 && !UpfallTrim.MATERIAL.equals(TrimMaterials.AMETHYST), "the mod has " + ours + " trim materials, not one");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void eachUpfallTrimAddsSafeFallAndFourHalveTheRest(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        Item shard = ModGravity.UPFALL_SHARD.get();
        Zombie none = wearer(h, 0, shard), one = wearer(h, 1, shard), three = wearer(h, 3, shard), four = wearer(h, 4, shard), amethyst = wearer(h, 4, Items.AMETHYST_SHARD);
        // Worn armor takes hold on the wearer's next tick.
        h.runAfterDelay(3, () -> {
            double plain = none.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
            h.assertTrue(one.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) == plain + 1 && four.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) == plain + 4,
                    "safe fall with one and four pieces: " + one.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) + ", " + four.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) + ", plain " + plain);
            float a = hurt(none, 13), b = hurt(one, 13), c = hurt(three, 13), d = hurt(four, 13), e = hurt(amethyst, 13);
            h.assertTrue(a == 10 && b == 9 && c == 7 && d == 3 && e == 10, "13 blocks hurt by " + a + ", " + b + ", " + c + ", " + d + " with 0, 1, 3 and 4 pieces, and " + e + " with amethyst");
            four.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            h.runAfterDelay(3, () -> {
                h.assertTrue(four.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) == plain + 3, "a piece taken off still counts");
                h.succeed();
            });
        });
    }
}
