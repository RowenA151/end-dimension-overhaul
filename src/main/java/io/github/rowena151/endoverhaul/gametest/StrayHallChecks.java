package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialRun;
import io.github.rowena151.endoverhaul.registry.ModDeadLattice;
import io.github.rowena151.endoverhaul.registry.ModStray;
import io.github.rowena151.endoverhaul.stray.StrayDoorBlock;
import io.github.rowena151.endoverhaul.stray.StrayHalls;
import io.github.rowena151.endoverhaul.stray.StrayLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** A walk through a whole Strayed Hall with a player, shared by the game tests and the smoke test. */
public final class StrayHallChecks {
    private StrayHallChecks() {}

    static void require(boolean ok, String why) {
        if (!ok) throw new IllegalStateException(why);
    }

    /** Stands a player in a doorway, ticking, until it takes them somewhere else. */
    static void through(ServerPlayer p, ServerLevel level, BlockPos door) {
        require(level.getBlockState(door).is(ModStray.STRAY_DOOR.get()), "no doorway at " + door + " but " + level.getBlockState(door));
        p.teleportTo(level, door.getX() + 0.5, door.getY(), door.getZ() + 0.5, 0, 0);
        p.setPortalCooldown(0);
        for (int t = 0; t < 200 && p.level() == level && p.blockPosition().equals(door); t++) {
            level.getBlockState(door).entityInside(level, door, p);
            p.doTick();
        }
        require(p.level() != level || !p.blockPosition().equals(door), "the doorway at " + door + " took nobody");
    }

    /** From where the player stands now, every door of its room can be walked to without going through another. */
    private static void onFoot(ServerPlayer p, ServerLevel dl, BlockPos m, StrayLayout.Plan plan, int room) {
        BlockPos from = TourRoute.footing(dl, p.blockPosition(), 1);
        require(from != null, "no footing where room " + room + " is entered, " + p.blockPosition().toShortString());
        for (StrayLayout.Door d : plan.doors()) if (d.room() == room) {
            BlockPos to = m.offset(d.x(), d.y(), d.z());
            require(way(dl, from, to, INTO) != null, "room " + room + ": no way on foot from " + from.toShortString() + " to its door " + d.to() + " at " + to.toShortString() + ", nearest " + TourRoute.nearest);
        }
        StrayLayout.Kind kind = plan.rooms().get(room).kind();
        if (kind != StrayLayout.Kind.STORE && kind != StrayLayout.Kind.ARENA) return;
        int[] v = plan.vault(room);
        BlockPos vault = m.offset(v[0], v[1], v[2]);
        require(way(dl, from, vault, 2.4) != null, "room " + room + ": no way on foot from " + from.toShortString() + " to its vault at " + vault.toShortString() + ", nearest " + TourRoute.nearest);
    }

    /** How near {@link #way} must come to end in the spot itself: the eyes over its middle. */
    public static final double INTO = 1.2;

    /** The way on foot to a spot in a hall that touches no other doorway, or null. */
    public static java.util.List<net.minecraft.world.phys.Vec3> way(ServerLevel dl, BlockPos from, BlockPos to, double reach) {
        java.util.List<BlockPos> others = new java.util.ArrayList<>();
        for (BlockPos q : BlockPos.betweenClosed(from.offset(-40, -24, -40), from.offset(40, 24, 40)))
            if (dl.getBlockState(q).is(ModStray.STRAY_DOOR.get()) && q.distManhattan(to) > 4) others.add(q.immutable());
        others.removeIf(q -> !TourRoute.avoid.add(q));
        try {
            return TourRoute.find(dl, from, to, reach);
        } finally {
            others.forEach(TourRoute.avoid::remove);
        }
    }

    /** In by {@code door}, astray by a still door, back from a fall, into the side rooms, on to each arena, across it, a run begun there, and out. Returns the hall's index. */
    static int walk(ServerLevel from, BlockPos door, ServerPlayer p) {
        var server = from.getServer();
        ServerLevel dl = server.getLevel(ModDeadLattice.DEAD_LATTICE);
        require(dl != null, "no Dead Lattice dimension");
        through(p, from, door);
        require(p.level() == dl, "the doorway led to " + p.level().dimension().location());
        StrayHalls.Halls halls = StrayHalls.halls(server);
        int i = halls.indexAt(p.blockPosition());
        require(i >= 0, "no hall where the doorway led: " + p.blockPosition());
        BlockPos m = halls.middle(i);
        StrayLayout.Plan plan = halls.hall(i).plan();
        for (StrayLayout.Door d : plan.doors()) {
            BlockPos foot = m.offset(d.x(), d.y(), d.z());
            for (int up = 0; up < 3; up++)
                require(dl.getBlockState(foot.above(up)).is(ModStray.STRAY_DOOR.get()) && dl.getBlockState(foot.above(up)).getValue(StrayDoorBlock.DRAWS) == d.draws(),
                        "a doorway of the hall is wrong at " + foot.above(up) + ": " + dl.getBlockState(foot.above(up)));
        }
        stands(p, dl, m, plan, 0);
        for (int room = 0; room < plan.arena(); room++) {
            int r = room;
            onFoot(p, dl, m, plan, r);
            for (StrayLayout.Door d : plan.doors()) if (d.room() == r && d.to() == StrayLayout.To.BACK) {
                through(p, dl, m.offset(d.x(), d.y(), d.z()));
                stands(p, dl, m, plan, 0);
            }
            for (StrayLayout.Door d : plan.doors()) if (d.room() == r && d.to() == StrayLayout.To.ASIDE) {
                through(p, dl, m.offset(d.x(), d.y(), d.z()));
                stands(p, dl, m, plan, d.into());
                onFoot(p, dl, m, plan, d.into());
                int[] v = plan.vault(d.into());
                require(dl.getBlockEntity(m.offset(v[0], v[1], v[2])) instanceof io.github.rowena151.endoverhaul.block.CrackedVaultBlockEntity, "a side room has no vault");
                StrayLayout.Door back = plan.doors().stream().filter(o -> o.room() == d.into()).findFirst().orElseThrow();
                through(p, dl, m.offset(back.x(), back.y(), back.z()));
                before(p, m, d, "a side room's door");
            }
            StrayLayout.Door on = plan.doors().stream().filter(d -> d.room() == r && d.to() == StrayLayout.To.ON).findFirst().orElseThrow();
            through(p, dl, m.offset(on.x(), on.y(), on.z()));
            stands(p, dl, m, plan, room + 1);
        }
        for (int room = plan.arena(); room <= plan.lastArena(); room++) {
            int r = room;
            onFoot(p, dl, m, plan, r);
            StrayLayout.Door side = plan.doors().stream().filter(d -> d.room() == r && d.to() == StrayLayout.To.ACROSS).findFirst().orElseThrow();
            through(p, dl, m.offset(side.x(), side.y(), side.z()));
            before(p, m, plan.across(side), "the arena's side door");
            fight(p, dl, m, plan, room, halls.hall(i));
            if (room == plan.lastArena()) break;
            StrayLayout.Door on = plan.doors().stream().filter(d -> d.room() == r && d.to() == StrayLayout.To.ON).findFirst().orElseThrow();
            through(p, dl, m.offset(on.x(), on.y(), on.z()));
            stands(p, dl, m, plan, room + 1);
        }
        // a fall ends on the first platform
        p.teleportTo(dl, m.getX() + 60, StrayHalls.FLOOR - 20, m.getZ() + 0.5, 0, 0);
        require(!StrayHalls.caught(p), "a player was put back before they had fallen far");
        p.teleportTo(dl, m.getX() + 60, StrayHalls.FLOOR - 70, m.getZ() + 0.5, 0, 0);
        p.fallDistance = 60;
        require(StrayHalls.caught(p), "a falling player was not caught");
        stands(p, dl, m, plan, 0);
        require(p.fallDistance == 0, "a caught player still falls");
        // so does a glide past the hall's ground, but never up where the pockets are
        BlockPos off = java.util.stream.Stream.of(m.offset(-600, 0, 0), m.offset(600, 0, 0), m.offset(0, 0, -600), m.offset(0, 0, 900)).filter(q -> halls.indexAt(q) < 0).findFirst().orElseThrow();
        p.teleportTo(dl, off.getX(), 64, off.getZ() + 0.5, 0, 0);
        require(!StrayHalls.caught(p), "a player at the pockets' height was taken to a hall");
        p.teleportTo(dl, off.getX(), 20, off.getZ() + 0.5, 0, 0);
        require(StrayHalls.caught(p), "a player far off the hall fell on into the void");
        stands(p, dl, m, plan, 0);
        // out again, in front of the doorway
        for (StrayLayout.Door d : plan.doors()) if (d.to() == StrayLayout.To.OUT) {
            through(p, dl, m.offset(d.x(), d.y(), d.z()));
            require(p.level() == from && p.position().distanceTo(Vec3.atBottomCenterOf(door)) < 3.5, "the way out led to " + p.position() + " in " + p.level().dimension().location() + ", not by " + door);
            require(!from.getBlockState(p.blockPosition()).is(ModStray.STRAY_DOOR.get()), "the way out ends inside the doorway");
            int count = halls.count();
            // what was broken in it stays broken: a core that came back would pay again
            StrayLayout.Room a = plan.rooms().get(plan.arena());
            BlockPos core = m.offset(a.x(), a.y() + 1, a.z());
            var was = dl.getBlockState(core);
            var held = dl.getBlockEntity(core).saveWithoutMetadata(dl.registryAccess());
            dl.removeBlock(core, false);
            through(p, from, door);
            require(dl.getBlockState(core).isAir(), "the hall was built again round a broken core");
            dl.setBlockAndUpdate(core, was);
            dl.getBlockEntity(core).loadWithComponents(held, dl.registryAccess());
            require(halls.count() == count && halls.indexAt(p.blockPosition()) == i, "the same doorway opened another hall");
        }
        var saved = StrayHalls.Halls.load(halls.save(new net.minecraft.nbt.CompoundTag(), dl.registryAccess()), dl.registryAccess());
        require(saved.count() == halls.count() && saved.hall(i).equals(halls.hall(i)) && saved.hall(i).built(), "the hall was saved as " + saved.hall(i) + ", not " + halls.hall(i));
        return i;
    }

    /** A trial begun at an arena's core, and called off. */
    private static void fight(ServerPlayer p, ServerLevel dl, BlockPos m, StrayLayout.Plan plan, int room, StrayHalls.Hall hall) {
        StrayLayout.Room a = plan.rooms().get(room);
        BlockPos core = m.offset(a.x(), a.y() + 1, a.z());
        require(dl.getBlockEntity(core) instanceof TrialCoreBlockEntity, "no Trial Core at " + core);
        TrialCoreBlockEntity be = (TrialCoreBlockEntity) dl.getBlockEntity(core);
        int[] v = plan.vault(room);
        require(be.nearestVault(dl) != null && be.nearestVault(dl).getBlockPos().equals(m.offset(v[0], v[1], v[2])), "the arena has no vault of its own");
        p.teleportTo(dl, core.getX() + 2.5, core.getY(), core.getZ() + 0.5, 0, 0);
        require(be.tryStart(p, ItemStack.EMPTY), "the hall's core did not start");
        be.arriveNow(dl);
        String theme = be.theme();
        require(theme.contains("strayed_" + hall.skin().ground().replaceAll(".*/", "")), "the hall runs the theme " + theme);
        require(be.run().phase() == TrialRun.Phase.ACTIVE && !be.liveMobs().isEmpty(), "the hall's first wave brought nothing in");
        for (var e : be.liveMobs()) require(Math.abs(e.getY() - core.getY()) < 4, "a creature came in off the arena: " + e);
        be.liveMobs().forEach(net.minecraft.world.entity.Entity::discard);
        be.run().restore(TrialRun.Phase.IDLE, 0, 0, 0, 0, false, java.util.Set.of(), java.util.Map.of());
    }

    private static void before(ServerPlayer p, BlockPos m, StrayLayout.Door d, String what) {
        StrayLayout.Spot s = StrayLayout.Plan.before(d);
        require(p.position().distanceTo(new Vec3(m.getX() + s.x(), m.getY() + s.y(), m.getZ() + s.z())) < 1.5, what + " led to " + p.position());
    }

    private static void stands(ServerPlayer p, ServerLevel dl, BlockPos m, StrayLayout.Plan plan, int room) {
        StrayLayout.Spot s = plan.arrival(room);
        BlockPos at = p.blockPosition();
        require(p.level() == dl && p.position().distanceTo(new Vec3(m.getX() + s.x(), m.getY() + s.y(), m.getZ() + s.z())) < 1.5, "expected platform " + room + " but stood at " + p.position());
        require(dl.getBlockState(at.below()).isSolid() && dl.getBlockState(at).isAir() && dl.getBlockState(at.above()).isAir(), "no room to stand on platform " + room + " at " + at);
    }
}
