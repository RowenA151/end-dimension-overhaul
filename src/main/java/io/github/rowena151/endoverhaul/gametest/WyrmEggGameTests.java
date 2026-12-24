package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.chorus.ChorusTreeFeature;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.entity.WyrmEggBlock;
import io.github.rowena151.endoverhaul.entity.WyrmNests;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Wyrm eggs and hatchlings: laid in a large chorus tree's crown by two Wyrms in an old living domain, never bred by hand. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class WyrmEggGameTests {
    private WyrmEggGameTests() {}

    private static final int HEIGHT = 16;

    /** The game-test world has no domains: a Heart's zone stands in for an old living one. */
    private static BlockPos heart(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 0, 2));
        HeartRegistry.get(h.getLevel().getServer()).add(h.getLevel().dimension().location().toString(), at);
        return at;
    }

    private static void unheart(GameTestHelper h, BlockPos at) {
        HeartRegistry.get(h.getLevel().getServer()).remove(h.getLevel().dimension().location().toString(), at);
    }

    /** Room round the trunk for the crown's arms and chorus, across and up. */
    private static final int SPREAD = 13, RISE = HEIGHT + 30;

    /**
     * A real large chorus tree on End Stone in the middle of the template, crown and all (arms, chorus, roots, litter),
     * as world gen grows it; the barrier walls and ceiling are taken away round it. Returns the top of its trunk.
     */
    private static BlockPos tree(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos base = new BlockPos(2, 1, 2);
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) h.setBlock(base.offset(dx, -1, dz), Blocks.END_STONE);
        BlockPos abs = h.absolutePos(base);
        for (BlockPos q : BlockPos.betweenClosed(abs.offset(-SPREAD, 0, -SPREAD), abs.offset(SPREAD, RISE, SPREAD)))
            if (level.getBlockState(q).is(Blocks.BARRIER)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        h.assertTrue(ChorusTreeFeature.grow(level, abs, level.random, HEIGHT, true), "the tree did not grow");
        return abs.above(HEIGHT - 1);
    }

    private static void clearTree(GameTestHelper h) {
        BlockPos abs = h.absolutePos(new BlockPos(2, 1, 2));
        for (BlockPos q : BlockPos.betweenClosed(abs.offset(-SPREAD, 0, -SPREAD), abs.offset(SPREAD, RISE, SPREAD)))
            if (!h.getLevel().getBlockState(q).isAir()) h.getLevel().setBlock(q, Blocks.AIR.defaultBlockState(), 2);
    }

    /** A wild adult Wyrm held still (NoAI) and kept (persistent). */
    private static Wyrm wyrm(GameTestHelper h, Vec3 at) {
        Wyrm w = wildWyrm(h, at);
        w.setPersistenceRequired();
        return w;
    }

    /** A wild Wyrm held still (NoAI), ethereal like any spawned one. */
    private static Wyrm wildWyrm(GameTestHelper h, Vec3 at) {
        Wyrm w = ModWyrms.WYRM.get().create(h.getLevel());
        w.moveTo(at.x, at.y, at.z, 0, 0);
        w.setNoAi(true);
        h.getLevel().addFreshEntity(w);
        return w;
    }

    /** Runs the egg's pending tick now: drops the scheduled one, then ticks the block as the scheduler would. */
    private static void tickEgg(GameTestHelper h, BlockPos egg) {
        var level = h.getLevel();
        level.getBlockTicks().clearArea(new BoundingBox(egg));
        level.getBlockState(egg).tick(level, egg, level.random);
    }

    private static boolean scheduled(GameTestHelper h, BlockPos egg) {
        return h.getLevel().getBlockTicks().hasScheduledTick(egg, ModWyrms.WYRM_EGG.get());
    }

    @GameTest(template = "empty5", batch = "wyrm_egg_lay")
    public static void twoWyrmsSharingALargeTreeInAnOldDomainLayAnEggInItsCrown(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos heart = heart(h);
        BlockPos top = tree(h);
        WyrmNests.get(level).forget(top, 128);
        Vec3 crown = Vec3.atCenterOf(top);
        Wyrm a = wyrm(h, crown.add(2, 3, 0)), b = null, young = null;
        try {
            h.assertTrue(WyrmNests.isCrown(level, top), "the top of the trunk is not a large tree's crown");
            h.assertFalse(WyrmNests.isCrown(level, top.below()), "a block inside the trunk counts as a crown");
            h.assertTrue(WyrmNests.oldLivingDomain(level, top), "the Heart's zone does not stand in for an old domain");
            h.assertTrue(WyrmNests.tryLay(level, a, true) == null, "a lone Wyrm laid an egg");
            // A hatchling is no mate.
            young = wyrm(h, crown.add(-2, 3, 0));
            young.setHatchling(true, top.above());
            h.assertTrue(WyrmNests.tryLay(level, a, true) == null, "a Wyrm and a hatchling laid an egg");
            b = wyrm(h, crown.add(-2, 3, 1));
            h.assertTrue(WyrmNests.tryLay(level, young, true) == null, "a hatchling laid an egg");
            BlockPos egg = WyrmNests.tryLay(level, a, true);
            h.assertTrue(egg != null, "two adult Wyrms in an old domain laid no egg");
            inCrown(h, egg, top);
            level.removeBlock(egg, false);
            h.assertTrue(WyrmNests.tryLay(level, b, true) == null, "the same tree took a second egg inside its cooldown");
            // The area's cap: areaCap recent nests nearby (other trees) keep a ready tree from taking one; one fewer lets it.
            WyrmNests nests = WyrmNests.get(level);
            nests.forget(top, 128);
            int cap = WyrmNests.areaCap(level, top); // not the plain config value: tests land anywhere, an Enhanced Grove included
            long now = level.getGameTime();
            for (int i = 1; i <= cap; i++) nests.record(top.below(i), now);
            h.assertTrue(WyrmNests.tryLay(level, a, true) == null, "a tree took an egg with " + cap + " nests already laid round it");
            nests.forget(top.below(cap), 0);
            BlockPos second = WyrmNests.tryLay(level, a, true);
            h.assertTrue(second != null, "a tree took no egg with the area under its cap");
            inCrown(h, second, top);
            level.removeBlock(second, false);
        } finally {
            WyrmNests.get(level).forget(top, 128);
            a.discard();
            if (b != null) b.discard();
            if (young != null) young.discard();
            unheart(h, heart);
            clearTree(h);
        }
        h.succeed();
    }

    /** Every great tree, whatever its height and wherever its limbs' crowns fall, leaves its trunk's top open to lay on, and is no Elder. */
    @GameTest(template = "empty5", batch = "wyrm_egg_tops")
    public static void everyGreatTreeLeavesItsTopOpenForAnEgg(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos abs = h.absolutePos(new BlockPos(2, 1, 2));
        clearTree(h);
        try {
            for (int i = 0; i < 20; i++) {
                int height = EndOverhaulConfig.treeHeightMin() + i % (EndOverhaulConfig.treeHeightMax() - EndOverhaulConfig.treeHeightMin() + 1);
                h.assertTrue(ChorusTreeFeature.grow(level, abs, net.minecraft.util.RandomSource.create(i), height, true), "tree " + i + " did not grow");
                BlockPos top = abs.above(height - 1), spot = WyrmNests.nestSpot(level, top);
                h.assertTrue(WyrmNests.isCrown(level, top), "tree " + i + ", " + height + " tall, has no crown at its top");
                h.assertTrue(top.above().equals(spot), "tree " + i + ", " + height + " tall, has no room on its top: " + spot);
                h.assertFalse(WyrmNests.isElderCrown(level, top), "tree " + i + ", " + height + " tall, passes for an Elder Pith");
                clearTree(h);
            }
        } finally {
            clearTree(h);
        }
        h.succeed();
    }

    /** An egg was laid in the crown: within nestReach of the trunk's top, on Pith or Chorus Wood. */
    private static void inCrown(GameTestHelper h, BlockPos egg, BlockPos top) {
        var level = h.getLevel();
        h.assertTrue(level.getBlockState(egg).is(ModWyrms.WYRM_EGG.get()), "no egg block where it was laid");
        int reach = EndOverhaulConfig.wyrmEggNestReach();
        h.assertTrue(Math.abs(egg.getX() - top.getX()) <= reach && Math.abs(egg.getZ() - top.getZ()) <= reach
                && egg.getY() >= top.getY() - reach && egg.getY() <= top.getY() + 1, "the egg is not in the crown: " + egg + ", trunk top " + top);
        BlockState under = level.getBlockState(egg.below());
        h.assertTrue(under.is(ModChorusWood.CHORUS_PITH.get()) || under.is(ModChorusWood.CHORUS_WOOD.get()), "the egg lies on " + under);
    }

    @GameTest(template = "empty5", batch = "wyrm_egg_cold")
    public static void noEggAndNoHatchingOutsideAnOldLivingDomain(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos top = tree(h);
        WyrmNests.get(level).forget(top, 128);
        Vec3 crown = Vec3.atCenterOf(top);
        Wyrm a = wyrm(h, crown.add(2, 3, 0)), b = wyrm(h, crown.add(-2, 3, 0));
        try {
            h.assertFalse(WyrmNests.oldLivingDomain(level, top), "the plain Overworld counts as an old domain");
            h.assertTrue(WyrmNests.tryLay(level, a, true) == null, "Wyrms laid an egg outside a living domain");
            // A moved egg (Silk Touch) stays cold outside one.
            BlockPos egg = top.above();
            level.setBlockAndUpdate(egg, ModWyrms.WYRM_EGG.get().defaultBlockState().setValue(WyrmEggBlock.HATCH, WyrmEggBlock.MAX_HATCH));
            h.assertFalse(WyrmEggBlock.advance(level, egg), "an egg hatched outside a living domain");
            h.assertTrue(level.getBlockState(egg).is(ModWyrms.WYRM_EGG.get()), "the cold egg is gone");
            level.removeBlock(egg, false);
        } finally {
            a.discard();
            b.discard();
            clearTree(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "wyrm_egg_hatch", timeoutTicks = 200)
    public static void aWarmEggCracksThenHatchesHatchlingsThatCoilRoundTheirTree(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos egg = h.absolutePos(new BlockPos(2, 2, 2));
        List<Wyrm> young = new ArrayList<>();
        BlockPos heart = heart(h);
        boolean hatched = false;
        try {
            level.setBlockAndUpdate(egg, ModWyrms.WYRM_EGG.get().defaultBlockState());
            h.assertTrue(scheduled(h, egg), "a placed egg has no hatching tick");
            // Each scheduled tick cracks a warm egg and schedules the next.
            for (int stage = 1; stage <= WyrmEggBlock.MAX_HATCH; stage++) {
                tickEgg(h, egg);
                h.assertTrue(level.getBlockState(egg).is(ModWyrms.WYRM_EGG.get()) && level.getBlockState(egg).getValue(WyrmEggBlock.HATCH) == stage,
                        "a warm egg's tick did not crack it to stage " + stage);
                h.assertTrue(scheduled(h, egg), "a cracked egg has no next tick");
            }
            // Cold (the Heart taken away), it waits: no crack, no hatching, but it asks again.
            unheart(h, heart);
            tickEgg(h, egg);
            h.assertTrue(level.getBlockState(egg).is(ModWyrms.WYRM_EGG.get()), "a cold egg hatched");
            h.assertTrue(scheduled(h, egg), "a cold egg stopped waiting");
            // Warm again, it goes on where it left off: its next tick hatches it.
            heart(h);
            tickEgg(h, egg);
            h.assertTrue(level.getBlockState(egg).isAir(), "the warmed egg did not hatch");
            young.addAll(level.getEntitiesOfClass(Wyrm.class, new AABB(egg).inflate(2)));
            h.assertTrue(young.size() >= EndOverhaulConfig.wyrmEggHatchMin() && young.size() <= EndOverhaulConfig.wyrmEggHatchMax(),
                    "the egg hatched " + young.size() + " Wyrms");
            for (Wyrm w : young) {
                h.assertTrue(w.isHatchling() && egg.equals(w.home()), "a hatchling has no tree");
                h.assertTrue(w.getAttributeValue(Attributes.SCALE) < 1.0 && w.getBbWidth() < ModWyrms.WYRM.get().getWidth(), "a hatchling is not small");
                h.assertTrue(w.shouldBeSaved() && !w.isPersistenceRequired(), "a hatchling would not be saved with its tree");
            }
            hatched = true;
        } finally {
            unheart(h, heart);
            if (!hatched) {
                young.forEach(Wyrm::discard);
                level.removeBlock(egg, false);
            }
        }
        int leash = EndOverhaulConfig.wyrmHatchlingLeash();
        h.runAfterDelay(150, () -> {
            try {
                for (Wyrm w : young)
                    h.assertTrue(w.isAlive() && w.distanceToSqr(Vec3.atCenterOf(egg)) <= (leash + 2.0) * (leash + 2.0),
                            "a hatchling strayed from its tree to " + w.position());
            } finally {
                young.forEach(Wyrm::discard);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "wyrm_egg_grow")
    public static void aHatchlingGrowsUpAndLeavesItsTree(GameTestHelper h) {
        BlockPos home = h.absolutePos(new BlockPos(2, 3, 2));
        Wyrm w = wildWyrm(h, Vec3.atCenterOf(home)); // not persistent: only being a hatchling keeps it
        w.setHatchling(true, home);
        h.assertTrue(w.shouldBeSaved() && w.requiresCustomPersistence(), "a wild hatchling would not be kept with its tree");
        // Kept through a save.
        CompoundTag tag = new CompoundTag();
        w.saveWithoutId(tag);
        Wyrm copy = ModWyrms.WYRM.get().create(h.getLevel());
        copy.load(tag);
        h.assertTrue(copy.isHatchling() && home.equals(copy.home()) && copy.getAttributeValue(Attributes.SCALE) < 1.0, "a saved hatchling came back grown");
        h.assertTrue(w.growTicks() == EndOverhaulConfig.wyrmHatchlingGrowTicks(), "a hatchling grows in " + w.growTicks() + " ticks, not the config's");
        w.setGrowTicks(3);
        h.succeedWhen(() -> {
            h.assertTrue(!w.isHatchling() && w.home() == null, "the hatchling never grew up");
            h.assertTrue(w.getAttributeValue(Attributes.SCALE) == 1.0, "the grown Wyrm is still small");
            h.assertTrue(!w.shouldBeSaved() && w.removeWhenFarAway(200 * 200), "the grown Wyrm is still kept, not ethereal");
            h.assertFalse(w.removeWhenFarAway(64 * 64), "a Wyrm 64 blocks off goes out like a lamp");
            w.discard();
        });
    }

    /**
     * An egg set down by hand is tended: its hatchlings are tended Wyrms, kept for good, and grown up they keep the
     * egg's spot as their home (through a save too) and never nest.
     */
    @GameTest(template = "empty5", batch = "wyrm_egg_tended")
    public static void anEggSetDownByHandHatchesTendedWyrmsThatStay(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos egg = h.absolutePos(new BlockPos(2, 2, 2));
        BlockState placed = ModWyrms.WYRM_EGG.get().getStateForPlacement(null);
        h.assertTrue(placed != null && placed.getValue(WyrmEggBlock.TENDED), "an egg set down by hand is not tended");
        h.assertFalse(ModWyrms.WYRM_EGG.get().defaultBlockState().getValue(WyrmEggBlock.TENDED), "a laid egg is tended");
        level.setBlockAndUpdate(egg, placed.setValue(WyrmEggBlock.HATCH, WyrmEggBlock.MAX_HATCH));
        BlockPos heart = heart(h);
        List<Wyrm> young = new ArrayList<>();
        try {
            young.addAll(WyrmEggBlock.hatch(level, egg));
        } finally {
            unheart(h, heart);
        }
        h.assertFalse(young.isEmpty(), "the tended egg hatched nothing");
        for (Wyrm w : young) {
            h.assertTrue(w.isHatchling() && w.isTended() && egg.equals(w.home()), "a hatchling from a set-down egg is not tended");
            h.assertTrue(w.isPersistenceRequired() && w.shouldBeSaved(), "a tended hatchling is not kept for good");
            w.setNoAi(true);
            w.setGrowTicks(2);
        }
        h.succeedWhen(() -> {
            for (Wyrm w : young) {
                h.assertTrue(!w.isHatchling(), "a tended hatchling never grew up");
                h.assertTrue(w.isTended() && egg.equals(w.home()), "a grown tended Wyrm lost its home");
                h.assertTrue(w.isPersistenceRequired() && w.shouldBeSaved(), "a grown tended Wyrm went ethereal");
                CompoundTag tag = new CompoundTag();
                w.saveWithoutId(tag);
                Wyrm copy = ModWyrms.WYRM.get().create(level);
                copy.load(tag);
                h.assertTrue(copy.isTended() && egg.equals(copy.home()) && copy.isPersistenceRequired(), "a tended Wyrm came back from a save untended");
                h.assertTrue(WyrmNests.tryLay(level, w, true) == null, "a tended Wyrm nested");
            }
            young.forEach(Wyrm::discard);
        });
    }

    /** A grown tended Wyrm fed Breath Gel sheds a Wyrm Scale at once, then takes nothing until its cooldown is out; a wild one never. */
    @GameTest(template = "empty5", batch = "wyrm_egg_gel")
    public static void aTendedWyrmShedsAScaleForBreathGel(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos home = h.absolutePos(new BlockPos(2, 3, 2));
        Wyrm tame = wyrm(h, Vec3.atCenterOf(home));
        Wyrm wild = wyrm(h, Vec3.atCenterOf(home).add(1, 0, 0));
        tame.setTended(home);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        ItemStack gel = new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get(), 3);
        try {
            h.assertFalse(wild.feedGel(level, p, gel), "a wild Wyrm shed for Breath Gel");
            h.assertTrue(gel.getCount() == 3, "a wild Wyrm took Breath Gel");
            h.assertTrue(tame.feedGel(level, p, gel), "a tended Wyrm did not shed for Breath Gel");
            h.assertTrue(gel.getCount() == 2, "the Breath Gel was not used up");
            var scales = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(home).inflate(3),
                    e -> e.getItem().is(io.github.rowena151.endoverhaul.registry.ModMaterials.WYRM_SCALE.get()));
            h.assertTrue(scales.size() == 1, "a tended Wyrm fed Breath Gel shed " + scales.size() + " scales");
            scales.forEach(net.minecraft.world.entity.Entity::discard);
            if (io.github.rowena151.endoverhaul.config.WyrmConfig.gelShedCooldownTicks() > 0) {
                h.assertFalse(tame.feedGel(level, p, gel), "a tended Wyrm shed again inside its cooldown");
                h.assertTrue(gel.getCount() == 2, "a tended Wyrm took Breath Gel inside its cooldown");
            }
            // Struck by a player, a tended Wyrm does not turn on them.
            tame.provoke(p);
            h.assertTrue(tame.state() == Wyrm.STATE_CALM, "a tended Wyrm turned on a player who struck it");
            // Led on a lead to a new spot and let go, it makes that its home.
            BlockPos moved = home.east(2);
            tame.setLeashedTo(p, false);
            tame.moveTo(Vec3.atBottomCenterOf(moved));
            tame.dropLeash(false, false);
            h.assertTrue(moved.equals(tame.home()), "a tended Wyrm let go off its lead kept its old home " + tame.home());
        } finally {
            tame.discard();
            wild.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void silkTouchMovesAWyrmEggAndBreakingItGivesNothing(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        BlockState state = ModWyrms.WYRM_EGG.get().defaultBlockState();
        h.setBlock(pos, state);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        p.setItemInHand(InteractionHand.MAIN_HAND, pick);
        List<ItemStack> plain = Block.getDrops(state, h.getLevel(), h.absolutePos(pos), null, p, pick);
        h.assertTrue(plain.isEmpty(), "breaking a Wyrm Egg dropped " + plain);
        pick.enchant(h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
        List<ItemStack> silk = Block.getDrops(state, h.getLevel(), h.absolutePos(pos), null, p, pick);
        h.assertTrue(silk.size() == 1 && silk.get(0).is(ModWyrms.WYRM_EGG_ITEM.get()), "Silk Touch dropped " + silk);
        h.succeed();
    }
}
