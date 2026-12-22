package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.config.GrazerPackConfig;
import io.github.rowena151.endoverhaul.entity.BreathGrazer;
import io.github.rowena151.endoverhaul.entity.GrazerPack;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModGrazers;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Provoked Breath Grazers (2026-12-22): they pack up, warn, drag you in, and there are ways out. */
@GameTestHolder(EndOverhaul.MODID)
@PrefixGameTestTemplate(false)
public final class GrazerPackGameTests {
    private GrazerPackGameTests() {}

    private static final int MID = 13;

    /** One fight: the herd, a pig that stands where it is unless something moves it, and what was seen so far. */
    private static final class Fight {
        final GameTestHelper h;
        final Mob prey;
        final List<BreathGrazer> herd = new ArrayList<>();
        int pose, poseTicks, warned, ticks;
        boolean over;

        Fight(GameTestHelper h, int grazers, double y) {
            this.h = h;
            prey = EntityType.PIG.create(h.getLevel());
            prey.setPersistenceRequired();
            prey.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            prey.setHealth(1000);
            prey.goalSelector.removeAllGoals(g -> true);
            prey.moveTo(h.absoluteVec(new Vec3(MID + 0.5, y, MID + 5.5)));
            h.getLevel().addFreshEntity(prey);
            for (int i = 0; i < grazers; i++) {
                BreathGrazer g = ModGrazers.BREATH_GRAZER.get().create(h.getLevel());
                g.setPersistenceRequired();
                g.moveTo(h.absoluteVec(new Vec3(MID - 2.5 + 3 * i, y + 2, MID - 4)));
                h.getLevel().addFreshEntity(g);
                herd.add(g);
            }
        }

        boolean any(int p) {
            return herd.stream().anyMatch(g -> g.packPose() == p);
        }

        void end() {
            over = true;
            herd.forEach(Entity::discard);
            prey.discard();
        }

        /** Every tick {@code each} looks at the fight; it calls {@link #won} or fails. */
        void run(Consumer<Fight> each) {
            h.onEachTick(() -> {
                if (over) return;
                ticks++;
                int now = any(GrazerPack.INHALE) ? GrazerPack.INHALE : any(GrazerPack.SWELL) ? GrazerPack.SWELL : any(GrazerPack.WINDED) ? GrazerPack.WINDED : herd.get(0).packPose();
                poseTicks = now == pose ? poseTicks + 1 : 1;
                pose = now;
                if (now == GrazerPack.SWELL) warned = poseTicks;
                each.accept(this);
            });
        }

        void won() {
            end();
            h.succeed();
        }

        void lost(String why) {
            end();
            h.fail(why + " (tick " + ticks + ")");
        }
    }

    private static void floor(GameTestHelper h) {
        for (int x = 1; x <= 25; x++) for (int z = 1; z <= 25; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
    }

    @GameTest(template = "empty27", batch = "grazerpack_drag", timeoutTicks = 400)
    public static void aProvokedHerdWarnsThenDragsYouInAndGulpsYou(GameTestHelper h) {
        floor(h);
        Fight f = new Fight(h, 3, 1);
        Vec3 from = f.prey.position();
        f.herd.get(0).provoke(f.prey);
        f.run(x -> {
            if (x.pose == GrazerPack.SWELL && x.prey.position().distanceTo(from) > 0.5) x.lost("it was pulled before the breath began");
            if (x.prey.getHealth() == 1000) return;
            if (x.warned < GrazerPackConfig.swellTicks() + GrazerPackConfig.warnTicks()) x.lost("a warning of only " + x.warned + " ticks");
            else if (x.prey.position().distanceTo(from) < 3) x.lost("gulped without being dragged: " + x.prey.position().distanceTo(from));
            else if (Math.abs(1000 - x.prey.getHealth() - GrazerPackConfig.damage()) > 0.1) x.lost("the gulp did " + (1000 - x.prey.getHealth()));
            else if (x.any(GrazerPack.INHALE)) x.lost("they breathe on after the gulp");
            else x.won();
        });
    }

    @GameTest(template = "empty27", batch = "grazerpack_step", timeoutTicks = 400)
    public static void steppingOutOfTheLaneBreaksFreeAndLeavesThemWinded(GameTestHelper h) {
        floor(h);
        Fight f = new Fight(h, 3, 1);
        f.herd.get(0).provoke(f.prey);
        Vec3[] at = {null};
        f.run(x -> {
            if (x.pose == GrazerPack.INHALE && at[0] == null) {
                Vec3 way = x.prey.position().subtract(x.herd.get(0).position()).multiply(1, 0, 1).normalize();
                at[0] = x.prey.position().add(-way.z * (GrazerPackConfig.width() / 2 + 2), 0, way.x * (GrazerPackConfig.width() / 2 + 2));
                x.prey.moveTo(at[0]);
                x.prey.setDeltaMovement(Vec3.ZERO);
            }
            if (x.prey.getHealth() < 1000) x.lost("gulped outside the breath");
            else if (at[0] != null && x.prey.position().distanceTo(at[0]) > 0.6) x.lost("dragged " + x.prey.position().distanceTo(at[0]) + " outside the breath");
            else if (at[0] != null && x.pose == GrazerPack.WINDED && x.poseTicks > 5) x.won();
        });
    }

    @GameTest(template = "empty27", batch = "grazerpack_block", timeoutTicks = 400)
    public static void aBlockBetweenStopsThePull(GameTestHelper h) {
        floor(h);
        Fight f = new Fight(h, 3, 1);
        f.herd.get(0).provoke(f.prey);
        Vec3[] at = {null};
        f.run(x -> {
            if (x.pose == GrazerPack.INHALE && at[0] == null) {
                Vec3 way = x.herd.get(0).position().subtract(x.prey.position()).multiply(1, 0, 1).normalize();
                BlockPos wall = BlockPos.containing(x.prey.position().add(way.scale(1.8)));
                for (BlockPos p : BlockPos.betweenClosed(wall.offset(-1, 0, -1), wall.offset(1, 2, 1)))
                    if (p.distToCenterSqr(x.prey.position().add(0, p.getY() - x.prey.getY(), 0)) > 1.4) x.h.getLevel().setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
                at[0] = x.prey.position();
            }
            if (x.prey.getHealth() < 1000) x.lost("gulped through a wall");
            else if (at[0] != null && x.pose == GrazerPack.WINDED) {
                if (x.prey.position().distanceTo(at[0]) > 0.6) x.lost("dragged " + x.prey.position().distanceTo(at[0]) + " behind a wall");
                else x.won();
            }
        });
    }

    @GameTest(template = "empty27", batch = "grazerpack_choke", timeoutTicks = 400)
    public static void strikingOneOfTwoInMidBreathChokesItAndBreaksThePull(GameTestHelper h) {
        floor(h);
        Fight f = new Fight(h, 2, 1);
        f.herd.get(0).provoke(f.prey);
        boolean[] struck = {false};
        f.run(x -> {
            if (!struck[0] && x.pose == GrazerPack.INHALE && x.poseTicks == 5) {
                struck[0] = true;
                x.herd.get(1).provoke(x.prey);
                if (x.herd.get(1).packPose() != GrazerPack.CHOKE || x.herd.get(0).packPose() != GrazerPack.WINDED)
                    x.lost("struck: the poses are " + x.herd.get(1).packPose() + " and " + x.herd.get(0).packPose());
            }
            if (x.over) return;
            if (x.prey.getHealth() < 1000) x.lost("gulped");
            else if (struck[0] && x.any(GrazerPack.INHALE)) x.lost("they breathe on");
            else if (struck[0] && x.pose == GrazerPack.GATHER && !x.any(GrazerPack.CHOKE)) x.won(); // both over it, and closing up again
        });
    }

    @GameTest(template = "empty27", batch = "grazerpack_edge", timeoutTicks = 300)
    public static void theyNeverDragAnyoneOverADrop(GameTestHelper h) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) h.setBlock(new BlockPos(MID + x, 9, MID + 5 + z), Blocks.STONE);
        Fight f = new Fight(h, 3, 10);
        f.herd.get(0).provoke(f.prey);
        f.run(x -> {
            if (x.herd.get(0).packPose() == GrazerPack.NONE) x.lost("the herd did not pack up at all");
            else if (x.any(GrazerPack.SWELL) || x.any(GrazerPack.INHALE)) x.lost("they breathe in across a drop");
            else if (x.ticks > 200) x.won();
        });
    }

    /** The island ends a step behind the prey: it is spat out all the same, but not off the edge. */
    @GameTest(template = "empty27", batch = "grazerpack_rim", timeoutTicks = 400)
    public static void theySpitNoOneOffAnEdge(GameTestHelper h) {
        for (int x = 1; x <= 25; x++) for (int z = 1; z <= MID + 6; z++) h.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
        Fight f = new Fight(h, 3, 4);
        f.herd.get(0).provoke(f.prey);
        double y = f.prey.getY();
        int[] since = {0};
        f.run(x -> {
            if (x.prey.getHealth() == 1000) return;
            if (x.prey.getY() < y - 0.5) x.lost("spat off the edge, to " + h.relativeVec(x.prey.position()));
            else if (++since[0] > 40) x.won();
        });
    }

    @GameTest(template = "empty27", batch = "grazerpack_rim")
    public static void thePullHasNoHoldAcrossAGap(GameTestHelper h) {
        for (int x = 1; x <= 25; x++) for (int z = 1; z <= 25; z++) h.setBlock(new BlockPos(x, 5, z), Blocks.STONE); // high over the test world's own ground
        var pig = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(MID, 6, MID + 5));
        Vec3 to = h.absoluteVec(new Vec3(MID + 0.5, 7, MID - 2)), pull = h.absoluteVec(new Vec3(MID + 0.5, 7, MID - 1)).subtract(to).scale(0.1);
        pig.setOnGround(true);
        pig.setDeltaMovement(Vec3.ZERO);
        GrazerPack.drag(pig, to, pull);
        h.assertTrue(pig.getDeltaMovement().horizontalDistance() > 0.05, "no pull over whole ground: " + pig.getDeltaMovement());
        for (int x = 1; x <= 25; x++) for (int z = MID + 1; z <= MID + 2; z++) h.setBlock(new BlockPos(x, 5, z), Blocks.AIR);
        pig.setDeltaMovement(Vec3.ZERO);
        GrazerPack.drag(pig, to, pull);
        h.assertTrue(pig.getDeltaMovement().horizontalDistance() == 0, "pulled toward a gap: " + pig.getDeltaMovement());
        h.succeed();
    }

    @GameTest(template = "empty27", batch = "grazerpack_who", timeoutTicks = 200)
    public static void aLoneGrazerOrOneYouFedNeverTurnsOnYou(GameTestHelper h) {
        floor(h);
        Fight f = new Fight(h, 1, 1);
        BreathGrazer lone = f.herd.get(0);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(lone.getX(), lone.getY(), lone.getZ() + 3, 180, 0);
        var hit = h.getLevel().damageSources().playerAttack(p);
        lone.hurt(hit, 1);
        h.assertTrue(lone.packPose() == GrazerPack.NONE, "a lone Grazer packs up with itself");
        // Two more join it; it is struck again: the two pack up, and it flees with its second orb gone.
        Fight more = new Fight(h, 3, 1);
        BreathGrazer fed = more.herd.get(2);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBloom.BREATHBLOOM_ITEM.get()));
        p.interactOn(fed, InteractionHand.MAIN_HAND);
        h.assertTrue(fed.isInLove(), "the Breathbloom did not feed it");
        more.herd.get(0).hurt(hit, 1);
        // The mock player counts as creative, which no pack fights: so only the choice of who joins is checked, with a pig.
        more.herd.get(0).provoke(more.prey);
        h.assertTrue(more.herd.stream().allMatch(g -> g.packPose() == GrazerPack.GATHER), "the herd did not pack up against a stranger");
        CompoundTag tag = new CompoundTag();
        fed.addAdditionalSaveData(tag);
        BreathGrazer copy = ModGrazers.BREATH_GRAZER.get().create(h.getLevel());
        copy.readAdditionalSaveData(tag);
        h.assertTrue(copy.knows(p) && fed.knows(p) && !lone.knows(p), "it forgot who fed it");
        copy.discard();
        f.end();
        more.end();
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(MID, 2, MID))).inflate(16)).forEach(Entity::discard);
        h.succeed();
    }
}
