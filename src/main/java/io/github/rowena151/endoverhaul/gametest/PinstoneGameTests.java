package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.entity.TheFirst;
import io.github.rowena151.endoverhaul.pinstone.Pinstone;
import io.github.rowena151.endoverhaul.pinstone.PinstoneBlock;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModPinstone;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Pinstone (docs/19): nothing teleports within pinstone.radius blocks of it, in or out; outside the field everything
 * does; a redstone signal turns the field off; the First keep out. Every test takes its Pinstone away again before it
 * ends (in a finally), so no field is left standing near another batch's Endermen.
 */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public class PinstoneGameTests {
    private static final BlockPos PIN = new BlockPos(2, 1, 2);

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    private static EnderMan enderman(GameTestHelper h, Vec3 at) {
        EnderMan man = EntityType.ENDERMAN.create(h.getLevel());
        man.moveTo(at.x, at.y, at.z, 0, 0);
        man.setNoAi(true);
        man.setPersistenceRequired();
        h.getLevel().addFreshEntity(man);
        return man;
    }

    /** The Enderman's own teleport (vanilla's protected EnderMan.teleport), tried up to {@code tries} times; true once it moved. */
    private static boolean blink(EnderMan man, int tries) {
        try {
            var m = EnderMan.class.getDeclaredMethod("teleport");
            m.setAccessible(true);
            for (int i = 0; i < tries; i++) if ((boolean) m.invoke(man)) return true;
            return false;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, Vec3 at) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(at.x, at.y, at.z, 0, 0);
        return p;
    }

    private static boolean pearlStopped(ServerPlayer p, Vec3 to) {
        ThrownEnderpearl pearl = new ThrownEnderpearl(p.level(), p);
        pearl.setPos(to);
        try {
            return EventHooks.onEnderPearlLand(p, to.x, to.y, to.z, pearl, 5.0F,
                    new BlockHitResult(to, net.minecraft.core.Direction.UP, BlockPos.containing(to).below(), false)).isCanceled();
        } finally {
            pearl.discard();
        }
    }

    @GameTest(template = "empty5", batch = "pinstone", timeoutTicks = 200)
    public static void endermenAndPearlsCannotTeleportInOrOutOfAPinstoneFieldButCanOutsideIt(GameTestHelper h) {
        floor(h);
        TestChunks.force(h, 40);
        h.setBlock(PIN, ModPinstone.PINSTONE.get());
        var level = h.getLevel();
        int r = EndOverhaulConfig.pinstoneRadius();
        Vec3 pin = Vec3.atCenterOf(h.absolutePos(PIN));
        Vec3 near = h.absoluteVec(new Vec3(2.5, 1, 4.5)); // two blocks from the Pinstone
        Vec3 far = pin.add(r + 14, -0.5, 0); // well outside the field
        Vec3 farther = far.add(6, 0, 0);
        List<net.minecraft.world.entity.Entity> made = new java.util.ArrayList<>();
        try {
            h.assertTrue(Pinstone.pinned(level, near) && !Pinstone.pinned(level, far), "the field is not where it should be");
            // An Enderman in the field cannot blink away: its own teleport, many times over, leaves it where it stands.
            EnderMan in = enderman(h, near);
            made.add(in);
            h.assertFalse(blink(in, 32), "an Enderman blinked out of a Pinstone field");
            h.assertTrue(in.position().distanceTo(near) < 0.01, "the Enderman in the field moved");
            h.assertTrue(EventHooks.onEnderTeleport(in, far.x, far.y, far.z).isCanceled(), "an Enderman may teleport out of the field");
            // One outside the field cannot blink into it, but blinks anywhere else as it always has.
            EnderMan out = enderman(h, far);
            made.add(out);
            h.assertTrue(EventHooks.onEnderTeleport(out, near.x, near.y, near.z).isCanceled(), "an Enderman may teleport into the field");
            h.assertFalse(EventHooks.onEnderTeleport(out, farther.x, farther.y, farther.z).isCanceled(), "an Enderman outside the field may not teleport");
            h.assertTrue(blink(out, 64), "an Enderman outside the field never blinked");
            // Shulkers (and so their duplication), through the same event.
            var shulker = EntityType.SHULKER.create(level);
            shulker.moveTo(near.x, near.y, near.z);
            h.assertTrue(EventHooks.onEnderTeleport(shulker, far.x, far.y, far.z).isCanceled(), "a Shulker may teleport out of the field");
            shulker.discard();
            // Ender pearls: thrown into the field or out of it, the pearl lands and the thrower stays; outside, they work.
            ServerPlayer thrower = player(h, far);
            h.assertTrue(pearlStopped(thrower, near), "a pearl thrown into the field moved its thrower");
            h.assertFalse(pearlStopped(thrower, farther), "a pearl outside the field did not move its thrower");
            thrower.moveTo(near.x, near.y, near.z);
            h.assertTrue(pearlStopped(thrower, far), "a pearl thrown out of the field moved its thrower");
            level.getServer().getPlayerList().remove(thrower);
            // Chorus fruit is plain food in the field.
            var pig = EntityType.PIG.create(level);
            pig.moveTo(near.x, near.y, near.z);
            pig.setNoAi(true);
            level.addFreshEntity(pig);
            made.add(pig);
            Items.CHORUS_FRUIT.finishUsingItem(new ItemStack(Items.CHORUS_FRUIT), level, pig);
            h.assertTrue(pig.position().distanceTo(near) < 0.01, "chorus fruit teleported a pig in the field");
            // A redstone signal turns the field off.
            h.setBlock(PIN.above(), Blocks.REDSTONE_BLOCK);
            h.assertTrue(h.getBlockState(PIN).getValue(PinstoneBlock.POWERED), "a redstone signal did not reach the Pinstone");
            h.assertFalse(Pinstone.pinned(level, near), "a powered Pinstone still holds its field");
            h.assertFalse(EventHooks.onEnderTeleport(in, far.x, far.y, far.z).isCanceled(), "a powered Pinstone still stops teleports");
            h.setBlock(PIN.above(), Blocks.AIR);
            h.assertFalse(h.getBlockState(PIN).getValue(PinstoneBlock.POWERED), "the Pinstone stayed off with the signal gone");
            h.assertTrue(Pinstone.pinned(level, near), "the field did not come back");
        } finally {
            made.forEach(net.minecraft.world.entity.Entity::discard);
            h.setBlock(PIN.above(), Blocks.AIR);
            h.setBlock(PIN, Blocks.AIR);
        }
        h.succeed();
    }

    @GameTest(template = "empty5", batch = "pinstone", timeoutTicks = 200)
    public static void aFirstInAPinstoneFieldStopsFlickeringAndLeaves(GameTestHelper h) {
        floor(h);
        h.setBlock(PIN, ModPinstone.PINSTONE.get());
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 1));
        f.setPersistenceRequired();
        h.runAfterDelay(EndOverhaulConfig.pinstoneFirstCheckTicks() + 4, () -> {
            try {
                h.assertTrue(f.inPinField(), "the First did not notice the Pinstone field");
                h.assertTrue(f.leavingPinField(), "something besides leaving the field has the First's feet");
                var target = f.getNavigation().getTargetPos();
                if (target != null)
                    h.assertTrue(Vec3.atCenterOf(target).distanceTo(Vec3.atCenterOf(h.absolutePos(PIN))) > EndOverhaulConfig.pinstoneRadius(),
                            "the First is heading somewhere still in the field: " + target);
                h.assertFalse(f.phaseTo(f.getX() + 10, f.getY(), f.getZ()), "a First phased out of a Pinstone field");
            } finally {
                f.discard();
                h.setBlock(PIN, Blocks.AIR);
            }
            h.succeed();
        });
    }

    /** Mourning comes first: a First in a field stands still until it is done, and only then walks out. */
    @GameTest(template = "empty5", batch = "pinstone", timeoutTicks = 200)
    public static void aMourningFirstStaysInAPinstoneFieldUntilItIsDone(GameTestHelper h) {
        floor(h);
        h.setBlock(PIN, ModPinstone.PINSTONE.get());
        TheFirst f = h.spawn(ModFirst.THE_FIRST.get(), new BlockPos(1, 1, 1));
        f.setPersistenceRequired();
        int check = EndOverhaulConfig.pinstoneFirstCheckTicks(), mourn = 2 * check + 6;
        Vec3 from = f.position();
        f.mourn(mourn, h.absoluteVec(new Vec3(4, 2, 4)));
        h.runAfterDelay(2 * check + 2, () -> {
            boolean ok = false;
            try {
                h.assertTrue(f.mourning() && f.inPinField(), "the First is not mourning in the field");
                double gone = f.position().subtract(from).horizontalDistance();
                h.assertTrue(!f.leavingPinField() && gone < 0.1, "a mourning First walked " + gone + " blocks");
                ok = true;
            } finally {
                if (!ok) {
                    f.discard();
                    h.setBlock(PIN, Blocks.AIR);
                }
            }
        });
        h.runAfterDelay(mourn + 6, () -> {
            try {
                h.assertTrue(f.leavingPinField(), "done mourning, the First does not leave the field");
            } finally {
                f.discard();
                h.setBlock(PIN, Blocks.AIR);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty5", batch = "pinstone")
    public static void pinstoneNeedsAnIronPickaxeAndDropsItself(GameTestHelper h) {
        var s = ModPinstone.PINSTONE.get().defaultBlockState();
        h.assertTrue(s.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE) && s.is(net.minecraft.tags.BlockTags.NEEDS_IRON_TOOL), "Pinstone is not an iron-pickaxe block");
        h.assertFalse(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(s), "a stone pickaxe mines Pinstone");
        h.assertTrue(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(s), "an iron pickaxe does not mine Pinstone");
        h.setBlock(PIN, s);
        var drops = net.minecraft.world.level.block.Block.getDrops(s, h.getLevel(), h.absolutePos(PIN), null, null, new ItemStack(Items.IRON_PICKAXE));
        h.setBlock(PIN, Blocks.AIR);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(ModPinstone.PINSTONE_ITEM.get()) && drops.get(0).getCount() == 1, "Pinstone dropped " + drops);
        h.assertTrue(new ItemStack(ModPinstone.PINSTONE_ITEM.get()).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                EndOverhaul.id("first_recoil_offerings"))), "Pinstone is not a recoil offering");
        h.succeed();
    }
}
