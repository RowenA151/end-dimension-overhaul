package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import io.github.rowena151.endoverhaul.registry.ModMoult;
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
}
