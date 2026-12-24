package io.github.rowena151.endoverhaul.structure;

import io.github.rowena151.endoverhaul.dungeon.HallsPurpose;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls;
import io.github.rowena151.endoverhaul.dungeon.TrialHalls.Bay;
import io.github.rowena151.endoverhaul.registry.ModBloom;
import io.github.rowena151.endoverhaul.registry.ModChorus;
import io.github.rowena151.endoverhaul.registry.ModChorusWood;
import io.github.rowena151.endoverhaul.registry.ModCities;
import io.github.rowena151.endoverhaul.registry.ModEndStone;
import io.github.rowena151.endoverhaul.registry.ModFluids;
import io.github.rowena151.endoverhaul.registry.ModGround;
import io.github.rowena151.endoverhaul.registry.ModPatchBiomes;
import io.github.rowena151.endoverhaul.registry.ModShelf;
import io.github.rowena151.endoverhaul.registry.ModWorldgen;
import io.github.rowena151.endoverhaul.patchbiome.DuskcapSproutBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The work a trial dungeon was made for ({@link HallsPurpose}, docs/23), told in what still stands along its walls: one
 * {@link Bay} of it at a time, in its work room and at its chambers' sides. Nothing here is told in words, and nothing stands on the way.
 */
final class HallsWork {
    private final TrialHallsPiece p;
    private final HallsLook look;
    private final Bay bay;
    /** The bay's floor, and which of its kind this one is. */
    private final int f, k;
    /** Into the wall, and along it (+1). */
    private final Direction in, along;

    private HallsWork(TrialHallsPiece p, Bay bay, int k) {
        this.p = p;
        this.look = p.look;
        this.bay = bay;
        this.f = p.floor(bay.u(), bay.v());
        this.k = k;
        int[] a = TrialHalls.turn(bay.into(), 1, 0);
        this.in = Direction.from2DDataValue(bay.into());
        this.along = Direction.fromDelta(a[0], 0, a[1]);
    }

    /** Fills every bay of this room, no two neighbours alike. */
    static void stand(TrialHallsPiece p) {
        int k = Math.floorMod(p.room.salt(), 3);
        for (Bay b : TrialHalls.bays(p.room)) {
            // a cave's floor is uneven: what stood on it still lies level
            int f = p.floor(b.u(), b.v());
            for (int i = -1; i <= 1; i++) for (int o = 0; o <= 1; o++) {
                int[] c = b.at(i, o);
                if (p.floor(c[0], c[1]) == f || !p.open(c[0], c[1])) continue;
                p.set(c[0], f, c[1], p.look.floor());
                p.set(c[0], f + 1, c[1], RuinBuild.AIR);
            }
            new HallsWork(p, b, k++).build();
        }
    }

    // ---- setting a bay ----

    private static BlockState b(Block block) {
        return block.defaultBlockState();
    }

    /** A cell of the bay: {@code i} along it (-1 to 1), {@code y} over its floor, {@code o} out from the wall (0 against it, -1 in it). */
    private void set(int i, int y, int o, BlockState s) {
        int[] c = bay.at(i, o);
        p.set(c[0], f + y, c[1], s);
    }

    private double roll(int i, int y, int salt) {
        int[] c = bay.at(i, 0);
        return p.roll(c[0], f + y, c[1], salt);
    }

    private void urn(int i, int y, int o) {
        int[] c = bay.at(i, o);
        p.urn(c[0], f + y, c[1]);
    }

    private void candles(int i, int y, int o) {
        int[] c = bay.at(i, o);
        p.candles(c[0], f + y, c[1], 120);
    }

    /** A stair that rises toward the wall: a bench, or the way a lid leans. */
    private BlockState bench(boolean upsideDown) {
        return RuinBuild.stair(look.stairs(), in, upsideDown);
    }

    private BlockState lying(BlockState pillar) {
        return pillar.setValue(RotatedPillarBlock.AXIS, along.getAxis());
    }

    private static BlockState chain(Direction.Axis axis) {
        return b(Blocks.CHAIN).setValue(ChainBlock.AXIS, axis);
    }

    private static BlockState growing(Block crystal, Direction to) {
        return b(crystal).setValue(AmethystClusterBlock.FACING, to);
    }

    /** The ceiling's lowest block over the bay's floor. */
    private int ceiling() {
        return TrialHalls.ceiling(p.room, bay.u(), bay.v()) - f;
    }

    private void build() {
        switch (p.purpose) {
            case GRAFTING -> grafting();
            case SETTLING -> tank(p.alive);
            case RACKS -> racks();
            case FOOTING -> footing();
            case FORGE -> forge();
            case HALT -> halt();
            case SURVEY -> survey();
            case CUTTING -> cutting();
            case ROPEWALK -> ropewalk();
            case NICHES -> niches();
            case INVERTED -> inverted();
            case TUNING -> tuning();
            case BIERS -> bier();
            case YARDS -> yard();
        }
    }

    // ---- the work ----

    /** A bench of moss for the grafts, or the press the wood went through. */
    private void grafting() {
        if (k % 3 == 2) {
            for (int s = -1; s <= 1; s += 2) for (int y = 1; y <= 3; y++) set(s, y, 0, b(look.fence()));
            for (int i = -1; i <= 1; i++) set(i, 4, 0, lying(b(ModChorusWood.CHORUS_PITH.get())));
            set(0, 1, 0, look.floor());
            set(0, 3, 0, b(ModChorusWood.STRIPPED_CHORUS_PITH.get()));
            if (bay.deep()) for (int i = -1; i <= 1; i++) if (roll(i, 1, 121) < 0.8) set(i, 1, 1, lying(b(ModChorusWood.STRIPPED_CHORUS_PITH.get())));
            return;
        }
        for (int i = -1; i <= 1; i++) {
            set(i, 1, 0, b(ModBloom.BREATH_MOSS.get()));
            if (bay.deep()) set(i, 1, 1, bench(false));
            // a graft that took: a stock of pith with a shoot in its split top. The rest never did, or grew without anyone
            boolean stock = i == 0;
            if (stock) {
                set(i, 2, 0, b(ModChorusWood.CHORUS_PITH.get()));
                set(i, 3, 0, b(p.alive ? ModBloom.BREATH_MOSS.get() : ModChorusWood.STRIPPED_CHORUS_PITH.get()));
                if (p.alive) set(i, 4, 0, b(ModChorus.STABLE_GROVE_SPROUT.get()));
            } else if (roll(i, 2, 122) < (p.alive ? 0.85 : 0.4)) set(i, 2, 0, b(p.alive ? ModChorus.STABLE_GROVE_SPROUT.get() : ModChorus.UNSTABLE_GROVE_SPROUT.get()));
        }
    }

    /** A tank let into the floor, {@code full}, or dry with moss where the liquid stood. */
    private void tank(boolean full) {
        int rows = bay.deep() ? 2 : 1;
        for (int i = -1; i <= 1; i++) for (int o = 0; o < rows; o++) {
            int[] c = bay.at(i, o);
            p.set(c[0], f - 2, c[1], p.wall(c[0], f - 2, c[1]));
            set(i, -1, o, i == 0 && o == 0 && (full || p.lit(c[0], f, c[1])) ? p.lamp() : look.dado());
            set(i, 0, o, full ? b(ModFluids.VOID_TEARS_BLOCK.get()) : roll(i, o, 123) < 0.5 ? b(ModGround.BREATH_MOSS_CARPET.get()) : RuinBuild.AIR);
        }
        if (!bay.cut()) return;
        // the spout it was filled from
        set(0, 3, -1, look.accent());
        set(0, 3, 0, bench(true));
    }

    /** Mycelium two shelves high, the lower one spilt over. */
    private void racks() {
        for (int i = -1; i <= 1; i++) {
            set(i, 1, 0, b(Blocks.MYCELIUM));
            set(i, 3, 0, RuinBuild.slab(look.slab(), true));
            for (int y = 2; y <= 4; y += 2) if (roll(i, y, 124) < 0.75) set(i, y, 0, sprouts(1 + (int) (roll(i, y, 125) * 3)));
            if (bay.deep() && roll(i, 1, 126) < 0.55) {
                set(i, 0, 1, b(Blocks.MYCELIUM));
                set(i, 1, 1, sprouts(1 + (int) (roll(i, 1, 127) * 2)));
            }
        }
        if (k % 3 == 0) for (int y = 1; y < Math.min(5, ceiling()); y++) set(-1, y, 0, b(ModPatchBiomes.DUSKCAP_STEM.get()));
    }

    private BlockState sprouts(int n) {
        return b(ModPatchBiomes.DUSKCAP_SPROUTS.get()).setValue(DuskcapSproutBlock.SPROUTS, n).setValue(DuskcapSproutBlock.LIT, p.alive);
    }

    /** What the tower brought down with it: a turn of its stair, one of its windows, its pillars. */
    private void footing() {
        BlockState rubble = b(ModCities.CRUMBLED_PURPUR.get()), post = b(Blocks.PURPUR_PILLAR);
        switch (k % 3) {
            case 0 -> {
                for (int i = -1; i <= 1; i++) {
                    for (int y = 1; y < i + 2; y++) set(i, y, 0, roll(i, y, 128) < 0.4 ? rubble : b(Blocks.PURPUR_BLOCK));
                    set(i, i + 2, 0, RuinBuild.stair(Blocks.PURPUR_STAIRS, along, false));
                }
                if (bay.deep()) set(1, 1, 1, rubble);
            }
            case 1 -> {
                // its round window, stood on edge where it struck
                for (int i = -1; i <= 1; i++) for (int y = 1; y <= 3; y++)
                    set(i, y, 0, i == 0 && y == 2 ? b(Blocks.PURPLE_STAINED_GLASS) : i == 1 && y == 3 ? RuinBuild.AIR : roll(i, y, 129) < 0.35 ? rubble : b(Blocks.PURPUR_BLOCK));
                if (bay.deep()) for (int i = 0; i <= 1; i++) set(i, 1, 1, i == 0 ? RuinBuild.slab(Blocks.PURPUR_SLAB, false) : p.loose());
            }
            default -> {
                for (int i = -1; i <= 1; i++) set(i, 1, 0, lying(i == 1 ? b(ModCities.CRUMBLED_PURPUR_PILLAR.get()) : post));
                set(-1, 2, 0, lying(post));
                if (bay.deep()) set(1, 1, 1, lying(post));
            }
        }
    }

    /** A cold hearth, a quenching trough, or a Keeper with no Eye in it yet. */
    private void forge() {
        BlockState soot = b(ModGround.SCORCHED_END_STONE_BRICKS.get());
        switch (k % 3) {
            case 0 -> {
                for (int i = -1; i <= 1; i++) for (int y = 1; y <= 3; y++) set(i, y, 0, soot);
                set(0, 1, 0, p.alive ? p.lamp() : b(Blocks.OBSIDIAN));
                set(0, 2, 0, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
                for (int y = 4; y < ceiling(); y++) set(0, y, 0, y % 2 == 0 ? soot : look.dado());
                if (bay.deep()) for (int i = -1; i <= 1; i++) set(i, 1, 1, i == 0 ? bench(false) : RuinBuild.slab(look.slab(), i > 0));
            }
            case 1 -> {
                tank(p.alive);
                for (int s = -1; s <= 1; s += 2) hang(s, 0, 2, null);
            }
            default -> {
                // legs, a body two high, arms slung in chains, and a face with nothing to see by
                set(0, 1, 0, b(Blocks.END_STONE_BRICK_WALL));
                set(0, 2, 0, b(Blocks.END_STONE_BRICKS));
                set(0, 3, 0, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
                set(0, 4, 0, RuinBuild.slab(Blocks.END_STONE_BRICK_SLAB, false));
                for (int s = -1; s <= 1; s += 2) {
                    set(s, 3, 0, RuinBuild.stair(Blocks.END_STONE_BRICK_STAIRS, s < 0 ? along : along.getOpposite(), true));
                    for (int y = 4; y < ceiling(); y++) set(s, y, 0, p.chain());
                    if (p.alive || s < 0) set(s, 2, 0, b(Blocks.END_STONE_BRICK_WALL));
                    else set(s, 1, 0, RuinBuild.slab(Blocks.END_STONE_BRICK_SLAB, false)); // an arm that never went on
                }
            }
        }
    }

    /** Chain from the ceiling down {@code n} blocks at {@code i}, {@code o} out, with {@code end} on it if given; higher if the room is low. */
    private void hang(int i, int o, int n, BlockState end) {
        int c = ceiling(), low = Math.max(3, c - n);
        for (int y = low; y < c; y++) set(i, y, o, y == low && end != null ? end : p.chain());
    }

    /** A bench by the road, or a stage's cairn with its light, and what was left for whoever came next. */
    private void halt() {
        if (k % 3 == 1) {
            for (int s = -1; s <= 1; s += 2) set(s, 1, 0, RuinBuild.slab(look.slab(), false));
            set(0, 1, 0, b(ModEndStone.END_COBBLESTONE.get()));
            set(0, 2, 0, b(look.fence()));
            set(0, 3, 0, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
            if (roll(0, 1, 130) < 0.5) candles(1, 2 - 1, bay.deep() ? 1 : 0);
            return;
        }
        for (int i = -1; i <= 1; i++) set(i, 1, 0, bench(false));
        if (k % 3 == 2) urn(roll(0, 1, 131) < 0.5 ? -1 : 1, 1, 0);
        if (bay.cut()) set(0, 3, -1, p.lamp());
    }

    /** A surveyor's staff, a stand whose book is gone, the stores. */
    private void survey() {
        switch (k % 3) {
            case 0 -> {
                // a reading stand in stone: no wood grows in the End
                set(0, 1, 0, b(look.fence()));
                set(0, 2, 0, bench(false));
                for (int s = -1; s <= 1; s += 2) set(s, 1, 0, RuinBuild.slab(look.slab(), true));
                candles(1, 2, 0);
                if (bay.cut()) set(0, 3, -1, p.lamp());
            }
            case 1 -> {
                for (int i = -1; i <= 1; i++) {
                    set(i, 1, 0, RuinBuild.slab(look.slab(), true));
                    if (roll(i, 3, 132) < 0.8) set(i, 3, 0, RuinBuild.slab(look.slab(), true));
                }
                if (roll(0, 2, 133) < 0.5) urn(0, 2, 0);
            }
            default -> {
                set(0, 1, 0, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
                for (int y = 2; y <= 3; y++) set(0, y, 0, b(look.fence()));
                set(0, 4, 0, b(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
                set(-1, 1, 0, p.loose());
            }
        }
    }

    /** Raw crystal by the wall, a block to cut it on, and what was cut and never sent for. */
    private void cutting() {
        BlockState raw = b(ModShelf.SHELF_CRYSTAL.get());
        switch (k % 3) {
            case 0 -> {
                for (int i = -1; i <= 1; i++) {
                    set(i, 1, 0, raw);
                    if (i <= 0) set(i, 2, 0, i < 0 || roll(i, 2, 134) < 0.6 ? raw : growing(ModShelf.LARGE_SHELF_CRYSTAL_BUD.get(), Direction.UP));
                }
                if (bay.deep()) set(1, 1, 1, growing(ModShelf.MEDIUM_SHELF_CRYSTAL_BUD.get(), Direction.UP));
            }
            case 1 -> {
                set(-1, 1, 0, look.accent());
                set(0, 1, 0, look.accent());
                set(1, 1, 0, bench(false));
                set(0, 2, 0, growing(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), Direction.UP));
                if (bay.deep()) set(-1, 1, 1, growing(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), Direction.UP));
            }
            default -> {
                for (int i = -1; i <= 1; i++) set(i, 1, 0, i == 1 ? RuinBuild.slab(look.slab(), true) : p.lamp());
                set(0, 2, 0, p.lamp());
                set(-1, 2, 0, RuinBuild.slab(look.slab(), false));
            }
        }
    }

    /** Two posts with the last cable still between them, or the tendril it was twisted from. */
    private void ropewalk() {
        if (k % 3 == 2) {
            for (int i = -1; i <= 1; i++) {
                set(i, 1, 0, b(ModWorldgen.TENDRIL_MAT.get()));
                if (i < 1) set(i, 2, 0, b(ModWorldgen.TENDRIL_MAT.get()));
            }
            if (bay.deep()) set(1, 1, 1, b(ModWorldgen.TENDRIL_MAT.get()));
            return;
        }
        int o = bay.deep() ? 1 : 0;
        for (int s = -1; s <= 1; s += 2) {
            for (int y = 1; y <= 3; y++) set(s, y, o, b(look.fence()));
            if (o > 0) set(s, 1, 0, RuinBuild.slab(look.slab(), false));
        }
        set(0, 3, o, chain(along.getAxis()));
        if (k % 3 == 0) set(0, 2, o, chain(along.getAxis()));
        else hangFrom(0, 2, o);
    }

    /** An end of cable that parted and hangs. */
    private void hangFrom(int i, int y, int o) {
        for (int h = y; h >= 1; h--) set(i, h, o, p.chain());
    }

    /** Niches in the wall, two over two: sealed, kept, or emptied onto the floor. */
    private void niches() {
        if (!bay.cut()) {
            set(0, 1, 0, look.accent());
            urn(0, 2, 0);
            for (int s = -1; s <= 1; s += 2) candles(s, 1, 0);
            return;
        }
        for (int s = -1; s <= 1; s += 2)
            for (int y = 1; y <= 3; y += 2) {
                double r = roll(s, y, 135);
                set(s, y + 1, -1, p.purpur(bay.u() + s, y, bay.v()));
                if (r < 0.35) {
                    set(s, y, -1, b(ModEndStone.CHISELED_END_STONE_BRICKS.get()));
                    continue;
                }
                set(s, y, -2, look.dado());
                set(s, y, -1, RuinBuild.AIR);
                if (r < 0.65) candles(s, y, -1);
                else if (r < 0.75) urn(s, y, -1);
                else if (y == 1 && bay.deep()) set(s, 1, 0, r < 0.9 ? RuinBuild.slab(look.slab(), false) : p.loose());
            }
        for (int y = 1; y <= 4; y++) set(0, y, -1, look.pillar());
    }

    /** A bench, a table and a lamp, all standing on the ceiling, and a cornice where the floor should have none. */
    private void inverted() {
        int c = ceiling();
        for (int i = -1; i <= 1; i++) set(i, 1, 0, bench(false));
        switch (k % 3) {
            case 0 -> { for (int i = -1; i <= 1; i++) set(i, c - 1, 0, bench(true)); }
            case 1 -> {
                for (int s = -1; s <= 1; s += 2) {
                    set(s, c - 1, 0, b(look.fence()));
                    set(s, c - 2, 0, RuinBuild.slab(look.slab(), true));
                }
                set(0, c - 1, 0, b(look.fence()));
                set(0, c - 2, 0, look.accent()); // whole, for the bud to hang from
                set(0, c - 3, 0, growing(ModShelf.SMALL_SHELF_CRYSTAL_BUD.get(), Direction.DOWN));
            }
            default -> {
                set(0, c - 1, 0, look.accent());
                set(0, c - 2, 0, look.pillar());
                set(0, c - 3, 0, p.lamp());
            }
        }
    }

    /** Crystal hung by its note, long to short, or a stand with one left growing on it. */
    private void tuning() {
        if (k % 3 == 2) {
            set(0, 1, 0, look.dado());
            set(0, 2, 0, b(Blocks.AMETHYST_BLOCK));
            set(0, 3, 0, growing(Blocks.AMETHYST_CLUSTER, Direction.UP));
            for (int s = -1; s <= 1; s += 2) set(s, 1, 0, s < 0 ? growing(Blocks.LARGE_AMETHYST_BUD, Direction.UP) : RuinBuild.slab(look.slab(), false));
            return;
        }
        int o = bay.deep() ? 1 : 0;
        for (int i = -1; i <= 1; i++) {
            int[] cell = bay.at(i, o);
            int c = TrialHalls.ceiling(p.room, cell[0], cell[1]) - f; // a cavern's is uneven
            int low = Math.max(3, c - 2 - (k % 3 == 0 ? i + 1 : 1 - i));
            if (roll(i, 3, 136) < 0.12) { // one that fell
                set(i, 1, o, growing(Blocks.MEDIUM_AMETHYST_BUD, Direction.UP));
                continue;
            }
            for (int y = low + 1; y < c; y++) set(i, y, o, p.chain());
            set(i, low, o, b(Blocks.AMETHYST_BLOCK));
        }
        if (o > 0) for (int i = -1; i <= 1; i++) set(i, 1, 0, look.dado());
    }

    /** Somebody laid down, a light at the head. The last ones are plainer; one lid lies beside what it covered. */
    private void bier() {
        boolean open = !p.alive && k % 4 == 1, plain = k % 3 == 2;
        // a stone at the head, and pale stone under a dark lid, so each lies apart from the next
        for (int y = 1; y <= 2; y++) set(-1, y, 0, plain ? b(ModEndStone.END_COBBLESTONE.get()) : y == 2 ? b(ModEndStone.CHISELED_END_STONE_BRICKS.get()) : b(Blocks.END_STONE_BRICKS));
        BlockState lid = RuinBuild.slab(plain ? ModGround.COBBLED_VOID_SLATE_SLAB.get() : ModGround.POLISHED_VOID_SLATE_SLAB.get(), false);
        for (int i = 0; i <= 1; i++) {
            set(i, 1, 0, open ? RuinBuild.slab(Blocks.END_STONE_BRICK_SLAB, false) : plain ? b(ModEndStone.END_COBBLESTONE.get()) : b(Blocks.END_STONE_BRICKS));
            if (!open) set(i, 2, 0, lid);
            else if (bay.deep()) set(i, 1, 1, lid);
        }
        if (bay.cut()) {
            set(-1, 3, -1, p.lamp());
            if (!plain) set(-1, 4, -1, look.accent());
        }
        if (!open && !plain && bay.deep()) candles(-1, 1, 1);
    }

    /** Where the held First forged chain, at last for each other (docs/13): a cold hearth, a quenching trough let into the floor, chain hung to cool and a length of it left lying. */
    private void irons() {
        BlockState soot = b(ModGround.SCORCHED_END_STONE_BRICKS.get());
        for (int i = -1; i <= 0; i++) set(i, 1, 0, soot);
        for (int y = 2; y < ceiling(); y++) set(-1, y, 0, y % 2 == 0 ? soot : look.dado());
        int[] c = bay.at(1, 0);
        p.set(c[0], f - 2, c[1], p.wall(c[0], f - 2, c[1]));
        set(1, -1, 0, look.dado());
        set(1, 0, 0, p.alive ? b(ModFluids.VOID_TEARS_BLOCK.get()) : RuinBuild.slab(look.slab(), false)); // dry, but no hole for tears beside it to run into
        for (int i = 0; i <= 1; i++) hang(i, 0, 2, null);
        if (bay.deep()) for (int i = -1; i <= 0; i++) set(i, 1, 1, chain(along.getAxis()));
    }

    /** Purpur being worked: courses stacked ready, a beam (a pillar, in a Decaying City; a Domain City's are amethyst) half sawn on its trestles, a stub of the wall they were for. */
    private void yard() {
        if (k == 3) {
            irons();
            return;
        }
        switch (k % 3) {
            case 0 -> {
                for (int i = -1; i <= 1; i++) {
                    set(i, 1, 0, p.purpur(bay.u() + i, 1, bay.v()));
                    if (i < 1) set(i, 2, 0, i < 0 ? p.purpur(bay.u(), 2, bay.v()) : RuinBuild.slab(Blocks.PURPUR_SLAB, false));
                }
                if (bay.deep()) set(-1, 1, 1, RuinBuild.slab(Blocks.PURPUR_SLAB, false));
            }
            case 1 -> {
                for (int s = -1; s <= 1; s += 2) set(s, 1, 0, b(ModChorusWood.CHORUS_FENCE.get()));
                for (int i = -1; i <= 0; i++) set(i, 2, 0, p.alive ? b(Blocks.PURPUR_BLOCK) : lying(b(Blocks.PURPUR_PILLAR)));
                set(1, 2, 0, RuinBuild.stair(Blocks.PURPUR_STAIRS, along.getOpposite(), false));
                if (bay.deep()) set(1, 1, 1, RuinBuild.slab(Blocks.PURPUR_SLAB, false));
            }
            default -> {
                for (int i = -1; i <= 1; i++) for (int y = 1; y <= 2 - i; y++) set(i, y, 0, y == 1 ? look.dado() : p.wall(bay.u() + i, y, bay.v()));
                if (p.alive) set(1, 2, 0, RuinBuild.slab(Blocks.PURPUR_SLAB, false));
            }
        }
    }
}
