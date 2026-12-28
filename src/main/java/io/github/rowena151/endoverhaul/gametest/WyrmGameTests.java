package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.domain.HeartRegistry;
import io.github.rowena151.endoverhaul.entity.Wyrm;
import io.github.rowena151.endoverhaul.entity.WyrmShadows;
import io.github.rowena151.endoverhaul.registry.ModWyrms;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class WyrmGameTests {
    private static BlockPos heart(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(2, 0, 2));
        HeartRegistry.get(h.getLevel().getServer()).add(h.getLevel().dimension().location().toString(), at);
        return at;
    }

    private static void unheart(GameTestHelper h, BlockPos at) {
        HeartRegistry.get(h.getLevel().getServer()).remove(h.getLevel().dimension().location().toString(), at);
    }

    /** A wild Wyrm (created by hand: h.spawn marks mobs persistent). */
    private static Wyrm wyrm(GameTestHelper h, double y) {
        Wyrm w = ModWyrms.WYRM.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(2.5, y, 2.5));
        w.moveTo(at.x, at.y, at.z, 0, 0);
        h.getLevel().addFreshEntity(w);
        return w;
    }

    private static long membranes(GameTestHelper h, Wyrm w) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(w.blockPosition()).inflate(24), i -> i.getItem().is(io.github.rowena151.endoverhaul.registry.ModMaterials.WYRM_SCALE.get())).size();
    }

    private static void clearMembranes(GameTestHelper h, Vec3 near) {
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(near, near).inflate(32), i -> i.getItem().is(io.github.rowena151.endoverhaul.registry.ModMaterials.WYRM_SCALE.get())).forEach(ItemEntity::discard);
    }

    @GameTest(template = "empty5", batch = "wyrm_shed")
    public static void aNourishedWyrmShedsPhantomMembrane(GameTestHelper h) {
        BlockPos heart = heart(h);
        Wyrm w = wyrm(h, 3);
        w.setPersistenceRequired(); // a wild one would despawn with a far-off player (another test's) in the level
        w.setShedTicks(3);
        h.succeedWhen(() -> {
            h.assertTrue(membranes(h, w) > 0, "a nourished Wyrm shed no scale (alive " + w.isAlive() + ", shedTicks " + w.shedTicks() + ", fed "
                    + io.github.rowena151.endoverhaul.entity.BreathGrazer.nourishing(h.getLevel(), w.position()) + ", at " + w.blockPosition() + ")");
            h.assertTrue(w.isAlive() && w.shedTicks() > 3, "the Wyrm died, or its next shed is not ahead");
            unheart(h, heart);
            clearMembranes(h, w.position());
            w.discard();
        });
    }

    /** It lay at the foot of walls three high, and uncoiled it is wider than its hollow: it still gets out, unhurt. */
    @GameTest(template = "empty5", batch = "wyrm_deep_nook", timeoutTicks = 200)
    public static void aWyrmGetsOutOfADeepNook(GameTestHelper h) {
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) for (int y = 1; y <= 3; y++)
            if (x != 2 || z != 2) h.setBlock(x, y, z, net.minecraft.world.level.block.Blocks.END_STONE);
        h.setBlock(2, 0, 2, net.minecraft.world.level.block.Blocks.END_STONE);
        Wyrm w = h.spawn(ModWyrms.WYRM.get(), 2, 1, 2);
        w.setPersistenceRequired();
        w.curlUp(h.absolutePos(new BlockPos(2, 1, 2)), 5);
        h.runAfterDelay(110, () -> {
            h.assertFalse(w.isCurled(), "it never woke");
            h.assertFalse(w.noPhysics, "it still goes through rock");
            h.assertTrue(w.getY() > h.absolutePos(new BlockPos(2, 3, 2)).getY() + 0.5 || w.distanceToSqr(h.absoluteVec(new Vec3(2.5, 1, 2.5))) > 9, "it lies in its hollow still: " + h.relativeVec(w.position()));
            h.assertTrue(w.getHealth() == w.getMaxHealth(), "it smothers there: " + w.getHealth());
            w.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "wyrm_curled_shed")
    public static void aCurledWyrmDoesNotShed(GameTestHelper h) {
        // The shed clip straightens the body, so a Wyrm asleep in its nook holds its scales until it wakes.
        // A floor with a one-block hollow walled on three sides at (2, 1, 2), as in the rest test.
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) if (!(x == 2 && z <= 2)) h.setBlock(new BlockPos(x, 1, z), net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(new BlockPos(2, 1, 0), net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(new BlockPos(2, 1, 1), net.minecraft.world.level.block.Blocks.STONE);
        BlockPos heart = heart(h);
        Wyrm w = wyrm(h, 3);
        w.setPersistenceRequired();
        w.curlUp(h.absolutePos(new BlockPos(2, 1, 2)), 400);
        w.setShedTicks(2);
        h.runAfterDelay(30, () -> {
            try {
                h.assertTrue(w.isCurled(), "the Wyrm woke up during the test");
                h.assertTrue(membranes(h, w) == 0 && w.shedTicks() == 2, "a curled Wyrm shed a scale (shedTicks " + w.shedTicks() + ")");
            } finally {
                unheart(h, heart);
                clearMembranes(h, w.position());
                w.discard();
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "wyrm_starved")
    public static void aWyrmOutsideAnyDomainShedsNothing(GameTestHelper h) {
        Wyrm w = wyrm(h, 3);
        w.setShedTicks(2);
        h.assertFalse(w.shouldBeSaved(), "a wild Wyrm would be saved");
        w.setPersistenceRequired();
        h.runAfterDelay(20, () -> {
            try {
                h.assertTrue(membranes(h, w) == 0, "a starving Wyrm shed a scale");
            } finally {
                w.discard();
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "wyrm_burst")
    public static void aPlayerTooCloseIsPushedOffUnharmed(GameTestHelper h) {
        Wyrm w = wyrm(h, 2);
        w.setPersistenceRequired();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(w.getX() + 1.2, w.getY(), w.getZ(), 0, 0);
        p.setOnGround(true); // standing: the full push (mock players don't simulate footing)
        float health = p.getHealth();
        h.succeedWhen(() -> {
            h.assertTrue(w.burstCooldown() > 0, "the Wyrm did not burst at a player beside it");
            h.assertTrue(p.getDeltaMovement().x > 0.3, "the burst did not push the player away");
            h.assertTrue(p.getHealth() == health, "the burst hurt the player");
            w.discard();
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    @GameTest(template = "empty5")
    public static void aBurstNeverShovesAPlayerWithNoFootingOrWhoIsSneaking(GameTestHelper h) {
        Wyrm w = wyrm(h, 2);
        w.setPersistenceRequired();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(w.getX() + 1.2, w.getY(), w.getZ(), 0, 0);
        p.setOnGround(false); // pillaring or gliding
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        w.burst(h.getLevel(), p);
        h.assertTrue(p.getDeltaMovement().lengthSqr() == 0, "a player with no footing was pushed: " + p.getDeltaMovement());
        p.setOnGround(true);
        p.setShiftKeyDown(true); // bridging
        w.burst(h.getLevel(), p);
        h.assertTrue(p.getDeltaMovement().lengthSqr() == 0, "a sneaking player was pushed: " + p.getDeltaMovement());
        w.discard();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "wyrm_fall", timeoutTicks = 300)
    public static void aFallingWyrmDropsAndScattersItsLastScales(GameTestHelper h) {
        // NoAI too: the fall must not depend on its AI (and its kill drops nothing without a player, so the scales are the shed).
        Wyrm w = wyrm(h, 4);
        w.setNoAi(true);
        w.setPersistenceRequired();
        w.fall();
        h.assertTrue(w.isFalling() && !w.isNoGravity(), "a falling Wyrm still floats");
        Vec3 at = w.position();
        h.succeedWhen(() -> {
            h.assertTrue(!w.isAlive(), "the fallen Wyrm lives");
            h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(8), i -> i.getItem().is(io.github.rowena151.endoverhaul.registry.ModMaterials.WYRM_SCALE.get())).isEmpty(),
                    "the fallen Wyrm left no scales");
            clearMembranes(h, at);
        });
    }

    @GameTest(template = "empty5", batch = "wyrm_shadow")
    public static void wyrmsCastWeakerPhantomShadowsExceptNearATamedCat(GameTestHelper h) {
        BlockPos heart = heart(h); // shadows come only from fed Wyrms
        Wyrm w = wyrm(h, 3);
        w.setNoAi(true);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(w.getX() + 6, w.getY(), w.getZ(), 0, 0);
        Phantom ph = null;
        try {
            for (int i = 0; i < 8 && ph == null; i++) ph = WyrmShadows.trySpawnNear(h.getLevel(), p);
            h.assertTrue(ph != null, "no shadow appeared by a Wyrm");
            h.assertTrue(ph.getTags().contains(WyrmShadows.TAG), "the shadow is not tagged");
            h.assertTrue(ph instanceof io.github.rowena151.endoverhaul.entity.WyrmShadow, "the shadow is a plain phantom");
            h.assertTrue(ph.getMaxHealth() == 10.0F && ph.getHealth() == 10.0F, "the shadow has " + ph.getMaxHealth() + " health, not half a phantom's");
            h.assertTrue(ph.getScale() < 1.0F, "the shadow is not smaller than a phantom");
            ph.discard();
            ph = null;
            Cat cat = h.spawn(EntityType.CAT, new BlockPos(1, 1, 1));
            cat.setNoAi(true);
            h.assertFalse(WyrmShadows.catWatched(h.getLevel(), w.position()), "a wild cat keeps shadows off");
            cat.setTame(true, false);
            cat.setOwnerUUID(p.getUUID());
            h.assertTrue(WyrmShadows.catWatched(h.getLevel(), w.position()), "a tamed cat does not keep shadows off");
            for (int i = 0; i < 8; i++) h.assertTrue(WyrmShadows.trySpawnNear(h.getLevel(), p) == null, "a shadow appeared beside a tamed cat");
            cat.discard();
        } finally {
            if (ph != null) ph.discard();
            w.discard();
            unheart(h, heart);
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    /** A Wyrm Shadow from its spawn egg is a shadow too: tagged, half a phantom's health, smaller (T22a). */
    @GameTest(template = "empty5", batch = "wyrm_shadow")
    public static void aWyrmShadowFromItsEggIsAShadow(GameTestHelper h) {
        Phantom ph = ModWyrms.WYRM_SHADOW.get().spawn(h.getLevel(), h.absolutePos(new BlockPos(2, 3, 2)), net.minecraft.world.entity.MobSpawnType.SPAWN_EGG);
        h.assertTrue(ph != null, "the egg spawned nothing");
        h.assertTrue(ph.getTags().contains(WyrmShadows.TAG), "an egg's shadow is not tagged");
        h.assertTrue(ph.getMaxHealth() == 10.0F && ph.getHealth() == 10.0F, "an egg's shadow has " + ph.getMaxHealth() + " health, not half a phantom's");
        h.assertTrue(ph.getScale() < 1.0F, "an egg's shadow is not smaller than a phantom");
        ph.discard();
        h.succeed();
    }

    /** A Wyrm killed in the air (and an Elder) comes down, lies there, and then goes. */
    @GameTest(template = "empty5", batch = "wyrm_dying_fall", timeoutTicks = 200)
    public static void aDyingWyrmFallsAndLies(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) for (int y = 5; y < 16; y++) h.setBlock(new BlockPos(x, y, z), net.minecraft.world.level.block.Blocks.AIR);
        dies(h, wyrm(h, 12), () -> dies(h, io.github.rowena151.endoverhaul.registry.ModElderWyrms.ELDER_WYRM.get().create(h.getLevel()), h::succeed));
    }

    private static void dies(GameTestHelper h, net.minecraft.world.entity.Mob m, Runnable then) {
        Vec3 at = h.absoluteVec(new Vec3(2.5, 12, 2.5));
        m.moveTo(at.x, at.y, at.z, 0, 0);
        m.setPersistenceRequired();
        if (!m.isAddedToLevel()) h.getLevel().addFreshEntity(m);
        m.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        double floor = h.absoluteVec(new Vec3(0, 1, 0)).y;
        h.runAfterDelay(35, () -> h.assertTrue(!m.isRemoved() && Math.abs(m.getY() - floor) < 0.1,
                m.getType() + " died and " + (m.isRemoved() ? "is gone" : "hangs " + (m.getY() - floor) + " blocks up")));
        h.runAfterDelay(80, () -> {
            h.assertTrue(m.isRemoved(), "the body of " + m.getType() + " never went");
            then.run();
        });
    }

    /** Vanilla takes a phantom away by chance from 32 blocks on: not the shadow somebody is looking at. */
    @GameTest(template = "empty27", timeoutTicks = 100, batch = "shadow_in_sight")
    public static void nobodySeesAWyrmShadowVanish(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 13), net.minecraft.world.level.block.Blocks.END_STONE);
        var p = TestPlayers.survivor(h, new Vec3(4.5, 2, 13.5));
        var watched = io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_SHADOW.get().create(h.getLevel());
        var never = io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_SHADOW.get().create(h.getLevel());
        for (var s : java.util.List.of(watched, never)) {
            s.moveTo(h.absoluteVec(new Vec3(20.5, 5, 13.5)));
            s.setNoAi(true);
            h.getLevel().addFreshEntity(s);
        }
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, watched.getBoundingBox().getCenter());
        h.assertFalse(watched.removeWhenFarAway(40 * 40), "it would vanish before their eyes");
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition().scale(2).subtract(watched.getBoundingBox().getCenter()));
        h.assertFalse(watched.removeWhenFarAway(40 * 40), "gone as they glanced aside");
        h.assertTrue(never.removeWhenFarAway(40 * 40), "one nobody ever looked at stays for good");
        h.succeed();
    }

    /** Both are far bigger than their boxes, by which the game would stop drawing them in plain sight. */
    @GameTest(template = "empty27")
    public static void wyrmsAndShadowsAreDrawnFromAfar(GameTestHelper h) {
        var wyrm = io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM.get().create(h.getLevel());
        var shadow = io.github.rowena151.endoverhaul.registry.ModWyrms.WYRM_SHADOW.get().create(h.getLevel());
        h.assertTrue(wyrm.shouldRenderAtSqrDistance(120 * 120), "a Wyrm goes out 120 blocks off, where it still lives");
        h.assertTrue(shadow.shouldRenderAtSqrDistance(70 * 70), "a Wyrm Shadow goes out 70 blocks off");
        var rasp = io.github.rowena151.endoverhaul.registry.ModMoult.RASP.get().create(h.getLevel());
        h.assertTrue(rasp.shouldRenderAtSqrDistance(65 * 65), "a Rasp goes out 65 blocks off");
        h.assertFalse(wyrm.shouldRenderAtSqrDistance(300 * 300) || shadow.shouldRenderAtSqrDistance(300 * 300), "drawn from anywhere");
        h.succeed();
    }
}
