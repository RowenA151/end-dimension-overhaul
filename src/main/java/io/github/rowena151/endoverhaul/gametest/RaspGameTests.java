package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import io.github.rowena151.endoverhaul.registry.ModMoult;
import io.github.rowena151.endoverhaul.registry.ModSkyLife;
import io.github.rowena151.endoverhaul.skylife.SkyDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Rasp (docs/22): it holds on to walls and goes round corners, glides, and mends the wings of whoever feeds it. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class RaspGameTests {
    private RaspGameTests() {}

    private static Rasp on(GameTestHelper h, Vec3 from, Vec3 way) {
        Rasp r = ModMoult.RASP.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(from), to = h.absoluteVec(from.add(way)).subtract(at);
        r.setPos(at.x, at.y, at.z);
        h.assertTrue(r.cling(at, to), "nothing to hold on to");
        r.setPersistenceRequired(); // or, with no player near, it is gone at once
        h.getLevel().addFreshEntity(r);
        return r;
    }

    private static void box(GameTestHelper h, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (BlockPos p : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) h.setBlock(p, Blocks.END_STONE);
    }

    /** Up a post's side it comes out on top; into a wall it goes up the wall. */
    @GameTest(template = "empty5", timeoutTicks = 100)
    public static void aRaspRunsRoundCorners(GameTestHelper h) {
        box(h, 0, 0, 0, 4, 0, 4);
        box(h, 2, 1, 2, 2, 2, 2);
        Rasp r = on(h, new Vec3(4.5, 1.6, 2.5), new Vec3(-3, 0, 0));
        Direction side = r.face();
        h.assertTrue(side.getAxis().isHorizontal(), "it does not lie on the post's side but " + side);
        r.run(new Vec3(0, 1, 0), 2);
        h.runAfterDelay(20, () -> {
            h.assertTrue(r.face() == Direction.UP && r.getY() > h.absolutePos(new BlockPos(2, 2, 2)).getY() + 0.9, "it did not come out on top: " + r.face() + " " + h.relativeVec(r.position()));
            r.discard();
            Rasp low = on(h, new Vec3(4.4, 1.5, 2.5), new Vec3(0, -1, 0));
            Vec3 way = h.absoluteVec(new Vec3(1, 1, 2.5)).subtract(h.absoluteVec(new Vec3(4, 1, 2.5)));
            low.run(way.normalize(), 2);
            h.runAfterDelay(20, () -> {
                h.assertTrue(low.face().getAxis().isHorizontal(), "it did not go up the post: " + low.face() + " " + h.relativeVec(low.position()));
                low.discard();
                h.succeed();
            });
        });
    }

    /** With the rock gone from under it, a Rasp is in the air, and comes down on something. */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aRaspWithoutAHoldGlidesDown(GameTestHelper h) {
        box(h, 0, 0, 0, 4, 0, 4);
        h.setBlock(new BlockPos(2, 4, 2), Blocks.END_STONE);
        Rasp r = on(h, new Vec3(2.5, 6, 2.5), new Vec3(0, -2, 0));
        h.setBlock(new BlockPos(2, 4, 2), Blocks.AIR);
        h.runAfterDelay(5, () -> h.assertTrue(r.mode() == Rasp.GLIDING, "it hangs in the air: " + r.mode()));
        h.runAfterDelay(6, () -> h.succeedWhen(() -> {
            h.assertTrue(r.mode() == Rasp.LYING, "it never landed: " + r.mode() + " " + h.relativeVec(r.position()));
            r.discard();
        }));
    }

    /** Fed, it is on your back, mends your Elytra for as long as the meal lasts, goes away with you and comes back, and lets go. */
    @GameTest(template = "empty5", timeoutTicks = 300)
    public static void aFedRaspMendsWings(GameTestHelper h) {
        box(h, 0, 0, 0, 4, 0, 4);
        var p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 2.5));
        p.moveTo(at.x, at.y, at.z);
        ItemStack wings = new ItemStack(Items.ELYTRA), food = new ItemStack(ModMoult.DRAGON_SLOUGH_ITEM.get(), 2);
        wings.setDamageValue(100);
        p.setItemSlot(EquipmentSlot.CHEST, wings);
        Rasp r = on(h, new Vec3(3.5, 2, 3.5), new Vec3(0, -2, 0));
        r.feed(p, food);
        h.assertTrue(food.getCount() == 1 && r.meal() > 0 && r.mode() == Rasp.CARRIED && r.host() == p, "fed, it is not on their back: " + r.mode());
        int meal = r.meal();
        h.runAfterDelay(100, () -> {
            int mended = 100 - wings.getDamageValue();
            h.assertTrue(mended >= 2 && mended <= 4 && r.meal() == meal - mended, "it mended " + mended + " and has " + r.meal() + " of " + meal + " left");
            Rasp.stow(p);
            h.assertTrue(r.isRemoved() && Rasp.carriedBy(p) == null, "it stayed behind");
            Rasp.unstow(p);
            Rasp.unstow(p);
            Rasp back = Rasp.carriedBy(p);
            h.assertTrue(back != null && back.meal() == meal - mended && p.getUUID().equals(back.friend()), "it did not come back as it was");
            back.letGo(h.getLevel());
            h.assertTrue(back.mode() != Rasp.CARRIED && Rasp.carriedBy(p) == null, "it holds on");
            back.discard();
            h.succeed();
        });
    }

    /** A portal that comes out in the same dimension is only a teleport; one Rasp to a back, however many are fed. */
    @GameTest(template = "empty5", timeoutTicks = 200)
    public static void aRaspStaysThroughATeleport(GameTestHelper h) {
        box(h, 0, 0, 0, 4, 0, 4);
        var p = h.makeMockServerPlayerInLevel();
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.moveTo(at.x, at.y, at.z);
        Rasp r = on(h, new Vec3(3.5, 2, 3.5), new Vec3(0, -2, 0)), two = on(h, new Vec3(2.5, 2, 3.5), new Vec3(0, -2, 0));
        r.feed(p, new ItemStack(ModMoult.DRAGON_SLOUGH_ITEM.get()));
        two.feed(p, new ItemStack(ModMoult.DRAGON_SLOUGH_ITEM.get()));
        h.assertTrue(two.mode() == Rasp.LYING && Rasp.carriedBy(p) == r, "two on one back");
        p.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(h.getLevel(), at.add(2, 0, 0), Vec3.ZERO, 0, 0, net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
        h.runAfterDelay(5, () -> {
            h.assertTrue(!r.isRemoved() && Rasp.carriedBy(p) == r, "it was lost on the way");
            r.discard();
            two.discard();
            h.succeed();
        });
    }

    /** Let off under water, or shut into rock, it gets out and finds a place to lie. */
    @GameTest(template = "empty5", timeoutTicks = 400)
    public static void aRaspGetsOutOfWaterAndRock(GameTestHelper h) {
        box(h, 0, 0, 0, 4, 3, 4);
        for (BlockPos b : BlockPos.betweenClosed(1, 1, 1, 3, 3, 3)) h.setBlock(b, Blocks.WATER);
        Rasp wet = on(h, new Vec3(2.5, 4.5, 0.5), new Vec3(0, -1, 0));
        Vec3 deep = h.absoluteVec(new Vec3(2.5, 1.2, 2.5));
        wet.setPos(deep.x, deep.y, deep.z);
        Rasp shut = on(h, new Vec3(2.5, 4.5, 4.5), new Vec3(0, -1, 0));
        Vec3 rock = h.absoluteVec(new Vec3(4.5, 2.2, 4.5));
        shut.setPos(rock.x, rock.y, rock.z);
        h.succeedWhen(() -> {
            for (Rasp r : new Rasp[] {wet, shut}) {
                BlockPos in = BlockPos.containing(r.position().add(0, 0.2, 0));
                h.assertTrue(r.isAlive() && r.mode() == Rasp.LYING && h.getLevel().getFluidState(in).isEmpty() && !h.getLevel().getBlockState(in).isSolidRender(h.getLevel(), in),
                        (r == wet ? "in the water: " : "in the rock: ") + r.mode() + " " + h.relativeVec(r.position()));
            }
            wet.discard();
            shut.discard();
        });
    }

    /** Two glide to a perched Veilwing and scrape at it, a third finds no room; when it rises they are off it. */
    @GameTest(template = "empty27", batch = "rasp_dragon")
    public static void raspsGroomADragonAtRest(GameTestHelper h) {
        BlockPos c = h.absolutePos(new BlockPos(13, 31, 13));
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) h.getLevel().setBlock(c.offset(x, 0, z), Blocks.END_STONE.defaultBlockState(), 2); // over the test's own box
        SkyDragon d = ModSkyLife.SKY_DRAGON.get().create(h.getLevel());
        d.moveTo(c.getX() + 0.5, c.getY() + 12, c.getZ() + 6.5, 0, 0);
        d.keepTo(c, 2);
        d.setPersistenceRequired();
        h.getLevel().addFreshEntity(d);
        Rasp[] all = new Rasp[3];
        try {
            h.assertTrue(d.comeDown(h.getLevel()), "it finds no perch");
            for (int i = 0; i < 700 && !d.isPerched(); i++) tick(d);
            h.assertTrue(d.isPerched(), "it never came down");
            for (int i = 0; i < 3; i++) {
                all[i] = on(h, new Vec3(5.5 + 6 * i, 33, 3.5), new Vec3(0, -3, 0));
                h.assertTrue(all[i].toDragon(h.getLevel()) == i < 2, "Rasp " + i + (i < 2 ? " does not go to the dragon" : " goes where there is no room"));
            }
            for (int i = 0; i < 100; i++) for (int k = 0; k < 2; k++) tick(all[k]);
            for (int k = 0; k < 2; k++) h.assertTrue(all[k].mode() == Rasp.GROOMING && all[k].host() == d, "Rasp " + k + " is not at work: " + all[k].mode());
            d.rise(h.getLevel());
            tick(all[0]);
            h.assertTrue(all[0].mode() == Rasp.GLIDING && all[0].host() == null, "it rides off on the dragon");
        } finally {
            d.discard();
            for (Rasp r : all) if (r != null) r.discard();
            for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) h.getLevel().setBlock(c.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }

    /** High on a wall, it comes down to one who holds Dragon Slough; a second one keeps its place while the first is there. */
    @GameTest(template = "empty27", timeoutTicks = 20)
    public static void aRaspComesForItsFood(GameTestHelper h) {
        for (int x = 10; x < 22; x++) for (int y = 1; y < 14; y++) h.setBlock(x, y, 20, Blocks.END_STONE);
        for (int x = 10; x < 22; x++) for (int z = 10; z < 20; z++) h.setBlock(x, 1, z, Blocks.END_STONE);
        net.minecraft.world.entity.player.Player p = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(15.5, 2, 16.5));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        Rasp a = on(h, new Vec3(14.5, 10, 18), new Vec3(0, 0, 3)), b = on(h, new Vec3(17.5, 10, 18), new Vec3(0, 0, 3));
        boolean went = false;
        for (int i = 0; i < 40 && !went; i++) went = a.toFood(h.getLevel(), p);
        h.assertTrue(went, "it finds no hold by the player");
        for (int i = 0; i < 20; i++) h.assertFalse(b.toFood(h.getLevel(), p), "a second one crowds in");
        for (int i = 0; i < 100 && a.mode() == Rasp.GLIDING; i++) tick(a);
        double off = a.position().distanceTo(p.getEyePosition());
        h.assertTrue(a.mode() == Rasp.LYING && off < 3.6, "it came to rest " + off + " from the player, mode " + a.mode());
        a.discard();
        b.discard();
        h.succeed();
    }

    private static void tick(net.minecraft.world.entity.Entity e) {
        e.setOldPosAndRot();
        e.tickCount++;
        e.tick();
    }

    /** Two on one floor show off to each other, and then one is after the other; whatever they are at, a scare ends it. */
    @GameTest(template = "empty5", timeoutTicks = 700, batch = "rasp_shows")
    public static void raspsShowOffAndChase(GameTestHelper h) {
        TestChunks.force(h, 16);
        box(h, -4, 0, -4, 8, 0, 8);
        Rasp a = on(h, new Vec3(0.5, 2, 1.5), new Vec3(0, -2, 0)), b = on(h, new Vec3(4.5, 2, 3.5), new Vec3(0, -2, 0));
        int[] ran = {0};
        boolean[] shown = {false};
        h.onEachTick(() -> {
            if (!a.company().busy() && ran[0] == 0) a.company().show(b);
            shown[0] |= a.company().showing() && b.company().showing();
            if (a.company().chasing() && (a.mode() == Rasp.RUNNING || b.mode() == Rasp.RUNNING)) ran[0]++;
        });
        h.succeedWhen(() -> {
            h.assertTrue(shown[0] && ran[0] > 15, "they never chased: shown " + shown[0] + ", ran " + ran[0]);
            if (a.company().busy()) a.hurt(h.getLevel().damageSources().generic(), 0.5F);
            h.assertFalse(a.company().busy() || b.company().busy(), "hurt, it plays on");
            a.discard();
            b.discard();
        });
    }

    /** One nods, and the other nods back; then both are free again. */
    @GameTest(template = "empty5", timeoutTicks = 500, batch = "rasp_nods")
    public static void raspsNodToEachOther(GameTestHelper h) {
        TestChunks.force(h, 16);
        box(h, -4, 0, -4, 8, 0, 8);
        Rasp a = on(h, new Vec3(0.5, 2, 1.5), new Vec3(0, -2, 0)), b = on(h, new Vec3(4.5, 2, 3.5), new Vec3(0, -2, 0));
        int[] on = {0};
        h.onEachTick(() -> {
            if (!a.company().busy() && on[0] == 0) a.company().nod(b);
            if (a.company().nodding() && b.company().nodding() && a.distanceTo(b) < 3.2) on[0]++;
        });
        h.succeedWhen(() -> {
            h.assertTrue(on[0] > 100 && !a.company().nodding() && !b.company().nodding(), "they never nodded: " + on[0]);
            a.discard();
            b.discard();
        });
    }

    /** On a wall too, two lie down side by side and doze; hurt one and both are awake. */
    @GameTest(template = "empty5", timeoutTicks = 500, batch = "rasp_naps")
    public static void raspsDozeSideBySide(GameTestHelper h) {
        TestChunks.force(h, 8);
        box(h, 0, 0, 4, 6, 6, 4);
        box(h, 0, 0, 0, 6, 0, 3);
        Rasp a = on(h, new Vec3(1.5, 2.5, 3), new Vec3(0, 0, 2)), b = on(h, new Vec3(4.5, 4.5, 3), new Vec3(0, 0, 2));
        h.assertTrue(a.face() == net.minecraft.core.Direction.NORTH, "it is not on the wall");
        boolean[] slept = {false};
        h.onEachTick(() -> {
            if (!slept[0] && !a.company().busy()) a.company().nap(b);
            if (slept[0] || !a.company().asleep() || !b.company().asleep()) return;
            slept[0] = true;
            double apart = a.position().distanceTo(b.position());
            h.assertTrue(apart > 0.4 && apart < 1.2, "they lie " + apart + " apart");
            h.runAfterDelay(20, () -> {
                h.assertTrue(a.company().asleep() && b.company().asleep(), "they wake for nothing");
                b.hurt(h.getLevel().damageSources().generic(), 0.5F);
            });
        });
        h.succeedWhen(() -> {
            h.assertTrue(slept[0], "they never sleep");
            h.assertFalse(a.company().asleep() || b.company().asleep(), "they sleep on");
            a.discard();
            b.discard();
        });
    }

    /** One of two is gone in the middle of a nap, whichever began it: the other gets up. */
    @GameTest(template = "empty5", timeoutTicks = 300, batch = "rasp_alone")
    public static void aRaspLeftAloneGetsUp(GameTestHelper h) {
        TestChunks.force(h, 8);
        box(h, 0, 0, 0, 4, 0, 4);
        Rasp a = on(h, new Vec3(1.5, 2, 1.5), new Vec3(0, -2, 0)), b = on(h, new Vec3(3.5, 2, 3.5), new Vec3(0, -2, 0));
        boolean[] slept = {false};
        h.onEachTick(() -> {
            if (slept[0]) return;
            if (!a.company().busy()) a.company().nap(b);
            if (!a.company().asleep() || !b.company().asleep()) return;
            slept[0] = true;
            a.discard();
        });
        h.succeedWhen(() -> {
            h.assertTrue(slept[0] && !b.company().busy() && !b.company().asleep(), "it is stuck, asleep " + b.company().asleep());
            b.discard();
        });
    }

    /** One leaps onto a Skyray, goes where it goes, and is off again when there is somewhere to go; with the Skyray gone it opens its fans. */
    @GameTest(template = "empty27", timeoutTicks = 500, batch = "rasp_rides")
    public static void aRaspRidesASkyray(GameTestHelper h) {
        TestChunks.force(h, 16);
        box(h, 8, 1, 8, 14, 1, 14);
        var ray = io.github.rowena151.endoverhaul.registry.ModSkyfish.SKYRAY.get().create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(11.5, 7, 17.5));
        ray.moveTo(at.x, at.y, at.z, 0, 0);
        ray.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(1.3);
        ray.setNoAi(true);
        ray.setPersistenceRequired();
        h.getLevel().addFreshEntity(ray);
        Rasp r = on(h, new Vec3(11.5, 3, 11.5), new Vec3(0, -2, 0));
        h.runAfterDelay(3, () -> h.assertTrue(r.toRay(h.getLevel()), "it finds no way there"));
        boolean[] on = {false};
        h.succeedWhen(() -> {
            if (!on[0]) {
                h.assertTrue(r.host() == ray && r.mode() == Rasp.GROOMING, "it is not on: " + r.mode());
                on[0] = true;
                ray.setPos(ray.position().add(3, 1, 0));
                h.runAfterDelay(3, () -> {
                    h.assertTrue(r.distanceTo(ray) < 1, "it stayed behind");
                    ray.discard();
                });
            }
            h.assertTrue(ray.isRemoved() && r.mode() == Rasp.LYING && r.host() == null, "it never came down: " + r.mode());
            r.discard();
        });
    }
}
