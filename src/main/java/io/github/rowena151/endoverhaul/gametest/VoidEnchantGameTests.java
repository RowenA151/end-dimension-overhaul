package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.VoidAltarBlock;
import io.github.rowena151.endoverhaul.block.VoidAltarBlockEntity;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.enchant.RareVoidEnchants;
import io.github.rowena151.endoverhaul.enchant.VoidBinding;
import io.github.rowena151.endoverhaul.registry.ModEnchanting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T18: the rare Void enchantments (Voidstep, First-sight, Voidbane) and binding Void books at a Void Altar. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class VoidEnchantGameTests {
    private static Holder<Enchantment> ench(GameTestHelper h, ResourceKey<Enchantment> key) {
        return h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    private static ItemStack book(GameTestHelper h, ResourceKey<Enchantment> key, int level) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(ench(h, key), level));
    }

    @GameTest(template = "empty5", batch = "void_enchants")
    public static void voidEnchantmentsComeFromNoTableOrVillager(GameTestHelper h) {
        var reg = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        int n = 0;
        for (Holder<Enchantment> e : reg.getTagOrEmpty(VoidBinding.VOID)) {
            n++;
            for (var tag : java.util.List.of(EnchantmentTags.IN_ENCHANTING_TABLE, EnchantmentTags.TRADEABLE, EnchantmentTags.ON_RANDOM_LOOT,
                    EnchantmentTags.ON_TRADED_EQUIPMENT, EnchantmentTags.ON_MOB_SPAWN_EQUIPMENT))
                h.assertTrue(!e.is(tag), e.getRegisteredName() + " is in " + tag.location());
        }
        h.assertTrue(n == 6, "#endoverhaul:void holds " + n + " enchantments, not 6");
        h.assertTrue(reg.getTagOrEmpty(VoidBinding.RARE).iterator().hasNext(), "no rare Void enchantments");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "void_enchants")
    public static void anAltarBindsAVoidBookOntoTheItemInTheOtherHand(GameTestHelper h) {
        ServerPlayer p = player(h);
        BlockPos at = new BlockPos(2, 1, 2);
        // An unspent Domain City altar: a book in the off hand binds, and the altar keeps its one use.
        h.setBlock(at, ModEnchanting.VOID_ALTAR.get().defaultBlockState());
        ((VoidAltarBlockEntity) h.getBlockEntity(at)).setRune(Enchantments.PROTECTION);
        p.setExperienceLevels(5);
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        p.setItemInHand(InteractionHand.MAIN_HAND, boots);
        p.setItemInHand(InteractionHand.OFF_HAND, book(h, RareVoidEnchants.VOIDSTEP, 1));
        BlockPos abs = h.absolutePos(at);
        var hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        h.getLevel().getBlockState(abs).useItemOn(boots, h.getLevel(), p, InteractionHand.MAIN_HAND, hit);
        ItemStack worn = p.getMainHandItem();
        h.assertTrue(worn.getEnchantmentLevel(ench(h, RareVoidEnchants.VOIDSTEP)) == 1, "the boots did not take Voidstep");
        h.assertTrue(worn.getEnchantmentLevel(ench(h, Enchantments.PROTECTION)) == 0, "the altar's rune went on too");
        h.assertTrue(p.getOffhandItem().is(Items.BOOK), "the book was not left blank");
        h.assertTrue(p.experienceLevel == 5 - EndOverhaulConfig.voidBindLevels(), "binding took " + (5 - p.experienceLevel) + " levels");
        h.assertTrue(!h.getBlockState(at).getValue(VoidAltarBlock.SPENT), "binding spent the altar");
        // Refused: Voidstep will not go on a sword, and the book stays as it was.
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        p.setItemInHand(InteractionHand.MAIN_HAND, book(h, RareVoidEnchants.VOIDSTEP, 1));
        p.setItemInHand(InteractionHand.OFF_HAND, sword);
        VoidBinding.tryAtAltar(h.getLevel(), abs, p, InteractionHand.MAIN_HAND);
        h.assertTrue(VoidBinding.isVoidBook(p.getMainHandItem()) && sword.getEnchantments().isEmpty(), "Voidstep bound onto a sword");
        // Voidbane will not sit beside Sharpness.
        sword.enchant(ench(h, Enchantments.SHARPNESS), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, book(h, RareVoidEnchants.VOIDBANE, 3));
        p.setExperienceLevels(10);
        VoidBinding.tryAtAltar(h.getLevel(), abs, p, InteractionHand.MAIN_HAND);
        h.assertTrue(sword.getEnchantmentLevel(ench(h, RareVoidEnchants.VOIDBANE)) == 0 && p.experienceLevel == 10, "Voidbane bound beside Sharpness");
        // First-sight goes on spyglasses only: a helmet will not take it.
        ItemStack helm = new ItemStack(Items.IRON_HELMET);
        p.setItemInHand(InteractionHand.MAIN_HAND, book(h, RareVoidEnchants.FIRST_SIGHT, 1));
        p.setItemInHand(InteractionHand.OFF_HAND, helm);
        p.setExperienceLevels(10);
        VoidBinding.tryAtAltar(h.getLevel(), abs, p, InteractionHand.MAIN_HAND);
        h.assertTrue(helm.getEnchantments().isEmpty() && VoidBinding.isVoidBook(p.getMainHandItem()), "First-sight bound onto a helmet");
        // Without the levels, nothing.
        ItemStack glass = new ItemStack(Items.SPYGLASS);
        p.setItemInHand(InteractionHand.OFF_HAND, glass);
        p.setExperienceLevels(0);
        if (EndOverhaulConfig.voidBindLevels() > 0) {
            VoidBinding.tryAtAltar(h.getLevel(), abs, p, InteractionHand.MAIN_HAND);
            h.assertTrue(glass.getEnchantments().isEmpty(), "bound with no levels");
        }
        p.setExperienceLevels(10);
        VoidBinding.tryAtAltar(h.getLevel(), abs, p, InteractionHand.MAIN_HAND);
        h.assertTrue(glass.getEnchantmentLevel(ench(h, RareVoidEnchants.FIRST_SIGHT)) == 1, "First-sight did not bind onto a spyglass");
        // And onto the Amethyst Spyglass.
        ItemStack amethyst = new ItemStack(io.github.rowena151.endoverhaul.registry.ModItems.AMETHYST_SPYGLASS.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, book(h, RareVoidEnchants.FIRST_SIGHT, 1));
        p.setItemInHand(InteractionHand.OFF_HAND, amethyst);
        VoidBinding.tryAtAltar(h.getLevel(), abs, p, InteractionHand.MAIN_HAND);
        h.assertTrue(amethyst.getEnchantmentLevel(ench(h, RareVoidEnchants.FIRST_SIGHT)) == 1, "First-sight did not bind onto an Amethyst Spyglass");
        // It reads the sky only while the glass is raised.
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, glass);
        h.assertFalse(RareVoidEnchants.firstSight(p), "a First-sight spyglass reads the sky without being raised");
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.assertTrue(p.isScoping() && RareVoidEnchants.firstSight(p), "a raised First-sight spyglass does not read the sky");
        p.releaseUsingItem();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "voidstep")
    public static void voidstepBlinksAFallingWearerBackToGround(GameTestHelper h) {
        ServerPlayer p = player(h);
        RareVoidEnchants.forget(p.getUUID());
        h.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        BlockPos stand = h.absolutePos(new BlockPos(2, 1, 2));
        ItemStack boots = new ItemStack(Items.IRON_BOOTS);
        boots.enchant(ench(h, RareVoidEnchants.VOIDSTEP), 1);
        p.setItemSlot(EquipmentSlot.FEET, boots);
        p.teleportTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
        p.setOnGround(true);
        h.assertTrue(!RareVoidEnchants.voidstep(p), "blinked while standing");
        double floor = h.getLevel().getMinBuildHeight() - EndOverhaulConfig.voidstepBelow() - 4;
        p.setOnGround(false);
        p.teleportTo(stand.getX() + 6.5, floor, stand.getZ() + 0.5);
        p.setDeltaMovement(0, -1.5, 0);
        h.assertTrue(RareVoidEnchants.voidstep(p), "Voidstep did not blink a falling wearer");
        h.assertTrue(p.blockPosition().equals(stand), "blinked to " + p.blockPosition() + ", not back to " + stand);
        h.assertTrue(p.fallDistance == 0 && boots.getDamageValue() == EndOverhaulConfig.voidstepDurability(), "fall not reset or boots not worn");
        // Resting: a second fall straight after is not caught.
        p.setOnGround(false);
        p.teleportTo(stand.getX() + 6.5, floor, stand.getZ() + 0.5);
        p.setDeltaMovement(0, -1.5, 0);
        h.assertTrue(!RareVoidEnchants.voidstep(p), "Voidstep blinked again inside its rest");
        // With no ground known, it lifts the wearer over the floor with Slow Falling, and rests only that long.
        RareVoidEnchants.forget(p.getUUID());
        p.teleportTo(stand.getX() + 6.5, floor, stand.getZ() + 0.5);
        h.assertTrue(RareVoidEnchants.voidstep(p), "Voidstep did not lift a wearer with no ground to go back to");
        int lifted = h.getLevel().getMinBuildHeight() + EndOverhaulConfig.voidstepLift();
        h.assertTrue(Math.abs(p.getY() - lifted) < 0.01 && p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING),
                "lifted to " + p.getY() + " (want " + lifted + ") or no Slow Falling");
        // Plain boots do nothing.
        RareVoidEnchants.forget(p.getUUID());
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        h.assertTrue(!RareVoidEnchants.voidstep(p), "plain boots blinked");
        RareVoidEnchants.forget(p.getUUID());
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "voidbane")
    public static void voidbaneHitsEndCreaturesHarder(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        var man = h.spawn(EntityType.ENDERMAN, new BlockPos(1, 1, 1));
        var pig = h.spawn(EntityType.PIG, new BlockPos(3, 1, 3));
        for (var m : new net.minecraft.world.entity.Mob[] {man, pig}) {
            m.setNoAi(true);
            m.setPersistenceRequired();
        }
        ServerPlayer p = player(h);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(ench(h, RareVoidEnchants.VOIDBANE), 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        // The bonus is the enchantment's own damage effect, as Smite's is (so the attack's charge scales it).
        var src = p.damageSources().playerAttack(p);
        float onMan = net.minecraft.world.item.enchantment.EnchantmentHelper.modifyDamage(h.getLevel(), sword, man, src, 4.0F);
        float onPig = net.minecraft.world.item.enchantment.EnchantmentHelper.modifyDamage(h.getLevel(), sword, pig, src, 4.0F);
        h.assertTrue(Math.abs(onMan - 11.5F) < 0.01F, "Voidbane III on an Enderman: " + onMan + ", not 11.5");
        h.assertTrue(Math.abs(onPig - 4.0F) < 0.01F, "the pig took Voidbane's extra damage");
        man.discard();
        pig.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /**
     * End vaults drop the rare Void books, but never First-sight (docs/20: it only comes from the First); the old
     * Starsight is gone from the registry, and the vaults' rare pool is Voidstep and Voidbane.
     */
    @GameTest(template = "empty5", batch = "void_enchants", timeoutTicks = 400)
    public static void endVaultsDropRareVoidBooksButNeverFirstSight(GameTestHelper h) {
        var enchants = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        h.assertTrue(enchants.getHolder(ResourceKey.create(Registries.ENCHANTMENT, EndOverhaul.id("starsight"))).isEmpty(), "Starsight is still registered");
        var loot = enchants.getTag(net.minecraft.tags.TagKey.create(Registries.ENCHANTMENT, EndOverhaul.id("void_rare_loot"))).orElseThrow();
        h.assertTrue(loot.stream().noneMatch(e -> e.is(RareVoidEnchants.FIRST_SIGHT)), "First-sight is in the vaults' rare pool");
        h.assertTrue(enchants.getHolderOrThrow(RareVoidEnchants.FIRST_SIGHT).is(VoidBinding.RARE), "First-sight is not one of the rare three");
        int eyrieBooks = 0;
        for (String id : new String[] {"vault/eyrie", "vault/end_city", "vault/end_city_top", "vault/decaying_city", "vault/keeper_dungeon"}) {
            var table = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id(id)));
            for (int i = 0; i < 200; i++) {
                LootParams params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                        .create(LootContextParamSets.VAULT);
                for (ItemStack s : table.getRandomItems(params)) {
                    if (!s.is(Items.ENCHANTED_BOOK)) continue;
                    ItemEnchantments en = s.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
                    for (Holder<Enchantment> e : en.keySet()) {
                        h.assertFalse(e.is(RareVoidEnchants.FIRST_SIGHT), id + " dropped a First-sight book");
                        if (id.equals("vault/eyrie")) {
                            h.assertTrue(e.is(VoidBinding.RARE), "the Eyrie Vault dropped a book of " + e.getRegisteredName());
                            eyrieBooks++;
                        }
                    }
                }
            }
        }
        h.assertTrue(eyrieBooks > 20, "200 Eyrie Vault rolls gave only " + eyrieBooks + " rare Void books");
        h.succeed();
    }

    /** Picking up a rare Void book earns "From the Void" (T22a); a Homing book does not. */
    @GameTest(template = "empty5", batch = "void_enchants")
    public static void aRareVoidBookEarnsFromTheVoid(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        var adv = h.getLevel().getServer().getAdvancements().get(io.github.rowena151.endoverhaul.EndOverhaul.id("from_the_void"));
        h.assertTrue(adv != null, "no From the Void advancement");
        p.getInventory().add(book(h, ResourceKey.create(Registries.ENCHANTMENT, io.github.rowena151.endoverhaul.EndOverhaul.id("homing")), 1));
        p.inventoryMenu.broadcastChanges();
        h.assertFalse(p.getAdvancements().getOrStartProgress(adv).isDone(), "a Homing book earned From the Void");
        p.getInventory().add(book(h, RareVoidEnchants.VOIDBANE, 1));
        p.inventoryMenu.broadcastChanges();
        h.assertTrue(p.getAdvancements().getOrStartProgress(adv).isDone(), "a Voidbane book did not earn From the Void");
        h.succeed();
    }
}
