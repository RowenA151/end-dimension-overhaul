package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.pathing.DeadEnds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;

/** {@code pathing/DeadEnds} never says there is no way where there is one: not after a block changed, and not on any of a hundred random heaps with blocks changing in them. */
final class DeadEndsSmoke {
    private static final int HALF = 12;

    private DeadEndsSmoke() {}

    static void run(ServerLevel end) {
        BlockPos mid = new BlockPos(24008, 230, 24008);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) end.getChunk((mid.getX() >> 4) + x, (mid.getZ() >> 4) + z);
        EnderMan man = EntityType.ENDERMAN.create(end), other = EntityType.ENDERMAN.create(end);
        try {
            pillar(end, mid, man);
            wall(end, mid, man, other);
            gap(end, mid, man);
            heaps(end, mid, man, other);
        } finally {
            DeadEnds.off = false;
            clear(end, mid);
        }
    }

    private static void clear(ServerLevel end, BlockPos mid) {
        fill(end, mid.offset(-HALF, 0, -HALF), mid.offset(HALF, 14, HALF), Blocks.AIR);
    }

    private static void put(ServerLevel end, BlockPos p, Block block) {
        var before = end.getBlockState(p);
        if (before.is(block)) return;
        end.setBlock(p, block.defaultBlockState(), 2);
        end.sendBlockUpdated(p, before, block.defaultBlockState(), 2); // no player is near, so the game doesn't tell its own memory of what each block is to walk on
    }

    private static void fill(ServerLevel end, BlockPos a, BlockPos b, Block block) {
        for (BlockPos p : BlockPos.betweenClosed(a, b)) put(end, p, block);
    }

    private static Path ask(EnderMan man, BlockPos from, BlockPos to) {
        man.moveTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5);
        man.setOnGround(true);
        man.getNavigation().stop();
        return man.getNavigation().createPath(to, 0);
    }

    private static boolean gets(EnderMan man, BlockPos from, BlockPos to) {
        Path p = ask(man, from, to);
        return p != null && p.canReach();
    }

    private static void pillar(ServerLevel end, BlockPos mid, EnderMan man) {
        clear(end, mid);
        fill(end, mid.offset(-HALF, 0, -HALF), mid.offset(HALF, 0, HALF), Blocks.END_STONE);
        fill(end, mid.offset(-1, 1, -1), mid.offset(1, 4, 1), Blocks.OBSIDIAN);
        BlockPos from = mid.offset(-8, 1, 0), top = mid.offset(0, 5, 0);
        SmokeTest.require(!gets(man, from, top), "it walks up a sheer pillar");
        long before = DeadEnds.remembered;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) SmokeTest.require(!gets(man, from.offset(0, 0, dx), top.offset(dx, 0, dz)), "it walks up a sheer pillar");
        SmokeTest.require(DeadEnds.remembered >= before + 6, "it searched again though its foe only walked about on the pillar: " + (DeadEnds.remembered - before) + " of 9 remembered");
        for (int i = 0; i < 4; i++) {
            SmokeTest.require(!gets(man, from, top), "it came up a stair not yet whole, step " + i);
            put(end, mid.offset(-5 + i, 1 + i, 0), Blocks.OBSIDIAN);
        }
        SmokeTest.require(gets(man, from, top), "it doesn't see the stair that was just laid");
        put(end, mid.offset(-2, 4, 0), Blocks.AIR);
        SmokeTest.require(!gets(man, from, top), "it doesn't see that the stair is broken");
    }

    /** A wall low enough for an Enderman to hit who walks along it: both keep pace. One on its very edge goes along the top, and water taken out of the way is seen. */
    private static void wall(ServerLevel end, BlockPos mid, EnderMan man, EnderMan other) {
        clear(end, mid);
        fill(end, mid.offset(-HALF, 0, -HALF), mid.offset(HALF, 0, HALF), Blocks.END_STONE);
        fill(end, mid.offset(-10, 1, 0), mid.offset(10, 2, 0), Blocks.OBSIDIAN);
        BlockPos at = mid.offset(-9, 1, 1), at2 = mid.offset(-9, 1, -1);
        for (int x = -9; x <= 9; x++) for (int again = 0; again < 6; again++) {
            BlockPos foe = mid.offset(x, 3, 0);
            Path a = ask(man, at, foe), b = ask(other, at2, foe);
            SmokeTest.require(!a.canReach() && !b.canReach(), "it walks up a wall two blocks high");
            at = a.getEndNode().asBlockPos();
            at2 = b.getEndNode().asBlockPos();
            SmokeTest.require(Math.abs(at.getX() - foe.getX()) <= 1 && Math.abs(at2.getX() - foe.getX()) <= 1, "it falls behind a foe who walks along a wall: at " + at + " and " + at2 + " under " + foe);
        }
        man.moveTo(mid.getX() + 0.5, mid.getY() + 3, mid.getZ() + 1.2);
        man.setOnGround(true);
        man.getNavigation().stop();
        Path along = man.getNavigation().createPath(mid.offset(6, 3, 0), 0);
        SmokeTest.require(along != null && along.canReach(), "on the edge of the wall it doesn't see that it is up there already");
        clear(end, mid);
        fill(end, mid.offset(-HALF, 0, -HALF), mid.offset(HALF, 0, HALF), Blocks.END_STONE);
        fill(end, mid.offset(0, 1, -HALF - 1), mid.offset(1, 4, HALF + 1), Blocks.END_STONE);
        put(end, mid.offset(0, 1, 0), Blocks.LAVA);
        fill(end, mid.offset(0, 2, 0), mid.offset(1, 4, 0), Blocks.AIR);
        put(end, mid.offset(1, 1, 0), Blocks.LAVA);
        BlockPos from = mid.offset(-5, 1, 0), to = mid.offset(5, 1, 0);
        SmokeTest.require(!gets(man, from, to), "it walks through lava");
        fill(end, mid.offset(0, 1, 0), mid.offset(1, 1, 0), Blocks.AIR);
        SmokeTest.require(gets(man, from, to), "it doesn't see that the lava is gone");
    }

    private static void gap(ServerLevel end, BlockPos mid, EnderMan man) {
        clear(end, mid);
        fill(end, mid.offset(-HALF, 0, -HALF), mid.offset(-2, 0, HALF), Blocks.END_STONE);
        fill(end, mid.offset(2, 0, -HALF), mid.offset(HALF, 0, HALF), Blocks.END_STONE);
        BlockPos from = mid.offset(-6, 1, 0), to = mid.offset(6, 1, 0);
        SmokeTest.require(!gets(man, from, to), "it walks over a gap");
        long before = DeadEnds.remembered;
        SmokeTest.require(!gets(man, from, to) && DeadEnds.remembered == before + 1, "it searched again though nothing changed");
        fill(end, mid.offset(-1, 0, 5), mid.offset(1, 0, 5), Blocks.END_STONE);
        SmokeTest.require(gets(man, from, to), "it doesn't see the bridge that was just laid");
    }

    /** Heaps with single blocks changed in them: two Endermen, so that one goes by what the other found, against the game's own search. */
    private static void heaps(ServerLevel end, BlockPos mid, EnderMan man, EnderMan other) {
        RandomSource r = RandomSource.create(20261223);
        int no = 0, yes = 0, astray = 0;
        long before = DeadEnds.remembered + DeadEnds.shortened;
        for (int heap = 0; heap < 100; heap++) {
            clear(end, mid);
            fill(end, mid.offset(-HALF, 0, -HALF), mid.offset(HALF, 0, HALF), Blocks.END_STONE);
            for (int i = 0; i < 14; i++) {
                BlockPos at = mid.offset(r.nextInt(13) - 6, 1, r.nextInt(13) - 6);
                Block of = r.nextInt(5) == 0 ? Blocks.END_STONE_BRICK_SLAB : Blocks.END_STONE;
                fill(end, at, at.offset(r.nextInt(4), r.nextInt(6), r.nextInt(4)), of);
            }
            BlockPos foe = surface(end, mid.offset(r.nextInt(9) - 4, 0, r.nextInt(9) - 4));
            for (int ask = 0; ask < 120; ask++) {
                if (r.nextInt(25) == 0) {
                    BlockPos p = foe.offset(r.nextInt(7) - 3, r.nextInt(5) - 4, r.nextInt(7) - 3);
                    if (p.getY() > mid.getY()) put(end, p, switch (r.nextInt(5)) {
                        case 0, 1 -> Blocks.AIR;
                        case 2 -> Blocks.WATER;
                        default -> Blocks.END_STONE;
                    });
                }
                foe = surface(end, foe.offset(r.nextInt(3) - 1, 0, r.nextInt(3) - 1));
                BlockPos from = surface(end, mid.offset(r.nextInt(2 * HALF) - HALF, 0, r.nextInt(2 * HALF) - HALF));
                Path a = ask(ask % 2 == 0 ? man : other, from, foe);
                boolean told = a != null && a.canReach();
                DeadEnds.off = true;
                Path b = ask(man, from, foe);
                boolean is = b != null && b.canReach();
                DeadEnds.off = false;
                SmokeTest.require(told == is, "heap " + heap + ", ask " + ask + ": from " + from + " to " + foe + " it is told " + (told ? "there is a way" : "there is none") + ", and that is wrong");
                if (!is && a != null && b != null) {
                    double got = Math.sqrt(a.getEndNode().asBlockPos().distSqr(foe)), could = Math.sqrt(b.getEndNode().asBlockPos().distSqr(foe));
if (got > could + 1.01) astray++; // the others it goes by were in some pocket
                }
                if (is) yes++;
                else no++;
            }
        }
        long kept = DeadEnds.remembered + DeadEnds.shortened - before;
        EndOverhaul.LOGGER.info("SMOKE dead ends: {} ways and {} dead ends told right, {} searches spared, {} sent further off than need be", yes, no, kept, astray);
        SmokeTest.require(astray * 100 < no, astray + " of " + no + " are sent further off than need be");
        SmokeTest.require(no > 300 && yes > 300 && kept > 100, "the heaps tried too little: " + yes + " ways, " + no + " dead ends, " + kept + " spared");
    }

    private static BlockPos surface(ServerLevel end, BlockPos at) {
        BlockPos.MutableBlockPos p = at.mutable().setY(244);
        while (p.getY() > 231 && end.getBlockState(p.below()).isAir()) p.move(0, -1, 0);
        return p.immutable();
    }
}
