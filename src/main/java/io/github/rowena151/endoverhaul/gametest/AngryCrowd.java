package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.endfolk.HurledBlock;
import io.github.rowena151.endoverhaul.pathing.DeadEnds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * What a big crowd of angry Endermen costs, and how dangerous it is: {@code ./gradlew runSmokeTest -PsmokeOnly=angrycrowd}
 * (about 6 minutes). {@link #CROWD} of them are after a player on a pillar they can't climb, who first stands still, then
 * walks about up there; then a stair is laid to the player. Logs the server's tick, blocks thrown and blows landed for
 * each part. Fails if they don't throw, or don't come up the stair.
 */
final class AngryCrowd {
    private static final int CROWD = 80, HALF = 28, HIGH = 7, SETTLE = 400, PART = 2000;
    private static final String[] PARTS = {"stands still", "walks about", "stair laid"};

    private final MinecraftServer server;
    private final ServerLevel end;
    private final FakeGuest guest;
    private final Runnable passed;
    private final BlockPos mid = new BlockPos(24008, 230, 24008);
    private final List<EnderMan> crowd = new ArrayList<>();
    private int time = -SETTLE, thrown, hit, bitten, part = -1, firstBite;
    private long began, spent;
    private boolean over;

    private AngryCrowd(MinecraftServer server, Runnable passed) {
        this.server = server;
        this.passed = passed;
        end = server.getLevel(Level.END);
        guest = new FakeGuest(server, end, "stared_too_long", GameType.SURVIVAL);
        guest.player.teleportTo(end, mid.getX() + 0.5, mid.getY() + HIGH + 1, mid.getZ() + 0.5, 0, 0);
        guest.player.hasChangedDimension();
    }

    static void start(MinecraftServer server, Runnable passed) {
        AngryCrowd c = new AngryCrowd(server, passed);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre e) -> c.began = System.nanoTime());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            c.spent += System.nanoTime() - c.began;
            c.tick();
        });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getEntity() instanceof HurledBlock) c.thrown++;
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (e.getEntity() != c.guest.player) return;
            if (e.getSource().getDirectEntity() instanceof HurledBlock) c.hit++;
            else if (e.getSource().getDirectEntity() instanceof EnderMan && c.bitten++ == 0) c.firstBite = c.time;
        });
    }

    private void tick() {
        if (over) return;
        time++;
        int at = time < 0 ? -1 : time / PART;
        // up there: still, or round and round the top
        double turn = part == 1 ? time * 0.08 : 0, off = part == 1 ? 1.1 : 0;
        guest.put(mid.getX() + 0.5 + Math.cos(turn) * off, mid.getY() + HIGH + 1, mid.getZ() + 0.5 + Math.sin(turn) * off);
        guest.player.setHealth(guest.player.getMaxHealth());
        guest.player.getFoodData().setFoodLevel(20);
        guest.tick();
        if (time == -SETTLE / 2) {
            ground();
            for (int i = 0; i < CROWD; i++) {
                EnderMan m = EntityType.ENDERMAN.create(end);
                double way = i * 2.399963, far = 7 + 17 * Math.sqrt((i + 0.5) / CROWD);
                m.moveTo(mid.getX() + 0.5 + Math.cos(way) * far, mid.getY() + 1, mid.getZ() + 0.5 + Math.sin(way) * far, 0, 0);
                m.setPersistenceRequired();
                end.addFreshEntity(m);
                crowd.add(m);
            }
        }
        if (time >= -SETTLE / 2) for (EnderMan m : crowd) if (m.getTarget() != guest.player) {
            m.setPersistentAngerTarget(guest.player.getUUID());
            m.setRemainingPersistentAngerTime(20000);
            m.setTarget(guest.player);
        }
        if (at == part) return;
        if (part >= 0) {
            long there = crowd.stream().filter(m -> m.isAlive() && m.distanceTo(guest.player) < 40).count();
            EndOverhaul.LOGGER.info("ANGRYCROWD player {}: {} ms a tick, {} blocks thrown, {} hit, {} blows by hand; {} searches for a way, {} short ones, {} remembered; {} of {} Endermen there{}", PARTS[part],
                    String.format("%.2f", spent / 1e6 / PART), thrown, hit, bitten, DeadEnds.searched, DeadEnds.shortened, DeadEnds.remembered, there, CROWD, part == 2 && bitten > 0 ? "; first blow " + (firstBite - 2 * PART) + " ticks after the stair" : "");
            if (part < 2 && thrown + bitten == 0) finish(CROWD + " Endermen did nothing at all");
            if (part == 2) finish(bitten == 0 || firstBite - 2 * PART > 120 ? "they were slow to come up the stair" : null);
        }
        if (over) return;
        part = at;
        thrown = hit = bitten = 0;
        spent = 0;
        DeadEnds.searched = DeadEnds.shortened = DeadEnds.remembered = 0;
        if (part == 2) stair();
    }

    /** A field of End Stone with a pillar in its middle, three blocks across on top. */
    private void ground() {
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(-HALF, -2, -HALF), mid.offset(HALF, 0, HALF))) end.setBlock(p, Blocks.END_STONE.defaultBlockState(), 2);
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(-1, 1, -1), mid.offset(1, HIGH, 1))) end.setBlock(p, Blocks.OBSIDIAN.defaultBlockState(), 2);
    }

    private void stair() {
        for (int i = 0; i < HIGH; i++)
            for (BlockPos p : BlockPos.betweenClosed(mid.offset(2 + i, 1, -1), mid.offset(2 + i, HIGH - i, 1))) end.setBlock(p, Blocks.OBSIDIAN.defaultBlockState(), 3);
    }

    private void finish(String wrong) {
        over = true;
        if (wrong == null) {
            passed.run();
            EndOverhaul.LOGGER.info("SMOKE PASS: angrycrowd");
        } else {
            EndOverhaul.LOGGER.error("SMOKE FAIL: angrycrowd: {}", wrong);
        }
        server.halt(false);
    }
}
