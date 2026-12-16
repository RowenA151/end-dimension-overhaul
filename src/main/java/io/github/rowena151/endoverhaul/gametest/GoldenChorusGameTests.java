package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidAltarBlock;
import io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.overcharge.Charge;
import io.github.rowena151.endoverhaul.overcharge.GoldenChorus;
import io.github.rowena151.endoverhaul.overcharge.Overcharge;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModOvercharge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T16: the Golden Chorus Fruit and the points-of-interest altars. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class GoldenChorusGameTests {
    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    /** Mock players stay in the player list otherwise, and a far-off player despawns other tests' wild mobs. */
    private static void done(GameTestHelper h, ServerPlayer... players) {
        for (ServerPlayer p : players) h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static BlockPos spentAltar(GameTestHelper h, BlockPos rel) {
        h.setBlock(rel, ModEnchanting.VOID_ALTAR.get().defaultBlockState().setValue(VoidAltarBlock.SPENT, true));
        return h.absolutePos(rel);
    }

    /** A sneaking use of the held item on the block at {@code abs}, through the game's own path (so the event routing runs). */
    private static void sneakUse(ServerPlayer p, BlockPos abs) {
        p.setShiftKeyDown(true);
        p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
    }

    private static int count(ServerPlayer p, net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(item)) n += p.getInventory().getItem(i).getCount();
        return n;
    }

    @GameTest(template = "empty5", batch = "golden_chorus")
    public static void theFruitOverchargesAPotionOnceAtASpentAltar(GameTestHelper h) {
        ServerPlayer p = player(h);
        BlockPos altar = spentAltar(h, new BlockPos(2, 1, 2));
        p.setItemInHand(InteractionHand.MAIN_HAND, PotionContents.createItemStack(Items.POTION, Potions.STRENGTH));
        sneakUse(p, altar);
        h.assertTrue(!GoldenChorus.overcharged(p.getMainHandItem()), "a potion was overcharged with no Golden Chorus Fruit");
        p.getInventory().setItem(5, new ItemStack(ModOvercharge.GOLDEN_CHORUS_FRUIT.get(), 2));
        sneakUse(p, altar);
        ItemStack potion = p.getMainHandItem();
        h.assertTrue(GoldenChorus.overcharged(potion), "the potion was not overcharged");
        h.assertTrue(count(p, ModOvercharge.GOLDEN_CHORUS_FRUIT.get()) == 1, "the fruit was not spent (one of two)");
        MobEffectInstance e = potion.get(DataComponents.POTION_CONTENTS).getAllEffects().iterator().next();
        if (EndOverhaulConfig.overchargedPotionBoost() == EndOverhaulConfig.PotionBoost.AMPLIFIER)
            h.assertTrue(e.getAmplifier() == EndOverhaulConfig.overchargedPotionAmplifier() && e.getDuration() == 3600,
                    "Strength became amplifier " + e.getAmplifier() + " for " + e.getDuration() + " ticks");
        else
            h.assertTrue(e.getAmplifier() == 0 && e.getDuration() > 3600, "Strength lasts " + e.getDuration() + " ticks");
        h.assertTrue(potion.get(DataComponents.CUSTOM_NAME) != null, "the boosted potion lost its name");
        sneakUse(p, altar);
        h.assertTrue(count(p, ModOvercharge.GOLDEN_CHORUS_FRUIT.get()) == 1, "an overcharged potion took a second fruit");
        // A tool at the same altar still takes XP, never a fruit.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        p.setExperienceLevels(EndOverhaulConfig.overchargeCap());
        sneakUse(p, altar);
        h.assertTrue(Overcharge.charged(p.getMainHandItem()) && count(p, ModOvercharge.GOLDEN_CHORUS_FRUIT.get()) == 1,
                "a tool was not charged from levels, or took a fruit");
        done(h, p);
    }

    @GameTest(template = "empty5", batch = "golden_chorus")
    public static void anOverchargedFoodFillsMoreAndGivesItsBonus(GameTestHelper h) {
        ServerPlayer p = player(h);
        BlockPos altar = spentAltar(h, new BlockPos(2, 1, 2));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3));
        p.getInventory().setItem(5, new ItemStack(ModOvercharge.GOLDEN_CHORUS_FRUIT.get(), 1));
        sneakUse(p, altar);
        h.assertTrue(p.getMainHandItem().getCount() == 2 && !GoldenChorus.overcharged(p.getMainHandItem()), "the whole stack was overcharged, not one");
        ItemStack bread = ItemStack.EMPTY;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (GoldenChorus.overcharged(p.getInventory().getItem(i))) bread = p.getInventory().getItem(i);
        h.assertTrue(bread.is(Items.BREAD) && bread.getCount() == 1, "no single overcharged bread came back");
        h.assertTrue(count(p, ModOvercharge.GOLDEN_CHORUS_FRUIT.get()) == 0, "the fruit was not spent");
        // Eat it, as the game does: finish, then the finish event with the stack as it was.
        p.getFoodData().setFoodLevel(10);
        p.getFoodData().setSaturation(0);
        ItemStack before = bread.copy();
        ItemStack after = bread.finishUsingItem(p.level(), p);
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(p, before, 0, after));
        float plain = 5 * 0.6F * 2; // bread's own saturation
        float want = (float) Math.min(p.getFoodData().getFoodLevel(), plain + EndOverhaulConfig.overchargedFoodSaturation());
        h.assertTrue(Math.abs(p.getFoodData().getSaturationLevel() - want) < 0.01, "saturation " + p.getFoodData().getSaturationLevel() + ", wanted " + want);
        if (EndOverhaulConfig.overchargedFoodTicks() > 0 && "minecraft:regeneration".equals(EndOverhaulConfig.overchargedFoodEffect()))
            h.assertTrue(p.hasEffect(MobEffects.REGENERATION), "no Regeneration from the overcharged bread");
        done(h, p);
    }

    @GameTest(template = "empty5", batch = "golden_chorus")
    public static void eatingTheFruitBlinksWhereYouLookShortOfTheWallAndGivesAbsorption(GameTestHelper h) {
        for (int x = 0; x < 5; x++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        for (int y = 1; y < 4; y++)
            for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(4, y, z), Blocks.STONE);
        ServerPlayer p = player(h);
        Vec3 start = h.absoluteVec(new Vec3(0.5, 1, 2.5));
        p.moveTo(start.x, start.y, start.z, -90, 0); // facing +x, at the wall
        p.setYHeadRot(-90);
        p.setYBodyRot(-90);
        ItemStack fruit = new ItemStack(ModOvercharge.GOLDEN_CHORUS_FRUIT.get(), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, fruit);
        fruit.finishUsingItem(p.level(), p);
        Vec3 wall = h.absoluteVec(new Vec3(4, 1, 2.5));
        h.assertTrue(p.getX() > start.x + 1.5, "the fruit did not blink forward: x " + p.getX() + " from " + start.x);
        h.assertTrue(p.getX() + p.getBbWidth() / 2 <= wall.x + 1e-3, "the blink went into the wall: x " + p.getX());
        h.assertTrue(Math.abs(p.getZ() - start.z) < 0.01, "the blink was not straight along the look");
        h.assertTrue(p.hasEffect(MobEffects.ABSORPTION) || EndOverhaulConfig.goldenAbsorptionTicks() <= 0, "no Absorption from the fruit");
        h.assertTrue(fruit.getCount() == 1, "eating did not use the fruit");
        done(h, p);
    }

    @GameTest(template = "empty5", batch = "golden_chorus")
    public static void aPointOfInterestAltarIsSpentAndChargesAtFullStrength(GameTestHelper h) {
        BlockPos abs = h.absolutePos(new BlockPos(2, 1, 2));
        VoidAltarBlockEntity.placeSpent(h.getLevel(), abs, true);
        h.assertTrue(h.getLevel().getBlockState(abs).getValue(VoidAltarBlock.SPENT), "the placed altar is not spent");
        VoidAltarBlockEntity a = (VoidAltarBlockEntity) h.getLevel().getBlockEntity(abs);
        h.assertTrue(a.whole() && a.rune().isEmpty(), "the placed altar is not a whole runeless altar");
        // It survives a save and load.
        var tag = a.saveWithFullMetadata(h.getLevel().registryAccess());
        VoidAltarBlockEntity b = (VoidAltarBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(abs, h.getLevel().getBlockState(abs), tag, h.getLevel().registryAccess());
        h.assertTrue(b != null && b.whole(), "the whole flag was not saved");
        ServerPlayer p = player(h);
        int cap = EndOverhaulConfig.overchargeCap();
        p.setExperienceLevels(cap);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        a.charge(h.getLevel(), p, sword);
        Charge c = Overcharge.charge(sword);
        h.assertTrue(c != null && c.uses() == EndOverhaulConfig.overchargeUses(), "a point-of-interest altar gave " + (c == null ? 0 : c.uses()) + " uses, not a full charge");
        // A plain spent altar (a First village's) charges at the Decaying share.
        BlockPos plainAt = h.absolutePos(new BlockPos(0, 1, 0));
        VoidAltarBlockEntity.placeSpent(h.getLevel(), plainAt, false);
        ServerPlayer q = player(h);
        q.setExperienceLevels(cap);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        ((VoidAltarBlockEntity) h.getLevel().getBlockEntity(plainAt)).charge(h.getLevel(), q, axe);
        int want = Charge.uses(cap, cap, EndOverhaulConfig.overchargeUses(), EndOverhaulConfig.overchargeDecayingShare());
        h.assertTrue(Overcharge.charge(axe) != null && Overcharge.charge(axe).uses() == want, "a plain spent altar did not charge at the Decaying share");
        done(h, p, q);
    }
}
