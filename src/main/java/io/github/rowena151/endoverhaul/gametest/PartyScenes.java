package io.github.rowena151.endoverhaul.gametest;

import static io.github.rowena151.endoverhaul.gametest.PartyTestSupport.*;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.dragon.ClusterFights;
import io.github.rowena151.endoverhaul.dragon.DragonArena;
import io.github.rowena151.endoverhaul.dungeon.TrialCoreBlockEntity;
import io.github.rowena151.endoverhaul.dungeon.TrialRun;
import io.github.rowena151.endoverhaul.entity.ThresholdKeeper;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.registry.ModItems;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonPiece;
import io.github.rowena151.endoverhaul.structure.KeeperDungeonStructure;
import io.github.rowena151.endoverhaul.structure.TrialHallsPiece;
import io.github.rowena151.endoverhaul.worldgen.WildDungeonSites;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What the three players of {@link PartyTest} do together. */
final class PartyScenes {
    private PartyScenes() {}

    private static final String A = NAMES.get(0), B = NAMES.get(1), C = NAMES.get(2);

    static void play(String scene) {
        if (!PartyTestSupport.wait(240, () -> NAMES.stream().allMatch(n -> p(n) != null))) throw new IllegalStateException("not everybody came: " + on(() -> server.getPlayerList().getPlayers().toString()));
        for (String n : NAMES) {
            gear(n);
            command("advancement grant " + n + " only minecraft:end/kill_dragon"); // or the sky's chain pulls them down
        }
        tellAll("idle");
        switch (scene) {
            case "join" -> join();
            case "trial" -> trial();
            case "keeper" -> keeper();
            case "dragon" -> dragon();
            case "away" -> away();
            case "mounts" -> PartyMeetings.mounts();
            case "knock" -> PartyMeetings.knock();
            case "first" -> PartyMeetings.first();
            case "relays" -> PartyMeetings.relays();
            case "gates" -> PartyMeetings.gates();
            case "home" -> PartyHome.home();
            case "guests" -> PartyHome.guests();
            case "wells" -> PartyWells.wells();
            case "ride" -> PartyWells.ride();
            default -> throw new IllegalArgumentException("no such scene: " + scene);
        }
        command("kill @e[type=item]");
    }

    /** Whether everybody's game stands where the server has them and shows the others. */
    private static boolean together() {
        for (String n : NAMES)
            for (String o : NAMES) {
                Vec3 s = seen(n, p(o));
                if (s == null || s.distanceTo(p(o).position()) > 1) return false;
            }
        return true;
    }

    private static void join() {
        BlockPos at = on(() -> {
            var lat = EndLattice.get(server);
            int e = lat.settings().endScale();
            var c = lat.cluster(0, 0);
            int x = c.centerX() * e + 40, z = c.centerZ() * e + 40;
            end.getChunk(x >> 4, z >> 4);
            return new BlockPos(x, io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z), z);
        });
        for (int i = 0; i < 3; i++) at(NAMES.get(i), end, spot(end, at, 3, i));
        until("three players stand together in the End and see each other", 60, PartyScenes::together, () -> view(A));
        leave(B, 3);
        until("one leaves", 10, () -> p(B) == null, () -> "");
        until("and comes back to the same place", 60, () -> p(B) != null && fresh(B) && together(), () -> view(B).get("me"));
    }

    // ---------------------------------------------------------------- a trial dungeon

    private static TrialCoreBlockEntity core(BlockPos at) {
        return (TrialCoreBlockEntity) end.getBlockEntity(at);
    }

    /** The core of the trial dungeon nearest the first domain. */
    private static BlockPos arena() {
        return on(() -> {
            var lat = EndLattice.get(server);
            double e = lat.settings().endScale();
            var c = lat.cluster(0, 0);
            for (var s : WildDungeonSites.near(lat, c.centerX() * e, c.centerZ() * e, 16_000))
                for (var room : TrialHallsPiece.in(end, s.chunkX(), s.chunkZ()))
                    if (room.core() != null) {
                        end.getChunk(room.core().getX() >> 4, room.core().getZ() >> 4);
                        if (end.getBlockEntity(room.core()) instanceof TrialCoreBlockEntity) return room.core();
                    }
            throw new IllegalStateException("no trial dungeon near");
        });
    }

    private static void trial() {
        BlockPos at = arena();
        for (int i = 0; i < 3; i++) at(NAMES.get(i), end, spot(end, at, 3, i));
        until("all three are in the arena", 60, PartyScenes::together, () -> view(C).get("me"));
        note("the core at {} on ground {}", at, on(() -> core(at).ground()));
        String key = at.getX() + "," + at.getY() + "," + at.getZ();
        tell(A, "click " + key.replace(',', ' '));
        if (!until("one player's click starts the run", 10, () -> core(at).run().phase() == TrialRun.Phase.ACTIVE, () -> core(at).run().phase())) return;
        until("everybody sees the core lit", 5, () -> NAMES.stream().allMatch(n -> "FIGHTING".equals(view(n).get("core@" + key))), () -> view(C).get("core@" + key));
        note("theme {}, first wave: {} creatures on their way", on(() -> core(at).theme()), on(() -> core(at).arrivals().size() + core(at).liveMobs().size()));
        int alone = on(() -> io.github.rowena151.endoverhaul.dungeon.DungeonThemes.byId(core(at).theme()).orElseThrow().waves().getFirst().stream()
                .mapToInt(s -> io.github.rowena151.endoverhaul.dungeon.ThemeTable.squadSize(s, io.github.rowena151.endoverhaul.config.DungeonConfig.mobFactor(), 1)).sum());
        check("a wave for three is bigger than for one", on(() -> core(at).arrivals().size() + core(at).liveMobs().size()) > alone, alone + " for one");
        tellAll("fight");
        boolean[] did = new boolean[3];
        Set<String> dead = new HashSet<>();
        int wave = -1, most = 0;
        long began = on(server::getTickCount);
        while (on(() -> core(at).run().phase() == TrialRun.Phase.ACTIVE) && on(server::getTickCount) - began < 20 * 420) {
            sleep(200);
            int w = on(() -> core(at).run().wave()), n = on(() -> core(at).liveMobs().size() + core(at).arrivals().size());
            if (w != wave) {
                wave = w;
                most = 0;
            }
            if (n > most) {
                most = n;
                note("wave {}: {} creatures", w + 1, n);
            }
            if (w == 0 && !did[0] && on(() -> core(at).run().fighters().contains(p(B).getUUID()))) {
                did[0] = true;
                run(() -> p(B).kill());
                dead.add(B);
                until("one who dies in the run is still in it", 3, () -> core(at).run().phase() == TrialRun.Phase.ACTIVE && core(at).run().fighters().contains(p(B).getUUID()), () -> core(at).run().fighters().size());
                until("and is back on their feet", 10, () -> p(B).isAlive(), () -> p(B).getHealth());
            }
            if (w == 1 && !did[1] && on(() -> core(at).run().fighters().contains(p(C).getUUID()))) {
                did[1] = true;
                UUID id = on(() -> p(C).getUUID());
                leave(C, 4);
                until("one leaves in the middle and the run goes on", 5, () -> p(C) == null && core(at).run().phase() == TrialRun.Phase.ACTIVE, () -> core(at).run().phase());
                until("they come back into the arena", 60, () -> p(C) != null && p(C).level() == end && p(C).blockPosition().closerThan(at, 24), () -> p(C) == null ? "away" : p(C).blockPosition());
                until("still a fighter in it", 3, () -> core(at).run().fighters().contains(id), () -> core(at).run().fighters().size());
                pause(2);
                tell(C, "fight");
            }
            // the dead come back into the arena as they would on foot, in their gear
            for (String who : NAMES)
                if (on(() -> p(who) != null && p(who).isAlive() && (p(who).level() != end || !p(who).blockPosition().closerThan(at, 24)))) {
                    dead.add(who);
                    gear(who);
                    at(who, end, spot(end, at, 4, NAMES.indexOf(who)));
                    pause(1);
                    tell(who, "fight");
                }
        }
        check("the group clears the trial", on(() -> core(at).run().phase() != TrialRun.Phase.ACTIVE && core(at).getBlockState().getValue(io.github.rowena151.endoverhaul.dungeon.TrialCoreBlock.STATE) == io.github.rowena151.endoverhaul.dungeon.TrialCoreBlock.CoreState.CLEARED), on(() -> core(at).run().wave() + 1) + " of " + on(() -> core(at).run().waves()) + ", died: " + dead);
        tellAll("idle");
        var vault = on(() -> core(at).nearestVault(end));
        if (vault == null) throw new IllegalStateException("no vault");
        BlockPos v = vault.getBlockPos();
        String vk = "vault@" + v.getX() + "," + v.getY() + "," + v.getZ();
        for (String n : NAMES) until("the vault owes " + n, 3, () -> vault.owes(p(n).getUUID()), () -> view(n).get(vk));
        for (String n : NAMES) {
            command("kill @e[type=item]");
            command("clear " + n);
            at(n, end, spot(end, v, 2, NAMES.indexOf(n)));
            for (String o : NAMES) if (!o.equals(n)) at(o, end, spot(end, at, 3, NAMES.indexOf(o)));
            pause(2);
            String looked = view(n).get(vk);
            tell(n, "click " + v.getX() + " " + v.getY() + " " + v.getZ());
            until("the vault pays " + n + " on their own click", 5, () -> !vault.owes(p(n).getUUID()), () -> looked + " then " + view(n).get(vk));
            pause(2);
            int loot = on(() -> end.getEntitiesOfClass(ItemEntity.class, new AABB(v).inflate(8)).size() + (int) p(n).getInventory().items.stream().filter(i -> !i.isEmpty()).count());
            check("with loot", loot > 0, loot);
            run(() -> check("and only once", !vault.open(p(n)), ""));
        }
        for (String n : NAMES) check(n + " rests from this dungeon now", on(() -> core(at).run().onCooldown(p(n).getUUID(), end.getGameTime())), "");
    }

    // ---------------------------------------------------------------- the Threshold Keeper

    private static boolean bar(String n) {
        return !view(n).getOrDefault("bars", "").isEmpty();
    }

    private static boolean music(String n) {
        return "true".equals(view(n).get("bossmusic"));
    }

    /** The nearest Keeper's hall, whole. */
    private static KeeperDungeonPiece hall() {
        return on(() -> {
            var holder = end.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getHolderOrThrow(KeeperDungeonStructure.KEY);
            for (var hit : io.github.rowena151.endoverhaul.command.LocateStructures.nearest(end, holder, new BlockPos(0, 64, 0), 3, 24000)) {
                var chunk = end.getChunk(hit.pos().getX() >> 4, hit.pos().getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS);
                var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), holder.value(), chunk);
                if (start == null || !start.isValid() || !(start.getPieces().get(0) instanceof KeeperDungeonPiece piece)) continue;
                var box = piece.getBoundingBox();
                for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) end.getChunk(cx, cz);
                return piece;
            }
            throw new IllegalStateException("no Keeper's hall near");
        });
    }

    private static void keeper() {
        KeeperDungeonPiece hall = hall();
        BlockPos post = hall.post();
        run(() -> p(C).setGameMode(net.minecraft.world.level.GameType.CREATIVE)); // looks on; the Keeper counts everybody else there as it wakes
        for (int i = 0; i < 3; i++) at(NAMES.get(i), end, spot(end, post, 7, i));
        until("all three are in the Keeper's hall", 60, PartyScenes::together, () -> view(C).get("me"));
        until("the Keeper is there", 10, () -> !keepers(post).isEmpty(), () -> keepers(post).size());
        ThresholdKeeper k = on(() -> keepers(post).getFirst());
        double alone = EndOverhaulConfig.keeperHealth();
        for (String n : NAMES) tell(n, "idle");
        tell(A, "hit " + on(k::getId));
        until("one who strikes it sees its bar and hears the fight", 30, () -> bar(A) && music(A), () -> view(A).get("bars"));
        check("the other two don't yet", !bar(B) && !bar(C), view(B).get("bars") + view(C).get("bars"));
        note("health {} for {} counted (alone {})", on(k::getMaxHealth), on(k::fightersCounted), alone);
        tell(B, "hit " + on(k::getId));
        until("the second who strikes it does too", 30, () -> bar(B) && music(B), () -> view(B).get("bars"));
        check("one looking on still doesn't", !bar(C) && !music(C), view(C).get("bars"));
        check("its health is for two", on(() -> k.fightersCounted() == 2 && k.getMaxHealth() > alone), on(k::getMaxHealth) + " for " + on(k::fightersCounted));
        // one dies: their bar goes until they strike again
        run(() -> p(B).kill());
        until("the bar goes from one who died", 12, () -> p(B).isAlive() && !bar(B), () -> view(B).get("bars"));
        gear(B);
        at(B, end, spot(end, post, 7, 1));
        pause(2);
        tell(B, "hit " + on(k::getId));
        until("and is back once they strike again", 30, () -> bar(B), () -> view(B).get("bars"));
        // one leaves the game
        leave(A, 4);
        until("the Keeper turns on the one still there", 15, () -> p(A) == null && k.getTarget() == p(B), () -> String.valueOf(k.getTarget()));
        until("the one who left comes back into the hall", 60, () -> p(A) != null && p(A).blockPosition().closerThan(post, 30), () -> p(A) == null ? "away" : p(A).blockPosition());
        pause(3);
        check("without a bar until they strike", !bar(A), view(A).get("bars"));
        gear(A);
        tell(A, "hit " + on(k::getId));
        until("then with it", 30, () -> bar(A), () -> view(A).get("bars"));
        long began = on(server::getTickCount);
        while (on(k::isAlive) && on(server::getTickCount) - began < 20 * 300) {
            sleep(250);
            for (String who : List.of(A, B))
                if (on(() -> p(who).isAlive() && !p(who).blockPosition().closerThan(post, 30))) {
                    note("{} died and comes back", who);
                    gear(who);
                    at(who, end, spot(end, post, 6, NAMES.indexOf(who)));
                    pause(0.5);
                    tell(who, "hit " + on(k::getId));
                }
            if (on(k::getHealth) < 30) for (String who : List.of(A, B)) command("effect give " + who + " resistance 20 4"); // both on their feet as it falls
        }
        check("two beat the Keeper", !on(k::isAlive), on(k::getHealth));
        until("the bars go with it", 10, () -> !bar(A) && !bar(B) && !music(A), () -> view(A).get("bars") + view(B).get("bars"));
        tellAll("idle");
        until("a key for each of the two, each their own", 15, () -> count2(A) == 1 && count2(B) == 1 || keys(post).size() + count2(A) + count2(B) == 2, () -> keys(post).size() + " lying, " + count2(A) + " and " + count2(B) + " taken");
        for (ItemEntity i : on(() -> keys(post))) for (String n : List.of(A, B)) if (on(() -> p(n).getUUID().equals(owner(i)))) at(n, end, on(i::position));
        pause(3);
        check("both hold one", count(A, ModItems.TRIAL_KEY.get()) == 1 && count(B, ModItems.TRIAL_KEY.get()) == 1, count(A, ModItems.TRIAL_KEY.get()) + " " + count(B, ModItems.TRIAL_KEY.get()));
        BlockPos v = on(() -> BlockPos.betweenClosedStream(post.offset(-20, -4, -20), post.offset(20, 8, 20)).filter(q -> end.getBlockState(q).is(io.github.rowena151.endoverhaul.registry.ModEnchanting.RUIN_VAULT.get()))
                .map(BlockPos::immutable).findFirst().orElseThrow());
        for (String n : List.of(A, B)) {
            at(n, end, spot(end, v, 2, NAMES.indexOf(n)));
            run(() -> {
                int slot = p(n).getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(ModItems.TRIAL_KEY.get()));
                if (slot >= 0) {
                    var held = p(n).getInventory().removeItemNoUpdate(slot);
                    p(n).getInventory().clearContent();
                    p(n).getInventory().setItem(0, held);
                }
            });
            tell(n, "slot 0");
            pause(3);
            command("kill @e[type=item]");
            tell(n, "click " + v.getX() + " " + v.getY() + " " + v.getZ());
            until("the hall's vault opens for " + n, 10, () -> count2(n) == 0 && !end.getEntitiesOfClass(ItemEntity.class, new AABB(v).inflate(6)).isEmpty(), () -> count2(n) + " keys left");
            pause(12);
            boolean gate = on(() -> end.getEntitiesOfClass(ItemEntity.class, new AABB(v).inflate(10)).stream().anyMatch(i -> i.getItem().is(ModItems.RIFT_GATE.get()))
                    || p(n).getInventory().countItem(ModItems.RIFT_GATE.get()) > 0);
            check("with a Rift Gate for one who fought it", gate, on(() -> end.getEntitiesOfClass(ItemEntity.class, new AABB(v).inflate(10)).stream().map(i -> i.getItem().toString()).toList()));
        }
    }

    private static int count2(String n) {
        return p(n).getInventory().countItem(ModItems.TRIAL_KEY.get());
    }

    private static UUID owner(ItemEntity i) {
        var t = i.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        return t.hasUUID("Owner") ? t.getUUID("Owner") : null;
    }

    private static List<ItemEntity> keys(BlockPos post) {
        return end.getEntitiesOfClass(ItemEntity.class, new AABB(post).inflate(24), i -> i.getItem().is(ModItems.TRIAL_KEY.get()));
    }

    private static List<ThresholdKeeper> keepers(BlockPos post) {
        return end.getEntitiesOfClass(ThresholdKeeper.class, new AABB(post).inflate(24), Entity::isAlive);
    }

    // ---------------------------------------------------------------- everybody gone

    /** All three leave at once and come back about {@code seconds} later. */
    private static void allLeave(double seconds) {
        for (String n : NAMES) leave(n, seconds);
        until("everybody leaves at once", 10, () -> server.getPlayerList().getPlayerCount() == 0, () -> server.getPlayerList().getPlayerCount());
        until("and comes back", seconds + 60, () -> NAMES.stream().allMatch(n -> p(n) != null), () -> server.getPlayerList().getPlayerCount());
        pause(3);
    }

    private static void away() {
        BlockPos at = arena();
        for (int i = 0; i < 3; i++) at(NAMES.get(i), end, spot(end, at, 3, i));
        pause(3);
        for (String n : NAMES) command("effect give " + n + " resistance 1000 4");
        tell(A, "click " + at.getX() + " " + at.getY() + " " + at.getZ());
        until("a trial runs", 15, () -> core(at).run().phase() == TrialRun.Phase.ACTIVE && !core(at).liveMobs().isEmpty(), () -> core(at).run().phase());
        allLeave(4);
        until("back in a moment, the trial still runs", 5, () -> core(at).run().phase() == TrialRun.Phase.ACTIVE && core(at).liveMobs().size() + core(at).arrivals().size() > 0, () -> core(at).run().phase() + " with " + core(at).liveMobs().size());
        until("the one who began it is still in it", 3, () -> core(at).run().fighters().contains(p(A).getUUID()), () -> core(at).run().fighters().size());
        PartyMeetings.deck(8, net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState()); // on a floor: a player whose game still loads the land hangs in the air, and is kicked for it
        for (String n : NAMES) at(n, PartyMeetings.over(), PartyMeetings.deckAt(0, 0));
        pause(io.github.rowena151.endoverhaul.config.DungeonConfig.abandonTicks() / 20.0 + 5);
        for (int i = 0; i < 3; i++) at(NAMES.get(i), end, spot(end, at, 3, i));
        pause(3);
        check("gone for longer, it has waited for them with its creatures (its time limit still runs) or is over with none left",
                on(() -> (core(at).run().phase() == TrialRun.Phase.ACTIVE) == (core(at).liveMobs().size() + core(at).arrivals().size() > 0)), on(() -> core(at).run().phase() + " with " + core(at).liveMobs().size()));
        check("and none strays", on(() -> end.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(at).inflate(40), TrialCoreBlockEntity::strayCreature).isEmpty()), "");

        KeeperDungeonPiece hall = hall();
        BlockPos post = hall.post();
        for (int i = 0; i < 3; i++) at(NAMES.get(i), end, spot(end, post, 7, i));
        until("the Keeper is there", 30, () -> !keepers(post).isEmpty(), () -> keepers(post).size());
        ThresholdKeeper k = on(() -> keepers(post).getFirst());
        for (String n : NAMES) tell(n, "hit " + on(k::getId));
        until("three strike the Keeper", 40, () -> k.contributors().size() == 3, () -> k.contributors().size());
        UUID id = on(k::getUUID);
        allLeave(6);
        ThresholdKeeper again = on(() -> keepers(post).stream().filter(x -> x.getUUID().equals(id)).findFirst().orElse(null));
        check("the same Keeper waits, and only one", again != null && on(() -> keepers(post).size()) == 1, on(() -> keepers(post).size()));
        if (again == null) return;
        for (String n : NAMES) tell(n, "hit " + on(again::getId));
        until("then all three do", 40, () -> bar(A) && bar(B) && bar(C), () -> view(A).get("bars") + view(B).get("bars") + view(C).get("bars"));
        check("its health is for three, not six", on(again::fightersCounted) == 3, on(again::fightersCounted) + " counted, " + on(again::getMaxHealth));
        tellAll("idle");
    }

    // ---------------------------------------------------------------- the dragon

    private static void dragon() {
        var lat = EndLattice.get(server);
        var c = lat.cluster(0, 0);
        int[] perch = DragonArena.perch(c, lat.settings().endScale(), EndOverhaulConfig.perchOffset());
        BlockPos ground = on(() -> {
            BlockPos best = null;
            double least = 1e9;
            for (int k = 0; k < 36; k++) {
                int x = perch[0] + (int) (Math.cos(k * Math.PI / 18) * 40), z = perch[1] + (int) (Math.sin(k * Math.PI / 18) * 40);
                end.getChunk(x >> 4, z >> 4);
                int y = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
                double rough = y < 40 ? 1e6 : 0;
                for (int d = -8; d <= 8; d += 4) rough += Math.abs(io.github.rowena151.endoverhaul.skylayer.SkyGround.height(end, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x + d, z + d) - y);
                if (rough < least) {
                    least = rough;
                    best = new BlockPos(x, y, z);
                }
            }
            return best;
        });
        for (String n : NAMES) command("advancement revoke " + n + " only minecraft:end/kill_dragon");
        for (int i = 0; i < 3; i++) at(NAMES.get(i), end, spot(end, ground, 4, i));
        until("all three are by the Eyrie", 90, PartyScenes::together, () -> view(C).get("me"));
        until("the dragon is there", 120, () -> ClusterFights.find(end, c.cell()) != null, () -> "");
        ClusterDragon d = on(() -> ClusterFights.find(end, c.cell()));
        until("and everybody sees it", 60, () -> NAMES.stream().allMatch(n -> seen(n, d) != null), () -> d.position());
        for (String n : NAMES) command("effect give " + n + " resistance 1000 4");
        float whole = on(d::getMaxHealth);
        tell(A, "shoot");
        until("one who shoots it sees its bar and hears the fight", 90, () -> bar(A) && music(A), () -> view(A).get("bars") + " dragon " + d.position() + " health " + d.getHealth());
        check("the others don't", !bar(B) && !bar(C), view(B).get("bars") + view(C).get("bars"));
        tell(B, "shoot");
        until("the second who shoots it does too", 90, () -> bar(B) && music(B), () -> view(B).get("bars"));
        check("one looking on still doesn't", !bar(C) && !music(C), view(C).get("bars"));
        check("its health is for two", on(() -> d.fightSize() == 2 && d.getMaxHealth() > whole), on(d::getMaxHealth) + ", alone " + whole);
        leave(B, 4);
        until("one leaves in the middle and it fights on", 10, () -> p(B) == null && d.isAlive() && bar(A), () -> d.getHealth());
        until("they come back to the fight", 60, () -> p(B) != null && p(B).level() == end, () -> p(B) == null ? "away" : p(B).blockPosition());
        pause(3);
        check("without a bar until they strike", !bar(B), view(B).get("bars"));
        tell(B, "shoot");
        until("then with it", 90, () -> bar(B), () -> view(B).get("bars"));
        check("its health is still for two", on(() -> d.fightSize() == 2), on(d::fightSize));
        run(() -> p(A).kill());
        until("the bar goes from one who died", 12, () -> p(A).isAlive() && !bar(A), () -> view(A).get("bars"));
        gear(A);
        at(A, end, spot(end, ground, 4, 0));
        command("effect give " + A + " resistance 1000 4");
        pause(4);
        tell(A, "shoot");
        until("and is back once they strike again", 90, () -> bar(A), () -> view(A).get("bars"));
        run(() -> d.setHealth(3));
        until("the group kills it", 120, () -> d.isDeadOrDying() || d.isRemoved(), () -> d.getHealth());
        tellAll("idle");
        UUID slayer = on(d::slayer);
        for (String n : List.of(A, B)) check(n + " freed the End", on(() -> done(n)), slayer);
        check("one who only looked on did not", !on(() -> done(C)), "");
        until("its body goes and the bars with it", 40, () -> d.isRemoved() && !bar(A) && !bar(B), () -> view(A).get("bars"));
        pause(3);
        BlockPos nest = on(d::getFightOrigin);
        note("rewards for {}: {}", on(d::rewardFighters), on(() -> end.getEntitiesOfClass(ItemEntity.class, new AABB(nest).inflate(30, 40, 30)).stream().map(i -> i.getItem().toString()).toList()));
        var heart = on(() -> BlockPos.betweenClosedStream(nest.offset(-6, -12, -6), nest.offset(6, 12, 6)).filter(q -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(end.getBlockState(q).getBlock()).getPath().contains("heart")).map(BlockPos::immutable).toList());
        note("hearts at {} for {}", heart, slayer);
        int bound = on(() -> io.github.rowena151.endoverhaul.dragon.ClusterFights.lightAllLinks(server, c));
        check("its death had lit every link it held", bound == 0, bound + " still held");
    }

    private static boolean done(String n) {
        var a = server.getAdvancements().get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("end/kill_dragon"));
        return p(n).getAdvancements().getOrStartProgress(a).isDone();
    }
}
