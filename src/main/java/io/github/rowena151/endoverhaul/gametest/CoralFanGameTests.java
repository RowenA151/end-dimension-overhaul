package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.coral.DomainCoralWallFanBlock;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.registry.ModCoral;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class CoralFanGameTests {
    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.END_STONE);
    }

    @GameTest(template = "empty5", batch = "coral_fan_bleach")
    public static void starvedFansBleachKeepingTheirFacing(GameTestHelper h) {
        floor(h);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.END_STONE);
        BlockPos fan = new BlockPos(1, 1, 1), wall = new BlockPos(2, 1, 3);
        h.setBlock(fan, ModCoral.DOMAIN_CORAL_FAN.get());
        h.setBlock(wall, ModCoral.DOMAIN_CORAL_WALL_FAN.get().defaultBlockState().setValue(DomainCoralWallFanBlock.FACING, Direction.SOUTH));
        h.assertBlockPresent(ModCoral.DOMAIN_CORAL_WALL_FAN.get(), wall);
        BlockState lit = h.getBlockState(fan);
        h.assertTrue(lit.getLightEmission(h.getLevel(), h.absolutePos(fan)) > 0, "a living fan gives no light");
        // No domain and no Heart here: both are unfed and bleach at once.
        h.getBlockState(fan).randomTick(h.getLevel(), h.absolutePos(fan), h.getLevel().random);
        h.getBlockState(wall).randomTick(h.getLevel(), h.absolutePos(wall), h.getLevel().random);
        h.assertBlockPresent(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get(), fan);
        h.assertBlockPresent(ModCoral.BLEACHED_DOMAIN_CORAL_WALL_FAN.get(), wall);
        h.assertTrue(h.getBlockState(wall).getValue(DomainCoralWallFanBlock.FACING) == Direction.SOUTH, "the wall fan turned as it bleached");
        // Its support gone, the wall fan drops off.
        h.setBlock(new BlockPos(2, 1, 2), Blocks.AIR);
        h.assertBlockNotPresent(ModCoral.BLEACHED_DOMAIN_CORAL_WALL_FAN.get(), wall);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "coral_fan_wake")
    public static void fedBleachedFansWake(GameTestHelper h) {
        floor(h);
        BlockPos fan = new BlockPos(1, 1, 1);
        h.setBlock(fan, ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get());
        BlockPos heart = h.absolutePos(new BlockPos(2, 0, 2));
        String dim = h.getLevel().dimension().location().toString();
        HeartRegistry.get(h.getLevel().getServer()).add(dim, heart);
        try {
            for (int i = 0; i < 3000 && h.getBlockState(fan).is(ModCoral.BLEACHED_DOMAIN_CORAL_FAN.get()); i++)
                h.getBlockState(fan).randomTick(h.getLevel(), h.absolutePos(fan), h.getLevel().random);
            h.assertBlockPresent(ModCoral.DOMAIN_CORAL_FAN.get(), fan);
        } finally {
            HeartRegistry.get(h.getLevel().getServer()).remove(dim, heart);
        }
        h.succeed();
    }

    private static ItemStack craft(GameTestHelper h, ItemStack in) {
        CraftingInput input = CraftingInput.of(1, 1, List.of(in));
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .map(r -> r.value().assemble(input, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty5", batch = "coral_fan_craft")
    public static void bleachedCoralGrindsToBoneMealAndFansToDust(GameTestHelper h) {
        ItemStack a = craft(h, new ItemStack(ModCoral.BLEACHED_DOMAIN_CORAL_ITEM.get()));
        ItemStack b = craft(h, new ItemStack(ModCoral.BLEACHED_DOMAIN_CORAL_FAN_ITEM.get()));
        ItemStack c = craft(h, new ItemStack(ModCoral.DOMAIN_CORAL_FAN_ITEM.get()));
        h.assertTrue(a.is(Items.BONE_MEAL) && a.getCount() == 3, "bleached coral did not give three Bone Meal: " + a);
        h.assertTrue(b.is(Items.BONE_MEAL) && b.getCount() == 3, "a bleached fan did not give three Bone Meal: " + b);
        h.assertTrue(c.is(ModCoral.CORAL_DUST.get()), "a living fan did not grind to Coral Dust: " + c);
        h.succeed();
    }
}
