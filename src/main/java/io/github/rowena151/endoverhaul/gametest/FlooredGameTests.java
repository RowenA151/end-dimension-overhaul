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
}
