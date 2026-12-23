package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.EndOverhaul;
import io.github.rowena151.endoverhaul.block.EndRespawnAnchorBlock;
import io.github.rowena151.endoverhaul.config.WaypostConfig;
import io.github.rowena151.endoverhaul.lattice.ClusterLattice;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModFirst;
import io.github.rowena151.endoverhaul.registry.ModLith;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import io.github.rowena151.endoverhaul.registry.ModWayposts;
import io.github.rowena151.endoverhaul.worldgen.WaypostSites;
import java.util.OptionalInt;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A Waypost (Ribbons landmark, change plan Dec 21; rebuilt Dec 23 after Rowen's "something must have made these"): the
 * First's light on their long road, raised where one strip crosses over another, so a walker could change strips and see
 * from there where the road goes on. A 5x5 tower of End Stone Brick with purpur corners and courses: careful at the foot, rougher
 * the higher it goes, because their hands were closing. A stair winds round a middle column from the bottom door, through a door
 * onto the upper strip, to the lantern with its kept End Respawn Anchor; a rod under the lantern points to the next well.
 * At its foot is the halt: a bench, a stone light and now and then an urn for whoever came next. Each tower ended in one of
 * three ways ({@link #form}): still lit, dark with its roof fallen in, or never finished. Endermen still walk the road:
 * a worn track leads from both doors, and blocks they took out of the wall stand where they put them down.
 * The plan is {@link WaypostLayout}; the lie of the land comes from the seed ({@link WaypostSites#walk}) when the piece is made.
 */
public class WaypostPiece extends BuildPiece {
    private final int door, upper, lift;
    private final boolean hasWell;
    private final int wellX, wellZ;
    /** How the tower ended: still lit, dark with its roof fallen in, never finished. */
    public static final int LIT = 0, DARK = 1, UNFINISHED = 2;
    /** No ground there. */
    private static final int NONE = Integer.MIN_VALUE;
    /** The first block of a way past its door's landing. */
    private static final int WAY = 5;
    private static final ResourceKey<LootTable> URN = ResourceKey.create(Registries.LOOT_TABLE, EndOverhaul.id("pots/waypost"));
    private int form;
    /** The ground's walk (relative y of a walker's feet) along the middle of each door's way, from {@link #WAY} out; ends where the strip does. */
    private int[] lowerWay = {}, upperWay = {};
    /** Which of {@link #SIDES} the halt lies on; -1: no room for one. */
    private int halt = -1;

    /** {@code origin}: the tower's middle column on the lower strip's walk. */
    public WaypostPiece(BlockPos origin, long seed, int door, int upper, int lift, boolean hasWell, int wellX, int wellZ) {
        super(ModWayposts.WAYPOST_PIECE.get(), origin, seed, box(origin, upper, lift));
        this.door = door;
        this.upper = upper;
        this.lift = lift;
        this.hasWell = hasWell;
        this.wellX = wellX;
        this.wellZ = wellZ;
        double roll = rand(7);
        form = roll < WaypostConfig.darkShare() ? DARK : roll < WaypostConfig.darkShare() + WaypostConfig.unfinishedShare() ? UNFINISHED : LIT;
    }

    public WaypostPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModWayposts.WAYPOST_PIECE.get(), tag);
        this.door = tag.getInt("door");
        this.upper = tag.getInt("upper");
        this.lift = tag.getInt("lift");
        this.hasWell = tag.getBoolean("hasWell");
        this.wellX = tag.getInt("wellX");
        this.wellZ = tag.getInt("wellZ");
        this.form = tag.getInt("form");
        this.lowerWay = tag.getIntArray("lowerWay");
        this.upperWay = tag.getIntArray("upperWay");
        this.halt = tag.getInt("halt");
    }

    /** The piece for a seeded site, lying as its strips do. */
    public static WaypostPiece of(WaypostSites.Site s, long seed, int lift, ClusterLattice l) {
        return new WaypostPiece(new BlockPos(s.x(), s.floor(), s.z()), seed, s.door(), s.upper() - s.floor(), lift, s.hasWell(), s.wellX(), s.wellZ())
                .lying((x, y, z) -> WaypostSites.walk(l, x, z, y, 5));
    }

    /** Where a walker stands at column (x, z), near y; empty when there is no ground there. World coordinates. */
    public interface Ground {
        OptionalInt walk(int x, int y, int z);
    }

    /** Lays the ways from the doors and the halt out on the ground. Call it once, before the piece is built. */
    public WaypostPiece lying(Ground ground) {
        WaypostLayout plan = layout();
        lowerWay = way(ground, plan.lowerDoor(), 0);
        upperWay = way(ground, plan.upperDoor(), plan.upperSill() + 1);
        for (int k = 0; k < 4 && halt < 0; k++) {
            int side = ((int) (rand(8) * 4) + k) & 3;
            int[] d = SIDES[side], lo = plan.lowerDoor();
            if (d[0] == lo[0] && d[1] == lo[1]) continue;
            boolean room = true;
            for (int a = -1; a <= 2 && room; a++)
                for (int out = 3; out <= 5 && room; out++) {
                    int h = walk(ground, d[0] * out - d[1] * a, 0, d[1] * out + d[0] * a);
                    room = h != NONE && Math.abs(h) <= 2;
                }
            if (room) halt = side;
        }
        int[] lo = plan.lowerDoor(), up = plan.upperDoor();
        reach(lo, lowerWay);
        reach(up, upperWay);
        return this;
    }

    private void reach(int[] out, int[] way) {
        int end = WAY + way.length, low = 0;
        for (int h : way) low = Math.min(low, h);
        for (int a = -5; a <= 5; a += 10) boundingBox.encapsulate(at(out[0] * end + out[1] * a, low - 6, out[1] * end + out[0] * a));
    }

    private int walk(Ground ground, int x, int y, int z) {
        OptionalInt h = ground.walk(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
        return h.isPresent() ? h.getAsInt() - origin.getY() : NONE;
    }

    private int[] way(Ground ground, int[] out, int feet) {
        int[] all = new int[WaypostConfig.trackLength()];
        int n = 0;
        for (int at = feet; n < all.length; n++) {
            int h = walk(ground, out[0] * (WAY + n), at, out[1] * (WAY + n));
            if (h == NONE) break;
            all[n] = h;
            at = h;
        }
        return java.util.Arrays.copyOf(all, n);
    }

    /** How this tower ended: {@link #LIT}, {@link #DARK} or {@link #UNFINISHED}. */
    public int form() {
        return form;
    }

    /** The way (dx, dz) from the tower the halt lies; null without one. */
    @Nullable
    public int[] haltSide() {
        return halt < 0 ? null : SIDES[halt].clone();
    }

    /** This piece, ended as {@code form} (tours and tests). */
    public WaypostPiece ending(int form) {
        this.form = form;
        return this;
    }

    private static BoundingBox box(BlockPos o, int upper, int lift) {
        int top = new WaypostLayout(0, upper, lift).lantern + 9;
        return new BoundingBox(o.getX() - 7, o.getY() - 7, o.getZ() - 7, o.getX() + 7, o.getY() + top, o.getZ() + 7);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("door", door);
        tag.putInt("upper", upper);
        tag.putInt("lift", lift);
        tag.putBoolean("hasWell", hasWell);
        tag.putInt("wellX", wellX);
        tag.putInt("wellZ", wellZ);
        tag.putInt("form", form);
        tag.putIntArray("lowerWay", lowerWay);
        tag.putIntArray("upperWay", upperWay);
        tag.putInt("halt", halt);
    }

    public BlockPos origin() {
        return origin;
    }

    public WaypostLayout layout() {
        return new WaypostLayout(door, upper, lift);
    }

    /** Where the anchor stands (world position). */
    public BlockPos anchorPos() {
        return origin.offset(0, layout().lantern, 0);
    }

    /** The way (dx, dz, a cardinal) the lantern's rod points: toward the nearest First well; null without one. */
    @Nullable
    public int[] pointer() {
        if (!hasWell) return null;
        double dx = wellX - origin.getX(), dz = wellZ - origin.getZ();
        if (Math.abs(dx) < 1 && Math.abs(dz) < 1) return null;
        return Math.abs(dx) >= Math.abs(dz) ? new int[] {dx > 0 ? 1 : -1, 0} : new int[] {0, dz > 0 ? 1 : -1};
    }

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        WaypostLayout plan = layout();
        int top = plan.lantern;
        BlockState band = b(ModEndStone.CHISELED_END_STONE_BRICKS.get()), brick = b(Blocks.END_STONE_BRICKS), lamp = b(ModTearPond.PALE_FROGLIGHT.get()), air = b(Blocks.AIR);
        // Footing: a slab of brick under the whole tower, run down into the strip's rock.
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                set(x, -1, z, brick);
                foundation(x, -2, z, b(ModEndStone.END_COBBLESTONE.get()), 5);
            }
        // The shaft: walls to the lantern, air inside (cutting through the upper strip's rock), the middle column.
        for (int y = 0; y < top; y++)
            for (int x = -2; x <= 2; x++)
                for (int z = -2; z <= 2; z++) {
                    boolean ring = Math.abs(x) == 2 || Math.abs(z) == 2;
                    if (!ring) set(x, y, z, air);
                    else if (Math.abs(x) == 2 && Math.abs(z) == 2) set(x, y, z, b(rough(x, y, z, top) > 0 ? ModCities.CRUMBLED_PURPUR_PILLAR.get() : Blocks.PURPUR_PILLAR));
                    else set(x, y, z, y % 6 == 5 || y == top - 1 ? band : wall(x, y, z, top));
                }
        for (int y = 0; y < top; y++) set(0, y, 0, y % 8 == 3 && !out(y, top) ? lamp : y % 8 == 7 ? band : brick);
        // The stair: one block up per cell round the middle column.
        for (int k = 0; k < plan.steps(); k++) {
            int[] c = plan.cell(k), h = plan.heading(k);
            Direction facing = Direction.getNearest(h[0], 0, h[1]);
            set(c[0], plan.stepY(k), c[1], b(Blocks.END_STONE_BRICK_STAIRS).setValue(StairBlock.FACING, facing));
        }
        for (int[] c : plan.lamps(WaypostConfig.lampEvery())) if (!out(c[1], top)) set(c[0], c[1], c[2], b(ModTearPond.TEAL_FROGLIGHT.get()));
        // The lantern's floor, pale so the dark anchor stands out on it, round the last steps.
        for (int[] c : WaypostLayout.RING)
            if (plan.lanternFloor(c[0], c[1], top - 1)) set(c[0], top - 1, c[1], c[0] == 0 || c[1] == 0 ? band : brick);
        // Doors: the bottom one at the stair's foot, the upper one onto the upper strip; a landing outside each.
        doorway(plan.lowerDoor(), 0);
        doorway(plan.upperDoor(), plan.upperSill() + 1);
        lantern(top);
        set(0, top - 1, 0, b(Blocks.PURPUR_BLOCK));
        set(0, top, 0, ModFirst.END_RESPAWN_ANCHOR.get().defaultBlockState().setValue(EndRespawnAnchorBlock.FIXED, true));
        exterior(plan);
        // The rod toward the nearest First well, jutting from the band under the lantern.
        int[] p = pointer();
        // Over the upper door the hood stands where the rod would start, and carries that door's lantern: start past it.
        int[] up = plan.upperDoor();
        boolean hood = p != null && p[0] == up[0] && p[1] == up[1] && plan.upperSill() + 4 == top - 1;
        if (p != null) for (int d = hood ? 4 : 3; d <= 4; d++) set(p[0] * d, top - 1, p[1] * d, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.getNearest(p[0], 0, p[1])));
        halt();
        way(plan.lowerDoor(), 0, lowerWay, 200);
        way(plan.upperDoor(), plan.upperSill() + 1, upperWay, 400);
        // The ground round the foot, worn bare by whoever still walks there.
        for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++)
                if (Math.max(Math.abs(x), Math.abs(z)) >= 3 && Math.hypot(x, z) < 5.6 && rand(600 + x * 13 + z) < 0.5) wear(x, 0, z);
        carriedOff(plan);
        if (form == DARK) fallenRoof(plan);
        if (form == UNFINISHED) stock(plan);
    }

    /** 0 where the wall is still well laid, 1 or 2 where it is rough: hardly at the foot, more and more toward the top. In patches, not block by block. */
    private int rough(int x, int y, int z, int top) {
        double up = Math.min(1, y / (double) top), patch = rand(3000 + Math.floorDiv(x + 2, 2) * 71 + Math.floorDiv(y, 2) * 1009 + Math.floorDiv(z + 2, 2) * 5003);
        double share = (form == LIT ? 0.4 : 0.6) * up * up + 0.04;
        return patch < share * 0.4 ? 2 : patch < share ? 1 : 0;
    }

    private BlockState wall(int x, int y, int z, int top) {
        int rough = rough(x, y, z, top);
        return b(rough == 2 ? ModEndStone.END_COBBLESTONE.get() : rough == 1 ? ModEndStone.CRACKED_END_STONE_BRICKS.get() : Blocks.END_STONE_BRICKS);
    }

    /** Whether the light at this height has gone out: in a dark tower, the upper half's. */
    private boolean out(int y, int top) {
        return form == DARK && y > top / 2;
    }

    /** The corner a dark tower's roof fell in at, and the one an unfinished one's builders got to last. */
    private int[] corner() {
        return new int[] {rand(11) < 0.5 ? -1 : 1, rand(12) < 0.5 ? -1 : 1};
    }

    /** Whether the roof over (x, z) has fallen in. */
    private boolean fallen(int x, int z) {
        int[] c = corner();
        return form == DARK && x * c[0] + z * c[1] > 0.7 + rand(40 + x * 7 + z) * 1.2;
    }

    /** The lantern: posts at the corners, a slab sill between, an open view, and over it what there is of a roof. */
    private void lantern(int top) {
        BlockState air = b(Blocks.AIR), sill = b(Blocks.END_STONE_BRICK_SLAB).setValue(SlabBlock.TYPE, SlabType.BOTTOM), hung = b(Blocks.SOUL_LANTERN).setValue(LanternBlock.HANGING, true);
        int[] c = corner();
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                boolean ring = Math.abs(x) == 2 || Math.abs(z) == 2, post = Math.abs(x) == 2 && Math.abs(z) == 2;
                int high = post(x, z);
                for (int y = top; y <= top + 9; y++) set(x, y, z, air);
                for (int y = top; y <= top + 2; y++)
                    if (post && y < top + high) set(x, y, z, b(Blocks.END_STONE_BRICKS));
                    else if (ring && !post && y == top && !(form == UNFINISHED && (x == 2 * c[0] || z == 2 * c[1]))) set(x, y, z, sill);
                if (form == UNFINISHED || fallen(x, z)) continue;
                set(x, top + 3, z, b(Blocks.PURPUR_BLOCK));
                // a hipped purpur roof over it, two steps up to the lamp: what shows the Waypost from the next strip
                int out = Math.max(Math.abs(x), Math.abs(z));
                set(x, top + 4, z, out == 2 ? hip(x, z) : b(Blocks.PURPUR_BLOCK));
                if (out == 1) set(x, top + 5, z, hip(x, z));
            }
        if (form == UNFINISHED) {
            // One beam up, a light hung from it, and a lamp on the first post they finished: the light came before the roof.
            for (int x = -2; x <= 2; x++) set(x, top + 3, -2 * c[1], b(Blocks.PURPUR_BLOCK));
            set(0, top + 2, -2 * c[1], hung);
            set(-2 * c[0], top + 4, -2 * c[1], b(ModTearPond.PALE_FROGLIGHT.get()));
            set(-2 * c[0], top + 5, -2 * c[1], b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
            return;
        }
        // The anchor's own light: a froglight in the ceiling over it, and a soul lantern hung in each corner of the room.
        if (form == LIT) {
            set(0, top + 3, 0, b(ModTearPond.TEAL_FROGLIGHT.get()));
            for (int x = -1; x <= 1; x += 2)
                for (int z = -1; z <= 1; z += 2) set(x, top + 2, z, hung);
        }
        set(0, top + 5, 0, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        // Dark: the lamp's cage stands empty.
        set(0, top + 6, 0, form == LIT ? b(ModTearPond.PALE_FROGLIGHT.get()) : b(Blocks.END_STONE_BRICK_WALL));
        if (form != LIT) return;
        set(0, top + 7, 0, b(Blocks.PURPUR_PILLAR));
        for (int y = top + 8; y <= top + 9; y++) set(0, y, 0, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
    }

    /** How high the lantern's corner post at (x, z) stands: 3 when whole. */
    private int post(int x, int z) {
        int[] c = corner();
        if (form == DARK) return x == 2 * c[0] && z == 2 * c[1] ? 1 : 3;
        if (form == UNFINISHED && z == 2 * c[1]) return x == 2 * c[0] ? 1 : 2;
        return 3;
    }

    /** The halt at the tower's foot: a bench against the wall, paving before it, a stone light at one end, now and then an urn for whoever comes next. */
    private void halt() {
        if (halt < 0) return;
        int[] s = SIDES[halt];
        for (int d = 3; d <= 5; d++)
            for (int a = -1; a <= 2; a++) {
                if (a == 2 && d < 4) continue; // the buttress
                int x = s[0] * d - s[1] * a, z = s[1] * d + s[0] * a;
                for (int y = 0; y <= 2; y++) set(x, y, z, b(Blocks.AIR));
                boolean worn = d == 5 && rand(70 + a) < 0.4;
                set(x, -1, z, worn ? b(ModEndStone.CRACKED_END_STONE_BRICKS.get()) : b(Blocks.END_STONE_BRICKS));
                foundation(x, -2, z, b(ModEndStone.END_COBBLESTONE.get()), 5);
                if (d == 3 && !(form == DARK && a == 1)) set(x, 0, z, stair(Blocks.PURPUR_STAIRS, -s[0], -s[1], false)); // the back to the wall
            }
        int lx = s[0] * 4 - s[1] * 2, lz = s[1] * 4 + s[0] * 2;
        set(lx, 0, lz, b(ModEndStone.END_COBBLESTONE_WALL.get()));
        set(lx, 1, lz, form == DARK ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : b(ModTearPond.PALE_FROGLIGHT.get()));
        set(lx, 2, lz, b(Blocks.PURPUR_SLAB));
        if (rand(75) >= WaypostConfig.urnChance()) return;
        int ux = s[0] * 4 + s[1], uz = s[1] * 4 - s[0];
        if (!inClip(ux, 0, uz)) return;
        set(ux, 0, uz, b(ModEndStone.FIRST_URN.get()));
        BlockPos at = at(ux, 0, uz);
        RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at.asLong()), at, URN);
    }

    /** The way out from a door: steps from the landing down (or up) to the strip, then a track worn in the End Stone that thins out. */
    private void way(int[] out, int feet, int[] ground, int salt) {
        int cur = feet;
        boolean landed = false;
        for (int n = 0; n < ground.length; n++) {
            int d = WAY + n, was = cur;
            cur += Integer.signum(ground[n] - cur);
            landed |= n > 0 && cur == was && ground[n] == cur;
            for (int a = -1; a <= 1; a++) {
                int x = out[0] * d + out[1] * a, z = out[1] * d + out[0] * a;
                if (landed) {
                    double bare = rand(salt + d * 5 + a), left = 0.95 - 0.05 * n - 0.15 * Math.abs(a);
                    if (bare < left * 0.3) stone(x, cur, z); // a stone or two of the old way
                    else if (bare < left) wear(x, cur, z);
                    continue;
                }
                int low = Math.min(cur, was);
                for (int y = low; y <= Math.max(cur, was) + 2; y++) set(x, y, z, b(Blocks.AIR));
                boolean cracked = rand(salt + 100 + d * 5 + a) < 0.25;
                if (cur != was) set(x, low, z, stair(Blocks.END_STONE_BRICK_STAIRS, cur < was ? -out[0] : out[0], cur < was ? -out[1] : out[1], false));
                set(x, low - 1, z, b(cracked ? ModEndStone.CRACKED_END_STONE_BRICKS.get() : Blocks.END_STONE_BRICKS));
                foundation(x, low - 2, z, b(ModEndStone.END_COBBLESTONE.get()), 5);
            }
        }
    }

    /** The relative y of the ground block nearest under {@code near}'s head in this one column (open air over it); {@link #NONE} if none, or outside the clip. */
    private int groundIn(int x, int near, int z) {
        if (!inClip(x, near, z)) return NONE;
        for (int y = near + 2; y >= near - 5; y--)
            if (level().getBlockState(at(x, y, z)).isSolid() && level().getBlockState(at(x, y + 1, z)).isAir()) return y;
        return NONE;
    }

    /** Wears the End Stone in this column bare. */
    private void wear(int x, int near, int z) {
        ground(x, near, z, b(ModLith.WORN_END_STONE.get()));
    }

    /** Beds a stone in the End Stone in this column. */
    private void stone(int x, int near, int z) {
        ground(x, near, z, b(ModEndStone.END_COBBLESTONE.get()));
    }

    private void ground(int x, int near, int z, BlockState state) {
        int y = groundIn(x, near, z);
        if (y != NONE && level().getBlockState(at(x, y, z)).is(Blocks.END_STONE)) set(x, y, z, state);
    }

    /** Sets something down on the ground in this column, wherever that lies near {@code near}. */
    private void setDown(int x, int near, int z, BlockState state) {
        int y = groundIn(x, near, z);
        if (y != NONE && level().getBlockState(at(x, y, z)).isCollisionShapeFullBlock(level(), at(x, y, z))) set(x, y + 1, z, state);
    }

    /** What Endermen carried off: a hole high in the wall, and the blocks they took standing by the road. */
    private void carriedOff(WaypostLayout plan) {
        int[] lo = plan.lowerDoor(), up = plan.upperDoor();
        int sill = plan.upperSill() + 1;
        for (int k = 0; k < 2; k++) {
            int[] s = SIDES[(int) (rand(80 + k) * 4)];
            int a = rand(82 + k) < 0.5 ? -1 : 1, y = 6 + (int) (rand(84 + k) * Math.max(1, plan.upper - 9));
            if (y % 6 != 5) set(s[0] * 2 + s[1] * a, y, s[1] * 2 + s[0] * a, b(Blocks.AIR));
        }
        int side = rand(86) < 0.5 ? -1 : 1, d = 6 + (int) (rand(87) * 3);
        if (lowerWay.length > d - WAY) setDown(lo[0] * d + lo[1] * 2 * side, lowerWay[d - WAY], lo[1] * d + lo[0] * 2 * side, b(Blocks.END_STONE_BRICKS));
        if (lowerWay.length > d + 2 - WAY) setDown(lo[0] * (d + 2) - lo[1] * 2 * side, lowerWay[d + 2 - WAY], lo[1] * (d + 2) - lo[0] * 2 * side, b(Blocks.END_STONE));
        if (upperWay.length > d + 1 - WAY) setDown(up[0] * (d + 1) - up[1] * 2 * side, upperWay[d + 1 - WAY], up[1] * (d + 1) - up[0] * 2 * side, b(Blocks.END_STONE_BRICKS));
    }

    /** A dark tower's roof, lying where it came down on the upper strip. */
    private void fallenRoof(WaypostLayout plan) {
        int[] c = corner();
        int sill = plan.upperSill() + 1;
        for (int x = 0; x <= 7; x++)
            for (int z = 0; z <= 7; z++) {
                double far = Math.hypot(x - 4.5, z - 4.5);
                int wx = x * c[0], wz = z * c[1];
                if (Math.max(x, z) < 4 || far > 2.8 || rand(500 + x * 9 + z) > 0.75 - far * 0.2 || landing(plan.upperDoor(), sill, wx, sill, wz)) continue;
                double kind = rand(700 + x * 9 + z);
                setDown(wx, sill, wz, kind < 0.35 ? b(ModCities.CRUMBLED_PURPUR.get()) : kind < 0.65 ? b(ModCities.CRUMBLED_PURPUR_SLAB.get())
                        : b(ModCities.CRUMBLED_PURPUR_STAIRS.get()).setValue(StairBlock.FACING, Direction.from2DDataValue((int) (kind * 40) & 3)));
            }
    }

    /** What an unfinished tower's roof was to be made of, still stacked by the upper door. */
    private void stock(WaypostLayout plan) {
        int[] up = plan.upperDoor();
        int sill = plan.upperSill() + 1, side = rand(90) < 0.5 ? -1 : 1;
        for (int d = 5; d <= 6; d++)
            for (int a = 3; a <= 5; a++) {
                int x = up[0] * d + up[1] * a * side, z = up[1] * d + up[0] * a * side;
                setDown(x, sill, z, b(Blocks.PURPUR_BLOCK));
                if (rand(92 + d * 3 + a) < 0.6) setDown(x, sill + 1, z, b(a == 5 ? Blocks.PURPUR_SLAB : Blocks.PURPUR_BLOCK));
            }
    }

    private static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    private static BlockState stair(Block block, int dx, int dz, boolean top) {
        return b(block).setValue(StairBlock.FACING, Direction.getNearest(dx, 0, dz)).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    /** A roof step at (x, z), sloping up toward the middle; a slab at the corners, where two slopes meet. */
    private static BlockState hip(int x, int z) {
        if (Math.abs(x) == Math.abs(z)) return b(Blocks.PURPUR_SLAB);
        return Math.abs(x) > Math.abs(z) ? stair(Blocks.PURPUR_STAIRS, -Integer.signum(x), 0, false) : stair(Blocks.PURPUR_STAIRS, 0, -Integer.signum(z), false);
    }

    /** Sets a piece of trim one block out from the wall, only where the air is open: never into a strip's rock or a door's landing. */
    private void trim(int x, int y, int z, WaypostLayout plan, BlockState state) {
        if (!inClip(x, y, z) || landing(plan.lowerDoor(), 0, x, y, z) || landing(plan.upperDoor(), plan.upperSill() + 1, x, y, z)) return;
        if (level().getBlockState(at(x, y, z)).isAir()) set(x, y, z, state);
    }

    /** Whether (x, y, z) is on, or in the walking room over, the landing outside a door whose walkers stand at {@code feet}. */
    private static boolean landing(int[] out, int feet, int x, int y, int z) {
        int along = x * out[0] + z * out[1], across = Math.abs(x * out[1] + z * out[0]);
        return along >= 3 && across <= 1 && y >= feet - 1 && y <= feet + 2;
    }

    /** Everything that stands proud of the shaft: buttresses, string courses, lamp hoods, the lantern's corbels, eave and finials. */
    private void exterior(WaypostLayout plan) {
        int top = plan.lantern;
        // Purpur for the courses and the roof: it is what shows against End Stone and sky.
        Block roofStairs = Blocks.PURPUR_STAIRS, paleStairs = Blocks.END_STONE_BRICK_STAIRS;
        // Buttresses at the corners, at the foot and again where the tower comes up through the upper strip.
        for (int base : new int[] {0, plan.upper})
            for (int sx = -1; sx <= 1; sx += 2)
                for (int sz = -1; sz <= 1; sz += 2) {
                    buttress(sx * 3, base, sz * 2, -sx, 0, plan);
                    buttress(sx * 2, base, sz * 3, 0, -sz, plan);
                }
        for (int[] s : SIDES)
            for (int a = -2; a <= 2; a++) {
                int x = s[0] * 3 + s[1] * a, z = s[1] * 3 + s[0] * a;
                // A corbelled course under each chiselled band, and the deeper one the lantern stands out on.
                for (int y = 4; y < top - 2; y += 6) trim(x, y, z, plan, stair(roofStairs, -s[0], -s[1], true));
                trim(x, top - 1, z, plan, stair(paleStairs, -s[0], -s[1], true));
                // The eave, sloping up to the roof.
                if (form != UNFINISHED && !fallen(x, z)) trim(x, top + 3, z, plan, stair(roofStairs, -s[0], -s[1], false));
            }
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                if (form == UNFINISHED || fallen(sx * 2, sz * 2)) continue;
                trim(sx * 3, top + 3, sz * 3, plan, b(Blocks.END_STONE_BRICK_WALL));
                trim(sx * 3, top + 4, sz * 3, plan, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
            }
        // The lantern's openings are arched: a stair springing in from each post under the roof.
        for (int[] s : SIDES)
            for (int a = -1; a <= 1; a += 2)
                if (form != UNFINISHED && !fallen(s[0] * 2 + s[1] * a, s[1] * 2 + s[0] * a)) set(s[0] * 2 + s[1] * a, top + 2, s[1] * 2 + s[0] * a, stair(paleStairs, s[1] * a, s[0] * a, true));
        // The wall lamps are windows: a hood over each.
        for (int[] c : plan.lamps(WaypostConfig.lampEvery())) {
            int ox = Integer.signum(c[0]), oz = Integer.signum(c[2]);
            trim(ox * 3, c[1] + 1, oz * 3, plan, b(Blocks.END_STONE_BRICK_SLAB));
        }
    }

    /** A stepped buttress against a corner, three high on solid ground at {@code base}; none where the ground falls away. */
    private void buttress(int x, int base, int z, int inX, int inZ, WaypostLayout plan) {
        if (!inClip(x, base, z)) return;
        if (base == 0) foundation(x, -1, z, b(ModEndStone.END_COBBLESTONE.get()), 5);
        if (!level().getBlockState(at(x, base - 1, z)).isSolid()) return;
        for (int y = base; y < base + 2; y++) trim(x, y, z, plan, b(y == base ? ModEndStone.CHISELED_END_STONE_BRICKS.get() : Blocks.END_STONE_BRICKS));
        trim(x, base + 2, z, plan, stair(Blocks.END_STONE_BRICK_STAIRS, inX, inZ, false));
    }

    /** A door through the wall beside an edge cell, outward way {@code out}, its floor at y - 1, and a landing outside. */
    private void doorway(int[] out, int y) {
        int ax = out[1], az = out[0]; // across the door
        for (int dy = 0; dy <= 2; dy++) set(out[0] * 2, y + dy, out[1] * 2, b(Blocks.AIR));
        for (int d = 3; d <= 4; d++)
            for (int a = -1; a <= 1; a++) {
                int x = out[0] * d + ax * a, z = out[1] * d + az * a;
                set(x, y - 1, z, b(d == 3 && a == 0 ? ModEndStone.CHISELED_END_STONE_BRICKS.get() : Blocks.END_STONE_BRICKS));
                foundation(x, y - 2, z, b(ModEndStone.END_COBBLESTONE.get()), 5);
                for (int dy = 0; dy <= 2; dy++) set(x, y + dy, z, b(Blocks.AIR));
            }
        // Dressed jambs and a chiselled head, and over the landing a hood with a soul lantern under it.
        for (int a = -1; a <= 1; a += 2)
            for (int dy = 0; dy <= 2; dy++) set(out[0] * 2 + ax * a, y + dy, out[1] * 2 + az * a, b(Blocks.PURPUR_BLOCK));
        set(out[0] * 2, y + 3, out[1] * 2, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
        set(out[0] * 3, y + 3, out[1] * 3, b(Blocks.PURPUR_BLOCK));
        for (int a = -1; a <= 1; a += 2) set(out[0] * 3 + ax * a, y + 3, out[1] * 3 + az * a, stair(Blocks.PURPUR_STAIRS, -ax * a, -az * a, false));
        set(out[0] * 3, y + 2, out[1] * 3, b(Blocks.SOUL_LANTERN).setValue(LanternBlock.HANGING, true));
    }
}
