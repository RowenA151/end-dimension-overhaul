package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.effect.Ascent;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M3 #24: the Potion of Ascent. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class AscentGameTests {
    private AscentGameTests() {}

    private static ItemStack potion(net.minecraft.core.Holder<net.minecraft.world.item.alchemy.Potion> p) {
        return PotionContents.createItemStack(Items.POTION, p);
    }

    @SuppressWarnings("removal")
    private static ServerPlayer airborne(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 3, 1.5));
        p.teleportTo(at.x, at.y, at.z);
        p.setOnGround(false);
        return p;
    }

    private static MobEffectInstance ascent(int ticks) {
        return new MobEffectInstance(ModPotions.ASCENT, ticks, 0);
    }

    @GameTest(template = "empty")
    public static void brewsFromSlowFallingAndChargesStretchIt(GameTestHelper h) {
        var brewing = h.getLevel().potionBrewing();
        h.assertTrue(brewing.mix(new ItemStack(Items.PHANTOM_MEMBRANE), potion(Potions.AWKWARD)).get(DataComponents.POTION_CONTENTS)
                .is(Potions.SLOW_FALLING), "awkward + membrane is no longer vanilla's Slow Falling");
        h.assertTrue(brewing.mix(new ItemStack(Items.PHANTOM_MEMBRANE), potion(Potions.SLOW_FALLING)).get(DataComponents.POTION_CONTENTS)
                .is(ModPotions.POTION_OF_ASCENT), "slow falling + membrane is not Ascent");
        var doubled = brewing.mix(new ItemStack(Items.GLOWSTONE_DUST), potion(ModPotions.POTION_OF_ASCENT)).get(DataComponents.POTION_CONTENTS);
        h.assertTrue(doubled.is(ModPotions.ASCENT_DOUBLE), "glowstone is not double charge");
        int base = ModPotions.POTION_OF_ASCENT.value().getEffects().get(0).getDuration();
        int twice = ModPotions.ASCENT_DOUBLE.value().getEffects().get(0).getDuration();
        h.assertTrue(base == EndOverhaulConfig.ascentDuration() && twice == Math.round(base * EndOverhaulConfig.doubleCharge()),
                "charge does not stretch the duration: " + base + " -> " + twice);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void drinkingLaunchesThenTheWingsOpen(GameTestHelper h) {
        ServerPlayer p = airborne(h);
        p.addEffect(ascent(600));
        h.runAfterDelay(2, () -> {
            var launch = Ascent.launchOf(p);
            h.assertTrue(launch != null && p.hasEffect(MobEffects.LEVITATION), "no launch");
            h.assertTrue(Math.abs(launch.target() - Ascent.targetHeight(h.getLevel())) < 0.01, "launch aims at " + launch.target());
            h.assertTrue(Ascent.targetHeight(h.getLevel()) == EndOverhaulConfig.ascentCloudHeight() + EndOverhaulConfig.ascentAbove(),
                    "Overworld target is not cloud + margin");
            h.assertFalse(Ascent.hasWings(p), "wings open during the launch");
            p.teleportTo(p.getX(), launch.target() + 1, p.getZ());
            p.setOnGround(false);
            Ascent.tick(p);
            h.assertTrue(Ascent.launchOf(p) == null && !p.hasEffect(MobEffects.LEVITATION), "launch did not stop at the target");
            h.assertTrue(p.isFallFlying(), "wings did not open at the top");
            h.runAfterDelay(3, () -> {
                h.assertTrue(p.isFallFlying(), "wings folded with no elytra");
                h.assertTrue(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty(), "a fake elytra was equipped");
                p.removeEffect(ModPotions.ASCENT);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void aRoofStopsTheLaunch(GameTestHelper h) {
        ServerPlayer p = airborne(h);
        p.addEffect(ascent(600));
        h.runAfterDelay(2, () -> {
            h.assertTrue(Ascent.launchOf(p) != null, "no launch");
            // Never climbing: past the lag grace, then a stall.
            for (int i = 0; i <= EndOverhaulConfig.ascentGraceTicks() + EndOverhaulConfig.ascentStallTicks(); i++) Ascent.tick(p);
            h.assertTrue(Ascent.launchOf(p) == null && !p.hasEffect(MobEffects.LEVITATION), "a stalled launch never gave up");
            p.removeEffect(ModPotions.ASCENT);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void splashedByAnotherLaunchesNoOne(GameTestHelper h) {
        ServerPlayer p = airborne(h);
        var thrower = h.spawn(EntityType.ZOMBIE, 2, 2, 2);
        p.addEffect(ascent(600), thrower);
        h.runAfterDelay(3, () -> {
            h.assertTrue(Ascent.launchOf(p) == null && !p.hasEffect(MobEffects.LEVITATION), "another's splash launched the player");
            h.assertTrue(p.hasEffect(ModPotions.ASCENT), "the effect itself did not apply");
            p.removeEffect(ModPotions.ASCENT);
            thrower.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void noFallDamageAndASoftLandingAfter(GameTestHelper h) {
        ServerPlayer p = airborne(h);
        p.addEffect(ascent(600), p);
        h.runAfterDelay(2, () -> {
            Ascent.tick(p); // let any launch be
            p.removeEffect(MobEffects.LEVITATION);
            float hp = p.getHealth();
            p.causeFallDamage(40, 1.0F, p.damageSources().fall());
            h.assertTrue(p.getHealth() == hp, "fall damage under Ascent");
            h.assertTrue(p.tryToStartFallFlying() || p.isFallFlying(), "no wings without an elytra");
            p.setOnGround(false);
            // Milk: the real path, which iterates the effects while it removes them.
            p.removeEffectsCuredBy(net.neoforged.neoforge.common.EffectCures.MILK);
            Ascent.tick(p);
            h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING) && p.getPersistentData().contains(Ascent.LANDING), "ended in the air with no Slow Falling");
            Ascent.tick(p);
            h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "Slow Falling ended before touchdown");
            p.setOnGround(true);
            Ascent.tick(p);
            h.assertFalse(p.hasEffect(MobEffects.SLOW_FALLING), "Slow Falling outlasted touchdown");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void runningOutInTheAirGlidesDown(GameTestHelper h) {
        ServerPlayer p = airborne(h);
        p.addEffect(ascent(6), p);
        h.runAfterDelay(2, () -> {
            // Run the player's own ticks (effects count down there) until it runs out, in the air.
            for (int i = 0; i < 10; i++) {
                p.setOnGround(false);
                p.doTick();
            }
            p.setOnGround(false);
            Ascent.tick(p);
            h.assertFalse(p.hasEffect(ModPotions.ASCENT), "Ascent did not run out");
            h.assertTrue(Ascent.launchOf(p) == null && !p.hasEffect(MobEffects.LEVITATION), "the launch outlived the potion");
            h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "no Slow Falling after running out in the air");
            p.setOnGround(true);
            Ascent.tick(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void ownSlowFallingOutlastsTouchdown(GameTestHelper h) {
        ServerPlayer p = airborne(h);
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
        p.addEffect(ascent(600), p);
        h.runAfterDelay(2, () -> {
            p.setOnGround(false);
            p.removeEffect(ModPotions.ASCENT);
            Ascent.tick(p);
            p.setOnGround(true);
            Ascent.tick(p);
            h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "touchdown took the player's own Slow Falling");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void drinkingAgainLaunchesAgain(GameTestHelper h) {
        ServerPlayer p = airborne(h);
        var thrower = h.spawn(EntityType.ZOMBIE, 2, 2, 2);
        p.addEffect(ascent(600), thrower); // wings from another's splash
        h.runAfterDelay(2, () -> {
            h.assertTrue(Ascent.launchOf(p) == null, "another's splash launched");
            p.addEffect(ascent(600)); // now drinks their own
            thrower.discard();
            h.runAfterDelay(2, () -> {
                h.assertTrue(Ascent.launchOf(p) != null, "drinking with Ascent already on did not launch");
                p.removeEffect(ModPotions.ASCENT);
                Ascent.tick(p);
                h.assertTrue(Ascent.launchOf(p) == null && !p.hasEffect(MobEffects.LEVITATION), "milk mid-launch left the launch running");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void theNetherHasNoSkyToClimb(GameTestHelper h) {
        h.assertTrue(Double.isNaN(Ascent.targetHeight(h.getLevel().getServer().getLevel(Level.NETHER))), "Nether gives a launch height");
        double end = Ascent.targetHeight(h.getLevel().getServer().getLevel(Level.END));
        double cloud = io.github.rowena151.endoverhaul.domain.Domains.cloudHeight(h.getLevel().getServer().getLevel(Level.END));
        h.assertTrue(Math.abs(end - (cloud + EndOverhaulConfig.ascentAbove())) < 0.01, "End target is not the tide's cloud + margin");
        h.succeed();
    }
}
