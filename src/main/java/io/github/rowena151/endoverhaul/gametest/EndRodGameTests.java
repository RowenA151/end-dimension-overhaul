package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.first.Wayfinder;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lattice.FirstWellSites;
import io.github.rowena151.endoverhaul.lift.EndRodUses;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import java.util.ArrayList;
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
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** End Rod uses (2026-12-16): Wayfinder stones, mote perches, Puffwisp roosts, spectral arrows. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class EndRodGameTests {
    private EndRodGameTests() {}

    private static final BlockPos ROD = new BlockPos(2, 3, 2);

    @GameTest(template = "empty5", batch = "endrods")
    public static void aRodOnAWayfinderStonePointsToTheNearestWell(GameTestHelper h) {
        h.setBlock(ROD.below(2), Blocks.OBSIDIAN);
        h.setBlock(ROD.below(), Blocks.CRYING_OBSIDIAN);
        h.setBlock(ROD, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.DOWN));
        BlockPos at = h.absolutePos(ROD);
        h.assertTrue(EndRodUses.onWayfinderStone(h.getLevel(), at), "crying obsidian on obsidian is not a Wayfinder stone");
        long seed = h.getLevel().getSeed();
        if (EndOverhaulConfig.latticeTravel()) { // with gate travel on it points to gates (SmokeTest covers the End)
            h.succeed();
            return;
        }
        var target = EndRodUses.orient(h.getLevel(), at);
        h.assertTrue(target == null || target.kind() == io.github.rowena151.endoverhaul.lattice.Locators.Kind.WELL, "with gate travel off the rod points to " + target);
        // Worked out apart from the code under test: the nearest well past the ignore distance, by the larger axis.
        FirstWellSites.Site want = null;
        for (FirstWellSites.Site o : EndLattice.wells(seed).near(at.getX(), at.getZ(), EndOverhaulConfig.wellWayfinderRange()))
            if (o.distance(at.getX(), at.getZ()) >= EndOverhaulConfig.rodWayfinderIgnoreWithin() && io.github.rowena151.endoverhaul.first.Wells.stands(h.getLevel(), o)
                    && (want == null || o.distance(at.getX(), at.getZ()) < want.distance(at.getX(), at.getZ()))) want = o;
        h.assertTrue(target == null ? want == null : want != null && target.x() == want.x() && target.z() == want.z(), "found well " + target + ", expected " + want);
        Direction d = h.getBlockState(ROD).getValue(EndRodBlock.FACING);
        Direction expected = want == null ? Direction.UP
                : Math.abs(want.x() - at.getX()) >= Math.abs(want.z() - at.getZ()) ? (want.x() > at.getX() ? Direction.EAST : Direction.WEST)
                : (want.z() > at.getZ() ? Direction.SOUTH : Direction.NORTH);
        h.assertTrue(d == expected, "the rod points " + d + ", the well is " + expected);
        h.assertTrue(Wayfinder.pointing(10, -3) == Direction.EAST && Wayfinder.pointing(-2, -9) == Direction.NORTH, "pointing by the larger axis");
        // A village's stone has a purpur pillar between the obsidian and the crying obsidian.
        h.setBlock(ROD.below(2), Blocks.PURPUR_PILLAR);
        h.setBlock(ROD.below(3), Blocks.OBSIDIAN);
        h.assertTrue(EndRodUses.onWayfinderStone(h.getLevel(), at), "a village-style stone (purpur pillar between) does not count");
        // On plain stone it is just a rod.
        h.setBlock(ROD.below(), Blocks.STONE);
        h.assertFalse(EndRodUses.onWayfinderStone(h.getLevel(), at), "stone counted as a Wayfinder stone");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "endrods")
    public static void aMotePerchesOnAnEndRodAndDoesNotFade(GameTestHelper h) {
        h.setBlock(ROD, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        VoidMote m = h.spawn(ModMotes.VOID_MOTE.get(), new BlockPos(0, 2, 0));
        m.checkPerch();
        h.assertTrue(h.absolutePos(ROD).equals(m.perch()), "the mote did not perch on the rod: " + m.perch());
        h.assertTrue(m.home().equals(h.absolutePos(ROD.above())), "a perched mote's home is not the rod's tip: " + m.home());
        h.assertFalse(m.removeWhenFarAway(10000), "a perched mote would despawn");
        // Its first few ticks still count (so a released mote plays its rise); after that its age holds.
        int[] age = new int[1];
        h.runAfterDelay(10, () -> age[0] = m.age());
        h.runAfterDelay(30, () -> {
            h.assertTrue(m.age() == age[0], "a perched mote aged from " + age[0] + " to " + m.age());
            h.setBlock(ROD, Blocks.AIR);
            m.checkPerch();
            h.assertTrue(m.perch() == null, "the mote kept a perch on a broken rod");
            m.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "endrods")
    public static void anEndRodHoldsOnlySoManyMotes(GameTestHelper h) {
        h.setBlock(ROD, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        int cap = EndOverhaulConfig.rodMotesPerRod();
        List<VoidMote> motes = new ArrayList<>();
        for (int i = 0; i <= cap; i++) {
            VoidMote m = h.spawn(ModMotes.VOID_MOTE.get(), new BlockPos(0, 2, 0));
            m.checkPerch();
            motes.add(m);
        }
        long perched = motes.stream().filter(m -> m.perch() != null).count();
        h.assertTrue(perched == cap, perched + " motes perched on one rod, cap " + cap);
        motes.forEach(VoidMote::discard);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "endrods")
    public static void aPuffwispRoostsAboutAnEndRod(GameTestHelper h) {
        h.setBlock(ROD, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        Puffwisp p = h.spawn(ModPuffwisps.PUFFWISP.get(), new BlockPos(0, 3, 0));
        p.checkRoost();
        BlockPos rod = h.absolutePos(ROD);
        h.assertTrue(rod.equals(p.roost()), "the Puffwisp did not roost at the rod: " + p.roost());
        double r = EndOverhaulConfig.rodPuffwispRoostRadius(), top = Math.max(1.5, EndOverhaulConfig.rodPuffwispRoostHeight());
        for (int i = 0; i < 50; i++) {
            Vec3 t = p.roostTarget(rod);
            h.assertTrue(Math.abs(t.x - rod.getX() - 0.5) <= r && Math.abs(t.z - rod.getZ() - 0.5) <= r, "a roost drift strays sideways: " + t);
            h.assertTrue(t.y >= rod.getY() + 1.5 && t.y <= rod.getY() + top, "a roost drift strays up or down: " + t);
        }
        h.setBlock(ROD, Blocks.AIR);
        p.checkRoost();
        h.assertTrue(p.roost() == null, "the Puffwisp kept a roost at a broken rod");
        p.discard();
        // One cruising high over the rod still finds it (it looks further down than up).
        h.setBlock(ROD, Blocks.END_ROD.defaultBlockState().setValue(EndRodBlock.FACING, Direction.UP));
        Puffwisp high = h.spawn(ModPuffwisps.PUFFWISP.get(), new BlockPos(0, 3 + Math.min(14, EndOverhaulConfig.rodPuffwispLureDepth()), 0));
        high.checkRoost();
        h.assertTrue(rod.equals(high.roost()), "a Puffwisp cruising over the rod did not roost at it: " + high.roost());
        high.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "endrods")
    public static void anEndRodFletchesSpectralArrows(GameTestHelper h) {
        ItemStack a = new ItemStack(Items.ARROW), r = new ItemStack(Items.END_ROD), e = ItemStack.EMPTY;
        var in = CraftingInput.of(3, 3, List.of(e, a, e, a, r, a, e, a, e));
        ItemStack out = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel())
                .map(x -> x.value().assemble(in, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        h.assertTrue(out.is(Items.SPECTRAL_ARROW) && out.getCount() == 4, "four arrows round an End Rod made " + out);
        h.succeed();
    }
}
