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

    @GameTest(template = "empty5", batch = "grazer_bottle")
    public static void aBottleDrawsBreathFromAGrazerWithoutKillingIt(GameTestHelper h) {
        BlockPos heart = heart(h);
        try {
            BreathGrazer g = grazer(h);
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 2));
            p.interactOn(g, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getInventory().countItem(Items.DRAGON_BREATH) == 1, "the bottle drew no breath");
            h.assertTrue(g.isAlive() && g.bottleCooldown() > 0, "the Grazer died or has no cooldown");
            p.interactOn(g, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getInventory().countItem(Items.DRAGON_BREATH) == 1, "a drawn Grazer gave breath again at once");
            h.assertTrue(g.shouldBeSaved(), "a tended Grazer is ethereal");
            g.discard();
        } finally {
            unheart(h, heart);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "grazer_wild")
    public static void aGrazerFarFromAnyDomainGivesNothing(GameTestHelper h) {
        // The Overworld test world: no active domain, no Heart. Created by hand (h.spawn marks mobs persistent).
        BreathGrazer g = ModGrazers.BREATH_GRAZER.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        g.moveTo(at.x, at.y, at.z, 0, 0);
        g.setNoAi(true);
        h.getLevel().addFreshEntity(g);
        h.assertFalse(g.shouldBeSaved(), "a wild Grazer would be saved");
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        p.interactOn(g, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "a starving Grazer gave breath");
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

    @GameTest(template = "empty5")
    public static void aGrazerDropsSeveralBottlesOfBreath(GameTestHelper h) {
        BreathGrazer g = grazer(h);
        var table = h.getLevel().getServer().reloadableRegistries().getLootTable(ModGrazers.BREATH_GRAZER.get().getDefaultLootTable());
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, g)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, g.position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, h.getLevel().damageSources().generic())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
        int n = table.getRandomItems(params).stream().filter(s -> s.is(Items.DRAGON_BREATH)).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(n >= 2, "a Grazer dropped " + n + " bottles of breath");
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
