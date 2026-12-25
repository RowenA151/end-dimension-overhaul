package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.brewer.EndBrewer;
import io.github.rowena151.endoverhaul.brewer.HeldWatch;
import io.github.rowena151.endoverhaul.brewer.Ingestor;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a Brewer and an Ingestor are seen to do about their brew and about what somebody holds (brewer/BrewShow, HeldWatch). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class BrewerLifeGameTests {
    private static <T extends EndBrewer> T put(GameTestHelper h, EntityType<T> type) {
        MobLifeWaterGameTests.field(h, 8); // nothing left here of the test next door
        return MobLifeWaterGameTests.put(h, type, 2.5, 1, 2.5, -90);
    }

    private static ServerPlayer holding(GameTestHelper h, double x, ItemStack what) {
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(x, 1, 2.5));
        p.setItemInHand(InteractionHand.MAIN_HAND, what);
        return p;
    }

    private static void click(ServerPlayer p, EndBrewer b, ItemStack with) {
        p.setItemInHand(InteractionHand.MAIN_HAND, with);
        p.interactOn(b, InteractionHand.MAIN_HAND);
    }

    @GameTest(template = "empty5", batch = "brewlife_take", timeoutTicks = 60)
    public static void itTakesEachKindOfThingInItsOwnWay(GameTestHelper h) {
        record Case(net.minecraft.world.item.Item what, String clip) {}
        ServerPlayer p = holding(h, 4.5, ItemStack.EMPTY);
        for (Case c : List.of(new Case(Items.SUGAR, "take_sweet"), new Case(Items.SPIDER_EYE, "take_bitter"), new Case(Items.BLAZE_POWDER, "take_fizz"), new Case(Items.BROWN_MUSHROOM, "take_chew"), new Case(Items.STICK, "refuse"))) {
            EndBrewer b = put(h, ModBrewer.END_BREWER.get());
            b.setNoAi(true);
            click(p, b, new ItemStack(c.what));
            h.assertTrue(c.clip.equals(b.doing()), c.what + " was taken by " + b.doing());
            h.assertTrue(b.taken().is(c.what) == !c.clip.equals("refuse"), c.what + " is not seen going in");
            h.assertTrue((b.state() == EndBrewer.BREWING) == !c.clip.equals("refuse"), c.what + " did not brew at once");
            b.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "brewlife_brew", timeoutTicks = 600)
    public static void aBrewGoesThroughItsStagesAndItsClumpsAreCounted(GameTestHelper h) {
        EndBrewer b = put(h, ModBrewer.END_BREWER.get());
        ServerPlayer p = holding(h, 4.5, ItemStack.EMPTY);
        click(p, b, new ItemStack(Items.SUGAR));
        Set<Integer> stages = new LinkedHashSet<>(), shown = new LinkedHashSet<>();
        Set<String> did = new LinkedHashSet<>();
        double[] far = {-1};
        h.onEachTick(() -> {
            if (h.getTick() == 60) {
                h.assertTrue(b.taken().isEmpty(), "what it took is seen for ever");
                Vec3 off = h.absoluteVec(new Vec3(14, 1, 2.5));
                p.moveTo(off.x, off.y, off.z); // it is left alone with it
            }
            if (b.state() == EndBrewer.BREWING) {
                stages.add(EndBrewer.stage(b.brewed()));
                h.assertTrue(b.brewed() >= far[0], "its brew went backwards");
                far[0] = b.brewed();
            }
            if (b.doing() != null) did.add(b.doing());
            if (b.state() == EndBrewer.READY) shown.add(b.clumpsShown());
        });
        h.succeedWhen(() -> {
            h.assertTrue(b.state() == EndBrewer.READY && b.clumpsShown() == b.clumps() && b.doing() == null, "it is not done");
            h.assertTrue(stages.equals(Set.of(0, 1, 2, 3)), "stages seen: " + stages);
            h.assertTrue(did.contains("brew_done") && did.stream().filter(c -> c.startsWith("brew_")).count() >= 3, "all it did over its brew was " + did);
            h.assertTrue(shown.size() == b.clumps() + 1, "its clumps came not one by one: " + shown);
            // they can be taken as soon as they are there, and each that is taken is gone
            Vec3 near = h.absoluteVec(new Vec3(4.5, 1, 2.5));
            p.moveTo(near.x, near.y, near.z);
            int had = b.clumps();
            click(p, b, ItemStack.EMPTY);
            h.assertTrue(p.getMainHandItem().is(ModBrewer.POTION_CLUMP.get()) && b.clumpsShown() == had - 1 && "give_clump".equals(b.doing()), "a clump taken is not seen to be taken");
        });
    }

    /** The clumps are there when the state says so: what is seen of them never holds anybody up. */
    @GameTest(template = "empty5", batch = "brewlife_hasty", timeoutTicks = 60)
    public static void nobodyWaitsForItsClumpsToBeSeen(GameTestHelper h) {
        EndBrewer b = put(h, ModBrewer.END_BREWER.get());
        ServerPlayer p = holding(h, 4.5, ItemStack.EMPTY);
        click(p, b, new ItemStack(Items.SUGAR));
        b.hurry(1);
        h.runAfterDelay(4, () -> {
            for (int i = 0; i < EndOverhaulConfig.brewerClumps(); i++) {
                click(p, b, ItemStack.EMPTY);
                h.assertTrue(p.getMainHandItem().is(ModBrewer.POTION_CLUMP.get()), "clump " + i + " could not be taken yet");
            }
            h.assertTrue(b.state() == EndBrewer.IDLE && b.clumpsShown() == 0 && "give_last".equals(b.doing()), "it is not empty: " + b.doing());
            h.succeed();
        });
    }

    private static void sees(GameTestHelper h, EndBrewer b, ItemStack what, double x, HeldWatch.Thing thing, String clip, int heed) {
        ServerPlayer p = holding(h, x, what);
        boolean[] was = {false};
        int before = what.getCount();
        h.onEachTick(() -> was[0] |= HeldWatch.at(b) == thing && clip.equals(HeldWatch.clip(b)) && b.heed() == heed);
        h.succeedWhen(() -> {
            h.assertTrue(was[0], what + " is " + HeldWatch.at(b) + ", " + HeldWatch.clip(b));
            h.assertTrue(p.getMainHandItem().getCount() == before && b.getHealth() == b.getMaxHealth(), "something came of it");
        });
    }

    @GameTest(template = "empty5", batch = "brewlife_wants", timeoutTicks = 200)
    public static void itReachesForWhatItCanBrew(GameTestHelper h) {
        sees(h, put(h, ModBrewer.END_BREWER.get()), new ItemStack(Items.SUGAR), 4.5, HeldWatch.Thing.WANTED, "want_reach", HeldWatch.DRAWN);
    }

    @GameTest(template = "empty5", batch = "brewlife_dull", timeoutTicks = 200)
    public static void aPotionIsNothingToIt(GameTestHelper h) {
        sees(h, put(h, ModBrewer.END_BREWER.get()), PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS), 4.5, HeldWatch.Thing.DULL, "sniff_off", HeldWatch.FREE);
    }

    @GameTest(template = "empty5", batch = "brewlife_bottle", timeoutTicks = 200)
    public static void itPeersIntoAnEmptyBottle(GameTestHelper h) {
        sees(h, put(h, ModBrewer.END_BREWER.get()), new ItemStack(Items.GLASS_BOTTLE), 4.5, HeldWatch.Thing.BOTTLE, "peer_bottle", HeldWatch.DRAWN);
    }

    @GameTest(template = "empty5", batch = "brewlife_blade", timeoutTicks = 200)
    public static void itShrinksFromABlade(GameTestHelper h) {
        sees(h, put(h, ModBrewer.END_BREWER.get()), new ItemStack(Items.IRON_SWORD), 4.5, HeldWatch.Thing.BLADE, "shrink_blade", HeldWatch.WARY);
    }

    @GameTest(template = "empty5", batch = "brewlife_cage", timeoutTicks = 200)
    public static void itDoubtsACage(GameTestHelper h) {
        sees(h, put(h, ModBrewer.END_BREWER.get()), new ItemStack(ModBrewer.BREWER_CAGE_ITEM.get()), 4.5, HeldWatch.Thing.CAGE, "cage_doubt", HeldWatch.FREE);
    }

    @GameTest(template = "empty5", batch = "brewlife_offer", timeoutTicks = 200)
    public static void anEmptyHandIsShownItsClumps(GameTestHelper h) {
        EndBrewer b = put(h, ModBrewer.END_BREWER.get());
        ServerPlayer p = holding(h, 4.5, ItemStack.EMPTY);
        click(p, b, new ItemStack(Items.SUGAR));
        b.hurry(1);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        boolean[] was = {false};
        h.onEachTick(() -> was[0] |= HeldWatch.at(b) == HeldWatch.Thing.HAND && b.heed() == HeldWatch.OFFERS);
        h.succeedWhen(() -> h.assertTrue(was[0], "it does not hold them out: " + HeldWatch.at(b)));
    }

    @GameTest(template = "empty5", batch = "brewlife_bigwants", timeoutTicks = 300)
    public static void anIngestorBendsDownForASeed(GameTestHelper h) {
        sees(h, put(h, ModBrewer.INGESTOR.get()), new ItemStack(Items.CHORUS_FRUIT), 5.8, HeldWatch.Thing.WANTED, "reach_low", HeldWatch.DRAWN);
    }

    @GameTest(template = "empty5", batch = "brewlife_bigtake", timeoutTicks = 200)
    public static void anIngestorIsSeenToGrowWhatItWasFedAndBringItUp(GameTestHelper h) {
        Ingestor i = put(h, ModBrewer.INGESTOR.get());
        ServerPlayer p = holding(h, 5.8, ItemStack.EMPTY);
        click(p, i, new ItemStack(Items.CHORUS_FRUIT));
        h.assertTrue("eat".equals(i.doing()) && i.taken().is(Items.CHORUS_FRUIT) && i.seed().is(Items.CHORUS_FRUIT), "it does not eat its seed: " + i.doing());
        Vec3 off = h.absoluteVec(new Vec3(14, 1, 2.5));
        boolean[] grew = {false};
        h.runAfterDelay(90, () -> {
            p.moveTo(off.x, off.y, off.z);
            i.ageCulture(EndOverhaulConfig.ingestorGrowTicks());
        });
        h.onEachTick(() -> grew[0] |= "grow_one".equals(i.doing()));
        h.succeedWhen(() -> {
            h.assertTrue(grew[0] && i.stock() == 1, "it is not seen to grow it: " + i.doing() + ", " + i.stock());
            click(p, i, ItemStack.EMPTY);
            h.assertTrue("heave".equals(i.doing()) && p.getMainHandItem().is(Items.CHORUS_FRUIT), "it does not bring it up");
        });
    }

    @GameTest(template = "empty5", batch = "brewlife_bowls", timeoutTicks = 700)
    public static void twoBrewersShowEachOtherTheirBowls(GameTestHelper h) {
        two(h, "bowls", ModBrewer.END_BREWER.get());
    }

    @GameTest(template = "empty5", batch = "brewlife_bend", timeoutTicks = 1000)
    public static void anIngestorBendsDownToABrewer(GameTestHelper h) {
        two(h, "bend", ModBrewer.INGESTOR.get()); // it is the small one that goes up to the big one
    }

    private static void two(GameTestHelper h, String name, EntityType<? extends EndBrewer> whom) {
        MobLifeWaterGameTests.field(h, 14);
        EndBrewer a = MobLifeWaterGameTests.put(h, ModBrewer.END_BREWER.get(), 2.5, 1, -0.5, 0), b = MobLifeWaterGameTests.put(h, whom, 2.5, 1, 4.5, 0);
        boolean[] near = {false};
        h.onEachTick(() -> near[0] |= io.github.rowena151.endoverhaul.alive.Encounters.at(a, name) && a.distanceTo(b) < 0.8 + (a.getBbWidth() + b.getBbWidth()) / 2);
        MobLifeWaterGameTests.meet(h, name, a, b, () -> near[0] && !io.github.rowena151.endoverhaul.alive.Encounters.at(a, name));
    }
}
