package io.github.rowena151.endoverhaul.city;

import io.github.rowena151.endoverhaul.config.StilledConfig;
import io.github.rowena151.endoverhaul.config.WickConfig;
import io.github.rowena151.endoverhaul.config.YokedConfig;
import io.github.rowena151.endoverhaul.domain.DomainRegistry;
import io.github.rowena151.endoverhaul.domain.DomainState;
import io.github.rowena151.endoverhaul.registry.ModCityFolk;
import io.github.rowena151.endoverhaul.stilled.Stilled;
import io.github.rowena151.endoverhaul.wick.Wick;
import io.github.rowena151.endoverhaul.yoked.Yoked;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Who stands in an End City's rooms as it is placed: at most one to a room, one of the Stilled or a
 * Wick, held in a Domain City and already free in a Decaying one; and one of the Yoked at the city's foot. Its spot comes from the seed and the room's template alone, so every chunk of the
 * room agrees on it and only the one that holds it places it. And by the treasure of some, a Shellward. World gen: thread safe, never touches the server level.
 */
public final class CityFolk {
    private CityFolk() {}

    private static final Set<String> ROOMS = Set.of("base_floor", "second_floor_1", "second_floor_2", "third_floor_1", "third_floor_2");
    /** Salts of the seed's rolls for this (CityState.roll). */
    private static final int CHANCE = 70, SPOT = 71, TURN = 72, LADEN = 73, WICK = 74, YOKED = 75, YOKED_SIDE = 76, WARD = 77, WARD_CHEST = 78;
    /** Share of the held ones first met with a block already in their hands. */
    private static final double LADEN_SHARE = 0.4;
    /** Each room template's open floor, in its own coordinates; a template goes when its resources are reloaded. */
    private static final Map<StructureTemplate, List<BlockPos>> FLOORS = Collections.synchronizedMap(new WeakHashMap<>());

    private static final Map<StructureTemplate, List<BlockPos>> CHESTS = Collections.synchronizedMap(new WeakHashMap<>());

    /** {@code cityAt}: where the whole city stands, which decides whose it is; its outer rooms can lie past the domain's edge. {@code yard}: it has one for its Yoked ({@link CityYard}). */
    public static void place(WorldGenLevel level, String name, StructureTemplate template, BlockPos at, BlockPos cityAt, StructurePlaceSettings settings, CityState state, boolean yard) {
        // A city's houses up on its bridges stand on a base floor too, and one can stand right over the first: only that one is its foot.
        if (!yard && name.equals("base_floor") && at.getY() == cityAt.getY() && at.getX() >> 4 == cityAt.getX() >> 4 && at.getZ() >> 4 == cityAt.getZ() >> 4) atItsFoot(level, template, at, cityAt, settings, state);
        byTheTreasure(level, name, template, at, settings);
        if (!ROOMS.contains(name)) return;
        long seed = level.getSeed();
        int x = at.getX(), y = at.getY(), z = at.getZ();
        boolean decaying = state == CityState.DECAYING;
        boolean stilled = CityState.roll(seed, x, y, z, CHANCE) < (decaying ? StilledConfig.decayedRoomChance() : StilledConfig.roomChance());
        if (!stilled && CityState.roll(seed, x, y, z, WICK) >= (decaying ? WickConfig.decayedRoomChance() : WickConfig.roomChance())) return;
        BlockPos local = standing(seed, name, template, at);
        if (local == null) return;
        BlockPos spot = at.offset(StructureTemplate.calculateRelativePosition(settings, local));
        if (settings.getBoundingBox() != null && !settings.getBoundingBox().isInside(spot)) return;
        // The template's own floor can be gone (a decayed city) or something can have been put on it (a vault, an altar).
        if (!level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)) return;
        for (int i = 0; i < 3; i++) if (!level.getBlockState(spot.above(i)).isAir()) return;
        long keeper = EndCities.nearestKey(seed, cityAt.getX(), cityAt.getZ());
        PathfinderMob who;
        if (stilled) {
            Stilled s = ModCityFolk.STILLED.get().create(level.getLevel());
            if (s == null) return;
            s.setHome(spot);
            if (decaying) s.setFree();
            else {
                s.setDomainKey(keeper);
                if (CityState.roll(seed, x, y, z, LADEN) < LADEN_SHARE) s.setCarrying(true);
            }
            who = s;
        } else {
            Wick w = ModCityFolk.WICK.get().create(level.getLevel());
            if (w == null) return;
            w.setHome(spot);
            if (decaying) w.setOpen();
            else w.setDomainKey(keeper);
            who = w;
        }
        who.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, (float) (CityState.roll(seed, x, y, z, TURN) * 360), 0);
        level.addFreshEntity(who);
    }

    /** The one spot (local to its template) where a room's keeper or Wick stands, if it has one; null: nobody can stand there. */
    @Nullable
    public static BlockPos standing(long seed, String name, StructureTemplate template, BlockPos at) {
        if (!ROOMS.contains(name)) return null;
        List<BlockPos> floor = FLOORS.computeIfAbsent(template, t -> floor(t, name));
        return floor.isEmpty() ? null : floor.get((int) (CityState.roll(seed, at.getX(), at.getY(), at.getZ(), SPOT) * floor.size()));
    }

    /**
     * One of the Yoked on level ground outside the city's lowest room, on the first of eight sides (from a rolled one) that
     * has any. The chunk with the room's corner decides for them all; they lie within a chunk of it, which generation may read.
     */
    private static void atItsFoot(WorldGenLevel level, StructureTemplate template, BlockPos at, BlockPos cityAt, StructurePlaceSettings settings, CityState state) {
        if (settings.getBoundingBox() != null && !settings.getBoundingBox().isInside(at)) return;
        long seed = level.getSeed();
        int x = at.getX(), y = at.getY(), z = at.getZ();
        boolean decaying = state == CityState.DECAYING;
        if (CityState.roll(seed, x, y, z, YOKED) >= (decaying ? YokedConfig.decayedCityChance() : YokedConfig.cityChance())) return;
        BlockPos middle = at.offset(StructureTemplate.calculateRelativePosition(settings, new BlockPos(template.getSize().getX() / 2, 0, template.getSize().getZ() / 2)));
        int from = (int) (CityState.roll(seed, x, y, z, YOKED_SIDE) * 8);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * (from + i);
            BlockPos spot = level(level, middle.offset((int) Math.round(9.5 * Math.cos(a)), 0, (int) Math.round(9.5 * Math.sin(a))));
            if (spot == null || Math.abs(spot.getX() - x) > 16 || Math.abs(spot.getZ() - z) > 16) continue;
            Yoked k = ModCityFolk.YOKED.get().create(level.getLevel());
            if (k == null) return;
            k.setHome(spot);
            if (decaying) k.setOpen();
            else k.setDomainKey(EndCities.nearestKey(seed, cityAt.getX(), cityAt.getZ()));
            k.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, (float) Math.toDegrees(a) + 90, 0); // side on to the wall
            level.addFreshEntity(k);
            return;
        }
    }

    /**
     * A Shellward, shut, beside the vault of a room built round one: the surveyors who boxed them left them by what they
     * meant to come back for. It stands with its back to the wall if it can, and looks out over the room.
     */
    private static void byTheTreasure(WorldGenLevel level, String name, StructureTemplate template, BlockPos at, StructurePlaceSettings settings) {
        double chance = io.github.rowena151.endoverhaul.config.EndFolkConfig.wardCity();
        List<BlockPos> chests = CHESTS.computeIfAbsent(template, CityFolk::chests);
        long seed = level.getSeed();
        int x = at.getX(), y = at.getY(), z = at.getZ();
        if (chests.isEmpty() || CityState.roll(seed, x, y, z, WARD) >= chance) return;
        BlockPos chest = at.offset(StructureTemplate.calculateRelativePosition(settings, chests.get((int) (CityState.roll(seed, x, y, z, WARD_CHEST) * chests.size()))));
        if (settings.getBoundingBox() != null && !settings.getBoundingBox().isInside(chest)) return;
        byTheVault(level, chest);
    }

    /** One by the vault of a room of the city's own, by the same chance. In the chunk that holds the vault. */
    static void keepVault(WorldGenLevel level, BlockPos room, BlockPos vault) {
        if (CityState.roll(level.getSeed(), room.getX(), room.getY(), room.getZ(), WARD) < io.github.rowena151.endoverhaul.config.EndFolkConfig.wardCity()) byTheVault(level, vault);
    }

    /** The same by the vault at {@code chest}, in the chunk being placed: from its own cell and the ones touching it, which generation may read from any chunk. */
    private static void byTheVault(WorldGenLevel level, BlockPos chest) {
        if (!level.getBlockState(chest).is(io.github.rowena151.endoverhaul.endfolk.ShulkerKin.MINDS)) return; // a vault stands there now, or time took it
        BlockPos best = null;
        int most = -1;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = chest.relative(d);
            if (!level.getBlockState(p).isAir() || !level.getBlockState(p.above()).isAir() || !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) continue;
            int walls = 0;
            for (Direction w : Direction.Plane.HORIZONTAL) if (level.getBlockState(p.relative(w)).isSolidRender(level, p.relative(w))) walls++;
            if (walls > most) {
                most = walls;
                best = p;
            }
        }
        if (best == null) return;
        Direction out = Direction.SOUTH;
        for (Direction d : Direction.Plane.HORIZONTAL)
            if (level.getBlockState(best.relative(d)).isAir()) {
                out = d;
                if (level.getBlockState(best.relative(d.getOpposite())).isSolidRender(level, best.relative(d.getOpposite()))) break;
            }
        io.github.rowena151.endoverhaul.entity.Shellward.place(level, best, out);
    }

    /** Puts somebody where a room of the city's own has them ({@link CityPlan#folk}), in the chunk that holds their spot. */
    static void settle(WorldGenLevel level, CityPlan.Someone one, BlockPos spot, net.minecraft.world.level.block.Rotation turn, BlockPos cityAt, CityState state, net.minecraft.world.level.levelgen.structure.BoundingBox chunk) {
        if (!chunk.isInside(spot)) return;
        long seed = level.getSeed();
        boolean decaying = state == CityState.DECAYING;
        if (one.who() == CityPlan.Who.SENTRY) {
            if (!level.getBlockState(spot).isAir()) return;
            if (decaying) {
                EndCities.decayingMarker("Sentry", spot, level, net.minecraft.util.RandomSource.create(seed ^ spot.asLong()), chunk, new StructurePlaceSettings());
                return;
            }
            var shulker = net.minecraft.world.entity.EntityType.SHULKER.create(level.getLevel());
            if (shulker == null) return;
            shulker.setPos(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5); // as the game's own markers do
            level.addFreshEntity(shulker);
            return;
        }
        if (!level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)) return;
        for (int i = 0; i < 3; i++) if (!level.getBlockState(spot.above(i)).getCollisionShape(level, spot.above(i)).isEmpty()) return;
        long keeper = EndCities.nearestKey(seed, cityAt.getX(), cityAt.getZ());
        PathfinderMob who;
        switch (one.who()) {
            case STILLED -> {
                Stilled s = ModCityFolk.STILLED.get().create(level.getLevel());
                if (s == null) return;
                s.setHome(spot);
                if (decaying) s.setFree();
                else {
                    s.setDomainKey(keeper);
                    if (CityState.roll(seed, spot.getX(), spot.getY(), spot.getZ(), LADEN) < LADEN_SHARE) s.setCarrying(true);
                }
                who = s;
            }
            case WICK -> {
                Wick w = ModCityFolk.WICK.get().create(level.getLevel());
                if (w == null) return;
                w.setHome(spot);
                if (decaying) w.setOpen();
                else w.setDomainKey(keeper);
                who = w;
            }
            default -> {
                Yoked k = ModCityFolk.YOKED.get().create(level.getLevel());
                if (k == null) return;
                k.setHome(spot);
                if (decaying) k.setOpen();
                else k.setDomainKey(keeper);
                who = k;
            }
        }
        who.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, one.yaw() + turn.ordinal() * 90, 0);
        level.addFreshEntity(who);
    }

    /** Where a template's treasure chests stand, in its own coordinates. */
    private static List<BlockPos> chests(StructureTemplate t) {
        List<BlockPos> out = new ArrayList<>(blocks(t, Blocks.CHEST));
        Collections.sort(out);
        return List.copyOf(out);
    }

    /** The ground at {@code near}'s column if three blocks by three of it are level there and open for three above; null: not so. */
    @Nullable
    private static BlockPos level(WorldGenLevel level, BlockPos near) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, near.getX(), near.getZ());
        if (top < near.getY() - 8 || top > near.getY() + 5) return null;
        BlockPos spot = near.atY(top);
        for (BlockPos p : BlockPos.betweenClosed(spot.offset(-1, 0, -1), spot.offset(1, 0, 1))) {
            if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return null;
            for (int i = 0; i < 3; i++) if (!level.getBlockState(p.above(i)).getCollisionShape(level, p.above(i)).isEmpty()) return null;
        }
        return spot;
    }

    /** The domain key of one no dragon keeps. */
    public static final long NOBODY = Long.MAX_VALUE;

    /** Whether the dragon of domain {@code key} still holds what is in its cities. Out in the Wastes none does. */
    public static boolean dragonHolds(ServerLevel sl, long key) {
        if (key == EndCities.NO_DOMAIN) return false;
        DomainRegistry.Entry e = DomainRegistry.get(sl.getServer()).peek(key);
        return e == null || e.state() == DomainState.ACTIVE;
    }

    /**
     * Whether the storey over a room, placed after it, builds its stair through this column (local to the room), or it is
     * the base floor's middle, kept open for what a city holds under it.
     */
    private static boolean stairwell(String room, int x, int z) {
        // where a tower on the house has the crystal of its beam (CityBeamPiece): any house may carry one
        if (x >= 4 && x <= 7 && z >= 4 && z <= 7) return true;
        if (room.equals("base_floor")) return x >= 3 && x <= 5 && z >= 3 && z <= 5 || z == 2 && (x == 3 || x == 6 || x == 7) || x == 7 && (z == 3 || z == 4) || x == 6 && z == 4;
        return room.startsWith("second_floor") && z == 9 && x >= 2 && x <= 8;
    }

    /** Where one could stand in a room: on its purpur floor with air over it, a wall on every side of it, and off the way up. */
    static List<BlockPos> floor(StructureTemplate t, String room) {
        Set<BlockPos> air = blocks(t, Blocks.AIR), walls = blocks(t, Blocks.END_STONE_BRICKS);
        List<BlockPos> out = new ArrayList<>();
        int top = t.getSize().getY();
        for (BlockPos p : blocks(t, Blocks.PURPUR_BLOCK)) {
            boolean open = p.getY() + 3 < top;
            for (int i = 1; i <= 3 && open; i++) open = air.contains(p.above(i));
            if (!open || stairwell(room, p.getX(), p.getZ())) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) open &= walled(p.above(), d, air, walls);
            if (open) out.add(p.above());
        }
        Collections.sort(out); // the same order whatever order the template lists its blocks in
        return List.copyOf(out);
    }

    private static boolean walled(BlockPos from, Direction d, Set<BlockPos> air, Set<BlockPos> walls) {
        BlockPos p = from;
        while (air.contains(p)) p = p.relative(d);
        return walls.contains(p);
    }

    private static Set<BlockPos> blocks(StructureTemplate t, Block b) {
        Set<BlockPos> out = new HashSet<>();
        for (var info : t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), b)) out.add(info.pos().immutable());
        return out;
    }
}
