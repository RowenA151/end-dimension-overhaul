package io.github.rowena151.endoverhaul.gametest;

import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ground a creature's pastimes are tried and filmed on: a shelf {@link #DROP} blocks up with a brink on +x, a wall on -x,
 * a step, a boulder, a chorus plant, a patch of Breath Moss and a little pool of tears. Positions are from the middle of its top.
 */
public final class PastimeYard {
    private PastimeYard() {}

    public static final int DROP = 5, BRINK = 4, WALL = -5;

    /** Hands every block of it to {@code set}, the air over it too. */
    public static void lay(BiConsumer<BlockPos, BlockState> set) {
        BlockState stone = Blocks.END_STONE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(-12, -DROP - 1, -12, 12, 9, 12)) {
            int x = p.getX(), y = p.getY(), z = p.getZ();
            boolean wall = x <= WALL && y < 4, shelf = x <= BRINK && y < 0, bottom = y == -DROP - 1;
            set.accept(p.immutable(), wall || shelf || bottom ? stone : air);
        }
        set.accept(new BlockPos(-2, 0, 5), stone); // a boulder
        set.accept(new BlockPos(-3, 0, 5), stone);
        set.accept(new BlockPos(-3, 1, 5), stone);
        for (int x = 0; x < 3; x++) for (int z = 4; z < 6; z++) set.accept(new BlockPos(x, -1, z), ModBloom.BREATH_MOSS.get().defaultBlockState());
        for (int x = -4; x < -2; x++) for (int z = 8; z < 10; z++) set.accept(new BlockPos(x, -1, z), ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
        for (int y = 0; y < 3; y++) set.accept(new BlockPos(3, y, 6), Blocks.CHORUS_PLANT.defaultBlockState()
                .setValue(net.minecraft.world.level.block.PipeBlock.UP, true).setValue(net.minecraft.world.level.block.PipeBlock.DOWN, true));
        set.accept(new BlockPos(3, 3, 6), Blocks.CHORUS_FLOWER.defaultBlockState());
        for (int x = -2; x < 0; x++) for (int z = -3; z < -1; z++) set.accept(new BlockPos(x, -1, z), Blocks.SCULK.defaultBlockState());
        set.accept(new BlockPos(1, 0, -4), io.github.rowena151.endoverhaul.registry.ModShelf.SHELF_CRYSTAL_CLUSTER.get().defaultBlockState());
        for (int y = 1; y < 3; y++) for (int z = -5; z < -3; z++) set.accept(new BlockPos(WALL, y, z), Blocks.MAGENTA_STAINED_GLASS.defaultBlockState()); // a window
        set.accept(new BlockPos(-2, 0, -6), io.github.rowena151.endoverhaul.registry.ModEndStone.FIRST_URN.get().defaultBlockState());
        set.accept(new BlockPos(-4, 0, -7), stone); // a lamp on a stone
        set.accept(new BlockPos(-4, 1, -7), Blocks.END_ROD.defaultBlockState());
    }

    /** Sets one of those whose first state has none of this going: the free ones' ({@code free_...}) want one that is free, a Shellward's one that is awake. */
    public static void ready(net.minecraft.world.entity.Mob mob, String clip) {
        if (mob instanceof io.github.rowena151.endoverhaul.entity.Shellward s) s.wake(null);
        if (mob instanceof io.github.rowena151.endoverhaul.custodian.Custodian c) c.setDomainKey(io.github.rowena151.endoverhaul.city.EndCities.NO_DOMAIN); // the ground may lie in a dead one, and there it falls apart
        if (mob instanceof io.github.rowena151.endoverhaul.crawler.SeamCrawler) // the tests run by day, and light would drive it off whatever it is at
            mob.goalSelector.removeAllGoals(g -> g.getClass().getSimpleName().equals("FleeLightGoal"));
        if (mob instanceof io.github.rowena151.endoverhaul.prey.ChorusMoth m) m.setResting(clip.startsWith("rest_")); // or it would have to happen on a perch first
        PastimeCast.dress(mob, clip);
        if (mob instanceof io.github.rowena151.endoverhaul.brewer.EndBrewer) { // so slow that it only does what is at hand
            BlockPos by = switch (clip) {
                case "edge_peer", "edge_look" -> new BlockPos(2, 0, 0);
                case "wall_rub", "wall_lean" -> new BlockPos(-2, 0, 0);
                case "herb_taste" -> new BlockPos(1, 0, 1);
                case "tear_dip", "pool_wash" -> new BlockPos(-1, 0, 7);
                case "stone_rest" -> new BlockPos(-1, 0, 1);
                default -> BlockPos.ZERO;
            };
            mob.moveTo(mob.getX() + by.getX(), mob.getY(), mob.getZ() + by.getZ(), mob.getYRot(), 0);
        }
        if (mob instanceof io.github.rowena151.endoverhaul.city.CityKin k && !clip.startsWith("free_")) { // on a chain: only what is in reach of it
            double x = switch (clip) {
                case "lamp_lower", "brink_haul" -> 2.5;
                case "wall_light", "muzzle_rub" -> -2.5;
                default -> 0;
            };
            double z = clip.equals("muzzle_reach") ? 2 : 0;
            if (x != 0 || z != 0) {
                k.moveTo(k.getX() + x, k.getY(), k.getZ() + z, k.getYRot(), 0);
                k.setHome(k.blockPosition());
            }
        }
        if (!clip.startsWith("free_")) return;
        if (mob instanceof io.github.rowena151.endoverhaul.stilled.Stilled s) s.setFree();
        if (mob instanceof io.github.rowena151.endoverhaul.city.CityKin k) k.setOpen();
    }

    /** The same for those that swim on the tears, which come up to its middle: a sea of them two deep with a stone rim, and a floe in it on +x. */
    public static void sea(BiConsumer<BlockPos, BlockState> set) {
        for (BlockPos p : BlockPos.betweenClosed(-13, -4, -13, 13, 9, 13)) {
            int x = p.getX(), y = p.getY(), z = p.getZ();
            boolean rim = Math.abs(x) == 13 || Math.abs(z) == 13, floe = x > 6 && x < 11 && z > -3 && z < 5 && y > -3;
            set.accept(p.immutable(), (y >= 0 ? Blocks.AIR : y < -2 || rim || floe ? Blocks.END_STONE : ModFluids.VOID_TEARS_BLOCK.get()).defaultBlockState());
        }
    }

    /** For those that swim, or fly among stones: a floor, a pillar, a boulder and a ledge, under water (in glass) or in the open air. */
    public static void tank(boolean wet, BiConsumer<BlockPos, BlockState> set) {
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(-9, -2, -9, 9, 9, 9)) {
            int x = p.getX(), y = p.getY(), z = p.getZ();
            boolean glass = wet && y >= 0 && y < 9 && (Math.abs(x) == 9 || Math.abs(z) == 9);
            set.accept(p.immutable(), y < 0 ? stone : glass ? Blocks.GLASS.defaultBlockState() : (wet && y < 8 ? Blocks.WATER : Blocks.AIR).defaultBlockState());
        }
        for (int y = 0; y < 5; y++) for (int z = 3; z < 5; z++) set.accept(new BlockPos(3, y, z), stone);
        set.accept(new BlockPos(-4, 0, 3), stone);
        set.accept(new BlockPos(-4, 0, 4), stone);
        set.accept(new BlockPos(-5, 0, 4), stone);
        for (int x = -6; x < -3; x++) set.accept(new BlockPos(x, 5, 6), stone);
    }

    /** The one that is at home in {@link #tank}, not on the shelf. */
    public static boolean swims(net.minecraft.world.entity.Entity e) {
        return e instanceof io.github.rowena151.endoverhaul.waterkin.WaterKin || e instanceof io.github.rowena151.endoverhaul.skylife.Skyfish;
    }

    /** Puts one of {@code type} down where it can do {@code clip}; {@code middle} is the middle of the yard, on its ground. */
    public static net.minecraft.world.entity.Mob actor(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.EntityType<?> type, String clip, net.minecraft.world.phys.Vec3 middle) {
        if (type == io.github.rowena151.endoverhaul.registry.ModLith.LITH.get()) {
            long now = level.getGameTime();
            var lane = io.github.rowena151.endoverhaul.lith.LithLanes.get(level).add(middle.add(-28, 4, 2), middle.add(32, 4, 2),
                    io.github.rowena151.endoverhaul.lith.LithVariant.SHELF, 100, now - io.github.rowena151.endoverhaul.lith.Lith.GROW_TICKS);
            lane.held = now - io.github.rowena151.endoverhaul.lith.LithPath.clockFor(lane.length(), io.github.rowena151.endoverhaul.config.EndOverhaulConfig.lithSpeed(),
                    io.github.rowena151.endoverhaul.config.EndOverhaulConfig.lithPause(), 0.45, true);
            return io.github.rowena151.endoverhaul.lith.LithManager.spawn(level, lane, now, false);
        }
        var it = (net.minecraft.world.entity.Mob) type.create(level);
        BlockPos from = BlockPos.ZERO;
        if (it instanceof io.github.rowena151.endoverhaul.pond.TearCube c) {
            if (clip.equals("rim_taste")) c.setSize(io.github.rowena151.endoverhaul.config.TearCubeConfig.drinkCap(), true);
            from = switch (clip) { // it goes no great way for anything
                case "lip_spill" -> new BlockPos(3, 0, 0);
                case "wall_squash" -> new BlockPos(-3, 0, 0);
                case "rim_taste" -> new BlockPos(-3, 0, 7);
                default -> BlockPos.ZERO;
            };
        }
        if (it instanceof io.github.rowena151.endoverhaul.pond.TearFrog) from = switch (clip) {
            case "brink_peek" -> new BlockPos(2, 0, 0);
            case "flank_rub", "wall_croak" -> new BlockPos(-3, 0, 0);
            case "moss_dig" -> new BlockPos(0, 0, 3);
            case "rim_slide" -> new BlockPos(-1, 0, 7);
            default -> BlockPos.ZERO;
        };
        double up = swims(it) ? 2.2 : 0;
        if (it instanceof io.github.rowena151.endoverhaul.mote.VoidMote) { // by the lamp
            from = clip.equals("beat_listen") ? new BlockPos(-3, 1, -6) : BlockPos.ZERO;
            up = 1;
        }
        it.moveTo(middle.x + from.getX(), middle.y + from.getY() + up, middle.z + from.getZ(), swims(it) ? 110 : 160, 0);
        it.setYBodyRot(it.getYRot());
        it.setYHeadRot(it.getYRot());
        it.setPersistenceRequired();
        ready(it, clip);
        level.addFreshEntity(it);
        return it;
    }

    /** Takes it away again, and a Lith's lane with it. */
    public static void remove(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.Mob it) {
        if (it instanceof io.github.rowena151.endoverhaul.lith.Lith l) io.github.rowena151.endoverhaul.lith.LithLanes.get(level).removeLane(l.laneId());
        it.discard();
    }
}
