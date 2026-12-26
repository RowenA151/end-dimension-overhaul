package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidAltarBlock;
import io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.overcharge.Charge;
import io.github.rowena151.endoverhaul.overcharge.Overcharge;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import io.github.rowena151.endoverhaul.registry.ModOvercharge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class OverchargeGameTests {
    private static Holder<Enchantment> ench(GameTestHelper h, ResourceKey<Enchantment> key) {
        return h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    private static VoidAltarBlockEntity spentAltar(GameTestHelper h, BlockPos at, boolean rune) {
        h.setBlock(at, ModEnchanting.VOID_ALTAR.get().defaultBlockState().setValue(VoidAltarBlock.SPENT, true));
        VoidAltarBlockEntity a = (VoidAltarBlockEntity) h.getBlockEntity(at);
        if (rune) a.setRune(Enchantments.EFFICIENCY);
        return a;
    }

    /** Whoever only watches keeps what they carry: their clicks reach the block's events all the same. */
    @GameTest(template = "empty5", batch = "overcharge")
    public static void aSpectatorChargesNothingAtAnAltar(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        spentAltar(h, at, true);
        ServerPlayer p = TestPlayers.survivor(h, new net.minecraft.world.phys.Vec3(2.5, 1, 2.5));
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(ench(h, Enchantments.EFFICIENCY), 5);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pick);
        p.setExperienceLevels(EndOverhaulConfig.overchargeCap());
        p.setShiftKeyDown(true);
        var click = new net.minecraft.world.phys.BlockHitResult(h.absolutePos(at).getCenter(), net.minecraft.core.Direction.UP, h.absolutePos(at), false);
        p.setGameMode(GameType.SPECTATOR);
        p.gameMode.useItemOn(p, h.getLevel(), pick, net.minecraft.world.InteractionHand.MAIN_HAND, click);
        h.assertTrue(Overcharge.charge(p.getMainHandItem()) == null, "a spectator charged a pickaxe");
        p.setGameMode(GameType.SURVIVAL);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, click);
        h.assertTrue(Overcharge.charge(p.getMainHandItem()) != null, "the same click in survival charged nothing");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "overcharge")
    public static void chargeScalesWithLevelsAndHalvesAtADecayingAltar(GameTestHelper h) {
        int cap = EndOverhaulConfig.overchargeCap(), base = EndOverhaulConfig.overchargeUses();
        h.assertTrue(Charge.uses(cap, cap, base, 1.0) == base && Charge.uses(cap / 2, cap, base, 1.0) == Math.round(base / 2.0),
                "the uses do not scale with the levels spent");
        h.assertTrue(Charge.uses(cap * 2, cap, base, 1.0) == base, "levels past the cap counted");
        var eff = ench(h, Enchantments.EFFICIENCY);
        ServerPlayer p = player(h);
        VoidAltarBlockEntity domain = spentAltar(h, new BlockPos(1, 1, 1), true);
        VoidAltarBlockEntity decaying = spentAltar(h, new BlockPos(3, 1, 3), false);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(eff, 5);
        p.setExperienceLevels(cap + 5);
        domain.use(h.getLevel(), p, pick);
        h.assertTrue(Overcharge.charge(pick) == null && p.experienceLevel == cap + 5, "a plain use (no sneak) on a spent altar charged");
        domain.charge(h.getLevel(), p, pick);
        Charge c = Overcharge.charge(pick);
        h.assertTrue(c != null && c.uses() == base, "a full charge at a Domain City's altar gave " + (c == null ? 0 : c.uses()) + " uses");
        h.assertTrue(p.experienceLevel == 5, "it took " + (cap + 5 - p.experienceLevel) + " levels, not the cap");
        h.assertTrue(c.capped() && Boolean.TRUE.equals(pick.get(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE)), "a cap charge not marked");
        domain.charge(h.getLevel(), p, pick);
        h.assertTrue(p.experienceLevel == 5 && Overcharge.charge(pick).uses() == base, "charging the same item again took levels or reset it");
        // Overcharged: the allow-listed enchantment counts deeper, and durability isn't spent.
        h.assertTrue(pick.getEnchantmentLevel(eff) == 5 + EndOverhaulConfig.overchargeDepth(), "Efficiency is not pushed past its level");
        pick.hurtAndBreak(3, h.getLevel(), p, i -> {});
        h.assertTrue(pick.getDamageValue() == 0 && Overcharge.charge(pick).uses() == base - 3, "uses were not spent point for point in place of durability");
        // A second item charged elsewhere drains the first.
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        p.getInventory().add(pick);
        p.setExperienceLevels(10);
        decaying.charge(h.getLevel(), p, sword);
        Charge s = Overcharge.charge(sword);
        int want = Charge.uses(10, cap, base, EndOverhaulConfig.overchargeDecayingShare());
        h.assertTrue(s != null && !s.capped(), "a 10-level charge marked as taken at the cap");
        h.assertTrue(s.uses() == want, "a Decaying City's altar gave " + (s == null ? 0 : s.uses()) + " uses, not " + want);
        p.tickCount = 20;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
        ItemStack held = ItemStack.EMPTY;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Items.DIAMOND_PICKAXE)) held = p.getInventory().getItem(i);
        h.assertTrue(!held.isEmpty(), "the pickaxe is not in the inventory");
        h.assertTrue(!Overcharge.charged(held), "the first item kept its charge after a second was charged");
        h.assertTrue(held.getEnchantmentLevel(eff) == 5, "a drained pickaxe still counts Efficiency deeper");
        // With no levels, nothing.
        p.setExperienceLevels(0);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        domain.charge(h.getLevel(), p, axe);
        h.assertTrue(!Overcharge.charged(axe), "a charge with no levels");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "overcharge_end")
    public static void aChargeUsedUpLeavesTheItemAsItWas(GameTestHelper h) {
        ServerPlayer p = player(h);
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.set(ModOvercharge.CHARGE.get(), new Charge(2, 2, 7, java.util.Optional.empty(), false, java.util.Optional.empty()));
        p.setData(ModOvercharge.CHARGE_ID, 7L);
        pick.hurtAndBreak(1, h.getLevel(), p, i -> {});
        pick.hurtAndBreak(1, h.getLevel(), p, i -> {});
        h.assertTrue(!Overcharge.charged(pick) && pick.get(ModOvercharge.CHARGE.get()) == null && pick.getDamageValue() == 0, "the charge did not run out cleanly");
        pick.hurtAndBreak(1, h.getLevel(), p, i -> {});
        h.assertTrue(pick.getDamageValue() == 1, "durability is still not spent after the charge");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
