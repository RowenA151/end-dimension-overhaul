package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.config.DungeonConfig;
import io.github.rowena151.endoverhaul.dungeon.HallsPurpose.Dweller;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Kind;
import io.github.rowena151.endoverhaul.pond.TearCube;
import io.github.rowena151.endoverhaul.registry.ModCaves;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModUnder;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModKeeperCompanions;
import io.github.rowena151.endoverhaul.registry.ModShellless;
import io.github.rowena151.endoverhaul.registry.ModTearPond;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Whoever lives in a trial dungeon now ({@link Dweller}, docs/23): the side room it has made its own, with one of its kind at
 * home, and what it leaves lying about in all the others.
 */
final class HallsDen {
    private final TrialHallsPiece p;
    private final Dweller who;

    private HallsDen(TrialHallsPiece p) {
        this.p = p;
        this.who = p.purpose.dweller(p.alive);
    }

    static void settle(TrialHallsPiece p) {
        new HallsDen(p).den();
    }

    /** What it leaves in a room that isn't its den. */
    static void traces(TrialHallsPiece p) {
        if (p.room.parent() < 0 || p.room.kind() == Kind.DEN || p.room.kind() == Kind.POOL || p.room.kind() == Kind.VOICE) return;
        new HallsDen(p).trace();
    }

    // ---- the den ----

    private void den() {
        int half = p.room.half(), len = p.room.len(), top = p.room.high();
        p.hangLamp(0, 2, 1);
        switch (who) {
            case CRAWLERS, CHIME_CRAWLERS, CHAINBOUND -> {
                // it broke in through the back wall and dug the paving up for its bed; webs hang down in the corners, thickest over the
                // bed, with what it caught bound up in them; a Seam Crawler's eggs are in the walls
                for (int u = -half; u <= half; u++) for (int v = 1; v < len; v++) if (Math.hypot(u, (len - 1 - v) * 0.8) < 2.6 + p.roll(u, 0, v, 142) * 1.1) p.set(u, 0, v, p.rock(u, 0, v));
                for (int u = -1; u <= 1; u++) for (int y = 1; y <= 3; y++) if (y < 3 ? u == 0 || p.roll(u, y, len, 143) < 0.75 : p.roll(u, y, len, 143) < 0.3) {
                    p.set(u, y, len + 1, p.rock(u, y, len + 1));
                    p.set(u, y, len, RuinBuild.AIR);
                }
                for (int u = -half; u <= half; u++) for (int v = 0; v < len; v++) {
                    int side = half - Math.abs(u);
                    double hang = Math.max(4.4 - 1.5 * Math.hypot(side, len - 1 - v), 2.4 - 1.2 * Math.hypot(side, v)) + (p.roll(u, 1, v, 144) - 0.5) * 1.2;
                    for (int y = top; y > top - hang; y--) p.set(u, y, v, Blocks.COBWEB.defaultBlockState());
                }
                for (int s = -1; s <= 1; s += 2) {
                    int v = len - 3 - (s > 0 ? 1 : 0);
                    if (who == Dweller.CRAWLERS) p.set((half + 1) * s, 2, s > 0 ? 5 : 3, ModCaves.CRAWLER_SAC.get().defaultBlockState());
                    p.set(2 * s, top, v, Blocks.COBWEB.defaultBlockState());
                    p.set(2 * s, top - 1, v, Blocks.BONE_BLOCK.defaultBlockState());
                    p.set(2 * s, top - 2, v, Blocks.COBWEB.defaultBlockState());
                    p.set(2 * s, 1, len - 1, RuinBuild.slab(ModEndStone.END_COBBLESTONE_SLAB.get(), false));
                }
                p.cobwebs(-half, 0, half, len - 1, top, 0.2);
                p.urn(half, 1, len - 2);
                for (int i = 0; i < 4; i++) litter(130 + i, i == 0 ? Blocks.BONE_BLOCK.defaultBlockState() : RuinBuild.slab(ModEndStone.END_COBBLESTONE_SLAB.get(), false));
                if (who == Dweller.CHAINBOUND) for (int s = -1; s <= 1; s += 2) for (int y = top - 1 - (s > 0 ? 1 : 0); y <= top; y++) p.set(2 * s, y, 3, p.chain());
            }
            case ENDERMEN -> {
                // what they carried here, set down in rows by kind, the wall they started on, and what they were building with it: a
                // doorway of odd blocks with nothing behind it, as if they half remembered one
                for (int s = -1; s <= 1; s += 2) for (int v = 1; v < len - 2; v++) {
                    if (v == 3) continue;
                    BlockState kind = carried(p.roll(s, v / 3, 0, 131));
                    int h = 1 + (int) (p.roll(half * s, 0, v, 132) * 1.7);
                    for (int y = 1; y <= h; y++) p.set(half * s, y, v, kind);
                }
                for (int u = -1; u <= 1; u++) for (int y = 1; y <= 3; y++) if (p.roll(u, y, len, 133) < 0.7) {
                    p.set(u, y, len + 1, p.rock(u, y, len + 1));
                    p.set(u, y, len, RuinBuild.AIR);
                }
                for (int s = -1; s <= 1; s += 2) for (int y = 1; y <= 4; y++) p.set(2 * s, y, len - 1, carried(p.roll(s, y, 1, 134)));
                for (int u = -1; u <= 1; u++) if (u < 1 || p.alive) p.set(u, 4, len - 1, carried(p.roll(u, 4, 2, 134)));
            }
            case CITY, SHELLLESS -> {
                // a niche each, a shell wide
                for (int s = -1; s <= 1; s += 2) for (int v = 1; v <= 5; v += 2) for (int y = 1; y <= 3; y += 2) {
                    p.set((half + 2) * s, y, v, p.look.dado());
                    p.set((half + 1) * s, y, v, RuinBuild.AIR);
                    p.set((half + 1) * s, y + 1, v, p.purpur((half + 1) * s, y + 1, v));
                    if (y == 1 && p.roll(s, y, v, 140) < 0.4) p.candles((half + 1) * s, y, v, 141);
                }
                for (int i = 0; i < 5; i++) litter(135 + i, i < 2 ? RuinBuild.slab(Blocks.PURPUR_SLAB, false) : ModCities.CRUMBLED_PURPUR.get().defaultBlockState());
                // the End Stone they came up out of, risen through the paving against the back wall, with the hollows it left them in
                if (who == Dweller.CITY) for (int u = -half; u <= half; u++) for (int v = 1; v < len; v++) {
                    double h = 3.9 - 1.25 * Math.hypot(u * 0.85, len - 1 - v) + (p.roll(u, 0, v, 145) - 0.5) * 1.3;
                    if (h < -0.6) continue;
                    p.set(u, 0, v, p.rock(u, 0, v));
                    for (int y = 1; y <= Math.min(h, 4); y++) p.set(u, y, v, p.rock(u, y, v));
                    if (h >= 0.3 && h < 1) p.set(u, 1, v, RuinBuild.slab(ModEndStone.END_COBBLESTONE_SLAB.get(), false));
                }
                if (who == Dweller.CITY) for (int[] c : new int[][] {{0, 2, len - 2}, {-2, 1, len - 1}, {2, 1, len - 1}}) p.set(c[0], c[1], c[2], RuinBuild.AIR);
            }
            case KEEPERS_OWN -> {
                // a post to a side, its chain on the wall over it; one stands empty, the chain parted
                for (int s = -1; s <= 1; s += 2) for (int v = 2; v <= 6; v += 4) {
                    p.set(half * s, 0, v, ModEndStone.CHISELED_END_STONE_BRICKS.get().defaultBlockState());
                    for (int d = -1; d <= 1; d += 2) p.pilaster(half * s, v + d, 1, top, s < 0 ? Direction.EAST : Direction.WEST);
                    boolean gone = p.roll(s, 0, v, 136) < 0.3;
                    for (int y = gone ? top - 1 : 3; y <= top; y++) p.set(half * s, y, v, p.chain());
                }
                p.relief(3, 4, len, Direction.SOUTH, 3, 4);
            }
            case TEAR_CUBES -> {
                // the floor eaten into pools
                for (int u = -half; u <= half; u++) for (int v = 1; v < len; v++) if (Math.hypot(u * 0.9, v - 4) < 2.6 + p.roll(u, 0, v, 137) * 0.9) {
                    // pale stone and the froglight that grows in such water under it: over the wall's own stone the pool looked like floor
                    p.set(u, -1, v, (u & 1) == 0 && (v & 1) == 0 || p.roll(u, -1, v, 139) < 0.25 ? ModTearPond.TEAL_FROGLIGHT.get().defaultBlockState() : Blocks.END_STONE.defaultBlockState());
                    p.set(u, 0, v, ModFluids.VOID_TEARS_BLOCK.get().defaultBlockState());
                }
                for (int s = -1; s <= 1; s += 2) p.set(half * s, 0, len - 1, p.lamp());
            }
        }
        for (int i = 0; i < DungeonConfig.denDwellers(); i++) home(i);
    }

    /** A loose block on the den's floor, off its middle. */
    private void litter(int salt, BlockState s) {
        int u = (int) (p.roll(1, 0, 0, salt) * 5) - 2, v = 2 + (int) (p.roll(2, 0, 0, salt) * (p.room.len() - 3));
        if (Math.abs(u) > 0) p.set(u, 1, v, s);
    }

    /** One of them, at home. */
    private void home(int i) {
        EntityType<? extends Mob> type = switch (who) {
            case CRAWLERS -> ModCaves.SEAM_CRAWLER.get();
            case CHIME_CRAWLERS -> ModUnder.CHIME_CRAWLER.get();
            case CHAINBOUND -> ModKeeperCompanions.CHAINBOUND_CRAWLER.get();
            case ENDERMEN -> EntityType.ENDERMAN;
            case CITY -> EntityType.SHULKER;
            case SHELLLESS -> ModShellless.SHELLLESS.get();
            case KEEPERS_OWN -> ModKeeperCompanions.SHELLWARD.get();
            case TEAR_CUBES -> ModTearPond.TEAR_CUBE.get();
        };
        int half = p.room.half(), side = (i + p.room.salt() & 1) == 0 ? 1 : -1;
        int u = who == Dweller.CITY ? (half + 1) * side : who == Dweller.KEEPERS_OWN ? half * side : 0, v = who == Dweller.CITY ? 3 + 2 * (i >> 1) : who == Dweller.KEEPERS_OWN ? 2 + 4 * (i >> 1) : 3 + i;
        int y = who == Dweller.CITY ? 3 : 1;
        if (!p.inClip(u, y, v)) return;
        Mob m = type.create(p.level().getLevel());
        if (m == null) return;
        BlockPos at = p.at(u, y, v);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (float) (p.roll(u, y, v, 138) * 360), 0);
        m.setPersistenceRequired();
        if (m instanceof TearCube cube) cube.setOfDungeon(); // it doesn't drink its own den dry
        m.finalizeSpawn(p.level(), p.level().getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
        p.level().addFreshEntityWithPassengers(m);
    }

    // ---- the rest of the place ----

    /** What an Enderman was made to carry, and what it has found since. */
    private static BlockState carried(double r) {
        BlockState[] all = {RuinBuild.END_STONE, ModGround.CHORUS_LOAM.get().defaultBlockState(), ModGround.VOID_SLATE.get().defaultBlockState(), ModEndStone.END_COBBLESTONE.get().defaultBlockState(),
                RuinBuild.END_STONE, Blocks.DIRT.defaultBlockState()};
        return all[(int) (r * all.length)];
    }

    private void trace() {
        int half = p.room.half(), len = p.room.len(), top = p.room.high();
        if (who.webs()) {
            if (p.room.chamber() == null || p.room.chamber() == TrialHalls.Chamber.PIT || p.room.chamber() == TrialHalls.Chamber.NAVE) p.cobwebs(-half, 0, half, len - 1, top, 0.07);
            return;
        }
        double share = switch (who) {
            case ENDERMEN -> 0.1;
            case TEAR_CUBES -> 0.15;
            default -> 0;
        };
        if (share == 0) return;
        for (int u = -half; u <= half; u++) for (int v = 1; v < len - 1; v++) {
            int f = p.floor(u, v);
            if (f == TrialHalls.ROCK || !p.edge(u, v) || p.way(u, v) || TrialHalls.climbs(p.room, u, v) >= 0 || p.roll(u, 1, v, 139) > share || !p.empty(u, f + 1, v)) continue;
            // a stone set down where nobody needs one, or a wet patch where something passed
            p.set(u, f + 1, v, who == Dweller.ENDERMEN ? carried(p.roll(u, 2, v, 139)) : ModGround.BREATH_MOSS_CARPET.get().defaultBlockState());
        }
    }
}
