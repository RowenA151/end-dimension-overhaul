package io.github.rowena151.endoverhaul.gametest;

import com.mojang.serialization.JsonOps;
import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.config.EnhanceConfig;
import io.github.rowena151.endoverhaul.enhance.BreathHornItem;
import io.github.rowena151.endoverhaul.enhance.Charged;
import io.github.rowena151.endoverhaul.enhance.Charging;
import io.github.rowena151.endoverhaul.enhance.EnhanceRecipe;
import io.github.rowena151.endoverhaul.enhance.Enhancement;
import io.github.rowena151.endoverhaul.enhance.Enhancements;
import io.github.rowena151.endoverhaul.enhance.ShotEffects;
import io.github.rowena151.endoverhaul.enhance.WornEffects;
import io.github.rowena151.endoverhaul.gear.GearChain;
import io.github.rowena151.endoverhaul.registry.ModEnhance;
import io.github.rowena151.endoverhaul.registry.ModOvercharge;
import io.github.rowena151.endoverhaul.skylife.Skyfish;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Enhancements (Rowen, 2026-12-23, docs/24): the smithing table, what each does on each kind of gear, and the creatures that charge the materials. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class EnhanceGameTests {
    private EnhanceGameTests() {}

    private static void floor(GameTestHelper h, int size) {
        for (int x = 0; x < size; x++) for (int z = 0; z < size; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double y, double z, boolean ai) {
        T m = type.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        m.moveTo(at.x, at.y, at.z, 90, 0);
        m.setNoAi(!ai);
        m.setPersistenceRequired();
        h.getLevel().addFreshEntity(m);
        return m;
    }

    private static Mob sturdy(Mob m) {
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        m.setHealth(200);
        return m;
    }

    /** A survival mock player looking along +x. */
    private static ServerPlayer player(GameTestHelper h, double x, double y, double z) {
        return TestPlayers.survivor(h, new Vec3(x, y, z));
    }

    private static ItemStack with(Item gear, Enhancement... on) {
        ItemStack s = new ItemStack(gear);
        for (Enhancement e : on) s = EnhanceRecipe.enhance(s, e);
        return s;
    }

    /** What a smithing table makes of these; empty for nothing. */
    private static ItemStack smith(GameTestHelper h, ItemStack template, ItemStack gear, ItemStack material) {
        var in = new SmithingRecipeInput(template, gear, material);
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMITHING, in, h.getLevel()).map(r -> r.value().assemble(in, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static void rested(ServerPlayer p) {
        for (int i = 0; i < 60; i++) p.doTick();
    }

    // ---- the table

    @GameTest(template = "empty", batch = "enhance_table")
    public static void theTableEnhancesStacksReplacesAndKeepsEverything(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD), none = ItemStack.EMPTY;
        var sharp = access.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        sword.enchant(sharp, 4);
        sword.setDamageValue(50);
        h.assertTrue(smith(h, none, sword, new ItemStack(Enhancement.UPFALL.material())).isEmpty(), "an uncharged material enhances");
        h.assertTrue(smith(h, none, new ItemStack(Items.DIRT), Charged.of(Enhancement.UPFALL)).isEmpty(), "dirt can be enhanced");
        h.assertTrue(smith(h, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), sword, Charged.of(Enhancement.UPFALL)).isEmpty(), "it takes a template");
        ItemStack out = sword;
        for (int i = 1; i <= 3; i++) {
            out = smith(h, none, out, Charged.of(Enhancement.UPFALL));
            h.assertTrue(Enhancements.on(out).level(Enhancement.UPFALL) == i, "put on " + i + " times it is at " + Enhancements.on(out));
        }
        h.assertTrue(smith(h, none, out, Charged.of(Enhancement.UPFALL)).isEmpty(), "a fourth would be taken for nothing");
        out = smith(h, none, out, Charged.of(Enhancement.PINNED));
        h.assertTrue(Enhancements.on(out).level(Enhancement.UPFALL) == 2 && Enhancements.on(out).level(Enhancement.PINNED) == 1, "a full sword came out with " + Enhancements.on(out));
        ItemStack netherite = smith(h, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), out, new ItemStack(Items.NETHERITE_INGOT));
        h.assertTrue(netherite.is(Items.NETHERITE_SWORD) && Enhancements.on(netherite).equals(Enhancements.on(out)), "netherite lost the enhancements: " + netherite);
        h.assertTrue(netherite.getEnchantments().getLevel(sharp) == 4 && netherite.getDamageValue() == 50, "enhancing changed the sword");
        ItemStack boots = smith(h, none, smith(h, none, new ItemStack(Items.IRON_BOOTS), Charged.of(Enhancement.DRIFT)), Charged.of(Enhancement.HUSHED));
        h.assertTrue(Enhancements.on(boots).all().equals(java.util.List.of(Enhancement.HUSHED)), "a piece of armor holds " + Enhancements.on(boots));
        var ops = access.createSerializationContext(JsonOps.INSTANCE);
        h.assertTrue(ItemStack.matches(ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, netherite).getOrThrow()).getOrThrow(), netherite), "saving loses the enhancements");
        ItemStack horn = smith(h, new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get()), new ItemStack(Items.GOAT_HORN), new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(EndOverhaul.id("breath_bone"))));
        h.assertTrue(horn.is(ModEnhance.BREATH_HORN.get()), "the Breath Horn's recipe made " + horn);
        h.succeed();
    }

    // ---- blades and tools

    /** One full swing at {@code foe} with {@code weapon}. */
    private static ServerPlayer hit(GameTestHelper h, Mob foe, ItemStack weapon) {
        ServerPlayer p = player(h, 11.5, 1, 13.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        rested(p);
        p.attack(foe);
        return p;
    }

    private static void thrown(GameTestHelper h, ItemStack weapon, double low, double high) {
        floor(h, 27);
        Mob foe = sturdy(mob(h, EntityType.ZOMBIE, 13.5, 1, 13.5, true));
        double ground = foe.getY();
        hit(h, foe, weapon);
        double[] top = {0};
        h.startSequence().thenExecuteFor(45, () -> top[0] = Math.max(top[0], foe.getY() - ground))
                .thenExecute(() -> h.assertTrue(top[0] > low && top[0] < high, "thrown " + top[0] + " blocks, not " + low + " to " + high)).thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100, batch = "enhance_blades")
    public static void anUpfallSwordThrowsItsTargetUp(GameTestHelper h) {
        thrown(h, with(Items.DIAMOND_SWORD, Enhancement.UPFALL), 2.3, 3.6);
    }

    @GameTest(template = "empty27", timeoutTicks = 100, batch = "enhance_blades")
    public static void anUpfallMaceThrowsItFarther(GameTestHelper h) {
        thrown(h, with(Items.MACE, Enhancement.UPFALL), 8.5, 11.5);
    }

    @GameTest(template = "empty27", timeoutTicks = 100, batch = "enhance_blades")
    public static void aPlainSwordThrowsNothing(GameTestHelper h) {
        thrown(h, new ItemStack(Items.DIAMOND_SWORD), -0.1, 1.2);
    }

    @GameTest(template = "empty27", timeoutTicks = 100, batch = "enhance_blades")
    public static void aDriftSwordLeavesItHanging(GameTestHelper h) {
        floor(h, 27);
        Mob foe = sturdy(mob(h, EntityType.ZOMBIE, 13.5, 1, 13.5, true));
        double ground = foe.getY();
        hit(h, foe, with(Items.DIAMOND_SWORD, Enhancement.DRIFT));
        h.startSequence().thenExecuteAfter(16, () -> h.assertTrue(foe.hasEffect(ModEnhance.ADRIFT) && foe.getY() > ground + 0.4, "after 16 ticks it is " + (foe.getY() - ground) + " up"))
                .thenExecuteAfter(40, () -> h.assertTrue(foe.getY() < ground + 0.1, "it never came down")).thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100, batch = "enhance_blades")
    public static void aChainedAndPinnedSwordHoldsAnEnderman(GameTestHelper h) {
        floor(h, 27);
        TestChunks.force(h, 100);
        Mob foe = sturdy(mob(h, EntityType.ENDERMAN, 13.5, 1, 13.5, false));
        hit(h, foe, with(Items.IRON_SWORD, Enhancement.CHAINED, Enhancement.PINNED));
        h.startSequence().thenExecuteAfter(2, () -> {
            h.assertTrue(foe.hasEffect(ModOvercharge.PINNED) && foe.getEffect(ModOvercharge.PINNED).getDuration() > EnhanceConfig.PIN.ticks(1) - 10, "not pinned");
            h.assertTrue(GearChain.on(foe).size() == 1, "not chained");
            h.assertTrue(net.neoforged.neoforge.event.EventHooks.onEnderTeleport(foe, foe.getX() + 8, foe.getY(), foe.getZ()).isCanceled(), "a pinned Enderman may teleport");
            foe.removeEffect(ModOvercharge.PINNED);
            h.assertFalse(net.neoforged.neoforge.event.EventHooks.onEnderTeleport(foe, foe.getX() + 8, foe.getY(), foe.getZ()).isCanceled(), "a free one may not");
            foe.discard();
        }).thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 60, batch = "enhance_blades")
    public static void aHushedSwordHitsTheUnwaryHarder(GameTestHelper h) {
        floor(h, 27);
        Mob a = sturdy(mob(h, EntityType.PIG, 13.5, 1, 13.5, false)), b = sturdy(mob(h, EntityType.PIG, 13.5, 1, 16.5, false));
        hit(h, a, new ItemStack(Items.IRON_SWORD));
        hit(h, b, with(Items.IRON_SWORD, Enhancement.HUSHED));
        float plain = 200 - a.getHealth(), hushed = 200 - b.getHealth();
        h.assertTrue(Math.abs(hushed - plain * EnhanceConfig.AMBUSH.at(1)) < 0.05F, "plain " + plain + ", from hiding " + hushed);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "enhance_drops")
    public static void anAnchoredPickaxeCarriesItsDropsAndOutlivesItsOwner(GameTestHelper h) {
        ServerPlayer p = player(h, 1.5, 1, 1.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, with(Items.DIAMOND_PICKAXE, Enhancement.ANCHORED, Enhancement.ANCHORED, Enhancement.ANCHORED));
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, Blocks.COBBLESTONE);
        p.gameMode.destroyBlock(h.absolutePos(at));
        h.assertTrue(p.getInventory().countItem(Items.COBBLESTONE) == 1, "the cobblestone did not come straight to the inventory");
        p.hurt(p.damageSources().genericKill(), 1000);
        h.assertTrue(p.isDeadOrDying() && p.getInventory().countItem(Items.DIAMOND_PICKAXE) == 0, "it died with the pickaxe in hand");
        h.assertTrue(p.getData(ModEnhance.KEPT).size() == 1, "kept " + p.getData(ModEnhance.KEPT));
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4)).stream().noneMatch(i -> i.getItem().is(Items.DIAMOND_PICKAXE)), "it was dropped as well");
        h.succeed();
    }

    // ---- shots

    private static Arrow shoot(GameTestHelper h, ServerPlayer p, ItemStack bow, Vec3 way, float speed) {
        Arrow a = new Arrow(h.getLevel(), p, new ItemStack(Items.ARROW), bow);
        a.setPos(p.getEyePosition().add(way.normalize().scale(0.6)));
        a.setCritArrow(true);
        a.shoot(way.x, way.y, way.z, speed, 0);
        a.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.ALLOWED;
        h.getLevel().addFreshEntity(a);
        return a;
    }

    @GameTest(template = "empty27", timeoutTicks = 100, batch = "enhance_shots")
    public static void arrowsHangWhileYouCrouchAndGoTogether(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 3.5, 1, 13.5);
        Mob foe = sturdy(mob(h, EntityType.IRON_GOLEM, 18.5, 1, 13.5, false));
        ItemStack bow = with(Items.BOW, Enhancement.DRIFT);
        Vec3 way = foe.getBoundingBox().getCenter().subtract(p.getEyePosition());
        p.setShiftKeyDown(true);
        p.setPose(net.minecraft.world.entity.Pose.CROUCHING);
        Arrow[] up = new Arrow[3];
        for (int i = 0; i < 3; i++) up[i] = shoot(h, p, bow, way, 3);
        Vec3 was = up[0].position();
        h.startSequence().thenExecuteAfter(15, () -> {
            for (Arrow a : up) h.assertTrue(ShotEffects.of(a).hung(), "an arrow shot while crouching flew on");
            h.assertTrue(up[0].position().equals(was), "a hanging arrow moved");
            h.assertTrue(foe.getHealth() == 200, "hit already");
            p.setShiftKeyDown(false);
            p.setPose(net.minecraft.world.entity.Pose.STANDING);
            for (Arrow a : up) a.setCritArrow(false); // the same damage each
            shoot(h, p, bow, way, 3).setCritArrow(false);
        }).thenExecuteAfter(12, () -> {
            for (Arrow a : up) h.assertTrue(a.isRemoved() || !ShotEffects.of(a).hung(), "it still hangs");
            h.assertTrue(Math.abs(foe.getHealth() - 176) < 0.5F, "not every one of the four hurt it: " + foe.getHealth() + " of 200 left");
        }).thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100, batch = "enhance_shots")
    public static void aReboundArrowComesOffAWall(GameTestHelper h) {
        floor(h, 27);
        for (int y = 1; y < 6; y++) for (int z = 11; z < 17; z++) h.setBlock(new BlockPos(16, y, z), Blocks.STONE);
        ServerPlayer p = player(h, 8.5, 1, 13.5);
        Arrow plain = shoot(h, p, new ItemStack(Items.BOW), new Vec3(1, 0, 0), 2), off = shoot(h, p, with(Items.BOW, Enhancement.REBOUND), new Vec3(1, 0.05, 0.1), 2);
        double wall = h.absoluteVec(new Vec3(16, 0, 0)).x;
        double[] back = {0};
        h.startSequence().thenExecuteFor(20, () -> back[0] = Math.max(back[0], ShotEffects.of(off).bounces() == 0 ? wall - off.getX() : 0)).thenExecute(() -> {
            h.assertTrue(wall - plain.getX() < 0.6, "a plain arrow is not in the wall");
            h.assertTrue(back[0] > 3, "it came back only " + back[0] + " blocks");
        }).thenSucceed();
    }

    /** After a bounce a shot moves on blindly for a tick; between two near walls it must still stay. */
    @GameTest(template = "empty27", timeoutTicks = 100, batch = "enhance_shots")
    public static void aReboundArrowStaysBetweenTwoWalls(GameTestHelper h) {
        floor(h, 27);
        for (int y = 1; y < 8; y++) for (int z = 9; z < 19; z++) for (int x : new int[] {12, 15}) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        ServerPlayer p = player(h, 13.5, 1, 11.5);
        Arrow a = shoot(h, p, with(Items.BOW, Enhancement.REBOUND, Enhancement.REBOUND, Enhancement.REBOUND), new Vec3(1, 0.1, 0.05), 3);
        double lo = h.absoluteVec(new Vec3(12.9, 0, 0)).x, hi = h.absoluteVec(new Vec3(15.1, 0, 0)).x;
        h.startSequence().thenExecuteFor(20, () -> h.assertTrue(a.getX() > lo && a.getX() < hi, "it went through a wall, to " + (a.getX() - lo))).thenExecute(() ->
                h.assertTrue(ShotEffects.of(a).bounces() < 3, "it never bounced")).thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 100, batch = "enhance_shots")
    public static void anAnchoredArrowThatMissedComesBack(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 3.5, 1, 13.5);
        shoot(h, p, with(Items.BOW, Enhancement.ANCHORED), new Vec3(1, -0.2, 0), 2);
        h.succeedWhen(() -> h.assertTrue(p.getInventory().countItem(Items.ARROW) == 1, "the arrow is still out there"));
    }

    // ---- armor

    private static void wear(ServerPlayer p, Enhancement e, int pieces) {
        Item[] set = {Items.IRON_BOOTS, Items.IRON_LEGGINGS, Items.IRON_CHESTPLATE, Items.IRON_HELMET};
        EquipmentSlot[] at = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (int i = 0; i < 4; i++) p.setItemSlot(at[i], i < pieces ? with(set[i], e) : ItemStack.EMPTY);
        p.doTick();
    }

    @GameTest(template = "empty5", batch = "enhance_void")
    public static void anchoredArmorBringsItsWearerBackFromTheVoid(GameTestHelper h) {
        ServerPlayer p = player(h, 2.5, 1, 2.5);
        WornEffects.forget(p.getUUID());
        h.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        BlockPos stand = h.absolutePos(new BlockPos(2, 1, 2));
        wear(p, Enhancement.ANCHORED, 1);
        p.teleportTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
        p.setOnGround(true);
        h.assertFalse(WornEffects.rescue(p), "brought back while standing");
        double deep = h.getLevel().getMinBuildHeight() - EnhanceConfig.RESCUE_BELOW.i() - 4;
        Runnable fall = () -> {
            p.setOnGround(false);
            p.teleportTo(stand.getX() + 6.5, deep, stand.getZ() + 0.5);
            p.setDeltaMovement(0, -1.5, 0);
        };
        fall.run();
        h.assertTrue(WornEffects.rescue(p) && p.blockPosition().equals(stand), "brought back to " + p.blockPosition() + ", not " + stand);
        h.assertTrue(p.fallDistance == 0 && p.getItemBySlot(EquipmentSlot.FEET).getDamageValue() == EnhanceConfig.RESCUE_WEAR.i(), "still falling, or the boots aren't worn");
        fall.run();
        h.assertFalse(WornEffects.rescue(p), "brought back again before it had rested");
        WornEffects.forget(p.getUUID());
        fall.run();
        h.assertTrue(WornEffects.rescue(p) && p.hasEffect(MobEffects.SLOW_FALLING), "not lifted with no ground to go back to");
        WornEffects.forget(p.getUUID());
        wear(p, Enhancement.DRIFT, 1);
        fall.run();
        h.assertFalse(WornEffects.rescue(p), "other armor brought them back");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "enhance_worn")
    public static void wornPiecesAddUp(GameTestHelper h) {
        floor(h, 5);
        ServerPlayer p = player(h, 2.5, 3, 2.5);
        wear(p, Enhancement.CHAINED, 2);
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) - EnhanceConfig.STEADY.at(2)) < 0.001, "two Chained pieces hold " + p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        wear(p, Enhancement.CHAINED, 4);
        h.assertTrue(Enhancements.worn(p, Enhancement.CHAINED) == 3 && WornEffects.rooted(p), "four pieces are at " + Enhancements.worn(p, Enhancement.CHAINED));
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.LEVITATION, 40));
        h.assertFalse(p.hasEffect(MobEffects.LEVITATION), "a rooted wearer was lifted");
        wear(p, Enhancement.UPFALL, 2);
        h.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 0.001, "taken off, the chains still hold");
        p.setOnGround(false);
        WornEffects.forget(p.getUUID());
        h.assertTrue(WornEffects.airJump(p) && WornEffects.airJump(p) && !WornEffects.airJump(p), "two Upfall pieces don't give two jumps");
        wear(p, Enhancement.HUSHED, 1);
        h.assertTrue(Math.abs(p.getVisibilityPercent(null) - EnhanceConfig.VISIBLE.at(1)) < 0.01, "seen from " + p.getVisibilityPercent(null));
        wear(p, Enhancement.PINNED, 1);
        var man = mob(h, EntityType.ENDERMAN, 3.5, 1, 3.5, false);
        h.assertTrue(net.neoforged.neoforge.event.EventHooks.onEnderTeleport(man, man.getX() + 8, man.getY(), man.getZ()).isCanceled(), "an Enderman beside Pinned armor may teleport");
        man.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    // ---- the creatures

    /** Handed its material, {@code m} gives it back charged; {@code offered} is taken from the player first. */
    private static void charges(GameTestHelper h, Mob m, Enhancement what) {
        ServerPlayer p = player(h, 2.5, 1, 3.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(what.material(), 2));
        h.startSequence().thenExecuteAfter(5, () -> {
            h.assertTrue(Charging.charges(m) == what, m.getType() + " would charge " + Charging.charges(m));
            p.interactOn(m, InteractionHand.MAIN_HAND);
            h.assertTrue(Charging.busy(m) && p.getMainHandItem().getCount() == 1, "it took nothing: " + p.getMainHandItem());
        }).thenWaitUntil(() -> {
            boolean back = p.getInventory().items.stream().anyMatch(s -> Charged.is(s) && Enhancement.of(s) == what)
                    || h.getLevel().getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(8)).stream().anyMatch(i -> Charged.is(i.getItem()) && Enhancement.of(i.getItem()) == what);
            h.assertTrue(back, "nothing charged came back");
            h.assertFalse(Charging.busy(m), "it is still at it");
        }).thenExecute(m::discard).thenSucceed();
    }

    private static <T extends Mob> T keeper(GameTestHelper h, EntityType<T> type) {
        floor(h, 5);
        TestChunks.force(h, 300);
        return mob(h, type, 2.5, 1, 1.5, true);
    }

    @GameTest(template = "empty5", timeoutTicks = 300, batch = "charge_stilled")
    public static void aFreeStilledChargesADragonScale(GameTestHelper h) {
        var s = keeper(h, io.github.rowena151.endoverhaul.registry.ModCityFolk.STILLED.get());
        s.setFree();
        charges(h, s, Enhancement.ANCHORED);
    }

    @GameTest(template = "empty5", timeoutTicks = 300, batch = "charge_moonfish")
    public static void aMoonfishChargesADriftCrystal(GameTestHelper h) {
        Skyfish f = keeper(h, io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get());
        charges(h, f, Enhancement.DRIFT);
    }

    @GameTest(template = "empty5", timeoutTicks = 300, batch = "charge_shardmole")
    public static void aStormShardmoleChargesAnUpfallShard(GameTestHelper h) {
        charges(h, keeper(h, io.github.rowena151.endoverhaul.registry.ModVariants.STORM_SHARDMOLE.get()), Enhancement.UPFALL);
    }

    @GameTest(template = "empty5", timeoutTicks = 300, batch = "charge_enderman")
    public static void anEndermanChargesAPinstone(GameTestHelper h) {
        charges(h, keeper(h, EntityType.ENDERMAN), Enhancement.PINNED);
    }

    /** What it charges is somebody's: it neither swaps it for another block nor leaves with a dying school. */
    @GameTest(template = "empty5", timeoutTicks = 40, batch = "charge_kept")
    public static void aChargingCreatureKeepsWhatItWasGiven(GameTestHelper h) {
        var man = (net.minecraft.world.entity.monster.EnderMan) keeper(h, EntityType.ENDERMAN);
        ServerPlayer p = player(h, 2.5, 1, 3.5);
        Charging.begin(man, new ItemStack(Enhancement.PINNED.material()), p);
        h.assertFalse(io.github.rowena151.endoverhaul.endfolk.EndermanArts.offer(man, p, new ItemStack(Items.END_STONE)), "it gives the Pinstone away");
        man.discard();
        var fish = h.spawn(io.github.rowena151.endoverhaul.registry.ModSkyfish.MOONFISH.get(), 2, 2, 2);
        Charging.begin(fish, new ItemStack(Enhancement.DRIFT.material()), p);
        h.assertTrue(fish.shouldBeSaved(), "a crystal goes with a fish that isn't saved");
        fish.discard();
        // the others are wild ones, left alone by everybody: with a material they stay, without it they go
        java.util.Map<EntityType<? extends Mob>, Enhancement> wild = java.util.Map.of(
                io.github.rowena151.endoverhaul.registry.ModVariants.STORM_SHARDMOLE.get(), Enhancement.UPFALL,
                io.github.rowena151.endoverhaul.registry.ModVariants.HUSHED_SCUTTER.get(), Enhancement.HUSHED,
                io.github.rowena151.endoverhaul.registry.ModBoneShoals.KNUCKLEBONE.get(), Enhancement.REBOUND,
                io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.CHAINBOUND_CRAWLER.get(), Enhancement.CHAINED);
        wild.forEach((type, what) -> {
            Mob m = type.create(h.getLevel());
            Vec3 far = h.absoluteVec(new Vec3(2.5, 1, 2.5)).add(0, 3000, 0); // farther than any kind despawns at
            m.moveTo(far.x, far.y, far.z);
            Charging.begin(m, new ItemStack(what.material()), p);
            m.checkDespawn();
            h.assertFalse(m.isRemoved(), type + " despawned with somebody's " + what.material());
            m.removeData(ModEnhance.CHARGE);
            m.checkDespawn();
            h.assertTrue(m.isRemoved(), type + " never despawns, so this shows nothing");
        });
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 300, batch = "charge_knucklebone")
    public static void aKnuckleboneChargesAShulkerShell(GameTestHelper h) {
        charges(h, keeper(h, io.github.rowena151.endoverhaul.registry.ModBoneShoals.KNUCKLEBONE.get()), Enhancement.REBOUND);
    }

    /** Still shut in its house, it throws the shell to whoever gave it, not out at its back. */
    @GameTest(template = "empty5", timeoutTicks = 300, batch = "charge_knucklebone_throws")
    public static void aKnuckleboneThrowsTheShellToItsGiver(GameTestHelper h) {
        floor(h, 5);
        ServerPlayer p = TestPlayers.survivor(h, new Vec3(0.5, 1, 2.5));
        Knucklebone k = h.spawn(io.github.rowena151.endoverhaul.registry.ModBoneShoals.KNUCKLEBONE.get(), new Vec3(2.8, 1, 2.5));
        Charging.begin(k, new ItemStack(Items.SHULKER_SHELL), p);
        h.succeedWhen(() -> h.assertTrue(p.getInventory().hasAnyMatching(Charged::is), "the giver has no charged shell"));
    }

    @GameTest(template = "empty5", timeoutTicks = 300, batch = "charge_scutter")
    public static void aHushedScutterChargesMothDust(GameTestHelper h) {
        charges(h, keeper(h, io.github.rowena151.endoverhaul.registry.ModVariants.HUSHED_SCUTTER.get()), Enhancement.HUSHED);
    }

    @GameTest(template = "empty5", timeoutTicks = 300, batch = "charge_chainbound")
    public static void aChainboundCrawlerBitesTheChainAndNotYou(GameTestHelper h) {
        var c = keeper(h, io.github.rowena151.endoverhaul.registry.ModKeeperCompanions.CHAINBOUND_CRAWLER.get());
        c.setNoAi(true);
        ServerPlayer p = player(h, 2.5, 1, 2.9);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.CHAIN));
        h.startSequence().thenExecuteAfter(2, () -> {
            for (int i = 0; i < 60; i++) p.tick(); // a new player is safe that long
            float hp = p.getHealth();
            p.hurt(p.damageSources().mobAttack(c), 4);
            h.assertTrue(p.getHealth() == hp && Charging.busy(c) && p.getOffhandItem().isEmpty(), "it bit the player, or left the chain");
        }).thenWaitUntil(() -> h.assertTrue(!Charging.busy(c) && (p.getInventory().hasAnyMatching(Charged::is)
                || h.getLevel().getEntitiesOfClass(ItemEntity.class, c.getBoundingBox().inflate(8)).stream().anyMatch(i -> Charged.is(i.getItem()))), "no charged chain")).thenExecute(c::discard).thenSucceed();
    }

    // ---- the horn

    @GameTest(template = "empty27", timeoutTicks = 100, batch = "enhance_horn")
    public static void theBreathHornBreathesThroughArmor(GameTestHelper h) {
        floor(h, 27);
        ServerPlayer p = player(h, 8.5, 1, 13.5);
        Mob near = sturdy(mob(h, EntityType.ZOMBIE, 11.5, 1, 13.5, false)), behind = sturdy(mob(h, EntityType.ZOMBIE, 6.5, 1, 13.5, false));
        near.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        ItemStack horn = new ItemStack(ModEnhance.BREATH_HORN.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, horn);
        p.gameMode.useItem(p, h.getLevel(), horn, InteractionHand.MAIN_HAND);
        h.assertFalse(p.isUsingItem(), "an empty horn blows");
        p.getCooldowns().removeCooldown(horn.getItem());
        p.getInventory().add(new ItemStack(Items.DRAGON_BREATH));
        p.gameMode.useItem(p, h.getLevel(), horn, InteractionHand.MAIN_HAND);
        h.assertTrue(p.isUsingItem() && p.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "a bottle of breath did not fill it");
        for (int i = 0; i <= EnhanceConfig.HORN_EVERY.i(); i++) p.doTick();
        h.assertTrue(Math.abs(200 - near.getHealth() - EnhanceConfig.HORN_DAMAGE.f()) < 0.05, "it did " + (200 - near.getHealth()));
        h.assertTrue(behind.getHealth() == 200, "it hurt what stood behind");
        h.assertTrue(BreathHornItem.breaths(horn) == EnhanceConfig.HORN_BREATHS.i() - 1, "breath left: " + BreathHornItem.breaths(horn));
        h.succeed();
    }
}
