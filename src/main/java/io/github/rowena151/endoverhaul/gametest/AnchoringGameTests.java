package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class AnchoringGameTests {
    @GameTest(template = "empty5")
    public static void theAnchoringBrewTakesADomainTheVoidADragonAndTheFirst(GameTestHelper h) {
        var brewing = h.getLevel().potionBrewing();
        ItemStack p = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        for (ItemStack in : new ItemStack[] {new ItemStack(ModItems.STABILISED_CHORUS_FRUIT.get()), new ItemStack(ModItems.VOID_TEARS_BOTTLE.get()),
                new ItemStack(Items.DRAGON_BREATH), new ItemStack(ModFirst.FIRST_LIQUID.get())}) {
            h.assertTrue(brewing.hasMix(p, in), "no brew of " + in + " into " + p.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS));
            p = brewing.mix(in, p);
        }
        h.assertTrue(p.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS).is(ModPotions.SPATIAL_ANCHORING), "the brew ended as " + p);
        // Whatever comes in a bottle leaves it in the stand; grown by an Ingestor, First Liquid never comes back out as the item.
        for (var in : java.util.List.of(ModItems.VOID_TEARS_BOTTLE.get(), ModFirst.FIRST_LIQUID.get(), ModFirst.SEALED_FIRST_LIQUID.get()))
            h.assertTrue(new ItemStack(in).getCraftingRemainingItem().is(Items.GLASS_BOTTLE), "a stand keeps the bottle of " + in);
        for (var in : java.util.List.of(ModFirst.FIRST_LIQUID.get(), ModFirst.SEALED_FIRST_LIQUID.get()))
            h.assertTrue(io.github.rowena151.endoverhaul.brewer.Cultures.bottled(new ItemStack(in)).is(io.github.rowena151.endoverhaul.registry.ModBrewer.BOTTLED_CULTURE.get()), "an Ingestor multiplies " + in);
        // Plain chorus still makes the ordinary branch.
        ItemStack plain = brewing.mix(new ItemStack(Items.CHORUS_FRUIT), PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
        h.assertTrue(plain.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS).is(ModPotions.SHIFTING), "plain chorus left the ordinary branch");
        h.succeed();
    }

    @GameTest(template = "empty5")
    @SuppressWarnings("removal")
    public static void stabilisedChorusGoesStraightAhead(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        Vec3 at = h.absoluteVec(new Vec3(0.5, 1, 2.5));
        p.moveTo(at.x, at.y, at.z, -90, 0); // facing east (+x)
        p.setYHeadRot(-90);
        // A wall at the plot's edge: the fruit stops short of it rather than passing through.
        for (int y = 1; y <= 4; y++)
            for (int z = 0; z <= 4; z++) h.setBlock(new BlockPos(4, y, z), Blocks.GLASS);
        var to = io.github.rowena151.endoverhaul.item.StabilisedChorusFruitItem.target(h.getLevel(), p);
        h.assertTrue(to != null && to.z == at.z && to.x > at.x + 1, "not straight ahead: " + to + " from " + at);
        h.assertTrue(to.x < h.absoluteVec(new Vec3(4, 0, 0)).x, "it went through the wall: " + to);
        // A web ahead is no landing.
        h.setBlock(new BlockPos(3, 1, 2), Blocks.COBWEB);
        var avoid = io.github.rowena151.endoverhaul.item.StabilisedChorusFruitItem.target(h.getLevel(), p);
        h.assertTrue(avoid == null || avoid.x < h.absoluteVec(new Vec3(3, 0, 0)).x, "it landed in a web: " + avoid);
        h.succeed();
    }
}
