package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.shelf.DriftFields;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class ShelfGameTests {
    @GameTest(template = "empty5", timeoutTicks = 120)
    public static void aDriftCrystalLightensWhatIsNearAndLetsGoWhenItIsBroken(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 2), ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true));
        var z = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        z.setPersistenceRequired();
        z.setNoAi(true);
        double normal = Attributes.GRAVITY.value().getDefaultValue();
        h.runAfterDelay(25, () -> {
            double g = z.getAttributeValue(Attributes.GRAVITY);
            h.assertTrue(Math.abs(g - normal * EndOverhaulConfig.shelfGravity()) < 1e-6, "gravity in the field is " + g);
            z.fallDistance = 30;
        });
        h.runAfterDelay(27, () -> {
            h.assertTrue(z.fallDistance == 0, "a drifting zombie kept its fall distance");
            h.destroyBlock(new BlockPos(2, 1, 2)); // the field goes with its crystal (an entity far off stops ticking in tests)
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(z.getAttributeValue(Attributes.GRAVITY) == normal, "gravity stayed low after the field went, at " + z.blockPosition()
                    + " (field " + DriftFields.fieldAt(h.getLevel(), z.blockPosition()) + ", crystal " + h.absolutePos(new BlockPos(2, 1, 2)) + ")");
            z.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", timeoutTicks = 60)
    public static void aBrokenDriftCrystalLeavesNoField(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true));
        h.assertTrue(DriftFields.fieldAt(h.getLevel(), h.absolutePos(at.above())).isPresent(), "no field over a fresh Drift Crystal");
        h.destroyBlock(at);
        h.assertTrue(DriftFields.fieldAt(h.getLevel(), h.absolutePos(at.above())).isEmpty(), "a broken crystal still made a field");
        h.setBlock(at, ModShelf.DRIFT_CRYSTAL.get()); // placed by hand: a lamp, no field
        h.assertTrue(DriftFields.fieldAt(h.getLevel(), h.absolutePos(at.above())).isEmpty(), "a placed (not grown) crystal made a field");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "heart_drift")
    public static void aDragonHeartPowersItsNearestPlacedCrystalsAndRedstoneStillsThem(GameTestHelper h) {
        var l = h.getLevel();
        var crystal = ModShelf.DRIFT_CRYSTAL.get().defaultBlockState();
        BlockPos[] at = {new BlockPos(1, 1, 0), new BlockPos(2, 1, 0), new BlockPos(3, 1, 0), new BlockPos(4, 1, 0)};
        for (BlockPos p : at) h.setBlock(p, crystal);
        // Asked of the crystal itself: a field left near this plot by another batch's grown crystal must not count.
        for (BlockPos p : at)
            h.assertFalse(DriftFields.holdsField(l, h.absolutePos(p), l.getBlockState(h.absolutePos(p))), "a placed crystal made a field with no Heart");
        BlockPos heart = new BlockPos(0, 1, 0);
        h.setBlock(heart, io.github.rowena151.endoverhaul.registry.ModDomain.DRAGON_HEART.get());
        try {
            int max = EndOverhaulConfig.heartCrystals();
            for (int i = 0; i < at.length; i++)
                h.assertTrue(DriftFields.holdsField(l, h.absolutePos(at[i]), l.getBlockState(h.absolutePos(at[i]))) == (i < max),
                        "crystal " + i + " from the Heart " + (i < max ? "is not" : "is") + " powered (it powers " + max + ")");
            h.assertTrue(DriftFields.fieldAt(l, h.absolutePos(at[0].above())).isPresent(), "no field over a Heart-powered crystal");
            // and it looks it: the gem floats over the powered ones only
            for (int i = 0; i < at.length; i++) {
                BlockPos p = h.absolutePos(at[i]);
                var be = (io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity) l.getBlockEntity(p);
                be.recheckHeart();
                io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity.tick(l, p, l.getBlockState(p), be);
                h.assertTrue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.works(l.getBlockState(p)) == (i < max), "crystal " + i + " looks the wrong way for its power");
            }
            double reach = EndOverhaulConfig.shelfRadius() * EndOverhaulConfig.heartFieldScale();
            h.assertTrue(DriftFields.fieldAt(l, h.absolutePos(at[0]).above((int) Math.ceil(reach) + 2)).isEmpty(), "a Heart-powered field is as big as a grown one");
            h.setBlock(at[0].above(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
            h.assertTrue(l.getBlockState(h.absolutePos(at[0])).getValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.POWERED), "redstone did not reach the crystal");
            h.assertFalse(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.works(l.getBlockState(h.absolutePos(at[0]))), "a stilled crystal still looks alive");
            h.assertFalse(DriftFields.holdsField(l, h.absolutePos(at[0]), l.getBlockState(h.absolutePos(at[0]))), "a crystal under a redstone signal kept its field");
        } finally {
            h.destroyBlock(heart); // the Heart registry is the whole server's: leave no zone behind for other tests
        }
        h.assertFalse(DriftFields.holdsField(l, h.absolutePos(at[1]), l.getBlockState(h.absolutePos(at[1]))), "a crystal kept its field after the Heart was taken");
        h.succeed();
    }

    /**
     * A placed crystal away from any Heart holds its smaller field while it has XP fed to it (crouch-use, empty hand),
     * uses it up while the field is on, and goes out when it is empty; redstone stills a fed one and stops its drain.
     */
    @GameTest(template = "empty5", batch = "drift_fuel", timeoutTicks = 400)
    @SuppressWarnings("removal")
    public static void aFedPlacedCrystalHoldsItsFieldUntilItsXpRunsOut(GameTestHelper h) {
        var l = h.getLevel();
        BlockPos at = new BlockPos(1, 1, 2), stilled = new BlockPos(4, 1, 4);
        h.setBlock(at, ModShelf.DRIFT_CRYSTAL.get());
        h.setBlock(stilled, ModShelf.DRIFT_CRYSTAL.get());
        BlockPos abs = h.absolutePos(at);
        if (DriftFields.heartPowered(l, abs)) { h.succeed(); return; } // another batch's Heart is near: nothing to show here
        var be = (io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity) l.getBlockEntity(abs);
        h.assertTrue(be != null, "a placed crystal has no XP store");
        h.assertFalse(DriftFields.holdsField(l, abs, l.getBlockState(abs)), "an unfed placed crystal made a field");
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        p.giveExperienceLevels(3);
        p.setShiftKeyDown(true);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false);
        p.gameMode.useItemOn(p, l, p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        h.assertTrue(be.storedXp() > 0, "crouch-use with an empty hand fed it nothing");
        h.assertTrue(p.experienceLevel == 3 - EndOverhaulConfig.driftFeedLevels(), "feeding took " + (3 - p.experienceLevel) + " levels");
        h.assertTrue(l.getBlockState(abs).getValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.FUELED), "a fed crystal is not marked fed");
        h.assertTrue(DriftFields.holdsField(l, abs, l.getBlockState(abs)), "a fed placed crystal made no field");
        h.assertTrue(DriftFields.fieldAt(l, abs.above()).isPresent(), "no field over a fed placed crystal");
        double reach = EndOverhaulConfig.shelfRadius() * EndOverhaulConfig.heartFieldScale();
        h.assertTrue(DriftFields.fieldAt(l, abs.above((int) Math.ceil(reach) + 2)).filter(c -> c.equals(abs)).isEmpty(), "a fed placed field is as big as a grown one");
        l.getServer().getPlayerList().remove(p);
        // A stilled crystal keeps its XP: no field, no drain.
        h.setBlock(stilled.above(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
        BlockPos sAbs = h.absolutePos(stilled);
        var sBe = (io.github.rowena151.endoverhaul.shelf.DriftCrystalBlockEntity) l.getBlockEntity(sAbs);
        sBe.setStoredXp(5);
        h.assertFalse(DriftFields.holdsField(l, sAbs, l.getBlockState(sAbs)), "a fed crystal under redstone kept its field");
        int drain = EndOverhaulConfig.driftDrainTicks();
        if (drain <= 0 || drain > 300) { h.succeed(); return; } // free fields (or too slow to wait for) never run out
        be.setStoredXp(1); // one point left: it is gone within one drain period
        h.runAfterDelay(drain + 5, () -> {
            h.assertTrue(be.storedXp() == 0, "the field used none of its XP: " + be.storedXp());
            h.assertFalse(l.getBlockState(abs).getValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.FUELED), "an empty crystal is still marked fed");
            h.assertFalse(DriftFields.holdsField(l, abs, l.getBlockState(abs)), "an empty placed crystal kept its field");
            h.assertTrue(sBe.storedXp() == 5, "a stilled crystal used its XP: " + sBe.storedXp());
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void driftingLightensAndWeightHoldsYouDown(GameTestHelper h) {
        var l = h.getLevel();
        var brewing = l.potionBrewing();
        var leaping = net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.LEAPING);
        var crystal = new net.minecraft.world.item.ItemStack(ModShelf.SHELF_CRYSTAL_ITEM.get());
        var drifting = brewing.mix(crystal, leaping);
        h.assertTrue(drifting.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY)
                .is(io.github.rowena151.endoverhaul.registry.ModPotions.POTION_DRIFTING), "Leaping and a Shelf Crystal did not brew Drifting");
        var weight = brewing.mix(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FERMENTED_SPIDER_EYE), drifting);
        h.assertTrue(weight.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY)
                .is(io.github.rowena151.endoverhaul.registry.ModPotions.POTION_WEIGHT), "a Fermented Spider Eye did not turn Drifting to Weight");
        var z = h.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        z.setPersistenceRequired();
        z.setNoAi(true);
        double normal = z.getAttributeValue(Attributes.GRAVITY);
        z.addEffect(new net.minecraft.world.effect.MobEffectInstance(io.github.rowena151.endoverhaul.registry.ModPotions.DRIFTING, 200, 0));
        h.assertTrue(z.getAttributeValue(Attributes.GRAVITY) < normal * 0.7 && z.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) == 0, "Drifting did not lighten the zombie or stop its fall damage");
        z.removeAllEffects();
        z.addEffect(new net.minecraft.world.effect.MobEffectInstance(io.github.rowena151.endoverhaul.registry.ModPotions.WEIGHT, 200, 0));
        z.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LEVITATION, 100, 0));
        h.assertTrue(z.getAttributeValue(Attributes.GRAVITY) > normal * 1.4 && z.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 0.4, "Weight did not make the zombie heavy");
        h.runAfterDelay(20, () -> {
            var lev = z.getEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
            h.assertTrue(lev != null && lev.getDuration() <= 100 - 20 - 15, "Weight did not wear Levitation down faster (" + (lev == null ? 0 : lev.getDuration()) + " left)");
            z.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "drift_follow", timeoutTicks = 80)
    public static void arrowsAndThrownItemsArcFlatterAndRidersDriftInAField(GameTestHelper h) {
        var l = h.getLevel();
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.END_STONE);
        var arrowOut = new net.minecraft.world.entity.projectile.Arrow(EntityType.ARROW, l);
        arrowOut.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 3, 2.5)));
        double arrowG = arrowOut.getGravity();
        h.assertTrue(arrowG > 0, "an arrow has no gravity");
        // A pig ridden by a zombie, held mid-air (no AI, so it doesn't move: only drifting clears its fall distance), and
        // a zombie in a boat, before there is any field.
        var pig = h.spawn(EntityType.PIG, new BlockPos(1, 4, 1));
        pig.setPersistenceRequired();
        pig.setNoAi(true);
        var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 4, 1));
        zombie.setPersistenceRequired();
        zombie.setNoAi(true);
        h.assertTrue(zombie.startRiding(pig, true), "the zombie did not get on the pig");
        var boat = h.spawn(EntityType.BOAT, new BlockPos(3, 1, 3));
        var sailor = h.spawn(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        sailor.setPersistenceRequired();
        sailor.setNoAi(true);
        h.assertTrue(sailor.startRiding(boat, true), "the zombie did not get in the boat");
        double normal = Attributes.GRAVITY.value().getDefaultValue();
        h.setBlock(new BlockPos(2, 1, 2), ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true));
        double scale = EndOverhaulConfig.shelfProjectileGravity();
        var arrow = new net.minecraft.world.entity.projectile.Arrow(EntityType.ARROW, l);
        arrow.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 3, 2.5)));
        h.assertTrue(Math.abs(arrow.getGravity() - arrowG * scale) < 1e-9, "an arrow in the field has gravity " + arrow.getGravity() + ", not " + arrowG * scale);
        var ball = new net.minecraft.world.entity.projectile.Snowball(EntityType.SNOWBALL, l);
        ball.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 3, 3.5)));
        var plain = new net.minecraft.world.entity.projectile.Snowball(EntityType.SNOWBALL, l);
        h.assertTrue(Math.abs(ball.getGravity() - plain.getGravity() * scale) < 1e-9, "a snowball in the field has gravity " + ball.getGravity());
        // Out of the field (as far off as the test can reach), a projectile keeps its gravity.
        var far = new net.minecraft.world.entity.projectile.Arrow(EntityType.ARROW, l);
        far.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 3 + EndOverhaulConfig.shelfRadius() + 4, 2.5)));
        h.assertTrue(far.getGravity() == arrowG, "an arrow outside the field has gravity " + far.getGravity());
        h.runAfterDelay(25, () -> {
            h.assertTrue(Math.abs(pig.getAttributeValue(Attributes.GRAVITY) - normal * EndOverhaulConfig.shelfGravity()) < 1e-6, "a ridden pig in the field has gravity " + pig.getAttributeValue(Attributes.GRAVITY));
            h.assertTrue(Math.abs(zombie.getAttributeValue(Attributes.GRAVITY) - normal * EndOverhaulConfig.shelfGravity()) < 1e-6, "its rider has gravity " + zombie.getAttributeValue(Attributes.GRAVITY));
            h.assertTrue(Math.abs(sailor.getAttributeValue(Attributes.GRAVITY) - normal * EndOverhaulConfig.shelfGravity()) < 1e-6, "a zombie in a boat in the field has gravity " + sailor.getAttributeValue(Attributes.GRAVITY));
            h.assertFalse(pig.onGround(), "the pig came down; the fall distance check needs it mid-air");
            pig.fallDistance = 30;
            zombie.fallDistance = 30;
        });
        h.runAfterDelay(27, () -> {
            h.assertTrue(pig.fallDistance == 0 && zombie.fallDistance == 0, "a drifting mount or its rider kept its fall distance");
            h.destroyBlock(new BlockPos(2, 1, 2));
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(pig.getAttributeValue(Attributes.GRAVITY) == normal && zombie.getAttributeValue(Attributes.GRAVITY) == normal, "a mount or rider stayed light after the field went");
            h.assertTrue(sailor.getAttributeValue(Attributes.GRAVITY) == normal, "a zombie in a boat stayed light after the field went");
            zombie.stopRiding();
            zombie.discard();
            pig.discard();
            sailor.stopRiding();
            sailor.discard();
            boat.discard();
            h.succeed();
        });
    }

    /** A real arrow in flight drops far less over the same ticks inside a field than one outside it. */
    @GameTest(template = "empty5", batch = "drift_arrow", timeoutTicks = 60)
    public static void anArrowInFlightDropsLessInAField(GameTestHelper h) {
        var l = h.getLevel();
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.END_STONE);
        h.setBlock(new BlockPos(2, 1, 2), ModShelf.DRIFT_CRYSTAL.get().defaultBlockState().setValue(io.github.rowena151.endoverhaul.shelf.DriftCrystalBlock.NATURAL, true));
        int r = EndOverhaulConfig.shelfRadius();
        // Both fly along x inside the test's walls (about 3.5 blocks in 10 ticks); the outside one far enough overhead
        // that its whole flight is out of the field's reach. Its own batch: a neighbouring test's field would reach it.
        var in = new net.minecraft.world.entity.projectile.Arrow(EntityType.ARROW, l);
        var out = new net.minecraft.world.entity.projectile.Arrow(EntityType.ARROW, l);
        net.minecraft.world.phys.Vec3 inAt = h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 3, 2.5));
        net.minecraft.world.phys.Vec3 outAt = h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 3 + r + 8, 2.5));
        for (var a : new net.minecraft.world.entity.projectile.Arrow[] {in, out}) {
            a.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
            a.setPos(a == in ? inAt : outAt);
            a.setDeltaMovement(0.35, 0, 0);
            l.addFreshEntity(a);
        }
        h.runAfterDelay(10, () -> {
            double dropIn = inAt.y - in.getY(), dropOut = outAt.y - out.getY();
            h.assertTrue(in.isAlive() && out.isAlive() && in.distanceToSqr(inAt) > 4, "the arrows didn't fly (" + in.position() + ", " + out.position() + ")");
            h.assertTrue(dropOut > 0.5, "the arrow outside the field hardly dropped: " + dropOut);
            double scale = EndOverhaulConfig.shelfProjectileGravity();
            h.assertTrue(dropIn < dropOut * (scale + 1.0) / 2.0, "an arrow in the field dropped " + dropIn + ", one outside " + dropOut);
            in.discard();
            out.discard();
            h.succeed();
        });
    }
}
