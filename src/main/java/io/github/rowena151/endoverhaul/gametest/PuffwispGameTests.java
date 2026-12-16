package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.puffwisp.Puffwisp;
import io.github.rowena151.endoverhaul.registry.ModMaterials;
import io.github.rowena151.endoverhaul.registry.ModPuffwisps;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** T20: the Puffwisp lowers gravity round it and more for its lead holder, lifts small creatures, breeds on gel, pops. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class PuffwispGameTests {
    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 abs = h.absoluteVec(at);
        p.moveTo(abs.x, abs.y, abs.z);
        return p;
    }

    private static Puffwisp wisp(GameTestHelper h, Vec3 at) {
        Puffwisp w = h.spawn(ModPuffwisps.PUFFWISP.get(), at);
        w.setNoAi(true);
        w.setPersistenceRequired();
        return w;
    }

    @GameTest(template = "empty5", batch = "puffwisp")
    public static void aPuffwispLowersGravityNearItAndMoreForItsLeadHolder(GameTestHelper h) {
        Puffwisp w = wisp(h, new Vec3(2.5, 2, 2.5));
        ServerPlayer near = player(h, new Vec3(2.5, 1, 1.0));
        ServerPlayer far = player(h, new Vec3(2.5, 1, 2.5 + EndOverhaulConfig.puffwispAuraRadius() + 3));
        w.aura();
        var f = near.getEffect(ModMaterials.FLOATING);
        h.assertTrue(f != null && f.getAmplifier() == EndOverhaulConfig.puffwispAuraAmplifier(), "a player beside it did not get Floating");
        h.assertTrue(!far.hasEffect(ModMaterials.FLOATING), "a player out of range got Floating");
        // On the far player's lead: the holder gets the stronger Floating, out of the aura's range.
        w.setLeashedTo(far, true);
        w.aura();
        var g = far.getEffect(ModMaterials.FLOATING);
        h.assertTrue(g != null && g.getAmplifier() == EndOverhaulConfig.puffwispLeashAmplifier(), "its lead holder did not get the stronger Floating");
        var adv = h.getLevel().getServer().getAdvancements().get(io.github.rowena151.endoverhaul.EndOverhaul.id("lighter_than_air"));
        h.assertTrue(adv != null && far.getAdvancements().getOrStartProgress(adv).isDone(), "leading a Puffwisp did not earn Lighter than Air");
        h.assertTrue(far.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY) < 0.08 * 0.5,
                "the lead holder's gravity is " + far.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY));
        w.dropLeash(true, false);
        w.discard();
        h.getLevel().getServer().getPlayerList().remove(near);
        h.getLevel().getServer().getPlayerList().remove(far);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "puffwisp")
    public static void aPulseLiftsSmallCreaturesButNotBigOnes(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        Puffwisp w = wisp(h, new Vec3(2.5, 3, 2.5));
        var chicken = h.spawn(EntityType.CHICKEN, new BlockPos(1, 1, 2));
        var cow = h.spawn(EntityType.COW, new BlockPos(3, 1, 2));
        for (var m : new net.minecraft.world.entity.Mob[] {chicken, cow}) {
            m.setNoAi(true);
            m.setPersistenceRequired();
        }
        int n = w.pulse();
        h.assertTrue(n == 1, "a pulse lifted " + n + " creatures, not just the chicken");
        h.assertTrue(chicken.getDeltaMovement().y > 0.1, "the chicken was not lifted");
        h.assertTrue(cow.getDeltaMovement().y <= 0.01, "the cow was lifted");
        w.discard();
        chicken.discard();
        cow.discard();
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "puffwisp")
    public static void puffwispsBreedOnBreathGel(GameTestHelper h) {
        Puffwisp a = wisp(h, new Vec3(1.5, 2, 2.5)), b = wisp(h, new Vec3(3.5, 2, 2.5));
        h.assertTrue(a.isFood(new ItemStack(ModMaterials.BREATH_GEL.get())), "Breath Gel is not its food");
        h.assertTrue(!a.isFood(new ItemStack(net.minecraft.world.item.Items.WHEAT)), "wheat feeds it");
        a.setInLove(null);
        b.setInLove(null);
        int before = h.getLevel().getEntitiesOfClass(Puffwisp.class, h.getBounds()).size();
        a.spawnChildFromBreeding(h.getLevel(), b);
        var all = h.getLevel().getEntitiesOfClass(Puffwisp.class, h.getBounds());
        h.assertTrue(all.size() == before + 1 && all.stream().anyMatch(Puffwisp::isBaby), "no Puffwisp calf");
        all.forEach(Puffwisp::discard);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "puffwisp", timeoutTicks = 60)
    public static void aPuffwispPopsIntoBreathGel(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        Puffwisp w = wisp(h, new Vec3(2.5, 1.5, 2.5));
        w.hurt(h.getLevel().damageSources().generic(), 100.0F);
        h.succeedWhen(() -> {
            h.assertTrue(w.isRemoved(), "the body is still there");
            var gel = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(2, 1, 2))).inflate(3),
                    i -> i.getItem().is(ModMaterials.BREATH_GEL.get()));
            h.assertTrue(!gel.isEmpty(), "no Breath Gel dropped");
            gel.forEach(ItemEntity::discard);
        });
    }

    @GameTest(template = "empty5", batch = "puffwisp")
    public static void aPuffwispDriftsAboveTheGround(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        BlockPos at = h.absolutePos(new BlockPos(2, 0, 2));
        int ground = h.getLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ());
        for (double u : new double[] {0, 0.5, 1}) {
            double y = Puffwisp.cruiseY(h.getLevel(), at.getX(), at.getZ(), 0, u);
            h.assertTrue(y >= ground + EndOverhaulConfig.puffwispCruiseMin() - 0.01 && y <= ground + EndOverhaulConfig.puffwispCruiseMax() + 0.01,
                    "a drift height of " + y + " over ground at " + ground);
        }
        h.succeed();
    }

    // A drift starts on a 1-in-40 roll every other tick (a 1% chance of none by tick 360, which then cannot cover 1.5
    // blocks by 400): 1200 ticks leaves next to no chance of none, and the test still ends as soon as it has drifted.
    @GameTest(template = "empty5", batch = "puffwisp_drift", timeoutTicks = 1200)
    public static void aWildPuffwispDriftsAway(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        Puffwisp w = h.spawn(ModPuffwisps.PUFFWISP.get(), new Vec3(2.5, 2, 2.5));
        w.setPersistenceRequired();
        Vec3 start = w.position();
        h.succeedWhen(() -> {
            h.assertTrue(w.position().distanceTo(start) > 1.5, "it has drifted only " + w.position().distanceTo(start) + " by tick " + h.getTick());
            w.discard();
        });
    }
}
