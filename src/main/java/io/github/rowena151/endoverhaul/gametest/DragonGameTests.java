package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.Roost;
import io.github.rowena151.endoverhaul.mixin.EnderDragonAccessor;
import io.github.rowena151.endoverhaul.registry.ModDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.pathfinder.Node;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** M3 #17: a cluster dragon flies around its own perch, and a crystal broken while healing it hurts it. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class DragonGameTests {
    private DragonGameTests() {}

    private static ClusterDragon still(GameTestHelper h, BlockPos rel) {
        ClusterDragon d = h.spawn(ModDragon.CLUSTER_DRAGON.get(), rel);
        d.setNoAi(true); // no flight here: it would wreck the neighbouring tests
        d.setFightOrigin(h.absolutePos(new BlockPos(2, 1, 2)));
        return d;
    }

    /** Rowen's playtest: Endermen hurt by its breath turned on the dragon. No End mob targets it. */
    @GameTest(template = "empty5")
    public static void endermenNeverTargetTheDragon(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 3, 2));
        var man = h.spawn(net.minecraft.world.entity.EntityType.ENDERMAN, new BlockPos(1, 1, 1));
        man.setNoAi(true);
        man.setTarget(d);
        h.assertTrue(man.getTarget() == null, "the Enderman targeted the dragon");
        var p = h.makeMockServerPlayerInLevel();
        man.setTarget(p);
        h.assertTrue(man.getTarget() == p, "the Enderman cannot target anything");
        h.succeed();
    }

    /** Nothing is a vanilla dragon any more: a cluster dragon's slayer earns Free the End and its Monsters Hunted line. */
    @GameTest(template = "empty5")
    public static void slayingAClusterDragonFreesTheEnd(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        ClusterDragon.awardVanillaKill(p);
        var adv = h.getLevel().getServer().getAdvancements();
        var free = adv.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("end/kill_dragon"));
        var hunted = adv.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("adventure/kill_all_mobs"));
        h.assertTrue(p.getAdvancements().getOrStartProgress(free).isDone(), "Free the End not earned");
        h.assertTrue(p.getAdvancements().getOrStartProgress(hunted).getCriterion("minecraft:ender_dragon").isDone(),
                "Monsters Hunted has no dragon");
        h.succeed();
    }

    /** Vanilla's EnderDragon constructor forces its own type: the cluster dragon must keep ours, or it saves, syncs
     *  and renders as a vanilla dragon. */
    @GameTest(template = "empty5")
    public static void aClusterDragonKeepsItsOwnType(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        h.assertTrue(d.getType() == ModDragon.CLUSTER_DRAGON.get(), "type is " + d.getType());
        var tag = new net.minecraft.nbt.CompoundTag();
        h.assertTrue(d.save(tag), "dragon did not save");
        h.assertTrue(tag.getString("id").equals("endoverhaul:cluster_dragon"), "saved as " + tag.getString("id"));
        var back = net.minecraft.world.entity.EntityType.create(tag, h.getLevel()).orElse(null);
        h.assertTrue(back instanceof ClusterDragon, "reloaded as " + back);
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void flightNodesCircleThePerch(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 20, 2));
        d.findClosestNode();
        BlockPos o = d.getFightOrigin();
        for (Node n : ((EnderDragonAccessor) d).endoverhaul$nodes()) {
            double r = Math.sqrt(Math.pow(n.x - o.getX(), 2) + Math.pow(n.z - o.getZ(), 2));
            h.assertTrue(r <= 61, "node " + n + " is " + Math.round(r) + " from the perch");
            h.assertTrue(n.y > o.getY(), "node " + n + " is not above the perch " + o);
        }
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void brokenHealingCrystalHurtsTheDragon(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 30, 2));
        EndCrystal c = h.spawn(EntityType.END_CRYSTAL, new BlockPos(2, 2, 2));
        d.nearestCrystal = c;
        float before = d.getHealth();
        c.hurt(h.getLevel().damageSources().explosion(null, null), 1.0F);
        h.assertTrue(c.isRemoved(), "crystal survived");
        h.assertTrue(d.getHealth() < before, "dragon not hurt: " + d.getHealth() + " of " + before);
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void aDragonOverItsRoostTrailsXpOnlyInFlightAndOnlyWithSomeoneThere(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 6, 2));
        d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        // With no one in the Roost: far off where no other test's players stand.
        var home = d.position();
        var origin = d.getFightOrigin();
        d.moveTo(home.x + 200000, home.y, home.z);
        d.setFightOrigin(origin.offset(200000, 0, 0));
        h.assertFalse(d.trailXp(h.getLevel()), "trailed XP with no one in the Roost");
        d.moveTo(home.x, home.y, home.z);
        d.setFightOrigin(origin);
        var p = h.makeMockServerPlayerInLevel();
        p.moveTo(h.absolutePos(new BlockPos(1, 1, 1)).getCenter());
        d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.SITTING_SCANNING);
        h.assertFalse(d.trailXp(h.getLevel()), "a perched dragon trailed XP");
        d.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN);
        h.assertTrue(d.trailXp(h.getLevel()), "a flying dragon over its Roost trailed no XP");
        var orbs = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, d.getBoundingBox().inflate(16));
        h.assertTrue(!orbs.isEmpty(), "no XP orb near the dragon");
        d.setFightOrigin(d.getFightOrigin().offset(500, 0, 0));
        h.assertFalse(d.trailXp(h.getLevel()), "trailed XP outside the Roost");
        orbs.forEach(net.minecraft.world.entity.Entity::discard);
        p.discard();
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void anHourInTheRoostShedsScalesAndBringsTheStorm(GameTestHelper h) {
        ClusterDragon d = still(h, new BlockPos(2, 6, 2));
        BlockPos perch = h.absolutePos(new BlockPos(2, 1, 2));
        int[] at = {perch.getX(), perch.getZ()};
        var t = new Roost.Timers();
        for (int i = 0; i < 72000 / 20; i++) Roost.tick(h.getLevel(), new io.github.rowena151.endoverhaul.lattice.CellPos(0, 0), at, d, t, 20);
        h.assertTrue(t.shed >= 7 && t.shed <= 12, "shed " + t.shed + " scales in an hour, not 7 to 12");
        h.assertTrue(t.strikes > 0, "no storm in an hour");
        var scales = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(perch).inflate(90),
                i -> i.getItem().is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get()));
        h.assertTrue(scales.size() == t.shed, scales.size() + " scales lying about for " + t.shed + " shed");
        scales.forEach(net.minecraft.world.entity.Entity::discard);
        d.discard();
        h.succeed();
    }

    @GameTest(template = "empty5")
    public static void theStormIsOnlyLight(GameTestHelper h) {
        var pig = h.spawn(EntityType.PIG, new BlockPos(1, 1, 1));
        Roost.strike(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1)));
        h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.LightningBolt.class, pig.getBoundingBox().inflate(8)).isEmpty(),
                "the storm made a real bolt");
        h.runAfterDelay(5, () -> {
            h.assertTrue(pig.isAlive() && pig.getHealth() == pig.getMaxHealth(), "the storm hurt a pig");
            h.assertBlockNotPresent(net.minecraft.world.level.block.Blocks.FIRE, new BlockPos(1, 1, 1));
            pig.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5")
    public static void aFirstKillDropsEveryRewardOnThePerch(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos perch = h.absolutePos(new BlockPos(2, 1, 2));
        io.github.rowena151.endoverhaul.dragon.EyrieRewards.drop(level, perch, true, 5 * 24000L, false);
        var box = new net.minecraft.world.phys.AABB(perch).inflate(4, 8, 4);
        var items = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box);
        int heart = 0, head = 0, membranes = 0, scales = 0;
        for (var i : items) {
            var st = i.getItem();
            if (st.is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_HEART.get())) heart += st.getCount();
            if (st.is(net.minecraft.world.item.Items.DRAGON_HEAD)) head += st.getCount();
            if (st.is(io.github.rowena151.endoverhaul.registry.ModItems.WING_MEMBRANE.get())) membranes += st.getCount();
            if (st.is(io.github.rowena151.endoverhaul.registry.ModItems.DRAGON_SCALE.get())) scales += st.getCount();
        }
        h.assertTrue(heart == 1 && head == 1 && membranes == 2, "heart " + heart + ", head " + head + ", membranes " + membranes);
        h.assertTrue(scales >= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.killScalesMin()
                && scales <= io.github.rowena151.endoverhaul.config.EndOverhaulConfig.killScalesMax(), scales + " scales");
        int xp = level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).stream()
                .mapToInt(o -> o.getValue() * ((io.github.rowena151.endoverhaul.mixin.ExperienceOrbAccessor) o).endoverhaul$count()).sum();
        h.assertTrue(xp == io.github.rowena151.endoverhaul.config.EndOverhaulConfig.firstKillXp(), "first kill paid " + xp + " XP");
        items.forEach(net.minecraft.world.entity.Entity::discard);
        level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).forEach(net.minecraft.world.entity.Entity::discard);
        h.succeed();
    }
}
