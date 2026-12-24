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
        // Aimed travel replaced the charges (2026-12-18): Sugar, Glowstone and Amethyst no longer brew into Phase.
        for (var item : new net.minecraft.world.item.Item[] {Items.SUGAR, Items.GLOWSTONE_DUST, Items.AMETHYST_SHARD})
            h.assertFalse(brewing.hasMix(potion(ModPotions.DIMENSIONAL_PHASE), new ItemStack(item)), item + " still brews into a Phase charge");
        // An old world's charged Phase loads as the one Phase.
        var reg = net.minecraft.core.registries.BuiltInRegistries.POTION;
        h.assertTrue(reg.get(EndOverhaul.id("dimensional_phase_double")) == ModPotions.DIMENSIONAL_PHASE.get(), "an old double charge id does not load as Phase");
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

    /** The two Shifting brews do what the fruit in them does: Shifting (Anchored) straight ahead, and Pinning holds against it. */
    @GameTest(template = "empty")
    public static void shiftingBrewsMoveTheDrinker(GameTestHelper h) {
        for (int z = 0; z <= 2; z++) h.setBlock(1, 1, z, net.minecraft.world.level.block.Blocks.END_STONE);
        var pig = h.spawn(EntityType.PIG, new BlockPos(1, 2, 0));
        pig.setNoAi(true);
        pig.setYRot(0);
        pig.setXRot(0);
        pig.addEffect(new net.minecraft.world.effect.MobEffectInstance(io.github.rowena151.endoverhaul.registry.ModOvercharge.PINNED, 200));
        var from = pig.position();
        for (var e : ModPotions.SHIFTING_ANCHORED.get().getEffects()) e.getEffect().value().applyInstantenousEffect(null, null, pig, 0, 1);
        h.assertTrue(pig.position().equals(from), "Pinning did not hold against Shifting (Anchored)");
        pig.removeAllEffects();
        for (var e : ModPotions.SHIFTING_ANCHORED.get().getEffects()) e.getEffect().value().applyInstantenousEffect(null, null, pig, 0, 1);
        var to = pig.position();
        pig.discard();
        var lith = h.spawn(io.github.rowena151.endoverhaul.registry.ModLith.LITH.get(), new BlockPos(1, 2, 0));
        h.assertFalse(ModPotions.SHIFT_AHEAD.get().blink(h.getLevel(), lith), "a Lith was blinked away");
        lith.discard();
        h.assertTrue(to.z - from.z > 1.5 && Math.abs(to.x - from.x) < 1, "Shifting (Anchored) went from " + from + " to " + to);
        h.assertFalse(ModPotions.SHIFTING.get().getEffects().isEmpty(), "Shifting does nothing");
        h.succeed();
    }
}
