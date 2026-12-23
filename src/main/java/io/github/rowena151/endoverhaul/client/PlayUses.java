package io.github.rowena151.endoverhaul.client;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.client.PlayTour.Bot;
import io.github.rowena151.endoverhaul.entity.WyrmShadow;
import io.github.rowena151.endoverhaul.crawler.ChorusCrawler;
import io.github.rowena151.endoverhaul.lith.Lith;
import io.github.rowena151.endoverhaul.lith.LithLanes;
import io.github.rowena151.endoverhaul.prey.ChorusMoth;
import io.github.rowena151.endoverhaul.prey.Shardmole;
import io.github.rowena151.endoverhaul.rasp.Rasp;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import io.github.rowena151.endoverhaul.under.ChimeCrawler;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only: the {@link PlayTour} scenes that put a creature to use as a survival player would (docs/12, "Worth taking along"), mostly in
 * the Overworld: a Lith ferry over a lake, a tuned Chime Crawler, a Wyrm Shadow in a bottle, a Shardmole after ore, moths over a field.
 * A scene is a list of steps the client works through with real clicks; each tells how long it took, or that it ran out of time.
 */
final class PlayUses {
    private PlayUses() {}

    /** One thing to do: tried every client tick until it says it is done, or {@code most} ticks have gone. */
    private record Step(String name, int most, BooleanSupplier act) {}

    private static final ArrayDeque<Step> steps = new ArrayDeque<>();
    private static int since;
    private static volatile Runnable watch;
    /** The level and the spots of the scene, found by the server as it is set up. */
    private static ServerLevel level;
    private static BlockPos near, far;
    /** The fields are left alone by monsters; the next scene's are back. */
    private static boolean peaceful;
    /** A Creeper is wanted: it is not struck down. */
    private static volatile boolean lure;

    static void reset() {
        steps.clear();
        if (peaceful) level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        peaceful = false;
        since = 0;
        lure = false;
        guest = null;
        watch = null;
        near = far = null;
        PlayTour.sneak = false;
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
    }

    static void scene(VisualPassTour.Sink sink, String scene, String name) {
        switch (name) {
            case "uses_lith" -> PlayTour.scene(sink, scene, PlayUses::lith, 5200, Bot.USES, "time set 1000", "item replace entity @s hotbar.2 with endoverhaul:worn_end_stone 8",
                    "item replace entity @s hotbar.3 with lodestone 2", "item replace entity @s hotbar.4 with dragon_breath 5", "item replace entity @s hotbar.5 with brush", "item replace entity @s hotbar.6 with air");
            case "uses_chime" -> PlayTour.scene(sink, scene, PlayUses::chime, 4200, Bot.USES, "time set 15000", "item replace entity @s hotbar.2 with amethyst_block 4",
                    "item replace entity @s hotbar.3 with amethyst_shard 8", "item replace entity @s hotbar.4 with lead 2", "item replace entity @s hotbar.6 with air");
            case "uses_shadow" -> PlayTour.scene(sink, scene, PlayUses::shadow, 2400, Bot.USES, "time set 15000", "item replace entity @s hotbar.2 with glass_bottle 3", "item replace entity @s hotbar.6 with air");
            case "uses_mole" -> PlayTour.scene(sink, scene, PlayUses::mole, 5600, Bot.USES, "time set 1000", "item replace entity @s hotbar.2 with amethyst_shard 16", "item replace entity @s hotbar.6 with air");
            case "uses_stilled" -> PlayTour.scene(sink, scene, PlayUses::stilled, 7000, Bot.USES, "time set 1000", "item replace entity @s hotbar.2 with lead 2", "item replace entity @s hotbar.6 with air");
            case "uses_hive" -> PlayTour.scene(sink, scene, PlayUses::hive, 6000, Bot.USES, "time set 1000", "item replace entity @s hotbar.2 with barrel", "item replace entity @s hotbar.3 with endoverhaul:chorus_hive",
                    "item replace entity @s hotbar.6 with air");
            case "uses_rasp" -> PlayTour.scene(sink, scene, PlayUses::rasp, 6500, Bot.USES, "time set 1000", "item replace entity @s hotbar.2 with endoverhaul:dragon_slough 4", "item replace entity @s hotbar.6 with air");
            default -> PlayTour.scene(sink, scene, PlayUses::moths, 2600, Bot.USES, "time set 14000", "item replace entity @s hotbar.6 with air");
        }
    }

    // ---- the steps ----

    private static void step(String name, int most, BooleanSupplier act) {
        steps.add(new Step(name, most, act));
    }

    /** Something the server does at once. */
    private static void server(String name, Runnable act) {
        step(name, 1, () -> {
            level.getServer().execute(act);
            return true;
        });
    }

    static void tick(Minecraft mc, LocalPlayer me) {
        if (steps.isEmpty()) return;
        Mob foe = PlayTour.foe(mc, me, 4);
        if (foe != null && !(foe instanceof WyrmShadow) && !(foe instanceof Creeper && lure) && !(foe instanceof ChimeCrawler)) {
            PlayTour.swing(mc, me, foe);
            return;
        }
        Step now = steps.peek();
        if (now == null) return;
        since++;
        boolean done = now.act.getAsBoolean();
        if (!done && since < now.most) return;
        if (done || !now.name.startsWith("wait")) PlayTour.note("USES", now.name + (done ? ": done in " : ": GAVE UP after ") + since);
        steps.poll();
        since = 0;
    }

    /** Whether one of these scenes is on: the bot is in the Overworld on purpose then. */
    static boolean on() {
        return watch != null;
    }

    static void serverTick() {
        Runnable r = watch;
        if (r != null && PlayTour.bot == Bot.USES && level.getGameTime() % 20 == 0) r.run();
    }

    /** Died: back to where the scene is played. */
    static void back() {
        put(PlayTour.home);
    }

    private static LocalPlayer me() {
        return Minecraft.getInstance().player;
    }

    private static boolean hold(int slot) {
        me().getInventory().selected = slot;
        return true;
    }

    /** The nearest creature of a kind the client can see. */
    private static <T extends Entity> T nearest(Class<T> kind) {
        T best = null;
        for (Entity e : Minecraft.getInstance().level.entitiesForRendering())
            if (kind.isInstance(e) && e.isAlive() && (best == null || e.distanceTo(me()) < best.distanceTo(me()))) best = kind.cast(e);
        return best;
    }

    private static boolean click(BlockPos on) {
        PlayTour.look(me(), Vec3.atCenterOf(on).add(0, 0.5, 0), 0.6F);
        if (since % 8 != 7) return false;
        Minecraft.getInstance().gameMode.useItemOn(me(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), Direction.UP, on, false));
        me().swing(InteractionHand.MAIN_HAND);
        return true;
    }

    /** Places what is in {@code slot} on the ground at {@code at}. */
    private static void place(int slot, java.util.function.Supplier<BlockPos> at, Block what) {
        step("place " + BuiltInRegistries.BLOCK.getKey(what).getPath(), 60, () -> {
            hold(slot);
            if (Minecraft.getInstance().level.getBlockState(at.get()).is(what)) return true;
            click(at.get().below());
            return false;
        });
    }

    /** Straight at a spot, jumping what is in the way; true once it is within {@code reach} of it. */
    private static boolean go(Vec3 to, double reach) {
        LocalPlayer me = me();
        if (to.subtract(me.position()).horizontalDistance() < reach) return true;
        PlayTour.aim(me, PlayTour.yawTo(me, to), 12, 0.4F);
        PlayTour.forward = true;
        PlayTour.jump = me.horizontalCollision || me.isInWater();
        return false;
    }

    /** A free spot with ground under it right by the player, or null. */
    private static BlockPos beside() {
        var world = Minecraft.getInstance().level;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = me().blockPosition().relative(d);
            if (world.getBlockState(q).canBeReplaced() && world.getBlockState(q.below()).isSolid() && !me().getBoundingBox().intersects(new AABB(q))) return q;
        }
        return null;
    }

    private static double off(Entity e) {
        return Math.sqrt(e.getBoundingBox().distanceToSqr(me().getEyePosition()));
    }

    /** Up to {@code e} and a click on it with what is in {@code slot}, every {@code n} ticks. */
    private static boolean use(Entity e, int slot, int n) {
        if (e == null) return false;
        hold(slot);
        if (off(e) > 2.6) {
            go(e.position(), 0.3);
            return false;
        }
        AABB b = e.getBoundingBox();
        Vec3 eye = me().getEyePosition();
        PlayTour.look(me(), new Vec3(net.minecraft.util.Mth.clamp(eye.x, b.minX, b.maxX), b.maxY - 0.1, net.minecraft.util.Mth.clamp(eye.z, b.minZ, b.maxZ)), 0.6F);
        if (since % n != n - 1) return false;
        PlayTour.note("USE", me().getMainHandItem() + " on " + BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath() + ": " + Minecraft.getInstance().gameMode.interact(me(), e, InteractionHand.MAIN_HAND));
        return true;
    }

    // ---- a ferry of one's own ----

    /** Two shores of real Overworld water: a Mooring on each, a Lith grown between them, fed until it is big, ridden over, got off and brushed. */
    private static void lith() {
        level = overworld();
        if (!shores()) {
            EndOverhaul.LOGGER.warn("PLAY no lake to cross");
            return;
        }
        BlockPos a = near, b = far;
        put(stood(a, b));
        EndOverhaul.LOGGER.info("PLAY shores {} and {}, {} apart", a, b, (int) Math.sqrt(a.distSqr(b)));
        mooring(() -> a);
        server("over to the other shore", () -> put(stood(b, a)));
        step("wait for the land", 80, () -> me().position().distanceTo(Vec3.atCenterOf(b)) < 6 && since > 40);
        mooring(() -> b);
        step("pour Dragon's Breath on it", 200, () -> {
            hold(4);
            if (nearest(Lith.class) != null) return true;
            if (click(b)) PlayTour.note("SAID", said());
            return false;
        });
        step("look at the small one", 60, () -> {
            Lith l = nearest(Lith.class);
            if (l != null) PlayTour.look(me(), l.getBoundingBox().getCenter(), 0.3F);
            return false;
        });
        step("feed it until it is grown", 400, () -> {
            Lith l = nearest(Lith.class);
            if (l != null && l.growth() >= 1) return true;
            use(l, 4, 25);
            return false;
        });
        step("get on", 1500, () -> {
            if (me().getVehicle() instanceof Lith) return true;
            Lith l = nearest(Lith.class);
            if (l != null && off(l) < 12) use(l, 6, 10);
            return false;
        });
        step("ride over", 2400, () -> {
            Lith l = me().getVehicle() instanceof Lith on ? on : null;
            if (l == null) return true;
            Minecraft.getInstance().options.setCameraType(since % 300 < 200 ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
            PlayTour.aim(me(), PlayTour.yawTo(me(), Vec3.atCenterOf(a)), 14, 0.2F);
            if (me().position().distanceTo(Vec3.atCenterOf(a)) > 16 || l.position().distanceTo(new Vec3(l.xo, l.yo, l.zo)) > 0.001) return false;
            Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
            return since > 40;
        });
        step("get off", 40, () -> {
            PlayTour.sneak = since < 10;
            return since > 12 && me().getVehicle() == null;
        });
        step("brush it", 100, () -> {
            PlayTour.sneak = false;
            use(nearest(Lith.class), 5, 40);
            return false;
        });
        step("see it off", 700, () -> {
            Lith l = nearest(Lith.class);
            if (l != null) PlayTour.look(me(), l.position().add(0, 1, 0), 0.2F);
            return false;
        });
        watch = () -> {
            ServerPlayer p = PlayTour.player();
            for (LithLanes.Lane lane : LithLanes.get(level).all()) {
                if (lane.mooringA != b.asLong()) continue;
                Lith l = lane.entity != null && level.getEntity(lane.entity) instanceof Lith x ? x : null;
                PlayTour.note("LITH", l == null ? "none" : String.format("at %.1f %.1f %.1f, back at %.1f, growth %.2f, docked %s, in water %s, %d aboard; player %.1f %.1f %.1f%s%s, food %d", l.getX(), l.getY(), l.getZ(),
                        l.getY() + l.getBbHeight(), l.growth(), Lith.state(lane, level.getGameTime()).dock(), l.isInWater(), l.getPassengers().size(), p.getX(), p.getY(), p.getZ(),
                        p.isInWater() ? " WET" : "", p.isPassenger() ? " riding" : "", p.getFoodData().getFoodLevel()));
            }
        };
    }

    private static void mooring(java.util.function.Supplier<BlockPos> at) {
        place(3, at, Blocks.LODESTONE);
        for (Direction d : Direction.Plane.HORIZONTAL) place(2, () -> at.get().relative(d), ModLith.WORN_END_STONE.get());
    }

    private static String said() {
        var gui = Minecraft.getInstance().gui;
        try {
            var f = net.minecraft.client.gui.Gui.class.getDeclaredField("overlayMessageString");
            f.setAccessible(true);
            return String.valueOf(f.get(gui) instanceof net.minecraft.network.chat.Component c ? c.getString() : null);
        } catch (ReflectiveOperationException e) {
            return "?";
        }
    }

    private static ServerLevel overworld() {
        return PlayTour.end.getServer().overworld();
    }

    private static void put(Vec3 at) {
        PlayTour.home = at;
        PlayTour.player().teleportTo(level, at.x, at.y, at.z, 0, 0);
    }

    /** Beside a Mooring to be built at {@code m}, on its landward side. */
    private static Vec3 stood(BlockPos m, BlockPos over) {
        Direction away = Direction.getNearest((float) (m.getX() - over.getX()), 0, (float) (m.getZ() - over.getZ()));
        return Vec3.atBottomCenterOf(m.relative(away, 2));
    }

    /** Height of the ground as the generator has it, without making the chunk. */
    private static int ground(int x, int z) {
        var source = level.getChunkSource();
        return source.getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, source.randomState());
    }

    /** Two level spots with 25 to 90 blocks of water between them, nearest to spawn. */
    private static boolean shores() {
        BlockPos spawn = level.getSharedSpawnPos();
        int sea = level.getSeaLevel();
        for (int ring = 0; ring < 40; ring++)
            for (int k = 0; k < Math.max(1, ring * 6); k++) {
                double t = k * Math.PI * 2 / Math.max(1, ring * 6);
                int x = spawn.getX() + (int) (Math.cos(t) * ring * 32), z = spawn.getZ() + (int) (Math.sin(t) * ring * 32);
                int h = ground(x, z);
                if (h < sea || h > sea + 5) continue;
                for (int d = 0; d < 8; d++) {
                    double dx = Math.cos(d * Math.PI / 4), dz = Math.sin(d * Math.PI / 4);
                    int out = 0;
                    while (out < 24 && ground(x + (int) (dx * out), z + (int) (dz * out)) >= sea) out += 4;
                    if (out >= 24) continue;
                    int over = out;
                    while (over < out + 92 && ground(x + (int) (dx * over), z + (int) (dz * over)) < sea - 2) over += 4;
                    if (over - out < 24 || over >= out + 92) continue;
                    BlockPos a = flat(x + (int) (dx * (out - 5)), z + (int) (dz * (out - 5))), b = flat(x + (int) (dx * (over + 6)), z + (int) (dz * (over + 6)));
                    if (a == null || b == null || !open(a, b)) continue;
                    near = a;
                    far = b;
                    return true;
                }
            }
        return false;
    }

    /** Open water most of the way and wide enough, with no ice on it and nothing standing in it, as anybody would choose. */
    private static boolean open(BlockPos a, BlockPos b) {
        Vec3 way = Vec3.atLowerCornerOf(b.subtract(a)).normalize();
        int n = (int) Math.sqrt(a.distSqr(b));
        for (int i = 9; i <= n - 9; i++) {
            boolean all = true;
            for (int k = -4; k <= 4 && all; k++) {
                BlockPos p = BlockPos.containing(a.getX() + 0.5 + way.x * i - way.z * k, level.getSeaLevel() - 1, a.getZ() + 0.5 + way.z * i + way.x * k);
                level.getChunk(p.getX() >> 4, p.getZ() >> 4);
                all = level.getBlockState(p).is(Blocks.WATER) && level.getBlockState(p.above()).isAir();
            }
            if (!all) return false;
        }
        return true;
    }

    /** A level five by five within a few blocks, a little above the sea. */
    private static BlockPos flat(int x, int z) {
        for (BlockPos p : BlockPos.withinManhattan(new BlockPos(x, 0, z), 6, 0, 6)) {
            int y = Integer.MIN_VALUE;
            boolean ok = true;
            for (int i = -2; i <= 2 && ok; i++)
                for (int j = -2; j <= 2 && ok; j++) {
                    level.getChunk(p.getX() + i >> 4, p.getZ() + j >> 4);
                    int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX() + i, p.getZ() + j);
                    if (y == Integer.MIN_VALUE) y = h;
                    BlockPos g = new BlockPos(p.getX() + i, h - 1, p.getZ() + j);
                    ok = h == y && level.getBlockState(g).isSolidRender(level, g);
                }
            if (ok && y >= level.getSeaLevel() && y < level.getSeaLevel() + 8) return new BlockPos(p.getX(), y, p.getZ());
        }
        return null;
    }

    // ---- company ----

    private static <T extends Mob> T bring(EntityType<T> type, Vec3 at) {
        T m = type.create(level);
        m.moveTo(at.x, at.y, at.z, 0, 0);
        m.setPersistenceRequired();
        level.addFreshEntity(m);
        return m;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Mob> EntityType<T> type(String id) {
        return (EntityType<T>) BuiltInRegistries.ENTITY_TYPE.get(EndOverhaul.id(id));
    }

    /** On dry level land in the Overworld, {@code n} th from spawn. */
    private static Vec3 field(int n) {
        BlockPos spawn = level.getSharedSpawnPos();
        for (int k = n * 7; ; k++) {
            double r = 40 + k * 14, t = k * 2.4;
            BlockPos p = flat(spawn.getX() + (int) (Math.cos(t) * r), spawn.getZ() + (int) (Math.sin(t) * r));
            if (p != null) return Vec3.atBottomCenterOf(p);
            if (k > n * 7 + 80) return Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, spawn));
        }
    }

    /** A hunting Chime Crawler in the End: amethyst put down and rung, a shard given, a lead; then a night at home with it. */
    private static void chime() {
        level = PlayTour.end;
        PlayTour.biome("crystal_hollow");
        ServerPlayer p = PlayTour.player();
        Vec3 at = p.position();
        PlayTour.home = at;
        server("a Chime Crawler comes", () -> {
            BlockPos spot = p.blockPosition();
            for (BlockPos q : BlockPos.withinManhattan(p.blockPosition(), 9, 3, 9))
                if (q.distSqr(p.blockPosition()) > 36 && level.getBlockState(q).isAir() && level.getBlockState(q.above()).isAir() && level.getBlockState(q.below()).isSolid()) {
                    spot = q.immutable();
                    break;
                }
            bring(PlayUses.<ChimeCrawler>type("chime_crawler"), Vec3.atBottomCenterOf(spot)).setTarget(PlayTour.player());
        });
        BlockPos[] rung = new BlockPos[1];
        step("put amethyst down and ring it as it comes", 300, () -> {
            var world = Minecraft.getInstance().level;
            if (rung[0] == null) {
                rung[0] = beside();
                return false;
            }
            hold(2);
            if (!world.getBlockState(rung[0]).is(Blocks.AMETHYST_BLOCK)) {
                click(rung[0].below());
                return false;
            }
            hold(6);
            ChimeCrawler c = nearest(ChimeCrawler.class);
            return c != null && c.distanceTo(me()) < 5 && click(rung[0]);
        });
        step("give it a shard", 200, () -> {
            ChimeCrawler c = nearest(ChimeCrawler.class);
            if (c != null && c.isTuned()) return true;
            use(c, 3, 10);
            return false;
        });
        step("put a lead on it", 100, () -> {
            ChimeCrawler c = nearest(ChimeCrawler.class);
            if (c != null && c.isLeashed()) return true;
            use(c, 4, 10);
            return false;
        });
        step("walk with it", 120, () -> {
            PlayTour.walk(Minecraft.getInstance(), me(), me().getYRot());
            return false;
        });
        server("home for the night", () -> {
            ChimeCrawler c = PlayTour.end.getEntitiesOfClass(ChimeCrawler.class, PlayTour.player().getBoundingBox().inflate(24), ChimeCrawler::isTuned).stream().findFirst().orElse(null);
            level = overworld();
            Vec3 f = field(0);
            put(f);
            if (c != null) c.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(level, f.add(2, 0, 0), Vec3.ZERO, 0, 0, net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
        });
        step("wait for the land", 100, () -> false);
        step("take the lead off", 100, () -> {
            ChimeCrawler c = nearest(ChimeCrawler.class);
            if (c != null && !c.isLeashed()) return true;
            use(c, 6, 10);
            return false;
        });
        BlockPos[] bell = new BlockPos[1];
        step("a night with it on the watch", 1500, () -> {
            Mob glows = null;
            for (Entity e : Minecraft.getInstance().level.entitiesForRendering())
                if (e instanceof Mob m && m.isCurrentlyGlowing() && (glows == null || m.distanceTo(me()) < glows.distanceTo(me()))) glows = m;
            ChimeCrawler c = nearest(ChimeCrawler.class);
            if (glows != null) PlayTour.look(me(), glows.getEyePosition(), 0.2F);
            else if (c != null) PlayTour.look(me(), c.getEyePosition(), 0.1F);
            return false;
        });
        step("walk off", 160, () -> {
            PlayTour.walk(Minecraft.getInstance(), me(), me().getYRot());
            return false;
        });
        step("ring amethyst for it", 300, () -> {
            var world = Minecraft.getInstance().level;
            hold(2);
            if (bell[0] == null && since % 40 < 30) bell[0] = beside();
            if (bell[0] == null) {
                PlayTour.walk(Minecraft.getInstance(), me(), me().getYRot());
                return false;
            }
            if (!world.getBlockState(bell[0]).is(Blocks.AMETHYST_BLOCK)) {
                click(bell[0].below());
                if (since % 40 == 39) bell[0] = null; // it doesn't go there: another spot, a step on
                return false;
            }
            hold(6);
            return click(bell[0]);
        });
        step("it comes", 400, () -> {
            ChimeCrawler c = nearest(ChimeCrawler.class);
            if (c != null) PlayTour.look(me(), c.getEyePosition(), 0.2F);
            return c != null && c.distanceToSqr(Vec3.atCenterOf(bell[0])) < 6;
        });
        watch = () -> {
            ServerPlayer q = PlayTour.player();
            for (ChimeCrawler c : q.serverLevel().getEntitiesOfClass(ChimeCrawler.class, q.getBoundingBox().inflate(48)))
                PlayTour.note("CHIME", String.format("%.1f away, tuned %s, hushed %s, led %s, target %s", c.distanceTo(q), c.isTuned(), c.hushed(), c.isLeashed(), c.getTarget() == null ? "none" : c.getTarget().getType().toShortString()));
            StringBuilder b = new StringBuilder();
            for (Mob m : q.serverLevel().getEntitiesOfClass(Mob.class, q.getBoundingBox().inflate(32), m -> m instanceof Enemy && !(m instanceof ChimeCrawler)))
                b.append(String.format(" %s %.0f%s", m.getType().toShortString(), m.distanceTo(q), m.hasEffect(MobEffects.GLOWING) ? " GLOWS" : ""));
            if (!b.isEmpty()) PlayTour.note("MONSTERS", b.substring(1));
        };
    }

    /** Wyrm Shadows after a player by night who holds an empty bottle up to them, then drinks what is in it. */
    private static void shadow() {
        level = overworld();
        put(field(1));
        server("three Wyrm Shadows come", () -> {
            for (int i = 0; i < 3; i++) bring(PlayUses.<WyrmShadow>type("wyrm_shadow"), PlayTour.player().position().add(8 - 8 * i, 22, 10)).setTarget(PlayTour.player());
        });
        for (int i = 0; i < 2; i++) step("catch one in a bottle", 900, () -> {
            hold(2);
            WyrmShadow s = nearest(WyrmShadow.class);
            if (s != null) {
                PlayTour.look(me(), s.getBoundingBox().getCenter(), 0.5F);
                if (since > 450 && off(s) < 3) use(s, 2, 3); // the first half of the time it is left to fly in by itself
            }
            if (since == 1) taken = potions();
            return potions() > taken;
        });
        step("drink it", 80, () -> {
            for (int i = 0; i < 9; i++) if (me().getInventory().getItem(i).is(Items.POTION)) hold(i);
            if (since == 5) Minecraft.getInstance().gameMode.useItem(me(), InteractionHand.MAIN_HAND);
            Minecraft.getInstance().options.keyUse.setDown(true);
            return me().hasEffect(MobEffects.INVISIBILITY);
        });
        step("unseen", 200, () -> {
            Minecraft.getInstance().options.keyUse.setDown(false);
            hold(6);
            return false;
        });
        watch = () -> {
            ServerPlayer q = PlayTour.player();
            StringBuilder b = new StringBuilder();
            for (WyrmShadow s : level.getEntitiesOfClass(WyrmShadow.class, q.getBoundingBox().inflate(64)))
                b.append(String.format(" %.0f away%s%s,", s.distanceTo(q), s.isFlaring() ? " flaring" : "", s.getTarget() == q ? " at the player" : ""));
            PlayTour.note("SHADOWS", b.append(String.format(" potions %d, health %.0f, unseen %s", q.getInventory().countItem(Items.POTION), q.getHealth(), q.hasEffect(MobEffects.INVISIBILITY))).substring(1));
        };
    }

    private static int taken;

    private static int potions() {
        return me().getInventory().countItem(Items.POTION);
    }

    /** A Shardmole let go on plain ground at home, and one in a mine: a shard each time, and what it finds with it. */
    private static void mole() {
        level = overworld();
        Vec3 f = field(2);
        put(f);
        server("a Shardmole is let go", () -> bring(PlayUses.<Shardmole>type("shardmole"), PlayTour.player().position().add(3, 0, 0)));
        shards();
        server("down in a mine", () -> {
            for (Shardmole m : level.getEntitiesOfClass(Shardmole.class, PlayTour.player().getBoundingBox().inflate(40))) m.discard();
            BlockPos mid = BlockPos.containing(f.x, -50, f.z);
            for (BlockPos p : BlockPos.betweenClosed(mid.offset(-1, 0, -8), mid.offset(1, 2, 8))) level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            for (BlockPos p : BlockPos.betweenClosed(mid.offset(-1, -1, -8), mid.offset(1, -1, 8))) if (!level.getBlockState(p).isSolid()) level.setBlockAndUpdate(p, Blocks.DEEPSLATE.defaultBlockState());
            for (int z = -6; z <= 6; z += 6) level.setBlockAndUpdate(mid.offset(-1, 0, z), Blocks.TORCH.defaultBlockState());
            put(Vec3.atBottomCenterOf(mid));
            bring(PlayUses.<Shardmole>type("shardmole"), Vec3.atBottomCenterOf(mid.south(3)));
        });
        step("wait for the land", 60, () -> false);
        shards();
        watch = () -> {
            ServerPlayer q = PlayTour.player();
            for (Shardmole m : level.getEntitiesOfClass(Shardmole.class, q.getBoundingBox().inflate(40))) {
                BlockPos o = m.ore();
                PlayTour.note("MOLE", String.format("at %.1f %.1f %.1f, %.1f away, burrowed %s, stancing %s, pointing %s, ore %s", m.getX(), m.getY(), m.getZ(), m.distanceTo(q), m.burrowed(), m.stancing(), m.pointing(),
                        o == null ? "none" : String.format("%s %d down, %.1f across", BuiltInRegistries.BLOCK.getKey(level.getBlockState(o).getBlock()).getPath(), m.blockPosition().getY() - o.getY(), Math.hypot(o.getX() + 0.5 - m.getX(), o.getZ() + 0.5 - m.getZ()))));
            }
        };
    }

    private static void shards() {
        for (int i = 0; i < 3; i++) {
            step("give it a shard", 500, () -> {
                int had = me().getInventory().countItem(Items.AMETHYST_SHARD);
                if (since == 1) taken = had;
                if (had < taken) return true;
                Shardmole m = nearest(Shardmole.class);
                hold(2); // dug in from a stranger, it comes out for the shard
                if (m != null && !m.burrowed()) use(m, 2, 20);
                return false;
            });
            step("see what it does", 760, () -> {
                Shardmole m = nearest(Shardmole.class);
                if (m == null) return false;
                if (m.distanceTo(me()) > 5) go(m.position(), 4);
                else PlayTour.look(me(), m.position().add(0, 0.3, 0), 0.3F);
                return false;
            });
        }
    }

    /** Ground made level and bare, {@code r} blocks each way of {@code mid}, whose floor lies under it. */
    private static void clear(BlockPos mid, int r) {
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(-r, 0, -r), mid.offset(r, 7, r))) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(-r, -3, -r), mid.offset(r, -1, r))) level.setBlock(p, (p.getY() == mid.getY() - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2);
    }

    private static void set(BlockPos at, Block what) {
        level.setBlockAndUpdate(at, what.defaultBlockState());
    }

    /** What lies about within {@code r} blocks of {@code at}. */
    private static String lying(BlockPos at, int r) {
        Map<String, Integer> n = new TreeMap<>();
        for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(r))) n.merge(BuiltInRegistries.ITEM.getKey(i.getItem().getItem()).getPath(), i.getItem().getCount(), Integer::sum);
        return n.toString();
    }

    private static volatile boolean whole;
    private static volatile Mob guest;
    private static final Map<BlockPos, BlockState> built = new LinkedHashMap<>();

    /** A freed Stilled led home to a hut; a Creeper comes after the player and goes off at its wall, twice. */
    private static void stilled() {
        level = overworld();
        Vec3 f = field(4);
        BlockPos mid = BlockPos.containing(f);
        clear(mid, 14);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            boolean rim = Math.abs(x) == 3 || Math.abs(z) == 3, corner = Math.abs(x) == 3 && Math.abs(z) == 3;
            set(mid.offset(x, -1, z), Blocks.OAK_PLANKS);
            if (rim) for (int y = 0; y < 3; y++) set(mid.offset(x, y, z), corner ? Blocks.OAK_LOG : y == 0 ? Blocks.COBBLESTONE : y == 1 && (x == 0 || z == 0) ? Blocks.GLASS_PANE : Blocks.OAK_PLANKS);
            set(mid.offset(x, 3, z), Blocks.OAK_SLAB);
        }
        BlockPos door = mid.offset(0, 0, -3);
        level.setBlock(door, Blocks.OAK_DOOR.defaultBlockState(), 2);
        level.setBlock(door.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), 2);
        set(mid.offset(2, 0, 2), Blocks.CHEST);
        set(mid.offset(-2, 0, 2), Blocks.CRAFTING_TABLE);
        level.setBlockAndUpdate(mid.offset(2, 1, 0), Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        built.clear();
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(-13, -3, -13), mid.offset(13, 5, 13))) built.put(p.immutable(), level.getBlockState(p));
        put(Vec3.atBottomCenterOf(mid.offset(0, 0, -11)));
        server("a freed Stilled stands by", () -> bring(PlayUses.<Stilled>type("stilled"), Vec3.atBottomCenterOf(mid.offset(3, 0, -11))).setFree());
        step("put a lead on it", 200, () -> {
            Stilled m = nearest(Stilled.class);
            if (m != null && m.isLeashed()) return true;
            use(m, 2, 15);
            return false;
        });
        step("lead it home", 300, () -> go(Vec3.atBottomCenterOf(mid.offset(5, 0, -6)), 0.8));
        step("take the lead off", 200, () -> {
            Stilled m = nearest(Stilled.class);
            if (m == null || since < 60) return false;
            if (!m.isLeashed()) return true;
            use(m, 6, 15);
            return false;
        });
        for (int side = -1; side <= 1; side += 2) {
            BlockPos wall = mid.offset(side * 5, 0, side);
            step("wait by the wall", 300, () -> go(Vec3.atBottomCenterOf(wall), 0.6));
            int s = side;
            server("a Creeper comes", () -> {
                lure = true;
                guest = bring(EntityType.CREEPER, Vec3.atBottomCenterOf(wall.offset(s * 6, 0, 2)));
                guest.setTarget(PlayTour.player());
            });
            step("it goes off", 400, () -> {
                Creeper c = nearest(Creeper.class);
                if (since > 40 && guest != null && guest.isRemoved()) return true;
                if (c != null) PlayTour.look(me(), c.getEyePosition(), 0.3F);
                return false;
            });
            step("see it built up again", 2300, () -> {
                Stilled m = nearest(Stilled.class);
                if (since < 40) go(Vec3.atBottomCenterOf(wall.offset(s * 5, 0, -4)), 0.5);
                else if (m != null) PlayTour.look(me(), m.getEyePosition(), 0.1F);
                return since > 200 && m != null && m.load() == null && whole;
            });
        }
        watch = () -> {
            for (Stilled m : level.getEntitiesOfClass(Stilled.class, new AABB(mid).inflate(40)))
                PlayTour.note("STILLED", String.format("at %.1f %.1f %.1f, health %.0f, led %s, still to do %d, in hand %s", m.getX() - mid.getX(), m.getY() - mid.getY(), m.getZ() - mid.getZ(), m.getHealth(), m.isLeashed(), m.remembered(),
                        m.load() == null ? "nothing" : BuiltInRegistries.BLOCK.getKey(m.load().getBlock()).getPath()));
            Map<String, Integer> gone = missing(); // here, on the server: asked from the client each block waits for it
            whole = gone.isEmpty();
            PlayTour.note("HUT", "missing " + gone + " lying " + lying(mid, 20));
        };
    }

    /** What stood round the hut and doesn't now, by kind; grass gone to dirt is no loss, nor what a Stilled leaves alone: torch, door, chest. */
    private static Map<String, Integer> missing() {
        Map<String, Integer> n = new TreeMap<>();
        built.forEach((p, was) -> {
            BlockState is = level.getBlockState(p);
            if (!was.isAir() && (!was.blocksMotion() || was.hasBlockEntity() || was.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF))) return;
            if (is.getBlock() == was.getBlock() || was.isAir() && !is.isSolid() || was.is(Blocks.GRASS_BLOCK) && is.is(Blocks.DIRT) || was.is(Blocks.DIRT) && is.is(Blocks.GRASS_BLOCK)) return;
            n.merge(BuiltInRegistries.BLOCK.getKey(was.getBlock()).getPath() + (is.isAir() ? "" : ">" + BuiltInRegistries.BLOCK.getKey(is.getBlock()).getPath()), 1, Integer::sum);
        });
        return n;
    }

    /** A cane bank and some bamboo at home; a barrel put down with a hive on it, and two Crawlers from the End let go by it. */
    private static void hive() {
        level = overworld();
        BlockPos mid = BlockPos.containing(field(5));
        clear(mid, 10);
        for (int x = -4; x <= 4; x++) {
            set(mid.offset(x, -1, 5), Blocks.WATER);
            for (int y = 0; y < 3; y++) if (x != 0) set(mid.offset(x, y, 4), Blocks.SUGAR_CANE);
            for (int y = 0; y < 6; y++) if (x % 2 == 0) set(mid.offset(x, y, -5), Blocks.BAMBOO);
        }
        put(Vec3.atBottomCenterOf(mid.offset(0, 0, -2)));
        BlockPos barrel = mid;
        place(2, () -> barrel, Blocks.BARREL);
        step("put the hive on it", 100, () -> {
            PlayTour.sneak = true; // or the barrel opens
            hold(3);
            if (!Minecraft.getInstance().level.getBlockState(barrel.above()).isAir()) return true;
            if (since > 10) click(barrel);
            return false;
        });
        server("two Chorus Crawlers are let go", () -> {
            for (int i = 0; i < 2; i++) bring(PlayUses.<ChorusCrawler>type("chorus_crawler"), Vec3.atBottomCenterOf(mid.offset(4 + i, 0, -1)));
        });
        step("go and stand aside", 100, () -> {
            PlayTour.sneak = false;
            return go(Vec3.atBottomCenterOf(mid.offset(-7, 0, 0)), 0.8);
        });
        step("watch them work", 5000, () -> {
            ChorusCrawler c = nearest(ChorusCrawler.class);
            PlayTour.look(me(), c == null ? Vec3.atCenterOf(barrel) : c.position(), 0.1F);
            return false;
        });
        watch = () -> {
            StringBuilder b = new StringBuilder();
            for (ChorusCrawler c : level.getEntitiesOfClass(ChorusCrawler.class, new AABB(mid).inflate(32)))
                b.append(String.format(" at %.1f %.1f %.1f home %s holds %s;", c.getX() - mid.getX(), c.getY() - mid.getY(), c.getZ() - mid.getZ(), c.hiveDweller(), c.cut()));
            Map<String, Integer> in = new TreeMap<>();
            if (level.getBlockEntity(barrel) instanceof net.minecraft.world.Container k)
                for (int i = 0; i < k.getContainerSize(); i++) if (!k.getItem(i).isEmpty()) in.merge(BuiltInRegistries.ITEM.getKey(k.getItem(i).getItem()).getPath(), k.getItem(i).getCount(), Integer::sum);
            int cane = 0, bamboo = 0;
            for (BlockPos p : BlockPos.betweenClosed(mid.offset(-5, 0, -6), mid.offset(5, 16, 6))) {
                if (level.getBlockState(p).is(Blocks.SUGAR_CANE)) cane++;
                if (level.getBlockState(p).is(Blocks.BAMBOO)) bamboo++;
            }
            PlayTour.note("HIVE", String.format("barrel %s, standing cane %d bamboo %d, lying %s;%s", in, cane, bamboo, lying(mid, 16), b.isEmpty() ? " in the hive" : b));
        };
    }

    /** A Rasp fed on Dragon Slough and carried on the back to a green copper roof with an Armadillo's pen beside it, and let off there. */
    private static void rasp() {
        level = overworld();
        BlockPos mid = BlockPos.containing(field(6));
        clear(mid, 12);
        Block[] stages = {Blocks.OXIDIZED_CUT_COPPER, Blocks.WEATHERED_CUT_COPPER, Blocks.EXPOSED_CUT_COPPER, Blocks.OXIDIZED_COPPER};
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            boolean rim = Math.abs(x) == 2 || Math.abs(z) == 2;
            if (rim && !(z == -2 && x == 0)) for (int y = 0; y < 3; y++) set(mid.offset(x, y, z), Blocks.STONE_BRICKS);
            set(mid.offset(x, 3, z), x == 2 && z == 2 ? Blocks.WAXED_OXIDIZED_CUT_COPPER : stages[Math.floorMod(x + z, 4)]);
        }
        for (int i = -3; i <= 3; i++) for (BlockPos p : new BlockPos[] {mid.offset(7 + i, 0, -3), mid.offset(7 + i, 0, 3), mid.offset(4, 0, i), mid.offset(10, 0, i)}) set(p, Blocks.OAK_FENCE);
        put(Vec3.atBottomCenterOf(mid.offset(0, 0, -9)));
        server("a Rasp and an Armadillo", () -> {
            bring(EntityType.ARMADILLO, Vec3.atBottomCenterOf(mid.offset(7, 0, 0)));
            bring(PlayUses.<Rasp>type("rasp"), Vec3.atBottomCenterOf(mid.offset(3, 0, -9)));
        });
        step("feed it", 400, () -> {
            Rasp r = nearest(Rasp.class);
            if (r != null && r.friend() != null) return true;
            use(r, 2, 15);
            return false;
        });
        step("carry it over", 300, () -> since > 60 && go(Vec3.atBottomCenterOf(mid.offset(0, 0, -5)), 0.6));
        step("let it off", 120, () -> {
            PlayTour.sneak = true;
            PlayTour.look(me(), me().getEyePosition().add(0, 5, 0.1), 0.5F);
            Rasp r = nearest(Rasp.class);
            return r != null && r.mode() != Rasp.CARRIED;
        });
        step("watch it work", 5000, () -> {
            PlayTour.sneak = false;
            if (since < 40) go(Vec3.atBottomCenterOf(mid.offset(-3, 0, -7)), 0.6);
            Rasp r = nearest(Rasp.class);
            if (r != null) PlayTour.look(me(), r.position(), 0.1F);
            return false;
        });
        watch = () -> {
            Map<String, Integer> roof = new TreeMap<>();
            for (BlockPos p : BlockPos.betweenClosed(mid.offset(-2, 3, -2), mid.offset(2, 3, 2))) roof.merge(BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()).getPath(), 1, Integer::sum);
            StringBuilder b = new StringBuilder();
            for (Rasp r : level.getEntitiesOfClass(Rasp.class, new AABB(mid).inflate(64)))
                b.append(String.format(" Rasp at %.1f %.1f %.1f mode %d;", r.getX() - mid.getX(), r.getY() - mid.getY(), r.getZ() - mid.getZ(), r.mode()));
            for (Armadillo a : level.getEntitiesOfClass(Armadillo.class, new AABB(mid).inflate(32))) b.append(String.format(" Armadillo at %.1f %.1f, rolled up %s;", a.getX() - mid.getX(), a.getZ() - mid.getZ(), a.isScared()));
            PlayTour.note("RASP", roof + b.toString() + " lying " + lying(mid, 16));
        };
    }

    /** Three moths over a small field at night, and the same field without any a way off. */
    private static void moths() {
        level = overworld();
        BlockPos at = BlockPos.containing(field(3)), other = at.offset(0, 0, 44);
        PlayTour.home = Vec3.atBottomCenterOf(at);
        for (BlockPos o : new BlockPos[] {at, other}) {
            for (BlockPos p : BlockPos.betweenClosed(o.offset(-5, -2, -5), o.offset(5, 8, 5))) level.setBlock(p, p.getY() < o.getY() - 1 ? Blocks.DIRT.defaultBlockState() : p.getY() < o.getY() ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                level.setBlock(o.offset(x, -1, z), x == 0 && z == 0 ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), 2);
                if (x != 0 || z != 0) level.setBlock(o.offset(x, 0, z), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 1), 2);
            }
        }
        peaceful = true;
        level.getServer().setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
        put(Vec3.atBottomCenterOf(at.offset(0, 0, -5)));
        server("three moths are let go", () -> {
            for (int i = 0; i < 3; i++) bring(PlayUses.<ChorusMoth>type("chorus_moth"), Vec3.atBottomCenterOf(at.offset(i * 2 - 2, 3, 0)));
        });
        step("a night by the field", 2400, () -> {
            ChorusMoth m = nearest(ChorusMoth.class);
            PlayTour.look(me(), m == null ? Vec3.atCenterOf(at) : m.position(), 0.1F);
            return false;
        });
        watch = () -> {
            if (level.getGameTime() % 100 != 0) return;
            StringBuilder b = new StringBuilder();
            for (ChorusMoth m : level.getEntitiesOfClass(ChorusMoth.class, new AABB(at).inflate(48))) b.append(String.format(" %.0f %.1f %.0f%s,", m.getX() - at.getX(), m.getY() - at.getY(), m.getZ() - at.getZ(), m.resting() ? " rests" : ""));
            PlayTour.note("FIELD", "with moths " + ages(at) + ", without " + ages(other) + "; moths at" + b);
        };
    }

    private static int ages(BlockPos o) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-4, 0, -4), o.offset(4, 0, 4))) if (level.getBlockState(p).is(Blocks.WHEAT)) n += level.getBlockState(p).getValue(CropBlock.AGE);
        return n;
    }
}
