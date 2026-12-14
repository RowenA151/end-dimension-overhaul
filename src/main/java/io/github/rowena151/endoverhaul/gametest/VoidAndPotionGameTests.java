package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.effect.DimensionalPhaseEffect;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M0 #3–4: void tears and the Potion of Dimensional Phase. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class VoidAndPotionGameTests {
    private VoidAndPotionGameTests() {}

    private static ItemStack potion(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> p) {
        return PotionContents.createItemStack(Items.POTION, p);
    }

    @GameTest(template = "empty")
    public static void brewingChain(GameTestHelper h) {
        var brewing = h.getLevel().potionBrewing();
        h.assertTrue(brewing.mix(new ItemStack(Items.CHORUS_FRUIT), potion(Potions.AWKWARD))
                .get(DataComponents.POTION_CONTENTS).is(ModPotions.SHIFTING), "awkward + chorus fruit is not Shifting");
        h.assertTrue(brewing.mix(new ItemStack(ModItems.VOID_TEARS_BOTTLE.get()), potion(ModPotions.SHIFTING))
                .get(DataComponents.POTION_CONTENTS).is(ModPotions.DIMENSIONAL_PHASE), "shifting + void tears is not Phase");
        h.assertTrue(brewing.mix(new ItemStack(Items.SUGAR), potion(ModPotions.DIMENSIONAL_PHASE))
                .get(DataComponents.POTION_CONTENTS).is(ModPotions.DIMENSIONAL_PHASE_HALF), "sugar is not half charge");
        h.assertTrue(brewing.mix(new ItemStack(Items.AMETHYST_SHARD), potion(ModPotions.DIMENSIONAL_PHASE))
                .get(DataComponents.POTION_CONTENTS).is(ModPotions.DIMENSIONAL_PHASE_TRIPLE), "amethyst is not triple charge");
        h.assertTrue(brewing.mix(new ItemStack(Items.GUNPOWDER), potion(ModPotions.DIMENSIONAL_PHASE)).is(Items.SPLASH_POTION),
                "gunpowder no longer makes a splash potion");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void phaseShiftsUpAndFizzlesAtTheTop(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        ArmorStand up = h.spawn(EntityType.ARMOR_STAND, new BlockPos(1, 1, 1));
        h.assertTrue(DimensionalPhaseEffect.shift(h.getLevel(), up, 1, 1.0), "Overworld to End refused");
        ArmorStand top = EntityType.ARMOR_STAND.create(end);
        h.assertFalse(DimensionalPhaseEffect.shift(end, top, 1, 1.0), "shifting up from the End did not fizzle");
        h.succeedWhen(() -> h.assertTrue(up.isRemoved(), "armor stand still in the Overworld"));
    }
}
