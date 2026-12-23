package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.client.PlayTour.Bot;
import io.github.rowena151.endoverhaul.command.LocateStructures;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.fray.Feuds;
import io.github.rowena151.endoverhaul.gametest.TourRoute;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.onlooker.CrystalBeds;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModRift;
import io.github.rowena151.endoverhaul.rift.RiftExtraGates;
import io.github.rowena151.endoverhaul.rift.RiftExtras;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.skylayer.SkyWays;
import io.github.rowena151.endoverhaul.terrain.CaveSites;
import io.github.rowena151.endoverhaul.structure.EnderRelayPiece;
import io.github.rowena151.endoverhaul.structure.WaypostPiece;
import io.github.rowena151.endoverhaul.structure.WaypostStructure;
import io.github.rowena151.endoverhaul.under.MothLead;
import io.github.rowena151.endoverhaul.under.UnderBiomes;
import io.github.rowena151.endoverhaul.worldgen.CaveBiomeDensity;
import io.github.rowena151.endoverhaul.worldgen.WaypostSites;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only: {@link PlayTour} scenes of places met on foot: Ender Relay shrines, the tall kelp climbed, a Wyrm Cradle's ridges walked from
 * nest to nest, Chorus Moths followed out of their hollow, Wayposts from the walk outside up to the lantern, a well's crystal bed robbed
 * under its Onlookers, and creatures quarrelling where a player stands by. In every scene a quarrel that breaks out near the bot is
 * written down as a FEUD line.
 */
final class PlayTreks {
    private PlayTreks() {}

    /** mothlead: 1 waiting for the moths in the hollow, 2 its niche shown, 3 following over the land. */
    private static int stage;
    private static long since;
    private static CaveSites.Site hollow;
    private static Vec3 led;
    /** The quarrels going on about the bot: who, and what was last said of it. */
    private static final Map<Integer, String> feuds = new HashMap<>();
    /** quarrels: how many pairs have been set down, and the two of the last. */
    private static int pairs;
    private static final List<Mob> set = new ArrayList<>();
    /** wellbed: the bed it robs, the levels it had and what the eyes were at when last written down. */
    private static CrystalBeds.Bed bed;
    private static int levels;
    private static String doing;

    static void reset() {
        stage = pairs = 0;
        bed = null;
        levels = -1;
        gate = null;
        hollow = null;
        led = null;
        feuds.clear();
        set.clear();
    }

    static void scene(VisualPassTour.Sink sink, String scene, String name, int[] perch) {
        String torch = "item replace entity @s weapon.offhand with torch 16";
        switch (name) {
            case "relays" -> PlayTour.scene(sink, scene, PlayTreks::relays, 4800, Bot.TREK, "item replace entity @s hotbar.3 with ender_pearl 16");
            case "kelpclimb" -> PlayTour.scene(sink, scene, PlayTreks::kelp, 3600, Bot.TREK);
            case "cradleway" -> PlayTour.scene(sink, scene, () -> ways(perch), 4800, Bot.TREK);
            case "wayposts" -> PlayTour.scene(sink, scene, PlayTreks::wayposts, 4800, Bot.TREK);
            case "waystones" -> PlayTour.scene(sink, scene, PlayTreks::waystones, 4800, Bot.TREK, "item replace entity @s hotbar.3 with ender_pearl 16");
            case "wellbed" -> PlayTour.scene(sink, scene, PlayTreks::bed, 2400, Bot.TREK, "item replace entity @s hotbar.0 with diamond_pickaxe", "xp set @s 30 levels");
            case "mothlead" -> PlayTour.scene(sink, scene, PlayTreks::moths, 5200, Bot.STAND, torch);
            default -> PlayTour.scene(sink, scene, PlayTreks::quarrels, 5200, Bot.STAND);
        }
    }

    private static ServerPlayer player() {
        return PlayTour.player();
    }

    // ---- the places ----

    /** The nearest eight shrines, each from open ground some way off to its urn or its Relay. */
    private static void relays() {
        var end = PlayTour.end;
        var holder = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(EndOverhaul.id("ender_relay")).orElseThrow();
        boolean first = true;
        for (var hit : LocateStructures.nearest(end, holder, new BlockPos(1500, 64, 1500), 8, 16000)) {
            var chunk = end.getChunk(hit.pos().getX() >> 4, hit.pos().getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
            var start = end.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), holder.value(), chunk);
            if (start == null || !start.isValid() || !(start.getPieces().get(0) instanceof EnderRelayPiece piece)) continue;
            Runnable go = () -> relay(piece);
            if (first) go.run();
            else PlayPlaces.then.add(go);
            first = false;
        }
    }

    private static void relay(EnderRelayPiece piece) {
        var end = PlayTour.end;
        BlockPos mid = piece.middle();
        PlayPlaces.load(mid.getX(), mid.getZ(), 4);
        PlayTour.note("SHRINE", List.of("claw", "needle", "fallen").get(piece.form()) + " at " + mid.toShortString() + ", faces " + piece.facing());
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(-8, -2, -8), mid.offset(8, 5, 8)))
            if (end.getBlockState(p).is(ModEndStone.FIRST_URN.get())) PlayTour.sights.add(p.immutable());
        PlayTour.sights.add(mid);
        for (int k = 0; k < 16; k++) { // the way in faces one side: come from any
            double a = k * Math.PI * 5 / 8;
            int x = mid.getX() + (int) (Math.cos(a) * 18), z = mid.getZ() + (int) (Math.sin(a) * 18), y = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos from = y < 20 ? null : TourRoute.footing(end, new BlockPos(x, y, z), 2);
            if (from == null || TourRoute.find(end, from, mid, 4) == null) continue;
            PlayPlaces.put(from, 1);
            return;
        }
        PlayTour.note("SHRINE", "NO WAY to it on foot from any side");
        PlayPlaces.put(mid, 8);
    }

    /** The nearest Waypost of each ending, from the lower walk outside to its urns and up its stair to the anchor under the lantern. */
    private static void wayposts() {
        var end = PlayTour.end;
        var holder = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(WaypostStructure.KEY).orElseThrow();
        Map<Integer, WaypostPiece> each = new java.util.TreeMap<>();
        for (var site : WaypostSites.near(EndLattice.get(end.getServer()), 1500, 1500, 14000)) {
            var chunk = end.getChunk(site.chunkX(), site.chunkZ(), ChunkStatus.STRUCTURE_STARTS);
            var start = end.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), holder.value(), chunk);
            if (start != null && start.isValid() && start.getPieces().get(0) instanceof WaypostPiece piece) each.putIfAbsent(piece.form(), piece);
        }
        PlayTour.note("WAYPOST", "endings within reach " + each.keySet());
        boolean first = true;
        for (WaypostPiece piece : each.values()) {
            if (first) waypost(piece);
            else PlayPlaces.then.add(() -> waypost(piece));
            first = false;
        }
    }

    private static void waypost(WaypostPiece piece) {
        var end = PlayTour.end;
        BlockPos at = piece.origin(), top = piece.anchorPos();
        PlayPlaces.load(at.getX(), at.getZ(), 5);
        PlayTour.note("WAYPOST", List.of("lit", "dark", "unfinished").get(piece.form()) + " at " + at.toShortString() + ", anchor " + top.toShortString());
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-7, -3, -7), at.offset(7, 6, 7)))
            if (end.getBlockState(p).is(ModEndStone.FIRST_URN.get())) PlayTour.sights.add(p.immutable());
        PlayTour.sights.add(top);
        for (int off = 26; off >= 8; off -= 3) // the walks are narrow: whichever way one comes along them
            for (int k = 0; k < 24; k++) {
                double a = k * Math.PI / 12;
                BlockPos from = TourRoute.footing(end, at.offset((int) (Math.cos(a) * off), 1, (int) (Math.sin(a) * off)), 2, 6);
                if (from == null || TourRoute.find(end, from, top, 3) == null) continue;
                PlayTour.note("WAYPOST", "on foot from " + off + " blocks off");
                PlayPlaces.put(from, 1);
                return;
            }
        PlayTour.note("WAYPOST", "NO WAY up to the anchor on foot from outside");
        PlayPlaces.put(at, 6);
    }

    /** Up to each waystone of the first two satellites from open ground, and through its gate by a pearl thrown by hand. */
    private static void waystones() {
        var end = PlayTour.end;
        var l = EndLattice.get(end.getServer());
        boolean first = true;
        for (var s : l.cluster(0, 0).satellites().stream().limit(2).toList())
            for (var x : RiftExtraGates.plan(l, s)) {
                Runnable go = () -> waystone(x);
                if (first) go.run();
                else PlayPlaces.then.add(go);
                first = false;
            }
    }

    private static void waystone(RiftExtras.Extra x) {
        var end = PlayTour.end;
        PlayPlaces.load(x.nearX(), x.nearZ(), 4);
        BlockPos at = null;
        for (int y = end.getMaxBuildHeight() - 1; y > end.getMinBuildHeight() && at == null; y--) {
            BlockPos q = new BlockPos(x.nearX(), y, x.nearZ());
            if (end.getBlockState(q).is(ModRift.RIFT_GATE.get())) at = q;
        }
        PlayTour.note("WAYSTONE", x.ref() + " " + x.kind() + " at " + at + ", far half planned " + (int) Math.hypot(x.farX() - x.nearX(), x.farZ() - x.nearZ()) + " blocks off");
        if (at == null) return;
        PlayTour.sights.add(at);
        for (int off = 18; off >= 6; off -= 4)
            for (int k = 0; k < 16; k++) {
                double a = k * Math.PI / 8;
                int px = at.getX() + (int) (Math.cos(a) * off), pz = at.getZ() + (int) (Math.sin(a) * off);
                BlockPos from = TourRoute.footing(end, new BlockPos(px, SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, px, pz), pz), 2);
                if (from == null || Math.abs(from.getY() - at.getY()) > 12 || TourRoute.find(end, from, at, 4) == null) continue;
                PlayPlaces.put(from, 1);
                return;
            }
        PlayTour.note("WAYSTONE", "NO WAY to it on foot");
        PlayPlaces.put(at, 6);
    }

    /** The gate a pearl is being thrown into, for how many ticks, and where from. */
    private static volatile BlockPos gate;
    private static int thrown;
    private static Vec3 threwFrom;

    static void pitch(BlockPos at) {
        gate = at;
        thrown = 0;
    }

    /** Whether a pearl is still to land. */
    static boolean pitching() {
        return gate != null;
    }

    /** One client tick of it: takes aim, throws, waits, and says where it stands then. False when there is none to throw. */
    static boolean pitching(Minecraft mc, LocalPlayer me) {
        BlockPos at = gate;
        if (at == null) return false;
        if (++thrown < 25) {
            me.getInventory().selected = 3;
            threwFrom = me.position();
            PlayTour.look(me, Vec3.atCenterOf(at), 0.5F);
        } else if (thrown == 25) PlayTour.note("PEARL", mc.gameMode.useItem(me, InteractionHand.MAIN_HAND).toString());
        else if (thrown == 140) {
            PlayTour.note("PEARL", String.format("%.0f blocks from there, at %s in %s, health %.0f", me.position().distanceTo(threwFrom), me.blockPosition().toShortString(),
                    me.level().getBiome(me.blockPosition()).getRegisteredName(), me.getHealth()));
            gate = null;
        }
        return true;
    }

    /** By the nearest well with a crystal bed, thirty levels in the bar: three of its stones mined under the eyes that made them. */
    private static void bed() {
        var end = PlayTour.end;
        var holder = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(EndOverhaul.id("first_well")).orElseThrow();
        for (var hit : LocateStructures.nearest(end, holder, new BlockPos(1500, 64, 1500), 6, 16000)) {
            PlayPlaces.load(hit.pos().getX(), hit.pos().getZ(), 4);
            var chunk = end.getChunk(hit.pos().getX() >> 4, hit.pos().getZ() >> 4);
            var start = end.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), holder.value(), chunk);
            if (start == null || !start.isValid()) continue;
            var box = start.getBoundingBox();
            BlockPos heart = null;
            for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()))
                if (end.getBlockState(p).is(ModFirst.WELL_HEART.get())) heart = p.immutable();
            if (heart != null) { // the smoke test that made the world laid this bed out, and took its eyes away again
                var old = CrystalBeds.get(end).bed(heart);
                old.centre = null;
                old.stones.clear();
                old.eyes.clear();
            }
            if (heart == null || !CrystalBeds.found(end, heart)) {
                PlayTour.note("BED", "no room for one by the well at " + hit.pos().toShortString());
                continue;
            }
            bed = CrystalBeds.get(end).bed(heart);
            List<BlockPos> stones = bed.stones.stream().sorted(java.util.Comparator.comparingDouble(s -> s.distSqr(bed.centre))).limit(3).toList();
            PlayTour.note("BED", bed.stones.size() + " stones at " + bed.centre.toShortString() + ", well at " + heart.toShortString());
            for (int k = 0; k < 16; k++) {
                double a = k * Math.PI * 5 / 8;
                BlockPos from = TourRoute.footing(end, bed.centre.offset((int) (Math.cos(a) * 14), 1, (int) (Math.sin(a) * 14)), 2, 5);
                if (from == null || TourRoute.find(end, from, stones.get(0), 4) == null) continue;
                PlayTour.sights.addAll(stones);
                PlayTour.breaks.addAll(stones);
                PlayPlaces.put(from, 1);
                return;
            }
            PlayTour.note("BED", "no way to it on foot");
        }
    }

    /** What the eyes do and what the bar holds, as it changes. */
    private static void watched(ServerPlayer p) {
        var eyes = bed.live(PlayTour.end);
        String now = eyes.stream().map(o -> List.of("idle", "watching", "warning", "drawing", "paying", "shadowing", "AIMING", "BEAM").get(o.state()) + (o.feeding() ? " feeding" : "")).toList().toString();
        if (p.experienceLevel == levels && now.equals(doing)) return;
        levels = p.experienceLevel;
        doing = now;
        PlayTour.note("BED", String.format("eyes %s; %d levels, health %.0f, %d stones", now, levels, p.getHealth(), bed.stones.size()));
    }

    /** Up the climbing tendril of up to four tall kelps in a grove, to their crowns, and down again. */
    private static void kelp() {
        var end = PlayTour.end;
        PlayTour.biome("void_kelp_forest");
        BlockPos at = player().blockPosition();
        List<BlockPos> tops = new ArrayList<>();
        int stalks = 0;
        for (int x = -56; x <= 56; x++)
            for (int z = -56; z <= 56; z++) {
                int y = SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX() + x, at.getZ() + z) - 1, long_ = 0;
                BlockPos top = null;
                // the longest run of tendril in the column
                for (int d = 0, run = 0; d < 34; d++) {
                    BlockPos p = new BlockPos(at.getX() + x, y - d, at.getZ() + z);
                    run = TourRoute.climbs(end, p) ? run + 1 : 0;
                    if (run > long_) {
                        long_ = run;
                        top = p.above(run - 1);
                    }
                }
                if (long_ < 9) continue;
                boolean ground = false; // the ones under the land's edge reach none
                for (int d = 0; d < 4; d++) ground |= end.getBlockState(top.below(long_ + d)).isSolid();
                if (!ground) continue;
                stalks++;
                BlockPos head = top;
                if (tops.stream().allMatch(t -> Math.hypot(t.getX() - head.getX(), t.getZ() - head.getZ()) > 10)) tops.add(head);
            }
        PlayTour.note("KELP", stalks + " long tendrils within 56, " + tops.size() + " kelps apart");
        tops.sort(java.util.Comparator.comparingDouble(t -> t.distSqr(at)));
        PlayTour.sights.addAll(tops.subList(0, Math.min(4, tops.size())));
        PlayPlaces.put(at, 6);
    }

    /** Along the ridges between a Wyrm Cradle's nests, one after another. */
    private static void ways(int[] perch) {
        var l = EndLattice.get(PlayTour.end.getServer());
        var p = SkyConfig.layout();
        List<SkyWays.Way> all = new ArrayList<>();
        for (int i = -40; i <= 40; i++) for (int j = -40; j <= 40; j++) all.addAll(SkyWays.from(l, p, i, j));
        all.sort(java.util.Comparator.comparingDouble(w -> Math.hypot(w.path().get(0).x() - perch[0], w.path().get(0).z() - perch[1])));
        PlayTour.note("RIDGE", all.size() + " within reach");
        for (int k = 1; k < Math.min(3, all.size()); k++) {
            var w = all.get(k);
            PlayPlaces.then.add(() -> way(w));
        }
        if (!all.isEmpty()) way(all.get(0));
    }

    private static void way(SkyWays.Way w) {
        var path = w.path();
        var a = path.get(0);
        var b = path.get(path.size() - 1);
        PlayTour.note("RIDGE", String.format("%.0f long, from %.0f %.0f %.0f to %.0f %.0f %.0f", Math.hypot(b.x() - a.x(), b.z() - a.z()), a.x(), a.y(), a.z(), b.x(), b.y(), b.z()));
        for (int i = 0; i < path.size(); i += 12) PlayPlaces.load(path.get(i).x(), path.get(i).z(), 2);
        PlayPlaces.level = 3;
        BlockPos last = null;
        for (var s : path) {
            BlockPos at = BlockPos.containing(s.x(), s.y() + 1, s.z());
            if (s.gap() || last != null && last.distSqr(at) < 22 * 22 && s != b) continue;
            BlockPos foot = TourRoute.footing(PlayTour.end, at, 2, 4);
            if (foot == null) continue;
            if (last != null) PlayTour.sights.add(foot);
            last = at;
        }
        PlayPlaces.put(BlockPos.containing(a.x(), a.y() + 1, a.z()), 4);
    }

    /** On the floor of the nearest Lantern Hollow with its niche still sealed, a torch in the off hand. */
    private static void moths() {
        CaveSites sites = CaveBiomeDensity.sites(EndLattice.get(PlayTour.end.getServer()));
        int kind = CaveBiomeDensity.kindIndex(sites, UnderBiomes.LANTERN_HOLLOW);
        hollow = sites.nearest(kind, 1500, 1500, 16000);
        if (hollow == null) return;
        PlayPlaces.load(hollow.x(), hollow.z(), 8);
        PlayTour.note("MOTHS", "hollow at " + hollow.x() + " " + hollow.floor() + " " + hollow.z() + ", niche " + MothLead.niche(PlayTour.end, hollow));
        PlayPlaces.put(new BlockPos(hollow.x(), hollow.floor() + 2, hollow.z()), 8);
        stage = 1;
        since = PlayTour.end.getGameTime();
    }

    private static final List<List<EntityType<?>>> PAIRS = Feuds.rows().stream().map(r -> List.<EntityType<?>>of(r.who(), r.whom())).toList();

    /** On open land with nothing else about: each pair that can't stand each other in turn, first watched, then the winner struck. */
    private static void quarrels() {
        PlayTour.biome("end_wastes");
        PlayTour.home = player().position();
        since = PlayTour.end.getGameTime() + 180;
        stage = 9;
    }

    // ---- the server's side ----

    static void serverTick(ServerPlayer p) {
        if (PlayTour.bot == Bot.OFF || p == null || p.level() != PlayTour.end) return;
        long now = PlayTour.end.getGameTime();
        if (now % 10 == 0) feuds(p);
        if (bed != null) watched(p);
        if (stage == 9) pair(p, now);
        else if (stage > 0) follow(p, now);
    }

    private static void feuds(ServerPlayer p) {
        for (Mob m : PlayTour.end.getEntitiesOfClass(Mob.class, AABB.ofSize(p.position(), 96, 64, 96))) {
            boolean on = Feuds.feuding(m);
            String was = feuds.get(m.getId());
            if (on && was == null) {
                feuds.put(m.getId(), "");
                PlayTour.note("FEUD", String.format("%s begins, health %.0f, %.0f from the bot", m.getType().toShortString(), m.getHealth(), m.distanceTo(p)));
            } else if (!on && was != null) {
                feuds.remove(m.getId());
                PlayTour.note("FEUD", String.format("%s done, health %.0f of %.0f%s", m.getType().toShortString(), m.getHealth(), m.getMaxHealth(), m.getTarget() == null ? "" : ", now after " + m.getTarget().getType().toShortString()));
            }
        }
    }

    private static void pair(ServerPlayer p, long now) {
        if (now % 100 == 0 && !set.isEmpty()) {
            StringBuilder b = new StringBuilder();
            for (Mob m : set) b.append(String.format("%s %s%.0f at %.0f away%s; ", m.getType().toShortString(), m.isAlive() ? "" : "DEAD ", m.getHealth(), m.distanceTo(p), m.getTarget() == p ? ", after the bot" : ""));
            PlayTour.note("PAIR", b.toString());
        }
        if (now < since) return;
        for (Mob m : set) m.discard();
        set.clear();
        if (pairs == PAIRS.size()) {
            stage = 0;
            return;
        }
        var end = PlayTour.end;
        double[][] off = {{24, -3}, {24, 3}}; // out of a Tear Cube's sight, or it comes for the bot
        Vec3 to = PlayTour.home;
        for (Mob m : end.getEntitiesOfClass(Mob.class, AABB.ofSize(to, 80, 60, 80))) m.discard(); // only the two
        for (int k = 0; k < 2; k++) {
            Mob m = (Mob) PAIRS.get(pairs).get(k).create(end);
            int x = (int) Math.floor(to.x + off[k][0]), z = (int) Math.floor(to.z + off[k][1]);
            BlockPos foot = TourRoute.footing(end, new BlockPos(x, SkyGround.height(end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z), 2);
            if (foot == null) foot = BlockPos.containing(to);
            m.moveTo(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 0, 0);
            if (m instanceof net.minecraft.world.entity.monster.Slime s) s.setSize(2, true);
            end.addFreshEntity(m);
            set.add(m);
        }
        p.teleportTo(end, to.x, to.y, to.z, -90, 5);
        pairs++;
        since = now + 900;
        PlayTour.note("PAIR", set.get(0).getType().toShortString() + " and " + set.get(1).getType().toShortString());
    }

    /** What the moths do with a player who stands in their hollow with a light, and then goes where they go. */
    private static void follow(ServerPlayer p, long now) {
        Vec3 to = MothLead.leadsTo(p);
        if (to != null && (led == null || to.distanceTo(led) > 1)) PlayTour.note("MOTHS", String.format("lead to %.0f %.0f %.0f after %d ticks", to.x, to.y, to.z, now - since));
        else if (to == null && led != null) PlayTour.note("MOTHS", "lead no more");
        boolean fresh = to != null && (led == null || to.distanceTo(led) > 1);
        led = to;
        if (now % 100 == 0) {
            var near = PlayTour.end.getEntitiesOfClass(ChorusMoth.class, AABB.ofSize(p.position(), 40, 30, 40));
            PlayTour.note("MOTHS", near.size() + " within 20, " + near.stream().filter(m -> m.distanceTo(p) < 5).count() + " within 5" + (to == null ? "" : String.format("; %.0f still to go", to.subtract(p.position()).horizontalDistance())));
        }
        BlockPos niche = stage == 1 && fresh ? MothLead.niche(PlayTour.end, hollow) : null;
        if (niche != null) { // through the marked bricks to the urn behind them
            stage = 2;
            for (int y = 1; y >= 0; y--) if (!PlayTour.end.getBlockState(niche.above(y)).isAir()) PlayTour.sights.add(niche.above(y));
            for (BlockPos q : BlockPos.betweenClosed(niche.offset(-3, -2, -3), niche.offset(3, 2, 3))) if (PlayTour.end.getBlockState(q).is(ModEndStone.FIRST_URN.get())) PlayTour.sights.add(q.immutable());
            PlayTour.breaks.addAll(PlayTour.sights);
            PlayTour.bot = Bot.TREK;
            return;
        }
        if (stage == 2 && PlayTour.sights.isEmpty() || stage == 1 && now - since > 1500) { // up the flue as far as feet go, else set down at its mouth
            stage = 3;
            BlockPos from = TourRoute.footing(PlayTour.end, p.blockPosition(), 2);
            int y = SkyGround.height(PlayTour.end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, hollow.sx() + 9, hollow.sz());
            var way = from == null ? null : TourRoute.find(PlayTour.end, from, new BlockPos(hollow.sx() + 9, y, hollow.sz()), 6, 6);
            PlayTour.note("FLUE", way != null ? "a way out on foot, " + way.size() + " steps" : "no way out on foot; highest " + (from == null ? "?" : TourRoute.highest.toShortString()) + ", mouth at y " + y);
            if (way != null) {
                PlayTour.sights.add(new BlockPos(hollow.sx() + 9, y, hollow.sz()));
                PlayPlaces.level = 6;
                PlayTour.route = null;
                PlayTour.bot = Bot.TREK;
            } else {
                PlayTour.stand(hollow.sx() + 9.5, hollow.sz() + 0.5);
                for (ChorusMoth m : PlayTour.end.getEntitiesOfClass(ChorusMoth.class, AABB.ofSize(new Vec3(hollow.x(), hollow.floor() + 8, hollow.z()), 60, 60, 60)))
                    m.moveTo(p.getX(), p.getY() + 2, p.getZ()); // they fly up it as a player climbs
            }
            PlayTour.home = p.position();
        }
        if (stage == 3 && PlayTour.sights.isEmpty() && to != null) { // on their heels, as the ground allows
            Mob best = null;
            for (ChorusMoth m : PlayTour.end.getEntitiesOfClass(ChorusMoth.class, AABB.ofSize(p.position(), 40, 30, 40)))
                if (best == null || m.position().distanceTo(to) < best.position().distanceTo(to)) best = m;
            PlayTour.goal = best == null ? to : best.position();
            PlayTour.bot = Bot.WALK;
        }
    }
}
