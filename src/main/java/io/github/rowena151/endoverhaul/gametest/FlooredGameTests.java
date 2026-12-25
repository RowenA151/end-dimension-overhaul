package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.anim.Floored;
import io.github.rowena151.endoverhaul.config.ThrownConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A hard blow puts a walker on its back for a moment, a plain one doesn't, and the heavy ones stand it (Rowen 2026-12-23). */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class FlooredGameTests {
    private static Mob stand(GameTestHelper h, String id, int x) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(id));
        Mob m = (Mob) h.spawn(type, new BlockPos(x, 2, 2));
        m.goalSelector.removeAllGoals(g -> true);
        m.targetSelector.removeAllGoals(g -> true);
        return m;
    }

    /** As a player's blow does it: the hit's own knock, and a sprinting one's on top. */
    private static void knock(Mob m, boolean sprinting) {
        Vec3 back = Vec3.directionFromRotation(0, m.yBodyRot);
        m.knockback(0.4, back.x, back.z);
        if (sprinting) m.knockback(0.5, back.x, back.z);
    }

    /** Does a blow of its own tell on a Pig? */
    private static boolean strikes(GameTestHelper h, Mob m) {
        var pig = EntityType.PIG.create(h.getLevel());
        pig.moveTo(m.position());
        return pig.hurt(h.getLevel().damageSources().mobAttack(m), 4);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aHardBlowPutsAWalkerDownForAMoment(GameTestHelper h) {
        Mob m = stand(h, "peeled", 2);
        double speed = m.getAttributeValue(Attributes.MOVEMENT_SPEED);
        int[] down = new int[1];
        h.startSequence().thenIdle(15).thenExecute(() -> knock(m, true))
                .thenExecuteFor(70, () -> {
                    if (!Floored.is(m)) return;
                    down[0]++;
                    h.assertTrue(m.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0, "down, it can still walk");
                    h.assertTrue(Floored.helpless(m) && !strikes(h, m), "down, it can still strike");
                })
                .thenExecute(() -> {
                    h.assertTrue(Math.abs(down[0] - ThrownConfig.downTicks()) <= 2, "it was down for " + down[0] + " ticks");
                    h.assertTrue(!Floored.is(m) && m.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "it never got up");
                    h.assertTrue(strikes(h, m), "up again, it can't strike");
                })
                .thenSucceed();
    }

    /** Hit again and again, it goes down once and then keeps its feet a while. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void itIsNotKeptOnItsBack(GameTestHelper h) {
        Mob m = stand(h, "peeled", 2);
        int[] down = new int[1];
        var seq = h.startSequence().thenIdle(15);
        for (int i = 0; i < 3; i++) seq.thenExecute(() -> {
            m.moveTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
            knock(m, true);
        }).thenExecuteFor(22, () -> down[0] += Floored.is(m) ? 1 : 0);
        seq.thenExecute(() -> h.assertTrue(down[0] > 0 && down[0] <= ThrownConfig.downTicks() + 2, "it lay there for " + down[0] + " ticks")).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aPlainBlowDoesNotNorAnyTheHeavyOnes(GameTestHelper h) {
        Mob light = stand(h, "peeled", 1), heavy = stand(h, "shellward", 3);
        h.startSequence().thenIdle(15).thenExecute(() -> {
                    knock(light, false);
                    knock(heavy, true);
                })
                .thenExecuteFor(40, () -> h.assertTrue(!Floored.is(light) && !Floored.is(heavy), "a blow it should stand put it down"))
                .thenSucceed();
    }

    /** One that flies steers every tick, which used to eat the knock: struck hard, it goes where the blow sends it and nothing else moves it. */
    private static void tumbles(GameTestHelper h, String id, boolean hard) {
        Mob m = stand(h, id, 2);
        m.setNoGravity(true);
        int[] lost = new int[1];
        Vec3 from = h.absoluteVec(new Vec3(13.5, 6, 8.5)), to = h.absoluteVec(new Vec3(13.5, 6, 9.5)).subtract(from);
        h.startSequence().thenIdle(15).thenExecute(() -> {
                    float yaw = (float) Math.toDegrees(Math.atan2(to.x, -to.z)); // struck in the face, and the room may be turned
                    m.moveTo(from, yaw, 0);
                    m.yBodyRot = yaw;
                    m.setDeltaMovement(Vec3.ZERO);
                    m.knockback(0.4, -to.x, -to.z);
                    if (hard) m.knockback(0.5, -to.x, -to.z);
                })
                .thenExecuteFor(hard ? 45 : 20, () -> {
                    if (!Floored.carried(m)) return;
                    double gone = m.position().subtract(from).dot(to);
                    lost[0]++; // the first few: after that it may have come off a wall
                    h.assertTrue(lost[0] > 5 || gone >= -0.01, "it steered against the blow, " + gone + " after " + lost[0] + " ticks, speed " + m.getDeltaMovement());
                    if (lost[0] == 4) h.assertTrue(gone > 0.3, "it hardly moved: " + gone);
                    h.assertTrue(Floored.helpless(m) == hard && strikes(h, m) != hard, "what it can still do doesn't fit the blow");
                })
                .thenExecute(() -> {
                    h.assertTrue(hard ? Math.abs(lost[0] - ThrownConfig.tumbleTicks()) <= 2 : lost[0] > 4 && lost[0] < 12, "it was out of its own control for " + lost[0] + " ticks");
                    h.assertTrue(!Floored.helpless(m) && strikes(h, m), "right side up again, it can't strike");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void aHardBlowSendsAFlyerTumbling(GameTestHelper h) {
        tumbles(h, "onlooker", true);
    }

    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void aHardBlowSendsASkyfishTumbling(GameTestHelper h) {
        tumbles(h, "skylance", true);
    }

    @GameTest(template = "empty27", timeoutTicks = 200)
    public static void aPlainBlowPushesAFlyerBack(GameTestHelper h) {
        tumbles(h, "puffwisp", false);
    }

    /** A plain hit in the middle of a tumble neither ends it nor starts it again; dead, nothing carries it any more. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aTumbleOutlastsAPlainHitButNotADeath(GameTestHelper h) {
        Mob hit = stand(h, "moonfish", 1), dies = stand(h, "moonfish", 3);
        int[] lost = new int[1];
        Vec3 from = hit.position(), next = dies.position();
        Runnable back = () -> { // sent off the test's land into chunks that don't tick, one would tumble for ever
            hit.setPos(from);
            dies.setPos(next);
        };
        h.startSequence().thenIdle(15).thenExecute(() -> {
                    back.run();
                    knock(hit, true);
                    knock(dies, true);
                })
                .thenExecuteFor(10, () -> {
                    back.run();
                    lost[0] += Floored.helpless(hit) ? 1 : 0;
                })
                .thenExecute(() -> {
                    h.assertTrue(Floored.helpless(dies), "it never tumbled: removed " + dies.getRemovalReason() + ", health " + dies.getHealth() + ", ticks " + dies.tickCount
                            + " (the other " + hit.tickCount + "), riding " + dies.getVehicle() + ", ridden by " + dies.getPassengers() + ", motion " + dies.getDeltaMovement() + ", at " + dies.position());
                    knock(hit, false);
                    dies.kill();
                })
                .thenExecuteFor(35, () -> {
                    back.run();
                    lost[0] += Floored.helpless(hit) ? 1 : 0;
                    if (lost[0] > 12) h.assertTrue(!Floored.carried(dies), "a dead one is still carried off");
                })
                .thenExecute(() -> h.assertTrue(Math.abs(lost[0] - ThrownConfig.tumbleTicks()) <= 2, "it tumbled for " + lost[0] + " ticks"))
                .thenSucceed();
    }

    /** Hit from behind as hard, it is as helpless; and a variant goes down as its parent does. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void fromBehindAndVariantsToo(GameTestHelper h) {
        Mob fish = stand(h, "skyray", 1), scutter = stand(h, "gale_scutter", 3);
        boolean[] down = new boolean[2];
        h.startSequence().thenIdle(15).thenExecute(() -> {
                    Vec3 on = Vec3.directionFromRotation(0, fish.yBodyRot).scale(-1);
                    fish.setDeltaMovement(Vec3.ZERO);
                    fish.knockback(0.4, on.x, on.z);
                    fish.knockback(0.5, on.x, on.z);
                    knock(scutter, true);
                })
                .thenExecuteFor(20, () -> {
                    down[0] |= Floored.helpless(fish);
                    down[1] |= Floored.helpless(scutter);
                })
                .thenExecute(() -> h.assertTrue(down[0] && down[1], "from behind: " + down[0] + ", the variant: " + down[1]))
                .thenSucceed();
    }
}
