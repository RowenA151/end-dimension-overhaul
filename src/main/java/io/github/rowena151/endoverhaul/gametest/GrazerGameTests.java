package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Breath;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.GrazerSpawner;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class GrazerGameTests {
    /** A placed Heart's zone over the test, so the Grazer is nourished outside the End. Removed by the caller. */
    private static BlockPos heart(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 0, 2));
        HeartRegistry.get(h.getLevel().getServer()).add(h.getLevel().dimension().location().toString(), at);
        return at;
    }

    private static void unheart(GameTestHelper h, BlockPos at) {
        HeartRegistry.get(h.getLevel().getServer()).remove(h.getLevel().dimension().location().toString(), at);
    }

    private static BreathGrazer grazer(GameTestHelper h) {
        BreathGrazer g = h.spawn(ModGrazers.BREATH_GRAZER.get(), new BlockPos(2, 2, 2));
        g.setNoAi(true);
        return g;
    }

    private static int bulbs(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(2, 2, 2))).inflate(8),
                e -> e.getItem().is(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get())).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static void clearBulbs(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(2, 2, 2))).inflate(8),
                e -> e.getItem().is(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get())).forEach(net.minecraft.world.entity.Entity::discard);
    }

    /** A player's hit pops an orb for a Breath Bulb and takes no health; the last orb is never taken. */
    @GameTest(template = "empty5", batch = "grazer_orbs")
    public static void aPlayersHitPopsAnOrbForABreathBulbWithoutHurtingTheGrazer(GameTestHelper h) {
        BreathGrazer g = grazer(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(g.getX(), g.getY(), g.getZ() + 3, 180, 0);
        h.assertTrue(g.intactOrbs() == 3, "a fresh Grazer has " + g.intactOrbs() + " orbs");
        // A glass bottle no longer draws breath from it.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        p.interactOn(g, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE) && p.getInventory().countItem(Items.DRAGON_BREATH) == 0, "a glass bottle still draws breath");
        float health = g.getHealth();
        h.assertTrue(g.hurt(h.getLevel().damageSources().playerAttack(p), 6.0F), "the hit did not land");
        h.assertTrue(g.intactOrbs() == 2 && g.getHealth() == health, "after one hit: " + g.intactOrbs() + " orbs, health " + g.getHealth());
        h.assertTrue(bulbs(h) == 1, "one popped orb dropped " + bulbs(h) + " Breath Bulbs");
        h.assertTrue(g.shouldBeSaved(), "a harvested Grazer is ethereal");
        h.assertFalse(g.fleeingForItsOrbs(), "a Grazer with two orbs flees");
        // The same swing does not take a second orb.
        h.assertFalse(g.hurt(h.getLevel().damageSources().playerAttack(p), 6.0F), "a second hit in the same moment landed");
        h.assertTrue(g.intactOrbs() == 2, "one swing took two orbs");
        g.tickCount += 20;
        h.assertTrue(g.hurt(h.getLevel().damageSources().playerAttack(p), 6.0F), "the second hit did not land");
        h.assertTrue(g.intactOrbs() == 1 && g.getHealth() == health && bulbs(h) == 2, "after two hits: " + g.intactOrbs() + " orbs, " + bulbs(h) + " bulbs, health " + g.getHealth());
        h.assertTrue(g.fleeingForItsOrbs(), "a Grazer with two orbs gone does not flee");
        // The last orb is never taken: from here a hit is a wound, as it always was.
        g.tickCount += 20;
        g.hurt(h.getLevel().damageSources().playerAttack(p), 6.0F);
        h.assertTrue(g.intactOrbs() == 1 && bulbs(h) == 2, "the last orb was taken");
        h.assertTrue(g.isAlive() && g.getHealth() < health, "a Grazer down to its last orb is not hurt by a hit");
        h.assertFalse(g.popOrb(0, null) || g.popOrb(1, null) || g.popOrb(2, null), "the last orb can be popped");
        // Anything but a player hurts it at once, orbs or no orbs.
        BreathGrazer other = grazer(h);
        other.hurt(h.getLevel().damageSources().generic(), 2.0F);
        h.assertTrue(other.intactOrbs() == 3 && other.getHealth() < other.getMaxHealth(), "damage not from a player popped an orb");
        other.discard();
        g.discard();
        clearBulbs(h);
        h.succeed();
    }

    /** Orbs grow back one at a time, only while the Grazer is fed, and swell over the end of their time. */
    @GameTest(template = "empty5", batch = "grazer_orbs")
    public static void poppedOrbsGrowBackOneAtATimeWhileFed(GameTestHelper h) {
        BreathGrazer g = grazer(h);
        int time = EndOverhaulConfig.grazerOrbRegrowTicks();
        h.assertTrue(g.popOrb(io.github.rowena151.endoverhaul.entity.GrazerOrbs.LEFT, null) && g.popOrb(io.github.rowena151.endoverhaul.entity.GrazerOrbs.TOP, null), "could not pop two orbs");
        h.assertTrue(g.orbStage(0) == 0 && g.orbStage(1) == 10 && g.orbStage(2) == 0, "stages " + g.orbStage(0) + " " + g.orbStage(1) + " " + g.orbStage(2));
        for (int i = 0; i < 200; i++) g.growOrbs(false);
        h.assertTrue(g.regrowTicks() == time, "an unfed Grazer's orb grew");
        for (int i = 0; i < time - 1; i++) g.growOrbs(true);
        h.assertTrue(g.intactOrbs() == 1 && g.regrowTicks() == 1, "after all but a tick: " + g.intactOrbs() + " orbs, " + g.regrowTicks() + " ticks left");
        h.assertTrue(g.orbStage(0) == 9 && g.orbStage(2) == 0, "the regrowing orb is at stage " + g.orbStage(0) + ", the waiting one at " + g.orbStage(2));
        g.growOrbs(true);
        h.assertTrue(g.intactOrbs() == 2 && g.orbStage(0) == 10, "the first orb is not back after its time");
        h.assertTrue(g.regrowTicks() == time, "the second orb did not wait its turn: " + g.regrowTicks());
        // Saved and loaded with its missing orb.
        var tag = new net.minecraft.nbt.CompoundTag();
        g.addAdditionalSaveData(tag);
        BreathGrazer copy = grazer(h);
        copy.readAdditionalSaveData(tag);
        h.assertTrue(copy.intactOrbs() == 2 && copy.orbStage(2) == 0 && copy.regrowTicks() == time, "a saved Grazer forgot its missing orb");
        copy.discard();
        for (int i = 0; i < time; i++) g.growOrbs(true);
        h.assertTrue(g.intactOrbs() == 3 && g.regrowTicks() == 0, "the second orb is not back");
        g.discard();
        clearBulbs(h);
        h.succeed();
    }

    /** With two orbs gone it rises and drifts fast away from whoever took them. */
    @GameTest(template = "empty5", batch = "grazer_flee", timeoutTicks = 100)
    public static void aGrazerWithTwoOrbsGoneFleesUpAndAway(GameTestHelper h) {
        BreathGrazer g = grazer(h);
        g.setNoAi(false);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(g.getX() - 2, g.getY(), g.getZ(), 0, 0);
        Vec3 from = g.position();
        h.assertTrue(g.hurt(h.getLevel().damageSources().playerAttack(p), 1.0F), "the first hit did not land");
        g.tickCount += 20;
        h.assertTrue(g.hurt(h.getLevel().damageSources().playerAttack(p), 1.0F), "the second hit did not land");
        h.runAfterDelay(30, () -> {
            try {
                h.assertTrue(g.fleeingForItsOrbs(), "it stopped fleeing after 30 ticks");
                h.assertTrue(g.getX() - from.x > 1.0, "it did not drift away from the player: " + from + " to " + g.position());
                h.assertTrue(g.getY() - from.y > 0.5 || g.verticalCollision, "it did not rise: " + from + " to " + g.position());
            } finally {
                g.discard();
                clearBulbs(h);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void breathGelAndABottleMakeDragonsBreath(GameTestHelper h) {
        var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get()), new ItemStack(Items.GLASS_BOTTLE)));
        var made = h.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, h.getLevel())
                .map(r -> r.value().assemble(input, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        // Grazers themselves give none (T9); their gel bottles back into it at the crafting table (audit 2026-12-17).
        h.assertTrue(made.is(Items.DRAGON_BREATH), "Breath Gel and a glass bottle do not craft Dragon's Breath");
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "grazer_wild")
    public static void aWildGrazerIsEtherealWithAllItsOrbs(GameTestHelper h) {
        // Created by hand (h.spawn marks mobs persistent).
        BreathGrazer g = ModGrazers.BREATH_GRAZER.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        g.moveTo(at.x, at.y, at.z, 0, 0);
        g.setNoAi(true);
        h.getLevel().addFreshEntity(g);
        h.assertFalse(g.shouldBeSaved(), "a wild Grazer would be saved");
        h.assertTrue(g.intactOrbs() == 3, "a wild Grazer has " + g.intactOrbs() + " orbs");
        g.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "grazer_feed", timeoutTicks = 100)
    public static void aFeedingGrazerBreathesOutANewCloud(GameTestHelper h) {
        BlockPos heart = heart(h);
        BreathGrazer g = grazer(h);
        AreaEffectCloud cloud = new AreaEffectCloud(h.getLevel(), g.getX(), g.getY() - 1, g.getZ());
        cloud.setRadius(2.5F);
        cloud.setDuration(2000);
        cloud.addTag(Breath.TAG);
        h.getLevel().addFreshEntity(cloud);
        h.assertTrue(g.cloudHere(h.getLevel()) == cloud, "the Grazer is not in the cloud");
        g.setNoAi(false);
        g.getNavigation().stop();
        h.runAfterDelay(40, () -> {
            try {
                // Its own AI: in the cloud, nourished, it feeds and its feeding counts up toward the next breath out.
                h.assertTrue(g.isFeeding(), "a nourished Grazer in a cloud is not feeding");
                h.assertTrue(g.feedTicks() > 0, "a feeding Grazer's feeding does not count up");
                // Its breath out stops at the cap (placement on real land is checked in the smoke test).
                int cap = EndOverhaulConfig.breathMaxNearby() * EndOverhaulConfig.grazerCloudCapFactor();
                for (int i = Breath.nearby(h.getLevel(), g.blockPosition(), 32).size(); i < cap; i++) {
                    AreaEffectCloud extra = new AreaEffectCloud(h.getLevel(), g.getX(), g.getY(), g.getZ());
                    extra.addTag(Breath.TAG);
                    extra.setDuration(600);
                    h.getLevel().addFreshEntity(extra);
                }
                h.assertTrue(g.exhale(h.getLevel()) == null, "a Grazer breathed out past the cloud cap");
            } finally {
                unheart(h, heart);
                Breath.nearby(h.getLevel(), g.blockPosition(), 32).forEach(AreaEffectCloud::discard);
                g.discard();
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "grazer_breed", timeoutTicks = 200)
    public static void dragonsBreathBreedsGrazersAndTheBottleComesBack(GameTestHelper h) {
        BreathGrazer a = grazer(h), b = h.spawn(ModGrazers.BREATH_GRAZER.get(), new BlockPos(3, 2, 2));
        a.setNoAi(false);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DRAGON_BREATH, 2));
        for (BreathGrazer g : new BreathGrazer[] {a, b}) {
            p.interactOn(g, InteractionHand.MAIN_HAND);
            h.assertTrue(g.isInLove(), "dragon's breath did not put a Grazer in love");
        }
        h.assertTrue(p.getInventory().countItem(Items.GLASS_BOTTLE) == 2, "the bottles did not come back");
        var box = new net.minecraft.world.phys.AABB(h.absolutePos(BlockPos.ZERO)).inflate(16);
        h.succeedWhen(() -> {
            var all = h.getLevel().getEntitiesOfClass(BreathGrazer.class, box);
            h.assertTrue(all.size() == 3, all.size() + " Grazers, not 3");
            all.forEach(net.minecraft.world.entity.Entity::discard);
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).forEach(net.minecraft.world.entity.Entity::discard);
        });
    }

    @GameTest(template = "empty5")
    public static void grazerDensityReadsDomainAge(GameTestHelper h) {
        h.assertTrue(GrazerSpawner.cap(0) < GrazerSpawner.cap(24000L * 40), "an old domain holds no more Grazers than a fresh one");
        h.assertTrue(GrazerSpawner.cap(Long.MAX_VALUE / 2) <= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.grazerMaxCap(), "the cap passes maxCap");
        h.succeed();
    }

    /** A Grazer that dies drops a Breath Bulb for each orb it still had. */
    @GameTest(template = "empty5", batch = "grazer_death", timeoutTicks = 100)
    public static void aDyingGrazerDropsABulbForEachOrbItStillHad(GameTestHelper h) {
        BreathGrazer g = grazer(h);
        h.assertTrue(g.popOrb(io.github.rowena151.endoverhaul.entity.GrazerOrbs.RIGHT, null), "could not pop an orb");
        clearBulbs(h);
        g.hurt(h.getLevel().damageSources().generic(), 100.0F);
        h.assertTrue(g.isDeadOrDying(), "real damage did not kill the Grazer");
        h.succeedWhen(() -> {
            h.assertTrue(bulbs(h) == 2, "a Grazer that died with two orbs dropped " + bulbs(h) + " Breath Bulbs");
            clearBulbs(h);
        });
    }

    @GameTest(template = "empty5", batch = "grazer_bulb")
    public static void breathGelPutsAGrazerInLove(GameTestHelper h) {
        BreathGrazer g = grazer(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(io.github.rowena151.endoverhaul.registry.ModMaterials.BREATH_GEL.get(), 2));
        p.interactOn(g, InteractionHand.MAIN_HAND);
        h.assertTrue(g.isInLove() && p.getMainHandItem().getCount() == 1, "Breath Gel did not put the Grazer in love");
        h.assertTrue(p.getInventory().countItem(Items.GLASS_BOTTLE) == 0, "gel gave a bottle back");
        g.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "grazer_crowd")
    public static void grazersInACrowdWillNotBreedAndSpawnInTheDark(GameTestHelper h) {
        java.util.List<BreathGrazer> herd = new java.util.ArrayList<>();
        for (int i = 0; i < io.github.rowena151.endoverhaul.config.EndOverhaulConfig.grazerBreedCap() - 1; i++) {
            BreathGrazer g = h.spawn(ModGrazers.BREATH_GRAZER.get(), new BlockPos(1 + i % 3, 2, 1 + (i / 3) % 3));
            g.setPersistenceRequired();
            g.setNoAi(true);
            herd.add(g);
        }
        h.assertTrue(herd.get(0).canFallInLove(), "a herd below the cap would not breed");
        BreathGrazer more = h.spawn(ModGrazers.BREATH_GRAZER.get(), new BlockPos(2, 2, 2));
        more.setPersistenceRequired();
        herd.add(more);
        h.assertFalse(herd.get(0).canFallInLove(), "a herd at the cap would still breed");
        // Spawned in the End's dark, in the air: no light or grass rule.
        h.assertTrue(more.checkSpawnRules(h.getLevel(), net.minecraft.world.entity.MobSpawnType.NATURAL), "a Grazer refused its spawn spot");
        herd.forEach(BreathGrazer::discard);
        h.succeed();
    }
}
