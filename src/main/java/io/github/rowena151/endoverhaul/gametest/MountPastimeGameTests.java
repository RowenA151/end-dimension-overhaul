package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.alive.Encounters;
import io.github.rowena151.endoverhaul.alive.antic.Pastimes;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.Vaulter;
import io.github.rowena151.endoverhaul.entity.VoidDrifter;
import io.github.rowena151.endoverhaul.registry.ModDrifters;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import io.github.rowena151.endoverhaul.registry.ModVaulters;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What two Vaulters, Breath Grazers or Void Drifters do together, and what none of them does with somebody on its back. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class MountPastimeGameTests {
    private static final BlockPos MIDDLE = new BlockPos(2, 5, 2);

    private static <T extends Mob> T put(GameTestHelper h, EntityType<T> type, double x, double z, float yaw) {
        return MobLifeWaterGameTests.put(h, type, x, 1, z, yaw);
    }

    private static BooleanSupplier ever(GameTestHelper h, BooleanSupplier seen) {
        boolean[] was = {false};
        h.onEachTick(() -> was[0] |= seen.getAsBoolean());
        return () -> was[0];
    }

    @GameTest(template = "empty5", batch = "mount_wrestle", timeoutTicks = 700)
    public static void twoVaultersPushEachOtherAndPart(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 14);
        Vaulter a = put(h, ModVaulters.VAULTER.get(), 2.5, -2, 0), b = put(h, ModVaulters.VAULTER.get(), 2.5, 6, 180);
        var close = ever(h, () -> Encounters.at(a, "wrestle") && a.distanceTo(b) < 3.5);
        var apart = ever(h, () -> close.getAsBoolean() && Encounters.at(a, "wrestle") && a.distanceTo(b) > 4.3);
        MobLifeWaterGameTests.meet(h, "wrestle", a, b, () -> apart.getAsBoolean() && a.getHealth() == a.getMaxHealth() && b.getHealth() == b.getMaxHealth());
    }

    @GameTest(template = "empty5", batch = "mount_hoops", timeoutTicks = 700)
    public static void aCalfTriesTheHoopItIsShown(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 14);
        Vaulter a = put(h, ModVaulters.VAULTER.get(), 2.5, -1, 0), b = put(h, ModVaulters.VAULTER.get(), 2.5, 5, 180);
        b.setAge(-24000);
        MobLifeWaterGameTests.meet(h, "hoops", a, b, ever(h, () -> Encounters.at(a, "hoops") && !b.onGround() && a.distanceTo(b) < 5));
    }

    @GameTest(template = "empty5", batch = "mount_brows", timeoutTicks = 900)
    public static void twoGrazersGoRoundAndLayTheirBrowsTogether(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 14);
        BreathGrazer a = put(h, ModGrazers.BREATH_GRAZER.get(), 2.5, -1, 0), b = put(h, ModGrazers.BREATH_GRAZER.get(), 2.5, 5, 180);
        int[] near = {0};
        h.onEachTick(() -> {
            Vec3 way = b.position().subtract(a.position()).normalize();
            if (Encounters.at(a, "brows") && a.distanceTo(b) < 3.2 && a.distanceTo(b) > 2.6 && way.dot(Vec3.directionFromRotation(0, a.getYRot())) > 0.95 && way.dot(Vec3.directionFromRotation(0, b.getYRot())) < -0.95) near[0]++;
        });
        MobLifeWaterGameTests.meet(h, "brows", a, b, () -> near[0] > 80);
    }

    private static VoidDrifter swimmer(GameTestHelper h, double x, double z, float yaw) {
        VoidDrifter d = MobLifeWaterGameTests.put(h, ModDrifters.VOID_DRIFTER.get(), MIDDLE.getX() + x, MIDDLE.getY() - 0.45, MIDDLE.getZ() + z, yaw);
        d.setLarge(true);
        d.swimTo(yaw, 60);
        return d;
    }

    @GameTest(template = "empty5", batch = "mount_wheel", timeoutTicks = 900)
    public static void twoDriftersGoRoundAfterEachOther(GameTestHelper h) {
        MobLifeWaterGameTests.force(h, true);
        PastimeYard.sea((p, s) -> h.setBlock(p.offset(MIDDLE), s));
        VoidDrifter a = swimmer(h, -8, 0.5, -90), b = swimmer(h, 2.5, 0.5, 90);
        double[] turned = {0};
        float[] was = {Float.NaN};
        h.onEachTick(() -> {
            if (!a.pod().playing() && turned[0] == 0) a.pod().wheel(b);
            if (!a.pod().playing()) return;
            Vec3 way = a.position().subtract(b.position());
            float at = (float) Math.toDegrees(Math.atan2(way.z, way.x));
            if (!Float.isNaN(was[0])) turned[0] += net.minecraft.util.Mth.wrapDegrees(at - was[0]);
            was[0] = at;
        });
        h.succeedWhen(() -> {
            h.assertTrue(turned[0] > 400, "went round only " + turned[0] + " degrees");
            h.assertTrue(!a.pod().withFriend() && !b.pod().withFriend(), "they never parted");
        });
    }

    @GameTest(template = "empty5", batch = "mount_nip", timeoutTicks = 700)
    public static void aDrifterNipsTheOneBeforeIt(GameTestHelper h) {
        MobLifeWaterGameTests.force(h, true);
        PastimeYard.sea((p, s) -> h.setBlock(p.offset(MIDDLE), s));
        VoidDrifter a = swimmer(h, -9, 0.8, -90), b = swimmer(h, 1, 0.5, -90);
        boolean[] went = {false, false};
        h.onEachTick(() -> {
            if (!went[0]) went[0] = a.pod().nip(b);
            went[1] |= went[0] && a.pod().playing() && a.distanceTo(b) > 9.8 && a.distanceTo(b) < 10.6;
        });
        h.succeedWhen(() -> {
            h.assertTrue(went[0], "it never set out");
            h.assertTrue(went[1], "it never got there");
            h.assertTrue(!a.pod().withFriend() && a.getHealth() == a.getMaxHealth() && b.getHealth() == b.getMaxHealth(), "it was not over, or somebody was hurt");
        });
    }

    /** Ridden, it carries its rider and does nothing else. */
    @GameTest(template = "empty5", batch = "mount_ridden", timeoutTicks = 400)
    public static void riddenItKeepsStill(GameTestHelper h) {
        MobLifeWaterGameTests.field(h, 14);
        Vaulter a = put(h, ModVaulters.VAULTER.get(), 2.5, 2.5, 0);
        Mob rider = put(h, EntityType.SILVERFISH, 2.5, 2.5, 0);
        rider.setNoAi(true);
        h.assertTrue(rider.startRiding(a, true), "it could not get on");
        var did = ever(h, () -> Pastimes.at(a) != null);
        h.onEachTick(() -> {
            if (h.getTick() % 40 == 5) Pastimes.ask(a, Pastimes.of(a.getType()).get((int) (h.getTick() / 40) % 6).clip());
        });
        h.runAtTickTime(300, () -> {
            h.assertTrue(rider.getVehicle() == a, "it lost its rider");
            h.assertFalse(did.getAsBoolean(), "it did something with somebody on its back");
            h.succeed();
        });
    }
}
