package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.hoard.HoardCharges;
import io.github.rowena151.endoverhaul.hoard.HoardCrystalBlock;
import io.github.rowena151.endoverhaul.hoard.HoardSteeping;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlock;
import io.github.rowena151.endoverhaul.hoard.SteepedEndStoneBlockEntity;
import io.github.rowena151.endoverhaul.onlooker.KeptXp;
import io.github.rowena151.endoverhaul.registry.ModHoard;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Hoard Crystal: XP for each charge when mined, itself with Silk Touch; made and filled by pouring levels in, never for a gain. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class HoardGameTests {
    private static ItemStack pick(GameTestHelper h, net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> e, int lvl) {
        ItemStack s = new ItemStack(Items.IRON_PICKAXE);
        if (e != null) s.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(e), lvl);
        return s;
    }

    /** Each charge gives 20 to 40 XP, Fortune lifts that toward 40 and no level of it goes past; Silk Touch gives the block instead. */
    @GameTest(template = "empty5", batch = "hoard")
    public static void hoardCrystalDropsXpForEachChargeAndSilkTouchKeepsThem(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        ItemStack plain = pick(h, null, 0), silk = pick(h, Enchantments.SILK_TOUCH, 1);
        int lo = EndOverhaulConfig.hoardCrystalXpMin(), hi = Math.min(EndOverhaulConfig.hoardCrystalXpMax(), EndOverhaulConfig.hoardCrystalChargeXp());
        for (int charges = 1; charges <= HoardCharges.MAX; charges++) {
            h.setBlock(at, HoardCrystalBlock.with(charges));
            var state = h.getBlockState(at);
            h.assertTrue(Block.getDrops(state, level, abs, null, null, plain).isEmpty(), "plain pickaxe dropped items");
            var drops = Block.getDrops(state, level, abs, null, null, silk);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(ModHoard.HOARD_CRYSTAL_ITEM.get()), "Silk Touch dropped " + drops);
            h.assertTrue(HoardCrystalBlock.charges(drops.get(0)) == charges, "Silk Touch kept " + HoardCrystalBlock.charges(drops.get(0)) + " of " + charges + " charges");
            boolean found = charges == EndOverhaulConfig.hoardCrystalFoundCharges();
            h.assertTrue(ItemStack.isSameItemSameComponents(drops.get(0), new ItemStack(ModHoard.HOARD_CRYSTAL_ITEM.get())) == found, charges + " charges: stacks with one from a chest: " + !found);
            for (int fortune : new int[] {0, 1, 2, 3, 10, 255}) {
                ItemStack tool = fortune == 0 ? plain : pick(h, Enchantments.FORTUNE, fortune);
                int least = HoardCharges.least(fortune, EndOverhaulConfig.hoardCrystalFortuneFull(), lo, hi);
                for (int i = 0; i < 10; i++) {
                    int xp = EnchantmentHelper.processBlockExperience(level, tool, state.getExpDrop(level, abs, null, null, tool));
                    h.assertTrue(xp >= charges * least && xp <= charges * hi, charges + " charges with Fortune " + fortune + " gave " + xp);
                }
            }
            h.assertTrue(EnchantmentHelper.processBlockExperience(level, silk, state.getExpDrop(level, abs, null, null, silk)) == 0, "Silk Touch gave XP too");
        }
        h.succeed();
    }

    /** A crystal set down from an item has the charges the item says, one from a chest four. */
    @GameTest(template = "empty5", batch = "hoard")
    public static void aHoardCrystalSetDownHasTheChargesItWasTakenWith(GameTestHelper h) {
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(2.5, 1, 0.5));
        h.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        BlockPos at = new BlockPos(2, 1, 2);
        for (ItemStack s : List.of(HoardCrystalBlock.stack(1), HoardCrystalBlock.stack(16), new ItemStack(ModHoard.HOARD_CRYSTAL_ITEM.get()))) {
            int charges = HoardCrystalBlock.charges(s);
            h.setBlock(at, Blocks.AIR);
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            s.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(h.absolutePos(at.below())).add(0, 0.5, 0), Direction.UP, h.absolutePos(at.below()), false)));
            h.assertTrue(h.getBlockState(at).is(ModHoard.HOARD_CRYSTAL.get()) && h.getBlockState(at).getValue(HoardCrystalBlock.CHARGES) == charges, "set down with " + charges + ": " + h.getBlockState(at));
            int light = h.getBlockState(at).getLightEmission(h.getLevel(), h.absolutePos(at));
            h.assertTrue(light == HoardCharges.light(charges, EndOverhaulConfig.hoardCrystalLight(), EndOverhaulConfig.hoardCrystalFullLight()), charges + " charges shine with " + light);
        }
        h.succeed();
    }

    /**
     * XP is never gained by pouring and mining: stone to a full crystal, then really mined, with no Fortune, vanilla's most
     * and the levels other mods give. With Fortune III every point comes back.
     */
    @GameTest(template = "empty5", batch = "hoard_bank", timeoutTicks = 200)
    public static void pouringACrystalFullAndMiningItNeverGainsXp(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(2.5, 1, 0.5));
        for (int fortune : new int[] {0, 1, 3, 10, 255})
            for (int full : new int[] {0, 1, 12}) { // charges added to a new one
                h.setBlock(at, Blocks.END_STONE);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                KeptXp.setPoints(p, 5000);
                for (int i = 0; i < 60 && !h.getBlockState(at).is(ModHoard.HOARD_CRYSTAL.get()); i++) HoardSteeping.pour(level, abs, p);
                int made = h.getBlockState(at).getValue(HoardCrystalBlock.CHARGES);
                for (int i = 0; i < full; i++) h.assertTrue(HoardSteeping.charge(level, abs, p), "charge " + (made + i + 1) + " did not go in");
                long spent = 5000 - KeptXp.points(p);
                h.assertTrue(h.getBlockState(at).getValue(HoardCrystalBlock.CHARGES) == made + full, "it holds " + h.getBlockState(at));
                h.assertTrue(spent >= HoardSteeping.need() + full * EndOverhaulConfig.hoardCrystalChargeXp() - 1, made + full + " charges for " + spent + " XP");
                p.setItemInHand(InteractionHand.MAIN_HAND, fortune == 0 ? pick(h, null, 0) : pick(h, Enchantments.FORTUNE, fortune));
                h.assertTrue(p.gameMode.destroyBlock(abs), "it could not be mined");
                var orbs = level.getEntitiesOfClass(ExperienceOrb.class, new AABB(abs).inflate(3));
                int back = orbs.stream().mapToInt(HoardGameTests::worth).sum();
                orbs.forEach(ExperienceOrb::discard);
                h.assertTrue(back > 0 && back <= spent, "Fortune " + fortune + ": " + back + " XP back for " + spent);
                if (fortune >= 3) h.assertTrue(back >= spent - 1, "Fortune " + fortune + " gave back only " + back + " of " + spent);
            }
        h.succeed();
    }

    /** Sneaking with empty hands adds a charge for exactly its price, and nothing without it, past the last, or with something in hand. */
    @GameTest(template = "empty5", batch = "hoard_bank", timeoutTicks = 200)
    public static void sneakUsingACrystalWithEmptyHandsAddsAChargeForItsPrice(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(2.5, 1, 0.5));
        int cost = EndOverhaulConfig.hoardCrystalChargeXp();
        h.setBlock(at, HoardCrystalBlock.with(14));
        KeptXp.setPoints(p, 3L * cost + 7);
        use(h, p, abs);
        h.assertTrue(charges(h, at) == 14 && KeptXp.points(p) == 3L * cost + 7, "it took XP from someone who did not sneak");
        p.setShiftKeyDown(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        use(h, p, abs);
        h.assertTrue(charges(h, at) == 14, "it was filled with a full hand");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(h, p, abs);
        h.assertTrue(charges(h, at) == 15 && KeptXp.points(p) == 2L * cost + 7, "one charge: " + charges(h, at) + ", " + KeptXp.points(p) + " XP left");
        use(h, p, abs);
        use(h, p, abs);
        h.assertTrue(charges(h, at) == 16 && KeptXp.points(p) == cost + 7L, "a full one took more: " + charges(h, at) + ", " + KeptXp.points(p) + " XP left");
        h.setBlock(at, HoardCrystalBlock.with(3));
        KeptXp.setPoints(p, cost - 1);
        use(h, p, abs);
        h.assertTrue(charges(h, at) == 3 && KeptXp.points(p) == cost - 1, "it took part of a charge");
        h.succeed();
    }

    private static int charges(GameTestHelper h, BlockPos at) {
        return h.getBlockState(at).getValue(HoardCrystalBlock.CHARGES);
    }

    private static void use(GameTestHelper h, ServerPlayer p, BlockPos abs) {
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false));
    }

    @GameTest(template = "empty5", batch = "hoard")
    public static void pouringLevelsIntoEndStoneSetsItIntoACrystal(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        h.setBlock(at, Blocks.END_STONE);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        // with no levels, nothing happens
        h.assertFalse(HoardSteeping.pour(level, abs, player), "poured with no levels");
        h.assertBlockPresent(Blocks.END_STONE, at);
        player.giveExperienceLevels(30);
        player.giveExperiencePoints(5); // part of a bar too: nothing of it may be lost
        int before = HoardSteeping.totalPoints(player);
        h.assertTrue(HoardSteeping.pour(level, abs, player), "first pour");
        h.assertBlockPresent(ModHoard.STEEPED_END_STONE.get(), at);
        h.assertTrue(player.experienceLevel == 29, "took one level: " + player.experienceLevel);
        int held = ((SteepedEndStoneBlockEntity) level.getBlockEntity(abs)).points();
        h.assertTrue(held > 0 && held < EndOverhaulConfig.hoardCrystalSteepXp(), "held " + held);
        int pours = 1;
        while (level.getBlockState(abs).is(ModHoard.STEEPED_END_STONE.get()) && pours < 40) {
            HoardSteeping.pour(level, abs, player);
            pours++;
        }
        h.assertBlockPresent(ModHoard.HOARD_CRYSTAL.get(), at);
        h.assertTrue(charges(h, at) == HoardCharges.steeped(EndOverhaulConfig.hoardCrystalSteepXp(), EndOverhaulConfig.hoardCrystalChargeXp()), "it set with " + charges(h, at) + " charges");
        int spent = before - HoardSteeping.totalPoints(player);
        int need = HoardSteeping.need();
        // the cost and no more: the last level's overflow came back (give or take rounding of the XP bar)
        h.assertTrue(Math.abs(spent - need) <= 1, "spent " + spent + " for " + need);
        // no orbs left behind by the stone that set
        h.assertTrue(level.getEntitiesOfClass(ExperienceOrb.class, new AABB(abs).inflate(3)).isEmpty(), "orbs spilled when it set");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "hoard")
    public static void breakingSteepedStoneGivesBackWhatItHolds(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        h.setBlock(at, ModHoard.STEEPED_END_STONE.get().defaultBlockState().setValue(SteepedEndStoneBlock.STAGE, 2));
        ((SteepedEndStoneBlockEntity) level.getBlockEntity(abs)).setPoints(70);
        var drops = Block.getDrops(h.getBlockState(at), level, abs, level.getBlockEntity(abs), null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.get(0).is(io.github.rowena151.endoverhaul.registry.ModEndStone.END_COBBLESTONE.asItem()), "dropped " + drops);
        level.destroyBlock(abs, false);
        int orbs = level.getEntitiesOfClass(ExperienceOrb.class, new AABB(abs).inflate(3)).stream().mapToInt(HoardGameTests::worth).sum();
        h.assertTrue(orbs == 70, "gave back " + orbs);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "hoard")
    public static void aCreativePourSetsTheStoneAndStoresNothing(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2), abs = h.absolutePos(at);
        h.setBlock(at, Blocks.END_STONE);
        var player = h.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        h.assertTrue(HoardSteeping.pour(level, abs, player), "creative pour");
        h.assertBlockPresent(ModHoard.HOARD_CRYSTAL.get(), at);
        h.assertTrue(level.getEntitiesOfClass(ExperienceOrb.class, new AABB(abs).inflate(3)).isEmpty(), "creative pour made orbs");
        h.succeed();
    }

    /** An orb's whole worth: award() can fold equal orbs into one with a count, which getValue doesn't show. */
    private static int worth(ExperienceOrb orb) {
        var tag = new net.minecraft.nbt.CompoundTag();
        orb.addAdditionalSaveData(tag);
        return orb.getValue() * Math.max(1, tag.getInt("Count"));
    }
}
