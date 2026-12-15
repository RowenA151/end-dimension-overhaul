package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.domain.Destabilisation;
import io.github.rowena151.endoverhaul.domain.Fate;
import io.github.rowena151.endoverhaul.registry.ModDomain;
import io.github.rowena151.endoverhaul.registry.ModPotions;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M3 #21: Destabilised creatures shiver through their grace, meet their fate, and recover in shelter; a Heart shelters. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DestabilisedGameTests {
    private DestabilisedGameTests() {}

    @GameTest(template = "empty5")
    public static void aCutOffCreatureIsDestabilisedThenRecoversInShelter(GameTestHelper h) {
        var level = h.getLevel();
        var shulker = h.spawn(EntityType.SHULKER, new BlockPos(2, 1, 2));
        Fate fate = new Fate(168000, Fate.Kind.SHED);
        long now = level.getGameTime();
        h.assertFalse(Destabilisation.update(level, shulker, fate, false, now, now), "met its fate at once");
        h.assertTrue(shulker.hasEffect(ModPotions.DESTABILISED), "not destabilised");
        Destabilisation.update(level, shulker, fate, true, 0, now);
        h.assertFalse(shulker.hasEffect(ModPotions.DESTABILISED), "still destabilised in shelter");
        h.assertFalse(shulker.getPersistentData().contains(Destabilisation.SINCE), "its clock survived shelter");
        shulker.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aShulkerPastItsGraceShedsItsShell(GameTestHelper h) {
        var level = h.getLevel();
        var shulker = h.spawn(EntityType.SHULKER, new BlockPos(2, 1, 2));
        Fate fate = new Fate(1000, Fate.Kind.SHED);
        h.assertTrue(Destabilisation.update(level, shulker, fate, false, level.getGameTime() - 1001, level.getGameTime()), "fate not met");
        h.assertTrue(shulker.isRemoved(), "the shulker is still here");
        var shells = level.getEntitiesOfClass(ItemEntity.class, shulker.getBoundingBox().inflate(3),
                i -> i.getItem().is(io.github.rowena151.endoverhaul.registry.ModShellless.CRACKED_SHELL.get()));
        h.assertTrue(shells.size() == 1, shells.size() + " cracked shells dropped");
        shells.forEach(ItemEntity::discard);
        var bodies = level.getEntitiesOfClass(io.github.rowena151.endoverhaul.shellless.ShelllessShulker.class, shulker.getBoundingBox().inflate(2));
        h.assertTrue(bodies.size() == 1, bodies.size() + " Shellless Shulkers left behind");
        bodies.forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aNamedCreatureIsKeptPastItsGrace(GameTestHelper h) {
        var level = h.getLevel();
        var shulker = h.spawn(EntityType.SHULKER, new BlockPos(2, 1, 2));
        shulker.setCustomName(net.minecraft.network.chat.Component.literal("Pearl"));
        h.assertFalse(Destabilisation.update(level, shulker, new Fate(10, Fate.Kind.SHED), false, 0, level.getGameTime() + 100), "a named shulker met its fate");
        h.assertTrue(shulker.isAlive() && shulker.hasEffect(ModPotions.DESTABILISED), "a named shulker is not kept destabilised");
        shulker.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aPlacedHeartSheltersItsRadius(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos rel = new BlockPos(2, 1, 2);
        h.setBlock(rel, ModDomain.DRAGON_HEART.get());
        BlockPos abs = h.absolutePos(rel);
        int r = EndOverhaulConfig.heartRadius();
        try {
            h.assertTrue(Destabilisation.inHeartZone(level, Vec3.atCenterOf(abs).add(r / 2.0, 0, 0)), "not sheltered inside the Heart's radius");
            h.assertFalse(Destabilisation.inHeartZone(level, Vec3.atCenterOf(abs).add(r + 8, 0, 0)), "sheltered past the Heart's radius");
        } finally {
            h.setBlock(rel, Blocks.AIR); // the Heart registry is the whole server's
        }
        h.assertFalse(Destabilisation.inHeartZone(level, Vec3.atCenterOf(abs).add(r / 2.0, 0, 0)), "a removed Heart still shelters");
        h.succeed();
    }
}
