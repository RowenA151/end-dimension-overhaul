package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.SlingConfig;
import io.github.rowena151.endoverhaul.mote.VoidMote;
import io.github.rowena151.endoverhaul.prey.Scutter;
import io.github.rowena151.endoverhaul.registry.ModBrewer;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import io.github.rowena151.endoverhaul.registry.ModMotes;
import io.github.rowena151.endoverhaul.registry.ModPrey;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import io.github.rowena151.endoverhaul.registry.ModSling;
import io.github.rowena151.endoverhaul.sling.Clinging;
import io.github.rowena151.endoverhaul.sling.PithSlingshotItem;
import io.github.rowena151.endoverhaul.sling.SlingshotItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The slingshots, everything they shoot, and the thrown bottles (Rowen 2026-12-22). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class SlingGameTests {
    private SlingGameTests() {}

    /** Feet of everybody, over a stone floor. */
    private static final double FLOOR = 2;

    /** A survival player at the low-x end of the floor, looking along +x, {@code sling} in the main hand. */
    @SuppressWarnings("removal")
    private static ServerPlayer shooter(GameTestHelper h, Item sling) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false; // mock players count as creative: ammo must be spent
        Vec3 at = h.absoluteVec(new Vec3(4.5, FLOOR, 13.5));
        p.moveTo(at.x, at.y, at.z, -90.0F, 0.0F);
        p.setYHeadRot(-90.0F);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(sling));
        return p;
    }

    /** Stands still {@code x} blocks along the floor, in the line of fire. */
    private static <T extends Mob> T dummy(GameTestHelper h, EntityType<T> type, double x) {
        T m = h.spawn(type, new Vec3(x, FLOOR, 13.5));
        m.setNoAi(true);
        return m;
    }

    private static void aim(ServerPlayer p, Vec3 at) {
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
    }

    private static boolean shoot(GameTestHelper h, ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        return ((SlingshotItem) s.getItem()).shoot(h.getLevel(), p, InteractionHand.MAIN_HAND, s, 1.0F);
    }

    /** Loads {@code m} into the Pith Slingshot in the main hand the way a player does, and shoots it. */
    private static void sling(GameTestHelper h, ServerPlayer p, Mob m) {
        load(h, p, m);
        h.assertTrue(shoot(h, p), "the loaded creature was not shot");
        h.assertFalse(PithSlingshotItem.loaded(p.getMainHandItem()), "the pouch is still full after the shot");
    }

    private static void load(GameTestHelper h, ServerPlayer p, Mob m) {
        p.setShiftKeyDown(true);
        p.interactOn(m, InteractionHand.MAIN_HAND);
        p.setShiftKeyDown(false);
        h.assertTrue(PithSlingshotItem.loaded(p.getMainHandItem()) && m.isRemoved(), "the " + m.getType().toShortString() + " did not go into the pouch");
    }

    private static <T extends Mob> T beside(GameTestHelper h, EntityType<T> type) {
        return h.spawn(type, new Vec3(4.5, FLOOR, 12.2));
    }

    private static void done(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    private static AABB arena(GameTestHelper h) {
        return new AABB(h.absoluteVec(new Vec3(0, 0, 0)), h.absoluteVec(new Vec3(27, 20, 27)));
    }

    // ---- the slingshot ----

    @GameTest(template = "empty27")
    public static void theOtherHandGoesBeforeTheInventory(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.SLINGSHOT.get());
        h.assertTrue(SlingshotItem.ammo(p, InteractionHand.MAIN_HAND).isEmpty(), "it had something to shoot with empty pockets");
        h.assertFalse(p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND).getResult().consumesAction(), "it drew with nothing to shoot");
        p.getInventory().add(new ItemStack(Items.ENDER_PEARL, 3));
        h.assertTrue(SlingshotItem.ammo(p, InteractionHand.MAIN_HAND).isEmpty(), "it would shoot a pearl out of the pockets");
        p.getInventory().add(new ItemStack(Items.FLINT, 2));
        h.assertTrue(SlingshotItem.ammo(p, InteractionHand.MAIN_HAND).is(Items.FLINT), "it did not find the flint");
        for (Item no : new Item[] {Items.ARROW, Items.TRIDENT, Items.FIREWORK_ROCKET}) {
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(no));
            h.assertTrue(SlingshotItem.ammo(p, InteractionHand.MAIN_HAND).is(Items.FLINT), "it would shoot " + no);
        }
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ENDER_PEARL, 2));
        h.assertTrue(SlingshotItem.ammo(p, InteractionHand.MAIN_HAND) == p.getOffhandItem(), "the pearl in the other hand did not go first");
        h.assertTrue(shoot(h, p), "it did not shoot the pearl");
        h.assertTrue(p.getOffhandItem().getCount() == 1, "the pearl was not spent");
        h.assertTrue(SlingshotItem.ammo(p, InteractionHand.MAIN_HAND).isEmpty(), "a second pearl goes at once: the pearl's own wait was skipped");
        var pearl = h.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, arena(h));
        h.assertTrue(pearl.size() == 1 && pearl.get(0).getOwner() == p && pearl.get(0).getDeltaMovement().length() > 2, "no fast pearl of the player's");
        pearl.forEach(Entity::discard);
        done(h, p);
        h.succeed();
    }

    /** Through the real use and release, with its wear. */
    @GameTest(template = "empty27")
    public static void aDrawnSlingshotShootsFlintAndWears(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.SLINGSHOT.get());
        p.getInventory().add(new ItemStack(Items.FLINT, 2));
        Mob husk = dummy(h, EntityType.HUSK, 11);
        float full = husk.getHealth();
        ItemStack s = p.getMainHandItem();
        h.assertTrue(s.use(h.getLevel(), p, InteractionHand.MAIN_HAND).getResult().consumesAction() && p.isUsingItem(), "it was not drawn");
        s.releaseUsing(h.getLevel(), p, s.getUseDuration(p) - 1);
        h.assertTrue(p.getInventory().countItem(Items.FLINT) == 2, "a mere twitch shot");
        s.releaseUsing(h.getLevel(), p, s.getUseDuration(p) - SlingConfig.drawTicks());
        p.stopUsingItem();
        h.assertTrue(p.getInventory().countItem(Items.FLINT) == 1 && s.getDamageValue() == 1, "one shot costs one flint and one wear: " + s.getDamageValue());
        h.succeedWhen(() -> {
            float lost = full - husk.getHealth();
            h.assertTrue(lost > 1 && lost <= SlingConfig.flintDamage() + 0.01, "a full flint did " + lost);
            h.assertTrue(husk.getLastHurtByMob() == p, "the husk does not know who shot it");
            done(h, p);
        });
    }

    @GameTest(template = "empty27")
    public static void flintKnocksAFlyerDown(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.SLINGSHOT.get());
        p.getInventory().add(new ItemStack(Items.FLINT));
        Phantom ph = h.spawn(EntityType.PHANTOM, new Vec3(10.5, FLOOR + 6, 13.5));
        float full = ph.getHealth();
        aim(p, ph.getBoundingBox().getCenter());
        shoot(h, p);
        boolean[] fell = {false};
        h.onEachTick(() -> fell[0] |= ph.getDeltaMovement().y < -SlingConfig.swatFall() * 0.5);
        h.succeedWhen(() -> {
            h.assertTrue(fell[0], "it was not knocked down");
            h.assertTrue(full - ph.getHealth() > SlingConfig.flintDamage(), "no more hurt than on the ground: " + (full - ph.getHealth()));
            ph.discard();
            done(h, p);
        });
    }

    @GameTest(template = "empty27")
    public static void itShootsSplashPotions(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.SLINGSHOT.get());
        p.setItemInHand(InteractionHand.OFF_HAND, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.LONG_SLOWNESS));
        Mob husk = dummy(h, EntityType.HUSK, 10);
        shoot(h, p);
        h.assertTrue(p.getOffhandItem().isEmpty(), "the potion was not spent");
        h.succeedWhen(() -> {
            h.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the potion did not reach it");
            done(h, p);
        });
    }

    /** An Enderman can't step aside from a shot that pins, a clump's any more than an arrow's. */
    @GameTest(template = "empty27", batch = "slingPinning", timeoutTicks = 100)
    public static void aClumpOfPinningPinsAnEnderman(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.SLINGSHOT.get());
        ItemStack clump = new ItemStack(ModBrewer.POTION_CLUMP.get());
        clump.set(DataComponents.POTION_CONTENTS, new PotionContents(io.github.rowena151.endoverhaul.registry.ModPotions.PINNING));
        p.setItemInHand(InteractionHand.OFF_HAND, clump);
        EnderMan man = dummy(h, EntityType.ENDERMAN, 11.5);
        Vec3 was = man.position();
        aim(p, man.getBoundingBox().getCenter());
        shoot(h, p);
        h.runAfterDelay(12, () -> {
            h.assertTrue(man.hasEffect(io.github.rowena151.endoverhaul.registry.ModOvercharge.PINNED) && man.position().distanceTo(was) < 2, "it stepped aside, " + man.position().distanceTo(was) + " blocks");
            man.discard();
            done(h, p);
            h.succeed();
        });
    }

    /** Slung, a Chorus Fruit settles an Overfull Brewer from afar, as one fed to it does; it isn't sent off to burst elsewhere. */
    @GameTest(template = "empty27", batch = "slingSettles", timeoutTicks = 100)
    public static void aSlungChorusFruitSettlesAnOverfullBrewer(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.SLINGSHOT.get());
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.CHORUS_FRUIT));
        var b = dummy(h, ModBrewer.END_BREWER.get(), 11.5);
        h.assertTrue(io.github.rowena151.endoverhaul.brewer.Overfull.wild(b, b.getRandom()), "it is not Overfull");
        Vec3 was = b.position();
        aim(p, b.getBoundingBox().getCenter());
        shoot(h, p);
        h.runAfterDelay(12, () -> {
            h.assertTrue(!b.overfull() && !b.isRemoved() && b.position().distanceTo(was) < 2, "it did not settle");
            b.discard();
            done(h, p);
            h.succeed();
        });
    }

    /** One creature, the whole potion; and a clump that hits nothing is not lost. */
    @GameTest(template = "empty27")
    public static void aPotionClumpWorksOnTheOneItHits(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.SLINGSHOT.get());
        ItemStack clump = new ItemStack(ModBrewer.POTION_CLUMP.get(), 2);
        clump.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.LONG_SLOWNESS));
        p.setItemInHand(InteractionHand.OFF_HAND, clump);
        Mob hit = dummy(h, EntityType.HUSK, 10), by = h.spawn(EntityType.HUSK, new Vec3(10, FLOOR, 15));
        by.setNoAi(true);
        shoot(h, p);
        h.runAfterDelay(20, () -> {
            MobEffectInstance slow = hit.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            h.assertTrue(slow != null && slow.getDuration() > 4000, "not the whole potion: " + slow);
            h.assertFalse(by.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "it splashed");
            p.setXRot(60);
            shoot(h, p);
            h.succeedWhen(() -> {
                var lying = h.getLevel().getEntitiesOfClass(ItemEntity.class, arena(h), i -> i.getItem().is(ModBrewer.POTION_CLUMP.get()));
                h.assertTrue(lying.size() == 1 && lying.get(0).getItem().has(DataComponents.POTION_CONTENTS), "the clump that missed is gone");
                lying.forEach(Entity::discard);
                done(h, p);
            });
        });
    }

    /** A clump brewed with gunpowder reaches everyone near where it lands, and is spent. */
    @GameTest(template = "empty27")
    public static void aSplashClumpBurstsOverAll(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.SLINGSHOT.get());
        ItemStack clump = new ItemStack(ModBrewer.POTION_CLUMP.get(), 2);
        clump.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.LONG_SLOWNESS));
        clump.set(ModBrewer.SPLASH.get(), net.minecraft.util.Unit.INSTANCE);
        p.setItemInHand(InteractionHand.OFF_HAND, clump);
        Mob hit = dummy(h, EntityType.HUSK, 10), by = h.spawn(EntityType.HUSK, new Vec3(10, FLOOR, 15));
        by.setNoAi(true);
        shoot(h, p);
        h.assertTrue(p.getOffhandItem().getCount() == 1, "one shot spent " + (2 - p.getOffhandItem().getCount()));
        h.succeedWhen(() -> {
            h.assertTrue(hit.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && by.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "it did not splash both");
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, arena(h), i -> i.getItem().is(ModBrewer.POTION_CLUMP.get())).isEmpty(), "the clump burst and is still there");
            done(h, p);
        });
    }

    @GameTest(template = "empty27")
    public static void chorusFruitSendsWhatItHitsAway(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.SLINGSHOT.get());
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.CHORUS_FRUIT, 8));
        Mob husk = dummy(h, EntityType.HUSK, 10);
        Vec3 was = husk.position();
        shoot(h, p);
        h.succeedWhen(() -> {
            // where it goes is chance: now and then nowhere, or half a step aside, out of the line of fire. Aim again
            if (husk.position().distanceTo(was) < 1 && h.getTick() % 25 == 24) {
                aim(p, husk.getBoundingBox().getCenter());
                shoot(h, p);
            }
            h.assertTrue(husk.position().distanceTo(was) >= 1, "it stands where it stood");
            husk.discard();
            done(h, p);
        });
    }

    @GameTest(template = "empty27")
    public static void mothDustGrowsAFlowerOutOfReach(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.SLINGSHOT.get());
        BlockPos foot = new BlockPos(12, 2, 13);
        h.setBlock(foot, Blocks.END_STONE);
        h.setBlock(foot.above(), Blocks.CHORUS_PLANT.defaultBlockState().setValue(net.minecraft.world.level.block.PipeBlock.DOWN, true).setValue(net.minecraft.world.level.block.PipeBlock.UP, true));
        h.setBlock(foot.above(2), Blocks.CHORUS_FLOWER);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModPrey.MOTH_DUST.get(), 4));
        aim(p, h.absoluteVec(Vec3.atCenterOf(foot.above(2))));
        shoot(h, p);
        h.succeedWhen(() -> {
            h.assertBlockPresent(Blocks.CHORUS_PLANT, foot.above(2)); // it grew on from where it was
            done(h, p);
        });
    }

    // ---- the Pith Slingshot ----

    @GameTest(template = "empty5")
    public static void aSmithingTableMakesThePithSlingshot(GameTestHelper h) {
        ItemStack old = new ItemStack(ModSling.SLINGSHOT.get());
        old.set(DataComponents.CUSTOM_NAME, Component.literal("Twang"));
        var in = new SmithingRecipeInput(new ItemStack(ModMaterials.BREATH_GEL.get()), old, new ItemStack(ModChorusWood.PITH_LIMB.get()));
        var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMITHING, in, h.getLevel());
        h.assertTrue(recipe.isPresent(), "no smithing recipe for it");
        ItemStack out = recipe.get().value().assemble(in, h.getLevel().registryAccess());
        h.assertTrue(out.is(ModSling.PITH_SLINGSHOT.get()) && "Twang".equals(out.getHoverName().getString()), "it made " + out);
        h.succeed();
    }

    @GameTest(template = "empty27")
    public static void thePouchTakesOnlySmallCreatures(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.PITH_SLINGSHOT.get());
        p.setShiftKeyDown(true);
        Slime big = beside(h, EntityType.SLIME);
        big.setSize(2, true);
        Mob husk = beside(h, EntityType.HUSK);
        for (Mob m : new Mob[] {big, husk}) {
            p.interactOn(m, InteractionHand.MAIN_HAND);
            h.assertFalse(PithSlingshotItem.loaded(p.getMainHandItem()) || m.isRemoved(), "a " + m.getType().toShortString() + " went into the pouch");
            m.discard();
        }
        // A named one goes in, stays itself, and comes out again on a block.
        Mob scutter = ModPrey.SCUTTER.get().create(h.getLevel()); // by hand: the helper's are all marked as kept
        scutter.moveTo(h.absoluteVec(new Vec3(4.5, FLOOR, 12.2)));
        h.getLevel().addFreshEntity(scutter);
        scutter.setCustomName(Component.literal("Bowler"));
        scutter.setHealth(2);
        load(h, p, scutter);
        var lines = p.getMainHandItem().getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(h.getLevel()), p, net.minecraft.world.item.TooltipFlag.NORMAL);
        h.assertTrue(lines.stream().anyMatch(l -> l.toString().contains("Bowler")), "the pouch doesn't tell its name: " + lines);
        p.setShiftKeyDown(true);
        var top = h.absoluteVec(new Vec3(7.5, FLOOR, 13.5));
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(top, net.minecraft.core.Direction.UP, BlockPos.containing(top).below(), false));
        var out = h.getLevel().getEntitiesOfClass(Scutter.class, arena(h));
        h.assertTrue(out.size() == 1 && "Bowler".equals(out.get(0).getName().getString()) && out.get(0).getHealth() == 2, "it did not come out as it went in: " + out);
        h.assertTrue(out.get(0).isPersistenceRequired(), "carried off and set down, it may vanish");
        h.assertFalse(PithSlingshotItem.loaded(p.getMainHandItem()), "the pouch still holds it: one creature became two");
        out.forEach(Entity::discard);
        done(h, p);
        h.succeed();
    }

    /** Neither workbench may make one sling of two while somebody sits in either; its own upkeep still works. */
    @GameTest(template = "empty27")
    public static void noWorkbenchUsesUpALoadedPouch(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.PITH_SLINGSHOT.get());
        load(h, p, beside(h, EntityType.ENDERMITE));
        ItemStack full = p.getMainHandItem().copy(), empty = new ItemStack(ModSling.PITH_SLINGSHOT.get());
        full.setDamageValue(100);
        empty.setDamageValue(100);
        var grid = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(full, empty));
        h.assertTrue(h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).isEmpty(), "a crafting grid would use it up");
        var at = net.minecraft.world.inventory.ContainerLevelAccess.create(h.getLevel(), p.blockPosition());
        var anvil = new net.minecraft.world.inventory.AnvilMenu(1, p.getInventory(), at);
        p.experienceLevel = 30;
        anvil.getSlot(0).set(empty.copy());
        anvil.getSlot(1).set(full.copy());
        h.assertTrue(anvil.getSlot(2).getItem().isEmpty(), "an anvil would use it up");
        anvil.getSlot(0).set(full.copy());
        anvil.getSlot(1).set(new ItemStack(Items.STRING));
        h.assertTrue(PithSlingshotItem.loaded(anvil.getSlot(2).getItem()), "mended with String it did not keep its creature: " + anvil.getSlot(2).getItem());
        for (boolean top : new boolean[] {true, false}) {
            var stone = new net.minecraft.world.inventory.GrindstoneMenu(1, p.getInventory(), at);
            stone.getSlot(0).set((top ? full : empty).copy());
            stone.getSlot(1).set((top ? empty : full).copy());
            h.assertTrue(stone.getSlot(2).getItem().isEmpty(), "a grindstone would use it up");
        }
        done(h, p);
        h.succeed();
    }

    /** The reason to have one: an Enderman's blow at the Endermite lands on the mob that wears it. */
    @GameTest(template = "empty27")
    public static void endermenBeatWhatAnEndermiteClingsTo(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.PITH_SLINGSHOT.get());
        Mob husk = dummy(h, EntityType.HUSK, 11);
        Endermite mite = beside(h, EntityType.ENDERMITE);
        mite.setCustomName(Component.literal("Nip"));
        sling(h, p, mite);
        h.runAfterDelay(20, () -> {
            h.assertTrue(husk.getFirstPassenger() instanceof Endermite e && Clinging.clings(e), "no Endermite holds on to it: " + husk.getPassengers());
            Endermite on = (Endermite) husk.getFirstPassenger();
            h.assertTrue(on.getY() < husk.getEyeY() && on.distanceTo(husk) < 2, "it sits on the head, out of the way");
            EnderMan man = h.spawn(EntityType.ENDERMAN, new Vec3(12.5, FLOOR, 13.5));
            float host = husk.getHealth(), bit = on.getHealth();
            husk.invulnerableTime = 0;
            man.doHurtTarget(on);
            h.assertTrue(husk.getHealth() < host, "the blow did not land on the host");
            h.assertTrue(on.getHealth() == bit, "the Endermite was hurt");
            h.assertTrue(husk.getLastHurtByMob() == man, "the host does not blame the Enderman");
            h.assertTrue(SeenKiller.of(husk) == p, "the player is not credited");
            on.discard();
            man.discard();
            husk.discard();
            done(h, p);
            h.succeed();
        });
    }

    /** A Custodian killed the Endermite on its back with its first swing (playtest 2026-12-23): the host can't reach it, and shakes it off alive. */
    @GameTest(template = "empty27", timeoutTicks = 300)
    public static void theHostShakesItOffAlive(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.PITH_SLINGSHOT.get());
        Mob golem = dummy(h, EntityType.IRON_GOLEM, 11);
        sling(h, p, beside(h, EntityType.ENDERMITE));
        Endermite[] on = new Endermite[1];
        h.startSequence().thenExecuteAfter(20, () -> {
            h.assertTrue(golem.getFirstPassenger() instanceof Endermite, "no Endermite holds on to it: " + golem.getPassengers());
            on[0] = (Endermite) golem.getFirstPassenger();
            float full = on[0].getHealth();
            golem.doHurtTarget(on[0]);
            h.assertTrue(on[0].getHealth() == full && on[0].getVehicle() == golem, "the host struck what is on its back");
            h.assertTrue(on[0].hurt(p.damageSources().playerAttack(p), 1), "nobody else can hurt it either");
        }).thenExecuteAfter(SlingConfig.clingShakeOffTicks() - 40, () -> h.assertTrue(on[0].getVehicle() == golem, "it let go too soon"))
        .thenExecuteAfter(40, () -> {
            h.assertTrue(on[0].isAlive() && on[0].getVehicle() == null && !Clinging.clings(on[0]), "it was not shaken off alive");
            h.assertTrue(on[0].distanceTo(golem) < 5, "it was thrown " + on[0].distanceTo(golem) + " blocks off");
            on[0].invulnerableTime = 0;
            float left = on[0].getHealth();
            golem.doHurtTarget(on[0]);
            h.assertTrue(on[0].getHealth() < left, "once off, it still can't be struck");
            on[0].discard();
            golem.discard();
            done(h, p);
        }).thenSucceed();
    }

    /** In a low, narrow place there is room only between the host's feet: not in the wall behind it, nor in the ceiling. */
    @GameTest(template = "empty27", timeoutTicks = 300)
    public static void itIsShakenOffUnhurtInATunnel(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.PITH_SLINGSHOT.get());
        Mob husk = dummy(h, EntityType.HUSK, 11.5);
        sling(h, p, beside(h, EntityType.ENDERMITE));
        Endermite[] on = new Endermite[1];
        float[] full = {0};
        h.startSequence().thenWaitUntil(() -> h.assertTrue(husk.getFirstPassenger() instanceof Endermite, "no Endermite holds on to it")).thenExecute(() -> {
            on[0] = (Endermite) husk.getFirstPassenger();
            full[0] = on[0].getHealth();
        }).thenExecuteAfter(SlingConfig.clingShakeOffTicks() - 10, () -> {
            var at = husk.blockPosition();
            for (var b : net.minecraft.core.BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 2, 1)))
                if (b.getY() == at.getY() + 2 || b.getX() != at.getX() || b.getZ() != at.getZ()) h.getLevel().setBlockAndUpdate(b, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        }).thenWaitUntil(() -> h.assertTrue(on[0].getVehicle() == null, "it still holds on")).thenExecuteAfter(20, () -> {
            h.assertTrue(on[0].getHealth() == full[0], "it lost " + (full[0] - on[0].getHealth()) + " in the wall");
            on[0].discard();
            husk.discard();
            done(h, p);
        }).thenSucceed();
    }

    @GameTest(template = "empty27")
    public static void aScutterBowlsItsTargetOverUnhurt(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.PITH_SLINGSHOT.get());
        Mob husk = h.spawn(EntityType.HUSK, new Vec3(10, FLOOR, 13.5)); // with its wits: knockback needs them
        husk.goalSelector.removeAllGoals(g -> true);
        husk.targetSelector.removeAllGoals(g -> true);
        double was = husk.getX();
        sling(h, p, beside(h, ModPrey.SCUTTER.get()));
        h.runAfterDelay(30, () -> {
            h.assertTrue(husk.getX() - was > 3, "pushed only " + (husk.getX() - was));
            var s = h.getLevel().getEntitiesOfClass(Scutter.class, arena(h));
            h.assertTrue(s.size() == 1 && s.get(0).getHealth() == s.get(0).getMaxHealth() && !s.get(0).isPassenger(), "the Scutter did not come off whole: " + s);
            s.forEach(Entity::discard);
            husk.discard();
            done(h, p);
            h.succeed();
        });
    }

    @GameTest(template = "empty27")
    public static void aScutterComesBackOffAWall(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.PITH_SLINGSHOT.get());
        for (int y = 2; y < 8; y++) for (int z = 9; z < 18; z++) h.setBlock(new BlockPos(12, y, z), Blocks.STONE);
        sling(h, p, beside(h, ModPrey.SCUTTER.get()));
        boolean[] back = {false};
        h.onEachTick(() -> h.getLevel().getEntitiesOfClass(Scutter.class, arena(h)).forEach(s -> back[0] |= s.isPassenger() && s.getVehicle().getDeltaMovement().x < -0.3));
        h.succeedWhen(() -> {
            h.assertTrue(back[0], "it did not bounce");
            var s = h.getLevel().getEntitiesOfClass(Scutter.class, arena(h), x -> !x.isPassenger());
            h.assertTrue(s.size() == 1 && h.getLevel().noCollision(s.get(0)), "it ended up in the wall, or nowhere: " + s);
            s.forEach(Entity::discard);
            done(h, p);
        });
    }

    /** Off the floor right in front of a thin wall: what is left of that tick's way must not carry it through. */
    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void aBouncingScutterStaysOnThisSideOfAWall(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.PITH_SLINGSHOT.get());
        for (int y = 2; y < 9; y++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(9, y, z), Blocks.STONE);
        double wall = h.absoluteVec(new Vec3(9, 0, 0)).x;
        for (int i = 0; i < 8; i++) {
            int n = i;
            h.runAfterDelay(1 + 12 * i, () -> {
                aim(p, h.absoluteVec(new Vec3(8.2 + 0.1 * n, FLOOR, 13.5)));
                sling(h, p, beside(h, ModPrey.SCUTTER.get()));
            });
        }
        h.runAfterDelay(98, () -> h.succeedWhen(() -> {
            var all = h.getLevel().getEntitiesOfClass(Scutter.class, arena(h));
            h.assertTrue(all.size() == 8 && all.stream().noneMatch(Entity::isPassenger), "not all down yet: " + all);
            for (Scutter s : all) h.assertTrue(s.getX() < wall && !s.isInWall(), "one went into the wall or through it: " + s);
            all.forEach(Entity::discard);
            done(h, p);
        }));
    }

    @GameTest(template = "empty27")
    public static void aTearCubeSoaksAnEnderman(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.PITH_SLINGSHOT.get());
        for (int y = 2; y < 6; y++) for (int z = 11; z < 16; z++) h.setBlock(new BlockPos(13, y, z), Blocks.STONE);
        // Behind the spot it bursts at: an Enderman steps out of the way of anything that would hit it.
        EnderMan man = h.spawn(EntityType.ENDERMAN, new Vec3(11.5, FLOOR, 15.5));
        man.setNoAi(true);
        float full = man.getHealth();
        Slime cube = beside(h, ModTearPond.TEAR_CUBE.get());
        cube.setSize(1, true);
        sling(h, p, cube);
        h.succeedWhen(() -> {
            h.assertTrue(man.getHealth() < full, "the Enderman was not soaked");
            man.discard();
            done(h, p);
        });
    }

    @GameTest(template = "empty27")
    public static void tinySlimesSlowAndTinyMagmaCubesBurn(GameTestHelper h) {
        ServerPlayer p = shooter(h, ModSling.PITH_SLINGSHOT.get());
        Mob husk = dummy(h, EntityType.HUSK, 10);
        Slime slime = beside(h, EntityType.SLIME);
        slime.setSize(1, true);
        sling(h, p, slime);
        h.runAfterDelay(25, () -> {
            h.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "a slime did not slow it");
            Slime magma = beside(h, EntityType.MAGMA_CUBE);
            magma.setSize(1, true);
            sling(h, p, magma);
        });
        h.runAfterDelay(26, () -> h.succeedWhen(() -> {
            h.assertTrue(husk.isOnFire(), "a Magma Cube did not set it alight");
            h.getLevel().getEntitiesOfClass(Slime.class, arena(h)).forEach(Entity::discard);
            husk.discard();
            done(h, p);
        }));
    }

    // ---- the thrown bottles ----

    /** Thrown for real: a hunting Husk and an angry Enderman lose the player, one behind a wall doesn't, and the mote lives. */
    @GameTest(template = "empty27")
    public static void aBurstingMoteDazzles(GameTestHelper h) {
        ServerPlayer p = shooter(h, Items.AIR);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModMotes.BOTTLED_VOID_MOTE.get()));
        Mob husk = h.spawn(EntityType.HUSK, new Vec3(11, FLOOR, 12)), hid = h.spawn(EntityType.HUSK, new Vec3(11.5, FLOOR, 17.5));
        EnderMan man = h.spawn(EntityType.ENDERMAN, new Vec3(11, FLOOR, 14.6));
        for (int y = 2; y < 7; y++) for (int x = 6; x < 18; x++) h.setBlock(new BlockPos(x, y, 16), Blocks.STONE);
        for (Mob m : new Mob[] {husk, hid, man}) {
            m.goalSelector.removeAllGoals(g -> true); // they stay where they are; whom they are after is what counts
            m.targetSelector.removeAllGoals(g -> true);
            m.setTarget(p);
        }
        man.setPersistentAngerTarget(p.getUUID());
        man.setRemainingPersistentAngerTime(400);
        aim(p, h.absoluteVec(new Vec3(9.5, FLOOR, 13.3)));
        p.gameMode.useItem(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        h.succeedWhen(() -> {
            h.assertTrue(husk.hasEffect(ModSling.DAZZLED) && man.hasEffect(ModSling.DAZZLED), "not dazzled");
            h.assertTrue(husk.getTarget() == null && man.getTarget() == null && !man.isAngryAt(p), "they are still after the player");
            husk.setTarget(p);
            h.assertTrue(husk.getTarget() == null, "dazzled, it picked the player out again");
            h.assertTrue(hid.getTarget() == p && !hid.hasEffect(ModSling.DAZZLED), "it dazzled through a wall");
            var free = h.getLevel().getEntitiesOfClass(VoidMote.class, arena(h));
            h.assertTrue(free.size() == 1, "motes set free: " + free.size());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
            p.interactOn(free.get(0), InteractionHand.MAIN_HAND);
            h.assertTrue(p.getMainHandItem().is(ModMotes.BOTTLED_VOID_MOTE.get()), "the mote could not be bottled again");
            for (Mob m : new Mob[] {husk, hid, man}) m.discard();
            done(h, p);
        });
    }

    @GameTest(template = "empty27")
    public static void weightBringsAPhantomDown(GameTestHelper h) {
        shooterFloor(h);
        Phantom ph = h.spawn(EntityType.PHANTOM, new Vec3(13.5, FLOOR + 12, 13.5)), free = h.spawn(EntityType.PHANTOM, new Vec3(18.5, FLOOR + 12, 18.5));
        float full = ph.getHealth();
        for (Phantom each : new Phantom[] {ph, free}) {
            each.finalizeSpawn(h.getLevel(), h.getLevel().getCurrentDifficultyAt(each.blockPosition()), net.minecraft.world.entity.MobSpawnType.MOB_SUMMONED, null); // it circles about here
            each.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400)); // the sun must not do the hurting
        }
        ph.addEffect(new MobEffectInstance(ModPotions.WEIGHT, 400));
        double floor = h.absoluteVec(new Vec3(0, FLOOR, 0)).y;
        h.runAfterDelay(60, () -> {
            h.assertTrue(!ph.isAlive() || ph.getY() < floor + 1.5, "it still flies at " + (ph.getY() - floor));
            h.assertTrue(ph.getHealth() < full, "the landing did not hurt it");
            h.assertTrue(free.getHealth() == full, "the other one was hurt as well: this proves nothing");
            h.assertTrue(free.getY() > floor + 1.5, "the other one came down too");
            ph.discard();
            free.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty27")
    public static void aFloatingMobIsKnockedMuchFurther(GameTestHelper h) {
        shooterFloor(h);
        double[] went = new double[2];
        for (int i = 0; i < 2; i++) {
            Mob husk = h.spawn(EntityType.HUSK, new Vec3(6, FLOOR, 8 + 8 * i));
            if (i == 1) husk.addEffect(new MobEffectInstance(ModMaterials.FLOATING, 400));
            husk.knockback(0.5, -1, 0);
            went[i] = husk.getDeltaMovement().x;
            husk.discard();
        }
        h.assertTrue(went[1] > went[0] * (SlingConfig.floatingKnockback() - 0.3), "knocked " + went[1] + " against " + went[0]);
        h.succeed();
    }

    private static void shooterFloor(GameTestHelper h) {
        for (int x = 0; x < 27; x++) for (int z = 0; z < 27; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    /** The player a kill of {@code e} would count for, asked as loot asks. */
    private static final class SeenKiller {
        static Entity of(Mob e) {
            try {
                var f = net.minecraft.world.entity.LivingEntity.class.getDeclaredField("lastHurtByPlayer");
                f.setAccessible(true);
                return (Entity) f.get(e);
            } catch (ReflectiveOperationException x) {
                throw new IllegalStateException(x);
            }
        }
    }
}
