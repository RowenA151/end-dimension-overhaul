package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.EndOverhaulConfig;
import io.github.rowena151.endoverhaul.config.StrongholdConfig;
import io.github.rowena151.endoverhaul.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * The pillagers' survey camp over a Threshold Stronghold's stair: two tents, a campfire with log benches, crates and a
 * cartography table, Illager banners on poles, and a few pillagers who stay
 * (persistent, kept near the camp), a captain among them. Everything stands on the ground where it is, in the main
 * piece's coordinates (same origin; the stair's mouth is at x 11, z 0). No terrain adaptation: the camp sits on the
 * grass, it isn't buried with the stronghold. Where water lies under the camp (a river or lake over the stair), it moves
 * to the nearest dry ground within {@code stronghold.campSearch} ({@link #site}).
 *
 * <p>The Vindicators' camp is smaller ({@link Look#SMALL}: one tent, few Pillagers, the others sleep below). Before an
 * Evoker's study it has been {@link Look#LEFT}: the fire out, the crates empty, nobody there.
 */
public class StrongholdCampPiece extends RuinBuild implements net.neoforged.neoforge.common.world.PieceBeardifierModifier {
    /**
     * How far from the stair's planned ground level camp ground may lie before that part of the camp is left out (the
     * stronghold's earth mound and the hills round it can lift the ground well above the plan).
     */
    private static final int STEP = 24;
    public static final ResourceKey<LootTable> CRATE_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("chests/pillager_outpost"));
    /** Where pillagers are spawned (x, z), the first one the captain. */
    static final int[][] POSTS = {{11, -12}, {4, -7}, {18, -6}, {8, -2}, {15, -14}, {2, -14}, {20, -12}, {13, -4}};

    /**
     * Every column (x, z) the camp stands anything on. Their ground is worked out once from the noise when the structure
     * is placed ({@link #surveyGround}), never read from the live heightmap while building: the camp's own blocks would
     * feed back into it and the chunks would disagree depending on the order they're generated in.
     */
    static final int[][] SAMPLES = {
            {19, -10}, {2, -10}, {3, -8}, {19, -8}, // tent middles (either side)
            {11, -9}, {10, -11}, {11, -11}, {13, -9}, {13, -8}, {9, -10}, // campfire and benches
            {5, -3}, {5, -4}, {16, -3}, {16, -4}, {18, -16}, {18, -17}, {3, -16}, {3, -17}, // crates
            {8, -5}, {14, -16}, {15, -7}, {7, -7}, // tables and hay
            {4, -4}, {18, -4}, {11, -19}, // banners
            {11, -12}, {4, -7}, {18, -6}, {8, -2}, {15, -14}, {2, -14}, {20, -12}, {13, -4}, // pillager posts
            {11, -8}}; // the camp's middle, the pillagers' home
    /** Persistent-data key of a camp pillager's home: x, y, z, radius. */
    public static final String HOME_KEY = "endoverhaul_camp_home";

    /** Index in {@link #SAMPLES} of the first pillager post (they follow {@link #POSTS}' order); the camp's middle (home) is the last sample. */
    private static final int FIRST_POST = 25, HOME = SAMPLES.length - 1;
    /** Index in {@link #SAMPLES} of the campfire: no pillager stands in it. */
    private static final int FIRE = 4;

    private final int ground;
    /** Absolute ground y at each of {@link #SAMPLES}, MIN_VALUE under water. */
    private final int[] grounds;
    /** Whether the camp was moved off the stair to dry ground. */
    private final boolean moved;
    private final Camp camp;

    /** How much of a camp there is. */
    public enum Look {FULL, SMALL, LEFT}

    /** What camp a stronghold has: its look and how many pillagers. */
    public record Camp(Look look, int pillagers) {
        /** The camp over a stronghold of {@code kind} at {@code origin} (a sealed one has none: null). */
        @javax.annotation.Nullable
        public static Camp of(StrongholdKind kind, long seed, BlockPos origin) {
            return switch (kind) {
                case CAMP -> new Camp(Look.FULL, EndOverhaulConfig.strongholdPillagers());
                case SEALED -> null;
                case HOLD -> new Camp(Look.SMALL, StrongholdConfig.holdPillagers(new java.util.SplittableRandom(seed ^ origin.asLong() * 0xD1B54A32D192ED03L).nextDouble()));
                case STUDY -> new Camp(Look.LEFT, 0);
            };
        }
    }

    /** Where a camp stands: its origin (the stronghold's, or moved), its reference ground and the ground at each sample. */
    public record Site(BlockPos origin, int ground, int[] grounds, boolean moved, Camp camp) {}

    public StrongholdCampPiece(Site site, long seed) {
        super(ModStructures.STRONGHOLD_CAMP_PIECE.get(), site.origin(), seed,
                new BoundingBox(site.origin().getX() - 4, site.ground() - 24, site.origin().getZ() - 20,
                        site.origin().getX() + 26, site.ground() + 32, site.origin().getZ() - 1));
        this.ground = site.ground();
        this.grounds = site.grounds().clone();
        this.moved = site.moved();
        this.camp = site.camp();
    }

    public StrongholdCampPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.STRONGHOLD_CAMP_PIECE.get(), tag);
        this.ground = tag.getInt("ground");
        int[] g = tag.getIntArray("grounds");
        if (g.length != SAMPLES.length) { // not surveyed: leave the camp out rather than guess
            g = new int[SAMPLES.length];
            java.util.Arrays.fill(g, Integer.MIN_VALUE);
        }
        this.grounds = g;
        this.moved = tag.getBoolean("moved");
        this.camp = new Camp(Look.values()[tag.getInt("look")], tag.getInt("pillagers"));
    }

    /** The camp's origin, reference ground and the ground at each pillager post (smoke-test diagnostics). */
    public String describe() {
        StringBuilder b = new StringBuilder("origin ").append(origin.toShortString()).append(", ground ").append(ground).append(", posts");
        for (int k = FIRST_POST; k < FIRST_POST + POSTS.length; k++) b.append(' ').append(grounds[k] == Integer.MIN_VALUE ? "wet" : String.valueOf(grounds[k]));
        b.append(", home ").append(grounds[HOME] == Integer.MIN_VALUE ? "wet" : String.valueOf(grounds[HOME]));
        return b.toString();
    }

    /** Whether no pillager post and not the camp's middle is dry: a camp at sea, with no dry ground in reach to move to. */
    public boolean atSea() {
        for (int k = FIRST_POST; k < SAMPLES.length; k++) if (grounds[k] != Integer.MIN_VALUE) return false;
        return true;
    }

    public Camp camp() {
        return camp;
    }

    /** Whether this camp was moved off the stair to dry ground. */
    public boolean moved() {
        return moved;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super.addAdditionalSaveData(ctx, tag);
        tag.putInt("ground", ground);
        tag.putIntArray("grounds", grounds);
        tag.putBoolean("moved", moved);
        tag.putInt("look", camp.look().ordinal());
        tag.putInt("pillagers", camp.pillagers());
    }

    /**
     * The noise ground at each of {@link #SAMPLES} for a camp at {@code origin}: the first open block over the floor,
     * or MIN_VALUE where water lies over it. Called once from the structure's generation point (thread safe; no level).
     */
    public static int[] surveyGround(BlockPos origin, net.minecraft.world.level.levelgen.structure.Structure.GenerationContext ctx) {
        int[] out = new int[SAMPLES.length];
        for (int i = 0; i < SAMPLES.length; i++) out[i] = groundOf(origin, i, ctx);
        return out;
    }

    /**
     * A camp round the stair at {@code origin}, its ground read from the live level's heightmaps: for
     * {@code /endoverhaul spawn} only (server thread; it loads the chunks it reads). Never from world generation.
     */
    public static Site liveSite(BlockPos origin, int stairGround, Camp camp, net.minecraft.world.level.LevelReader level) {
        int[] out = new int[SAMPLES.length];
        for (int i = 0; i < SAMPLES.length; i++) {
            int x = origin.getX() + SAMPLES[i][0], z = origin.getZ() + SAMPLES[i][1];
            int floor = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.OCEAN_FLOOR, x, z), surface = io.github.rowena151.endoverhaul.skylayer.SkyGround.height(level, Heightmap.Types.WORLD_SURFACE, x, z);
            out[i] = surface > floor ? Integer.MIN_VALUE : floor;
        }
        return new Site(origin, stairGround, out, false, camp);
    }

    /** The noise ground at sample {@code i} of a camp at {@code origin}, MIN_VALUE under water. Thread safe. */
    private static int groundOf(BlockPos origin, int i, net.minecraft.world.level.levelgen.structure.Structure.GenerationContext ctx) {
        int x = origin.getX() + SAMPLES[i][0], z = origin.getZ() + SAMPLES[i][1];
        int floor = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
        int surface = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        return surface > floor ? Integer.MIN_VALUE : floor;
    }

    /**
     * Where the camp of the stronghold at {@code origin} stands: round the stair if its middle and every pillager post
     * there are dry and near the stair's ground {@code stairGround}; otherwise the nearest spot on a grid of
     * {@code stronghold.campSearchStep} within {@code stronghold.campSearch} where they are (dry and level with the
     * camp's middle), clear of the stair's mouth; failing that, round the stair as it is (whatever is dry). Called once
     * from the structure's generation point (thread safe; no level).
     */
    public static Site site(BlockPos origin, int stairGround, Camp camp, net.minecraft.world.level.levelgen.structure.Structure.GenerationContext ctx) {
        int[] here = surveyGround(origin, ctx);
        if (dry(camp, stairGround, i -> here[i])) return new Site(origin, stairGround, here, false, camp);
        int search = EndOverhaulConfig.strongholdCampSearch(), step = EndOverhaulConfig.strongholdCampStep();
        for (int r = step; r <= search; r += step) {
            java.util.List<int[]> ring = new java.util.ArrayList<>();
            for (int dx = -r; dx <= r; dx += step)
                for (int dz = -r; dz <= r; dz += step)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r && !overMouth(dx, dz) && inReach(origin, dx, dz)) ring.add(new int[] {dx, dz});
            ring.sort(java.util.Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
            for (int[] o : ring) {
                BlockPos at = origin.offset(o[0], 0, o[1]);
                int home = groundOf(at, HOME, ctx);
                if (home == Integer.MIN_VALUE) continue;
                int[] seen = new int[SAMPLES.length];
                java.util.Arrays.fill(seen, Integer.MAX_VALUE);
                seen[HOME] = home;
                // Posts first, one at a time, so a wet spot is given up on after a sample or two.
                if (!dry(camp, home, i -> seen[i] != Integer.MAX_VALUE ? seen[i] : (seen[i] = groundOf(at, i, ctx)))) continue;
                int[] all = surveyGround(at, ctx);
                return new Site(at, home, all, true, camp);
            }
        }
        return new Site(origin, stairGround, here, false, camp);
    }

    /** Whether the camp's middle and the pillager posts of a whole camp are dry and within {@link #STEP} of {@code ref}. */
    private static boolean dry(Camp camp, int ref, java.util.function.IntUnaryOperator ground) {
        // A small camp, or one with nobody left in it, wants as much dry ground as a whole one: its things stand there too.
        int n = Math.min(POSTS.length, Math.max(camp.pillagers(), EndOverhaulConfig.strongholdPillagers()));
        for (int k = -1; k < n; k++) {
            int g = ground.applyAsInt(k < 0 ? HOME : FIRST_POST + k);
            if (g == Integer.MIN_VALUE || Math.abs(g - ref) > STEP) return false;
        }
        return true;
    }

    /**
     * Whether a camp moved by (dx, dz) stays within {@link #REACH} chunks of the structure's start chunk (the satellite
     * point's), so every chunk it touches still references the start.
     */
    private static boolean inReach(BlockPos origin, int dx, int dz) {
        int sx = (origin.getX() + ThresholdStrongholdPiece.FRAME_X) >> 4, sz = (origin.getZ() + ThresholdStrongholdPiece.FRAME_Z) >> 4;
        int x0 = (origin.getX() + dx - 4) >> 4, x1 = (origin.getX() + dx + 26) >> 4, z0 = (origin.getZ() + dz - 20) >> 4, z1 = (origin.getZ() + dz - 1) >> 4;
        return Math.max(Math.max(sx - x0, x1 - sx), Math.max(sz - z0, z1 - sz)) <= REACH;
    }

    /** Chunks from the start chunk a moved camp may reach (structure references go out 8). */
    private static final int REACH = 7;

    /** Whether a camp moved by (dx, dz) would stand over the stair's mouth (x 10..12, z 0..1, with a block round it). */
    private static boolean overMouth(int dx, int dz) {
        return dx - 4 <= 13 && dx + 26 >= 9 && dz - 20 <= 2 && dz - 1 >= -1;
    }

    @Override
    protected java.util.List<BoundingBox> interiors() {
        return java.util.List.of();
    }

    // ---- no beard: the camp stands on the ground as it is ----

    @Override
    public BoundingBox getBeardifierBox() {
        return getBoundingBox();
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return TerrainAdjustment.NONE;
    }

    @Override
    public int getGroundLevelDelta() {
        return 0;
    }

    /** The first open block over dry ground at (x, z), relative to the origin, or MIN_VALUE in water or off the camp's level. */
    private int groundAt(int x, int z) {
        int g = Integer.MIN_VALUE;
        for (int i = 0; i < SAMPLES.length; i++) if (SAMPLES[i][0] == x && SAMPLES[i][1] == z) g = grounds[i];
        // Water over it, or a cliff away from the stair (grass, snow and flowers on top are fine: put() replaces them).
        if (g == Integer.MIN_VALUE || Math.abs(g - ground) > STEP || g >= getBoundingBox().maxY() - 4) return Integer.MIN_VALUE;
        return g - origin.getY();
    }

    @Override
    protected void build(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        boolean mirror = rand(500) < 0.5; // which side the big tent is on
        boolean full = camp.look() == Look.FULL, left = camp.look() == Look.LEFT;
        if (!left) tent(mirror ? 17 : 0, -12, 5, 5, DyeColor.WHITE);
        if (full || left) tent(mirror ? 1 : 17, -10, 5, 4, DyeColor.LIGHT_GRAY);
        campfire(11, -9, !left);
        crates(mirror ? 5 : 16, -3, !left);
        if (!left) put(14, -16, full ? Blocks.FLETCHING_TABLE.defaultBlockState() : Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
        put(mirror ? 15 : 7, -7, Blocks.HAY_BLOCK.defaultBlockState());
        if (!left) banner(4, -4, 6);
        if (full) {
            crates(mirror ? 18 : 3, -16, true);
            put(8, -5, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
            banner(18, -4, 10);
            banner(11, -19, 0);
        }
        pillagers();
    }

    /** One block on the ground at (x, z), clearing grass or flowers there. */
    private void put(int x, int z, BlockState s) {
        int g = groundAt(x, z);
        if (g != Integer.MIN_VALUE) set(x, g, z, s);
    }

    /**
     * An A-frame tent of wool over a dark oak ridge, {@code w} wide (odd) along x from {@code x0}, {@code len} long from
     * {@code z0} toward the stair, open at both ends; its floor is the ground at its middle.
     */
    private void tent(int x0, int z0, int w, int len, DyeColor color) {
        int g = groundAt(x0 + w / 2, z0 + len / 2);
        if (g == Integer.MIN_VALUE) return;
        BlockState wool = (color == DyeColor.LIGHT_GRAY ? Blocks.LIGHT_GRAY_WOOL : Blocks.WHITE_WOOL).defaultBlockState();
        BlockState stripe = Blocks.GRAY_WOOL.defaultBlockState();
        int half = w / 2;
        for (int z = z0; z < z0 + len; z++) {
            for (int dx = 0; dx < w; dx++) {
                int x = x0 + dx, h = half - Math.abs(dx - half); // 0 at the eaves, half at the ridge
                foundation(x, g - 1, z, Blocks.DIRT.defaultBlockState(), 4);
                // Low wool walls at the eaves, then the slopes up to the ridge pole.
                if (h == 0) set(x, g, z, wool);
                for (int y = g + (h == 0 ? 1 : 0); y <= g + h; y++) set(x, y, z, AIR_OPEN);
                set(x, g + h + 1, z, dx == half ? Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z)
                        : (z - z0) % 2 == 0 && h == 1 ? stripe : wool);
            }
        }
        // The poles at each end of the ridge, a bedroll inside.
        for (int z : new int[] {z0 - 1, z0 + len}) {
            for (int y = g; y <= g + half; y++) set(x0 + half, y, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
            set(x0 + half, g + half + 1, z, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        set(x0 + half, g, z0 + 1, Blocks.BROWN_CARPET.defaultBlockState());
        set(x0 + half, g, z0 + 2, Blocks.BROWN_CARPET.defaultBlockState());
    }

    private static final BlockState AIR_OPEN = Blocks.AIR.defaultBlockState();

    /** A campfire with stripped-log benches round it. */
    private void campfire(int x, int z, boolean burning) {
        put(x, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, burning));
        BlockState alongX = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState alongZ = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        put(x - 1, z - 2, alongX);
        put(x, z - 2, alongX);
        put(x + 2, z, alongZ);
        put(x + 2, z + 1, alongZ);
        put(x - 2, z - 1, alongZ);
    }

    /** A stack of crates: barrels, one with the outpost's loot; a camp that was left keeps two, on their sides, and nothing in them. */
    private void crates(int x, int z, boolean loot) {
        int g = groundAt(x, z);
        if (g == Integer.MIN_VALUE) return;
        if (!loot) {
            BlockState side = Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.SOUTH)
                    .setValue(net.minecraft.world.level.block.BarrelBlock.OPEN, true);
            set(x, g, z, side);
            put(x, z - 1, side.setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.EAST));
            return;
        }
        set(x, g, z, Blocks.BARREL.defaultBlockState());
        set(x + 1, g, z, Blocks.BARREL.defaultBlockState());
        set(x, g + 1, z, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.NORTH));
        put(x, z - 1, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        if (inClip(x + 1, g, z)) net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level(), RandomSource.create(seed ^ at(x, g, z).asLong()), at(x + 1, g, z), CRATE_LOOT);
    }

    /** An Illager banner on a pole of fence, {@code rotation} 0–15 as a standing banner's. */
    private void banner(int x, int z, int rotation) {
        int g = groundAt(x, z);
        if (g == Integer.MIN_VALUE) return;
        set(x, g, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        set(x, g + 1, z, Blocks.WHITE_BANNER.defaultBlockState().setValue(BannerBlock.ROTATION, rotation));
        if (inClip(x, g + 1, z) && level().getBlockEntity(at(x, g + 1, z)) instanceof BannerBlockEntity be)
            be.fromItem(Raid.getLeaderBannerInstance(level().holderLookup(Registries.BANNER_PATTERN)), DyeColor.WHITE);
    }

    /** Before strolling (8), after every way of fighting. */
    private static final int HOMEWARD = 7;

    /** Puts a camp pillager's home back when it loads (restrictTo isn't saved with the mob). */
    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(StrongholdCampPiece::onJoin);
    }

    private static void onJoin(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof net.minecraft.world.entity.Mob m)) return;
        int[] h = m.getPersistentData().getIntArray(HOME_KEY);
        if (h.length != 4) return;
        m.restrictTo(new BlockPos(h[0], h[1], h[2]), h[3]);
        // One that chased somebody out of its place walks back once it has nobody to fight; no illager does by itself.
        if (m instanceof net.minecraft.world.entity.PathfinderMob p)
            p.goalSelector.addGoal(HOMEWARD, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(p, 0.8));
    }

    /** Pillager {@code i}'s column (x, z, ground relative to the origin), or null where the camp has no dry column left. */
    private int[] postColumn(int i, java.util.Set<Integer> taken) {
        int g = groundAt(POSTS[i][0], POSTS[i][1]);
        if (g != Integer.MIN_VALUE) return new int[] {POSTS[i][0], POSTS[i][1], g};
        for (int j = 0; j < SAMPLES.length; j++) {
            int k = (FIRST_POST + j) % SAMPLES.length; // spare posts and the camp's middle first, then where its things stand
            if (k == FIRE || taken.contains(k)) continue;
            int raw = grounds[k];
            if (raw == Integer.MIN_VALUE || raw >= getBoundingBox().maxY() - 4) continue; // wet, or over the camp's box
            taken.add(k);
            return new int[] {SAMPLES[k][0], SAMPLES[k][1], raw - origin.getY()};
        }
        return null;
    }

    private void pillagers() {
        int n = Math.min(POSTS.length, camp.pillagers());
        java.util.Set<Integer> taken = new java.util.HashSet<>();
        // the posts their own pillagers can stand at are not given to another
        for (int i = 0; i < n; i++) if (groundAt(POSTS[i][0], POSTS[i][1]) != Integer.MIN_VALUE) taken.add(FIRST_POST + i);
        for (int i = 0; i < n; i++) {
            // Its post; where that is wet or off the camp's level (a camp the search found no level spot for: Dec 21,
            // seed 4's stronghold camped no one), the first dry column of the camp not taken. Picked the same way in
            // every chunk, so each pillager is spawned once, by the chunk its column is in.
            int[] col = postColumn(i, taken);
            if (col == null) continue;
            int x = col[0], z = col[1], g = col[2];
            if (!nearClip(x, z, 0)) continue; // spawned from its own chunk only
            if (!inClip(x, g, z)) continue;
            Pillager p = EntityType.PILLAGER.create(level().getLevel());
            if (p == null) continue;
            BlockPos at = at(x, g, z);
            p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (float) (rand(600 + i) * 360), 0);
            p.finalizeSpawn(level(), level().getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
            p.setPersistenceRequired();
            p.setCanJoinRaid(false); // a raid on a village near by would call it away
            int home = groundAt(11, -8);
            BlockPos centre = at(11, home == Integer.MIN_VALUE ? g : home, -8);
            int radius = EndOverhaulConfig.strongholdCampRadius();
            p.restrictTo(centre, radius);
            // restrictTo isn't saved: keep the home in the pillager's data and put it back each time it loads.
            p.getPersistentData().putIntArray(HOME_KEY, new int[] {centre.getX(), centre.getY(), centre.getZ(), radius});
            if (i == 0 && EndOverhaulConfig.strongholdCaptain()) {
                p.setPatrolLeader(true);
                p.setItemSlot(EquipmentSlot.HEAD, Raid.getLeaderBannerInstance(level().holderLookup(Registries.BANNER_PATTERN)));
                p.setDropChance(EquipmentSlot.HEAD, 2.0F);
            }
            level().addFreshEntityWithPassengers(p);
        }
    }
}
