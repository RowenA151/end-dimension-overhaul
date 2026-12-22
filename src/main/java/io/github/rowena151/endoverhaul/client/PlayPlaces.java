package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.boneshoals.BoneBreath;
import io.github.rowena151.endoverhaul.boneshoals.Knucklebone;
import io.github.rowena151.endoverhaul.boneshoals.KnuckleboneSpawner;
import io.github.rowena151.endoverhaul.city.CityTops;
import io.github.rowena151.endoverhaul.client.PlayTour.Bot;
import io.github.rowena151.endoverhaul.config.BoneShoalsConfig;
import io.github.rowena151.endoverhaul.config.OpenLandConfig;
import io.github.rowena151.endoverhaul.config.SkyConfig;
import io.github.rowena151.endoverhaul.dragon.ClusterDragon;
import io.github.rowena151.endoverhaul.gametest.BoneShoalsSmoke;
import io.github.rowena151.endoverhaul.gametest.HangingWatersSmoke;
import io.github.rowena151.endoverhaul.gametest.TourRoute;
import io.github.rowena151.endoverhaul.lattice.Cluster;
import io.github.rowena151.endoverhaul.lattice.EndLattice;
import io.github.rowena151.endoverhaul.lift.WindLift;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import io.github.rowena151.endoverhaul.skylayer.SkyGround;
import io.github.rowena151.endoverhaul.skylayer.SkyMoult;
import io.github.rowena151.endoverhaul.terrain.DragonBones;
import io.github.rowena151.endoverhaul.waterkin.Bellfish;
import io.github.rowena151.endoverhaul.waterkin.Deepwisp;
import io.github.rowena151.endoverhaul.waterkin.Reedlance;
import io.github.rowena151.endoverhaul.waterkin.Tideray;
import io.github.rowena151.endoverhaul.worldgen.DragonfallSource;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only: the {@link PlayTour} scenes that go from one thing to the next: the Moult and its Rasp, the Bone Shoals and its Knucklebone, the
 * water creatures, a windward cliff on an elytra, the altar on an End City's roof, and a new player's road from the arrival court to the sky.
 */
final class PlayPlaces {
    private PlayPlaces() {}

    /** What comes once the sights are seen, in order; run on the server. */
    private static final ArrayDeque<Runnable> then = new ArrayDeque<>();
    /** How far above or below a sight the bot may stand to have reached it. */
    static int level = 1;
    /** CHASE: what kind it goes up to with the item in {@link #hand}, and the one it goes for. */
    private static volatile Class<? extends Mob> quarry;
    private static volatile int hand, prey = -1;
    private static int tries;
    /** SWIM: the kind it swims to next, and since when. */
    private static int kin, kinTicks;
    private static String told = "";
    /** journey: where it walks to, when it set out, and how far it still was when it last got nearer. */
    private static Vec3 far;
    private static long since, setOut;
    private static double nearest;
    private static int stage;
    private static int[] eyrie;
    /** How near to the resting dragon it walks before it attacks. */
    private static double reach;

    static void reset() {
        then.clear();
        level = 1;
        quarry = null;
        prey = -1;
        tries = kin = kinTicks = stage = 0;
        told = "";
        far = null;
        setOut = 0;
    }

    static void scene(VisualPassTour.Sink sink, String scene, String name, int ax, int az, int[] perch, Cluster c) {
        String wings = "item replace entity @s armor.chest with elytra[damage=300]", rockets = "item replace entity @s hotbar.2 with firework_rocket[fireworks={flight_duration:1}] 64";
        switch (name) {
            case "moult" -> PlayTour.scene(sink, scene, () -> moult(perch), 4200, Bot.TREK, "advancement grant @s only minecraft:end/kill_dragon", wings, rockets,
                    "item replace entity @s hotbar.3 with endoverhaul:dragon_slough 8");
            case "boneshoals" -> PlayTour.scene(sink, scene, PlayPlaces::bones, 4200, Bot.TREK, "item replace entity @s hotbar.3 with bone_block 4");
            case "waters" -> PlayTour.scene(sink, scene, PlayPlaces::waters, 3600, Bot.SWIM);
            case "cliffglide" -> PlayTour.scene(sink, scene, () -> cliffs(ax, az), 1600, Bot.CLIFF, "endoverhaul domain set " + c.cell().i() + " " + c.cell().j() + " slain", "advancement grant @s only minecraft:end/kill_dragon", wings, rockets);
            case "cityaltar" -> PlayTour.scene(sink, scene, PlayPlaces::city, 3600, Bot.TREK);
            case "eyriebow", "eyriesword" -> { // up to the dragon at rest, by nothing but the ground, and one of the two at it
                double dx = ax - perch[0], dz = az - perch[1], d = Math.hypot(dx, dz);
                PlayTour.scene(sink, scene, () -> {
                    reach = name.equals("eyriebow") ? 26 : 6;
                    PlayTour.stand(perch[0] + dx / d * 150, perch[1] + dz / d * 150);
                    eyrie = perch;
                    far = new Vec3(perch[0], 0, perch[1]);
                    nearest = Double.MAX_VALUE;
                    PlayTour.home = player().position();
                }, 6500, Bot.TREK, name.equals("eyriebow") ? new String[0] : new String[] {"clear @s bow"});
            }
            default -> PlayTour.scene(sink, scene, () -> {
                reach = 26;
                PlayTour.stand(ax - 5.5, az - 7.5);
                eyrie = perch;
                far = new Vec3(perch[0], 0, perch[1]);
                nearest = Double.MAX_VALUE;
                PlayTour.home = player().position();
            }, 14000, Bot.TREK);
        }
    }

    private static ServerPlayer player() {
        return PlayTour.player();
    }

    /** Whether there is something after the sights: it is begun. */
    static boolean next() {
        if (PlayWhole.on()) {
            PlayWhole.next(player());
            return true;
        }
        if (far != null) {
            road(player());
            return true;
        }
        Runnable r = then.poll();
        if (r == null) return false;
        PlayTour.route = null;
        r.run();
        return true;
    }

    private static void load(double x, double z, int chunks) {
        for (int i = -chunks; i <= chunks; i++) for (int j = -chunks; j <= chunks; j++) PlayTour.end.getChunk(((int) Math.floor(x) >> 4) + i, ((int) Math.floor(z) >> 4) + j);
    }

    private static boolean put(BlockPos near, int round) {
        BlockPos at = TourRoute.footing(PlayTour.end, near, round);
        EndOverhaul.LOGGER.info("PLAY starts at {} (asked for {}), sights {}", at, near, PlayTour.sights);
        if (at == null) return false;
        PlayTour.home = Vec3.atBottomCenterOf(at);
        player().teleportTo(PlayTour.end, PlayTour.home.x, PlayTour.home.y, PlayTour.home.z, 0, 0);
        return true;
    }

    // ---- the places ----

    /** From a dragon's seat into the Great Skin at its tail, out at the jaws, to the urns; then a Rasp fed, and flown with. */
    private static void moult(int[] perch) {
        var near = SkyMoult.around(EndLattice.get(PlayTour.end.getServer()), SkyConfig.layout(), perch[0], perch[1], 6);
        if (near.isEmpty()) return;
        var m = near.get(0);
        load(m.x(), m.z(), 7);
        PlayTour.sights.add(at(m.tail()).above());
        PlayTour.sights.add(at(m.jaws()).above());
        for (int[] u : m.urns()) PlayTour.sights.add(at(u));
        then.add(() -> chase(Rasp.class, 3));
        put(at(m.seats().get(0)).above(), 4);
    }

    private static BlockPos at(int[] p) {
        return new BlockPos(p[0], p[1], p[2]);
    }

    /** From the tail's end along the fallen dragon to its skull's chest, into its breath, and to a Knucklebone with a new house for it. */
    private static void bones() {
        var l = EndLattice.get(PlayTour.end.getServer());
        DragonBones b = DragonfallSource.bones(l, BoneShoalsSmoke.nearest(l));
        var s = b.site();
        load(s.x(), s.z(), 8);
        double[] m = b.mouth(), f = b.facing();
        PlayTour.sights.add(at(b.room()));
        BlockPos before = null;
        for (int out = 13; out > 4 && before == null; out--) before = TourRoute.footing(PlayTour.end, BlockPos.containing(m[0] + f[0] * out, m[1] - 1, m[2] + f[1] * out), 1);
        if (before != null) PlayTour.sights.add(before);
        then.add(() -> { // the light is let run up to it, and the breath comes
            if (PlayTour.end.getServer().getWorldData().overworldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data) {
                long now = data.getGameTime();
                data.setGameTime(now + Math.floorMod(BoneShoalsConfig.travelTicks() - 100 - BoneBreath.phase(s, now), (long) BoneShoalsConfig.breathTicks()));
            }
            PlayTour.note("BREATH", "on its way");
            stage = 1;
            since = PlayTour.end.getGameTime();
            PlayTour.bot = Bot.STAND;
        });
        then.add(() -> chase(Knucklebone.class, 3));
        BlockPos first = null;
        for (double u = -s.half(); u < s.half(); u += 4) {
            BlockPos p = KnuckleboneSpawner.floor(PlayTour.end, l, s, (int) Math.floor(s.wx(u, 6)), (int) Math.floor(s.wz(u, 6)));
            if (p == null || (p = TourRoute.footing(PlayTour.end, p, 2)) == null) continue;
            if (first == null) first = p;
            if (TourRoute.find(PlayTour.end, p, at(b.room()), 3.2) == null) continue; // a plate broken off from the rest
            PlayTour.note("BONES", String.format("the way in on foot begins %.0f blocks along of %.0f", u + s.half(), s.half()));
            put(p, 1);
            return;
        }
        if (before != null && TourRoute.find(PlayTour.end, before, at(b.room()), 3.2) != null) first = before; // no way from the tail: from the jaws, then
        if (first == null || !put(first, 1)) EndOverhaul.LOGGER.warn("PLAY no ground by the dragon's tail");
    }

    /** At the surface of the nearest cairn lake. */
    private static void waters() {
        var c = HangingWatersSmoke.nearestCairn(EndLattice.get(PlayTour.end.getServer()));
        load(c.x(), c.z(), 6);
        PlayTour.home = new Vec3(c.x() + 8.5, c.floor() + 5, c.z() + 8.5);
        player().teleportTo(PlayTour.end, PlayTour.home.x, PlayTour.home.y, PlayTour.home.z, 0, 0);
    }

    /** Beside the longest cliff that faces the wind within a few hundred blocks of the arrival court, whatever biome it is in. */
    private static void cliffs(int ax, int az) {
        double w = Math.toRadians(OpenLandConfig.windDegrees()), wx = Math.cos(w), wz = Math.sin(w), best = 0;
        load(ax, az, 16);
        Vec3 from = null;
        for (int a = -200; a <= 200; a += 4)
            for (int b = -200; b <= 200; b += 8) {
                double x = ax + wx * a - wz * b, z = az + wz * a + wx * b, run = 0;
                var wall = WindLift.wall(PlayTour.end, x, z);
                if (wall.turn() < 0.5 || !WindLift.atFace(PlayTour.end, x, z, wall)) continue;
                for (int k = 1; k < 24; k++) { // along the face, the wall may wander a little nearer or farther
                    boolean on = false;
                    for (int off = -6; off <= 6 && !on; off += 3) on = WindLift.wall(PlayTour.end, x - wz * k * 6 + wx * off, z + wx * k * 6 + wz * off).turn() > 0.3;
                    if (!on) break;
                    run += 6;
                }
                if (run > best) {
                    best = run;
                    from = new Vec3(x, wall.top() + 5, z);
                }
            }
        EndOverhaul.LOGGER.info("PLAY a cliff of {} blocks at {}", best, from);
        if (from == null) return;
        PlayTour.note("CLIFF", best + " long");
        PlayTour.perched = PlayTour.home = from;
        player().teleportTo(PlayTour.end, from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(wz, wx)), 0);
    }

    /** From the foot of the nearest End City with an altar up to its roof. */
    private static void city() {
        var end = PlayTour.end;
        var holder = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(net.minecraft.resources.ResourceLocation.withDefaultNamespace("end_city")).orElseThrow();
        for (var hit : io.github.rowena151.endoverhaul.command.LocateStructures.nearest(end, holder, new BlockPos(1500, 64, 1500), 5, 16000)) {
            var chunk = end.getChunk(hit.pos().getX() >> 4, hit.pos().getZ() >> 4, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS);
            var start = end.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), holder.value(), chunk);
            var spot = start == null || !start.isValid() ? null : CityTops.find(start.getPieces());
            EndOverhaul.LOGGER.info("PLAY city at {}: {}", hit.pos(), spot);
            if (spot == null) continue;
            var box = start.getBoundingBox();
            for (int cx = (box.minX() >> 4) - 1; cx <= (box.maxX() >> 4) + 1; cx++) for (int cz = (box.minZ() >> 4) - 1; cz <= (box.maxZ() >> 4) + 1; cz++) end.getChunk(cx, cz);
            PlayTour.sights.add(spot.ladder().get(0));
            PlayTour.sights.add(spot.altar());
            level = 2;
            var foot = start.getPieces().get(0).getBoundingBox();
            BlockPos mid = foot.getCenter().atY(foot.minY());
            for (int r = 7; r < 16; r++) // outside the first house, on the ground
                for (int k = 0; k < 16; k++) {
                    BlockPos p = TourRoute.footing(end, mid.offset((int) (Math.cos(k * Math.PI / 8) * r), 1, (int) (Math.sin(k * Math.PI / 8) * r)), 1);
                    if (p != null && !foot.isInside(p) && put(p, 1)) {
                        EndOverhaul.LOGGER.info("PLAY city {} altar at {}, {} up", box, spot.altar(), spot.altar().getY() - p.getY());
                        return;
                    }
                }
        }
        EndOverhaul.LOGGER.warn("PLAY no city with an altar");
    }

    // ---- the server's side ----

    private static void chase(Class<? extends Mob> kind, int slot) {
        quarry = kind;
        hand = slot;
        tries = 0;
        since = PlayTour.end.getGameTime();
        PlayTour.route = null;
        PlayTour.bot = Bot.CHASE;
        PlayTour.note("CHASE", kind.getSimpleName());
    }

    static void serverTick(ServerPlayer p) {
        long now = PlayTour.end.getGameTime();
        boolean out = PlayTour.bot == Bot.SWIM && now % 20 == 0 && !p.isInWater() && p.getY() < PlayTour.home.y - 8; // through the lake's underside
        if (PlayTour.home != null && !PlayUses.on() && (p.level().dimension() == Level.OVERWORLD || out)) {
            if (!p.isDeadOrDying()) {
                PlayTour.note("FELL", (out ? "out of the water at " : "into the Overworld, at ") + p.blockPosition().toShortString() + ": set back");
                PlayTour.route = null;
                p.teleportTo(PlayTour.end, PlayTour.home.x, PlayTour.home.y, PlayTour.home.z, 0, 0);
            }
            return;
        }
        var worn = p.getItemBySlot(EquipmentSlot.CHEST);
        if (now % 100 == 0 && worn.is(net.minecraft.world.item.Items.ELYTRA)) PlayTour.note("ELYTRA", "damage " + worn.getDamageValue());
        if (stage == 1 && now - since > 260) { // the breath has been and gone
            stage = 0;
            PlayTour.note("BREATH", String.format("over; %.1f from where it stood", p.position().distanceTo(PlayTour.home)));
            next();
            return;
        }
        if (stage == 1 && (now - since) % 10 == 0) PlayTour.note("BREATH", String.format("at %.1f %.1f %.1f", p.getX(), p.getY(), p.getZ()));
        if (PlayTour.bot == Bot.SWIM && now % 20 == 0) {
            StringBuilder b = new StringBuilder("air " + p.getAirSupply() + (p.isSwimming() ? " swimming" : p.isInWater() ? " in water" : " out") + String.format(" speed %.2f y %.1f", p.getKnownMovement().length() * 20, p.getY()));
            p.getActiveEffects().forEach(x -> b.append(' ').append(x.getEffect().getRegisteredName().replaceAll(".*:", "")));
            PlayTour.note("SWIM", b.toString());
        }
        if (stage >= 2) fight(p, now);
        if (PlayTour.bot != Bot.CHASE || now % 20 != 0) return;
        Class<? extends Mob> kind = quarry;
        if (kind == Rasp.class && Rasp.carriedBy(p) != null) {
            PlayTour.note("RASP", "on the bot's back; off it flies");
            PlayTour.perched = p.position().add(0, 25, 0);
            PlayTour.home = p.position();
            PlayTour.bot = Bot.GLIDE;
            return;
        }
        Mob to = null;
        for (Mob m : PlayTour.end.getEntitiesOfClass(Mob.class, AABB.ofSize(p.position(), 160, 90, 160), m -> kind.isInstance(m) && m.isAlive()))
            if (to == null || m.distanceToSqr(p) < to.distanceToSqr(p)) to = m;
        if (now - since > 1500) {
            PlayTour.note("CHASE", "gave up: " + (to == null ? "none about" : String.format("the nearest is %.0f away", to.distanceTo(p))));
            PlayTour.bot = Bot.WANDER;
            return;
        }
        if (to == null) return;
        prey = to.getId();
        if (to instanceof Knucklebone k && k.moving()) {
            PlayTour.note("KNUCKLEBONE", "moves house");
            PlayTour.home = p.position();
            if (tries++ > 5) { // it has its hoard: now the bot strikes it, and fights what gets up
                PlayTour.note("KNUCKLEBONE", "struck");
                PlayTour.end.getServer().execute(() -> k.hurt(PlayTour.end.damageSources().playerAttack(p), 4));
                PlayTour.bot = Bot.HUNT;
            }
            return;
        }
        PlayTour.note("QUARRY", String.format("%s %.1f away at %s, ground %b", to.getType().toShortString(), to.distanceTo(p), to.blockPosition().toShortString(), to.onGround()));
        if (to.distanceTo(p) < 3 || !p.onGround()) return;
        BlockPos from = TourRoute.footing(PlayTour.end, BlockPos.containing(p.position().add(0, 0.1, 0)), 1);
        var way = from == null ? null : TourRoute.find(PlayTour.end, from, to.blockPosition(), 3, 3);
        PlayTour.leg = way != null && way.size() > 1 ? 1 : 0;
        PlayTour.route = way;
    }

    // ---- the road ----

    /** The next forty blocks towards {@link #far}, by land; logs where there is no way on. */
    private static void road(ServerPlayer p) {
        double left = p.position().subtract(far).horizontalDistance();
        if (left < 60) {
            PlayTour.note("ROAD", String.format("there, %.0f from the perch", left));
            far = null;
            fightOn();
            return;
        }
        long now = PlayTour.end.getGameTime();
        if (left < nearest - 8) {
            nearest = left;
            since = now;
            PlayTour.note("ROAD", String.format("%.0f to go, at %s", left, p.blockPosition().toShortString()));
        }
        if (setOut == 0) setOut = now;
        if (now - setOut > 3000 && left > 400) { // the Eyrie is an expedition away: the middle of the road is much like its start
            Vec3 on = far.add(p.position().subtract(far).multiply(1, 0, 1).normalize().scale(300));
            PlayTour.note("ROAD", String.format("%.0f blocks still to go: carried on to 300 from the perch", left));
            PlayTour.stand(on.x, on.z);
            nearest = Double.MAX_VALUE;
            since = now;
            return;
        }
        if (now - since > 1200) { // a minute with no way on: here a player bridges or glides, and the bot is carried over
            Vec3 on = p.position().add(far.subtract(p.position()).multiply(1, 0, 1).normalize().scale(60));
            PlayTour.note("ROAD", String.format("NO WAY ON from %s, set down 60 blocks on", p.blockPosition().toShortString()));
            PlayTour.stand(on.x, on.z);
            since = now;
            return;
        }
        BlockPos from = TourRoute.footing(PlayTour.end, BlockPos.containing(p.position().add(0, 0.1, 0)), 1);
        if (from == null) return;
        double way0 = Math.atan2(far.z - p.getZ(), far.x - p.getX());
        for (int k = 0; k < 9; k++) {
            double a = way0 + (k + 1) / 2 * (k % 2 == 0 ? -1 : 1) * 0.4, d = Math.min(40, left - 30) - (k > 4 ? 12 : 0);
            int x = (int) (p.getX() + Math.cos(a) * d), z = (int) (p.getZ() + Math.sin(a) * d);
            int y = SkyGround.height(PlayTour.end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y < 30) continue;
            var way = TourRoute.find(PlayTour.end, from, new BlockPos(x, y, z), 5, 4);
            if (way == null) continue;
            PlayTour.leg = 0;
            PlayTour.sights.add(new BlockPos(x, y, z));
            PlayTour.route = way;
            return;
        }
        since -= 800; // nine searches found nothing: they take long, so twice is enough
    }

    private static void fightOn() {
        var p = player();
        PlayTour.home = p.position(); // a fall on the climb starts again from here
        var ds = PlayTour.end.getEntitiesOfClass(ClusterDragon.class, AABB.ofSize(p.position(), 300, 300, 300), Entity::isAlive);
        BlockPos from = TourRoute.footing(PlayTour.end, BlockPos.containing(p.position().add(0, 0.1, 0)), 1);
        load(eyrie[0], eyrie[1], 6);
        if (!ds.isEmpty() && from != null) {
            var d = ds.get(0);
            List<Vec3> way = null;
            for (double near = reach; near > 5; near -= 4) { // to where it can be seen
                var one = TourRoute.find(PlayTour.end, from, d.blockPosition(), near, (int) near);
                if (one == null) break;
                way = one;
                Vec3 eye = one.get(one.size() - 1).add(0, 1.62, 0);
                if (PlayTour.end.clip(new net.minecraft.world.level.ClipContext(eye, d.getBoundingBox().getCenter(), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, d)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) break;
            }
            PlayTour.note("JOURNEY", way == null ? "no way on foot up to the dragon, nearest " + TourRoute.nearest.toShortString() : "a way up to the dragon, " + way.size() + " steps, ends " + BlockPos.containing(way.get(way.size() - 1)).toShortString());
            if (way != null) {
                PlayTour.leg = 0;
                PlayTour.route = way;
                PlayTour.sights.add(BlockPos.containing(way.get(way.size() - 1)));
            }
        }
        then.add(() -> {
            PlayTour.home = player().position();
            stage = 2;
            since = PlayTour.end.getGameTime();
            PlayTour.note("JOURNEY", "attacks");
            PlayTour.atRest = true;
            PlayTour.bot = Bot.FIGHT;
        });
    }

    /** The dragon's fight for four minutes, then its end (by the bot, or for it), then up to the sky on an elytra. */
    private static void fight(ServerPlayer p, long now) {
        if (stage == 2) {
            var ds = PlayTour.end.getEntitiesOfClass(ClusterDragon.class, AABB.ofSize(PlayTour.home, 600, 500, 600), Entity::isAlive);
            BlockPos from = now % 600 == 0 && p.onGround() ? TourRoute.footing(PlayTour.end, BlockPos.containing(p.position().add(0, 0.1, 0)), 1) : null;
            if (from != null) { // whether it stands in a hole nobody walks out of
                double a = Math.atan2(p.getZ() - eyrie[1], p.getX() - eyrie[0]);
                boolean out = false;
                for (int k = 0; k < 6 && !out; k++) {
                    int x = (int) (eyrie[0] + Math.cos(a + k) * 45), z = (int) (eyrie[1] + Math.sin(a + k) * 45);
                    out = TourRoute.find(PlayTour.end, from, new BlockPos(x, SkyGround.height(PlayTour.end, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z), 6, 5) != null;
                }
                PlayTour.note("GROUND", p.blockPosition().toShortString() + (out ? " walks down from the Eyrie" : " NO WAY off the Eyrie on foot"));
            }
            if (!ds.isEmpty() && now - since < 4800) return;
            PlayTour.note("JOURNEY", ds.isEmpty() ? "the dragon is dead by the bot's hand" : String.format("the dragon still has %.0f health: ended for the bot", ds.get(0).getHealth()));
            if (!ds.isEmpty()) {
                var d = ds.get(0);
                d.setHealth(1);
                d.hurt(d.head, PlayTour.end.damageSources().playerAttack(p), 50);
            }
            stage = 3;
            since = now;
            PlayTour.bot = Bot.WANDER;
        } else if (stage == 3 && now - since > 600) {
            PlayTour.note("JOURNEY", "wings on, and up");
            p.setItemSlot(EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA));
            p.getInventory().setItem(2, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FIREWORK_ROCKET, 64)); // where the arrows were
            PlayTour.home = p.position();
            PlayTour.perched = p.position().add(0, 280, 0); // what it climbs to, on rockets
            stage = 4;
            PlayTour.bot = Bot.GLIDE;
        } else if (stage == 4 && now % 40 == 0) {
            PlayTour.note("SKY", String.format("y %.0f in %s", p.getY(), PlayTour.end.getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("?")));
        }
    }

    // ---- the client's side ----

    private static Entity to(Minecraft mc) {
        return mc.level.getEntity(prey);
    }

    /** Up to the quarry by the way found, the item for it in hand, and used on it once it is within reach. */
    static void chase(Minecraft mc, LocalPlayer me) {
        me.getInventory().selected = hand;
        PlayTour.sneak = quarry == Knucklebone.class && to(mc) != null && to(mc).distanceTo(me) < 9; // it hides from one who walks up
        Entity to = to(mc);
        if (to != null && to.isAlive() && to.distanceTo(me) < 3.2 && me.hasLineOfSight(to)) {
            PlayTour.look(me, to.getBoundingBox().getCenter(), 0.5F);
            if (PlayTour.ticks % 15 == 0) PlayTour.note("USE", mc.gameMode.interact(me, to, InteractionHand.MAIN_HAND).toString());
            return;
        }
        PlayTour.along(mc, me);
    }

    private static final List<Class<? extends Mob>> KIN = List.of(Tideray.class, Bellfish.class, Deepwisp.class, Reedlance.class);

    /** Swims to the nearest of each water creature in turn and keeps by it for a while; comes up for air only when no Bellfish has given it any. */
    static void swim(Minecraft mc, LocalPlayer me) {
        Class<? extends Mob> kind = KIN.get(kin % 4);
        Entity to = null;
        for (Entity e : mc.level.entitiesForRendering()) if (kind.isInstance(e) && e.isInWater() && e.distanceTo(me) < 70 && (to == null || e.distanceTo(me) < to.distanceTo(me))) to = e;
        String now = kind.getSimpleName() + (to == null ? " none" : to.distanceTo(me) < 4 ? " beside it" : " swum to");
        if (!now.equals(told)) PlayTour.note("KIN", now + (to == null ? "" : String.format(" %.0f away", to.distanceTo(me))));
        told = now;
        kinTicks += to == null || to.distanceTo(me) < 5 ? 2 : 1;
        if (kinTicks > 700) {
            kin++;
            kinTicks = 0;
        }
        boolean breathe = me.getAirSupply() < (kind == Bellfish.class ? 40 : 90);
        Vec3 aim = breathe ? me.position().add(0, 20, 0).add(me.getLookAngle().multiply(4, 0, 4))
                : to == null ? new Vec3(PlayTour.home.x + Math.cos(PlayTour.ticks / 120.0) * 14, PlayTour.home.y - 4, PlayTour.home.z + Math.sin(PlayTour.ticks / 120.0) * 14)
                : to.getBoundingBox().getCenter().add(0, kind == Deepwisp.class ? 2 : 0.5, 0);
        PlayTour.look(me, aim, 0.25F);
        if (!breathe && to != null && to.distanceTo(me) < 2) return;
        PlayTour.forward = true;
        PlayTour.jump = !me.isUnderWater() && breathe || me.horizontalCollision;
        me.setSprinting(true);
    }

    /** Along the cliff's face across the wind, no rockets, turning back to it when it is lost, and round at its end. */
    static void cliff(Minecraft mc, LocalPlayer me) {
        if (PlayTour.perched == null) return;
        if (!me.isFallFlying()) {
            PlayTour.glide(mc, me);
            if (me.onGround() && PlayTour.ticks % 60 == 0) PlayTour.lift();
            return;
        }
        double w = Math.toRadians(OpenLandConfig.windDegrees()), wx = Math.cos(w), wz = Math.sin(w);
        Vec3 look = me.getLookAngle();
        double way = look.x * -wz + look.z * wx < 0 ? -1 : 1, lean = 0;
        float nose = me.getDeltaMovement().horizontalDistance() < 0.7 ? 20 : 0; // down for speed, then level: the wind does the rest
        var here = WindLift.wall(me.level(), me.getX(), me.getZ());
        if (here.turn() <= 0)
            for (int off : new int[] {8, -8, 16, -16})
                if (WindLift.wall(me.level(), me.getX() + wx * off, me.getZ() + wz * off).turn() > 0) {
                    lean = Math.signum(off) * 0.8;
                    break;
                }
        if (here.turn() <= 0 && lean == 0) { // past its end: round, back to where it began
            PlayTour.aim(me, PlayTour.yawTo(me, PlayTour.home), nose, 0.08F);
        } else {
            Vec3 to = me.position().add((-wz * way + wx * lean) * 20, 0, (wx * way + wz * lean) * 20);
            PlayTour.aim(me, PlayTour.yawTo(me, to), nose, 0.12F);
        }
        if (PlayTour.ticks % 20 == 0) {
            PlayTour.note("WIND", String.format("y %.1f climb %.2f speed %.2f turn %.2f lift %.2f in %s", me.getY(), me.getDeltaMovement().y, me.getDeltaMovement().horizontalDistance(), here.turn(),
                    WindLift.strength(me.level(), me.getX(), me.getY(), me.getZ()), me.level().getBiome(me.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("?")));
        }
    }
}
