package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity;
import io.github.rowena151.endoverhaul.enchant.VoidEnchanting;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class LootGameTests {
    private static Holder<Enchantment> ench(GameTestHelper h, ResourceKey<Enchantment> key) {
        return h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
    }

    private static ItemStack voidOf(Holder<Enchantment> e) {
        ItemStack s = new ItemStack(ModEnchanting.VOID_ENCHANTMENT_ITEM.get());
        s.set(ModEnchanting.VOID_ENCHANTMENT.get(), e);
        return s;
    }

    @GameTest(template = "empty5")
    public static void aVoidEnchantmentRaisesOneAboveMaxOnTheOtherHand(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        var p = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        p.setItemInHand(InteractionHand.MAIN_HAND, voidOf(sharp));
        p.setItemInHand(InteractionHand.OFF_HAND, sword);
        p.getItemInHand(InteractionHand.MAIN_HAND).use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getItemInHand(InteractionHand.OFF_HAND).getEnchantments().getLevel(sharp) == 6, "the sword is not Sharpness VI");
        h.assertTrue(p.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(), "the Void Enchantment was not used up");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aRefusedVoidEnchantmentKeepsTheClick(GameTestHelper h) {
        var p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "void_tester"));
        p.setItemInHand(InteractionHand.MAIN_HAND, voidOf(ench(h, Enchantments.SHARPNESS)));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND_CHESTPLATE));
        var result = p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(result.consumesAction(), "a refused Void Enchantment let the click fall through: " + result);
        h.assertTrue(p.getOffhandItem().is(Items.DIAMOND_CHESTPLATE) && p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty(),
                "the chestplate was put on");
        h.assertTrue(!p.getMainHandItem().isEmpty(), "a refused Void Enchantment was used up");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aVoidEnchantmentRefusesWhatPlusOneWouldNotMean(GameTestHelper h) {
        var sharp = ench(h, Enchantments.SHARPNESS);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        h.assertTrue(VoidEnchanting.check(ench(h, Enchantments.MENDING), sword) == VoidEnchanting.Result.NOT_ALLOWED, "Mending allowed");
        h.assertTrue(VoidEnchanting.check(ench(h, Enchantments.SILK_TOUCH), new ItemStack(Items.DIAMOND_PICKAXE)) == VoidEnchanting.Result.NOT_ALLOWED, "Silk Touch allowed");
        h.assertTrue(VoidEnchanting.check(sharp, new ItemStack(Items.BOOK)) == VoidEnchanting.Result.BOOK, "a book took it");
        h.assertTrue(VoidEnchanting.check(sharp, new ItemStack(Items.DIAMOND_PICKAXE)) == VoidEnchanting.Result.UNSUPPORTED, "a pickaxe took Sharpness");
        sword.enchant(ench(h, Enchantments.SMITE), 5);
        h.assertTrue(VoidEnchanting.check(sharp, sword) == VoidEnchanting.Result.CONFLICT, "Sharpness over Smite");
        ItemStack done = new ItemStack(Items.DIAMOND_SWORD);
        h.assertTrue(VoidEnchanting.apply(sharp, done) == VoidEnchanting.Result.APPLIED, "a clean sword refused");
        h.assertTrue(VoidEnchanting.check(sharp, done) == VoidEnchanting.Result.ALREADY, "applied twice");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aCrackedVaultOpensOncePerPlayer(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModEnchanting.CRACKED_VAULT.get());
        var v = (CrackedVaultBlockEntity) h.getBlockEntity(at);
        var p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "vault_tester"));
        var abs = h.absolutePos(at);
        v.open(h.getLevel(), p, net.minecraft.core.Direction.NORTH);
        int first = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(3)).size();
        h.assertTrue(first > 0, "the vault gave nothing");
        h.assertTrue(v.hasOpenedFor(p.getUUID()), "the vault forgot the player");
        v.open(h.getLevel(), p, net.minecraft.core.Direction.NORTH);
        int second = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(3)).size();
        h.assertTrue(second == first, "the vault opened twice for one player");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "guarded_vault", timeoutTicks = 400)
    public static void aGuardedVaultOpensWhenItsGuardsAreDead(GameTestHelper h) {
        TestChunks.force(h, (int) io.github.rowena151.endoverhaul.config.EndOverhaulConfig.vaultGuardRadius() + (int) io.github.rowena151.endoverhaul.config.EndOverhaulConfig.vaultGuardStray() + 1);
        // it tells nothing until the creatures of all its watch are loaded, some ticks after the chunks
        h.startSequence().thenWaitUntil(() -> h.assertTrue(io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity.guards(h.getLevel(), h.absolutePos(new BlockPos(2, 1, 2))) >= 0,
                "the creatures round the vault are not loaded")).thenExecute(() -> guardsThenOpens(h));
    }

    private static void guardsThenOpens(GameTestHelper h) {
        var l = h.getLevel();
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModEnchanting.GUARDED_VAULT.get());
        var abs = h.absolutePos(at);
        // Only our own guard: shulkers left by other tests on the grid must not keep this vault shut.
        for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity.guardArea(abs),
                io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity::isGuard)) e.discard();
        var shulker = h.spawn(net.minecraft.world.entity.EntityType.SHULKER, new BlockPos(0, 1, 0));
        shulker.setPersistenceRequired();
        @SuppressWarnings("removal") var p = h.makeMockServerPlayerInLevel();
        try {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false);
            h.assertTrue(io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity.guards(l, abs) == 1, "the vault does not see exactly its one guard");
            l.getBlockState(abs).useWithoutItem(l, p, hit);
            AABB around = new AABB(abs).inflate(3);
            h.assertTrue(l.getEntitiesOfClass(ItemEntity.class, around).isEmpty(), "a Guarded Vault opened while its guard lived");
            h.assertTrue(l.getBlockState(abs).getValue(io.github.rowena151.endoverhaul.block.GuardedVaultBlock.SEALED), "the vault unsealed with a guard alive");
            shulker.kill();
            for (var e : l.getEntitiesOfClass(ItemEntity.class, around)) e.discard(); // the guard's own drops
            l.getBlockState(abs).useWithoutItem(l, p, hit);
            int first = l.getEntitiesOfClass(ItemEntity.class, around).size();
            h.assertTrue(!l.getBlockState(abs).getValue(io.github.rowena151.endoverhaul.block.GuardedVaultBlock.SEALED), "the chains held with the guard dead");
            h.assertTrue(first > 0, "the opened vault gave nothing");
            l.getBlockState(abs).useWithoutItem(l, p, hit);
            h.assertTrue(l.getEntitiesOfClass(ItemEntity.class, around).size() == first, "it opened twice for one player");
            // A decaying city cracks it, and who looted it stays looted.
            io.github.rowena151.endoverhaul.city.CityRuntimeDecay.crackVault(l, abs, l.getBlockState(abs));
            h.assertTrue(l.getBlockEntity(abs) instanceof CrackedVaultBlockEntity c && !(c instanceof io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity)
                    && c.hasOpenedFor(p.getUUID()), "decay did not leave a Cracked Vault that remembers its looters");
        } finally {
            l.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** Plan 2026-12-28: the vault keeps the names of its first guards; strangers don't count, a shed one still does, and the last one can't hold it. */
    @GameTest(template = "empty5", batch = "guarded_vault_roster", timeoutTicks = 400)
    public static void aGuardedVaultForgivesItsLastGuardAndIgnoresStrangers(GameTestHelper h) {
        TestChunks.force(h, (int) io.github.rowena151.endoverhaul.config.EndOverhaulConfig.vaultGuardRadius() + (int) io.github.rowena151.endoverhaul.config.EndOverhaulConfig.vaultGuardStray() + 1);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity.guards(h.getLevel(), h.absolutePos(new BlockPos(2, 1, 2))) >= 0,
                "the creatures round the vault are not loaded")).thenExecute(() -> {
            var l = h.getLevel();
            BlockPos at = new BlockPos(2, 1, 2);
            var abs = h.absolutePos(at);
            for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity.guardArea(abs),
                    io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity::isGuard)) e.discard();
            java.util.List<net.minecraft.world.entity.monster.Shulker> guards = new java.util.ArrayList<>();
            for (BlockPos p : new BlockPos[] {new BlockPos(0, 1, 0), new BlockPos(4, 1, 0), new BlockPos(0, 1, 4), new BlockPos(4, 1, 4)}) guards.add(guard(h, p));
            h.setBlock(at, ModEnchanting.GUARDED_VAULT.get());
            var v = (io.github.rowena151.endoverhaul.block.GuardedVaultBlockEntity) h.getBlockEntity(at);
            h.assertTrue(v.check(l) && v.guardsAtMost() == 4, "it began with " + v.guardsAtMost() + " guards, not 4");
            // Two strangers drift in from the next room: they change nothing.
            var stranger = guard(h, new BlockPos(2, 1, 0));
            var other = guard(h, new BlockPos(2, 1, 4));
            h.assertTrue(v.guardCount(l) == 4, "strangers count as guards: " + v.guardCount(l));
            // one led into the next room is no dead one
            guards.get(3).setPos(guards.get(3).position().add(io.github.rowena151.endoverhaul.config.EndOverhaulConfig.vaultGuardRadius() + 4, 0, 0));
            h.assertTrue(v.guardCount(l) == 4, "a guard led off a little no longer counts: " + v.guardCount(l));
            guards.get(0).kill();
            h.assertTrue(v.check(l), "it opened with three of four left");
            // One sheds its shell: the same guard, and the vault still waits for it after being saved.
            var shed = io.github.rowena151.endoverhaul.shellless.Shedding.shed(l, guards.get(1));
            h.assertTrue(shed != null && v.guardCount(l) == 3, "a guard that shed its shell is not counted: " + v.guardCount(l));
            v.loadWithComponents(v.saveWithoutMetadata(l.registryAccess()), l.registryAccess());
            h.assertTrue(v.guardsAtMost() == 4 && v.guardCount(l) == 3, "saving lost its guards");
            shed.kill();
            h.assertTrue(v.check(l), "it opened with two of four left");
            guards.get(2).kill();
            h.assertFalse(v.check(l), "the last of four guards (and two strangers) held it shut");
            h.assertFalse(l.getBlockState(abs).getValue(io.github.rowena151.endoverhaul.block.GuardedVaultBlock.SEALED), "the chains are still on");
            for (var e : new net.minecraft.world.entity.Entity[] {guards.get(3), stranger, other}) e.discard();
        }).thenSucceed();
    }

    private static net.minecraft.world.entity.monster.Shulker guard(GameTestHelper h, BlockPos at) {
        var s = h.spawn(net.minecraft.world.entity.EntityType.SHULKER, at);
        s.setPersistenceRequired();
        s.setNoAi(true);
        return s;
    }

    private static net.minecraft.server.level.ServerPlayer tester(GameTestHelper h, String name) {
        return net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name));
    }

    @GameTest(template = "empty5")
    public static void aDomainAltarGivesItsRuneOnceThenIsSpent(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModEnchanting.VOID_ALTAR.get());
        var altar = (io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity) h.getBlockEntity(at);
        var sharp = ench(h, Enchantments.SHARPNESS);
        altar.setRune(Enchantments.SHARPNESS);
        var p = tester(h, "altar_tester");
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        altar.use(h.getLevel(), p, pick);
        h.assertTrue(pick.getEnchantments().isEmpty(), "a pickaxe took the altar's Sharpness");
        h.assertBlockProperty(at, io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT, false);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        altar.use(h.getLevel(), p, sword);
        h.assertTrue(sword.getEnchantments().getLevel(sharp) == 6, "the sword is not Sharpness VI");
        h.assertBlockProperty(at, io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT, true);
        ItemStack another = new ItemStack(Items.DIAMOND_SWORD);
        altar.use(h.getLevel(), p, another);
        h.assertTrue(another.getEnchantments().isEmpty(), "a spent altar enchanted again");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aWornAltarPicksSomethingTheItemCanTake(GameTestHelper h) {
        var level = h.getLevel();
        var random = net.minecraft.util.RandomSource.create(42);
        for (int i = 0; i < 40; i++) {
            ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
            var e = io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.pick(level, boots, random);
            h.assertTrue(e != null, "nothing fits diamond boots");
            h.assertTrue(VoidEnchanting.check(e, boots) == VoidEnchanting.Result.APPLIED, "picked " + e + " for boots");
        }
        h.assertTrue(io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity.pick(level, new ItemStack(Items.STICK), random) == null, "a stick got a pick");
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModEnchanting.VOID_ALTAR.get());
        var altar = (io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity) h.getBlockEntity(at);
        var p = tester(h, "worn_tester");
        ItemStack stick = new ItemStack(Items.STICK);
        altar.use(level, p, stick);
        h.assertBlockProperty(at, io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT, false);
        ItemStack two = new ItemStack(Items.DIAMOND_SWORD, 2);
        altar.use(level, p, two);
        h.assertTrue(two.getEnchantments().isEmpty(), "a stack of two was enchanted at once");
        ItemStack bow = new ItemStack(Items.BOW);
        altar.use(level, p, bow);
        h.assertTrue(!bow.getEnchantments().isEmpty(), "the worn altar gave the bow nothing");
        h.assertBlockProperty(at, io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT, true);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void anAltarCrystalShowsItsRunesColourToClients(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModEnchanting.VOID_ALTAR.get());
        var altar = (io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity) h.getBlockEntity(at);
        h.assertTrue(altar.crystalColour() == io.github.rowena151.endoverhaul.enchant.AltarColours.WORN, "a runeless altar isn't worn grey");
        altar.setRune(Enchantments.SHARPNESS);
        int sharp = io.github.rowena151.endoverhaul.enchant.AltarColours.colour("minecraft:sharpness");
        h.assertTrue(altar.crystalColour() == sharp, "the Sharpness altar's crystal isn't Sharpness red");
        var tag = altar.getUpdateTag(h.getLevel().registryAccess());
        h.assertTrue("minecraft:sharpness".equals(tag.getString("rune")), "the rune doesn't go to clients: " + tag);
        h.assertTrue(altar.getUpdatePacket() != null, "no update packet for the altar");
        // A client copy reads the colour from the update tag alone.
        var copy = new io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity(h.absolutePos(at), h.getBlockState(at));
        copy.loadWithComponents(tag, h.getLevel().registryAccess());
        h.assertTrue(copy.crystalColour() == sharp, "a client copy lost the colour");
        h.setBlock(at, h.getBlockState(at).setValue(io.github.rowena151.endoverhaul.block.VoidAltarBlock.SPENT, true));
        h.assertTrue(altar.crystalColour() == io.github.rowena151.endoverhaul.enchant.AltarColours.SPENT, "a spent altar's crystal still glows");
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void fragmentRubbleBreaksIntoLootNotItself(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), net.minecraft.world.level.block.Blocks.PURPUR_BLOCK);
        int drops = 0;
        for (int i = 0; i < 12; i++) {
            h.setBlock(at, io.github.rowena151.endoverhaul.registry.ModCities.FRAGMENT_RUBBLE.get());
            h.getLevel().destroyBlock(h.absolutePos(at), true);
            h.assertBlockNotPresent(io.github.rowena151.endoverhaul.registry.ModCities.FRAGMENT_RUBBLE.get(), at);
        }
        var box = new net.minecraft.world.phys.AABB(h.absolutePos(at)).inflate(3);
        for (var item : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box)) {
            h.assertFalse(item.getItem().is(io.github.rowena151.endoverhaul.registry.ModItems.FRAGMENT_RUBBLE.get()), "rubble dropped itself");
            drops++;
            item.discard();
        }
        h.assertTrue(drops >= 12, "twelve heaps gave only " + drops + " drops");
        // Its floor mined away, a heap tumbles and gives its loot once.
        h.setBlock(at, io.github.rowena151.endoverhaul.registry.ModCities.FRAGMENT_RUBBLE.get());
        h.setBlock(at.below(), net.minecraft.world.level.block.Blocks.AIR);
        h.assertBlockNotPresent(io.github.rowena151.endoverhaul.registry.ModCities.FRAGMENT_RUBBLE.get(), at);
        h.assertTrue(!h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).isEmpty(), "a tumbled heap gave nothing");
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aShallowTearPoolIsOnlyWet(GameTestHelper h) {
        var tears = io.github.rowena151.endoverhaul.registry.ModFluids.VOID_TEARS_BLOCK.get();
        h.setBlock(new BlockPos(1, 1, 1), net.minecraft.world.level.block.Blocks.PURPUR_BLOCK);
        h.setBlock(new BlockPos(1, 2, 1), tears);
        h.setBlock(new BlockPos(3, 1, 3), tears);
        h.setBlock(new BlockPos(3, 2, 3), tears);
        var level = h.getLevel();
        h.assertTrue(io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.shallow(level, h.absolutePos(new BlockPos(1, 2, 1))), "tears on purpur aren't a shallow pool");
        h.assertFalse(io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.shallow(level, h.absolutePos(new BlockPos(3, 2, 3))), "tears over tears count as shallow");
        h.assertFalse(io.github.rowena151.endoverhaul.fluid.VoidTearsBlock.shallow(level, h.absolutePos(new BlockPos(3, 1, 3).above(3))), "air over air counts as shallow");
        h.succeed();
    }
}
